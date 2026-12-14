package com.example.projeto_m3.ui.theme

import androidx.compose.ui.graphics.Color
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF47F20),
    onPrimary = Color(0xFF291203),
    background = Color(0xFF18191D),
    onBackground = Color(0xFFF5F3F3),
    surface = Color(0xFF24262D),
    onSurface = Color(0xFFF5F3F3),
    onSurfaceVariant = Color(0xFFACABB0)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFA64706),
    onPrimary = Color.White,
    background = Color(0xFFFAF8F6),
    onBackground = Color(0xFF201A17),
    surface = Color(0xFFF1ECE8),
    onSurface = Color(0xFF201A17),
    onSurfaceVariant = Color(0xFF5A514A)
)

@Composable
fun ProjetoM3Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
