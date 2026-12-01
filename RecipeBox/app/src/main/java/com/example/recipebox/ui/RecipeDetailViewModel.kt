package com.example.recipebox.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.recipebox.data.AuthRepository
import com.example.recipebox.data.FavoritesRepository
import com.example.recipebox.data.PlannerRepository
import com.example.recipebox.data.RecipeRepository
import com.example.recipebox.data.ShoppingRepository
import com.example.recipebox.model.MealSlot
import com.example.recipebox.model.RecipeDetails
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailUiState(
    val recipe: RecipeDetails? = null,
    val isFavorite: Boolean = false,
    val isSignedIn: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeDetailViewModel(
    handle: SavedStateHandle,
    private val recipes: RecipeRepository,
    private val favorites: FavoritesRepository,
    private val planner: PlannerRepository,
    private val shopping: ShoppingRepository,
    private val auth: AuthRepository
) : EventViewModel() {
    private val recipeId: String = checkNotNull(handle["recipeId"])
    private val remote = MutableStateFlow(RemoteStatus(isLoading = true))

    private val userId = auth.userFlow.map { it?.uid }.distinctUntilChanged()

    private val isFavorite = userId.flatMapLatest { uid ->
        if (uid == null) flowOf(false) else favorites.observeIsFavorite(uid, recipeId)
    }

    val uiState: StateFlow<DetailUiState> = combine(
        recipes.observeRecipe(recipeId),
        isFavorite,
        userId,
        remote
    ) { recipe, favorite, uid, status ->
        DetailUiState(
            recipe = recipe,
            isFavorite = favorite,
            isSignedIn = uid != null,
            isLoading = status.isLoading,
            errorMessage = status.error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DetailUiState())

    init {
        load(force = false)
    }

    fun retry() {
        load(force = true)
    }

    fun toggleFavorite() {
        val currentlyFavorite = uiState.value.isFavorite
        withUser { uid ->
            if (currentlyFavorite) {
                favorites.remove(uid, recipeId)
                send(UiEvent.Message("Removed from favorites"))
            } else {
                favorites.add(uid, recipeId)
                send(UiEvent.Message("Saved to favorites"))
            }
        }
    }

    fun addToPlan(date: LocalDate, slot: MealSlot) {
        withUser { uid ->
            planner.add(uid, recipeId, date, slot)
            val label = date.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
            send(UiEvent.Message("Planned for $label • ${slot.label}"))
        }
    }

    fun addToShopping() {
        withUser { uid ->
            val added = shopping.addRecipeIngredients(uid, recipeId)
            send(
                UiEvent.Message(
                    if (added == 0) "All ingredients are already on your list"
                    else "Added $added ingredients to your shopping list"
                )
            )
        }
    }

    private fun load(force: Boolean) {
        viewModelScope.launch {
            remote.value = RemoteStatus(isLoading = true)
            val result = recipes.refreshDetails(recipeId, force)
            remote.value = RemoteStatus(error = result.exceptionOrNull()?.message)
            recipes.markViewed(recipeId)
        }
    }

    private fun withUser(block: suspend (String) -> Unit) {
        val uid = auth.currentUid()
        if (uid == null) {
            send(UiEvent.RequireSignIn)
        } else {
            viewModelScope.launch { block(uid) }
        }
    }
}
