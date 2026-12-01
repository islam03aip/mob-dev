package com.example.habittracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.habittracker.HabitTrackerApp
import com.example.habittracker.data.WeatherRepository
import com.example.habittracker.model.City
import com.example.habittracker.model.DEFAULT_CITY
import com.example.habittracker.model.WeatherReport
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface WeatherState {
    data object Loading : WeatherState
    data class Success(val report: WeatherReport, val isRefreshing: Boolean = false) : WeatherState
    data class Error(val message: String) : WeatherState
}

data class SearchState(
    val isSearching: Boolean = false,
    val results: List<City> = emptyList(),
    val message: String? = null
)

class WeatherViewModel(private val repository: WeatherRepository) : ViewModel() {
    private val _weather = MutableStateFlow<WeatherState>(WeatherState.Loading)
    val weather: StateFlow<WeatherState> = _weather.asStateFlow()

    private val _search = MutableStateFlow(SearchState())
    val search: StateFlow<SearchState> = _search.asStateFlow()

    private var city = DEFAULT_CITY
    private var weatherJob: Job? = null
    private var searchJob: Job? = null

    init {
        loadWeather(keepCurrent = false)
    }

    fun refresh() {
        loadWeather(keepCurrent = true)
    }

    fun selectCity(selected: City) {
        city = selected
        searchJob?.cancel()
        _search.value = SearchState()
        loadWeather(keepCurrent = false)
    }

    fun search(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _search.value = SearchState(message = "Enter at least 2 characters")
            return
        }
        searchJob?.cancel()
        _search.value = SearchState(isSearching = true)
        searchJob = viewModelScope.launch {
            repository.searchCities(trimmed)
                .onSuccess { cities ->
                    _search.value = SearchState(
                        results = cities,
                        message = if (cities.isEmpty()) "No cities found for \"$trimmed\"" else null
                    )
                }
                .onFailure { error ->
                    _search.value = SearchState(message = error.message)
                }
        }
    }

    private fun loadWeather(keepCurrent: Boolean) {
        weatherJob?.cancel()
        val current = _weather.value
        _weather.value = if (keepCurrent && current is WeatherState.Success) {
            current.copy(isRefreshing = true)
        } else {
            WeatherState.Loading
        }
        weatherJob = viewModelScope.launch {
            repository.loadWeather(city)
                .onSuccess { _weather.value = WeatherState.Success(it) }
                .onFailure { _weather.value = WeatherState.Error(it.message ?: "Unknown error") }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as HabitTrackerApp
                WeatherViewModel(app.weatherRepository)
            }
        }
    }
}
