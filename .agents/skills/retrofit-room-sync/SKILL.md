---
name: retrofit-room-sync
description: Step-by-step workflow to implement or update Open-Meteo Retrofit calls, Room caching, and WeatherRepository sync logic.
---

# Retrofit & Room Sync Skill

Use this workflow whenever creating or modifying network requests, DTOs, Room entities, or `WeatherRepository`.

## Step 1: Check the Contract

- Read `docs/API_CONTRACT.md` first.
- Do not invent or guess JSON field names.

## Step 2: Update Remote Layer (`data/remote/`)

- Mark optional JSON fields as nullable (`?`) in DTOs.
- Keep `geocoding-api.open-meteo.com` and `api.open-meteo.com` as separate Retrofit interfaces.
- Always include `timezone=auto` (or the saved IANA zone) on forecast requests.

## Step 3: Validate & Map (`domain/`)

- Check that `daily.time`, `daily.temperature_2m_max`, and `daily.temperature_2m_min` have the same size before mapping.
- Map WMO weather codes using `WeatherCodeMapper.kt` only.

## Step 4: Update Local Cache (`data/local/`)

- Store the last selected city, mapped forecast rows (or JSON), and a `lastUpdatedMillis` timestamp in Room.
- Do not add destructive migrations without asking first.

## Step 5: Sync in Repository (`data/repository/`)

- Run network and database work on `Dispatchers.IO`.
- Load cached data from Room first so the app displays data offline.
- When fetching fresh data:
  1. Call Retrofit.
  2. Save the new result to Room.
  3. Return a `Success` result.
  4. If `IOException` or an HTTP error happens, return an `Error` result and keep the existing cache intact.

## Step 6: Verify

- Run `./gradlew assembleDebug` and `./gradlew testDebugUnitTest`.
- Confirm offline mode shows cached data with a timestamp.
