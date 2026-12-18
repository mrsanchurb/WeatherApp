package com.example.weatherapp.domain

object DailyForecastBuilder {
  fun build(
    dates: List<String>,
    maxTemperatures: List<Double>,
    minTemperatures: List<Double>,
    weatherCodes: List<Int>?,
  ): List<DailyForecast> {
    require(dates.size == maxTemperatures.size && dates.size == minTemperatures.size) {
      "Daily forecast arrays must have the same size " +
        "(time=${dates.size}, max=${maxTemperatures.size}, min=${minTemperatures.size})."
    }

    return dates.indices.map { index ->
      DailyForecast(
        date = dates[index],
        maxTemperatureCelsius = maxTemperatures[index],
        minTemperatureCelsius = minTemperatures[index],
        condition = WeatherCodeMapper.map(weatherCodes?.getOrNull(index)),
      )
    }
  }
}
