package com.example.tamo.ui

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class AchievementCategory(val id: String, val label: String, val shortLabel: String) {
    Workout("workout", "Workout", "Workout"),
    Strength("strength", "Strength", "Strength"),
    Endurance("endurance", "Endurance", "Endurance"),
    Hiking("hiking", "Hiking", "Hiking"),
    Walking("walking", "Walking", "Walking"),
    Jogging("jogging", "Jogging", "Jogging"),
    Consistency("consistency", "Consistency", "Streak"),
    ExerciseSpecific("exercise", "Exercise Mastery", "Exercises"),
    PersonalRecords("records", "Personal Records", "Records"),
    PersonalDevelopment("development", "Personal Growth", "Growth"),
    Hidden("hidden", "Hidden Secrets", "Hidden")
}

enum class AchievementRarity(val label: String, val defaultXp: Int, val colorHex: Long) {
    Common("Common", 25, 0xFF9E9EA6),
    Uncommon("Uncommon", 50, 0xFF34D399),
    Rare("Rare", 100, 0xFF38BDF8),
    Epic("Epic", 200, 0xFFA855F7),
    Legendary("Legendary", 400, 0xFFF59E0B);

    val accentColor: Color get() = Color(colorHex)
}

data class AchievementDefinition(
    val id: String,
    val title: String,
    val description: String,
    val category: AchievementCategory,
    val rarity: AchievementRarity,
    val xpReward: Int = rarity.defaultXp,
    val targetValue: Int = 1,
    val unitLabel: String = "",
    val icon: String = "award",
    val hiddenHint: String = "Train consistently across routines, times, and activities to uncover this secret.",
    val legacyBadgeName: String? = null
) {
    val isHidden: Boolean get() = category == AchievementCategory.Hidden
}

data class AchievementUnlock(
    val achievementId: String,
    val unlockedAtMs: Long,
    val xpAwarded: Int,
    val sourceId: String = ""
)

data class AchievementHistoryEntry(
    val achievementId: String,
    val title: String,
    val rarity: AchievementRarity,
    val xpAwarded: Int,
    val unlockedAtMs: Long
)

data class AchievementSnapshot(
    val definition: AchievementDefinition,
    val unlocked: Boolean,
    val unlockedAtMs: Long?,
    val currentValue: Int,
    val targetValue: Int,
    val progress: Float,
    val progressText: String
) {
    val displayTitle: String
        get() = if (definition.isHidden && !unlocked) "Secret Milestone" else definition.title

    val displayDescription: String
        get() = if (definition.isHidden && !unlocked) definition.hiddenHint else definition.description

    val displayIcon: String
        get() = if (definition.isHidden && !unlocked) "secret" else definition.icon
}

data class AchievementComputedMetrics(
    val validWorkoutCount: Int,
    val validActivityCount: Int,
    val validRunningCount: Int,
    val validCyclingCount: Int,
    val distinctMajorMusclesCount: Int,
    val perfectWeekMetCount: Int,
    val earlyBirdCount: Int,
    val nightWarriorCount: Int,
    val validStrengthWorkingSets: Int,
    val progressionImprovementCount: Int,
    val sessionsWithImprovementCount: Int,
    val personalRecordEventsCount: Int,
    val distinctRecordExercisesCount: Int,
    val bestWorkingLoadKg: Double,
    val heavyLifterTargetKg: Double,
    val totalVolumeKg: Double,
    val currentStreakDays: Int,
    val bestStreakDays: Int,
    val maxGapDays: Int,
    val noExcusesWeekCount: Int,
    val pushupReps: Int,
    val squatReps: Int,
    val pullupReps: Int,
    val coreSets: Int,
    val legDayWorkouts: Int,
    val upperBodySets: Int,
    val distinctCardioTypesCount: Int,
    val totalDistanceKm: Double,
    val onboardingDone: Boolean,
    val customRoutineCount: Int,
    val distinctExercisesLoggedCount: Int,
    val goalAchievedCount: Int,
    val recoveryMattersMet: Int,
    val level: Int,
    val ownedCosmeticsCount: Int,
    val midnightCount: Int,
    val weekendWarriorCount: Int,
    val marathonSessionCount: Int,
    val maxValidSessionMinutes: Int,
    val doubleDutyDayCount: Int,
    val dawnBringerCount: Int,
    val validWalkingCount: Int = 0,
    val bestSingleWalkKm: Double = 0.0,
    val bestSingleJogKm: Double = 0.0,
    val walkAndJogKm: Double = 0.0,
    val maxCardioMinutes: Int = 0,
    val validHikingCount: Int = 0,
    val hikingTotalElevationGainM: Double = 0.0,
    val hikingMaxAltitudeM: Double = 0.0,
    val hikingBestSingleKm: Double = 0.0
)

val AchievementCatalog: List<AchievementDefinition> = listOf(
    // A. Workout Achievements
    AchievementDefinition(
        id = "workout_first",
        title = "First Workout",
        description = "Complete and save your first verified workout session.",
        category = AchievementCategory.Workout,
        rarity = AchievementRarity.Common,
        xpReward = 25,
        targetValue = 1,
        unitLabel = "workout",
        icon = "train",
        legacyBadgeName = "First lift"
    ),
    AchievementDefinition(
        id = "workout_5",
        title = "Getting Started",
        description = "Complete 5 verified workout sessions.",
        category = AchievementCategory.Workout,
        rarity = AchievementRarity.Uncommon,
        xpReward = 50,
        targetValue = 5,
        unitLabel = "workouts",
        icon = "train"
    ),
    AchievementDefinition(
        id = "workout_25",
        title = "Dedicated",
        description = "Complete 25 verified workout sessions.",
        category = AchievementCategory.Workout,
        rarity = AchievementRarity.Rare,
        xpReward = 100,
        targetValue = 25,
        unitLabel = "workouts",
        icon = "award"
    ),
    AchievementDefinition(
        id = "workout_100",
        title = "Iron Discipline",
        description = "Complete 100 verified workout sessions.",
        category = AchievementCategory.Workout,
        rarity = AchievementRarity.Epic,
        xpReward = 200,
        targetValue = 100,
        unitLabel = "workouts",
        icon = "trophy"
    ),
    AchievementDefinition(
        id = "workout_250",
        title = "Workout Addict",
        description = "Complete 250 verified workout sessions.",
        category = AchievementCategory.Workout,
        rarity = AchievementRarity.Legendary,
        xpReward = 400,
        targetValue = 250,
        unitLabel = "workouts",
        icon = "trophy"
    ),
    AchievementDefinition(
        id = "workout_full_body",
        title = "Full Body Master",
        description = "Train all 6 major muscle groups (Chest, Back, Shoulders, Arms, Legs, Core) with valid working sets.",
        category = AchievementCategory.Workout,
        rarity = AchievementRarity.Rare,
        xpReward = 100,
        targetValue = 6,
        unitLabel = "muscles",
        icon = "you"
    ),
    AchievementDefinition(
        id = "workout_perfect_week",
        title = "Perfect Week",
        description = "Complete at least your configured weekly workout target (minimum 3 workouts) in a Monday–Sunday week.",
        category = AchievementCategory.Workout,
        rarity = AchievementRarity.Rare,
        xpReward = 100,
        targetValue = 1,
        unitLabel = "week",
        icon = "target"
    ),
    AchievementDefinition(
        id = "workout_early_bird",
        title = "Early Bird",
        description = "Finish a valid workout or timed cardio session during your configured morning window.",
        category = AchievementCategory.Workout,
        rarity = AchievementRarity.Uncommon,
        xpReward = 50,
        targetValue = 1,
        unitLabel = "morning session",
        icon = "clock"
    ),
    AchievementDefinition(
        id = "workout_night_warrior",
        title = "Night Warrior",
        description = "Finish a valid workout or timed cardio session during your configured evening window.",
        category = AchievementCategory.Workout,
        rarity = AchievementRarity.Uncommon,
        xpReward = 50,
        targetValue = 1,
        unitLabel = "evening session",
        icon = "clock"
    ),

    // B. Strength Achievements
    AchievementDefinition(
        id = "strength_first_rep",
        title = "First Rep",
        description = "Log and save your first valid strength working set.",
        category = AchievementCategory.Strength,
        rarity = AchievementRarity.Common,
        xpReward = 25,
        targetValue = 1,
        unitLabel = "set",
        icon = "weight"
    ),
    AchievementDefinition(
        id = "strength_overload",
        title = "Progressive Overload",
        description = "Beat a previous saved performance (higher load, more reps at equal+ load, or higher estimated 1RM).",
        category = AchievementCategory.Strength,
        rarity = AchievementRarity.Uncommon,
        xpReward = 50,
        targetValue = 1,
        unitLabel = "improvement",
        icon = "bolt"
    ),
    AchievementDefinition(
        id = "strength_personal_record",
        title = "Personal Record",
        description = "Set your first verified all-time strength personal record over an earlier saved baseline.",
        category = AchievementCategory.PersonalRecords,
        rarity = AchievementRarity.Rare,
        xpReward = 100,
        targetValue = 1,
        unitLabel = "PR",
        icon = "award"
    ),
    AchievementDefinition(
        id = "records_five",
        title = "Record Breaker",
        description = "Log 5 verified progressive overload or personal record improvements across sessions.",
        category = AchievementCategory.PersonalRecords,
        rarity = AchievementRarity.Rare,
        xpReward = 120,
        targetValue = 5,
        unitLabel = "PRs",
        icon = "trophy"
    ),
    AchievementDefinition(
        id = "walking_first",
        title = "First Walk",
        description = "Complete your first Walking activity with recorded distance or GPS route.",
        category = AchievementCategory.Walking,
        rarity = AchievementRarity.Common,
        xpReward = 25,
        targetValue = 1,
        unitLabel = "walk",
        icon = "move"
    ),
    AchievementDefinition(
        id = "walking_5k",
        title = "5K Walker",
        description = "Complete a single Walking session covering at least 5 kilometres.",
        category = AchievementCategory.Walking,
        rarity = AchievementRarity.Uncommon,
        xpReward = 60,
        targetValue = 5,
        unitLabel = "km",
        icon = "move"
    ),
    AchievementDefinition(
        id = "jogging_1k",
        title = "First 1K Jog",
        description = "Complete a Jogging activity covering at least 1 kilometre.",
        category = AchievementCategory.Jogging,
        rarity = AchievementRarity.Common,
        xpReward = 25,
        targetValue = 1,
        unitLabel = "km",
        icon = "route"
    ),
    AchievementDefinition(
        id = "jogging_10k_total",
        title = "10K Strider",
        description = "Accumulate 10 total kilometres across Walking, Jogging, and Running.",
        category = AchievementCategory.Jogging,
        rarity = AchievementRarity.Uncommon,
        xpReward = 60,
        targetValue = 10,
        unitLabel = "km",
        icon = "route"
    ),
    AchievementDefinition(
        id = "endurance_hour",
        title = "Hour of Endurance",
        description = "Complete a single outdoor or cardio session lasting 60 minutes or more.",
        category = AchievementCategory.Endurance,
        rarity = AchievementRarity.Rare,
        xpReward = 110,
        targetValue = 60,
        unitLabel = "min",
        icon = "clock"
    ),
    AchievementDefinition(
        id = "strength_record_collector",
        title = "Record Collector",
        description = "Establish working-set baseline records across 10 different strength exercises.",
        category = AchievementCategory.Strength,
        rarity = AchievementRarity.Rare,
        xpReward = 120,
        targetValue = 10,
        unitLabel = "records",
        icon = "award",
        legacyBadgeName = "New record"
    ),
    AchievementDefinition(
        id = "strength_consistency",
        title = "Consistency",
        description = "Improve your strength output across at least 3 distinct saved training sessions.",
        category = AchievementCategory.Strength,
        rarity = AchievementRarity.Rare,
        xpReward = 100,
        targetValue = 3,
        unitLabel = "sessions",
        icon = "stats"
    ),
    AchievementDefinition(
        id = "strength_heavy_lifter",
        title = "Heavy Lifter",
        description = "Complete a valid working set meeting or exceeding your configured Heavy Lifter load milestone.",
        category = AchievementCategory.Strength,
        rarity = AchievementRarity.Epic,
        xpReward = 200,
        targetValue = 100,
        unitLabel = "kg",
        icon = "trophy"
    ),
    AchievementDefinition(
        id = "strength_volume_king",
        title = "Volume King",
        description = "Reach 150,000 kg cumulative valid working-set volume across saved workouts.",
        category = AchievementCategory.Strength,
        rarity = AchievementRarity.Legendary,
        xpReward = 400,
        targetValue = 150000,
        unitLabel = "kg",
        icon = "weight",
        legacyBadgeName = "Heavy duty"
    ),

    // C. Consistency Achievements
    AchievementDefinition(
        id = "consistency_streak_3",
        title = "3-Day Streak",
        description = "Record saved training sessions on 3 consecutive local calendar days.",
        category = AchievementCategory.Consistency,
        rarity = AchievementRarity.Common,
        xpReward = 30,
        targetValue = 3,
        unitLabel = "days",
        icon = "flame"
    ),
    AchievementDefinition(
        id = "consistency_streak_7",
        title = "7-Day Streak",
        description = "Record saved training sessions on 7 consecutive local calendar days.",
        category = AchievementCategory.Consistency,
        rarity = AchievementRarity.Uncommon,
        xpReward = 60,
        targetValue = 7,
        unitLabel = "days",
        icon = "flame"
    ),
    AchievementDefinition(
        id = "consistency_streak_14",
        title = "14-Day Streak",
        description = "Record saved training sessions on 14 consecutive local calendar days.",
        category = AchievementCategory.Consistency,
        rarity = AchievementRarity.Rare,
        xpReward = 120,
        targetValue = 14,
        unitLabel = "days",
        icon = "flame"
    ),
    AchievementDefinition(
        id = "consistency_streak_30",
        title = "30-Day Streak",
        description = "Record saved training sessions on 30 consecutive local calendar days.",
        category = AchievementCategory.Consistency,
        rarity = AchievementRarity.Epic,
        xpReward = 220,
        targetValue = 30,
        unitLabel = "days",
        icon = "flame"
    ),
    AchievementDefinition(
        id = "consistency_streak_60",
        title = "60-Day Streak",
        description = "Record saved training sessions on 60 consecutive local calendar days.",
        category = AchievementCategory.Consistency,
        rarity = AchievementRarity.Epic,
        xpReward = 320,
        targetValue = 60,
        unitLabel = "days",
        icon = "trophy"
    ),
    AchievementDefinition(
        id = "consistency_streak_100",
        title = "100-Day Streak",
        description = "Record saved training sessions on 100 consecutive local calendar days.",
        category = AchievementCategory.Consistency,
        rarity = AchievementRarity.Legendary,
        xpReward = 500,
        targetValue = 100,
        unitLabel = "days",
        icon = "trophy"
    ),
    AchievementDefinition(
        id = "consistency_comeback",
        title = "Comeback",
        description = "Return and log a valid workout or activity after a break of 7 or more days.",
        category = AchievementCategory.Consistency,
        rarity = AchievementRarity.Rare,
        xpReward = 100,
        targetValue = 7,
        unitLabel = "days break",
        icon = "bolt"
    ),
    AchievementDefinition(
        id = "consistency_no_excuses",
        title = "No Excuses",
        description = "Complete every planned training session in a Monday–Sunday week (minimum 3 scheduled, zero skipped).",
        category = AchievementCategory.Consistency,
        rarity = AchievementRarity.Rare,
        xpReward = 100,
        targetValue = 1,
        unitLabel = "week",
        icon = "calendar"
    ),

    // D. Exercise-Specific Achievements
    AchievementDefinition(
        id = "exercise_pushup_beginner",
        title = "Push-up Beginner",
        description = "Accumulate 50 valid working repetitions across push-up variations.",
        category = AchievementCategory.ExerciseSpecific,
        rarity = AchievementRarity.Common,
        xpReward = 25,
        targetValue = 50,
        unitLabel = "reps",
        icon = "train"
    ),
    AchievementDefinition(
        id = "exercise_pushup_specialist",
        title = "Push-up Specialist",
        description = "Accumulate 500 valid working repetitions across push-up variations.",
        category = AchievementCategory.ExerciseSpecific,
        rarity = AchievementRarity.Rare,
        xpReward = 100,
        targetValue = 500,
        unitLabel = "reps",
        icon = "trophy"
    ),
    AchievementDefinition(
        id = "exercise_squat_master",
        title = "Squat Master",
        description = "Accumulate 300 valid working repetitions across squat variations.",
        category = AchievementCategory.ExerciseSpecific,
        rarity = AchievementRarity.Rare,
        xpReward = 100,
        targetValue = 300,
        unitLabel = "reps",
        icon = "trophy"
    ),
    AchievementDefinition(
        id = "exercise_pullup_progress",
        title = "Pull-up Progress",
        description = "Accumulate 100 valid working repetitions across pull-up and chin-up variations.",
        category = AchievementCategory.ExerciseSpecific,
        rarity = AchievementRarity.Rare,
        xpReward = 100,
        targetValue = 100,
        unitLabel = "reps",
        icon = "award"
    ),
    AchievementDefinition(
        id = "exercise_core_crusher",
        title = "Core Crusher",
        description = "Log 50 valid working sets on Core exercises.",
        category = AchievementCategory.ExerciseSpecific,
        rarity = AchievementRarity.Uncommon,
        xpReward = 60,
        targetValue = 50,
        unitLabel = "sets",
        icon = "bolt"
    ),
    AchievementDefinition(
        id = "exercise_leg_champion",
        title = "Leg Day Champion",
        description = "Complete 10 saved workouts featuring at least 3 valid working Legs sets each.",
        category = AchievementCategory.ExerciseSpecific,
        rarity = AchievementRarity.Uncommon,
        xpReward = 60,
        targetValue = 10,
        unitLabel = "leg workouts",
        icon = "train"
    ),
    AchievementDefinition(
        id = "exercise_upper_specialist",
        title = "Upper Body Specialist",
        description = "Log 50 valid working sets targeting Chest, Back, Shoulders, or Arms.",
        category = AchievementCategory.ExerciseSpecific,
        rarity = AchievementRarity.Uncommon,
        xpReward = 60,
        targetValue = 50,
        unitLabel = "sets",
        icon = "weight"
    ),
    AchievementDefinition(
        id = "exercise_cardio_explorer",
        title = "Cardio Explorer",
        description = "Log 3 distinct cardio or outdoor activity types (at least 2 minutes each).",
        category = AchievementCategory.ExerciseSpecific,
        rarity = AchievementRarity.Uncommon,
        xpReward = 60,
        targetValue = 3,
        unitLabel = "types",
        icon = "route"
    ),
    AchievementDefinition(
        id = "exercise_first_move",
        title = "On the Move",
        description = "Save your first valid outdoor or cardio activity session.",
        category = AchievementCategory.ExerciseSpecific,
        rarity = AchievementRarity.Common,
        xpReward = 25,
        targetValue = 1,
        unitLabel = "activity",
        icon = "move",
        legacyBadgeName = "On the move"
    ),
    AchievementDefinition(
        id = "exercise_runner_start",
        title = "Runner's Start",
        description = "Complete and save your first Running or Jogging session.",
        category = AchievementCategory.ExerciseSpecific,
        rarity = AchievementRarity.Common,
        xpReward = 25,
        targetValue = 1,
        unitLabel = "run",
        icon = "route",
        legacyBadgeName = "Runner's start"
    ),
    AchievementDefinition(
        id = "exercise_two_wheels",
        title = "Two Wheels",
        description = "Complete and save your first Cycling or Indoor cycling session.",
        category = AchievementCategory.ExerciseSpecific,
        rarity = AchievementRarity.Common,
        xpReward = 25,
        targetValue = 1,
        unitLabel = "ride",
        icon = "cycle",
        legacyBadgeName = "Two wheels"
    ),
    AchievementDefinition(
        id = "exercise_going_places",
        title = "Going Places",
        description = "Cover 300 cumulative kilometres across saved outdoor and cardio activities.",
        category = AchievementCategory.ExerciseSpecific,
        rarity = AchievementRarity.Rare,
        xpReward = 125,
        targetValue = 300,
        unitLabel = "km",
        icon = "map",
        legacyBadgeName = "Going places"
    ),

    // E. Personal Development Achievements
    AchievementDefinition(
        id = "dev_journey_started",
        title = "Fitness Journey Started",
        description = "Complete initial onboarding setup and personalize your training plan.",
        category = AchievementCategory.PersonalDevelopment,
        rarity = AchievementRarity.Common,
        xpReward = 25,
        targetValue = 1,
        unitLabel = "setup",
        icon = "profile"
    ),
    AchievementDefinition(
        id = "dev_first_custom",
        title = "First Custom Workout",
        description = "Create and save your first custom workout routine.",
        category = AchievementCategory.PersonalDevelopment,
        rarity = AchievementRarity.Common,
        xpReward = 30,
        targetValue = 1,
        unitLabel = "routine",
        icon = "clipboard"
    ),
    AchievementDefinition(
        id = "dev_routine_creator",
        title = "Routine Creator",
        description = "Build and save 3 custom workout routines.",
        category = AchievementCategory.PersonalDevelopment,
        rarity = AchievementRarity.Uncommon,
        xpReward = 60,
        targetValue = 3,
        unitLabel = "routines",
        icon = "clipboard"
    ),
    AchievementDefinition(
        id = "dev_exercise_explorer",
        title = "Exercise Explorer",
        description = "Log valid completed sets across 15 different exercises.",
        category = AchievementCategory.PersonalDevelopment,
        rarity = AchievementRarity.Uncommon,
        xpReward = 60,
        targetValue = 15,
        unitLabel = "exercises",
        icon = "stats"
    ),
    AchievementDefinition(
        id = "dev_goal_achiever",
        title = "Goal Achiever",
        description = "Meet your configured weekly workouts, minutes, or distance target in a week with saved sessions.",
        category = AchievementCategory.PersonalDevelopment,
        rarity = AchievementRarity.Rare,
        xpReward = 100,
        targetValue = 1,
        unitLabel = "goal",
        icon = "target"
    ),
    AchievementDefinition(
        id = "dev_consistent_improver",
        title = "Consistent Improver",
        description = "Achieve 5 verified progressive overload or PR improvements across your saved sessions.",
        category = AchievementCategory.PersonalDevelopment,
        rarity = AchievementRarity.Rare,
        xpReward = 100,
        targetValue = 5,
        unitLabel = "improvements",
        icon = "bolt"
    ),
    AchievementDefinition(
        id = "dev_recovery_matters",
        title = "Recovery Matters",
        description = "Schedule at least one intentional Rest day in Planner and complete 3 warm-up sets or a 5-minute Yoga session.",
        category = AchievementCategory.PersonalDevelopment,
        rarity = AchievementRarity.Uncommon,
        xpReward = 50,
        targetValue = 1,
        unitLabel = "plan & prep",
        icon = "heart"
    ),
    AchievementDefinition(
        id = "dev_level_ten",
        title = "Level Ten",
        description = "Reach Companion Level 10 through consistent training and unlocked milestones.",
        category = AchievementCategory.PersonalDevelopment,
        rarity = AchievementRarity.Rare,
        xpReward = 150,
        targetValue = 10,
        unitLabel = "level",
        icon = "level",
        legacyBadgeName = "Level ten"
    ),
    AchievementDefinition(
        id = "dev_fresh_fit",
        title = "Fresh Fit",
        description = "Unlock 5 cosmetic pieces in The TAMO Edit using earned coins.",
        category = AchievementCategory.PersonalDevelopment,
        rarity = AchievementRarity.Uncommon,
        xpReward = 50,
        targetValue = 5,
        unitLabel = "pieces",
        icon = "shirt",
        legacyBadgeName = "Fresh fit"
    ),

    // F. Hidden (Secret) Achievements
    AchievementDefinition(
        id = "hidden_midnight",
        title = "Midnight Grinder",
        description = "Complete a legitimate workout or timed activity between 00:00 and 04:29 local time.",
        category = AchievementCategory.Hidden,
        rarity = AchievementRarity.Rare,
        xpReward = 125,
        targetValue = 1,
        unitLabel = "late-night session",
        icon = "clock",
        hiddenHint = "Some athletes train while the rest of the city sleeps."
    ),
    AchievementDefinition(
        id = "hidden_weekend",
        title = "Weekend Warrior",
        description = "Complete valid saved training sessions on both Saturday and Sunday of the same calendar week.",
        category = AchievementCategory.Hidden,
        rarity = AchievementRarity.Uncommon,
        xpReward = 75,
        targetValue = 1,
        unitLabel = "weekend",
        icon = "flame",
        hiddenHint = "Show up across both days of the weekend."
    ),
    AchievementDefinition(
        id = "hidden_marathon",
        title = "Marathon Session",
        description = "Complete and save a single valid workout or activity lasting 75 minutes or longer.",
        category = AchievementCategory.Hidden,
        rarity = AchievementRarity.Epic,
        xpReward = 200,
        targetValue = 75,
        unitLabel = "min session",
        icon = "trophy",
        hiddenHint = "One unbroken endurance or marathon training block."
    ),
    AchievementDefinition(
        id = "hidden_double_duty",
        title = "Double Duty",
        description = "Complete both a strength workout (3+ working sets) and a 10+ minute cardio activity on the same day.",
        category = AchievementCategory.Hidden,
        rarity = AchievementRarity.Epic,
        xpReward = 250,
        targetValue = 1,
        unitLabel = "hybrid day",
        icon = "bolt",
        hiddenHint = "Combine iron and cardio before midnight."
    ),
    AchievementDefinition(
        id = "hidden_dawn_bringer",
        title = "Dawn Bringer",
        description = "Defeat Bakunawa in Bukang-Liwayway after logging real training sessions in TAMO.",
        category = AchievementCategory.Hidden,
        rarity = AchievementRarity.Rare,
        xpReward = 125,
        targetValue = 1,
        unitLabel = "dawn victory",
        icon = "play",
        hiddenHint = "Carry your Companion's strength until 05:00 in the Folklore survival hunt."
    ),
    // K. Hiking & Elevation Achievements
    AchievementDefinition(
        id = "hiking_first",
        title = "First Hike",
        description = "Complete your first recorded outdoor hike.",
        category = AchievementCategory.Hiking,
        rarity = AchievementRarity.Common,
        xpReward = 25,
        targetValue = 1,
        unitLabel = "hike",
        icon = "move"
    ),
    AchievementDefinition(
        id = "hiking_ele_100",
        title = "First 100 m Elevation Gain",
        description = "Climb 100 m of cumulative verified elevation gain across recorded hikes.",
        category = AchievementCategory.Hiking,
        rarity = AchievementRarity.Uncommon,
        xpReward = 50,
        targetValue = 100,
        unitLabel = "m",
        icon = "route"
    ),
    AchievementDefinition(
        id = "hiking_ele_500",
        title = "500 m Climber",
        description = "Accumulate 500 m of elevation gain across your hiking logs.",
        category = AchievementCategory.Hiking,
        rarity = AchievementRarity.Rare,
        xpReward = 100,
        targetValue = 500,
        unitLabel = "m",
        icon = "route"
    ),
    AchievementDefinition(
        id = "hiking_ele_1000",
        title = "1,000 m Climber",
        description = "Accumulate 1,000 m of vertical climbing on trails and peaks.",
        category = AchievementCategory.Hiking,
        rarity = AchievementRarity.Epic,
        xpReward = 200,
        targetValue = 1000,
        unitLabel = "m",
        icon = "award"
    ),
    AchievementDefinition(
        id = "hiking_5k",
        title = "5 km Hiker",
        description = "Finish a single recorded hike of at least 5 km.",
        category = AchievementCategory.Hiking,
        rarity = AchievementRarity.Uncommon,
        xpReward = 50,
        targetValue = 5,
        unitLabel = "km",
        icon = "map"
    ),
    AchievementDefinition(
        id = "hiking_10k",
        title = "10 km Hiker",
        description = "Complete a single recorded trail hike of at least 10 km.",
        category = AchievementCategory.Hiking,
        rarity = AchievementRarity.Rare,
        xpReward = 100,
        targetValue = 10,
        unitLabel = "km",
        icon = "map"
    ),
    AchievementDefinition(
        id = "hiking_mountain_explorer",
        title = "Mountain Explorer",
        description = "Complete 3+ hikes reaching above 1,000 m altitude or 2,500 m total elevation gain.",
        category = AchievementCategory.Hiking,
        rarity = AchievementRarity.Epic,
        xpReward = 200,
        targetValue = 2500,
        unitLabel = "m",
        icon = "map"
    ),
    AchievementDefinition(
        id = "hiking_elevation_master",
        title = "Elevation Master",
        description = "Accumulate 5,000 m of verified elevation gain across your hiking career.",
        category = AchievementCategory.Hiking,
        rarity = AchievementRarity.Legendary,
        xpReward = 400,
        targetValue = 5000,
        unitLabel = "m",
        icon = "award"
    )
)

fun findAchievement(idOrName: String): AchievementDefinition? =
    AchievementCatalog.firstOrNull {
        it.id == idOrName ||
            it.title.equals(idOrName, ignoreCase = true) ||
            it.legacyBadgeName?.equals(idOrName, ignoreCase = true) == true
    }

private val PushupNames = setOf(
    "Push-up", "Incline push-up", "Knee push-up", "Wall push-up",
    "Decline push-up", "Diamond push-up", "Pike push-up"
)

private val SquatNames = setOf(
    "Barbell squat", "Bodyweight squat", "Goblet squat", "Dumbbell Bulgarian split squat",
    "Front squat", "Box squat", "Sumo goblet squat", "Bulgarian split squat",
    "Smith squat", "Sissy squat", "Jump squat"
)

private val PullupNames = setOf(
    "Pull-up", "Chin-up", "Neutral-grip pull-up", "Assisted pull-up",
    "Negative pull-up", "Jumping pull-up"
)

private fun majorMuscleBucket(ex: Exercise): String? = when {
    ex.purpose() != ExercisePurpose.Strength -> null
    ex.muscle in setOf("Chest", "Back", "Shoulders", "Arms", "Legs", "Core") -> ex.muscle
    else -> null
}

fun PrototypeState.computeAchievementMetrics(now: Long = epochMillis()): AchievementComputedMetrics {
    val exByName = exercises.associateBy { it.name }
    val dayCache = HashMap<Long, Pair<String, Int>>(savedWorkouts.size + savedActivities.size + 4)
    val weekCache = HashMap<String, String>(64)

    fun dayInfoFor(ts: Long): Pair<String, Int> = dayCache.getOrPut(ts) {
        val d = localDay(ts)
        d to dayNumber(d)
    }

    fun weekFor(dayStr: String): String = weekCache.getOrPut(dayStr) { weekStart(dayStr) }

    val validWorkouts = ArrayList<SavedWorkout>(savedWorkouts.size)
    val validWorkoutIds = HashSet<String>(savedWorkouts.size)

    var workingStrengthSets = 0
    var bestWorkingLoadKg = 0.0
    var pushupReps = 0
    var squatReps = 0
    var pullupReps = 0
    var coreSets = 0
    var legDayWorkouts = 0
    var upperBodySets = 0
    var warmupSetsCount = 0
    var totalVol = 0.0
    var maxValidDurationSec = 0
    val majorMusclesTrained = HashSet<String>(8)
    val distinctLoggedExercises = HashSet<String>(32)
    val recordExercises = HashSet<String>(32)
    val activeDayNums = HashSet<Int>(savedWorkouts.size + savedActivities.size + 4)
    val strongWorkoutDayNums = HashSet<Int>(savedWorkouts.size)
    val cardioLongDayNums = HashSet<Int>(savedActivities.size)

    val workoutsByWeekStart = HashMap<String, Int>(32)
    val minutesByWeekStart = HashMap<String, Long>(32)
    val kmByWeekStart = HashMap<String, Double>(32)
    val allActiveWeekdaysByWeek = HashMap<String, MutableSet<Int>>(32)

    val earlyStart = earlyBirdStartHour.coerceIn(0, 11)
    val earlyEnd = earlyBirdEndHour.coerceIn(earlyStart + 1, 13)
    val nightStart = nightWarriorStartHour.coerceIn(16, 23)
    val nightEnd = nightWarriorEndHour.coerceIn(nightStart, 23)

    var earlyBirdCount = 0
    var nightWarriorCount = 0
    var midnightCount = 0
    var marathonCount = 0

    fun classifyTimestamp(ts: Long, durationSec: Int) {
        if (durationSec >= 4500) marathonCount++
        if (ts < 946_684_800_000L || durationSec < 300) return
        val hm = localTime(ts)
        val colon = hm.indexOf(':')
        val hour = if (colon > 0) hm.take(colon).toIntOrNull() ?: return else return
        val minute = hm.substring(colon + 1).toIntOrNull() ?: 0
        if (hour in earlyStart until earlyEnd || (hour == earlyEnd && minute == 0)) earlyBirdCount++
        if (hour in nightStart..nightEnd) nightWarriorCount++
        if (hour in 0..3 || (hour == 4 && minute < 30)) midnightCount++
    }

    for (w in savedWorkouts) {
        var hasValid = false
        var legsSetsInWorkout = 0
        var strongWorkingInWorkout = 0
        for ((name, rows) in w.sets) {
            val ex = exByName[name]
            var exHadValid = false
            for (row in rows) {
                if (!row.done || !row.validFor(ex)) continue
                hasValid = true
                exHadValid = true
                if (row.kind == SetKind.WarmUp) {
                    warmupSetsCount++
                } else {
                    if (ex == null || ex.purpose() == ExercisePurpose.Strength) {
                        workingStrengthSets++
                        strongWorkingInWorkout++
                        if (ex != null) recordExercises.add(ex.name)
                        val repsVal = row.reps.toIntOrNull() ?: 0
                        val kgVal = row.kg.toDoubleOrNull() ?: 0.0
                        if (ex?.tracking()?.loaded() == true && kgVal > bestWorkingLoadKg) {
                            bestWorkingLoadKg = kgVal
                        }
                        if (ex != null) {
                            majorMuscleBucket(ex)?.let { majorMusclesTrained.add(it) }
                            when {
                                name in PushupNames || "push-up" in name.lowercase() -> pushupReps += repsVal
                                name in SquatNames || guideFor(name)?.movement == Movement.Squat -> squatReps += repsVal
                                name in PullupNames -> pullupReps += repsVal
                            }
                            if (ex.muscle == "Core") coreSets++
                            if (ex.muscle == "Legs") legsSetsInWorkout++
                            if (ex.muscle in setOf("Chest", "Back", "Shoulders", "Arms")) upperBodySets++
                        }
                    }
                }
            }
            if (exHadValid) distinctLoggedExercises.add(name)
        }
        if (!hasValid) continue
        validWorkouts.add(w)
        validWorkoutIds.add(w.id)
        totalVol += w.volumeKg
        if (w.duration > maxValidDurationSec) maxValidDurationSec = w.duration
        if (legsSetsInWorkout >= 3) legDayWorkouts++
        classifyTimestamp(w.timestamp, w.duration)

        if (w.timestamp > 0L) {
            val (dayStr, dNum) = dayInfoFor(w.timestamp)
            val ws = weekFor(dayStr)
            activeDayNums.add(dNum)
            if (strongWorkingInWorkout >= 3) strongWorkoutDayNums.add(dNum)
            workoutsByWeekStart[ws] = (workoutsByWeekStart[ws] ?: 0) + 1
            minutesByWeekStart[ws] = (minutesByWeekStart[ws] ?: 0L) + w.duration
            allActiveWeekdaysByWeek.getOrPut(ws) { HashSet(7) }.add(weekday(dayStr))
        }
    }

    var validActivityCount = 0
    var runningCount = 0
    var walkingCount = 0
    var cyclingCount = 0
    var hikingCount = 0
    var totalKm = 0.0
    var bestWalkKm = 0.0
    var bestJogKm = 0.0
    var bestHikeKm = 0.0
    var totalHikeElevationGainM = 0.0
    var maxHikeAltitudeM = 0.0
    var walkAndJogKm = 0.0
    var maxCardioDurationSec = 0
    var hasYoga5Min = false
    val cardioTypes2Min = HashSet<String>(8)

    for (a in savedActivities) {
        if (a.duration < 60) continue
        validActivityCount++
        validWorkoutIds.add(a.id)
        if (a.duration > maxValidDurationSec) maxValidDurationSec = a.duration
        if (a.duration > maxCardioDurationSec) maxCardioDurationSec = a.duration
        classifyTimestamp(a.timestamp, a.duration)

        if (a.duration >= 120) cardioTypes2Min.add(a.type)
        val km = a.routePoints.takeIf { it.size >= 2 }?.let { routeDistanceKm(it) } ?: (a.distanceKm() ?: 0.0)
        if (a.type == "Walking") {
            if (km >= 0.1 || a.routePoints.size >= 2) walkingCount++
            if (km > bestWalkKm) bestWalkKm = km
            walkAndJogKm += km
        }
        if (a.type == "Jogging") {
            if (km > bestJogKm) bestJogKm = km
        }
        if (a.type == "Hiking" && (km >= 0.1 || a.routePoints.size >= 2)) {
            hikingCount++
            if (km > bestHikeKm) bestHikeKm = km
            val hikeStats = computeHikeAnalytics(a)
            if (hikeStats.hasElevationData) {
                totalHikeElevationGainM += hikeStats.elevationGainM.coerceAtLeast(0.0)
                hikeStats.maxAltitudeM?.let { alt -> if (alt > maxHikeAltitudeM) maxHikeAltitudeM = alt }
            }
        }
        if (a.type == "Running" || a.type == "Jogging") {
            runningCount++
            walkAndJogKm += km
        }
        if (a.type == "Cycling" || a.type == "Indoor cycling") cyclingCount++
        if (a.type == "Yoga" && a.duration >= 300) hasYoga5Min = true
        totalKm += km

        if (a.timestamp > 0L) {
            val (dayStr, dNum) = dayInfoFor(a.timestamp)
            val ws = weekFor(dayStr)
            activeDayNums.add(dNum)
            if (a.duration >= 600) cardioLongDayNums.add(dNum)
            minutesByWeekStart[ws] = (minutesByWeekStart[ws] ?: 0L) + a.duration
            kmByWeekStart[ws] = (kmByWeekStart[ws] ?: 0.0) + km
            allActiveWeekdaysByWeek.getOrPut(ws) { HashSet(7) }.add(weekday(dayStr))
        }
    }

    // Streaks & max comeback gap in single sort pass over activeDayNums
    var curStreak = 0
    var bestStreak = 0
    var maxGap = 0
    if (activeDayNums.isNotEmpty()) {
        val sortedDays = activeDayNums.toIntArray().also { it.sort() }
        bestStreak = 1
        var run = 1
        for (i in 1 until sortedDays.size) {
            val diff = sortedDays[i] - sortedDays[i - 1]
            if (diff > maxGap) maxGap = diff
            if (diff == 1) {
                run++
                if (run > bestStreak) bestStreak = run
            } else {
                run = 1
            }
        }
        val todayNum = dayNumber(localDay())
        val lastNum = sortedDays[sortedDays.lastIndex]
        if (lastNum == todayNum || lastNum == todayNum - 1) {
            curStreak = 1
            var idx = sortedDays.lastIndex
            while (idx > 0 && sortedDays[idx] - sortedDays[idx - 1] == 1) {
                curStreak++
                idx--
            }
        }
    }

    // Overload & PR progression in O(W) single chronological pass
    var impEvents = 0
    var impSessions = 0
    var prEvents = 0
    if (validWorkouts.size >= 2) {
        val sortedWorkouts = validWorkouts.sortedBy { it.timestamp }
        val bestLoadByEx = HashMap<String, Double>(32)
        val bestE1rmByEx = HashMap<String, Double>(32)
        val bestRepsByEx = HashMap<String, Int>(32)
        val seenEx = HashSet<String>(32)

        for (w in sortedWorkouts) {
            var sessionImproved = false
            for ((name, rows) in w.sets) {
                val ex = exByName[name] ?: continue
                if (ex.purpose() != ExercisePurpose.Strength) continue
                var hasWork = false
                var curKg = 0.0
                var curReps = 0
                var curE1rm = 0.0
                for (r in rows) {
                    if (!r.done || r.kind == SetKind.WarmUp || !r.validFor(ex)) continue
                    hasWork = true
                    val k = r.kg.toDoubleOrNull() ?: 0.0
                    val rp = r.reps.toIntOrNull() ?: 0
                    if (k > curKg) curKg = k
                    if (rp > curReps) curReps = rp
                    r.estimated1RmKg()?.let { if (it > curE1rm) curE1rm = it }
                }
                if (!hasWork) continue

                if (name in seenEx) {
                    if (ex.tracking().loaded()) {
                        val prevKg = bestLoadByEx[name] ?: 0.0
                        val prevE1rm = bestE1rmByEx[name] ?: 0.0
                        val prevReps = bestRepsByEx[name] ?: 0
                        val isWeightPr = prevKg > 0.0 && curKg > prevKg
                        val isE1rmPr = prevE1rm > 0.0 && curE1rm > prevE1rm + 0.2
                        val isRepPr = prevReps > 0 && curReps > prevReps && curKg >= prevKg - 1e-6
                        if (isWeightPr || isE1rmPr || isRepPr) {
                            impEvents++
                            prEvents++
                            sessionImproved = true
                        }
                        if (curKg > prevKg) bestLoadByEx[name] = curKg
                        if (curE1rm > prevE1rm) bestE1rmByEx[name] = curE1rm
                        if (curReps > prevReps) bestRepsByEx[name] = curReps
                    } else {
                        val prevReps = bestRepsByEx[name] ?: 0
                        if (prevReps > 0 && curReps > prevReps) {
                            impEvents++
                            prEvents++
                            sessionImproved = true
                        }
                        if (curReps > prevReps) bestRepsByEx[name] = curReps
                    }
                } else {
                    seenEx.add(name)
                    if (ex.tracking().loaded()) {
                        bestLoadByEx[name] = curKg
                        bestE1rmByEx[name] = curE1rm
                    }
                    bestRepsByEx[name] = curReps
                }
            }
            if (sessionImproved) impSessions++
        }
    }

    val minPerfectWeekTarget = max(weeklyTargets.workouts, 3)
    val perfectWeeks = workoutsByWeekStart.values.count { it >= minPerfectWeekTarget }

    val noExcusesWeeks = plans
        .filter { it.kind != PlanKind.Rest }
        .groupBy { weekFor(it.day) }
        .count { (_, weekPlans) ->
            weekPlans.size >= 3 &&
                weekPlans.none { it.skipped } &&
                weekPlans.all { it.logId.isNotBlank() && it.logId in validWorkoutIds }
        }

    val totalRealSessions = validWorkouts.size + validActivityCount
    val goalAchieved = if (totalRealSessions < 2) 0 else {
        val allWeeks = workoutsByWeekStart.keys + minutesByWeekStart.keys + kmByWeekStart.keys
        val met = allWeeks.any { ws ->
            val wCount = workoutsByWeekStart[ws] ?: 0
            val mins = ((minutesByWeekStart[ws] ?: 0L) / 60L).toInt()
            val km = kmByWeekStart[ws] ?: 0.0
            (weeklyTargets.workouts > 0 && wCount >= weeklyTargets.workouts) ||
                (weeklyTargets.minutes > 0 && mins >= weeklyTargets.minutes) ||
                (weeklyTargets.kilometres > 0.0 && km >= weeklyTargets.kilometres)
        }
        if (met) 1 else 0
    }

    val weekendCount = allActiveWeekdaysByWeek.values.count { 6 in it && 7 in it }
    val doubleDutyDays = strongWorkoutDayNums.count { it in cardioLongDayNums }
    val hasRestPlan = plans.any { it.kind == PlanKind.Rest }
    val recoveryMet = if (hasRestPlan && (warmupSetsCount >= 3 || hasYoga5Min)) 1 else 0
    val customRoutines = routines.count { !it.template }
    val dawnVictory = if (gameBosses >= 1 && totalRealSessions > 0) 1 else 0

    return AchievementComputedMetrics(
        validWorkoutCount = validWorkouts.size,
        validActivityCount = validActivityCount,
        validRunningCount = runningCount,
        validCyclingCount = cyclingCount,
        distinctMajorMusclesCount = majorMusclesTrained.size,
        perfectWeekMetCount = perfectWeeks,
        earlyBirdCount = earlyBirdCount,
        nightWarriorCount = nightWarriorCount,
        validStrengthWorkingSets = workingStrengthSets,
        progressionImprovementCount = impEvents,
        sessionsWithImprovementCount = impSessions,
        personalRecordEventsCount = prEvents,
        distinctRecordExercisesCount = recordExercises.size,
        bestWorkingLoadKg = bestWorkingLoadKg,
        heavyLifterTargetKg = heavyLifterTargetKg.coerceIn(40.0, 400.0),
        totalVolumeKg = totalVol,
        currentStreakDays = curStreak,
        bestStreakDays = bestStreak,
        maxGapDays = maxGap,
        noExcusesWeekCount = noExcusesWeeks,
        pushupReps = pushupReps,
        squatReps = squatReps,
        pullupReps = pullupReps,
        coreSets = coreSets,
        legDayWorkouts = legDayWorkouts,
        upperBodySets = upperBodySets,
        distinctCardioTypesCount = cardioTypes2Min.size,
        totalDistanceKm = totalKm,
        onboardingDone = setupCompleted,
        customRoutineCount = customRoutines,
        distinctExercisesLoggedCount = distinctLoggedExercises.size,
        goalAchievedCount = goalAchieved,
        recoveryMattersMet = recoveryMet,
        level = level,
        ownedCosmeticsCount = owned.size,
        midnightCount = midnightCount,
        weekendWarriorCount = weekendCount,
        marathonSessionCount = marathonCount,
        maxValidSessionMinutes = (maxValidDurationSec / 60).coerceAtLeast(0),
        doubleDutyDayCount = doubleDutyDays,
        dawnBringerCount = dawnVictory,
        validWalkingCount = walkingCount,
        bestSingleWalkKm = bestWalkKm,
        bestSingleJogKm = bestJogKm,
        walkAndJogKm = walkAndJogKm,
        maxCardioMinutes = (maxCardioDurationSec / 60).coerceAtLeast(0),
        validHikingCount = hikingCount,
        hikingTotalElevationGainM = totalHikeElevationGainM,
        hikingMaxAltitudeM = maxHikeAltitudeM,
        hikingBestSingleKm = bestHikeKm
    )
}

fun isAchievementConditionMet(id: String, m: AchievementComputedMetrics): Boolean = when (id) {
    "workout_first" -> m.validWorkoutCount >= 1
    "workout_5" -> m.validWorkoutCount >= 5
    "workout_25" -> m.validWorkoutCount >= 25
    "workout_100" -> m.validWorkoutCount >= 100
    "workout_250" -> m.validWorkoutCount >= 250
    "workout_full_body" -> m.distinctMajorMusclesCount >= 6
    "workout_perfect_week" -> m.perfectWeekMetCount >= 1
    "workout_early_bird" -> m.earlyBirdCount >= 1
    "workout_night_warrior" -> m.nightWarriorCount >= 1

    "strength_first_rep" -> m.validStrengthWorkingSets >= 1
    "strength_overload" -> m.progressionImprovementCount >= 1
    "strength_personal_record" -> m.personalRecordEventsCount >= 1
    "records_five" -> m.personalRecordEventsCount >= 5
    "walking_first" -> m.validWalkingCount >= 1
    "walking_5k" -> m.bestSingleWalkKm >= 5.0 - 1e-6
    "jogging_1k" -> m.bestSingleJogKm >= 1.0 - 1e-6
    "jogging_10k_total" -> m.walkAndJogKm >= 10.0 - 1e-6
    "endurance_hour" -> m.maxCardioMinutes >= 60
    "hiking_first" -> m.validHikingCount >= 1
    "hiking_ele_100" -> m.hikingTotalElevationGainM >= 100.0 - 1e-6
    "hiking_ele_500" -> m.hikingTotalElevationGainM >= 500.0 - 1e-6
    "hiking_ele_1000" -> m.hikingTotalElevationGainM >= 1000.0 - 1e-6
    "hiking_5k" -> m.hikingBestSingleKm >= 5.0 - 1e-6
    "hiking_10k" -> m.hikingBestSingleKm >= 10.0 - 1e-6
    "hiking_mountain_explorer" -> m.validHikingCount >= 3 && (m.hikingMaxAltitudeM >= 1000.0 - 1e-6 || m.hikingTotalElevationGainM >= 2500.0 - 1e-6)
    "hiking_elevation_master" -> m.hikingTotalElevationGainM >= 5000.0 - 1e-6
    "strength_record_collector" -> m.distinctRecordExercisesCount >= 10
    "strength_consistency" -> m.sessionsWithImprovementCount >= 3
    "strength_heavy_lifter" -> m.bestWorkingLoadKg >= m.heavyLifterTargetKg - 1e-6
    "strength_volume_king" -> m.totalVolumeKg >= 150000.0 - 1e-6

    "consistency_streak_3" -> m.bestStreakDays >= 3
    "consistency_streak_7" -> m.bestStreakDays >= 7
    "consistency_streak_14" -> m.bestStreakDays >= 14
    "consistency_streak_30" -> m.bestStreakDays >= 30
    "consistency_streak_60" -> m.bestStreakDays >= 60
    "consistency_streak_100" -> m.bestStreakDays >= 100
    "consistency_comeback" -> m.maxGapDays >= 7
    "consistency_no_excuses" -> m.noExcusesWeekCount >= 1

    "exercise_pushup_beginner" -> m.pushupReps >= 50
    "exercise_pushup_specialist" -> m.pushupReps >= 500
    "exercise_squat_master" -> m.squatReps >= 300
    "exercise_pullup_progress" -> m.pullupReps >= 100
    "exercise_core_crusher" -> m.coreSets >= 50
    "exercise_leg_champion" -> m.legDayWorkouts >= 10
    "exercise_upper_specialist" -> m.upperBodySets >= 50
    "exercise_cardio_explorer" -> m.distinctCardioTypesCount >= 3
    "exercise_first_move" -> m.validActivityCount >= 1
    "exercise_runner_start" -> m.validRunningCount >= 1
    "exercise_two_wheels" -> m.validCyclingCount >= 1
    "exercise_going_places" -> m.totalDistanceKm >= 300.0 - 1e-6

    "dev_journey_started" -> m.onboardingDone
    "dev_first_custom" -> m.customRoutineCount >= 1
    "dev_routine_creator" -> m.customRoutineCount >= 3
    "dev_exercise_explorer" -> m.distinctExercisesLoggedCount >= 15
    "dev_goal_achiever" -> m.goalAchievedCount >= 1
    "dev_consistent_improver" -> m.progressionImprovementCount >= 5
    "dev_recovery_matters" -> m.recoveryMattersMet >= 1
    "dev_level_ten" -> m.level >= 10
    "dev_fresh_fit" -> m.ownedCosmeticsCount >= 5

    "hidden_midnight" -> m.midnightCount >= 1
    "hidden_weekend" -> m.weekendWarriorCount >= 1
    "hidden_marathon" -> m.marathonSessionCount >= 1
    "hidden_double_duty" -> m.doubleDutyDayCount >= 1
    "hidden_dawn_bringer" -> m.dawnBringerCount >= 1
    else -> false
}

fun PrototypeState.evaluateAchievements(
    sourceId: String = "",
    now: Long = epochMillis(),
    silent: Boolean = false,
    awardXp: Boolean = true
): List<AchievementHistoryEntry> {
    if (evaluatingAchievements || demo) return emptyList()
    evaluatingAchievements = true
    try {
        val newlyUnlocked = mutableListOf<AchievementHistoryEntry>()
        val metrics = computeAchievementMetrics(now)

        fun recordUnlock(def: AchievementDefinition) {
            val xpGranted = if (awardXp) def.xpReward else 0
            unlockedAchievements[def.id] = AchievementUnlock(
                achievementId = def.id,
                unlockedAtMs = now,
                xpAwarded = xpGranted,
                sourceId = sourceId
            )
            val historyEntry = AchievementHistoryEntry(
                achievementId = def.id,
                title = def.title,
                rarity = def.rarity,
                xpAwarded = xpGranted,
                unlockedAtMs = now
            )
            achievementHistory.add(0, historyEntry)
            if (xpGranted > 0) earn(xpGranted)
            newlyUnlocked.add(historyEntry)
            if (!silent) {
                recentAchievementUnlocks.add(historyEntry)
                notices.add(0, "${def.rarity.label} Achievement · ${def.title}${if (xpGranted > 0) " (+$xpGranted XP)" else ""}")
                while (notices.size > 30) notices.removeAt(notices.lastIndex)
            }
        }

        for (def in AchievementCatalog) {
            if (def.id in unlockedAchievements) continue
            if (isAchievementConditionMet(def.id, metrics)) {
                recordUnlock(def)
            }
        }
        // Check cascading Level 10 unlock cleanly in O(1) without recomputing 500 workouts
        if (level >= 10 && "dev_level_ten" !in unlockedAchievements) {
            findAchievement("dev_level_ten")?.let { recordUnlock(it) }
        }
        return newlyUnlocked
    } finally {
        evaluatingAchievements = false
    }
}

fun PrototypeState.achievementSnapshots(
    metrics: AchievementComputedMetrics = computeAchievementMetrics()
): List<AchievementSnapshot> {
    val unit = normalizeWeightUnit(weightUnit)
    return AchievementCatalog.map { def ->
        val unlockRecord = unlockedAchievements[def.id]
        val (rawCurrent, rawTarget, customText) = when (def.id) {
            "workout_first" -> Triple(metrics.validWorkoutCount, 1, null)
            "workout_5" -> Triple(metrics.validWorkoutCount, 5, null)
            "workout_25" -> Triple(metrics.validWorkoutCount, 25, null)
            "workout_100" -> Triple(metrics.validWorkoutCount, 100, null)
            "workout_250" -> Triple(metrics.validWorkoutCount, 250, null)
            "workout_full_body" -> Triple(metrics.distinctMajorMusclesCount, 6, null)
            "workout_perfect_week" -> Triple(metrics.perfectWeekMetCount, 1, null)
            "workout_early_bird" -> Triple(metrics.earlyBirdCount, 1, null)
            "workout_night_warrior" -> Triple(metrics.nightWarriorCount, 1, null)

            "strength_first_rep" -> Triple(metrics.validStrengthWorkingSets, 1, null)
            "strength_overload" -> Triple(metrics.progressionImprovementCount, 1, null)
            "strength_personal_record" -> Triple(metrics.personalRecordEventsCount, 1, null)
            "records_five" -> Triple(metrics.personalRecordEventsCount, 5, null)
            "walking_first" -> Triple(metrics.validWalkingCount, 1, null)
            "walking_5k" -> {
                val cur = metrics.bestSingleWalkKm.roundToInt().coerceAtMost(5)
                Triple(cur, 5, "${number(metrics.bestSingleWalkKm)} / 5 km")
            }
            "jogging_1k" -> {
                val cur = metrics.bestSingleJogKm.roundToInt().coerceAtMost(1)
                Triple(cur, 1, "${number(metrics.bestSingleJogKm)} / 1 km")
            }
            "jogging_10k_total" -> {
                val cur = metrics.walkAndJogKm.roundToInt().coerceAtMost(10)
                Triple(cur, 10, "${number(metrics.walkAndJogKm)} / 10 km")
            }
            "endurance_hour" -> Triple(metrics.maxCardioMinutes, 60, null)
            "strength_record_collector" -> Triple(metrics.distinctRecordExercisesCount, 10, null)
            "strength_consistency" -> Triple(metrics.sessionsWithImprovementCount, 3, null)
            "strength_heavy_lifter" -> {
                val curDisplay = convertKgToDisplayValue(metrics.bestWorkingLoadKg, unit).roundToInt()
                val targetDisplay = convertKgToDisplayValue(metrics.heavyLifterTargetKg, unit).roundToInt().coerceAtLeast(1)
                Triple(curDisplay, targetDisplay, "$curDisplay / $targetDisplay $unit")
            }
            "strength_volume_king" -> {
                val curDisplay = convertKgToDisplayValue(metrics.totalVolumeKg, unit).roundToInt()
                val targetDisplay = convertKgToDisplayValue(150000.0, unit).roundToInt().coerceAtLeast(1)
                Triple(curDisplay, targetDisplay, "${formatVolume(metrics.totalVolumeKg, unit)} / ${formatVolume(150000.0, unit)} $unit")
            }

            "consistency_streak_3" -> Triple(metrics.bestStreakDays, 3, null)
            "consistency_streak_7" -> Triple(metrics.bestStreakDays, 7, null)
            "consistency_streak_14" -> Triple(metrics.bestStreakDays, 14, null)
            "consistency_streak_30" -> Triple(metrics.bestStreakDays, 30, null)
            "consistency_streak_60" -> Triple(metrics.bestStreakDays, 60, null)
            "consistency_streak_100" -> Triple(metrics.bestStreakDays, 100, null)
            "consistency_comeback" -> Triple(metrics.maxGapDays, 7, "${metrics.maxGapDays.coerceAtMost(7)} / 7 days break")
            "consistency_no_excuses" -> Triple(metrics.noExcusesWeekCount, 1, null)

            "exercise_pushup_beginner" -> Triple(metrics.pushupReps, 50, null)
            "exercise_pushup_specialist" -> Triple(metrics.pushupReps, 500, null)
            "exercise_squat_master" -> Triple(metrics.squatReps, 300, null)
            "exercise_pullup_progress" -> Triple(metrics.pullupReps, 100, null)
            "exercise_core_crusher" -> Triple(metrics.coreSets, 50, null)
            "exercise_leg_champion" -> Triple(metrics.legDayWorkouts, 10, null)
            "exercise_upper_specialist" -> Triple(metrics.upperBodySets, 50, null)
            "exercise_cardio_explorer" -> Triple(metrics.distinctCardioTypesCount, 3, null)
            "exercise_first_move" -> Triple(metrics.validActivityCount, 1, null)
            "exercise_runner_start" -> Triple(metrics.validRunningCount, 1, null)
            "exercise_two_wheels" -> Triple(metrics.validCyclingCount, 1, null)
            "exercise_going_places" -> {
                val imperial = units == "Imperial"
                val cur = (if (imperial) metrics.totalDistanceKm * 0.621371 else metrics.totalDistanceKm).roundToInt()
                val tgt = (if (imperial) 300.0 * 0.621371 else 300.0).roundToInt().coerceAtLeast(1)
                val dUnit = if (imperial) "mi" else "km"
                Triple(cur, tgt, "$cur / $tgt $dUnit")
            }

            "dev_journey_started" -> Triple(if (metrics.onboardingDone) 1 else 0, 1, null)
            "dev_first_custom" -> Triple(metrics.customRoutineCount, 1, null)
            "dev_routine_creator" -> Triple(metrics.customRoutineCount, 3, null)
            "dev_exercise_explorer" -> Triple(metrics.distinctExercisesLoggedCount, 15, null)
            "dev_goal_achiever" -> Triple(metrics.goalAchievedCount, 1, null)
            "dev_consistent_improver" -> Triple(metrics.progressionImprovementCount, 5, null)
            "dev_recovery_matters" -> Triple(metrics.recoveryMattersMet, 1, null)
            "dev_level_ten" -> Triple(metrics.level, 10, null)
            "dev_fresh_fit" -> Triple(metrics.ownedCosmeticsCount, 5, null)

            "hiking_first" -> Triple(metrics.validHikingCount, 1, null)
            "hiking_ele_100" -> Triple(metrics.hikingTotalElevationGainM.roundToInt(), 100, "${metrics.hikingTotalElevationGainM.roundToInt()} / 100 m")
            "hiking_ele_500" -> Triple(metrics.hikingTotalElevationGainM.roundToInt(), 500, "${metrics.hikingTotalElevationGainM.roundToInt()} / 500 m")
            "hiking_ele_1000" -> Triple(metrics.hikingTotalElevationGainM.roundToInt(), 1000, "${metrics.hikingTotalElevationGainM.roundToInt()} / 1,000 m")
            "hiking_5k" -> Triple(metrics.hikingBestSingleKm.roundToInt().coerceAtMost(5), 5, "${number(metrics.hikingBestSingleKm)} / 5 km")
            "hiking_10k" -> Triple(metrics.hikingBestSingleKm.roundToInt().coerceAtMost(10), 10, "${number(metrics.hikingBestSingleKm)} / 10 km")
            "hiking_mountain_explorer" -> Triple(metrics.hikingTotalElevationGainM.roundToInt().coerceAtMost(2500), 2500, "${metrics.hikingTotalElevationGainM.roundToInt()} / 2,500 m · ${metrics.validHikingCount}/3 hikes")
            "hiking_elevation_master" -> Triple(metrics.hikingTotalElevationGainM.roundToInt(), 5000, "${metrics.hikingTotalElevationGainM.roundToInt()} / 5,000 m")

            "hidden_midnight" -> Triple(metrics.midnightCount, 1, null)
            "hidden_weekend" -> Triple(metrics.weekendWarriorCount, 1, null)
            "hidden_marathon" -> Triple(metrics.maxValidSessionMinutes, 75, null)
            "hidden_double_duty" -> Triple(metrics.doubleDutyDayCount, 1, null)
            "hidden_dawn_bringer" -> Triple(metrics.dawnBringerCount, 1, null)
            else -> Triple(0, def.targetValue.coerceAtLeast(1), null)
        }

        val unlocked = unlockRecord != null
        val target = rawTarget.coerceAtLeast(1)
        val clampedCurrent = if (unlocked) max(rawCurrent, target) else min(rawCurrent, target)
        val pct = if (unlocked) 1f else (rawCurrent.toFloat() / target).coerceIn(0f, 1f)
        val text = when {
            def.isHidden && !unlocked -> "Secret requirement · keep training"
            customText != null -> customText
            def.unitLabel.isNotBlank() -> "$clampedCurrent / $target ${def.unitLabel}"
            else -> "$clampedCurrent / $target"
        }

        AchievementSnapshot(
            definition = def,
            unlocked = unlocked,
            unlockedAtMs = unlockRecord?.unlockedAtMs,
            currentValue = clampedCurrent,
            targetValue = target,
            progress = pct,
            progressText = text
        )
    }
}

fun PrototypeState.achievementCompletionPercent(): Int {
    if (AchievementCatalog.isEmpty()) return 0
    return ((unlockedAchievements.size.toFloat() / AchievementCatalog.size) * 100f).roundToInt().coerceIn(0, 100)
}

fun PrototypeState.totalAchievementXpEarned(): Int = unlockedAchievements.values.sumOf { it.xpAwarded }
