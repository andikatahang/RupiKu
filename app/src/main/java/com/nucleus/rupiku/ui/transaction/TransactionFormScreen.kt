package com.nucleus.rupiku.ui.transaction

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.AmountDisplay
import com.nucleus.rupiku.ui.components.AmountKeypad
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.CircleIconButton
import com.nucleus.rupiku.ui.components.FabMorphMotion
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.HeaderBackButton
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.KeypadFunction
import com.nucleus.rupiku.ui.components.MessageSnackbar
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.RupiKuDatePicker
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.SegmentedControl
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.components.squishyPress
import com.nucleus.rupiku.ui.components.tiltLiftCard
import com.nucleus.rupiku.ui.model.available
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlinx.coroutines.delay
import java.time.LocalDate

/** Ketukan ganda pada "Lanjut" tidak boleh mengenai tombol simpan yang muncul di tempat yang sama. */
private const val REVIEW_TAP_GUARD_MS = 400L

/**
 * Layar catat dan ubah transaksi: pengeluaran, pemasukan, dan pindah dana
 * (papan FormTransaksiF, NominalF, SumberDanaF, SaldoKurangF, FormPemasukanF, KantongTujuanF, FormPindahDanaF, UbahTransaksiF).
 */
@Composable
fun TransactionFormScreen(
    state: TransactionFormUiState,
    today: LocalDate,
    onEvent: (TransactionFormEvent) -> Unit,
    modifier: Modifier = Modifier,
    morphMotion: FabMorphMotion = FabMorphMotion.Settled,
    photo: ImageBitmap? = null,
) {
    // Selama menyimpan, ViewModel mengabaikan event ini sehingga tombol Kembali tidak berbuat apa-apa.
    BackHandler(enabled = state.isReviewing && !state.isEditing) { onEvent(TransactionFormEvent.ReviewClosed) }

    val dateLabel = if (state.date == today) "Hari ini" else IndoDate.short(state.date)
    val slideOffsetPx = with(LocalDensity.current) { 18.dp.roundToPx() }

    Box(modifier) {
        // Tinggi header berubah antar halaman; tanpa komposisi ulang, lembar tetap tergambar di posisi lamanya.
        key(state.isDetailPage) {
            HeaderSheetLayout(
                headerModifier = Modifier.graphicsLayer {
                    alpha = morphMotion.headerAlpha
                    translationY = morphMotion.headerTranslationY
                },
                sheetModifier = Modifier.graphicsLayer {
                    translationY = morphMotion.sheetTranslationY
                },
                sharedSheetKey = null,
                header = { TransactionFormHeader(state, onEvent) },
            ) {
                if (state.isDetailPage) {
                    EditTransactionPageBody(
                        state = state,
                        photo = photo,
                        slideOffsetPx = slideOffsetPx,
                        onEvent = onEvent,
                    )
                } else {
                    AnimatedContent(
                        targetState = state.type,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = morphMotion.contentAlpha
                                scaleX = morphMotion.contentScale
                                scaleY = morphMotion.contentScale
                                translationY = morphMotion.contentTranslationY
                            },
                        transitionSpec = {
                            val forward = targetState.ordinal > initialState.ordinal
                            val enter = fadeIn(tween(durationMillis = 190, delayMillis = 55, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(durationMillis = 220, delayMillis = 55, easing = FastOutSlowInEasing)) {
                                    if (forward) slideOffsetPx else -slideOffsetPx
                                }
                            val exit = fadeOut(tween(durationMillis = 110))
                            (enter togetherWith exit).using(SizeTransform(clip = false))
                        },
                        label = "transaction_type_body",
                    ) { type ->
                        val tabPrimaryLabel = when (type) {
                            TransactionType.TRANSFER -> "Lanjut"
                            TransactionType.EXPENSE, TransactionType.INCOME -> null
                        }

                        Column(Modifier.fillMaxSize()) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .padding(
                                        start = RupiKuTokens.Space.Screen,
                                        end = RupiKuTokens.Space.Screen,
                                        top = RupiKuTokens.Space.Xxl,
                                        bottom = RupiKuTokens.Space.Md,
                                    )
                                    .then(if (tabPrimaryLabel == null) Modifier.navigationBarsPadding() else Modifier),
                                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
                            ) {
                                when (type) {
                                    TransactionType.TRANSFER -> TransferKeypadBody(state, dateLabel, onEvent)
                                    TransactionType.EXPENSE -> ExpenseCategoryBody(state, onEvent)
                                    TransactionType.INCOME -> IncomeCategoryBody(state, onEvent)
                                }
                                if (tabPrimaryLabel == null) Spacer(Modifier.height(RupiKuTokens.Space.Lg))
                            }
                            if (tabPrimaryLabel != null) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(
                                            start = RupiKuTokens.Space.Screen,
                                            end = RupiKuTokens.Space.Screen,
                                            top = RupiKuTokens.Space.Sm,
                                            bottom = RupiKuTokens.Space.Md,
                                        ),
                                ) {
                                    PrimaryButton(
                                        text = tabPrimaryLabel,
                                        onClick = { onEvent(TransactionFormEvent.ReviewClicked) },
                                        enabled = state.canSave,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        MessageSnackbar(
            message = state.message.takeIf { state.sheet == null },
            onShown = { onEvent(TransactionFormEvent.MessageShown) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (state.isDetailPage || state.type == TransactionType.TRANSFER) 64.dp else 0.dp),
        )
    }

    if (state.needsAsset) {
        StepBottomSheet(
            title = "Belum ada aset",
            onClose = { onEvent(TransactionFormEvent.Back) },
            primaryLabel = "Tambah aset",
            onPrimary = { onEvent(TransactionFormEvent.AddAssetClicked) },
        ) {
            Text(
                "Tambahkan dulu bank, dompet digital, atau uang tunai supaya transaksi punya sumber dana.",
                style = RupiKuText.Body15,
                color = RupiKuColors.Secondary,
            )
        }
    } else {
        TransactionFormSheets(state, dateLabel, onEvent)
    }

    if (state.datePickerOpen) {
        RupiKuDatePicker(
            date = state.date,
            onPick = { onEvent(TransactionFormEvent.DatePicked(it)) },
            onDismiss = { onEvent(TransactionFormEvent.DateDismissed) },
        )
    }
}

@Composable
private fun TransactionFormHeader(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    if (state.isDetailPage) {
        TopBar(
            title = if (state.isEditing) "Ubah transaksi" else "Konfirmasi transaksi",
            onBack = { onEvent(if (state.isEditing) TransactionFormEvent.Back else TransactionFormEvent.ReviewClosed) },
        )
    } else {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            HeaderBackButton(onClick = { onEvent(TransactionFormEvent.Back) })
            Text(
                "Catat transaksi",
                style = RupiKuText.Title18,
                color = RupiKuColors.HeaderText,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            // Draf baru saat pengeluaran tertunda akan menghilangkannya.
            if (state.expenseDraft == null) {
                GlassHeaderActionButton(
                    icon = Icons.Rounded.PhotoCamera,
                    contentDescription = "Foto atau pilih struk",
                    onClick = { onEvent(TransactionFormEvent.CameraClicked) },
                )
                GlassHeaderActionButton(
                    icon = Icons.Rounded.Mic,
                    contentDescription = "Catat dengan suara",
                    onClick = { onEvent(TransactionFormEvent.VoiceClicked) },
                )
            }
        }
        SegmentedControl(
            options = TransactionType.entries.map { it.label },
            selectedIndex = state.type.ordinal,
            onSelect = { onEvent(TransactionFormEvent.TypeSelected(TransactionType.entries[it])) },
            dark = true,
            modifier = Modifier.padding(top = RupiKuTokens.Space.Md),
        )
    }
}

@Composable
private fun GlassHeaderActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(RupiKuTokens.Size.MinTouch)
            .squishyPress(interactionSource, isCircle = true)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val isDark = RupiKuColors.isDark
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (isDark) 0.10f else 0.45f))
                .border(1.dp, Color.White.copy(alpha = if (isDark) 0.22f else 0.78f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = if (isDark) RupiKuColors.WhiteStatic else RupiKuColors.BlueDark,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ExpenseCategoryBody(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    FieldLabel("Pilih kategori")
    CategoryTileGrid(
        categories = state.categoryChoices,
        onSelect = { onEvent(TransactionFormEvent.CategorySelected(it)) },
        isSelected = { it == state.category },
        onAddNew = { onEvent(TransactionFormEvent.NewCategoryClicked) },
    )
}

@Composable
private fun IncomeCategoryBody(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    FieldLabel("Pilih kategori")
    CategoryTileGrid(
        categories = state.categoryChoices,
        onSelect = { onEvent(TransactionFormEvent.CategorySelected(it)) },
        isSelected = { it == state.category },
        onAddNew = { onEvent(TransactionFormEvent.NewCategoryClicked) },
    )
}

@Composable
private fun TransferKeypadBody(
    state: TransactionFormUiState,
    dateLabel: String,
    onEvent: (TransactionFormEvent) -> Unit,
) {
    val sourceInsufficient = state.source != null && state.amountValue > 0 && !state.isSourceSufficient
    val samePocket = state.source != null && state.target == state.source
    val fromBalance = state.source?.let { state.assets.available(it).toRupiah() }
    val toBalance = state.target?.let { state.assets.available(it).toRupiah() }

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TransferPocketChip(
            caption = if (fromBalance != null) "Dari · $fromBalance" else "Dari kantong",
            label = state.source?.let(state.assets::labelOf) ?: "Pilih kantong",
            placeholder = state.source == null,
            isError = sourceInsufficient,
            onClick = { onEvent(TransactionFormEvent.SourceClicked) },
            modifier = Modifier.weight(1f),
        )
        val swapInteraction = remember { MutableInteractionSource() }
        Box(
            Modifier
                .size(RupiKuTokens.Size.CloseButton)
                .squishyPress(swapInteraction, isCircle = true)
                .clip(CircleShape)
                .background(RupiKuColors.Note)
                .border(1.dp, RupiKuColors.TileBorder, CircleShape)
                .clickable(
                    interactionSource = swapInteraction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Tukar kantong asal dan tujuan",
                ) {
                    onEvent(TransactionFormEvent.SwapTransferSources)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.SwapHoriz,
                contentDescription = "Tukar kantong",
                tint = RupiKuColors.Ink,
                modifier = Modifier.size(18.dp),
            )
        }
        TransferPocketChip(
            caption = if (toBalance != null) "Ke · $toBalance" else "Ke kantong",
            label = state.target?.let(state.assets::labelOf) ?: "Pilih kantong",
            placeholder = state.target == null,
            isError = samePocket,
            onClick = { onEvent(TransactionFormEvent.TargetClicked) },
            modifier = Modifier.weight(1f),
        )
    }

    val statusText = when {
        sourceInsufficient -> "Saldo asal tidak cukup"
        samePocket -> "Kantong tujuan harus beda"
        else -> "Tidak dihitung pengeluaran"
    }
    AmountDisplay(
        expression = state.amount,
        isError = sourceInsufficient,
        leading = {
            Text(
                statusText,
                style = RupiKuText.Small12.copy(
                    fontWeight = if (sourceInsufficient || samePocket) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (sourceInsufficient || samePocket) RupiKuColors.Error else RupiKuColors.Secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = RupiKuTokens.Space.Sm),
            )
        },
    )
    RupiKuTextField(
        value = state.note,
        onValueChange = { onEvent(TransactionFormEvent.NoteChanged(it)) },
        placeholder = "Catatan (opsional)",
        trailingIcon = Icons.Rounded.Edit,
        height = 44.dp,
    )
    AmountKeypad(
        onKey = { onEvent(TransactionFormEvent.KeypadPressed(it)) },
        function = KeypadFunction.Date(dateLabel) { onEvent(TransactionFormEvent.DateClicked) },
    )
}

@Composable
private fun TransferPocketChip(
    caption: String,
    label: String,
    placeholder: Boolean,
    isError: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Lg)
    val bg = if (isError) RupiKuColors.ErrorTint else RupiKuColors.White
    val borderColor = if (isError) RupiKuColors.Error else RupiKuColors.TileBorder
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier
            .tiltLiftCard(interactionSource = interactionSource, selected = false, shape = shape)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClickLabel = caption, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            caption,
            style = RupiKuText.Small12,
            color = if (isError) RupiKuColors.Error else RupiKuColors.Secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                label,
                style = RupiKuText.Caption13.copy(fontWeight = if (placeholder) FontWeight.Normal else FontWeight.Bold),
                color = if (placeholder) RupiKuColors.Placeholder else RupiKuColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = RupiKuColors.Secondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/**
 * Redesign Opsi 2 halaman Ubah Transaksi:
 * kartu ringkasan nominal (dengan switcher jenis + tombol ikon pensil membuka kalkulator custom),
 * kartu grup detail terpadu (Kategori, Sumber dana, Tanggal), kolom catatan pill, dan footer sejajar
 * tombol ikon hapus bulat + Simpan perubahan (morph loading → ceklis hijau).
 */
@Composable
private fun EditTransactionPageBody(
    state: TransactionFormUiState,
    photo: ImageBitmap?,
    slideOffsetPx: Int,
    onEvent: (TransactionFormEvent) -> Unit,
) {
    val receiptShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)
    val groupShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)
    var acceptsSave by remember { mutableStateOf(false) }
    LaunchedEffect(state.isReviewing) {
        if (state.isReviewing) {
            acceptsSave = false
            delay(REVIEW_TAP_GUARD_MS)
        }
        acceptsSave = true
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = RupiKuTokens.Space.Screen,
                    end = RupiKuTokens.Space.Screen,
                    top = RupiKuTokens.Space.Xxl,
                    bottom = RupiKuTokens.Space.Md,
                ),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
        ) {
            if (state.isReviewing) {
                if (state.missingFields.isNotEmpty()) {
                    NoticeBox("Belum terisi: ${state.missingFields.joinToString()}. Lengkapi dulu sebelum menyimpan.")
                } else {
                    NoticeBox(
                        "Cocokkan dulu isinya sebelum menyimpan.",
                        color = RupiKuColors.Secondary,
                        icon = Icons.Rounded.Info,
                    )
                }
            }
            photo?.let { ReceiptPhoto(it) }
            if (state.receiptItems.isNotEmpty()) ReceiptItems(state.receiptItems)

            // 1. Receipt Summary Card: Type Switcher + Nominal + circular icon-only Edit button
            Column(
                Modifier
                    .fillMaxWidth()
                    .fadeUpReveal(0)
                    .clip(receiptShape)
                    .background(RupiKuColors.Note)
                    .padding(RupiKuTokens.Space.Lg),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
            ) {
                SegmentedControl(
                    options = TransactionType.entries.map { it.label },
                    selectedIndex = state.type.ordinal,
                    onSelect = { onEvent(TransactionFormEvent.TypeSelected(TransactionType.entries[it])) },
                )

                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Nominal transaksi", style = RupiKuText.Caption13, color = RupiKuColors.Secondary)
                        AnimatedContent(
                            targetState = if (state.amountValue > 0) state.amountValue.toRupiah() else "Belum terisi",
                            transitionSpec = {
                                (slideInVertically(tween(200, easing = FastOutSlowInEasing)) { 10 } + fadeIn(tween(180))) togetherWith
                                    (slideOutVertically(tween(120)) { -10 } + fadeOut(tween(110)))
                            },
                            label = "edit_tx_nominal",
                        ) { formatted ->
                            Text(
                                formatted,
                                style = RupiKuText.Display28,
                                color = RupiKuColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    val editInteraction = remember { MutableInteractionSource() }
                    Box(
                        Modifier
                            .size(44.dp)
                            .squishyPress(editInteraction, isCircle = true)
                            .clip(CircleShape)
                            .background(RupiKuColors.White)
                            .border(1.dp, RupiKuColors.TileBorder, CircleShape)
                            .clickable(
                                interactionSource = editInteraction,
                                indication = null,
                                role = Role.Button,
                                onClickLabel = "Ubah nominal",
                                onClick = { onEvent(TransactionFormEvent.AmountClicked) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Ubah nominal",
                            tint = RupiKuColors.Ink,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (state.isReviewing && state.type != TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
                    FieldLabel("Nama produk")
                    RupiKuTextField(
                        value = state.itemName,
                        onValueChange = { onEvent(TransactionFormEvent.ItemNameChanged(it)) },
                        placeholder = state.category?.label ?: "Opsional",
                    )
                }
            }

            // 2. Grouped Detail Card (mengikuti transisi slide horizontal antar jenis transaksi)
            AnimatedContent(
                targetState = state.type,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    val enter = fadeIn(tween(durationMillis = 190, delayMillis = 45, easing = FastOutSlowInEasing)) +
                        slideInHorizontally(tween(durationMillis = 220, delayMillis = 45, easing = FastOutSlowInEasing)) {
                            if (forward) slideOffsetPx else -slideOffsetPx
                        }
                    val exit = fadeOut(tween(durationMillis = 110))
                    (enter togetherWith exit).using(SizeTransform(clip = false))
                },
                label = "edit_tx_grouped_details",
            ) { type ->
                Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md)) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .fadeUpReveal(1)
                            .clip(groupShape)
                            .background(RupiKuColors.White)
                            .border(1.dp, RupiKuColors.Line, groupShape)
                            .padding(horizontal = RupiKuTokens.Space.Lg),
                    ) {
                        when (type) {
                            TransactionType.EXPENSE -> {
                                EditDetailRow(
                                    label = "Kategori",
                                    value = state.category?.label ?: "Pilih kategori",
                                    placeholder = state.category == null,
                                    leading = state.category?.let { { CategoryIcon(it, size = 22.dp) } },
                                    onClick = { onEvent(TransactionFormEvent.CategoryFieldClicked) },
                                )
                                EditDetailDivider()
                                if (state.isReviewing) {
                                    EditDetailRow(
                                        label = "Bajet",
                                        value = state.category?.let { state.budgetNames[it] } ?: "-",
                                        onClick = null,
                                    )
                                    EditDetailDivider()
                                }
                                EditDetailRow(
                                    label = "Sumber dana",
                                    value = state.source?.let(state.assets::labelOf) ?: "Pilih kantong",
                                    supporting = state.source?.let { state.assets.available(it).toRupiah() },
                                    placeholder = state.source == null,
                                    isError = state.source != null && !state.isSourceSufficient,
                                    onClick = { onEvent(TransactionFormEvent.SourceClicked) },
                                )
                                EditDetailDivider()
                                EditDetailRow(
                                    label = "Tanggal",
                                    value = IndoDate.full(state.date),
                                    onClick = { onEvent(TransactionFormEvent.DateClicked) },
                                )
                            }

                            TransactionType.INCOME -> {
                                EditDetailRow(
                                    label = "Kategori",
                                    value = state.category?.label ?: "Pilih kategori",
                                    placeholder = state.category == null,
                                    leading = state.category?.let { { CategoryIcon(it, size = 22.dp) } },
                                    onClick = { onEvent(TransactionFormEvent.CategoryFieldClicked) },
                                )
                                EditDetailDivider()
                                EditDetailRow(
                                    label = "Masuk ke",
                                    value = state.source?.let(state.assets::labelOf) ?: "Pilih kantong",
                                    supporting = state.source?.let { state.assets.available(it).toRupiah() },
                                    placeholder = state.source == null,
                                    isError = state.source != null && !state.isSourceSufficient,
                                    onClick = { onEvent(TransactionFormEvent.SourceClicked) },
                                )
                                EditDetailDivider()
                                EditDetailRow(
                                    label = "Tanggal",
                                    value = IndoDate.full(state.date),
                                    onClick = { onEvent(TransactionFormEvent.DateClicked) },
                                )
                            }

                            TransactionType.TRANSFER -> {
                                EditDetailRow(
                                    label = "Dari kantong",
                                    value = state.source?.let(state.assets::labelOf) ?: "Pilih kantong",
                                    supporting = state.source?.let { state.assets.available(it).toRupiah() },
                                    placeholder = state.source == null,
                                    isError = state.source != null && !state.isSourceSufficient,
                                    onClick = { onEvent(TransactionFormEvent.SourceClicked) },
                                )
                                EditDetailDivider()
                                EditDetailRow(
                                    label = "Ke kantong",
                                    value = state.target?.let(state.assets::labelOf) ?: "Pilih kantong",
                                    supporting = state.target?.let { state.assets.available(it).toRupiah() },
                                    placeholder = state.target == null,
                                    isError = state.source != null && state.target == state.source,
                                    onClick = { onEvent(TransactionFormEvent.TargetClicked) },
                                )
                                EditDetailDivider()
                                EditDetailRow(
                                    label = "Tanggal",
                                    value = IndoDate.full(state.date),
                                    onClick = { onEvent(TransactionFormEvent.DateClicked) },
                                )
                            }
                        }
                    }

                    val selectedSource = state.source
                    if (selectedSource != null && !state.isSourceSufficient) {
                        NoticeBox(
                            "Saldo ${state.assets.labelOf(selectedSource).replace(" · ", " ")} tidak cukup.",
                            color = RupiKuColors.Error,
                        )
                    } else if (type == TransactionType.TRANSFER && state.source != null && state.target == state.source) {
                        NoticeBox("Kantong asal dan tujuan harus berbeda.", color = RupiKuColors.Error)
                    } else if (type == TransactionType.TRANSFER) {
                        NoticeBox("Pindah dana tidak dihitung sebagai pengeluaran.", color = RupiKuColors.Secondary, icon = Icons.Rounded.Info)
                    }
                }
            }

            // 3. Note Pill Field (seragam Full Pill Crisp Outline)
            RupiKuTextField(
                value = state.note,
                onValueChange = { onEvent(TransactionFormEvent.NoteChanged(it)) },
                placeholder = "Catatan (opsional)",
                trailingIcon = Icons.Rounded.Edit,
                modifier = Modifier.fadeUpReveal(2),
            )

            if (state.isReviewing && !state.isEditing) {
                if (state.offersTransferFirst) {
                    OutlineButton("Pindah dana dulu", { onEvent(TransactionFormEvent.TransferFirstClicked) })
                }
                if (state.inputSource == InputSource.VOICE) {
                    OutlineButton("Ulangi suara", { onEvent(TransactionFormEvent.VoiceClicked) })
                }
                if (state.receiptUri != null) {
                    OutlineButton("Ganti foto struk", { onEvent(TransactionFormEvent.CameraClicked) })
                }
            }
        }

        // Split Bottom Footer: Icon-only Circular Delete + Morph Save Button
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    start = RupiKuTokens.Space.Screen,
                    end = RupiKuTokens.Space.Screen,
                    top = RupiKuTokens.Space.Sm,
                    bottom = RupiKuTokens.Space.Md,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            if (state.isEditing) {
                val deleteInteraction = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .size(50.dp)
                        .squishyPress(deleteInteraction, isCircle = true)
                        .clip(CircleShape)
                        .background(RupiKuColors.ErrorTint)
                        .border(1.dp, RupiKuColors.Error.copy(alpha = 0.18f), CircleShape)
                        .clickable(
                            interactionSource = deleteInteraction,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = "Hapus transaksi",
                            onClick = { onEvent(TransactionFormEvent.DeleteClicked) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Hapus transaksi",
                        tint = RupiKuColors.Error,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            PrimaryButton(
                text = when {
                    state.isEditing -> "Simpan perubahan"
                    state.type == TransactionType.EXPENSE -> "Simpan pengeluaran"
                    state.type == TransactionType.INCOME -> "Simpan pemasukan"
                    else -> "Pindahkan"
                },
                onClick = { if (acceptsSave) onEvent(TransactionFormEvent.SaveClicked) },
                enabled = state.canSave,
                morphOnClick = true,
                morphStatus = state.saveStatus,
                onMorphErrorSettled = { onEvent(TransactionFormEvent.SaveSettled) },
                onMorphSuccessSettled = { onEvent(TransactionFormEvent.SaveSettled) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun EditDetailRow(
    label: String,
    value: String,
    onClick: (() -> Unit)?,
    supporting: String? = null,
    placeholder: Boolean = false,
    isError: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = RupiKuTokens.Size.RowSingle)
            .then(
                if (onClick != null) {
                    Modifier.squishyClickable(onClickLabel = "Ubah $label", onClick = onClick)
                } else {
                    // Baris yang hanya dibaca: label dan nilainya diucapkan sekaligus, bukan sebagai tombol.
                    Modifier.semantics(mergeDescendants = true) {}
                },
            )
            .padding(vertical = RupiKuTokens.Space.Md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Text(
            label,
            style = RupiKuText.Body15,
            color = if (isError) RupiKuColors.Error else RupiKuColors.Secondary,
        )
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading?.invoke()
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    value,
                    style = RupiKuText.Body15.copy(fontWeight = if (placeholder) FontWeight.Normal else FontWeight.SemiBold),
                    color = when {
                        isError -> RupiKuColors.Error
                        placeholder -> RupiKuColors.Placeholder
                        else -> RupiKuColors.Ink
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (supporting != null) {
                    Text(
                        supporting,
                        style = RupiKuText.Small12,
                        color = if (isError) RupiKuColors.Error else RupiKuColors.Secondary,
                        maxLines = 1,
                    )
                }
            }
            if (onClick != null) {
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = if (isError) RupiKuColors.Error else RupiKuColors.Secondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun EditDetailDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun TransactionFormExpensePreview() = RupiKuTheme {
    TransactionFormScreen(
        TransactionFormUiState(
            date = SampleData.today,
            assets = SampleData.assets,
            budgetSources = mapOf(Category.MAKANAN to SampleData.bcaUtama),
        ),
        today = SampleData.today,
        onEvent = {},
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun TransactionFormIncomePreview() = RupiKuTheme {
    TransactionFormScreen(
        TransactionFormUiState(
            date = SampleData.today,
            assets = SampleData.assets,
            type = TransactionType.INCOME,
            amount = KeypadExpression.of(1_000_000),
        ),
        today = SampleData.today,
        onEvent = {},
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun TransactionFormTransferPreview() = RupiKuTheme {
    TransactionFormScreen(
        TransactionFormUiState(
            date = SampleData.today,
            assets = SampleData.assets,
            type = TransactionType.TRANSFER,
            amount = KeypadExpression.of(150_000),
            source = SampleData.bcaUtama,
            target = SampleData.gopayUtama,
        ),
        today = SampleData.today,
        onEvent = {},
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun TransactionFormEditPreview() = RupiKuTheme {
    TransactionFormScreen(
        TransactionFormUiState(
            date = SampleData.today.minusDays(2),
            assets = SampleData.assets,
            editingId = 3L,
            type = TransactionType.EXPENSE,
            category = Category.TRANSPORTASI,
            amount = KeypadExpression.of(150_000),
            note = "Servis motor",
            source = SampleData.bcaUtama,
        ),
        today = SampleData.today,
        onEvent = {},
    )
}
