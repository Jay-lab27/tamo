# Faceted reference redesign — 13 December 2026

> Personal avatars have since returned to [animated 2D artwork](2d-avatar-restoration.md).
> The exercise-only 3D models and animations from this report are retained.

The latest gray/red mannequin reference supersedes the earlier rounded cartoon
and rounded industrial styles. TAMO now uses faceted male and female bodies in
the existing exercise renderer and companion system. This is animated 3D geometry,
not a reference image layered over the UI.

## Appearance and integration

- Smaller adult heads with angular brow, nose, cheek and jaw planes; the previous
  cartoon eye and smile decals are removed.
- Leaner arms and legs, coarse sculpted shoulders and triangulated torso planes.
  Shared boundary rings keep bent limbs connected. Constant triangle normals
  produce the reference's flat shading on Android and the common Canvas renderer.
- Dark graphite male and lighter alloy female defaults, charcoal training clothes,
  dark trainers, red seams, attached joint markers and surface-following thigh grids.
  Female starters use an angular, side-parted shoulder-length bob. Existing owned
  hair, clothes and accessories remain available. Headwear is rescaled to the
  smaller head, and facewear is moved from the old 145 mm depth plane to 103 mm
  so glasses do not float in front of the face. Attachment tests cover both types.
- A subdued technical floor grid and stance rings complement the existing app
  palette. Decorative guides make no claim to measure posture or weight balance.
- Both models share the existing 12-bone companion rig and the exercise pose/IK
  system. The same mesh builder supplies exercise demos, warm-ups, workout screens,
  customization and generated previews. Saved cosmetic keys, progression,
  exercise instructions, timings and navigation are preserved.

The supplied image establishes visible shape, materials and styling. Hidden
surfaces, animation and lighting are interpreted; a single raster reference
cannot establish an exact 3D reconstruction. Actual app and Blender captures are
provided for comparison.

Existing saved finishes and cosmetic choices remain selected. Use the existing
Character Studio reset control to preview the new default finish/outfit; progress
and unlock data do not need a reset.

## Motion, support and rendering fixes

The existing idle/breathing, walk, run, celebration, equip transition and exercise
animation systems are retargeted to the new geometry. Constant-length limb and
contact targets remain authoritative. The smaller head has a pose-dependent
offset in supine exercises so its scalp meets the floor rather than floating.
Bob depth compresses against backed seats and benches. Inclined bench clearance
is tested against the actual support-plane normal rather than world height.
The quadriceps-stretch default camera changes from 65° to 35° after native
inspection showed the support rail obscuring the body at the steeper angle.

Tiny facial and joint triangles exposed a normal-normalization defect: the old
general vector helper clamped their denominator. Polygon normals now normalize
from squared magnitude, keeping small valid triangles at unit length. Triangle
winding is aligned with the original outward normals before flat shading.
The animated conversion sums each source face's expected normal once and computes
triangle normals directly from scalar components. It avoids temporary index lists,
mapped vertex lists and repeated vector sums inside the per-triangle hot path.
The earlier timing run is retained separately so an intermediate regression is
not hidden by reporting only the final measurement.

The economical torso retains 12 sides to preserve separate central and lateral
back-muscle regions. Limbs use eight sides at that tier and twelve otherwise;
shoulders, faces and hair use deliberately sparse geometry. Red thigh guides have
enough width and clearance to remain readable at the mobile surface resolution.
Target-muscle highlighting still follows each exercise and remains switchable.

Runtime rendering remains offline and textureless for the body, with no added
dependencies, post-processing, physics simulation or per-frame model loading.
The existing asynchronous mesh preparation, bounded mesh/poster caches, native
VBO reuse, latest-request coalescing, visibility pause, delta-time animation and
adaptive 30/60 Hz pacing are retained. A wardrobe transition briefly draws two
meshes, then releases the previous GPU buffer.

## Editable assets

The connected Blender studio is regenerated from the exact application bind
geometry and animation matrices. Both bodies share an armature datablock, four
animation actions, editable IK controls and eight driven joint-correction keys
per body. Authoring controls and corrective keys remain in the `.blend`; the
portable GLBs contain vertex-colored, textureless skins and baked clips.

| Asset | Previous | Faceted reference |
| --- | ---: | ---: |
| Male base triangles | 3,838 | 2,304 |
| Female base plus default hair triangles | 4,050 | 2,333 |
| Male native packed stream | 460,560 bytes | 276,480 bytes |
| Female native packed stream | 486,000 bytes | 279,960 bytes |
| Male portable GLB | 258,964 bytes | 431,084 bytes |
| Female portable GLB | 269,696 bytes | 436,916 bytes |

Native triangle/stream budgets shrink about 40% for male and 42% for female.
Flat shading requires split normals at hard edges, so the authoring GLBs have more
exported vertices and larger files despite fewer triangles. They are optional
portable assets; the app uses packed procedural geometry and does not load these
GLBs. No texture downloads or new decoder are introduced.

Both portable skins have 12 joints, no image payload, normalized weights and unit
normals (maximum length error below 1.1e-7). Idle is 3.8 s, Walk 3.2 s, Run 2.5 s,
and Celebrate 3.2 s. Looping clip endpoint errors are below 0.001; Celebrate is a
one-shot. IK constraints are baked for portability rather than silently exported
as unsupported constraints.

- [Editable studio](../assets/characters/industrial/TAMO_Industrial_Studio.blend)
- [Male GLB](../assets/characters/industrial/TAMO_Male.glb)
- [Female GLB](../assets/characters/industrial/TAMO_Female.glb)
- [Actual Blender render](../output/faceted-reference/blender-reference.png)
- [GLB validation](../output/faceted-reference/glb-validation.json)

Previous APK and Blender source snapshots are retained in
`output/faceted-reference/previous-debug.apk` and `previous-studio.blend`.
Earlier reports describe their own builds; they are not performance evidence for
this version.

## Validation and measured performance

Android debug assembly and release Kotlin compilation succeeded. An intermediate
shipping suite passed 170 tests and detected one stale baked-camera assertion
after the guide offset changed. All 120 camera envelopes were regenerated; the
strict equivalence test then passed. Original failure XML and focused rerun XML
are retained separately. The final optimized full suite passed **171 tests**;
the subsequent accessory/camera update passed all **10 relevant tests**, including
all nine industrial athlete checks. Debug assembly and release Kotlin compilation
passed after these final changes. The latest results still cover 171 unique test
methods with zero remaining failures/errors. Exported bind positions, normals,
colors, bone IDs and hair are exactly equal before and after the allocation fix;
see [geometry equivalence](../output/faceted-reference/geometry-equivalence.json).

Checks cover catalog recipes, both sides, loop seams and rigid limb lengths;
sampled camera envelopes including mirrored/reset extremes; floor, bench, palm,
shoe and backrest contacts; economical muscle coverage; every owned cosmetic and
a mixed accessory load; finite unit normals; 30/60 Hz companion transitions;
save/restore and onboarding behavior. They verify mechanical constraints, not
professional biomechanical approval.

The following are actual sequential emulator runs, after Gradle and Blender
rendering finished. The baseline is the archived previous industrial APK, SHA256
`bc192c419dbd48c0a7a201d250273b5ed7b9d9e23d39e8c07a2e4162ff849fc5`.
The final APK is SHA256
`d0a03abd87770385557a36ff5be9a5cad00c70a255fe807fc2855a994ede5686`.
[Raw measurements](../output/faceted-reference/performance-summary.json),
[tables](../output/faceted-reference/performance-tables.md) and
[host constraints](../output/faceted-reference/performance-host.json) are retained.

Six cases were rendered offline for each type: Barbell squat, Seated dumbbell
shoulder press, Barbell bench press, Push-up, Cat-cow and Standing quadriceps
stretch. The static stretch renders on demand and is excluded from FPS/CPU
medians; the table summarizes the other five short observation windows.

| Exercise metric, median across moving cases | Previous female | Faceted female | Faceted male |
| --- | ---: | ---: | ---: |
| Native completed swaps/s | 29.99 | 29.71 | 29.69 |
| Swap interval p95 | 51.37 ms | 46.51 ms | 46.07 ms |
| Render CPU + swap p50 | 22.37 ms | 18.19 ms | 18.08 ms |
| Render CPU + swap p95 | 37.01 ms | 32.35 ms | 33.56 ms |
| Whole-app CPU, one-core scale | 114.29% | 104.72% | 105.29% |
| Whole-app PSS | 98.24 MiB | 91.21 MiB | 90.93 MiB |
| Cold first swap, first case | 1356.55 ms | 1353.73 ms | 1264.17 ms |
| Later first swaps, median | 40.33 ms | 30.19 ms | 35.15 ms |

Female render/swap p50 improves about 19%, with lower CPU and observed PSS.
Native FPS medians are slightly lower, and the p95 swap interval still exceeds
the 33.3 ms budget. The female cold case reached only 25.79 swaps/s. **A stable
30 FPS minimum is not achieved throughout these runs.** First-swap latency
includes context/first-model startup in the debug audit activity, not an input
latency measurement in the production UI.

The intermediate guide-only build reached 28.02 median female swaps/s and
25.56 ms median render/swap p50. Those raw results and its APK are retained under
`faceted-after-*` audit labels and `guide-only-debug.apk`; they are not substituted
for the optimized final build. Host variability prevents attributing every timing
difference to one code change.

| Running companion, 5 s warm-up + about 32 s observation | Previous | Faceted |
| --- | ---: | ---: |
| Native completed swaps/s, median | 45.50 | 30.00 |
| Observed native window range | 29.5–58.9 | 29.3–57.8 |
| Render CPU + swap p50 | 3.81 ms | 2.75 ms |
| Render CPU + swap p95 | 13.07 ms | 7.07 ms |
| Whole-app CPU, one-core scale | 81.69% | 80.21% |
| Whole-app PSS, median | 106.00 MiB | 103.16 MiB |

The existing adaptive controller requires 240 consecutive frames below 11 ms to
promote from 30 to 60 Hz. It stayed at 30 Hz longer in the final observation;
the lower FPS median is reported rather than presented as a speed increase.
Its per-frame cost improved, and final motion remained active with one native
worker. Native swaps are distinct from UI frame delivery. Render/swap durations
include driver waiting and are **not GPU occupancy**. CPU percentages include
the whole application and may exceed 100% on a two-core emulator.

| Production You/Wardrobe stress test, 12 navigation pairs | Previous | Faceted |
| --- | ---: | ---: |
| Observed HWUI frames | 207 | 182 |
| Janky frames | 84.06% | 86.26% |
| UI frame p50 | 77 ms | 93 ms |
| UI frame p95 | 350 ms | 400 ms |

**UI responsiveness did not improve in this comparison and the target remains
unmet in this environment.** These are Android gfxinfo timings for rapid
production navigation, including 30 Hz idle-character updates. They cannot be
replaced with the more favorable native render timings. Both builds show high
jank on SwiftShader; physical-device profiling is needed to establish how much
comes from the application versus the software-rendered host environment.

Final production interaction and stress checks passed:

- Paused female→male→female exercise switching reproduced exactly the same body
  pixels and kept one native renderer initialization. All four camera presets
  were captured. The active exercise worker used 98 CPU ticks over two seconds;
  the same worker used zero ticks after scrolling offscreen.
- Twelve rapid exercise navigation pairs created eleven contexts (one request was
  canceled before initialization) and left zero exercise workers after returning.
  Six wardrobe navigation pairs produced no worker growth. No renderer failure,
  fatal exception or application ANR was observed in these checks.
- Both source variants were verified as actual native mesh uploads. Twelve gender
  switches and twenty randomized outfit changes kept the same native context;
  four rotation gestures were captured. Run animation changed actual body pixels.
- A `RUNNING_LOW` memory trim followed by another outfit change survived. A fresh
  character loaded with both Wi-Fi and mobile data disabled; original settings
  were restored. The active companion used 20 worker ticks over two seconds and
  zero ticks in the background.
- Continuous Run lasted 124.05 seconds with one native worker and verified motion
  at the end. Whole-app PSS ranged from 102.30 to 108.09 MiB, ending at 105.27 MiB.
  This bounded short observation is not proof against long-duration leaks.

An initial navigation-harness attempt queried the cold Progressions screen before
its expected entry appeared. A subsequent live dump confirmed the entry was
present. The harness now polls screen readiness for up to eight seconds; the
verified rerun passed. The original failed attempt is retained under
`output/industrial/faceted-final-integration` and is not erased.

Two actual recordings show animated female and male squats with a live model
switch. The original 1080×2400 recording encoded 68 frames in 10.20 seconds
(6.66 capture FPS). A second Android recording at 540×1200 encoded 222 frames in
11.30 seconds (19.64 capture FPS), with the app still rendering at its normal
1080×2400 display size. Both segments independently show changing body pixels.
The gallery uses the smaller recording for clearer motion review. **These are
encoder/capture rates, not native renderer FPS measurements.**

The installed final APK hash was verified against the review artifact. The app
was left backgrounded with zero render-worker CPU ticks over a final two-second
check; the existing emulator remains running. See
[installed verification](../output/faceted-reference/final-installed-verification.json).

## Limits and remaining exercise review

The available Android environment is a 2-core, 2 GiB x86 emulator using SwiftShader
on a Windows host with roughly 1 GiB of free physical RAM during full validation
and 2.43 GiB in the retained pre-measurement snapshot.
GPU occupancy, device energy draw and thermal behavior cannot be measured here.
Short emulator runs and a low-memory trim are not proof of leak-free extended use
or physical-device 30/60 FPS compliance. iOS cannot be built or run on this host.

All catalog entries inherit the updated geometry and automated mechanical checks.
Manual visual review covers representative standing, seated, supine, prone,
quadruped and single-leg movements. The remaining catalog entries still need
individual human form review (the other 114 entries), especially cable/machine equipment and assisted
eccentric resets. Automated joint/contact checks do not certify exercise technique.
All owned cosmetic meshes and a mixed load pass attachment/bounds checks, but
every shop-item combination has not been manually inspected in animation.

## Reviewable output

- [Updated debug APK](../output/TAMO-faceted-reference-debug.apk), 41,937,545 bytes.
- [Actual app capture gallery](../output/faceted-reference/gallery.html).
- [Actual animated exercise recording, smaller capture](../output/faceted-reference/mobile-video/actual-exercise-animation.mp4)
  and [original full-resolution capture](../output/faceted-reference/actual-exercise-animation.mp4).
- [Final full-suite XML](../output/faceted-reference/optimized-test-results/TEST-com.example.tamo.ExerciseRecipeValidationTest.xml)
  and [final accessory/rig XML](../output/faceted-reference/accessory-camera-test-results/TEST-com.example.tamo.IndustrialAthleteTest.xml).
- [Final native navigation checks](../output/industrial/faceted-final-integration-verified/integration.json)
  and [companion stress/soak checks](../output/industrial/faceted-final-runtime/runtime.json).

## Main implementation files

`ui/FacetedAthlete.kt`, `ui/ExerciseAthlete.kt`, `ui/ExerciseDemonstration.kt`,
`ui/BakedExerciseBounds.kt`, `ui/IndustrialCharacterUi.kt`,
`character/CharacterAppearance.kt`, Android `ExerciseViewport.android.kt`,
`ui/AuthoredExerciseAnimations.kt`, `tools/build_industrial_blender.py`, and the
athlete, muscle and onboarding tests.
