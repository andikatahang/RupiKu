package com.nucleus.rupiku.ui.model

import com.nucleus.rupiku.ai.FinanceAdvice
import com.nucleus.rupiku.ai.PurchaseDecision
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.data.db.entity.ChatMessageEntity
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.repository.AuthUser
import com.nucleus.rupiku.data.repository.ChatAnswer
import com.nucleus.rupiku.data.repository.SimulationRow
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetCalculator
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class MappersTest {
    private val day = LocalDate.of(2026, 12, 14)
    private val custom = Category.custom(1, "Kos", Category.SEWA, TransactionType.EXPENSE)

    private fun transaction(type: TransactionType, category: String?) =
        TransactionEntity(5, type, 10_000, day, 0, "catatan", category, assetId = 1, pocketId = 2)

    private fun budget(used: Long) = BudgetWithUsage(
        BudgetEntity(
            id = 3, name = "Makan", category = "makanan", sourceAssetId = 1, limitType = LimitType.RUPIAH,
            limitValue = BigDecimal(500_000), limitAmount = 500_000, period = BudgetPeriodType.MONTHLY,
            repeat = true, dailyMode = true,
            startDate = LocalDate.of(2026, 12, 1), endDate = LocalDate.of(2026, 12, 31),
        ),
        used,
    )

    @Test
    fun `aset dompet digital beserta kantong terpetakan`() {
        val ui = AssetWithPockets(
            AssetEntity(1, "GoPay", "GoPay", AssetEntity.SOURCE_EWALLET, 100_000),
            listOf(PocketEntity(2, 1, "Jajan", 40_000)),
        ).toUi()
        assertEquals(AssetUi(1, "GoPay", AssetSource.EWALLET, 100_000, listOf(PocketUi(2, "Jajan", 40_000)), provider = "GoPay"), ui)
    }

    @Test
    fun `pindah dana tanpa kategori dan punya tujuan`() {
        val ui = transaction(TransactionType.TRANSFER, null).copy(toAssetId = 3, toPocketId = 4).toUi(emptyList())
        assertNull(ui.category)
        assertEquals(FundSource(1, 2), ui.source)
        assertEquals(FundSource(3, 4), ui.target)
    }

    @Test
    fun `kunci kategori tak dikenal menjadi Lainnya dan kustom dikenali`() {
        val unknown = transaction(TransactionType.EXPENSE, "hilang").toUi(listOf(custom))
        assertEquals(Category.LAINNYA, unknown.category)
        assertNull(unknown.target)
        assertEquals(custom, transaction(TransactionType.EXPENSE, "custom_1").toUi(listOf(custom)).category)
    }

    @Test
    fun `bajet belum terpakai menghitung jatah harian`() {
        val ui = budget(0).toUi(emptyList(), day)
        assertEquals(18, ui.daysLeft)
        assertEquals(27_777L, ui.dailyAllowance)
        assertEquals(BudgetStatus.SAFE, ui.status)
        assertEquals(FundSource(1, null), ui.source)
        assertEquals(Category.MAKANAN, ui.category)
        assertEquals(500_000L, ui.limit)
    }

    @Test
    fun `bajet 80 persen mengikuti status kalkulator`() {
        val ui = budget(400_000).toUi(emptyList(), day)
        assertEquals(80.0, ui.percent, 0.0)
        assertEquals(BudgetCalculator.status(80.0), ui.status)
    }

    @Test
    fun `bajet yang periodenya lewat tidak punya sisa hari`() {
        val ui = budget(0).toUi(emptyList(), LocalDate.of(2027, 1, 2))
        assertEquals(0, ui.daysLeft)
        assertEquals(0L, ui.dailyAllowance)
    }

    @Test
    fun `langganan menjadi tagihan`() {
        val ui = SubscriptionEntity(4, "Spotify", 35_000, BillingPeriod.MONTHLY, 16, day, "hiburan", 1, 2).toUi(emptyList())
        assertEquals(
            BillUi(4, "Spotify", Category.HIBURAN, 35_000, BillingPeriod.MONTHLY, 16, day, FundSource(1, 2)),
            ui,
        )
    }

    private val zone = ZoneId.of("Asia/Jakarta")
    private val millis = LocalDateTime.of(2026, 12, 14, 9, 5).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `pesan asisten memuat saran dan simulasi`() {
        val answer = ChatAnswer(
            simulation = listOf(SimulationRow("BCA", "Rp2 → Rp1")),
            advice = FinanceAdvice(PurchaseDecision.entries.first(), listOf("Satu.", "Dua."), listOf("Tiga.", "Empat.")),
            isOffline = true,
        )
        val ui = ChatMessageEntity(7, ChatMessageEntity.ROLE_ASSISTANT, answer.toJson(), millis).toUi(zone)
        assertEquals(ChatRole.ASSISTANT, ui.role)
        assertEquals(PurchaseDecision.entries.first().label, ui.decision)
        assertEquals("Satu. Dua.", ui.reasons)
        assertEquals("Tiga. Empat.", ui.alternatives)
        assertEquals(listOf(SimulationLine("BCA", "Rp2 → Rp1")), ui.simulation)
        assertTrue(ui.isOffline)
        assertEquals("09:05", ui.timeLabel)
    }

    @Test
    fun `saran tanpa alternatif tidak menampilkan bagian kosong`() {
        val answer = ChatAnswer(advice = FinanceAdvice(PurchaseDecision.entries.first(), listOf("Satu."), emptyList()))
        val ui = ChatMessageEntity(9, ChatMessageEntity.ROLE_ASSISTANT, answer.toJson(), millis).toUi(zone)
        assertEquals("Satu.", ui.reasons)
        assertNull(ui.alternatives)
    }

    @Test
    fun `pesan pengguna tidak diurai sebagai JSON`() {
        val ui = ChatMessageEntity(8, ChatMessageEntity.ROLE_USER, "{beli sepatu", millis).toUi(zone)
        assertEquals(ChatRole.USER, ui.role)
        assertEquals("{beli sepatu", ui.text)
        assertNull(ui.decision)
    }

    @Test
    fun `pengguna kosong jika belum masuk`() {
        assertEquals(UserUi("Tamu", ""), (null as AuthUser?).toUi())
        assertEquals(UserUi("Budi", "b@example.com"), AuthUser("Budi", "b@example.com").toUi())
    }

    // 14 Des 2026 adalah Senin.
    private fun states(streak: StreakUi) = streak.recentDays.map { it.state }

    @Test
    fun `streak menampilkan tujuh hari sampai besok`() {
        val streak = streakUi(listOf(day.minusDays(2), day.minusDays(1), day), setOf(3), day)
        assertEquals(listOf("Rab", "Kam", "Jum", "Sab", "Min", "Sen", "Sel"), streak.recentDays.map { it.label })
        assertEquals(
            listOf(
                StreakDayState.OFF, StreakDayState.OFF, StreakDayState.OFF, StreakDayState.LIT,
                StreakDayState.LIT, StreakDayState.TODAY, StreakDayState.FUTURE,
            ),
            states(streak),
        )
        assertEquals(2, streak.days)
        assertEquals(2, streak.bestDays)
        assertEquals(setOf(3), streak.earned)
        assertTrue(streak.recordedToday)
    }

    @Test
    fun `badge didapat dari rekor dan yang tersimpan tidak hilang`() {
        val day = LocalDate.of(2026, 12, 22)
        val fourDays = (0L..3L).map { day.minusDays(it) } // hari pertama belum menyala, jadi rekornya 3

        assertEquals(setOf(3), streakUi(fourDays, emptySet(), day).earned)
        assertEquals(setOf(7), streakUi(emptyList(), setOf(7), day).earned)
    }

    @Test
    fun `masa toleransi memakai angka yang bisa dipulihkan`() {
        val streak = streakUi(listOf(day.minusDays(3), day.minusDays(2)), emptySet(), day)
        assertTrue(streak.inGraceDay)
        assertEquals(1, streak.days)
        assertEquals(false, streak.recordedToday)
        assertEquals(
            listOf(
                StreakDayState.OFF, StreakDayState.OFF, StreakDayState.LIT, StreakDayState.LIT,
                StreakDayState.MISSED_GRACE, StreakDayState.GRACE_PENDING, StreakDayState.FUTURE,
            ),
            states(streak),
        )
    }

    @Test fun `pesan minta izin aset terbaca dan pesan lama tetap bisa dibuka`() {
        fun map(json: String) = ChatMessageEntity(1, ChatMessageEntity.ROLE_ASSISTANT, json, 0).toUi(zone)

        assertTrue(map(ChatAnswer(text = "Izinkan dulu", needsAccess = true).toJson()).needsAccess)
        assertFalse(map("""{"text":"Halo","simulation":[],"isOffline":false}""").needsAccess)
    }
}
