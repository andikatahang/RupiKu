package com.nucleus.rupiku.ui.subscription

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.AmountKeypadSheet
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.DataLoadContainer
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.FundSourcePicker
import com.nucleus.rupiku.ui.components.HeaderIconButton
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.KeypadFunction
import com.nucleus.rupiku.ui.components.ListRow
import com.nucleus.rupiku.ui.components.PillButton
import com.nucleus.rupiku.ui.components.PillStyle
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.SegmentedControl
import com.nucleus.rupiku.ui.components.SelectField
import com.nucleus.rupiku.ui.components.RupiKuDatePicker
import com.nucleus.rupiku.ui.components.SHARED_PANEL_DURATION_MS
import com.nucleus.rupiku.ui.components.SharedTransitionKeys
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.SummaryCard
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BillUi
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import java.time.LocalDate

/** Layar daftar langganan dan alur tambah langganan (papan LanggananF, FormLanggananF, LanggananNominalF, LanggananSumberF). */
@Composable
fun SubscriptionScreen(
    state: SubscriptionUiState,
    onEvent: (SubscriptionEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val form = state.form
    val inForm = form != null
    // Back sistem keluar dari form dulu, sama seperti tombol Kembali.
    BackHandler(enabled = inForm) { onEvent(SubscriptionEvent.Back) }

    HeaderSheetLayout(
        modifier = modifier,
        sharedSheetKey = SharedTransitionKeys.WHITE_PANEL,
        header = {
            AnimatedContent(
                targetState = inForm,
                transitionSpec = {
                    fadeIn(tween(SHARED_PANEL_DURATION_MS, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(SHARED_PANEL_DURATION_MS / 2, easing = FastOutSlowInEasing))
                },
                label = "subscription_topbar_switch",
            ) { showingForm ->
                TopBar(
                    title = if (showingForm) "Langganan baru" else "Langganan",
                    onBack = { onEvent(SubscriptionEvent.Back) },
                    actions = if (showingForm) null else {
                        {
                            HeaderIconButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "Langganan baru",
                                onClick = { onEvent(SubscriptionEvent.AddClicked) },
                            )
                        }
                    },
                )
            }
            AnimatedVisibility(
                visible = !inForm,
                enter = fadeIn(tween(SHARED_PANEL_DURATION_MS, easing = FastOutSlowInEasing)) +
                    expandVertically(
                        animationSpec = tween(SHARED_PANEL_DURATION_MS, easing = FastOutSlowInEasing),
                        expandFrom = Alignment.Top,
                        clip = false,
                    ),
                exit = fadeOut(tween(SHARED_PANEL_DURATION_MS / 2, easing = FastOutSlowInEasing)) +
                    shrinkVertically(
                        animationSpec = tween(SHARED_PANEL_DURATION_MS, easing = FastOutSlowInEasing),
                        shrinkTowards = Alignment.Top,
                        clip = false,
                    ),
                label = "subscription_summary_visibility",
            ) {
                SubscriptionMonthSummary(state = state)
            }
        },
    ) {
        DataLoadContainer(state.loadStatus, onRetry = { onEvent(SubscriptionEvent.RetryClicked) }) {
            AnimatedContent(
                targetState = inForm,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    fadeIn(tween(SHARED_PANEL_DURATION_MS, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(SHARED_PANEL_DURATION_MS / 2, easing = FastOutSlowInEasing))
                },
                label = "subscription_sheet_switch",
            ) { showingForm ->
                if (showingForm) {
                    SubscriptionCategoryPickerContent(
                        categories = state.categoryChoices,
                        selectedCategory = form?.category,
                        onSelect = { onEvent(SubscriptionEvent.CategorySelected(it)) },
                    )
                } else {
                    SubscriptionBillListContent(state = state)
                }
            }
        }
    }

    if (form != null) {
        val category = form.category
        if (category != null) {
            when (form.sheet) {
                SubSheet.DETAILS -> SubscriptionDetailsSheet(form = form, category = category, onEvent = onEvent)
                SubSheet.SOURCE -> SubscriptionSourceSheet(state = state, form = form, category = category, onEvent = onEvent)
                null -> Unit
            }
        }

        if (form.datePickerOpen) {
            RupiKuDatePicker(
                date = form.dueDate,
                onPick = { onEvent(SubscriptionEvent.DueDatePicked(it)) },
                onDismiss = { onEvent(SubscriptionEvent.DueDateDismissed) },
            )
        }
    }
}

@Composable
private fun SubscriptionMonthSummary(state: SubscriptionUiState) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = RupiKuTokens.Space.Xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Tagihan ${IndoDate.monthName(state.today)}",
            style = RupiKuText.Label14,
            color = RupiKuColors.GlassText,
        )
        Text(
            state.monthTotal.toRupiah(),
            style = RupiKuText.Display36,
            color = RupiKuColors.HeaderText,
            modifier = Modifier.padding(top = RupiKuTokens.Space.Xs),
        )
        Spacer(Modifier.height(RupiKuTokens.Space.Md))
        PillButton(
            text = "Belum dibayar ${state.unpaidTotal.toRupiah()}",
            onClick = null,
            style = PillStyle.Glass,
            height = RupiKuTokens.Size.PillSmall,
        )
    }
}

@Composable
private fun SubscriptionBillListContent(state: SubscriptionUiState) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = RupiKuTokens.Space.Screen, end = RupiKuTokens.Space.Screen, top = RupiKuTokens.Space.Xxl),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
    ) {
        if (state.sortedBills.isEmpty()) {
            Text(
                "Belum ada langganan.",
                style = RupiKuText.Body15,
                color = RupiKuColors.Secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = RupiKuTokens.Space.Xxl),
            )
        } else {
            state.sortedBills.forEachIndexed { index, bill ->
                SubscriptionBillRow(
                    bill = bill,
                    today = state.today,
                    assets = state.assets,
                    modifier = Modifier.fadeUpReveal(index),
                )
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .fadeUpReveal(state.sortedBills.size)
                .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
                .background(RupiKuColors.Note)
                .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Md),
        ) {
            Text(
                "Tagihan muncul di Beranda 3 hari sebelum jatuh tempo.",
                style = RupiKuText.Caption13,
                color = RupiKuColors.Secondary,
            )
        }
        Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Space.Xxl))
    }
}

@Composable
private fun SubscriptionCategoryPickerContent(
    categories: List<Category>,
    selectedCategory: Category?,
    onSelect: (Category) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = RupiKuTokens.Space.Screen,
                end = RupiKuTokens.Space.Screen,
                top = RupiKuTokens.Space.Xxl,
                bottom = RupiKuTokens.Space.Xxl,
            )
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        FieldLabel("Pilih kategori")
        CategoryTileGrid(
            onSelect = onSelect,
            categories = categories,
            isSelected = { it == selectedCategory },
        )
    }
}

@Composable
private fun SubscriptionBillRow(bill: BillUi, today: LocalDate, assets: List<AssetUi>, modifier: Modifier = Modifier) {
    val dueLabel = if (bill.period == BillingPeriod.MONTHLY) "tgl ${bill.dueDay}" else IndoDate.short(bill.nextDueDate)
    val sourceLabel = assets.labelOf(bill.source).replace(" · ", " ")
    val unpaid = bill.isUnpaid(today)
    val badgeText = when {
        !unpaid -> "Lunas · ${IndoDate.short(bill.nextDueDate)}"
        bill.period == BillingPeriod.YEARLY -> IndoDate.short(bill.nextDueDate)
        else -> IndoDate.relativeDue(today, bill.nextDueDate)
    }
    val badgeColor = when {
        !unpaid -> RupiKuColors.Safe
        bill.period == BillingPeriod.YEARLY -> RupiKuColors.Secondary
        else -> RupiKuColors.Warning
    }

    ListRow(
        title = bill.name,
        subtitle = "${bill.period.label} · $dueLabel · $sourceLabel",
        modifier = modifier,
        leading = { CategoryIcon(bill.category) },
        trailing = {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    bill.amount.toRupiah(),
                    style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold),
                    color = RupiKuColors.Ink,
                )
                Text(
                    badgeText,
                    style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                    color = badgeColor,
                    modifier = Modifier.padding(top = RupiKuTokens.Space.Xs),
                )
            }
        },
    )
}

@Composable
private fun SubscriptionDetailsSheet(
    form: SubscriptionForm,
    category: Category,
    onEvent: (SubscriptionEvent) -> Unit,
) {
    AmountKeypadSheet(
        title = category.label,
        titleLeading = { CategoryIcon(category, size = 24.dp) },
        onClose = { onEvent(SubscriptionEvent.CloseSheet) },
        expression = form.amount,
        onKey = { onEvent(SubscriptionEvent.KeypadPressed(it)) },
        function = KeypadFunction.Clear,
        primaryLabel = "Selesai",
        primaryEnabled = form.canContinue,
        onPrimary = { onEvent(SubscriptionEvent.DetailsDone) },
        amountCaption = "Total tagihan",
        above = {
            Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
                FieldLabel("Nama tagihan")
                RupiKuTextField(
                    value = form.name,
                    onValueChange = { onEvent(SubscriptionEvent.NameChanged(it)) },
                    placeholder = "Contoh: Netflix",
                    trailingIcon = Icons.Rounded.Edit,
                    height = 44.dp,
                )
            }
        },
        below = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
            ) {
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
                ) {
                    FieldLabel("Periode")
                    SegmentedControl(
                        options = BillingPeriod.entries.map { it.label },
                        selectedIndex = form.period.ordinal,
                        onSelect = { onEvent(SubscriptionEvent.PeriodSelected(BillingPeriod.entries[it])) },
                    )
                }
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
                ) {
                    FieldLabel("Jatuh tempo")
                    SelectField(
                        text = IndoDate.short(form.dueDate),
                        onClick = { onEvent(SubscriptionEvent.DueDateClicked) },
                        trailingIcon = Icons.Rounded.CalendarToday,
                    )
                }
            }
        },
    )
}

@Composable
private fun SubscriptionSourceSheet(
    state: SubscriptionUiState,
    form: SubscriptionForm,
    category: Category,
    onEvent: (SubscriptionEvent) -> Unit,
) {
    StepBottomSheet(
        title = "Sumber dana pembayaran",
        onClose = { onEvent(SubscriptionEvent.CloseSheet) },
        primaryLabel = "Simpan langganan",
        primaryEnabled = form.canSave,
        primaryMorphOnClick = true,
        primaryMorphStatus = state.saveStatus,
        onPrimaryMorphErrorSettled = { onEvent(SubscriptionEvent.SaveSettled) },
        onPrimaryMorphSuccessSettled = { onEvent(SubscriptionEvent.SaveSettled) },
        message = state.message,
        onPrimary = { onEvent(SubscriptionEvent.SaveClicked) },
    ) {
        SummaryCard(
            icon = { CategoryIcon(category) },
            title = "${form.name} · ${form.period.label.lowercase()}, tgl ${form.dueDate.dayOfMonth}",
            amount = form.amountValue,
        )
        FundSourcePicker(
            assets = state.assets,
            selected = form.source,
            onSelect = { onEvent(SubscriptionEvent.SourceSelected(it)) },
        )
    }
}

private val sampleListState = SubscriptionUiState(
    today = SampleData.today,
    bills = SampleData.bills,
    assets = SampleData.assets,
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun SubscriptionListPreview() = RupiKuTheme {
    SubscriptionScreen(sampleListState, {})
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun SubscriptionFormPreview() = RupiKuTheme {
    SubscriptionScreen(
        sampleListState.copy(form = SubscriptionForm(dueDate = SampleData.today)),
        {},
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun SubscriptionDetailsPreview() = RupiKuTheme {
    SubscriptionScreen(
        sampleListState.copy(
            form = SubscriptionForm(
                dueDate = LocalDate.of(2026, 12, 20),
                category = Category.HIBURAN,
                sheet = SubSheet.DETAILS,
                name = "Netflix",
                amount = KeypadExpression.of(54_000),
            ),
        ),
        {},
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun SubscriptionSourcePreview() = RupiKuTheme {
    SubscriptionScreen(
        sampleListState.copy(
            form = SubscriptionForm(
                dueDate = LocalDate.of(2026, 12, 20),
                category = Category.HIBURAN,
                sheet = SubSheet.SOURCE,
                name = "Netflix",
                amount = KeypadExpression.of(54_000),
                source = SampleData.bcaUtama,
            ),
        ),
        {},
    )
}
