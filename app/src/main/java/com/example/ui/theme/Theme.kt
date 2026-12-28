package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val StickmanDarkColorScheme = darkColorScheme(
    primary = GoldCoin,
    onPrimary = VoidBlack,
    primaryContainer = ShadowElevated,
    onPrimaryContainer = PrimaryYellowBright,
    secondary = EzaPurple,
    onSecondary = TextWhite,
    tertiary = EzaPurpleBright,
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
