# Spec Delta

## ADDED Requirements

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
