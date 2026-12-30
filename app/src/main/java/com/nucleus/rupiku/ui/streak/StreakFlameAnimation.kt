package com.nucleus.rupiku.ui.streak

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Tingkatan warna api streak RupiKu:
 * - Hari 1–7: Kuning
 * - Hari 8–30: Orange
 * - Hari 30++: Ungu
 */
enum class StreakFlameTier(
    val label: String,
    val rangeLabel: String,
    val shortRange: String,
    val accentLight: Color,
    val accentDark: Color,
    val pillBgLight: Color,
    val pillTextLight: Color,
    val pillBgDark: Color,
    val pillTextDark: Color,
    val barStart: Color,
    val barEnd: Color,
    val glowColor: Color,
    val outerBase: Color,
    val outerMid: Color,
    val midBase: Color,
    val midTop: Color,
    val coreColor: Color,
    val sparkleColor: Color,
    val intensity: Float,
    val extraTall: Float,
) {
    YELLOW(
        label = "Api Kuning",
        rangeLabel = "Hari 1–7",
        shortRange = "1–7 hr",
        accentLight = Color(0xFFD99300),
        accentDark = Color(0xFFF9C23C),
        pillBgLight = Color(0x47F9C23C),
        pillTextLight = Color(0xFF8A5200),
        pillBgDark = Color(0x38F9C23C),
        pillTextDark = Color(0xFFFFE066),
        barStart = Color(0xFFF9C23C),
        barEnd = Color(0xFFFFE047),
        glowColor = Color(0xFFFFCE30),
        outerBase = Color(0xFFF4AE0E),
        outerMid = Color(0xFFFFE034),
        midBase = Color(0xFFFFDC2C),
        midTop = Color(0xFFFFF480),
        coreColor = Color(0xFFFFFAC0),
        sparkleColor = Color(0xFFFFF482),
        intensity = 0.90f,
        extraTall = 0.98f,
    ),
    ORANGE(
        label = "Api Orange",
        rangeLabel = "Hari 8–30",
        shortRange = "8–30 hr",
        accentLight = Color(0xFFE0440C),
        accentDark = Color(0xFFFF8A2B),
        pillBgLight = Color(0x33FF7E24),
        pillTextLight = Color(0xFFA83800),
        pillBgDark = Color(0x3DFF7E24),
        pillTextDark = Color(0xFFFFB066),
        barStart = Color(0xFFFF6B00),
        barEnd = Color(0xFFFFB32B),
        glowColor = Color(0xFFFF7018),
        outerBase = Color(0xFFE0440C),
        outerMid = Color(0xFFFF8016),
        midBase = Color(0xFFFF9218),
        midTop = Color(0xFFFFCC3E),
        coreColor = Color(0xFFFFE470),
        sparkleColor = Color(0xFFFFC456),
        intensity = 1.12f,
        extraTall = 1.03f,
    ),
    PURPLE(
        label = "Api Ungu",
        rangeLabel = "Hari 30++",
        shortRange = "30++ hr",
        accentLight = Color(0xFF7C2AE8),
        accentDark = Color(0xFFC982FF),
        pillBgLight = Color(0x298A2BE2),
        pillTextLight = Color(0xFF5C16C4),
        pillBgDark = Color(0x42B65CFF),
        pillTextDark = Color(0xFFE5B8FF),
        barStart = Color(0xFF6D22D9),
        barEnd = Color(0xFFD46BFF),
        glowColor = Color(0xFFA840FF),
        outerBase = Color(0xFF5C16C4),
        outerMid = Color(0xFFA43AFF),
        midBase = Color(0xFFBC44FF),
        midTop = Color(0xFFEA84FF),
        coreColor = Color(0xFFF4C4FF),
        sparkleColor = Color(0xFFEEBAFF),
        intensity = 1.32f,
        extraTall = 1.08f,
    );

    companion object {
        fun fromDays(days: Int): StreakFlameTier = when {
            days > 30 -> PURPLE
            days >= 8 -> ORANGE
            else -> YELLOW
        }
    }
}

/**
 * Animasi api streak 3-lapis bergaya glossy dengan aura cahaya, percikan bara, dan kilau bintang.
 * Bisa dipakai di hero [StreakDetailScreen] maupun versi mini di card streak halaman Lainnya.
 */
@Composable
fun StreakFlameAnimation(
    tier: StreakFlameTier,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    isGrace: Boolean = false,
    showDecorations: Boolean = true,
    contentDescriptionText: String? = null,
) {
    val infinite = rememberInfiniteTransition(label = "streak_flame_loop")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "streak_flame_phase",
    )
    val isDark = RupiKuColors.isDark

    val baseModifier = modifier.size(size).let { m ->
        if (contentDescriptionText != null) {
            m.semantics { contentDescription = contentDescriptionText }
        } else {
            m
        }
    }

    Canvas(modifier = baseModifier) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val phase = progress * (2f * PI.toFloat())
        val effectiveIntensity = if (isGrace) tier.intensity * 0.6f else tier.intensity
        val bounce = sin(phase) * (h * 0.017f) * effectiveIntensity
        val by = h * 0.84f + bounce
        val scale = (w / 264f) * 0.88f

        // 1. Aura cahaya radial di belakang api
        val glowPulse = 1f + 0.08f * sin(phase + 0.4f)
        val glowRadius = (112f * (w / 264f)) * glowPulse
        val glowCenter = Offset(cx, by - 82f * scale)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    tier.glowColor.copy(alpha = if (isDark) 0.52f else 0.36f),
                    tier.glowColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                    Color.Transparent,
                ),
                center = glowCenter,
                radius = glowRadius,
            ),
            radius = glowRadius,
            center = glowCenter,
        )

        // 2. Bayangan lembut di bawah api
        if (showDecorations) {
            val shadowScale = 1f - (bounce / (h * 0.25f))
            val shadowW = 104f * (w / 264f) * shadowScale
            val shadowH = 16f * (w / 264f) * shadowScale
            drawOval(
                color = tier.glowColor.copy(alpha = if (isDark) 0.22f else 0.24f),
                topLeft = Offset(cx - shadowW / 2f, h * 0.86f),
                size = Size(shadowW, shadowH),
            )
        }

        // 3. Lapisan luar api
        val outerPath = buildFlamePath(
            cx = cx,
            by = by,
            s = scale,
            phase = phase,
            intensity = effectiveIntensity,
            extraTall = tier.extraTall,
        )
        drawPath(
            path = outerPath,
            brush = Brush.verticalGradient(
                colors = listOf(tier.outerMid, tier.outerBase),
                startY = by - 205f * scale * tier.extraTall,
                endY = by,
            ),
        )

        // 4. Lapisan tengah api (phase-lag untuk gerak bergelombang halus)
        val midPath = buildFlamePath(
            cx = cx,
            by = by - 3f * scale,
            s = scale * 0.67f,
            phase = phase - 0.55f,
            intensity = effectiveIntensity * 0.95f,
            extraTall = 0.98f,
        )
        drawPath(
            path = midPath,
            brush = Brush.verticalGradient(
                colors = listOf(tier.midTop, tier.midBase),
                startY = by - 140f * scale,
                endY = by,
            ),
        )

        // 5. Inti api paling terang
        val coreSway = 5f * sin(phase - 1.0f) * effectiveIntensity * (w / 264f)
        val corePath = Path().apply {
            moveTo(cx, by - 6f * scale)
            cubicTo(
                cx + 32f * scale, by - 6f * scale,
                cx + 36f * scale, by - 42f * scale,
                cx + coreSway, by - 78f * scale,
            )
            cubicTo(
                cx - 36f * scale, by - 42f * scale,
                cx - 32f * scale, by - 6f * scale,
                cx, by - 6f * scale,
            )
            close()
        }
        drawPath(
            path = corePath,
            brush = Brush.verticalGradient(
                colors = listOf(RupiKuColors.WhiteStatic.copy(alpha = 0.96f), tier.coreColor),
                startY = by - 78f * scale,
                endY = by - 6f * scale,
            ),
        )

        // 6. Kilau bintang & percikan bara naik
        if (showDecorations) {
            val unit = w / 264f
            drawRisingEmber(cx - 44f * unit, by - 96f * unit, 5.5f * unit, (progress + 0.12f) % 1f, tier.outerMid)
            drawRisingEmber(cx + 48f * unit, by - 84f * unit, 5.0f * unit, (progress + 0.58f) % 1f, tier.midTop)
            if (tier == StreakFlameTier.PURPLE) {
                drawRisingEmber(cx + 12f * unit, by - 134f * unit, 4.5f * unit, (progress + 0.82f) % 1f, tier.sparkleColor)
            }

            drawSparkleStar(cx - 68f * unit, by - 112f * unit, 11f * unit, phase, 0.0f, tier.sparkleColor)
            drawSparkleStar(cx + 72f * unit, by - 124f * unit, 13f * unit, phase, 0.33f, tier.sparkleColor)
            drawSparkleStar(cx + 76f * unit, by - 42f * unit, 8.5f * unit, phase, 0.66f, tier.sparkleColor)
            if (tier != StreakFlameTier.YELLOW) {
                drawSparkleStar(cx - 74f * unit, by - 48f * unit, 9f * unit, phase, 0.5f, tier.sparkleColor)
            }
        }
    }
}

private fun buildFlamePath(
    cx: Float,
    by: Float,
    s: Float,
    phase: Float,
    intensity: Float,
    extraTall: Float,
): Path {
    val a1 = phase
    val a2 = phase * 2f
    val sway = (14f * sin(a1) + 4f * cos(a2)) * intensity
    val stretch = (1f + 0.06f * sin(a1 + 0.6f)) * extraTall
    val lSwayX = 9f * sin(a1 + 1.3f) * intensity
    val lSwayY = 8f * cos(a1 + 1.3f) * intensity
    val rSwayX = 9f * sin(a1 + 2.5f) * intensity
    val rSwayY = 8f * cos(a1 + 2.5f) * intensity
    val belly = 1f + 0.03f * cos(a1)

    fun x(vx: Float) = cx + vx * s
    fun y(vy: Float) = by - vy * s

    return Path().apply {
        moveTo(x(0f), y(0f))
        cubicTo(x(54f * belly), y(0f), x(90f * belly), y(40f), x(84f * belly), y(85f))
        cubicTo(
            x(80f * belly), y(108f),
            x(74f + rSwayX * 0.7f), y(128f + rSwayY * 0.6f),
            x(62f + rSwayX), y(142f + rSwayY),
        )
        cubicTo(
            x(54f + rSwayX * 0.5f), y(126f),
            x(46f), y(110f),
            x(38f + sway * 0.25f), y(112f),
        )
        cubicTo(
            x(44f + sway * 0.3f), y(142f * stretch),
            x(34f + sway * 0.85f), y(180f * stretch),
            x(-6f + sway), y(205f * stretch),
        )
        cubicTo(
            x(-2f + sway * 0.55f), y(176f * stretch),
            x(-30f + sway * 0.2f), y(148f * stretch),
            x(-38f + lSwayX * 0.25f), y(120f),
        )
        cubicTo(
            x(-46f + lSwayX * 0.4f), y(132f),
            x(-54f + lSwayX * 0.8f), y(148f + lSwayY * 0.7f),
            x(-60f + lSwayX), y(156f + lSwayY),
        )
        cubicTo(
            x(-74f + lSwayX * 0.5f), y(134f),
            x(-88f * belly), y(106f),
            x(-85f * belly), y(80f),
        )
        cubicTo(x(-90f * belly), y(38f), x(-54f * belly), y(0f), x(0f), y(0f))
        close()
    }
}

private fun DrawScope.drawSparkleStar(
    cx: Float,
    baseY: Float,
    maxRadius: Float,
    phase: Float,
    offsetFraction: Float,
    color: Color,
) {
    val ang = phase + offsetFraction * (2f * PI.toFloat())
    val wave = 0.5f - 0.5f * cos(ang)
    val twinkle = wave.pow(1.3f)
    val r = maxRadius * (0.35f + 0.75f * twinkle)
    val alpha = 0.28f + 0.72f * twinkle
    val cy = baseY + sin(ang) * (maxRadius * 0.35f)
    val inner = r * 0.24f

    val path = Path().apply {
        moveTo(cx, cy - r)
        quadraticTo(cx + inner * 0.5f, cy - inner * 0.5f, cx + r, cy)
        quadraticTo(cx + inner * 0.5f, cy + inner * 0.5f, cx, cy + r)
        quadraticTo(cx - inner * 0.5f, cy + inner * 0.5f, cx - r, cy)
        quadraticTo(cx - inner * 0.5f, cy - inner * 0.5f, cx, cy - r)
        close()
    }
    drawPath(path = path, color = color.copy(alpha = alpha))
    drawCircle(color = RupiKuColors.WhiteStatic.copy(alpha = alpha * 0.85f), radius = r * 0.22f, center = Offset(cx, cy))
}

private fun DrawScope.drawRisingEmber(
    baseX: Float,
    baseY: Float,
    radius: Float,
    life: Float,
    color: Color,
) {
    val alpha = when {
        life < 0.2f -> life / 0.2f
        life > 0.65f -> (1f - life) / 0.35f
        else -> 1f
    }.coerceIn(0f, 1f)
    val rise = life * (radius * 7.5f)
    val drift = sin(life * 2f * PI.toFloat()) * (radius * 1.1f)
    val r = radius * (0.7f + 0.35f * sin(life * PI.toFloat()))
    drawCircle(
        color = color.copy(alpha = alpha * 0.88f),
        radius = r,
        center = Offset(baseX + drift, baseY - rise),
    )
}
