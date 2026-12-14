package com.example.projeto_m3.ui.auth

import android.app.Application
import android.util.Patterns
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.example.projeto_m3.R
import com.example.projeto_m3.data.auth.AuthRepository
import com.example.projeto_m3.data.auth.UserSession
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

internal data class LoginState(
    val isConfigured: Boolean,
    val isSignedIn: Boolean,
    val isLoading: Boolean = false,
    @param:StringRes val emailError: Int? = null,
    @param:StringRes val passwordError: Int? = null,
    @param:StringRes val feedback: Int? = null
)

internal class LoginViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AuthRepository(application)

    var state by mutableStateOf(LoginState(repository.isConfigured, repository.isSignedIn))
        private set

    var session by mutableStateOf<UserSession?>(null)
        private set

    init {
        repository.loadSession { session = it }
    }

    fun signIn(email: String, password: String) {
        if (!canSubmit()) return

        val address = email.trim()
        val emailError = validateEmail(address)
        val passwordError = R.string.login_password_required.takeIf { password.isEmpty() }
        state = state.copy(emailError = emailError, passwordError = passwordError, feedback = null)
        if (emailError != null || passwordError != null) return

        state = state.copy(isLoading = true)
        repository.signIn(address, password).addOnCompleteListener { result ->
            state = state.copy(
                isLoading = false,
                isSignedIn = repository.isSignedIn,
                feedback = when {
                    result.isSuccessful -> null
                    result.exception is FirebaseNetworkException -> R.string.login_network_error
                    else -> R.string.login_failed
                }
            )
            if (result.isSuccessful) repository.loadSession { session = it }
        }
    }

    fun recoverAccess(email: String) {
        if (!canSubmit()) return

        val address = email.trim()
        val emailError = validateEmail(address)
        state = state.copy(emailError = emailError, passwordError = null, feedback = null)
        if (emailError != null) return

        state = state.copy(isLoading = true)
        repository.sendPasswordReset(address).addOnCompleteListener { result ->
            state = state.copy(
                isLoading = false,
                feedback = when {
                    result.isSuccessful || result.exception is FirebaseAuthInvalidUserException ->
                        R.string.login_reset_sent
                    result.exception is FirebaseNetworkException -> R.string.login_network_error
                    else -> R.string.login_reset_failed
                }
            )
        }
    }

    fun clearEmailError() {
        state = state.copy(emailError = null, feedback = null)
    }

    fun clearPasswordError() {
        state = state.copy(passwordError = null, feedback = null)
    }

    fun signOut() {
        repository.signOut()
        session = null
        state = state.copy(isSignedIn = false)
    }

    private fun canSubmit() = state.isConfigured && !state.isLoading && !state.isSignedIn

    @StringRes
    private fun validateEmail(address: String): Int? = when {
        address.isEmpty() -> R.string.login_email_required
        !Patterns.EMAIL_ADDRESS.matcher(address).matches() -> R.string.login_email_invalid
        else -> null
    }
}
