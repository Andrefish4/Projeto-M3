package com.example.projeto_m3.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.projeto_m3.R
import com.example.projeto_m3.data.auth.UserSession

@Composable
internal fun ProfileScreen(
    session: UserSession,
    settings: ProfileSettings,
    onSettingsChange: (ProfileSettings) -> Unit,
    onHistory: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    var showAccount by rememberSaveable { mutableStateOf(false) }
    val name = session.displayName?.takeIf { it.isNotBlank() }
        ?: session.email ?: session.role.label
    val initials = if (session.displayName.isNullOrBlank()) {
        name.substringBefore('@').take(2).uppercase()
    } else {
        val words = name.trim().split(Regex("\\s+"))
        (words.first().take(1) + if (words.size > 1) words.last().take(1) else "").uppercase()
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(62.dp).background(scheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(initials, color = scheme.onPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(name, style = MaterialTheme.typography.titleLarge)
                Text(session.role.label, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Column {
            ProfileHeading("Notificações")
            NotificationSetting("Novos pedidos", settings.newOrders) {
                onSettingsChange(settings.copy(newOrders = it))
            }
            NotificationSetting("Alterações de estado", settings.statusChanges) {
                onSettingsChange(settings.copy(statusChanges = it))
            }
            NotificationSetting("Resumo diário", settings.dailySummary) {
                onSettingsChange(settings.copy(dailySummary = it))
            }
            Text(
                "Preferências guardadas neste dispositivo. O envio de notificações ainda está por ativar.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileHeading("Aparência")
            Text("Tema da aplicação", style = MaterialTheme.typography.bodyMedium)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(scheme.surface).selectableGroup().padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ThemePreference.entries.forEach { option ->
                    val selected = settings.theme == option
                    Box(
                        Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (selected) scheme.primary else scheme.surface)
                            .selectable(selected, role = Role.RadioButton) {
                                onSettingsChange(settings.copy(theme = option))
                            }.padding(horizontal = 4.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            option.label,
                            color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        Column {
            ProfileHeading("Conta")
            ProfileAction("Dados pessoais", R.drawable.nav_profile) { showAccount = true }
            ProfileAction("Histórico", R.drawable.nav_orders, onHistory)
            TextButton(onClick = onSignOut, contentPadding = PaddingValues(horizontal = 0.dp)) {
                Text("Terminar sessão", color = scheme.error)
            }
        }
    }

    if (showAccount) {
        AlertDialog(
            onDismissRequest = { showAccount = false },
            title = { Text("Dados pessoais") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    session.displayName?.takeIf { it.isNotBlank() }?.let { Text(it) }
                    session.email?.let { Text(it) }
                    Text(session.role.label)
                }
            },
            confirmButton = { TextButton(onClick = { showAccount = false }) { Text("Fechar") } }
        )
    }
}

@Composable
private fun ProfileHeading(label: String) {
    Text(
        label.uppercase(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelSmall
    )
}

@Composable
private fun NotificationSetting(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked,
            onChange,
            modifier = Modifier.padding(start = 12.dp).semantics { contentDescription = label }
        )
    }
}

@Composable
private fun ProfileAction(label: String, icon: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label)
    }
}
