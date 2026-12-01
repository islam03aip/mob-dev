package com.example.recipebox.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.recipebox.model.MealSlot
import com.example.recipebox.ui.DetailUiState
import com.example.recipebox.ui.UiEvent
import com.example.recipebox.ui.components.ErrorBanner
import com.example.recipebox.ui.components.HandleEvents
import com.example.recipebox.ui.components.LoadingBox
import com.example.recipebox.ui.components.PlanDialog
import com.example.recipebox.ui.components.SectionTitle
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Composable
fun RecipeDetailScreen(
    state: DetailUiState,
    events: Flow<UiEvent>,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlan: (LocalDate, MealSlot) -> Unit,
    onAddToShopping: () -> Unit,
    onRequireSignIn: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    HandleEvents(events = events, snackbarHostState = snackbarHostState, onRequireSignIn = onRequireSignIn)
    var showPlanDialog by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val recipe = state.recipe

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("Back") }

        if (recipe == null) {
            if (state.isLoading) {
                LoadingBox()
            } else {
                ErrorBanner(state.errorMessage ?: "Recipe not found", onRetry = onRetry)
            }
            return@Column
        }

        AsyncImage(
            model = recipe.recipe.thumbnail,
            contentDescription = recipe.recipe.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(220.dp)
        )
        Text(recipe.recipe.name, style = MaterialTheme.typography.headlineSmall)
        val subtitle = listOfNotNull(recipe.recipe.category, recipe.area).joinToString(" • ")
        if (subtitle.isNotEmpty()) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (recipe.tags.isNotEmpty()) {
            Text("Tags: ${recipe.tags.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
        }

        if (!state.isSignedIn) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("You are browsing as a guest.", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Sign in to save favorites, plan meals and build a shopping list.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = onSignIn) { Text("Sign in") }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onToggleFavorite) {
                Text(if (state.isFavorite) "Remove favorite" else "Save to favorites")
            }
            OutlinedButton(onClick = {
                if (state.isSignedIn) showPlanDialog = true else onRequireSignIn()
            }) { Text("Add to plan") }
        }

        if (state.errorMessage != null && recipe.hasDetails) {
            Text(
                "Could not refresh. Showing the saved version.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (!recipe.hasDetails) {
            if (state.isLoading) {
                LoadingBox()
            } else if (state.errorMessage != null) {
                ErrorBanner(state.errorMessage, onRetry = onRetry)
            }
        } else {
            SectionTitle("Ingredients")
            recipe.ingredients.forEach { ingredient ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(ingredient.name, modifier = Modifier.weight(1f))
                    Text(ingredient.measure, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            OutlinedButton(onClick = onAddToShopping) { Text("Add ingredients to shopping list") }

            SectionTitle("Instructions")
            Text(recipe.instructions, style = MaterialTheme.typography.bodyMedium)

            val video = recipe.youtubeUrl
            if (video != null) {
                TextButton(onClick = { uriHandler.openUri(video) }) { Text("Watch video") }
            }
        }
    }

    if (showPlanDialog) {
        PlanDialog(
            title = "Add to meal plan",
            confirmLabel = "Add",
            initialDate = null,
            initialSlot = null,
            onConfirm = { date, slot ->
                showPlanDialog = false
                onAddToPlan(date, slot)
            },
            onDismiss = { showPlanDialog = false }
        )
    }
}
