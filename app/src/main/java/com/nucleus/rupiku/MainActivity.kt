package com.nucleus.rupiku

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nucleus.rupiku.nav.RupiKuNavHost
import com.nucleus.rupiku.ui.theme.RupiKuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Bagian atas layar terang (cahaya biru) sehingga ikon status bar gelap; bagian bawah gelap.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val debugRoute = if (BuildConfig.DEBUG) intent?.getStringExtra(EXTRA_ROUTE) else null
        setContent {
            RupiKuTheme { RupiKuNavHost(debugRoute = debugRoute) }
        }
    }

    companion object {
        /** Hanya build debug: membuka route langsung, dipakai scripts/shot.sh. */
        const val EXTRA_ROUTE = "route"
    }
}
