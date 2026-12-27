package com.nucleus.rupiku.ui.transaction

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

@Composable
internal fun CameraInputSheet(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    val isCapture = state.cameraStage == CameraCaptureStage.CAPTURE
    StepBottomSheet(
        title = "Foto / pilih struk",
        onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        primaryLabel = if (isCapture) "Ambil foto struk" else null,
        dismissOnPrimary = false,
        message = state.message,
        onPrimary = { onEvent(TransactionFormEvent.TakePhotoClicked) },
        secondary = if (isCapture) {
            {
                OutlineButton(
                    text = "Pilih gambar dari galeri",
                    onClick = { onEvent(TransactionFormEvent.PickPhotoClicked) },
                    leading = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp)) },
                )
            }
        } else {
            null
        },
    ) {
        if (isCapture) CameraViewfinderBody() else ReceiptScanningBody()
    }
}

@Composable
private fun CameraViewfinderBody() {
    val frameShape = RoundedCornerShape(RupiKuTokens.Radius.Lg)
    Box(
        Modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(frameShape)
            .background(Brush.linearGradient(listOf(RupiKuColors.ViewfinderTop, RupiKuColors.ViewfinderBottom))),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(168.dp, 144.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = RupiKuColors.GlowLight.copy(alpha = 0.55f),
                        cornerRadius = CornerRadius(14.dp.toPx()),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                        ),
                    )
                }
                Column(
                    Modifier.padding(horizontal = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = RupiKuColors.GlowLight, modifier = Modifier.size(26.dp))
                    Text("Arahkan ke struk", style = RupiKuText.LabelStrong14, color = RupiKuColors.GlowLight)
                    Text(
                        "Nominal, kategori & tanggal terisi otomatis",
                        style = RupiKuText.Small12,
                        color = RupiKuColors.WhiteStatic.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Text(
                "Foto struk otomatis dilampirkan ke transaksi",
                style = RupiKuText.Small12,
                color = RupiKuColors.WhiteStatic.copy(alpha = 0.74f),
            )
        }
    }
}

@Composable
private fun ReceiptScanningBody() {
    val infinite = rememberInfiniteTransition(label = "receipt_scan")
    val beamProgress by infinite.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.86f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scan_beam",
    )

    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = RupiKuTokens.Space.Md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Box(
            Modifier
                .size(176.dp, 192.dp)
                .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
                .background(RupiKuColors.EmptyCard)
                .border(1.dp, RupiKuColors.TileBorder, RoundedCornerShape(RupiKuTokens.Radius.Lg)),
        ) {
            Column(
                Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(0.6f, 0.4f, 1f, 0.85f, 0.7f, 0.9f, 0.55f, 0.8f).forEach { width ->
                    Box(Modifier.fillMaxWidth(width).height(10.dp).clip(CircleShape).background(RupiKuColors.Line))
                }
            }
            Canvas(Modifier.fillMaxSize()) {
                val y = size.height * beamProgress
                drawLine(
                    color = RupiKuColors.BlueLight,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        Text("Memindai struk…", style = RupiKuText.Title16, color = RupiKuColors.Ink)
        Text(
            "Membaca total, kategori, dan tanggal transaksi",
            style = RupiKuText.Caption13,
            color = RupiKuColors.Secondary,
            textAlign = TextAlign.Center,
        )
    }
}
