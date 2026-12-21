package com.nucleus.rupiku.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.ui.sample.SampleCategoryStore
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val TileGap = 10.dp
private const val COLUMNS = 4
private val TileIconSize = 36.dp

/**
 * Grid kategori 4 kolom dengan efek Micro-Tilt & Soft Lift saat ditekan dan dipilih.
 * Tidak bisa di-scroll sendiri dan tingginya dibatasi, jadi aman dipakai di dalam kolom scrollable.
 * Jika [onAddNew] diisi, kartu "+ Baru" tampil paling akhir untuk membuat kategori kustom.
 */
@Composable
fun CategoryTileGrid(
    onSelect: (Category) -> Unit,
    modifier: Modifier = Modifier,
    // shortcut: membaca store sampel Fase 1; ganti dengan data dari ViewModel di Fase 4.
    categories: List<Category> = Category.forType(TransactionType.EXPENSE, SampleCategoryStore.items, SampleCategoryStore.order),
    isSelected: (Category) -> Boolean = { false },
    isMarked: (Category) -> Boolean = { false },
    onAddNew: (() -> Unit)? = null,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(COLUMNS),
        modifier = modifier.heightIn(max = 800.dp),
        userScrollEnabled = false,
        horizontalArrangement = Arrangement.spacedBy(TileGap),
        verticalArrangement = Arrangement.spacedBy(TileGap),
    ) {
        itemsIndexed(categories, key = { _, it -> it.key }) { index, category ->
            val waveIndex = (index / COLUMNS) + (index % COLUMNS)
            CategoryTile(
                category = category,
                selected = isSelected(category),
                marked = isMarked(category),
                modifier = Modifier.fadeUpReveal(waveIndex),
                onClick = { onSelect(category) },
            )
        }
        if (onAddNew != null) {
            item(key = "add_new") {
                val index = categories.size
                AddCategoryTile(onClick = onAddNew, modifier = Modifier.fadeUpReveal((index / COLUMNS) + (index % COLUMNS)))
            }
        }
    }
}

/**
 * Kartu kategori bersama. Tanpa [onClick] kartu tidak bisa dipilih (dipakai grid geser di halaman Kategori);
 * [subtitle] dan [badge] menambah info kecil di bawah label dan di pojok kanan atas.
 */
@Composable
internal fun CategoryTile(
    category: Category,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    marked: Boolean = false,
    subtitle: String? = null,
    aspectRatio: Float = 1f,
    badge: (@Composable BoxScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Md)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val fill by animateColorAsState(
        targetValue = when {
            selected -> RupiKuColors.Ink
            marked -> RupiKuColors.Note
            else -> RupiKuColors.White
        },
        animationSpec = tween(160),
        label = "category_tile_fill",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) RupiKuColors.Ink else RupiKuColors.TileBorder,
        animationSpec = tween(160),
        label = "category_tile_border",
    )
    Box(
        modifier
            .aspectRatio(aspectRatio)
            .tiltLiftCard(interactionSource = interactionSource, selected = selected, shape = shape)
            .clip(shape)
            .background(fill)
            .border(1.5.dp, borderColor, shape)
            .then(
                if (onClick == null) {
                    Modifier
                } else {
                    Modifier.selectable(
                        selected = selected,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    )
                },
            )
            .semantics { if (marked) stateDescription = "Sudah ada bajet" },
    ) {
        Column(
            Modifier.align(Alignment.Center).padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CategoryIcon(
                category,
                size = TileIconSize,
                modifier = Modifier.tiltLiftIcon(selected = selected, pressed = pressed),
            )
            Text(
                category.label,
                style = RupiKuText.Small12.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (selected) RupiKuColors.White else RupiKuColors.Ink,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            if (subtitle != null) {
                Text(subtitle, style = RupiKuText.Small12.copy(fontSize = 10.sp), color = RupiKuColors.Secondary, maxLines = 1)
            }
        }
        badge?.invoke(this)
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

@Composable
private fun AddCategoryTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Md)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Box(
        modifier
            .aspectRatio(1f)
            .tiltLiftCard(interactionSource = interactionSource, selected = false, shape = shape)
            .clip(shape)
            .background(RupiKuColors.Note)
            .dashedBorder(RupiKuColors.Secondary, shape)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Column(
            Modifier.align(Alignment.Center).padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = null,
                tint = RupiKuColors.Ink,
                modifier = Modifier
                    .tiltLiftIcon(selected = false, pressed = pressed)
                    .size(TileIconSize),
            )
            Text("Baru", style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
        }
    }
}

private fun Modifier.dashedBorder(color: Color, shape: RoundedCornerShape): Modifier = drawWithContent {
    drawContent()
    val stroke = 1.5.dp.toPx()
    val outline = shape.createOutline(size.copy(size.width - stroke, size.height - stroke), layoutDirection, this)
    translate(stroke / 2, stroke / 2) {
        drawOutline(outline, color, style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
    }
}
