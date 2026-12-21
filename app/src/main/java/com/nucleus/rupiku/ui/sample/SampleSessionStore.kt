package com.nucleus.rupiku.ui.sample

import android.content.Context

/** Status sesi login lokal sementara untuk Fase 1 (akan diganti FirebaseAuth di Fase 3). */
object SampleSessionStore {
    private const val PREFS_NAME = "rupiku_phase1_session"
    private const val KEY_LOGGED_IN = "logged_in"

    fun isLoggedIn(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_LOGGED_IN, false)

    fun setLoggedIn(context: Context, loggedIn: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LOGGED_IN, loggedIn)
            .apply()
    }
}
