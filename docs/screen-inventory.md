# TAMO screen inventory — 0.11.0

86 shared screen routes, grouped by purpose. Screens within a flow are reached
through the relevant action, not all exposed as top-level menu items.

| Area | Routes |
|---|---|
| Startup and onboarding | Splash, Welcome, Intro, Personal, Goals, Experience, Equipment, Character, Ready |
| Main tabs | Home, Train, Move, Stats, You |
| Training | Templates, Routine, RoutineEdit, Library, Exercise, CustomExercise, Workout, WorkoutDone, Rest, Progressions, WorkoutPrep |
| Activities | ActivityPrep, ActivityLive, ActivityDone, ManualActivity, Map |
| Progress and records | Strength, Muscles, MuscleDetail, Endurance, Body, Measurement, Photos, Compare, History, HistoryDetail, ExerciseProgress, SessionEdit |
| Character and cosmetics | Profile, Wardrobe, Shop, ShopItem, ShopCollections, ShopWishlist, ShopEarn, ShopUnlock, Tokens, Achievements, Achievement, Level |
| Sharing | Share, SharePreview, Camera, Gallery |
| Planning and reminders | Planner, PlanDay, PlanEdit, FitnessGoals, GoalEdit, Reminders, ReminderEdit |
| Settings and support | Settings, Appearance, Units, WorkoutPrefs, ActivityPrefs, Notifications, Accessibility, Privacy, Data, Backup, Restore, Health, Devices, Account, Help, Feedback, About, Legal, Credits, Widgets, PreviewStates |

## New screen entry points

- Train → Weekly planner → View day → Plan this day / Edit or reschedule.
- Home → Edit goals, or You / Train → Weekly fitness goals → Edit weekly targets.
- Train / Home / routine detail / planned workout → Workout preparation → Begin workout.
- Exercise guide → View exercise progress; Stats → Strength → exercise record.
- History → saved session → Edit session details. Both workout and activity forms are supported.
- Settings → Notifications → Training reminder schedules → Add / Edit reminder.
- Planner → Weekly fitness goals or Training reminders provides additional shortcuts.

## Existing preview layouts

Live GPS, camera capture/progress-photo previews, backups/CSV export, accounts, health/wearables,
milestone/recap alerts, and legal-policy text remain explicitly
unfinished previews. Their layouts exist; this update does not connect those
services. The coin-only cosmetic shop, wardrobe and collections are implemented; the legacy Tokens route redirects players to earned coins. Android training reminders are implemented. iOS reminder delivery and
iOS builds remain unverified on Windows.

## Shop entry points

You → The TAMO edit → Christmas/Halloween or Browse collections; filters include
costumes, clothing slots, rarity, ownership and affordability. Open an item to
compare/try on, buy, wishlist or set a saving goal. Buy & equip opens ShopUnlock.
The shop links to ShopEarn, ShopWishlist and Wardrobe; wardrobe saved looks and
free starters are always available. Home also links to the chosen saving goal.

The shop now includes Darkforge armor, 91 total cosmetics and persistent helmet visibility; no additional routes were required for 0.10.0.

## Photo stories

Move → Activity story and History → Share this session open the photo/stat editor.
Android photo selection, optional GPX import, endpoint trimming, PNG saving and
native sharing are implemented. SharePreview is the actual export step.
See [photo stories and platform limits](photo-stories.md). No routes were added.
