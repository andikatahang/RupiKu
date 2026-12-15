package com.nucleus.rupiku.ui.asset

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.AmountKeypadSheet
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.IconCircle
import com.nucleus.rupiku.ui.components.KeypadFunction
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.home.cardColor
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val cardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

/** Papan TambahAsetF (langkah 1), AsetInputF (langkah 2), dan AsetKantongF (langkah 3). */
@Composable
fun AddAssetScreen(state: AddAssetUiState, onEvent: (AddAssetEvent) -> Unit, modifier: Modifier = Modifier) {
    HeaderSheetLayout(
        modifier = modifier,
        header = { TopBar("Tambah aset", onBack = { onEvent(AddAssetEvent.Back) }) },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
        ) {
            Text("Pilih sumber", style = RupiKuText.Title16, color = RupiKuColors.Ink)
            listOf(AssetSource.BANK, AssetSource.EWALLET).forEach { source ->
                ProviderCard(source, subtitleOf(source), state.selectedProvider(source), onEvent)
            }
            CashCard(subtitleOf(AssetSource.CASH)) { onEvent(AddAssetEvent.ProviderSelected(AssetSource.CASH, "")) }
            Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Space.Xxl))
        }
    }
    val source = state.source
    if (source != null) when (state.step) {
        AddAssetStep.DETAILS -> AmountKeypadSheet(
            title = state.provider.ifBlank { source.label },
            onClose = { onEvent(AddAssetEvent.CloseSheet) },
            expression = state.balance,
            onKey = { onEvent(AddAssetEvent.KeypadPressed(it)) },
            function = KeypadFunction.Clear,
            primaryLabel = "Simpan aset",
            onPrimary = { onEvent(AddAssetEvent.SaveAssetClicked) },
            primaryEnabled = state.canSaveAsset,
            titleLeading = { Icon(source.icon, null, tint = RupiKuColors.Ink, modifier = Modifier.size(RupiKuTokens.Asset.TitleIcon)) },
            amountCaption = "Saldo saat ini",
            above = {
                Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
                    FieldLabel("Nama aset")
                    RupiKuTextField(state.name, { onEvent(AddAssetEvent.NameChanged(it)) }, trailingIcon = Icons.Rounded.Edit)
                }
            },
        )
        AddAssetStep.POCKETS -> PocketsSheet(state, onEvent)
        AddAssetStep.SOURCE -> Unit
    }
}

@Composable
private fun PocketsSheet(state: AddAssetUiState, onEvent: (AddAssetEvent) -> Unit) {
    StepBottomSheet(title = "Bagi ke kantong", onClose = { onEvent(AddAssetEvent.CloseSheet) }) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
                .background(RupiKuColors.SafeTint)
                .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            Icon(Icons.Rounded.Check, null, tint = RupiKuColors.Safe, modifier = Modifier.size(RupiKuTokens.Asset.StatusIcon))
            Text(
                "Aset ${state.name} tersimpan",
                style = RupiKuText.LabelStrong14, color = RupiKuColors.Safe, modifier = Modifier.weight(1f),
            )
            Text(state.balanceValue.toRupiah(), style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Safe)
        }
        Text(
            "Opsional. Saldo yang tidak masuk kantong berstatus Tak dialokasikan.",
            style = RupiKuText.Caption13, color = RupiKuColors.Secondary,
        )
        PocketAllocationEditor(
            total = state.balanceValue,
            pockets = state.pockets,
            onNameChange = { i, name -> onEvent(AddAssetEvent.PocketNameChanged(i, name)) },
            onAmountChange = { i, amount -> onEvent(AddAssetEvent.PocketAmountChanged(i, amount)) },
            onAdd = { onEvent(AddAssetEvent.AddPocketClicked) },
            onRemove = { onEvent(AddAssetEvent.RemovePocket(it)) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md)) {
            OutlineButton("Lewati", { onEvent(AddAssetEvent.SkipPocketsClicked) }, Modifier.weight(1f))
            PrimaryButton(
                "Simpan kantong", { onEvent(AddAssetEvent.SavePocketsClicked) },
                Modifier.weight(2f), enabled = state.canSavePockets,
            )
        }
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
        contentColor = if (source == AssetSource.CASH) RupiKuColors.Ink else RupiKuColors.White,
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
private fun ProviderCard(source: AssetSource, subtitle: String, selected: String?, onEvent: (AddAssetEvent) -> Unit) {
    Column(
        Modifier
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
    Box(
        modifier
            .height(RupiKuTokens.Size.Control)
            .clip(shape)
            .background(if (selected) RupiKuColors.Ink else RupiKuColors.White)
            .border(1.5.dp, if (selected) RupiKuColors.Ink else RupiKuColors.TileBorder, shape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = RupiKuText.LabelStrong14, color = if (selected) RupiKuColors.White else RupiKuColors.Ink)
    }
}

@Composable
private fun CashCard(subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .border(1.dp, RupiKuColors.Line, cardShape)
            .clickable(role = Role.Button, onClick = onClick)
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
