package com.nucleus.rupiku.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors

/**
 * Efek tekan elastis (Squishy Elastic Bounce) untuk semua tombol di RupiKu.
 * Tombol lebar memipih lembut (0.97×0.91); tombol bulat sedikit melebar-memipih (1.06×0.88)
 * lalu memantul elastis saat dilepas.
 */
fun Modifier.squishyPress(
    interactionSource: InteractionSource,
    isCircle: Boolean = false,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val pressSpec = tween<Float>(durationMillis = 80)
    val releaseSpec = spring<Float>(dampingRatio = 0.46f, stiffness = Spring.StiffnessMediumLow)

    val scaleX by animateFloatAsState(
        targetValue = when {
            pressed && isCircle -> 1.06f
            pressed -> 0.97f
            else -> 1f
        },
        animationSpec = if (pressed) pressSpec else releaseSpec,
        label = "squishy_scale_x",
    )
    val scaleY by animateFloatAsState(
        targetValue = when {
            pressed && isCircle -> 0.88f
            pressed -> 0.91f
            else -> 1f
        },
        animationSpec = if (pressed) pressSpec else releaseSpec,
        label = "squishy_scale_y",
    )
    val alpha by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = if (pressed) 75 else 150),
        label = "squishy_alpha",
    )

    graphicsLayer {
        this.scaleX = scaleX
        this.scaleY = scaleY
        this.alpha = alpha
    }
}

/**
 * Efek tekan & pilih kartu (Micro-Tilt & Soft Lift) untuk tile kategori, penyedia aset, dan kartu pilihan serupa.
 * Saat ditekan kartu turun lembut (0.92×, +2dp); saat terpilih kartu terangkat (-2dp) dengan bayangan lembut.
 */
fun Modifier.tiltLiftCard(
    interactionSource: InteractionSource,
    selected: Boolean,
    shape: Shape,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val density = LocalDensity.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = if (pressed) tween(80) else spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
        label = "card_tilt_scale",
    )
    val translateY by animateDpAsState(
        targetValue = when {
            pressed -> 2.dp
            selected -> (-2).dp
            else -> 0.dp
        },
        animationSpec = if (pressed) tween(80) else spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "card_tilt_y",
    )
    val elevation by animateDpAsState(
        targetValue = if (selected && !pressed) 8.dp else 0.dp,
        animationSpec = tween(durationMillis = 180),
        label = "card_tilt_elevation",
    )

    graphicsLayer {
        this.scaleX = scale
        this.scaleY = scale
        this.translationY = with(density) { translateY.toPx() }
        this.shadowElevation = with(density) { elevation.toPx() }
        this.shape = shape
        this.clip = false
        this.ambientShadowColor = RupiKuColors.Ink.copy(alpha = 0.22f)
        this.spotShadowColor = RupiKuColors.Ink.copy(alpha = 0.26f)
    }
}

/** Animasi ikon di dalam kartu pilihan: sedikit membesar & miring ceria (-5°) saat terpilih. */
fun Modifier.tiltLiftIcon(
    selected: Boolean,
    pressed: Boolean = false,
): Modifier = composed {
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.92f
            selected -> 1.10f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMedium),
        label = "card_icon_scale",
    )
    val rotation by animateFloatAsState(
        targetValue = if (selected && !pressed) -5f else 0f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium),
        label = "card_icon_rotation",
    )
    graphicsLayer {
        this.scaleX = scale
        this.scaleY = scale
        this.rotationZ = rotation
    }
}
