package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Pola semua layar: header di atas latar gelap, lalu lembar putih bersudut 32 yang mengisi sisa layar. */
@Composable
fun HeaderSheetLayout(
    header: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    headerModifier: Modifier = Modifier,
    headerBottomSpacing: Dp = RupiKuTokens.Space.Xxl,
    sheetModifier: Modifier = Modifier,
    sheetPadding: PaddingValues = PaddingValues(0.dp),
    sheetColor: Color = RupiKuColors.White,
    sharedSheetKey: String? = SharedTransitionKeys.WHITE_PANEL,
    sheet: @Composable ColumnScope.() -> Unit,
) {
    RupiKuBackground(modifier) {
        Column(Modifier.fillMaxSize()) {
            Column(
                headerModifier
                    .statusBarsPadding()
                    .padding(
                        start = RupiKuTokens.Space.Screen,
                        end = RupiKuTokens.Space.Screen,
                        top = RupiKuTokens.Space.Lg,
                    ),
                content = header,
            )
            Spacer(Modifier.height(headerBottomSpacing))
            WhiteSheetPanel(
                sharedKey = sharedSheetKey,
                modifier = sheetModifier.weight(1f).fillMaxWidth(),
                fillHeight = true,
                contentModifier = Modifier.padding(sheetPadding),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
                containerColor = sheetColor,
                topFadeHeight = 28.dp,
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
        if (onBack != null) HeaderBackButton(onClick = onBack)
        Text(
            title,
            style = RupiKuText.Title18,
            color = RupiKuColors.HeaderText,
            textAlign = if (onBack != null) TextAlign.Center else null,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        // Keeps a centered title centered when no action is supplied.
        if (onBack != null && actions == null) Spacer(Modifier.size(RupiKuTokens.Size.IconButton))
        actions?.invoke(this)
    }
}

/** Tombol ikon di header atas tanpa latar belakang putih, selaras dengan judul header. */
@Composable
fun HeaderIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 28.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(RupiKuTokens.Size.IconButton)
            .squishyPress(interactionSource, isCircle = true)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = RupiKuColors.HeaderText,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Tombol kembali di kiri atas header tanpa latar belakang putih, dengan ikon sedikit lebih besar. */
@Composable
fun HeaderBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Kembali",
) = HeaderIconButton(
    icon = Icons.AutoMirrored.Rounded.ArrowBack,
    contentDescription = contentDescription,
    onClick = onClick,
    modifier = modifier,
)
