package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.CustomCategoryNameError
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private const val ICON_COLUMNS = 6
private val IconGap = 8.dp

/** Pop-up "Kategori baru" dari kartu "+ Baru": nama kategori lalu gambar dari ikon kategori bawaan. */
@Composable
fun NewCategorySheet(
    name: String,
    icon: Category?,
    existing: List<Category>,
    onNameChange: (String) -> Unit,
    onIconPick: (Category) -> Unit,
    onConfirm: () -> Unit,
    onClose: () -> Unit,
) {
    val nameError = Category.validateCustomName(name, existing)
    val isTaken = nameError == CustomCategoryNameError.TAKEN
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    StepBottomSheet(
        title = "Kategori baru",
        onClose = onClose,
        primaryLabel = "Lanjut",
        primaryEnabled = icon != null && nameError == null,
        onPrimary = onConfirm,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("Nama kategori")
            RupiKuTextField(
                value = name,
                onValueChange = onNameChange,
                placeholder = "Contoh: Nongkrong",
                isError = isTaken,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                modifier = Modifier.focusRequester(focus),
            )
            Text(
                if (isTaken) "Nama ini sudah dipakai kategori lain." else "${name.length}/${Category.MAX_CUSTOM_NAME}",
                style = RupiKuText.Small12,
                color = if (isTaken) RupiKuColors.Error else RupiKuColors.Secondary,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldLabel("Pilih gambar")
            IconChoiceGrid(selected = icon, onPick = onIconPick)
        }
    }
}

@Composable
private fun IconChoiceGrid(selected: Category?, onPick: (Category) -> Unit) {
    // Bukan LazyGrid: 22 ikon tetap muat dan pop-up sudah bisa di-scroll.
    Column(verticalArrangement = Arrangement.spacedBy(IconGap)) {
        Category.iconChoices.chunked(ICON_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(IconGap)) {
                row.forEach { icon -> IconChoice(icon, icon == selected, { onPick(icon) }, Modifier.weight(1f)) }
                repeat(ICON_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun IconChoice(icon: Category, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Md)
    Box(modifier.aspectRatio(1f)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .background(if (selected) RupiKuColors.White else RupiKuColors.Note)
                .border(1.5.dp, if (selected) RupiKuColors.Ink else Color.Transparent, shape)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .semantics { contentDescription = "Gambar ${icon.label}" },
            contentAlignment = Alignment.Center,
        ) {
            CategoryIcon(icon, size = 28.dp)
        }
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = RupiKuColors.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(16.dp)
                    .background(RupiKuColors.Ink, CircleShape)
                    .padding(2.dp),
            )
        }
    }
}
