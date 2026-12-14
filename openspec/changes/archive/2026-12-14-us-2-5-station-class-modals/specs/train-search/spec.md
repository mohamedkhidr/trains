# Spec Delta

## ADDED Requirements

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

## MODIFIED Requirements

### Requirement: Primary search validation and timetable navigation
The system MUST provide a full-width emerald primary search button (`بحث`) that validates both stations are selected and distinct before navigating to the Timetable screen with the chosen departure station, arrival station, and active train class filters.

#### Scenario: Valid distinct stations navigate to the Timetable screen
- **GIVEN** the traveler has selected distinct departure and arrival stations and optionally filtered train classes
- **WHEN** the traveler taps the primary `بحث` button
- **THEN** the application MUST navigate to the Timetable screen passing the selected departure and arrival station identifiers and names along with the active train class filter identifiers (empty when all classes are included)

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
