package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlin.math.abs

private val SwipeThreshold = 44.dp

/** [onSwipe] menerima 1 untuk geser ke kiri (berikutnya) dan -1 ke kanan. [key]: gestur dimulai ulang saat berubah. */
fun Modifier.horizontalSwipe(key: Any?, onSwipe: (direction: Int) -> Unit): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    pointerInput(key) {
        var accumulated = 0f
        detectHorizontalDragGestures(
            onDragStart = { accumulated = 0f },
            onHorizontalDrag = { _, dragAmount -> accumulated += dragAmount },
            onDragEnd = {
                if (abs(accumulated) >= SwipeThreshold.toPx()) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSwipe(if (accumulated < 0f) 1 else -1)
                }
                accumulated = 0f
            },
            onDragCancel = { accumulated = 0f },
        )
    }
}
