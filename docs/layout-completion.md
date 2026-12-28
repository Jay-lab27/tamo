# TAMO 0.8.0 — screen and flow completion

## Added layouts

Ten routes bring the shared interface to 82 screens:
Planner, PlanDay, PlanEdit, FitnessGoals, GoalEdit, ExerciseProgress, SessionEdit,
WorkoutPrep, Reminders and ReminderEdit. See the complete
[screen inventory and entry points](screen-inventory.md).

## Connected behavior

- Weekly planner: previous/next/current week, day details, routine/activity/rest
  entries, notes, rescheduling, skip/restore and removal. Rest days and planned
  training cannot occupy the same date. Completed sessions link back to history;
  plans alone never create logs, statistics or XP.
- Weekly goals: editable workout count, active minutes and entered distance.
  Zero disables an individual goal. Actual saved records count within the local
  Monday-to-Sunday calendar week. Home's workout target uses these preferences.
- Exercise progress: working-set load, volume, repetition or hold-time charts,
  depending on the movement's tracking type; previous/latest comparisons and
  linked session history. Warm-up sets are excluded. Chart points are spaced by
  session rather than calendar interval, with accessible text descriptions.
- Session corrections: workout and activity title, date picker, time, duration in
  minutes plus seconds, notes, loads, repetitions/hold time, set type, added or
  removed sets/exercises, activity type and its appropriate optional metric.
  Statistics and records recalculate; the original reward stays unchanged.
  Invalid/future entries cannot save. Existing exact duration and timestamp are
  retained when those fields are unchanged.
- Workout controls: Pause/Resume and Finish stay visible in a bottom action bar
  while scrolling through long routines.
- Workout preparation: optional matching warm-up and cooldown choices, ordered
  around the main routine. Added preparation movements use one set at their
  example duration/repetitions. Warm-up rows are classified as such. Missing
  equipment and replacement of an unfinished session are handled before starting.
- Training reminders: weekday/time/title editor, enable/disable, deletion,
  notification-permission rationale, blocked status, device-settings shortcut,
  and test notification. Android schedules the next enabled reminder with a
  separate local inexact alarm for each reminder and rearms it after delivery, reboot, timezone/time changes
  and app updates. Overlapping reminders have separate alarm identities. Force-stopping TAMO cancels alerts until it is reopened.

Plans, goals, reminder rules, preparation choices and active plan links save in
the existing local record format. Version 0.7.0 files remain readable.
Debug screen previews remain separate from normal saved data; the edit/progress
preview routes use labeled sample records to show their complete layouts.

## Scope

The new layouts are connected to local data. Existing GPS/map, camera/gallery,
share/export, backup/account, health/device, token-purchase and legal layouts
remain previews. Milestone/recap notifications are not connected. iOS reminder
rules save, but delivery is not connected; iOS builds remain unverified on Windows.
This update does not certify the prototype for public release.

## Verification

Android assembly and all 83 host tests pass. Nine new tests cover Gregorian
calendar boundaries and leap years, rest-day conflicts/rescheduling, local-week
goals, ordered preparation and restoration, workout/activity corrections without
extra rewards, saved plans/goals/reminders, and one-time plan-to-history linking, including manual activities without
interrupting a separate timer.

Native end-to-end checks passed on a dedicated Android API 33 emulator:

- A dated planned workout started, saved and reopened as completed, linked to history.
- Editing its title, notes, duration (2 min 5 sec) and bench load (40 → 50 kg)
  changed its volume to 500 kg and its progress record without changing rewards.
- Weekly goals of 3 workouts, 60 minutes and 5 km persisted after restart.
- A swimming log corrected to 3 minutes / 150 m retained its original reward.
- Android notification permission was granted through the system prompt, a test
  notification was posted, and two overlapping reminders had independent alarms.
- Revoking notification permission displayed the blocked state with the saved rules.
- Selected shoulder circles and a calf stretch appeared around the workout;
  the warm-up row was marked WU and the persistent Finish action was visible.

The workflow manifest is `tmp/prototype-review/layout-completion-flows.json`.
`tools/review_layout_completion.py` and `tools/review_layout_notifications.py`
provide the device workflows. Native screenshots are in the same artifact folder.


## Android references

- [Scheduling alarms](https://developer.android.com/develop/background-work/services/alarms):
  inexact alarms can be delayed by battery and scheduling restrictions.
- [AlarmManager.setWindow](https://developer.android.com/reference/android/app/AlarmManager):
  Android 12+ uses at least a ten-minute delivery window. These reminders do not
  request exact-alarm access or promise delivery at an exact minute.

All 81 non-splash routes passed the Android screen review with zero failures
and zero fatal app errors. Normal saved-state bytes were unchanged across the
preview run, including the new edit/progress fixtures. The manifest is
`tmp/prototype-review/results-all-layouts.json`; screenshots use `-all-layouts`.

The ten new routes plus the persistent workout controls passed 11 dark-theme
screen checks. The final recorded-time field was checked again in light mode.
Manifests: `results-new-dark.json` and `results-latest-editor.json`. The review
visually inspected the completed plan, exercise trend, goal/editor forms, selected
preparation with fixed workout controls, and notification/permission layouts.

Final Android debug build: **0.8.0 (code 10)**. All 83 host tests pass, all seven
workflow checks pass, and screen review reports zero failed checks or fatal app
errors. The normal saved-state hash remained unchanged by isolated previews.
The updated build is installed on the existing emulator. The separate disposable
review emulator was removed after verification.
