package com.nucleus.rupiku.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val RupiKuColorScheme = lightColorScheme(
    primary = RupiKuColors.Ink,
    onPrimary = RupiKuColors.White,
    background = RupiKuColors.White,
    onBackground = RupiKuColors.HeaderText,
    surface = RupiKuColors.White,
    onSurface = RupiKuColors.Ink,
    surfaceContainerLow = RupiKuColors.White,
    onSurfaceVariant = RupiKuColors.Secondary,
    outline = RupiKuColors.Line,
    error = RupiKuColors.Error,
)

/** RupiKu hanya punya satu tema (latar gelap + lembar putih), jadi tidak ada varian dark/dynamic. */
@Composable
fun RupiKuTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = RupiKuColorScheme, typography = RupiKuTypography, content = content)
}
