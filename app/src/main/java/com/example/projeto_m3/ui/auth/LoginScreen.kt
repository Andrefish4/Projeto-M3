package com.example.projeto_m3.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.unit.dp
import com.example.projeto_m3.R

private val LoginShape = RoundedCornerShape(14.dp)

@Composable
internal fun LoginScreen(
    state: LoginState,
    onSignIn: (String, String) -> Unit,
    onRecoverAccess: (String) -> Unit,
    onEditEmail: () -> Unit,
    onEditPassword: () -> Unit
) {
    Scaffold { insets ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(insets).imePadding()) {
            val contentHeight = maxHeight
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .heightIn(min = contentHeight).padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(60.dp))
                LoginBrand()
                Spacer(Modifier.height(56.dp))

                Column(Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                    LoginForm(state, onSignIn, onRecoverAccess, onEditEmail, onEditPassword)
                }

                Spacer(Modifier.height(28.dp))
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.login_footer, "1.0"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(44.dp))
            }
        }
    }
}

@Composable
private fun LoginBrand() {
    Box(
        modifier = Modifier.size(66.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(R.drawable.login_box), contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
    }
    Spacer(Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.login_brand),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.login_tagline),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.LoginForm(
    state: LoginState,
    onSignIn: (String, String) -> Unit,
    onRecoverAccess: (String) -> Unit,
    onEditEmail: () -> Unit,
    onEditPassword: () -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    val emailLabel = stringResource(R.string.login_email)
    val passwordLabel = stringResource(R.string.login_password)
    val focus = LocalFocusManager.current
    val canSubmit = state.isConfigured && !state.isLoading
    val submit = {
        focus.clearFocus()
        onSignIn(email, password)
    }
    val colors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        errorContainerColor = MaterialTheme.colorScheme.surface,
        focusedIndicatorColor = MaterialTheme.colorScheme.primary,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(stringResource(R.string.login_email))
        TextField(
            value = email,
            onValueChange = {
                email = it
                onEditEmail()
            },
            leadingIcon = { Icon(painterResource(R.drawable.login_email), null) },
            placeholder = { Text(stringResource(R.string.login_email_hint)) },
            singleLine = true,
            enabled = !state.isLoading,
            isError = state.emailError != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }),
            shape = LoginShape,
            colors = colors,
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = emailLabel
            }
        )
        FieldError(state.emailError)
        Spacer(Modifier.height(2.dp))
        FieldLabel(stringResource(R.string.login_password))
        TextField(
            value = password,
            onValueChange = {
                password = it
                onEditPassword()
            },
            leadingIcon = { Icon(painterResource(R.drawable.login_lock), null) },
            placeholder = { Text(stringResource(R.string.login_password_hint)) },
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        painterResource(if (showPassword) R.drawable.login_eye_off else R.drawable.login_eye),
                        stringResource(if (showPassword) R.string.login_hide else R.string.login_show)
                    )
                }
            },
            singleLine = true,
            enabled = !state.isLoading,
            isError = state.passwordError != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (canSubmit) submit() }),
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            shape = LoginShape,
            colors = colors,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = passwordLabel }
        )
        FieldError(state.passwordError)
    }

    TextButton(
        onClick = {
            focus.clearFocus()
            onRecoverAccess(email)
        },
        enabled = canSubmit,
        modifier = Modifier.align(Alignment.End),
        contentPadding = PaddingValues(horizontal = 8.dp)
    ) {
        Text(stringResource(R.string.login_recover))
    }

    Button(
        onClick = submit,
        enabled = canSubmit,
        shape = LoginShape,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    ) {
        Text(stringResource(R.string.login_submit))
    }

    if (state.isLoading) {
        LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 10.dp))
    }
    val feedback = if (state.isConfigured) state.feedback else R.string.login_firebase_missing
    if (feedback != null) {
        Text(
            text = stringResource(feedback),
            color = if (feedback == R.string.login_reset_sent) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
}

@Composable
private fun FieldError(message: Int?) {
    if (message != null) {
        Text(
            text = stringResource(message),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
}
