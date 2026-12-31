package com.nucleus.rupiku.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.model.AssetSource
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
    Column(modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (noneLabel != null) {
            PocketOptionCard(
                name = noneLabel,
                subtitle = null,
                note = null,
                trailing = null,
                selected = selected == null,
                enabled = true,
                unselectedBg = RupiKuColors.Note,
                onClick = onSelectNone,
                modifier = Modifier.fadeUpReveal(0),
            )
        }
        val offset = if (noneLabel != null) 1 else 0
        assets.forEachIndexed { index, asset ->
            val options = asset.fundSourceOptions()
            if (asset.pockets.isEmpty() && options.size == 1) {
                val option = options.single()
                val enabled = option.balance + extraAvailable(option.source) >= minAmount
                SingleAssetOptionCard(
                    asset = asset,
                    note = noteFor(option.source),
                    balanceText = option.balance.toRupiah(),
                    selected = option.source == selected,
                    enabled = enabled,
                    onClick = { onSelect(option.source) },
                    modifier = Modifier.fadeUpReveal(index + offset),
                )
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .fadeUpReveal(index + offset)
                        .clip(GroupCardShape)
                        .background(RupiKuColors.Note)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AssetBrandBadge(asset)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                asset.name,
                                style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold),
                                color = RupiKuColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${asset.pockets.size} kantong · ${asset.balance.toRupiah()}",
                                style = RupiKuText.Small12,
                                color = RupiKuColors.Secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    options.forEach { option ->
                        val enabled = option.balance + extraAvailable(option.source) >= minAmount
                        PocketOptionCard(
                            name = option.name,
                            subtitle = if (!enabled) "Saldo kurang" else null,
                            note = noteFor(option.source),
                            trailing = option.balance.toRupiah(),
                            selected = option.source == selected,
                            enabled = enabled,
                            unselectedBg = RupiKuColors.White,
                            onClick = { onSelect(option.source) },
                        )
                    }
                }
            }
        }
    }
}

private val GroupCardShape = RoundedCornerShape(22.dp)
private val SingleCardShape = RoundedCornerShape(20.dp)
private val PocketPillShape = RoundedCornerShape(15.dp)

@Composable
private fun SingleAssetOptionCard(
    asset: AssetUi,
    note: String?,
    balanceText: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) RupiKuColors.BlueLight.copy(alpha = if (RupiKuColors.isDark) 0.14f else 0.08f) else RupiKuColors.Note,
        animationSpec = tween(160),
        label = "single_asset_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) RupiKuColors.BlueLight else Color.Transparent,
        animationSpec = tween(160),
        label = "single_asset_border",
    )
    Row(
        modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(SingleCardShape)
            .background(bgColor)
            .border(1.5.dp, borderColor, SingleCardShape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AssetBrandBadge(asset)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    asset.name,
                    style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) RupiKuColors.BlueLight else RupiKuColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (note != null) {
                    Text(
                        note,
                        style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                        color = RupiKuColors.Ink,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(RupiKuColors.White)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = if (!enabled) "Saldo kurang · ${asset.source.label}" else asset.source.label,
                style = RupiKuText.Small12.copy(fontWeight = if (!enabled) FontWeight.SemiBold else FontWeight.Normal),
                color = if (!enabled) RupiKuColors.Error else RupiKuColors.Secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            balanceText,
            style = RupiKuText.LabelStrong14,
            color = RupiKuColors.Ink,
        )
        SelectionCheckDot(selected = selected)
    }
}

@Composable
private fun PocketOptionCard(
    name: String,
    subtitle: String?,
    note: String?,
    trailing: String?,
    selected: Boolean,
    enabled: Boolean,
    unselectedBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) RupiKuColors.BlueLight.copy(alpha = if (RupiKuColors.isDark) 0.14f else 0.08f) else unselectedBg,
        animationSpec = tween(160),
        label = "pocket_pill_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) RupiKuColors.BlueLight else Color.Transparent,
        animationSpec = tween(160),
        label = "pocket_pill_border",
    )
    Row(
        modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(PocketPillShape)
            .background(bgColor)
            .border(1.5.dp, borderColor, PocketPillShape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    name,
                    style = RupiKuText.Body15.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold),
                    color = if (selected) RupiKuColors.BlueLight else RupiKuColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (note != null) {
                    Text(
                        note,
                        style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                        color = RupiKuColors.Ink,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(RupiKuColors.Note)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                    color = RupiKuColors.Error,
                    maxLines = 1,
                )
            }
        }
        if (trailing != null) {
            Text(
                trailing,
                style = RupiKuText.LabelStrong14,
                color = RupiKuColors.Ink,
            )
        }
        SelectionCheckDot(selected = selected)
    }
}

@Composable
private fun SelectionCheckDot(selected: Boolean) {
    val bg by animateColorAsState(
        targetValue = if (selected) RupiKuColors.BlueLight else Color.Transparent,
        animationSpec = tween(160),
        label = "check_dot_bg",
    )
    val border by animateColorAsState(
        targetValue = if (selected) RupiKuColors.BlueLight else RupiKuColors.Line,
        animationSpec = tween(160),
        label = "check_dot_border",
    )
    Box(
        Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.8.dp, border, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = RupiKuColors.WhiteStatic,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

/** Menampilkan logo resmi bank/e-wallet (adaptif terang & gelap) atau ikon 3D jenis aset sebagai fallback. */
@Composable
fun AssetBrandBadge(asset: AssetUi, modifier: Modifier = Modifier) {
    val isDark = RupiKuColors.isDark
    val brandLogo = assetBrandLogoRes(asset, isDark)
    val fallback3d = when (asset.source) {
        AssetSource.BANK -> R.drawable.ic_aset_bank
        AssetSource.EWALLET -> R.drawable.ic_aset_ewallet
        AssetSource.CASH -> R.drawable.ic_belum_ada_aset
    }
    Box(
        modifier
            .width(46.dp)
            .height(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(RupiKuColors.White),
        contentAlignment = Alignment.Center,
    ) {
        if (brandLogo != null) {
            Image(
                painter = painterResource(brandLogo),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .padding(horizontal = 5.dp, vertical = 4.dp)
                    .widthIn(max = 36.dp)
                    .heightIn(max = 18.dp),
            )
        } else {
            Image(
                painter = painterResource(fallback3d),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@DrawableRes
internal fun assetBrandLogoRes(asset: AssetUi, isDark: Boolean): Int? {
    val candidates = listOf(asset.provider, asset.name)
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
    for (text in candidates) {
        val matched = when {
            text == "bca" || text.startsWith("bca ") || text.contains("bank bca") ->
                if (isDark) R.drawable.ic_asset_bca_dark else R.drawable.ic_asset_bca
            text == "bri" || text.startsWith("bri ") || text.contains("bank bri") ->
                if (isDark) R.drawable.ic_asset_bri_dark else R.drawable.ic_asset_bri
            text == "mandiri" || text.contains("mandiri") ->
                if (isDark) R.drawable.ic_asset_mandiri_dark else R.drawable.ic_asset_mandiri
            text == "bni" || text.startsWith("bni ") || text.contains("bank bni") ->
                if (isDark) R.drawable.ic_asset_bni_dark else R.drawable.ic_asset_bni
            text == "bsi" || text.startsWith("bsi ") || text.contains("bank bsi") ->
                if (isDark) R.drawable.ic_asset_bsi_dark else R.drawable.ic_asset_bsi
            text == "gopay" || text.contains("gopay") ->
                if (isDark) R.drawable.ic_asset_gopay_dark else R.drawable.ic_asset_gopay
            text == "shopeepay" || text.contains("shopeepay") ->
                if (isDark) R.drawable.ic_asset_shopeepay_dark else R.drawable.ic_asset_shopeepay
            text == "dana" || text.startsWith("dana ") ->
                if (isDark) R.drawable.ic_asset_dana_dark else R.drawable.ic_asset_dana
            text == "ovo" || text.startsWith("ovo ") ->
                if (isDark) R.drawable.ic_asset_ovo_dark else R.drawable.ic_asset_ovo
            else -> null
        }
        if (matched != null) return matched
    }
    return null
}

@Composable
internal fun OptionRow(name: String, note: String?, trailing: String?, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    PocketOptionCard(
        name = name,
        subtitle = null,
        note = note,
        trailing = trailing,
        selected = selected,
        enabled = enabled,
        unselectedBg = RupiKuColors.White,
        onClick = onClick,
    )
}
