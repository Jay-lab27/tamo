# TAMO Achievement System Specification

**Engine File:** [`shared/src/commonMain/kotlin/com/example/tamo/ui/Achievements.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/Achievements.kt)  
**State & Persistence:** [`shared/src/commonMain/kotlin/com/example/tamo/ui/PrototypeState.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/PrototypeState.kt), [`shared/src/commonMain/kotlin/com/example/tamo/ui/TrainingStorage.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/TrainingStorage.kt)  
**UI Screens:** [`shared/src/commonMain/kotlin/com/example/tamo/ui/PersonalSharing.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/PersonalSharing.kt), [`shared/src/commonMain/kotlin/com/example/tamo/ui/MainPages.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/MainPages.kt), [`shared/src/commonMain/kotlin/com/example/tamo/ui/PrototypeHost.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/PrototypeHost.kt)

---

## 1. System Overview

| Metric | Verified Value |
|---|---|
| Total Achievements | **50** |
| Categories | **6** (`Workout`, `Strength`, `Consistency`, `ExerciseSpecific`, `PersonalDevelopment`, `Hidden`) |
| Rarity Tiers | **5** (`Common`, `Uncommon`, `Rare`, `Epic`, `Legendary`) |
| Total Possible Achievement XP | **5,685 XP** |
| Execution Mode | **100% Offline** (automatic synchronous evaluation inside `PrototypeState`) |
| Asymptotic Complexity | **`O(W + A)`** single-pass scan over saved workouts/activities (`computeAchievementMetrics`) + O(50) rule checks |

### Rarity Distribution & Progression Balance

| Rarity | Count | Default XP | Tier Range in Catalog | Visual Accent |
|---|---:|---:|---|---|
| **Common** | 9 | 25 XP | 25 – 30 XP | Clean Zinc/Obsidian border |
| **Uncommon** | 14 | 50 XP | 50 – 75 XP | Emerald (`#34D399`) border & badge |
| **Rare** | 18 | 100 XP | 100 – 150 XP | Sky Blue (`#38BDF8`) border & particle ring |
| **Epic** | 6 | 200 XP | 200 – 320 XP | Amber/Gold (`#F59E0B`) border & particle ring |
| **Legendary** | 3 | 400 XP | 400 – 500 XP | Nothing Crimson (`#D71921`) border & particle ring |
| **Total** | **50** | — | **5,685 XP** | — |

### Companion XP & Leveling Curve
Defined in [`PrototypeState.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/PrototypeState.kt#L872-L883):
- **Level Threshold:** `xpTarget = 100 + (level - 1) * 50`
  - Level 1 → 2: `100 XP`
  - Level 2 → 3: `150 XP`
  - Level 3 → 4: `200 XP`
  - Level 9 → 10: `500 XP` (cumulative `2,700 XP` from Level 1 to Level 10)
- **Level-up Rewards:** `+100 coins` and `+3 STAT PTS` (`STR`, `AGI`, `SPD`, `HP`) per level gained.
- **Reward Balance:** All 50 achievements total `5,685 XP`, guaranteeing achievements alone accelerate meaningful progression without rendering workout/activity XP irrelevant.

---

## 2. Progression Rules & Anti-Exploit Guards

1. **Duplicate Unlock Prevention:** Unlocks are keyed in `unlockedAchievements: SnapshotStateMap<String, UnlockedAchievement>` by immutable `id`. Once unlocked, re-evaluation skips the achievement and never re-awards XP.
2. **Delete-and-Re-log Farm Prevention:** Deleting a saved workout or session never revokes `unlockedAchievements`, preventing users from deleting and re-completing the 1st/5th workout to farm infinite XP. Editing a saved session (`Route.SessionEdit`) recalculates volume/PR metrics without granting duplicate workout XP (`awardXp = true` grants achievement XP strictly once per unique milestone ID).
3. **Warm-up & Invalid Set Filtering:** Sets with `SetType.Warmup`, `done == false`, or `!row.validFor(exercise)` (e.g., `reps <= 0` on weighted/rep movements or negative loads) are excluded from `First Rep`, repetition totals, `Heavy Lifter`, cumulative volume (`Volume King`), muscle-group counts, and PR calculations (`WarmupsAndInvalidSetsCannotFake...` tests pass).
4. **Discard & Cancel Protection:** Cancelling or discarding an active workout does not append to `savedWorkouts` and grants `0` XP.
5. **Time-of-Day Legitimacy Guards (`Early Bird`, `Night Warrior`, `Midnight Grinder`):** Time-window milestones require verified duration (`durationSeconds >= 300`, i.e., `>= 5 minutes` for workouts/activities or `>= 3` valid working sets) and valid post-year-2000 timestamps (`timestamp >= 946684800000L`) so instant 1-second test saves or clock zeros cannot spoof time-of-day unlocks.
6. **Configurable Personal Thresholds:** Inside **Settings → Workout preferences → Achievement milestones**, users can customize:
   - `Heavy Lifter` threshold: `60`, `80`, `100` (default), `140`, or `180` kg (persisted in `achievementPrefs`).
   - `Early Bird` window: `04:00–09:00`, `05:00–10:00` (default), or `06:00–11:00`.
   - `Night Warrior` window: `18:00–22:59`, `19:00–23:59` (default), or `20:00–23:59`.
7. **Cascading `Level Ten` Check (`O(1)`):** When newly earned achievement XP pushes `level >= 10` during `evaluateAchievements`, `dev_level_ten` triggers in `O(1)` immediately within the same pass without rescanning workout history (`Achievements.kt` line `1158`).
8. **Silent Migration on Upgrade:** Calling `evaluateAchievements(emitToasts = false, awardXp = false)` on startup (`App.kt`) catches up historical unlocks on pre-existing user profiles without flooding users with old unlock banners.
9. **Hidden Achievement Masking:** Until unlocked, `AchievementCategory.Hidden` items mask their title as `"Classified Milestone"` and mask requirements with `"Unlock requirements stay hidden until discovered through training."`.

---

## 3. Complete Achievement Catalog (All 50 Entries)

### A. Workout Milestones (9 Achievements)

| ID | Title | Rarity | XP | Verified Unlock Requirement |
|---|---|---|---:|---|
| `workout_first` | First Workout | Common | 25 | Complete and save your first verified workout session. |
| `workout_5` | Getting Started | Uncommon | 50 | Complete 5 verified workout sessions. |
| `workout_25` | Dedicated | Rare | 100 | Complete 25 verified workout sessions. |
| `workout_100` | Iron Discipline | Epic | 200 | Complete 100 verified workout sessions. |
| `workout_250` | Workout Addict | Legendary | 400 | Complete 250 verified workout sessions. |
| `workout_full_body` | Full Body Master | Rare | 100 | Train all 6 major muscle groups (Chest, Back, Shoulders, Arms, Legs, Core) with valid working sets. |
| `workout_perfect_week` | Perfect Week | Rare | 100 | Complete at least your configured weekly workout target (minimum 3 workouts) in a Monday–Sunday week. |
| `workout_early_bird` | Early Bird | Uncommon | 50 | Finish a valid workout or timed cardio session during your configured morning window. |
| `workout_night_warrior` | Night Warrior | Uncommon | 50 | Finish a valid workout or timed cardio session during your configured evening window. |

### B. Strength & Volume (7 Achievements)

| ID | Title | Rarity | XP | Verified Unlock Requirement |
|---|---|---|---:|---|
| `strength_first_rep` | First Rep | Common | 25 | Log and save your first valid strength working set. |
| `strength_overload` | Progressive Overload | Uncommon | 50 | Beat a previous saved performance (higher load, more reps at equal+ load, or higher estimated 1RM). |
| `strength_personal_record` | Personal Record | Rare | 100 | Set your first verified all-time strength personal record over an earlier saved baseline. |
| `strength_record_collector` | Record Collector | Rare | 120 | Establish working-set baseline records across 10 different strength exercises. |
| `strength_consistency` | Consistency | Rare | 100 | Improve your strength output across at least 3 distinct saved training sessions. |
| `strength_heavy_lifter` | Heavy Lifter | Epic | 200 | Complete a valid working set meeting or exceeding your configured Heavy Lifter load milestone (default 100 kg). |
| `strength_volume_king` | Volume King | Legendary | 400 | Reach 150,000 kg cumulative valid working-set volume across saved workouts. |

### C. Consistency & Streaks (8 Achievements)

| ID | Title | Rarity | XP | Verified Unlock Requirement |
|---|---|---|---:|---|
| `consistency_streak_3` | 3-Day Streak | Common | 30 | Record saved training sessions on 3 consecutive local calendar days. |
| `consistency_streak_7` | 7-Day Streak | Uncommon | 60 | Record saved training sessions on 7 consecutive local calendar days. |
| `consistency_streak_14` | 14-Day Streak | Rare | 120 | Record saved training sessions on 14 consecutive local calendar days. |
| `consistency_streak_30` | 30-Day Streak | Epic | 220 | Record saved training sessions on 30 consecutive local calendar days. |
| `consistency_streak_60` | 60-Day Streak | Epic | 320 | Record saved training sessions on 60 consecutive local calendar days. |
| `consistency_streak_100` | 100-Day Streak | Legendary | 500 | Record saved training sessions on 100 consecutive local calendar days. |
| `consistency_comeback` | Comeback | Rare | 100 | Return and log a valid workout or activity after a break of 7 or more days. |
| `consistency_no_excuses` | No Excuses | Rare | 100 | Complete every planned training session in a Monday–Sunday week (minimum 3 scheduled, zero skipped). |

### D. Exercise-Specific & Cardio Mastery (12 Achievements)

| ID | Title | Rarity | XP | Verified Unlock Requirement |
|---|---|---|---:|---|
| `exercise_pushup_beginner` | Push-up Beginner | Common | 25 | Accumulate 50 valid working repetitions across push-up variations. |
| `exercise_pushup_specialist` | Push-up Specialist | Rare | 100 | Accumulate 500 valid working repetitions across push-up variations. |
| `exercise_squat_master` | Squat Master | Rare | 100 | Accumulate 300 valid working repetitions across squat variations. |
| `exercise_pullup_progress` | Pull-up Progress | Rare | 100 | Accumulate 100 valid working repetitions across pull-up and chin-up variations. |
| `exercise_core_crusher` | Core Crusher | Uncommon | 60 | Log 50 valid working sets on Core exercises. |
| `exercise_leg_champion` | Leg Day Champion | Uncommon | 60 | Complete 10 saved workouts featuring at least 3 valid working Legs sets each. |
| `exercise_upper_specialist` | Upper Body Specialist | Uncommon | 60 | Log 50 valid working sets targeting Chest, Back, Shoulders, or Arms. |
| `exercise_cardio_explorer` | Cardio Explorer | Uncommon | 60 | Log 3 distinct cardio or outdoor activity types (at least 2 minutes each). |
| `exercise_first_move` | On the Move | Common | 25 | Save your first valid outdoor or cardio activity session. |
| `exercise_runner_start` | Runner's Start | Common | 25 | Complete and save your first Running or Jogging session. |
| `exercise_two_wheels` | Two Wheels | Common | 25 | Complete and save your first Cycling or Indoor cycling session. |
| `exercise_going_places` | Going Places | Rare | 125 | Cover 300 cumulative kilometres across saved outdoor and cardio activities. |

### E. Personal Development (9 Achievements)

| ID | Title | Rarity | XP | Verified Unlock Requirement |
|---|---|---|---:|---|
| `dev_journey_started` | Fitness Journey Started | Common | 25 | Complete initial onboarding setup and personalize your training plan. |
| `dev_first_custom` | First Custom Workout | Common | 30 | Create and save your first custom workout routine. |
| `dev_routine_creator` | Routine Creator | Uncommon | 60 | Build and save 3 custom workout routines. |
| `dev_exercise_explorer` | Exercise Explorer | Uncommon | 60 | Log valid completed sets across 15 different exercises. |
| `dev_goal_achiever` | Goal Achiever | Rare | 100 | Meet your configured weekly workouts, minutes, or distance target in a week with saved sessions. |
| `dev_consistent_improver` | Consistent Improver | Rare | 100 | Achieve 5 verified progressive overload or PR improvements across your saved sessions. |
| `dev_recovery_matters` | Recovery Matters | Uncommon | 50 | Schedule at least one intentional Rest day in Planner and complete 3 warm-up sets or a 5-minute Yoga session. |
| `dev_level_ten` | Level Ten | Rare | 150 | Reach Companion Level 10 through consistent training and unlocked milestones. |
| `dev_fresh_fit` | Fresh Fit | Uncommon | 50 | Unlock 5 cosmetic pieces in The TAMO Edit using earned coins. |

### F. Hidden Secrets (5 Achievements)

| ID | Title | Rarity | XP | True Unlock Condition (Concealed Until Unlocked) |
|---|---|---|---:|---|
| `hidden_midnight` | Midnight Grinder | Rare | 125 | Complete a legitimate workout or timed activity between `00:00` and `04:29` local time. |
| `hidden_weekend` | Weekend Warrior | Uncommon | 75 | Complete valid saved training sessions on both Saturday and Sunday of the same calendar week. |
| `hidden_marathon` | Marathon Session | Epic | 200 | Complete and save a single valid workout or activity lasting 75 minutes or longer. |
| `hidden_double_duty` | Double Duty | Epic | 250 | Complete both a strength workout (3+ working sets) and a 10+ minute cardio activity on the same day. |
| `hidden_dawn_bringer` | Dawn Bringer | Rare | 125 | Defeat Bakunawa in Bukang-Liwayway after logging real training sessions in TAMO. |

---

## 4. Storage Serialization (`TAMO1:`) & UI Integration

- **Persistence Format:** [`TrainingStorage.kt`](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/shared/src/commonMain/kotlin/com/example/tamo/ui/TrainingStorage.kt) persists:
  - `achUnlock` rows (`id`, `unlockedTimestampMs`, `xpAwarded`, `triggerSourceId`)
  - `achHistory` rows (chronological unlock audit entries)
  - `achPrefs` (`heavyLifterTargetKg`, `earlyBirdStartHour`, `earlyBirdEndHour`, `nightWarriorStartHour`, `nightWarriorEndHour`)
- **UI Touchpoints Verified Live:**
  1. **Home Dashboard (`Route.Home`):** `01 Milestones` preview card displaying `unlocked / 50 (%)`, latest unlock XP badge, and next incomplete goal progress bar (`VIEW ALL` -> `Route.Achievements`).
  2. **Achievements Hub (`Route.Achievements`):** Obsidian hero card with overall completion percentage, `+XP` earned, current streak, best streak, verified sessions count; `All` / `Unlocked` / `Locked` / `History` view modes; scrollable Category chip strip (`All`, `Workout`, `Strength`, `Streak`, `Exercises`, `Growth`, `Hidden`); 2-column rarity-accented grid with concealed `Classified Milestone` cards for locked Hidden items.
  3. **Achievement Detail (`Route.Achievement`):** Celebrating personalized 2D Avatar, rarity particle ring for Rare/Epic/Legendary/Hidden tiers, unlock timestamp, progress bar, contextual CTA, and Shareable Flex Card integration (`Share achievement`).
  4. **Real-Time Unlock Banner (`PrototypeHost.kt`):** Non-blocking top overlay toast (`ACHIEVEMENT UNLOCKED · <RARITY>`, title, `+XP`), 3.4s auto-dismiss, tap-to-inspect detail navigation.
