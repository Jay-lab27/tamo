# Industrial male and female athletes — 13 December 2026

> Historical rounded-industrial build. The later [faceted reference redesign](faceted-reference.md)
> replaces its current Blender/GLB assets. Measurements below belong only to the
> APK identified in this report; the archived studio is under `output/faceted-reference`.

Implemented in TAMO's existing Compose/native GLES character and exercise system.
The supplied industrial mannequin brief supersedes the earlier warm skin/navy
exercise art direction. This is actual animated 3D geometry, including thumbnails
rasterized from the same model, rather than an image placed over the viewport.

## 1. Blender modeling and topology blueprint

The connected Blender 5.3.1 studio contains male and female bodies, a shared
12-bone armature datablock, hand/foot IK controls, four shared animation actions,
body proportion shape keys and eight driven corrective keys per body. The original
Blender Scene is preserved in the file; work is in `TAMO Industrial Studio`.

| Asset | Geometry / storage |
| --- | --- |
| Male base body, head and trainers | 3,838 triangles; 2,060 welded authoring vertices |
| Female base body, head and trainers | Same ordered topology and vertex count |
| Female ponytail | 212 additional triangles |
| Native male companion base stream | 460,560 bytes; position, normal, color and bone ID |
| Native female companion base stream | 486,000 bytes |
| Male portable GLB | 258,964 bytes; one mesh, 12 joints, four clips, zero images |
| Female portable GLB | 269,696 bytes; two meshes, 12 joints, four clips, zero images |

The procedural ring surfaces retain rounded joints and smooth split normals with
subtle polymer segmentation at elbows and knees. Male shoulders taper to a smaller
waist; female waist and hip profiles differ without changing foot anchors or limb
lengths. The male wears a sleeveless performance tank and shorts; the female wears
a bra and high-waisted shorts. Both use charcoal finishes, red seams, neutral
faces, dark hair and dark trainers with pale soles. Coach ponytail shapes adapt
kinematically to standing, prone, supine and backed-seat poses; no hair simulation
or physics dependency is added.

All existing hair choices remain distinct: male crop, sweep and fade use separate
cached crown/temple shapes; female bob, long hair, ponytail and bun retain their
individual volumes. A regression check prevents the choices from collapsing to
the same mesh. Equipment and resistance bands also use neutral industrial colors.

The Blender source is generated from the exact native bind geometry exported by
`IndustrialAthleteTest`, not an unrelated concept model. Coordinate conversion is
app X-right/Y-up/Z-front metres to Blender X/-Y/Z-up. The bone order is head, root,
upper arms, upper legs, forearms, lower legs and feet. IK constraints have influence
zero during baked FK playback and can be enabled for manual authoring. Corrective
keys cover shoulders, hips, elbows and knees, driven by local rotation magnitude.
They remain in the editable .blend. Native rendering instead uses normalized
blended rotations around shared joint pivots to retain joint volume.

Blender shader: vertex color `tamoColor` to Principled Base Color, roughness 0.76,
metallic 0.05, specular IOR level 0.28. A scalar `engagement` attribute drives a
small red emission term (strength 0.22); the studio sample demonstrates quads and
glutes. The app supplies per-exercise anatomical masks for all 120 registered
movements, with interpolated vertex colors, primary/supporting red intensities and
a subtle phase-based emission. Clothing seams remain visible with highlights off.
This is a schematic muscle map, not measured muscle activation.

Idle breathing, walk, run and finite celebration use delta time, damped transitions
and a continuously integrated gait phase. Locomotion is an in-place preview:
stance feet stay fixed while swing feet lift; it does not claim world travel.
Equip changes retain animation time and use a short acknowledgement/crossfade.
Reduced-motion mode stays static. The four Blender actions are actual app matrix
samples at 30 Hz, with quaternion interpolation; exercise recipes remain runtime
IK-driven rather than claiming 120 baked GLB actions.

## 2. Lighting and camera rig

The editable studio uses these area lights, aimed at (0, 0, 0.95) metres. RGB
colors are specified directly; no estimated color temperatures are presented as
measurements.

| Light | Position, Blender metres | Energy | RGB | Size |
| --- | --- | --- | --- | --- |
| Cool key | (-2.8, -3.0, 4.0) | 180 W | (0.91, 0.95, 1.0) | 3.0 m |
| Neutral fill | (3.0, -1.5, 2.4) | 80 W | (1.0, 1.0, 1.0) | 3.4 m |
| Pale red/white rim | (-1.2, 2.5, 3.0) | 300 W | (1.0, 0.92, 0.93) | 2.0 m |

The 60 mm studio camera is at (3.2, -5.4, 2.6), aimed at (0, 0, 0.95).
EEVEE output is 1200 square with 128 render samples. The world is black.
The app approximates the studio with inexpensive key/fill dot products and a
white rim term. Matte lighting and small emission terms run at mesh vertices and
interpolate across triangles, matching the Canvas approach and avoiding repeated
lighting/normalization per pixel. There are no shadow maps, bloom, screen-space
effects or live IBL.

The exercise camera retains complete-motion/equipment envelopes and adds a
small shared male/female margin. Seated, standing, supine and floor demonstrations
therefore use stable framing. Touch orbit is continuous, with immediate drag
updates and short preset transitions; Front, Side, Back and 45° ISO are available.
Black stages use cached rings/dots and a small tempo-responsive red marker.

All 120 built-in camera envelopes are now bundled in a 14,070-byte generated
Kotlin table. Device startup no longer constructs 17–50 full poses just to find
each exercise's camera bounds. The authoring test recalculates every envelope
from the complete geometry and compares it exactly to the bundled value; custom
geometry keeps the asynchronous conservative fallback. Camera framing itself is
unchanged. Regenerate with `tools/build_exercise_bounds.py` after intentional
geometry/recipe changes.

## 3. Export and mobile integration

- [Editable Blender studio](../assets/characters/industrial/TAMO_Industrial_Studio.blend),
  [male GLB](../assets/characters/industrial/TAMO_Male.glb) and
  [female GLB](../assets/characters/industrial/TAMO_Female.glb) are authored assets.
  GLBs contain portable vertex-color matte materials, skinning and Idle/Walk/Run/
  Celebrate clips. Authoring-only correctives and alternate body shapes are omitted
  from these compact exports; arbitrary Blender attribute emission is not portable
  glTF, so the app implements the engagement shader itself.
- TAMO consumes the corresponding shared native geometry directly. GLBs are not
  decoded on every launch or frame. No new engine, Draco runtime or remote service
  is added. Draco is deliberately disabled for these already-small interchange
  files. The existing renderer needs no 2K texture bakes: these base surfaces are
  textureless; existing owned cosmetic pattern data comes from the local 360,345-byte
  character atlas. No speculative textures or fake baked maps are delivered.
- One normal companion draw call uses a cached static VBO and 12 bone matrices;
  an outfit transition temporarily uses two draws and releases its retired buffer.
  The exercise mesh/equipment/stage share one draw, with bulk vertex uploads and
  cached topology, local head/shoe meshes and floor geometry. Interpolated muscle
  masks are evaluated once per shared ring vertex, avoiding four repeated
  region/material evaluations and Pair/map allocations for every quad. Camera-only changes
  reuse the current mesh upload.
- Mesh preparation and preview rasterization run on bounded background dispatchers.
  Slow Canvas preparation conflates incoming requests, allowing each prepared frame
  to complete instead of repeatedly cancelling it. Native workers also retain only
  the latest request. Cached startup posters prevent an empty character stage.
- The companion mesh cache stays at four looks / 3 MiB; poster cache holds at most
  sixteen 160×224 images (about 2.2 MiB). Memory trim clears caches. Native lifecycle
  callbacks release VBOs, programs, surfaces and workers. Invisible/background
  characters stop animation updates and drawing.
- Render budgets use observed CPU/driver costs, hysteresis and 30/60 Hz pacing;
  companion resolution caps are 640/960 pixels. Idle stays at 30 Hz. Existing
  exercise resolution/geometry adaptation remains active. No claim is made that
  CPU/swap timing is GPU occupancy.
- The dot-matrix Male/Female pill is shared by exercise and Character Studio.
  Exercise selection persists independently of profile gender and companion style.
  Gender changes retain rep phase and timing; wardrobe changes retain the same
  renderer. Existing save enum keys, cosmetic ownership and progression are retained.
  Existing clothing/color choices are restyled into the industrial palette.
- The same mannequin factory covers the 120 exercise entries, warm-ups, cooldowns,
  previews and workout screens. Existing movement instructions, timing, side
  controls and routine navigation are preserved. The eight previously added
  movements and 58 routine templates remain available.
  These include Arm swings, Alternating knee hug, Standing leg swing, Cat-cow,
  Lateral lunge, Single-leg calf raise, Standing quadriceps stretch and Seated
  hamstring stretch. Catalog totals are 106 strength, nine warm-up and five cooldown
  entries, including Gentle Mobility Warm-up and Lower Body Recovery routines.

Reproduction: run the Android host tests to write
`output/industrial/authoring/athlete-source.json`; in Blender run
`tools/build_industrial_blender.py` with `runpy.run_path`, then `build_scene()`,
`bake_animations()`, `export_assets()` and `save_blend()`. Only tagged generated
athletes in the dedicated collection are replaced.

## Validation and remaining limits

The complete final host suite passed **170 tests, zero failures/errors/skips**. Debug APK
assembly and release Kotlin compilation passed. Test XML is retained under
`output/industrial/full-final-test-results`; the final full-suite receipt is
`output/industrial-full-final-tests.log`. Checks include all 120 exercises at
multiple phases for both variants/mesh tiers, camera containment, floor/support
contacts, muscle coverage, all cosmetic catalog looks, joint normals, matrix
rigidity, 30/60 Hz planted-foot behavior and reduced-motion stability.
The final follow-up subset covers 25 tests, including hairstyle identity, all
186 catalog/starter/mixed looks across both types and the complete exercise
variant/muscle checks. The largest checked equipped mesh is 6,020 triangles /
722,400 bytes. The focused follow-up receipt is `output/industrial-bundled-framing-tests.log`, with XML
in `output/industrial/bundled-test-results`. The added camera-envelope checks and
exported-animation boundary test passed.
The final native shader build passed in `output/industrial-vertex-lighting-build.log`;
shader linking/drawing is validated on the emulator, rather than inferred from a
host compilation alone. `tools/check_industrial_assets.py` validated both GLBs:
12 joints, normalized weights/normals, four nonempty clips and finite geometry.
Loop endpoint error is at most 0.00000212 for the sampled export channels; clip
lengths are exactly 3.8 s idle, 3.2 s walk and 2.5 s run within float precision.
The 3.2 s celebration is a one-shot clip. The export pipeline uses consistent
30 Hz pre-roll and zero-based frames to avoid filter transients or an extra hold
frame at the loop seam.

Actual native companion testing passed 12 gender switches and 20 outfit changes
without context recreation, four orbit gestures, changing body pixels during Run,
fresh offline loading and low-memory trim recovery. A positive control observed
17 render-worker CPU ticks in two seconds while active; the background interval
observed zero. An earlier design-pass run lasted 123.77 seconds with one worker and
12 PSS samples spanning 104.92–121.72 MiB; final PSS was 104.93 MiB. No native
rendering errors or fatal exceptions were recorded. These observations bound this
test; they do not prove absence of every possible memory leak.

Before/after exercise and native companion measurements are recorded separately
in `output/industrial` and `output/exercise-audit/industrial-*`. They use the
preserved previous APK and the final redesigned APK on the same 2-core, 2 GiB
SwiftShader AVD. The tables below retain their actual measured values and include
results that did not improve.

Physical low/mid/high-range Android, hardware GPU occupancy, battery drain and
iOS compilation/device playback are unavailable in this Windows environment.
The host has severe memory pressure; emulator performance cannot certify stable
30/60 FPS on phones. iOS uses the improved shared Canvas preparation path, but is
unverified. Simulated RUNNING_LOW callbacks are not physical out-of-memory stress.
Cosmetics retain atlas identity on the shared volume; bespoke cloth simulation,
independent garment sculpting and full cloth collision are not implemented.
All catalog movements inherit the redesign and geometry checks; exhaustive
professional biomechanical review of every exercise remains pending.

The exact final APK also completed **120.48 seconds** of sustained Run
playback after warm-up, with one render worker, changing body pixels at the end
and 23 PSS samples spanning 105.17–120.85 MiB
(final 105.41 MiB). Raw observations are in
`output/industrial/final-sustained-playback`. These are short sustained tests,
not a physical-device endurance or battery certification.

The final native integration run also passed a paused female→male→female pose
roundtrip with zero changed body pixels and one renderer initialization; all four
camera presets; 12 rapid exercise enter/back pairs (10 initialized, zero retained
exercise workers); and six wardrobe navigation pairs without worker growth.
Active exercise work produced 86 CPU ticks over two seconds; offscreen work
produced zero. The final customization pass repeated 12 gender switches and 20
outfit changes with one context, survived a RUNNING_LOW callback and loaded
offline. System/native logs contain no TAMO ANR, fatal exception or renderer error
for these runs. See `production-integration-efficient` and `native-companion-efficient`.

## Measured performance

| Exercise metric | Previous female | Redesigned female | Redesigned male |
| --- | ---: | ---: | ---: |
| Swap FPS, median | 29.98 | 29.97 | 29.97 |
| Swap interval p95, median | 42.70 ms | 40.02 ms | 39.51 ms |
| Render CPU + swap p50, median | 10.21 ms | 11.30 ms | 10.18 ms |
| Render CPU + swap p95, median | 22.64 ms | 17.13 ms | 14.63 ms |
| App CPU, one-core scale | 73.61% | 82.79% | 78.35% |
| App PSS, median | 91.76 MiB | 91.46 MiB | 91.22 MiB |
| Cold first swap, first exercise | 2209.48 ms | 872.19 ms | 901.59 ms |
| Later first swaps, median | 123.65 ms | 23.69 ms | 32.97 ms |

Static quadriceps hold renders on demand and is excluded from FPS summaries. The moving cases are Barbell squat, Seated dumbbell shoulder press, Barbell bench press, Push-up and Cat-cow. Figures summarize five short cases; individual observations and startup costs remain in the raw JSON.

| Native companion metric, Run | Previous | Redesigned |
| --- | ---: | ---: |
| Swap FPS, median | 59.60 | 59.60 |
| Observed FPS window range | 57.7–60.3 | 30.0–60.1 |
| Render CPU + swap p50 | 4.24 ms | 3.60 ms |
| Render CPU + swap p95 | 7.85 ms | 8.12 ms |
| App CPU, one-core scale | 96.99% | 86.84% |
| App PSS, median | 109.65 MiB | 108.21 MiB |

Companion measurements follow five seconds of warm-up and last about 31 seconds. Adaptive 30→60 Hz promotion may appear in the range. CPU/swap durations include driver blocking and are not GPU occupancy.

Final APK SHA256: `bc192c419dbd48c0a7a201d250273b5ed7b9d9e23d39e8c07a2e4162ff849fc5`.

| Scripted You / Wardrobe UI, 12 navigation pairs | Previous | Redesigned |
| --- | ---: | ---: |
| Observed Java/HWUI frames | 248 | 249 |
| Frames marked janky | 70.56% | 64.66% |
| UI frame p50 | 57 ms | 65 ms |
| UI frame p95 | 250 ms | 200 ms |

These are Android gfxinfo UI timings from the same production navigation loop, including 30 Hz idle-character updates. They are distinct from native swap cadence. High UI jank remains on this software-GPU emulator; neither a smooth-phone claim nor a claim that every UI target passed is warranted.


The richer female exercise model still uses more app CPU than the previous
exercise model (82.79% versus 73.61% on a one-core scale in this run), and its
median render/swap time rises by about 1.1 ms. The redesigned male is closer to
the previous median. The tradeoff keeps the additional anatomical shading and
clothing detail within the selected 30 Hz budget in most observed frames, while
reducing the measured p95 render/swap costs, startup work and transient allocations.
Cold-start/OS scheduling outliers still occur. Native swap completion is not a
guarantee that every frame reached the display on time.

UI results are mixed: the matched navigation test reduces the fraction marked
janky and improves p95, but p50 worsens. **The UI responsiveness target is not
certified in this environment.** High jank is present in both builds, and its
physical-device impact needs hardware profiling. It is not hidden by a synthetic
FPS figure. GPU occupancy and battery draw were not available and are not invented.

## Reviewable output and evidence

- [Final debug APK](../output/TAMO-industrial-athletes-debug.apk), installed on the test emulator.
- [Actual native capture gallery](../output/industrial/gallery.html).
- [Actual animated exercise recording](../output/industrial/actual-exercise-animation.mp4).
  Android screenrecord encoded 140 frames / 10.9125 seconds (12.83 capture FPS),
  including a live gender switch. Body-only changes were verified independently
  for female and male segments. Capture/encoding cadence is separate from native
  rendering measurements; this recording is animation evidence, not a 60 FPS claim.
- [Editable Blender file](../assets/characters/industrial/TAMO_Industrial_Studio.blend),
  [male GLB](../assets/characters/industrial/TAMO_Male.glb),
  [female GLB](../assets/characters/industrial/TAMO_Female.glb) and
  [GLB validation](../output/industrial/glb-validation.json).
- [Raw before/after performance summary](../output/industrial/performance-summary.json),
  [UI comparison](../output/industrial/ui-comparison/comparison.json) and
  [actual-video validation](../output/industrial/actual-video-validation.json).

Representative visual checks covered Barbell squat, Seated dumbbell shoulder
press, Barbell bench press, Push-up, Cat-cow and Standing quadriceps stretch for
both types. No new contact/framing defect was confirmed in these captures. The
other 114 catalog entries inherit the model and automated geometry/coverage checks;
their individual professional form review, particularly complex machines/cables
and assisted eccentric resets, remains open. No unobserved exercise is claimed to
have passed a manual biomechanical review.

Primary implementation files are `ui/ExerciseAthlete.kt`,
`ui/ExerciseDemonstration.kt`, `ui/BakedExerciseBounds.kt`,
`character/IndustrialCharacterMesh.kt`, `character/IndustrialCharacterMotion.kt`,
`character/IndustrialCharacterCanvas.kt`, `character/CharacterScene.kt`,
`character/CharacterPreview.kt`, `character/CharacterAppearance.kt`,
`character/CharacterEditor.kt`, the platform viewport implementations and
`ui/IndustrialCharacterUi.kt`. Existing save keys and progression logic are retained.
No new runtime dependencies were introduced.
