package com.nucleus.rupiku.ui.asset

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.components.AmountKeypadSheet
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.IconCircle
import com.nucleus.rupiku.ui.components.KeypadFunction
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.tiltLiftCard
import com.nucleus.rupiku.ui.home.cardColor
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val cardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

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
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
        ) {
            Text("Pilih sumber", style = RupiKuText.Title16, color = RupiKuColors.Ink)
            listOf(AssetSource.BANK, AssetSource.EWALLET).forEachIndexed { index, source ->
                ProviderCard(source, subtitleOf(source), state.selectedProvider(source), onEvent, Modifier.fadeUpReveal(index))
            }
            CashCard(subtitleOf(AssetSource.CASH), Modifier.fadeUpReveal(2)) { onEvent(AddAssetEvent.ProviderSelected(AssetSource.CASH, "")) }
            Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Space.Xxl))
        }
    }
    val source = state.source
    if (source != null && state.step == AddAssetStep.DETAILS) {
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
            titleLeading = { Icon(source.icon, null, tint = RupiKuColors.Ink, modifier = Modifier.size(RupiKuTokens.Asset.TitleIcon)) },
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

private fun subtitleOf(source: AssetSource) = when (source) {
    AssetSource.BANK -> "Rekening tabungan atau giro"
    AssetSource.EWALLET -> "Saldo e-wallet"
    AssetSource.CASH -> "Uang di dompet atau celengan"
}

private fun AddAssetUiState.selectedProvider(source: AssetSource): String? =
    if (step != AddAssetStep.SOURCE && this.source == source) provider else null

@Composable
private fun SourceIcon(source: AssetSource) {
    IconCircle(
        source.icon,
        containerColor = source.cardColor(),
        contentColor = if (source == AssetSource.CASH) RupiKuColors.InkStatic else RupiKuColors.WhiteStatic,
    )
}

@Composable
private fun SourceTitle(source: AssetSource, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(source.label, style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Ink)
        Text(subtitle, style = RupiKuText.Caption13, color = RupiKuColors.Secondary, modifier = Modifier.padding(top = RupiKuTokens.Space.Xs))
    }
}

/** Kartu induk Bank atau Dompet digital; tingginya mengikuti jumlah baris kartu anak. */
@Composable
private fun ProviderCard(
    source: AssetSource,
    subtitle: String,
    selected: String?,
    onEvent: (AddAssetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .border(1.dp, RupiKuColors.Line, cardShape)
            .padding(RupiKuTokens.Space.Lg),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md)) {
            SourceIcon(source)
            SourceTitle(source, subtitle)
        }
        source.providers.chunked(RupiKuTokens.Asset.ProviderColumns).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Asset.ProviderGap)) {
                rowItems.forEach { provider ->
                    ProviderTile(provider, provider == selected, Modifier.weight(1f)) {
                        onEvent(AddAssetEvent.ProviderSelected(source, provider))
                    }
                }
                repeat(RupiKuTokens.Asset.ProviderColumns - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ProviderTile(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Md)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier
            .height(RupiKuTokens.Size.Control)
            .tiltLiftCard(interactionSource = interactionSource, selected = selected, shape = shape)
            .clip(shape)
            .background(if (selected) RupiKuColors.Ink else RupiKuColors.White)
            .border(1.5.dp, if (selected) RupiKuColors.Ink else RupiKuColors.TileBorder, shape)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = RupiKuText.LabelStrong14, color = if (selected) RupiKuColors.White else RupiKuColors.Ink)
    }
}

@Composable
private fun CashCard(subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .tiltLiftCard(interactionSource = interactionSource, selected = false, shape = cardShape)
            .clip(cardShape)
            .background(RupiKuColors.White)
            .border(1.dp, RupiKuColors.Line, cardShape)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .padding(RupiKuTokens.Space.Lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        SourceIcon(AssetSource.CASH)
        SourceTitle(AssetSource.CASH, subtitle, Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = RupiKuColors.Ink, modifier = Modifier.size(RupiKuTokens.Asset.TitleIcon))
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun AddAssetScreenPreview() = RupiKuTheme { AddAssetScreen(AddAssetUiState(), {}) }
