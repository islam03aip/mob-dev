package com.example.recipebox.ui

import androidx.lifecycle.viewModelScope
import com.example.recipebox.data.AuthRepository
import com.example.recipebox.data.FavoritesRepository
import com.example.recipebox.model.FavoriteItem
import com.example.recipebox.model.Validation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FavoritesUiState(
    val items: List<FavoriteItem> = emptyList(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModel(
    private val favorites: FavoritesRepository,
    private val auth: AuthRepository
) : EventViewModel() {
    val uiState: StateFlow<FavoritesUiState> = auth.userFlow
        .map { it?.uid }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid == null) flowOf(FavoritesUiState(isLoading = false))
            else favorites.observeFavorites(uid).map { FavoritesUiState(it, false) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FavoritesUiState())

    fun update(recipeId: String, note: String, rating: Int): String? {
        val error = Validation.note(note)
        if (error != null) return error
        val uid = auth.currentUid() ?: return "Sign in to edit favorites"
        viewModelScope.launch {
            favorites.update(uid, recipeId, note, rating.coerceIn(0, 5))
            send(UiEvent.Message("Favorite updated"))
        }
        return null
    }

    fun remove(recipeId: String) {
        val uid = auth.currentUid() ?: return
        viewModelScope.launch {
            favorites.remove(uid, recipeId)
            send(UiEvent.Message("Removed from favorites"))
        }
    }
}
