package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.Task
import com.example.util.DateTimeUtil
import com.example.util.DateTimeUtil.plusDays
import com.example.util.LocalDay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostponeTaskDialog(
    task: Task,
    onDismiss: () -> Unit,
    onPostponeTo: (LocalDay) -> Unit
) {
    val currentDay = LocalDay.fromIsoString(task.dateIso) ?: DateTimeUtil.today()
    val today = DateTimeUtil.today()
    val baseDay = if (currentDay < today) today else currentDay

    var showCustomPicker by remember { mutableStateOf(false) }

    if (showCustomPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeUtil.localDayToDatePickerMillis(baseDay.plusDays(1))
        )
        DatePickerDialog(
            onDismissRequest = { showCustomPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onPostponeTo(DateTimeUtil.datePickerMillisToLocalDay(millis))
                        }
                        showCustomPicker = false
                    }
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Postpone Task",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Move \"${task.title}\" to another day:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tomorrow = baseDay.plusDays(1)
                    FilledTonalButton(
                        onClick = { onPostponeTo(tomorrow) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("postpone_tomorrow_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Tomorrow")
                    }
                    val twoDays = baseDay.plusDays(2)
                    FilledTonalButton(
                        onClick = { onPostponeTo(twoDays) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("postpone_two_days_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("+2 Days")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val nextWeek = baseDay.plusDays(7)
                    FilledTonalButton(
                        onClick = { onPostponeTo(nextWeek) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("postpone_next_week_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Next Week")
                    }
                    OutlinedButton(
                        onClick = { showCustomPicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("postpone_pick_date_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Pick Date")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
