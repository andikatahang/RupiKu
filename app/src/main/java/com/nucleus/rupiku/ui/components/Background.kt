package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import android.os.Build
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors

/** Latar Background.svg: hitam dengan cahaya biru di atas. Blur hanya aktif di API 31+. */
@Composable
fun RupiKuBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(RupiKuColors.Ink)) {
        val blurred = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val glow = Modifier.fillMaxWidth().height(220.dp)
        Canvas(if (blurred) glow.blur(12.dp, BlurredEdgeTreatment.Unbounded) else glow) {
            // Koordinat asli SVG berlebar 412; diskalakan ke lebar layar.
            val s = size.width / 412f
            glowOval(RupiKuColors.GlowDeep, 206f, -100f, 326f, 250f, s, blurred)
            glowOval(RupiKuColors.GlowLight, 205.752f, -128f, 277.752f, 250f, s, blurred)
        }
        content()
    }
}

/** Elips SVG (pusat cx,cy; jari-jari rx,ry). Tanpa blur (API < 31), tepinya dilembutkan dengan gradien radial. */
private fun DrawScope.glowOval(color: Color, cx: Float, cy: Float, rx: Float, ry: Float, s: Float, blurred: Boolean) {
    val center = Offset(cx * s, cy * s)
    if (blurred) {
        drawOval(color, Offset((cx - rx) * s, (cy - ry) * s), Size(rx * 2 * s, ry * 2 * s))
        return
    }
    // Lingkaran bergradien diregangkan jadi elips; pudar mulai ~85% jari-jari (kira-kira sigma 12 pada SVG).
    scale(1f, ry / rx, pivot = center) {
        drawCircle(
            Brush.radialGradient(0f to color, 0.85f to color, 1f to color.copy(alpha = 0f), center = center, radius = (rx + 12f) * s),
            radius = (rx + 12f) * s,
            center = center,
        )
    }
}
