package com.example.weatherapp.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.weatherapp.data.repository.DefaultWeatherRepository
import com.example.weatherapp.data.repository.WeatherRepository
import com.example.weatherapp.domain.CityLocation
import com.example.weatherapp.domain.TemperatureFormatter
import com.example.weatherapp.domain.WeatherDateFormatter
import com.example.weatherapp.domain.WeatherForecast
import com.example.weatherapp.domain.WeatherResult
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WeatherViewModel(
  private val repository: WeatherRepository,
  private val searchDebounceMillis: Long = DEFAULT_SEARCH_DEBOUNCE_MILLIS,
  private val clock: () -> Long = System::currentTimeMillis,
  private val locale: Locale = Locale.getDefault(),
) : ViewModel() {

  private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading())
  val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

  private var searchJob: Job? = null
  private var fetchJob: Job? = null
  private var lastAttemptedCity: CityLocation? = null

  init {
    loadInitialWeather()
  }

  private fun loadInitialWeather() {
    fetchJob?.cancel()
    fetchJob = viewModelScope.launch {
      val cached = repository.getCachedForecast()
      if (cached == null) {
        _uiState.update { current ->
          WeatherUiState.Error(
            message = EMPTY_CACHE_PROMPT,
            canRetry = false,
            search = current.search,
          )
        }
        return@launch
      }

      lastAttemptedCity = cached.city
      _uiState.update { current ->
        cached.toSuccessState(
          isRefreshing = true,
          refreshErrorMessage = null,
          search = current.search,
        )
      }

      when (val result = repository.fetchAndCacheForecast(cached.city)) {
        is WeatherResult.Success -> {
          _uiState.update { current ->
            result.data.toSuccessState(
              isRefreshing = false,
              refreshErrorMessage = null,
              search = current.search,
            )
          }
        }
        is WeatherResult.Error -> {
          _uiState.update { current ->
            when (current) {
              is WeatherUiState.Success -> current.copy(
                isRefreshing = false,
                refreshErrorMessage = result.message,
              )
              else -> cached.toSuccessState(
                isRefreshing = false,
                refreshErrorMessage = result.message,
                search = current.search,
              )
            }
          }
        }
      }
    }
  }

  fun searchCity(query: String) {
    searchJob?.cancel()

    val trimmed = query.trim()
    if (trimmed.isEmpty()) {
      updateSearch {
        CitySearchUiState(query = query)
      }
      return
    }

    updateSearch { current ->
      current.copy(
        query = query,
        isSearching = true,
        errorMessage = null,
        noResultsFound = false,
      )
    }

    searchJob = viewModelScope.launch {
      delay(searchDebounceMillis)
      when (val result = repository.searchCities(trimmed)) {
        is WeatherResult.Success -> {
          updateSearch { current ->
            current.copy(
              isSearching = false,
              results = result.data,
              errorMessage = null,
              noResultsFound = result.data.isEmpty(),
            )
          }
        }
        is WeatherResult.Error -> {
          updateSearch { current ->
            current.copy(
              isSearching = false,
              results = emptyList(),
              errorMessage = result.message,
              noResultsFound = false,
            )
          }
        }
      }
    }
  }

  fun clearSearch() {
    searchJob?.cancel()
    updateSearch { CitySearchUiState() }
  }

  fun onCitySelected(city: CityLocation) {
    searchJob?.cancel()
    lastAttemptedCity = city
    fetchJob?.cancel()

    _uiState.value = WeatherUiState.Loading(search = CitySearchUiState())
    fetchJob = viewModelScope.launch {
      when (val result = repository.fetchAndCacheForecast(city)) {
        is WeatherResult.Success -> {
          _uiState.update { current ->
            result.data.toSuccessState(
              isRefreshing = false,
              refreshErrorMessage = null,
              search = current.search,
            )
          }
        }
        is WeatherResult.Error -> {
          _uiState.update { current ->
            WeatherUiState.Error(
              message = result.message,
              canRetry = true,
              search = current.search,
            )
          }
        }
      }
    }
  }

  fun refresh() {
    val currentState = _uiState.value
    when (currentState) {
      is WeatherUiState.Success -> {
        lastAttemptedCity = currentState.city
        fetchJob?.cancel()
        _uiState.value = currentState.copy(
          isRefreshing = true,
          refreshErrorMessage = null,
        )
        fetchJob = viewModelScope.launch {
          when (val result = repository.fetchAndCacheForecast(currentState.city)) {
            is WeatherResult.Success -> {
              _uiState.update { latest ->
                result.data.toSuccessState(
                  isRefreshing = false,
                  refreshErrorMessage = null,
                  search = latest.search,
                )
              }
            }
            is WeatherResult.Error -> {
              _uiState.update { latest ->
                when (latest) {
                  is WeatherUiState.Success -> latest.copy(
                    isRefreshing = false,
                    refreshErrorMessage = result.message,
                  )
                  else -> WeatherUiState.Error(
                    message = result.message,
                    canRetry = true,
                    search = latest.search,
                  )
                }
              }
            }
          }
        }
      }

      is WeatherUiState.Error -> {
        val cityToRetry = lastAttemptedCity
        if (cityToRetry != null) {
          onCitySelected(cityToRetry)
        } else {
          loadInitialWeather()
        }
      }

      is WeatherUiState.Loading -> Unit
    }
  }

  fun dismissRefreshError() {
    _uiState.update { current ->
      when (current) {
        is WeatherUiState.Success -> current.copy(refreshErrorMessage = null)
        else -> current
      }
    }
  }

  private fun updateSearch(transform: (CitySearchUiState) -> CitySearchUiState) {
    _uiState.update { current ->
      val updatedSearch = transform(current.search)
      when (current) {
        is WeatherUiState.Loading -> current.copy(search = updatedSearch)
        is WeatherUiState.Success -> current.copy(search = updatedSearch)
        is WeatherUiState.Error -> current.copy(search = updatedSearch)
      }
    }
  }

  private fun WeatherForecast.toSuccessState(
    isRefreshing: Boolean,
    refreshErrorMessage: String?,
    search: CitySearchUiState,
  ): WeatherUiState.Success {
    val nowMillis = clock()
    return WeatherUiState.Success(
      city = city,
      cityDisplayName = city.displayLabel().ifBlank { city.name },
      timezone = timezone,
      currentTemperature = TemperatureFormatter.formatCelsius(current.temperatureCelsius),
      conditionLabel = current.condition.label,
      conditionIconKey = current.condition.iconKey,
      lastUpdatedText = WeatherDateFormatter.formatLastUpdated(
        epochMillis = lastUpdatedMillis,
        timezoneId = timezone,
        locale = locale,
      ),
      lastUpdatedMillis = lastUpdatedMillis,
      dailyForecast = daily.map { day ->
        DailyForecastUiItem(
          date = day.date,
          dayLabel = WeatherDateFormatter.formatDayLabel(
            isoDate = day.date,
            timezoneId = timezone,
            nowMillis = nowMillis,
            locale = locale,
          ),
          shortDate = WeatherDateFormatter.formatShortDate(
            isoDate = day.date,
            timezoneId = timezone,
            locale = locale,
          ),
          conditionLabel = day.condition.label,
          iconKey = day.condition.iconKey,
          formattedHigh = TemperatureFormatter.formatDegree(day.maxTemperatureCelsius),
          formattedLow = TemperatureFormatter.formatDegree(day.minTemperatureCelsius),
        )
      },
      isRefreshing = isRefreshing,
      refreshErrorMessage = refreshErrorMessage,
      search = search,
    )
  }

  companion object {
    const val DEFAULT_SEARCH_DEBOUNCE_MILLIS = 350L
    const val EMPTY_CACHE_PROMPT = "Search for a city to view the local weather forecast."

    fun factory(context: Context): ViewModelProvider.Factory {
      val appContext = context.applicationContext
      return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          require(modelClass.isAssignableFrom(WeatherViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
          }
          return WeatherViewModel(
            repository = DefaultWeatherRepository.create(appContext),
          ) as T
        }
      }
    }
  }
}
