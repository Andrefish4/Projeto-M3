package com.example.projeto_m3.ui.orders

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.projeto_m3.R
import com.example.projeto_m3.data.orders.Order
import com.example.projeto_m3.data.orders.OrderStatus

private enum class OrderFilter(val label: String, val statuses: Set<OrderStatus>) {
    PENDING("Pendentes", setOf(OrderStatus.PENDING)),
    READY("Prontos", setOf(OrderStatus.READY)),
    ACTIVE("Em curso", setOf(OrderStatus.ON_THE_WAY, OrderStatus.PICKED_UP)),
    DELIVERED("Entregues", setOf(OrderStatus.DELIVERED)),
    CANCELLED("Cancelados", setOf(OrderStatus.CANCELLED))
}

@Composable
internal fun OrdersScreen(
    orders: List<Order>,
    loading: Boolean,
    loadFailed: Boolean,
    onRetry: () -> Unit,
    onOpen: (Order) -> Unit,
    modifier: Modifier = Modifier,
    pendingFirst: Boolean = false,
    history: Boolean = false
) {
    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(if (pendingFirst) OrderFilter.PENDING else null) }
    val query = search.trim()
    val filtered = orders.filter { order ->
        val matchesStatus = filter?.statuses?.contains(order.status) ?: true
        matchesStatus && (
            order.reference.contains(query, ignoreCase = true) ||
                order.draft.material.contains(query, ignoreCase = true)
            )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Pesquisar pedido ou material") },
                leadingIcon = { Icon(painterResource(R.drawable.nav_search), contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
        }
        if (!history) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(OrderFilter.entries) { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option.takeUnless { it == filter } },
                            label = { Text(option.label, style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            border = null
                        )
                    }
                }
            }
        }
        if (loading) {
            item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        } else if (loadFailed) {
            item {
                Text("Não foi possível carregar os pedidos partilhados.", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onRetry) { Text("Tentar novamente") }
            }
        }
        if (filtered.isEmpty() && !loading && !loadFailed) {
            item {
                val message = when {
                    orders.isEmpty() && history -> "Ainda não há pedidos no histórico."
                    orders.isEmpty() -> "Ainda não há pedidos."
                    else -> "Nenhum pedido corresponde à pesquisa ou ao filtro."
                }
                Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
            }
        }
        items(filtered, key = { it.key }) { order ->
            OrderCard(order, onClick = { onOpen(order) })
        }
    }
}

@Composable
internal fun OrderCard(order: Order, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val highlighted = order.status == OrderStatus.READY || order.status == OrderStatus.ON_THE_WAY
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = scheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(order.reference, color = scheme.primary, style = MaterialTheme.typography.labelMedium)
                Surface(
                    color = if (highlighted) scheme.primary.copy(alpha = .16f) else scheme.onSurface.copy(alpha = .08f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        order.status.label.uppercase(),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        color = if (highlighted) scheme.primary else scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Text(
                "${order.draft.quantity} · ${order.draft.material}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            val route = order.origin?.let { "$it → ${order.draft.destination}" } ?: order.draft.destination
            Text(route, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Text(
                "${order.draft.type.label} · Prioridade ${order.draft.priority.label}".uppercase(),
                color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}
