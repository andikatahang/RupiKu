package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Tombol fungsi di pojok kanan atas keypad: tanggal (transaksi) atau C (aset, langganan). */
sealed interface KeypadFunction {
    data object Clear : KeypadFunction
    data class Date(val label: String, val onClick: () -> Unit) : KeypadFunction
}

@Composable
fun AmountDisplay(
    expression: KeypadExpression,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    /** Keterangan kecil di atas nominal, tampil selama belum ada operator (papan AsetInputF: "Saldo saat ini"). */
    caption: String? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .background(RupiKuColors.Note)
            .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            if (expression.hasOperator) {
                Text(expression.display, style = RupiKuText.Caption13, color = RupiKuColors.Secondary)
            } else if (caption != null) {
                Text(caption, style = RupiKuText.Caption13, color = RupiKuColors.Secondary)
            }
            Text((expression.value ?: 0L).toRupiah(), style = RupiKuText.Display28, color = RupiKuColors.Ink, textAlign = TextAlign.End)
        }
    }
}

@Composable
fun AmountKeypad(
    onKey: (KeypadKey) -> Unit,
    function: KeypadFunction,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
        KeyRow {
            IconKey(Icons.Rounded.Add, "Tambah") { onKey(KeypadKey.Plus) }
            IconKey(Icons.Rounded.Remove, "Kurang") { onKey(KeypadKey.Minus) }
            when (function) {
                KeypadFunction.Clear -> TextKey("C") { onKey(KeypadKey.Clear) }
                is KeypadFunction.Date -> KeyCell(onClick = function.onClick, label = "Pilih tanggal, ${function.label}") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(20.dp), tint = RupiKuColors.Ink)
                        Text(function.label, style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
                    }
                }
            }
        }
        listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { row ->
            KeyRow { row.forEach { digit -> TextKey(digit.toString()) { onKey(KeypadKey.Digit(digit)) } } }
        }
        KeyRow {
            TextKey("000") { onKey(KeypadKey.TripleZero) }
            TextKey("0") { onKey(KeypadKey.Digit(0)) }
            IconKey(Icons.AutoMirrored.Rounded.Backspace, "Hapus") { onKey(KeypadKey.Backspace) }
        }
    }
}

@Composable
private fun KeyRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm), content = content)
}

@Composable
private fun RowScope.KeyCell(onClick: () -> Unit, label: String, content: @Composable () -> Unit) {
    Box(
        Modifier
            .weight(1f)
            .height(RupiKuTokens.Size.Control)
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Md))
            .background(RupiKuColors.Note)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun RowScope.TextKey(text: String, onClick: () -> Unit) {
    KeyCell(onClick, text) { Text(text, style = RupiKuText.Button16.copy(fontSize = 20.sp), color = RupiKuColors.Ink) }
}

@Composable
private fun RowScope.IconKey(icon: ImageVector, description: String, onClick: () -> Unit) {
    KeyCell(onClick, description) { Icon(icon, contentDescription = null, tint = RupiKuColors.Ink, modifier = Modifier.size(24.dp)) }
}

/** Bottom sheet nominal: isian di atas nominal ([above]), kotak nominal, isian di bawah ([below]), lalu keypad. */
@Composable
fun AmountKeypadSheet(
    title: String,
    onClose: () -> Unit,
    expression: KeypadExpression,
    onKey: (KeypadKey) -> Unit,
    function: KeypadFunction,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    primaryEnabled: Boolean = (expression.value ?: 0L) > 0L,
    titleLeading: (@Composable () -> Unit)? = null,
    amountLeading: (@Composable () -> Unit)? = null,
    amountCaption: String? = null,
    above: @Composable ColumnScope.() -> Unit = {},
    below: @Composable ColumnScope.() -> Unit = {},
) {
    StepBottomSheet(
        title = title,
        onClose = onClose,
        modifier = modifier,
        titleLeading = titleLeading,
        primaryLabel = primaryLabel,
        primaryEnabled = primaryEnabled,
        onPrimary = onPrimary,
    ) {
        above()
        AmountDisplay(expression, leading = amountLeading, caption = amountCaption)
        below()
        AmountKeypad(onKey, function)
    }
}
