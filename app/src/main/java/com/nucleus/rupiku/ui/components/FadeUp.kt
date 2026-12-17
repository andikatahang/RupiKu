package com.nucleus.rupiku.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val DEFAULT_STAGGER_MS = 50L
private val StaggerBloomEasing = CubicBezierEasing(0.22f, 1.16f, 0.36f, 1f)

/**
 * Efek Stagger Fade-Up + Micro Scale (Opsi 2, jeda 50ms per item):
 * setiap baris/kartu data muncul beruntun dengan jeda 50ms, meluncur naik 18dp,
 * memekar halus (scale 0.94 → 1.0), dan fade-in saat masuk ke area layar.
 */
fun Modifier.fadeUpReveal(
    index: Int = 0,
    offsetY: Dp = 18.dp,
    initialScale: Float = 0.94f,
    durationMillis: Int = 350,
    staggerMillis: Long = DEFAULT_STAGGER_MS,
): Modifier = composed {
    if (LocalInspectionMode.current) return@composed this

    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val offsetPx = with(density) { offsetY.toPx() }
    val mountedAt = remember { SystemClock.uptimeMillis() }
    var inView by remember { mutableStateOf(false) }
    val motion = remember { Animatable(0f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(inView) {
        if (inView && alphaAnim.value == 0f) {
            val isInitialPass = SystemClock.uptimeMillis() - mountedAt < 300L
            val stagger = if (isInitialPass) (index.coerceIn(0, 12)) * staggerMillis else 0L
            if (stagger > 0L) delay(stagger)
            launch {
                alphaAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = (durationMillis * 0.74f).toInt().coerceAtLeast(180), easing = FastOutSlowInEasing),
                )
            }
            motion.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMillis, easing = StaggerBloomEasing),
            )
        }
    }

    this
        .onGloballyPositioned { coords ->
            if (!inView && coords.isAttached) {
                if (coords.positionInWindow().y <= screenHeightPx * 1.05f) {
                    inView = true
                }
            }
        }
        .graphicsLayer {
            val m = motion.value
            val scale = initialScale + (1f - initialScale) * m
            alpha = alphaAnim.value
            translationY = (1f - m) * offsetPx
            scaleX = scale
            scaleY = scale
        }
}
