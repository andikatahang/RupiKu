package com.nucleus.rupiku.ui.theme

import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.platform.LocalView

private object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        object : Modifier.Node(), DrawModifierNode {
            override fun ContentDrawScope.draw() = drawContent()
        }

    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = 0
}

/** Tema RupiKu (mendukung mode Sistem, Terang, dan Gelap via [RupiKuThemeState]), tanpa efek ripple saat tombol ditekan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RupiKuTheme(content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    if (RupiKuThemeState.systemInDark != systemDark) {
        RupiKuThemeState.systemInDark = systemDark
    }
    val isDark = RupiKuThemeState.isDark

    // Sinkronkan warna ikon status bar & navigation bar sistem dengan tema aktif (termasuk mode Sistem).
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? ComponentActivity ?: return@SideEffect
            activity.enableEdgeToEdge(
                statusBarStyle = if (isDark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                },
                navigationBarStyle = if (isDark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                },
            )
        }
    }
    val colorScheme = if (isDark) {
        darkColorScheme(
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
    } else {
        lightColorScheme(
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
    }

    MaterialTheme(colorScheme = colorScheme, typography = RupiKuTypography) {
        CompositionLocalProvider(
            LocalIndication provides NoIndication,
            LocalRippleConfiguration provides null,
            LocalContentColor provides if (isDark) RupiKuColors.Ink else LocalContentColor.current,
            content = content,
        )
    }
}
