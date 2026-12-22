package com.nucleus.rupiku.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlinx.coroutines.launch

/** Properti dialog transparan untuk route yang tampil sebagai [StepBottomSheet] menimpa layar sebelumnya. */
val ModalRouteDialogProperties = DialogProperties(
    usePlatformDefaultWidth = false,
    decorFitsSystemWindows = false,
)

/** Menghapus dim dan animasi fade bawaan window `Dialog` supaya hanya transisi [StepBottomSheet] yang tampil. */
@Composable
fun ClearDialogWindowDim() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect {
        window?.setDimAmount(0f)
        window?.setWindowAnimations(0)
        window?.setBackgroundDrawableResource(android.R.color.transparent)
    }
}

/**
 * Helper dari dalam [StepBottomSheet] untuk menjalankan animasi keluar Ease-Out (320ms, solid)
 * terlebih dahulu sebelum mengeksekusi aksi yang menutup pop-up.
 */
val LocalSheetDismiss = compositionLocalOf<(() -> Unit) -> Unit> { { it() } }

private const val SHEET_ENTER_MS = 360
private const val SHEET_EXIT_MS = 320
private val SheetEaseIn = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
private val SheetEaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val ScrimEaseIn = CubicBezierEasing(0.42f, 0f, 1f, 1f)
private val ScrimEaseOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)

/**
 * Lembar pop-up modal dari bawah seragam untuk seluruh aplikasi (Opsi 1: Crisp Ease-In / Ease-Out Slide).
 * Panel putih selalu solid 100% (tidak memudar) saat meluncur naik (Ease-In 360ms) maupun turun (Ease-Out 320ms).
 */
@Composable
fun StepBottomSheet(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    titleLeading: (@Composable () -> Unit)? = null,
    titleActions: (@Composable RowScope.() -> Unit)? = null,
    primaryLabel: String? = null,
    primaryEnabled: Boolean = true,
    primaryMorphOnClick: Boolean = false,
    primaryMorphStatus: SaveMorphStatus? = null,
    onPrimaryMorphErrorSettled: () -> Unit = {},
    dismissOnPrimary: Boolean = true,
    onPrimary: () -> Unit = {},
    secondary: (@Composable ColumnScope.() -> Unit)? = null,
    compact: Boolean = false,
    contentSpacing: Dp = if (compact) 10.dp else RupiKuTokens.Space.Lg,
    /** Pesan gagal di atas tombol utama; snackbar layar tertutup oleh window `Dialog`. */
    message: String? = null,
    /** Dipanggil setelah simpan sukses dan lembar selesai turun; pemanggil harus membuang lembarnya. */
    onPrimaryMorphSuccessSettled: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val latestOnClose by rememberUpdatedState(onClose)
    val latestOnPrimary by rememberUpdatedState(onPrimary)
    val latestOnSuccessSettled by rememberUpdatedState(onPrimaryMorphSuccessSettled)
    // Selama proses simpan lembar tidak bisa ditutup.
    val isLocked by rememberUpdatedState(
        primaryMorphStatus == SaveMorphStatus.LOADING || primaryMorphStatus == SaveMorphStatus.SUCCESS,
    )

    val slideProgress = remember { Animatable(0f) }
    val scrimProgress = remember { Animatable(0f) }
    val dragOffsetPx = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    val dismissThresholdPx = with(density) { 88.dp.toPx() }
    val fallbackHeightPx = with(density) { (LocalConfiguration.current.screenHeightDp * 0.85f).dp.toPx() }
    val maxBodyHeight = (LocalConfiguration.current.screenHeightDp * 0.80f).dp
    val sheetShape = RoundedCornerShape(topStart = RupiKuTokens.Radius.Sheet, topEnd = RupiKuTokens.Radius.Sheet)
    val hasFooter = primaryLabel != null || secondary != null
    val headerVertical = 8.dp
    val handleTop = 10.dp

    LaunchedEffect(Unit) {
        launch {
            scrimProgress.animateTo(1f, tween(durationMillis = 340, easing = ScrimEaseIn))
        }
        slideProgress.animateTo(1f, tween(durationMillis = SHEET_ENTER_MS, easing = SheetEaseIn))
    }

    fun dismissWith(afterDismiss: () -> Unit) {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            launch {
                scrimProgress.animateTo(0f, tween(durationMillis = SHEET_EXIT_MS, easing = ScrimEaseOut))
            }
            slideProgress.animateTo(0f, tween(durationMillis = SHEET_EXIT_MS, easing = SheetEaseOut))
            afterDismiss()
        }
    }

    fun requestDismiss(action: () -> Unit) {
        if (!isLocked) dismissWith(action)
    }

    Dialog(
        onDismissRequest = { requestDismiss { latestOnClose() } },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
        ClearDialogWindowDim()
        CompositionLocalProvider(LocalSheetDismiss provides { action -> requestDismiss(action) }) {
            Box(Modifier.fillMaxSize()) {
                // Scrim gelap lembut
                val scrimInteraction = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(RupiKuColors.Scrim.copy(alpha = RupiKuColors.Scrim.alpha * scrimProgress.value))
                        .clickable(
                            interactionSource = scrimInteraction,
                            indication = null,
                            onClick = { requestDismiss { latestOnClose() } },
                        ),
                )

                // Panel putih solid 100% (tidak memudar saat masuk maupun keluar)
                val panelInteraction = remember { MutableInteractionSource() }
                Column(
                    modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .imePadding()
                        .onSizeChanged { sheetHeightPx = it.height.toFloat() }
                        .graphicsLayer {
                            val h = if (sheetHeightPx > 0f) sheetHeightPx else fallbackHeightPx
                            translationY = ((1f - slideProgress.value) * h + dragOffsetPx.value).coerceAtLeast(0f)
                        }
                        .clip(sheetShape)
                        .background(RupiKuColors.White)
                        .clickable(interactionSource = panelInteraction, indication = null, onClick = {})
                        .heightIn(max = maxBodyHeight)
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        ),
                ) {
                    // Area drag handle + header mendukung tarik ke bawah untuk menutup
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onVerticalDrag = { _, dragAmount ->
                                        if (!isDismissing) {
                                            val next = (dragOffsetPx.value + dragAmount).coerceAtLeast(0f)
                                            scope.launch { dragOffsetPx.snapTo(next) }
                                        }
                                    },
                                    onDragEnd = {
                                        if (!isDismissing) {
                                            if (dragOffsetPx.value >= dismissThresholdPx && !isLocked) {
                                                requestDismiss { latestOnClose() }
                                            } else {
                                                scope.launch {
                                                    dragOffsetPx.animateTo(
                                                        0f,
                                                        spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        if (!isDismissing) {
                                            scope.launch { dragOffsetPx.animateTo(0f, tween(180)) }
                                        }
                                    },
                                )
                            },
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = handleTop, bottom = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .size(40.dp, 4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(RupiKuColors.Disabled),
                            )
                        }

                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = RupiKuTokens.Space.Screen,
                                    end = RupiKuTokens.Space.Screen,
                                    top = headerVertical,
                                    bottom = headerVertical,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
                            ) {
                                titleLeading?.invoke()
                                Text(title, style = RupiKuText.Title18, color = RupiKuColors.Ink)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs),
                            ) {
                                titleActions?.invoke(this)
                                CircleIconButton(
                                    Icons.Rounded.Close,
                                    "Tutup",
                                    { requestDismiss { latestOnClose() } },
                                    size = RupiKuTokens.Size.CloseButton,
                                    containerColor = RupiKuColors.ErrorTint,
                                    contentColor = RupiKuColors.Error,
                                )
                            }
                        }
                    }

                    Column(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = RupiKuTokens.Space.Screen)
                            .then(if (!hasFooter) Modifier.navigationBarsPadding() else Modifier),
                        verticalArrangement = Arrangement.spacedBy(contentSpacing),
                    ) {
                        content()
                        if (!hasFooter) Spacer(Modifier.height(if (compact) RupiKuTokens.Space.Md else RupiKuTokens.Space.Lg))
                    }

                    if (hasFooter) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(
                                    start = RupiKuTokens.Space.Screen,
                                    end = RupiKuTokens.Space.Screen,
                                    top = if (compact) RupiKuTokens.Space.Sm else RupiKuTokens.Space.Md,
                                    bottom = if (compact) RupiKuTokens.Space.Md else RupiKuTokens.Space.Lg,
                                ),
                            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
                        ) {
                            if (message != null) {
                                NoticeBox(
                                    message,
                                    Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                                    color = RupiKuColors.Error,
                                )
                            }
                            if (primaryLabel != null) {
                                PrimaryButton(
                                    text = primaryLabel,
                                    onClick = onClick@{
                                        // Simpan tidak boleh jalan setelah lembar mulai menutup: saveStatus akan macet.
                                        if (isDismissing) return@onClick
                                        if (dismissOnPrimary && primaryMorphStatus == null) {
                                            dismissWith { latestOnPrimary() }
                                        } else {
                                            latestOnPrimary()
                                        }
                                    },
                                    enabled = primaryEnabled,
                                    morphOnClick = primaryMorphOnClick,
                                    morphStatus = primaryMorphStatus,
                                    onMorphErrorSettled = onPrimaryMorphErrorSettled,
                                    onMorphSuccessSettled = { dismissWith { latestOnSuccessSettled() } },
                                )
                            }
                            secondary?.invoke(this)
                        }
                    }
                }
            }
        }
    }
}
