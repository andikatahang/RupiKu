package com.nucleus.rupiku.ui.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.DataLoadContainer
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.LocalSheetDismiss
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.SharedTransitionKeys
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.squishyPress
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.abs

/** Layar daftar bajet dengan Segmented Gauge, tombol pipih dashed "+ Buat bajet", dan kartu bajet clean tanpa sumber dana. */
@Composable
fun BudgetScreen(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit, modifier: Modifier = Modifier) {
    HeaderSheetLayout(
        modifier = modifier,
        header = { BudgetHeader(state) },
        sharedSheetKey = SharedTransitionKeys.WHITE_PANEL,
    ) {
        DataLoadContainer(state.loadStatus, onRetry = { onEvent(BudgetEvent.RetryClicked) }) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = RupiKuTokens.Space.Screen,
                    end = RupiKuTokens.Space.Screen,
                    top = RupiKuTokens.Space.Lg,
                ),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
            ) {
                item(key = "add_budget") {
                    AddBudgetDashedButton(onClick = { onEvent(BudgetEvent.AddClicked) })
                }
                if (state.warningCount > 0) {
                    item(key = "warning") {
                        NoticeBox("${state.warningCount} bajet hampir habis")
                    }
                }
                if (state.budgets.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            "Belum ada bajet. Ketuk \"Buat bajet\" di atas untuk mulai mengatur batas pengeluaran.",
                            style = RupiKuText.Body15,
                            color = RupiKuColors.Secondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = RupiKuTokens.Space.Xxl),
                        )
                    }
                } else {
                    itemsIndexed(state.budgets, key = { _, it -> it.id }) { index, budget ->
                        BudgetCard(
                            budget = budget,
                            onClick = { onEvent(BudgetEvent.BudgetClicked(budget.id)) },
                            modifier = Modifier.fadeUpReveal(index),
                        )
                    }
                }
                item(key = "bottom_clearance") {
                    Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Size.BottomBarClearance))
                }
            }
        }
    }

    if (state.categoryPickerOpen) {
        StepBottomSheet(
            title = "Bajet baru",
            onClose = { onEvent(BudgetEvent.CategoryPickerClosed) },
        ) {
            val dismissSheet = LocalSheetDismiss.current
            FieldLabel("Pilih kategori")
            CategoryTileGrid(
                onSelect = { category -> dismissSheet { onEvent(BudgetEvent.CategoryPicked(category)) } },
                categories = state.categoryChoices,
            )
        }
    }
}

@Composable
private fun AddBudgetDashedButton(onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .squishyPress(interaction)
            .clip(shape)
            .dashedOutline(RupiKuColors.DashedBorder, shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, tint = RupiKuColors.Ink, modifier = Modifier.size(18.dp))
        Text("Buat bajet", style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
    }
}

@Composable
private fun BudgetHeader(state: BudgetUiState) {
    val pct = state.usedPercent
    val (gaugeColor, statusLabel) = when {
        pct > 100.0 -> RupiKuColors.Error to "Melebihi batas"
        pct >= 80.0 -> RupiKuColors.Warning to "Hampir habis"
        else -> RupiKuColors.BlueLight to "Masih aman"
    }

    Row(
        Modifier.fillMaxWidth().heightIn(min = RupiKuTokens.Size.IconButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Bajet",
            style = RupiKuText.Title24,
            color = RupiKuColors.HeaderText,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
    }

    Column(
        Modifier.fillMaxWidth().padding(top = RupiKuTokens.Space.Sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HalfRing(
            fraction = (pct / 100.0).toFloat(),
            activeColor = gaugeColor,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(formatPercent(pct, 1), style = RupiKuText.Display28, color = RupiKuColors.HeaderText)
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(RupiKuColors.GlassButton)
                        .border(1.dp, RupiKuColors.GlassButtonBorder, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                ) {
                    Text(statusLabel, style = RupiKuText.Micro11.copy(fontWeight = FontWeight.Bold), color = gaugeColor)
                }
            }
        }

        val remaining = state.totalRemaining
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(RupiKuColors.GlassButton)
                .border(1.dp, RupiKuColors.GlassButtonBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeaderMetric("Terpakai", state.totalUsed.toRupiah(), RupiKuColors.HeaderText, Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(24.dp).background(RupiKuColors.GlassDivider))
            HeaderMetric(
                label = if (remaining >= 0L) "Sisa" else "Lebih",
                value = abs(remaining).toRupiah(),
                valueColor = if (remaining < 0L) RupiKuColors.GlassOver else RupiKuColors.HeaderText,
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.width(1.dp).height(24.dp).background(RupiKuColors.GlassDivider))
            HeaderMetric("Total", state.totalLimit.toRupiah(), RupiKuColors.HeaderText, Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeaderMetric(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = RupiKuText.Micro11, color = RupiKuColors.GlassText)
        Text(value, style = RupiKuText.LabelStrong14, color = valueColor, maxLines = 1)
    }
}

private fun Modifier.dashedOutline(color: Color, shape: RoundedCornerShape): Modifier = drawWithContent {
    drawContent()
    val stroke = 1.5.dp.toPx()
    val outline = shape.createOutline(size.copy(size.width - stroke, size.height - stroke), layoutDirection, this)
    translate(stroke / 2f, stroke / 2f) {
        drawOutline(outline, color, style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))))
    }
}

private val sampleState = BudgetUiState(SampleData.budgets, SampleData.assets)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun BudgetScreenPreview() = RupiKuTheme { BudgetScreen(sampleState, {}) }
