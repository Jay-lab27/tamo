# Expanded training — 0.6.0

The catalog now contains 112 unique exercises and 56 routine templates. Thirty
new entries and twelve routines extend the original 82/44 catalog without
duplicating incline dumbbell press. Its visible name is now **Incline dumbbell
chest press**; the original internal name and routine references remain valid.
Search recognizes incline/inclined dumbbell chest press and common misspellings.

## Content and navigation

- Calisthenics: band-assisted, negative and scapular pull-ups; diamond, decline,
  scapular and wall push-ups.
- Core: side plank, dead bug, bird dog and hollow-body hold.
- Home legs: bodyweight split squat, wall sit, single-leg glute bridge and sliding
  hamstring curl.
- Gym accessories: straight-arm cable pulldown, single-arm cable lateral raise,
  reverse pec deck and farmer's carry.
- Warm-up: shoulder circles, wall slides, hip hinge drill, ankle rocks and march
  in place. Cooldown: half-kneeling hip flexor, standing calf and doorway chest
  stretches.
- Chest: incline dumbbell chest fly, dumbbell floor press and decline dumbbell
  chest press, alongside the existing flat and incline presses.

Train → Progressions & technique provides four selectable movement pathways.
They describe options for practice, rather than imposing a deadline or treating
every variation as a compulsory difficulty step. Library and template filters
separate strength, warm-up and cooldown content. Stretch coloring is labeled as
stretch focus/related region, not measured muscle activation.

Home equipment presets now include sliders, bench plus dumbbells, and bar plus
bands. Assisted pull-ups require a bar, assistance band and stable entry step;
negative pull-ups require a step. A reverse pec deck needs its own selectable
machine. Decline presses require an appropriate decline bench. A dumbbell-only
home setup includes floor presses but never assumes a bench.

## Demonstration behavior

Every entry has three execution steps, setup instructions, common errors,
explicit primary/supporting targets, equipment requirements and a local 3D rig.
The common constant-length skeleton and Android depth renderer are retained.
Side planks rotate the body's lateral frame; dead bugs and bird dogs use
opposite-limb reaches. Split squats have both feet on the floor. Sliders follow
the heels, the assistance band follows its foot support, and machine handles
follow the authored hand paths.

Static holds show a fixed position with no autoplay. Negative pull-ups show a
slow lowering phase and faster assisted reset, with explicit on-screen reset
instructions. Carries and marching animate cyclic stepping. The visible carry
is an in-place demonstration of gait, rather than simulated distance tracking.
The bench pad follows the measured back plane and extends beneath the head in
flat, incline and decline variations.

Repetitions and hold times are labeled per side where applicable. Carries store
load plus duration; seconds are excluded from repetition volume. Warm-up and
cooldown routines use appropriate default repetitions/hold times.

## Local saving

Normal launches restore profile choices, character appearance, key preferences,
equipment selections, favorites, custom movements/routines, history, completed
workout sets/notes, and an interrupted workout. Interrupted workouts restore
paused. Saved workouts have separate IDs so repeated titles do not mix records.
Starting a new session clears previous notes; discarding clears resume state.

The shared length-prefixed format preserves Unicode, colons and multiline
notes, validates bounds, and decodes into a separate state before replacing
the current state. Android writes an AtomicFile in private internal storage on
a background dispatcher, after a short debounce. iOS has an NSUserDefaults
implementation, but was not built or verified on Windows. This is local
prototype storage, not a cloud service or a production database.

Debug route previews remain temporary and do not overwrite normal saved state.
Backup, export, cloud sync, GPS and health integration are still previews.

## Verification

Android assembly and all 61 host tests passed. All 31 native guide reviews
(the thirty new entries plus incline chest press) passed, together with the
progression route, warm-up/cooldown template filters and a routine start.
The Android renderer reported no GPU fallback or fatal app errors in that review.

The shared checks cover catalog uniqueness, guide completeness, equipment
restrictions, search aliases, progression references, constant bone lengths,
full-cycle continuity, projected camera bounds and explicit muscle meshes.
Storage checks cover Unicode notes, completed/empty exercise records,
interrupted sessions, duplicate saves, repeated workout titles and malformed
input without partial replacement.

`tools/review_expanded_training.py` reviews the thirty new native guides and
incline chest press, including static holds, camera changes and endpoints.
It also checks the progression page, warm-up/cooldown template filters and a
routine start. Review outputs are under `tmp/prototype-review/`.

`tools/review_training_persistence.py` checks a normal app launch, checked sets,
notes, paused restoration after force-stop, completed history, and debug-preview
isolation on a dedicated disposable emulator.
That native persistence review passed on the final 0.6.0 build; its result is
`tmp/prototype-review/training-persistence-review.json`.

The poses and content remain illustrative. Automated geometry checks cannot
certify exercise form for every person; qualified movement-content review is
still required before public release.

## Primary references

Instructions are authored in TAMO's wording, with no copied media or models.

- [ACE incline chest press](https://www.acefitness.org/resources/everyone/exercise-library/25/incline-chest-press/)
- [NASM band-assisted pull-up](https://www.nasm.org/resource-center/exercise-library/band-assisted-pull-up)
- [NASM pull-up progression options](https://www.nasm.org/resource-center/blog/training/chin-ups-vs-pull-ups-the-difference-the-benefits-muscles-worked)
- [ACE bird dog](https://www.acefitness.org/resources/everyone/exercise-library/14/bird-dog/)
- [ACE core programming](https://www.acefitness.org/resources/everyone/blog/6594/ace-s-kick-start-workout-a-week-by-week-3-month-exercise-program/)
- [Catalyst Athletics straight-arm pulldown](https://www.catalystathletics.com/exercise/907/Straight-Arm-Pulldown/)
- [Android AtomicFile](https://developer.android.com/reference/android/util/AtomicFile)
