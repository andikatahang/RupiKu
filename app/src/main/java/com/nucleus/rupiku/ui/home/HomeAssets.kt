package com.nucleus.rupiku.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.MorphDotIndicator
import com.nucleus.rupiku.ui.components.PillButton
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

private val DeckPeekStep = 44.dp
private val AssetCardHeight = 168.dp
private val SnapDpSpec = spring<Dp>(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
private val SnapFloatSpec = spring<Float>(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)

private enum class DeckDragPhase { IDLE, DRAGGING, SWEEPING_OUT, TUCKING_BACK }

@Composable
internal fun AssetSection(state: HomeUiState, hidden: Boolean, onEvent: (HomeEvent) -> Unit) {
    // Urutan penambahan aset menentukan warna siklik tetap:
    // aset 1 = Biru Gelap, aset 2 = Biru Muda, aset 3 = Kuning, aset 4 = Biru Gelap, dst.
    val ordered = state.assets
    if (ordered.isEmpty()) return

    val orderedIds = remember(ordered) { ordered.map { it.id } }
    val count = ordered.size
    val lastSlot = count - 1
    var frontId by remember { mutableStateOf(orderedIds.first()) }
    if (frontId !in orderedIds) {
        frontId = orderedIds.first()
    }
    val frontIndex = orderedIds.indexOf(frontId).coerceAtLeast(0)

    // Invarian siklik: front selalu di slot terakhir, kartu berikutnya tepat di belakangnya (lastSlot - 1), dst.
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val animatedDragX = remember { Animatable(0f) }
    var liveDragX by remember { mutableFloatStateOf(0f) }
    var dragPhase by remember { mutableStateOf(DeckDragPhase.IDLE) }
    var activeDragCardId by remember { mutableStateOf<Long?>(null) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    val latestFrontId by rememberUpdatedState(frontId)
    val latestFrontIndex by rememberUpdatedState(frontIndex)
    val latestOrderedIds by rememberUpdatedState(orderedIds)

    val maxDragPx = with(density) { 240.dp.toPx() }
    val snapThresholdPx = with(density) { 52.dp.toPx() }
    val flickVelocityPx = with(density) { 420.dp.toPx() }
    val sweepOutMinPx = with(density) { 148.dp.toPx() }
    val sweepOutExtraPx = with(density) { 28.dp.toPx() }
    val rotationDivisorPx = with(density) { 18.dp.toPx() }

    fun selectFront(targetIndex: Int) {
        val ids = latestOrderedIds
        if (ids.size <= 1) return
        val safeIdx = ((targetIndex % ids.size) + ids.size) % ids.size
        frontId = ids[safeIdx]
    }

    val deckHeight = DeckPeekStep * lastSlot + AssetCardHeight

    Column(
        Modifier.fillMaxWidth().fadeUpReveal(0),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(deckHeight)
                .then(
                    if (count > 1) {
                        Modifier.pointerInput(count) {
                            val velocityTracker = VelocityTracker()
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    settleJob?.cancel()
                                    velocityTracker.resetTracking()
                                    liveDragX = 0f
                                    activeDragCardId = latestFrontId
                                    dragPhase = DeckDragPhase.DRAGGING
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    // Sinkron 1:1 tanpa membuat coroutine tiap piksel sehingga tidak patah-patah.
                                    liveDragX = (liveDragX + dragAmount).coerceIn(-maxDragPx, maxDragPx)
                                },
                                onDragEnd = {
                                    val startX = liveDragX
                                    val velocityX = velocityTracker.calculateVelocity().x
                                    val shouldAdvance = abs(startX) >= snapThresholdPx || abs(velocityX) >= flickVelocityPx
                                    val dir = when {
                                        startX != 0f -> sign(startX)
                                        velocityX != 0f -> sign(velocityX)
                                        else -> -1f
                                    }
                                    settleJob?.cancel()
                                    settleJob = scope.launch {
                                        animatedDragX.snapTo(startX)
                                        if (shouldAdvance) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            // Fase 1: ayunkan kartu terdepan sedikit lebih keluar sambil tetap di lapisan atas
                                            dragPhase = DeckDragPhase.SWEEPING_OUT
                                            val peakX = dir * maxOf(abs(startX) + sweepOutExtraPx, sweepOutMinPx)
                                            animatedDragX.animateTo(
                                                targetValue = peakX,
                                                animationSpec = tween(durationMillis = 95, easing = FastOutLinearInEasing),
                                            )
                                            // Fase 2: turunkan ke paling belakang lalu meluncur mulus kembali ke x = 0
                                            selectFront(latestFrontIndex + 1)
                                            dragPhase = DeckDragPhase.TUCKING_BACK
                                            animatedDragX.animateTo(0f, SnapFloatSpec)
                                        } else {
                                            dragPhase = DeckDragPhase.TUCKING_BACK
                                            animatedDragX.animateTo(0f, SnapFloatSpec)
                                        }
                                        liveDragX = 0f
                                        dragPhase = DeckDragPhase.IDLE
                                        activeDragCardId = null
                                    }
                                },
                                onDragCancel = {
                                    val startX = liveDragX
                                    settleJob?.cancel()
                                    settleJob = scope.launch {
                                        animatedDragX.snapTo(startX)
                                        dragPhase = DeckDragPhase.TUCKING_BACK
                                        animatedDragX.animateTo(0f, SnapFloatSpec)
                                        liveDragX = 0f
                                        dragPhase = DeckDragPhase.IDLE
                                        activeDragCardId = null
                                    }
                                },
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            ordered.forEachIndexed { assetIndex, asset ->
                key(asset.id) {
                    val distanceAhead = (assetIndex - frontIndex + count) % count
                    val slot = lastSlot - distanceAhead
                    val isFront = slot == lastSlot
                    val depthFromFront = distanceAhead
                    val isActiveCard = activeDragCardId == asset.id

                    val offsetY by animateDpAsState(
                        targetValue = DeckPeekStep * slot,
                        animationSpec = SnapDpSpec,
                        label = "card_y_${asset.id}",
                    )
                    val scale by animateFloatAsState(
                        targetValue = (1f - depthFromFront * 0.036f).coerceAtLeast(0.88f),
                        animationSpec = SnapFloatSpec,
                        label = "card_scale_${asset.id}",
                    )
                    val cardZIndex = when {
                        isActiveCard && (dragPhase == DeckDragPhase.DRAGGING || dragPhase == DeckDragPhase.SWEEPING_OUT) ->
                            (lastSlot + 1).toFloat()
                        else -> slot.toFloat()
                    }

                    AssetCard(
                        asset = asset,
                        cardBg = assetCardColor(assetIndex),
                        front = isFront,
                        stacked = slot > 0,
                        hidden = hidden,
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(cardZIndex)
                            .graphicsLayer {
                                translationY = offsetY.toPx()
                                scaleX = scale
                                scaleY = scale
                                if (isActiveCard) {
                                    val currentX = if (dragPhase == DeckDragPhase.DRAGGING) liveDragX else animatedDragX.value
                                    translationX = currentX
                                    rotationZ = (currentX / rotationDivisorPx).coerceIn(-12f, 12f)
                                }
                            },
                        onClick = {
                            if (isFront) {
                                onEvent(HomeEvent.AssetClicked(asset.id))
                            } else {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectFront(assetIndex)
                            }
                        },
                    )
                }
            }
        }

        if (count > 1) {
            MorphDotIndicator(
                count = count,
                selectedIndex = frontIndex,
                onSelect = { selectFront(it) },
                showArrows = true,
                onPrev = { selectFront(frontIndex - 1) },
                onNext = { selectFront(frontIndex + 1) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun AddAssetPill(onClick: () -> Unit) {
    PillButton(
        text = "Tambah",
        onClick = onClick,
        icon = Icons.Rounded.Add,
        height = RupiKuTokens.Size.PillSmall,
    )
}

internal fun assetCardColor(index: Int): Color {
    val cycle = listOf(
        RupiKuColors.AssetCardNavy,   // Aset ke-1, 4, 7, ...
        RupiKuColors.AssetCardBlue,   // Aset ke-2, 5, 8, ...
        RupiKuColors.AssetCardYellow, // Aset ke-3, 6, 9, ...
    )
    return cycle[((index % cycle.size) + cycle.size) % cycle.size]
}

internal fun AssetSource.cardColor(): Color = when (this) {
    AssetSource.CASH -> RupiKuColors.AssetCardYellow
    AssetSource.EWALLET -> RupiKuColors.AssetCardBlue
    AssetSource.BANK -> RupiKuColors.AssetCardNavy
}

@Composable
private fun AssetCard(
    asset: AssetUi,
    cardBg: Color,
    front: Boolean,
    stacked: Boolean,
    hidden: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val isLightCard = cardBg == RupiKuColors.AssetCardYellow
    val content = if (isLightCard) RupiKuColors.InkStatic else RupiKuColors.WhiteStatic
    val subAlpha by animateFloatAsState(
        targetValue = if (front) RupiKuTokens.Home.SubtitleAlphaFront else 0f,
        animationSpec = SnapFloatSpec,
        label = "asset_sub_alpha_${asset.id}",
    )
    val chipBg = if (isLightCard) Color.Black.copy(alpha = 0.09f) else RupiKuColors.PocketChip
    val visiblePockets = asset.pockets.take(2)
    val interaction = remember(asset.id) { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .height(AssetCardHeight)
            .then(if (stacked) Modifier.shadow(RupiKuTokens.Home.CardShadow, cardShape) else Modifier)
            .clip(cardShape)
            .background(cardBg)
            .border(1.dp, RupiKuColors.AssetCardDarkBorder, cardShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(
                start = RupiKuTokens.Space.Screen,
                end = RupiKuTokens.Space.Screen,
                top = RupiKuTokens.Space.Md,
                bottom = RupiKuTokens.Space.Lg,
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
            MorphingBalanceText(
                amountText = asset.balance.toRupiah(),
                hidden = hidden,
                textStyle = RupiKuText.Title16,
                color = content,
            )
        }
        Spacer(Modifier.weight(1f))
        val pocketsAlpha by animateFloatAsState(
            targetValue = if (front) 1f else 0f,
            animationSpec = tween(durationMillis = 180),
            label = "asset_pockets_alpha_${asset.id}",
        )
        Column(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = pocketsAlpha },
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs),
        ) {
            if (visiblePockets.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
                    visiblePockets.forEach { PocketChip(it.name, it.balance, hidden, content, chipBg, Modifier.weight(1f)) }
                    if (visiblePockets.size == 1) Spacer(Modifier.weight(1f))
                }
            } else if (asset.unallocated == 0L) {
                Text(
                    "Belum ada kantong",
                    style = RupiKuText.Caption13,
                    color = content.copy(alpha = RupiKuTokens.Home.SubtitleAlphaBack),
                )
            }
            if (asset.unallocated > 0) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tak dialokasikan", style = RupiKuText.Caption13, color = content.copy(alpha = RupiKuTokens.Home.SubtitleAlphaBack))
                    MorphingBalanceText(
                        amountText = asset.unallocated.toRupiah(),
                        hidden = hidden,
                        textStyle = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold),
                        color = content.copy(alpha = RupiKuTokens.Home.SubtitleAlphaBack),
                    )
                }
            }
        }
    }
}

@Composable
private fun PocketChip(name: String, balance: Long, hidden: Boolean, content: Color, background: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Md))
            .background(background)
            .padding(horizontal = RupiKuTokens.Space.Md, vertical = RupiKuTokens.Space.Sm),
    ) {
        Text(name, style = RupiKuText.Small12, color = content.copy(alpha = RupiKuTokens.Home.PocketNameAlpha))
        MorphingBalanceText(
            amountText = balance.toRupiah(),
            hidden = hidden,
            textStyle = RupiKuText.LabelStrong14,
            color = content,
        )
    }
}

internal fun Modifier.dashedBorder(radius: Dp, width: Dp): Modifier = drawBehind {
    val on = RupiKuTokens.Home.DashOn.toPx()
    val off = RupiKuTokens.Home.DashOff.toPx()
    drawRoundRect(
        RupiKuColors.DashedBorder, cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(width.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(on, off))),
    )
}
