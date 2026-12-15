package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val TileGap = 10.dp

/**
 * Grid kategori 4 kolom. Tidak bisa di-scroll sendiri dan tingginya dibatasi, jadi aman dipakai
 * di dalam kolom yang sudah bisa di-scroll (lembar atau bottom sheet).
 */
@Composable
fun CategoryTileGrid(
    onSelect: (Category) -> Unit,
    modifier: Modifier = Modifier,
    categories: List<Category> = Category.entries,
    isSelected: (Category) -> Boolean = { false },
    isMarked: (Category) -> Boolean = { false },
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = modifier.heightIn(max = 800.dp),
        userScrollEnabled = false,
        horizontalArrangement = Arrangement.spacedBy(TileGap),
        verticalArrangement = Arrangement.spacedBy(TileGap),
    ) {
        items(categories, key = { it.key }) { category ->
            CategoryTile(category, isSelected(category), isMarked(category)) { onSelect(category) }
        }
    }
}

@Composable
private fun CategoryTile(category: Category, selected: Boolean, marked: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Md)
    val fill = when {
        selected -> RupiKuColors.Ink
        marked -> RupiKuColors.Note
        else -> Color.Transparent
    }
    Box(
        Modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(fill)
            .border(1.5.dp, if (selected) RupiKuColors.Ink else RupiKuColors.TileBorder, shape)
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .semantics { if (marked) stateDescription = "Sudah ada bajet" },
    ) {
        Column(
            Modifier.align(Alignment.Center).padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CategoryIcon(category, size = 28.dp)
            Text(
                category.label,
                style = RupiKuText.Small12.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (selected) RupiKuColors.White else RupiKuColors.Ink,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
        if (marked && !selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = RupiKuColors.Safe,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(16.dp),
            )
        }
    }
}
