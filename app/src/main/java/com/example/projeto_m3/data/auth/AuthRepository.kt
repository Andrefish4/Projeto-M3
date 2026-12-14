package com.example.projeto_m3.data.auth

import android.app.Application
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source

internal class AuthRepository(application: Application) {
    private val auth = if (FirebaseApp.getApps(application).any { it.name == FirebaseApp.DEFAULT_APP_NAME }) {
        FirebaseAuth.getInstance()
    } else {
        null
    }

    val isConfigured: Boolean get() = auth != null
    val isSignedIn: Boolean get() = auth?.currentUser != null

    fun loadSession(onLoaded: (UserSession) -> Unit) {
        val user = auth?.currentUser ?: return
        FirebaseFirestore.getInstance().collection("members").document(user.uid).get(Source.SERVER)
            .addOnCompleteListener { membership ->
                if (auth.currentUser?.uid == user.uid) {
                    val member = if (membership.isSuccessful) membership.result else null
                    onLoaded(
                        UserSession(
                            user.uid, user.email, UserRole.fromClaim(member?.getString("role")),
                            member?.getString("name") ?: user.displayName
                        )
                    )
                }
            }
    }

    fun signIn(email: String, password: String): Task<AuthResult> =
        checkNotNull(auth).signInWithEmailAndPassword(email, password)

    fun sendPasswordReset(email: String): Task<Void> =
        checkNotNull(auth).sendPasswordResetEmail(email)

    fun signOut() {
        auth?.signOut()
    }
}
