package com.example.recipebox.ui

import androidx.lifecycle.viewModelScope
import com.example.recipebox.data.AuthRepository
import com.example.recipebox.data.ShoppingRepository
import com.example.recipebox.model.ShoppingItem
import com.example.recipebox.model.Validation
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ShoppingUiState(
    val items: List<ShoppingItem> = emptyList(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingViewModel(
    private val shopping: ShoppingRepository,
    private val auth: AuthRepository
) : EventViewModel() {
    val uiState: StateFlow<ShoppingUiState> = auth.userFlow
        .map { it?.uid }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid == null) flowOf(ShoppingUiState(isLoading = false))
            else shopping.observe(uid).map { ShoppingUiState(it, false) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShoppingUiState())

    fun addItem(name: String, measure: String): String? {
        val nameError = Validation.itemName(name) ?: Validation.measure(measure)
        if (nameError != null) return nameError
        val uid = auth.currentUid() ?: return "Sign in to use the shopping list"
        viewModelScope.launch {
            val added = shopping.addManual(uid, name, measure)
            send(UiEvent.Message(if (added) "Item added" else "\"${name.trim()}\" is already on your list"))
        }
        return null
    }

    fun setChecked(id: Long, checked: Boolean) {
        val uid = auth.currentUid() ?: return
        viewModelScope.launch { shopping.setChecked(uid, id, checked) }
    }

    fun remove(id: Long) {
        val uid = auth.currentUid() ?: return
        viewModelScope.launch {
            shopping.remove(uid, id)
            send(UiEvent.Message("Item removed"))
        }
    }

    fun clearChecked() {
        val uid = auth.currentUid() ?: return
        viewModelScope.launch {
            shopping.clearChecked(uid)
            send(UiEvent.Message("Checked items cleared"))
        }
    }

    fun generateFromPlan() {
        val uid = auth.currentUid() ?: return
        viewModelScope.launch {
            val result = shopping.generateFromPlan(uid, LocalDate.now(), PlannerViewModel.DAYS)
            send(
                UiEvent.Message(
                    when {
                        result.recipes == 0 -> "Plan some meals first, then generate your list"
                        result.added == 0 -> "Everything for your plan is already on the list"
                        else -> "Added ${result.added} items from ${result.recipes} planned recipes"
                    }
                )
            )
        }
    }
}
