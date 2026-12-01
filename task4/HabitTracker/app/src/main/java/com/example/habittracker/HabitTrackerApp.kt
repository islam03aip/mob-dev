package com.example.habittracker

import android.app.Application
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.data.WeatherRepository
import com.example.habittracker.data.local.AppDatabase
import com.example.habittracker.data.remote.ApiClient

class HabitTrackerApp : Application() {
    val repository: HabitRepository by lazy {
        HabitRepository(AppDatabase.get(this).habitDao())
    }

    val weatherRepository: WeatherRepository by lazy {
        WeatherRepository(ApiClient.weatherApi)
    }
}
