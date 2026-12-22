package com.nucleus.rupiku

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.nucleus.rupiku.nav.RupiKuNavHost
import com.nucleus.rupiku.ui.common.logFailure
import com.nucleus.rupiku.ui.more.themeModeOf
import com.nucleus.rupiku.ui.theme.AppThemeMode
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuThemeState
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val debugRoute = if (BuildConfig.DEBUG) intent?.getStringExtra(EXTRA_ROUTE) else null
        val preferences = (application as RupiKuApplication).container.userPreferences
        lifecycleScope.launch {
            if (BuildConfig.DEBUG && intent?.hasExtra(EXTRA_DARK) == true) {
                val forced = if (intent.getBooleanExtra(EXTRA_DARK, false)) AppThemeMode.DARK else AppThemeMode.LIGHT
                preferences.setThemeMode(forced.name)
            }
            preferences.preferences
                .map { themeModeOf(it.themeMode) }
                .catch { logFailure(it) }
                .collect { RupiKuThemeState.mode = it }
        }
        setContent {
            RupiKuTheme { RupiKuNavHost(debugRoute = debugRoute) }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch { (application as RupiKuApplication).container.onAppResumed() }
    }

    companion object {
        /** Hanya build debug: membuka route langsung, dipakai scripts/shot.sh. */
        const val EXTRA_ROUTE = "route"

        /** Hanya build debug: mengatur mode gelap langsung, dipakai scripts/shot.sh. */
        const val EXTRA_DARK = "dark"
    }
}
