package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Lembar bawah untuk langkah 2 dan 3 semua alur: judul, tombol tutup, isi, dan satu tombol utama. */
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
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = modifier,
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
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(
                    start = RupiKuTokens.Space.Screen,
                    end = RupiKuTokens.Space.Screen,
                    top = RupiKuTokens.Space.Md,
                    bottom = RupiKuTokens.Space.Xxxl,
                ),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
                ) {
                    titleLeading?.invoke()
                    Text(title, style = RupiKuText.Title18, color = RupiKuColors.Ink)
                }
                CircleIconButton(
                    Icons.Rounded.Close, "Tutup", onClose,
                    size = RupiKuTokens.Size.CloseButton, containerColor = RupiKuColors.IconBg,
                )
            }
            content()
            if (primaryLabel != null) PrimaryButton(primaryLabel, onPrimary, enabled = primaryEnabled)
            secondary?.invoke(this)
        }
    }
}
