package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val StickmanDarkColorScheme = darkColorScheme(
    primary = EzaPurple,
    onPrimary = TextWhite,
    primaryContainer = ShadowElevated,
    onPrimaryContainer = EzaPurpleBright,
    secondary = EzaMagentaRift,
    onSecondary = TextWhite,
    tertiary = EnergyCyan,
    onTertiary = VoidBlack,
    background = ShadowDeep,
    onBackground = TextWhite,
    surface = ShadowSurface,
    onSurface = TextWhite,
    surfaceVariant = ShadowElevated,
    onSurfaceVariant = TextMuted,
    outline = ShadowBorder,
    error = HpRed,
    onError = TextWhite
)

@Composable
fun StickmanRohTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StickmanDarkColorScheme,
        typography = AppTypography,
        content = content
    )
}
