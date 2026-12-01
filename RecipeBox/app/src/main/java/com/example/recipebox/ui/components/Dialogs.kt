package com.example.recipebox.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.recipebox.model.MealSlot
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun PlanDialog(
    title: String,
    confirmLabel: String,
    initialDate: LocalDate?,
    initialSlot: MealSlot?,
    onConfirm: (LocalDate, MealSlot) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val days = remember(today) { (0 until 7).map { today.plusDays(it.toLong()) } }
    val formatter = remember { DateTimeFormatter.ofPattern("EEE d") }
    var selectedDay by rememberSaveable { mutableStateOf((initialDate ?: today).toEpochDay()) }
    var selectedSlot by rememberSaveable { mutableStateOf((initialSlot ?: MealSlot.DINNER).name) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Day", style = MaterialTheme.typography.labelLarge)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    days.forEach { day ->
                        FilterChip(
                            selected = day.toEpochDay() == selectedDay,
                            onClick = { selectedDay = day.toEpochDay() },
                            label = { Text(if (day == today) "Today" else day.format(formatter)) }
                        )
                    }
                }
                Text("Meal", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MealSlot.entries.forEach { slot ->
                        FilterChip(
                            selected = slot.name == selectedSlot,
                            onClick = { selectedSlot = slot.name },
                            label = { Text(slot.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(LocalDate.ofEpochDay(selectedDay), MealSlot.valueOf(selectedSlot))
            }) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
