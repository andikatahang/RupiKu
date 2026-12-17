package com.nucleus.rupiku.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.BudgetProgressBar
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.PillButton
import com.nucleus.rupiku.ui.components.PillStyle
import com.nucleus.rupiku.ui.components.SharedTransitionKeys
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.model.BudgetUi
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

internal val cardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

/** Papan BerandaFigma (terisi) dan BerandaKosongF (belum ada aset). */
@Composable
fun HomeScreen(state: HomeUiState, onEvent: (HomeEvent) -> Unit, modifier: Modifier = Modifier) {
    var hidden by rememberSaveable { mutableStateOf(false) }
    HeaderSheetLayout(
        modifier = modifier,
        header = {
            HomeHeader(state, hidden, { hidden = !hidden }, onEvent)
            Spacer(Modifier.height(RupiKuTokens.Space.Xxl))
            AllowanceCard(state, onEvent)
        },
        sharedSheetKey = SharedTransitionKeys.WHITE_PANEL,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = RupiKuTokens.Space.Screen, end = RupiKuTokens.Space.Screen, top = RupiKuTokens.Space.Xxl),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xxl),
        ) {
            // Section 1: Aset
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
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
                    AssetSection(state, onEvent)
                }
            }

            // Section 2: Tagihan
            Column(
                Modifier.fillMaxWidth().fadeUpReveal(1),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Tagihan",
                        style = RupiKuText.Title16,
                        color = RupiKuColors.Ink,
                        modifier = Modifier.semantics { heading() },
                    )
                    Box(
                        Modifier
                            .defaultMinSize(minHeight = 32.dp)
                            .clip(RoundedCornerShape(RupiKuTokens.Radius.Sm))
                            .squishyClickable(onClickLabel = "Kelola langganan") {
                                onEvent(HomeEvent.ManageSubscriptionsClicked)
                            }
                            .padding(horizontal = RupiKuTokens.Space.Xs),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Kelola",
                            style = RupiKuText.LabelStrong14,
                            color = RupiKuColors.BlueLight,
                        )
                    }
                }
                HomeBillsCard(state, onEvent)
            }

            // Section 3: Ringkasan Keuangan
            HomeReportSummaryCard(
                state = state,
                onViewDetail = { onEvent(HomeEvent.ReportClicked) },
            )

            Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Size.BottomBarClearance))
        }
    }

    state.paying?.let { paying ->
        PayBillSheet(state = state, paying = paying, onEvent = onEvent)
    }
}

@Composable
private fun HomeHeader(state: HomeUiState, hidden: Boolean, onToggleHidden: () -> Unit, onEvent: (HomeEvent) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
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
    Column(Modifier.fillMaxWidth().padding(top = RupiKuTokens.Space.Lg), horizontalAlignment = Alignment.CenterHorizontally) {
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
                    Modifier.size(RupiKuTokens.Size.MinTouch)
                        .clip(CircleShape).squishyClickable(isCircle = true, onClick = onToggleHidden),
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
            Text("Belum ada kantong", style = RupiKuText.Caption13, color = RupiKuColors.GlassText, modifier = Modifier.padding(top = RupiKuTokens.Space.Xs))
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
                    color = RupiKuColors.HeaderText,
                    modifier = Modifier
                        .heightIn(min = RupiKuTokens.Size.MinTouch)
                        .squishyClickable { onEvent(HomeEvent.BudgetClicked) }
                        .wrapContentHeight(Alignment.CenterVertically),
                )
            }
        }
        if (state.budgets.isEmpty()) {
            Text("Belum ada bajet.", style = RupiKuText.Body15.copy(lineHeight = RupiKuText.Body15.fontSize * RupiKuTokens.Home.BodyLineHeight), color = RupiKuColors.HeaderText)
        }
        state.allowances.forEach { AllowanceRow(it) }
        state.alerts.forEach { AlertRow(it) }
    }
}

@Composable
private fun AllowanceRow(budget: BudgetUi) {
    Column(Modifier.padding(top = RupiKuTokens.Space.Sm)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(budget.name, style = RupiKuText.Body15, color = RupiKuColors.HeaderText)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(budget.dailyAllowance.toRupiah(), style = RupiKuText.Title20, color = RupiKuColors.HeaderText)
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
        Text(budget.name, style = RupiKuText.Label14, color = RupiKuColors.HeaderText)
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
