# TAMO UI prototype

The character hero now supports offline depth rendering, attached cosmetics,
motion previews, touch rotation and lifecycle-aware rendering. Exercise meshes,
camera fitting and playback were optimized. See the
[implementation and measured performance report](docs/character-rendering.md).

TAMO is an Android-first Kotlin / Compose Multiplatform UI prototype. It opens
with a tamaraw-branded splash and welcome flow. The complete navigation is:

Welcome → Introduction → Personal information → Goals → Experience → Equipment
→ Character / starter outfit → Ready → Home | Train | Move | Stats | You.

Train supports Home, Gym and Calisthenics profiles. The 112 built-in movements
have original shaded 3D demonstrations, playback controls, muscle highlights
and specific setup/execution notes. Bodyweight sets use repetitions, holds use
seconds, and weighted movements use load plus repetitions.

Version 0.5.1 adds a depth-buffered OpenGL ES Android exercise viewport, a
constant-length skeleton, rigid equipment pivots and stable camera framing.
See the [animation review](docs/animation-audit.md) for corrections and checks.

Muscle highlights use exercise-specific anatomical regions: red for primary
targets and amber for supporting muscles. Front/back maps show targets hidden
by the movement or equipment. See the [exercise muscle audit](docs/muscle-highlights.md).

The 56 routine templates include machine circuits, dumbbell sessions, chest and
triceps, back and biceps, shoulders, arms, quad-focused legs and posterior chain.
Search routines by name/focus or filter by muscle group. The movement library
also filters by equipment, including gym machines.

Gym setup has Bakal basics, Basics + cables and All equipment starting presets,
with individual equipment selection. Routines and exercises match the selected
setup, and alternatives share the original movement's primary muscles. The
expanded catalog includes popular free-weight, cable, Smith, leg-machine and core
movements. Search also recognizes names such as skullcrusher and military press.
See [budget-gym coverage](docs/budget-gym.md).

Version 0.6.0 adds calisthenics progressions, home legs and core, gym accessories,
warm-ups and cooldowns, plus incline/decline/floor dumbbell chest options. Holds
use seconds; farmer's carries use load plus seconds. See
[expanded training coverage](docs/expanded-training.md).

The main app includes 86 route definitions covering workouts, routines, exercises,
offline activity timing and manual logs, analytics, history, body progress, character editing,
wardrobe, an earned-coin cosmetic shop, achievements, sharing, settings and help.
See [prototype scope and verification](docs/prototype.md) and
[editable character layers](docs/character-assets.md).

## Run

- Android: `./gradlew :androidApp:assembleDebug`
- Shared checks: `./gradlew :shared:testAndroidHostTest`
- iOS: open `iosApp` in Xcode. Shared UI is provided; iOS was not built on Windows.

The directly installable Android build is produced at
`androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

Version 0.11.0 adds photo activity stories with overlaid recorded stats, optional
GPX outlines, framing controls and real Android PNG saving/sharing. See
[photo stories and platform scope](docs/photo-stories.md).

Version 0.10.0 adds the original Darkforge armor collection: six weathered
armor sets with matching helms and cloaks, eight mixable accessories/effects,
a persistent helmet toggle, and a polished shop layout. Armor has distinct male
and female construction, continuous greaves and grounded boots. The catalog now has
91 cosmetics and 154 XML layers. See [Darkforge and shop polish](docs/darkforge.md).

Version 0.9.0 expands the coin shop to 77 permanent cosmetics, including 20
costumes and Christmas/Halloween collections. Outfits use 122 editable XML
layers, with male/female fits, owned wardrobe pieces, wishlists, saving goals,
unlock celebrations, and daily/milestone coin bonuses. See
[cosmetic shop behavior and verification](docs/cosmetic-shop.md).

Version 0.8.0 adds weekly workout/activity/rest-day planning, editable weekly goals,
per-exercise progress charts, full saved-session corrections, optional workout
preparation and Android reminder schedules with notification-permission states.
See [all screen routes and entry points](docs/screen-inventory.md) and
[layout completion details](docs/layout-completion.md).

Version 0.7.0 prioritizes the tracking foundation: 15 activity types with offline
elapsed timing and manual measurements, actual saved-record statistics, working-set
personal records, warm-up classification, and completion-based character rewards.
The catalog remains 112 exercises and 56 routine templates. See
[tracking behavior and remaining release work](docs/tracking-foundation.md).

Workout logs, completed sets, notes, activities, custom routines, favorites,
profile choices, owned cosmetics and key preferences save locally. Interrupted
sessions restore paused. New users start at level 1 without seeded records or
balances; isolated debug previews retain clearly marked sample history.

Android training reminders use local inexact alarms; delivery can be delayed
by battery restrictions. iOS notification delivery, live GPS, and step
sensors are not connected on iOS (`Camera` and `Photos` are connected on iOS).

On Android, live workout logs, sets, hardware step counting, live GPS route tracking with foreground service, camera progress photos, Flex PNG share cards, and CSV/GPX/`.tamo` file exports/backups are implemented. Online map tiles (Esri ArcGIS) are opt-in and off by default. Release store verification remains subject to [PUBLISHING_READINESS.md](PUBLISHING_READINESS.md).
