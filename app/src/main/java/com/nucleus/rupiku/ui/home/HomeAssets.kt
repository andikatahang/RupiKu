package com.nucleus.rupiku.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

@Composable
internal fun AssetSection(state: HomeUiState, onEvent: (HomeEvent) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Aset", style = RupiKuText.Title18, color = RupiKuColors.Ink)
        AddAssetPill { onEvent(HomeEvent.AddAssetClicked) }
    }
    Spacer(Modifier.height(RupiKuTokens.Space.Sm))
    // Saldo terkecil di belakang, terbesar di depan dan terbuka (papan BerandaFigma).
    val ordered = state.assets.sortedBy { it.balance }
    Column(verticalArrangement = Arrangement.spacedBy(-RupiKuTokens.Home.CardOverlap)) {
        ordered.forEachIndexed { index, asset ->
            AssetCard(
                asset,
                front = index == ordered.lastIndex,
                stacked = index > 0,
                modifier = Modifier.fadeUpReveal(index),
            ) { onEvent(HomeEvent.AssetClicked(asset.id)) }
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

internal fun AssetSource.cardColor(): Color = when (this) {
    AssetSource.CASH -> RupiKuColors.Yellow
    AssetSource.EWALLET -> RupiKuColors.BlueLight
    AssetSource.BANK -> RupiKuColors.BlueDark
}

@Composable
private fun AssetCard(asset: AssetUi, front: Boolean, stacked: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val content = if (asset.source == AssetSource.CASH) RupiKuColors.Ink else RupiKuColors.White
    val subAlpha = if (front) RupiKuTokens.Home.SubtitleAlphaFront else RupiKuTokens.Home.SubtitleAlphaBack
    Column(
        modifier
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
                    Text("Tak dialokasikan", style = RupiKuText.Caption13, color = content.copy(alpha = RupiKuTokens.Home.SubtitleAlphaBack))
                    Text(asset.unallocated.toRupiah(), style = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold), color = content.copy(alpha = RupiKuTokens.Home.SubtitleAlphaBack))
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
