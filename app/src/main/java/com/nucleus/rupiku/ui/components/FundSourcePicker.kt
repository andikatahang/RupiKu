package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.fundSourceOptions
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

@Composable
fun FundSourcePicker(
    assets: List<AssetUi>,
    selected: FundSource?,
    onSelect: (FundSource) -> Unit,
    modifier: Modifier = Modifier,
    minAmount: Long = 0,
    /** Saldo tambahan per kantong sebelum dibandingkan dengan [minAmount] (mis. nilai asli saat ubah transaksi). */
    extraAvailable: (FundSource) -> Long = { 0L },
    noteFor: (FundSource) -> String? = { null },
    noneLabel: String? = null,
    onSelectNone: () -> Unit = {},
) {
    Column(modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md)) {
        if (noneLabel != null) {
            Column(Modifier.fillMaxWidth().fadeUpReveal(0).clip(CardShape).border(1.dp, RupiKuColors.Line, CardShape)) {
                OptionRow(noneLabel, note = null, trailing = null, selected = selected == null, enabled = true, onClick = onSelectNone)
            }
        }
        val offset = if (noneLabel != null) 1 else 0
        assets.forEachIndexed { index, asset ->
            Column(Modifier.fillMaxWidth().fadeUpReveal(index + offset).clip(CardShape).border(1.dp, RupiKuColors.Line, CardShape)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(RupiKuColors.Note)
                        .heightIn(min = RupiKuTokens.Size.RowDouble)
                        .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
                ) {
                    IconCircle(asset.source.icon)
                    Column(Modifier.weight(1f)) {
                        Text(asset.name, style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Ink)
                        Text("${asset.pockets.size} kantong · ${asset.balance.toRupiah()}", style = RupiKuText.Caption13, color = RupiKuColors.Secondary)
                    }
                }
                asset.fundSourceOptions().forEach { option ->
                    OptionRow(
                        name = option.name,
                        note = noteFor(option.source),
                        trailing = option.balance.toRupiah(),
                        selected = option.source == selected,
                        enabled = option.balance + extraAvailable(option.source) >= minAmount,
                        onClick = { onSelect(option.source) },
                    )
                }
            }
        }
    }
}

private val CardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

@Composable
internal fun OptionRow(name: String, note: String?, trailing: String?, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.4f)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = RupiKuTokens.Size.RowSingle)
                .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
                Text(
                    name,
                    style = RupiKuText.Body15.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
                    color = RupiKuColors.Ink,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (note != null) {
                    Text(
                        note,
                        style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                        color = RupiKuColors.Ink,
                        modifier = Modifier.clip(CircleShape).background(RupiKuColors.Note).padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            if (trailing != null) Text(trailing, style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
            RupiKuRadio(selected = selected, enabled = enabled)
        }
    }
}
