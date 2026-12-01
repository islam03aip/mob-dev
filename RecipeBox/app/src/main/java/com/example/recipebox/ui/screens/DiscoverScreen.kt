package com.example.recipebox.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.recipebox.ui.DiscoverUiState
import com.example.recipebox.ui.UiEvent
import com.example.recipebox.ui.components.EmptyState
import com.example.recipebox.ui.components.ErrorBanner
import com.example.recipebox.ui.components.HandleEvents
import com.example.recipebox.ui.components.RecipeCard
import com.example.recipebox.ui.components.ScreenTitle
import com.example.recipebox.ui.components.SectionTitle
import kotlinx.coroutines.flow.Flow

@Composable
fun DiscoverScreen(
    state: DiscoverUiState,
    events: Flow<UiEvent>,
    snackbarHostState: SnackbarHostState,
    onVisible: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onRefresh: () -> Unit,
    onSurprise: () -> Unit,
    onOpenRecipe: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    HandleEvents(events = events, snackbarHostState = snackbarHostState, onOpenRecipe = onOpenRecipe)
    LaunchedEffect(Unit) { onVisible() }

    var text by rememberSaveable { mutableStateOf(state.query) }
    val fullSpan: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }
    val searching = state.query.isNotBlank()

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = fullSpan) {
            ScreenTitle("Discover", "Find recipes from around the world")
        }
        item(span = fullSpan) {
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    onQueryChange(it)
                },
                label = { Text("Search recipes") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onQueryChange(text) }),
                trailingIcon = {
                    if (text.isNotEmpty()) {
                        TextButton(onClick = {
                            text = ""
                            onQueryChange("")
                        }) { Text("Clear") }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item(span = fullSpan) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSurprise, enabled = !state.isLoading) { Text("Surprise me") }
                OutlinedButton(onClick = onRefresh, enabled = !state.isLoading) { Text("Refresh") }
            }
        }
        if (state.categories.isNotEmpty()) {
            item(span = fullSpan) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.categories, key = { it.name }) { category ->
                        val selected = !searching && category.name == state.selectedCategory
                        FilterChip(
                            selected = selected,
                            onClick = {
                                text = ""
                                onSelectCategory(if (selected) null else category.name)
                            },
                            label = { Text(category.name) }
                        )
                    }
                }
            }
        }
        if (state.isLoading) {
            item(span = fullSpan) { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        }
        if (state.errorMessage != null) {
            item(span = fullSpan) {
                ErrorBanner(
                    message = state.errorMessage,
                    onRetry = onRefresh,
                    note = if (state.recipes.isNotEmpty()) "Showing saved recipes." else null
                )
            }
        }
        if (!searching && state.recent.isNotEmpty()) {
            item(span = fullSpan) { SectionTitle("Recently viewed") }
            item(span = fullSpan) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.recent, key = { it.id }) { recipe ->
                        RecipeCard(
                            recipe = recipe,
                            onClick = { onOpenRecipe(recipe.id) },
                            modifier = Modifier.width(140.dp)
                        )
                    }
                }
            }
        }
        item(span = fullSpan) {
            SectionTitle(
                when {
                    searching -> "Results for \"${state.query.trim()}\""
                    state.selectedCategory != null -> state.selectedCategory
                    else -> "All saved recipes"
                }
            )
        }
        if (state.recipes.isEmpty() && !state.isLoading) {
            item(span = fullSpan) {
                EmptyState(
                    title = if (searching) "No recipes found" else "Nothing here yet",
                    text = if (searching) "Try a different search term." else "Pick a category above or search for a recipe."
                )
            }
        }
        items(state.recipes, key = { "recipe-${it.id}" }) { recipe ->
            RecipeCard(recipe = recipe, onClick = { onOpenRecipe(recipe.id) })
        }
    }
}
