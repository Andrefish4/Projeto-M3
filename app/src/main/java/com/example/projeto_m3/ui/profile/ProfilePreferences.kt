package com.example.projeto_m3.ui.profile

import android.content.Context

internal enum class ThemePreference(val label: String) {
    LIGHT("Claro"), DARK("Escuro"), SYSTEM("Sistema")
}

internal data class ProfileSettings(
    val theme: ThemePreference = ThemePreference.DARK,
    val newOrders: Boolean = true,
    val statusChanges: Boolean = true,
    val dailySummary: Boolean = false
)

internal class ProfilePreferences(context: Context) {
    private val preferences = context.getSharedPreferences("profile_settings", Context.MODE_PRIVATE)

    fun load(uid: String): ProfileSettings {
        val theme = preferences.getString("$uid.theme", null)
        return ProfileSettings(
            theme = ThemePreference.entries.firstOrNull { it.name == theme } ?: ThemePreference.DARK,
            newOrders = preferences.getBoolean("$uid.newOrders", true),
            statusChanges = preferences.getBoolean("$uid.statusChanges", true),
            dailySummary = preferences.getBoolean("$uid.dailySummary", false)
        )
    }

    fun save(uid: String, settings: ProfileSettings) {
        preferences.edit()
            .putString("$uid.theme", settings.theme.name)
            .putBoolean("$uid.newOrders", settings.newOrders)
            .putBoolean("$uid.statusChanges", settings.statusChanges)
            .putBoolean("$uid.dailySummary", settings.dailySummary)
            .apply()
    }
}
