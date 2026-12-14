package com.example.projeto_m3.data.auth

internal enum class UserRole(val label: String) {
    WORKER("Trabalhador"), MANAGER("Gestor"), DRIVER("Motorista");

    companion object {
        fun fromClaim(claim: Any?): UserRole = when ((claim as? String)?.lowercase()) {
            "manager", "gestor" -> MANAGER
            "driver", "motorista" -> DRIVER
            else -> WORKER
        }
    }
}

internal data class UserSession(
    val uid: String,
    val email: String?,
    val role: UserRole,
    val displayName: String? = null
)
