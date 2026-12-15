package com.nucleus.rupiku.ui.budget

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val HalfRingStroke = 16.dp
private val DefaultHalfRingWidth = 224.dp
private val DefaultHalfRingHeight = 124.dp

/** Indikator busur setengah lingkaran (FR-027) dengan konten di tengah bawah busur. */
@Composable
fun HalfRing(
    fraction: Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val clamped = if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)
    val sweep by animateFloatAsState(clamped * 180f, label = "half_ring_sweep")

    Box(
        modifier.defaultMinSize(minWidth = DefaultHalfRingWidth, minHeight = DefaultHalfRingHeight),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val strokePx = HalfRingStroke.toPx()
            val arcDiameter = minOf(size.width - strokePx, (size.height - strokePx) * 2f).coerceAtLeast(0f)
            val left = (size.width - arcDiameter) / 2f
            val top = size.height - strokePx / 2f - arcDiameter / 2f
            val arcSize = Size(arcDiameter, arcDiameter)
            val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)

            drawArc(
                color = Color.White.copy(alpha = 0.15f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(left, top),
                size = arcSize,
                style = stroke,
            )
            if (sweep > 0f) {
                drawArc(
                    color = RupiKuColors.White,
                    startAngle = 180f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(left, top),
                    size = arcSize,
                    style = stroke,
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
