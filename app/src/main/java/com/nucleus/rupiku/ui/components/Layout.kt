package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Pola semua layar: header di atas latar gelap, lalu lembar putih bersudut 32 yang mengisi sisa layar. */
@Composable
fun HeaderSheetLayout(
    header: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    sheetPadding: PaddingValues = PaddingValues(
        start = RupiKuTokens.Space.Screen,
        end = RupiKuTokens.Space.Screen,
        top = RupiKuTokens.Space.Xxl,
    ),
    sheet: @Composable ColumnScope.() -> Unit,
) {
    RupiKuBackground(modifier) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.statusBarsPadding().padding(
                    start = RupiKuTokens.Space.Screen,
                    end = RupiKuTokens.Space.Screen,
                    top = RupiKuTokens.Space.Lg,
                ),
                content = header,
            )
            Spacer(Modifier.height(RupiKuTokens.Space.Xxl))
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = RupiKuTokens.Radius.Sheet, topEnd = RupiKuTokens.Radius.Sheet))
                    .background(RupiKuColors.White)
                    .padding(sheetPadding),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
                content = sheet,
            )
        }
    }
}

@Composable
fun TopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        if (onBack != null) CircleIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", onBack)
        Text(
            title,
            style = RupiKuText.Title18,
            color = RupiKuColors.Ink,
            textAlign = if (onBack != null) TextAlign.Center else null,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        // Keeps a centered title centered when no action is supplied.
        if (onBack != null && actions == null) Spacer(Modifier.size(RupiKuTokens.Size.IconButton))
        actions?.invoke(this)
    }
}
