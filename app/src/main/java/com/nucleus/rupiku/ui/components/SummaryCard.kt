package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Kartu ringkasan abu-abu di lembar sumber dana: ikon, "kategori · tanggal", dan nominal. */
@Composable
fun SummaryCard(icon: @Composable () -> Unit, title: String, amount: Long, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .background(RupiKuColors.Note)
            .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        icon()
        Text(
            title,
            style = RupiKuText.Body15.copy(fontWeight = FontWeight.Medium),
            color = RupiKuColors.Ink,
            modifier = Modifier.weight(1f),
        )
        Text(amount.toRupiah(), style = RupiKuText.Title16, color = RupiKuColors.Ink)
    }
}
