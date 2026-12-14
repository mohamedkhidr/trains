# Design

## Context

`US-2.1`, `US-2.2`, `US-2.4`, and `US-2.5` established the dark RTL Search card (`SearchScreen.kt`), `SearchViewModel` (Orbit MVI), bundled `tut.db` repositories (`BundledSqliteStationRepository`, `BundledSqliteTrainClassRepository`), `ArabicNormalizer`, and native platform bridges. Inspecting `tut.db` confirms `790` distinct trains in `travels` (`id`, `travelname`, `classid`, `info`, `runs_on_fridays`, `runs_on_holidays`, `only_fridays_holidays`) joined with `classes` (`ar_classname`) and `travelsdata` (`id`, `travelid`, `stationid`, `schedule` in minutes `0..1439`), including compound junction train numbers such as `713_701` and `568_569`.

See `proposal.md` for motivation and scope boundaries.

### Stitch Design Reference
- **Stitch Project:** `projects/7959726737429175079` (`UI UX Redesign Studio`)
- **Stitch Screen:** `be5ff7a96c054b2dbfccba4f0ba9b20b` (`البحث عن القطارات - ثيم ENR المعتمد`)
- **Top Action Bar above the main Search card (RTL):**
  - **Voice Search Button (`البحث الصوتي`):** `44.dp × 44.dp` surface (`CornerRadius`, `SurfaceCard`, `1.dp` border `AccentEmerald.copy(alpha = 0.4f)`), geometric `Canvas` microphone icon in `PrimaryGlow` (or emerald `CircularProgressIndicator` while listening).
  - **Mode Toggle Pill:** `Modifier.weight(1f).height(44.dp)` pill (`RoundedCornerShape(50)`, `SurfaceCard`, `1.dp` border `SurfaceElevated` or `AccentEmerald.copy(alpha = 0.55f)` when active), `Canvas` train icon in `PrimaryGlow`, label `"ذهاب إلى البحث برقم الرحلة / القطار"` (or `"العودة إلى البحث بالمحطات"` in train-number mode), and directional chevron.
- **Train-Number Card Mode:**
  - Uses the exact same dark `#161C25` Search card (`widthIn(max = 440.dp)`), swapping the station pair/filters for a dark RTL `BasicTextField` (with local synchronous `mutableStateOf` query state to preserve Samsung Arabic IME composition), clear button, primary `"بحث"` CTA, and compact selectable train match rows (`#989` emerald badge, class label, `أصل ← وجهة`, stop count, Friday/holiday badge if applicable; zero `رصيف` platform labels and zero expand chevrons).

## Goals / Non-Goals

**Goals:**
- Provide instant, 100% offline train-number lookup across all `790` trains in `tut.db`, supporting Latin digits, Arabic-Indic digits (`٠١٢٣٤٥٦٧٨٩`), and compound train numbers (`713_701`).
- Keep speech-to-text completely free of cloud SDKs or Google Play Services by using native Android `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` (with `EXTRA_PREFER_OFFLINE = true` and `ar-EG` locale) and native iOS `SFSpeechRecognizer` + `AVAudioEngine`.
- Keep all transcript parsing, digit normalization, and mode/state transitions in pure Kotlin (`shared/commonMain`) so every branch is verified in `commonTest` + `orbit-test`.

**Non-Goals:**
- Implementing the full stop-by-stop timeline (`US-4.1`) or coach specification modal (`US-4.2`); navigating to a matched train opens `TrainDetailPlaceholderScreen` via `AppRoute.TrainDetail` with the matched train's summary metadata.
- Replacing the OS speech UI with custom waveform visualizers or continuous background wake-word detection.

## Decisions

### 1. Offline Train Lookup Repository (`shared/src/commonMain/kotlin/com/enr/trains/data/train/`)
- **Domain Model (`TrainSummary.kt`):**
  ```kotlin
  data class TrainSummary(
      val id: Long,
      val trainNumber: String,
      val classId: Long,
      val classArName: String,
      val originStationName: String,
      val destinationStationName: String,
      val departureMinute: Int,
      val arrivalMinute: Int,
      val stopCount: Int,
      val info: String,
      val runsOnFridays: Boolean,
      val runsOnHolidays: Boolean,
      val onlyFridaysHolidays: Boolean,
  )
  ```
- **Pure Digit Normalization & Matcher (`TrainNumberMatcher.kt`):**
  - `normalizeTrainNumberQuery(raw: String): String`: converts Arabic-Indic (`٠`..`٩`, `U+0660..U+0669`) and Extended Arabic-Indic (`۰`..`۹`, `U+06F0..U+06F9`) digits to ASCII `0..9`, trims whitespace, and strips non-alphanumeric separators except `_`.
  - `filterTrainsByNumber(trains: List<TrainSummary>, rawQuery: String, limit: Int = 20): List<TrainSummary>`:
    - Ranks matches strictly: (1) exact `travelname` match, (2) exact compound token match (`travelname.split('_')` contains query, e.g. `"713"` matches `"713_701"`), (3) prefix match (`startsWith`), (4) substring match (`contains`).
- **SQLite Catalog Query (`BundledSqliteTrainLookupRepository.kt`):**
  - Implements `TrainLookupRepository { suspend fun getAllTrains(): List<TrainSummary> }` with constructor accepting `openConnection: suspend () -> SQLiteConnection` (secondary constructor wrapping `CatalogFileProvider`, matching the JVM-testable pattern from `BundledSqliteStationRepository`).
  - Single fast read-only SQL query over `tut.db` joining `travels`, `classes`, and aggregated `MIN(td.id)` / `MAX(td.id)` / `COUNT(td.id)` on `travelsdata` + `stations` to fetch all `790` `TrainSummary` rows once and cache in memory inside `SearchState` for zero-latency keystroke filtering:
    ```sql
    SELECT
        t.id,
        t.travelname,
        t.classid,
        c.ar_classname,
        s_start.ar_stationname,
        s_end.ar_stationname,
        td_start.schedule,
        td_end.schedule,
        agg.stop_count,
        t.info,
        t.runs_on_fridays,
        t.runs_on_holidays,
        t.only_fridays_holidays
    FROM travels t
    JOIN classes c ON c.id = t.classid
    JOIN (
        SELECT travelid, MIN(id) AS first_id, MAX(id) AS last_id, COUNT(id) AS stop_count
        FROM travelsdata
        GROUP BY travelid
    ) agg ON agg.travelid = t.id
    JOIN travelsdata td_start ON td_start.id = agg.first_id
    JOIN stations s_start ON s_start.id = td_start.stationid
    JOIN travelsdata td_end ON td_end.id = agg.last_id
    JOIN stations s_end ON s_end.id = td_end.stationid
    ORDER BY CAST(t.travelname AS INTEGER) ASC, t.travelname ASC
    ```
  - Registered in `sharedModule` (`KoinModules.kt`) as `single<TrainLookupRepository> { BundledSqliteTrainLookupRepository(get()) }`.
  - **Alternative considered:** Running a SQL `LIKE` query on every keystroke. Loading all `790` compact rows once alongside stations takes `<15ms`, avoids repeated SQLite open/close overhead during typing, and lets `filterTrainsByNumber` rank exact/compound/prefix matches deterministically in pure Kotlin.

### 2. Pure-Kotlin Voice Transcript Parser (`shared/src/commonMain/kotlin/com/enr/trains/feature/search/VoiceQueryParser.kt`)
- **Result Model:**
  ```kotlin
  sealed interface ParsedVoiceQuery {
      data class TrainNumber(val normalizedNumber: String, val rawTranscript: String) : ParsedVoiceQuery
      data class StationRoute(val departure: Station, val arrival: Station, val rawTranscript: String) : ParsedVoiceQuery
      data class SingleStation(val station: Station, val rawTranscript: String) : ParsedVoiceQuery
      data class Unrecognized(val rawTranscript: String) : ParsedVoiceQuery
  }

  enum class VoiceSearchError {
      PERMISSION_DENIED,
      UNAVAILABLE,
      NO_SPEECH,
      FAILED,
  }
  ```
- **Parsing Rules (`parseVoiceQuery(transcript: String, stations: List<Station>): ParsedVoiceQuery`):**
  1. Normalize Arabic-Indic digits (`٠..٩` → `0..9`) first. If the transcript contains a train-number digit sequence (`\d{2,4}(_\d{2,4})?`, e.g., `"قطار 989"`, `"رقم ٢٠٠٧"`, `"train 713"`, `"905"`), extract and return `ParsedVoiceQuery.TrainNumber`.
  2. Otherwise normalize Arabic text via `ArabicNormalizer.normalize` and check route delimiters:
     - Split on `" الي "` / `" الى "` / `" ل "` / `" إلى "` (and optional leading `"من "` / `"محطة "` / `"قطار "` prefixes).
     - Match left segment to departure station and right segment to arrival station (exact `arNormalized` match first, then longest contained station name match). If two distinct stations match, return `ParsedVoiceQuery.StationRoute`.
  3. Fallback multi-station scan: find non-overlapping station names mentioned in the transcript (longest match first); if 2 distinct stations appear in spoken order, return `StationRoute`; if 1 appears, return `SingleStation`.
  4. Otherwise return `Unrecognized`.

### 3. Multiplatform Native Speech-to-Text Bridge
- **`shared/` Voice Result Types (`shared/src/commonMain/kotlin/com/enr/trains/platform/voice/VoiceSearchResult.kt`):**
  - `sealed interface VoiceSearchResult`: `Success(val transcript: String)`, `Cancelled`, `Error(val reason: VoiceSearchError)`.
- **`composeApp/` Launcher Bridge (`composeApp/src/*/kotlin/com/enr/trains/platform/VoiceSearchLauncher.kt`):**
  ```kotlin
  @Composable
  expect fun rememberVoiceSearchLauncher(
      onListeningChange: (Boolean) -> Unit,
      onResult: (VoiceSearchResult) -> Unit,
  ): () -> Unit
  ```
- **Android (`androidMain/VoiceSearchLauncher.android.kt`):**
  - Uses `rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult())` with `RecognizerIntent.ACTION_RECOGNIZE_SPEECH`:
    - `EXTRA_LANGUAGE_MODEL = LANGUAGE_MODEL_FREE_FORM`
    - `EXTRA_LANGUAGE = "ar-EG"` and `EXTRA_LANGUAGE_PREFERENCE = "ar-EG"`
    - `EXTRA_PROMPT = "اذكر رقم القطار أو محطتي السفر..."`
    - `EXTRA_PREFER_OFFLINE = true`
  - Checks `intent.resolveActivity(context.packageManager) != null` before launching; if null or `ActivityNotFoundException`, emits `VoiceSearchResult.Error(VoiceSearchError.UNAVAILABLE)`.
  - On `RESULT_OK`, extracts `RecognizerIntent.EXTRA_RESULTS` first non-blank string → `VoiceSearchResult.Success(text)` (or `NO_SPEECH` if empty). On `RESULT_CANCELED`, emits `VoiceSearchResult.Cancelled`.
  - **Alternative considered:** Direct `SpeechRecognizer` service + `RECORD_AUDIO` permission. `RecognizerIntent` avoids needing `RECORD_AUDIO` runtime permission prompts, provides native Arabic visual feedback out-of-the-box on Samsung/Pixel/Xiaomi devices, and respects device offline voice packs cleanly.
- **iOS (`iosMain/VoiceSearchLauncher.ios.kt`):**
  - Uses `SFSpeechRecognizer(locale = NSLocale("ar-EG"))` + `AVAudioEngine` + `SFSpeechAudioBufferRecognitionRequest` (setting `requiresOnDeviceRecognition = true` when `supportsOnDeviceRecognition` is true), requesting `SFSpeechRecognizer.requestAuthorization` and `AVAudioSession.requestRecordPermission` cleanly with a 10-second capture timeout and strong lifecycle cleanup.
  - Declares `NSSpeechRecognitionUsageDescription` and `NSMicrophoneUsageDescription` in `iosApp/iosApp/Info.plist`.

### 4. Orbit MVI Contract, Navigation & Koin Wiring
- **`SearchMode` enum:** `STATIONS`, `TRAIN_NUMBER`.
- **`SearchState` additions:**
  - `val searchMode: SearchMode = SearchMode.STATIONS`
  - `val trains: List<TrainSummary> = emptyList()`
  - `val trainNumberQuery: String = ""`
  - `val isVoiceListening: Boolean = false`
  - `val voiceConfirmationMessage: String? = null`
  - `val voiceErrorMessage: String? = null`
  - `val trainNumberErrorMessage: String? = null`
  - Computed `filteredTrains: List<TrainSummary>` using `filterTrainsByNumber(trains, trainNumberQuery)`.
- **`SearchSideEffect` addition:**
  - `data class NavigateToTrainDetail(val trainId: Long, val trainNumber: String, val classArName: String, val originStationName: String, val destinationStationName: String, val stopCount: Int, val info: String) : SearchSideEffect`
- **`SearchViewModel` intents:**
  - `toggleSearchMode()` / `selectSearchMode(mode: SearchMode)`
  - `updateTrainNumberQuery(query: String)` & `clearTrainNumberQuery()`
  - `selectTrain(train: TrainSummary)` & `submitTrainNumberSearch()`
  - `onVoiceListeningChanged(listening: Boolean)` & `onVoiceSearchResult(result: VoiceSearchResult)`
  - Injects `trainLookupRepository: TrainLookupRepository` in Koin (`KoinModules.kt`), loading `trains` alongside `stations` and `trainClasses` in `loadStations()`.
- **Navigation (`AppRoute.kt` + `App.kt` + `TrainDetailPlaceholderScreen.kt`):**
  - Primitive-only `@Serializable data class TrainDetail(...)` in `AppRoute` (safe for `navigation-compose:2.8.0-alpha10`).
  - `TrainDetailPlaceholderScreen` renders the matched train number, class, origin → destination route, stop count, and notes in Nile Rail Executive styling with a `"رجوع إلى البحث"` button until `US-4.1` replaces it.

## Risks / Trade-offs

- **Android device/emulator without an installed Speech Recognition engine** → Mitigated by checking `intent.resolveActivity(packageManager)` and catching `ActivityNotFoundException`, returning `VoiceSearchError.UNAVAILABLE` with clear Arabic `#EF4444` guidance instead of crashing.
- **Offline Arabic voice pack not downloaded on user's phone** → `EXTRA_PREFER_OFFLINE = true` requests on-device recognition when available while allowing the OS recognizer to fall back gracefully or report unavailability cleanly.
- **Samsung Arabic IME composition in `BasicTextField` for train numbers** → Mitigated by using synchronous local `mutableStateOf` synced to `onTrainNumberQueryChange` (the proven pattern from `StationSelectorModal`).
