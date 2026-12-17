@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.nucleus.rupiku.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuTokens

object SharedTransitionKeys {
    const val WHITE_PANEL = "rupiku_white_panel"
    const val INTRO_CARD_YELLOW = "rupiku_intro_card_yellow"
    const val INTRO_CARD_BLUE = "rupiku_intro_card_blue"
    const val INTRO_CARD_NAVY = "rupiku_intro_card_navy"
}

const val SHARED_PANEL_DURATION_MS = 380
const val INTRO_SHARED_DURATION_MS = 640

val SharedPanelBoundsTransform = BoundsTransform { _, _ ->
    tween(durationMillis = SHARED_PANEL_DURATION_MS, easing = FastOutSlowInEasing)
}

val IntroCardBoundsTransform = BoundsTransform { _, _ ->
    tween(durationMillis = INTRO_SHARED_DURATION_MS, easing = FastOutSlowInEasing)
}

/** Transisi Soft Scale Zoom-In (Opsi 2) untuk membuka layar detail bajet dan detail transaksi. */
fun detailZoomEnter(): EnterTransition =
    scaleIn(tween(320, easing = FastOutSlowInEasing), initialScale = 0.90f) + fadeIn(tween(260))

fun detailZoomPopExit(): ExitTransition =
    scaleOut(tween(280, easing = FastOutSlowInEasing), targetScale = 0.90f) + fadeOut(tween(220))

fun listZoomOutExit(): ExitTransition =
    scaleOut(tween(300, easing = FastOutSlowInEasing), targetScale = 0.95f) + fadeOut(tween(240))

fun listZoomInPopEnter(): EnterTransition =
    scaleIn(tween(300, easing = FastOutSlowInEasing), initialScale = 0.95f) + fadeIn(tween(240))

val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }
val LocalIntroVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

@Composable
fun ProvideAnimatedVisibilityScope(
    animatedVisibilityScope: AnimatedVisibilityScope,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalAnimatedVisibilityScope provides animatedVisibilityScope,
        content = content,
    )
}

/**
 * Panel putih bersudut atas 32dp yang dapat bertransisi Shared Element antar-layar,
 * dilengkapi gradasi fade lembut di tepi atas agar konten yang di-scroll tidak terpotong tajam.
 */
@Composable
fun WhiteSheetPanel(
    sharedKey: String?,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = true,
    shape: Shape = RoundedCornerShape(
        topStart = RupiKuTokens.Radius.Sheet,
        topEnd = RupiKuTokens.Radius.Sheet,
    ),
    contentModifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
    containerColor: Color = RupiKuColors.White,
    topFadeHeight: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetShape = shape
    val sharedScope = LocalSharedTransitionScope.current
    val animatedScope = LocalAnimatedVisibilityScope.current
    val useShared = sharedKey != null && sharedScope != null && animatedScope != null
    val sizeModifier = if (fillHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
    val panelOriginMs = remember { SystemClock.uptimeMillis() }

    CompositionLocalProvider(LocalRevealOriginMs provides panelOriginMs) {
        Box(modifier = modifier) {
        if (useShared) {
            with(sharedScope) {
                Box(
                    Modifier
                        .matchParentSize()
                        .sharedElement(
                            sharedContentState = rememberSharedContentState(key = "${sharedKey}_bg"),
                            animatedVisibilityScope = animatedScope,
                            boundsTransform = SharedPanelBoundsTransform,
                            clipInOverlayDuringTransition = OverlayClip(sheetShape),
                            zIndexInOverlay = 0f,
                        )
                        .clip(sheetShape)
                        .background(containerColor),
                )
                Box(
                    modifier = sizeModifier
                        .sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "${sharedKey}_content"),
                            animatedVisibilityScope = animatedScope,
                            enter = fadeIn(tween(durationMillis = SHARED_PANEL_DURATION_MS)),
                            exit = fadeOut(tween(durationMillis = SHARED_PANEL_DURATION_MS / 2)),
                            boundsTransform = SharedPanelBoundsTransform,
                            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                            clipInOverlayDuringTransition = OverlayClip(sheetShape),
                            zIndexInOverlay = 1f,
                        )
                        .clip(sheetShape),
                ) {
                    Column(
                        modifier = sizeModifier.then(contentModifier),
                        verticalArrangement = verticalArrangement,
                        content = content,
                    )
                    if (topFadeHeight > 0.dp) {
                        SheetTopFade(topFadeHeight, containerColor, Modifier.align(Alignment.TopCenter))
                    }
                }
            }
        } else {
            Box(
                modifier = sizeModifier
                    .clip(sheetShape)
                    .background(containerColor),
            ) {
                Column(
                    modifier = sizeModifier.then(contentModifier),
                    verticalArrangement = verticalArrangement,
                    content = content,
                )
                if (topFadeHeight > 0.dp) {
                    SheetTopFade(topFadeHeight, containerColor, Modifier.align(Alignment.TopCenter))
                }
            }
        }
        }
    }
}

@Composable
private fun SheetTopFade(height: Dp, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.verticalGradient(
                    0f to color,
                    0.35f to color.copy(alpha = 0.88f),
                    1f to Color.Transparent,
                ),
            ),
    )
}
