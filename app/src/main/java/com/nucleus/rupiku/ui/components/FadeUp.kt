package com.nucleus.rupiku.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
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

/**
 * Efek scroll Fade Up: item muncul dengan fade-in (alpha 0 → 1) dan meluncur naik halus
 * saat masuk ke area layar (viewport), baik di LazyColumn maupun Column yang di-scroll.
 */
fun Modifier.fadeUpReveal(
    index: Int = 0,
    offsetY: Dp = 20.dp,
    durationMillis: Int = 300,
): Modifier = composed {
    if (LocalInspectionMode.current) return@composed this

    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val offsetPx = with(density) { offsetY.toPx() }
    val mountedAt = remember { SystemClock.uptimeMillis() }
    var inView by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(inView) {
        if (inView && progress.value == 0f) {
            val isInitialPass = SystemClock.uptimeMillis() - mountedAt < 180L
            val stagger = if (isInitialPass) (index.coerceIn(0, 6)) * 35L else 0L
            if (stagger > 0L) delay(stagger)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            )
        }
    }

    this
        .onGloballyPositioned { coords ->
            if (!inView && coords.isAttached) {
                if (coords.positionInWindow().y <= screenHeightPx * 1.02f) {
                    inView = true
                }
            }
        }
        .graphicsLayer {
            val p = progress.value
            alpha = p
            translationY = (1f - p) * offsetPx
        }
}
