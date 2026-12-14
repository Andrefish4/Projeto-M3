package com.example.projeto_m3

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.projeto_m3.data.auth.UserRole
import com.example.projeto_m3.data.auth.UserSession
import com.example.projeto_m3.navigation.AppNavigation
import com.example.projeto_m3.ui.profile.ProfilePreferences
import com.example.projeto_m3.ui.profile.ThemePreference
import com.example.projeto_m3.ui.theme.ProjetoM3Theme
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ProfileFlowTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun driverOpensMapAndProfileStoresSettingsForTheSignedInAccount() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val uid = "profile-test-${UUID.randomUUID()}"
        val preferences = ProfilePreferences(context)
        val settings = mutableStateOf(preferences.load(uid))
        val account = UserSession(uid, "driver@example.com", UserRole.fromClaim("driver"), "Rui Costa")
        try {
            compose.setContent {
                ProjetoM3Theme(darkTheme = settings.value.theme == ThemePreference.DARK, dynamicColor = false) {
                    AppNavigation(account, {}, settings.value) {
                        preferences.save(uid, it)
                        settings.value = it
                    }
                }
            }
            compose.onNodeWithText("Ainda não há um percurso para mostrar.").assertExists()
            compose.onNodeWithText("Perfil", useUnmergedTree = true).performClick()
            compose.onNodeWithText("Perfil e Definições").assertExists()
            compose.onNodeWithText("Rui Costa").assertExists()
            compose.onNodeWithText("Motorista").assertExists()
            compose.onNodeWithText("Claro", useUnmergedTree = true).performScrollTo().performClick()
            compose.onNodeWithContentDescription("Resumo diário").performScrollTo().performClick()
            compose.runOnIdle {
                val reopened = ProfilePreferences(context)
                assertEquals(ThemePreference.LIGHT, reopened.load(uid).theme)
                assertTrue(reopened.load(uid).dailySummary)
                assertEquals(ThemePreference.DARK, reopened.load("another-$uid").theme)
            }
        } finally {
            context.getSharedPreferences("profile_settings", 0).edit()
                .remove("$uid.theme")
                .remove("$uid.newOrders")
                .remove("$uid.statusChanges")
                .remove("$uid.dailySummary")
                .apply()
        }
    }
}
