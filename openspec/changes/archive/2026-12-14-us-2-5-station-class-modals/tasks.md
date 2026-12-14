# Tasks

## 1. Arabic Normalization & Offline Train Class Data Layer (`shared/`)

- [x] 1.1 Create `ArabicNormalizer.kt` (`normalizeArabic`) in `shared/src/commonMain/kotlin/com/enr/trains/data/station/` handling `أ/إ/آ → ا`, `ة → ه`, `ى → ي`, harakat/tatweel removal, and whitespace normalization, and verify edge cases in `ArabicNormalizerTest` (`./gradlew :shared:testDebugUnitTest`).
- [x] 1.2 Create `TrainClass`, `TrainClassRepository`, and `BundledSqliteTrainClassRepository` in `shared/src/commonMain/kotlin/com/enr/trains/data/trainclass/` querying `SELECT id, ar_classname, en_classname FROM classes ORDER BY id ASC` via `BundledSQLiteDriver`, and verify row mapping, ordering, and resource closing in `BundledSqliteTrainClassRepositoryTest` (`./gradlew :shared:testDebugUnitTest`).

## 2. Extended Search Orbit MVI & Koin Wiring (`shared/`)

- [x] 2.1 Extend `SearchContract` (`SearchState` with `stationSearchQuery`, `filteredStations`, `trainClasses`, `selectedClassIds`, `isClassModalOpen`, `draftSelectedClassIds`; `SearchSideEffect.NavigateToTimetable` with `selectedClassIds`) and `SearchViewModel` with station search intents (`updateStationQuery`, `clearStationQuery`) and class modal draft/commit intents (`openClassModal`, `dismissClassModal`, `toggleClassSelection`, `toggleAllClasses`, `applyClassSelection`).
- [x] 2.2 Extend `SearchViewModelTest` (`orbit-test`) to cover Arabic-normalized station filtering, query clear/reset on select & dismiss, loading bundled train classes, opening class modal with all selected by default, `إلغاء التحديد`/`تحديد الكل`, partial class selection + apply, dismiss discarding draft changes, zero-selected apply guard, and forwarding `selectedClassIds` in `NavigateToTimetable`; verify via `./gradlew :shared:testDebugUnitTest`.
- [x] 2.3 Register `TrainClassRepository` in `sharedModule` (`KoinModules.kt`), wire it into `SearchViewModel`, and update `KoinModulesTest` to verify resolution (`./gradlew :shared:testDebugUnitTest`).

## 3. Stitch Station & Class Modals UI (`composeApp/`)

- [x] 3.1 Create `StationSelectorModal.kt` matching Stitch `f9c1df420a7a4e3097c6292612e0dd11` using `NileRailTokens` only: full-viewport dark RTL modal with close (`X`) button, dynamic title (`محطة القيام` / `محطة الوصول`), filtered station count, live search bar (`ابحث عن اسم المحطة...`) with clear button, clean station-name-only list, and empty-search state (`لم يتم العثور على محطات مطابقة`); verify compilation with `./gradlew :composeApp:compileDebugKotlinAndroid`.
- [x] 3.2 Create `TrainClassSelectorModal.kt` matching Stitch `244f493655f8469684ccf9b564c92230` using `NileRailTokens` only: full-viewport dark RTL modal with close (`X`) button, centered title (`فئات ودرجات القطارات`), `إلغاء التحديد` / `تحديد الكل` toggle action, `الكل (جميع الفئات)` master checkbox card, `الأسطول والدرجات المتاحة` divider with `N محدد` badge, multi-select checkboxes for all catalog classes, zero-selection hint, and sticky emerald `تطبيق` CTA; verify compilation with `./gradlew :composeApp:compileDebugKotlinAndroid`.
- [x] 3.3 Update `SearchScreen.kt` (add elevated `الدرجة / Class` row with summary label + replace temporary bottom sheet with `StationSelectorModal` + mount `TrainClassSelectorModal`), extend `AppRoute.Timetable` (`selectedClassIdsCsv`), `TimetablePlaceholderScreen.kt`, and `App.kt` wiring; verify zero hardcoded hex colors or platform (`رصيف`) references and clean build via `./gradlew :composeApp:assembleDebug`.

## 4. End-to-End Integration Verification

- [x] 4.1 Run full verification suite (`./gradlew :shared:testDebugUnitTest :composeApp:assembleDebug --no-daemon` and `openspec validate us-2-5-station-class-modals --strict`) and confirm all unit tests, debug APK assembly, and strict OpenSpec validation pass.

## Workflow follow-up

- Review implementation against GitHub Issue `#6` (`US-2.5`) acceptance criteria.
- Run `/openspec-archive-change us-2-5-station-class-modals`, commit and push with `Closes #6`, then proceed to `US-2.4` (Date, Time & Holiday Filters).
