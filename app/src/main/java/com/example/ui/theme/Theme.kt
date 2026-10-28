package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = SentinelCyan,
    onPrimary = SentinelBackground,
    primaryContainer = Color(0xFF00363D),
    onPrimaryContainer = SentinelCyan,
    secondary = SentinelBullGreen,
    onSecondary = SentinelBackground,
    secondaryContainer = Color(0xFF00391A),
    onSecondaryContainer = SentinelBullGreen,
    tertiary = SentinelGold,
    onTertiary = SentinelBackground,
    error = SentinelBearRed,
    background = SentinelBackground,
    onBackground = SentinelTextPrimary,
    surface = SentinelSurface,
    onSurface = SentinelTextPrimary,
    surfaceVariant = SentinelSurfaceVariant,
    onSurfaceVariant = SentinelTextSecondary,
    outline = SentinelBorder
  )

private val LightColorScheme = DarkColorScheme // Sentinel Lab is an intentional pro dark terminal

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true,
  dynamicColor: Boolean = false, // Preserve intentional cyber-financial branding
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme
  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
