package com.nucleus.rupiku.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tombol simpan dengan transisi Opsi 1 (Ink Morph → Emerald Success Check / Error Red Cross):
 * - Sukses: kapsul penuh → lingkaran loading → membal hijau (#1B6B40) + centang ✓ (tetap terkunci saat layar menutup).
 * - Gagal: kapsul penuh → lingkaran loading → merah (#B3261E) + ikon × + getar horizontal → morph kembali ke kapsul awal.
 */
@Composable
internal fun MorphSavePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = RupiKuColors.Ink,
    trailingIcon: ImageVector? = null,
    muted: Boolean = false,
    externalStatus: SaveMorphStatus? = null,
    onErrorSettled: () -> Unit = {},
    onSuccessSettled: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestOnClick by rememberUpdatedState(onClick)
    val latestOnErrorSettled by rememberUpdatedState(onErrorSettled)
    val latestOnSuccessSettled by rememberUpdatedState(onSuccessSettled)
    val interactionSource = remember { MutableInteractionSource() }
    var internalPhase by remember { mutableStateOf(SaveMorphStatus.IDLE) }
    val controlled = externalStatus != null
    val phase = externalStatus ?: internalPhase

    val popScale = remember { Animatable(1f) }
    val shakeOffsetPx = remember { Animatable(0f) }
    val checkProgress = remember { Animatable(0f) }
    val crossFirstProgress = remember { Animatable(0f) }
    val crossSecondProgress = remember { Animatable(0f) }
    val haloScale = remember { Animatable(0.92f) }
    val haloAlpha = remember { Animatable(0f) }

    LaunchedEffect(phase, controlled) {
        when (phase) {
            SaveMorphStatus.IDLE -> {
                popScale.snapTo(1f)
                shakeOffsetPx.snapTo(0f)
                checkProgress.snapTo(0f)
                crossFirstProgress.snapTo(0f)
                crossSecondProgress.snapTo(0f)
                haloScale.snapTo(0.92f)
                haloAlpha.snapTo(0f)
            }
            SaveMorphStatus.LOADING -> {
                checkProgress.snapTo(0f)
                crossFirstProgress.snapTo(0f)
                crossSecondProgress.snapTo(0f)
                if (!controlled) {
                    delay(680L)
                    internalPhase = SaveMorphStatus.SUCCESS
                }
            }
            SaveMorphStatus.SUCCESS -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                launch {
                    popScale.animateTo(1.10f, tween(140, easing = FastOutSlowInEasing))
                    popScale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
                }
                launch {
                    haloScale.snapTo(0.94f)
                    haloAlpha.snapTo(0.50f)
                    launch { haloScale.animateTo(1.52f, tween(520, easing = FastOutSlowInEasing)) }
                    haloAlpha.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
                }
                launch {
                    delay(50L)
                    checkProgress.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
                }
                delay(480L)
                if (controlled) {
                    latestOnSuccessSettled()
                } else {
                    latestOnClick()
                    // Pertahankan lingkaran ceklis hijau selama transisi keluar halaman/sheet agar tidak melar balik ke bentuk tombol awal.
                    delay(1200L)
                    internalPhase = SaveMorphStatus.IDLE
                }
            }
            SaveMorphStatus.ERROR -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val d7 = with(density) { 7.dp.toPx() }
                val d6 = with(density) { 6.dp.toPx() }
                val d4 = with(density) { 4.dp.toPx() }
                val d3 = with(density) { 3.dp.toPx() }
                launch {
                    shakeOffsetPx.snapTo(0f)
                    shakeOffsetPx.animateTo(-d7, tween(70, easing = FastOutSlowInEasing))
                    shakeOffsetPx.animateTo(d6, tween(75, easing = FastOutSlowInEasing))
                    shakeOffsetPx.animateTo(-d4, tween(75, easing = FastOutSlowInEasing))
                    shakeOffsetPx.animateTo(d3, tween(70, easing = FastOutSlowInEasing))
                    shakeOffsetPx.animateTo(0f, tween(70, easing = FastOutSlowInEasing))
                }
                launch {
                    haloScale.snapTo(0.94f)
                    haloAlpha.snapTo(0.50f)
                    launch { haloScale.animateTo(1.52f, tween(500, easing = FastOutSlowInEasing)) }
                    haloAlpha.animateTo(0f, tween(500, easing = FastOutSlowInEasing))
                }
                launch {
                    delay(40L)
                    crossFirstProgress.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
                }
                launch {
                    delay(140L)
                    crossSecondProgress.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
                }
                delay(820L)
                if (!controlled) {
                    internalPhase = SaveMorphStatus.IDLE
                }
                latestOnErrorSettled()
            }
        }
    }

    val isBusy = phase != SaveMorphStatus.IDLE
    val targetBg = when {
        phase == SaveMorphStatus.SUCCESS -> RupiKuColors.Safe
        phase == SaveMorphStatus.ERROR -> RupiKuColors.Error
        !enabled || muted -> RupiKuColors.Disabled
        else -> containerColor
    }
    val haloColor = if (phase == SaveMorphStatus.ERROR) RupiKuColors.Error else RupiKuColors.Safe
    val targetFg = if ((!enabled || muted) && !isBusy) RupiKuColors.Placeholder else RupiKuColors.White

    val animatedBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "save_morph_bg",
    )
    val labelAlpha by animateFloatAsState(
        targetValue = if (phase == SaveMorphStatus.IDLE) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "save_morph_label_alpha",
    )
    val spinnerAlpha by animateFloatAsState(
        targetValue = if (phase == SaveMorphStatus.LOADING) 1f else 0f,
        animationSpec = tween(durationMillis = 160, delayMillis = if (phase == SaveMorphStatus.LOADING) 120 else 0),
        label = "save_morph_spinner_alpha",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "save_morph_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 760, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "save_morph_spin_angle",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(ButtonHeight),
        contentAlignment = Alignment.Center,
    ) {
        val targetWidth = if (isBusy) ButtonHeight else maxWidth
        val animatedWidth by animateDpAsState(
            targetValue = targetWidth,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "save_morph_width",
        )

        if (haloAlpha.value > 0.01f) {
            Box(
                Modifier
                    .size(ButtonHeight)
                    .graphicsLayer {
                        scaleX = haloScale.value
                        scaleY = haloScale.value
                        alpha = haloAlpha.value
                    }
                    .border(2.dp, haloColor, CircleShape),
            )
        }

        Box(
            modifier = Modifier
                .width(animatedWidth)
                .height(ButtonHeight)
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                    translationX = shakeOffsetPx.value
                }
                .then(if (!isBusy && enabled) Modifier.squishyPress(interactionSource) else Modifier)
                .shadow(
                    elevation = if (enabled || isBusy) 4.dp else 0.dp,
                    shape = CircleShape,
                    ambientColor = animatedBg.copy(alpha = 0.24f),
                    spotColor = animatedBg.copy(alpha = 0.24f),
                )
                .clip(CircleShape)
                .background(animatedBg)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled && !isBusy,
                    role = Role.Button,
                    onClickLabel = text,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (controlled) {
                            latestOnClick()
                        } else {
                            internalPhase = SaveMorphStatus.LOADING
                        }
                    },
                )
                .semantics {
                    contentDescription = when (phase) {
                        SaveMorphStatus.IDLE -> text
                        SaveMorphStatus.LOADING -> "Menyimpan"
                        SaveMorphStatus.SUCCESS -> "Berhasil disimpan"
                        SaveMorphStatus.ERROR -> "Gagal menyimpan"
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (labelAlpha > 0.01f) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = RupiKuTokens.Space.Lg)
                        .graphicsLayer { alpha = labelAlpha },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (icon != null) {
                        Icon(icon, contentDescription = null, tint = targetFg, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(RupiKuTokens.Space.Sm))
                    }
                    Text(text, style = RupiKuText.Button16, color = targetFg, maxLines = 1)
                    if (trailingIcon != null) {
                        Spacer(Modifier.width(RupiKuTokens.Space.Sm))
                        Icon(trailingIcon, contentDescription = null, tint = targetFg, modifier = Modifier.size(20.dp))
                    }
                }
            }

            if (spinnerAlpha > 0.01f) {
                Canvas(
                    Modifier
                        .size(22.dp)
                        .graphicsLayer { alpha = spinnerAlpha },
                ) {
                    val strokeW = 2.6.dp.toPx()
                    val inset = strokeW / 2f
                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                    drawArc(
                        color = RupiKuColors.White.copy(alpha = 0.25f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW),
                    )
                    drawArc(
                        color = RupiKuColors.White,
                        startAngle = spinAngle - 90f,
                        sweepAngle = 105f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                }
            }

            if (phase == SaveMorphStatus.SUCCESS && checkProgress.value > 0.01f) {
                Canvas(Modifier.size(24.dp)) {
                    val u = size.minDimension / 24f
                    val fullPath = Path().apply {
                        moveTo(5.5f * u, 12.5f * u)
                        lineTo(10f * u, 17f * u)
                        lineTo(18.5f * u, 7.5f * u)
                    }
                    val drawn = Path()
                    val measure = PathMeasure().apply { setPath(fullPath, false) }
                    measure.getSegment(0f, measure.length * checkProgress.value, drawn, true)
                    drawPath(
                        path = drawn,
                        color = RupiKuColors.White,
                        style = Stroke(
                            width = 2.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }

            if (phase == SaveMorphStatus.ERROR && (crossFirstProgress.value > 0.01f || crossSecondProgress.value > 0.01f)) {
                Canvas(Modifier.size(22.dp)) {
                    val u = size.minDimension / 24f
                    val stroke = Stroke(
                        width = 2.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    )
                    if (crossFirstProgress.value > 0.01f) {
                        val p1 = Path().apply {
                            moveTo(7f * u, 7f * u)
                            lineTo(17f * u, 17f * u)
                        }
                        val out1 = Path()
                        val m1 = PathMeasure().apply { setPath(p1, false) }
                        m1.getSegment(0f, m1.length * crossFirstProgress.value, out1, true)
                        drawPath(out1, color = RupiKuColors.White, style = stroke)
                    }
                    if (crossSecondProgress.value > 0.01f) {
                        val p2 = Path().apply {
                            moveTo(17f * u, 7f * u)
                            lineTo(7f * u, 17f * u)
                        }
                        val out2 = Path()
                        val m2 = PathMeasure().apply { setPath(p2, false) }
                        m2.getSegment(0f, m2.length * crossSecondProgress.value, out2, true)
                        drawPath(out2, color = RupiKuColors.White, style = stroke)
                    }
                }
            }
        }
    }
}
