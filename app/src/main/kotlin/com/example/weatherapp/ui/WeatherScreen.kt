package com.example.weatherapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.weatherapp.domain.CityLocation
import com.example.weatherapp.domain.WeatherCodeMapper
import com.example.weatherapp.ui.components.CitySearchBar
import com.example.weatherapp.ui.components.CurrentWeatherCard
import com.example.weatherapp.ui.components.DailyForecastRow
import com.example.weatherapp.ui.components.RefreshErrorBanner
import com.example.weatherapp.ui.components.WeatherErrorView
import com.example.weatherapp.ui.components.WeatherLoadingView
import com.example.weatherapp.ui.theme.WeatherAppTheme

@Composable
fun WeatherScreen(
  viewModel: WeatherViewModel,
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  WeatherScreenContent(
    uiState = uiState,
    onSearchQueryChange = viewModel::searchCity,
    onClearSearch = viewModel::clearSearch,
    onCitySelected = viewModel::onCitySelected,
    onRefresh = viewModel::refresh,
    onRetry = viewModel::refresh,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreenContent(
  uiState: WeatherUiState,
  onSearchQueryChange: (String) -> Unit,
  onClearSearch: () -> Unit,
  onCitySelected: (CityLocation) -> Unit,
  onRefresh: () -> Unit,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      CenterAlignedTopAppBar(
        title = {
          Text(
            text = "Local Weather",
            fontWeight = FontWeight.SemiBold,
          )
        },
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp),
    ) {
      CitySearchBar(
        searchState = uiState.search,
        onSearchQueryChange = onSearchQueryChange,
        onClearSearch = onClearSearch,
        onCitySelected = onCitySelected,
      )

      Spacer(modifier = Modifier.height(12.dp))

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
      ) {
        when (uiState) {
          is WeatherUiState.Loading -> {
            WeatherLoadingView()
          }

          is WeatherUiState.Error -> {
            WeatherErrorView(
              message = uiState.message,
              canRetry = uiState.canRetry,
              onRetry = onRetry,
            )
          }

          is WeatherUiState.Success -> {
            WeatherSuccessContent(
              state = uiState,
              onRefresh = onRefresh,
              onRetry = onRetry,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WeatherSuccessContent(
  state: WeatherUiState.Success,
  onRefresh: () -> Unit,
  onRetry: () -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item(key = "current_weather_card") {
      CurrentWeatherCard(
        cityDisplayName = state.cityDisplayName,
        timezone = state.timezone,
        currentTemperature = state.currentTemperature,
        conditionLabel = state.conditionLabel,
        conditionIconKey = state.conditionIconKey,
        lastUpdatedText = state.lastUpdatedText,
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
      )
    }

    if (state.refreshErrorMessage != null) {
      item(key = "refresh_error_banner") {
        RefreshErrorBanner(
          message = state.refreshErrorMessage,
          onRetry = onRetry,
        )
      }
    }

    item(key = "forecast_header") {
      Text(
        text = "7-Day Forecast",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
      )
    }

    items(
      items = state.dailyForecast,
      key = { it.date },
    ) { dayItem ->
      DailyForecastRow(item = dayItem)
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun WeatherScreenSuccessPreview() {
  WeatherAppTheme {
    WeatherScreenContent(
      uiState = WeatherUiState.Success(
        city = CityLocation(
          id = 1L,
          name = "London",
          latitude = 51.5085,
          longitude = -0.1257,
          country = "United Kingdom",
          timezone = "Europe/London",
        ),
        cityDisplayName = "London, United Kingdom",
        timezone = "Europe/London",
        currentTemperature = "12°C",
        conditionLabel = "Partly cloudy",
        conditionIconKey = WeatherCodeMapper.ICON_CLOUDY,
        lastUpdatedText = "Dec 17, 14:30",
        lastUpdatedMillis = 0L,
        dailyForecast = listOf(
          DailyForecastUiItem("2026-12-17", "Today", "Dec 17", "Partly cloudy", WeatherCodeMapper.ICON_CLOUDY, "13°", "6°"),
          DailyForecastUiItem("2026-12-18", "Fri", "Dec 18", "Rain", WeatherCodeMapper.ICON_RAIN, "11°", "5°"),
          DailyForecastUiItem("2026-12-19", "Sat", "Dec 19", "Clear / Sunny", WeatherCodeMapper.ICON_CLEAR, "14°", "7°"),
        ),
      ),
      onSearchQueryChange = {},
      onClearSearch = {},
      onCitySelected = {},
      onRefresh = {},
      onRetry = {},
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun WeatherScreenErrorPreview() {
  WeatherAppTheme {
    WeatherScreenContent(
      uiState = WeatherUiState.Error(
        message = "No internet connection. Check your network and try again.",
        canRetry = true,
      ),
      onSearchQueryChange = {},
      onClearSearch = {},
      onCitySelected = {},
      onRefresh = {},
      onRetry = {},
    )
  }
}
