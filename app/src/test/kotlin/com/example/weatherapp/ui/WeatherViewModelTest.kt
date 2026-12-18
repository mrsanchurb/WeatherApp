package com.example.weatherapp.ui

import com.example.weatherapp.data.repository.WeatherRepository
import com.example.weatherapp.domain.CityLocation
import com.example.weatherapp.domain.CurrentWeather
import com.example.weatherapp.domain.DailyForecast
import com.example.weatherapp.domain.WeatherCodeMapper
import com.example.weatherapp.domain.WeatherForecast
import com.example.weatherapp.domain.WeatherResult
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {
  private val testDispatcher = StandardTestDispatcher()

  private val fixedNowMillis: Long = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
    timeZone = TimeZone.getTimeZone("UTC")
  }.parse("2026-12-17T14:00:00Z")!!.time

  private val tokyo = CityLocation(
    id = 1850147L,
    name = "Tokyo",
    latitude = 35.6895,
    longitude = 139.6917,
    country = "Japan",
    countryCode = "JP",
    admin1 = "Tokyo",
    timezone = "Asia/Tokyo",
  )

  private val cachedForecast = WeatherForecast(
    city = tokyo,
    timezone = "Asia/Tokyo",
    current = CurrentWeather(
      time = "2026-12-17T23:00",
      temperatureCelsius = 9.4,
      condition = WeatherCodeMapper.map(0),
    ),
    daily = listOf(
      DailyForecast("2026-12-17", 13.2, 4.8, WeatherCodeMapper.map(0)),
      DailyForecast("2026-12-18", 11.6, 5.1, WeatherCodeMapper.map(61)),
    ),
    lastUpdatedMillis = fixedNowMillis,
  )

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun startupWithNoCacheTransitionsToNonRetryableEmptyPrompt() = runTest {
    val repository = FakeWeatherRepository(cachedForecast = null)
    val viewModel = WeatherViewModel(
      repository = repository,
      clock = { fixedNowMillis },
      locale = Locale.US,
    )

    assertTrue(viewModel.uiState.value is WeatherUiState.Loading)
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertTrue(state is WeatherUiState.Error)
    val error = state as WeatherUiState.Error
    assertEquals(WeatherViewModel.EMPTY_CACHE_PROMPT, error.message)
    assertFalse(error.canRetry)
  }

  @Test
  fun startupWithCachedForecastShowsOfflineDataWhenRefreshFails() = runTest {
    val repository = FakeWeatherRepository(
      cachedForecast = cachedForecast,
      fetchHandler = { WeatherResult.Error("No internet connection.") },
    )
    val viewModel = WeatherViewModel(
      repository = repository,
      clock = { fixedNowMillis },
      locale = Locale.US,
    )

    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertTrue(state is WeatherUiState.Success)
    val success = state as WeatherUiState.Success
    assertEquals("Tokyo, Japan", success.cityDisplayName)
    assertEquals("Asia/Tokyo", success.timezone)
    assertEquals("9°C", success.currentTemperature)
    assertEquals("Dec 17, 23:00", success.lastUpdatedText)
    assertFalse(success.isRefreshing)
    assertEquals("No internet connection.", success.refreshErrorMessage)
    assertEquals(2, success.dailyForecast.size)
    assertEquals("Today", success.dailyForecast[0].dayLabel)
    assertEquals("Fri", success.dailyForecast[1].dayLabel)
  }

  @Test
  fun searchCityDebouncesRapidInputAndHandlesUnknownCity() = runTest {
    val repository = FakeWeatherRepository(
      searchHandler = { query ->
        if (query == "Tokyo") {
          WeatherResult.Success(listOf(tokyo))
        } else {
          WeatherResult.Success(emptyList())
        }
      },
    )
    val viewModel = WeatherViewModel(
      repository = repository,
      searchDebounceMillis = 350L,
      clock = { fixedNowMillis },
      locale = Locale.US,
    )
    advanceUntilIdle()

    viewModel.searchCity("T")
    advanceTimeBy(150L)
    viewModel.searchCity("To")
    advanceTimeBy(150L)
    viewModel.searchCity("Tokyo")
    assertEquals(0, repository.searchQueries.size)
    assertTrue(viewModel.uiState.value.search.isSearching)

    advanceTimeBy(350L)
    advanceUntilIdle()

    assertEquals(listOf("Tokyo"), repository.searchQueries)
    assertEquals(listOf(tokyo), viewModel.uiState.value.search.results)
    assertFalse(viewModel.uiState.value.search.isSearching)
    assertFalse(viewModel.uiState.value.search.noResultsFound)

    // Unknown city sets noResultsFound = true
    viewModel.searchCity("Atlantis999")
    advanceTimeBy(350L)
    advanceUntilIdle()

    assertTrue(viewModel.uiState.value.search.results.isEmpty())
    assertTrue(viewModel.uiState.value.search.noResultsFound)
    assertNull(viewModel.uiState.value.search.errorMessage)
  }

  @Test
  fun citySelectionErrorRecoversOnRefresh() = runTest {
    var shouldFail = true
    val repository = FakeWeatherRepository(
      fetchHandler = {
        if (shouldFail) {
          WeatherResult.Error("Temporary network failure")
        } else {
          WeatherResult.Success(cachedForecast)
        }
      },
    )
    val viewModel = WeatherViewModel(
      repository = repository,
      clock = { fixedNowMillis },
      locale = Locale.US,
    )
    advanceUntilIdle()

    viewModel.onCitySelected(tokyo)
    advanceUntilIdle()

    val failedState = viewModel.uiState.value
    assertTrue(failedState is WeatherUiState.Error)
    assertTrue((failedState as WeatherUiState.Error).canRetry)
    assertEquals("Temporary network failure", failedState.message)

    // Now network recovers and user taps Retry / refresh()
    shouldFail = false
    viewModel.refresh()
    advanceUntilIdle()

    val recoveredState = viewModel.uiState.value
    assertTrue(recoveredState is WeatherUiState.Success)
    assertEquals("Tokyo, Japan", (recoveredState as WeatherUiState.Success).cityDisplayName)
    assertNull(recoveredState.refreshErrorMessage)
  }

  @Test
  fun refreshFromSuccessUpdatesForecastAndClearsError() = runTest {
    val updatedForecast = cachedForecast.copy(
      current = cachedForecast.current.copy(temperatureCelsius = 14.0),
      lastUpdatedMillis = fixedNowMillis + 3_600_000L,
    )
    var callCount = 0
    val repository = FakeWeatherRepository(
      cachedForecast = cachedForecast,
      fetchHandler = {
        callCount += 1
        if (callCount == 1) {
          WeatherResult.Error("Initial offline error")
        } else {
          WeatherResult.Success(updatedForecast)
        }
      },
    )
    val viewModel = WeatherViewModel(
      repository = repository,
      clock = { fixedNowMillis },
      locale = Locale.US,
    )
    advanceUntilIdle()

    val offlineState = viewModel.uiState.value as WeatherUiState.Success
    assertNotNull(offlineState.refreshErrorMessage)
    assertEquals("9°C", offlineState.currentTemperature)

    viewModel.refresh()
    advanceUntilIdle()

    val refreshedState = viewModel.uiState.value as WeatherUiState.Success
    assertNull(refreshedState.refreshErrorMessage)
    assertFalse(refreshedState.isRefreshing)
    assertEquals("14°C", refreshedState.currentTemperature)
    assertEquals("Dec 18, 00:00", refreshedState.lastUpdatedText)
  }

  private class FakeWeatherRepository(
    private var cachedForecast: WeatherForecast? = null,
    private val searchHandler: suspend (String) -> WeatherResult<List<CityLocation>> = {
      WeatherResult.Success(emptyList())
    },
    private val fetchHandler: suspend (CityLocation) -> WeatherResult<WeatherForecast> = {
      WeatherResult.Error("Unconfigured fetch")
    },
  ) : WeatherRepository {
    val searchQueries = mutableListOf<String>()
    private val cacheFlow = MutableStateFlow(cachedForecast)

    override suspend fun getCachedForecast(): WeatherForecast? = cachedForecast

    override fun observeCachedForecast(): Flow<WeatherForecast?> = cacheFlow

    override suspend fun searchCities(query: String): WeatherResult<List<CityLocation>> {
      searchQueries.add(query)
      return searchHandler(query)
    }

    override suspend fun fetchAndCacheForecast(city: CityLocation): WeatherResult<WeatherForecast> {
      val result = fetchHandler(city)
      if (result is WeatherResult.Success) {
        cachedForecast = result.data
        cacheFlow.value = result.data
      }
      return result
    }

    override suspend fun refreshCachedForecast(): WeatherResult<WeatherForecast> {
      val cached = cachedForecast ?: return WeatherResult.Error("No saved city")
      return fetchAndCacheForecast(cached.city)
    }
  }
}
