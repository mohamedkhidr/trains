# Design

## Context

`US-2.1`, `US-2.4`, and `US-2.5` completed the Search card's station selection, swap, searchable station modal, multi-select class modal, and date/time/holiday filters. All `656/656` displayable (`disp = 1`) stations in `tut.db` already include verified Egypt latitude/longitude coordinates (`lat` in `23.97..31.42`, `lng` in `27.24..32.95`), loaded into `SearchState.stations`.

See `proposal.md` for motivation and scope boundaries.

### Stitch Design Reference
- **Stitch Project:** `projects/7959726737429175079` (`UI UX Redesign Studio`)
- **Stitch Screen:** `be5ff7a96c054b2dbfccba4f0ba9b20b` (`البحث عن القطارات - ثيم ENR المعتمد`)
- **Placement inside `SearchScreen` Departure Card (`محطة القيام`):**
  - Compact pill chip (`RoundedCornerShape(50)`, `AccentEmeraldMuted.copy(alpha = 0.65f)` fill, `1.dp` border `AccentEmerald.copy(alpha = 0.45f)`, crosshair icon + `"أقرب محطة لموقعي"` in `PrimaryGlow` `11.sp` bold) placed cleanly inside the Departure station card so tapping the chip triggers GPS lookup without opening the station modal (tapping the card body still opens `StationSelectorModal`).
  - While locating (`state.isLocatingNearestStation == true`): displays a `12.dp` emerald `CircularProgressIndicator` + `"جاري التحديد..."` and ignores duplicate taps.
  - After a successful GPS match (`state.nearestStationDistanceKm != null`): renders a subtle emerald confirmation caption (e.g., `"أقرب محطة لموقعك: القاهرة (1.2 كم)"`) inside the card; cleared automatically when the user manually chooses or swaps stations.
  - On error (`state.locationErrorMessage != null`): renders the existing `#EF4444` `ErrorBanner` inside the Search card; cleared automatically on the next station pick, swap, retry, or search action.

## Goals / Non-Goals

**Goals:**
- Keep the GPS stack 100% offline-capable and free of proprietary Play Services dependencies by using native Android `LocationManager` and native iOS `CoreLocation`.
- Separate runtime permission prompting (`composeApp/` `rememberLocationPermissionRequester`) from coordinate acquisition (`shared/` `LocationProvider`) so `SearchViewModel` remains pure Kotlin and fully testable in `commonTest` with `orbit-test`.
- Compute nearest stations in pure Kotlin using the Haversine formula (`NearestStationFinder`) over the already-loaded `disp = 1` stations.

**Non-Goals:**
- Continuous GPS streaming, geofencing, or background location permissions (`ACCESS_BACKGROUND_LOCATION`).
- Opening OS Settings intents automatically (the inline Arabic message guides the user cleanly without leaving the app unexpectedly).
- Adding Play Services `play-services-location` or third-party KMP permission libraries.

## Decisions

### 1. Offline Nearest Station Algorithm (`shared/src/commonMain/kotlin/com/enr/trains/data/station/NearestStationFinder.kt`)
- **Data types:**
  ```kotlin
  data class GeoPoint(
      val lat: Double,
      val lng: Double,
  )

  data class NearestStationMatch(
      val station: Station,
      val distanceKm: Double,
  )
  ```
- **Haversine Formula:**
  - `haversineDistanceKm(origin: GeoPoint, targetLat: Double, targetLng: Double): Double` using Earth radius `6371.0` km (`kotlin.math.sin`, `cos`, `asin`, `sqrt`, `PI`).
  - `findNearestStation(origin: GeoPoint, stations: List<Station>): NearestStationMatch?`:
    - Ignores any station with invalid/zero coordinates (`lat == 0.0 && lng == 0.0`, `lat !in -90.0..90.0`, `lng !in -180.0..180.0`).
    - Returns the station with minimum Haversine distance (`minByOrNull`), or `null` if no valid stations exist.
  - Pure formatter `formatDistanceKm(distanceKm: Double): String` (e.g., `< 1.0` → `"أقل من 1 كم"`, otherwise 1 decimal place like `"2.4 كم"`).

### 2. Multiplatform GPS Bridge (`shared/src/*/kotlin/com/enr/trains/platform/location/`)
- **Contract (`commonMain`):**
  ```kotlin
  sealed interface LocationResult {
      data class Success(val location: GeoPoint) : LocationResult
      data object PermissionDenied : LocationResult
      data object LocationDisabled : LocationResult
      data object Unavailable : LocationResult
  }

  interface LocationProvider {
      suspend fun getCurrentLocation(): LocationResult
  }

  expect class PlatformLocationProvider : LocationProvider
  ```
- **Android Implementation (`androidMain/PlatformLocationProvider.android.kt`):**
  - Constructor takes `private val context: Context` (injected via `androidContext()` in `platformModule()`).
  - Checks `ContextCompat.checkSelfPermission` for `ACCESS_FINE_LOCATION` or `ACCESS_COARSE_LOCATION` → if neither granted, returns `LocationResult.PermissionDenied`.
  - Uses `context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager`.
  - Checks if `GPS_PROVIDER` or `NETWORK_PROVIDER` is enabled → if neither enabled, falls back to any fresh `lastKnownLocation` (< 10 minutes old); if none, returns `LocationResult.LocationDisabled`.
  - First checks freshest `getLastKnownLocation` across enabled providers if age <= 2 minutes for instant response.
  - Otherwise requests a fresh single fix with a `10_000L` ms coroutine timeout:
    - On Android API 30+ (`Build.VERSION.SDK_INT >= Build.VERSION_CODES.R`): `locationManager.getCurrentLocation(provider, cancellationSignal, context.mainExecutor, consumer)` cleanly wired into `suspendCancellableCoroutine` (cancelling `CancellationSignal` on cancellation!).
    - On Android API 24–29: `locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())` with `removeUpdates(listener)` on cancellation.
    - If a fresh fix times out, falls back to best available `getLastKnownLocation` before returning `LocationResult.Unavailable`.
- **iOS Implementation (`iosMain/PlatformLocationProvider.ios.kt`):**
  - Uses `platform.CoreLocation.CLLocationManager` + `CLLocationManagerDelegateProtocol` on the main queue via `suspendCancellableCoroutine`:
    - If `!CLLocationManager.locationServicesEnabled()` → returns `LocationResult.LocationDisabled`.
    - Inspects `authorizationStatus()`:
      - `kCLAuthorizationStatusDenied` / `kCLAuthorizationStatusRestricted` → `LocationResult.PermissionDenied`.
      - `kCLAuthorizationStatusNotDetermined` → calls `requestWhenInUseAuthorization()` and waits for `locationManagerDidChangeAuthorization` callback, then proceeds to `requestLocation()` if authorized or returns `PermissionDenied`.
      - `kCLAuthorizationStatusAuthorizedWhenInUse` / `kCLAuthorizationStatusAuthorizedAlways` → calls `requestLocation()`.
    - Retains strong reference to delegate while request is in flight and cleans up on completion/cancellation (avoiding Kotlin/Native weak-delegate GC Pitfall!).

### 3. Runtime Permission Bridge (`composeApp/src/*/kotlin/com/enr/trains/platform/`)
- **`commonMain/LocationPermissionRequester.kt`:**
  ```kotlin
  @Composable
  expect fun rememberLocationPermissionRequester(
      onGranted: () -> Unit,
      onDenied: () -> Unit,
  ): () -> Unit
  ```
- **`androidMain/LocationPermissionRequester.android.kt`:**
  - Uses `rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions())` requesting `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION`.
  - If either permission is already granted (`ContextCompat.checkSelfPermission`), invokes `onGranted()` immediately; otherwise launches the system runtime permission dialog and routes result to `onGranted()` (if either Fine or Coarse granted) or `onDenied()`.
- **`iosMain/LocationPermissionRequester.ios.kt`:**
  - Returns `onGranted` directly because `PlatformLocationProvider` on iOS triggers `CLLocationManager.requestWhenInUseAuthorization()` natively during `getCurrentLocation()`.

### 4. Extended Orbit MVI Contract & Koin Wiring
- **`SearchCopy` additions:**
  - `ERROR_LOCATION_PERMISSION = "يرجى السماح بصلاحية الموقع لتحديد أقرب محطة لموقعك."`
  - `ERROR_LOCATION_DISABLED = "يرجى تفعيل خدمة الموقع (GPS) على الجهاز ثم المحاولة مرة أخرى."`
  - `ERROR_LOCATION_UNAVAILABLE = "تعذر تحديد موقعك الحالي. تأكد من الإشارة وحاول مرة أخرى."`
- **`SearchState` additions:**
  - `val isLocatingNearestStation: Boolean = false`
  - `val nearestStationDistanceKm: Double? = null`
  - `val locationErrorMessage: String? = null`
- **`SearchViewModel` updates:**
  - Injects `locationProvider: LocationProvider` (passed from Koin; `platformModule()` provides `single<LocationProvider> { PlatformLocationProvider(androidContext()) }` on Android and `single<LocationProvider> { PlatformLocationProvider() }` on iOS).
  - `requestNearestStation()`:
    - Guards against re-entry (`if (state.isLocatingNearestStation || state.stations.isEmpty()) return@intent`).
    - Sets `isLocatingNearestStation = true, locationErrorMessage = null, validationError = null`.
    - Calls `val result = withContext(ioDispatcher) { locationProvider.getCurrentLocation() }`.
    - Handles all 4 `LocationResult` branches:
      - `Success(point)`: runs `findNearestStation(point, state.stations)`. If matched, updates `departureStation = match.station`, `nearestStationDistanceKm = match.distanceKm`, `isLocatingNearestStation = false`, and persists `(match.station.id, state.arrivalStation?.id)` via `SearchPreferencesStore`. If null, sets `locationErrorMessage = SearchCopy.ERROR_LOCATION_UNAVAILABLE`.
      - `PermissionDenied`: sets `isLocatingNearestStation = false, locationErrorMessage = SearchCopy.ERROR_LOCATION_PERMISSION`.
      - `LocationDisabled`: sets `isLocatingNearestStation = false, locationErrorMessage = SearchCopy.ERROR_LOCATION_DISABLED`.
      - `Unavailable`: sets `isLocatingNearestStation = false, locationErrorMessage = SearchCopy.ERROR_LOCATION_UNAVAILABLE`.
  - `onLocationPermissionDenied()`: sets `isLocatingNearestStation = false, locationErrorMessage = SearchCopy.ERROR_LOCATION_PERMISSION`.
  - Manual station selection (`selectStation`) and `swapStations` clear `nearestStationDistanceKm = null` and `locationErrorMessage = null`.

## Risks / Trade-offs

- **Indoor GPS cold-start latency on Android** → Mitigated by checking `NETWORK_PROVIDER` alongside `GPS_PROVIDER`, reusing a recent `lastKnownLocation` (<= 2 min) immediately, capping active fix waits at 10s, and falling back to last-known fix if timed out.
- **Kotlin/Native weak `CLLocationManager.delegate` GC** → Mitigated by holding a strong reference to the delegate object inside the `suspendCancellableCoroutine` continuation until completion or cancellation.
- **No Play Services FusedLocationProvider** → Pure `LocationManager` avoids adding ~2MB of Google Play Services and works on Play-Services-free Android devices and offline environments cleanly.
