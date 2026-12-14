package com.example.projeto_m3.data.orders

internal enum class OrderType(val label: String) {
    PURCHASE("Compra"), PICKUP("Recolha"), DELIVERY("Entrega")
}

internal enum class OrderPriority(val label: String) {
    NORMAL("Normal"), HIGH("Alta"), URGENT("Urgente")
}

internal enum class OrderStatus(val label: String) {
    PENDING("Aguarda gestor"), READY("Pronto"), ON_THE_WAY("Em busca"),
    PICKED_UP("Recolhido"), DELIVERED("Entregue"), CANCELLED("Cancelado")
}

internal data class OrderDraft(
    val material: String,
    val quantity: String,
    val destination: String,
    val type: OrderType,
    val priority: OrderPriority,
    val notes: String
)

internal data class Order(
    val id: Long,
    val draft: OrderDraft,
    val status: OrderStatus,
    val createdAt: Long,
    val cloudId: String? = null,
    val cloudReference: String? = null,
    val origin: String? = null,
    val confirmedPriority: OrderPriority? = null
) {
    val key: String get() = cloudId ?: "local-$id"
    val reference: String get() = "#RP-${cloudReference ?: id}"
}
