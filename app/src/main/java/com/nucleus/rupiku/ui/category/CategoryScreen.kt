package com.nucleus.rupiku.ui.category

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.ListRow
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val CategoryCardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

/** Layar daftar kategori yang dipakai bulan ini dan yang belum dipakai (papan KategoriF). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryScreen(
    state: CategoryUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HeaderSheetLayout(
        modifier = modifier,
        header = { TopBar("Kategori", onBack = onBack) },
        sheetPadding = PaddingValues(top = RupiKuTokens.Space.Screen),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = RupiKuTokens.Space.Screen,
                    end = RupiKuTokens.Space.Screen,
                    top = RupiKuTokens.Space.Xs,
                ),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
        ) {
            Text(
                "Dipakai bulan ini",
                style = RupiKuText.Title16,
                color = RupiKuColors.Ink,
                modifier = Modifier.semantics { heading() },
            )

            if (state.used.isEmpty()) {
                Text(
                    "Belum ada kategori dipakai bulan ini.",
                    style = RupiKuText.Body15,
                    color = RupiKuColors.Secondary,
                )
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(CategoryCardShape)
                        .border(1.dp, RupiKuColors.Line, CategoryCardShape)
                        .padding(horizontal = RupiKuTokens.Space.Lg),
                ) {
                    state.used.forEachIndexed { index, item ->
                        if (index > 0) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
                        }
                        ListRow(
                            title = item.category.label,
                            subtitle = "${item.count} transaksi",
                            modifier = Modifier.fadeUpReveal(index),
                            leading = { CategoryIcon(item.category) },
                            trailing = {
                                Text(
                                    item.amount.toRupiah(),
                                    style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold),
                                    color = RupiKuColors.Ink,
                                )
                            },
                        )
                    }
                }
            }

            Text(
                "Belum dipakai",
                style = RupiKuText.Title16,
                color = RupiKuColors.Ink,
                modifier = Modifier.semantics { heading() },
            )

            if (state.unused.isEmpty()) {
                Text(
                    "Semua kategori sudah dipakai bulan ini.",
                    style = RupiKuText.Body15,
                    color = RupiKuColors.Secondary,
                )
            } else {
                FlowRow(
                    Modifier.fillMaxWidth().fadeUpReveal(state.used.size),
                    horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
                    verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
                ) {
                    state.unused.forEach { category ->
                        UnusedCategoryChip(category)
                    }
                }
            }

            Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Space.Xxl))
        }
    }
}

@Composable
private fun UnusedCategoryChip(category: Category) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(RupiKuColors.Note)
            .padding(horizontal = RupiKuTokens.Space.Md, vertical = RupiKuTokens.Space.Sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        CategoryIcon(category, size = 20.dp)
        Text(category.label, style = RupiKuText.Label14, color = RupiKuColors.Ink)
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun CategoryScreenPreview() = RupiKuTheme {
    CategoryScreen(CategoryUiState(SampleData.categoryUsage), onBack = {})
}
