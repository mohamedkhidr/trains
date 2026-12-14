# Proposal

> **GitHub Issue:** Refs #3 / Closes #3 (`[US-2.2] Nearest Station (GPS)`)

## Why

Travelers heading to a railway station often do not want to scroll or type their current city manually—especially when traveling between towns across Egypt. Adding the one-tap `"أقرب محطة لموقعي"` GPS action lets travelers request device location permission and automatically populate the departure station (`محطة القيام`) with the closest of the `656` geocoded railway stations in `tut.db`, 100% offline.

## What Changes

- Add a pure-Kotlin **`NearestStationFinder`** in `shared/` using the Haversine distance formula over all displayable stations (`disp = 1`, `656/656` with valid Egypt `lat`/`lng` coordinates) to return the closest station and distance in kilometers.
- Add an `expect`/`actual` **`LocationProvider`** bridge in `shared/` (`androidMain` using native `LocationManager` with zero Play Services dependency; `iosMain` using `CoreLocation` `CLLocationManager`) returning a typed `LocationResult` (`Success`, `PermissionDenied`, `LocationDisabled`, `Unavailable`).
- Add a lightweight Compose `expect`/`actual` **`rememberLocationPermissionRequester`** helper in `composeApp/` (`ActivityResultContracts.RequestMultiplePermissions` on Android; pass-through on iOS where `CLLocationManager` prompts natively) plus required Android manifest permissions (`ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`) and iOS `NSLocationWhenInUseUsageDescription` in `Info.plist`.
- Add the `"أقرب محطة لموقعي"` emerald GPS chip inside the Departure (`محطة القيام`) card on `SearchScreen` matching Stitch screen `be5ff7a96c054b2dbfccba4f0ba9b20b`, complete with loading indicator, inline nearest-station distance confirmation, local persistence, and clear Arabic error messages for permission denial, disabled GPS, or unavailable location.

### Scope Breakdown

- **In Scope (`shared/`):**
  - `GeoPoint`, `LocationResult`, `LocationProvider`, and `expect class PlatformLocationProvider` (`androidMain` + `iosMain`) registered in `platformModule()`.
  - `NearestStationMatch` and `findNearestStation(origin, stations)` (Haversine formula) with unit tests (`NearestStationFinderTest`).
  - Extended `SearchState` (`isLocatingNearestStation`, `nearestStationDistanceKm`, `locationErrorMessage`) and `SearchViewModel` intents (`requestNearestStation`, `onLocationPermissionDenied`), persisting the auto-selected departure station via `SearchPreferencesStore` and tested with `orbit-test` (`SearchViewModelTest`, `KoinModulesTest`).
- **In Scope (`composeApp/commonMain`, `androidMain`, `iosMain`, `iosApp/`):**
  - `"أقرب محطة لموقعي"` pill chip on the Departure field in `SearchScreen.kt`, loading state, nearest-station confirmation badge, and inline Arabic location error banner.
  - `rememberLocationPermissionRequester` (`commonMain`, `androidMain`, `iosMain`) wired in `App.kt`.
  - `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` permissions in `composeApp/src/androidMain/AndroidManifest.xml`.
  - `NSLocationWhenInUseUsageDescription` Arabic explanation string in `iosApp/iosApp/Info.plist`.
- **Out of Scope (deferred to subsequent issues):**
  - Train-number search toggle & Voice Speech-to-Text (`US-2.3` / `#4`).
  - Background/continuous location tracking or station-arrival geofencing.
  - Sorting the Station Selector Modal list by GPS distance.

## Capabilities

### New Capabilities
<!-- None: extends the existing `train-search` capability. -->

### Modified Capabilities
- `train-search`: Adds nearest-station GPS lookup (`أقرب محطة لموقعي`) on the departure station field with runtime location permission handling, offline Haversine station matching, loading feedback, persistence, and error recovery.

## Impact

- **`shared/`**: Adds `com.enr.trains.platform.location` (`LocationProvider`, `PlatformLocationProvider.{android,ios}.kt`) and `NearestStationFinder.kt`, extends `SearchContract.kt`, `SearchViewModel.kt`, `KoinModules.{kt,android.kt,ios.kt}`, and `commonTest` unit tests.
- **`composeApp/` & `iosApp/`**: Adds `LocationPermissionRequester.{kt,android.kt,ios.kt}`, updates `SearchScreen.kt`, `App.kt`, `AndroidManifest.xml`, and `iosApp/iosApp/Info.plist`.
- **Dependencies**: Zero new external Gradle or CocoaPods dependencies (uses native Android `LocationManager` + `ActivityResultContracts` and native iOS `CoreLocation`).
