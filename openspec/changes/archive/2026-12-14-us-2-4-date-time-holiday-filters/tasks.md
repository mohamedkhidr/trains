# Tasks

## 1. Date, Time-of-Day & Holiday Filter Domain Layer (`shared/`)

- [x] 1.1 Create `SearchScheduleFilters.kt` in `shared/src/commonMain/kotlin/com/enr/trains/feature/search/` defining `TimeOfDayFilter` (`ALL`, `MORNING`, `EVENING`, `CUSTOM`), `SearchDateProvider` / `SystemSearchDateProvider` (`kotlinx-datetime`), `formatArabicTravelDate`, `formatArabicMinute`, `matchesTimeWindow`, and `matchesHolidayCheckboxFilter`, and verify all edge cases in `SearchScheduleFiltersTest` (`./gradlew :shared:testDebugUnitTest`).

## 2. Extended Search Orbit MVI & Koin Wiring (`shared/`)

- [x] 2.1 Extend `SearchContract` (`SearchValidationError.INVALID_CUSTOM_TIME_RANGE`, `SearchState` with `todayDate`, `travelDate`, `isDatePickerOpen`, `timeOfDayFilter`, `customStartMinute`, `customEndMinute`, `holidayAndFridayOnly`, `formattedTravelDate`; `SearchSideEffect.NavigateToTimetable` with travel date, time window, and holiday flag) and `SearchViewModel` with `openDatePicker`, `dismissDatePicker`, `selectTravelDate` (rejecting past dates), `selectTimeOfDay`, `updateCustomTimeRange` / hour adjusters, `toggleHolidayAndFridayOnly`, and custom-range validation on `submitSearch`.
- [x] 2.2 Extend `SearchViewModelTest` (`orbit-test`) using a deterministic `SearchDateProvider` covering default today initialization, selecting future dates while ignoring past dates, switching time-of-day pills (`الكل` / `صباحاً` / `مساءً` / `محدد`), custom time-range updates and invalid-range rejection, toggling `قطارات الجمع والإجازات`, and forwarding all filter values in `NavigateToTimetable`; verify via `./gradlew :shared:testDebugUnitTest`.
- [x] 2.3 Register `SearchDateProvider` in `sharedModule` (`KoinModules.kt`), pass it into `SearchViewModel`, and confirm `KoinModulesTest` passes (`./gradlew :shared:testDebugUnitTest`).

## 3. Stitch Date, Time & Holiday Filter UI (`composeApp/`)

- [x] 3.1 Create `TravelDatePickerModal.kt` as a full-viewport in-window dark RTL overlay (`PlatformBackHandler`, `NileRailTokens` only) with header `تاريخ الرحلة`, quick presets (`اليوم`, `غداً`, `بعد غد`), Arabic month navigation, and a 7-column Saturday-first calendar grid highlighting Fridays and disabling past dates; verify compilation with `./gradlew :composeApp:compileDebugKotlinAndroid`.
- [x] 3.2 Update `SearchScreen.kt` matching Stitch screen `be5ff7a96c054b2dbfccba4f0ba9b20b` using `NileRailTokens` only: add `تاريخ الرحلة` row beneath `الدرجة / Class`, 4-column radio pill row (`الكل` / `صباحاً` / `مساءً` / `محدد`), conditional inline custom time-range steppers (`من` / `إلى`), `قطارات الجمع والإجازات` checkbox pill, and mount `TravelDatePickerModal`; verify zero hardcoded hex colors or platform (`رصيف`) references.
- [x] 3.3 Extend `AppRoute.Timetable`, `TimetablePlaceholderScreen.kt`, and `App.kt` to forward and display travel date, time-of-day filter, and Friday/holiday filter state across Android and iOS; verify via `./gradlew :composeApp:assembleDebug`.

## 4. End-to-End Integration Verification

- [x] 4.1 Run full verification suite (`./gradlew :shared:testDebugUnitTest :composeApp:assembleDebug --no-daemon` and `openspec validate us-2-4-date-time-holiday-filters --strict`) and confirm all unit tests, debug APK assembly, and strict OpenSpec validation pass.

## Workflow follow-up

- Review implementation against GitHub Issue `#5` (`US-2.4`) acceptance criteria.
- Run `/openspec-archive-change us-2-4-date-time-holiday-filters`, commit and push with `Closes #5`.
