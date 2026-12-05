package com.blackmodifier.ultimate.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class ModifierColors(
    val voidBlack: Color = Color(0xFF07070B),
    val surfaceDark: Color = Color(0xFF100E1B),
    val cardDark: Color = Color(0xFF161326),
    val neonPurple: Color = Color(0xFFA855F7),
    val neonBlue: Color = Color(0xFF00E5FF),
    val textPrimary: Color = Color(0xFFF3F4F6),
    val textSecondary: Color = Color(0xFF9CA3AF),
    val warning: Color = Color(0xFFF59E0B),
    val success: Color = Color(0xFF10B981),
    val danger: Color = Color(0xFFEF4444)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFA855F7),
    secondary = Color(0xFF00E5FF),
    background = Color(0xFF07070B),
    surface = Color(0xFF100E1B),
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onBackground = Color(0xFFF3F4F6),
    onSurface = Color(0xFFF3F4F6)
)

val LocalModifierColors = staticCompositionLocalOf { ModifierColors() }

@Composable
fun BlackModifierTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalModifierColors provides ModifierColors()) {
        MaterialTheme(colorScheme = DarkScheme, content = content)
    }
}

object BlackModifierTheme {
    val colors: ModifierColors
        @Composable get() = LocalModifierColors.current
}
