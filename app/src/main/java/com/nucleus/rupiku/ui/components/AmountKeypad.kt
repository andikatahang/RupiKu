package com.nucleus.rupiku.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import kotlinx.coroutines.delay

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
    isError: Boolean = false,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .background(RupiKuColors.Note)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            if (expression.hasOperator) {
                Text(expression.display, style = RupiKuText.Caption13, color = RupiKuColors.Secondary)
            } else if (caption != null) {
                Text(caption, style = RupiKuText.Caption13, color = RupiKuColors.Secondary)
            }
            Text(
                (expression.value ?: 0L).toRupiah(),
                style = RupiKuText.Title24,
                color = if (isError) RupiKuColors.Error else RupiKuColors.Ink,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
fun AmountKeypad(
    onKey: (KeypadKey) -> Unit,
    function: KeypadFunction,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(KEY_GAP)) {
        KeyRow {
            IconKey(Icons.Rounded.Add, "Tambah") { onKey(KeypadKey.Plus) }
            IconKey(Icons.Rounded.Remove, "Kurang") { onKey(KeypadKey.Minus) }
            when (function) {
                KeypadFunction.Clear -> TextKey("C") { onKey(KeypadKey.Clear) }
                is KeypadFunction.Date -> KeyCell(onClick = function.onClick, label = "Pilih tanggal, ${function.label}") { contentColor ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp), tint = contentColor)
                        Text(function.label, style = RupiKuText.LabelStrong14, color = contentColor)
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
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KEY_GAP), content = content)
}

@Composable
private fun RowScope.KeyCell(onClick: () -> Unit, label: String, content: @Composable (Color) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var tapCount by remember { mutableIntStateOf(0) }
    var isTapFlashing by remember { mutableStateOf(false) }

    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            isTapFlashing = true
            delay(95L)
            isTapFlashing = false
        }
    }

    val active = isPressed || isTapFlashing
    val scale by animateFloatAsState(
        targetValue = if (active) 0.95f else 1f,
        animationSpec = if (active) {
            tween(durationMillis = 55, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "keypad_key_scale",
    )
    val bgColor by animateColorAsState(
        targetValue = if (active) RupiKuColors.Ink else RupiKuColors.Note,
        animationSpec = tween(durationMillis = if (active) 45 else 145, easing = FastOutSlowInEasing),
        label = "keypad_key_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) RupiKuColors.White else RupiKuColors.Ink,
        animationSpec = tween(durationMillis = if (active) 45 else 145, easing = FastOutSlowInEasing),
        label = "keypad_key_fg",
    )

    Box(
        Modifier
            .weight(1f)
            .height(KEY_HEIGHT)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = label,
                onClick = {
                    tapCount++
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { content(contentColor) }
}

@Composable
private fun RowScope.TextKey(text: String, onClick: () -> Unit) {
    KeyCell(onClick, text) { contentColor ->
        Text(text, style = RupiKuText.Button16.copy(fontSize = 18.sp), color = contentColor)
    }
}

@Composable
private fun RowScope.IconKey(icon: ImageVector, description: String, onClick: () -> Unit) {
    KeyCell(onClick, description) { contentColor ->
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
    }
}

private val KEY_HEIGHT = 40.dp
private val KEY_GAP = 6.dp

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
    primaryMorphOnClick: Boolean = false,
    primaryMorphStatus: SaveMorphStatus? = null,
    onPrimaryMorphErrorSettled: () -> Unit = {},
    message: String? = null,
    onPrimaryMorphSuccessSettled: () -> Unit = {},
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
        primaryMorphOnClick = primaryMorphOnClick,
        primaryMorphStatus = primaryMorphStatus,
        onPrimaryMorphErrorSettled = onPrimaryMorphErrorSettled,
        onPrimary = onPrimary,
        message = message,
        onPrimaryMorphSuccessSettled = onPrimaryMorphSuccessSettled,
        compact = true,
    ) {
        above()
        AmountDisplay(expression, leading = amountLeading, caption = amountCaption)
        below()
        AmountKeypad(onKey, function)
    }
}
