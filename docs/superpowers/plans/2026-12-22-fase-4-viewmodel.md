# Fase 4 (ViewModel) RupiKu — Implementation Plan

> **For agentic workers:** Kerjakan per task setelah pemilik proyek menyetujui rencana ini (superpowers:subagent-driven-development atau superpowers:executing-plans). Langkah memakai checkbox (`- [ ]`) untuk pelacakan.

**Goal:** Semua layar memakai data sungguhan: login Google, aset, transaksi, bajet, tagihan, laporan, chat, input suara, scan struk, ekspor, dan hapus data berjalan dari ujung ke ujung. `SampleData` hanya tersisa untuk `@Preview`.

**Architecture:** Setiap layar punya satu ViewModel dengan `private val _uiState: MutableStateFlow` dan `val uiState: StateFlow`. ViewModel mengamati repository, memetakan entity ke model UI, lalu memakai reducer murni yang sudah ada untuk interaksi lokal. Route menangani navigasi, izin, dan launcher Android; Screen tetap stateless.

**Tech Stack:** yang sudah ada, ditambah `lifecycle-viewmodel-compose` dan `lifecycle-runtime-compose` 2.11.1 (versi sama dengan `lifecycleRuntimeKtx`).

**Spec:** [2026-12-15-rupiku-android-design.md](../specs/2026-12-15-rupiku-android-design.md) §3, §7.4, §9–11, [DECISIONS.md](../../DECISIONS.md) §2–5, §8–10, PRD alur 6.1–6.4.

## Global Constraints

- Urutan acuan: `DECISIONS.md` > PRD > lembar kerja > spec. Nama class lembar kerja dipakai persis: `AuthViewModel`, `HomeViewModel`, `TransactionViewModel`, `BudgetViewModel`, `SubscriptionViewModel`, `AssistantViewModel`, `MoreViewModel`, `HomeUiState`.
- Uang `Long` Rupiah. Saldo kantong dan Tak dialokasikan tidak boleh minus. Pindah dana bukan pengeluaran atau pemasukan.
- `domain/`, `data/`, dan `ai/` tidak boleh meng-import `ui/`.
- `CancellationException` selalu dilempar ulang. Pesan exception mentah tidak ditampilkan ke pengguna.
- Semua tombol simpan akhir memakai `SaveMorphStatus` dari ViewModel dan tidak bisa diketuk dua kali.
- Ke Gemini hanya dikirim data yang sudah diatur Fase 3 (FR-034). ViewModel tidak menambah data apa pun.
- Teks UI berbahasa Indonesia. Tampilan mengikuti papan desain; canvas hanya dibaca.
- Tabel route tidak berubah. Data antarlayar yang tidak ada di route dikirim lewat `savedStateHandle`.
- `google-services.json` tidak di-commit. Login Google di emulator dilakukan pemilik proyek.
- Commit `<type>: <deskripsi>`, tanpa atribusi AI.
- **Di luar cakupan:** notifikasi, worker, izin `POST_NOTIFICATIONS`, pemberian badge streak (Fase 5); FR-024.

## Keputusan rencana ini (mohon dicek)

1. **Ubah aset dikerjakan setelah Fase 4** (diputuskan pemilik proyek 22 Des 2026), lihat [rencana lanjutan](2026-12-22-setelah-fase-4.md). Ikon pensilnya tetap ada; selama Fase 4 ketukannya menampilkan pesan "Ubah aset belum tersedia."
2. **Satu ViewModel per layar.** Selain nama di lembar kerja dan tambahan di spec (`AssetViewModel`, `ActivityViewModel`, `CategoryViewModel`), dibuat `AddAssetViewModel`, `BudgetFormViewModel`, dan `BudgetDetailViewModel`, karena layar itu punya UiState sendiri.
3. **Streak terbaik dihitung** dari tanggal pencatatan, tidak disimpan. Akibatnya angka bisa turun jika transaksi lama dihapus.
4. **Mode tema disimpan di DataStore** (`theme_mode`), jadi ikut diekspor dan ikut terhapus.
5. **Menampilkan foto struk dengan Coil dikerjakan setelah Fase 4** (diputuskan pemilik proyek 22 Des 2026). Di Fase 4 foto struk sudah bisa diambil, dibaca otomatis, disimpan, dan dihapus, tetapi gambarnya belum bisa dibuka di aplikasi.
6. **Backup belum dinyalakan** (diputuskan pemilik proyek 22 Des 2026). Backup otomatis Android ke Google Drive dimatikan lewat `allowBackup="false"`. Pencadangan nanti memakai Firebase per akun Google pengguna (FR-024, setelah V1) dan tidak dikerjakan di fase ini.
7. **Keluar tidak menghapus data di HP.** Hanya "Hapus semua data" yang menghapus.
8. **Pemasukan contoh dihapus.** Laporan sekarang mengarang data pemasukan saat datanya kosong (`ReportTab.buildChartData`), dan irisan pemasukan di Beranda selalu berisi angka tetap (`HomeReportCard`). Keduanya diganti data asli atau keadaan kosong.

## Urutan dan pembagian kerja

| Gelombang | Task | Bisa bersamaan? |
| :---: | ----- | ----- |
| A | 1 Fondasi | Tidak, semua task lain bergantung padanya |
| B | 2 Login, 3 Tanya RupiKu | Ya. Didahulukan agar masalah Firebase cepat terlihat |
| C | 4 Aset, 5 Transaksi manual, 6 Bajet, 7 Langganan, 8 Kategori | Ya, paketnya terpisah |
| D | 9 Beranda, 10 Aktivitas & Laporan, 11 Lainnya | Ya |
| E | 12 Foto struk, lalu 13 Suara | Berurutan, keduanya mengubah form transaksi |
| F | 14 Pembersihan dan pemeriksaan akhir | Tidak |

Setelah gelombang B ada titik cek: pemilik proyek mencoba login Google dan satu pertanyaan chat. Gelombang C boleh berjalan sambil menunggu.

## Struktur file

| File | Isi |
| ----- | ----- |
| `ui/common/ViewModelSupport.kt` | `appViewModel`, `collectInto`, `launchSave`, `saveErrorMessage` |
| `ui/model/Mappers.kt` | Entity → model UI |
| `ui/model/Reports.kt` | `IncomeReportUi` dan perhitungan laporan untuk Beranda serta Aktivitas |
| `ui/components/MessageSnackbar.kt` | Snackbar seragam |
| `ui/<fitur>/<Nama>ViewModel.kt` | ViewModel per layar |
| `data/receipt/ReceiptStore.kt` | File foto struk |
| `data/repository/UserDataRepository.kt` | Ekspor dan hapus semua data |
| `ui/transaction/VoiceRecorder.kt` | Pembungkus `SpeechRecognizer` |
| `test/ui/testing/` | `MainDispatcherRule` dan repository palsu |

Path di bawah relatif terhadap `app/src/main/java/com/nucleus/rupiku/`; `test/` dan `androidTest/` relatif terhadap paket yang sama di source set-nya.

---

### Task 1: Fondasi

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `AppContainer.kt`, `MainActivity.kt`, `domain/StreakCalculator.kt`, `data/prefs/UserPreferencesRepository.kt`, `ui/components/{Buttons,StepBottomSheet,AmountKeypad}.kt`, `ui/activity/ActivityUiState.kt` (hanya memindahkan `ReportRange`), `nav/Routes.kt`
- Create: `ui/common/ViewModelSupport.kt`, `ui/model/Mappers.kt`, `ui/model/Reports.kt`, `ui/components/MessageSnackbar.kt`
- Test: `test/ui/testing/{MainDispatcherRule,Fakes}.kt`, `test/ui/model/{MappersTest,ReportsTest}.kt`, `test/ui/common/ViewModelSupportTest.kt`, `StreakCalculatorTest.kt`, `UserPreferencesRepositoryTest.kt`

**Interfaces — Produces:**

```kotlin
// AppContainer
val today: StateFlow<LocalDate>
suspend fun onAppResumed()          // memperbarui today, lalu budgets.refreshPeriods(today)

// ui/common/ViewModelSupport.kt
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: (AppContainer) -> VM): VM =
    viewModel(factory = viewModelFactory {
        initializer { create((checkNotNull(this[APPLICATION_KEY]) as RupiKuApplication).container) }
    })

/** Mengamati [flow]; kegagalan baca dicatat jenisnya lalu diteruskan ke [onError]. */
fun <T> ViewModel.collectInto(flow: Flow<T>, onError: () -> Unit, onData: (T) -> Unit): Job =
    viewModelScope.launch {
        flow.catch { e -> logFailure(e); onError() }.collect { onData(it) }
    }

/** LOADING dipasang sebelum launch, jadi ketukan kedua sudah melihat status sibuk. */
fun ViewModel.launchSave(
    errorMessage: (Exception) -> String,
    onStatus: (SaveMorphStatus, String?) -> Unit,
    block: suspend () -> Unit,
): Job {
    onStatus(SaveMorphStatus.LOADING, null)
    return viewModelScope.launch {
        try {
            block()
            onStatus(SaveMorphStatus.SUCCESS, null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFailure(e)
            onStatus(SaveMorphStatus.ERROR, errorMessage(e))
        }
    }
}

/** Hanya jenis errornya: pesan exception bisa memuat data pengguna. */
internal fun logFailure(e: Throwable) =
    Logger.getLogger("RupiKu").warning("Operasi gagal: ${e.javaClass.simpleName}")

/** Saldo kurang menyebut kantong dan kekurangannya; error lain memakai [fallback]. */
fun saveErrorMessage(e: Exception, assets: List<AssetUi>, fallback: String): String =
    if (e is InsufficientBalanceException) {
        "Saldo ${assets.labelOf(e.source)} kurang ${e.shortfall.toRupiah()}. Pilih kantong lain atau pindah dana dulu."
    } else {
        fallback
    }

// ui/model/Mappers.kt
fun AssetWithPockets.toUi(): AssetUi
fun TransactionEntity.toUi(custom: List<Category>): TransactionUi
fun BudgetWithUsage.toUi(custom: List<Category>, today: LocalDate): BudgetUi
fun SubscriptionEntity.toUi(custom: List<Category>): BillUi
fun ChatMessageEntity.toUi(zone: ZoneId): ChatMessageUi
fun AuthUser?.toUi(): UserUi        // null → UserUi("", "")
fun streakUi(recorded: List<LocalDate>, earned: Set<Int>, today: LocalDate): StreakUi

// ui/model/UiModels.kt
data class ChatMessageUi(..., val isOffline: Boolean = false)

// ui/model/Reports.kt
enum class ReportRange               // dipindah dari ActivityUiState.kt
data class IncomeItemUi(val assetId: Long, val assetName: String, val source: AssetSource, val amount: Long, val percent: Int)
data class IncomeReportUi(val total: Long, val previousLabel: String, val previousTotal: Long, val items: List<IncomeItemUi>)
fun reportDates(range: ReportRange, period: YearMonth, today: LocalDate): DateRange
fun previousDates(range: ReportRange, period: YearMonth, today: LocalDate): DateRange
fun expenseReport(transactions: List<TransactionUi>, range: ReportRange, period: YearMonth, today: LocalDate): ReportUi
fun incomeReport(transactions: List<TransactionUi>, assets: List<AssetUi>, range: ReportRange, period: YearMonth, today: LocalDate): IncomeReportUi

// nav/Routes.kt
const val KEY_INITIAL_TYPE = "initialType"
const val KEY_INITIAL_CATEGORY = "initialCategory"
fun NavController.openTransferForm()

// Tombol dan lembar
PrimaryButton(..., onMorphSuccessSettled: () -> Unit = {})
StepBottomSheet(..., message: String? = null, onPrimaryMorphSuccessSettled: () -> Unit = {})
AmountKeypadSheet(...)               // meneruskan parameter morph dan message yang sama

// Domain dan preferensi
StreakStatus.bestDays: Int
UserPreferences.themeMode: String?
suspend fun UserPreferencesRepository.setThemeMode(name: String)   // anggota class
```

- [ ] **Step 1: Dependency.** Tambah `androidx-lifecycle-viewmodel-compose` dan `androidx-lifecycle-runtime-compose` dengan `version.ref = "lifecycleRuntimeKtx"`, lalu `implementation(...)` keduanya. Run `./gradlew :app:compileDebugKotlin`, Expected: BUILD SUCCESSFUL.

- [ ] **Step 2: Test gagal untuk streak dan preferensi.**

```kotlin
@Test
fun `streak terbaik tetap tercatat setelah streak putus`() {
    val dates = (1..6).map { LocalDate.of(2026, 12, it) } + LocalDate.of(2026, 12, 20)
    val status = StreakCalculator.calculate(dates, today = LocalDate.of(2026, 12, 20))
    assertEquals(0, status.activeDays)
    assertEquals(5, status.bestDays) // hari pertama belum menyala
}

@Test
fun `mode tema tersimpan dan hilang setelah clearAll`() = runTest {
    repository.setThemeMode("DARK")
    assertEquals("DARK", repository.preferences.first().themeMode)
    repository.clearAll()
    assertNull(repository.preferences.first().themeMode)
}
```

- [ ] **Step 3:** Implementasi: `StreakCalculator` menyimpan `best = maxOf(best, streak)` di dalam loop. Preferensi memakai `String`, karena `AppThemeMode` ada di `ui/`. Test PASS.

- [ ] **Step 4: Test gagal untuk mapper** (`MappersTest`):
  - Aset `EWALLET` → `AssetSource.EWALLET`; kantong ikut terpetakan.
  - Transaksi pindah dana → `category == null`, `target` terisi. Kunci kategori yang tidak dikenal → `Category.LAINNYA`. Kunci `custom_1` → kategori kustom.
  - Bajet batas 500.000, terpakai 0, periode 1–31 Des, `today` 14 Des → `daysLeft == 18`, `dailyAllowance == 27_777`, status `SAFE`. Terpakai 400.000 → `percent == 80.0` dan status `BudgetCalculator.status(80.0)`. `today` setelah `endDate` → `daysLeft == 0` dan tidak melempar.
  - Pesan asisten dengan `advice` → `decision` = label, `reasons` dan `alternatives` digabung dengan spasi, baris simulasi terpetakan, `isOffline` ikut. Pesan pengguna → teks mentah, tidak diurai sebagai JSON. `timeLabel` berformat `HH:mm`.
  - `streakUi`: 7 kotak dari `today - 5` sampai `today + 1`, label sesuai hari. Hari tercatat → `LIT` (hari ini `TODAY`), besok `FUTURE`, masa toleransi → kemarin `MISSED_GRACE` dan hari ini `GRACE_PENDING`, selain itu `OFF`. Saat toleransi, `days` memakai `recoverableDays`.

- [ ] **Step 5: Test gagal untuk laporan** (`ReportsTest`):
  - Bulanan Desember: total hanya pengeluaran Desember, pembanding November, `previousLabel == "November"`, pindah dana tidak dihitung.
  - Mingguan dengan `today` Selasa 22 Des 2026: 21–27 Des, pembanding 14–20 Des, `previousLabel == "14–20 Des"`.
  - Minggu yang melintasi bulan (`today` 1 Des 2026): transaksi 30 Nov ikut, `periodLabel == "30 Nov–6 Des"`.
  - Pemasukan dikelompokkan per aset tujuan dan diurutkan dari yang terbesar. Tanpa pemasukan → `total == 0`, `items` kosong.

- [ ] **Step 6:** Implementasi mapper dan laporan memakai `ReportCalculator`, `BudgetCalculator`, dan `IndoDate`. Test PASS.

- [ ] **Step 7: Tombol dan lembar.** Pada mode terkendali, `PrimaryButton` memanggil balik setelah centang tampil:

```kotlin
// MorphSavePrimaryButton, cabang SUCCESS
delay(480L)
if (controlled) {
    latestOnSuccessSettled()
} else {
    latestOnClick()
    delay(1200L)
    internalPhase = SaveMorphStatus.IDLE
}
```

`StepBottomSheet` menutup dirinya dengan animasi setelah sukses, dan tidak bisa ditutup selama proses simpan:

```kotlin
val isLocked by rememberUpdatedState(
    primaryMorphStatus == SaveMorphStatus.LOADING || primaryMorphStatus == SaveMorphStatus.SUCCESS,
)
fun requestDismiss(action: () -> Unit) { if (!isLocked) dismissWith(action) }
// tombol X, tombol kembali, ketuk scrim, tarik ke bawah, dan LocalSheetDismiss memakai requestDismiss
// PrimaryButton(onMorphSuccessSettled = { dismissWith { latestOnSuccessSettled() } })
```

Jika tarikan ditolak karena terkunci, `dragOffsetPx` dianimasikan kembali ke 0. `message` tampil sebagai `NoticeBox(message, color = RupiKuColors.Error)` tepat di atas tombol utama, karena snackbar tertutup oleh window `Dialog`.

- [ ] **Step 8: Snackbar.**

```kotlin
@Composable
fun MessageSnackbar(message: String?, onShown: () -> Unit, modifier: Modifier = Modifier) {
    val host = remember { SnackbarHostState() }
    val latestOnShown by rememberUpdatedState(onShown)
    LaunchedEffect(message) {
        if (message != null) {
            host.showSnackbar(message)
            latestOnShown()
        }
    }
    SnackbarHost(host, modifier.navigationBarsPadding().padding(RupiKuTokens.Space.Lg))
}
```

  Di layar yang memakai navigasi bawah, `modifier` ditambah jarak setinggi bilah navigasi agar pesan tidak tertutup.

- [ ] **Step 9: Tanggal hari ini.** `AppContainer.today` diperbarui dari `MainActivity.onResume` lewat `lifecycleScope.launch { container.onAppResumed() }`. Kegagalan `refreshPeriods` dicatat dan tidak menghentikan aplikasi. `shortcut:` tanggal baru berganti saat aplikasi dibuka lagi, bukan tepat tengah malam.

- [ ] **Step 10: Pindah dana dari layar lain.**

```kotlin
/** Tab awal form dikirim di luar route, karena tabel route di lembar kerja tidak memuatnya. */
fun NavController.openTransferForm() {
    navigate(Routes.transactionForm())
    currentBackStackEntry?.savedStateHandle?.set(KEY_INITIAL_TYPE, TransactionType.TRANSFER.name)
}
```

- [ ] **Step 11: Alat test.** `MainDispatcherRule` memasang `UnconfinedTestDispatcher` sebagai `Main`. `Fakes.kt` berisi `FakeAssetRepository`, `FakeTransactionRepository`, `FakeBudgetRepository`, `FakeSubscriptionRepository`, `FakeChatRepository`, `FakeAuthRepository`, dan `FakeCustomCategoryDao`: masing-masing menyimpan `MutableStateFlow`, mencatat panggilan tulis, dan punya `var failure: Exception?` yang dilempar saat menulis. `UserPreferencesRepository` memakai DataStore file sementara seperti di `UserPreferencesRepositoryTest`.

```kotlin
class ViewModelSupportTest {
    @get:Rule val main = MainDispatcherRule()
    private class TestViewModel : ViewModel()

    @Test
    fun `gagal simpan memberi status error dan pesan`() = runTest {
        val seen = mutableListOf<Pair<SaveMorphStatus, String?>>()
        TestViewModel().launchSave({ "Gagal" }, { s, m -> seen += s to m }) { error("rusak") }
        assertEquals(listOf(SaveMorphStatus.LOADING to null, SaveMorphStatus.ERROR to "Gagal"), seen)
    }
}
```

- [ ] **Step 12:** `./gradlew testDebugUnitTest lintDebug`, Expected: semua test lulus. Commit `feat: tambah fondasi ViewModel dan pemetaan data ke UI`.

**Pola yang dipakai semua task berikutnya**

- UiState mendapat `loadStatus: DataLoadStatus = DataLoadStatus.CONTENT` (ViewModel mulai dari `LOADING`), `saveStatus: SaveMorphStatus = SaveMorphStatus.IDLE`, dan `message: String? = null` sesuai kebutuhan. Nilai bawaan membuat preview dan test reducer lama tetap jalan.
- Event baru: `RetryClicked` (memuat ulang), `SaveSettled` (animasi tombol selesai, status kembali `IDLE`), `MessageShown` (pesan dihapus).
- Isi panel dibungkus `DataLoadContainer(state.loadStatus, onRetry = { onEvent(XEvent.RetryClicked) })`. Header tetap di luar agar transisi antarlayar tidak berubah.
- Penulisan selalu diawali `if (_uiState.value.saveStatus != SaveMorphStatus.IDLE) return`.
- Data dari repository hanya mengganti field data. Isian yang sedang diketik pengguna tidak boleh tertimpa.
- Setiap task menghapus pemakaian `Sample*Store` dan `rememberSampleState` di route miliknya. Reducer yang menirukan penyimpanan dihapus dan test-nya diganti test ViewModel.

---

### Task 2: AuthViewModel dan sesi

**Files:** Create `ui/login/AuthViewModel.kt`, `test/ui/login/AuthViewModelTest.kt`. Modify `LoginUiState.kt`, `LoginScreen.kt`, `LoginRoute.kt`, `nav/RupiKuNavHost.kt`, `LoginReducerTest.kt`.

**Interfaces:** Consumes `AuthRepository`. Produces `class AuthViewModel(auth: AuthRepository)`, `fun signIn(activity: Activity)`, `LoginUiState.isSignedIn: Boolean = false`, `LoginEvent.SignInCancelled`.

- [ ] **Step 1: Test gagal:** `Success` → `isSignedIn` true. `Cancelled` → `isSigningIn` false tanpa pesan error. `Failed("x")` → pesan tampil dan tombol aktif lagi. Dua panggilan `signIn` saat proses berjalan → repository hanya dipanggil sekali.
- [ ] **Step 2: Implementasi:**

```kotlin
class AuthViewModel(private val auth: AuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun signIn(activity: Activity) {
        if (_uiState.value.isSigningIn) return
        dispatch(LoginEvent.SignInClicked)
        viewModelScope.launch {
            dispatch(
                when (val result = auth.signIn(activity)) {
                    is SignInResult.Success -> LoginEvent.SignInSucceeded
                    SignInResult.Cancelled -> LoginEvent.SignInCancelled
                    is SignInResult.Failed -> LoginEvent.SignInFailed(result.message)
                },
            )
        }
    }

    private fun dispatch(event: LoginEvent) = _uiState.update { it.reduce(event) }
}
```

- [ ] **Step 3:** Route memakai `LocalActivity.current`. `LaunchedEffect(state.isSignedIn)` membuka Beranda dengan `popUpTo(LOGIN) { inclusive = true }`. Setelah gagal, label tombol menjadi "Coba lagi" (PRD 6.1).
- [ ] **Step 4:** `RupiKuNavHost` memilih `HOME` jika `container.auth.currentUser != null`. `debugRoute` tetap berfungsi. Hapus `SampleSessionStore` dari NavHost.
- [ ] **Step 5:** Unit test dan `assembleDebug` lulus. Commit `feat: sambungkan login Google ke layar login`.

### Task 3: AssistantViewModel

**Files:** Create `ui/assistant/AssistantViewModel.kt`, `test/ui/assistant/AssistantViewModelTest.kt`. Modify `AssistantUiState.kt`, `AssistantScreen.kt`, `AssistantRoute.kt`, `AssistantReducerTest.kt`.

**Interfaces:** Consumes `ChatRepository`, `UserPreferencesRepository`, `openTransferForm()`. Produces `class AssistantViewModel(chat: ChatRepository, prefs: UserPreferencesRepository, today: StateFlow<LocalDate>)`, `fun onEvent(event: AssistantEvent)`.

- [ ] **Step 1: Test gagal:**
  - `SendClicked` mengosongkan kolom, memasang `isSending`, dan memanggil `ask` sekali walau diketuk dua kali.
  - `ask` melempar → isian dikembalikan jika kolom masih kosong, dan pesan "Pertanyaan belum terkirim. Coba lagi." tampil.
  - `QUOTA_EXHAUSTED` → isian dikembalikan.
  - Kuota bertanggal kemarin → `quotaUsed == 0`. Kuota 20 hari ini → `quotaExhausted`.
- [ ] **Step 2:** Implementasi. Label bawah gelembung memakai `message.isOffline`, bukan status layar. Banner offline tampil jika pesan asisten terakhir `isOffline`.
- [ ] **Step 3:** Saat `isSending`, tampilkan gelembung asisten berisi "Sedang menghitung…" di akhir daftar. Tanpa riwayat → petunjuk "Tanya dulu sebelum membeli, misalnya: Aku pengen beli sepatu 800rb, oke ga?".
- [ ] **Step 4:** "Catat pembelian" membuka form; "Pindah dana dulu" memakai `openTransferForm()`.
- [ ] **Step 5:** Test lulus. Commit `feat: sambungkan Tanya RupiKu ke ChatRepository`.

> **Titik cek pemilik proyek:** login Google di emulator, lalu kirim satu pertanyaan. Jika jawaban selalu "Mode offline", daftarkan token debug App Check dari logcat di konsol Firebase.

---

### Task 4: Aset

**Files:** Create `ui/asset/{AddAssetViewModel,AssetViewModel}.kt`, `test/ui/asset/{AddAssetViewModelTest,AssetViewModelTest}.kt`. Modify `AddAssetUiState.kt`, `AssetDetailUiState.kt`, `AddAssetScreen.kt`, `AssetDetailScreen.kt`, `AssetRoutes.kt`, dan dua test reducer aset.

**Interfaces:** Produces `AddAssetViewModel(assets: AssetRepository)` dengan `AddAssetUiState.savedAssetId: Long?`; `AssetViewModel(assetId: Long, assets, transactions, budgets, categories, today)` dengan `AssetDetailUiState.isMissing: Boolean`.

- [ ] **Step 1: Test gagal:**
  - Simpan BCA Rp5.000.000 → `addAsset("BCA", "BCA", "BANK", 5_000_000)`, status `SUCCESS`, `savedAssetId` terisi.
  - Atur kantong Utama Rp500.000 → `savePockets(id, [PocketInput(null, "Utama", 500_000)])`. Editor menutup setelah `SaveSettled`, bukan sebelum tersimpan.
  - Saldo berubah selama editor terbuka → isian editor tidak tertimpa, sisa dihitung dari saldo baru.
  - Simpan gagal → editor tetap terbuka dengan pesan. Id aset tidak ada → `isMissing`.
  - `EditAssetClicked` → pesan "Ubah aset belum tersedia."
  - `pocketNotes` berisi "Sumber dana bajet <nama>" hanya untuk bajet aktif; beberapa bajet pada kantong yang sama digabung dengan koma.
- [ ] **Step 2:** Implementasi. `AssetDetailUiState.asset` memakai `AssetUi(0, "", AssetSource.BANK, 0, emptyList())` selama `LOADING`. `recent` = 5 transaksi terbaru dari `observeByAsset`.
- [ ] **Step 3: Route.** `SaveSettled` di Tambah aset membuka `asset/{savedAssetId}` dengan `popUpTo(ADD_ASSET) { inclusive = true }`. `isMissing` → `popBackStack()`. "Pindah dana" memakai `openTransferForm()`.
- [ ] **Step 4:** Test lulus. Commit `feat: sambungkan Tambah aset dan Detail aset ke Room`.

### Task 5: TransactionViewModel (jalur manual)

**Files:** Create `ui/transaction/TransactionViewModel.kt`, `test/ui/transaction/TransactionViewModelTest.kt`. Modify `TransactionFormUiState.kt`, `TransactionFormScreen.kt`, `TransactionFormSheets.kt`, `TransactionFormRoute.kt`, `TransactionFormReducerTest.kt`.

**Interfaces:** Produces `TransactionViewModel(transactionId: Long?, initialType: TransactionType?, transactions, assets, budgets, categories, today)`; `TransactionFormUiState` mendapat `saveStatus`, `message`, `isClosed: Boolean = false`, `inputSource: InputSource = InputSource.MANUAL`.

- [ ] **Step 1: Test gagal:**

```kotlin
@Test
fun `simpan pengeluaran menulis satu transaksi walau tombol diketuk dua kali`() = runTest {
    val vm = viewModel()
    vm.onEvent(TransactionFormEvent.CategorySelected(Category.MAKANAN))
    "25000".forEach { vm.onEvent(TransactionFormEvent.KeypadPressed(KeypadKey.Digit(it.digitToInt()))) }
    vm.onEvent(TransactionFormEvent.AmountDone)
    vm.onEvent(TransactionFormEvent.SaveClicked)
    vm.onEvent(TransactionFormEvent.SaveClicked)

    val saved = transactions.added.single()
    assertEquals(25_000L, saved.amount)
    assertEquals("makanan", saved.category)
    assertEquals(bcaUtama, FundSource(saved.assetId, saved.pocketId)) // terisi dari bajet Makanan
    assertEquals(SaveMorphStatus.SUCCESS, vm.uiState.value.saveStatus)
}
```

  Kasus lain:
  - Pindah dana → `category == null`, tujuan terisi.
  - Mode ubah memuat nilai asli, lalu `update` mempertahankan `id` dan `receiptUri`. Transaksi tidak ada → `isClosed`.
  - `InsufficientBalanceException(BCA · Utama, 5.000)` → status `ERROR`, pesan "Saldo BCA · Utama kurang Rp5.000. Pilih kantong lain atau pindah dana dulu."
  - Hapus yang membuat saldo minus → form tetap terbuka dengan pesan. Hapus berhasil → `isClosed`.
  - Dua bajet aktif di kategori yang sama → sumber dari bajet **pertama**, sama dengan `sourceForCategory`. `toMap()` mengambil yang terakhir, jadi pakai `putIfAbsent`.
  - Kategori baru tersimpan dan langsung terpilih; daftar tidak memuatnya dua kali setelah Flow memancarkan ulang.
  - `initialType = TRANSFER` membuka tab Pindah dana.
- [ ] **Step 2:** Implementasi. `CustomCategoryCreated` memakai `distinctBy { it.key }`.
- [ ] **Step 3:** Ketiga tombol simpan (Pindahkan, Simpan perubahan, lembar sumber dana) memakai `state.saveStatus`. `SaveSettled` setelah sukses → `popBackStack()`; setelah error → `IDLE`. Pesan tampil di lembar jika lembar terbuka, selain itu di `MessageSnackbar`.
- [ ] **Step 4:** Route membaca `KEY_INITIAL_TYPE` dari `entry.savedStateHandle`. `today` untuk pemilih tanggal berasal dari container.
- [ ] **Step 5:** Test lulus. Commit `feat: sambungkan Catat dan Ubah transaksi ke Room`.

### Task 6: Bajet

**Files:** Create `ui/budget/{BudgetViewModel,BudgetFormViewModel,BudgetDetailViewModel}.kt` beserta test. Modify tiga UiState, tiga Screen, `BudgetRoutes.kt`, dan test reducer terkait.

**Interfaces:** Produces `BudgetViewModel(budgets, assets, categories, today)`, `BudgetFormViewModel(budgetId: Long?, initialCategory: String?, budgets, assets, categories, today)`, `BudgetDetailViewModel(budgetId: Long, budgets, transactions, assets, categories, today)`. `BudgetUiState` dan `BudgetFormUiState` mendapat `categoryChoices: List<Category>`; `BudgetDetailUiState` mendapat `isMissing: Boolean`.

- [ ] **Step 1: Test gagal:**
  - Daftar memisahkan bajet aktif dan selesai.
  - Simpan value 0,25 dari saldo Rp2.000.000 → `BudgetInput(limitType = VALUE, limitValue = 0.25)`; yang dikirim rasionya, bukan Rp500.000.
  - Ubah bajet value → `limitType == VALUE` dan `valueInput == "0,25"`. Ubah bajet Rupiah → `rupiahInput == "500000"`.
  - Detail hanya memuat pengeluaran kategori itu di dalam periodenya, bukan pemasukan berkategori Transfer.
  - Bajet dihapus → `isMissing`. Hapus gagal → pesan dan layar tetap terbuka.
- [ ] **Step 2:** Implementasi. Transaksi detail diamati dengan `observeRange(start, end)` mengikuti periode bajet.
- [ ] **Step 3:** Kategori yang dipilih di layar Budget dikirim ke form lewat `savedStateHandle` dengan `KEY_INITIAL_CATEGORY`, menggantikan `SampleBudgetStore.pendingCategory`. Hapus tidak memanggil `popBackStack()` sendiri; cukup `isMissing`, supaya layar tidak tertutup dua kali.
- [ ] **Step 4:** Test lulus. Commit `feat: sambungkan layar bajet ke Room`.

### Task 7: SubscriptionViewModel

**Files:** Create `ui/subscription/SubscriptionViewModel.kt` beserta test. Modify `SubscriptionUiState.kt`, `SubscriptionScreen.kt`, `SubscriptionRoute.kt`, `SubscriptionReducerTest.kt`.

**Interfaces:** Produces `SubscriptionViewModel(subscriptions, assets, categories, today)`; `SubscriptionUiState.categoryChoices: List<Category>`.

- [ ] **Step 1: Test gagal:** simpan memanggil `add` dengan semua isian dan alur menutup setelah `SaveSettled`; gagal → lembar tetap terbuka dengan pesan; data baru tidak menghapus isian yang sedang diketik; kategori kustom muncul di pilihan.
- [ ] **Step 2:** Implementasi dan sambungkan route. Daftar kosong menampilkan "Belum ada langganan".
- [ ] **Step 3:** Test lulus. Commit `feat: sambungkan Langganan ke Room`.

### Task 8: CategoryViewModel

**Files:** Create `ui/category/CategoryViewModel.kt`, `ui/category/CategoryRoute.kt` (dipindah dari `MoreRoutes.kt`), dan test. Modify `CategoryScreen.kt`, `CategoryUiState.kt`, `MoreRoutes.kt`.

**Interfaces:** Produces `CategoryViewModel(categories, transactions, today)`.

- [ ] **Step 1: Test gagal:** `usage` berisi jumlah pengeluaran dan pemasukan bulan ini per kunci; pindah dana tidak dihitung. `Moved` menyimpan urutan baru. `Reset` menyimpan daftar kosong. Urutan yang dipancarkan ulang oleh DataStore saat kartu masih digeser tidak mengembalikan posisi kartu.
- [ ] **Step 2:** Implementasi: kategori kustom dan urutan dibaca sekali dengan `first()`, setelah itu state lokal yang menjadi acuan. Hanya `usage` yang terus diamati.
- [ ] **Step 3:** Test lulus. Commit `feat: sambungkan halaman Kategori ke penyimpanan`.

---

### Task 9: HomeViewModel

**Files:** Create `ui/home/HomeViewModel.kt` beserta test. Modify `HomeUiState.kt`, `HomeScreen.kt`, `HomeBillsCard.kt`, `HomeReportCard.kt`, `HomeRoute.kt`, `HomeUiStateTest.kt`.

**Interfaces:** Produces `HomeViewModel(auth, assets, budgets, subscriptions, transactions, categories, today)`. `HomeUiState.monthlyReport` tanpa nilai contoh, dan `monthlyIncomeTotal` diganti `monthlyIncome: IncomeReportUi`.

- [ ] **Step 1: Test gagal:**
  - Pengguna baru → `isEmpty`, total aset 0, laporan 0, dan tidak ada angka contoh.
  - Bayar tagihan → `pay(id, sumber terpilih, today)` sekali walau diketuk dua kali; lembar menutup setelah `SaveSettled`.
  - Bayar gagal karena saldo → lembar tetap terbuka dengan pesan.
  - Pemasukan Rp2.000.000 ke BCA → tab Pemasukan berisi satu irisan BCA 100%.
- [ ] **Step 2:** Implementasi. `buildHomeReportDataset` membuat irisan dari `state.monthlyIncome.items`. Total 0 menampilkan donut abu-abu dengan teks "Belum ada catatan bulan ini".
- [ ] **Step 3:** "Pindah dana dulu" memakai `openTransferForm()`.
- [ ] **Step 4:** Test lulus. Commit `feat: sambungkan Beranda ke data sungguhan`.

### Task 10: ActivityViewModel dan Laporan

**Files:** Create `ui/activity/ActivityViewModel.kt` beserta test. Modify `ActivityUiState.kt`, `ActivityScreen.kt`, `ReportTab.kt`, `ActivityRoute.kt`, `ActivityReducerTest.kt`.

**Interfaces:** Produces `ActivityViewModel(tab: ActivityTab, transactions, assets, categories, today)`. `ActivityUiState`: hapus `streak`, `monthlyReport`, `weeklyReport`; tambah `report: ReportUi`, `incomeReport: IncomeReportUi`, `reportDates: DateRange`, `years: List<Int>`, `categoryChoices: List<Category>`.

- [ ] **Step 1: Test gagal:**
  - Pilih November → riwayat, laporan pengeluaran, dan laporan pemasukan semuanya November.
  - Mingguan → total dan daftar transaksi per irisan memakai tanggal yang sama, termasuk pemasukan. Sekarang daftar per irisan masih menyaring per bulan.
  - Tanpa pemasukan → `incomeReport.items` kosong; tidak ada transaksi 901–906.
  - `years` memuat tahun dari database dan tahun berjalan.
  - Ganti periode tidak menghapus filter.
- [ ] **Step 2:** Implementasi. Rentang yang diamati mencakup bulan terpilih, bulan sebelumnya, minggu laporan, dan minggu sebelumnya:

```kotlin
private val selection = _uiState.map { it.selectedPeriod to it.reportRange }.distinctUntilChanged()

private fun observedRange(period: YearMonth, today: LocalDate): DateRange {
    val ranges = ReportRange.entries.flatMap { listOf(reportDates(it, period, today), previousDates(it, period, today)) }
    return DateRange(ranges.minOf { it.start }, ranges.maxOf { it.end })
}
// combine(selection, today).flatMapLatest { observeRange(...) } digabung dengan aset dan kategori kustom
```

- [ ] **Step 3:** `buildChartData` membaca `state.incomeReport` dan `state.reportDates`; seluruh blok "Data contoh Pemasukan" dihapus. Laporan kosong menampilkan "Belum ada pengeluaran di periode ini" atau "Belum ada pemasukan di periode ini".
- [ ] **Step 4:** Test lulus. Commit `feat: sambungkan Aktivitas dan Laporan ke data sungguhan`.

### Task 11: MoreViewModel, streak, tema, ekspor, dan hapus data

**Files:** Create `ui/more/MoreViewModel.kt`, `data/repository/UserDataRepository.kt`, `data/receipt/ReceiptStore.kt`, `test/ui/more/MoreViewModelTest.kt`, `androidTest/data/repository/UserDataRepositoryTest.kt`. Modify `MoreUiState.kt`, `MoreScreen.kt`, `MoreRoutes.kt`, `StreakRoutes.kt`, `UserPreferencesRepository.kt`, `MainActivity.kt`, `AppContainer.kt`, `AndroidManifest.xml`.

**Interfaces — Produces:**

```kotlin
interface UserDataRepository {
    suspend fun exportTo(uri: Uri)
    suspend fun deleteAll()
}
class LocalUserDataRepository(
    context: Context,
    db: RupiKuDatabase,
    prefs: UserPreferencesRepository,
    receipts: ReceiptStore,
) : UserDataRepository

interface ReceiptStore {                  // Task 12 menambah fungsi foto
    suspend fun delete(path: String)
    suspend fun deleteAll()
}
class FileReceiptStore(context: Context) : ReceiptStore   // folder filesDir/receipts

suspend fun UserPreferencesRepository.snapshot(): Map<String, Any>   // anggota class, semua kunci tersimpan
class MoreViewModel(auth, prefs, transactions, userData, today)      // juga dipakai streak_detail
```

- [ ] **Step 1: Test gagal MoreViewModel:** toggle dan tema tersimpan serta terbaca kembali. Streak mengikuti `observeRecordedDates`. Hapus data memanggil `deleteAll` lalu `signOut`, lalu `isSignedOut`. Hapus gagal → tetap login dengan pesan "Data belum terhapus. Coba lagi." Keluar → `signOut` tanpa `deleteAll`. Ekspor gagal → "Data belum terekspor. Coba lagi."; berhasil → "Data berhasil diekspor."
- [ ] **Step 2: Test gagal ekspor dan hapus** (instrumented): isi ketujuh tabel, ekspor ke file sementara, lalu urai JSON. Semua tabel di `sqlite_master` selain tabel internal (`android_metadata`, `room_master_table`, `sqlite_sequence`) harus ada di JSON, supaya tabel baru tidak terlupa. `null` tetap `null`, `limit_value` tetap teks desimal, dan preferensi ikut. Setelah `deleteAll`: semua tabel kosong, preferensi kembali bawaan, folder `receipts` kosong.
- [ ] **Step 3: Implementasi ekspor.** Baris dibaca langsung dari tabel, jadi tidak perlu pemetaan per entity:

```kotlin
private fun Cursor.toJson(): JSONArray = JSONArray().also { rows ->
    while (moveToNext()) {
        val row = JSONObject()
        for (i in 0 until columnCount) {
            row.put(
                getColumnName(i),
                when (getType(i)) {
                    Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                    Cursor.FIELD_TYPE_INTEGER -> getLong(i)
                    Cursor.FIELD_TYPE_FLOAT -> getDouble(i)
                    else -> getString(i)
                },
            )
        }
        rows.put(row)
    }
}
```

  Semua tabel dibaca dalam satu `db.withTransaction` agar isinya konsisten. Nilai `Set` di preferensi ditulis sebagai `JSONArray`. Penulisan file di `Dispatchers.IO` dengan `openOutputStream(uri, "wt")`. Bentuk file: `{"app":"RupiKu","exportedAt":"…","tables":{…},"preferences":{…}}`.
- [ ] **Step 4: Implementasi hapus:** `clearAllTables()` di `Dispatchers.IO`, lalu `receipts.deleteAll()`, lalu `prefs.clearAll()`. Pembatalan WorkManager ditambahkan di Fase 5.
- [ ] **Step 5: Route:** "Ekspor data" dan "Ekspor dulu" membuka `CreateDocument("application/json")` dengan nama `rupiku-<yyyy-MM-dd>.json`. Batal memilih lokasi tidak menampilkan pesan. `isSignedOut` membuka login dengan `popUpTo(0) { inclusive = true }`.
- [ ] **Step 6: Tema:** `MainActivity` mengamati `prefs.themeMode` dan mengisi `RupiKuThemeState.mode`; nilai tidak dikenal menjadi `SYSTEM`. `EXTRA_DARK` tetap berfungsi untuk `scripts/shot.sh`. Intro 3 detik menutupi pembacaan pertama.
- [ ] **Step 7:** `android:allowBackup="false"` (keputusan 6). `StreakDetailScreen` memakai `MoreViewModel.uiState.streak`.
- [ ] **Step 8:** Unit dan instrumented test lulus. Commit `feat: sambungkan Lainnya, ekspor, dan hapus semua data`.

---

### Task 12: Foto struk

**Files:** Modify `data/receipt/ReceiptStore.kt`, `TransactionViewModel.kt`, `TransactionFormUiState.kt`, `TransactionFormSheets.kt`, `TransactionFormScreen.kt`, `TransactionFormRoute.kt`, `AppContainer.kt`, `AndroidManifest.xml`. Create `res/xml/file_paths.xml`, `ui/transaction/SmartDraft.kt`, `test/ui/transaction/SmartDraftTest.kt`, `androidTest/data/receipt/ReceiptStoreTest.kt`.

**Interfaces:** Consumes `TransactionDraftParser.parseReceipt`, `SourceMatcher.find`, `shrinkReceipt` (dipanggil di dalam `parseReceipt`, Fase 3). Produces:

```kotlin
// ditambahkan ke ReceiptStore
fun newReceipt(): String                   // "receipts/struk_<millis>.jpg"
fun uriFor(path: String): Uri              // FileProvider, dipakai TakePicture
suspend fun importFrom(uri: Uri): String   // menyalin gambar galeri
suspend fun read(path: String): ByteArray

// ui/transaction/SmartDraft.kt, juga dipakai Task 13
fun TransactionFormUiState.withDraft(draft: TransactionDraft, today: LocalDate): TransactionFormUiState

// event baru
TakePhotoClicked, PickPhotoClicked, ReceiptCaptured(path: String), ReceiptPicked(uri: Uri), InputUnavailable(message: String)
```

  `TransactionViewModel` mendapat parameter `parser: TransactionDraftParser` dan `receipts: ReceiptStore`.

- [ ] **Step 1: Test gagal `withDraft`** (unit):
  - Nominal, kategori, catatan, tanggal, jenis, dan `inputSource` masuk ke field form. Tanggal `null` → `today`.
  - `sourceHint` "GoPay" cocok dengan aset GoPay → sumber GoPay. Tidak cocok → sumber dari bajet kategori. Keduanya tidak ada → kosong.
  - Daftar `NamedSource` memuat satu baris per aset dengan `pocketName = null`, sama seperti di `RoomChatRepository`. Jika hasilnya sumber tanpa kantong, tetapi Tak dialokasikan tidak cukup, pakai kantong pertama di aset itu yang saldonya cukup.
- [ ] **Step 2: Test gagal alur ViewModel:**
  - `ReceiptCaptured` → `SCANNING` → draf lengkap → `REVIEW`, foto terlampir, `inputSource == RECEIPT`.
  - Draf tanpa nominal (offline, gagal, atau kuota habis) → foto tetap terlampir, lembar menutup, dan pesan "Foto struk sudah terlampir, tetapi belum bisa dibaca otomatis. Pembacaan struk butuh internet. Isi nominal dan kategori secara manual."
  - Lembar ditutup saat `SCANNING` → proses dibatalkan dan hasil yang terlambat tidak mengubah form.
  - Lembar ditutup saat `REVIEW` → isian dari draf dikosongkan dan foto dihapus.
  - Keluar tanpa menyimpan → foto dihapus. Tersimpan → foto tetap ada. Transaksi dihapus → fotonya ikut dihapus.
- [ ] **Step 3: Implementasi penyimpanan** di `Dispatchers.IO`. Penghapusan saat ViewModel ditutup memakai scope aplikasi di `AppContainer`, karena `viewModelScope` sudah dibatalkan. Test instrumented: `importFrom` menghasilkan byte yang sama, `delete` hanya menghapus file di dalam folder `receipts` (path `../` ditolak), dan `deleteAll` mengosongkan folder.
- [ ] **Step 4: Manifest.** Izin `CAMERA` dengan `<uses-feature android:name="android.hardware.camera" android:required="false" />`, dan `FileProvider` (`${applicationId}.fileprovider`, `exported="false"`, `grantUriPermissions="true"`) yang hanya membuka `<files-path name="receipts" path="receipts/" />`.
- [ ] **Step 5: Route.** `RequestPermission(CAMERA)` → `TakePicture`. Path foto disimpan dengan `rememberSaveable`, karena aplikasi bisa dimatikan sistem saat kamera terbuka; `ReceiptCaptured` membuka lembar kamera sendiri jika state sudah hilang. Batal memotret → file kosong dihapus dan lembar tetap di `CAPTURE`. Galeri memakai `PickVisualMedia(ImageOnly)` tanpa izin. Izin ditolak → "RupiKu butuh izin kamera untuk memotret struk. Kamu tetap bisa memilih gambar dari galeri."
- [ ] **Step 6: Kartu tinjau** membaca field form, bukan nilai tetap. Tombol simpan mengikuti jenis transaksi dan nonaktif jika `!canSave`, dengan keterangan "Lengkapi kategori, nominal, atau sumber dana lewat Ubah detail." `SaveSmartDraft` memakai jalur simpan yang sama dengan `SaveClicked`. "Ubah detail" membuka lembar nominal, atau form Pindah dana untuk transfer. `ApplyCameraDraftAndEdit` beserta draf palsu "Kopi Kenangan" dihapus.
- [ ] **Step 7:** Test lulus. Commit `feat: tambah foto dan scan struk`.

### Task 13: Input suara

**Files:** Create `ui/transaction/VoiceRecorder.kt`. Modify `TransactionViewModel.kt`, `TransactionFormUiState.kt`, `TransactionFormSheets.kt`, `TransactionFormRoute.kt`, `AndroidManifest.xml`, dan test terkait.

**Interfaces:** Consumes `withDraft`, `InputUnavailable`, `TransactionDraftParser.parseVoice`. Produces:

```kotlin
/** Hanya dipakai di main thread, sesuai syarat SpeechRecognizer. */
class VoiceRecorder(
    context: Context,
    onPartial: (String) -> Unit,
    onFinished: (String) -> Unit,
    onFailed: (String) -> Unit,
) {
    fun start()
    fun stop()
    fun release()
}
// event: VoicePartial(text), VoiceFinished(text), VoiceFailed(message), VoiceStopClicked, VoiceRetryClicked
```

- [ ] **Step 1: Test gagal:** `VoicePartial` memperbarui transkrip. `VoiceFinished("beli kopi susu 28 ribu pakai GoPay")` → `PROCESSING` → `REVIEW` dengan Rp28.000, sumber GoPay, `inputSource == VOICE`. `VoiceFinished` yang datang dua kali hanya memanggil parser sekali. `VoiceFailed` → tetap di `LISTENING` dengan pesan. Lembar ditutup saat `PROCESSING` → proses dibatalkan.
- [ ] **Step 2: Manifest.** Izin `RECORD_AUDIO` dan `<queries><intent><action android:name="android.speech.RecognitionService" /></intent></queries>`, karena Android 11+ menyembunyikan layanan suara tanpa deklarasi ini.
- [ ] **Step 3: VoiceRecorder.** `EXTRA_LANGUAGE = "id-ID"`, `EXTRA_PARTIAL_RESULTS = true`. Jika error datang setelah ada teks sementara, teks itu dipakai sebagai hasil. Pesan: tidak terdengar → "Suara belum terdengar. Ketuk Ulangi lalu coba lagi."; jaringan → "Pengenalan suara butuh internet di HP ini. Coba lagi atau catat manual."; layanan tidak ada → "HP ini tidak mendukung input suara. Catat manual dulu, ya."
- [ ] **Step 4: Route.** Ikon mikrofon meminta izin dulu, baru membuka lembar. Ditolak → "RupiKu butuh izin mikrofon untuk mencatat lewat suara. Kamu tetap bisa mencatat manual." Perekam berjalan hanya saat `LISTENING` dan dilepas lewat `DisposableEffect`.
- [ ] **Step 5:** Transkrip contoh, `delay` tiruan, dan `ApplyVoiceDraftAndEdit` dihapus. Test lulus. Commit `feat: tambah pencatatan lewat suara`.

---

### Task 14: Pembersihan dan pemeriksaan akhir

- [ ] **Step 1:** `CategoryTileGrid.categories` menjadi parameter wajib. Hapus `SampleAssetStore`, `SampleBudgetStore`, `SampleCategoryStore`, `SampleSessionStore`, `SampleThemeStore`, dan `nav/SampleState.kt`.
- [ ] **Step 2:** Pastikan data contoh hanya dipakai preview:

```bash
grep -rnE 'Sample[A-Z][A-Za-z]+Store|rememberSampleState' app/src/main
grep -rn 'SampleData' app/src/main --include='*ViewModel.kt' --include='*UiState.kt' --include='*Route*.kt'
grep -rn 'import com.nucleus.rupiku.ui' app/src/main/java/com/nucleus/rupiku/{domain,data,ai}
```

  Expected: ketiganya tidak menghasilkan apa pun.
- [ ] **Step 3:** `./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease`, lalu `./gradlew connectedDebugAndroidTest` di emulator khusus test, karena aplikasi dicopot setelah test sehingga datanya hilang. Cakupan `domain`, `ai` (selain Gemini), dan `data` tetap di atas 80%.
- [ ] **Step 4: Alur PRD di emulator.** Mulai dari aplikasi kosong; login dilakukan pemilik proyek.

| Alur | Langkah | Hasil yang diharapkan |
| ----- | ----- | ----- |
| 6.1 | Tambah BCA Rp5.000.000, kantong Utama Rp500.000 | Tak dialokasikan Rp4.500.000, total Beranda Rp5.000.000 |
| 6.1 | Tambah GoPay Rp300.000 | Total Rp5.300.000 |
| 6.2 | Bajet Makanan, sumber BCA Utama, value 0,25 | Batas Rp125.000 dan jatah harian sesuai sisa hari |
| 6.3 | Makanan Rp25.000 | Sumber otomatis BCA Utama, saldo Rp475.000, pemakaian bajet Rp25.000 |
| 6.3 | Ubah menjadi Rp30.000, lalu hapus | Saldo Rp470.000, lalu kembali Rp500.000 |
| 6.3 | Suara dan struk, dengan internet dan mode pesawat | Dengan internet kartu tinjau tampil; tanpa internet struk tetap terlampir |
| 6.4 | "Aku pengen beli sepatu 800rb, oke ga?" | Jawaban dan kartu simulasi; kuota 1/20 |
| Lain | Bayar tagihan, ekspor, keluar, login lagi, hapus semua data | Data tetap ada setelah login lagi; kosong setelah dihapus |

- [ ] **Step 5:** Tutup paksa aplikasi lalu buka lagi: tetap login dan data utuh. Periksa mode gelap, rotasi saat mengisi form, dan izin yang ditolak.
- [ ] **Step 6:** Perbarui spec §3 (ViewModel tambahan) dan §9 (`allowBackup`), PRD (backup Firebase di FR-024), serta Status di `AGENTS.md`. Commit `docs: tandai Fase 4 selesai`. Berhenti dan minta pemilik proyek memeriksa sebelum Fase 5.

## Yang dibutuhkan dari pemilik proyek

- Akun Google di emulator dan token debug App Check di konsol Firebase, paling lambat setelah gelombang B.
- Mikrofon emulator diaktifkan (Extended controls → Microphone) atau HP sungguhan untuk Task 13.

## Catatan untuk Fase 5

- Setelah pengeluaran tersimpan, `TransactionViewModel` dan `HomeViewModel` (bayar tagihan) menjadi titik pemicu `BudgetAlertWorker`.
- `deleteAll` harus membatalkan pekerjaan WorkManager.
- Ubah aset, tampilan foto struk dengan Coil: lihat [rencana lanjutan](2026-12-22-setelah-fase-4.md).
- Backup Firebase per akun Google (FR-024) dikerjakan setelah V1 dan butuh rencana sendiri. Foto struk dan aturan akses datanya perlu dibahas di sana.
- Badge (`earnedBadges`) sudah dibaca UI, tetapi belum ada yang menuliskannya.
- Build release memakai jawaban offline sampai Play Integrity diatur di Firebase.
