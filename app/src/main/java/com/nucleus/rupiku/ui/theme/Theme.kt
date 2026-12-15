package com.nucleus.rupiku.ui.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode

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

private object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        object : Modifier.Node(), DrawModifierNode {
            override fun ContentDrawScope.draw() = drawContent()
        }

    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = 0
}

/** RupiKu hanya punya satu tema (latar gelap + lembar putih), tanpa efek ripple saat tombol ditekan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RupiKuTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = RupiKuColorScheme, typography = RupiKuTypography) {
        CompositionLocalProvider(
            LocalIndication provides NoIndication,
            LocalRippleConfiguration provides null,
            content = content,
        )
    }
}
