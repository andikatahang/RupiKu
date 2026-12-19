package com.nucleus.rupiku.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors
import kotlinx.coroutines.launch

/**
 * Efek tekan elastis (Squishy Elastic Bounce) untuk semua tombol di RupiKu.
 * Menggunakan [Animatable] pada [PressInteraction] supaya tap cepat (<50ms) tetap menampilkan
 * efek memipih & memantul elastis, bukan hanya saat ditekan lama.
 */
fun Modifier.squishyPress(
    interactionSource: InteractionSource,
    isCircle: Boolean = false,
): Modifier = composed {
    val pressProgress = remember(interactionSource) { Animatable(0f) }

    LaunchedEffect(interactionSource) {
        var pressJob: kotlinx.coroutines.Job? = null
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    pressJob?.cancel()
                    pressJob = launch {
                        pressProgress.animateTo(1f, animationSpec = tween(durationMillis = 70))
                    }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    pressJob?.cancel()
                    pressJob = launch {
                        if (pressProgress.value < 0.72f) {
                            pressProgress.animateTo(0.88f, animationSpec = tween(durationMillis = 45))
                        }
                        pressProgress.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = 0.44f,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        )
                    }
                }
            }
        }
    }

    graphicsLayer {
        val p = pressProgress.value
        if (isCircle) {
            scaleX = 1f + 0.06f * p
            scaleY = 1f - 0.12f * p
        } else {
            scaleX = 1f - 0.03f * p
            scaleY = 1f - 0.09f * p
        }
        alpha = (1f - 0.08f * p.coerceIn(0f, 1f)).coerceIn(0.85f, 1f)
    }
}

/** Pintasan clickable tanpa ripple bawaan dengan efek [squishyPress] otomatis. */
fun Modifier.squishyClickable(
    enabled: Boolean = true,
    isCircle: Boolean = false,
    onClickLabel: String? = null,
    role: Role = Role.Button,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    this
        .squishyPress(interactionSource, isCircle = isCircle)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onClick = onClick,
        )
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
    val density = LocalDensity.current
    val pressProgress = remember(interactionSource) { Animatable(0f) }

    LaunchedEffect(interactionSource) {
        var pressJob: kotlinx.coroutines.Job? = null
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    pressJob?.cancel()
                    pressJob = launch {
                        pressProgress.animateTo(1f, animationSpec = tween(durationMillis = 70))
                    }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    pressJob?.cancel()
                    pressJob = launch {
                        if (pressProgress.value < 0.72f) {
                            pressProgress.animateTo(0.86f, animationSpec = tween(durationMillis = 45))
                        }
                        pressProgress.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = 0.50f,
                                stiffness = Spring.StiffnessMedium,
                            ),
                        )
                    }
                }
            }
        }
    }

    val selectedLift by animateDpAsState(
        targetValue = if (selected) (-2).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "card_tilt_selected_y",
    )
    val selectedElevation by animateDpAsState(
        targetValue = if (selected) 8.dp else 0.dp,
        animationSpec = tween(durationMillis = 180),
        label = "card_tilt_elevation",
    )

    graphicsLayer {
        val p = pressProgress.value.coerceAtLeast(0f)
        val s = 1f - 0.08f * pressProgress.value
        scaleX = s
        scaleY = s
        val pressDropPx = with(density) { (2.dp * p).toPx() }
        val liftPx = with(density) { selectedLift.toPx() } * (1f - p.coerceIn(0f, 1f))
        translationY = pressDropPx + liftPx
        shadowElevation = with(density) { selectedElevation.toPx() } * (1f - p.coerceIn(0f, 1f))
        this.shape = shape
        clip = false
        ambientShadowColor = RupiKuColors.InkStatic.copy(alpha = 0.22f)
        spotShadowColor = RupiKuColors.InkStatic.copy(alpha = 0.26f)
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
