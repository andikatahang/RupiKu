package com.nucleus.rupiku.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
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
    val streakDays: Int = 0,
    val streakLastDate: LocalDate? = null,
    val earnedBadges: Set<Int> = emptySet(),
    val budgetNearAlert: Boolean = true,
    val budgetOverAlert: Boolean = true,
    val dailyReminder: Boolean = true,
)

class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) {
    val preferences: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            chatQuotaDate = prefs[Keys.CHAT_QUOTA_DATE]?.let(::parseDate),
            chatQuotaCount = prefs[Keys.CHAT_QUOTA_COUNT] ?: 0,
            streakDays = prefs[Keys.STREAK_DAYS] ?: 0,
            streakLastDate = prefs[Keys.STREAK_LAST_DATE]?.let(::parseDate),
            earnedBadges = prefs[Keys.EARNED_BADGES]
                ?.mapNotNull(String::toIntOrNull)
                ?.toSet()
                ?: emptySet(),
            budgetNearAlert = prefs[Keys.BUDGET_NEAR_ALERT] ?: true,
            budgetOverAlert = prefs[Keys.BUDGET_OVER_ALERT] ?: true,
            dailyReminder = prefs[Keys.DAILY_REMINDER] ?: true,
        )
    }

    suspend fun getChatQuotaCount(today: LocalDate): Int {
        val prefs = preferences.first()
        return if (prefs.chatQuotaDate == today) prefs.chatQuotaCount else 0
    }

    /** Menambah kuota chat hari ini; otomatis reset ke 1 jika tanggal berganti (FR-018). */
    suspend fun incrementChatQuota(today: LocalDate): Int {
        var newCount = 0
        dataStore.edit { prefs ->
            val savedDate = prefs[Keys.CHAT_QUOTA_DATE]?.let(::parseDate)
            val current = if (savedDate == today) prefs[Keys.CHAT_QUOTA_COUNT] ?: 0 else 0
            newCount = current + 1
            prefs[Keys.CHAT_QUOTA_DATE] = formatDate(today)
            prefs[Keys.CHAT_QUOTA_COUNT] = newCount
        }
        return newCount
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

    private fun budgetAlertKey(budgetId: Long, startDate: LocalDate) =
        intPreferencesKey("budget_alert_${budgetId}_${formatDate(startDate)}")

    private fun formatDate(date: LocalDate): String = date.format(DateTimeFormatter.ISO_LOCAL_DATE)

    private fun parseDate(text: String): LocalDate = LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE)

    private object Keys {
        val CHAT_QUOTA_DATE = stringPreferencesKey("chat_quota_date")
        val CHAT_QUOTA_COUNT = intPreferencesKey("chat_quota_count")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val STREAK_LAST_DATE = stringPreferencesKey("streak_last_date")
        val EARNED_BADGES = stringSetPreferencesKey("earned_badges")
        val BUDGET_NEAR_ALERT = booleanPreferencesKey("budget_near_alert")
        val BUDGET_OVER_ALERT = booleanPreferencesKey("budget_over_alert")
        val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
    }
}
