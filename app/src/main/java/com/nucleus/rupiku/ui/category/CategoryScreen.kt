package com.nucleus.rupiku.ui.category

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.moved
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryTile
import com.nucleus.rupiku.ui.components.DataLoadContainer
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.MessageSnackbar
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private const val COLUMNS = 4
private const val HEADER_ITEMS = 1 // item petunjuk di atas grid
private const val DRAG_SCALE = 1.08f
private const val DRAG_TILT = -2f
private const val TILE_ASPECT = 0.78f // sedikit lebih tinggi agar muat nominal bulan ini
private val TileGap = 10.dp

/**
 * Halaman Kategori (Lainnya › Kategori): grid gabungan pengeluaran dan pemasukan. Tahan lalu geser kartu untuk
 * mengatur urutan yang dipakai di Pilih kategori (DECISIONS §8). Lainnya dan Pemasukan Lainnya terkunci di akhir.
 */
@Composable
fun CategoryScreen(
    state: CategoryUiState,
    onEvent: (CategoryEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HeaderSheetLayout(
        modifier = modifier,
        header = { TopBar("Kategori", onBack = onBack) },
    ) {
        DataLoadContainer(state.loadStatus, onRetry = { onEvent(CategoryEvent.RetryClicked) }) {
            ReorderableCategoryGrid(state, onEvent)
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        MessageSnackbar(state.message, { onEvent(CategoryEvent.MessageShown) })
    }
}

@Composable
private fun ReorderableCategoryGrid(state: CategoryUiState, onEvent: (CategoryEvent) -> Unit) {
    val gridState = rememberLazyGridState()
    val haptics = LocalHapticFeedback.current
    val items by rememberUpdatedState(state.items)
    val emit by rememberUpdatedState(onEvent)
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    fun endDrag() {
        draggingKey = null
        dragOffset = Offset.Zero
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(COLUMNS),
        state = gridState,
        horizontalArrangement = Arrangement.spacedBy(TileGap),
        verticalArrangement = Arrangement.spacedBy(TileGap),
        modifier = Modifier
            .fillMaxSize()
            // Padding di luar pointerInput agar posisi sentuh sama dengan koordinat item grid.
            .padding(horizontal = RupiKuTokens.Space.Screen)
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { position ->
                        val hit = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.contains(position) }
                        val category = items.firstOrNull { it.key == hit?.key }
                        if (category != null && category !in Category.lockedLast) {
                            draggingKey = category.key
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDrag = { change, amount ->
                        val key = draggingKey ?: return@detectDragGesturesAfterLongPress
                        change.consume()
                        dragOffset += amount
                        val visible = gridState.layoutInfo.visibleItemsInfo
                        val current = visible.firstOrNull { it.key == key } ?: return@detectDragGesturesAfterLongPress
                        val from = items.indexOfFirst { it.key == key }
                        // Tunggu tata letak menyusul perpindahan sebelumnya agar tidak memindah dua kali.
                        if (current.index - HEADER_ITEMS != from) return@detectDragGesturesAfterLongPress
                        val center = current.offset.toOffset() + dragOffset +
                            Offset(current.size.width / 2f, current.size.height / 2f)
                        val target = visible.firstOrNull { it.key != key && it.contains(center) }
                            ?: return@detectDragGesturesAfterLongPress
                        val to = items.indexOfFirst { it.key == target.key }
                        if (to >= 0 && items.moved(from, to) !== items) {
                            dragOffset += (current.offset - target.offset).toOffset()
                            emit(CategoryEvent.Moved(from, to))
                        }
                    },
                    onDragEnd = ::endDrag,
                    onDragCancel = ::endDrag,
                )
            },
    ) {
        item(key = "hint", span = { GridItemSpan(maxLineSpan) }) { ReorderHint() }
        itemsIndexed(state.items, key = { _, it -> it.key }) { index, category ->
            val dragging = category.key == draggingKey
            val locked = state.isLocked(category)
            CategoryTile(
                category = category,
                subtitle = state.amountOf(category).takeIf { it > 0 }?.toRupiah() ?: "Belum dipakai",
                aspectRatio = TILE_ASPECT,
                badge = { TileBadge(locked) },
                modifier = Modifier
                    .then(
                        if (dragging) {
                            Modifier.zIndex(1f).graphicsLayer {
                                translationX = dragOffset.x
                                translationY = dragOffset.y
                                scaleX = DRAG_SCALE
                                scaleY = DRAG_SCALE
                                rotationZ = DRAG_TILT
                                shadowElevation = 12.dp.toPx()
                                shape = RoundedCornerShape(RupiKuTokens.Radius.Md)
                            }
                        } else {
                            Modifier.animateItem()
                        },
                    )
                    .semantics { if (!locked) customActions = moveActions(index, state, emit) },
            )
        }
        item(key = "reset", span = { GridItemSpan(maxLineSpan) }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TextButton(onClick = { onEvent(CategoryEvent.Reset) }) {
                    Text(
                        "Kembalikan urutan awal",
                        style = RupiKuText.LabelStrong14.copy(textDecoration = TextDecoration.Underline),
                        color = RupiKuColors.Ink,
                    )
                }
                Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Space.Xxl))
            }
        }
    }
}

@Composable
private fun ReorderHint() {
    Row(
        Modifier
            .padding(top = RupiKuTokens.Space.Xxl, bottom = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .background(RupiKuColors.Note)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Rounded.DragIndicator, contentDescription = null, tint = RupiKuColors.Ink, modifier = Modifier.size(20.dp))
        Text(
            "Tahan lalu geser kartu untuk mengatur urutan Pilih kategori saat mencatat transaksi.",
            style = RupiKuText.Small12.copy(fontWeight = FontWeight.Medium),
            color = RupiKuColors.Secondary,
        )
    }
}

@Composable
private fun BoxScope.TileBadge(locked: Boolean) {
    Icon(
        if (locked) Icons.Rounded.Lock else Icons.Rounded.DragIndicator,
        contentDescription = null,
        tint = RupiKuColors.Placeholder,
        modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).size(12.dp),
    )
}

/** Alternatif geser untuk pembaca layar: pindah satu posisi ke kiri atau kanan. */
private fun moveActions(index: Int, state: CategoryUiState, emit: (CategoryEvent) -> Unit): List<CustomAccessibilityAction> =
    listOfNotNull(
        CustomAccessibilityAction("Pindah ke kiri") { emit(CategoryEvent.Moved(index, index - 1)); true }
            .takeIf { index > 0 },
        CustomAccessibilityAction("Pindah ke kanan") { emit(CategoryEvent.Moved(index, index + 1)); true }
            .takeIf { index + 1 < state.items.size && !state.isLocked(state.items[index + 1]) },
    )

private fun LazyGridItemInfo.contains(point: Offset): Boolean =
    point.x >= offset.x && point.x <= offset.x + size.width &&
        point.y >= offset.y && point.y <= offset.y + size.height

private fun IntOffset.toOffset(): Offset = Offset(x.toFloat(), y.toFloat())

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun CategoryScreenPreview() = RupiKuTheme {
    CategoryScreen(
        CategoryUiState(Category.orderable(emptyList()), SampleData.categoryUsage.associate { it.category.key to it.amount }),
        onEvent = {},
        onBack = {},
    )
}
