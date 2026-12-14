# train-timetable Specification

## Purpose

Provides offline Egyptian National Railways station-to-station train timetables queried from the bundled catalog, presenting scannable compact train cards with verified or distance-calculated ticket fares that expand on tap for full route direction and non-urgent notes.

## Requirements

### Requirement: Offline directional timetable query and fare calculation
The system MUST query trains running from the selected departure station to the arrival station offline from `tut` enforcing stop-order direction (`td1.id < td2.id`), applying the active Search filters (train classes, time-of-day window, and Friday/holiday flag), calculating journey duration with overnight wrap-around, and resolving ticket fares from `sure_price` first with a piecewise `profiles_coeffs` and `sections` distance fallback.

#### Scenario: Directional offline query returns ordered matching trains with calculated fares
- **GIVEN** the traveler searches offline from `القاهرة` to `الإسكندرية` with active class, time-of-day, and holiday filters
- **WHEN** the Timetable screen queries the bundled railway catalog
- **THEN** only trains visiting the departure stop before the arrival stop (`td1.id < td2.id`) matching the active filters MUST be returned ordered by departure time
- **AND** each train MUST include resolved departure/arrival times, overnight-safe duration, intermediate stop count, and ticket fare in `ج.م` from `sure_price` or distance-formula fallback

#### Scenario: Route with zero matching trains or local database error displays clear Arabic feedback
- **GIVEN** the traveler opens the Timetable screen offline
- **WHEN** zero trains match the selected stations and filters, or reading the bundled catalog fails
- **THEN** the screen MUST display a dark RTL Arabic empty state when no trains match, or an `#EF4444` error banner with an `إعادة المحاولة` retry action on failure

### Requirement: Compact train card default view
The system MUST render each train in the dark RTL Timetable list (`#0E141D` background, `#161C25` card surface, `8dp` corners) in a compact collapsed state by default showing train number, class name, a single ticket price in `ج.م`, departure and arrival times, journey duration, and stop count, with strictly no platform (`رصيف`) labels, no duplicate price labels, and no expand chevron icon.

#### Scenario: Train cards render compactly by default without clutter
- **GIVEN** the Timetable screen has loaded matching trains for the selected route
- **WHEN** the train list is rendered initially
- **THEN** every train card MUST appear collapsed showing train number, train class badge, one fare label in `ج.م`, departure time, arrival time, duration, and stop count (`مباشر` or `<N> محطة`)
- **AND** the compact view MUST NOT render platform numbers (`رصيف`), duplicate price labels, non-urgent route notes, or an expand chevron icon

### Requirement: Tap-to-expand route details and non-urgent notes
The system MUST toggle a train card between compact and expanded states when the traveler taps the card, revealing the train's full origin-to-destination route direction, non-urgent train notes, multi-cabin fare breakdown when available, and a route-details action without leaving the Timetable screen until explicitly tapped.

#### Scenario: Tapping a compact train card reveals full route direction and non-urgent notes
- **GIVEN** a train card is displayed in its compact collapsed state on the Timetable screen
- **WHEN** the traveler taps the train card
- **THEN** the card MUST expand inline to show the train's full origin-to-destination direction (`خط السير والوجهة`), any non-urgent route notes, and cabin fare options when multiple classes exist
- **AND** tapping the card again MUST collapse it back to its compact default view

#### Scenario: Reversing route direction in the timetable header reloads the opposite timetable offline
- **GIVEN** the traveler is viewing trains from `القاهرة` to `الإسكندرية` on the Timetable screen
- **WHEN** the traveler taps the swap button in the Timetable route header
- **THEN** the departure and arrival stations MUST swap immediately and reload the offline timetable for `الإسكندرية` to `القاهرة`

### Requirement: Color-coded urgent live alerts on train cards
The system MUST highlight urgent notices on compact dark RTL train cards using offline device-clock evaluation and operating-day flags: an emerald (`#10B981`) border with a pulsing green dot merged with `"ينطلق بعد..."` for trains departing in under an hour today, and a red (`#EF4444`) border with `"لا يعمل الجمع والأجازات"` for Friday/holiday-restricted trains, while keeping non-urgent route notes hidden until expanded.

#### Scenario: Train departing in under an hour today shows green border and pulsing dot banner
- **GIVEN** the traveler is viewing today's timetable offline and a train departs between `0` and `59` minutes from the current device time
- **WHEN** the train card is rendered in compact view
- **THEN** the card MUST display an emerald (`#10B981`) highlight border and a compact top strip with an animated pulsing green dot merged with `"مغادرة قريباً (ينطلق بعد ...)"`
- **AND** trains departing on a future travel date or `60` or more minutes away MUST NOT display the pulsing green `<1h` banner in compact view

#### Scenario: Friday and holiday restricted train shows red border alert in compact view
- **GIVEN** a train in the timetable has `runs_on_fridays = 0` or `runs_on_holidays = 0` in `tut`
- **WHEN** the train card is rendered in compact view
- **THEN** the card MUST display a red (`#EF4444`) border and a compact top alert banner reading `"لا يعمل الجمع والأجازات"`
- **AND** if a train is also departing in under an hour today on a non-restricted day, both the pulsing departure notice and restriction remain clearly legible

#### Scenario: Non-urgent route changes remain hidden in compact view and appear when expanded
- **GIVEN** a train has a non-urgent route or service note such as `"يقوم من كفر داود"` or `"طريق منوف"` and departs more than an hour away
- **WHEN** the train card is collapsed in compact view
- **THEN** the compact card MUST NOT show the non-urgent route note or a colored urgent border
- **AND** tapping the card to expand MUST display the non-urgent route note and any non-urgent remaining departure time (`>= 1h` or already departed) inside the expanded panel
