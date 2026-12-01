package com.example.habittracker.data

import com.example.habittracker.data.remote.WeatherApi
import com.example.habittracker.data.remote.toModel
import com.example.habittracker.model.City
import com.example.habittracker.model.WeatherReport

class WeatherRepository(private val api: WeatherApi) {
    suspend fun searchCities(name: String): Result<List<City>> = safeApiCall {
        api.searchCities(name, SEARCH_LIMIT).results.orEmpty().map { it.toModel() }
    }

    suspend fun loadWeather(city: City): Result<WeatherReport> = safeApiCall {
        api.getForecast(
            latitude = city.latitude,
            longitude = city.longitude,
            current = CURRENT_FIELDS,
            daily = DAILY_FIELDS,
            timezone = "auto",
            forecastDays = FORECAST_DAYS
        ).toModel(city)
    }

    companion object {
        private const val SEARCH_LIMIT = 5
        private const val FORECAST_DAYS = 7
        private const val CURRENT_FIELDS =
            "temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code"
        private const val DAILY_FIELDS =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
    }
}
