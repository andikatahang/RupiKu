package com.nucleus.rupiku.ui.asset

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.data.repository.AssetUsage
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.DangerButton
import com.nucleus.rupiku.ui.components.DataLoadContainer
import com.nucleus.rupiku.ui.components.HeaderIconButton
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.LocalSheetDismiss
import com.nucleus.rupiku.ui.components.MessageSnackbar
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.PillButton
import com.nucleus.rupiku.ui.components.PillStyle
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.components.TransactionRow
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.home.dashedBorder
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
                DangerButton("Hapus aset", { onEvent(AssetDetailEvent.DeleteClicked) }, icon = Icons.Rounded.Delete)
                Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Space.Xxl))
            }
        }
    }
    // Selama lembar terbuka pesannya tampil di lembar.
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        MessageSnackbar(state.message.takeIf { state.editor == null }, { onEvent(AssetDetailEvent.MessageShown) })
    }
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
private fun DeleteAssetSheet(asset: AssetUi, usage: AssetUsage, onEvent: (AssetDetailEvent) -> Unit) {
    StepBottomSheet(
        title = "Hapus ${asset.name}?",
        onClose = { onEvent(AssetDetailEvent.DeleteDismissed) },
        secondary = {
            val dismissSheet = LocalSheetDismiss.current
            DangerButton("Hapus permanen", { dismissSheet { onEvent(AssetDetailEvent.DeleteConfirmed) } }, filled = true)
            OutlineButton("Batal", { dismissSheet { onEvent(AssetDetailEvent.DeleteDismissed) } })
        },
    ) {
        NoticeBox("Tindakan ini tidak bisa dibatalkan.", color = RupiKuColors.Error)
        Text(
            "Yang ikut terhapus: saldo ${asset.balance.toRupiah()}, ${asset.pockets.size} kantong, ${usage.transactions} transaksi " +
                "beserta foto struknya, dan ${usage.bills} tagihan langganan.",
            style = RupiKuText.Body15,
            color = RupiKuColors.Ink,
        )
        Text(
            "Pindah dana dari atau ke aset ini juga hilang dari riwayat, tetapi saldo aset lain tidak berubah. " +
                "Bajet yang memakai aset ini tetap ada tanpa sumber dana.",
            style = RupiKuText.Caption13,
            color = RupiKuColors.Secondary,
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
