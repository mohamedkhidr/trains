# train-search Specification

## Purpose

Provides offline station-to-station railway search on Egyptian National Railways, allowing travelers to choose departure and arrival stations from the bundled catalog, swap them with one tap, and navigate to the timetable screen.

## Requirements

### Requirement: Vertically centered station-to-station search card
The system MUST display the Search screen in dark Nile Rail Executive theme (`#0E141D` background, `#161C25` card surface, `#1F2937` elevated controls, `#10B981` emerald primary accent, `8dp` corner radius) in RTL Arabic layout with the departure (`محطة القيام`) and arrival (`محطة الوصول`) station fields vertically centered inside the main search card, with no platform (`رصيف`) references.

#### Scenario: Search screen renders in dark RTL layout
- **GIVEN** the traveler lands on the Search screen on Android or iOS
- **WHEN** the screen is rendered
- **THEN** the background MUST use `#0E141D` and the main search card MUST use `#161C25` with `8dp` corners in RTL direction
- **AND** the card header MUST display `تحديد محطتي السفر` with a status indicator and the active departure station badge
- **AND** the departure (`محطة القيام`) and arrival (`محطة الوصول`) station fields MUST be vertically centered on screen without showing any platform (`رصيف`) labels

### Requirement: Offline station catalog loading and selection
The system MUST load displayable railway stations offline from the bundled catalog (`disp = 1` only), pre-populate initial departure and arrival stations from the traveler's last saved selection or default major stations (Cairo to Alexandria), and let the traveler tap either field to choose another station.

#### Scenario: First launch loads default stations offline
- **GIVEN** the device has no network connection and no prior station selection has been saved
- **WHEN** the Search screen finishes loading stations from the bundled catalog
- **THEN** only displayable stations (`disp = 1`) MUST be available for selection
- **AND** the departure station MUST default to `القاهرة` and the arrival station MUST default to `الإسكندرية`

#### Scenario: Traveler selects a new departure or arrival station
- **GIVEN** the Search screen is displaying loaded stations
- **WHEN** the traveler taps the departure (`محطة القيام`) or arrival (`محطة الوصول`) field and chooses a station from the picker
- **THEN** the tapped field MUST update immediately to show the chosen station's Arabic name
- **AND** the updated station selection MUST be persisted locally for future launches

#### Scenario: Catalog station query fails offline
- **GIVEN** reading the bundled railway station catalog fails due to a local I/O or database error
- **WHEN** the Search screen attempts to load stations
- **THEN** the screen MUST display an Arabic error message in `#EF4444` styling with a retry action (`إعادة المحاولة`)
- **AND** tapping retry MUST re-attempt loading stations offline

### Requirement: One-tap station swap
The system MUST provide a floating circular emerald swap button (`تبديل المحطتين`) positioned between the departure and arrival station fields that immediately exchanges both selected stations on a single tap.

#### Scenario: Swapping two selected stations reverses them immediately
- **GIVEN** the departure station is `القاهرة` and the arrival station is `الإسكندرية`
- **WHEN** the traveler taps the one-tap swap button (`تبديل المحطتين`)
- **THEN** the departure station MUST immediately become `الإسكندرية` and the arrival station MUST immediately become `القاهرة`
- **AND** the swap button MUST provide visual rotation feedback and persist the swapped pair locally

#### Scenario: Swapping when one station is unset preserves the empty slot
- **GIVEN** only the departure station is selected and the arrival station is unset
- **WHEN** the traveler taps the swap button (`تبديل المحطتين`)
- **THEN** the arrival station MUST receive the previously selected departure station and the departure station MUST become unset

### Requirement: Primary search validation and timetable navigation
The system MUST provide a full-width emerald primary search button (`بحث`) that validates both stations are selected and distinct—and that any custom time window is valid—before navigating to the Timetable screen with the chosen stations, train class filters, travel date, time-of-day window, and Friday/holiday filter.

#### Scenario: Valid distinct stations navigate to the Timetable screen
- **GIVEN** the traveler has selected distinct departure and arrival stations along with travel date, time-of-day, class, and holiday filters
- **WHEN** the traveler taps the primary `بحث` button
- **THEN** the application MUST navigate to the Timetable screen passing the selected departure and arrival stations, active train class filter identifiers, travel date, time-of-day filter window, and Friday/holiday flag

#### Scenario: Invalid custom time range is rejected before navigation
- **GIVEN** the traveler selected the `محدد` time-of-day filter with an end time earlier than the start time
- **WHEN** the traveler taps the primary `بحث` button
- **THEN** the application MUST NOT navigate to the Timetable screen
- **AND** an inline Arabic validation error in `#EF4444` styling MUST inform the traveler that the end time must be after the start time

#### Scenario: Same departure and arrival stations are rejected before navigation
- **GIVEN** the departure station and arrival station refer to the same railway station
- **WHEN** the traveler taps the primary `بحث` button
- **THEN** the application MUST NOT navigate to the Timetable screen
- **AND** an inline Arabic validation error in `#EF4444` styling MUST inform the traveler that departure and arrival stations must be different

#### Scenario: Missing station selection is rejected before navigation
- **GIVEN** either the departure station or arrival station is not selected
- **WHEN** the traveler taps the primary `بحث` button
- **THEN** the application MUST NOT navigate to the Timetable screen
- **AND** an inline Arabic validation error in `#EF4444` styling MUST prompt the traveler to select both stations

### Requirement: Searchable single-station selector modal
The system MUST present a dark RTL station selector modal (`#0E141D` / `#161C25`, `8dp` corners) when the traveler taps the departure or arrival field, displaying the matching title (`محطة القيام` or `محطة الوصول`), a live search bar (`ابحث عن اسم المحطة...`) with a clear button, a clean station-name-only list filtered offline using Arabic normalization (`stations.ar_normalized`) and English station names, and an Arabic empty state when no stations match.

#### Scenario: Station modal opens with slot-specific title and clean station list
- **GIVEN** the traveler is on the Search screen with loaded displayable stations
- **WHEN** the traveler taps the departure (`محطة القيام`) or arrival (`محطة الوصول`) field
- **THEN** the station selector modal MUST open with the corresponding title (`محطة القيام` or `محطة الوصول`), a close button, a live search bar (`ابحث عن اسم المحطة...`), and a clean station-name-only list without platform (`رصيف`) or coordinate metadata

#### Scenario: Live Arabic-normalized search filters stations offline
- **GIVEN** the station selector modal is open offline
- **WHEN** the traveler types an Arabic query with letter variations such as `الاسكندرية` or `اسوان` or `القاهره`
- **THEN** the station list MUST filter immediately against normalized station names (`أ/إ/آ → ا`, `ة → ه`, `ى → ي`, harakat stripped) and update the matching station count
- **AND** tapping the clear search button MUST reset the query and restore the full displayable station list

#### Scenario: No stations match the search query
- **GIVEN** the station selector modal is open
- **WHEN** the traveler enters a query that matches zero stations
- **THEN** the modal MUST display the Arabic empty state `لم يتم العثور على محطات مطابقة` with guidance `تأكد من كتابة اسم المحطة بشكل صحيح`

#### Scenario: Selecting a station updates the field and resets search query
- **GIVEN** the station selector modal is displaying filtered stations
- **WHEN** the traveler taps a station row
- **THEN** the modal MUST close, the tapped search field MUST update to that station, the selection MUST persist locally, and the next time the modal opens its search query MUST be empty

### Requirement: Multi-select train class selector modal
The system MUST display a `الدرجة / Class` row inside the Search card showing the active class summary and opening a dark RTL multi-select modal backed offline by the bundled `classes` catalog, featuring a centered title (`فئات ودرجات القطارات`), `إلغاء التحديد` / `تحديد الكل` toggle, master `الكل (جميع الفئات)` checkbox, class checkboxes, selected count badge, and sticky `تطبيق` button.

#### Scenario: Class modal opens with all bundled classes selected by default
- **GIVEN** the traveler has not restricted train classes
- **WHEN** the traveler taps the `الدرجة / Class` row on the Search card
- **THEN** the modal MUST display the centered title `فئات ودرجات القطارات`, the `إلغاء التحديد` button, the checked `الكل (جميع الفئات)` master row, all `10` offline classes from the catalog checked, and the `تطبيق` button enabled

#### Scenario: Traveler clears selection, picks specific classes, and applies
- **GIVEN** the train class selector modal is open
- **WHEN** the traveler taps `إلغاء التحديد`, checks two specific classes (such as `تالجو` and `خدمه خاصه`), and taps `تطبيق`
- **THEN** tapping `إلغاء التحديد` MUST uncheck all classes and change the toggle label to `تحديد الكل`
- **AND** checking two classes MUST update the badge to `2 محدد` and enable `تطبيق`
- **AND** tapping `تطبيق` MUST close the modal and update the Search card's `الدرجة / Class` summary to reflect the 2 selected classes

#### Scenario: Dismissing the class modal discards unapplied changes
- **GIVEN** the traveler toggled class checkboxes inside the modal without tapping `تطبيق`
- **WHEN** the traveler taps the close button or dismisses the modal
- **THEN** the modal MUST close without altering the Search screen's committed class filter

#### Scenario: Zero selected classes prevents empty filter application
- **GIVEN** the traveler has unchecked every train class inside the modal
- **WHEN** zero classes are selected in the draft list
- **THEN** the `تطبيق` button MUST be disabled and an inline Arabic hint MUST prompt the traveler to select at least one class

### Requirement: Travel date selector defaulting to today
The system MUST display a `تاريخ الرحلة` row inside the Search card defaulting to today's local device date offline (`اليوم • ...`), opening a dark RTL Arabic date-picker overlay with quick day presets (`اليوم`, `غداً`, `بعد غد`) and a monthly calendar grid that highlights Fridays and disallows selecting past dates.

#### Scenario: Search screen defaults travel date to today offline
- **GIVEN** the traveler opens the Search screen offline
- **WHEN** the Search screen finishes loading
- **THEN** the `تاريخ الرحلة` row MUST display today's date with the `اليوم` prefix derived from the device clock without requiring network access

#### Scenario: Traveler picks a future travel date from the Arabic calendar overlay
- **GIVEN** the traveler taps the `تاريخ الرحلة` row on the Search card
- **WHEN** the dark RTL Arabic date-picker overlay opens and the traveler selects `غداً` or a future day in the calendar grid
- **THEN** the overlay MUST close and the `تاريخ الرحلة` row MUST immediately display the chosen Arabic date label
- **AND** dates earlier than today MUST be visually dimmed and non-selectable

### Requirement: Time-of-day radio pill filter
The system MUST display a 4-option RTL radio pill row (`الكل`, `صباحاً`, `مساءً`, `محدد`) inside the Search card defaulting to `الكل`, highlighting the selected pill in emerald Nile Rail Executive styling, and revealing an inline custom time-range selector (`من` / `إلى`) whenever `محدد` is active.

#### Scenario: Selecting morning or evening radio pills updates active time window
- **GIVEN** the Search screen defaults to the `الكل` time-of-day pill
- **WHEN** the traveler taps `صباحاً` or `مساءً`
- **THEN** the tapped pill MUST become active with emerald accent styling while the other pills revert to inactive dark styling
- **AND** the active search time window MUST reflect morning (`00:00–11:59`) or evening (`12:00–23:59`) accordingly

#### Scenario: Selecting custom pill reveals and adjusts custom departure window
- **GIVEN** the traveler is on the Search screen
- **WHEN** the traveler taps the `محدد` radio pill
- **THEN** an inline custom time-range row (`من` and `إلى`) MUST appear inside the Search card allowing the traveler to adjust start and end hours
- **AND** switching back to `الكل`, `صباحاً`, or `مساءً` MUST hide the custom time-range row

### Requirement: Friday and holiday trains filter checkbox
The system MUST display a `قطارات الجمع والإجازات` checkbox pill inside the Search card above the primary `بحث` button, defaulting to unchecked and toggling the Friday/holiday operating-day filter on tap.

#### Scenario: Toggling the Friday and holiday checkbox updates filter state
- **GIVEN** the `قطارات الجمع والإجازات` checkbox defaults to unchecked
- **WHEN** the traveler taps the `قطارات الجمع والإجازات` checkbox pill
- **THEN** the checkbox MUST toggle to checked with emerald highlight styling
- **AND** tapping it again MUST return it to unchecked

### Requirement: Nearest departure station via GPS
The system MUST display an emerald `"أقرب محطة لموقعي"` action pill inside the departure station (`محطة القيام`) field on the dark RTL Search card that requests location permission, reads the device GPS coordinates offline, selects the closest displayable railway station from `tut` using Haversine distance, persists the selection, and displays clear Arabic feedback for loading or error states.

#### Scenario: Location permission granted auto-selects closest railway station offline
- **GIVEN** the traveler is on the Search screen offline with displayable stations loaded
- **WHEN** the traveler taps `"أقرب محطة لموقعي"` and grants location permission
- **THEN** the chip MUST show an inline loading state while acquiring the device's coordinates
- **AND** once coordinates are obtained, the departure station (`محطة القيام`) MUST update immediately to the closest displayable station by Haversine distance
- **AND** the updated departure station MUST be persisted locally alongside an inline Arabic distance confirmation

#### Scenario: Location permission denied displays clear Arabic guidance
- **GIVEN** the traveler taps `"أقرب محطة لموقعي"` on the Search card
- **WHEN** location permission is denied by the traveler or operating system
- **THEN** the departure station MUST remain unchanged
- **AND** an inline Arabic error banner in `#EF4444` styling MUST inform the traveler that location permission is required to detect the nearest station

#### Scenario: Location services disabled or fix unavailable fails gracefully
- **GIVEN** the traveler has granted location permission
- **WHEN** device location services (GPS) are turned off or no location fix can be obtained
- **THEN** the loading state MUST stop cleanly and the departure station MUST remain unchanged
- **AND** an inline Arabic error message in `#EF4444` styling MUST prompt the traveler to enable GPS or try again without crashing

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
