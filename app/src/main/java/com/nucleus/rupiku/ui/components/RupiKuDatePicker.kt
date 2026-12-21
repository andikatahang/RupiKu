package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nucleus.rupiku.ui.theme.RupiKuColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Pop-up pilih tanggal dari bawah memakai gaya seragam [StepBottomSheet]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RupiKuDatePicker(date: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    StepBottomSheet(
        title = "Pilih tanggal",
        onClose = onDismiss,
        compact = true,
        primaryLabel = "Pilih tanggal",
        onPrimary = {
            val millis = pickerState.selectedDateMillis
            if (millis != null) {
                onPick(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
            } else {
                onDismiss()
            }
        },
    ) {
        DatePicker(
            state = pickerState,
            modifier = Modifier.fillMaxWidth(),
            title = null,
            headline = null,
            showModeToggle = false,
            colors = DatePickerDefaults.colors(
                containerColor = RupiKuColors.White,
                selectedDayContainerColor = RupiKuColors.Ink,
                selectedDayContentColor = RupiKuColors.White,
                todayDateBorderColor = RupiKuColors.Ink,
                todayContentColor = RupiKuColors.Ink,
                selectedYearContainerColor = RupiKuColors.Ink,
                selectedYearContentColor = RupiKuColors.White,
                currentYearContentColor = RupiKuColors.Ink,
            ),
        )
    }
}
