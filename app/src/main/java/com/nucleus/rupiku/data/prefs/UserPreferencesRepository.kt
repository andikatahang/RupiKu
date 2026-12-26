package com.nucleus.rupiku.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class UserPreferences(
    val chatQuotaDate: LocalDate? = null,
    val chatQuotaCount: Int = 0,
    val smartInputDate: LocalDate? = null,
    val smartInputCount: Int = 0,
    val streakDays: Int = 0,
    val streakLastDate: LocalDate? = null,
    val earnedBadges: Set<Int> = emptySet(),
    val budgetNearAlert: Boolean = true,
    val budgetOverAlert: Boolean = true,
    val dailyReminder: Boolean = true,
    /** Urutan `Category.key` dari halaman Kategori; kosong berarti urutan bawaan. */
    val categoryOrder: List<String> = emptyList(),
    /** Nama `AppThemeMode`; String karena enum itu milik ui/. Null berarti belum dipilih. */
    val themeMode: String? = null,
    /** Aset yang boleh dibaca Tanya RupiKu; null berarti pengguna belum pernah memilih. */
    val chatAssetIds: Set<Long>? = null,
    /** Pesan sebelum waktu ini tidak ikut dikirim, karena bisa memuat angka dari izin yang sudah dicabut. */
    val chatAssetsChangedAt: Long = 0,
    /** Izin notifikasi sudah pernah diminta di Beranda. */
    val notificationAsked: Boolean = false,
    val guestMode: Boolean = false,
)

class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) {
    val preferences: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            chatQuotaDate = prefs[Keys.CHAT_QUOTA_DATE]?.let(::parseDate),
            chatQuotaCount = prefs[Keys.CHAT_QUOTA_COUNT] ?: 0,
            smartInputDate = prefs[Keys.SMART_INPUT_DATE]?.let(::parseDate),
            smartInputCount = prefs[Keys.SMART_INPUT_COUNT] ?: 0,
            streakDays = prefs[Keys.STREAK_DAYS] ?: 0,
            streakLastDate = prefs[Keys.STREAK_LAST_DATE]?.let(::parseDate),
            earnedBadges = prefs[Keys.EARNED_BADGES]
                ?.mapNotNull(String::toIntOrNull)
                ?.toSet()
                ?: emptySet(),
            budgetNearAlert = prefs[Keys.BUDGET_NEAR_ALERT] ?: true,
            budgetOverAlert = prefs[Keys.BUDGET_OVER_ALERT] ?: true,
            dailyReminder = prefs[Keys.DAILY_REMINDER] ?: true,
            categoryOrder = prefs[Keys.CATEGORY_ORDER]?.split(",") ?: emptyList(),
            themeMode = prefs[Keys.THEME_MODE],
            chatAssetIds = prefs[Keys.CHAT_ASSET_IDS]?.mapNotNull(String::toLongOrNull)?.toSet(),
            chatAssetsChangedAt = prefs[Keys.CHAT_ASSETS_CHANGED_AT] ?: 0,
            notificationAsked = prefs[Keys.NOTIFICATION_ASKED] ?: false,
            guestMode = prefs[Keys.GUEST_MODE] ?: false,
        )
    }

    /** Semua kunci tersimpan apa adanya, untuk ekspor. */
    suspend fun snapshot(): Map<String, Any> = dataStore.data.first().asMap().mapKeys { it.key.name }

    suspend fun getChatQuotaCount(today: LocalDate): Int {
        val prefs = preferences.first()
        return if (prefs.chatQuotaDate == today) prefs.chatQuotaCount else 0
    }

    /** Menambah kuota chat hari ini; otomatis reset ke 1 jika tanggal berganti (FR-018). */
    suspend fun incrementChatQuota(today: LocalDate): Int =
        incrementDailyCount(Keys.CHAT_QUOTA_DATE, Keys.CHAT_QUOTA_COUNT, today)

    suspend fun getSmartInputCount(today: LocalDate): Int {
        val prefs = preferences.first()
        return if (prefs.smartInputDate == today) prefs.smartInputCount else 0
    }

    /** Menambah kuota input suara/struk hari ini; otomatis reset ke 1 jika tanggal berganti. */
    suspend fun incrementSmartInput(today: LocalDate): Int =
        incrementDailyCount(Keys.SMART_INPUT_DATE, Keys.SMART_INPUT_COUNT, today)

    /** Daftar kosong mengembalikan urutan bawaan. */
    suspend fun setCategoryOrder(keys: List<String>) {
        dataStore.edit { prefs ->
            if (keys.isEmpty()) {
                prefs.remove(Keys.CATEGORY_ORDER)
            } else {
                prefs[Keys.CATEGORY_ORDER] = keys.joinToString(",")
            }
        }
    }

    suspend fun setNotificationAsked() {
        dataStore.edit { prefs ->
            prefs[Keys.NOTIFICATION_ASKED] = true
        }
    }

    /** Pengguna memilih memakai RupiKu tanpa akun Google. */
    suspend fun setGuestMode(on: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.GUEST_MODE] = on
        }
    }

    suspend fun setThemeMode(name: String) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = name
        }
    }

    suspend fun removeChatAsset(id: Long, changedAt: Long = System.currentTimeMillis()) {
        dataStore.edit { prefs ->
            val ids = prefs[Keys.CHAT_ASSET_IDS] ?: return@edit
            prefs[Keys.CHAT_ASSET_IDS] = ids - id.toString()
            prefs[Keys.CHAT_ASSETS_CHANGED_AT] = changedAt
        }
    }

    suspend fun setChatAssets(ids: Set<Long>, changedAt: Long = System.currentTimeMillis()) {
        dataStore.edit { prefs ->
            prefs[Keys.CHAT_ASSET_IDS] = ids.map(Long::toString).toSet()
            prefs[Keys.CHAT_ASSETS_CHANGED_AT] = changedAt
        }
    }

    suspend fun setStreak(days: Int, lastDate: LocalDate) {
        dataStore.edit { prefs ->
            prefs[Keys.STREAK_DAYS] = days
            prefs[Keys.STREAK_LAST_DATE] = formatDate(lastDate)
        }
    }

    suspend fun addEarnedBadge(milestoneDays: Int) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.EARNED_BADGES] ?: emptySet()
            prefs[Keys.EARNED_BADGES] = current + milestoneDays.toString()
        }
    }

    suspend fun setBudgetNearAlert(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.BUDGET_NEAR_ALERT] = enabled
        }
    }

    suspend fun setBudgetOverAlert(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.BUDGET_OVER_ALERT] = enabled
        }
    }

    suspend fun setDailyReminder(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.DAILY_REMINDER] = enabled
        }
    }

    /** Level peringatan terakhir (0, 80, atau 100) untuk kombinasi `budgetId + startDate` (FR-032). */
    suspend fun getBudgetAlertLevel(budgetId: Long, startDate: LocalDate): Int =
        dataStore.data.first()[budgetAlertKey(budgetId, startDate)] ?: 0

    suspend fun setBudgetAlertLevel(budgetId: Long, startDate: LocalDate, level: Int) {
        dataStore.edit { prefs ->
            prefs[budgetAlertKey(budgetId, startDate)] = level
        }
    }

    suspend fun clearAll() {
        dataStore.edit { prefs -> prefs.clear() }
    }

    private suspend fun incrementDailyCount(
        dateKey: Preferences.Key<String>,
        countKey: Preferences.Key<Int>,
        today: LocalDate,
    ): Int {
        var newCount = 0
        dataStore.edit { prefs ->
            val savedDate = prefs[dateKey]?.let(::parseDate)
            newCount = (if (savedDate == today) prefs[countKey] ?: 0 else 0) + 1
            prefs[dateKey] = formatDate(today)
            prefs[countKey] = newCount
        }
        return newCount
    }

    private fun budgetAlertKey(budgetId: Long, startDate: LocalDate) =
        intPreferencesKey("budget_alert_${budgetId}_${formatDate(startDate)}")

    private fun formatDate(date: LocalDate): String = date.format(DateTimeFormatter.ISO_LOCAL_DATE)

    private fun parseDate(text: String): LocalDate = LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE)

    private object Keys {
        val CHAT_QUOTA_DATE = stringPreferencesKey("chat_quota_date")
        val CHAT_QUOTA_COUNT = intPreferencesKey("chat_quota_count")
        val SMART_INPUT_DATE = stringPreferencesKey("smart_input_date")
        val SMART_INPUT_COUNT = intPreferencesKey("smart_input_count")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val STREAK_LAST_DATE = stringPreferencesKey("streak_last_date")
        val EARNED_BADGES = stringSetPreferencesKey("earned_badges")
        val BUDGET_NEAR_ALERT = booleanPreferencesKey("budget_near_alert")
        val BUDGET_OVER_ALERT = booleanPreferencesKey("budget_over_alert")
        val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
        val CATEGORY_ORDER = stringPreferencesKey("category_order")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CHAT_ASSET_IDS = stringSetPreferencesKey("chat_asset_ids")
        val CHAT_ASSETS_CHANGED_AT = longPreferencesKey("chat_assets_changed_at")
        val NOTIFICATION_ASKED = booleanPreferencesKey("notification_asked")
        val GUEST_MODE = booleanPreferencesKey("guest_mode")
    }
}
