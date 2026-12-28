# Complete exercise demonstration audit — 12 December 2026

**Runtime counter erratum, 13 December 2026:** the original runtime tool filtered
`ps -T -o TID,NAME`, but Android Toybox reports the process executable in `NAME`
for every thread. Its earlier zero renderer-CPU-tick observations are invalid.
The corrected `TID,CMD` counter and foreground-motion checks are documented in the
[reference athlete validation](reference-athlete-redesign.md). Raw historical
results below are retained; this correction applies to the filtered thread-CPU
counter, not the separate native swap/whole-process CPU measurements.


TAMO's existing procedural exercise renderer was improved in place. The audit
found **112 unique built-in exercises**. The follow-up request adds eight authored
movements, bringing the catalog to **120: 106 strength, nine warm-up and five
cooldown entries**, spanning 67 compatible movement families. The original 56
routine templates retain their exercises; two additional templates bring the total
to 58. Ten demonstrations are static holds; 110 use animated playback. There were no completely missing built-in animations
at baseline. Incorrect paths, contacts, grips, presentation and the unrelated
unknown-exercise fallback were the problems addressed.

Every exercise has an explicit recipe, shared mannequin improvements, a host
constraint audit and an individual offline Android rendering case. This is not
120 independently hand-animated clips: compatible movements intentionally share
the measured skeleton and appropriate motion logic. The
[120-row ledger](../output/exercise-audit/exercise-validation.md) identifies each
entry, work performed, triangle counts and measured per-case rendering results.
**Professional fitness-form validation remains pending for all 120 entries.**

## Architecture and compatibility

- `ExerciseAnimationRegistry` resolves persisted names, stable `exercise.*` IDs
  and supported display aliases. Explicit recipes contain equipment, movement,
  grip, camera, duration, static/repetition/orbit/eccentric-reset type and side
  behavior. Future catalog additions without a matching recipe fail coverage tests.
- The persisted record format and existing name-based routines, sets, records,
  favorites and saved data remain compatible. A runtime `custom` flag preserves
  legacy custom entries even when their names match new built-ins. Their saved
  muscle, equipment, difficulty, load and repetition settings survive repeated
  restore/save cycles; they do not acquire a built-in animation or timed tracking.
  Unknown/custom references keep
  their own notes; they never inherit a squat or the first exercise in the library.
- The authored manifest is
  [tools/exercise_animation_manifest.json](../tools/exercise_animation_manifest.json).
  Run `python tools/generate_exercise_registry.py` after intentional recipe edits.
  JSON is a development source, not an additional runtime parser or asset download.
- No model packs, animation-video library, remote rendering service or new
  production dependency was introduced. Existing native depth rendering,
  navigation, tracking, muscle highlighting and reduced-motion behavior remain.

## Mannequin, equipment and motion changes

All 120 entries use the same constant-length skeleton, oriented head and simple
facial landmarks, solid palm/thumb geometry and consistent lightweight materials.
The head follows the torso's anatomical axes, including lying exercises. Palm
and handle orientation distinguish pronated, supinated, neutral, open, goblet and
front-rack grips. Dumbbell heads follow their handles rather than remaining
world-aligned. Ground and wall support palms use their contact planes. Slate/charcoal clothing, warm skin and lighter soles separate materials on both themes. The red/amber map uses softer tones with the same primary/supporting roles. A two-light approximation and restrained rim term add depth in the existing single draw pass. The ground shadow now fades to the background instead of forming a dark solid disc.

The largest motion corrections are:

- Reverse lunges keep the working front foot fixed, lift and step the rear foot,
  descend after the step, and rotate the rear shoe about its toe.
- Step-ups lift the trailing shoe clear of the riser before moving it onto the
  platform; the leading foot stays fixed.
- Farmer's carry and marching hold the stance foot in place and ease the swing
  foot into contact. Farmer's dumbbells use a neutral grip with more thigh clearance.
- Bench variants use a wrist-over-elbow bottom; dumbbells converge at the top.
  Incline, decline, close grip and Smith variants retain their distinct setup;
  the Smith grip follows a fixed vertical rail.
- Floor press stops with the elbows at floor height. Dumbbell shoulder presses
  begin at a higher rack and follow a more aligned forearm path.
- Curls use stable elbows and measured forearm arcs; preacher, concentration and
  incline variants keep their particular support/torso setups. Reach clamping no
  longer drags the preacher elbow away from its support near extension.
- Deadlift plates reach the floor; the conventional hinge differs from sumo,
  whose knees and shoes turn outward. Back-squat bar clearance and front-rack
  forearm/finger support were adjusted.
- Band curls anchor each strand under its corresponding foot. Band pulldowns
  have a grounded kneeling setup and a lower upper-chest endpoint. Machine knee
  pivots preserve their exact authored circular motion instead of shortening the shin.
- Dumbbell fly top positions no longer cross the weights. Incline/decline
  dumbbell variants retain their bench setup and relevant dumbbell motion.
- Scapular push-ups keep palms and feet fixed with near-straight arms while the
  shoulder girdle moves. Ankle rocks keep both feet fixed. Calf stretch extends
  the rear knee more clearly while retaining a bent front leg and wall support.
- Dead bug supports the head; dead bug and bird dog can alternate opposite limbs
  by switching sides at the neutral position. All 22 unilateral entries have
  explicit left/right previews. Shoulder circles also provide forward/reverse control.
- Negative pull-up uses an eight-second cycle: 5.76 seconds of controlled
  lowering, foot placement on a separate step, supported ascent, and a lifted
  foot return. The reset is labeled as assistance; it is not an unassisted rep.

Playback uses frame delta time, controlled cosine/smoothstep interpolation and
per-recipe durations rather than one universal 3.6-second loop. Holds do not run
a continuous render clock. Endpoint inspection, slow playback, dragging the camera,
four camera presets, muscle maps and reduced motion remain available. Camera
envelopes include both mirrored sides and the eccentric reset; camera rotation
does not regenerate the native body VBO.

The eight additions are **Arm swings, Alternating knee hug, Standing leg swing,
Cat-cow, Lateral lunge, Single-leg calf raise, Standing quadriceps stretch and
Seated hamstring stretch**. Each has its own authored trajectory or hold, recipe,
three-step guide, target regions, purpose and tracking behavior. Cat-cow uses a
curved torso surface with cervical pitch while keeping palms and knees fixed;
its breathing cue follows rounding/release. New “Gentle Mobility Warm-up” and
“Lower Body Recovery” templates are additive. Warm-up/cooldown selection in workout
preparation discovers the new entries through the existing purpose filter.

## Performance work

- Closed palm/thumb geometry replaces two dense hand spheres. The released geometry budget supports the clearer face, clothing and trainers. A measured economical mesh tier reduces torso, limb and joint tessellation while preserving targets and animation paths; the existing pacing controller selects it under sustained pressure. No textures or animation files were
  added to this procedural system, so texture/keyframe compression is not applicable.
- Authored guides, muscle targets and expanded-catalog lookup metadata are built
  once. Rendering no longer constructs their lists and sets every frame.
- Android mesh generation, conservative framing, buffer upload and GL drawing
  remain on one owned worker. Requests are coalesced; cosmetic camera/side changes
  reuse geometry when the position is unchanged. Mirroring is a shader uniform.
- Library thumbnails now rasterize asynchronously on a dispatcher limited to two parallel jobs. Only the current 12-row page is retained, with at most 224 × 224 pixels per thumbnail; scrolling draws cached images instead of rebuilding/projecting 12 mannequins on the UI thread.
- The Canvas fallback now prepares projection, sorting and paths asynchronously,
  retaining the last completed frame while the next one is prepared. iOS uses
  this shared path; iOS runtime performance is not verified on this Windows host.
- Only the active model is built for playback. Small bounded metadata/envelope
  caches are retained; the full mesh library is never loaded. When playback is
  paused, visible and the selected budget allows it, only the next workout
  exercise's envelope can be prepared in the background.
- Existing measured-cost/delivery hysteresis selects 60/30 Hz, normal/economical meshes and a 1080/640
  maximum render dimension. Offscreen/background playback pauses; navigation
  releases the worker, VBO, program and EGL ownership. No post-processing,
  dynamic shadow maps or duplicate rendering clock was added. Model-loading gaps are excluded from sustained animation delivery statistics. A new regression test verifies that scene changes do not falsely cap playback. The TextureView stays transparent to its matching parent background until a first buffer is queued, preventing an uninitialized black rectangle.

## Verification and measurement method

`FullExerciseAuditTest` measures every entry's mesh construction, allocation,
triangles and skeleton. `ExerciseRecipeValidationTest` checks catalog/ID coverage,
unknown-name rejection, both sides, exact support/rail constraints and full cycles
at 120 samples per second. Its 145 valid exercise/side combinations have a maximum
bone-length error of **0.000002623 m**, zero closed-loop endpoint difference, and
a largest sampled joint step of **0.03798 m**. This detects discontinuities; it
does not certify joint suitability or exercise technique for an individual.

All 120 entries were also projected across front, angle, side, back and the
recipe's default view, with mirrored/reset extremes included. The 15 host contact
sheets (five positions per exercise) were visually inspected. These checks do
not replace a complete physical collision simulation or qualified form review.
The complete host suite passed **143 tests, zero failures or errors**. Debug and
release Android assemblies pass, including release vital lint. The merged release
manifest excludes the audit Activity. The final saved-data-only correction was
host-tested and built after the native runs; it does not change built-in rendering.

The debug-only `ExerciseAuditActivity` uses the actual production Android
TextureView/depth renderer. Each case waits for a first swap, records a full
cycle (or a static observation), and captures the presented start/end pixels.
Wi-Fi and mobile data are disabled during each catalog run and restored afterward.
The Activity and its Compose review dependencies are restricted to debug builds.

The baseline and normal updated run use the same headless Android 13 x86_64 AVD,
1080 × 2400 display, four virtual CPU cores, 2048 MB configured RAM and SwiftShader.
The constrained run uses two virtual cores and 2048 MB configured RAM with a dark
background. The emulator raised the requested 1536 MB to its 2048 MB minimum; `/proc/meminfo` exposed 2,013,348 KiB total. The report uses that actual constraint, not the rejected request. These are representative software-rendered stress environments,
not certified low/mid/high-range physical phone results. Static holds deliberately
have no continuous-render FPS. Detailed environments and per-case data live in
[output/exercise-audit](../output/exercise-audit).

CPU percentages cover the whole app process and are relative to one core (they
can exceed 100%). PSS covers the whole debug process, including capture overhead.
Render durations include CPU geometry/driver work and swap blocking; completed
swap FPS and intervals are not hardware presentation timestamps. GPU occupancy,
hardware GPU timer queries, battery drain and temperature were **not measured**.
The original baseline collector did not serialize swap-interval percentiles;
those fields are available only for the updated runs.

## Measured results

The comparison below uses the **same original 112 exercises**. Values are medians
of per-case measurements; render p95 is the median of each case's p95, not a
pooled global percentile. Static holds are excluded from continuous FPS/CPU cost.

| Metric | Original, four cores | Styled athlete, four cores | Styled athlete, two cores / dark |
| --- | ---: | ---: | ---: |
| Completed swaps/s | 30.005 | 29.996 | 30.005 |
| Render CPU + swap p50 / p95, ms | 4.993 / 7.296 | 5.953 / 9.576 | 8.405 / 11.131 |
| Swap interval p50 / p95, ms | Not collected | 33.299 / 36.619 | 33.356 / 36.663 |
| Process CPU, % of one core | 36.26 | 43.40 | 53.29 |
| Whole-process PSS, MiB | 87.77 | 90.60 | 56.06 |
| Selection-to-first-swap, ms | 24.83 | 64.46 | 69.69 |

The visual improvements retain approximately 30 FPS median pacing, but **are not
a universal performance improvement**. Smooth normals, the face and shaped
clothing cost additional CPU work and allocation. The first optimization stage,
before the new artwork, measured 4.860 / 7.038 ms render p50 / p95 and 33.23% CPU;
its raw `after-native-light` run is preserved separately. Memory differences
between separately booted profiles include sharing/JIT/capture effects and cannot
be attributed solely to mesh quality.

| Final catalog: all 120 cases per run | Four-core light | Two-core dark |
| --- | ---: | ---: |
| Cases rendered / expected | 120 / 120 | 120 / 120 |
| Median completed swaps/s, 110 animated cases | 29.997 | 30.004 |
| Per-case FPS range | 26.618–30.077 | 19.614–30.077 |
| Median case render p50 / p95, ms | 5.943 / 9.544 | 8.404 / 11.148 |
| Median swap interval p50 / p95, ms | 33.300 / 36.608 | 33.349 / 36.672 |
| Median process CPU, % of one core | 43.12 | 53.55 |
| Median / maximum PSS, MiB | 90.62 / 109.60 | 55.56 / 72.03 |
| Median first swap / first cold case, ms | 64.49 / 1072.41 | 69.79 / 1193.02 |
| Observed playback, seconds (excluding setup/capture) | 550.13 | 550.16 |
| First 20 / last 20 cases median PSS, MiB | 91.25 / 91.19 | 56.84 / 54.04 |

The constrained cold-boot run's first three cases measured **19.61 FPS** (barbell
bench), **20.62 FPS** (dumbbell shoulder press) and **23.39 FPS** (incline dumbbell
press). These stalls are retained in the results. Driver/CPU/swap cost rose during
them; the available measurements do not isolate GPU time or establish a precise
cause. The four-core run's lowest case was resistance-band pulldown at 26.62 FPS.
Consequently the requested uninterrupted 30 FPS minimum is **not achieved in all
observed conditions**. Both profiles settle around the intended economical pacing;
60 FPS on supported physical devices is still unverified.

Host JVM mesh construction for the original 112 entries measures the following.
These are micro-measurements, not Android frame times or peak resident memory.

| Median host metric | Original | Styled normal | Styled economical |
| --- | ---: | ---: | ---: |
| Triangles, excluding ground-shadow fan | 2968 | 2940 | 2484 |
| Build p50 / p95, ms | 0.535 / 0.596 | 0.788 / 0.900 | 0.682 / 0.779 |
| Allocated bytes per build | 328894 | 523859 | 439525 |

The economical mesh reduces median geometry by about **16% against the original**
and 15.5% against the styled normal tier while retaining the same targets, joints
and authored movement. There are no added model, texture or animation-clip assets
to compress or download. Geometry, lighting and materials remain procedural and
offline. The signed debug APK grows from **40,921,673 to 41,566,145 bytes**; this
also includes debug-only audit code, UI and measurements, not just the athlete.

![Actual Android before and after, same squat camera and theme](../output/exercise-audit/comparison/before-after.png)

The composite above uses actual native viewport captures with the same paused
bodyweight-squat pose, 35-degree view, dark theme and highlighting disabled. The
final 30 native contact sheets (15 per profile, 480 start/end PNGs) were visually
inspected alongside the 15 five-position host sheets. Native depth rendering is
cleaner than the Canvas painter fallback: some hair/overlapping-surface ordering
artifacts remain in host Canvas views. Native snapshots cover authored start/end
poses, not every intermediate frame from every angle.

Production UI checks also passed:

- Left/right changes altered actual pixels without renderer reinitialization.
- Twelve rapid in-app navigation cycles completed in 10.875 seconds and retained
  zero exercise workers after leaving the screen.
- An Android `RUNNING_LOW` memory callback left playback working. This is a trim
  callback test, not proof of behavior under an actual out-of-memory kill.
- Offscreen and background worker CPU each advanced **zero ticks over two seconds**.
- A 120-second production-screen soak retained one active exercise worker, with
  sampled PSS between **109.21 and 114.09 MiB** and no monotonic growth. No fatal
  application or GL errors were recorded. This is not an hours-long leak test.
- Search and actual raster thumbnails passed for Cat-cow, Lateral lunge and
  Standing quadriceps stretch; both new routine templates opened correctly.
- Both final 120-entry catalog runs rendered offline with no failed cases.

Raw results: [summary](../output/exercise-audit/summary.json),
[runtime checks](../output/exercise-audit/runtime/runtime-validation.json),
[library checks](../output/exercise-audit/runtime/library-validation.json),
[four-core native cases](../output/exercise-audit/athlete-light/athlete-light.json),
[two-core native cases](../output/exercise-audit/athlete-budget-dark/athlete-budget-dark.json).
The baseline 112 cases and intermediate optimization run remain available for
reinspection. No GPU occupancy or battery figures have been substituted with CPU
or FPS measurements.

The installable [final debug APK](../output/TAMO-athlete-120-debug.apk) and
[verification receipt](../output/exercise-audit/final-verification.json) accompany
this report. The receipt records the exact APK SHA-256, test counts and native
run counts. The APK is a development build, not a store-signed release.
Installing and cold-launching that final package succeeded with no fatal runtime
exception; Android reported **4997 ms** total MainActivity launch time on the
two-core emulator. That whole-app debug startup measurement is separate from the
exercise viewport's selection-to-first-swap numbers above, and does not establish
the requested freeze-free startup behavior on physical devices.

## Remaining limits

All exercises still need qualified fitness-form sign-off, especially exercise-
specific range, joint rotation, support pressure and anatomy differences. The
mannequin and equipment are stylized procedural geometry, not a soft-tissue or
physics simulation. Finite sampled camera/contact checks cannot prove absence of
every interpenetration at every possible view. Custom user-created movements need
their own authored references. Physical Android devices, iOS runtime, prolonged
thermal throttling, hardware GPU occupancy and measured battery life remain outside
the available test environment. A short software-rendered soak cannot prove the
absence of all memory leaks. The 60 FPS goal remains unverified on capable hardware.

The form references used for targeted checks include controlled pressing with
stable support and neutral wrists from [ACE chest press](https://www.acefitness.org/resources/everyone/exercise-library/19/chest-press/),
neutral grip and stable upper arms from [ACE hammer curl](https://www.acefitness.org/resources/everyone/exercise-library/10/hammer-curl/),
opposite-limb extension and neutral trunk from [ACE bird dog](https://www.acefitness.org/resources/everyone/exercise-library/14/bird-dog/),
and grounded rear-heel calf stretching from [NHS cooldown stretches](https://www.nhs.uk/live-well/exercise/how-to-stretch-after-exercising/).
The small controlled Cat-cow range and breathing direction were also cross-checked against [Health and Wellbeing Queensland](https://hw.qld.gov.au/physical-activity/cat-and-cow-stretch/). These support the checks described, not a claim of independent professional approval.

## Reproduce

```powershell
$env:JAVA_HOME='C:/Program Files/Java/jdk-21.0.12'
$env:TAMO_EXERCISE_AUDIT_LABEL='verification'
./gradlew.bat :shared:testAndroidHostTest :androidApp:assembleDebug --console=plain
# Use fresh run labels: reusing a completed label could read the earlier receipt.
python -X utf8 tools/review_full_exercise_catalog.py --label repeat-light --install --offline
# Restart the owned test AVD with -cores 2 -memory 2048 before the next command.
python -X utf8 tools/review_full_exercise_catalog.py --label repeat-budget-dark --dark --offline
# The summarizer reads the preserved before/after-host.tsv and named final runs.
python -X utf8 tools/summarize_exercise_audit.py
```

Keep the baseline APK and raw output when comparing future changes; replacing the
baseline with the new code would erase the before-and-after evidence.
