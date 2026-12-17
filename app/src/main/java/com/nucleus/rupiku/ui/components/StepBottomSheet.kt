package com.nucleus.rupiku.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

/** Menghapus dim bawaan window `dialog(...)` supaya hanya scrim [ModalBottomSheet] yang tampil. */
@Composable
fun ClearDialogWindowDim() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect {
        window?.setDimAmount(0f)
        window?.setBackgroundDrawableResource(android.R.color.transparent)
    }
}

/**
 * Lembar modal bawah untuk langkah 2 dan 3 semua alur: judul, tombol tutup, isi scrollable (maks 80% layar),
 * dan footer tombol aksi tetap terlihat.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    onPrimary: () -> Unit = {},
    secondary: (@Composable ColumnScope.() -> Unit)? = null,
    compact: Boolean = false,
    contentSpacing: Dp = if (compact) 10.dp else RupiKuTokens.Space.Lg,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val dismissWithAnimation: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onClose() }
    }

    val maxBodyHeight = (LocalConfiguration.current.screenHeightDp * 0.80f).dp - 16.dp
    val hasFooter = primaryLabel != null || secondary != null
    val headerVertical = 8.dp
    val handleTop = 10.dp

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = RupiKuTokens.Radius.Sheet, topEnd = RupiKuTokens.Radius.Sheet),
        containerColor = RupiKuColors.White,
        scrimColor = RupiKuColors.Scrim,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = handleTop)
                    .size(40.dp, 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(RupiKuColors.Disabled),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = maxBodyHeight)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ),
        ) {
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
                        Icons.Rounded.Close, "Tutup", dismissWithAnimation,
                        size = RupiKuTokens.Size.CloseButton,
                        containerColor = RupiKuColors.ErrorTint,
                        contentColor = RupiKuColors.Error,
                    )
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
                    if (primaryLabel != null) {
                        PrimaryButton(
                            text = primaryLabel,
                            onClick = onPrimary,
                            enabled = primaryEnabled,
                            morphOnClick = primaryMorphOnClick,
                        )
                    }
                    secondary?.invoke(this)
                }
            }
        }
    }
}
