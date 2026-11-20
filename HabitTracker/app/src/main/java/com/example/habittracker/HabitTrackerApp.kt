package com.example.habittracker

import android.app.Application
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.data.local.AppDatabase

class HabitTrackerApp : Application() {
    val repository: HabitRepository by lazy {
        HabitRepository(AppDatabase.get(this).habitDao())
    }
}
