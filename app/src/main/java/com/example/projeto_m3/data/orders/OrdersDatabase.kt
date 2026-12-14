package com.example.projeto_m3.data.orders

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

internal class OrdersDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "recolhapro.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE orders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                owner_uid TEXT NOT NULL,
                request_id TEXT NOT NULL,
                material TEXT NOT NULL,
                quantity TEXT NOT NULL,
                destination TEXT NOT NULL,
                type TEXT NOT NULL,
                priority TEXT NOT NULL,
                notes TEXT NOT NULL,
                status TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                UNIQUE(owner_uid, request_id)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX orders_owner_id ON orders(owner_uid, id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        error("Migração SQLite em falta de $oldVersion para $newVersion")
    }

    fun list(ownerUid: String): List<Order> =
        readOrders("owner_uid = ?", arrayOf(ownerUid))

    private fun readOrders(selection: String, arguments: Array<String>): List<Order> =
        readableDatabase.query("orders", null, selection, arguments, null, null, "id DESC").use { rows ->
            buildList {
                while (rows.moveToNext()) {
                    fun value(column: String) = rows.getString(rows.getColumnIndexOrThrow(column))
                    add(
                        Order(
                            id = rows.getLong(rows.getColumnIndexOrThrow("id")),
                            draft = OrderDraft(
                                value("material"), value("quantity"), value("destination"),
                                OrderType.valueOf(value("type")), OrderPriority.valueOf(value("priority")), value("notes")
                            ),
                            status = OrderStatus.valueOf(value("status")),
                            createdAt = rows.getLong(rows.getColumnIndexOrThrow("created_at"))
                        )
                    )
                }
            }
        }

    fun create(ownerUid: String, requestId: String, draft: OrderDraft): Order {
        val createdAt = System.currentTimeMillis()
        val status = OrderStatus.PENDING
        val values = ContentValues().apply {
            put("owner_uid", ownerUid)
            put("request_id", requestId)
            put("material", draft.material)
            put("quantity", draft.quantity)
            put("destination", draft.destination)
            put("type", draft.type.name)
            put("priority", draft.priority.name)
            put("notes", draft.notes)
            put("status", status.name)
            put("created_at", createdAt)
        }
        val id = writableDatabase.insertWithOnConflict("orders", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        if (id != -1L) return Order(id, draft, status, createdAt)

        return readOrders("owner_uid = ? AND request_id = ?", arrayOf(ownerUid, requestId)).singleOrNull()
            ?: throw android.database.sqlite.SQLiteException("Não foi possível guardar o pedido.")
    }
}
