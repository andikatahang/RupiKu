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
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors

/** Latar Background.svg: hitam dengan cahaya biru di atas. Blur hanya aktif di API 31+. */
@Composable
fun RupiKuBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(RupiKuColors.Ink)) {
        Canvas(Modifier.fillMaxWidth().height(220.dp).blur(12.dp, BlurredEdgeTreatment.Unbounded)) {
            // Koordinat asli SVG berlebar 412; diskalakan ke lebar layar.
            val s = size.width / 412f
            drawOval(RupiKuColors.GlowDeep, Offset((206f - 326f) * s, (-100f - 250f) * s), Size(652f * s, 500f * s))
            drawOval(RupiKuColors.GlowLight, Offset((205.752f - 277.752f) * s, (-128f - 250f) * s), Size(555.504f * s, 500f * s))
        }
        content()
    }
}
