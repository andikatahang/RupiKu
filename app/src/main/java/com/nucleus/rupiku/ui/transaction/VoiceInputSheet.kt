package com.nucleus.rupiku.ui.transaction

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.squishyPress
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun VoiceInputSheet(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    val isListeningActive = state.voiceStage == VoiceCaptureStage.LISTENING && state.voiceError == null
    val isErrorSettled = state.voiceStage == VoiceCaptureStage.LISTENING && state.voiceError != null
    val isProcessing = state.voiceStage == VoiceCaptureStage.PROCESSING
    val isSuccess = state.voiceStage == VoiceCaptureStage.SUCCESS
    val isErrorMorph = state.voiceStage == VoiceCaptureStage.ERROR

    StepBottomSheet(
        title = "Catat dengan suara",
        onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        message = state.message,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = RupiKuTokens.Space.Sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            VoiceMorphIndicator(
                stage = state.voiceStage,
                hasError = isErrorSettled,
                onRetry = { onEvent(TransactionFormEvent.VoiceRetryClicked) },
            )

            // Seluruh teks selalu memakai warna netral Ink/Secondary — saat gagal hanya garis morphnya yang merah.
            Column(
                Modifier.padding(horizontal = RupiKuTokens.Space.Sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    when {
                        isListeningActive -> "Mendengarkan…"
                        isProcessing -> "Menyiapkan transaksi…"
                        isSuccess -> "Transaksi siap"
                        else -> "Suara belum terbaca"
                    },
                    style = RupiKuText.Title16,
                    color = RupiKuColors.Ink,
                    textAlign = TextAlign.Center,
                )
                Text(
                    when {
                        isListeningActive -> "Sebutkan barang, nominal, dan kantong sumber dana"
                        isProcessing -> "Mengisi nominal, kategori, dan kantong"
                        isSuccess -> "Membuka halaman konfirmasi…"
                        else -> state.voiceError ?: "Coba ucapkan lagi lebih jelas dan dekat ke mikrofon"
                    },
                    style = RupiKuText.Caption13,
                    color = RupiKuColors.Secondary,
                    textAlign = TextAlign.Center,
                )
            }

            // Kotak transkrip lembut tanpa border/outline
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RupiKuColors.Note)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (state.voiceTranscript.isBlank()) {
                        if (isListeningActive) "…" else "Contoh: \"Kopi 25 ribu pakai GoPay\""
                    } else {
                        "\"${state.voiceTranscript}\""
                    },
                    style = RupiKuText.Body15,
                    color = if (state.voiceTranscript.isBlank()) RupiKuColors.Secondary else RupiKuColors.Ink,
                    textAlign = TextAlign.Center,
                )
            }

            // Baris aksi bersih tanpa outline
            Box(Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.Center) {
                when {
                    isListeningActive -> Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val retryInteraction = remember { MutableInteractionSource() }
                        Box(
                            Modifier
                                .weight(0.42f)
                                .height(50.dp)
                                .squishyPress(retryInteraction)
                                .clip(CircleShape)
                                .background(RupiKuColors.Note)
                                .clickable(
                                    interactionSource = retryInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onEvent(TransactionFormEvent.VoiceRetryClicked) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Ulangi", style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
                        }
                        PrimaryButton(
                            text = "Selesai bicara",
                            onClick = { onEvent(TransactionFormEvent.VoiceStopClicked) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    isErrorSettled -> PrimaryButton(
                        text = "Ulangi bicara",
                        onClick = { onEvent(TransactionFormEvent.VoiceRetryClicked) },
                        icon = Icons.Rounded.Mic,
                    )
                    else -> Text(
                        if (isProcessing) "Mohon tunggu sebentar…" else if (isSuccess) "Selesai" else "",
                        style = RupiKuText.Small12,
                        color = RupiKuColors.Secondary,
                    )
                }
            }
        }
    }
}

/**
 * Transisi morph pure-stroke tanpa background circle fill:
 * 5 bar audio (Merekam) → busur spinner 1 detik (Menyiapkan) → cincin garis hijau + ✓ (Berhasil)
 * atau cincin garis merah + × + getar (Gagal) → ikon mikrofon bersih (Ulangi).
 */
@Composable
private fun VoiceMorphIndicator(
    stage: VoiceCaptureStage,
    hasError: Boolean,
    onRetry: () -> Unit,
) {
    val isListeningActive = stage == VoiceCaptureStage.LISTENING && !hasError
    val isProcessing = stage == VoiceCaptureStage.PROCESSING
    val isSuccess = stage == VoiceCaptureStage.SUCCESS
    val isErrorMorph = stage == VoiceCaptureStage.ERROR
    val isErrorSettled = stage == VoiceCaptureStage.LISTENING && hasError

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val popScale = remember { Animatable(1f) }
    val shakeOffsetPx = remember { Animatable(0f) }
    val ringProgress = remember { Animatable(0f) }
    val checkProgress = remember { Animatable(0f) }
    val cross1Progress = remember { Animatable(0f) }
    val cross2Progress = remember { Animatable(0f) }
    val haloScale = remember { Animatable(0.92f) }
    val haloAlpha = remember { Animatable(0f) }

    LaunchedEffect(stage) {
        when (stage) {
            VoiceCaptureStage.LISTENING, VoiceCaptureStage.PROCESSING -> {
                popScale.snapTo(1f)
                shakeOffsetPx.snapTo(0f)
                ringProgress.snapTo(0f)
                checkProgress.snapTo(0f)
                cross1Progress.snapTo(0f)
                cross2Progress.snapTo(0f)
                haloScale.snapTo(0.92f)
                haloAlpha.snapTo(0f)
            }
            VoiceCaptureStage.SUCCESS -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                launch {
                    popScale.animateTo(1.10f, tween(140, easing = FastOutSlowInEasing))
                    popScale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
                }
                launch {
                    ringProgress.snapTo(0.28f)
                    ringProgress.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
                }
                launch {
                    haloScale.snapTo(0.94f)
                    haloAlpha.snapTo(0.48f)
                    launch { haloScale.animateTo(1.52f, tween(520, easing = FastOutSlowInEasing)) }
                    haloAlpha.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
                }
                launch {
                    delay(90L)
                    checkProgress.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
                }
            }
            VoiceCaptureStage.ERROR -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val d7 = with(density) { 7.dp.toPx() }
                val d6 = with(density) { 6.dp.toPx() }
                val d4 = with(density) { 4.dp.toPx() }
                val d3 = with(density) { 3.dp.toPx() }
                launch {
                    ringProgress.snapTo(0.28f)
                    ringProgress.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
                }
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
                    haloAlpha.snapTo(0.48f)
                    launch { haloScale.animateTo(1.52f, tween(500, easing = FastOutSlowInEasing)) }
                    haloAlpha.animateTo(0f, tween(500, easing = FastOutSlowInEasing))
                }
                launch {
                    delay(80L)
                    cross1Progress.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
                }
                launch {
                    delay(180L)
                    cross2Progress.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    val barsAlpha by animateFloatAsState(if (isListeningActive) 1f else 0f, tween(220), label = "voice_bars_a")
    val barsScale by animateFloatAsState(if (isListeningActive) 1f else 0.45f, tween(260, easing = FastOutSlowInEasing), label = "voice_bars_s")
    val spinAlpha by animateFloatAsState(if (isProcessing) 1f else 0f, tween(220), label = "voice_spin_a")
    val spinScale by animateFloatAsState(if (isProcessing) 1f else 0.65f, tween(260, easing = FastOutSlowInEasing), label = "voice_spin_s")
    val micAlpha by animateFloatAsState(if (isErrorSettled) 1f else 0f, tween(240), label = "voice_mic_a")
    val micScale by animateFloatAsState(if (isErrorSettled) 1f else 0.7f, tween(260, easing = FastOutSlowInEasing), label = "voice_mic_s")

    val infinite = rememberInfiniteTransition(label = "voice_anim")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase",
    )
    val spinAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(760, easing = LinearEasing), RepeatMode.Restart),
        label = "spin_angle",
    )

    val resultColor = if (isSuccess) RupiKuColors.Safe else RupiKuColors.Error
    val inkColor = RupiKuColors.Ink
    val trackColor = RupiKuColors.Line

    Box(
        Modifier
            .size(80.dp)
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
                translationX = shakeOffsetPx.value
            }
            .then(
                if (isErrorSettled) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Ulangi bicara",
                        onClick = onRetry,
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Halo garis tipis meluas saat berhasil / gagal
        if (haloAlpha.value > 0.01f) {
            Canvas(
                Modifier
                    .size(62.dp)
                    .graphicsLayer {
                        scaleX = haloScale.value
                        scaleY = haloScale.value
                        alpha = haloAlpha.value
                    },
            ) {
                drawCircle(color = resultColor, style = Stroke(width = 1.8.dp.toPx()))
            }
        }

        // 1. 5 bar audio monokrom Ink (tanpa background lingkaran)
        if (barsAlpha > 0.01f) {
            val baseHeights = listOf(14f, 28f, 40f, 26f, 16f)
            Row(
                Modifier
                    .height(42.dp)
                    .graphicsLayer {
                        alpha = barsAlpha
                        scaleX = barsScale
                        scaleY = barsScale
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                baseHeights.forEachIndexed { idx, maxH ->
                    val ratio = 0.35f + 0.65f * ((sin(wavePhase + idx * 0.9f) + 1f) / 2f)
                    Box(
                        Modifier
                            .width(4.dp)
                            .height((maxH * ratio).dp)
                            .clip(CircleShape)
                            .background(inkColor),
                    )
                }
            }
        }

        // 2. Busur spinner tanpa fill (loading minimal 1 detik)
        if (spinAlpha > 0.01f) {
            Canvas(
                Modifier
                    .size(58.dp)
                    .graphicsLayer {
                        alpha = spinAlpha
                        scaleX = spinScale
                        scaleY = spinScale
                    },
            ) {
                val strokeW = 3.2.dp.toPx()
                val inset = strokeW / 2f
                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW),
                )
                drawArc(
                    color = inkColor,
                    startAngle = spinAngle - 90f,
                    sweepAngle = 105f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
            }
        }

        // 3. Cincin garis hasil tanpa fill + centang ✓ atau silang ×
        if ((isSuccess || isErrorMorph) && ringProgress.value > 0.01f) {
            Canvas(Modifier.size(60.dp)) {
                val strokeW = 3.2.dp.toPx()
                val inset = strokeW / 2f
                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                drawArc(
                    color = resultColor,
                    startAngle = -90f,
                    sweepAngle = 360f * ringProgress.value,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
                val u = size.minDimension / 60f
                val markStroke = Stroke(width = 3.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                if (isSuccess && checkProgress.value > 0.01f) {
                    val full = Path().apply {
                        moveTo(19f * u, 31f * u)
                        lineTo(27f * u, 39f * u)
                        lineTo(42f * u, 22f * u)
                    }
                    val drawn = Path()
                    val measure = PathMeasure().apply { setPath(full, false) }
                    measure.getSegment(0f, measure.length * checkProgress.value, drawn, true)
                    drawPath(drawn, color = resultColor, style = markStroke)
                }
                if (isErrorMorph) {
                    if (cross1Progress.value > 0.01f) {
                        val p1 = Path().apply { moveTo(22f * u, 22f * u); lineTo(38f * u, 38f * u) }
                        val out1 = Path()
                        val m1 = PathMeasure().apply { setPath(p1, false) }
                        m1.getSegment(0f, m1.length * cross1Progress.value, out1, true)
                        drawPath(out1, color = resultColor, style = markStroke)
                    }
                    if (cross2Progress.value > 0.01f) {
                        val p2 = Path().apply { moveTo(38f * u, 22f * u); lineTo(22f * u, 38f * u) }
                        val out2 = Path()
                        val m2 = PathMeasure().apply { setPath(p2, false) }
                        m2.getSegment(0f, m2.length * cross2Progress.value, out2, true)
                        drawPath(out2, color = resultColor, style = markStroke)
                    }
                }
            }
        }

        // 4. Ikon mikrofon bersih tanpa fill setelah gagal selesai
        if (micAlpha > 0.01f) {
            Icon(
                Icons.Rounded.Mic,
                contentDescription = null,
                tint = inkColor,
                modifier = Modifier
                    .size(34.dp)
                    .graphicsLayer {
                        alpha = micAlpha
                        scaleX = micScale
                        scaleY = micScale
                    },
            )
        }
    }
}
