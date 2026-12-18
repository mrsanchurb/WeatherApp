package com.example.weatherapp.data.repository

import android.content.Context
import com.example.weatherapp.data.local.CachedDailyRow
import com.example.weatherapp.data.local.CachedWeatherEntity
import com.example.weatherapp.data.local.WeatherDao
import com.example.weatherapp.data.local.WeatherDatabase
import com.example.weatherapp.data.remote.ForecastApiService
import com.example.weatherapp.data.remote.ForecastResponseDto
import com.example.weatherapp.data.remote.GeocodingApiService
import com.example.weatherapp.data.remote.GeocodingResultDto
import com.example.weatherapp.data.remote.OpenMeteoClient
import com.example.weatherapp.domain.CityLocation
import com.example.weatherapp.domain.CurrentWeather
import com.example.weatherapp.domain.DailyForecast
import com.example.weatherapp.domain.DailyForecastBuilder
import com.example.weatherapp.domain.WeatherCodeMapper
import com.example.weatherapp.domain.WeatherForecast
import com.example.weatherapp.domain.WeatherResult
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import retrofit2.HttpException

interface WeatherRepository {
  suspend fun getCachedForecast(): WeatherForecast?

  fun observeCachedForecast(): Flow<WeatherForecast?>

  suspend fun searchCities(query: String): WeatherResult<List<CityLocation>>

  suspend fun fetchAndCacheForecast(city: CityLocation): WeatherResult<WeatherForecast>

  suspend fun refreshCachedForecast(): WeatherResult<WeatherForecast>
}

class DefaultWeatherRepository(
  private val geocodingApi: GeocodingApiService,
  private val forecastApi: ForecastApiService,
  private val weatherDao: WeatherDao,
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
  private val json: Json = OpenMeteoClient.json,
  private val clock: () -> Long = System::currentTimeMillis,
) : WeatherRepository {

  override suspend fun getCachedForecast(): WeatherForecast? =
    withContext(ioDispatcher) {
      weatherDao.getCachedWeather()?.toDomainOrNull()
    }

  override fun observeCachedForecast(): Flow<WeatherForecast?> =
    weatherDao.observeCachedWeather()
      .map { entity -> entity?.toDomainOrNull() }
      .flowOn(ioDispatcher)

  override suspend fun searchCities(query: String): WeatherResult<List<CityLocation>> =
    withContext(ioDispatcher) {
      val trimmedQuery = query.trim()
      if (trimmedQuery.isEmpty()) {
        return@withContext WeatherResult.Success(emptyList())
      }

      try {
        val response = geocodingApi.searchCities(name = trimmedQuery)
        val cities = response.results.orEmpty().map { it.toDomain() }
        WeatherResult.Success(cities)
      } catch (e: IOException) {
        WeatherResult.Error(
          message = "Network error while searching cities. Check your connection and try again.",
          cause = e,
        )
      } catch (e: HttpException) {
        WeatherResult.Error(
          message = "City search failed (HTTP ${e.code()}). Please try again.",
          cause = e,
        )
      } catch (e: SerializationException) {
        WeatherResult.Error(
          message = "Unable to read city search results from the server.",
          cause = e,
        )
      }
    }

  override suspend fun fetchAndCacheForecast(city: CityLocation): WeatherResult<WeatherForecast> =
    withContext(ioDispatcher) {
      val requestedTimezone = city.timezone?.takeIf { it.isNotBlank() }
        ?: ForecastApiService.DEFAULT_TIMEZONE

      try {
        val response = forecastApi.getForecast(
          latitude = city.latitude,
          longitude = city.longitude,
          timezone = requestedTimezone,
        )
        val updatedAtMillis = clock()
        val forecast = mapForecastResponse(
          city = city,
          response = response,
          lastUpdatedMillis = updatedAtMillis,
        )
        weatherDao.upsertCachedWeather(forecast.toEntity())
        WeatherResult.Success(forecast)
      } catch (e: IOException) {
        WeatherResult.Error(
          message = "No internet connection. Showing cached data if available.",
          cause = e,
        )
      } catch (e: HttpException) {
        WeatherResult.Error(
          message = "Weather service error (HTTP ${e.code()}). Please try again.",
          cause = e,
        )
      } catch (e: SerializationException) {
        WeatherResult.Error(
          message = "Unable to parse weather data from the server.",
          cause = e,
        )
      } catch (e: IllegalArgumentException) {
        WeatherResult.Error(
          message = e.message ?: "Incomplete weather data received from the server.",
          cause = e,
        )
      }
    }

  override suspend fun refreshCachedForecast(): WeatherResult<WeatherForecast> {
    val cached = getCachedForecast()
      ?: return WeatherResult.Error("No saved city to refresh. Search for a city first.")
    return fetchAndCacheForecast(cached.city)
  }

  private fun mapForecastResponse(
    city: CityLocation,
    response: ForecastResponseDto,
    lastUpdatedMillis: Long,
  ): WeatherForecast {
    val resolvedTimezone = response.timezone?.takeIf { it.isNotBlank() }
      ?: city.timezone?.takeIf { it.isNotBlank() }
      ?: "UTC"

    val currentDto = requireNotNull(response.current) {
      "Current weather data is missing in API response."
    }
    val currentTemp = requireNotNull(currentDto.temperature2m) {
      "Current temperature is missing in API response."
    }

    val dailyDto = requireNotNull(response.daily) {
      "Daily forecast data is missing in API response."
    }
    val dailyDates = requireNotNull(dailyDto.time) {
      "Daily forecast dates are missing in API response."
    }
    val dailyMax = requireNotNull(dailyDto.temperature2mMax) {
      "Daily max temperatures are missing in API response."
    }
    val dailyMin = requireNotNull(dailyDto.temperature2mMin) {
      "Daily min temperatures are missing in API response."
    }

    val dailyRows = DailyForecastBuilder.build(
      dates = dailyDates,
      maxTemperatures = dailyMax,
      minTemperatures = dailyMin,
      weatherCodes = dailyDto.weatherCode,
    )

    val resolvedCity = city.copy(timezone = resolvedTimezone)
    val currentWeather = CurrentWeather(
      time = currentDto.time.orEmpty(),
      temperatureCelsius = currentTemp,
      condition = WeatherCodeMapper.map(currentDto.weatherCode),
    )

    return WeatherForecast(
      city = resolvedCity,
      timezone = resolvedTimezone,
      current = currentWeather,
      daily = dailyRows,
      lastUpdatedMillis = lastUpdatedMillis,
    )
  }

  private fun GeocodingResultDto.toDomain(): CityLocation =
    CityLocation(
      id = id,
      name = name,
      latitude = latitude,
      longitude = longitude,
      country = country,
      countryCode = countryCode,
      admin1 = admin1,
      timezone = timezone,
    )

  private fun WeatherForecast.toEntity(): CachedWeatherEntity {
    val cachedDailyRows = daily.map { day ->
      CachedDailyRow(
        date = day.date,
        maxTemperatureCelsius = day.maxTemperatureCelsius,
        minTemperatureCelsius = day.minTemperatureCelsius,
        weatherCode = day.condition.code,
      )
    }
    return CachedWeatherEntity(
      cacheKey = CachedWeatherEntity.SINGLETON_KEY,
      cityId = city.id,
      cityName = city.name,
      latitude = city.latitude,
      longitude = city.longitude,
      country = city.country,
      countryCode = city.countryCode,
      admin1 = city.admin1,
      timezone = timezone,
      currentTime = current.time,
      currentTemperature = current.temperatureCelsius,
      currentWeatherCode = current.condition.code,
      dailyForecastJson = json.encodeToString(cachedDailyRows),
      lastUpdatedMillis = lastUpdatedMillis,
    )
  }

  private fun CachedWeatherEntity.toDomainOrNull(): WeatherForecast? {
    val dailyRows = try {
      json.decodeFromString<List<CachedDailyRow>>(dailyForecastJson)
    } catch (_: SerializationException) {
      return null
    } catch (_: IllegalArgumentException) {
      return null
    }

    return WeatherForecast(
      city = CityLocation(
        id = cityId,
        name = cityName,
        latitude = latitude,
        longitude = longitude,
        country = country,
        countryCode = countryCode,
        admin1 = admin1,
        timezone = timezone,
      ),
      timezone = timezone,
      current = CurrentWeather(
        time = currentTime,
        temperatureCelsius = currentTemperature,
        condition = WeatherCodeMapper.map(currentWeatherCode),
      ),
      daily = dailyRows.map { row ->
        DailyForecast(
          date = row.date,
          maxTemperatureCelsius = row.maxTemperatureCelsius,
          minTemperatureCelsius = row.minTemperatureCelsius,
          condition = WeatherCodeMapper.map(row.weatherCode),
        )
      },
      lastUpdatedMillis = lastUpdatedMillis,
    )
  }

  companion object {
    fun create(context: Context): WeatherRepository {
      val database = WeatherDatabase.getInstance(context)
      return DefaultWeatherRepository(
        geocodingApi = OpenMeteoClient.geocodingApi,
        forecastApi = OpenMeteoClient.forecastApi,
        weatherDao = database.weatherDao(),
      )
    }
  }
}
