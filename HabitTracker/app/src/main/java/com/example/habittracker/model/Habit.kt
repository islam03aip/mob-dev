package com.example.habittracker.model

import java.time.LocalDate

const val MAX_NAME = 30
const val MAX_GOAL = 50

data class Habit(val id: Long, val name: String, val goal: String, val createdAt: Long)

data class ActivityEntry(val id: Long, val message: String, val timestamp: Long)

data class DeletedHabit(val habit: Habit, val dates: Set<LocalDate>)

enum class HabitFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    DONE("Done")
}

data class HabitProgress(
    val currentStreak: Int,
    val bestStreak: Int,
    val completedLast30: Int,
    val total: Int
) {
    val rate30: Int get() = completedLast30 * 100 / 30
}

fun computeProgress(dates: Set<LocalDate>, today: LocalDate): HabitProgress {
    var day = if (today in dates) today else today.minusDays(1)
    var current = 0
    while (day in dates) {
        current++
        day = day.minusDays(1)
    }
    var best = 0
    var run = 0
    var previous: LocalDate? = null
    for (date in dates.sorted()) {
        run = if (previous != null && previous.plusDays(1) == date) run + 1 else 1
        best = maxOf(best, run)
        previous = date
    }
    val start = today.minusDays(29)
    val last30 = dates.count { !it.isBefore(start) && !it.isAfter(today) }
    return HabitProgress(current, best, last30, dates.size)
}

data class HabitInputErrors(val name: String? = null, val goal: String? = null) {
    val hasErrors: Boolean get() = name != null || goal != null
}

fun validateHabitInput(name: String, goal: String, existingNames: List<String>): HabitInputErrors {
    val trimmed = name.trim()
    val nameError = when {
        trimmed.isEmpty() -> "Name cannot be empty"
        trimmed.length < 2 -> "Name must have at least 2 characters"
        trimmed.length > MAX_NAME -> "Name must be at most $MAX_NAME characters"
        existingNames.any { it.trim().equals(trimmed, ignoreCase = true) } -> "A habit with this name already exists"
        else -> null
    }
    val goalError = if (goal.trim().length > MAX_GOAL) "Goal must be at most $MAX_GOAL characters" else null
    return HabitInputErrors(nameError, goalError)
}
