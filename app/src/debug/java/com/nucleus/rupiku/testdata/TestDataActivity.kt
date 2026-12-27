package com.nucleus.rupiku.testdata

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.nucleus.rupiku.RupiKuApplication
import com.nucleus.rupiku.ui.common.logFailure
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Mengisi data uji tanpa kabel; tidak ikut build release. */
class TestDataActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = (application as RupiKuApplication).container.database
        setContent {
            RupiKuTheme {
                var busy by rememberSaveable { mutableStateOf(false) }
                var message by rememberSaveable {
                    mutableStateOf("Menambahkan aset, transaksi setahun, bajet, dan tagihan contoh. Data yang sudah ada tidak dihapus.")
                }
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(RupiKuColors.White)
                        .safeDrawingPadding()
                        .padding(RupiKuTokens.Space.Screen),
                    verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
                ) {
                    Text("Data uji RupiKu", style = RupiKuText.Title18, color = RupiKuColors.Ink)
                    Text(message, style = RupiKuText.Body15, color = RupiKuColors.Secondary)
                    PrimaryButton(
                        text = if (busy) "Mengisi…" else "Isi data uji",
                        enabled = !busy,
                        onClick = {
                            busy = true
                            lifecycleScope.launch {
                                message = try {
                                    "Selesai: ${TestDataSeeder(database).seed(LocalDate.now())} transaksi ditambahkan. Buka RupiKu untuk melihatnya."
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    logFailure(e)
                                    "Tidak ada yang ditambahkan. ${e.message}"
                                }
                                busy = false
                            }
                        },
                    )
                }
            }
        }
    }
}
