package com.example.habittracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.habittracker.HabitTrackerApp
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.model.ActivityEntry
import com.example.habittracker.model.DeletedHabit
import com.example.habittracker.model.Habit
import com.example.habittracker.model.HabitFilter
import com.example.habittracker.model.HabitProgress
import com.example.habittracker.model.computeProgress
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HabitItem(
    val habit: Habit,
    val dates: Set<LocalDate>,
    val doneToday: Boolean,
    val progress: HabitProgress
)

data class DayCount(val label: String, val count: Int)

data class UiMessage(val text: String, val canUndo: Boolean = false)

data class HabitUiState(
    val isLoading: Boolean = true,
    val items: List<HabitItem> = emptyList(),
    val allItems: List<HabitItem> = emptyList(),
    val filter: HabitFilter = HabitFilter.ALL,
    val total: Int = 0,
    val doneToday: Int = 0,
    val bestStreak: Int = 0,
    val lastSevenDays: List<DayCount> = emptyList(),
    val activity: List<ActivityEntry> = emptyList()
)

class HabitViewModel(private val repository: HabitRepository) : ViewModel() {
    private val filter = MutableStateFlow(HabitFilter.ALL)
    private val _messages = MutableSharedFlow<UiMessage>()
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()
    private var lastDeleted: DeletedHabit? = null

    val uiState: StateFlow<HabitUiState> = combine(
        repository.habits,
        repository.completions,
        filter,
        repository.activity
    ) { habits, completions, currentFilter, activity ->
        val today = LocalDate.now()
        val all = habits.map { habit ->
            val dates = completions[habit.id].orEmpty()
            HabitItem(habit, dates, today in dates, computeProgress(dates, today))
        }
        HabitUiState(
            isLoading = false,
            items = all.filter {
                when (currentFilter) {
                    HabitFilter.ALL -> true
                    HabitFilter.PENDING -> !it.doneToday
                    HabitFilter.DONE -> it.doneToday
                }
            },
            allItems = all,
            filter = currentFilter,
            total = all.size,
            doneToday = all.count { it.doneToday },
            bestStreak = all.maxOfOrNull { it.progress.bestStreak } ?: 0,
            lastSevenDays = (6 downTo 0).map { offset ->
                val day = today.minusDays(offset.toLong())
                DayCount(
                    label = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    count = all.count { day in it.dates }
                )
            },
            activity = activity
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HabitUiState())

    fun setFilter(newFilter: HabitFilter) {
        filter.value = newFilter
    }

    fun saveHabit(id: Long?, name: String, goal: String) {
        viewModelScope.launch {
            if (id == null) {
                repository.add(name, goal)
                _messages.emit(UiMessage("Habit added"))
            } else {
                repository.update(id, name, goal)
                _messages.emit(UiMessage("Changes saved"))
            }
        }
    }

    fun toggleToday(id: Long) {
        toggleDay(id, LocalDate.now())
    }

    fun toggleDay(id: Long, date: LocalDate) {
        if (date.isAfter(LocalDate.now())) return
        viewModelScope.launch { repository.toggle(id, date) }
    }

    fun deleteHabit(id: Long) {
        viewModelScope.launch {
            val deleted = repository.delete(id) ?: return@launch
            lastDeleted = deleted
            _messages.emit(UiMessage("Deleted \"${deleted.habit.name}\"", canUndo = true))
        }
    }

    fun undoDelete() {
        val deleted = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch {
            repository.restore(deleted)
            _messages.emit(UiMessage("Habit restored"))
        }
    }

    fun clearActivity() {
        viewModelScope.launch {
            repository.clearActivity()
            _messages.emit(UiMessage("Activity cleared"))
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as HabitTrackerApp
                HabitViewModel(app.repository)
            }
        }
    }
}
