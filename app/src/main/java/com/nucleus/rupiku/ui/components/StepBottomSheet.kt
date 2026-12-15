package com.nucleus.rupiku.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlinx.coroutines.launch

/** Melacak tumpukan pop-up sheet yang sedang aktif untuk efek transisi card stack. */
@Stable
class SheetStackState {
    private var nextId = 0
    private val activeIds = mutableStateListOf<Int>()

    val depth: Int get() = activeIds.size

    fun allocateId(): Int = ++nextId

    fun setActive(id: Int, active: Boolean) {
        if (active) {
            if (id !in activeIds) activeIds.add(id)
        } else {
            activeIds.remove(id)
        }
    }

    /** Jumlah sheet aktif yang menumpuk di atas sheet [id]. */
    fun depthAbove(id: Int): Int {
        val index = activeIds.indexOf(id)
        return if (index < 0) 0 else (activeIds.lastIndex - index).coerceAtLeast(0)
    }
}

val LocalSheetStack = staticCompositionLocalOf<SheetStackState?> { null }

private val CardStackFloatSpec = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

private val CardStackDpSpec = spring<Dp>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

/**
 * Pembungkus layar root yang memberi efek card stack (mengecil, membulat, mundur ke belakang)
 * setiap kali [StepBottomSheet] muncul menimpa layar di bawahnya.
 */
@Composable
fun CardStackHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val stack = remember { SheetStackState() }
    val depth = stack.depth
    val targetScale = when {
        depth >= 2 -> 0.89f
        depth == 1 -> 0.93f
        else -> 1f
    }
    val targetOffsetY = when {
        depth >= 2 -> 8.dp
        depth == 1 -> 14.dp
        else -> 0.dp
    }
    val targetRadius = if (depth > 0) 24.dp else 0.dp
    val targetDim = when {
        depth >= 2 -> 0.24f
        depth == 1 -> 0.14f
        else -> 0f
    }

    val scale by animateFloatAsState(targetScale, CardStackFloatSpec, label = "card_stack_scale")
    val offsetY by animateDpAsState(targetOffsetY, CardStackDpSpec, label = "card_stack_offset_y")
    val radius by animateDpAsState(targetRadius, CardStackDpSpec, label = "card_stack_radius")
    val dimAlpha by animateFloatAsState(targetDim, CardStackFloatSpec, label = "card_stack_dim")

    CompositionLocalProvider(LocalSheetStack provides stack) {
        Box(modifier.fillMaxSize().background(Color.Black)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationY = offsetY.toPx()
                        shape = RoundedCornerShape(radius)
                        clip = radius > 0.dp
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    },
            ) {
                content()
                if (dimAlpha > 0.001f) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dimAlpha)))
                }
            }
        }
    }
}

/**
 * Lembar bawah untuk langkah 2 dan 3 semua alur: judul, tombol tutup, isi scrollable (maks 80% layar),
 * footer tombol aksi tetap terlihat, dan transisi card stack saat muncul menimpa layar/sheet di bawahnya.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StepBottomSheet(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    titleLeading: (@Composable () -> Unit)? = null,
    primaryLabel: String? = null,
    primaryEnabled: Boolean = true,
    onPrimary: () -> Unit = {},
    secondary: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val stack = LocalSheetStack.current
    val sheetId = remember(stack) { stack?.allocateId() ?: 0 }

    val isHiding by remember(sheetState) {
        derivedStateOf {
            sheetState.targetValue == SheetValue.Hidden && sheetState.currentValue != SheetValue.Hidden
        }
    }
    LaunchedEffect(stack, sheetId, isHiding) {
        stack?.setActive(sheetId, !isHiding)
    }
    DisposableEffect(stack, sheetId) {
        onDispose { stack?.setActive(sheetId, false) }
    }

    val depthAbove = stack?.depthAbove(sheetId) ?: 0
    val nestedScale by animateFloatAsState(
        targetValue = if (depthAbove > 0) 0.94f else 1f,
        animationSpec = CardStackFloatSpec,
        label = "nested_sheet_scale",
    )
    val nestedShiftY by animateDpAsState(
        targetValue = if (depthAbove > 0) (-14).dp else 0.dp,
        animationSpec = CardStackDpSpec,
        label = "nested_sheet_shift_y",
    )

    val dismissWithAnimation: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onClose() }
    }

    val maxBodyHeight = (LocalConfiguration.current.screenHeightDp * 0.80f).dp - 16.dp
    val hasFooter = primaryLabel != null || secondary != null

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        modifier = modifier.graphicsLayer {
            scaleX = nestedScale
            scaleY = nestedScale
            translationY = nestedShiftY.toPx()
            transformOrigin = TransformOrigin(0.5f, 0f)
        },
        shape = RoundedCornerShape(topStart = RupiKuTokens.Radius.Sheet, topEnd = RupiKuTokens.Radius.Sheet),
        containerColor = RupiKuColors.White,
        scrimColor = RupiKuColors.Scrim,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = RupiKuTokens.Space.Md)
                    .size(40.dp, 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(RupiKuColors.Disabled),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = maxBodyHeight),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = RupiKuTokens.Space.Screen,
                        end = RupiKuTokens.Space.Screen,
                        top = RupiKuTokens.Space.Md,
                        bottom = RupiKuTokens.Space.Md,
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
                CircleIconButton(
                    Icons.Rounded.Close, "Tutup", dismissWithAnimation,
                    size = RupiKuTokens.Size.CloseButton, containerColor = RupiKuColors.IconBg,
                )
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = RupiKuTokens.Space.Screen)
                    .then(if (!hasFooter) Modifier.navigationBarsPadding() else Modifier),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
            ) {
                content()
                if (!hasFooter) Spacer(Modifier.height(RupiKuTokens.Space.Lg))
            }

            if (hasFooter) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(
                            start = RupiKuTokens.Space.Screen,
                            end = RupiKuTokens.Space.Screen,
                            top = RupiKuTokens.Space.Md,
                            bottom = RupiKuTokens.Space.Lg,
                        ),
                    verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
                ) {
                    if (primaryLabel != null) PrimaryButton(primaryLabel, onPrimary, enabled = primaryEnabled)
                    secondary?.invoke(this)
                }
            }
        }
    }
}
