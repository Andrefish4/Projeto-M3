package com.example.projeto_m3

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.projeto_m3.navigation.AppNavigation
import com.example.projeto_m3.data.orders.CloudOrders
import com.example.projeto_m3.ui.auth.LoginScreen
import com.example.projeto_m3.ui.auth.LoginViewModel
import com.example.projeto_m3.ui.profile.ProfilePreferences
import com.example.projeto_m3.ui.profile.ProfileSettings
import com.example.projeto_m3.ui.profile.ThemePreference
import com.example.projeto_m3.ui.theme.ProjetoM3Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val viewModel = ViewModelProvider(this)[LoginViewModel::class.java]
        val profilePreferences = ProfilePreferences(applicationContext)
        setContent {
            val session = viewModel.session
            var settings by remember(session?.uid) {
                mutableStateOf(session?.let { profilePreferences.load(it.uid) } ?: ProfileSettings())
            }
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (settings.theme) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                ThemePreference.SYSTEM -> systemDark
            }
            SideEffect {
                val style = if (darkTheme) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            ProjetoM3Theme(darkTheme = darkTheme, dynamicColor = false) {
                when {
                    session != null -> key(session.uid) {
                        val cloud = remember(session) { CloudOrders(session) }
                        AppNavigation(session, viewModel::signOut, settings, cloud) {
                            profilePreferences.save(session.uid, it)
                            settings = it
                        }
                    }
                    viewModel.state.isSignedIn -> Surface(Modifier.fillMaxSize()) {
                        Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    }
                    else -> LoginScreen(
                        state = viewModel.state,
                        onSignIn = viewModel::signIn,
                        onRecoverAccess = viewModel::recoverAccess,
                        onEditEmail = viewModel::clearEmailError,
                        onEditPassword = viewModel::clearPasswordError
                    )
                }
            }
        }
    }
}
