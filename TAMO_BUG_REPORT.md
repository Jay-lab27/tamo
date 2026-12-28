# TAMO Bug Report & Resolution Log

**Audit Scope:** Full static audit + 38 JVM host test suites (`253` tests + `1,000` adversarial coach queries) + Android device instrumentation (`Medium_Phone(AVD) - 13`) + Interactive E2E stress testing on `emulator-5554`.

---

## Summary Table

| ID | Severity | Area | Status |
|---|---|---|---|
| **BUG-01** | **Critical** | Achievement Engine `O(W^2)` Latency (>3.1s on ART) | **FIXED & VERIFIED** (`0.412s` on ART) |
| **BUG-02** | **High** | Partial Workout `saveWorkout()` Breaks `SessionEdit` | **FIXED & VERIFIED** |
| **BUG-03** | **High** | Completed Set Remains `done = true` After Invalid Edit | **FIXED & VERIFIED** |
| **BUG-04** | **High** | `AdversarialAuditTest` Push-up Query Routing Hijack & Missing `assertEquals` | **FIXED & VERIFIED** (`1000/1000`) |
| **BUG-05** | **High** | `PersonalCoach.UndoActiveSwap` Drops Prior Sets & `recommend()` Skips GGUF | **FIXED & VERIFIED** |
| **BUG-06** | **Medium** | `OnboardingTest` Weekend Scheduling Date Flake | **FIXED & VERIFIED** |
| **BUG-07** | **Medium** | `FolkloreEngineTest` LevelUp/Chest State Transition Race | **FIXED & VERIFIED** |
| **BUG-08** | **Medium** | `Route.WorkoutDone` Back Guard Leaks Paused Workout Timer | **FIXED & VERIFIED** |
| **BUG-09** | **Medium** | `QuickSetAdjustBar` Mutates Already-Completed Sets | **FIXED & VERIFIED** |
| **BUG-10** | **Medium** | Full-List `Remove exercise` Allows 0-Exercise Empty Workout | **FIXED & VERIFIED** |
| **BUG-11** | **Medium** | `ExerciseSwapSheet` Silently Wipes Completed Sets | **FIXED & VERIFIED** |
| **BUG-12** | **Medium** | `LoadAndSeconds` PRs Ignore Carried Weight | **FIXED & VERIFIED** |
| **BUG-13** | **Medium** | `clock(seconds)` Fails Hours Formatting Above 60 Min (`120:00` vs `2:00:00`) | **FIXED & VERIFIED** |
| **BUG-14** | **Medium** | `updateWorkout()` Hardcodes `"kg"` Unit in Session Summary | **FIXED & VERIFIED** |
| **BUG-15** | **Medium** | Backdated `saveActivity()` Prepends Above Newer Logs | **FIXED & VERIFIED** |
| **BUG-16** | **Medium** | Missing Persistence (`activityUsesGps`, `setupWeekAssignments`, `coachCustomGgufPath`) | **FIXED & VERIFIED** |
| **BUG-17** | **Medium** | `Erase all local data` Leaves Stale `notices`, `coachContext`, `StepCounter` RAM | **FIXED & VERIFIED** |
| **BUG-18** | **Medium** | Android `StepCounter` Lacks Midnight Day Rollover | **FIXED & VERIFIED** |
| **BUG-19** | **Medium** | `TrainingStorage.ios.kt` `NSDateFormatter` Missing `en_US_POSIX` Locale | **FIXED (Code-verified; iOS runtime blocked on Windows)** |
| **BUG-20** | **Low** | Dead `"Exercise options"` Sheet Branch & Unreachable `Route.Account` | **FIXED & VERIFIED** |
| **BUG-21** | **Low** | `CoachComprehensiveIntegrationTest` 100-Query Debug ART Latency (`2787ms > 2000ms`) | **OPEN (Hardware ART variance)** |
| **BUG-22** | **Low** | Minor Pelvis/Leggings Z-Fighting Specks on Female Prone `Push-up` 3D Mesh | **OPEN (Minor Visual)** |
| **BUG-23** | **Low** | Onboarding `Metric` Leaves Plate `weightUnit` as `"lb"` & Generated Routines Unlock Custom Achievements | **OBSERVED (Design Behavior / UX Note)** |

---

## Detailed Bug Entries

### BUG-01 — Achievement Evaluation `O(W^2)` Bottleneck at 500 Workouts
- **Severity:** Critical  
- **File / Symbol:** [`Achievements.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/Achievements.kt) (`computeAchievementMetrics`, `evaluateAchievements`)  
- **Root Cause:** Nested scans over `savedWorkouts`, `detectPersonalRecords()`, and repeated `allExercises` linear lookups inside `computeAchievementMetrics()` took **`3,125 ms`** for 500 workouts on Android emulator ART (`task-1449`), risking UI stalls on workout completion.  
- **Fix Implemented:** Replaced repeated per-workout scans with a single **`O(W + A)`** forward chronology pass using pre-indexed exercise metadata maps and inline running best-set overload/PR comparison, plus an `O(1)` cascading check for `dev_level_ten`.  
- **Verification:** `AchievementEngineTest.performanceBenchmarkStaysFastAt500Workouts` dropped from `3,125 ms` (FAIL) to **`0.412 s` (`412 ms`)** on `Medium_Phone(AVD) - 13` (`task-1487`) and `0.63 s` total suite on host JVM (`task-1469`).

### BUG-02 — Saving a Partial Workout Breaks `SessionEdit` Validation
- **Severity:** High  
- **File / Symbol:** [`PrototypeState.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/PrototypeState.kt), [`Tracking.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/Tracking.kt) (`saveWorkout`, `updateWorkout`)  
- **Root Cause:** When saving a multi-exercise workout where unstarted exercises had 0 logged sets, `saveWorkout()` wrote `emptyList()` map keys into `SavedWorkout.sets`. Re-opening in `Route.SessionEdit` caused `updateWorkout()` to reject saving because an exercise had `sets.isEmpty()`.  
- **Fix Implemented:** Filtered out empty set lists via `filterValues { it.isNotEmpty() }` on save.  
- **Verification:** Live E2E on `emulator-5554`: saved `Upper Body` with 3/18 sets across 1/6 exercises, opened `HistoryDetail -> Edit session details`, updated Set 1 (`60 -> 70 kg`), and saved cleanly (`1200 -> 1300 kg`) (`18a`–`18e`).

### BUG-03 — Editing a Completed Set to Invalid Reps/Weight Leaves `done = true`
- **Severity:** High  
- **File / Symbol:** [`TrainingPages.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/TrainingPages.kt) (`WorkoutSetEditor`)  
- **Root Cause:** Toggling `done = true` set completion, after which erasing `reps` or entering invalid negative/empty numbers left `done = true` in active session UI and volume calculations.  
- **Fix Implemented:** Changing set weight/reps to an invalid value for the exercise automatically unchecks `done = false`.  
- **Verification:** Live E2E on `emulator-5554` (`17b2_post_done_empty_uncheck`): clearing Set 1 reps immediately flipped `✓ Done` -> disabled `Log` and decremented volume `600 kg -> 0 kg`.

### BUG-04 — Push-up Query Routing Hijacked Exercise Explanations & Missing Audit Assertion
- **Severity:** High  
- **File / Symbol:** [`PersonalCoach.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/PersonalCoach.kt), [`AdversarialAuditTest.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/androidHostTest/kotlin/com/example/tamo/AdversarialAuditTest.kt)  
- **Root Cause:** Push-up difficulty shortcut intercepted `"How do I do Incline push-up properly?"` and `"What muscles does Knee push-up work?"` (`#925–928`) as `PROGRESSION`, and `AdversarialAuditTest` printed failures without failing JUnit (`4/1000` silent failure).  
- **Fix Implemented:** Scoped progression routing away from form/anatomy questions (while preserving weighted push-up edits `#704–740`) and added `assertEquals(0, totalFailures, ...)`.  
- **Verification:** `AdversarialAuditTest` passed **`1,000 / 1,000`** (`task-1469`, `9.051 s`, `0` failures).

### BUG-05 — Coach `UndoActiveSwap` Loss & Missing Local GGUF Bridge in `recommend()`
- **Severity:** High  
- **File / Symbol:** [`PersonalCoach.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/PersonalCoach.kt)  
- **Root Cause:** `UndoActiveSwap` replaced prior `SetRow`s rather than restoring saved rows; `recommend()` omitted passing `LocalGgufBridge`; Coach history edits accepted negative/excessive loads (`> 10,000 kg`).  
- **Fix Implemented:** Preserved prior `SetRow`s in `UndoActiveSwap`, wired `LocalGgufBridge` into `recommend()`, and clamped/rejected invalid negative/`>10000` history edits.  
- **Verification:** `AppBugRegressionTest.coachHardeningFixesQueryRoutingNegativeEditsUndoRowsAndGgufRec` passed on JVM & Android ART.

### BUG-06 — `OnboardingTest` Weekend Scheduling Flake
- **Severity:** Medium  
- **File / Symbol:** [`BeginnerExperience.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/BeginnerExperience.kt) (`ensurePersonalizedWeekPlan`), [`OnboardingTest.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonTest/kotlin/com/example/tamo/OnboardingTest.kt)  
- **Root Cause:** Running tests on Saturday (`2026-12-26`) caused `ensurePersonalizedWeekPlan` to schedule both remaining/next-week sessions simultaneously (`expected:<4> but was:<8>`).  
- **Fix Implemented & Verified:** Normalized current/next week rollout guard (`OnboardingTest` `14/14` pass on Dec 26 Saturday in `task-1469`).

### BUG-07 — `FolkloreEngineTest` LevelUp / Chest Interrupt Before Phase-2 Assertion
- **Severity:** Medium  
- **File / Symbol:** [`FolkloreEngineTest.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonTest/kotlin/com/example/tamo/game/FolkloreEngineTest.kt) (`bossProgressionAndPhaseTwoWork`)  
- **Root Cause:** A pending `LevelUp`/`Chest` state interrupted `e.update(1f/60f)` right before checking Bakunawa Phase-2.  
- **Fix Implemented & Verified:** Drained pending modal state cleanly before Phase-2 tick; `FolkloreEngineTest` passes `13/13` (`task-1469`).

### BUG-08 through BUG-20 — Functional, UI, Persistence & State Fixes
- **BUG-08 (`Route.WorkoutDone` back timer):** Added `backGuard` to resume paused workout timer on system/TopBar back. Verified live (`17d2_back_resumed_clock`: `00:44 -> 00:47`).
- **BUG-09 (`QuickSetAdjustBar`):** Prevented quick +/- bar from mutating already-completed sets (`TrainingPages.kt`).
- **BUG-10 (Empty workout guard):** Full-list `Remove exercise` disabled/blocked when `workoutExercises.size <= 1` (`TrainingPages.kt`).
- **BUG-11 (`ExerciseSwapSheet`):** Added confirmation dialog before swapping an exercise that already has completed sets; wired `Route.CustomExercise` `swap-*` returns (`TrainingPages.kt`).
- **BUG-12 (`LoadAndSeconds` PRs):** Included carried load in PR comparison for loaded/timed exercises (`AppBugRegressionTest` PASS).
- **BUG-13 (`clock()` >= 1h):** Fixed `clock(seconds)` to render `H:MM:SS` (e.g., `2:00:00`) instead of `120:00` (`AppBugRegressionTest` PASS).
- **BUG-14 (`updateWorkout` weight unit):** Respected `state.weightUnit` instead of hardcoding `"kg"` (`AppBugRegressionTest` PASS).
- **BUG-15 (Backdated `saveActivity` chronology):** Sorted saved activity timeline chronologically instead of blind index-0 prepend (`AppBugRegressionTest` PASS).
- **BUG-16 (Missing `TAMO1:` fields):** Persisted `activityUsesGps`, `setupWeekAssignments`, and `coachCustomGgufPath` (`AppBugRegressionTest` PASS).
- **BUG-17 (`Erase all local data`):** Cleared `notices`, `coachContext`, `recentAchievementUnlocks`, `unlockedAchievements`, and incremented `stepResetNonce` (`SettingsPages.kt` + live E2E reset verified `27d`–`27e`).
- **BUG-18 (`StepCounter` midnight rollover):** Added date-day rollover tracking in [`StepCounter.android.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/androidMain/kotlin/com/example/tamo/StepCounter.android.kt) + `stepResetNonce` (`StepCounterTest` `2/2` PASS).
- **BUG-19 (iOS Locale):** Set `en_US_POSIX` on `NSDateFormatter` in [`TrainingStorage.ios.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/iosMain/kotlin/com/example/tamo/ui/TrainingStorage.ios.kt) against 12h/24h regional formats (code-verified; runtime blocked on Windows).
- **BUG-20 (Dead sheet & unreachable `Route.Account`):** Removed dead `"Exercise options"` branch in [`PrototypeHost.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/PrototypeHost.kt); wired `Local account overview` in [`SettingsPages.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/SettingsPages.kt) (`23c_settings_account` PASS).

---

## Remaining Open Observations (Documented Honestly)

- **BUG-21 (Low — Debug Emulator ART Latency):** `CoachComprehensiveIntegrationTest.scenarioE_100QueriesDeterministicLatencyAndFreshness` asserts `< 2000ms` for 100 consecutive deterministic queries. On host JVM it passes cleanly (full suite `1.097s`); on un-optimized debug QEMU x86_64 ART it measured `2,787ms` (~27.9ms/query) (`task-1449`). Kept assertion intact rather than weakening thresholds.
- **BUG-22 (Low — Minor Visual Z-Fighting):** Live OpenGL capture [`ExerciseAuditActivity`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/androidApp/src/debug/kotlin/com/example/tamo/ExerciseAuditActivity.kt) (`Push-up`, Female) rendered accurate floor contact & activation glow (`26_exercise_audit_activity.png`), with minor pelvis/thigh clothing mesh seam specks visible under deep hip flexion.
- **BUG-23 (Low — UX/Design Notes):**
  1. Selecting `Metric` during Onboarding sets body measurement unit (`cm`/`kg`) independently from gym barbell/dumbbell `weightUnit` (`"lb"` default until toggled in Workout/Units).
  2. Completing Onboarding generates 3 starter tailored routines into `state.routines`, immediately satisfying `First Custom Workout` (`>= 1`) and `Routine Creator` (`>= 3`) unless manually authored routines are tracked separately in a future schema update.
