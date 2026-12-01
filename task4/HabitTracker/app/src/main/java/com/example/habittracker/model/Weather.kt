package com.example.habittracker.model

import java.time.LocalDate

data class City(
    val id: Long,
    val name: String,
    val region: String?,
    val country: String,
    val latitude: Double,
    val longitude: Double
) {
    val subtitle: String get() = listOfNotNull(region, country).joinToString(", ")
}

data class CurrentWeather(
    val temperature: Double,
    val feelsLike: Double,
    val humidity: Int,
    val windSpeed: Double,
    val weatherCode: Int
)

data class DailyForecast(
    val date: LocalDate,
    val weatherCode: Int,
    val maxTemp: Double,
    val minTemp: Double,
    val precipitationChance: Int
)

data class WeatherReport(
    val city: City,
    val current: CurrentWeather,
    val daily: List<DailyForecast>
)

val DEFAULT_CITY = City(
    id = 1526384,
    name = "Almaty",
    region = "Almaty",
    country = "Kazakhstan",
    latitude = 43.25,
    longitude = 76.95
)

fun weatherDescription(code: Int): String = when (code) {
    0 -> "Clear sky"
    1 -> "Mainly clear"
    2 -> "Partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog"
    51, 53, 55 -> "Drizzle"
    56, 57 -> "Freezing drizzle"
    61 -> "Light rain"
    63 -> "Moderate rain"
    65 -> "Heavy rain"
    66, 67 -> "Freezing rain"
    71 -> "Light snow"
    73 -> "Moderate snow"
    75 -> "Heavy snow"
    77 -> "Snow grains"
    80, 81, 82 -> "Rain showers"
    85, 86 -> "Snow showers"
    95 -> "Thunderstorm"
    96, 99 -> "Thunderstorm with hail"
    else -> "Unknown"
}

private fun isWet(code: Int): Boolean =
    code in 51..67 || code in 71..77 || code in 80..86 || code >= 95

fun outdoorAdvice(report: WeatherReport): String {
    val current = report.current
    val rainChance = report.daily.firstOrNull()?.precipitationChance ?: 0
    return when {
        current.weatherCode >= 95 ->
            "Thunderstorms are possible. Keep your habits indoors today, such as reading or stretching."
        isWet(current.weatherCode) || rainChance >= 60 ->
            "Precipitation is likely today. Plan indoor habits, such as reading or stretching."
        current.temperature <= -10 ->
            "It is very cold. Keep outdoor habits short or move them indoors."
        current.temperature >= 33 ->
            "It is very hot. Do outdoor habits early in the morning or in the evening and drink water."
        current.windSpeed >= 40 ->
            "It is very windy. An indoor habit may be more comfortable today."
        else -> "Good conditions for outdoor habits like a walk."
    }
}
