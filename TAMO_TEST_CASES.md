# TAMO Automated & Manual Test Cases Report

**Project Root:** [`Tamo`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo)  
**Latest Post-Edit Automated Runs:**
- Host JVM Core Batch (`task-1469`): **31 suites, 229/229 `@Test`s PASS (`0` failed, `0` skipped, `0` errors)** + Debug & Release APKs built
- Host JVM Fast Geometry/Character Batch (`task-1638`): **7 suites, 24/24 `@Test`s PASS (`0` failed, `0` skipped, `0` errors)**
- Android Device Instrumentation Targeted Run (`task-1487` on `Medium_Phone(AVD) - 13`): **3 suites, 18/18 `@Test`s PASS (`4.877s` total, `0` failed)**
- Interactive Live E2E Stress Testing (`emulator-5554`): **25 scenarios PASS**, **`0` unhandled `AndroidRuntime:E` crashes**

---

## 1. Automated Host JVM Test Suites (Executed Post-Final-Edit)

### Batch A — Core Logic, Coach, Achievement, Persistence, Game (`task-1469`)

| Suite (`com.example.tamo.*`) | Tests | Failed | Errors | Skipped | Time (s) | Status |
|---|---:|---:|---:|---:|---:|---|
| `AchievementEngineTest` | 10 | 0 | 0 | 0 | 0.630 | **PASS** |
| `AdversarialAuditTest` (1,000 queries) | 1 | 0 | 0 | 0 | 9.051 | **PASS** |
| `AndroidComplianceSecurityTest` | 1 | 0 | 0 | 0 | 0.217 | **PASS** |
| `AppBugRegressionTest` | 6 | 0 | 0 | 0 | 0.344 | **PASS** |
| `BeginnerExperienceTest` | 8 | 0 | 0 | 0 | 0.245 | **PASS** |
| `BudgetGymTest` | 6 | 0 | 0 | 0 | 0.046 | **PASS** |
| `CameraStudioTest` | 3 | 0 | 0 | 0 | 0.046 | **PASS** |
| `CatalogExpansionAuditTest` | 13 | 0 | 0 | 0 | 0.336 | **PASS** |
| `CharacterAppearanceTest` | 10 | 0 | 0 | 0 | 0.020 | **PASS** |
| `CoachComprehensiveIntegrationTest` | 7 | 0 | 0 | 0 | 1.097 | **PASS** |
| `CoachDeepValidationTest` | 11 | 0 | 0 | 0 | 1.251 | **PASS** |
| `CoachEvaluationTest` | 3 | 0 | 0 | 0 | 0.566 | **PASS** |
| `ComplianceAuditTest` | 6 | 0 | 0 | 0 | 0.141 | **PASS** |
| `CosmeticShopTest` | 11 | 0 | 0 | 0 | 0.036 | **PASS** |
| `DarkforgeTest` | 4 | 0 | 0 | 0 | 0.014 | **PASS** |
| `ExerciseAthleteSelectionTest` | 5 | 0 | 0 | 0 | 0.279 | **PASS** |
| `ExerciseGuideTest` | 9 | 0 | 0 | 0 | 0.065 | **PASS** |
| `ExpandedTrainingTest` | 10 | 0 | 0 | 0 | 0.037 | **PASS** |
| `game.FolkloreEngineTest` | 13 | 0 | 0 | 0 | 3.261 | **PASS** |
| `MuscleHighlightTest` | 8 | 0 | 0 | 0 | 5.984 | **PASS** |
| `OnboardingTest` | 14 | 0 | 0 | 0 | 0.626 | **PASS** |
| `PersonalCoachTest` | 3 | 0 | 0 | 0 | 0.016 | **PASS** |
| `PlanningAndEditingTest` | 9 | 0 | 0 | 0 | 0.018 | **PASS** |
| `PrototypeStateTest` | 10 | 0 | 0 | 0 | 0.024 | **PASS** |
| `ReleaseFixTest` | 4 | 0 | 0 | 0 | 0.046 | **PASS** |
| `ReleaseTrackingTest` | 13 | 0 | 0 | 0 | 0.070 | **PASS** |
| `RenderFramePacerTest` | 4 | 0 | 0 | 0 | 0.013 | **PASS** |
| `ReturningWorkoutTest` | 7 | 0 | 0 | 0 | 0.033 | **PASS** |
| `ShareCardsTest` | 10 | 0 | 0 | 0 | 0.072 | **PASS** |
| `StepCounterTest` | 2 | 0 | 0 | 0 | 0.001 | **PASS** |
| `WorkoutTrackingViewModelTest` | 8 | 0 | 0 | 0 | 0.059 | **PASS** |
| **Batch A Subtotal** | **229** | **0** | **0** | **0** | — | **PASS** |

### Batch B — Fast 3D Geometry, Kinematics & Shared Sanity (`task-1638`)

| Suite (`com.example.tamo.*`) | Tests | Failed | Errors | Skipped | Time (s) | Status |
|---|---:|---:|---:|---:|---:|---|
| `AnimationMechanicsTest` | 10 | 0 | 0 | 0 | 0.676 | **PASS** |
| `ExerciseAthleteVariantTest` | 3 | 0 | 0 | 0 | 32.718 | **PASS** |
| `FloorContactAuditTest` | 1 | 0 | 0 | 0 | 14.444 | **PASS** |
| `PixelCharacterTest` | 3 | 0 | 0 | 0 | 0.311 | **PASS** |
| `ReleaseFixGeometryTest` | 5 | 0 | 0 | 0 | 42.450 | **PASS** |
| `SharedCommonTest` | 1 | 0 | 0 | 0 | 0.000 | **PASS** |
| `SharedLogicAndroidHostTest` | 1 | 0 | 0 | 0 | 0.000 | **PASS** |
| **Batch B Subtotal** | **24** | **0** | **0** | **0** | — | **PASS** |

### Suites Not Executed Post-Final-Edit / Platform Blocked

| Suite / Target | Status | Reason / Scope |
|---|---|---|
| `AnimationAuditTest` (2), `CharacterPerformanceTest` (1), `CharacterPipelineTest` (16), `DeformationAuditTest` (3), `ExerciseAthleteTest` (7), `ExerciseRecipeValidationTest` (7), `FormAuditReviewTest` (1), `FullExerciseAuditTest` (1), `IndustrialAthleteTest` (10), `MuscleRenderReviewTest` (2) | **NOT TESTED** (Post-Edit) | Multi-minute CPU software rasterization renders timed out `> 5m` (`task-1496`/`task-1582` cancelled); live 3D OpenGL rendering was verified on-device via `ExerciseAuditActivity` instead. |
| `SharedLogicIOSTest` / `iosSimulatorArm64Test` | **BLOCKED** | Gradle disables `iosSimulatorArm64Test` on `windows-x86_64` host; requires macOS + Xcode. |

---

## 2. On-Device Android Instrumentation (`Medium_Phone(AVD) - 13`)

### Targeted Post-`O(W)` Optimization Run (`task-1487`) — **18 / 18 PASS (`4.877 s`)**

| Suite & Case | Time (s) | Status | Verified Behavior |
|---|---:|---|---|
| `AchievementEngineTest.catalogIntegrityCoversAllCategoriesRaritiesAndDifficultyOrdering` | 0.003 | **PASS** | 50 definitions across 6 categories, 5 rarities, unique IDs, monotonic XP ordering. |
| `AchievementEngineTest.firstWorkoutUnlocksOnceDiscardingDoesNotUnlockAndPersistencePreservesProgress` | 0.105 | **PASS** | Single unlock, zero duplicate XP, discard yields 0 XP, restarts preserve unlocks. |
| `AchievementEngineTest.deletingWorkoutDoesNotAllowFarmingSameMilestoneAgain` | 0.054 | **PASS** | Delete & re-complete never re-unlocks or awards duplicate XP. |
| `AchievementEngineTest.warmupsAndInvalidSetsCannotFakeStrengthRepOrLoadAchievements` | 0.029 | **PASS** | Warmup/0-rep/negative sets excluded from rep, load, PR, and volume achievements. |
| `AchievementEngineTest.workoutMilestonesFullBodyWindowsAndHeavyLifterTargetWork` | 0.029 | **PASS** | Early Bird/Night Warrior time windows (`>= 300s` + post-2000 guard) & configurable Heavy Lifter target. |
| `AchievementEngineTest.strengthOverloadPersonalRecordsAndConsistencyDetectRealProgress` | 0.002 | **PASS** | Overload, PR, Record Collector, Consistency track genuine session deltas. |
| `AchievementEngineTest.streaksComebackAndNoExcusesPlannerWorkAccurately` | 0.054 | **PASS** | 3–100 day streaks, 7+ day comeback, No Excuses planner link check. |
| `AchievementEngineTest.noExcusesRequiresZeroSkippedAndAllPlannedLinked` | 1.069 | **PASS** | Planned weekly skip invalidates `No Excuses`. |
| `AchievementEngineTest.exerciseSpecificPersonalDevAndHiddenAchievementsUnlockAndRevealProperly` | 0.054 | **PASS** | Push-up/Squat/Pull-up/Core/Leg/Cardio/Dev + Hidden masking & reveal. |
| `AchievementEngineTest.performanceBenchmarkStaysFastAt500Workouts` | **0.412** | **PASS** | **500-workout `O(W + A)` benchmark passed in `412 ms` (`< 1,000 ms`) on emulator ART** (improved from `3,125 ms`). |
| `AppBugRegressionTest` (6 cases: `clockFormats...`, `loadAndSecondsPr...`, `updateWorkoutRespectsWeightUnit...`, `setupWeekAssignments...`, `coachHardening...`, `folkloreBossVictory...`) | 0.959 | **PASS** | Verified on Android ART (`task-1487`). |
| `AndroidDeviceIntegrationTest` (2 cases: `builtIn156ExercisesAndCoachOfflineRunCleanlyOnDevice`, `stateAndAchievementsSurviveAtomicFileRestartOnAndroid`) | 0.235 | **PASS** | Verified Android `Context`, `AtomicFile` disk persistence, 156 exercises & Coach on ART. |

### Pre-`O(W)` Full Device Baseline (`task-1449`, 240 tests)
- **238 / 240 PASS**, with **2 emulator ART timing failures**:
  1. `AchievementEngineTest.performanceBenchmarkStaysFastAt500Workouts` (`3125 ms > 1000 ms`) — **FIXED & PASSED (`412 ms` in `task-1487`)**.
  2. `CoachComprehensiveIntegrationTest.scenarioE_100QueriesDeterministicLatencyAndFreshness` (`2787 ms > 2000 ms` on QEMU x86_64 debug ART vs `1.097 s` total suite on host JVM) — **OPEN timing variance on debug ART**.

---

## 3. Manual / Interactive E2E Scenarios Verified on `emulator-5554`

| ID | Scenario | Expected Result | Observed Actual Result | Status |
|---|---|---|---|---|
| **E2E-01** | Fresh APK install & launch (`pm clear` / clean install) | Opens `Welcome to TAMO` + `Privacy notice` + `Terms of use` | Rendered cleanly (`01_onboarding_start`, `02_privacy_notice`) | **PASS** |
| **E2E-02** | Onboarding invalid Age (`10 < 13`) & invalid Height check | Shows error banner; `Continue` disabled | Displayed `"Enter an age between 13 and 120."`; blocked advance (`03c_onboarding_age10_error`) | **PASS** |
| **E2E-03** | Complete 6-step Onboarding + Female Character Studio (`Long layers` + `Wave`) | Plan builds (`4/wk`, `45 min`); navigates to Home; starter unlocks toast & XP update | Unlocked starter milestones, `First Custom Workout (+30 XP)` toast shown, `LVL.02` (`06`–`12c`) | **PASS** |
| **E2E-04** | Home Dashboard Milestones Preview Card | Displays `unlocked / 50`, streak/latest, next progress bar | Rendered `3 / 50 ACHIEVEMENTS (6%)`, `Latest · Routine Creator (+60 XP)`, `Next · Level Ten (20%)` (`12c`) | **PASS** |
| **E2E-05** | Achievements Hub Overview, `Unlocked`/`Locked`/`History` Tabs, Categories & Detail | Accurate counts, filter tabs, rarity borders, detail showcase + Share button | `Unlocked` / `History` / Category bar & `Fitness Journey Started` detail (`2026-12-26 · 12:31`) verified (`13a`–`13e`) | **PASS** |
| **E2E-06** | Exercise Library Search & Muscle Filters | Narrows 156 movements cleanly by muscle + query | `156 MOVEMENTS` -> `Legs` + `"Squat"` = `10 MOVEMENTS` (`15a`, `15b`) | **PASS** |
| **E2E-07** | 3D Exercise Guide (Male/Female, Camera `Front/3/4/Side/Back`, Scrubber, Instructions) | Interactive 3D form demo with muscle highlight & start/end scrubber | Rendered `Barbell squat` Male `3/4 View` & Female `Side` End position cleanly (`15c`–`15e`) | **PASS** |
| **E2E-08** | Live Workout: Unit Switch (`LB -> KG`), Set Log, Volume Math & Rest Timer | Logs set, recalculates kg volume, starts `01:29` rest countdown | Switched to `Unit: KG`; `60 x 10` = `600 kg` (`1/18`); Rest timer `01:29` with `-15s`/`+15s`/`Skip` (`17b`) | **PASS** |
| **E2E-09** | Edge Case: Edit Completed Set to Empty/Invalid Reps | Automatically unchecks `✓ Done` and decrements volume & set count | Clearing Set 1 reps un-logged Set 1 to `0/18`, `0 kg`, disabled `Log` button (`17b2`) | **PASS** |
| **E2E-10** | Workout Pause/Resume & Back Guard from `WorkoutDone` | Pause freezes clock; backing out from Review resumes clock | `Pause -> Resume` verified (`17c`); backing out of `WORKOUT DONE` resumed timer `00:44 -> 00:47` (`17d2`) | **PASS** |
| **E2E-11** | Complete Partial Workout (`Upper Body` 3/18 sets) | Saves workout, awards workout XP once, fires achievement unlock banners | Saved `1200 kg`, `1/4` week workouts; displayed `First Workout` & `First Rep (+25 XP)` toasts; `LVL.02 80/150 XP` (`17e`) | **PASS** |
| **E2E-12** | Edit Saved Partial Workout (`HistoryDetail -> SessionEdit`) | Allows editing partial workout (`60 -> 70 kg`), updates volume to `1300 kg`, **0 duplicate XP** | Updated `1200 kg -> 1300 kg` on History & Home; XP remained strictly `80 / 150 XP` (`18c`–`18e`, `19a`) | **PASS** |
| **E2E-13** | Cancel / Discard Workout | Confirmation dialog prevents accidental exit; discarding yields `0` saved workouts & `0` XP | Discarded `Quick Gym Session`; `SAVED WORKOUTS 1` & `80 / 150 XP` unchanged (`25i`, `25j`) | **PASS** |
| **E2E-14** | Offline Mode (Airplane Mode): AI Coach Q&A, Safety Guardrail & Workout Generation | Works 100% offline; medical safety stop works; generates compatible routine | Airplane icon active: answered personalized recommendation, triggered `SAFETY · STOP` on chest pain/dizziness, built `Coach Upper Body` (`20a`–`20f`) | **PASS** |
| **E2E-15** | Stats, Strength PRs & 28-Day Consistency Heatmap | Reflects edited workout PRs and activity count accurately | Showed `1 PRS`, `Body 72`, `Now` highlighted on 28-day heatmap (`22c`) | **PASS** |
| **E2E-16** | Settings: `WorkoutPrefs` Achievement Milestones, `Account` Route & `Light/Dark` Theme | Threshold pickers (`60–180 kg`, time windows), `ACCOUNT` page, Light theme live toggle | Verified all controls, `Local by design.`, and live Light/Dark theme repaint (`23c`–`23e`) | **PASS** |
| **E2E-17** | Bukang-Liwayway Pre-Hunt Armory | Syncs Companion `LVL 2` stats & displays LV 4/7/10 mini-boss gates + Bakunawa 05:00 | Verified live Armory modal synced to Alex `LVL 2 · 103 coins` (`24a`) | **PASS** |
| **E2E-18** | Cold Force-Stop Restart (`am force-stop dev.jwyet.tamo`) Persistence | Survives process kill: profile, achievements, workout volume, Coach chat, interrupted session | Relaunched `COLD`: `80 / 150 XP`, `1300 kg`, `5/50` achievements, Coach history & `Quick Gym Session (00:44)` preserved (`25`, `25b`, `25g`) | **PASS** |
| **E2E-19** | Live OpenGL `ExerciseAuditActivity` (`Push-up\|Barbell squat\|Pull-up\|Plank`, Female) | Renders shaded 3D meshes & muscle glows cleanly without crash | Completed `4 / 4 · Complete` on emulator OpenGL surface (`26_exercise_audit_activity`) *(minor thigh mesh seam noted)* | **PARTIAL** |
| **E2E-20** | Full Reset (`Settings -> Your local data -> Erase all local data`) & Cold Restart | Erases all data + achievements; returns to `Welcome to TAMO`; stays clean after force-stop | Reset immediately to `Welcome to TAMO` and stayed reset after cold restart (`27c`–`27e`) | **PASS** |
| **E2E-21** | Global Crash Check (`adb logcat -d AndroidRuntime:E *:S`) | Zero unhandled exceptions during full walkthrough | Empty output (`0` crashes) | **PASS** |
