package com.example.projeto_m3.data.orders

import com.example.projeto_m3.data.auth.UserRole
import com.example.projeto_m3.data.auth.UserSession
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal data class DriverOption(val uid: String, val name: String)

internal class CloudOrders(private val session: UserSession) {
    private val database = FirebaseFirestore.getInstance()
    private val orders = database.collection("orders")

    fun listen(onOrders: (List<Order>) -> Unit, onError: () -> Unit): ListenerRegistration {
        val query = when (session.role) {
            UserRole.WORKER -> orders.whereEqualTo("ownerUid", session.uid)
            UserRole.MANAGER -> orders
            UserRole.DRIVER -> orders.whereEqualTo("driverUid", session.uid)
        }
        // A previously used account may have populated the shared SDK cache.
        var authorized = false
        return query.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            when {
                error != null -> onError()
                snapshot == null -> Unit
                !snapshot.metadata.isFromCache -> {
                    authorized = true
                    onOrders(snapshot.documents.mapNotNull { it.toOrder() }.sortedByDescending { it.createdAt })
                }
                authorized -> onOrders(snapshot.documents.mapNotNull { it.toOrder() }.sortedByDescending { it.createdAt })
            }
        }
    }

    suspend fun create(requestId: String, draft: OrderDraft): Order = withTimeout(18_000) {
        val document = orders.document("${session.uid}_$requestId")
        database.runTransaction { transaction ->
            val saved = transaction.get(document)
            if (!saved.exists()) {
                transaction.set(
                    document,
                    mapOf(
                        "ownerUid" to session.uid,
                        "material" to draft.material,
                        "quantity" to draft.quantity,
                        "destination" to draft.destination,
                        "type" to draft.type.name,
                        "priority" to draft.priority.name,
                        "notes" to draft.notes,
                        "status" to OrderStatus.PENDING.name,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.waitForResult()
        checkNotNull(document.get(Source.SERVER).waitForResult().toOrder())
    }

    suspend fun drivers(): List<DriverOption> = withTimeout(18_000) {
        database.collection("members").whereEqualTo("role", "driver").get(Source.SERVER).waitForResult()
            .documents.map { DriverOption(it.id, it.getString("name") ?: "Motorista") }.sortedBy { it.name }
    }

    suspend fun prepare(id: String, origin: String, driver: String, priority: OrderPriority) = withTimeout(18_000) {
        val document = orders.document(id)
        database.runTransaction { transaction ->
            val current = transaction.get(document)
            if (current.getString("status") != OrderStatus.PENDING.name) {
                check(current.getString("status") == OrderStatus.READY.name &&
                    current.getString("origin") == origin && current.getString("driverUid") == driver &&
                    current.getString("confirmedPriority") == priority.name)
            } else {
                transaction.update(document, mapOf(
                    "origin" to origin, "driverUid" to driver,
                    "confirmedPriority" to priority.name, "status" to OrderStatus.READY.name
                ))
            }
        }.waitForResult()
    }

    suspend fun advance(id: String, previous: OrderStatus, next: OrderStatus) = withTimeout(18_000) {
        val document = orders.document(id)
        database.runTransaction { transaction ->
            when (transaction.get(document).getString("status")) {
                next.name -> Unit
                previous.name -> transaction.update(document, "status", next.name)
                else -> error("O estado do pedido mudou. Atualiza e tenta novamente.")
            }
        }.waitForResult()
    }
}

private fun DocumentSnapshot.toOrder(): Order? {
    val material = getString("material") ?: return null
    val quantity = getString("quantity") ?: return null
    val destination = getString("destination") ?: return null
    val type = OrderType.entries.firstOrNull { it.name == getString("type") } ?: return null
    val priority = OrderPriority.entries.firstOrNull { it.name == getString("priority") } ?: return null
    val status = OrderStatus.entries.firstOrNull { it.name == getString("status") } ?: return null
    return Order(
        id = 0,
        draft = OrderDraft(material, quantity, destination, type, priority, getString("notes").orEmpty()),
        status = status,
        createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0,
        cloudId = id,
        cloudReference = id.substringAfter('_').take(8).uppercase(),
        origin = getString("origin"),
        confirmedPriority = OrderPriority.entries.firstOrNull { it.name == getString("confirmedPriority") }
    )
}

private suspend fun <T> Task<T>.waitForResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (task.isSuccessful) continuation.resume(task.result)
        else continuation.resumeWithException(task.exception ?: IllegalStateException("Operação Firebase interrompida"))
    }
}
