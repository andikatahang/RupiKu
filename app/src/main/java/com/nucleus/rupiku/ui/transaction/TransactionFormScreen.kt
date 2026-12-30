package com.nucleus.rupiku.ui.transaction

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.CircleIconButton
import com.nucleus.rupiku.ui.components.FabMorphMotion
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.HeaderBackButton
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.MessageSnackbar
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.RupiKuDatePicker
import com.nucleus.rupiku.ui.components.SegmentedControl
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.components.squishyPress
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import java.time.LocalDate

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

    // Lapisan sendiri: lapisan clip di FabRadialBloomContainer tidak digambar ulang saat form berganti ke halaman konfirmasi.
    Box(modifier.graphicsLayer {}) {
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
                TransactionDetailPage(
                    state = state,
                    photo = photo,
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
                                TransactionType.EXPENSE, TransactionType.INCOME -> CategoryBody(state, onEvent)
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

        MessageSnackbar(
            message = state.message.takeIf { state.sheet == null },
            onShown = { onEvent(TransactionFormEvent.MessageShown) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (state.isDetailPage || state.type == TransactionType.TRANSFER) 64.dp else 0.dp),
        )
    }

    TransactionFormSheets(state, dateLabel, onEvent)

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
        val showRetakeVoice = state.isReviewing && !state.isEditing && state.inputSource == InputSource.VOICE
        val showRetakePhoto = state.isReviewing && !state.isEditing && state.receiptUri != null
        TopBar(
            title = if (state.isEditing) "Ubah transaksi" else "Konfirmasi transaksi",
            onBack = { onEvent(if (state.isEditing) TransactionFormEvent.Back else TransactionFormEvent.ReviewClosed) },
            actions = if (showRetakeVoice || showRetakePhoto) {
                {
                    if (showRetakePhoto) {
                        GlassIconButton(
                            icon = Icons.Rounded.PhotoCamera,
                            contentDescription = "Ganti foto struk",
                            onClick = { onEvent(TransactionFormEvent.CameraClicked) },
                        )
                    } else if (showRetakeVoice) {
                        GlassIconButton(
                            icon = Icons.Rounded.Mic,
                            contentDescription = "Ulangi suara",
                            onClick = { onEvent(TransactionFormEvent.VoiceClicked) },
                        )
                    }
                }
            } else {
                null
            },
        )

        val sourceLabel = when {
            state.receiptUri != null -> "${state.type.label} · Scan struk"
            state.inputSource == InputSource.VOICE -> "${state.type.label} · Suara"
            else -> state.type.label
        }
        val editInteraction = remember { MutableInteractionSource() }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = RupiKuTokens.Space.Md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(RupiKuColors.GlassButton)
                    .border(1.dp, RupiKuColors.GlassButtonBorder, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    sourceLabel,
                    style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                    color = RupiKuColors.GlassButtonContent,
                )
            }
            Row(
                Modifier
                    .squishyPress(editInteraction)
                    .clickable(
                        interactionSource = editInteraction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Ubah nominal",
                        onClick = { onEvent(TransactionFormEvent.AmountClicked) },
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    if (state.amountValue > 0) state.amountValue.toRupiah() else "Belum terisi",
                    style = RupiKuText.Display36,
                    color = RupiKuColors.HeaderText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(RupiKuColors.GlassButton)
                        .border(1.dp, RupiKuColors.GlassButtonBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "Ubah nominal",
                        tint = RupiKuColors.GlassButtonContent,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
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
                GlassIconButton(
                    icon = Icons.Rounded.PhotoCamera,
                    contentDescription = "Foto atau pilih struk",
                    onClick = { onEvent(TransactionFormEvent.CameraClicked) },
                )
                GlassIconButton(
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
private fun GlassIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) = CircleIconButton(
    icon = icon,
    contentDescription = contentDescription,
    onClick = onClick,
    size = 38.dp,
    containerColor = RupiKuColors.GlassButton,
    contentColor = RupiKuColors.GlassButtonContent,
    borderColor = RupiKuColors.GlassButtonBorder,
)

@Composable
private fun CategoryBody(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    FieldLabel("Pilih kategori")
    CategoryTileGrid(
        categories = state.categoryChoices,
        onSelect = { onEvent(TransactionFormEvent.CategorySelected(it)) },
        isSelected = { it == state.category },
        onAddNew = { onEvent(TransactionFormEvent.NewCategoryClicked) },
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun TransactionFormExpensePreview() = RupiKuTheme {
    TransactionFormScreen(
        TransactionFormUiState(
            date = SampleData.today,
            assets = SampleData.assets,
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
