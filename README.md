# ETHRA Mileage and cost calculator

**ETHRA Mileage and cost calculator** (`v1.1.0`) is a lightweight, offline-first native Android app built with **Kotlin**, **Jetpack Compose**, **Material 3**, and local **SQLite** storage. It calculates accurate fuel mileage, live tank range, cost per distance, fuel station efficiency, cost to fill the current tank to full, and vehicle document expiry countdowns.

## Screenshots

| Overview & Expiry Alert | By Station & Cost to Full Tank | Log Fill & GPS Station | Docs & Home Widget (AMOLED) |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/01-overview.png" width="210" alt="Overview Dashboard" /> | <img src="screenshots/02-stations-and-cost.png" width="210" alt="By Station Mileage & Cost to Full Tank" /> | <img src="screenshots/03-log-fill-gps.png" width="210" alt="Log Fill with 3-Button Mode & GPS" /> | <img src="screenshots/04-docs-and-widget.png" width="210" alt="Vehicle Docs & AMOLED Widget" /> |

## Features

- **Smart 2-of-3 Input Solver** — Enter any two of **Fuel Quantity**, **Price per Unit**, or **Total Cost**, and the third calculates automatically.
- **GPS Station Auto-Fill** — Automatically fills the **Station (optional)** field using Android's `LocationManager` + `Geocoder` when location permission is enabled, with a one-tap GPS pin button.
- **3-Button Fill Mode (`Reserve` | `Partial` | `Full`)** — Defaults to `Reserve` for riders and drivers who rarely fill a full tank:
  - **Reserve-to-Reserve**: Exact mileage using fuel added at the previous reserve hit plus any partial fills in between.
  - **Full-to-Full**: Exact mileage across full tank fill-ups, accumulating partial fills automatically.
  - **Partial**: Seamlessly accumulated into the next Reserve or Full cycle.
- **Live Tank Range & Cost to Full Tank** — Overview estimates range from the actual fuel currently in your vehicle (`Reserve + fill + partials` or full capacity after a `Full` fill), and **Vehicle Lifetime Summary** displays the exact cost needed to top the current tank up to full (`(tankCapacity - currentFuel) × latestPrice`).
- **Mileage Trend & `By Station` Comparison** — Switch between the smooth Canvas trend chart and a ranked **By Station** leaderboard showing which petrol station gives better mileage (weighted average, cost/km, avg price, and `BEST` badge).
- **Vehicle Docs & Expiry Countdown (`Docs` tab)** — Track **Insurance**, **PUC (Pollution)**, and **RC Validity** expiry dates per vehicle. Overview and the home-screen widget display live countdown alerts (`Xd Xh Xm left`) when 31 days or fewer remain; entering a renewed date resets the countdown.
- **Quick Calc & Trip Planner** — Stateless instant calculator, fuel-level slider for remaining range & fill-up cost, and road-trip cost estimator with passenger split and refueling stop count.
- **Compact Bold Home Screen Widget** — Displays selected vehicle, large bold average mileage, tank range, `% tank`, fuel in tank, cost/distance, full range, and a clickable expiry countdown pill when a document is due soon. Tapping anywhere else jumps straight to **Add / Calc**.
- **Colorful Themes & AMOLED Dark Mode** — Choose **System / Light / Dark / AMOLED** (pure `#000000` black) with **6 vibrant 3-stop accent gradients** (`Teal`, `Blue`, `Emerald`, `Sunset`, `Berry`, `Violet`), currencies (`₹`, `$`, `€`, `£`, `AED`, `MYR`), and units (`km/L`, `L/100 km`, `MPG US`, `MPG UK`).
- **History & CSV Export** — Filter logs by `All`, `Reserve`, `Partial`, or `Full`, edit or delete entries, and share CSV exports via Android's share sheet.

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3 (Edge-to-Edge)
- **Persistence**: SQLite (`SQLiteOpenHelper`, v3 schema with automatic migrations) + `SharedPreferences`
- **Location**: Android `LocationManager` + `Geocoder` (no Play Services dependency)
- **Architecture**: MVVM (`AndroidViewModel` + `StateFlow`)
- **Widget**: `AppWidgetProvider` + `RemoteViews`
- **Testing**: JUnit 4 unit tests (11 passing tests covering calculations, Reserve-to-Reserve, station ranking, cost to fill, expiry alerts, and unit conversions)
- **Compatibility**: Android 7.0+ (API 24–35)

## Build & Test

Requires JDK 17+, Android SDK (`platforms;android-35`, `build-tools;35.0.0`), and Gradle 8.8+.

```bash
gradle testDebugUnitTest assembleDebug
```

The generated debug APK will be at `app/build/outputs/apk/debug/app-debug.apk`.
Install on a connected Android device with:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
