# Budget-gym expansion · TAMO 0.5.0

82 exercises and 44 templates, including 42 additional movements and 20 sessions.
The scope prioritizes familiar free weights, benches, cables and basic machines
used in Philippine neighborhood gyms. It is not a measured popularity ranking or
a claim that every gym owns every listed machine.

## Equipment-aware discovery

- **Bakal basics:** dumbbells, barbell/plates, EZ-bar, flat and adjustable benches,
  and a bench rack. Squat racks and machines are separate selections.
- **Basics + cables:** the basic setup plus a cable station, rope attachment,
  lat pulldown and low row.
- **All equipment:** opens the full catalog; users can deselect equipment their
  gym does not have. Individual machine types, dual cables, dip bars, preacher
  bench, Smith machine, platform and landmine anchor are separate selections.

An adjustable bench can supply flat-bench exercises. Selecting one machine never
unlocks unrelated machines. The library, saved routines, templates, quick start
and alternatives respect the selected setup. A routine detail reached through a
direct link lists missing equipment and disables Start until the setup matches.
Home dumbbells do not imply a bench, platform or other gym equipment.
The library presents 12 movements per page and caches static mesh previews;
search and equipment filters still apply to the entire catalog. Changing page
returns to the start of its results.

The selection is shared demonstration state for the current app process.

## Added coverage

| Area | Additional movements |
|---|---|
| Chest | Incline/decline barbell presses, dumbbell fly, cable fly, pec deck, Smith bench, parallel-bar dips |
| Back | Barbell/underhand rows, supported one-arm row, landmine T-bar row, chin-up, dumbbell/barbell shrugs |
| Shoulders | Barbell overhead press, seated dumbbell press, front raise, bent-over reverse fly |
| Arms | Barbell/EZ/preacher/concentration/incline/reverse curls, lying EZ-bar triceps extension, kickback, rope pushdown, cable overhead extension |
| Legs/glutes | Conventional/sumo deadlift, Bulgarian split squat, hip thrust, lying leg curl, seated calf raise, Smith squat, front squat, step-up, 45-degree leg press |
| Core | Crunch, reverse crunch, hanging knee raise, cable crunch |

Templates add Bakal A/B, barbell A/B, classic chest/back/shoulder/arm/leg days,
free-weight push/pull/legs, budget upper/lower, cable upper, Smith + basics,
glutes/hamstrings, basic/gym core and a dumbbell session for busy gyms.

Common-name search includes skullcrusher, French press, military press, cable
crossover, butterfly machine, side lateral raise and T-bar row. One-sided
exercises label repetitions per side. Load notes distinguish one-dumbbell load,
total bar load and machine/Smith conventions.

## Demonstrations and muscle targets

The original local 3D renderer adds movement-specific poses and equipment for
flies, shrugs, front/rear raises, deadlifts, supported rows, lying triceps work,
kickbacks, dips, split squats, hip thrusts, lying leg curls, seated calf raises,
crunches, hanging knees, step-ups and the inclined leg sled. Existing families
handle appropriate grip/bench/bar variants. These remain schematic illustrations;
they do not represent measured activation or certified coaching.

All 82 entries have explicit primary/supporting targets, matching labels, and
front/back maps. Hip-flexor surface projections were added for knee-raise and
reverse-crunch guides. See [full muscle mapping](muscle-highlights.md).

## Research

Equipment selection is a design synthesis, informed by local firsthand reports
and equipment listings. Availability is intentionally editable:

- [Makati neighborhood gym visits](https://www.reddit.com/r/PHitness/comments/1rp23za/makati_bakal_gym_reviews/): firsthand reports illustrate variation, including missing leg equipment and restrictions.
- [Equipment reported in bakal gyms](https://www.reddit.com/r/PHitness/comments/10iit56/most_surprising_gym_equipment_you_saw_in_a_bakal_gym/): anecdotal equipment list, not a representative survey.
- [Philippine small-gym equipment listing](https://www.localgymsandfitness.com/PH/Poblacion/410449995643317/Gym-Equipment-Ph): benches, bars, preacher, pulldown and leg curl/extension examples.

Movement/muscle references reviewed, with original text and native geometry in TAMO:

- [NASM deadlift](https://www.nasm.org/resource-center/exercise-library/barbell-deadlift) and [Bulgarian split squat](https://www.nasm.org/resource-center/exercise-library/bulgarian-split-squat).
- [NASM bent-over barbell row](https://www.youtube.com/watch?v=bm0_q9bR_HA) and [dumbbell row](https://www.youtube.com/watch?v=DJfQN6xJL28).
- [NSCA glute exercise selection](https://www.nsca.com/contentassets/f921c5b3fe4142db964a943d3554b324/ptq-10.4.4-program-design-considerations-for-optimal-strength-hypertophy-glute-mucsles.pdf): thrust/bridge, squat/lunge and hinge/pull patterns.
- [Catalyst Athletics hanging knees](https://www.youtube.com/watch?v=nfqJnthsUX0) and [reverse crunch](https://www.youtube.com/watch?v=P3HvB3fCD9Y): pelvic curl rather than swinging through hip flexion alone.
- Existing ACE/NASM references in the [muscle audit](muscle-highlights.md) cover pressing, curling, triceps work, calf/knee mechanics and major muscle roles.

## Verification

The shared tests cover all exercise names, guides and targets, routine membership
and rows, equipment requirements/presets, bench substitution, independent machine
selection, home restrictions, empty-equipment quick start and search aliases.
The render audit generates all 82 front/back maps, start/end poses and disabled
views under `shared/build/reports/muscle-review`. All 42 added exercises were
visually inspected in that audit.

`tools/review_budget_gym.py` checks native search, the Bakal preset, unavailable
Smith filtering, matching routine start, and representative new movement screens.

Android debug assembly and all 40 shared/host tests passed. Native checks passed
for skullcrusher alias search, filtering unavailable Smith equipment, starting
Bakal Basics A and eight representative added guides (including a dark-mode
hanging knee raise). That review reported no fatal app errors.
The final installed APK also passed library pagination (including automatic
return to the results heading) and Home's equipment-matched routine suggestion.
