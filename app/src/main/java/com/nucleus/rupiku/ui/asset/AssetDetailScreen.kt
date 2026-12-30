package com.nucleus.rupiku.ui.asset

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.data.repository.AssetUsage
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.DangerButton
import com.nucleus.rupiku.ui.components.DataLoadContainer
import com.nucleus.rupiku.ui.components.HeaderIconButton
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.LocalSheetDismiss
import com.nucleus.rupiku.ui.components.MessageSnackbar
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.PillButton
import com.nucleus.rupiku.ui.components.PillStyle
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.components.TransactionRow
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.squishyPress
import com.nucleus.rupiku.ui.home.dashedBorder
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.PocketUi
import com.nucleus.rupiku.ui.model.UNALLOCATED
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val cardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

/** Papan DetailAsetF; lembar Atur kantong dari AturKantongF. */
@Composable
fun AssetDetailScreen(state: AssetDetailUiState, onEvent: (AssetDetailEvent) -> Unit, modifier: Modifier = Modifier) {
    val asset = state.asset
    HeaderSheetLayout(
        modifier = modifier,
        header = {
            TopBar(
                asset.name, onBack = { onEvent(AssetDetailEvent.Back) },
                actions = { HeaderIconButton(Icons.Rounded.Edit, "Ubah aset", { onEvent(AssetDetailEvent.EditAssetClicked) }, iconSize = 24.dp) },
            )
            Column(
                Modifier.fillMaxWidth().padding(top = RupiKuTokens.Space.Xxxl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("${asset.source.label} · ${asset.pockets.size} kantong", style = RupiKuText.Label14, color = RupiKuColors.GlassText)
                Text(
                    asset.balance.toRupiah(), style = RupiKuText.Display36, color = RupiKuColors.HeaderText,
                    modifier = Modifier.padding(top = RupiKuTokens.Space.Xs),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = RupiKuTokens.Space.Lg),
                horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md, Alignment.CenterHorizontally),
            ) {
                PillButton(
                    "Pindah dana",
                    { onEvent(AssetDetailEvent.TransferClicked) },
                    icon = Icons.Rounded.SwapHoriz,
                    style = PillStyle.Glass,
                )
                PillButton(
                    if (asset.pockets.isEmpty()) "Tambah kantong" else "Atur kantong",
                    { onEvent(AssetDetailEvent.EditPocketsClicked) },
                    style = PillStyle.Glass,
                )
            }
        },
    ) {
        DataLoadContainer(state.loadStatus, onRetry = { onEvent(AssetDetailEvent.RetryClicked) }) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = RupiKuTokens.Space.Screen, end = RupiKuTokens.Space.Screen, top = RupiKuTokens.Space.Xxl),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
            ) {
                Text("Kantong", style = RupiKuText.Title18, color = RupiKuColors.Ink)
                asset.pockets.forEachIndexed { index, pocket ->
                    PocketCard(pocket, state.pocketNotes[pocket.id], modifier = Modifier.fadeUpReveal(index))
                }
                if (asset.unallocated > 0) UnallocatedCard(asset.unallocated, modifier = Modifier.fadeUpReveal(asset.pockets.size))
                OutlineButton(
                    text = if (asset.pockets.isEmpty()) "Tambah kantong" else "Atur kantong",
                    onClick = { onEvent(AssetDetailEvent.EditPocketsClicked) },
                    leading = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    modifier = Modifier.fadeUpReveal(asset.pockets.size + 1),
                )
                Text("Terakhir di aset ini", style = RupiKuText.Title16, color = RupiKuColors.Ink)
                if (state.recent.isEmpty()) {
                    Text(
                        "Belum ada transaksi di aset ini.",
                        style = RupiKuText.Body15,
                        color = RupiKuColors.Secondary,
                    )
                } else {
                    state.recent.forEachIndexed { index, tx ->
                        TransactionRow(
                            tx,
                            state.allAssets,
                            { onEvent(AssetDetailEvent.TransactionClicked(tx.id)) },
                            modifier = Modifier.fadeUpReveal(asset.pockets.size + 2 + index),
                            showDate = true,
                        )
                    }
                }
                Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Space.Xxl))
            }
        }
    }
    // Selama lembar terbuka pesannya tampil di lembar.
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        MessageSnackbar(state.message.takeIf { !state.hasOpenSheet }, { onEvent(AssetDetailEvent.MessageShown) })
    }
    state.editName?.let { EditAssetSheet(state, it, onEvent) }
    state.deleteUsage?.let { DeleteAssetSheet(asset, it, onEvent) }
    val editor = state.editor
    if (editor != null) {
        StepBottomSheet(
            title = if (asset.pockets.isEmpty()) "Tambah kantong" else "Atur kantong",
            onClose = { onEvent(AssetDetailEvent.CloseEditor) },
            primaryLabel = "Simpan",
            primaryEnabled = state.canSaveEditor,
            primaryMorphOnClick = true,
            primaryMorphStatus = state.saveStatus,
            onPrimaryMorphErrorSettled = { onEvent(AssetDetailEvent.SaveSettled) },
            onPrimaryMorphSuccessSettled = { onEvent(AssetDetailEvent.SaveSettled) },
            message = state.message,
            onPrimary = { onEvent(AssetDetailEvent.SavePocketsClicked) },
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Saldo ${asset.name}", style = RupiKuText.Label14, color = RupiKuColors.Secondary)
                Text(asset.balance.toRupiah(), style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Ink)
            }
            PocketAllocationEditor(
                total = asset.balance,
                pockets = editor,
                onNameChange = { i, name -> onEvent(AssetDetailEvent.PocketNameChanged(i, name)) },
                onAmountChange = { i, amount -> onEvent(AssetDetailEvent.PocketAmountChanged(i, amount)) },
                onAdd = { onEvent(AssetDetailEvent.AddPocketClicked) },
                onRemove = { onEvent(AssetDetailEvent.RemovePocket(it)) },
            )
        }
    }
}

@Composable
private fun EditAssetSheet(state: AssetDetailUiState, name: String, onEvent: (AssetDetailEvent) -> Unit) {
    val asset = state.asset
    val iconRes = if (asset.source == AssetSource.BANK) R.drawable.ic_aset_bank else R.drawable.ic_belum_ada_aset
    val isBusy = state.saveStatus != SaveMorphStatus.IDLE
    StepBottomSheet(
        title = "Ubah aset",
        titleLeading = {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(36.dp),
            )
        },
        onClose = { if (!isBusy) onEvent(AssetDetailEvent.CloseEditAsset) },
        message = state.message,
    ) {
        val dismissSheet = LocalSheetDismiss.current
        // Strip konteks lembut tanpa outline
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(RupiKuColors.Note)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${asset.source.label} · ${asset.pockets.size} kantong", style = RupiKuText.Small12, color = RupiKuColors.Secondary)
                Text(asset.balance.toRupiah(), style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Ink)
            }
            Text(
                "Saldo tetap aman",
                style = RupiKuText.Micro11.copy(fontWeight = FontWeight.SemiBold),
                color = RupiKuColors.Secondary,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(RupiKuColors.White)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }

        // Input nama aset lembut tanpa border tebal
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Nama aset", style = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
                Text("${name.length}/$MAX_ASSET_NAME", style = RupiKuText.Small12, color = RupiKuColors.Secondary)
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(RupiKuColors.Note)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicTextField(
                    value = name,
                    onValueChange = { if (!isBusy) onEvent(AssetDetailEvent.EditAssetNameChanged(it)) },
                    singleLine = true,
                    enabled = !isBusy,
                    textStyle = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold, color = RupiKuColors.Ink),
                    cursorBrush = SolidColor(RupiKuColors.Ink),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (name.isEmpty()) Text("Nama aset", style = RupiKuText.Body15, color = RupiKuColors.Placeholder)
                        inner()
                    },
                )
                Icon(Icons.Rounded.Edit, contentDescription = null, tint = RupiKuColors.Secondary, modifier = Modifier.size(18.dp))
            }
            val helperError = state.editNameError
            Text(
                helperError ?: "Hanya mengubah nama, kantong & riwayat tidak berubah.",
                style = RupiKuText.Small12,
                color = if (helperError != null) RupiKuColors.Error else RupiKuColors.Secondary,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }

        // Baris aksi pil: Batal (lembut) + Simpan nama (morph 1s -> ✓)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SoftPillButton(
                text = "Batal",
                enabled = !isBusy,
                onClick = { dismissSheet { onEvent(AssetDetailEvent.CloseEditAsset) } },
                modifier = Modifier.weight(0.42f),
            )
            PrimaryButton(
                text = "Simpan nama",
                onClick = { onEvent(AssetDetailEvent.SaveAssetNameClicked) },
                enabled = state.canSaveEditName,
                morphOnClick = true,
                morphStatus = state.saveStatus,
                onMorphErrorSettled = { onEvent(AssetDetailEvent.SaveSettled) },
                onMorphSuccessSettled = { onEvent(AssetDetailEvent.SaveSettled) },
                modifier = Modifier.weight(1f),
            )
        }

        // Tombol hapus lembut tanpa border
        SoftPillButton(
            text = "Hapus aset",
            enabled = !isBusy,
            containerColor = RupiKuColors.ErrorTint,
            contentColor = RupiKuColors.Error,
            leadingIcon = Icons.Rounded.Delete,
            onClick = { dismissSheet { onEvent(AssetDetailEvent.DeleteFromEditClicked) } },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DeleteAssetSheet(asset: AssetUi, usage: AssetUsage, onEvent: (AssetDetailEvent) -> Unit) {
    StepBottomSheet(
        title = "Hapus ${asset.name}?",
        titleLeading = {
            Image(
                painter = painterResource(R.drawable.ic_hapus_aset),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(36.dp),
            )
        },
        onClose = { onEvent(AssetDetailEvent.DeleteDismissed) },
    ) {
        val dismissSheet = LocalSheetDismiss.current
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ImpactTile("Saldo aset", asset.balance.toRupiah(), Modifier.weight(1f))
                ImpactTile("Kantong", "${asset.pockets.size} kantong", Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ImpactTile("Transaksi & struk", "${usage.transactions} transaksi", Modifier.weight(1f))
                ImpactTile("Tagihan langganan", "${usage.bills} tagihan", Modifier.weight(1f))
            }
        }
        Text(
            "Semua data di atas akan terhapus permanen dan tidak bisa dibatalkan. Saldo aset lain tetap aman.",
            style = RupiKuText.Caption13,
            color = RupiKuColors.Secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DangerButton("Hapus permanen", { dismissSheet { onEvent(AssetDetailEvent.DeleteConfirmed) } }, filled = true)
            SoftPillButton(
                text = "Batal",
                onClick = { dismissSheet { onEvent(AssetDetailEvent.DeleteDismissed) } },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ImpactTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(RupiKuColors.Note)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = RupiKuText.Small12, color = RupiKuColors.Secondary)
        Text(value, style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Ink)
    }
}

@Composable
private fun SoftPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: androidx.compose.ui.graphics.Color = RupiKuColors.Note,
    contentColor: androidx.compose.ui.graphics.Color = RupiKuColors.Ink,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .height(50.dp)
            .then(if (enabled) Modifier.squishyPress(interaction) else Modifier)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
        }
        Text(
            text,
            style = RupiKuText.LabelStrong14,
            color = if (enabled) contentColor else RupiKuColors.Placeholder,
        )
    }
}

/** Kantong yang menjadi sumber dana bajet ([note] terisi) tampil gelap dengan label kecil. */
@Composable
private fun PocketCard(pocket: PocketUi, note: String?, modifier: Modifier = Modifier) {
    val highlighted = note != null
    val content = if (highlighted) RupiKuColors.WhiteStatic else RupiKuColors.Ink
    Column(
        modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(if (highlighted) RupiKuColors.BlueDark else RupiKuColors.Note)
            .padding(RupiKuTokens.Space.Lg),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(pocket.name, style = RupiKuText.Title16, color = content)
            Text(pocket.balance.toRupiah(), style = RupiKuText.Title16, color = content)
        }
        if (note != null) {
            Text(
                note, style = RupiKuText.Small12, color = content,
                modifier = Modifier
                    .padding(top = RupiKuTokens.Space.Sm)
                    .clip(CircleShape)
                    .background(RupiKuColors.PocketChip)
                    .padding(horizontal = RupiKuTokens.Space.Md, vertical = RupiKuTokens.Space.Xs),
            )
        }
    }
}

@Composable
private fun UnallocatedCard(amount: Long, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .dashedBorder(RupiKuTokens.Radius.Xl, 1.5.dp)
            .padding(RupiKuTokens.Space.Lg),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(UNALLOCATED, style = RupiKuText.Title16, color = RupiKuColors.Ink)
        Text(amount.toRupiah(), style = RupiKuText.Title16, color = RupiKuColors.Ink)
    }
}

private val sampleState = AssetDetailUiState(
    asset = SampleData.assets.first(),
    recent = SampleData.transactions.take(2),
    pocketNotes = mapOf(11L to "Sumber dana bajet Makanan"),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun AssetDetailScreenPreview() = RupiKuTheme { AssetDetailScreen(sampleState, {}) }
