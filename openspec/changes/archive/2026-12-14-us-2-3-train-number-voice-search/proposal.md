# Proposal

Refs #4 — `[US-2.3] Search by Train Number & Voice`

## Why

Travelers who already know their Egyptian National Railways train number (such as `905`, `989`, `2007`, or compound junction trains like `713_701`) currently have to pick departure and arrival stations manually before finding a train, and commuters on the move lack a hands-free way to speak a train number or route. Completing `US-2.3` finishes Epic 2 (`Train Search & Filtering`) by adding the Stitch top action bar for toggling train-number search mode and triggering native speech-to-text input offline across Android and iOS.

## What Changes

- **Top Action Bar on Search Screen (`composeApp/`):** Add the Stitch action bar (`be5ff7a96c054b2dbfccba4f0ba9b20b`) directly above the main Search card with the emerald microphone button (`البحث الصوتي`) and the mode-toggle pill (`ذهاب إلى البحث برقم الرحلة / القطار` ↔ `العودة إلى البحث بالمحطات`).
- **Offline Train-Number Lookup (`shared/`):** Add `TrainLookupRepository` backed by the bundled `tut` SQLite catalog (`790` trains in `travels` joined with `classes` and `travelsdata` origin/destination stops and stop counts), normalizing Arabic-Indic digits (`٠١٢٣٤٥٦٧٨٩` → `0123456789`) and matching exact, prefix, and compound train numbers (`713_701`).
- **Train-Number Search Mode & Navigation (`shared/` + `composeApp/`):** Extend `SearchContract` and `SearchViewModel` with `SearchMode` (`STATIONS` / `TRAIN_NUMBER`), live filtered train results, inline empty/error states, and type-safe navigation (`AppRoute.TrainDetail`) to a minimal `TrainDetailPlaceholderScreen` ready for Epic 4 (`US-4.1`).
- **Native Voice Speech-to-Text Bridge & Transcript Parser (`shared/` + `composeApp/` + `iosApp/`):** Add a multiplatform voice speech-to-text launcher (Android `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` preferring offline `ar-EG`, iOS `SFSpeechRecognizer` + `AVAudioEngine` with `NSSpeechRecognitionUsageDescription` and `NSMicrophoneUsageDescription` in `Info.plist`) paired with a pure-Kotlin `VoiceQueryParser` that recognizes spoken train numbers or Arabic `"من <محطة> إلى <محطة>"` station pairs and routes them automatically into the Search screen.

## Capabilities

### New Capabilities
<!-- None — this extends the existing train-search capability. -->

### Modified Capabilities
- `train-search`: Adds requirements for switching to offline train-number search mode and triggering hands-free voice speech-to-text input from the Search screen.

## Scope & Impact

- **In Scope:**
  - `shared/`: `TrainSummary`, `TrainLookupRepository`, `BundledSqliteTrainLookupRepository`, `VoiceQueryParser`, `VoiceSearchError`, `SearchMode`, Orbit MVI `SearchContract`/`SearchViewModel` extensions, Koin DI registration, and pure-Kotlin `commonTest` + `orbit-test` coverage.
  - `composeApp/` (Android & iOS shared UI + platform bridges): Stitch top action bar, Train-Number search card mode with compact match rows (zero `رصيف` platform labels, zero expand chevrons), `rememberVoiceSearchLauncher` (`commonMain`, `androidMain`, `iosMain`), `AppRoute.TrainDetail`, and `TrainDetailPlaceholderScreen`.
  - `iosApp/`: `NSSpeechRecognitionUsageDescription` and `NSMicrophoneUsageDescription` in `iosApp/iosApp/Info.plist`.
- **Out of Scope:**
  - Full stop-by-stop train route timeline and remaining-time status badges (deferred to `US-4.1`, Issue `#11`).
  - Coach illustrations and amenities modal (deferred to `US-4.2`, Issue `#12`).
  - Cloud speech APIs, custom wake-word listening, or continuous background audio recording.
  - Modifying the bundled `tut` database schema or `EnrUserDatabase` version.
