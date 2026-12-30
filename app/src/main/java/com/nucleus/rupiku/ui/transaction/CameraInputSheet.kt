package com.nucleus.rupiku.ui.transaction

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.squishyPress
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

@Composable
internal fun CameraInputSheet(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    val isCapture = state.cameraStage == CameraCaptureStage.CAPTURE
    StepBottomSheet(
        title = if (isCapture) "Scan struk" else "Memindai struk",
        onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        message = state.message,
    ) {
        if (isCapture) CameraCaptureBody(onEvent) else ReceiptScanningBody()
    }
}

@Composable
private fun CameraCaptureBody(onEvent: (TransactionFormEvent) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = RupiKuTokens.Space.Xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.ic_scan_struk),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(94.dp),
        )
        Column(
            Modifier.padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                "Foto atau pilih gambar struk",
                style = RupiKuText.Title16,
                color = RupiKuColors.Ink,
                textAlign = TextAlign.Center,
            )
            Text(
                "Pastikan total dan daftar barang terlihat jelas. Foto akan otomatis dilampirkan ke transaksi.",
                style = RupiKuText.Caption13,
                color = RupiKuColors.Secondary,
                textAlign = TextAlign.Center,
            )
        }
        Column(
            Modifier.fillMaxWidth().padding(top = 2.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PrimaryButton(
                text = "Ambil foto struk",
                onClick = { onEvent(TransactionFormEvent.TakePhotoClicked) },
                icon = Icons.Rounded.PhotoCamera,
            )
            val galleryInteraction = remember { MutableInteractionSource() }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .squishyPress(galleryInteraction)
                    .clip(CircleShape)
                    .background(RupiKuColors.Note)
                    .clickable(
                        interactionSource = galleryInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = { onEvent(TransactionFormEvent.PickPhotoClicked) },
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = RupiKuColors.Ink, modifier = Modifier.size(20.dp))
                Text("Pilih gambar dari galeri", style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
            }
        }
    }
}

@Composable
private fun ReceiptScanningBody() {
    val infinite = rememberInfiniteTransition(label = "receipt_scan")
    val beamProgress by infinite.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.84f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scan_beam",
    )

    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = RupiKuTokens.Space.Md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier
                .size(164.dp, 180.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(RupiKuColors.Note),
        ) {
            Column(
                Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth(0.54f)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(RupiKuColors.TileBorder),
                )
                listOf(1f, 0.80f, 0.90f).forEach { w ->
                    Box(Modifier.fillMaxWidth(w).height(7.dp).clip(CircleShape).background(RupiKuColors.Line))
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.TileBorder))
                Box(Modifier.fillMaxWidth(0.68f).height(9.dp).clip(CircleShape).background(RupiKuColors.Ink.copy(alpha = 0.18f)))
                Box(Modifier.fillMaxWidth(0.46f).height(7.dp).clip(CircleShape).background(RupiKuColors.Line))
            }
            Canvas(Modifier.fillMaxSize()) {
                val y = size.height * beamProgress
                val trailH = 26.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, RupiKuColors.BlueLight.copy(alpha = 0.22f)),
                        startY = (y - trailH).coerceAtLeast(0f),
                        endY = y,
                    ),
                    topLeft = Offset(0f, (y - trailH).coerceAtLeast(0f)),
                    size = Size(size.width, trailH.coerceAtMost(y)),
                )
                drawLine(
                    color = RupiKuColors.BlueLight,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Membaca isi struk…", style = RupiKuText.Title16, color = RupiKuColors.Ink)
            Text(
                "Mengekstrak total, barang, kategori & tanggal",
                style = RupiKuText.Caption13,
                color = RupiKuColors.Secondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
