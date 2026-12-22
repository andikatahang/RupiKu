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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.AmountKeypadSheet
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.CircleIconButton
import com.nucleus.rupiku.ui.components.DangerButton
import com.nucleus.rupiku.ui.components.FundSourcePicker
import com.nucleus.rupiku.ui.components.IconCircle
import com.nucleus.rupiku.ui.components.KeypadFunction
import com.nucleus.rupiku.ui.components.LocalSheetDismiss
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.SummaryCard
import com.nucleus.rupiku.ui.model.fundSourceOptions
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun TransactionFormSheets(
    state: TransactionFormUiState,
    dateLabel: String,
    onEvent: (TransactionFormEvent) -> Unit,
) {
    when (state.sheet) {
        TxSheet.AMOUNT -> {
            val sheetCategory = state.category.takeIf { state.type != TransactionType.TRANSFER }
            AmountKeypadSheet(
                title = if (state.isEditing) "Ubah nominal" else (sheetCategory?.label ?: "Nominal"),
                onClose = { onEvent(TransactionFormEvent.CloseSheet) },
                expression = state.amount,
                onKey = { onEvent(TransactionFormEvent.KeypadPressed(it)) },
                function = if (state.isEditing) {
                    KeypadFunction.Clear
                } else {
                    KeypadFunction.Date(dateLabel) { onEvent(TransactionFormEvent.DateClicked) }
                },
                primaryLabel = "Selesai",
                message = state.message,
                onPrimary = { onEvent(TransactionFormEvent.AmountDone) },
                titleLeading = sheetCategory?.let { { CategoryIcon(it, size = 24.dp) } },
                amountLeading = if (state.isEditing) {
                    null
                } else {
                    {
                        CircleIconButton(
                            Icons.Rounded.PhotoCamera,
                            "Foto struk",
                            { onEvent(TransactionFormEvent.CameraClicked) },
                            size = RupiKuTokens.Size.CloseButton,
                        )
                    }
                },
                below = {
                    if (!state.isEditing) {
                        RupiKuTextField(
                            value = state.note,
                            onValueChange = { onEvent(TransactionFormEvent.NoteChanged(it)) },
                            placeholder = "Keterangan (opsional)",
                            trailingIcon = Icons.Rounded.Edit,
                            height = 44.dp,
                        )
                    }
                },
            )
        }

        TxSheet.SOURCE -> when {
            state.type == TransactionType.TRANSFER -> StepBottomSheet(
                title = "Dari kantong",
                onClose = { onEvent(TransactionFormEvent.CloseSheet) },
            ) {
                val dismissSheet = LocalSheetDismiss.current
                FundSourcePicker(
                    assets = state.assets,
                    selected = state.source,
                    onSelect = { source -> dismissSheet { onEvent(TransactionFormEvent.SourceSelected(source)) } },
                    minAmount = state.amountValue,
                    extraAvailable = state::debitCredit,
                )
            }

            state.isEditing -> StepBottomSheet(
                title = "Pilih kantong",
                onClose = { onEvent(TransactionFormEvent.CloseSheet) },
            ) {
                val dismissSheet = LocalSheetDismiss.current
                FundSourcePicker(
                    assets = state.assets,
                    selected = state.source,
                    onSelect = { source -> dismissSheet { onEvent(TransactionFormEvent.SourceSelected(source)) } },
                    minAmount = if (state.type == TransactionType.EXPENSE) state.amountValue else 0,
                    extraAvailable = state::debitCredit,
                )
            }

            else -> StepSourceSelectionSheet(state, dateLabel, onEvent)
        }

        TxSheet.TARGET -> StepBottomSheet(
            title = "Ke kantong",
            onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        ) {
            val dismissSheet = LocalSheetDismiss.current
            FundSourcePicker(
                assets = state.assets,
                selected = state.target,
                onSelect = { target -> dismissSheet { onEvent(TransactionFormEvent.TargetSelected(target)) } },
            )
        }

        TxSheet.CATEGORY -> StepBottomSheet(
            title = "Pilih kategori",
            onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        ) {
            val dismissSheet = LocalSheetDismiss.current
            CategoryTileGrid(
                categories = state.categoryChoices,
                onSelect = { category -> dismissSheet { onEvent(TransactionFormEvent.CategorySelected(category)) } },
                isSelected = { it == state.category },
            )
        }

        TxSheet.NEW_CATEGORY -> NewCategorySheet(state, onEvent)

        TxSheet.VOICE -> VoiceInputSheet(state, dateLabel, onEvent)

        TxSheet.CAMERA -> CameraInputSheet(state, dateLabel, onEvent)

        null -> Unit
    }

    if (state.confirmDelete) {
        // Hapus membatalkan transaksi yang tersimpan, bukan isian yang sedang diubah.
        val sourceName = (state.originalSource ?: state.source)?.let(state.assets::labelOf) ?: "kantong terkait"
        val amount = (if (state.originalType != null) state.originalAmount else state.amountValue).toRupiah()
        val impactText = when (state.originalType ?: state.type) {
            TransactionType.EXPENSE -> "Saldo $sourceName akan dikembalikan $amount dan pemakaian bajet diperbarui."
            TransactionType.INCOME -> "Saldo $sourceName akan dikurangi $amount sesuai pencatatan awal."
            TransactionType.TRANSFER -> "Perpindahan dana sebesar $amount akan dibatalkan dan saldo kedua kantong dikembalikan."
        }
        StepBottomSheet(
            title = "Hapus transaksi ini?",
            titleLeading = {
                IconCircle(
                    icon = Icons.Rounded.Delete,
                    size = 32.dp,
                    containerColor = RupiKuColors.ErrorTint,
                    contentColor = RupiKuColors.Error,
                )
            },
            onClose = { onEvent(TransactionFormEvent.DeleteDismissed) },
            secondary = {
                val dismissSheet = LocalSheetDismiss.current
                DangerButton(
                    text = "Hapus transaksi",
                    onClick = { dismissSheet { onEvent(TransactionFormEvent.DeleteConfirmed) } },
                    filled = true,
                )
                OutlineButton(
                    text = "Batal",
                    onClick = { dismissSheet { onEvent(TransactionFormEvent.DeleteDismissed) } },
                )
            },
        ) {
            Text(
                impactText,
                style = RupiKuText.Body15,
                color = RupiKuColors.Secondary,
            )
        }
    }
}

@Composable
private fun VoiceInputSheet(
    state: TransactionFormUiState,
    dateLabel: String,
    onEvent: (TransactionFormEvent) -> Unit,
) {
    val isReview = state.voiceStage == VoiceCaptureStage.REVIEW
    StepBottomSheet(
        title = "Catat dengan suara",
        onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        primaryLabel = if (isReview) state.type.draftSaveLabel else null,
        primaryEnabled = !isReview || state.canSave,
        primaryMorphOnClick = isReview,
        primaryMorphStatus = state.saveStatus.takeIf { isReview },
        onPrimaryMorphErrorSettled = { onEvent(TransactionFormEvent.SaveSettled) },
        onPrimaryMorphSuccessSettled = { onEvent(TransactionFormEvent.SaveSettled) },
        dismissOnPrimary = false,
        message = state.message,
        onPrimary = { onEvent(TransactionFormEvent.SaveSmartDraft) },
        secondary = if (isReview) {
            {
                val dismissSheet = LocalSheetDismiss.current
                OutlineButton("Ubah detail", { dismissSheet { onEvent(TransactionFormEvent.AmountClicked) } })
                OutlineButton("Ulangi", { onEvent(TransactionFormEvent.VoiceRetryClicked) })
            }
        } else {
            null
        },
    ) {
        when (state.voiceStage) {
            VoiceCaptureStage.LISTENING -> VoiceListeningBody(state.voiceTranscript, state.voiceError, onEvent)
            VoiceCaptureStage.PROCESSING -> VoiceProcessingBody(state.voiceTranscript)
            VoiceCaptureStage.REVIEW -> FormDraftReviewBody(
                state = state,
                dateLabel = dateLabel,
                bannerText = "Terdeteksi dari suara: \"${state.voiceTranscript}\"",
                badgeText = null,
            )
        }
    }
}

private val TransactionType.draftSaveLabel: String
    get() = when (this) {
        TransactionType.EXPENSE -> "Simpan pengeluaran"
        TransactionType.INCOME -> "Simpan pemasukan"
        TransactionType.TRANSFER -> "Pindahkan"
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
                    .border(2.dp, Color.White.copy(alpha = 0.65f), CircleShape),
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

@Composable
private fun CameraInputSheet(
    state: TransactionFormUiState,
    dateLabel: String,
    onEvent: (TransactionFormEvent) -> Unit,
) {
    val isReview = state.cameraStage == CameraCaptureStage.REVIEW
    StepBottomSheet(
        title = "Foto / pilih struk",
        onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        primaryLabel = when (state.cameraStage) {
            CameraCaptureStage.CAPTURE -> "Ambil foto struk"
            CameraCaptureStage.REVIEW -> state.type.draftSaveLabel
            CameraCaptureStage.SCANNING -> null
        },
        primaryEnabled = !isReview || state.canSave,
        primaryMorphOnClick = isReview,
        primaryMorphStatus = state.saveStatus.takeIf { isReview },
        onPrimaryMorphErrorSettled = { onEvent(TransactionFormEvent.SaveSettled) },
        onPrimaryMorphSuccessSettled = { onEvent(TransactionFormEvent.SaveSettled) },
        dismissOnPrimary = false,
        message = state.message,
        onPrimary = {
            onEvent(if (isReview) TransactionFormEvent.SaveSmartDraft else TransactionFormEvent.TakePhotoClicked)
        },
        secondary = when (state.cameraStage) {
            CameraCaptureStage.CAPTURE -> {
                {
                    OutlineButton(
                        text = "Pilih gambar dari galeri",
                        onClick = { onEvent(TransactionFormEvent.PickPhotoClicked) },
                        leading = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    )
                }
            }
            CameraCaptureStage.REVIEW -> {
                {
                    val dismissSheet = LocalSheetDismiss.current
                    OutlineButton("Ubah detail", { dismissSheet { onEvent(TransactionFormEvent.AmountClicked) } })
                }
            }
            CameraCaptureStage.SCANNING -> null
        },
    ) {
        when (state.cameraStage) {
            CameraCaptureStage.CAPTURE -> CameraViewfinderBody()
            CameraCaptureStage.SCANNING -> ReceiptScanningBody()
            CameraCaptureStage.REVIEW -> FormDraftReviewBody(
                state = state,
                dateLabel = dateLabel,
                bannerText = "Struk terbaca & foto terlampir otomatis",
                badgeText = "1 foto",
            )
        }
    }
}

/** Kartu tinjau yang membaca field form. */
@Composable
private fun FormDraftReviewBody(
    state: TransactionFormUiState,
    dateLabel: String,
    bannerText: String,
    badgeText: String?,
) {
    val isTransfer = state.type == TransactionType.TRANSFER
    fun label(source: FundSource?) = source?.let(state.assets::labelOf) ?: "Belum dipilih"
    SmartDraftReviewBody(
        bannerText = bannerText,
        badgeText = badgeText,
        category = if (isTransfer) Category.TRANSFER else state.category ?: Category.LAINNYA,
        title = if (isTransfer) "Pindah dana" else state.category?.label ?: "Belum ada kategori",
        subtitle = "${state.type.label} · $dateLabel",
        amount = state.amountValue,
        rows = buildList {
            add("Catatan" to state.note.ifBlank { "-" })
            when (state.type) {
                TransactionType.EXPENSE -> add("Sumber dana" to label(state.source))
                TransactionType.INCOME -> add("Masuk ke" to label(state.source))
                TransactionType.TRANSFER -> {
                    add("Dari kantong" to label(state.source))
                    add("Ke kantong" to label(state.target))
                }
            }
            state.receiptUri?.let { add("Lampiran struk" to it.substringAfterLast('/')) }
        },
        highlightLastRow = state.receiptUri != null,
    )
    if (!state.canSave && state.saveStatus == SaveMorphStatus.IDLE) {
        Text(
            "Lengkapi kategori, nominal, atau sumber dana lewat Ubah detail.",
            style = RupiKuText.Caption13,
            color = RupiKuColors.Secondary,
        )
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
            .background(Brush.linearGradient(listOf(Color(0xFF1F2430), Color(0xFF10131A)))),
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
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Text(
                "Foto struk otomatis dilampirkan ke transaksi",
                style = RupiKuText.Small12,
                color = Color.White.copy(alpha = 0.74f),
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

@Composable
private fun SmartDraftReviewBody(
    bannerText: String,
    badgeText: String?,
    category: Category,
    title: String,
    subtitle: String,
    amount: Long,
    rows: List<Pair<String, String>>,
    highlightLastRow: Boolean = false,
) {
    val cardShape = RoundedCornerShape(RupiKuTokens.Radius.Lg)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(RupiKuColors.SafeTint)
            .padding(horizontal = RupiKuTokens.Space.Md, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        Icon(Icons.Rounded.Check, contentDescription = null, tint = RupiKuColors.Safe, modifier = Modifier.size(18.dp))
        Text(bannerText, style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Medium), color = RupiKuColors.Safe, modifier = Modifier.weight(1f))
        if (badgeText != null) {
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(RupiKuColors.White)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(badgeText, style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Safe)
            }
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(RupiKuColors.White)
            .border(1.dp, RupiKuColors.Line, cardShape)
            .padding(RupiKuTokens.Space.Lg),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            CategoryIcon(category, size = RupiKuTokens.Size.ListIcon)
            Column(Modifier.weight(1f)) {
                Text(title, style = RupiKuText.Title16, color = RupiKuColors.Ink)
                Text(subtitle, style = RupiKuText.Small12, color = RupiKuColors.Secondary)
            }
            Text(amount.toRupiah(), style = RupiKuText.Title16, color = RupiKuColors.Ink)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEachIndexed { idx, (label, value) ->
                val highlight = highlightLastRow && idx == rows.lastIndex
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, style = RupiKuText.Caption13, color = RupiKuColors.Secondary)
                    Text(
                        value,
                        style = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold),
                        color = if (highlight) RupiKuColors.BlueLight else RupiKuColors.Ink,
                    )
                }
            }
        }
    }
}

@Composable
private fun StepSourceSelectionSheet(
    state: TransactionFormUiState,
    dateLabel: String,
    onEvent: (TransactionFormEvent) -> Unit,
) {
    val isIncome = state.type == TransactionType.INCOME
    val category = state.category
    val hasSufficientOption = state.assets.any { asset ->
        asset.fundSourceOptions().any { it.balance >= state.amountValue }
    }
    val showTransferFirst = !state.isEditing && state.type == TransactionType.EXPENSE && state.saveStatus == SaveMorphStatus.IDLE &&
        (!hasSufficientOption || (state.source != null && !state.isSourceSufficient))

    StepBottomSheet(
        title = if (isIncome) "Masuk ke kantong" else "Pilih sumber dana",
        onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        primaryLabel = if (isIncome) "Simpan pemasukan" else "Simpan pengeluaran",
        primaryEnabled = state.canSave,
        primaryMorphOnClick = true,
        primaryMorphStatus = state.saveStatus,
        onPrimaryMorphErrorSettled = { onEvent(TransactionFormEvent.SaveSettled) },
        onPrimaryMorphSuccessSettled = { onEvent(TransactionFormEvent.SaveSettled) },
        message = state.message,
        onPrimary = { onEvent(TransactionFormEvent.SaveClicked) },
        secondary = if (showTransferFirst) {
            {
                val dismissSheet = LocalSheetDismiss.current
                OutlineButton("Pindah dana dulu", { dismissSheet { onEvent(TransactionFormEvent.TransferFirstClicked) } })
            }
        } else {
            null
        },
    ) {
        SummaryCard(
            icon = {
                if (category != null) {
                    CategoryIcon(category)
                } else {
                    Image(
                        painterResource(R.drawable.ic_pemasukan),
                        contentDescription = null,
                        modifier = Modifier.size(RupiKuTokens.Size.ListIcon),
                    )
                }
            },
            title = "${category?.label ?: "Pemasukan"} · $dateLabel",
            amount = state.amountValue,
        )
        FundSourcePicker(
            assets = state.assets,
            selected = state.source,
            onSelect = { onEvent(TransactionFormEvent.SourceSelected(it)) },
            minAmount = if (isIncome) 0 else state.amountValue,
            noteFor = { source ->
                if (!isIncome) {
                    category?.takeIf { source == state.budgetSources[it] }?.let { "Bajet ${it.label}" }
                } else {
                    null
                }
            },
        )
    }
}
