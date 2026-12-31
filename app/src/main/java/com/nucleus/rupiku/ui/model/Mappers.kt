package com.nucleus.rupiku.ui.model

import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.data.db.entity.ChatMessageEntity
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.repository.AuthUser
import com.nucleus.rupiku.data.repository.ChatAnswer
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.StreakCalculator
import com.nucleus.rupiku.domain.budget.BudgetCalculator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")
private val DAY_LABELS = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

private fun categoryOf(key: String, custom: List<Category>): Category =
    Category.fromKey(key, custom) ?: Category.LAINNYA

fun AssetWithPockets.toUi(): AssetUi = AssetUi(
    id = asset.id,
    name = asset.name,
    source = AssetSource.valueOf(asset.source),
    balance = asset.balance,
    pockets = pockets.map { PocketUi(it.id, it.name, it.balance) },
    provider = asset.provider,
)

fun TransactionEntity.toUi(custom: List<Category>): TransactionUi = TransactionUi(
    id = id,
    type = type,
    amount = amount,
    date = date,
    category = category?.let { categoryOf(it, custom) },
    note = note,
    source = FundSource(assetId, pocketId),
    target = toAssetId?.let { FundSource(it, toPocketId) },
)

fun BudgetWithUsage.toUi(custom: List<Category>, today: LocalDate): BudgetUi {
    val percent = BudgetCalculator.usedPercent(used, budget.limitAmount)
    val daysLeft = budget.period.toPeriod().remainingDays(today, budget.endDate)
    return BudgetUi(
        id = budget.id,
        name = budget.name,
        category = categoryOf(budget.category, custom),
        used = used,
        limit = budget.limitAmount,
        period = budget.period,
        repeat = budget.repeat,
        start = budget.startDate,
        end = budget.endDate,
        source = budget.sourceAssetId?.let { FundSource(it, budget.sourcePocketId) },
        dailyMode = budget.dailyMode,
        dailyAllowance = BudgetCalculator.dailyAllowance(budget.limitAmount - used, daysLeft),
        daysLeft = daysLeft,
        percent = percent,
        status = BudgetCalculator.status(percent),
        finished = budget.finished,
    )
}

fun SubscriptionEntity.toUi(custom: List<Category>): BillUi = BillUi(
    id = id,
    name = name,
    category = categoryOf(category, custom),
    amount = amount,
    period = period,
    dueDay = dueDay,
    nextDueDate = nextDueDate,
    source = FundSource(assetId, pocketId),
)

fun ChatMessageEntity.toUi(zone: ZoneId): ChatMessageUi {
    val timeLabel = Instant.ofEpochMilli(createdAt).atZone(zone).format(TIME_FORMAT)
    // Hanya pesan asisten yang disimpan sebagai JSON.
    if (role == ChatMessageEntity.ROLE_USER) return ChatMessageUi(id, ChatRole.USER, text, timeLabel = timeLabel)
    val answer = ChatAnswer.fromJson(text)
    return ChatMessageUi(
        id = id,
        role = ChatRole.ASSISTANT,
        text = answer.text,
        simulation = answer.simulation.map { SimulationLine(it.label, it.value) },
        decision = answer.advice?.decision?.label,
        reasons = answer.advice?.reasons?.joinToString(" ")?.ifBlank { null },
        alternatives = answer.advice?.alternatives?.joinToString(" ")?.ifBlank { null },
        timeLabel = timeLabel,
        isOffline = answer.isOffline,
        needsAccess = answer.needsAccess,
    )
}

fun AuthUser?.toUi(): UserUi = if (this == null) UserUi("Tamu", "") else UserUi(name, email)

/** Tujuh kotak: lima hari lalu, hari ini, dan besok. */
fun streakUi(recorded: List<LocalDate>, earned: Set<Int>, today: LocalDate): StreakUi {
    val status = StreakCalculator.calculate(recorded, today)
    val recordedDays = recorded.toSet()
    val recentDays = (-5L..1L).map { offset ->
        val date = today.plusDays(offset)
        val state = when {
            offset > 0 -> StreakDayState.FUTURE
            date in recordedDays -> if (offset == 0L) StreakDayState.TODAY else StreakDayState.LIT
            status.inGraceDay && offset == 0L -> StreakDayState.GRACE_PENDING
            status.inGraceDay && offset == -1L -> StreakDayState.MISSED_GRACE
            else -> StreakDayState.OFF
        }
        StreakDayUi(DAY_LABELS[date.dayOfWeek.value - 1], state)
    }
    return StreakUi(
        days = if (status.inGraceDay) status.recoverableDays else status.activeDays,
        earned = earned + StreakCalculator.MILESTONES.filter { it <= status.bestDays },
        bestDays = status.bestDays,
        inGraceDay = status.inGraceDay,
        recordedToday = today in recordedDays,
        recentDays = recentDays,
    )
}
