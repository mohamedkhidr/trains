# Proposal

**GitHub Issue:** Refs #1 / Closes #1 (`[US-1.1] Splash Screen`)

## Why

Travelers opening the Egyptian National Railways (ENR) app need immediate brand recognition and visual feedback while the bundled offline railway SQLite database (`tut`) is prepared for local querying. Replacing the starter placeholder screen with a dedicated splash flow also establishes the shared KMM application bootstrap (Koin DI, Orbit MVI, Compose Navigation, and local database initialization) required by all subsequent user stories.

## What Changes

- **In Scope:**
  - **Shared (`shared/`):**
    - Offline database bootstrap service (`DatabaseInitializer`) that copies/verifies the bundled `tut` SQLite database into app storage and confirms it opens via Room KMP + `BundledSQLiteDriver`.
    - `SplashViewModel` built with Orbit MVI (`ContainerHost<SplashState, SplashSideEffect>`) exposing staged progress (`0–100%`), Arabic status text, error/retry state, and a one-off `NavigateToSearch` side effect.
    - Koin shared module (`appModule`, `platformModule`) wiring database initialization and `SplashViewModel`.
    - Unit tests in `shared/src/commonTest/` using `orbit-test` and `kotlinx-coroutines-test`.
  - **Compose UI (`composeApp/commonMain`):**
    - `SplashScreen` matching Stitch design screen `83fcafd562f041a1bd1e3c6f233d121c` with the Henschel locomotive front-face asset (`9bd6ddcdd15646a99d1acd456aaa163b`) seamlessly rendered on `#0E141D`, subtle emerald ambient glow, RTL Arabic branding (`سكك حديد مصر`), and smooth gradient progress bar with percentage and status text.
    - Type-safe Compose Navigation host (`NavHost`) starting at `AppRoute.Splash` and transitioning to a minimal `AppRoute.Search` placeholder destination (replacing Splash on the back stack).
  - **Android (`composeApp/androidMain`) & iOS (`composeApp/iosMain` + `iosApp/`):**
    - Bundled `tut` database packaging and platform-specific `expect`/`actual` file-copy + Room `DatabaseBuilder` setup.
    - Koin initialization entry points (`MainActivity` / `EnrApplication` on Android; `MainViewController` / `initKoin()` on iOS).
    - Henschel locomotive app launcher icon (Android adaptive icon + iOS `AppIcon`) and native launch-screen handoff (`androidx.core:core-splashscreen` on Android, `UILaunchScreen` on iOS) linking seamlessly into the Compose `SplashScreen` on `#0E141D`.
- **Out of Scope:**
  - Full Search screen UI, station/class selectors, and train search queries (covered in Issues `#2`–`#6`).
  - Remote API calls or network syncing (the app operates 100% offline).

## Capabilities

### New Capabilities
- `splash-screen`: Branded offline launch experience using the Henschel locomotive as the Android/iOS app launcher icon with a seamless native-to-Compose splash handoff on `#0E141D`, initializing the bundled `tut` SQLite database with staged progress feedback, handling initialization retry on failure, and transitioning to the Search route once ready.

### Modified Capabilities
*(None — this is the first capability introduced in the project.)*

## Impact

- **Modules affected:** `shared/` (data init, DI, Orbit MVI, tests), `composeApp/` (resources, adaptive launcher icons, AndroidX SplashScreen, navigation shell, `SplashScreen`, Android/iOS bootstrap), `iosApp/` (`Assets.xcassets` `AppIcon` + `LaunchScreen`, bundled DB resource).
- **Assets added:** Henschel locomotive PNG (`composeResources/drawable/`, Android mipmap/adaptive icon & splash drawables, iOS `Assets.xcassets`) and packaged `tut` SQLite asset for Android & iOS offline initialization.
- **Dependencies:** Adds `androidx.core:core-splashscreen` on Android alongside already-configured Koin, Orbit MVI, Room KMP + `sqlite-bundled`, and Compose Multiplatform Navigation.
