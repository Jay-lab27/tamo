# TAMO 0.12.0 — Guided experience and PDF design alignment

The review used `D:/Download/TAMO_Complete_App_Concept.pdf`, especially the
identity, design system, dashboard, logging and sharing pages (2–5 and 11).
The brief remains reference material; later user choices for editable front-facing
XML characters, comma hair and original armor are preserved.

## Design direction

- Obsidian, graphite and porcelain surfaces; quiet borders and generous spacing.
- Monochrome primary actions. Signal red marks active recording/finish and small
  accents. No cosmetic rarity colours or glowing gradients in the interface.
- Inter body text, Space Grotesk headings, IBM Plex Mono measurements, Doto on
  selected labels. Unmodified font files are bundled offline, with explicit weight
  axes for variable fonts. SIL OFL notices ship inside the APK and appear in Credits.
- The five tabs stay Home, Train, Move, Stats and You. Shop remains under You.
- A small optional companion accompanies fitness, with full appearance editing
  and all earned cosmetics still available.

## Beginner journey

Welcome → one quick setup → review an equipment-matched existing routine →
begin a guided session → review and save → optional sharing/customization.

Quick setup asks for a goal, training location and available time. Name,
experience and starter character are optional. Body measurements, accounts,
permissions and the full character editor are not required before training.
Setup never creates sample history, XP, coins or cosmetic ownership.

Guided Home presents one next session and two real weekly totals. Disconnected
step widgets and shop saving goals are absent. Train puts the suggested session
first, with equipment, routine creation, progressions and preparation available
through explicit controls. Move starts with four activities; the remaining
catalog is searchable under All activities. Stats starts with actual sessions,
time and entered distance. Detailed analytics and character rewards are revealed
when requested. Unconnected integrations are under Prototype features.

Guided logging shows one exercise at a time, with form guidance, labelled fields,
completed-set counts and inline rest timing. Loads begin blank unless there is a
valid previously recorded working-set load. Users can finish partial sessions;
only valid checked sets save and earn rewards. On save the logger is removed from
the back stack so Back cannot reopen a saved workout as an editable live session.
The companion/XP appears after saving, rather than before the first success.

Guided view can be turned off at the top of Settings. This retains the full
existing interface and tools; routines, exercises, cosmetics, reward rules and
records are not removed. The preference, time budget and setup completion save
in an optional `experiencePrefs` record. Older profiles infer guided/full view
from experience and retain their existing balances and history.

## Sharing

The first editor view is photo → style → format → save. Session/source changes
and detailed styling, position, route import, privacy, units and character controls
are under disclosures. The real Android PNG/native-share implementation remains.
Bodyweight summaries use actual repetitions or hold time instead of zero load volume.

## Verification

112 host tests pass, including seven new tests for zero-reward setup, legacy
migration, equipment/difficulty compatibility, previous-load handling, restoration,
atomic preference validation and bodyweight share metrics. Native first-workout,
progressive-disclosure and visual checks are recorded after device review.
This is still a prototype; beginner usability has not been established by user
research, and iOS media/reminder integrations retain their documented limitations.
