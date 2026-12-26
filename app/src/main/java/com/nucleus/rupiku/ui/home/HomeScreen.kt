package com.nucleus.rupiku.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.BudgetProgressBar
import com.nucleus.rupiku.ui.components.DataLoadContainer
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.MorphDotIndicator
import com.nucleus.rupiku.ui.components.PillButton
import com.nucleus.rupiku.ui.components.PillStyle
import com.nucleus.rupiku.ui.components.SharedTransitionKeys
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.model.BudgetUi
import com.nucleus.rupiku.ui.model.ReportUi
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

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
private fun HomeTopBar(
    state: HomeUiState,
    hidden: Boolean,
    collapseProgress: Float,
    onToggleHidden: () -> Unit,
    onEvent: (HomeEvent) -> Unit,
) {
    val compactAlpha = ((collapseProgress - 0.35f) / 0.55f).coerceIn(0f, 1f)
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            Box(
                Modifier
                    .size(RupiKuTokens.Size.Avatar)
                    .clip(CircleShape)
                    .background(RupiKuColors.GlassFill)
                    .border(1.dp, RupiKuColors.GlassBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(state.user.initial, style = RupiKuText.Title20.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.HeaderText)
            }
            if (compactAlpha > 0.01f && state.loadStatus == DataLoadStatus.CONTENT) {
                val toggleInteraction = remember { MutableInteractionSource() }
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .graphicsLayer {
                            alpha = compactAlpha
                            translationY = (1f - compactAlpha) * 6.dp.toPx()
                        }
                        .then(
                            if (!state.isEmpty && compactAlpha > 0.4f) {
                                Modifier.clickable(
                                    interactionSource = toggleInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClickLabel = if (hidden) "Tampilkan saldo" else "Sembunyikan saldo",
                                    onClick = onToggleHidden,
                                )
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    Text(
                        "Total aset",
                        style = RupiKuText.Small12,
                        color = RupiKuColors.GlassText,
                        maxLines = 1,
                    )
                    MorphingBalanceText(
                        amountText = state.totalAssets.toRupiah(),
                        hidden = hidden,
                        textStyle = RupiKuText.Title16.copy(fontWeight = FontWeight.Bold),
                        color = RupiKuColors.HeaderText,
                    )
                }
            }
        }
        PillButton(
            text = "Tanya RupiKu",
            onClick = { onEvent(HomeEvent.AssistantClicked) },
            style = PillStyle.Glass,
            leading = {
                Image(
                    painter = painterResource(R.drawable.ic_maskot_chatbot),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            },
        )
    }
}

@Composable
private fun ExpandedBalanceBlock(
    state: HomeUiState,
    hidden: Boolean,
    onToggleHidden: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(top = RupiKuTokens.Space.Lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Total aset", style = RupiKuText.Body15, color = RupiKuColors.GlassText)
        Row(
            Modifier.padding(top = RupiKuTokens.Space.Xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            MorphingBalanceText(
                amountText = state.totalAssets.toRupiah(),
                hidden = hidden,
            )
            if (!state.isEmpty) {
                Box(
                    Modifier
                        .size(RupiKuTokens.Size.MinTouch)
                        .clip(CircleShape)
                        .squishyClickable(isCircle = true, onClick = onToggleHidden),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = hidden,
                        transitionSpec = {
                            (scaleIn(tween(220), initialScale = 0.7f) + fadeIn(tween(220))) togetherWith
                                (scaleOut(tween(180), targetScale = 0.7f) + fadeOut(tween(180)))
                        },
                        label = "balance_visibility_icon",
                    ) { isHidden ->
                        Icon(
                            if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (isHidden) "Tampilkan saldo" else "Sembunyikan saldo",
                            tint = RupiKuColors.GlassText,
                        )
                    }
                }
            }
        }
        if (state.isEmpty) {
            Text(
                "Belum ada kantong",
                style = RupiKuText.Caption13,
                color = RupiKuColors.GlassText,
                modifier = Modifier.padding(top = RupiKuTokens.Space.Xs),
            )
        }
    }
}

@Composable
internal fun MorphingBalanceText(
    amountText: String,
    hidden: Boolean,
    modifier: Modifier = Modifier,
    textStyle: androidx.compose.ui.text.TextStyle = RupiKuText.Display36,
    color: androidx.compose.ui.graphics.Color = RupiKuColors.HeaderText,
) {
    val morph by animateFloatAsState(
        targetValue = if (hidden) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "balance_morph",
    )
    val prefix = when {
        amountText.startsWith("+Rp") -> "+Rp"
        amountText.startsWith("-Rp") -> "-Rp"
        amountText.startsWith("Rp") -> "Rp"
        else -> ""
    }
    val digits = amountText.removePrefix(prefix)
    val masked = "••••••"
    val clamped = morph.coerceIn(0f, 1f)
    val blurRadius = (sin(clamped * PI).toFloat() * 6f).dp
    val digitsAlpha = (1f - clamped * 1.35f).coerceIn(0f, 1f)
    val maskedAlpha = ((clamped - 0.25f) * 1.35f).coerceIn(0f, 1f)
    val digitsScale = 1f - clamped * 0.22f
    val maskedScale = 0.78f + clamped * 0.22f

    Row(
        modifier.clearAndSetSemantics {
            contentDescription = if (hidden) "Saldo disembunyikan" else amountText
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (prefix.isNotEmpty()) {
            Text(if (hidden && (prefix == "+Rp" || prefix == "-Rp")) "Rp" else prefix, style = textStyle, color = color)
        }
        Layout(
            content = {
                Text(
                    digits,
                    style = textStyle,
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .blur(blurRadius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                        .graphicsLayer {
                            alpha = digitsAlpha
                            scaleX = digitsScale
                            scaleY = digitsScale
                            translationY = -clamped * 6.dp.toPx()
                        },
                )
                Text(
                    masked,
                    style = textStyle,
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .blur(blurRadius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                        .graphicsLayer {
                            alpha = maskedAlpha
                            scaleX = maskedScale
                            scaleY = maskedScale
                            translationY = (1f - clamped) * 6.dp.toPx()
                        },
                )
            },
        ) { measurables, constraints ->
            val loose = constraints.copy(minWidth = 0)
            val digitsPlaceable = measurables[0].measure(loose)
            val maskedPlaceable = measurables[1].measure(loose)
            val width = (digitsPlaceable.width + (maskedPlaceable.width - digitsPlaceable.width) * clamped)
                .roundToInt()
                .coerceIn(constraints.minWidth, constraints.maxWidth)
            val height = maxOf(digitsPlaceable.height, maskedPlaceable.height)
            layout(width, height) {
                digitsPlaceable.placeRelative(0, (height - digitsPlaceable.height) / 2)
                maskedPlaceable.placeRelative(0, (height - maskedPlaceable.height) / 2)
            }
        }
    }
}

/**
 * Kartu kaca Jatah hari ini ringkas (Opsi 2: Swipe Mini-Card):
 * 1 bajet jatah harian per slide (geser/tap/dot-pill morph) + badge ringkas jumlah peringatan di pojok atas.
 */
@Composable
private fun AllowanceCard(state: HomeUiState, onEvent: (HomeEvent) -> Unit, modifier: Modifier = Modifier) {
    val ring = RupiKuTokens.Home.RingSize
    val stroke = RupiKuTokens.Home.RingStroke
    val offset = RupiKuTokens.Home.RingOffset
    val allowances = state.allowances
    val alertCount = state.alerts.size
    val hasOver = state.alerts.any { it.status == BudgetStatus.OVER }
    var slideIndex by rememberSaveable { mutableIntStateOf(0) }
    var slideDirection by remember { mutableIntStateOf(1) }
    val safeIndex = if (allowances.isEmpty()) 0 else slideIndex.coerceIn(0, allowances.lastIndex)
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 40.dp.toPx() }

    fun goToSlide(target: Int, direction: Int) {
        if (allowances.size <= 1) return
        val next = ((target % allowances.size) + allowances.size) % allowances.size
        if (next != safeIndex) {
            slideDirection = direction
            slideIndex = next
        }
    }

    Column(
        modifier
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
            .padding(
                start = RupiKuTokens.Space.Lg,
                end = RupiKuTokens.Space.Lg,
                top = RupiKuTokens.Space.Md,
                bottom = RupiKuTokens.Space.Md,
            ),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Jatah hari ini", style = RupiKuText.Label14, color = RupiKuColors.GlassText)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
            ) {
                if (alertCount > 0) {
                    val badgeColor = if (hasOver) RupiKuColors.GlassOver else RupiKuColors.GlassWarning
                    Text(
                        "$alertCount peringatan",
                        style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                        color = badgeColor,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(badgeColor.copy(alpha = 0.12f))
                            .squishyClickable(onClickLabel = "Lihat peringatan bajet") {
                                onEvent(HomeEvent.BudgetClicked)
                            }
                            .padding(horizontal = RupiKuTokens.Space.Sm, vertical = 3.dp),
                    )
                }
                if (!state.isEmpty) {
                    Text(
                        "Lihat bajet",
                        style = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold),
                        color = RupiKuColors.BlueLight,
                        modifier = Modifier
                            .heightIn(min = 30.dp)
                            .squishyClickable { onEvent(HomeEvent.BudgetClicked) }
                            .wrapContentHeight(Alignment.CenterVertically),
                    )
                }
            }
        }

        when {
            state.budgets.isEmpty() -> {
                Text(
                    "Belum ada bajet.",
                    style = RupiKuText.Body15.copy(lineHeight = RupiKuText.Body15.fontSize * RupiKuTokens.Home.BodyLineHeight),
                    color = RupiKuColors.HeaderText,
                )
            }
            allowances.isEmpty() -> {
                Text(
                    "Belum ada bajet dengan mode jatah harian aktif.",
                    style = RupiKuText.Caption13,
                    color = RupiKuColors.GlassText,
                )
            }
            else -> {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (allowances.size > 1) {
                                Modifier
                                    .pointerInput(allowances.size, safeIndex) {
                                        var dragSum = 0f
                                        detectHorizontalDragGestures(
                                            onDragStart = { dragSum = 0f },
                                            onHorizontalDrag = { _, dragAmount -> dragSum += dragAmount },
                                            onDragEnd = {
                                                if (abs(dragSum) >= swipeThresholdPx) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val dir = if (dragSum < 0f) 1 else -1
                                                    goToSlide(safeIndex + dir, dir)
                                                }
                                                dragSum = 0f
                                            },
                                            onDragCancel = { dragSum = 0f },
                                        )
                                    }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClickLabel = "Ganti bajet harian",
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        goToSlide(safeIndex + 1, 1)
                                    }
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    AnimatedContent(
                        targetState = safeIndex,
                        transitionSpec = {
                            val forward = slideDirection >= 0
                            val slideSpec = tween<IntOffset>(240, easing = FastOutSlowInEasing)
                            val fadeSpec = tween<Float>(180)
                            val enter = slideInHorizontally(slideSpec) { if (forward) it / 4 else -it / 4 } + fadeIn(fadeSpec)
                            val exit = slideOutHorizontally(slideSpec) { if (forward) -it / 4 else it / 4 } + fadeOut(fadeSpec)
                            (enter togetherWith exit).using(SizeTransform(clip = false))
                        },
                        label = "home_allowance_slide",
                    ) { idx ->
                        val budget = allowances[idx.coerceIn(0, allowances.lastIndex)]
                        AllowanceSlideRow(budget)
                    }
                }

                if (allowances.size > 1) {
                    MorphDotIndicator(
                        count = allowances.size,
                        selectedIndex = safeIndex,
                        onSelect = { idx -> goToSlide(idx, if (idx >= safeIndex) 1 else -1) },
                        showArrows = false,
                        activeColor = RupiKuColors.HeaderText,
                        inactiveColor = RupiKuColors.HeaderText.copy(alpha = 0.22f),
                        dotSize = 5.dp,
                        activeWidth = 16.dp,
                        spacing = 5.dp,
                        modifier = Modifier.fillMaxWidth().height(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AllowanceSlideRow(budget: BudgetUi) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                budget.name,
                style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold),
                color = RupiKuColors.HeaderText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = RupiKuTokens.Space.Sm),
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(budget.dailyAllowance.toRupiah(), style = RupiKuText.Title18.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.HeaderText)
                Text(" /hari", style = RupiKuText.Small12, color = RupiKuColors.GlassText)
            }
        }
        BudgetProgressBar(
            (budget.percent / 100).toFloat(),
            budget.status.glassColor(),
            Modifier.padding(top = RupiKuTokens.Space.Sm),
            trackColor = RupiKuColors.GlassTrack,
        )
    }
}

private fun BudgetStatus.glassColor(): Color = when (this) {
    BudgetStatus.SAFE -> RupiKuColors.GlassSafe
    BudgetStatus.WARNING -> RupiKuColors.GlassWarning
    BudgetStatus.OVER -> RupiKuColors.GlassOver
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
