package com.example.habittracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.habittracker.model.City
import com.example.habittracker.model.DailyForecast
import com.example.habittracker.model.WeatherReport
import com.example.habittracker.model.outdoorAdvice
import com.example.habittracker.model.weatherDescription
import com.example.habittracker.ui.SearchState
import com.example.habittracker.ui.WeatherState
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun WeatherScreen(
    weather: WeatherState,
    search: SearchState,
    onSearch: (String) -> Unit,
    onSelectCity: (City) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Weather", style = MaterialTheme.typography.headlineMedium)
            Text("Check the forecast before planning outdoor habits", style = MaterialTheme.typography.bodyMedium)
        }
        item {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search city") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { onSearch(query) }, enabled = !search.isSearching) { Text("Search") }
            }
        }
        if (search.isSearching) {
            item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        }
        search.message?.let { message ->
            item { Text(message, color = MaterialTheme.colorScheme.error) }
        }
        if (search.results.isNotEmpty()) {
            item { Text("Select a city", style = MaterialTheme.typography.titleMedium) }
            items(search.results, key = { "city-${it.id}" }) { city ->
                Card(
                    onClick = {
                        query = ""
                        onSelectCity(city)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(city.name, style = MaterialTheme.typography.titleMedium)
                        Text(city.subtitle, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        when (weather) {
            WeatherState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is WeatherState.Error -> item {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        weather.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    Button(onClick = onRefresh, modifier = Modifier.padding(top = 16.dp)) { Text("Retry") }
                }
            }

            is WeatherState.Success -> {
                if (weather.isRefreshing) {
                    item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                }
                item { CurrentWeatherCard(weather.report) }
                item { AdviceCard(outdoorAdvice(weather.report)) }
                item { Text("7-day forecast", style = MaterialTheme.typography.titleMedium) }
                items(weather.report.daily, key = { "day-${it.date}" }) { day ->
                    ForecastRow(day, isToday = day == weather.report.daily.first())
                }
                item {
                    OutlinedButton(onClick = onRefresh, enabled = !weather.isRefreshing) { Text("Refresh") }
                }
            }
        }
    }
}

@Composable
private fun CurrentWeatherCard(report: WeatherReport, modifier: Modifier = Modifier) {
    val current = report.current
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(report.city.name, style = MaterialTheme.typography.titleLarge)
            Text(report.city.subtitle, style = MaterialTheme.typography.bodySmall)
            Text(
                formatTemp(current.temperature),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(weatherDescription(current.weatherCode), style = MaterialTheme.typography.titleMedium)
            InfoRow("Feels like", formatTemp(current.feelsLike))
            InfoRow("Humidity", "${current.humidity}%")
            InfoRow("Wind", "${current.windSpeed.roundToInt()} km/h")
        }
    }
}

@Composable
private fun AdviceCard(text: String, modifier: Modifier = Modifier) {
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("For your habits today", style = MaterialTheme.typography.labelLarge)
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun ForecastRow(day: DailyForecast, isToday: Boolean, modifier: Modifier = Modifier) {
    val formatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d") }
    Card(modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (isToday) "Today" else day.date.format(formatter),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(weatherDescription(day.weatherCode), style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${formatTemp(day.maxTemp)} / ${formatTemp(day.minTemp)}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text("Rain chance ${day.precipitationChance}%", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun formatTemp(value: Double): String = "${value.roundToInt()}°C"
