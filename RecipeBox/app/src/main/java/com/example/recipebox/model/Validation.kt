package com.example.recipebox.model

object Validation {
    const val MAX_NAME = 30
    const val MAX_NOTE = 200
    const val MAX_ITEM_NAME = 40
    const val MAX_MEASURE = 30

    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun email(value: String): String? {
        val trimmed = value.trim()
        return when {
            trimmed.isEmpty() -> "Email cannot be empty"
            !emailRegex.matches(trimmed) -> "Enter a valid email address"
            else -> null
        }
    }

    fun newPassword(value: String): String? = when {
        value.length < 6 -> "Password must have at least 6 characters"
        value.length > 64 -> "Password must be at most 64 characters"
        else -> null
    }

    fun displayName(value: String): String? {
        val trimmed = value.trim()
        return when {
            trimmed.length < 2 -> "Name must have at least 2 characters"
            trimmed.length > MAX_NAME -> "Name must be at most $MAX_NAME characters"
            else -> null
        }
    }

    fun note(value: String): String? =
        if (value.trim().length > MAX_NOTE) "Note must be at most $MAX_NOTE characters" else null

    fun itemName(value: String): String? {
        val trimmed = value.trim()
        return when {
            trimmed.length < 2 -> "Item name must have at least 2 characters"
            trimmed.length > MAX_ITEM_NAME -> "Item name must be at most $MAX_ITEM_NAME characters"
            else -> null
        }
    }

    fun measure(value: String): String? =
        if (value.trim().length > MAX_MEASURE) "Quantity must be at most $MAX_MEASURE characters" else null
}
