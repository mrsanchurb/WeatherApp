package com.example.weatherapp.domain

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

object TemperatureFormatter {
  fun formatCelsius(temperatureCelsius: Double): String {
    val rounded = normalizeZero(temperatureCelsius.roundToInt())
    return "${rounded}°C"
  }

  fun formatDegree(temperatureCelsius: Double): String {
    val rounded = normalizeZero(temperatureCelsius.roundToInt())
    return "${rounded}°"
  }

  fun formatHighLow(maxCelsius: Double, minCelsius: Double): String =
    "${formatDegree(maxCelsius)} / ${formatDegree(minCelsius)}"

  private fun normalizeZero(value: Int): Int = if (value == 0) 0 else value
}

object WindSpeedFormatter {
  fun formatKmh(speedKmh: Double): String = "${speedKmh.roundToInt()} km/h"
}

object WeatherDateFormatter {
  private const val ISO_DATE_PATTERN = "yyyy-MM-dd"
  private const val DAY_NAME_PATTERN = "EEE"
  private const val SHORT_DATE_PATTERN = "MMM d"
  private const val LAST_UPDATED_PATTERN = "MMM d, HH:mm"

  fun formatDayLabel(
    isoDate: String,
    timezoneId: String,
    nowMillis: Long = System.currentTimeMillis(),
    locale: Locale = Locale.getDefault(),
  ): String {
    val zone = resolveTimeZone(timezoneId)
    val isoFormat = createDateFormat(ISO_DATE_PATTERN, zone, Locale.US)
    val todayIso = isoFormat.format(Date(nowMillis))
    if (isoDate == todayIso) {
      return "Today"
    }

    val parsedDate = parseIsoDate(isoDate, zone) ?: return isoDate
    return createDateFormat(DAY_NAME_PATTERN, zone, locale).format(parsedDate)
  }

  fun formatShortDate(
    isoDate: String,
    timezoneId: String,
    locale: Locale = Locale.getDefault(),
  ): String {
    val zone = resolveTimeZone(timezoneId)
    val parsedDate = parseIsoDate(isoDate, zone) ?: return isoDate
    return createDateFormat(SHORT_DATE_PATTERN, zone, locale).format(parsedDate)
  }

  fun formatLastUpdated(
    epochMillis: Long,
    timezoneId: String,
    locale: Locale = Locale.getDefault(),
  ): String {
    val zone = resolveTimeZone(timezoneId)
    return createDateFormat(LAST_UPDATED_PATTERN, zone, locale).format(Date(epochMillis))
  }

  internal fun resolveTimeZone(timezoneId: String): TimeZone {
    val trimmed = timezoneId.trim()
    if (trimmed.isEmpty()) {
      return TimeZone.getTimeZone("UTC")
    }
    return TimeZone.getTimeZone(trimmed)
  }

  private fun parseIsoDate(isoDate: String, zone: TimeZone): Date? =
    try {
      createDateFormat(ISO_DATE_PATTERN, zone, Locale.US).apply {
        isLenient = false
      }.parse(isoDate)
    } catch (_: ParseException) {
      null
    }

  private fun createDateFormat(
    pattern: String,
    zone: TimeZone,
    locale: Locale,
  ): SimpleDateFormat =
    SimpleDateFormat(pattern, locale).apply {
      timeZone = zone
    }
}
