package com.example.projeto_m3.ui.orders

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.projeto_m3.data.orders.CloudOrders
import com.example.projeto_m3.data.orders.DriverOption
import com.example.projeto_m3.data.orders.Order
import com.example.projeto_m3.data.orders.OrderPriority
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.TimeoutCancellationException

@Composable
internal fun PrepareOrderScreen(
    order: Order,
    cloud: CloudOrders,
    saving: Boolean,
    saveFailed: Boolean,
    modifier: Modifier,
    onSave: (String, String, OrderPriority) -> Unit
) {
    var origin by rememberSaveable(order.key) { mutableStateOf("") }
    var driverUid by rememberSaveable(order.key) { mutableStateOf<String?>(null) }
    var priority by rememberSaveable(order.key) { mutableStateOf(order.draft.priority) }
    var drivers by remember { mutableStateOf<List<DriverOption>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }

    LaunchedEffect(cloud, retry) {
        loading = true
        failed = false
        try {
            drivers = cloud.drivers()
        } catch (_: FirebaseFirestoreException) {
            failed = true
        } catch (_: TimeoutCancellationException) {
            failed = true
        } finally {
            loading = false
        }
    }

    Column(
        modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(order.reference, color = MaterialTheme.colorScheme.primary)
        Text(order.draft.material, style = MaterialTheme.typography.headlineSmall)
        Text("Destino · ${order.draft.destination}")
        OutlinedTextField(
            origin, { origin = it }, label = { Text("Origem da compra ou recolha") },
            enabled = !saving, singleLine = true, modifier = Modifier.fillMaxWidth(),
            isError = origin.trim().length > 240,
            supportingText = if (origin.trim().length > 240) ({ Text("Máximo de 240 caracteres.") }) else null
        )
        Text("Prioridade confirmada")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrderPriority.entries.forEach { option ->
                FilterChip(
                    selected = priority == option, onClick = { priority = option },
                    label = { Text(option.label) }, enabled = !saving
                )
            }
        }
        Text("Motorista")
        when {
            loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            failed -> {
                Text("Não foi possível carregar os motoristas.", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { retry++ }) { Text("Tentar novamente") }
            }
            drivers.isEmpty() -> Text("Ainda não há contas com o cargo Motorista.")
            else -> drivers.forEach { driver ->
                FilterChip(
                    selected = driverUid == driver.uid, onClick = { driverUid = driver.uid },
                    label = { Text(driver.name) }, enabled = !saving
                )
            }
        }
        if (saveFailed) {
            Text("Não foi possível preparar o pedido. Tenta novamente.", color = MaterialTheme.colorScheme.error)
        }
        val selectedDriver = drivers.firstOrNull { it.uid == driverUid }
        Button(
            onClick = { selectedDriver?.let { onSave(origin.trim(), it.uid, priority) } },
            enabled = !saving && !loading && !failed && origin.trim().length in 1..240 && selectedDriver != null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (saving) "A guardar…" else "Marcar pronto para recolha")
        }
    }
}
