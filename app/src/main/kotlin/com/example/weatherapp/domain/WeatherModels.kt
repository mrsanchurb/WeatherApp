package com.example.weatherapp.domain

data class CityLocation(
  val id: Long,
  val name: String,
  val latitude: Double,
  val longitude: Double,
  val country: String? = null,
  val countryCode: String? = null,
  val admin1: String? = null,
  val timezone: String? = null,
) {
  fun displayLabel(): String =
    listOfNotNull(
      name.takeIf { it.isNotBlank() },
      admin1?.takeIf { it.isNotBlank() && !it.equals(name, ignoreCase = true) },
      country?.takeIf { it.isNotBlank() },
    ).joinToString(", ")
}

data class WeatherCondition(
  val code: Int,
  val label: String,
  val iconKey: String,
)

data class CurrentWeather(
  val time: String,
  val temperatureCelsius: Double,
  val condition: WeatherCondition,
)

data class DailyForecast(
  val date: String,
  val maxTemperatureCelsius: Double,
  val minTemperatureCelsius: Double,
  val condition: WeatherCondition,
)

data class WeatherForecast(
  val city: CityLocation,
  val timezone: String,
  val current: CurrentWeather,
  val daily: List<DailyForecast>,
  val lastUpdatedMillis: Long,
)
