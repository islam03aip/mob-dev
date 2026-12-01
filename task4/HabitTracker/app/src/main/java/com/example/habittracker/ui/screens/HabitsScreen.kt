package com.example.habittracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.habittracker.model.HabitFilter
import com.example.habittracker.ui.HabitUiState
import com.example.habittracker.ui.components.FilterRow
import com.example.habittracker.ui.components.HabitCard

@Composable
fun HabitsScreen(
    state: HabitUiState,
    onFilter: (HabitFilter) -> Unit,
    onToggle: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.isLoading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val progress = if (state.total == 0) 0f else state.doneToday.toFloat() / state.total

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Today", style = MaterialTheme.typography.headlineMedium)
            Text("${state.doneToday} of ${state.total} habits completed")
        }
        item {
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        }
        item {
            FilterRow(selected = state.filter, onSelect = onFilter)
        }
        if (state.items.isEmpty()) {
            item {
                val message = if (state.total == 0) {
                    "No habits yet. Tap + to create your first one."
                } else {
                    "No habits match this filter."
                }
                Text(message, modifier = Modifier.padding(top = 24.dp))
            }
        }
        items(state.items, key = { it.habit.id }) { item ->
            HabitCard(
                item = item,
                onClick = { onOpen(item.habit.id) },
                onToggle = { onToggle(item.habit.id) },
                onDelete = { onDelete(item.habit.id) }
            )
        }
    }
}
