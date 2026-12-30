package com.nucleus.rupiku.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.nucleus.rupiku.ui.components.DataLoadContainer
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.SharedTransitionKeys
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.model.ReportUi
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.abs
import kotlin.math.roundToInt

internal val cardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

/** Papan BerandaFigma (terisi) dan BerandaKosongF (belum ada aset) dengan collapsing header Gaya A + LazyColumn stagger. */
@Composable
fun HomeScreen(state: HomeUiState, onEvent: (HomeEvent) -> Unit, modifier: Modifier = Modifier) {
    var hidden by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    var maxCollapsePx by remember { mutableFloatStateOf(0f) }
    var collapseOffsetPx by remember { mutableFloatStateOf(0f) }
    val collapseProgress = if (maxCollapsePx > 0f) (collapseOffsetPx / maxCollapsePx).coerceIn(0f, 1f) else 0f

    val nestedScrollConnection = remember(listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val maxPx = maxCollapsePx
                if (maxPx <= 0f) return Offset.Zero
                val deltaY = available.y
                // Scroll ke atas (user membaca bagian bawah): ciutkan header lebih dulu agar panel putih naik.
                if (deltaY < 0f && collapseOffsetPx < maxPx) {
                    val prev = collapseOffsetPx
                    val next = (prev - deltaY).coerceIn(0f, maxPx)
                    collapseOffsetPx = next
                    return Offset(0f, -(next - prev))
                }
                // Scroll ke bawah saat daftar sudah di paling atas: lebarkan kembali header secara langsung.
                if (deltaY > 0f && collapseOffsetPx > 0f &&
                    listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                ) {
                    val prev = collapseOffsetPx
                    val next = (prev - deltaY).coerceIn(0f, maxPx)
                    collapseOffsetPx = next
                    return Offset(0f, -(next - prev))
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val maxPx = maxCollapsePx
                if (maxPx <= 0f) return Offset.Zero
                val deltaY = available.y
                if (deltaY > 0f && collapseOffsetPx > 0f) {
                    val prev = collapseOffsetPx
                    val next = (prev - deltaY).coerceIn(0f, maxPx)
                    collapseOffsetPx = next
                    return Offset(0f, -(next - prev))
                }
                return Offset.Zero
            }
        }
    }

    val headerBottomSpacing = lerp(RupiKuTokens.Space.Xxl, 10.dp, collapseProgress)
    // Angka header disembunyikan sampai data ada, agar "Rp0" dan keadaan kosong tidak berkedip.
    val headerAlpha by animateFloatAsState(
        targetValue = if (state.loadStatus == DataLoadStatus.CONTENT) 1f else 0f,
        label = "home_header_alpha",
    )

    HeaderSheetLayout(
        modifier = modifier.nestedScroll(nestedScrollConnection),
        headerBottomSpacing = headerBottomSpacing,
        header = {
            HomeTopBar(
                state = state,
                hidden = hidden,
                collapseProgress = collapseProgress,
                onToggleHidden = { hidden = !hidden },
                onEvent = onEvent,
            )
            // Bagian header yang menyusut halus (Total aset besar + kartu Jatah hari ini Opsi 2)
            Box(
                Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Int.MAX_VALUE))
                        val fullH = placeable.height
                        if (fullH > 0 && abs(maxCollapsePx - fullH.toFloat()) > 1f) {
                            maxCollapsePx = fullH.toFloat()
                            if (collapseOffsetPx > maxCollapsePx) collapseOffsetPx = maxCollapsePx
                        }
                        val visibleH = (fullH * (1f - collapseProgress)).roundToInt().coerceAtLeast(0)
                        layout(placeable.width, visibleH) {
                            placeable.placeRelative(0, 0)
                        }
                    },
            ) {
                Column(Modifier.fillMaxWidth().graphicsLayer { alpha = headerAlpha }) {
                    val balanceAlpha = (1f - collapseProgress * 1.55f).coerceIn(0f, 1f)
                    val balanceScale = 1f - collapseProgress * 0.28f
                    val cardAlpha = (1f - collapseProgress * 1.45f).coerceIn(0f, 1f)
                    val cardScale = 1f - collapseProgress * 0.14f

                    ExpandedBalanceBlock(
                        state = state,
                        hidden = hidden,
                        onToggleHidden = { hidden = !hidden },
                        modifier = Modifier.graphicsLayer {
                            alpha = balanceAlpha
                            scaleX = balanceScale
                            scaleY = balanceScale
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            translationY = -collapseProgress * 14.dp.toPx()
                        },
                    )
                    Spacer(Modifier.height(RupiKuTokens.Space.Lg))
                    AllowanceCard(
                        state = state,
                        onEvent = onEvent,
                        modifier = Modifier.graphicsLayer {
                            alpha = cardAlpha
                            scaleX = cardScale
                            scaleY = cardScale
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            translationY = -collapseProgress * 16.dp.toPx()
                        },
                    )
                }
            }
        },
        sharedSheetKey = SharedTransitionKeys.WHITE_PANEL,
    ) {
        DataLoadContainer(
            status = state.loadStatus,
            onRetry = { onEvent(HomeEvent.RetryClicked) },
            modifier = if (state.loadStatus == DataLoadStatus.CONTENT) {
                Modifier
            } else {
                Modifier.padding(horizontal = RupiKuTokens.Space.Screen, vertical = RupiKuTokens.Space.Xxl)
            },
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = RupiKuTokens.Space.Screen,
                    end = RupiKuTokens.Space.Screen,
                    top = RupiKuTokens.Space.Xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xxl),
            ) {
                // Section 1: Aset
                item(key = "home_assets_section") {
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().fadeUpReveal(0),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Aset",
                                style = RupiKuText.Title16,
                                color = RupiKuColors.Ink,
                                modifier = Modifier.semantics { heading() },
                            )
                            if (!state.isEmpty) {
                                AddAssetPill { onEvent(HomeEvent.AddAssetClicked) }
                            }
                        }
                        if (state.isEmpty) {
                            EmptyAssetCard { onEvent(HomeEvent.AddAssetClicked) }
                        } else {
                            AssetSection(state = state, hidden = hidden, onEvent = onEvent)
                        }
                    }
                }

                // Section 2: Tagihan (maksimal 3 tagihan terdekat + tombol Lihat detail)
                item(key = "home_bills_section") {
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().fadeUpReveal(0),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Tagihan",
                                style = RupiKuText.Title16,
                                color = RupiKuColors.Ink,
                                modifier = Modifier.semantics { heading() },
                            )
                            if (state.unpaidBills.isNotEmpty()) {
                                Text(
                                    "${state.unpaidBills.size} belum dibayar",
                                    style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Medium),
                                    color = RupiKuColors.Secondary,
                                )
                            }
                        }
                        HomeBillsCard(state, onEvent, Modifier.fadeUpReveal(1))
                    }
                }

                // Section 3: Ringkasan Keuangan
                item(key = "home_report_section") {
                    HomeReportSummaryCard(
                        state = state,
                        onViewDetail = { onEvent(HomeEvent.ReportClicked) },
                    )
                }

                item(key = "home_bottom_clearance") {
                    Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Size.BottomBarClearance))
                }
            }
        }
    }

    state.paying?.let { paying ->
        PayBillSheet(state = state, paying = paying, onEvent = onEvent)
    }
}

@Composable
private fun EmptyAssetCard(onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(RupiKuColors.EmptyCard)
            .squishyClickable(onClick = onClick)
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
            style = RupiKuText.Label14.copy(lineHeight = RupiKuText.Label14.fontSize * RupiKuTokens.Home.BodyLineHeight),
            color = RupiKuColors.Secondary, textAlign = TextAlign.Center,
        )
    }
}

private val sampleState = HomeUiState(
    user = SampleData.user, today = SampleData.today, assets = SampleData.assets,
    budgets = SampleData.budgets, bills = SampleData.bills, monthlyReport = SampleData.reportMonthly,
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun HomeScreenPreview() = RupiKuTheme { HomeScreen(sampleState, {}) }

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun HomeScreenEmptyPreview() = RupiKuTheme {
    HomeScreen(sampleState.copy(
        assets = emptyList(), budgets = emptyList(), bills = emptyList(),
        monthlyReport = ReportUi("", 0, "", 0, emptyList()),
    ), {})
}
