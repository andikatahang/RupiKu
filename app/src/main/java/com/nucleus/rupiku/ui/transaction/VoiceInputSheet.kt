package com.nucleus.rupiku.ui.transaction

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun VoiceInputSheet(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    StepBottomSheet(
        title = "Catat dengan suara",
        onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        message = state.message,
    ) {
        when (state.voiceStage) {
            VoiceCaptureStage.LISTENING -> VoiceListeningBody(state.voiceTranscript, state.voiceError, onEvent)
            VoiceCaptureStage.PROCESSING -> VoiceProcessingBody(state.voiceTranscript)
        }
    }
}

@Composable
private fun VoiceListeningBody(
    transcript: String,
    error: String?,
    onEvent: (TransactionFormEvent) -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "voice_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "pulse_ring",
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "wave_phase",
    )

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        if (error == null) {
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(RupiKuColors.BlueLight.copy(alpha = 0.10f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(RupiKuColors.BlueLight))
                Text(
                    "Mendengarkan (Bahasa Indonesia)",
                    style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                    color = RupiKuColors.BlueLight,
                )
            }
        }
        Text(
            error ?: "Sebutkan barang, nominal, dan kantong sumber dana",
            style = RupiKuText.Caption13,
            color = if (error == null) RupiKuColors.Secondary else RupiKuColors.Error,
            textAlign = TextAlign.Center,
        )

        Box(Modifier.size(116.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(112.dp)
                    .graphicsLayer {
                        val s = 0.78f + pulse * 0.34f
                        scaleX = s
                        scaleY = s
                        alpha = (1f - pulse) * 0.45f
                    }
                    .clip(CircleShape)
                    .background(RupiKuColors.BlueLight.copy(alpha = 0.35f)),
            )
            Box(
                Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(RupiKuColors.BlueDark, RupiKuColors.BlueLight)))
                    .border(2.dp, RupiKuColors.WhiteStatic.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = RupiKuColors.WhiteStatic, modifier = Modifier.size(34.dp))
            }
        }

        Row(
            Modifier.height(28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            repeat(11) { idx ->
                val ratio = 0.35f + 0.65f * ((sin(wavePhase + idx * 0.65f) + 1f) / 2f)
                Box(
                    Modifier
                        .width(4.dp)
                        .height((26f * ratio).dp)
                        .clip(CircleShape)
                        .background(RupiKuColors.BlueLight),
                )
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
                .background(RupiKuColors.Note)
                .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Md),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (transcript.isBlank()) "…" else "\"$transcript\"",
                style = RupiKuText.LabelStrong14,
                color = RupiKuColors.Ink,
                textAlign = TextAlign.Center,
            )
        }

        Row(
            Modifier.fillMaxWidth().padding(top = RupiKuTokens.Space.Xs),
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            OutlineButton(
                text = "Ulangi",
                onClick = { onEvent(TransactionFormEvent.VoiceRetryClicked) },
                borderColor = RupiKuColors.TileBorder,
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(
                text = "Selesai bicara",
                onClick = { onEvent(TransactionFormEvent.VoiceStopClicked) },
                enabled = error == null,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun VoiceProcessingBody(transcript: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = RupiKuTokens.Space.Lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(RupiKuColors.GlowLight.copy(alpha = 0.7f), RupiKuColors.BlueLight.copy(alpha = 0.16f))))
                .border(1.dp, RupiKuColors.BlueLight.copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Mic, contentDescription = null, tint = RupiKuColors.BlueLight, modifier = Modifier.size(28.dp))
        }
        Text("Menganalisis transaksi…", style = RupiKuText.Title16, color = RupiKuColors.Ink)
        Text(
            "Mencocokkan nominal, kategori, dan kantong sumber dana",
            style = RupiKuText.Caption13,
            color = RupiKuColors.Secondary,
            textAlign = TextAlign.Center,
        )
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(RupiKuTokens.Radius.Md))
                .background(RupiKuColors.Note)
                .padding(RupiKuTokens.Space.Md),
            contentAlignment = Alignment.Center,
        ) {
            Text("\"$transcript\"", style = RupiKuText.Caption13, color = RupiKuColors.Secondary, textAlign = TextAlign.Center)
        }
    }
}
