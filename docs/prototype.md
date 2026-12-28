# TAMO prototype scope

## Design

Tamaraw branding, monochrome surfaces, signal red accents, native vector icons,
dot-matrix wordmark, numerical widgets, illustrative route maps and layered XML
human avatars. Character artwork retains the reference-directed work already
developed for this project, including the comma-hair option. No image generation
or new bitmap character posters were used for the app expansion.

## Screen families

| Area | Implemented layouts and interactions |
|---|---|
| Startup | Native Android splash, animated dot assembly, welcome, four introduction pages |
| Onboarding | Optional profile fields, unit choice, goals, experience, equipment, live character and free outfit editor, ready screen |
| Home | Personal greeting, actual saved-record metrics, XP, character visibility, activity history, goals, widget emphasis, notifications sheet |
| Planning | Weekly planner, day detail, routine/activity/rest-day scheduling, rescheduling, skip/restore and linked completed logs; editable weekly targets |
| Train | Templates, routine details, create/edit/reorder, exercise search and filters, favorites, custom movements, set logging, notes, rest timer, pause, finish, discard, summary and optional warm-up/cooldown preparation |
| Move | Fifteen activity types, offline timer, countdown, pause/resume/finish, optional entered metrics, derived pace/speed, notes and saved manual entries; GPS information only |
| Stats | Rolling period totals, working-set strength records, endurance metrics, logged muscle-group set counts, body measurements, private photo/gallery previews, comparison, history search/calendar/edit/delete, full workout/activity corrections and per-exercise working-set charts |
| You | Profile, character editing, wardrobe, saved outfits, cosmetic try-on, 91 earned-coin cosmetics, seasonal collections, wishlist/saving goals, unlock celebration, saved-record achievements and earned level progress |
| Flex | Photo/stacked/grid compositions, selected-session statistics, GPX outlines, crop/zoom and format controls, character/XP/branding toggles, real Android PNG saving and native sharing |
| Settings | App-wide light/dark/system themes, units, workout and activity preferences, Android training reminder schedules and notification-permission states, motion/sound/haptics, visibility, privacy, language, data and integration information |
| Support | Backup/restore/export previews, optional account, health/wearables information, FAQ, feedback preview, draft legal pages, credits and version |
| Review states | Populated, empty, loading, error, offline, unavailable GPS and denied permission; destructive-action confirmations |

## Photo stories

Version 0.11.0 adds real Android photo/GPX import and PNG export/sharing, with
actual selected-session metrics and configurable overlay layouts. See
[photo stories](photo-stories.md).

## Darkforge and shop polish

Version 0.10.0 adds six original dark-fantasy armor sets and eight mixable pieces,
with persistent helmet visibility, improved shop hierarchy and 154 XML layers.
See [Darkforge artwork, prices and validation](darkforge.md).

## Cosmetic shop

Version 0.9.0 has 86 shared screen routes, 77 cosmetic pieces, 20 full costumes,
and 122 new XML layers. See [the shop catalog, earning rules and checks](cosmetic-shop.md).
The exercise/routine/activity catalog remains 112 / 56 / 15.

## Layout completion

Version 0.8.0 has 82 shared screen routes. See [screen inventory and navigation](screen-inventory.md)
and [planning, editing and reminder behavior](layout-completion.md).

## Tracking foundation

Version 0.7.0 replaces seeded statistics and fixed rewards with actual local
records, validates completed sets, separates warm-up sets from working-set
personal records, and uses monotonic timers that remain accurate across
navigation and process-alive background gaps. New users start without sample
logs or earned balances. See [tracking foundation](tracking-foundation.md).

## Expanded gym catalog

Version 0.6.0 adds thirty movements and twelve templates, bringing the catalog
to 112 exercises and 56 routines. Train includes progression pathways plus
strength/warm-up/cooldown filters. Normal launches save training data locally;
debug route previews remain temporary. See [expanded training](expanded-training.md).

Version 0.5.1 corrects the animation rig across the existing 82 movements and
adds native Android depth rendering. See [animation review](animation-audit.md).

Version 0.5.0 expands the catalog to 82 exercises and 44 routine templates, with
editable Bakal basics / cables / full-equipment gym setups. Individual machines,
benches, racks and accessories control matching exercises and routines. Search
recognizes familiar gym names; instructions include per-side repetitions and load
conventions. See [budget-gym coverage](budget-gym.md).

Version 0.4.1 replaces broad muscle-category coloring with specific anatomical
regions, distinct primary/supporting colors and neutral front/back maps. The
movement, map and labels share one source. See [muscle-highlight audit](muscle-highlights.md)
for the complete exercise mapping, references and verification details.

Version 0.4.0 includes 40 movements and 24 routine templates. The gym expansion
adds dumbbell and close-grip bench presses, hammer and cable curls, dumbbell
Romanian deadlifts, reverse lunges and calf raises, machine chest press,
horizontal leg press, leg extension, seated leg curl, lateral raises, face pulls,
bent-over dumbbell rows and overhead triceps extensions.

Ten additional templates cover chest/triceps, back/biceps, shoulders, arms,
quad-focused legs, posterior chain, dumbbell full body, gym machines and upper/
lower variations. Templates support name/focus search and muscle filters. Machine
exercises have their own equipment filter, weighted set fields and specific
animated poses. Home mode excludes bench-dependent presses when only dumbbells
are selected. New machine and cable routines stay out of home/calisthenics modes.

## Boundaries

- TAMO uses local on-device storage with optional Android GPS tracking, hardware step counting, camera progress photos, local notification reminders, `.tamo`/CSV/GPX export, and opt-in Esri online map tiles (off by default). Android photo share cards save and share as real PNGs.
- All 2D pixel character layers (`character_*.xml`, `tamo_character*.xml`) and shop cosmetics (`cos_*.xml`) are generated via `tools/build_character_assets.py` and `tools/build_cosmetic_assets.py` (`jwyetdev`'s author-created hair layers, procedural cuts/cosmetics, and the restored pre-audit base character look — confirm commercial rights for the restored base character look prior to paid sale).
- See [PRIVACY_POLICY.md](../PRIVACY_POLICY.md), [TERMS_OF_SERVICE.md](../TERMS_OF_SERVICE.md), [REFUND_POLICY.md](../REFUND_POLICY.md), and [COMPLIANCE_AUDIT.md](../COMPLIANCE_AUDIT.md) for current release documentation.

## Review tooling

`tools/review_prototype.py` opens all non-splash routes in the Android debug build,
collects fresh UI trees/screenshots and checks AndroidRuntime for fatal errors.
Review artifacts are written under ignored `tmp/prototype-review`.

`tools/review_gym_expansion.py` checks the 15 additional movement guides at their
start/end positions and starts each of the ten added routine templates. Its
screenshots and review manifest use the same ignored artifact directory.

Gym expansion verification: Android assembly and all 26 shared tests passed.
All 15 additional guides were reviewed at both start and end positions; all ten
added routines opened and started with weighted set fields. No fatal app errors
were reported during that focused emulator review.
The final installed 0.4.0 build also passed routine search, machine filtering and
routine-to-workout navigation. The corrected leg-press footplate contact was
checked from the side at both positions in dark mode.

Debug builds accept `preview_route`, `preview_arg` and `preview_theme` intent
extras to reproduce individual screens. Release builds ignore these extras.
For example:

```
adb shell am start -S -n com.example.tamo/.MainActivity --es preview_route Shop
```

Normal launches show onboarding until it is completed, then restore the local profile and open Home. The screen
review controls are under Settings → Prototype preview controls.

The shared state tests verify excluded unfinished sets, volume totals, session
reset, independent row edits, reward boundaries, unit conversion, custom routine
set counts, and valid template exercises. Existing avatar restoration and wardrobe
checks remain in place.

## Reference research

- User's TAMO Complete App Concept PDF, all 15 pages visually inspected.
- [Nothing OS](https://us.nothing.tech/nothing-os), visual research only.
- [Ordinary Bumblebee](https://ordinary-bumblebee.itch.io/customizable-character-pack), published CC0 statement, not bundled.
- [Universal LPC](https://liberatedpixelcup.github.io/Universal-LPC-Spritesheet-Character-Generator/), not bundled.
- [PixelDudesMaker](https://0x72.itch.io/pixeldudesmaker), published commercial-use terms reviewed, not bundled.

## Exercise-guidance reference review

- Hevy: exercise animations, execution steps, equipment filters and separate
  weight/repetition/duration tracking. https://www.hevyapp.com/features/exercise-library/
- Fitbod: equipment-based training profiles and exercise guides.
  https://fitbod.me/blog/your-gym-profile/ and https://fitbod.me/exercises
- Thenx: bodyweight technique guides and calisthenics progressions.
  https://thenx.com/pages/app
- ACE: push-up setup and trunk-alignment guidance checked against its exercise
  library. https://www.acefitness.org/resources/everyone/exercise-library/41/push-up/
- ACE: seated leg press setup, supported pelvis, heel contact and controlled
  extension reviewed for the horizontal leg press guide.
  https://www.acefitness.org/resources/everyone/exercise-library/154/seated-leg-press/

No video, model or animation was copied from those products. TAMO's shaded
mannequin is original app-native mesh geometry. It remains separate from the
pixel avatar and runs offline without a new 3D engine dependency.
