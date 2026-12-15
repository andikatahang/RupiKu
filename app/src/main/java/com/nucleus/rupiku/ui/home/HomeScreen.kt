package com.nucleus.rupiku.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.BudgetProgressBar
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.PillButton
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BillUi
import com.nucleus.rupiku.ui.model.BudgetUi
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val cardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

/** Papan BerandaFigma (terisi) dan BerandaKosongF (belum ada aset). */
@Composable
fun HomeScreen(state: HomeUiState, onEvent: (HomeEvent) -> Unit, modifier: Modifier = Modifier) {
    var hidden by rememberSaveable { mutableStateOf(false) }
    HeaderSheetLayout(
        modifier = modifier,
        header = {
            HomeHeader(state, hidden, { hidden = !hidden }, onEvent)
            Spacer(Modifier.height(RupiKuTokens.Space.Sm))
            AllowanceCard(state, onEvent)
        },
        sheetPadding = PaddingValues(),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = RupiKuTokens.Space.Screen, end = RupiKuTokens.Space.Screen, top = RupiKuTokens.Space.Xxl),
        ) {
            if (state.isEmpty) {
                Text("Aset", style = RupiKuText.Title18, color = RupiKuColors.Ink)
                Spacer(Modifier.height(RupiKuTokens.Space.Lg))
                EmptyAssetCard { onEvent(HomeEvent.AddAssetClicked) }
            } else {
                AssetSection(state, onEvent)
                if (state.dueBills.isNotEmpty()) {
                    Spacer(Modifier.height(RupiKuTokens.Space.Sm))
                    DueBillsCard(state, onEvent)
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Size.BottomBarClearance))
        }
    }
}

@Composable
private fun HomeHeader(state: HomeUiState, hidden: Boolean, onToggleHidden: () -> Unit, onEvent: (HomeEvent) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Box(Modifier.size(RupiKuTokens.Size.Avatar).clip(CircleShape).background(RupiKuColors.White), contentAlignment = Alignment.Center) {
            Text(state.user.initial, style = RupiKuText.Title20.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
        }
        PillButton("Tanya RupiKu", { onEvent(HomeEvent.AssistantClicked) }, icon = Icons.Rounded.AutoAwesome)
    }
    Column(Modifier.fillMaxWidth().padding(top = RupiKuTokens.Space.Xxxl), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Total aset", style = RupiKuText.Body15, color = RupiKuColors.GlassText)
        Row(
            Modifier.padding(top = RupiKuTokens.Space.Xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            Text(
                if (hidden) "Rp••••••" else state.totalAssets.toRupiah(),
                style = RupiKuText.Display36,
                color = RupiKuColors.White,
            )
            if (!state.isEmpty) {
                Box(
                    Modifier.heightIn(min = RupiKuTokens.Size.MinTouch).size(RupiKuTokens.Size.MinTouch)
                        .clip(CircleShape).clickable(role = Role.Button, onClick = onToggleHidden),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (hidden) "Tampilkan saldo" else "Sembunyikan saldo",
                        tint = RupiKuColors.GlassText,
                    )
                }
            }
        }
        if (state.isEmpty) {
            Text("Belum ada kantong", style = RupiKuText.Caption13, color = RupiKuColors.GlassText, modifier = Modifier.padding(top = RupiKuTokens.Space.Xs))
        }
    }
}

@Composable
private fun AllowanceCard(state: HomeUiState, onEvent: (HomeEvent) -> Unit) {
    val ring = RupiKuTokens.Home.RingSize
    val stroke = RupiKuTokens.Home.RingStroke
    val offset = RupiKuTokens.Home.RingOffset
    Column(
        Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(RupiKuColors.GlassFill)
            .border(1.dp, RupiKuColors.GlassBorder, cardShape)
            .drawBehind {
                val half = ring.toPx() / 2
                drawCircle(
                    RupiKuColors.GlassRing, radius = half - stroke.toPx() / 2,
                    center = Offset(size.width + offset.toPx() - ring.toPx() + half, -offset.toPx() + half),
                    style = Stroke(stroke.toPx()),
                )
            }
            .padding(start = RupiKuTokens.Space.Lg, end = RupiKuTokens.Space.Lg, top = if (state.isEmpty) RupiKuTokens.Space.Lg else 0.dp, bottom = if (state.isEmpty) RupiKuTokens.Space.Lg else RupiKuTokens.Space.Md),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Jatah hari ini", style = RupiKuText.Label14, color = RupiKuColors.GlassText)
            if (!state.isEmpty) {
                Text(
                    "Lihat budget",
                    style = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold),
                    color = RupiKuColors.White,
                    modifier = Modifier
                        .heightIn(min = RupiKuTokens.Size.MinTouch)
                        .clickable(role = Role.Button) { onEvent(HomeEvent.BudgetClicked) }
                        .wrapContentHeight(Alignment.CenterVertically),
                )
            }
        }
        if (state.budgets.isEmpty()) {
            Text("Belum ada bajet.", style = RupiKuText.Body15.copy(lineHeight = RupiKuText.Body15.fontSize * 1.5), color = RupiKuColors.White)
        }
        state.allowances.forEach { AllowanceRow(it) }
        state.alerts.forEach { AlertRow(it) }
    }
}

@Composable
private fun AllowanceRow(budget: BudgetUi) {
    Column(Modifier.padding(top = RupiKuTokens.Space.Sm)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(budget.category.label, style = RupiKuText.Body15, color = RupiKuColors.White)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(budget.dailyAllowance.toRupiah(), style = RupiKuText.Title20, color = RupiKuColors.White)
                Text(" / hari", style = RupiKuText.Caption13, color = RupiKuColors.GlassText)
            }
        }
        BudgetProgressBar(
            (budget.percent / 100).toFloat(), budget.status.glassColor(),
            Modifier.padding(top = RupiKuTokens.Space.Sm), trackColor = RupiKuColors.GlassTrack,
        )
    }
}

@Composable
private fun AlertRow(budget: BudgetUi) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = RupiKuTokens.Space.Sm)
            .drawBehind { drawLine(RupiKuColors.GlassDivider, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
            .padding(top = RupiKuTokens.Space.Sm),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(budget.category.label, style = RupiKuText.Label14, color = RupiKuColors.White)
        Text(
            "${budget.status.label} · ${formatPercent(budget.percent)}",
            style = RupiKuText.LabelStrong14,
            color = budget.status.glassColor(),
        )
    }
}

private fun BudgetStatus.glassColor(): Color = when (this) {
    BudgetStatus.SAFE -> RupiKuColors.GlassSafe
    BudgetStatus.WARNING -> RupiKuColors.GlassWarning
    BudgetStatus.OVER -> RupiKuColors.GlassOver
}

@Composable
private fun AssetSection(state: HomeUiState, onEvent: (HomeEvent) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Aset", style = RupiKuText.Title18, color = RupiKuColors.Ink)
        AddAssetPill { onEvent(HomeEvent.AddAssetClicked) }
    }
    Spacer(Modifier.height(RupiKuTokens.Space.Sm))
    // Saldo terkecil di belakang, terbesar di depan dan terbuka (papan BerandaFigma).
    val ordered = state.assets.sortedBy { it.balance }
    Column(verticalArrangement = Arrangement.spacedBy(-RupiKuTokens.Home.CardOverlap)) {
        ordered.forEachIndexed { index, asset ->
            AssetCard(asset, front = index == ordered.lastIndex, stacked = index > 0) { onEvent(HomeEvent.AssetClicked(asset.id)) }
        }
    }
}

@Composable
private fun AddAssetPill(onClick: () -> Unit) {
    Box(Modifier.heightIn(min = RupiKuTokens.Size.MinTouch).clip(CircleShape).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .height(RupiKuTokens.Size.PillSmall)
                .dashedBorder(RupiKuTokens.Size.PillSmall / 2, 1.dp)
                .padding(horizontal = RupiKuTokens.Space.Lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            Icon(Icons.Rounded.Add, null, tint = RupiKuColors.Ink, modifier = Modifier.size(RupiKuTokens.Space.Lg))
            Text("Tambah", style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
        }
    }
}

private fun AssetSource.cardColor(): Color = when (this) {
    AssetSource.CASH -> RupiKuColors.Yellow
    AssetSource.EWALLET -> RupiKuColors.BlueLight
    AssetSource.BANK -> RupiKuColors.BlueDark
}

@Composable
private fun AssetCard(asset: AssetUi, front: Boolean, stacked: Boolean, onClick: () -> Unit) {
    val content = if (asset.source == AssetSource.CASH) RupiKuColors.Ink else RupiKuColors.White
    val subAlpha = if (front) 0.7f else 0.8f
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (stacked) Modifier.shadow(RupiKuTokens.Home.CardShadow, cardShape) else Modifier)
            .clip(cardShape)
            .background(asset.source.cardColor())
            .clickable(role = Role.Button, onClick = onClick)
            .padding(
                start = RupiKuTokens.Space.Screen, end = RupiKuTokens.Space.Screen, top = RupiKuTokens.Space.Lg,
                // Papan: 20; ditambah 8 agar subjudul kartu belakang tidak terpotong kartu di depannya.
                bottom = if (front) RupiKuTokens.Space.Lg else RupiKuTokens.Home.CardOverlap + RupiKuTokens.Space.Xs,
            ),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(asset.name, style = RupiKuText.Title16, color = content)
                Text(
                    "${asset.source.label} · ${asset.pockets.size} kantong",
                    style = RupiKuText.Caption13, color = content.copy(alpha = subAlpha),
                    modifier = Modifier.padding(top = RupiKuTokens.Space.Xs),
                )
            }
            Text(asset.balance.toRupiah(), style = RupiKuText.Title16, color = content)
        }
        if (front) {
            asset.pockets.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(top = RupiKuTokens.Space.Md), horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
                    pair.forEach { PocketChip(it.name, it.balance, content, Modifier.weight(1f)) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (asset.unallocated > 0) {
                Row(Modifier.fillMaxWidth().padding(top = RupiKuTokens.Space.Xs), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tak dialokasikan", style = RupiKuText.Caption13, color = content.copy(alpha = 0.8f))
                    Text(asset.unallocated.toRupiah(), style = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold), color = content.copy(alpha = 0.8f))
                }
            }
        }
    }
}

@Composable
private fun PocketChip(name: String, balance: Long, content: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Md))
            .background(RupiKuColors.PocketChip)
            .padding(horizontal = RupiKuTokens.Space.Md, vertical = RupiKuTokens.Space.Sm),
    ) {
        Text(name, style = RupiKuText.Small12, color = content.copy(alpha = 0.7f))
        Text(balance.toRupiah(), style = RupiKuText.LabelStrong14, color = content)
    }
}

@Composable
private fun DueBillsCard(state: HomeUiState, onEvent: (HomeEvent) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .border(1.dp, RupiKuColors.Line, cardShape)
            .clickable(role = Role.Button) { onEvent(HomeEvent.BillsClicked) }
            .semantics { contentDescription = "Tagihan segera jatuh tempo" }
            .padding(horizontal = RupiKuTokens.Space.Lg),
    ) {
        state.dueBills.forEachIndexed { index, bill ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
            BillRow(bill, state)
        }
    }
}

@Composable
private fun BillRow(bill: BillUi, state: HomeUiState) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = RupiKuTokens.Space.Sm),
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(bill.name, style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
            Row(Modifier.padding(top = RupiKuTokens.Space.Xs)) {
                Text("Jatuh tempo ${IndoDate.short(bill.nextDueDate)} · ", style = RupiKuText.Caption13, color = RupiKuColors.Secondary)
                Text(
                    IndoDate.relativeDue(state.today, bill.nextDueDate),
                    style = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Warning,
                )
            }
        }
        Text(bill.amount.toRupiah(), style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Ink)
    }
}

@Composable
private fun EmptyAssetCard(onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(RupiKuColors.EmptyCard)
            .clickable(role = Role.Button, onClick = onClick)
            .dashedBorder(RupiKuTokens.Radius.Xl, 1.5.dp)
            .padding(RupiKuTokens.Space.Xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Box(Modifier.size(RupiKuTokens.Size.IconButton).clip(CircleShape).background(RupiKuColors.Ink), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Add, null, tint = RupiKuColors.White, modifier = Modifier.size(RupiKuTokens.Home.AddIcon))
        }
        Text("Tambah aset pertama", style = RupiKuText.Title16, color = RupiKuColors.Ink, textAlign = TextAlign.Center)
        Text(
            "Rekening bank, dompet digital, atau uang tunai.",
            style = RupiKuText.Label14.copy(lineHeight = RupiKuText.Label14.fontSize * 1.5),
            color = RupiKuColors.Secondary, textAlign = TextAlign.Center,
        )
    }
}

private fun Modifier.dashedBorder(radius: Dp, width: Dp): Modifier = drawBehind {
    val on = RupiKuTokens.Home.DashOn.toPx()
    val off = RupiKuTokens.Home.DashOff.toPx()
    drawRoundRect(
        RupiKuColors.DashedBorder, cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(width.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(on, off))),
    )
}

private val sampleState = HomeUiState(
    user = SampleData.user, today = SampleData.today, assets = SampleData.assets,
    budgets = SampleData.budgets, bills = SampleData.bills,
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun HomeScreenPreview() = RupiKuTheme { HomeScreen(sampleState, {}) }

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun HomeScreenEmptyPreview() = RupiKuTheme {
    HomeScreen(sampleState.copy(assets = emptyList(), budgets = emptyList(), bills = emptyList()), {})
}
