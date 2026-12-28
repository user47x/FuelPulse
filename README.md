# FuelPulse

**FuelPulse** is a lightweight, offline-first native Android app built with **Kotlin**, **Jetpack Compose**, **Material 3**, and local **SQLite** storage. It calculates accurate fuel mileage, live tank range, cost per distance, and trip estimates from fuel fill quantity, odometer reading, and price.

## Features

- **Smart 2-of-3 Input Solver** — Enter any two of **Fuel Quantity**, **Price per Unit**, or **Total Cost**, and the third calculates automatically.
- **3-Button Fill Mode (`Reserve` | `Partial` | `Full`)** — Defaults to `Reserve` for riders and drivers who rarely fill a full tank:
  - **Reserve-to-Reserve**: Exact mileage using fuel added at the previous reserve hit plus any partial fills in between.
  - **Full-to-Full**: Exact mileage across full tank fill-ups, accumulating partial fills automatically.
  - **Partial**: Seamlessly accumulated into the next Reserve or Full cycle.
- **Live Tank Range** — Overview card estimates range from the actual fuel currently in your vehicle (`Reserve + fill + partials` or full capacity after a `Full` fill), alongside safe range, reserve range, and full-tank range.
- **Comprehensive Specifications** — Weighted average, best, lowest, and last-cycle mileage (`km/L`, `L/100 km`, `MPG US`, `MPG UK`), cost per km/mi, 30-day spend, full-tank fill cost, and estimated tailpipe CO₂ emissions (Petrol, Diesel, E20, CNG, LPG).
- **Quick Calc & Trip Planner** — Stateless instant calculator, fuel-level slider for remaining range & fill-up cost, and road-trip cost estimator with passenger split and refueling stop count.
- **Home Screen Overview Widget** — Displays selected vehicle, average mileage, tank range, fuel in tank, cost/distance, and full range. Tapping anywhere on the widget jumps straight to **Add / Calc**.
- **Interactive Trend Charts** — Custom Compose Canvas line charts for mileage and fuel price trends with dashed average lines.
- **Multi-Vehicle & Customization** — Track multiple vehicles with independent tank and reserve specs, switch currencies (`₹`, `$`, `€`, `£`, `AED`, `MYR`), choose **System / Light / Dark / AMOLED** themes, and pick from **6 accent colours** (`Teal`, `Blue`, `Emerald`, `Amber`, `Crimson`, `Violet`).
- **History & CSV Export** — Filter logs by `All`, `Reserve`, `Partial`, or `Full`, edit or delete entries, and share CSV exports via Android's share sheet.

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3 (Edge-to-Edge)
- **Persistence**: SQLite (`SQLiteOpenHelper`, v2 migration) + `SharedPreferences`
- **Architecture**: MVVM (`AndroidViewModel` + `StateFlow`)
- **Widget**: `AppWidgetProvider` + `RemoteViews`
- **Testing**: JUnit 4 unit tests for all calculation, conversion, and cycle logic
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
