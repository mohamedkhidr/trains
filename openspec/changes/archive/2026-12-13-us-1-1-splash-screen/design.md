# Design

## Context

See `proposal.md` for motivation and scope (`Refs #1`). Today `composeApp` renders a static starter card in `App.kt` with no Koin DI graph, no Compose Navigation host, no Orbit MVI ViewModels, and no runtime packaging/opening of the root `tut` SQLite database.

**Stitch Visual Reference:**
- Splash layout: Stitch project `7959726737429175079`, screen `83fcafd562f041a1bd1e3c6f233d121c` (`شاشة البداية - أيقونة قاطرة الهينشل على السكة`)
- Henschel front-face artwork: screen `9bd6ddcdd15646a99d1acd456aaa163b` (`1024x1024` PNG on `#0E141D`)

## Goals / Non-Goals

**Goals:**
- Establish the reusable KMM app bootstrap (Koin DI, Orbit MVI, type-safe Compose Navigation, bundled `tut` SQLite access) during `US-1.1`.
- Match the Stitch Splash screen layout (`#0E141D`, emerald glow, `256.dp` Henschel icon, Arabic RTL typography, emerald gradient progress bar + percentage + Arabic status label).
- Guarantee 100% offline startup on both Android and iOS with testable MVI state transitions.

**Non-Goals:**
- Implementing Search UI or train query DAOs (deferred to `US-2.1`–`US-2.5`).
- Adding network calls or Ktor endpoints during startup.

## Decisions

### 1. Dual-Database Strategy: `BundledSQLiteDriver` for `tut` + Room KMP for App State
- **Decision:** Package `tut` as a bundled read-only railway catalog asset (`tut.db`), copy it to app-private storage once per database version via a platform `expect`/`actual` `DatabaseAssetCopier`, and open/verify it using `androidx.sqlite.driver.bundled.BundledSQLiteDriver` (checking `SELECT COUNT(*) FROM stations` > 0). Reserve Room KMP `@Database` (`EnrUserDatabase` in `enr_user.db`) for mutable user tables added in later stories (favorites, recent searches, seat selections, offline AI history).
- **Rationale:** `tut` carries a legacy `room_master_table` hash (`19c668c1cb3957fa123db2a192de7c0c`) across 37 tables and was recently migrated with new columns (`runs_on_fridays`, `ar_normalized`, `en_profilename`, `section_list`). Pointing Room `@Database` directly at `tut` would require mirroring all 37 legacy tables identically and regenerating Room's identity hash, risking startup crashes. Opening `tut` with `BundledSQLiteDriver` guarantees identical SQLite 3 behavior on Android and iOS with zero schema-hash conflicts while still using AndroidX's multiplatform SQLite stack.
- **Alternative Considered:** Mapping all 37 `tut` tables to Room `@Entity` classes and dropping `room_master_table`. Rejected due to unnecessary boilerplate for 24 unused legacy tables.

### 2. Orbit MVI Contract (`SplashViewModel` in `shared/`)
- **State (`SplashState`):**
  ```kotlin
  data class SplashState(
      val progress: Int = 0,          // 0..100
      val statusText: String = "جارِ تهيئة قاعدة بيانات المحطات...",
      val errorMessage: String? = null,
      val isRetrying: Boolean = false,
  )
  ```
- **Intents (methods on `SplashViewModel`):**
  - `startInitialization()` — invoked once on container creation; idempotent while running.
  - `retry()` — clears `errorMessage`, resets progress, and re-runs initialization.
- **Side Effects (`SplashSideEffect`):**
  - `data object NavigateToSearch : SplashSideEffect`
- **Initialization Stages:**
  - `25%` (`جارِ تهيئة قاعدة بيانات المحطات...`) → copy/check `tut.db` in app storage
  - `65%` (`جارِ تحميل مواعيد قطارات تالجو والروسي...`) → open `tut.db` via `BundledSQLiteDriver` and verify `stations` + `travels` counts
  - `90%` (`تجهيز محرك البحث السريع...`) → verify Room `EnrUserDatabase` builder readiness
  - `100%` (`جاهز للانطلاق`) → brief visual settle (`300ms` configurable via injected clock/delay for instant unit tests) → `postSideEffect(SplashSideEffect.NavigateToSearch)`
  *(Note: Copy omits the Stitch mock phrase `أرصفة محطة مصر` to stay compliant with the project rule against platform/`رصيف` references.)*

### 3. Platform Bridges (`expect`/`actual`) & Koin Modules
- **`shared/src/commonMain`:**
  - `interface RailwayDatabaseInitializer { suspend fun prepareCatalog(): Int }` (returns verified station count)
  - `expect class CatalogFileProvider` (`androidMain`: copies from Android assets `tut.db` to `context.getDatabasePath("tut.db")`; `iosMain`: copies from `NSBundle.mainBundle` resource `tut.db` to `NSDocumentDirectory/tut.db`, version-stamped via a small `.version` marker file matching `301`).
  - `expect fun platformModule(): Module`
  - `val sharedModule = module { single<RailwayDatabaseInitializer> { ... }; viewModelOf(::SplashViewModel) }`
  - `fun initKoin(appDeclaration: KoinAppDeclaration = {})` called once from Android `EnrApplication` and iOS `MainViewController`.
- **Navigation (`composeApp/commonMain`):**
  - `@Serializable sealed interface AppRoute { @Serializable data object Splash : AppRoute; @Serializable data object Search : AppRoute }`
  - `NavHost(startDestination = AppRoute.Splash)` pops `AppRoute.Splash` with `inclusive = true` when handling `SplashSideEffect.NavigateToSearch`.

### 4. Visual Tokens & Asset Packaging
- Download the Henschel front-face PNG from Stitch (`9bd6ddcdd15646a99d1acd456aaa163b`) into `composeApp/src/commonMain/composeResources/drawable/ic_henschel_front.png`.
- Extend `NileRailTokens` in `NileRailTheme.kt` with the exact Stitch surface/accent colors observed in screen `83fcafd562f041a1bd1e3c6f233d121c` (`SurfaceContainer = #1A2029`, `PrimaryGlow = #4EDEA3`, `SecondaryTeal = #6BD8CB`, `OnSurface = #DDE2F0`, `OnSurfaceVariant = #BBCABF`) while keeping `#0E141D`, `#161C25`, `#10B981`, and `8.dp` intact.
- Android `themes.xml` / window background set to `#0E141D` so there is no white system flash before Compose draws.

### 5. Native Launcher Icon & Splash Screen Handoff (Android & iOS)
- **Android (`composeApp/androidMain`):**
  - Add `androidx.core:core-splashscreen` (`1.0.1`) to `gradle/libs.versions.toml` and `composeApp/build.gradle.kts`.
  - Provide adaptive launcher icon resources (`mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml` using `#0E141D` background and a properly inset Henschel foreground drawable, plus fallback PNG mipmap/drawable assets) and register `android:icon="@mipmap/ic_launcher"` and `android:roundIcon="@mipmap/ic_launcher_round"` in `AndroidManifest.xml`.
  - Define `Theme.EgyptTrains.Splash` extending `Theme.SplashScreen` with `windowSplashScreenBackground = @color/enr_background` (`#0E141D`), `windowSplashScreenAnimatedIcon = @drawable/ic_splash_henschel`, and `postSplashScreenTheme = @style/Theme.EgyptTrains`.
  - Call `installSplashScreen()` before `super.onCreate()` in `MainActivity` and attach a smooth `setOnExitAnimationListener` fade-out transition so the centered OS Henschel icon seamlessly reveals the centered Henschel icon and progress bar inside Compose `SplashScreen` on `#0E141D`.
- **iOS (`iosApp/`):**
  - Add `iosApp/iosApp/Assets.xcassets/` containing `AppIcon.appiconset` (1024×1024 Henschel PNG), `LaunchBackground.colorset` (`#0E141D`), and `HenschelLaunch.imageset` (Henschel PNG), registered in `iosApp.xcodeproj/project.pbxproj`.
  - Configure `UILaunchScreen` in `iosApp/iosApp/Info.plist` with `UIColorName = LaunchBackground` and `UIImageName = HenschelLaunch` so iOS displays the matching centered Henschel icon on `#0E141D` and transitions directly into `MainViewController` / `SplashScreen`.

## Risks / Trade-offs

- **[Asset duplication of `tut` for Android & iOS]** → Copy `tut` via a Gradle task or shared resource location so Android (`assets/tut.db`) and iOS (`iosApp` bundle) always package the exact root `tut` file without drifting.
- **[Test flakiness from splash delay]** → Inject a `SplashDelayer` (`suspend fun delayMillis(ms: Long)`) into `SplashViewModel` so `orbit-test` tests run deterministically with zero real wall-clock sleep.
- **[iOS build cannot execute locally on Windows]** → Keep `iosMain` code strictly aligned with Foundation/UIKit Kotlin/Native APIs and rely on the `macos-15` GitHub Actions job (`:composeApp:linkDebugFrameworkIosSimulatorArm64`) for compile verification.
