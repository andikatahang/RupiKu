package com.nucleus.rupiku.ui.assistant

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.IconCircle
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.ToggleRow
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Contoh: "2 dari 5 aset diizinkan". Null berarti pengguna belum pernah memilih. */
internal fun accessLabel(assets: List<AssetUi>, allowed: Set<Long>?): String = when {
    assets.isEmpty() -> "Belum ada aset"
    allowed == null -> "Belum diatur"
    else -> "${assets.count { it.id in allowed }} dari ${assets.size} aset diizinkan"
}

/** Dibuka dari Tanya RupiKu dan Lainnya; aset baru tertutup sampai dipilih di sini. */
@Composable
internal fun AssetAccessSheet(
    assets: List<AssetUi>,
    selected: Set<Long>,
    onChange: (Set<Long>) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Lg)
    val rowPadding = Modifier.padding(horizontal = RupiKuTokens.Space.Lg)
    StepBottomSheet(
        title = "Aset yang boleh dibaca",
        onClose = onClose,
        // Tanpa aset belum ada yang dipilih, jadi pop-up harus tetap muncul nanti.
        primaryLabel = if (assets.isEmpty()) null else "Simpan pilihan",
        onPrimary = onSave,
    ) {
        if (assets.isEmpty()) {
            Text("Belum ada aset.", style = RupiKuText.Body15, color = RupiKuColors.Ink)
        } else {
            val ids = assets.map { it.id }.toSet()
            val shared = assets.filter { it.id in selected }.sumOf { it.balance }
            Column(
                Modifier.fillMaxWidth().clip(shape).background(RupiKuColors.ChatSimBg).padding(RupiKuTokens.Space.Lg),
            ) {
                Text("Dibagikan ke Tanya RupiKu", style = RupiKuText.Label14, color = RupiKuColors.Secondary)
                Text(shared.toRupiah(), style = RupiKuText.Title24, color = RupiKuColors.Ink)
                Text(
                    "${accessLabel(assets, selected)} · total ${assets.sumOf { it.balance }.toRupiah()}",
                    style = RupiKuText.Caption13,
                    color = RupiKuColors.Secondary,
                )
            }
            Column(Modifier.fillMaxWidth().clip(shape).border(1.dp, RupiKuColors.Line, shape)) {
                ToggleRow(
                    title = "Izinkan semua aset",
                    checked = selected.containsAll(ids),
                    onCheckedChange = { onChange(if (it) ids else emptySet()) },
                    modifier = rowPadding,
                )
                assets.forEach { asset ->
                    HorizontalDivider(color = RupiKuColors.Line)
                    val isAllowed = asset.id in selected
                    ToggleRow(
                        title = asset.name,
                        subtitle = "${asset.source.label} · ${if (isAllowed) asset.balance.toRupiah() else "tidak dibaca"}",
                        leading = {
                            IconCircle(
                                asset.source.icon,
                                contentColor = if (isAllowed) RupiKuColors.BlueLight else RupiKuColors.Placeholder,
                            )
                        },
                        checked = isAllowed,
                        onCheckedChange = { onChange(if (it) selected + asset.id else selected - asset.id) },
                        modifier = rowPadding,
                    )
                }
            }
        }
        Text(
            "Angka dari aset ini dikirim ke Gemini. Nama aset, catatan, dan email tidak ikut dikirim.",
            style = RupiKuText.Label14,
            color = RupiKuColors.Secondary,
        )
    }
}
