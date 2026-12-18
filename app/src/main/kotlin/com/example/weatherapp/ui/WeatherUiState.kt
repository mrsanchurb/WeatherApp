package com.example.weatherapp.ui

import com.example.weatherapp.domain.CityLocation

data class CitySearchUiState(
  val query: String = "",
  val isSearching: Boolean = false,
  val results: List<CityLocation> = emptyList(),
  val errorMessage: String? = null,
  val noResultsFound: Boolean = false,
)

data class DailyForecastUiItem(
  val date: String,
  val dayLabel: String,
  val shortDate: String,
  val conditionLabel: String,
  val iconKey: String,
  val formattedHigh: String,
  val formattedLow: String,
)

sealed interface WeatherUiState {
  val search: CitySearchUiState

  data class Loading(
    override val search: CitySearchUiState = CitySearchUiState(),
  ) : WeatherUiState

  data class Success(
    val city: CityLocation,
    val cityDisplayName: String,
    val timezone: String,
    val currentTemperature: String,
    val conditionLabel: String,
    val conditionIconKey: String,
    val lastUpdatedText: String,
    val lastUpdatedMillis: Long,
    val dailyForecast: List<DailyForecastUiItem>,
    val isRefreshing: Boolean = false,
    val refreshErrorMessage: String? = null,
    override val search: CitySearchUiState = CitySearchUiState(),
  ) : WeatherUiState

  data class Error(
    val message: String,
    val canRetry: Boolean = true,
    override val search: CitySearchUiState = CitySearchUiState(),
  ) : WeatherUiState
}
