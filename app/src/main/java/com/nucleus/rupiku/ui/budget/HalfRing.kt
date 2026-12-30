package com.nucleus.rupiku.ui.budget

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val GAUGE_SEGMENTS = 25
private val DefaultHalfRingWidth = 260.dp
private val DefaultHalfRingHeight = 132.dp

/** Indikator Segmented Gauge 180° (25 bilah radial adaptif warna status) dengan konten di tengah bawah busur. */
@Composable
fun HalfRing(
    fraction: Float,
    modifier: Modifier = Modifier,
    activeColor: Color = RupiKuColors.BlueLight,
    content: @Composable BoxScope.() -> Unit,
) {
    val clamped = if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "segmented_gauge_fill",
    )
    val trackColor = RupiKuColors.GlassTrack

    Box(
        modifier.defaultMinSize(minWidth = DefaultHalfRingWidth, minHeight = DefaultHalfRingHeight),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val outerR = minOf(size.width * 0.44f, size.height - 14.dp.toPx()).coerceAtLeast(1f)
            val tickLen = 20.dp.toPx().coerceAtMost(outerR * 0.24f)
            val innerR = outerR - tickLen
            val cx = size.width / 2f
            val cy = size.height - 10.dp.toPx()
            val filledCount = (animated * GAUGE_SEGMENTS).roundToInt()

            for (i in 0 until GAUGE_SEGMENTS) {
                val angleDeg = 180.0 + (i.toDouble() / (GAUGE_SEGMENTS - 1)) * 180.0
                val rad = angleDeg * PI / 180.0
                val start = Offset(
                    x = cx + (innerR * cos(rad)).toFloat(),
                    y = cy + (innerR * sin(rad)).toFloat(),
                )
                val end = Offset(
                    x = cx + (outerR * cos(rad)).toFloat(),
                    y = cy + (outerR * sin(rad)).toFloat(),
                )
                val isOn = i < filledCount
                drawLine(
                    color = if (isOn) activeColor else trackColor,
                    start = start,
                    end = end,
                    strokeWidth = if (isOn) 5.dp.toPx() else 4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        Box(
            Modifier.padding(bottom = RupiKuTokens.Space.Xs),
            contentAlignment = Alignment.BottomCenter,
            content = content,
        )
    }
}
