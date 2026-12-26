package com.nucleus.rupiku.ui.transaction

import android.Manifest
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.nav.KEY_INITIAL_TYPE
import com.nucleus.rupiku.nav.KEY_NEW_ASSET
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.closeScreen
import com.nucleus.rupiku.nav.transactionIdArg
import com.nucleus.rupiku.ui.common.appViewModel
import com.nucleus.rupiku.ui.common.logFailure
import com.nucleus.rupiku.ui.components.FabRadialBloomContainer
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.components.detailZoomEnter
import com.nucleus.rupiku.ui.components.detailZoomPopExit
import com.nucleus.rupiku.ui.components.fabMorphEnter
import com.nucleus.rupiku.ui.components.fabMorphPopExit

private const val CAMERA_DENIED =
    "RupiKu butuh izin kamera untuk memotret struk. Kamu tetap bisa memilih gambar dari galeri."
private const val CAMERA_MISSING = "Kamera tidak tersedia. Pilih gambar dari galeri."
private const val MIC_DENIED =
    "RupiKu butuh izin mikrofon untuk mencatat lewat suara. Kamu tetap bisa mencatat manual."

fun NavGraphBuilder.transactionFormDestination(navController: NavController) {
    composable(
        route = Routes.TRANSACTION_FORM,
        arguments = listOf(transactionIdArg()),
        enterTransition = {
            if (targetState.arguments?.getLong("transactionId") != Routes.NO_ID) {
                detailZoomEnter()
            } else {
                fabMorphEnter()
            }
        },
        popExitTransition = {
            if (initialState.arguments?.getLong("transactionId") != Routes.NO_ID) {
                detailZoomPopExit()
            } else {
                fabMorphPopExit()
            }
        },
    ) { entry ->
        val id = entry.arguments?.getLong("transactionId")?.takeIf { it != Routes.NO_ID }
        val viewModel = appViewModel { container ->
            val initialType = entry.savedStateHandle.get<String>(KEY_INITIAL_TYPE)
            TransactionViewModel(
                transactionId = id,
                initialType = TransactionType.entries.firstOrNull { it.name == initialType },
                transactions = container.transactions,
                assets = container.assets,
                budgets = container.budgets,
                categories = container.categories,
                today = container.today,
                parser = container.transactionParser,
                receipts = container.receipts,
                cleanupScope = container.appScope,
            )
        }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val today by viewModel.today.collectAsStateWithLifecycle()
        LaunchedEffect(state.isClosed) { if (state.isClosed) navController.closeScreen(entry) }
        val newAssetId by entry.savedStateHandle.getStateFlow(KEY_NEW_ASSET, Routes.NO_ID).collectAsStateWithLifecycle()
        LaunchedEffect(newAssetId) {
            if (newAssetId != Routes.NO_ID) {
                viewModel.onEvent(TransactionFormEvent.AssetAdded(newAssetId))
                entry.savedStateHandle[KEY_NEW_ASSET] = Routes.NO_ID
            }
        }
        val photoInput = rememberPhotoInput(viewModel)
        val voiceInput = rememberVoiceInput(viewModel, state)
        val photo by produceState<ImageBitmap?>(null, state.receiptUri) {
            // Foto lama tidak boleh tampil selagi yang baru dimuat.
            value = null
            value = state.receiptUri?.let { viewModel.loadPhoto(it) }
        }
        ProvideAnimatedVisibilityScope(this) {
            FabRadialBloomContainer(
                animatedVisibilityScope = this,
                enabled = id == null,
            ) { morphMotion ->
                TransactionFormScreen(
                    state = state,
                    today = today,
                    photo = photo,
                    morphMotion = morphMotion,
                    onEvent = { event ->
                        when (event) {
                            TransactionFormEvent.Back -> navController.closeScreen(entry)
                            // Form tetap di bawahnya supaya isiannya utuh saat kembali.
                            TransactionFormEvent.AddAssetClicked -> navController.navigate(Routes.ADD_ASSET)
                            // Lembar suara baru dibuka setelah izin mikrofon diberikan.
                            TransactionFormEvent.VoiceClicked -> voiceInput(event)
                            else -> {
                                viewModel.onEvent(event)
                                photoInput(event)
                                voiceInput(event)
                            }
                        }
                    },
                )
            }
        }
    }
}

/** Izin mikrofon dan perekam; perekam hanya hidup selama mendengarkan dan layar terlihat. */
@Composable
private fun rememberVoiceInput(
    viewModel: TransactionViewModel,
    state: TransactionFormUiState,
): (TransactionFormEvent) -> Unit {
    val context = LocalContext.current.applicationContext
    val recorder = remember(viewModel) {
        VoiceRecorder(
            context = context,
            onPartial = { viewModel.onEvent(TransactionFormEvent.VoicePartial(it)) },
            onFinished = { viewModel.onEvent(TransactionFormEvent.VoiceFinished(it)) },
            onFailed = { viewModel.onEvent(TransactionFormEvent.VoiceFailed(it)) },
        )
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onEvent(
            if (granted) TransactionFormEvent.VoiceClicked else TransactionFormEvent.InputUnavailable(MIC_DENIED),
        )
    }
    DisposableEffect(recorder) { onDispose { recorder.release() } }
    val listening = state.isListening && state.voiceError == null
    LifecycleStartEffect(recorder, listening, state.voiceAttempt) {
        if (listening) recorder.start()
        onStopOrDispose { recorder.release() }
    }
    return { event ->
        when (event) {
            TransactionFormEvent.VoiceClicked -> permission.launch(Manifest.permission.RECORD_AUDIO)
            TransactionFormEvent.VoiceStopClicked -> recorder.stop()
            else -> Unit
        }
    }
}

/** Izin, kamera, dan pemilih gambar untuk foto struk; hasilnya dikirim sebagai event. */
@Composable
private fun rememberPhotoInput(viewModel: TransactionViewModel): (TransactionFormEvent) -> Unit {
    // Aplikasi bisa dimatikan sistem saat kamera terbuka; path-nya harus selamat.
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val path = photoPath ?: return@rememberLauncherForActivityResult
        photoPath = null
        if (saved) viewModel.onEvent(TransactionFormEvent.ReceiptCaptured(path)) else viewModel.discardPhoto(path)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            viewModel.onEvent(TransactionFormEvent.InputUnavailable(CAMERA_DENIED))
            return@rememberLauncherForActivityResult
        }
        val (path, uri) = viewModel.newPhoto()
        photoPath = path
        try {
            takePicture.launch(uri)
        } catch (e: ActivityNotFoundException) {
            logFailure(e)
            photoPath = null
            viewModel.onEvent(TransactionFormEvent.InputUnavailable(CAMERA_MISSING))
        }
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onEvent(TransactionFormEvent.ReceiptPicked(uri))
    }
    return { event ->
        when (event) {
            TransactionFormEvent.TakePhotoClicked -> permission.launch(Manifest.permission.CAMERA)
            TransactionFormEvent.PickPhotoClicked ->
                pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            else -> Unit
        }
    }
}
