package com.example.habittracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.habittracker.model.Habit
import com.example.habittracker.model.MAX_GOAL
import com.example.habittracker.model.MAX_NAME
import com.example.habittracker.model.validateHabitInput

@Composable
fun HabitFormScreen(
    existing: Habit?,
    existingNames: List<String>,
    onSave: (String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var goal by rememberSaveable(existing?.id) { mutableStateOf(existing?.goal ?: "") }
    var nameError by rememberSaveable { mutableStateOf<String?>(null) }
    var goalError by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                if (existing == null) "New habit" else "Edit habit",
                style = MaterialTheme.typography.headlineSmall
            )
        }
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                nameError = null
            },
            label = { Text("Habit name") },
            isError = nameError != null,
            supportingText = { Text(nameError ?: "${name.trim().length}/$MAX_NAME") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = goal,
            onValueChange = {
                goal = it
                goalError = null
            },
            label = { Text("Daily goal (optional)") },
            isError = goalError != null,
            supportingText = { Text(goalError ?: "${goal.trim().length}/$MAX_GOAL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                val result = validateHabitInput(name, goal, existingNames)
                nameError = result.name
                goalError = result.goal
                if (!result.hasErrors) onSave(name, goal)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (existing == null) "Save habit" else "Save changes") }
    }
}
