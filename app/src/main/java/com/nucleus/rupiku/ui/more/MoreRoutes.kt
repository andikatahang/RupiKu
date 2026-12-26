package com.nucleus.rupiku.ui.more

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.notification.notificationsAllowed
import com.nucleus.rupiku.ui.common.appViewModel
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope

/** Dipakai juga oleh route detail streak. */
@Composable
fun moreViewModel(): MoreViewModel = appViewModel {
    MoreViewModel(it.auth, it.userPreferences, it.transactions, it.userData, it.today, it.assets)
}

// Konstanta izinnya di-inline; di bawah Android 13 launcher langsung kembali tanpa dialog.
fun NavGraphBuilder.moreDestination(navController: NavController) {
    composable(Routes.MORE) {
        val viewModel = moreViewModel()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        // Uri null berarti pengguna batal memilih lokasi.
        val exportLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
        ) { uri -> if (uri != null) viewModel.export(uri) }
        val context = LocalContext.current
        // Izin bisa berubah di Pengaturan HP saat aplikasi di latar belakang.
        LifecycleResumeEffect(Unit) {
            viewModel.onEvent(MoreEvent.NotificationsChecked(notificationsAllowed(context)))
            onPauseOrDispose {}
        }
        var pendingToggle by remember { mutableStateOf<MoreEvent?>(null) }
        val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            val allowed = notificationsAllowed(context)
            viewModel.onEvent(MoreEvent.NotificationsChecked(allowed))
            if (allowed) pendingToggle?.let(viewModel::onEvent) else viewModel.onEvent(MoreEvent.NotificationsDenied)
            pendingToggle = null
        }
        ProvideAnimatedVisibilityScope(this) {
            MoreScreen(state, onEvent = { event ->
                when (event) {
                    MoreEvent.StreakClicked -> navController.navigate(Routes.STREAK_DETAIL)
                    MoreEvent.AssistantClicked -> navController.navigate(Routes.ASSISTANT)
                    MoreEvent.SubscriptionClicked -> navController.navigate(Routes.SUBSCRIPTION)
                    MoreEvent.CategoryClicked -> navController.navigate(Routes.CATEGORY)
                    MoreEvent.SignInClicked -> navController.navigate(Routes.LOGIN)
                    MoreEvent.ExportClicked, MoreEvent.ExportFirstClicked -> {
                        viewModel.onEvent(event)
                        exportLauncher.launch(viewModel.exportFileName())
                    }
                    is MoreEvent.BudgetNearToggled, is MoreEvent.BudgetOverToggled, is MoreEvent.ReminderToggled ->
                        if (state.notificationsAllowed) {
                            viewModel.onEvent(event)
                        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            // Di bawah Android 13 tidak ada dialog izin dan launcher tidak pernah menjawab.
                            viewModel.onEvent(MoreEvent.NotificationsDenied)
                        } else {
                            // Toggle tampil mati selama izin ditolak, jadi ketukannya selalu berarti menyalakan.
                            pendingToggle = event
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    else -> viewModel.onEvent(event)
                }
            })
        }
    }
}
