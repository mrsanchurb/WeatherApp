# AGENTS.md — Local Weather Forecast (Android)

## Project Overview

An offline-first Android weather app built with Kotlin and Jetpack Compose. It fetches current weather and a 7-day forecast from Open-Meteo using Retrofit, caches the latest result locally in Room, and displays it cleanly in Compose.

## Tech Stack (Locked)

- **Language:** Kotlin
- **UI:** Jetpack Compose (Material 3)
- **Networking:** Retrofit + JSON converter (Kotlinx Serialization or Moshi)
- **Async:** Kotlin Coroutines + `StateFlow`
- **Local Cache:** Room (SQLite)
- **Architecture:** MVVM (`UI` -> `ViewModel` -> `Repository` -> `Retrofit` / `Room`)

## Documentation Pointers

Read these files before implementing features:

- `docs/SPEC.md` — MVP scope, core features, and acceptance rules.
- `docs/PLAN.md` — Phase-by-phase build order.
- `docs/API_CONTRACT.md` — Exact Open-Meteo endpoints, query parameters, and WMO code mappings.
- `docs/TASKS.md` — Progress checklist.

## Package Structure

Keep files separated by layer under the app package:

- `data/remote/` — Retrofit interfaces, DTOs, and Open-Meteo API setup.
- `data/local/` — Room database, entities, and DAOs.
- `data/repository/` — `WeatherRepository` combining Retrofit and Room.
- `domain/` — Clean models, unit formatters, and WMO weather code mapper.
- `ui/` — `WeatherViewModel`, UI state classes, and Jetpack Compose screens/components.

## Coding Rules

### Do

- Keep network and database calls inside `data/repository/` on `Dispatchers.IO` or `suspend` functions.
- Expose read-only `StateFlow` from `WeatherViewModel` to Compose screens.
- Model UI state explicitly with `Loading`, `Success`, and `Error` states.
- Save the last selected city and its forecast in Room so the app works offline with a `last updated` timestamp.
- Pass and display the city `timezone` from Open-Meteo.
- Format temperatures, wind speed, dates, and WMO weather codes in one helper each.
- Debounce city search input before calling the geocoding API.
- Catch `IOException` and HTTP errors cleanly and provide a **Retry** action.

### Do Not

- Do not call Retrofit or Room directly inside Composables or `Activity`.
- Do not hardcode a single city coordinate (`lat`/`lon`).
- Do not parse raw JSON strings manually.
- Do not add out-of-scope features to the MVP (no widgets, radar maps, or push alerts).
- Do not commit API keys or secrets to the repository.

## Workflow Rules for Agents

- Implement **one slice at a time** (e.g., DTOs -> Room + Repository -> ViewModel -> Compose UI).
- Do not mix competing libraries (e.g., do not add Volley or Gson if Kotlinx Serialization/Moshi is configured).
- Ask before modifying `AndroidManifest.xml` permissions or creating destructive Room migrations.
- Update `docs/TASKS.md` when a task is finished.

## Verification Checklist

Before marking any task complete:

1. Run `./gradlew assembleDebug` (or build check) with zero errors.
2. Run unit tests (`./gradlew testDebugUnitTest`) if logic, mappers, or repository code changed.
3. Confirm offline behaviour shows cached data and a timestamp instead of crashing.
4. Confirm error states show a clear message and a working **Retry** button.
