package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.border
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
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.FundSource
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
    noteFor: (FundSource) -> String? = { null },
    noneLabel: String? = null,
    onSelectNone: () -> Unit = {},
) {
    Column(modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md)) {
        if (noneLabel != null) {
            OptionRow(noneLabel, note = null, balance = null, selected = selected == null, enabled = true, onClick = onSelectNone)
        }
        assets.forEach { asset ->
            ListRow(
                title = asset.name,
                subtitle = "${asset.pockets.size} kantong · ${asset.balance.toRupiah()}",
                leading = { IconCircle(asset.source.icon) },
            )
            asset.fundSourceOptions().forEach { option ->
                OptionRow(
                    name = option.name,
                    note = noteFor(option.source),
                    balance = option.balance,
                    selected = option.source == selected,
                    enabled = option.balance >= minAmount,
                    onClick = { onSelect(option.source) },
                )
            }
        }
    }
}

@Composable
private fun OptionRow(name: String, note: String?, balance: Long?, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Lg)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = RupiKuTokens.Size.RowSingle)
            .clip(shape)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) RupiKuColors.Ink else RupiKuColors.Line, shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        RupiKuRadio(selected = selected, enabled = enabled)
        Column(Modifier.weight(1f)) {
            Text(name, style = RupiKuText.Body15, color = RupiKuColors.Ink)
            if (note != null) Text(note, style = RupiKuText.Small12, color = RupiKuColors.Secondary)
        }
        if (balance != null) Text(balance.toRupiah(), style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
    }
}
