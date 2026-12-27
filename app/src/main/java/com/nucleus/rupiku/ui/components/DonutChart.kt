package com.nucleus.rupiku.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.theme.RupiKuColors

/** Ikon di badge irisan. */
sealed interface DonutIcon {
    data class OfCategory(val category: Category) : DonutIcon
    data class OfAsset(val source: AssetSource) : DonutIcon
    data class Arrow(val icon: ImageVector) : DonutIcon
}

/** Irisan [InteractiveDonut]; setiap layar boleh menambahkan datanya sendiri. */
interface DonutSlice {
    val key: String
    val label: String
    val amount: Long
    val percent: Int
    val color: Color
    val icon: DonutIcon
}

/** Palet diagram; warna irisan gabungan "Lainnya" tidak pernah dipakai irisan yang tampil sendiri. */
class DonutPalette private constructor(private val colors: List<Color>) {
    val others: Color get() = colors[MAX_INDIVIDUAL_SLICES]

    fun colorAt(index: Int): Color = colors[index % colors.size]

    companion object {
        val Expense = DonutPalette(
            listOf(
                RupiKuColors.BlueLight, RupiKuColors.Yellow, RupiKuColors.ChartSky,
                RupiKuColors.ChartGreen, RupiKuColors.ChartCoral, RupiKuColors.ChartAmber,
            ),
        )
        val Income = DonutPalette(
            listOf(
                RupiKuColors.BlueLight, RupiKuColors.ChartSky, RupiKuColors.Yellow,
                RupiKuColors.ChartGreen, RupiKuColors.ChartCoral,
            ),
        )
    }
}

private const val MAX_INDIVIDUAL_SLICES = 4
private const val SMALL_SLICE_PERCENT = 8

/**
 * Menjaga donut maksimal 5 irisan supaya badge ikonnya tidak bertumpuk: irisan terbesar tampil sendiri dan sisanya
 * digabung lewat [merge], yang menerima irisan sisa beserta total nominal dan persentasenya.
 */
fun <T : DonutSlice> List<T>.groupSmallSlices(merge: (rest: List<T>, amount: Long, percent: Int) -> T): List<T> {
    if (size <= 3) return this
    val needsGrouping = size > MAX_INDIVIDUAL_SLICES + 1 || count { it.percent < SMALL_SLICE_PERCENT } >= 2
    if (!needsGrouping) return this

    val keptCount = take(MAX_INDIVIDUAL_SLICES).count { it.percent >= SMALL_SLICE_PERCENT }
        .coerceIn(2, (size - 2).coerceAtMost(MAX_INDIVIDUAL_SLICES))
    val kept = take(keptCount)
    val rest = drop(keptCount)
    return kept + merge(rest, rest.sumOf { it.amount }, (100 - kept.sumOf { it.percent }).coerceAtLeast(1))
}

/** Sudut dalam derajat, mulai dari arah jam 12 (-90) searah jarum jam. */
data class DonutArc<T : DonutSlice>(val slice: T, val start: Float, val sweep: Float, val middle: Float)

/** Menghitung sudut setiap irisan satu kali supaya gambar, badge, dan ketukan selalu cocok. */
class DonutGeometry<T : DonutSlice>(slices: List<T>) {
    private val gap = if (slices.size > 1) GAP_DEGREES else 0f

    val arcs: List<DonutArc<T>> = buildList {
        val total = slices.sumOf { it.amount }
        if (total <= 0L) return@buildList
        var cursor = START_DEGREES
        slices.forEach { slice ->
            val full = slice.amount.toFloat() / total * 360f
            add(DonutArc(slice, cursor + gap / 2f, (full - gap).coerceAtLeast(MIN_SWEEP_DEGREES), cursor + full / 2f))
            cursor += full
        }
    }

    /** [angle] dari `atan2`, -180..180. */
    fun sliceAt(angle: Float): T? {
        val normalized = if (angle < START_DEGREES) angle + 360f else angle
        return arcs.firstOrNull { normalized in it.start - gap..it.start + it.sweep + gap }?.slice
    }

    private companion object {
        const val START_DEGREES = -90f
        const val GAP_DEGREES = 4f
        const val MIN_SWEEP_DEGREES = 3f
    }
}
