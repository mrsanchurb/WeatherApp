# API_CONTRACT.md — Open-Meteo Endpoints & Mapping

Both endpoints are free for basic use and require no API key.

## 1. Geocoding API (City Search)

- **Base URL:** `https://geocoding-api.open-meteo.com/`
- **Endpoint:** `GET v1/search`
- **Query Parameters:**
  - `name` (String, required): City name or postal code.
  - `count` (Int, optional): Max results to return (e.g. `10`).
  - `language` (String, optional): Language code (e.g. `en`).
- **Key Response Fields (`results[]`):**
  - `id` (Long), `name` (String), `latitude` (Double), `longitude` (Double)
  - `country` (String?), `country_code` (String?), `admin1` (String?)
  - `timezone` (String?): IANA time zone identifier

## 2. Forecast API (Current & Multi-Day)

- **Base URL:** `https://api.open-meteo.com/`
- **Endpoint:** `GET v1/forecast`
- **Query Parameters:**
  - `latitude` (Double, required)
  - `longitude` (Double, required)
  - `current` (String): `temperature_2m,weather_code`
  - `daily` (String): `temperature_2m_max,temperature_2m_min,weather_code`
  - `forecast_days` (Int): `7`
  - `timezone` (String): `auto` or IANA zone (required when `daily` is set)
- **Key Response Fields:**
  - `timezone` (String), `current.time`, `current.temperature_2m`, `current.weather_code`
  - `daily.time[]`, `daily.temperature_2m_max[]`, `daily.temperature_2m_min[]`, `daily.weather_code[]`

## 3. DTO & Mapping Rules

- Mark optional/nullable API fields nullable in DTOs so partial payloads do not crash deserialisation.
- Validate `daily.time.size == daily.temperature_2m_max.size == daily.temperature_2m_min.size` before building domain rows.
- Keep `timezone` from the response so date labels match the selected city.

## 4. WMO Weather Code Lookup (Core MVP Set)

Map codes in one helper (`domain/WeatherCodeMapper.kt`):

| WMO Code        | Label                                   | Icon Key                  |
| --------------- | --------------------------------------- | ------------------------- |
| `0`             | Clear / Sunny                           | `ic_weather_clear`        |
| `1, 2, 3`       | Mainly clear / Partly cloudy / Overcast | `ic_weather_cloudy`       |
| `45, 48`        | Fog / Depositing rime fog               | `ic_weather_fog`          |
| `51, 53, 55`    | Drizzle                                 | `ic_weather_drizzle`      |
| `61, 63, 65`    | Rain                                    | `ic_weather_rain`         |
| `71, 73, 75`    | Snow fall                               | `ic_weather_snow`         |
| `80, 81, 82`    | Rain showers                            | `ic_weather_showers`      |
| `95`            | Thunderstorm                            | `ic_weather_thunder`      |
| `96, 99`        | Thunderstorm with hail                  | `ic_weather_thunder_hail` |
| Default / Other | Unknown conditions                      | `ic_weather_unknown`      |
