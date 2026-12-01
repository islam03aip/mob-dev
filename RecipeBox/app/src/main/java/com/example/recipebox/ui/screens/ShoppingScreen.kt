package com.example.recipebox.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.recipebox.ui.ShoppingUiState
import com.example.recipebox.ui.UiEvent
import com.example.recipebox.ui.components.ConfirmDialog
import com.example.recipebox.ui.components.EmptyState
import com.example.recipebox.ui.components.HandleEvents
import com.example.recipebox.ui.components.LoadingBox
import com.example.recipebox.ui.components.ScreenTitle
import kotlinx.coroutines.flow.Flow

@Composable
fun ShoppingScreen(
    state: ShoppingUiState,
    events: Flow<UiEvent>,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onAdd: (String, String) -> String?,
    onChecked: (Long, Boolean) -> Unit,
    onRemove: (Long) -> Unit,
    onClearChecked: () -> Unit,
    onGenerate: () -> Unit,
    modifier: Modifier = Modifier
) {
    HandleEvents(events = events, snackbarHostState = snackbarHostState)
    var name by rememberSaveable { mutableStateOf("") }
    var measure by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val checkedCount = state.items.count { it.checked }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { TextButton(onClick = onBack) { Text("Back") } }
        item {
            ScreenTitle(
                "Shopping list",
                "${state.items.size - checkedCount} to buy, $checkedCount checked"
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onGenerate) { Text("Add from meal plan") }
                OutlinedButton(onClick = { confirmClear = true }, enabled = checkedCount > 0) {
                    Text("Clear checked")
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = { Text("Item") },
                    isError = error != null,
                    supportingText = { if (error != null) Text(error!!) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = measure,
                        onValueChange = { measure = it },
                        label = { Text("Quantity (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        val result = onAdd(name, measure)
                        if (result == null) {
                            name = ""
                            measure = ""
                        } else {
                            error = result
                        }
                    }) { Text("Add") }
                }
            }
        }
        if (state.isLoading) {
            item { LoadingBox() }
        } else if (state.items.isEmpty()) {
            item {
                EmptyState(
                    title = "Your list is empty",
                    text = "Add items by hand, or generate them from the meals you planned."
                )
            }
        }
        items(state.items, key = { "item-${it.id}" }) { item ->
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = item.checked, onCheckedChange = { onChecked(item.id, it) })
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.name,
                            style = MaterialTheme.typography.bodyLarge,
                            textDecoration = if (item.checked) TextDecoration.LineThrough else null
                        )
                        if (item.measure.isNotBlank()) {
                            Text(
                                item.measure,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(onClick = { onRemove(item.id) }) { Text("Remove") }
                }
            }
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "Clear checked items?",
            message = "$checkedCount checked items will be removed from the list.",
            confirmLabel = "Clear",
            onConfirm = {
                confirmClear = false
                onClearChecked()
            },
            onDismiss = { confirmClear = false }
        )
    }
}
