---
description: Rules for Kotlin, Jetpack Compose, and MVVM layer boundaries in this weather app.
---

# Android & Compose Rules

## Architecture Boundaries

- Keep all code split into `data/remote`, `data/local`, `data/repository`, `domain`, and `ui`.
- Never call Retrofit, Room, or `Dispatchers.IO` directly inside a Composable or `Activity`.
- `WeatherViewModel` must expose a single read-only `StateFlow<WeatherUiState>`.

## Jetpack Compose

- Use **Material 3** components and themes.
- Pass only primitive values or immutable domain models into Composables.
- Pass click events (like `onCitySelected`, `onRetry`, `onSearchQueryChange`) up to the `ViewModel` using lambdas.
- Always handle all three UI states: `Loading`, `Success`, and `Error`.

## Formatting & Safety

- Convert temperatures, dates, and WMO weather codes inside `domain/` helpers only.
- Use the `timezone` field returned by Open-Meteo so dates match the selected city.
- Catch `IOException` and HTTP exceptions inside `WeatherRepository` and return a safe error result.
- Do not add out-of-scope MVP features (no GPS, widgets, radar maps, or push alerts).
