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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlinx.coroutines.launch
import kotlin.math.abs

private val DeckPeekStep = 64.dp
private val SnapDpSpec = spring<Dp>(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium)
private val SnapFloatSpec = spring<Float>(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium)

@Composable
internal fun AssetSection(state: HomeUiState, onEvent: (HomeEvent) -> Unit) {
    // Saldo terkecil di belakang, terbesar awalnya di depan (papan BerandaFigma).
    val ordered = remember(state.assets) { state.assets.sortedBy { it.balance } }
    if (ordered.isEmpty()) return

    var frontId by rememberSaveable { mutableIntStateOf(ordered.last().id.toInt()) }
    val frontIndex = ordered.indexOfFirst { it.id.toInt() == frontId }.takeIf { it >= 0 } ?: ordered.lastIndex
    val count = ordered.size
    val lastSlot = count - 1
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dragX = remember { Animatable(0f) }
    val snapThresholdPx = with(density) { 64.dp.toPx() }
    var frontHeightPx by remember { mutableIntStateOf(0) }

    fun rotateDeck(delta: Int) {
        if (count <= 1) return
        val next = (frontIndex + delta + count) % count
        frontId = ordered[next].id.toInt()
    }

    val frontHeightDp = with(density) { frontHeightPx.toDp() }.coerceAtLeast(168.dp)
    val deckHeight by animateDpAsState(
        targetValue = DeckPeekStep * lastSlot + frontHeightDp,
        animationSpec = SnapDpSpec,
        label = "asset_deck_height",
    )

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
                        Modifier.pointerInput(count, frontIndex) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        val current = dragX.value
                                        if (abs(current) >= snapThresholdPx) {
                                            rotateDeck(if (current < 0f) -1 else 1)
                                        }
                                        dragX.animateTo(0f, SnapFloatSpec)
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { dragX.animateTo(0f, SnapFloatSpec) }
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    scope.launch {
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
            ordered.forEachIndexed { index, asset ->
                key(asset.id) {
                    // Slot siklik: 0 = paling belakang, lastSlot = paling depan (terbuka kantongnya).
                    val slot = (index - frontIndex - 1 + count * 2) % count
                    val isFront = slot == lastSlot
                    val depthFromFront = lastSlot - slot

                    val offsetY by animateDpAsState(
                        targetValue = DeckPeekStep * slot,
                        animationSpec = SnapDpSpec,
                        label = "card_y_${asset.id}",
                    )
                    val scale by animateFloatAsState(
                        targetValue = (1f - depthFromFront * 0.035f).coerceAtLeast(0.88f),
                        animationSpec = SnapFloatSpec,
                        label = "card_scale_${asset.id}",
                    )

                    AssetCard(
                        asset = asset,
                        front = isFront,
                        stacked = slot > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(slot.toFloat())
                            .offset { IntOffset(0, offsetY.roundToPx()) }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                if (isFront) {
                                    translationX = dragX.value
                                    rotationZ = dragX.value / 42f
                                }
                            }
                            .then(
                                if (isFront) {
                                    Modifier.onSizeChanged { frontHeightPx = it.height }
                                } else {
                                    Modifier
                                },
                            ),
                        onClick = {
                            if (isFront) {
                                onEvent(HomeEvent.AssetClicked(asset.id))
                            } else {
                                frontId = asset.id.toInt()
                            }
                        },
                    )
                }
            }
        }

        if (count > 1) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ordered.forEachIndexed { index, asset ->
                    val active = index == frontIndex
                    val dotWidth by animateDpAsState(
                        targetValue = if (active) 20.dp else 6.dp,
                        animationSpec = SnapDpSpec,
                        label = "deck_dot_${asset.id}",
                    )
                    Box(
                        Modifier
                            .height(6.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(if (active) RupiKuColors.Ink else RupiKuColors.Disabled)
                            .clickable(role = Role.Button, onClickLabel = "Tampilkan ${asset.name}") {
                                frontId = asset.id.toInt()
                            },
                    )
                }
            }
        }
    }
}

@Composable
internal fun AddAssetPill(onClick: () -> Unit) {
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

internal fun AssetSource.cardColor(): Color = when (this) {
    AssetSource.CASH -> RupiKuColors.Yellow
    AssetSource.EWALLET -> RupiKuColors.BlueLight
    AssetSource.BANK -> RupiKuColors.BlueDark
}

@Composable
private fun AssetCard(asset: AssetUi, front: Boolean, stacked: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val isCash = asset.source == AssetSource.CASH
    val content = if (isCash) RupiKuColors.Ink else RupiKuColors.White
    val subAlpha = if (front) RupiKuTokens.Home.SubtitleAlphaFront else RupiKuTokens.Home.SubtitleAlphaBack
    val chipBg = if (isCash) Color.Black.copy(alpha = 0.08f) else RupiKuColors.PocketChip
    Column(
        modifier
            .fillMaxWidth()
            .then(if (stacked) Modifier.shadow(RupiKuTokens.Home.CardShadow, cardShape) else Modifier)
            .clip(cardShape)
            .background(asset.source.cardColor())
            .clickable(role = Role.Button, onClick = onClick)
            .padding(
                start = RupiKuTokens.Space.Screen, end = RupiKuTokens.Space.Screen, top = RupiKuTokens.Space.Lg,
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
        AnimatedVisibility(
            visible = front,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(Modifier.fillMaxWidth()) {
                asset.pockets.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().padding(top = RupiKuTokens.Space.Md), horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
                        pair.forEach { PocketChip(it.name, it.balance, content, chipBg, Modifier.weight(1f)) }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                if (asset.unallocated > 0) {
                    Row(Modifier.fillMaxWidth().padding(top = RupiKuTokens.Space.Xs), horizontalArrangement = Arrangement.SpaceBetween) {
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
