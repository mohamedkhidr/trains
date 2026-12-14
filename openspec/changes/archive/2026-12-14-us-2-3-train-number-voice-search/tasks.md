# Tasks

## 1. Offline Train Lookup Catalog & Voice Transcript Parser (`shared/`)

- [x] 1.1 Create `TrainSummary.kt`, `TrainNumberMatcher.kt` (`normalizeTrainNumberQuery`, `filterTrainsByNumber` supporting Arabic-Indic digits and compound train numbers like `713_701`), and `BundledSqliteTrainLookupRepository.kt` (`TrainLookupRepository` joining `travels`, `classes`, `travelsdata`, and `stations`), register in `KoinModules.kt`, and verify SQL query mapping and ranking in `TrainLookupRepositoryTest` and `TrainNumberMatcherTest` via `./gradlew :shared:testDebugUnitTest`.
- [x] 1.2 Create `VoiceSearchResult.kt` (`VoiceSearchResult`, `VoiceSearchError`) in `shared/src/commonMain/kotlin/com/enr/trains/platform/voice/` and `VoiceQueryParser.kt` (`ParsedVoiceQuery`, `parseVoiceQuery` supporting spoken train numbers, Arabic `"من ... إلى ..."` station routes, single station names, and unrecognized transcripts), and verify all parsing branches in `VoiceQueryParserTest` via `./gradlew :shared:testDebugUnitTest`.

## 2. Orbit MVI Train-Number & Voice Integration (`shared/`)

- [x] 2.1 Extend `SearchContract.kt` (`SearchMode`, `trains`, `trainNumberQuery`, `filteredTrains`, `isVoiceListening`, `voiceConfirmationMessage`, `voiceErrorMessage`, `trainNumberErrorMessage`, `SearchSideEffect.NavigateToTrainDetail`, Arabic `SearchCopy` messages) and `SearchViewModel.kt` (inject `TrainLookupRepository`, load trains alongside stations/classes, add `toggleSearchMode`, `updateTrainNumberQuery`, `clearTrainNumberQuery`, `selectTrain`, `submitTrainNumberSearch`, `onVoiceListeningChanged`, `onVoiceSearchResult`).
- [x] 2.2 Extend `SearchViewModelTest` (`orbit-test`) to cover toggling search mode while preserving station filters, Arabic-Indic and compound train-number filtering, selecting/submitting trains (`NavigateToTrainDetail`), empty/unknown train errors, voice train-number routing, voice station-route parsing + persistence, and voice error handling; update `KoinModulesTest` for `TrainLookupRepository` and verify via `./gradlew :shared:testDebugUnitTest`.

## 3. Native Voice Bridges, Stitch Top Action Bar & Train-Number UI (`composeApp/` & `iosApp/`)

- [x] 3.1 Add `NSSpeechRecognitionUsageDescription` and `NSMicrophoneUsageDescription` to `iosApp/iosApp/Info.plist`, and implement `rememberVoiceSearchLauncher` in `composeApp/src/{commonMain,androidMain,iosMain}/kotlin/com/enr/trains/platform/` (Android `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` preferring offline `ar-EG` with graceful `UNAVAILABLE` handling; iOS `SFSpeechRecognizer` + `AVAudioEngine`).
- [x] 3.2 Update `SearchScreen.kt` with the Stitch top action bar (`البحث الصوتي` emerald microphone button + `ذهاب إلى البحث برقم الرحلة / القطار` / `العودة إلى البحث بالمحطات` mode toggle pill), train-number search card mode (synchronous local text input, compact match rows with zero `رصيف` labels and zero expand chevrons, inline voice confirmation and `#EF4444` error banners using `NileRailTokens` only), add `AppRoute.TrainDetail` + `TrainDetailPlaceholderScreen.kt`, wire in `App.kt`, and verify clean build via `./gradlew :composeApp:assembleDebug`.

## 4. End-to-End Integration Verification

- [x] 4.1 Run full verification suite (`./gradlew :shared:testDebugUnitTest :composeApp:assembleDebug --no-daemon` and `openspec validate us-2-3-train-number-voice-search --strict`) and verify zero hardcoded `0xFF` colors or `رصيف` strings in updated Compose files.

## Workflow follow-up

- Review implementation against GitHub Issue `#4` (`US-2.3`) acceptance criteria.
- Run `/openspec-archive-change us-2-3-train-number-voice-search`, commit and push with `Closes #4`.
