package com.example.weatherapp.data.repository

import com.example.weatherapp.data.local.CachedWeatherEntity
import com.example.weatherapp.data.local.WeatherDao
import com.example.weatherapp.data.remote.CurrentWeatherDto
import com.example.weatherapp.data.remote.DailyForecastDto
import com.example.weatherapp.data.remote.ForecastApiService
import com.example.weatherapp.data.remote.ForecastResponseDto
import com.example.weatherapp.data.remote.GeocodingApiService
import com.example.weatherapp.data.remote.GeocodingResponseDto
import com.example.weatherapp.data.remote.GeocodingResultDto
import com.example.weatherapp.data.remote.OpenMeteoClient
import com.example.weatherapp.domain.CityLocation
import com.example.weatherapp.domain.WeatherResult
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherRepositoryTest {
  private val sampleCity = CityLocation(
    id = 2643743L,
    name = "London",
    latitude = 51.50853,
    longitude = -0.12574,
    country = "United Kingdom",
    countryCode = "GB",
    admin1 = "England",
    timezone = "Europe/London",
  )

  private val sampleForecastDto = ForecastResponseDto(
    latitude = 51.5,
    longitude = -0.12,
    timezone = "Europe/London",
    current = CurrentWeatherDto(
      time = "2026-12-17T14:00",
      temperature2m = 11.2,
      weatherCode = 2,
    ),
    daily = DailyForecastDto(
      time = listOf("2026-12-17", "2026-12-18", "2026-12-19"),
      temperature2mMax = listOf(13.0, 12.5, 10.1),
      temperature2mMin = listOf(6.0, 5.4, 4.2),
      weatherCode = listOf(2, 61, 0),
    ),
  )

  @Test
  fun searchCitiesReturnsMappedCitiesAndHandlesNullResults() = runTest {
    val geocodingApi = FakeGeocodingApiService(
      handler = { name ->
        if (name == "London") {
          GeocodingResponseDto(
            results = listOf(
              GeocodingResultDto(
                id = 2643743L,
                name = "London",
                latitude = 51.50853,
                longitude = -0.12574,
                country = "United Kingdom",
                countryCode = "GB",
                admin1 = "England",
                timezone = "Europe/London",
              ),
            ),
          )
        } else {
          GeocodingResponseDto(results = null)
        }
      },
    )
    val repo = createRepository(geocodingApi = geocodingApi)

    val found = repo.searchCities("  London ")
    assertTrue(found is WeatherResult.Success)
    assertEquals(listOf(sampleCity), (found as WeatherResult.Success).data)

    val notFound = repo.searchCities("UnknownCityXYZ")
    assertTrue(notFound is WeatherResult.Success)
    assertTrue((notFound as WeatherResult.Success).data.isEmpty())

    val blank = repo.searchCities("   ")
    assertTrue(blank is WeatherResult.Success)
    assertTrue((blank as WeatherResult.Success).data.isEmpty())
    assertEquals(2, geocodingApi.callCount)
  }

  @Test
  fun searchCitiesReturnsErrorOnIoException() = runTest {
    val geocodingApi = FakeGeocodingApiService(
      handler = { throw IOException("No internet") },
    )
    val repo = createRepository(geocodingApi = geocodingApi)

    val result = repo.searchCities("Paris")
    assertTrue(result is WeatherResult.Error)
  }

  @Test
  fun fetchAndCacheForecastSavesToRoomAndReadsBackOffline() = runTest {
    val dao = FakeWeatherDao()
    val forecastApi = FakeForecastApiService(handler = { sampleForecastDto })
    val fixedNow = 1_797_551_000_000L
    val repo = createRepository(
      forecastApi = forecastApi,
      weatherDao = dao,
      clock = { fixedNow },
    )

    assertNull(repo.getCachedForecast())

    val fetchResult = repo.fetchAndCacheForecast(sampleCity)
    assertTrue(fetchResult is WeatherResult.Success)
    val forecast = (fetchResult as WeatherResult.Success).data
    assertEquals("London", forecast.city.name)
    assertEquals("Europe/London", forecast.timezone)
    assertEquals(11.2, forecast.current.temperatureCelsius, 0.001)
    assertEquals("ic_weather_cloudy", forecast.current.condition.iconKey)
    assertEquals(3, forecast.daily.size)
    assertEquals(fixedNow, forecast.lastUpdatedMillis)

    // Verify offline cache returns identical mapped forecast
    val cached = repo.getCachedForecast()
    assertNotNull(cached)
    assertEquals(forecast, cached)
  }

  @Test
  fun fetchFailurePreservesExistingCacheIntact() = runTest {
    val dao = FakeWeatherDao()
    var shouldFailWithHttp = false
    var shouldFailWithIo = false
    val forecastApi = FakeForecastApiService(
      handler = {
        when {
          shouldFailWithIo -> throw IOException("Offline")
          shouldFailWithHttp -> throw HttpException(
            Response.error<ForecastResponseDto>(
              503,
              "Service unavailable".toResponseBody("text/plain".toMediaType()),
            ),
          )
          else -> sampleForecastDto
        }
      },
    )
    val repo = createRepository(
      forecastApi = forecastApi,
      weatherDao = dao,
      clock = { 1000L },
    )

    val initial = repo.fetchAndCacheForecast(sampleCity)
    assertTrue(initial is WeatherResult.Success)
    val cachedBeforeFailure = repo.getCachedForecast()
    assertNotNull(cachedBeforeFailure)

    shouldFailWithIo = true
    val ioError = repo.refreshCachedForecast()
    assertTrue(ioError is WeatherResult.Error)
    assertEquals(cachedBeforeFailure, repo.getCachedForecast())

    shouldFailWithIo = false
    shouldFailWithHttp = true
    val httpError = repo.refreshCachedForecast()
    assertTrue(httpError is WeatherResult.Error)
    assertTrue((httpError as WeatherResult.Error).message.contains("503"))
    assertEquals(cachedBeforeFailure, repo.getCachedForecast())
  }

  @Test
  fun mismatchedDailyArraySizesReturnsErrorWithoutOverwritingCache() = runTest {
    val dao = FakeWeatherDao()
    val badForecast = sampleForecastDto.copy(
      daily = DailyForecastDto(
        time = listOf("2026-12-17", "2026-12-18"),
        temperature2mMax = listOf(13.0),
        temperature2mMin = listOf(6.0, 5.4),
        weatherCode = listOf(2, 61),
      ),
    )
    val repo = createRepository(
      forecastApi = FakeForecastApiService(handler = { badForecast }),
      weatherDao = dao,
    )

    val result = repo.fetchAndCacheForecast(sampleCity)
    assertTrue(result is WeatherResult.Error)
    assertNull(repo.getCachedForecast())
  }

  @Test
  fun partialApiJsonPayloadDeserializesSafely() {
    val json = """{"results":[{"id":1,"name":"Reykjavik","latitude":64.13,"longitude":-21.89}]}"""
    val parsed = OpenMeteoClient.json.decodeFromString<GeocodingResponseDto>(json)
    assertEquals(1, parsed.results?.size)
    assertNull(parsed.results?.first()?.country)
    assertNull(parsed.results?.first()?.timezone)
  }

  private fun createRepository(
    geocodingApi: GeocodingApiService = FakeGeocodingApiService { GeocodingResponseDto() },
    forecastApi: ForecastApiService = FakeForecastApiService { sampleForecastDto },
    weatherDao: WeatherDao = FakeWeatherDao(),
    clock: () -> Long = { 1000L },
  ): DefaultWeatherRepository =
    DefaultWeatherRepository(
      geocodingApi = geocodingApi,
      forecastApi = forecastApi,
      weatherDao = weatherDao,
      ioDispatcher = UnconfinedTestDispatcher(),
      json = OpenMeteoClient.json,
      clock = clock,
    )

  private class FakeGeocodingApiService(
    private val handler: suspend (String) -> GeocodingResponseDto,
  ) : GeocodingApiService {
    var callCount: Int = 0

    override suspend fun searchCities(
      name: String,
      count: Int,
      language: String,
    ): GeocodingResponseDto {
      callCount += 1
      return handler(name)
    }
  }

  private class FakeForecastApiService(
    private val handler: suspend () -> ForecastResponseDto,
  ) : ForecastApiService {
    override suspend fun getForecast(
      latitude: Double,
      longitude: Double,
      current: String,
      daily: String,
      forecastDays: Int,
      timezone: String,
    ): ForecastResponseDto = handler()
  }

  private class FakeWeatherDao : WeatherDao {
    private val state = MutableStateFlow<CachedWeatherEntity?>(null)

    override suspend fun getCachedWeather(): CachedWeatherEntity? = state.value

    override fun observeCachedWeather(): Flow<CachedWeatherEntity?> = state

    override suspend fun upsertCachedWeather(entity: CachedWeatherEntity) {
      state.value = entity
    }

    override suspend fun clearCache() {
      state.value = null
    }
  }
}
