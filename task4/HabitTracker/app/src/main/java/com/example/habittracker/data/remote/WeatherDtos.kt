package com.example.habittracker.data.remote

import com.example.habittracker.model.City
import com.example.habittracker.model.CurrentWeather
import com.example.habittracker.model.DailyForecast
import com.example.habittracker.model.WeatherReport
import com.google.gson.annotations.SerializedName
import java.time.LocalDate

data class GeocodingResponse(
    @SerializedName("results") val results: List<CityDto>?
)

data class CityDto(
    @SerializedName("id") val id: Long,
    @SerializedName("name") val name: String,
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double,
    @SerializedName("country") val country: String?,
    @SerializedName("admin1") val admin1: String?
)

data class ForecastResponse(
    @SerializedName("current") val current: CurrentDto,
    @SerializedName("daily") val daily: DailyDto
)

data class CurrentDto(
    @SerializedName("temperature_2m") val temperature: Double,
    @SerializedName("apparent_temperature") val feelsLike: Double,
    @SerializedName("relative_humidity_2m") val humidity: Int,
    @SerializedName("wind_speed_10m") val windSpeed: Double,
    @SerializedName("weather_code") val weatherCode: Int
)

data class DailyDto(
    @SerializedName("time") val time: List<String>,
    @SerializedName("weather_code") val weatherCode: List<Int>,
    @SerializedName("temperature_2m_max") val maxTemp: List<Double>,
    @SerializedName("temperature_2m_min") val minTemp: List<Double>,
    @SerializedName("precipitation_probability_max") val precipitationChance: List<Int?>
)

fun CityDto.toModel() = City(id, name, admin1, country.orEmpty(), latitude, longitude)

fun ForecastResponse.toModel(city: City) = WeatherReport(
    city = city,
    current = CurrentWeather(
        temperature = current.temperature,
        feelsLike = current.feelsLike,
        humidity = current.humidity,
        windSpeed = current.windSpeed,
        weatherCode = current.weatherCode
    ),
    daily = daily.time.indices.map { i ->
        DailyForecast(
            date = LocalDate.parse(daily.time[i]),
            weatherCode = daily.weatherCode[i],
            maxTemp = daily.maxTemp[i],
            minTemp = daily.minTemp[i],
            precipitationChance = daily.precipitationChance.getOrNull(i) ?: 0
        )
    }
)
