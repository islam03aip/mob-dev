package com.example.recipebox.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.recipebox.model.FavoriteItem
import com.example.recipebox.model.Validation
import com.example.recipebox.ui.FavoritesUiState
import com.example.recipebox.ui.UiEvent
import com.example.recipebox.ui.components.ConfirmDialog
import com.example.recipebox.ui.components.EmptyState
import com.example.recipebox.ui.components.HandleEvents
import com.example.recipebox.ui.components.LoadingBox
import com.example.recipebox.ui.components.ScreenTitle
import kotlinx.coroutines.flow.Flow

@Composable
fun FavoritesScreen(
    state: FavoritesUiState,
    events: Flow<UiEvent>,
    snackbarHostState: SnackbarHostState,
    onOpenRecipe: (String) -> Unit,
    onUpdate: (String, String, Int) -> String?,
    onRemove: (String) -> Unit,
    onBrowse: () -> Unit,
    modifier: Modifier = Modifier
) {
    HandleEvents(events = events, snackbarHostState = snackbarHostState)
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var removingId by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenTitle("Favorites", "Your saved recipes with notes and ratings") }
        if (state.isLoading) {
            item { LoadingBox() }
        } else if (state.items.isEmpty()) {
            item {
                EmptyState(
                    title = "No favorites yet",
                    text = "Open a recipe and tap Save to favorites.",
                    actionLabel = "Browse recipes",
                    onAction = onBrowse
                )
            }
        }
        items(state.items, key = { it.recipe.id }) { item ->
            FavoriteCard(
                item = item,
                onOpen = { onOpenRecipe(item.recipe.id) },
                onEdit = { editingId = item.recipe.id },
                onRemove = { removingId = item.recipe.id }
            )
        }
    }

    val editing = state.items.firstOrNull { it.recipe.id == editingId }
    if (editing != null) {
        EditFavoriteDialog(
            item = editing,
            onSave = { note, rating -> onUpdate(editing.recipe.id, note, rating) },
            onDismiss = { editingId = null }
        )
    }
    val removing = state.items.firstOrNull { it.recipe.id == removingId }
    if (removing != null) {
        ConfirmDialog(
            title = "Remove favorite?",
            message = "\"${removing.recipe.name}\" and your note will be removed from favorites.",
            confirmLabel = "Remove",
            onConfirm = {
                onRemove(removing.recipe.id)
                removingId = null
            },
            onDismiss = { removingId = null }
        )
    }
}

@Composable
private fun FavoriteCard(
    item: FavoriteItem,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = item.recipe.thumbnail,
                    contentDescription = item.recipe.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(72.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        item.recipe.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (item.rating > 0) "Rating: ${item.rating}/5" else "Not rated yet",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            if (item.note.isNotBlank()) {
                Text(item.note, style = MaterialTheme.typography.bodyMedium)
            }
            Row {
                TextButton(onClick = onOpen) { Text("Open") }
                TextButton(onClick = onEdit) { Text("Edit") }
                TextButton(onClick = onRemove) { Text("Remove") }
            }
        }
    }
}

@Composable
private fun EditFavoriteDialog(
    item: FavoriteItem,
    onSave: (String, Int) -> String?,
    onDismiss: () -> Unit
) {
    var note by rememberSaveable(item.recipe.id) { mutableStateOf(item.note) }
    var rating by rememberSaveable(item.recipe.id) { mutableStateOf(item.rating) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.recipe.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        note = it
                        error = null
                    },
                    label = { Text("Personal note") },
                    isError = error != null,
                    supportingText = { Text(error ?: "${note.trim().length}/${Validation.MAX_NOTE}") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Rating", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..5).forEach { value ->
                        FilterChip(
                            selected = rating == value,
                            onClick = { rating = value },
                            label = { Text(if (value == 0) "None" else value.toString()) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val result = onSave(note, rating)
                if (result == null) onDismiss() else error = result
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
