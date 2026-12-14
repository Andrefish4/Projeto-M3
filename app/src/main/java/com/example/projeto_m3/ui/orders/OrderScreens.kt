package com.example.projeto_m3.ui.orders

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.projeto_m3.data.orders.Order
import com.example.projeto_m3.data.orders.OrderDraft
import com.example.projeto_m3.data.orders.OrderPriority
import com.example.projeto_m3.data.orders.OrderStatus
import com.example.projeto_m3.data.orders.OrderType

@Composable
internal fun NewOrderScreen(
    saving: Boolean,
    saveFailed: Boolean,
    onSave: (OrderDraft) -> Unit,
    modifier: Modifier = Modifier
) {
    var material by rememberSaveable { mutableStateOf("") }
    var quantity by rememberSaveable { mutableStateOf("") }
    var destination by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(OrderType.PURCHASE) }
    var priority by rememberSaveable { mutableStateOf(OrderPriority.NORMAL) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val withinLimits = material.trim().length <= 200 && quantity.trim().length <= 80 &&
        destination.trim().length <= 240 && notes.trim().length <= 2000

    Column(
        modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Tipo de pedido", style = MaterialTheme.typography.labelLarge)
        ChoiceRow(OrderType.entries, type, OrderType::label, saving) { type = it }
        OrderField("Material", material, { material = it }, submitted && material.isBlank(), saving)
        OrderField("Quantidade e unidade", quantity, { quantity = it }, submitted && quantity.isBlank(), saving)
        OrderField("Destino da entrega", destination, { destination = it }, submitted && destination.isBlank(), saving)
        Text("Prioridade pretendida", style = MaterialTheme.typography.labelLarge)
        ChoiceRow(OrderPriority.entries, priority, OrderPriority::label, saving) { priority = it }
        OrderField("Observações (opcional)", notes, { notes = it }, false, saving, singleLine = false)
        if (submitted && !withinLimits) {
            Text(
                "Limites de caracteres: material 200, quantidade 80, destino 240 e observações 2000.",
                color = MaterialTheme.colorScheme.error
            )
        }
        if (saveFailed) {
            Text("Não foi possível guardar o pedido. Tenta novamente.", color = MaterialTheme.colorScheme.error)
        }
        Button(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            enabled = !saving,
            shape = RoundedCornerShape(14.dp),
            onClick = {
                submitted = true
                if (withinLimits && material.isNotBlank() && quantity.isNotBlank() && destination.isNotBlank()) {
                    onSave(OrderDraft(material.trim(), quantity.trim(), destination.trim(), type, priority, notes.trim()))
                }
            }
        ) {
            Text(if (saving) "A guardar…" else "Criar pedido")
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun OrderField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    error: Boolean,
    saving: Boolean,
    singleLine: Boolean = true
) {
    TextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        enabled = !saving,
        isError = error,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        supportingText = if (error) {
            { Text("Preenche este campo.", Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        } else null,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedIndicatorColor = Color.Transparent
        )
    )
}

@Composable
private fun <T> ChoiceRow(options: List<T>, selected: T, label: (T) -> String, saving: Boolean, onChoose: (T) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = selected == option,
                onClick = { onChoose(option) },
                enabled = !saving,
                label = { Text(label(option)) }
            )
        }
    }
}

@Composable
internal fun OrderDetailsScreen(
    order: Order,
    modifier: Modifier = Modifier,
    onPrepare: (() -> Unit)? = null,
    onAdvance: ((OrderStatus) -> Unit)? = null,
    saving: Boolean = false,
    saveFailed: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(order.reference, color = scheme.primary, style = MaterialTheme.typography.labelLarge)
        if (order.cloudId == null) {
            Text("Pedido guardado apenas neste dispositivo.", color = scheme.onSurfaceVariant)
        }
        Text(order.draft.material, style = MaterialTheme.typography.headlineSmall)
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quantidade · ${order.draft.quantity}")
                order.origin?.let { Text("Origem · $it") }
                Text("Destino · ${order.draft.destination}")
                order.confirmedPriority?.let { Text("Prioridade confirmada · ${it.label}") }
                Text("Tipo · ${order.draft.type.label}")
                Text("Prioridade pretendida · ${order.draft.priority.label}")
                if (order.draft.notes.isNotEmpty()) {
                    Text("Observações", style = MaterialTheme.typography.labelLarge)
                    Text(order.draft.notes)
                }
            }
        }
        Text("Progresso", style = MaterialTheme.typography.titleMedium)
        val milestones = if (order.status == OrderStatus.CANCELLED) {
            listOf(OrderStatus.PENDING, OrderStatus.CANCELLED)
        } else {
            OrderStatus.entries.filter { it != OrderStatus.CANCELLED }
        }
        milestones.forEach { step ->
            val reached = step.ordinal <= order.status.ordinal
            val label = if (step == OrderStatus.PENDING) "Pendente · Aguarda gestor" else step.label
            Text(
                "●  $label",
                color = if (reached) scheme.primary else scheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (onPrepare != null) {
            Button(onClick = onPrepare, enabled = !saving, modifier = Modifier.fillMaxWidth()) { Text("Preparar pedido") }
        }
        val next = when (order.status) {
            OrderStatus.READY -> OrderStatus.ON_THE_WAY to "Iniciar recolha"
            OrderStatus.ON_THE_WAY -> OrderStatus.PICKED_UP to "Confirmar recolha"
            OrderStatus.PICKED_UP -> OrderStatus.DELIVERED to "Confirmar entrega"
            else -> null
        }
        if (next != null && onAdvance != null) {
            Button(onClick = { onAdvance(next.first) }, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
                Text(if (saving) "A guardar…" else next.second)
            }
        }
        if (saveFailed) {
            Text("Não foi possível guardar a alteração. Tenta novamente.", color = scheme.error)
        }
    }
}

@Composable
internal fun OrderCreatedScreen(order: Order, onDetails: () -> Unit, onList: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("✓", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
        Text("Pedido criado com sucesso", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(order.reference, color = MaterialTheme.colorScheme.primary)
        Text("O pedido fica pendente até ser preparado pelo gestor.", textAlign = TextAlign.Center)
        Button(onClick = onDetails, modifier = Modifier.fillMaxWidth()) { Text("Ver detalhes") }
        TextButton(onClick = onList) { Text("Voltar aos pedidos") }
    }
}
