# TAMO 0.7.0 — tracking foundation

## Priorities

The proposed content counts are goals, not verified release criteria. This
iteration keeps 112 exercise demonstrations and 56 routine templates, and makes
their logs and statistics useful before adding more content. No new character
images or generated bitmap artwork are used.

## Implemented behavior

- New normal launches start at level 1, zero XP/coins/tokens, and no seeded logs
  or body measurements. Debug route previews use separate temporary state with
  sample history labels; preview entries never enter normal saved statistics.
- Workout, activity and rest timers use monotonic elapsed time, independent of
  screen frames or navigation. Process-alive background time counts while running;
  pauses do not count. After process death, the last saved checkpoint restores
  paused. There is no foreground recording service, GPS or auto-pause detection.
- Save requires at least one valid completed workout set, or a positive activity
  duration. Invalid/nonfinite/negative measurements cannot become saved activity
  records or rewards. Jumps, floors and rounds require whole numbers. Optional
  measurements can remain blank; distance and pace are never invented.
- Workouts retain completed sets, load/repetitions or seconds, warm-up/working
  classification, notes, device timestamp, volume and awarded XP. Activities
  retain their type, duration, optional measurement, notes, timestamp and XP.
- Strength records use completed working sets. Warm-up sets do not establish
  personal records. Volume includes completed loaded repetition sets, including
  warm-ups, and uses the documented per-dumbbell/per-side load convention. Timed
  carries and bodyweight sets do not create kg-repetition volume.
- Statistics use actual typed records and rolling 24-hour, 7-day, 30-day or
  365-day windows, plus lifetime totals. Muscle balance counts working sets by
  each strength exercise's main catalog group; stretches and preparatory movements
  are excluded. It does not estimate physiological recovery
  or infer all supporting-muscle workloads. History supports local deletion.
- Progression guidance compares the last two working-set sessions against each
  movement's example target. It suggests an optional smallest available increase
  only when logged loads and targets are consistent. It never changes the load
  automatically and is not a personalized program or readiness assessment.
- Built-in routines use each movement's example rep/hold target, one set for
  warm-up/cooldown movements, and at least 90 seconds rest for selected compounds.
  Custom routines retain their editable set/rep/rest values. Counts and equipment
  are validated in host tests; this is not professional programming validation.
- Workouts earn 5 XP per valid completed set, capped at 50. Activities earn 1 XP
  per completed minute, capped at 30; under one minute earns zero. Workout/activity
  saves are idempotent, including manual-entry double taps. Coins are XP divided
  by 5 (rounded down), with the existing 100-coin level-up bonus. Cosmetic unlocks
  and saved outfits persist; token-pack previews do not mint balances.
- Share-card previews use saved records and selected recap periods. Decorative
  route maps are labeled illustrative; there are no recorded GPS tracks.

## Activity types and entry units

| Types | Optional measurement | Derived metrics |
|---|---|---|
| Walking, Running, Jogging, Cycling, Hiking, Treadmill, Indoor cycling, Elliptical | Kilometres | km/h and pace per km |
| Swimming | Metres | km/h and pace per 100 m |
| Rowing | Metres | km/h and pace per 500 m |
| Jump rope | Jump count | Count and duration |
| Stair climbing | Floor count | Count and duration |
| HIIT | Completed rounds | Count and duration |
| Yoga, Indoor cardio | None | Duration and notes |

All 15 support an offline stopwatch and manual logging. Measurements come from
the user; this is not automatic GPS, stroke, jump, floor or repetition detection.
Manual logs use the current device date. Loads and activity entry currently stay
in their labeled metric units; the unit preference converts profile height/weight.

## Persistence and compatibility

Android stores bounded, length-prefixed records using AtomicFile in app-private
storage. New fields are optional when reading 0.6.0 logs. Older workout volume is
recomputed from saved valid sets; old entries without timestamps appear in
lifetime records, not an invented recent date. No unavailable body measurements
are synthesized. Interrupted timers restore paused and resume only on user action.

The iOS storage and clock actuals are implemented but not compiled or tested on
Windows. Device storage remains prototype storage without cloud backup, encryption
features beyond OS app isolation, or migration guarantees for a public release.

## Verification

Android assembly and all 74 host tests pass, including the existing catalog,
3D rig/camera and muscle-map checks. The 13 tracking tests cover monotonic clock
gaps/countdown/pause, activity units and pace, invalid inputs, idempotent rewards,
per-dumbbell/per-side volume, warm-up and cooldown exclusions, all 56 routine
prescriptions, legacy migration, fresh-user state and paused restoration.

Native Android checks passed for seven representative activity entry forms
(Running, Swimming, Rowing, Jump rope, Stair climbing, HIIT and Yoga), covering
every measurement family. A completed workout retained its background elapsed
time, 400 kg volume and 40 kg × 10 bench record after force-stop. Earned XP was
visible in Progress. A 120-second, 100-metre swimming entry and notes survived
restart, displaying the correct 02:00 per 100 m pace. No fatal app errors were
reported. The review used a dedicated Android API 33 emulator.

Artifacts: `tmp/prototype-review/tracking-release-review.json`,
`tracking-strength-records.png`, `tracking-earned-progress.png` and
`tracking-swimming-after-restart.png`. `tools/review_tracking_release.py` reproduces
the full flow on a dedicated test emulator.

`tools/review_activity_timer.py` also passed native background timing, paused
restoration, retained Rowing type/measurement, browsing a different activity
without changing the unfinished timer, and discarding that timer. Its manifest
is `tmp/prototype-review/activity-timer-review.json`.

The normal-launch workout persistence review passed again on 0.7.0: checked
sets, notes and paused session restoration across force-stop, completed history,
and isolated debug previews. Its result is
`tmp/prototype-review/training-persistence-review.json`.

Home, Stats, Muscles, Share, Privacy and Activity Timer passed native layout
checks in both light and dark themes: 12 screens, zero failed checks and zero
fatal app errors. Screenshots were visually inspected for the main totals,
strength records, swimming pace, restored activity, home/share layouts and dark
statistics/timer screens. Manifests are `results-tracking-light.json` and
`results-tracking-dark.json` in the same artifact folder.

The final Android debug APK is version 0.7.0 (code 9) and is installed on the
existing emulator. The disposable review emulator was removed after verification.

## Remaining public-release work

Live GPS and Android foreground/lifecycle recording, sensor/health integrations,
real share/export and backup, camera capture, billing/accounts, reviewed legal
policies, asset-rights clearance, accessibility/device coverage, iOS builds, and
qualified exercise/animation/programming review remain unfinished. Existing 3D
pose/rig/muscle tests are regression checks, not a claim of clinical accuracy.

## Content roadmap reconciliation

Australian pull-up is an alias for the existing inverted row. The proposed
exercise list therefore adds 36 distinct movements to 112, producing 148. Raising
warm-ups from 5 to 15 and cooldowns from 3 to 15 needs 10 further movements beyond
that list, producing 158 total if all those targets are retained. The suggested
150/75/15 counts should be reconciled before a later content expansion; this
iteration delivers 15 activity types while retaining 112 exercises and 56 routines.

## Technical references

- [Android SystemClock](https://developer.android.com/reference/android/os/SystemClock):
  elapsedRealtime is monotonic and includes deep sleep.
- [AHA 2023 resistance-exercise statement](https://pmc.ncbi.nlm.nih.gov/articles/PMC11209834/):
  general resistance-training context; the app's example targets are not an
  individualized prescription.
