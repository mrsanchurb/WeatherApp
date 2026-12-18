package com.example.weatherapp

import com.example.weatherapp.data.local.CachedWeatherEntity
import com.example.weatherapp.data.local.WeatherDao
import com.example.weatherapp.data.remote.ForecastApiService
import com.example.weatherapp.data.remote.ForecastResponseDto
import com.example.weatherapp.data.remote.GeocodingApiService
import com.example.weatherapp.data.remote.GeocodingResponseDto
import com.example.weatherapp.data.remote.OpenMeteoClient
import com.example.weatherapp.data.repository.DefaultWeatherRepository
import com.example.weatherapp.domain.CityLocation
import com.example.weatherapp.ui.WeatherUiState
import com.example.weatherapp.ui.WeatherViewModel
import java.io.IOException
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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/**
 * End-to-end Phase 5 MVP verification combining real [WeatherViewModel],
 * real [DefaultWeatherRepository], real Kotlinx Serialization JSON parsing,
 * and real domain formatters/mappers.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WeatherMvpVerificationTest {
  private val testDispatcher = StandardTestDispatcher()

  // 2026-12-18T02:30:00Z ->
  // America/Los_Angeles (UTC-8): 2026-12-17 18:30 (Thu)
  // Asia/Tokyo          (UTC+9): 2026-12-18 11:30 (Fri)
  private val fixedInstantMillis: Long =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }.parse("2026-12-18T02:30:00Z")!!.time

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun offlineMode_coldStartInAeroplaneModeShowsCachedForecastAndTimestampWithoutCrashing() = runTest {
    val dao = InMemoryWeatherDao()
    var offline = false
    val repository = DefaultWeatherRepository(
      geocodingApi = FakeGeocodingApi { OpenMeteoClient.json.decodeFromString("{}") },
      forecastApi = FakeForecastApi { _, _, _ ->
        if (offline) {
          throw IOException("Aeroplane mode enabled")
        }
        OpenMeteoClient.json.decodeFromString(sampleSevenDayTokyoJson())
      },
      weatherDao = dao,
      ioDispatcher = testDispatcher,
      clock = { fixedInstantMillis },
    )

    val tokyo = CityLocation(
      id = 1850147L,
      name = "Tokyo",
      latitude = 35.6895,
      longitude = 139.6917,
      country = "Japan",
      countryCode = "JP",
      admin1 = "Tokyo",
      timezone = "Asia/Tokyo",
    )

    // Session 1 (online): select Tokyo so it is cached in Room
    val onlineViewModel = WeatherViewModel(
      repository = repository,
      clock = { fixedInstantMillis },
      locale = Locale.US,
    )
    advanceUntilIdle()
    onlineViewModel.onCitySelected(tokyo)
    advanceUntilIdle()
    assertTrue(onlineViewModel.uiState.value is WeatherUiState.Success)

    // Session 2 (aeroplane mode): new ViewModel cold start loads cached forecast safely
    offline = true
    val offlineViewModel = WeatherViewModel(
      repository = repository,
      clock = { fixedInstantMillis },
      locale = Locale.US,
    )
    advanceUntilIdle()

    val state = offlineViewModel.uiState.value
    assertTrue("Expected cached Success state offline, got $state", state is WeatherUiState.Success)
    val success = state as WeatherUiState.Success
    assertEquals("Tokyo, Japan", success.cityDisplayName)
    assertEquals("Asia/Tokyo", success.timezone)
    assertEquals("11°C", success.currentTemperature)
    assertEquals("Dec 18, 11:30", success.lastUpdatedText)
    assertEquals(7, success.dailyForecast.size)
    assertFalse(success.isRefreshing)
    assertNotNull("Expected offline notice banner", success.refreshErrorMessage)
  }

  @Test
  fun badInput_nonExistentCitySearchShowsEmptyStateWithoutError() = runTest {
    val repository = DefaultWeatherRepository(
      geocodingApi = FakeGeocodingApi {
        // Open-Meteo omits "results" when no city matches
        OpenMeteoClient.json.decodeFromString("""{"generationtime_ms":0.42}""")
      },
      forecastApi = FakeForecastApi { _, _, _ ->
        OpenMeteoClient.json.decodeFromString(sampleSevenDayTokyoJson())
      },
      weatherDao = InMemoryWeatherDao(),
      ioDispatcher = testDispatcher,
      clock = { fixedInstantMillis },
    )

    val viewModel = WeatherViewModel(
      repository = repository,
      searchDebounceMillis = 350L,
      clock = { fixedInstantMillis },
      locale = Locale.US,
    )
    advanceUntilIdle()

    viewModel.searchCity("NonExistentCityZz999")
    advanceTimeBy(350L)
    advanceUntilIdle()

    val search = viewModel.uiState.value.search
    assertFalse(search.isSearching)
    assertTrue(search.results.isEmpty())
    assertTrue(search.noResultsFound)
    assertNull(search.errorMessage)
  }

  @Test
  fun formatting_temperaturesAndDatesAlignWithSelectedCityTimezone() = runTest {
    val dao = InMemoryWeatherDao()
    val repository = DefaultWeatherRepository(
      geocodingApi = FakeGeocodingApi { OpenMeteoClient.json.decodeFromString("{}") },
      forecastApi = FakeForecastApi { _, _, requestedTimezone ->
        if (requestedTimezone == "America/Los_Angeles") {
          OpenMeteoClient.json.decodeFromString(sampleSevenDayLosAngelesJson())
        } else {
          OpenMeteoClient.json.decodeFromString(sampleSevenDayTokyoJson())
        }
      },
      weatherDao = dao,
      ioDispatcher = testDispatcher,
      clock = { fixedInstantMillis },
    )

    val viewModel = WeatherViewModel(
      repository = repository,
      clock = { fixedInstantMillis },
      locale = Locale.US,
    )
    advanceUntilIdle()

    // Select Los Angeles (2026-12-17 18:30 local time)
    val losAngeles = CityLocation(
      id = 5368361L,
      name = "Los Angeles",
      latitude = 34.0522,
      longitude = -118.2437,
      country = "United States",
      countryCode = "US",
      admin1 = "California",
      timezone = "America/Los_Angeles",
    )
    viewModel.onCitySelected(losAngeles)
    advanceUntilIdle()

    val laState = viewModel.uiState.value as WeatherUiState.Success
    assertEquals("America/Los_Angeles", laState.timezone)
    assertEquals("0°C", laState.currentTemperature) // -0.2 rounds to 0°C, never -0°C
    assertEquals("Dec 17, 18:30", laState.lastUpdatedText)
    assertEquals("Today", laState.dailyForecast[0].dayLabel) // 2026-12-17 is Today in LA
    assertEquals("Fri", laState.dailyForecast[1].dayLabel)   // 2026-12-18 is Fri in LA
    assertEquals("20°", laState.dailyForecast[0].formattedHigh)
    assertEquals("11°", laState.dailyForecast[0].formattedLow)

    // Switch to Tokyo (2026-12-18 11:30 local time at the EXACT same UTC instant!)
    val tokyo = CityLocation(
      id = 1850147L,
      name = "Tokyo",
      latitude = 35.6895,
      longitude = 139.6917,
      country = "Japan",
      countryCode = "JP",
      admin1 = "Tokyo",
      timezone = "Asia/Tokyo",
    )
    viewModel.onCitySelected(tokyo)
    advanceUntilIdle()

    val tokyoState = viewModel.uiState.value as WeatherUiState.Success
    assertEquals("Asia/Tokyo", tokyoState.timezone)
    assertEquals("11°C", tokyoState.currentTemperature)
    assertEquals("Dec 18, 11:30", tokyoState.lastUpdatedText)
    assertEquals("Today", tokyoState.dailyForecast[0].dayLabel) // 2026-12-18 is Today in Tokyo
    assertEquals("Sat", tokyoState.dailyForecast[1].dayLabel)   // 2026-12-19 is Sat in Tokyo
  }

  @Test
  fun errorRecovery_failedFetchRecoversCleanlyOnRetry() = runTest {
    val dao = InMemoryWeatherDao()
    var failMode = "http500"
    val repository = DefaultWeatherRepository(
      geocodingApi = FakeGeocodingApi { OpenMeteoClient.json.decodeFromString("{}") },
      forecastApi = FakeForecastApi { _, _, _ ->
        when (failMode) {
          "http500" -> throw HttpException(
            Response.error<ForecastResponseDto>(
              500,
              "Internal Server Error".toResponseBody("text/plain".toMediaType()),
            ),
          )
          "io" -> throw IOException("Network dropped")
          else -> OpenMeteoClient.json.decodeFromString(sampleSevenDayTokyoJson())
        }
      },
      weatherDao = dao,
      ioDispatcher = testDispatcher,
      clock = { fixedInstantMillis },
    )

    val viewModel = WeatherViewModel(
      repository = repository,
      clock = { fixedInstantMillis },
      locale = Locale.US,
    )
    advanceUntilIdle()

    val tokyo = CityLocation(
      id = 1850147L,
      name = "Tokyo",
      latitude = 35.6895,
      longitude = 139.6917,
      country = "Japan",
      countryCode = "JP",
      admin1 = "Tokyo",
      timezone = "Asia/Tokyo",
    )

    // Attempt 1: HTTP 500 -> Error with Retry enabled
    viewModel.onCitySelected(tokyo)
    advanceUntilIdle()
    val errorState = viewModel.uiState.value
    assertTrue(errorState is WeatherUiState.Error)
    assertTrue((errorState as WeatherUiState.Error).canRetry)
    assertTrue(errorState.message.contains("500"))

    // Attempt 2: Retry succeeds -> Success with 7-day forecast cached
    failMode = "ok"
    viewModel.refresh()
    advanceUntilIdle()
    val recovered = viewModel.uiState.value
    assertTrue(recovered is WeatherUiState.Success)
    val success = recovered as WeatherUiState.Success
    assertEquals("Tokyo, Japan", success.cityDisplayName)
    assertEquals(7, success.dailyForecast.size)
    assertNull(success.refreshErrorMessage)
    assertNotNull(dao.getCachedWeather())

    // Attempt 3: Refresh fails offline -> keeps Success + shows banner; Retry clears banner
    failMode = "io"
    viewModel.refresh()
    advanceUntilIdle()
    val offlineBannerState = viewModel.uiState.value as WeatherUiState.Success
    assertNotNull(offlineBannerState.refreshErrorMessage)

    failMode = "ok"
    viewModel.refresh()
    advanceUntilIdle()
    val recoveredAgain = viewModel.uiState.value as WeatherUiState.Success
    assertNull(recoveredAgain.refreshErrorMessage)
  }

  private fun sampleSevenDayTokyoJson(): String =
    """
    {
      "latitude": 35.6895,
      "longitude": 139.6917,
      "timezone": "Asia/Tokyo",
      "current": {
        "time": "2026-12-18T11:30",
        "temperature_2m": 10.8,
        "weather_code": 0
      },
      "daily": {
        "time": [
          "2026-12-18",
          "2026-12-19",
          "2026-12-20",
          "2026-12-21",
          "2026-12-22",
          "2026-12-23",
          "2026-12-24"
        ],
        "temperature_2m_max": [14.2, 13.5, 12.1, 15.0, 11.4, 10.2, 13.8],
        "temperature_2m_min": [5.1, 4.8, 3.9, 6.2, 4.0, 2.5, 5.0],
        "weather_code": [0, 2, 61, 1, 3, 71, 0]
      }
    }
    """.trimIndent()

  private fun sampleSevenDayLosAngelesJson(): String =
    """
    {
      "latitude": 34.0522,
      "longitude": -118.2437,
      "timezone": "America/Los_Angeles",
      "current": {
        "time": "2026-12-17T18:30",
        "temperature_2m": -0.2,
        "weather_code": 1
      },
      "daily": {
        "time": [
          "2026-12-17",
          "2026-12-18",
          "2026-12-19",
          "2026-12-20",
          "2026-12-21",
          "2026-12-22",
          "2026-12-23"
        ],
        "temperature_2m_max": [19.6, 21.1, 18.4, 20.0, 17.5, 19.2, 22.0],
        "temperature_2m_min": [10.8, 11.4, 9.7, 10.2, 8.9, 10.1, 12.3],
        "weather_code": [1, 0, 2, 0, 61, 0, 0]
      }
    }
    """.trimIndent()

  private class FakeGeocodingApi(
    private val handler: suspend (String) -> GeocodingResponseDto,
  ) : GeocodingApiService {
    override suspend fun searchCities(
      name: String,
      count: Int,
      language: String,
    ): GeocodingResponseDto = handler(name)
  }

  private class FakeForecastApi(
    private val handler: suspend (Double, Double, String) -> ForecastResponseDto,
  ) : ForecastApiService {
    override suspend fun getForecast(
      latitude: Double,
      longitude: Double,
      current: String,
      daily: String,
      forecastDays: Int,
      timezone: String,
    ): ForecastResponseDto = handler(latitude, longitude, timezone)
  }

  private class InMemoryWeatherDao : WeatherDao {
    private val flow = MutableStateFlow<CachedWeatherEntity?>(null)

    override suspend fun getCachedWeather(): CachedWeatherEntity? = flow.value

    override fun observeCachedWeather(): Flow<CachedWeatherEntity?> = flow

    override suspend fun upsertCachedWeather(entity: CachedWeatherEntity) {
      flow.value = entity
    }

    override suspend fun clearCache() {
      flow.value = null
    }
  }
}
