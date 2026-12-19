package com.nucleus.rupiku.ui.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.ui.graphics.vector.ImageVector
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import java.time.LocalDate

enum class AssetSource(val label: String, val icon: ImageVector, val providers: List<String>) {
    BANK("Bank", Icons.Rounded.AccountBalance, listOf("BCA", "BRI", "Mandiri", "BNI", "BSI", "Lainnya")),
    EWALLET("Dompet digital", Icons.Rounded.AccountBalanceWallet, listOf("GoPay", "ShopeePay", "DANA", "OVO", "Lainnya")),
    CASH("Tunai", Icons.Rounded.Payments, emptyList()),
}

data class UserUi(val name: String, val email: String) {
    val initial: String get() = name.firstOrNull()?.uppercase() ?: "?"
}

data class PocketUi(val id: Long, val name: String, val balance: Long)

data class AssetUi(
    val id: Long,
    val name: String,
    val source: AssetSource,
    val balance: Long,
    val pockets: List<PocketUi>,
) {
    /** Saldo yang belum dibagi ke kantong (DECISIONS §4). */
    val unallocated: Long get() = balance - pockets.sumOf { it.balance }
}

/** Sumber dana: [pocketId] null berarti bagian Tak dialokasikan dari aset itu. */
data class FundSource(val assetId: Long, val pocketId: Long?)

/** Baris isian kantong di Tambah aset langkah 3 dan Atur kantong. [id] null untuk kantong baru. */
data class PocketDraft(val id: Long? = null, val name: String = "", val amount: Long = 0)

data class TransactionUi(
    val id: Long,
    val type: TransactionType,
    val amount: Long,
    val date: LocalDate,
    val category: Category?,
    val note: String,
    val source: FundSource,
    val target: FundSource? = null,
)

data class BudgetUi(
    val id: Long,
    val name: String,
    val category: Category,
    val used: Long,
    val limit: Long,
    val period: BudgetPeriodType,
    val repeat: Boolean,
    val start: LocalDate,
    val end: LocalDate,
    val source: FundSource?,
    val dailyMode: Boolean,
    val dailyAllowance: Long,
    val daysLeft: Int,
    val percent: Double,
    val status: BudgetStatus,
    val finished: Boolean = false,
) {
    val remaining: Long get() = limit - used
}

data class BillUi(
    val id: Long,
    val name: String,
    val category: Category,
    val amount: Long,
    val period: BillingPeriod,
    val dueDay: Int,
    val nextDueDate: LocalDate,
    val source: FundSource,
) {
    /** Belum dibayar bulan ini: jatuh tempo bulan ini atau sudah lewat (FR-031). */
    fun isUnpaid(today: LocalDate): Boolean = !nextDueDate.isAfter(today.withDayOfMonth(today.lengthOfMonth()))

    /** Muncul di Beranda: jatuh tempo dalam 3 hari atau sudah lewat. */
    fun isDueSoon(today: LocalDate): Boolean = !nextDueDate.isAfter(today.plusDays(3))

    /** Jatuh tempo setelah tagihan ini dibayar; tanggal 29–31 bergeser ke akhir bulan pendek (DECISIONS §5). */
    fun followingDueDate(): LocalDate {
        val next = if (period == BillingPeriod.MONTHLY) nextDueDate.plusMonths(1) else nextDueDate.plusYears(1)
        return next.withDayOfMonth(minOf(dueDay, next.lengthOfMonth()))
    }
}

data class ReportItemUi(val category: Category, val amount: Long, val percent: Int)

data class ReportUi(
    val periodLabel: String,
    val total: Long,
    val previousLabel: String,
    val previousTotal: Long,
    val items: List<ReportItemUi>,
) {
    /** Persen perubahan dibanding periode sebelumnya; null jika sebelumnya Rp0. */
    val changePercent: Double? get() = if (previousTotal == 0L) null else (total - previousTotal) * 100.0 / previousTotal
}

enum class StreakDayState { LIT, TODAY, MISSED_GRACE, GRACE_PENDING, OFF, FUTURE }

data class StreakDayUi(val label: String, val state: StreakDayState)

data class StreakUi(
    /** Angka streak aktif (0 = belum menyala / tersembunyi; mulai dari 1 pada hari ke-2 berturut-turut). */
    val days: Int,
    val earned: Set<Int> = emptySet(),
    val bestDays: Int = days,
    val inGraceDay: Boolean = false,
    val recordedToday: Boolean = days >= 1,
    val recentDays: List<StreakDayUi> = emptyList(),
) {
    /** Streak tampil sebagai apresiasi di Lainnya hanya ketika sudah menyala (hari ke-2 berturut-turut ke atas). */
    val isLit: Boolean get() = days >= 1 || inGraceDay

    companion object {
        val MILESTONES = listOf(3, 7, 30)
    }
}

enum class ChatRole { USER, ASSISTANT }

data class SimulationLine(val label: String, val value: String)

data class ChatMessageUi(
    val id: Long,
    val role: ChatRole,
    val text: String,
    val simulation: List<SimulationLine> = emptyList(),
    val decision: String? = null,
    val reasons: String? = null,
    val alternatives: String? = null,
    val timeLabel: String = "",
)

data class CategoryUsageUi(val category: Category, val count: Int, val amount: Long)
