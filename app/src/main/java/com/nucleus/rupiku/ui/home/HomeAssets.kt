package com.nucleus.rupiku.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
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
import kotlinx.coroutines.launch
import kotlin.math.abs

private val DeckPeekStep = 44.dp
private val AssetCardHeight = 168.dp
private val SnapDpSpec = spring<Dp>(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
private val SnapFloatSpec = spring<Float>(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)

@Composable
internal fun AssetSection(state: HomeUiState, onEvent: (HomeEvent) -> Unit) {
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
    val dragX = remember { Animatable(0f) }
    var activeDragCardId by remember { mutableStateOf<Long?>(null) }
    val snapThresholdPx = with(density) { 56.dp.toPx() }

    fun selectFront(targetIndex: Int) {
        if (count <= 1) return
        val safeIdx = ((targetIndex % count) + count) % count
        frontId = orderedIds[safeIdx]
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
                        Modifier.pointerInput(count, frontId) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    activeDragCardId = frontId
                                },
                                onDragEnd = {
                                    scope.launch {
                                        val current = dragX.value
                                        if (abs(current) >= snapThresholdPx) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            // Geser kiri maupun geser kanan sama-sama menyingkirkan kartu terdepan
                                            // ke paling belakang dan memajukan kartu tepat di belakangnya ke depan.
                                            selectFront(frontIndex + 1)
                                        }
                                        dragX.animateTo(0f, SnapFloatSpec)
                                        activeDragCardId = null
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        dragX.animateTo(0f, SnapFloatSpec)
                                        activeDragCardId = null
                                    }
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    scope.launch {
                                        if (activeDragCardId == null) activeDragCardId = frontId
                                        dragX.snapTo((dragX.value + dragAmount).coerceIn(-220f, 220f))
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
                    val isBeingDraggedOrTucked = activeDragCardId == asset.id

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

                    AssetCard(
                        asset = asset,
                        cardBg = assetCardColor(assetIndex),
                        front = isFront,
                        stacked = slot > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(slot.toFloat())
                            .offset { IntOffset(0, offsetY.roundToPx()) }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                if (isBeingDraggedOrTucked) {
                                    translationX = dragX.value
                                    rotationZ = dragX.value / 42f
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

private val AssetCardCycle = listOf(
    RupiKuColors.BlueDark,  // Aset ke-1, 4, 7, ...
    RupiKuColors.BlueLight, // Aset ke-2, 5, 8, ...
    RupiKuColors.Yellow,    // Aset ke-3, 6, 9, ...
)

internal fun assetCardColor(index: Int): Color =
    AssetCardCycle[((index % AssetCardCycle.size) + AssetCardCycle.size) % AssetCardCycle.size]

internal fun AssetSource.cardColor(): Color = when (this) {
    AssetSource.CASH -> RupiKuColors.Yellow
    AssetSource.EWALLET -> RupiKuColors.BlueLight
    AssetSource.BANK -> RupiKuColors.BlueDark
}

@Composable
private fun AssetCard(
    asset: AssetUi,
    cardBg: Color,
    front: Boolean,
    stacked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val isLightCard = cardBg == RupiKuColors.Yellow
    val content = if (isLightCard) RupiKuColors.InkStatic else RupiKuColors.WhiteStatic
    val subAlpha by animateFloatAsState(
        targetValue = if (front) RupiKuTokens.Home.SubtitleAlphaFront else 0f,
        animationSpec = SnapFloatSpec,
        label = "asset_sub_alpha_${asset.id}",
    )
    val chipBg = if (isLightCard) Color.Black.copy(alpha = 0.08f) else RupiKuColors.PocketChip
    val visiblePockets = asset.pockets.take(2)
    val interaction = remember(asset.id) { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .height(AssetCardHeight)
            .then(if (stacked) Modifier.shadow(RupiKuTokens.Home.CardShadow, cardShape) else Modifier)
            .clip(cardShape)
            .background(cardBg)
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
            Text(asset.balance.toRupiah(), style = RupiKuText.Title16, color = content)
        }
        Spacer(Modifier.weight(1f))
        AnimatedVisibility(
            visible = front,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs)) {
                if (visiblePockets.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
                        visiblePockets.forEach { PocketChip(it.name, it.balance, content, chipBg, Modifier.weight(1f)) }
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
                        Text(asset.unallocated.toRupiah(), style = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold), color = content.copy(alpha = RupiKuTokens.Home.SubtitleAlphaBack))
                    }
                }
            }
        }
    }
}

@Composable
private fun PocketChip(name: String, balance: Long, content: Color, background: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Md))
            .background(background)
            .padding(horizontal = RupiKuTokens.Space.Md, vertical = RupiKuTokens.Space.Sm),
    ) {
        Text(name, style = RupiKuText.Small12, color = content.copy(alpha = RupiKuTokens.Home.PocketNameAlpha))
        Text(balance.toRupiah(), style = RupiKuText.LabelStrong14, color = content)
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
