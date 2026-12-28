# Reference athlete redesign — 13 December 2026

The exercise demonstration athlete is redesigned in the existing TAMO renderer
using the supplied character references. This is an animated 3D mesh rendered
with depth testing on Android, not an image substitution. There was one shared
exercise model, not independently selectable male/female exercise rigs. That model
now follows the ponytail reference across the complete 120-entry catalog. The
separate pixel-art progression companion and profile gender data are unchanged.

## Model and materials

- A softer head, oval eyes, small nose, curved brows/smile, ears, swept dark hair
  and a tied ponytail replace the previous angular face and short scalp.
- A shaped charcoal shirt, navy shorts, warmer skin, rounded palms/thumbs and
  curved dark trainers with white soles and laces follow the reference palette.
- Upper/lower arms and thighs/calves are connected ring meshes with quadratic
  elbow/knee bridges and shared normals. The radius profiles give calves,
  forearms and thighs volume instead of using straight tapered cylinders.
- Smooth torso and neck surfaces, fitted sleeve roots and conservative matte
  lighting retain readable silhouettes on light and dark backgrounds. The final
  renderer uses the original EGL configuration, without extra multisampling,
  post-processing or shadow-map passes. A two-sample art pass was profiled and
  removed when constrained-device frame costs increased.
- Upright, face-down and supported ponytail shapes share topology and blend with
  head orientation. The floor pose falls beside the head; the supine pose lays
  outside the bench support. Backed seats route it beside the head instead of
  through the backrest. These are lightweight kinematic shapes, not a cloth
  or hair physics simulation.

The implementation is in
[ExerciseAthlete.kt](../shared/src/commonMain/kotlin/com/example/tamo/ui/ExerciseAthlete.kt).
It reuses the existing constant-length `BodyPose` skeleton, IK and exercise
recipes. Head, hair and shoe local meshes, circle samples and limb profiles are
immutable shared templates. Animation deforms/transforms vertices; it does not
load model files or create a renderer every frame. Equipment remains attached to
the same wrist and support coordinates.

## Animation, contacts and previews

All existing exercise recipes consume the new body geometry through the shared
`buildModel` entry point, including warm-ups, cooldowns, library thumbnails,
exercise pages and active workout previews. Instructions, durations, side
controls, camera presets, progress, navigation and saved records are preserved.
Anatomy-only diagrams retain their dedicated neutral geometry and labels.

The continuing exercise work retains the eight added entries: Arm swings,
Alternating knee hug, Standing leg swing, Cat-cow, Lateral lunge, Single-leg calf
raise, Standing quadriceps stretch and Seated hamstring stretch. The catalog has
106 strength, nine warm-up and five cooldown entries, with 58 routine templates
including Gentle Mobility Warm-up and Lower Body Recovery. Their authored
movement guides and purpose filters remain intact.

Palm surfaces now reach the actual floor, incline platform and wall/support pad
planes rather than treating a wrist joint as the visible contact surface. Short
skin bridges keep the wrist connected. Lifting palms ease out of the ground frame
instead of changing orientation at a hard height threshold. Plank shoulder and
forearm height were lowered together by 3 cm so the shaped forearm meets the
floor while keeping the original bone lengths. Floor-press hip/head placement and
the seated hamstring stretch's hip support were lowered to match the new visible
body surfaces. Supine planted toes face away from the hips; raised feet follow
their shin frames and ease toward a planted orientation near the floor. The
hamstring stretch uses heel contact with toes up. Bench/backrest pads were moved 1.5 cm to
fit the new rounded back/head surfaces. Camera envelopes are recalculated from
the complete animated mesh, including the ponytail and equipment, across both
mirrored sides and assisted resets.

Muscle regions follow the local limb frames. Posterior shoulder coverage and the
inner-thigh region in the wide lateral lunge were corrected for both mesh tiers.
The existing highlight colors, legend, target labels and toggle remain available.

Canvas previews/fallbacks now use a single triangle batch with interpolated
vertex lighting. This removes gaps caused by separately antialiasing every small
polygon, while avoiding thousands of individual Path draws. Preparation stays on
the existing bounded background dispatcher. Cached library images remain limited
to the current page and 224 pixels; anatomy images remain capped at 512 pixels.
The Canvas path still uses painter ordering; native Android retains true depth.

Existing coalesced renderer work, reusable buffers, visibility/lifecycle pauses,
resource release and adaptive 60/30 Hz, resolution and geometry budgets remain.
Low-RAM and two-core devices start conservatively at 30 Hz. Native uploads use a
reusable float array and one bulk buffer transfer instead of nine direct-buffer
calls per vertex. Supplied smooth normals are reused rather than recalculated as
flat normals, and the packed ground-shadow vertices are cached per exercise and
background. Camera changes still update uniforms without rebuilding the VBO.
There are no new production dependencies, downloads, textures or external models.

Playback and the debug measurement harness now share a deadline-based frame
pacer. It carries time left over between display ticks, replacing a delay that
rounded each frame independently and could undershoot 30/60 FPS on mismatched
refresh rates. It skips missed deadlines after a stall without emitting a burst.
Animation still advances using elapsed time; pause, resume and speed changes start
a fresh pacing clock. Synthetic 60/90/120/144 Hz, timestamp jitter, stalled
callbacks and clock/rate resets are covered by tests.

The live scrubber now reads phase in drawing, input and accessibility scopes
instead of passing every animation tick into Material Slider layout. Seeking
still pauses playback and uses the existing phase/position conversion. It keeps
an adjustable SeekBar accessibility node, a 48 dp touch area, RTL mapping and
keyboard adjustment. This removes per-frame track remeasurement from the UI
thread without reducing the character's animation rate.

## Verification and measurements

The final full host suite passes **154 tests, zero failures/errors/skips**. Debug
and release Android assemblies, including release vital lint, pass. The merged
release manifest excludes the debug audit Activity. Tests cover all 120 recipes,
constant-length joints, both sides, complete loops, targets at both detail levels,
camera framing, surface normals, saved-data compatibility and the existing app
features. New tests also check closed bend surfaces, soles/palms/support contact,
hair-floor/bench/backrest clearance, floor support and shoe orientation, and
continuity of the blended ponytail shapes.

For the **same 120 exercises**, median JVM mesh-build micro-measurements are:

| Metric | Previous normal | Reference normal | Previous economical | Reference economical |
| --- | ---: | ---: | ---: | ---: |
| Triangles, excluding ground shadow | 2933 | 5550 | 2476 | 4094 |
| Build p50, ms | 0.789 | 0.536 | 0.682 | 0.423 |
| Build p95, ms | 0.901 | 0.620 | 0.785 | 0.488 |
| Allocated bytes per build | 522826 | 969850 | 438408 | 740446 |

Cached local templates reduce median construction p50/p95 in this final run
despite the higher geometry budget. The economical tier uses approximately
**26% fewer triangles** than the reference normal tier. The redesign increases
allocation per deformed mesh; this is not a universal reduction in cost or memory
traffic. These warmed JVM measurements are sensitive to host load and are not
phone frame times or measured GPU time. The final host suite ran with the emulator
shut down; timing differences are not an isolated hardware speedup claim.
Per-entry data is in
[before-host.tsv](../output/reference-athlete/before-host.tsv) and
[after-host.tsv](../output/reference-athlete/after-host.tsv).

The final native review used the task-owned Android 13 x86_64 AVD, **two virtual
cores, configured 2 GB RAM, SwiftShader, 1080×2400 display at approximately 60 Hz**.
The renderer selected its economical 30 FPS budget. All **24 representative
exercises rendered offline**, including 20 animated cases and four holds; 240
actual viewport PNGs include 192 start/end/four-camera captures. One native
context was retained across the review, with zero multisampling samples. The
recorded Wi-Fi and mobile-data settings were both zero.

These are medians of per-exercise measurements, not pooled frame percentiles:

| Metric | Previous athlete, historical dark run¹ | Reference before upload optimization, 2× MSAA | Final packaged APK, light, host under pressure |
| --- | ---: | ---: | ---: |
| Completed-swap FPS, median | 30.00 | 27.83 | **21.42** |
| Render CPU/driver/swap p50 / p95, ms | 8.43 / 11.75 | 29.78 / 46.65 | 33.07 / 88.31 |
| Swap interval p50 / p95, ms | 33.37 / 37.04 | 34.55 / 55.41 | 41.21 / 98.18 |
| Whole-process CPU, % of one core | 53.84 | 112.30 | 70.76 |
| Whole-process PSS median / maximum, MiB | 52.49 / 68.66 | 99.65 / 123.50 | 56.44 / 77.86 |
| First swap after exercise selection, median ms | 70.94 | 215.83 | 425.21 |

¹ The historical previous-athlete values select the same 24 names from its
120-case run. Theme, boot/JIT/cache state and host load differ. Memory differences
between boots do not establish reduced allocation or leak freedom. The final
first-case swap took **2,493.85 ms**; subsequent-selection latency above includes
new framing/model preparation, not an external asset download.

**The final emulator run did not meet the 30 FPS target.** Its animated-case range
was **5.52–30.09 FPS**. At the recorded boot retry, the host had about 0.76 GiB
physical RAM free out of 15.20 GiB, and about 43.29 GiB of committed virtual memory.
Android exceeded the first 120-second boot deadline and later displayed a System
UI ANR. The user chose to continue with these environment limits. These timings
are retained as observed; they are not a reliable certification of physical-phone
performance. They also do not isolate the cause of the slowdown.

For transparency, intermediate runs are retained too:

| Pass | Median swap FPS | Render CPU/driver/swap p50 / p95, ms |
| --- | ---: | ---: |
| Bulk uploads, cached shadow, original EGL config | 28.60 | 16.20 / 31.06 |
| Deadline pacing, retained pixel lighting, before restart | 29.38 | 19.33 / 40.42 |
| Rejected vertex-lighting experiment | 25.63 | 29.16 / 61.00 |
| Final APK after UI fix, fresh boot under pressure | 21.42 | 33.07 / 88.31 |

The vertex-lighting alternative was slower in its measured run and was reverted.
Both the improved and slower observations remain available; no single result is
used to claim a universal speedup. The earlier four-core dark reference-art run
measured a 30.01 FPS median, but it predates the final contact and UI changes.

Native values come from real completed EGL swaps. Render durations include CPU,
driver and swap waiting; **GPU occupancy and hardware GPU execution time were not
measured**. The catalog harness excludes the production page's interactive
controls, while the separate UI checks exercise the actual page. Whole-process
CPU and PSS include the debug harness, JIT and screenshot overhead. No physical
60 FPS, minimum-30 FPS, battery or thermal certification is claimed.

Raw evidence: [final cases](../output/exercise-audit/reference-verified-light/reference-verified-light.json),
[final environment and APK hash](../output/exercise-audit/reference-verified-light/environment.json),
[host conditions](../output/reference-athlete/host-test-conditions.json),
[pre-restart retained-renderer run](../output/exercise-audit/reference-paced-light/reference-paced-light.json)
and [rejected shader experiment](../output/exercise-audit/reference-vertex-light/reference-vertex-light.json).

The initial UI checks were blocked by an actual Android **System UI ANR**.
Their failures and [dialog screenshot](../output/reference-athlete/runtime-final/ui-inspection.png)
remain in the evidence. Selecting Wait did not recover it; its observed Close app
button restarted Android's UI. After that, seeking, library previews and capture
passed. A separate final lifecycle/soak run used the corrected thread counter.

| Actual production-page check | Result |
| --- | --- |
| Scrub while playing | Paused playback, changed native pose, retained renderer; adjustable SeekBar node present |
| Left/right selection | Actual pixels changed; no renderer reinitialization |
| Rapid navigation | 12 enter/back request pairs in 13.53 s; eight viewports initialized; zero retained workers |
| Low-memory signal | Playback survived Android RUNNING_LOW callback |
| Fully offscreen / background | Zero renderer CPU ticks over each two-second observation |
| Continuous playback | 600 s requested; 606.66 s including final motion checks; one worker; no new ANR/fatal/GPU error |
| Independent motion probes | Three viewport-image comparisons changed, with positive real renderer CPU time |
| Library/previews | Cat-cow, Lateral lunge and Standing quadriceps stretch searchable with actual raster pixels |
| Added templates | Gentle Mobility Warm-up and Lower Body Recovery opened |
| Touch rotation | Paused native pixels changed; zero renderer reinitializations |

The foreground soak collected **27 PSS samples, 107.63–140.63 MiB**, ending at
129.73 MiB. Every sampled foreground interval accumulated renderer CPU time.
This demonstrates bounded observations for this run, not proof of long-term leak
freedom or real out-of-memory recovery.

Production Wall push-up telemetry contained **146 windows of 120 completed
swaps**, with median **29.2 FPS**, range **18.3–30.1 FPS**. Median per-window
render CPU/driver/swap p50/p95 was 18.13/41.76 ms. This single-case result
after System UI recovery does not replace the full 24-case results above.
Android's separate UI/RenderThread statistics recorded 21,885 frames,
50.73% janky frames, and p50/p95 30/48 ms. Frame pacing still misses the target
in this environment; no smooth-60-FPS claim is made.

**Test correction:** the earlier CPU-tick helper used Toybox's NAME column, which
returned the executable name for every thread and selected no renderer. Its zero
results were invalid. The final run uses CMD, verified against the actual
TAMO-3D thread, and validates positive foreground work plus real viewport motion.
The invalid attempts remain in the raw logs and are excluded from passing CPU
claims. The [historical audit](exercise-demonstration-audit.md) carries an erratum.

Evidence: [corrected runtime data](../output/reference-athlete/runtime-verified/runtime-validation.json),
[independent motion proof](../output/reference-athlete/runtime-verified/continuous-playback-proof.json),
[seek verification](../output/reference-athlete/runtime-retry/scrubber-validation.json),
[UI attempt history](../output/reference-athlete/runtime-retry/check-status.json),
[final check status](../output/reference-athlete/runtime-verified/check-status.json),
[UI frame statistics](../output/reference-athlete/runtime-verified/ui-gfxinfo.txt)
and [combined measured results](../output/reference-athlete/results.json).

## Review artifacts

- [Installable debug APK](../output/TAMO-reference-athlete-debug.apk), 39.71 MiB.
  SHA-256: `effba13152a97fc3a839abce6f2d20ca58fe31b3ccfee1191d15c1a4f71db768`. The final native profile and UI checks record this
  same APK hash. The unsigned release assembly also passed, including vital lint.
- [Actual before/after viewport comparison](../output/reference-athlete/before-after.png).
- [Actual live exercise recording](../output/reference-athlete/live-squat.mp4).
  Screenrecord was requested for ten seconds; the encoded clip is 8.62 seconds,
  74 frames. Body-area comparisons at five timestamps verify actual movement.
  Its 8.58 FPS capture/encoding cadence is not the native renderer FPS.
  [Video validation](../output/reference-athlete/actual-video-validation.json).
- [Host build/test log](../output/reference-athlete/release-check.log) and
  [copied test results](../output/reference-athlete/host-tests/TEST-com.example.tamo.RenderFramePacerTest.xml).


## Remaining adjustments and limits

The retained renderer was inspected using **192 native captures: start/end poses
for 24 exercises at 0/35/90/180 degrees**, arranged into 12 sheets. The final packaged APK's 192 captures were also
compared pixel by pixel and matched all 192 manually inspected captures of the
retained renderer. The selection
includes standing lifts, squats/lunges, bench and floor pressing, backed seats,
leg machines, push-ups/plank, quadruped and supine movements, assisted pull-ups,
wall support, warm-ups and static stretches. No missing character, clipped
viewport envelope or uninitialized black viewport was found in these captures.
Backrests and machine plates naturally obscure parts of the body in some rear
and front views; the angled/side views remain available for reading the motion.

Representative evidence: [standing/seated](../output/exercise-audit/reference-verified-light/four-view-sheets/views-02.png),
[floor/support](../output/exercise-audit/reference-verified-light/four-view-sheets/views-05.png),
[supine/equipment](../output/exercise-audit/reference-verified-light/four-view-sheets/views-07.png),
[mobility](../output/exercise-audit/reference-verified-light/four-view-sheets/views-08.png)
and [stretches](../output/exercise-audit/reference-verified-light/four-view-sheets/views-10.png).

No additional blocking contact correction was identified in those 24 reviewed
entries. The other **96 exercises still need individual native visual sign-off**;
they received the full automated geometry, animation and framing checks, not
an equivalent 192-view manual inspection each. Equipment and the economical hair
silhouette retain visible facets. Budget-device frame pacing remains unverified
for the catalog. The lowest final emulator cases were Bodyweight squat, Dumbbell
shoulder press and Incline push-up; those timings were collected under the
recorded host/System UI problems.

Qualified fitness-form review remains pending for the catalog. The model is
stylized, with simplified hands and kinematic hair; it does not simulate soft
tissue, finger articulation, cloth or physical hair collisions. Finite sampled
contacts and camera envelopes cannot prove that every intermediate view is free
of every interpenetration. The Canvas fallback retains painter ordering for
complex intersecting equipment, although the polygon seams and hidden-skull hair
artifact have been addressed.

Physical Android devices, iOS build/runtime, sustained thermal throttling,
hardware GPU occupancy and measured battery consumption remain unverified on this
Windows/software-GPU environment. The retained adaptive 60 FPS path is not a
physical-device 60 FPS certification. A ten-minute soak and memory-trim callback do not
prove long-term leak freedom or actual out-of-memory recovery.

One earlier rapid-navigation/resume attempt produced an actual **6,017 ms input
dispatch ANR**. Its [Android stack report](../output/reference-athlete/runtime/anr-dropbox.txt)
and [dialog capture](../output/reference-athlete/runtime/soak-inspection.png) are
retained. The main-thread sample was in live Slider measurement, with concurrent
graphics stalls and system CPU/memory pressure. The scrubber layout work was
removed, and validation now rejects ANRs and requires actual visible motion,
not just an existing renderer worker. A clean-boot repeat cannot establish that
the earlier ANR had only one cause; no blanket no-freeze guarantee is claimed.
The interrupted earlier soak is not counted as a passing long-duration test.

## Reproduce

```powershell
$env:JAVA_HOME='C:/Program Files/Java/jdk-21.0.12'
$env:TAMO_EXERCISE_AUDIT_LABEL='reference-athlete'
./gradlew.bat :shared:testAndroidHostTest :androidApp:assembleDebug :androidApp:assembleRelease --console=plain
# Use a running, owned test AVD and a fresh output label.
python -X utf8 tools/review_full_exercise_catalog.py --label reference-repeat --install --offline
# Add --exercises 'Bodyweight squat|Push-up|Barbell bench press|Cat-cow' --views --no-highlight
# for a smaller four-camera reference-art review.
```

The historical [complete exercise audit](exercise-demonstration-audit.md) and its
before/after evidence are retained separately. Its results describe that earlier
model, not this redesign.
