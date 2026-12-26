package com.nucleus.rupiku.nav

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.nucleus.rupiku.domain.TransactionType

/** Kunci `savedStateHandle` untuk isian awal form transaksi. */
const val KEY_INITIAL_TYPE = "initialType"
const val KEY_INITIAL_CATEGORY = "initialCategory"

/** Id aset yang baru dibuat, dikirim kembali ke form transaksi yang memintanya. */
const val KEY_NEW_ASSET = "newAssetId"

/** Tab awal form dikirim di luar route, karena tabel route di lembar kerja tidak memuatnya. */
fun NavController.openTransferForm() {
    navigate(Routes.transactionForm())
    currentBackStackEntry?.savedStateHandle?.set(KEY_INITIAL_TYPE, TransactionType.TRANSFER.name)
}

/** Tombol Kembali dan penutupan otomatis bisa datang hampir bersamaan; hanya layar teratas yang boleh ditutup. */
fun NavController.closeScreen(entry: NavBackStackEntry) {
    if (currentBackStackEntry?.id == entry.id) popBackStack()
}

/** Route persis seperti Tabel Route di lembar kerja PAB. */
object Routes {
    const val NO_ID = -1L

    const val LOGIN = "login"
    const val HOME = "home"
    const val ADD_ASSET = "add_asset"
    const val ASSET = "asset/{assetId}"
    const val TRANSACTION_FORM = "transaction_form?transactionId={transactionId}"
    const val ACTIVITY = "activity?tab={tab}"
    const val BUDGET = "budget"
    const val BUDGET_FORM = "budget_form?budgetId={budgetId}"
    const val BUDGET_DETAIL = "budget/{budgetId}"
    const val SUBSCRIPTION = "subscription"
    const val ASSISTANT = "assistant"
    const val MORE = "more"
    const val STREAK_DETAIL = "streak_detail"
    const val CATEGORY = "category"

    fun asset(id: Long) = "asset/$id"
    fun transactionForm(id: Long? = null) = if (id == null) "transaction_form" else "transaction_form?transactionId=$id"
    fun activity(tab: ActivityTab = ActivityTab.HISTORY) = "activity?tab=${tab.route}"
    fun budgetForm(id: Long? = null) = if (id == null) "budget_form" else "budget_form?budgetId=$id"
    fun budgetDetail(id: Long) = "budget/$id"
}

enum class ActivityTab(val route: String, val label: String) {
    HISTORY("riwayat", "Riwayat"),
    REPORT("laporan", "Laporan");

    companion object {
        fun fromRoute(route: String?): ActivityTab = entries.firstOrNull { it.route == route } ?: HISTORY
    }
}
