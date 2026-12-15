package com.nucleus.rupiku.ui.activity

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.PillButton
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BillUi
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import java.time.LocalDate

private val cardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

/** Kartu tagihan belum dibayar di bagian atas Aktivitas (papan RiwayatF dan LaporanF). */
@Composable
fun BillsCard(state: ActivityUiState, onEvent: (ActivityEvent) -> Unit, modifier: Modifier = Modifier) {
    val unpaid = state.unpaidBills
    Column(
        modifier
            .fillMaxWidth()
            .clip(cardShape)
            .border(1.dp, RupiKuColors.Line, cardShape),
    ) {
        if (!state.billsExpanded) {
            CollapsedBillsRow(unpaid.size, state.unpaidTotal) { onEvent(ActivityEvent.BillsToggled) }
        } else {
            ExpandedBillsHeader(state.unpaidTotal) { onEvent(ActivityEvent.BillsToggled) }
            unpaid.forEach { bill ->
                CardDivider()
                UnpaidBillRow(
                    bill = bill,
                    today = state.today,
                    assets = state.assets,
                    onPay = { onEvent(ActivityEvent.PayBillClicked(bill.id)) },
                )
            }
            CardDivider()
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = RupiKuTokens.Size.RowSingle)
                    .clickable(role = Role.Button) { onEvent(ActivityEvent.ManageSubscriptionsClicked) }
                    .padding(horizontal = RupiKuTokens.Space.Lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Kelola langganan", style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = RupiKuColors.Secondary)
            }
        }
    }
}

@Composable
private fun CollapsedBillsRow(count: Int, total: Long, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = RupiKuTokens.Size.RowSingle)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        Text(
            "$count tagihan belum dibayar",
            style = RupiKuText.Body15.copy(fontWeight = FontWeight.Medium),
            color = RupiKuColors.Ink,
            modifier = Modifier.weight(1f),
        )
        Text(total.toRupiah(), style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Ink)
        Icon(Icons.Rounded.ExpandMore, contentDescription = "Tampilkan tagihan", tint = RupiKuColors.Secondary)
    }
}

@Composable
private fun ExpandedBillsHeader(total: Long, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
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
            "Tagihan belum dibayar",
            style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold),
            color = RupiKuColors.Ink,
            modifier = Modifier.weight(1f),
        )
        Text(total.toRupiah(), style = RupiKuText.Title16, color = RupiKuColors.Ink)
    }
}

@Composable
private fun UnpaidBillRow(bill: BillUi, today: LocalDate, assets: List<AssetUi>, onPay: () -> Unit) {
    val isMonthly = bill.period == BillingPeriod.MONTHLY
    val badgeText = if (isMonthly) IndoDate.relativeDue(today, bill.nextDueDate) else bill.period.label
    val badgeTextColor = if (isMonthly) RupiKuColors.Warning else RupiKuColors.Secondary
    val badgeBg = if (isMonthly) RupiKuColors.Warning.copy(alpha = 0.12f) else RupiKuColors.Note
    val sourceLabel = assets.labelOf(bill.source).replace(" · ", " ")

    Row(
        Modifier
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
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeBg)
                        .padding(horizontal = RupiKuTokens.Space.Sm, vertical = 2.dp),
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
            PillButton("Bayar", onClick = onPay, height = RupiKuTokens.Size.PillSmall)
        }
    }
}

@Composable
private fun CardDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
}
