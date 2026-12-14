# Spec Delta

## ADDED Requirements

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

## MODIFIED Requirements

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
