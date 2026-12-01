package com.example.recipebox.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.recipebox.model.MealSlot
import com.example.recipebox.model.PlanItem
import com.example.recipebox.ui.PlannerUiState
import com.example.recipebox.ui.UiEvent
import com.example.recipebox.ui.components.ConfirmDialog
import com.example.recipebox.ui.components.EmptyState
import com.example.recipebox.ui.components.HandleEvents
import com.example.recipebox.ui.components.LoadingBox
import com.example.recipebox.ui.components.PlanDialog
import com.example.recipebox.ui.components.ScreenTitle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.Flow

@Composable
fun PlannerScreen(
    state: PlannerUiState,
    events: Flow<UiEvent>,
    snackbarHostState: SnackbarHostState,
    onVisible: () -> Unit,
    onOpenRecipe: (String) -> Unit,
    onMove: (Long, LocalDate, MealSlot) -> Unit,
    onRemove: (Long) -> Unit,
    onOpenShopping: () -> Unit,
    onBrowse: () -> Unit,
    modifier: Modifier = Modifier
) {
    HandleEvents(events = events, snackbarHostState = snackbarHostState)
    LaunchedEffect(Unit) { onVisible() }

    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var removingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val formatter = remember { DateTimeFormatter.ofPattern("EEEE, MMM d") }
    val allItems = state.days.flatMap { it.items }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenTitle("Meal planner", "Your next seven days") }
        item {
            Button(onClick = onOpenShopping) { Text("Shopping list") }
        }
        if (state.isLoading) {
            item { LoadingBox() }
        } else if (allItems.isEmpty()) {
            item {
                EmptyState(
                    title = "Nothing planned yet",
                    text = "Open a recipe and tap Add to plan to schedule a meal.",
                    actionLabel = "Browse recipes",
                    onAction = onBrowse
                )
            }
        }
        items(state.days, key = { "day-${it.date.toEpochDay()}" }) { day ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (day.date == LocalDate.now()) "Today • ${day.date.format(formatter)}" else day.date.format(formatter),
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (day.items.isEmpty()) {
                        Text(
                            "No meals planned",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    day.items.forEach { item ->
                        PlanRow(
                            item = item,
                            onOpen = { onOpenRecipe(item.recipe.id) },
                            onEdit = { editingId = item.id },
                            onRemove = { removingId = item.id }
                        )
                    }
                }
            }
        }
    }

    val editing = allItems.firstOrNull { it.id == editingId }
    if (editing != null) {
        PlanDialog(
            title = "Change meal",
            confirmLabel = "Save",
            initialDate = editing.date,
            initialSlot = editing.slot,
            onConfirm = { date, slot ->
                onMove(editing.id, date, slot)
                editingId = null
            },
            onDismiss = { editingId = null }
        )
    }
    val removing = allItems.firstOrNull { it.id == removingId }
    if (removing != null) {
        ConfirmDialog(
            title = "Remove from plan?",
            message = "\"${removing.recipe.name}\" will be removed from ${removing.slot.label.lowercase()} on ${removing.date.format(formatter)}.",
            confirmLabel = "Remove",
            onConfirm = {
                onRemove(removing.id)
                removingId = null
            },
            onDismiss = { removingId = null }
        )
    }
}

@Composable
private fun PlanRow(
    item: PlanItem,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Text(item.slot.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
        Text(item.recipe.name, style = MaterialTheme.typography.bodyLarge)
        Row {
            TextButton(onClick = onOpen) { Text("Open") }
            TextButton(onClick = onEdit) { Text("Change") }
            TextButton(onClick = onRemove) { Text("Remove") }
        }
    }
}
