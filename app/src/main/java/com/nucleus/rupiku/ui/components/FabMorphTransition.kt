package com.nucleus.rupiku.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.ui.theme.RupiKuColors
import kotlin.math.hypot
import kotlin.math.max

/** Durasi transisi Radial Bloom + Sheet Rise (Opsi 3) untuk tombol '+' kanan bawah → Catat Transaksi. */
const val FAB_MORPH_ENTER_MS = 640
const val FAB_MORPH_EXIT_MS = 520

private val FabBloomEnterEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val FabBloomExitEasing = CubicBezierEasing(0.32f, 0f, 0.18f, 1f)

/** Posisi pusat & radius tombol '+' pada koordinat root untuk titik asal animasi morph. */
@Immutable
data class FabMorphAnchor(
    val centerInRoot: Offset = Offset.Unspecified,
    val radiusPx: Float = 0f,
) {
    val isMeasured: Boolean get() = centerInRoot != Offset.Unspecified && radiusPx > 0f

    companion object {
        val Unspecified = FabMorphAnchor()
    }
}

val LocalFabMorphAnchor = compositionLocalOf { FabMorphAnchor.Unspecified }

/** Nilai animasi tambahan Opsi 3 (header, sheet putih, dan konten kategori yang terangkat halus). */
@Immutable
data class FabMorphMotion(
    val headerAlpha: Float = 1f,
    val headerTranslationY: Float = 0f,
    val sheetTranslationY: Float = 0f,
    val contentAlpha: Float = 1f,
    val contentScale: Float = 1f,
    val contentTranslationY: Float = 0f,
) {
    companion object {
        val Settled = FabMorphMotion()
    }
}

fun NavBackStackEntry.isAddingTransactionRoute(): Boolean =
    destination.route == Routes.TRANSACTION_FORM && arguments?.getLong("transactionId") == Routes.NO_ID

/** Menjaga layar Catat Transaksi tetap aktif penuh selama durasi Radial Bloom berlangsung. */
fun fabMorphEnter(): EnterTransition =
    fadeIn(tween(FAB_MORPH_ENTER_MS, easing = LinearEasing), initialAlpha = 0.999f)

fun fabMorphPopExit(): ExitTransition =
    fadeOut(tween(FAB_MORPH_EXIT_MS, easing = LinearEasing), targetAlpha = 0.999f)

/** Efek layar asal (Beranda/Aktivitas/Budget/Lainnya) mundur lembut saat tombol '+' memekar. */
fun fabMorphUnderlyingExit(): ExitTransition =
    scaleOut(tween(FAB_MORPH_ENTER_MS, easing = FabBloomEnterEasing), targetScale = 0.94f) +
        fadeOut(tween(FAB_MORPH_ENTER_MS, easing = FastOutSlowInEasing), targetAlpha = 0.78f)

fun fabMorphUnderlyingPopEnter(): EnterTransition =
    scaleIn(tween(FAB_MORPH_EXIT_MS, easing = FabBloomExitEasing), initialScale = 0.94f) +
        fadeIn(tween(FAB_MORPH_EXIT_MS, easing = FastOutSlowInEasing), initialAlpha = 0.78f)

/**
 * Kontainer morph Radial Bloom + Sheet Rise (Opsi 3) khusus saat membuka Catat Transaksi baru
 * dari tombol '+' kanan bawah. Mode ubah transaksi melewati kontainer ini tanpa efek tambahan.
 */
@Composable
fun FabRadialBloomContainer(
    animatedVisibilityScope: AnimatedVisibilityScope,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (FabMorphMotion) -> Unit,
) {
    if (!enabled) {
        Box(modifier.fillMaxSize()) { content(FabMorphMotion.Settled) }
        return
    }

    val transition = animatedVisibilityScope.transition
    val density = LocalDensity.current
    val anchor = LocalFabMorphAnchor.current
    var containerPosInRoot by remember { mutableStateOf(Offset.Zero) }

    val revealProgress by transition.animateFloat(
        transitionSpec = {
            if (EnterExitState.Visible isTransitioningTo EnterExitState.PostExit) {
                tween(durationMillis = FAB_MORPH_EXIT_MS, easing = FabBloomExitEasing)
            } else {
                tween(durationMillis = FAB_MORPH_ENTER_MS, easing = FabBloomEnterEasing)
            }
        },
        label = "fab_morph_reveal",
    ) { state -> if (state == EnterExitState.Visible) 1f else 0f }

    val veilAlpha by transition.animateFloat(
        transitionSpec = {
            if (EnterExitState.Visible isTransitioningTo EnterExitState.PostExit) {
                tween(durationMillis = 270, delayMillis = 160, easing = FastOutSlowInEasing)
            } else {
                tween(durationMillis = 320, delayMillis = 60, easing = FastOutSlowInEasing)
            }
        },
        label = "fab_morph_veil",
    ) { state -> if (state == EnterExitState.Visible) 0f else 1f }

    val plusRotation by transition.animateFloat(
        transitionSpec = {
            if (EnterExitState.Visible isTransitioningTo EnterExitState.PostExit) {
                tween(durationMillis = 260, delayMillis = 180, easing = FastOutSlowInEasing)
            } else {
                tween(durationMillis = 260, easing = FastOutSlowInEasing)
            }
        },
        label = "fab_morph_plus_rot",
    ) { state -> if (state == EnterExitState.Visible) 135f else 0f }

    val plusScale by transition.animateFloat(
        transitionSpec = {
            if (EnterExitState.Visible isTransitioningTo EnterExitState.PostExit) {
                tween(durationMillis = 260, delayMillis = 180, easing = FastOutSlowInEasing)
            } else {
                tween(durationMillis = 260, easing = FastOutSlowInEasing)
            }
        },
        label = "fab_morph_plus_scale",
    ) { state -> if (state == EnterExitState.Visible) 0.35f else 1f }

    val headerAlpha by transition.animateFloat(
        transitionSpec = {
            if (EnterExitState.Visible isTransitioningTo EnterExitState.PostExit) {
                tween(durationMillis = 180, easing = FastOutSlowInEasing)
            } else {
                tween(durationMillis = 340, delayMillis = 170, easing = FastOutSlowInEasing)
            }
        },
        label = "fab_morph_header_alpha",
    ) { state -> if (state == EnterExitState.Visible) 1f else 0f }

    val headerOffsetPx = with(density) { 12.dp.toPx() }
    val headerTranslationY by transition.animateFloat(
        transitionSpec = {
            if (EnterExitState.Visible isTransitioningTo EnterExitState.PostExit) {
                tween(durationMillis = 220, easing = FastOutSlowInEasing)
            } else {
                tween(durationMillis = 400, delayMillis = 130, easing = FabBloomEnterEasing)
            }
        },
        label = "fab_morph_header_y",
    ) { state -> if (state == EnterExitState.Visible) 0f else headerOffsetPx }

    val sheetOffsetPx = with(density) { 42.dp.toPx() }
    val sheetTranslationY by transition.animateFloat(
        transitionSpec = {
            if (EnterExitState.Visible isTransitioningTo EnterExitState.PostExit) {
                tween(durationMillis = 380, easing = FabBloomExitEasing)
            } else {
                tween(durationMillis = 580, delayMillis = 70, easing = FabBloomEnterEasing)
            }
        },
        label = "fab_morph_sheet_y",
    ) { state -> if (state == EnterExitState.Visible) 0f else sheetOffsetPx }

    val contentAlpha by transition.animateFloat(
        transitionSpec = {
            if (EnterExitState.Visible isTransitioningTo EnterExitState.PostExit) {
                tween(durationMillis = 170, easing = FastOutSlowInEasing)
            } else {
                tween(durationMillis = 340, delayMillis = 190, easing = FastOutSlowInEasing)
            }
        },
        label = "fab_morph_content_alpha",
    ) { state -> if (state == EnterExitState.Visible) 1f else 0f }

    val contentScale by transition.animateFloat(
        transitionSpec = {
            if (EnterExitState.Visible isTransitioningTo EnterExitState.PostExit) {
                tween(durationMillis = 300, easing = FabBloomExitEasing)
            } else {
                tween(durationMillis = 480, delayMillis = 140, easing = FabBloomEnterEasing)
            }
        },
        label = "fab_morph_content_scale",
    ) { state -> if (state == EnterExitState.Visible) 1f else 0.95f }

    val contentOffsetPx = with(density) { 18.dp.toPx() }
    val contentTranslationY by transition.animateFloat(
        transitionSpec = {
            if (EnterExitState.Visible isTransitioningTo EnterExitState.PostExit) {
                tween(durationMillis = 260, easing = FabBloomExitEasing)
            } else {
                tween(durationMillis = 480, delayMillis = 140, easing = FabBloomEnterEasing)
            }
        },
        label = "fab_morph_content_y",
    ) { state -> if (state == EnterExitState.Visible) 0f else contentOffsetPx }

    val defaultOffsetFromBottomEnd = with(density) { Offset(45.dp.toPx(), 41.dp.toPx()) }
    val defaultRadiusPx = with(density) { 29.dp.toPx() }

    val motion = FabMorphMotion(
        headerAlpha = headerAlpha,
        headerTranslationY = headerTranslationY,
        sheetTranslationY = sheetTranslationY,
        contentAlpha = contentAlpha,
        contentScale = contentScale,
        contentTranslationY = contentTranslationY,
    )

    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { coords -> containerPosInRoot = coords.positionInRoot() }
            .clip(
                CircularRevealShape(
                    progress = revealProgress,
                    anchor = anchor,
                    containerPosInRoot = containerPosInRoot,
                    fallbackOffsetFromBottomEnd = defaultOffsetFromBottomEnd,
                    fallbackRadiusPx = defaultRadiusPx,
                ),
            ),
    ) {
        content(motion)
        if (veilAlpha > 0.005f) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(color = RupiKuColors.Ink.copy(alpha = veilAlpha))
                val center = resolveLocalCenter(
                    size = size,
                    anchor = anchor,
                    containerPosInRoot = containerPosInRoot,
                    fallbackOffsetFromBottomEnd = defaultOffsetFromBottomEnd,
                )
                val plusAlpha = (veilAlpha * 1.15f).coerceIn(0f, 1f)
                val iconHalf = (7.dp.toPx() * plusScale).coerceAtLeast(1f)
                val strokeWidth = (2.4.dp.toPx() * plusScale).coerceAtLeast(1f)
                rotate(degrees = plusRotation, pivot = center) {
                    drawLine(
                        color = RupiKuColors.White.copy(alpha = plusAlpha),
                        start = Offset(center.x, center.y - iconHalf),
                        end = Offset(center.x, center.y + iconHalf),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = RupiKuColors.White.copy(alpha = plusAlpha),
                        start = Offset(center.x - iconHalf, center.y),
                        end = Offset(center.x + iconHalf, center.y),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

private fun resolveLocalCenter(
    size: Size,
    anchor: FabMorphAnchor,
    containerPosInRoot: Offset,
    fallbackOffsetFromBottomEnd: Offset,
): Offset = if (anchor.isMeasured) {
    anchor.centerInRoot - containerPosInRoot
} else {
    Offset(
        x = (size.width - fallbackOffsetFromBottomEnd.x).coerceIn(0f, size.width),
        y = (size.height - fallbackOffsetFromBottomEnd.y).coerceIn(0f, size.height),
    )
}

private class CircularRevealShape(
    private val progress: Float,
    private val anchor: FabMorphAnchor,
    private val containerPosInRoot: Offset,
    private val fallbackOffsetFromBottomEnd: Offset,
    private val fallbackRadiusPx: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped >= 0.999f) return Outline.Rectangle(Rect(Offset.Zero, size))

        val center = resolveLocalCenter(size, anchor, containerPosInRoot, fallbackOffsetFromBottomEnd)
        val startRadius = if (anchor.isMeasured) anchor.radiusPx else fallbackRadiusPx
        val dx = max(center.x, size.width - center.x)
        val dy = max(center.y, size.height - center.y)
        val endRadius = hypot(dx, dy) + 24f
        val radius = startRadius + (endRadius - startRadius) * clamped

        val path = Path().apply {
            addOval(Rect(center = center, radius = radius))
        }
        return Outline.Generic(path)
    }
}
