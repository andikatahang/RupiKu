package com.nucleus.rupiku.ui.sample

import android.content.Context
import com.nucleus.rupiku.ui.theme.AppThemeMode

/** Penyimpanan preferensi tema (Sistem / Terang / Gelap) lokal sementara untuk Fase 1. */
object SampleThemeStore {
    private const val PREFS_NAME = "rupiku_phase1_theme"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_DARK_MODE_LEGACY = "dark_mode"

    fun getThemeMode(context: Context): AppThemeMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_THEME_MODE, null)
        if (stored != null) return AppThemeMode.fromKey(stored)
        // Migrasi dari preferensi boolean lama jika pernah diatur; default baru adalah Sistem.
        if (prefs.contains(KEY_DARK_MODE_LEGACY)) {
            return if (prefs.getBoolean(KEY_DARK_MODE_LEGACY, false)) AppThemeMode.DARK else AppThemeMode.LIGHT
        }
        return AppThemeMode.SYSTEM
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.key)
            .apply()
    }
}
