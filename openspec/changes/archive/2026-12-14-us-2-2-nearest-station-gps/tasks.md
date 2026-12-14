# Tasks

## 1. Haversine Nearest-Station Matcher & GPS Platform Bridge (`shared/`)

- [x] 1.1 Create `NearestStationFinder.kt` in `shared/src/commonMain/kotlin/com/enr/trains/data/station/` (`GeoPoint`, `NearestStationMatch`, `haversineDistanceKm`, `findNearestStation`, `formatDistanceKm`) ignoring invalid/zero coordinates, and verify distance accuracy and edge cases in `NearestStationFinderTest` (`./gradlew :shared:testDebugUnitTest`).
- [x] 1.2 Create `LocationProvider.kt` (`LocationResult`, `LocationProvider`, `expect class PlatformLocationProvider`) in `shared/src/commonMain/kotlin/com/enr/trains/platform/location/`, implement Android (`LocationManager` API 24–35 with fresh last-known check and 10s timeout) and iOS (`CoreLocation` `CLLocationManager` with strong delegate retention), and register `LocationProvider` in `KoinModules.{android,ios}.kt`.

## 2. Search Orbit MVI GPS Integration & Tests (`shared/`)

- [x] 2.1 Extend `SearchContract` (`isLocatingNearestStation`, `nearestStationDistanceKm`, `locationErrorMessage`, Arabic `SearchCopy` location messages) and `SearchViewModel` (`requestNearestStation`, `onLocationPermissionDenied`, persisting GPS-matched departure station and clearing GPS badges/errors on manual pick or swap).
- [x] 2.2 Extend `SearchViewModelTest` (`orbit-test`) to cover GPS success updating & persisting nearest departure station, `PermissionDenied`, `LocationDisabled`, `Unavailable`, `onLocationPermissionDenied`, and clearing GPS state on manual pick/swap; update `KoinModulesTest` for `LocationProvider` and verify via `./gradlew :shared:testDebugUnitTest`.

## 3. Stitch GPS UI & Android/iOS Permission Wiring (`composeApp/` & `iosApp/`)

- [x] 3.1 Add `ACCESS_COARSE_LOCATION` and `ACCESS_FINE_LOCATION` permissions to `composeApp/src/androidMain/AndroidManifest.xml`, add `NSLocationWhenInUseUsageDescription` to `iosApp/iosApp/Info.plist`, and implement `rememberLocationPermissionRequester` (`commonMain`, `androidMain`, `iosMain`).
- [x] 3.2 Update `SearchScreen.kt` (add emerald `"أقرب محطة لموقعي"` pill chip with crosshair icon and loading state inside the `محطة القيام` field, inline distance confirmation, and `#EF4444` location error banner using `NileRailTokens` only) and wire `rememberLocationPermissionRequester` in `App.kt`; verify zero hardcoded hex colors or platform (`رصيف`) references and clean build via `./gradlew :composeApp:assembleDebug`.

## 4. End-to-End Integration Verification

- [x] 4.1 Run full verification suite (`./gradlew :shared:testDebugUnitTest :composeApp:assembleDebug --no-daemon` and `openspec validate us-2-2-nearest-station-gps --strict`) and confirm all unit tests, debug APK assembly, and strict OpenSpec validation pass.

## Workflow follow-up

- Review implementation against GitHub Issue `#3` (`US-2.2`) acceptance criteria.
- Run `/openspec-archive-change us-2-2-nearest-station-gps`, commit and push with `Closes #3`.
