# Spec Delta

## ADDED Requirements

### Requirement: Train-number search mode toggle and offline lookup
The system MUST display a mode-toggle pill (`ذهاب إلى البحث برقم الرحلة / القطار`) above the dark RTL Search card that switches between station-to-station search and train-number search mode, allowing the traveler to enter Latin or Arabic-Indic digits offline, filter matching trains from `tut` (including compound numbers such as `713_701`), and open a matched train's details without displaying platform (`رصيف`) labels.

#### Scenario: Toggling into train-number search mode updates the Search card
- **GIVEN** the traveler is on the dark RTL Search screen in station-to-station mode
- **WHEN** the traveler taps the `ذهاب إلى البحث برقم الرحلة / القطار` toggle pill
- **THEN** the Search card MUST switch to train-number search mode with an Arabic train-number input field and change the toggle pill to `العودة إلى البحث بالمحطات`
- **AND** tapping `العودة إلى البحث بالمحطات` MUST restore the station-to-station search card with previously selected stations and filters preserved

#### Scenario: Entering a valid train number matches trains offline including Arabic-Indic digits
- **GIVEN** the traveler is in train-number search mode offline
- **WHEN** the traveler enters `989`, Arabic-Indic digits `٩٨٩`, or part of a compound number such as `713`
- **THEN** the system MUST normalize the digits and display compact dark RTL matching train rows showing train number, class name, origin-to-destination route, and stop count without any platform (`رصيف`) labels or expand chevrons
- **AND** tapping a matching train row or submitting a unique match MUST navigate to the train details screen for that train

#### Scenario: Unknown or empty train number displays inline Arabic feedback
- **GIVEN** the traveler is in train-number search mode
- **WHEN** the traveler submits an empty query or enters a train number that matches zero trains in `tut`
- **THEN** the system MUST NOT navigate away from the Search screen
- **AND** an inline Arabic error or empty state message MUST inform the traveler clearly

### Requirement: Hands-free voice speech-to-text search
The system MUST display an emerald microphone button (`البحث الصوتي`) in the Search screen's top action bar that triggers native speech-to-text recognition on Android and iOS, parses spoken train numbers or Arabic station routes offline, updates the Search screen accordingly, and displays clear Arabic `#EF4444` error feedback when voice recognition is unavailable or denied.

#### Scenario: Speaking a train number switches to train-number mode and populates results
- **GIVEN** the traveler is on the Search screen and taps the emerald `البحث الصوتي` microphone button
- **WHEN** native speech-to-text returns a transcript containing a train number such as `قطار 989` or `رقم ٢٠٠٧`
- **THEN** the Search screen MUST switch to train-number search mode, populate the normalized train number query, display matching offline trains, and show an inline emerald voice confirmation banner

#### Scenario: Speaking a station-to-station route populates departure and arrival stations
- **GIVEN** the traveler taps the `البحث الصوتي` microphone button on the Search screen
- **WHEN** native speech-to-text returns an Arabic route phrase such as `من القاهرة إلى الإسكندرية`
- **THEN** the Search screen MUST stay in or switch to station-to-station mode, match both stations offline via Arabic normalization, update and persist the departure and arrival fields, and show an inline emerald confirmation banner

#### Scenario: Voice permission denied, unavailable, or unrecognized fails gracefully
- **GIVEN** the traveler taps the `البحث الصوتي` microphone button
- **WHEN** microphone or speech recognition permission is denied, the device has no speech recognizer available, or the spoken text matches no train number or station
- **THEN** the listening indicator MUST stop cleanly without crashing
- **AND** an inline Arabic `#EF4444` error banner MUST explain the issue clearly while keeping the traveler's existing selections intact
