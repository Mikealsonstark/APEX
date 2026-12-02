# Apex — "Strava, but for cars"

![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![License](https://img.shields.io/badge/license-MIT-yellow.svg)

A native Android app (Kotlin + Jetpack Compose) that records drives and tracks
your **top speed**, **average speed**, **distance**, and **duration** — Strava
for cars.

The app is fully offline for trip data: GPS points and stats are stored in a
local Room database, and nothing is uploaded to a server. The only network
traffic is map tile downloads.

## Contents

- [Screenshots](#screenshots)
- [Features](#features)
- [Tech stack](#tech-stack)
- [Requirements](#requirements)
- [Quick start](#quick-start)
- [Optional: dark map style (MapTiler)](#optional-dark-map-style-maptiler)
- [Release signing](#release-signing)
- [Project structure](#project-structure)
- [How it works](#how-it-works)
- [Permissions and privacy](#permissions-and-privacy)
- [Known limitations](#known-limitations)
- [Map data](#map-data)
- [Contributing](#contributing)
- [License](#license)

## Screenshots

<p align="center">
  <img src="docs/screenshots/drive.jpg" width="240" alt="Live drive screen" />
  <img src="docs/screenshots/history.jpg" width="240" alt="Trip history and garage totals" />
  <img src="docs/screenshots/trip-detail.jpg" width="240" alt="Trip detail with route and chart" />
  <img src="docs/screenshots/drive-vintage.jpg" width="240" alt="Minimal Vintage theme" />
</p>

<p align="center">
  <img src="docs/screenshots/highlight.png" width="420" alt="Shareable trip highlight" />
</p>

<p align="center">
  <em>Live drive · History · Trip detail · Alternate theme · Shareable highlight</em>
</p>

## Features

- **Drive screen** — live GPS speed, top speed, moving/overall average,
  distance, and duration, with a large over-speed readout (red past 140 km/h)
- **Live map** — OpenStreetMap view that draws your route in green as you move,
  with a position dot, follow-camera, and a recenter chip when you pan away
- **One-tap recording** — starts a foreground service so tracking continues
  with the screen off and a persistent notification
- **Speed smoothing** — GPS doppler speed plus an exponential moving average,
  with junk-fix filtering and a distance cap for GPS gaps
- **Trip history** — every finished drive saved locally, with garage totals
  (drives, distance, this week, fastest ever)
- **Trip detail** — full stat sheet, static route map, and a speed-over-time
  chart drawn with Compose Canvas
- **Shareable highlight** — exports a Strava-style 1080×1080 PNG of the route
  with headline stats, themed to the current app style
- **Four visual themes** — Apex Green, Minimal Vintage, Retro-Futuristic, and
  Skeuomorphic, remembered across launches

## Tech stack

| Area | Choice |
|---|---|
| Language | Kotlin 2.2 |
| UI | Jetpack Compose + Material 3 |
| Navigation | Navigation Compose |
| Persistence | Room (KSP) |
| Location | Google Play Services FusedLocationProvider |
| Maps | osmdroid (OpenStreetMap / optional MapTiler) |
| Build | Gradle 8.14, AGP 8.13, JDK 17 |
| SDK | compile/target 36, min 26 (Android 8.0+) |

## Requirements

- Android Studio (latest stable) — it bundles the JDK and Android SDK
- An Android device or emulator running Android 8.0 (API 26) or newer
- GPS hardware for real drive recording (the emulator can simulate locations)

## Quick start

This repository contains source code, not a prebuilt APK. Build it with the
steps below — no account, backend, or paid service is required.

1. Clone or download this repository.
2. Open the folder in Android Studio (`File > Open`) and let Gradle sync.
3. Plug in your phone, enable USB debugging, and press **Run ▶**.

Or from the command line:

```bash
./gradlew assembleDebug        # macOS / Linux
gradlew.bat assembleDebug      # Windows
```

The debug APK lands in `app/build/outputs/apk/debug/`.

> **No API key is required to build or run.** Without a MapTiler key the app
> uses keyless OpenStreetMap tiles.

## Optional: dark map style (MapTiler)

A free [MapTiler](https://www.maptiler.com/) key unlocks the dark map style.
The key is **never committed**; it is injected into `BuildConfig` at build time.

1. Create a key in the MapTiler dashboard.
2. Add it to `local.properties` (git-ignored):

   ```properties
   maptiler.key=your_key_here
   ```

   If you do not have a `local.properties` yet, copy
   `local.properties.example` to `local.properties` and fill in `sdk.dir`
   (Android Studio normally writes this for you).

3. Or pass it for a single build:

   ```bash
   ./gradlew assembleDebug -Pmaptiler.key=your_key_here
   ```

## Release signing

Release signing is optional. Without a keystore, `assembleRelease` produces an
unsigned APK so contributors can still build.

To sign your own builds:

1. Generate a keystore (keep it private):

   ```bash
   keytool -genkeypair -v -keystore apex-release.jks -alias apex \
     -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Copy `keystore.properties.example` to `keystore.properties` and fill in:

   ```properties
   storeFile=apex-release.jks
   storePassword=...
   keyAlias=apex
   keyPassword=...
   ```

3. Build:

   ```bash
   ./gradlew assembleRelease
   ```

`keystore.properties`, `*.jks`, `*.keystore`, and `local.properties` are all
listed in `.gitignore`. Never commit them.

## Project structure

```text
app/src/main/java/com/example/apex/
├── ApexApp.kt                  Application: Room DB, notification channel, osmdroid setup
├── MainActivity.kt             Compose NavHost + bottom navigation
├── data/
│   ├── TripModels.kt           TripEntity, WaypointEntity, aggregate rows
│   ├── TripDao.kt              Room queries (trips, waypoints, totals)
│   └── TripDatabase.kt         Room database
├── tracking/
│   ├── SpeedTrackingService.kt Foreground GPS service + trip persistence
│   ├── TrackingSession.kt      LiveState bridge between service and UI
│   ├── SpeedMath.kt            Haversine, smoothing, formatting
│   └── LastMapLocation.kt      Remembers the last position for map launch
└── ui/
    ├── screens/
    │   ├── DriveScreen.kt      Speed header + live map + start/stop
    │   ├── HistoryScreen.kt    Garage totals + trip list
    │   ├── TripDetailScreen.kt Stats, route map, chart, share
    │   ├── RouteMap.kt         Static fitted route map + tile sources
    │   ├── SpeedChart.kt       Canvas speed-over-time chart
    │   ├── TripHighlight.kt    Shareable route-art PNG renderer
    │   └── TrackingButton.kt   Permission handling + start countdown
    └── theme/
        ├── Theme.kt            Four color schemes, shapes, fonts
        └── ThemeController.kt  Persisted theme selection
```

## How it works

1. `TrackingButton` requests location/notification permissions and starts
   `SpeedTrackingService` after a short 3‑2‑1 countdown.
2. The service requests high-accuracy updates at roughly 1 Hz, rejects fixes
   with accuracy worse than 50 m, computes instantaneous speed (GPS doppler
   when available, otherwise distance/time), and smooths it with an exponential
   moving average.
3. Each fix updates a `LiveState` published through `TrackingSession`, which the
   Drive screen collects as Compose state. The service also refreshes its
   notification about twice per second.
4. On stop, the trip is written to Room as one `TripEntity` plus a list of
   `WaypointEntity` rows. Trips shorter than 15 m or with fewer than two fixes
   are discarded.
5. History and detail screens observe Room Flows, so new trips appear without
   manual refresh.

## Permissions and privacy

- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` — drive tracking
- `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_LOCATION` — keep recording while
  the screen is off
- `POST_NOTIFICATIONS` — required for the ongoing recording notification on
  Android 13+
- `INTERNET` / `ACCESS_NETWORK_STATE` — map tiles only
- `WAKE_LOCK` — keep the CPU awake during a recorded drive

Trip data stays on the device. There is no account, analytics, crash reporting,
or backend. Clearing app data or uninstalling removes all recorded trips.

## Known limitations

- Tracking needs a foreground service; aggressive OEM battery savers may still
  drop fixes, so whitelist the app if needed.
- No background-location permission is requested, so tracking will not survive
  a full process kill or device reboot.
- The database is version 1 with no migrations yet; schema changes need a
  migration or a fresh install.
- Units are metric (km/h, km, m).

## Map data

- Default tiles: [OpenStreetMap](https://www.openstreetmap.org/) via
  `tile.openstreetmap.de`
- Optional dark tiles: [MapTiler](https://www.maptiler.com/) with your own key

Please keep the attribution visible when using either provider.

## Contributing

Issues and pull requests are welcome. For small fixes, open a PR directly; for
larger changes, open an issue first so the approach can be discussed.

## License

Released under the [MIT License](LICENSE).
