package com.nucleus.rupiku.ui.activity

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

/** Data kurva kumulatif bulan berjalan (garis utuh) vs bulan sebelumnya (garis putus-putus). */
internal data class ActivityTrendData(
    val type: TransactionType,
    val currentMonth: YearMonth,
    val previousMonth: YearMonth,
    val viewingCurrent: Boolean,
    val displayTotal: Long,
    val currentSeries: List<Long>,
    val previousSeries: List<Long>,
    val deltaText: String?,
    val deltaPositive: Boolean,
)

/** Menghitung data line chart untuk Pengeluaran (Semua/Keluar) dan Pemasukan (Masuk); null untuk Pindah dana. */
internal fun buildActivityTrend(state: ActivityUiState): ActivityTrendData? {
    if (state.quickType == TransactionType.TRANSFER) return null
    val targetType = if (state.quickType == TransactionType.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
    val currentMonth = YearMonth.from(state.today)
    val previousMonth = currentMonth.minusMonths(1)
    val viewingCurrent = state.selectedPeriod == currentMonth

    val sourceById = state.assets.associate { it.id to it.source }
    val detailFilter = state.filter.copy(types = setOf(targetType))
    val matched = state.transactions.filter { detailFilter.matches(it, sourceById) }

    val currEndDay = state.today.dayOfMonth.coerceAtMost(currentMonth.lengthOfMonth())
    val currDaily = LongArray(currEndDay)
    val prevDays = previousMonth.lengthOfMonth()
    val prevDaily = LongArray(prevDays)

    matched.forEach { tx ->
        val ym = YearMonth.from(tx.date)
        when (ym) {
            currentMonth -> {
                val idx = tx.date.dayOfMonth - 1
                if (idx in currDaily.indices) currDaily[idx] += tx.amount
            }
            previousMonth -> {
                val idx = tx.date.dayOfMonth - 1
                if (idx in prevDaily.indices) prevDaily[idx] += tx.amount
            }
        }
    }

    val currentSeries = buildList(currEndDay) {
        var acc = 0L
        currDaily.forEach { acc += it; add(acc) }
    }
    val previousSeries = buildList(prevDays) {
        var acc = 0L
        prevDaily.forEach { acc += it; add(acc) }
    }

    val currTotal = currentSeries.lastOrNull() ?: 0L
    val prevTotalFull = previousSeries.lastOrNull() ?: 0L
    val prevSameDay = previousSeries.getOrElse((currEndDay - 1).coerceAtMost(prevDays - 1)) { prevTotalFull }
    val prevShort = IndoDate.shortMonth(previousMonth.monthValue)

    val (deltaText, deltaPositive) = if (prevSameDay <= 0L) {
        if (currTotal > 0L) "Belum ada data $prevShort" to true else null to true
    } else {
        val diffPct = (((currTotal - prevSameDay).toDouble() / prevSameDay.toDouble()) * 100.0).roundToInt()
        when {
            diffPct == 0 -> "Sama seperti $prevShort" to true
            targetType == TransactionType.EXPENSE && diffPct < 0 -> "${abs(diffPct)}% lebih hemat vs $prevShort" to true
            targetType == TransactionType.EXPENSE -> "+$diffPct% lebih tinggi vs $prevShort" to false
            diffPct > 0 -> "+$diffPct% lebih tinggi vs $prevShort" to true
            else -> "${abs(diffPct)}% lebih rendah vs $prevShort" to false
        }
    }

    return ActivityTrendData(
        type = targetType,
        currentMonth = currentMonth,
        previousMonth = previousMonth,
        viewingCurrent = viewingCurrent,
        displayTotal = if (viewingCurrent) currTotal else prevTotalFull,
        currentSeries = currentSeries,
        previousSeries = previousSeries,
        deltaText = deltaText,
        deltaPositive = deltaPositive,
    )
}

@Composable
internal fun ActivityTrendCard(
    data: ActivityTrendData,
    modifier: Modifier = Modifier,
) {
    val isIncome = data.type == TransactionType.INCOME
    val lineColor = if (isIncome) RupiKuColors.Safe else RupiKuColors.BlueLight
    val currLabel = IndoDate.shortMonth(data.currentMonth.monthValue)
    val prevLabel = IndoDate.shortMonth(data.previousMonth.monthValue)
    val activeMonthLabel = if (data.viewingCurrent) currLabel else prevLabel
    val title = if (isIncome) "Tren pemasukan · $activeMonthLabel" else "Tren pengeluaran · $activeMonthLabel"

    val deltaBg = if (data.deltaPositive) RupiKuColors.SafeTint else RupiKuColors.ErrorTint
    val deltaColor = if (data.deltaPositive) RupiKuColors.Safe else RupiKuColors.Error

    val dividerColor = RupiKuColors.RowDivider
    val secondaryColor = RupiKuColors.Secondary
    val sheetBg = RupiKuColors.White

    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(RupiKuColors.Note)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Secondary)
                Text(data.displayTotal.toRupiah(), style = RupiKuText.Title20, color = RupiKuColors.Ink)
                data.deltaText?.let { delta ->
                    Box(
                        Modifier
                            .padding(top = 4.dp)
                            .clip(CircleShape)
                            .background(deltaBg)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(delta, style = RupiKuText.Micro11.copy(fontWeight = FontWeight.Bold), color = deltaColor)
                    }
                }
            }
            Row(
                Modifier.padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.width(12.dp).height(2.5.dp).clip(CircleShape).background(lineColor))
                    Text(currLabel, style = RupiKuText.Micro11.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Canvas(Modifier.width(12.dp).height(2.dp)) {
                        drawLine(
                            color = secondaryColor,
                            start = Offset(0f, size.height / 2),
                            end = Offset(size.width, size.height / 2),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f)),
                        )
                    }
                    Text(prevLabel, style = RupiKuText.Micro11.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Secondary)
                }
            }
        }

        // Kurva kumulatif: bulan lalu (dashed) + bulan ini (solid + area lembut + titik ujung)
        Canvas(Modifier.fillMaxWidth().height(100.dp)) {
            val padX = 6.dp.toPx()
            val padTop = 8.dp.toPx()
            val padBottom = 6.dp.toPx()
            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
            val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)
            val baseY = padTop + usableH

            // 3 garis bantu horizontal halus
            listOf(0.15f, 0.57f, 1f).forEach { frac ->
                val y = padTop + usableH * frac
                drawLine(dividerColor, Offset(padX, y), Offset(size.width - padX, y), strokeWidth = 1.dp.toPx())
            }

            val maxVal = maxOf(
                data.currentSeries.maxOrNull() ?: 0L,
                data.previousSeries.maxOrNull() ?: 0L,
                1L,
            ).toFloat()
            val maxDays = maxOf(data.currentMonth.lengthOfMonth(), data.previousMonth.lengthOfMonth(), 2).toFloat()

            fun seriesOffsets(series: List<Long>): List<Offset> = series.mapIndexed { i, value ->
                val x = padX + (i.toFloat() / (maxDays - 1f)) * usableW
                val y = baseY - (value.toFloat() / (maxVal * 1.06f)) * usableH
                Offset(x, y)
            }

            fun smoothPath(pts: List<Offset>): Path = Path().apply {
                if (pts.isEmpty()) return@apply
                moveTo(pts.first().x, pts.first().y)
                for (i in 0 until pts.lastIndex) {
                    val p0 = pts[i]
                    val p1 = pts[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
            }

            val prevPts = seriesOffsets(data.previousSeries)
            if (prevPts.size >= 2) {
                drawPath(
                    path = smoothPath(prevPts),
                    color = secondaryColor.copy(alpha = if (data.viewingCurrent) 0.65f else 0.95f),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                    ),
                )
            }

            val currPts = seriesOffsets(data.currentSeries)
            if (currPts.size >= 2) {
                val currPath = smoothPath(currPts)
                val areaPath = Path().apply {
                    addPath(currPath)
                    lineTo(currPts.last().x, baseY)
                    lineTo(currPts.first().x, baseY)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = if (data.viewingCurrent) 0.18f else 0.08f),
                            Color.Transparent,
                        ),
                        startY = padTop,
                        endY = baseY,
                    ),
                )
                drawPath(
                    path = currPath,
                    color = lineColor.copy(alpha = if (data.viewingCurrent) 1f else 0.55f),
                    style = Stroke(
                        width = (if (data.viewingCurrent) 2.8f else 2f).dp.toPx(),
                        cap = StrokeCap.Round,
                    ),
                )
            }

            currPts.lastOrNull()?.let { end ->
                drawCircle(color = lineColor.copy(alpha = 0.22f), radius = 6.dp.toPx(), center = end)
                drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = end)
                drawCircle(color = sheetBg, radius = 3.5.dp.toPx(), center = end, style = Stroke(width = 1.4.dp.toPx()))
            }
        }

        // Sumbu tanggal tersebar merata selebar chart
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val endDay = maxOf(data.currentMonth.lengthOfMonth(), data.previousMonth.lengthOfMonth())
            listOf("1", "10", "20", endDay.toString()).forEach { dayLabel ->
                Text(dayLabel, style = RupiKuText.Micro11, color = RupiKuColors.Secondary)
            }
        }
    }
}
