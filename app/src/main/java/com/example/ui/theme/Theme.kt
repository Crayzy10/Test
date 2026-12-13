package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val XianxiaColorScheme = darkColorScheme(
    primary = SpiritCyan,
    onPrimary = ObsidianBg,
    secondary = ImmortalGold,
    onSecondary = ObsidianBg,
    tertiary = DemonViolet,
    onTertiary = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianPanel,
    onSurfaceVariant = TextSecondary,
    error = HpRed,
    onError = TextPrimary,
    outline = ObsidianPanelBorder,
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = XianxiaColorScheme,
        typography = Typography,
        content = content,
    )
}
