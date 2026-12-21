package com.nucleus.rupiku

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository

private val Context.rupikuDataStore: DataStore<Preferences> by preferencesDataStore(name = "rupiku_prefs")

/**
 * Container DI manual untuk dependensi tingkat aplikasi.
 * Repository Room, BalanceLedger, Auth, dan AI ditambahkan pada Fase 3.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: RupiKuDatabase by lazy {
        RupiKuDatabase.build(appContext)
    }

    val userPreferences: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext.rupikuDataStore)
    }
}
