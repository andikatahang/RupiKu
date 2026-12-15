@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.nucleus.rupiku.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuTokens

object SharedTransitionKeys {
    const val WHITE_PANEL = "rupiku_white_panel"
}

const val SHARED_PANEL_DURATION_MS = 380

val SharedPanelBoundsTransform = BoundsTransform { _, _ ->
    tween(durationMillis = SHARED_PANEL_DURATION_MS, easing = FastOutSlowInEasing)
}

val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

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
 * Panel putih bersudut atas 32dp yang dapat bertransisi Shared Element antar-layar.
 * Latar putih memakai [SharedTransitionScope.sharedElement] agar tetap solid selama animasi,
 * sedangkan isinya memakai [SharedTransitionScope.sharedBounds] agar crossfade rapi di dalam batas panel.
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
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetShape = shape
    val sharedScope = LocalSharedTransitionScope.current
    val animatedScope = LocalAnimatedVisibilityScope.current
    val useShared = sharedKey != null && sharedScope != null && animatedScope != null
    val sizeModifier = if (fillHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()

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
                        .background(RupiKuColors.White),
                )
                Column(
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
                        .then(contentModifier),
                    verticalArrangement = verticalArrangement,
                    content = content,
                )
            }
        } else {
            Column(
                modifier = sizeModifier
                    .clip(sheetShape)
                    .background(RupiKuColors.White)
                    .then(contentModifier),
                verticalArrangement = verticalArrangement,
                content = content,
            )
        }
    }
}
