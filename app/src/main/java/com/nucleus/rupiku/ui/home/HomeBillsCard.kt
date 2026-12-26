package com.nucleus.rupiku.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.FundSourcePicker
import com.nucleus.rupiku.ui.components.LocalSheetDismiss
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BillUi
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import java.time.LocalDate

private const val MaxHomeVisibleBills = 3

/** Kartu tagihan belum dibayar di Beranda: maksimal 3 tagihan terdekat + tombol Lihat detail. */
@Composable
fun HomeBillsCard(state: HomeUiState, onEvent: (HomeEvent) -> Unit, modifier: Modifier = Modifier) {
    val unpaid = state.unpaidBills
    val visibleBills = unpaid.take(MaxHomeVisibleBills)
    val remainingCount = (unpaid.size - visibleBills.size).coerceAtLeast(0)
    Column(
        modifier
            .fillMaxWidth()
            .clip(cardShape)
            .border(1.dp, RupiKuColors.Line, cardShape),
    ) {
        if (unpaid.isEmpty()) {
            Text(
                "Tidak ada tagihan dalam waktu dekat",
                style = RupiKuText.Body15,
                color = RupiKuColors.Secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Xxl),
            )
            CardDivider()
            BillsViewDetailFooter(
                label = "Lihat detail",
                onClick = { onEvent(HomeEvent.ManageSubscriptionsClicked) },
            )
        } else {
            BillsHeader(state.unpaidTotal)
            visibleBills.forEachIndexed { index, bill ->
                CardDivider()
                UnpaidBillRow(
                    bill = bill,
                    today = state.today,
                    assets = state.assets,
                    onPay = { onEvent(HomeEvent.PayBillClicked(bill.id)) },
                    modifier = Modifier.fadeUpReveal(index),
                )
            }
            CardDivider()
            BillsViewDetailFooter(
                label = if (remainingCount > 0) "Lihat detail (+$remainingCount lainnya)" else "Lihat detail",
                onClick = { onEvent(HomeEvent.ManageSubscriptionsClicked) },
            )
        }
    }
}

@Composable
private fun BillsViewDetailFooter(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .squishyClickable(onClickLabel = "Lihat detail langganan", onClick = onClick)
            .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = RupiKuText.LabelStrong14,
            color = RupiKuColors.BlueLight,
        )
    }
}

@Composable
private fun BillsHeader(total: Long) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(RupiKuColors.EmptyCard)
            .padding(RupiKuTokens.Space.Lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Image(
            painterResource(R.drawable.ic_tagihan),
            contentDescription = null,
            modifier = Modifier.size(RupiKuTokens.Size.ListIcon),
        )
        Text(
            "Tagihan terdekat",
            style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold),
            color = RupiKuColors.Ink,
            modifier = Modifier.weight(1f),
        )
        Text(total.toRupiah(), style = RupiKuText.Title16, color = RupiKuColors.Ink)
    }
}

@Composable
private fun UnpaidBillRow(bill: BillUi, today: LocalDate, assets: List<AssetUi>, onPay: () -> Unit, modifier: Modifier = Modifier) {
    val isMonthly = bill.period == BillingPeriod.MONTHLY
    val badgeText = if (isMonthly) IndoDate.relativeDue(today, bill.nextDueDate) else bill.period.label
    val badgeTextColor = if (isMonthly) RupiKuColors.Warning else RupiKuColors.Secondary
    val sourceLabel = assets.labelOf(bill.source).replace(" · ", " ")

    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        CategoryIcon(bill.category)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
            ) {
                Text(
                    bill.name,
                    style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold),
                    color = RupiKuColors.Ink,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    badgeText,
                    style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                    color = badgeTextColor,
                )
            }
            Text(
                "${IndoDate.short(bill.nextDueDate)} · $sourceLabel",
                style = RupiKuText.Caption13,
                color = RupiKuColors.Secondary,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs)) {
            Text(bill.amount.toRupiah(), style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Ink)
            Box(
                Modifier
                    .size(RupiKuTokens.Size.MinTouch)
                    .clip(CircleShape)
                    .squishyClickable(isCircle = true, onClickLabel = "Bayar ${bill.name}", onClick = onPay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Payments,
                    contentDescription = "Bayar ${bill.name}",
                    tint = RupiKuColors.Ink,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun CardDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
}

@Composable
fun PayBillSheet(state: HomeUiState, paying: BillUi, onEvent: (HomeEvent) -> Unit) {
    StepBottomSheet(
        title = "Bayar tagihan",
        onClose = { onEvent(HomeEvent.PayClosed) },
        primaryLabel = "Bayar ${paying.amount.toRupiah()}",
        primaryEnabled = state.canPay,
        primaryMorphOnClick = true,
        primaryMorphStatus = state.saveStatus,
        onPrimaryMorphErrorSettled = { onEvent(HomeEvent.SaveSettled) },
        onPrimaryMorphSuccessSettled = { onEvent(HomeEvent.SaveSettled) },
        message = state.message,
        onPrimary = { onEvent(HomeEvent.PayConfirmed) },
        secondary = if (state.canPay) {
            null
        } else {
            {
                val dismissSheet = LocalSheetDismiss.current
                OutlineButton("Pindah dana dulu", { dismissSheet { onEvent(HomeEvent.PayTransferFirstClicked) } })
            }
        },
    ) {
        val shortSource = state.payingSource
        if (shortSource != null && !state.canPay) {
            NoticeBox(
                "Saldo ${state.assets.labelOf(shortSource).replace(" · ", " ")} tidak cukup.",
                color = RupiKuColors.Error,
            )
        }
        val summaryShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(summaryShape)
                .background(RupiKuColors.Note)
                .padding(RupiKuTokens.Space.Lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            CategoryIcon(paying.category)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs)) {
                Text(paying.name, style = RupiKuText.Title16, color = RupiKuColors.Ink)
                Text(
                    "Jatuh tempo ${IndoDate.short(paying.nextDueDate)} · ${IndoDate.relativeDue(state.today, paying.nextDueDate)}",
                    style = RupiKuText.Caption13,
                    color = RupiKuColors.Secondary,
                )
            }
            Text(paying.amount.toRupiah(), style = RupiKuText.Title16, color = RupiKuColors.Ink)
        }

        Column(Modifier.fillMaxWidth()) {
            BillInfoRow("Kategori") {
                Text(paying.category.label, style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
            }
            CardDivider()
            BillInfoRow("Dari kantong") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
                ) {
                    Text(
                        state.payingSource?.let(state.assets::labelOf).orEmpty(),
                        style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold),
                        color = RupiKuColors.Ink,
                    )
                    Box(
                        Modifier
                            .defaultMinSize(minWidth = RupiKuTokens.Size.MinTouch, minHeight = RupiKuTokens.Size.MinTouch)
                            .clip(RoundedCornerShape(RupiKuTokens.Radius.Sm))
                            .squishyClickable { onEvent(HomeEvent.PaySourceClicked) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Ganti",
                            style = RupiKuText.LabelStrong14,
                            color = RupiKuColors.BlueLight,
                            modifier = Modifier.padding(horizontal = RupiKuTokens.Space.Xs),
                        )
                    }
                }
            }
            CardDivider()
            BillInfoRow("Tanggal bayar") {
                Text(IndoDate.full(state.today), style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
            }
            CardDivider()
            BillInfoRow("Jatuh tempo berikutnya") {
                Text(
                    IndoDate.full(paying.followingDueDate()),
                    style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold),
                    color = RupiKuColors.Ink,
                )
            }
        }
    }

    if (state.payingSourcePickerOpen) {
        StepBottomSheet("Dari kantong", onClose = { onEvent(HomeEvent.PayClosed) }) {
            val dismissSheet = LocalSheetDismiss.current
            FundSourcePicker(
                assets = state.assets,
                selected = state.payingSource,
                onSelect = { source -> dismissSheet { onEvent(HomeEvent.PaySourceSelected(source)) } },
                minAmount = paying.amount,
            )
        }
    }
}

@Composable
private fun BillInfoRow(label: String, value: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = RupiKuTokens.Size.RowSingle),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = RupiKuText.Label14, color = RupiKuColors.Secondary)
        value()
    }
}
