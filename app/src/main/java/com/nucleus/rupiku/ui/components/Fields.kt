package com.nucleus.rupiku.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val FieldShape = RoundedCornerShape(RupiKuTokens.Radius.Md)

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
    height: Dp = RupiKuTokens.Size.Control,
) {
    val decoration: @Composable (@Composable () -> Unit) -> Unit = { inner ->
        Row(
            Modifier
                .fillMaxWidth()
                .height(height)
                .background(RupiKuColors.White, FieldShape)
                .border(1.5.dp, if (isError) RupiKuColors.Error else RupiKuColors.Ink, FieldShape)
                .padding(horizontal = RupiKuTokens.Space.Lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(placeholder, style = RupiKuText.Body15, color = RupiKuColors.Placeholder)
                inner()
            }
            if (trailingIcon != null) Icon(trailingIcon, contentDescription = null, tint = RupiKuColors.Ink, modifier = Modifier.size(20.dp))
        }
    }
    val textStyle = RupiKuText.Body15.copy(color = RupiKuColors.Ink)
    val cursor = SolidColor(RupiKuColors.Ink)
    if (cursorAtEnd) {
        // Teks yang diformat ulang (Rp1.000) membuat kursor melompat; kunci di akhir.
        BasicTextField(
            value = TextFieldValue(value, TextRange(value.length)),
            onValueChange = { onValueChange(it.text) },
            singleLine = true, textStyle = textStyle, cursorBrush = cursor,
            keyboardOptions = keyboardOptions, modifier = modifier.fillMaxWidth(),
            decorationBox = { decoration(it) },
        )
    } else {
        BasicTextField(
            value = value, onValueChange = onValueChange,
            singleLine = true, textStyle = textStyle, cursorBrush = cursor,
            keyboardOptions = keyboardOptions, modifier = modifier.fillMaxWidth(),
            decorationBox = { decoration(it) },
        )
    }
}

/** Field yang dibuka dengan ketukan (dropdown kantong, tanggal, kategori). */
@Composable
fun SelectField(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailingIcon: ImageVector = Icons.Rounded.ExpandMore,
    isError: Boolean = false,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(RupiKuTokens.Size.Control)
            .background(RupiKuColors.White, FieldShape)
            .border(1.5.dp, if (isError) RupiKuColors.Error else RupiKuColors.Ink, FieldShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = RupiKuTokens.Space.Lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        leading?.invoke()
        Text(text, style = RupiKuText.Body15, color = RupiKuColors.Ink)
        if (supporting != null) Text(supporting, style = RupiKuText.Body15, color = RupiKuColors.Secondary)
        Box(Modifier.weight(1f))
        Icon(trailingIcon, contentDescription = null, tint = RupiKuColors.Ink, modifier = Modifier.size(20.dp))
    }
}
