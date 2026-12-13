# Tasks

## 1. Bundled Database & Room KMP Foundation (`shared/`)

- [x] 1.1 Define `RailwayDatabaseInitializer`, `CatalogFileProvider` (`expect`/`actual` for Android assets and iOS `NSBundle` -> `NSDocumentDirectory` with version marker `301`), and `BundledSQLiteDriver` verification query (`SELECT COUNT(*) FROM stations`) in `shared/src/`; verify with unit test covering fresh copy, already-copied skip, and failure propagation (`.\gradlew.bat :shared:testDebugUnitTest`).
- [x] 1.2 Add the minimal Room KMP `EnrUserDatabase` skeleton (`@Database` + platform `expect`/`actual` builder) in `shared/src/` so KSP code generation succeeds for Android and iOS targets; verify via `.\gradlew.bat :shared:kspDebugKotlinAndroid :shared:testDebugUnitTest`.
- [x] 1.3 Configure Koin DI modules (`sharedModule`, `platformModule`, and `initKoin`) in `shared/src/` binding `RailwayDatabaseInitializer`, `SplashDelayer`, and `SplashViewModel`; verify Koin module resolution in a `commonTest` unit test (`.\gradlew.bat :shared:testDebugUnitTest`).

## 2. Orbit MVI State Management & Tests (`shared/`)

- [x] 2.1 Implement `SplashState`, `SplashSideEffect`, `SplashDelayer`, and `SplashViewModel` (`ContainerHost<SplashState, SplashSideEffect>`) in `shared/src/commonMain/` with staged Arabic progress (`25%` -> `65%` -> `90%` -> `100%`), `NavigateToSearch` side effect, and `retry()` recovery; verify with `orbit-test` unit tests in `shared/src/commonTest/` covering happy path, error state, and retry (`.\gradlew.bat :shared:testDebugUnitTest`).

## 3. Splash UI, Assets & Navigation (`composeApp/`)

- [x] 3.1 Download the Henschel front-face icon from Stitch (`9bd6ddcdd15646a99d1acd456aaa163b`) into `composeApp/src/commonMain/composeResources/drawable/ic_henschel_front.png` and extend `NileRailTokens` in `NileRailTheme.kt` with the Stitch splash tokens (`#1A2029`, `#4EDEA3`, `#6BD8CB`, `#DDE2F0`, `#BBCABF`); verify Compose resource generation succeeds (`.\gradlew.bat :composeApp:generateComposeResClass`).
- [x] 3.2 Implement `SplashScreen` composable in `composeApp/src/commonMain/` matching Stitch screen `83fcafd562f041a1bd1e3c6f233d121c` (RTL dark `#0E141D`, ambient emerald glow, centered `256.dp` Henschel icon, Arabic branding `سكك حديد مصر`, animated emerald gradient progress bar + percentage + Arabic status label, and `#EF4444` error + `إعادة المحاولة` retry UI); verify compilation via `.\gradlew.bat :composeApp:compileDebugKotlinAndroid`.
- [x] 3.3 Replace placeholder `App.kt` with type-safe Compose Navigation (`AppRoute.Splash` -> `AppRoute.Search` placeholder) wired to `koinViewModel<SplashViewModel>()` and `popUpTo(AppRoute.Splash) { inclusive = true }` on `NavigateToSearch`; verify compilation via `.\gradlew.bat :composeApp:compileDebugKotlinAndroid`.

## 4. Android & iOS Platform Wiring

- [x] 4.1 Package root `tut` into Android assets (`tut.db` via Gradle copy task), wire `EnrApplication` (`initKoin` with `androidContext`) + dark `#0E141D` window background theme in `AndroidManifest.xml`/`themes.xml`, and wire `initKoin()` in `MainViewController.kt` plus `tut.db` bundle reference in `iosApp/`; verify Android debug APK builds cleanly (`.\gradlew.bat :composeApp:assembleDebug`).
- [x] 4.2 Add Android adaptive Henschel launcher icons (`ic_launcher` / `ic_launcher_round` with `#0E141D` background and inset foreground), add `androidx.core:core-splashscreen`, configure `Theme.EgyptTrains.Splash` in `themes.xml`/`AndroidManifest.xml`, and call `installSplashScreen()` with smooth exit handoff in `MainActivity`; verify via `.\gradlew.bat :composeApp:assembleDebug`.
- [x] 4.3 Add iOS `Assets.xcassets` (`AppIcon.appiconset`, `LaunchBackground.colorset` `#0E141D`, `HenschelLaunch.imageset`), wire `Assets.xcassets` in `iosApp.xcodeproj/project.pbxproj`, and configure `UILaunchScreen` in `iosApp/iosApp/Info.plist` so iOS launches with the Henschel icon on `#0E141D`.

## 5. End-to-End Verification

- [x] 5.1 Run full local verification (`.\gradlew.bat :shared:testDebugUnitTest :composeApp:assembleDebug` and `openspec validate us-1-1-splash-screen --strict`) and confirm all tests pass and zero validation issues remain.
- [x] 5.2 Re-run full local verification (`.\gradlew.bat :shared:testDebugUnitTest :composeApp:assembleDebug` and `openspec validate us-1-1-splash-screen --strict`) after adding launcher icons and native splash handoff.

## Workflow follow-up

- Open a PR on branch `feat/us-1-1-splash-screen` referencing `Closes #1` and verify CI passes (including macOS iOS framework link).
- Archive the change with `/openspec-archive-change us-1-1-splash-screen` once merged.
