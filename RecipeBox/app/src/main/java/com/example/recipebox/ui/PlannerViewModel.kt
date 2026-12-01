package com.example.recipebox.ui

import androidx.lifecycle.viewModelScope
import com.example.recipebox.data.AuthRepository
import com.example.recipebox.data.PlannerRepository
import com.example.recipebox.model.DayPlan
import com.example.recipebox.model.MealSlot
import java.time.LocalDate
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

data class PlannerUiState(
    val days: List<DayPlan> = emptyList(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class PlannerViewModel(
    private val planner: PlannerRepository,
    private val auth: AuthRepository
) : EventViewModel() {
    private val today = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<PlannerUiState> = combine(
        auth.userFlow.map { it?.uid }.distinctUntilChanged(),
        today
    ) { uid, start -> uid to start }
        .flatMapLatest { (uid, start) ->
            if (uid == null) {
                flowOf(PlannerUiState(isLoading = false))
            } else {
                planner.observeWeek(uid, start, DAYS).map { items ->
                    PlannerUiState(
                        days = (0 until DAYS).map { offset ->
                            val date = start.plusDays(offset.toLong())
                            DayPlan(date, items.filter { it.date == date }.sortedBy { it.slot.ordinal })
                        },
                        isLoading = false
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlannerUiState())

    fun onVisible() {
        today.value = LocalDate.now()
    }

    fun move(id: Long, date: LocalDate, slot: MealSlot) {
        val uid = auth.currentUid() ?: return
        viewModelScope.launch {
            planner.update(uid, id, date, slot)
            send(UiEvent.Message("Meal updated"))
        }
    }

    fun remove(id: Long) {
        val uid = auth.currentUid() ?: return
        viewModelScope.launch {
            planner.remove(uid, id)
            send(UiEvent.Message("Meal removed from plan"))
        }
    }

    companion object {
        const val DAYS = 7
    }
}
