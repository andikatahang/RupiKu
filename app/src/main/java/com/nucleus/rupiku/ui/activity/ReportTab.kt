package com.nucleus.rupiku.ui.activity

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.SegmentedControl
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.model.ReportItemUi
import com.nucleus.rupiku.ui.model.ReportUi
import com.nucleus.rupiku.ui.model.StreakUi
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.abs

private val donutColors = listOf(
    RupiKuColors.BlueDark,
    RupiKuColors.BlueLight,
    RupiKuColors.Yellow,
    RupiKuColors.Secondary,
)

/** Isi tab Laporan pada LazyColumn Aktivitas (papan LaporanF). */
fun LazyListScope.reportTabItems(state: ActivityUiState, onEvent: (ActivityEvent) -> Unit) {
    val report = state.report
    item(key = "report_summary") {
        ReportSummaryHeader(report)
    }
    item(key = "report_range") {
        SegmentedControl(
            options = ReportRange.entries.map { it.label },
            selectedIndex = state.reportRange.ordinal,
            onSelect = { onEvent(ActivityEvent.ReportRangeSelected(ReportRange.entries[it])) },
        )
    }
    item(key = "report_donut") {
        ReportDonutChart(report, state.reportRange)
    }
    itemsIndexed(report.items, key = { _, item -> "report_cat_${item.category.key}" }) { index, item ->
        ReportCategoryRow(item, isTop = index == 0, modifier = Modifier.fadeUpReveal(index))
    }
    item(key = "streak_card") {
        StreakCard(state.streak, modifier = Modifier.fadeUpReveal(report.items.size))
    }
}

@Composable
private fun ReportSummaryHeader(report: ReportUi) {
    Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs)) {
        Text("Total pengeluaran ${report.periodLabel}", style = RupiKuText.Label14, color = RupiKuColors.Secondary)
        Text(report.total.toRupiah(), style = RupiKuText.Display28, color = RupiKuColors.Ink)
        report.changePercent?.let { change ->
            val increased = change > 0
            val statusColor = if (increased) RupiKuColors.Error else RupiKuColors.Safe
            val icon = if (increased) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs),
            ) {
                Icon(icon, contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                Text(
                    "${formatPercent(abs(change), 1)} dari ${report.previousLabel} (${report.previousTotal.toRupiah()})",
                    style = RupiKuText.Caption13,
                    color = statusColor,
                )
            }
        }
    }
}

@Composable
private fun ReportDonutChart(report: ReportUi, range: ReportRange) {
    var visible by remember(range) { mutableStateOf(false) }
    LaunchedEffect(range) { visible = true }
    val sweepFactor by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "report_donut_sweep",
    )

    Box(Modifier.fillMaxWidth().padding(vertical = RupiKuTokens.Space.Sm), contentAlignment = Alignment.Center) {
        Box(Modifier.size(160.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(160.dp)) {
                val strokePx = 24.dp.toPx()
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                val topLeft = Offset(strokePx / 2, strokePx / 2)
                val totalAmount = report.items.sumOf { it.amount }
                if (totalAmount <= 0L) {
                    drawArc(
                        color = RupiKuColors.Segment,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(strokePx),
                    )
                } else {
                    var startAngle = -90f
                    report.items.forEachIndexed { index, item ->
                        val sliceSweep = (item.amount.toFloat() / totalAmount) * 360f * sweepFactor
                        drawArc(
                            color = donutColors[index % donutColors.size],
                            startAngle = startAngle,
                            sweepAngle = sliceSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(strokePx),
                        )
                        startAngle += sliceSweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(report.periodLabel, style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
                Text("${report.items.size} kategori", style = RupiKuText.Small12, color = RupiKuColors.Secondary)
            }
        }
    }
}

@Composable
private fun ReportCategoryRow(item: ReportItemUi, isTop: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(vertical = RupiKuTokens.Space.Xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        CategoryIcon(item.category)
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            Text(item.category.label, style = RupiKuText.Body15, color = RupiKuColors.Ink)
            if (isTop) {
                Text(
                    "Terbesar",
                    style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                    color = RupiKuColors.Ink,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(RupiKuColors.Note)
                        .padding(horizontal = RupiKuTokens.Space.Sm, vertical = 2.dp),
                )
            }
        }
        Text("${item.amount.toRupiah()} · ${item.percent}%", style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
    }
}

@Composable
private fun StreakCard(streak: StreakUi, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Xl)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, RupiKuColors.Line, shape)
            .padding(RupiKuTokens.Space.Lg),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            Image(
                painterResource(R.drawable.ic_streak),
                contentDescription = null,
                modifier = Modifier.size(RupiKuTokens.Size.ListIcon),
            )
            Column {
                Text("Streak mencatat", style = RupiKuText.Label14, color = RupiKuColors.Secondary)
                Text("${streak.days} hari", style = RupiKuText.Title18, color = RupiKuColors.Ink)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
            StreakUi.MILESTONES.forEach { milestone ->
                val earned = milestone in streak.earned
                Row(
                    Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (earned) RupiKuColors.SafeTint else RupiKuColors.Note)
                        .padding(vertical = RupiKuTokens.Space.Sm),
                    horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (earned) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = RupiKuColors.Safe,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        "$milestone hari",
                        style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                        color = if (earned) RupiKuColors.Safe else RupiKuColors.Secondary,
                    )
                }
            }
        }
    }
}
