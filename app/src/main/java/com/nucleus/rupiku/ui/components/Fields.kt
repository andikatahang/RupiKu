package com.nucleus.rupiku.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/**
 * Satu referensi gaya TextField & SelectField untuk seluruh aplikasi RupiKu:
 * bentuk Full Pill (kapsul penuh) + warna Crisp Minimal Outline (putih, border abu lembut → Ink saat fokus).
 */
object RupiKuFieldDefaults {
    val Shape: Shape = CircleShape
    val Height: Dp = 50.dp
    val HorizontalPadding: Dp = 18.dp
    val UnfocusedBorderWidth: Dp = 1.2.dp
    val FocusedBorderWidth: Dp = 1.6.dp
    val ErrorBorderWidth: Dp = 1.5.dp
    val ContainerColor: Color get() = RupiKuColors.White
    val ErrorContainerColor: Color get() = RupiKuColors.ErrorTint
    val UnfocusedBorderColor: Color get() = RupiKuColors.Disabled
    val FocusedBorderColor: Color get() = RupiKuColors.Ink
    val ErrorBorderColor: Color get() = RupiKuColors.Error
}

/** Modifier kontainer input bersama yang menangani warna latar, border, dan transisi fokus/error secara konsisten. */
fun Modifier.rupikuFieldContainer(
    focused: Boolean,
    isError: Boolean = false,
    shape: Shape = RupiKuFieldDefaults.Shape,
): Modifier = composed {
    val bgColor by animateColorAsState(
        targetValue = if (isError) RupiKuFieldDefaults.ErrorContainerColor else RupiKuFieldDefaults.ContainerColor,
        animationSpec = tween(160),
        label = "field_bg_color",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> RupiKuFieldDefaults.ErrorBorderColor
            focused -> RupiKuFieldDefaults.FocusedBorderColor
            else -> RupiKuFieldDefaults.UnfocusedBorderColor
        },
        animationSpec = tween(160),
        label = "field_border_color",
    )
    val borderWidth by animateDpAsState(
        targetValue = when {
            isError -> RupiKuFieldDefaults.ErrorBorderWidth
            focused -> RupiKuFieldDefaults.FocusedBorderWidth
            else -> RupiKuFieldDefaults.UnfocusedBorderWidth
        },
        animationSpec = tween(160),
        label = "field_border_width",
    )
    this
        .clip(shape)
        .background(bgColor, shape)
        .border(borderWidth, borderColor, shape)
}

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink, modifier = modifier)
}

@Composable
fun RupiKuTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    trailingIcon: ImageVector? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    isError: Boolean = false,
    cursorAtEnd: Boolean = false,
    height: Dp = RupiKuFieldDefaults.Height,
) {
    var focused by remember { mutableStateOf(false) }
    val iconTint by animateColorAsState(
        targetValue = when {
            isError -> RupiKuColors.Error
            focused -> RupiKuColors.Ink
            else -> RupiKuColors.Secondary
        },
        animationSpec = tween(160),
        label = "field_icon_tint",
    )
    val decoration: @Composable (@Composable () -> Unit) -> Unit = { inner ->
        Row(
            Modifier
                .fillMaxWidth()
                .height(height)
                .rupikuFieldContainer(focused = focused, isError = isError)
                .padding(horizontal = RupiKuFieldDefaults.HorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(placeholder, style = RupiKuText.Body15, color = RupiKuColors.Placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis)
                inner()
            }
            if (trailingIcon != null) {
                Icon(trailingIcon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
            }
        }
    }
    val textStyle = RupiKuText.Body15.copy(color = RupiKuColors.Ink)
    val cursor = SolidColor(RupiKuColors.Ink)
    val fieldModifier = modifier
        .fillMaxWidth()
        .onFocusChanged { focused = it.isFocused }

    if (cursorAtEnd) {
        // Teks yang diformat ulang (Rp1.000) membuat kursor melompat; kunci di akhir.
        BasicTextField(
            value = TextFieldValue(value, TextRange(value.length)),
            onValueChange = { onValueChange(it.text) },
            singleLine = true, textStyle = textStyle, cursorBrush = cursor,
            keyboardOptions = keyboardOptions, modifier = fieldModifier,
            decorationBox = { decoration(it) },
        )
    } else {
        BasicTextField(
            value = value, onValueChange = onValueChange,
            singleLine = true, textStyle = textStyle, cursorBrush = cursor,
            keyboardOptions = keyboardOptions, modifier = fieldModifier,
            decorationBox = { decoration(it) },
        )
    }
}

/** Field yang dibuka dengan ketukan (dropdown kantong, tanggal, kategori), memakai gaya bersama [RupiKuFieldDefaults]. */
@Composable
fun SelectField(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailingIcon: ImageVector = Icons.Rounded.ExpandMore,
    isError: Boolean = false,
    height: Dp = RupiKuFieldDefaults.Height,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(height)
            .squishyClickable(onClick = onClick)
            .rupikuFieldContainer(focused = false, isError = isError)
            .padding(horizontal = RupiKuFieldDefaults.HorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        leading?.invoke()
        Text(text, style = RupiKuText.Body15, color = RupiKuColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (supporting != null) Text(supporting, style = RupiKuText.Body15, color = RupiKuColors.Secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(Modifier.weight(1f))
        Icon(
            trailingIcon,
            contentDescription = null,
            tint = if (isError) RupiKuColors.Error else RupiKuColors.Secondary,
            modifier = Modifier.size(19.dp),
        )
    }
}
