package com.example.recipebox.ui

import androidx.lifecycle.viewModelScope
import com.example.recipebox.data.RecipeRepository
import com.example.recipebox.model.Category
import com.example.recipebox.model.Recipe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DiscoverUiState(
    val categories: List<Category> = emptyList(),
    val recipes: List<Recipe> = emptyList(),
    val recent: List<Recipe> = emptyList(),
    val query: String = "",
    val selectedCategory: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverViewModel(private val repository: RecipeRepository) : EventViewModel() {
    private val query = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<String?>(null)
    private val remote = MutableStateFlow(RemoteStatus())
    private var remoteJob: Job? = null

    private val recipes = combine(query, selectedCategory) { q, c -> q.trim() to c }
        .distinctUntilChanged()
        .flatMapLatest { (q, c) -> repository.observeRecipes(if (q.isBlank()) c else null, q) }

    private val content = combine(
        repository.observeCategories(),
        recipes,
        repository.observeRecent()
    ) { categories, list, recent -> Triple(categories, list, recent) }

    private val inputs = combine(query, selectedCategory, remote) { q, c, r -> Triple(q, c, r) }

    val uiState: StateFlow<DiscoverUiState> = combine(content, inputs) { (categories, list, recent), (q, c, r) ->
        DiscoverUiState(
            categories = categories,
            recipes = list,
            recent = recent,
            query = q,
            selectedCategory = c,
            isLoading = r.isLoading,
            errorMessage = r.error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DiscoverUiState())

    fun onVisible() {
        runRemote {
            val categories = repository.refreshCategories(force = false)
            if (selectedCategory.value == null && query.value.isBlank()) {
                selectedCategory.value = repository.observeCategories().first().firstOrNull()?.name
            }
            val category = selectedCategory.value
            val list = if (category != null && query.value.isBlank()) {
                repository.refreshCategory(category, force = false)
            } else {
                Result.success(Unit)
            }
            if (categories.isFailure) categories else list
        }
    }

    fun onQueryChange(text: String) {
        query.value = text
        val trimmed = text.trim()
        if (trimmed.length >= 2) {
            runRemote(delayMillis = 400) { repository.search(trimmed, force = false) }
        }
    }

    fun selectCategory(name: String?) {
        query.value = ""
        selectedCategory.value = name
        if (name != null) {
            runRemote { repository.refreshCategory(name, force = false) }
        }
    }

    fun refresh() {
        runRemote {
            val trimmed = query.value.trim()
            val category = selectedCategory.value
            val categories = repository.refreshCategories(force = true)
            val list = when {
                trimmed.length >= 2 -> repository.search(trimmed, force = true)
                category != null -> repository.refreshCategory(category, force = true)
                else -> Result.success(Unit)
            }
            if (categories.isFailure) categories else list
        }
    }

    fun surprise() {
        viewModelScope.launch {
            remote.value = RemoteStatus(isLoading = true)
            repository.fetchRandomRecipe()
                .onSuccess {
                    remote.value = RemoteStatus()
                    send(UiEvent.OpenRecipe(it.id))
                }
                .onFailure {
                    remote.value = RemoteStatus()
                    send(UiEvent.Message(it.message ?: "Could not load a recipe"))
                }
        }
    }

    private fun runRemote(delayMillis: Long = 0, block: suspend () -> Result<Unit>) {
        remoteJob?.cancel()
        remoteJob = viewModelScope.launch {
            remote.value = RemoteStatus(isLoading = true)
            if (delayMillis > 0) delay(delayMillis)
            val result = block()
            remote.value = RemoteStatus(error = result.exceptionOrNull()?.message)
        }
    }
}
