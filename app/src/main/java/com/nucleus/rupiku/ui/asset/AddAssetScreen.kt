package com.nucleus.rupiku.ui.asset

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.ui.components.AmountKeypadSheet
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.KeypadFunction
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.tiltLiftCard
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private const val GRID_COLUMNS = 4
private val TileGap = 10.dp

/** Papan TambahAsetF (langkah 1) dan AsetInputF (langkah 2); setelah simpan langsung menuju Detail Aset baru. */
@Composable
fun AddAssetScreen(state: AddAssetUiState, onEvent: (AddAssetEvent) -> Unit, modifier: Modifier = Modifier) {
    HeaderSheetLayout(
        modifier = modifier,
        header = { TopBar("Tambah aset", onBack = { onEvent(AddAssetEvent.Back) }) },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = RupiKuTokens.Space.Screen, end = RupiKuTokens.Space.Screen, top = RupiKuTokens.Space.Xxl),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xxl),
        ) {
            ProviderSection(
                title = "Bank",
                source = AssetSource.BANK,
                selected = state.selectedProvider(AssetSource.BANK),
                onEvent = onEvent,
                baseIndex = 0,
            )
            ProviderSection(
                title = "Dompet digital",
                source = AssetSource.EWALLET,
                selected = state.selectedProvider(AssetSource.EWALLET),
                onEvent = onEvent,
                baseIndex = 2,
            )
            Column(verticalArrangement = Arrangement.spacedBy(TileGap)) {
                Text(
                    "Tunai",
                    style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Bold),
                    color = RupiKuColors.Secondary,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                    CashSquareTile(
                        selected = state.step != AddAssetStep.SOURCE && state.source == AssetSource.CASH,
                        modifier = Modifier.weight(1f).fadeUpReveal(4),
                        onClick = { onEvent(AddAssetEvent.ProviderSelected(AssetSource.CASH, "")) },
                    )
                    repeat(GRID_COLUMNS - 1) { Spacer(Modifier.weight(1f)) }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Space.Xxl))
        }
    }
    val source = state.source
    if (source != null && state.step == AddAssetStep.DETAILS) {
        val logoRes = providerLogoRes(state.provider, RupiKuColors.isDark)
        AmountKeypadSheet(
            title = state.provider.ifBlank { source.label },
            onClose = { onEvent(AddAssetEvent.CloseSheet) },
            expression = state.balance,
            onKey = { onEvent(AddAssetEvent.KeypadPressed(it)) },
            function = KeypadFunction.Clear,
            primaryLabel = "Simpan aset",
            onPrimary = { onEvent(AddAssetEvent.SaveAssetClicked) },
            primaryEnabled = state.canSaveAsset,
            primaryMorphOnClick = true,
            primaryMorphStatus = state.saveStatus,
            onPrimaryMorphErrorSettled = { onEvent(AddAssetEvent.SaveSettled) },
            onPrimaryMorphSuccessSettled = { onEvent(AddAssetEvent.SaveSettled) },
            message = state.message,
            titleLeading = {
                when {
                    source == AssetSource.CASH -> Image(
                        painter = painterResource(R.drawable.ic_belum_ada_aset),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(30.dp),
                    )
                    logoRes != null -> Image(
                        painter = painterResource(logoRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.sizeIn(maxWidth = 56.dp, maxHeight = 22.dp),
                    )
                    else -> Icon(source.icon, null, tint = RupiKuColors.Ink, modifier = Modifier.size(RupiKuTokens.Asset.TitleIcon))
                }
            },
            amountCaption = "Saldo saat ini",
            above = {
                Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
                    FieldLabel("Nama aset")
                    RupiKuTextField(state.name, { onEvent(AddAssetEvent.NameChanged(it)) }, trailingIcon = Icons.Rounded.Edit)
                    Text(
                        "Boleh Rp0. Saldo awal tidak tercatat sebagai pemasukan.",
                        style = RupiKuText.Small12,
                        color = RupiKuColors.Secondary,
                    )
                }
            },
        )
    }
}

private fun AddAssetUiState.selectedProvider(source: AssetSource): String? =
    if (step != AddAssetStep.SOURCE && this.source == source) provider else null

@Composable
private fun ProviderSection(
    title: String,
    source: AssetSource,
    selected: String?,
    onEvent: (AddAssetEvent) -> Unit,
    baseIndex: Int,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TileGap)) {
        Text(
            title,
            style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Bold),
            color = RupiKuColors.Secondary,
        )
        source.providers.chunked(GRID_COLUMNS).forEachIndexed { rowIdx, rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                rowItems.forEachIndexed { colIdx, provider ->
                    val isOther = provider.equals("Lainnya", ignoreCase = true)
                    val tileMod = Modifier.weight(1f).fadeUpReveal(baseIndex + rowIdx + colIdx)
                    if (isOther) {
                        OtherProviderTile(tileMod) { onEvent(AddAssetEvent.ProviderSelected(source, provider)) }
                    } else {
                        ProviderSquareTile(
                            label = provider,
                            selected = provider == selected,
                            modifier = tileMod,
                        ) { onEvent(AddAssetEvent.ProviderSelected(source, provider)) }
                    }
                }
                repeat(GRID_COLUMNS - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ProviderSquareTile(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Md)
    val interactionSource = remember { MutableInteractionSource() }
    val logoRes = providerLogoRes(label, isDark = if (selected) !RupiKuColors.isDark else RupiKuColors.isDark)
    Box(
        modifier
            .aspectRatio(1f)
            .tiltLiftCard(interactionSource = interactionSource, selected = selected, shape = shape)
            .clip(shape)
            .background(if (selected) RupiKuColors.Ink else RupiKuColors.White)
            .border(1.5.dp, if (selected) RupiKuColors.Ink else RupiKuColors.TileBorder, shape)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (logoRes != null) {
                Box(Modifier.height(26.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(logoRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.sizeIn(maxWidth = 56.dp, maxHeight = 20.dp),
                    )
                }
            }
            Text(
                label,
                style = RupiKuText.Small12.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (selected) RupiKuColors.White else RupiKuColors.Ink,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OtherProviderTile(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Md)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier
            .aspectRatio(1f)
            .tiltLiftCard(interactionSource = interactionSource, selected = false, shape = shape)
            .clip(shape)
            .background(RupiKuColors.Note)
            .dashedTileBorder(RupiKuColors.Secondary, shape)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = RupiKuColors.Ink, modifier = Modifier.size(24.dp))
            Text("Lainnya", style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
        }
    }
}

@Composable
private fun CashSquareTile(selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Md)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier
            .aspectRatio(1f)
            .tiltLiftCard(interactionSource = interactionSource, selected = selected, shape = shape)
            .clip(shape)
            .background(if (selected) RupiKuColors.Ink else RupiKuColors.White)
            .border(1.5.dp, if (selected) RupiKuColors.Ink else RupiKuColors.TileBorder, shape)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_belum_ada_aset),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(34.dp),
            )
            Text(
                "Tunai",
                style = RupiKuText.Small12.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (selected) RupiKuColors.White else RupiKuColors.Ink,
            )
        }
    }
}

@DrawableRes
private fun providerLogoRes(provider: String, isDark: Boolean): Int? = when (provider.lowercase()) {
    "bca" -> if (isDark) R.drawable.ic_asset_bca_dark else R.drawable.ic_asset_bca
    "bri" -> if (isDark) R.drawable.ic_asset_bri_dark else R.drawable.ic_asset_bri
    "mandiri" -> if (isDark) R.drawable.ic_asset_mandiri_dark else R.drawable.ic_asset_mandiri
    "bni" -> if (isDark) R.drawable.ic_asset_bni_dark else R.drawable.ic_asset_bni
    "bsi" -> if (isDark) R.drawable.ic_asset_bsi_dark else R.drawable.ic_asset_bsi
    "gopay" -> if (isDark) R.drawable.ic_asset_gopay_dark else R.drawable.ic_asset_gopay
    "shopeepay" -> if (isDark) R.drawable.ic_asset_shopeepay_dark else R.drawable.ic_asset_shopeepay
    "dana" -> if (isDark) R.drawable.ic_asset_dana_dark else R.drawable.ic_asset_dana
    "ovo" -> if (isDark) R.drawable.ic_asset_ovo_dark else R.drawable.ic_asset_ovo
    else -> null
}

private fun Modifier.dashedTileBorder(color: Color, shape: RoundedCornerShape): Modifier = drawWithContent {
    drawContent()
    val stroke = 1.5.dp.toPx()
    val outline = shape.createOutline(size.copy(size.width - stroke, size.height - stroke), layoutDirection, this)
    translate(stroke / 2, stroke / 2) {
        drawOutline(outline, color, style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun AddAssetScreenPreview() = RupiKuTheme { AddAssetScreen(AddAssetUiState(), {}) }
