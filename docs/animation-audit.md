# Exercise animation review — 0.5.1

The catalog contains 82 locally authored exercise demonstrations. This review
corrects procedural animation and rendering errors; the demonstrations remain
illustrative movement guides requiring qualified movement-content review before
a public release.

## Corrected mechanics

- All movements use the same skeleton: torso 0.51, upper arms 0.30, forearms
  0.29, thighs and shins 0.45 model units. Two-bone inverse kinematics keeps limb
  lengths constant through the full cycle instead of stretching cylinders.
- The landmine T-bar row uses a fixed rear anchor and a 1.85-unit rigid shaft.
  Hands follow the 1.48-unit handle radius; the plate sleeve stays 1.70 units
  from the pivot. The plate is mounted along the shaft in front of the lifter.
- Push-ups, planks and inverted rows keep a continuous leg/trunk line. Knee and
  incline variants have separate support geometry. Bridges keep the head above
  the floor; hip thrusts retain shoulder support against the bench.
- Triceps extensions, pushdowns, flies and deadlifts use reachable hand paths.
  Shrugs elevate the shoulder joints without lengthening the torso.
- Smith bars remain on fixed vertical rails. Leg-extension, seated-curl and
  lying-curl knees stay at their mechanical pivots, including near extension.
  Rollers follow the shin; chest-press and pec-deck handles follow lever arcs.
- One-arm rows retain the supporting palm and knee on the bench. Preacher-curl
  arm and pad placement were adjusted together. Pulldowns have a crossbar and
  thigh restraint; seated rows have a centered cable and foot supports.
- Pull-ups, chin-ups, dead hangs and hanging knee raises retain a fixed grip on
  the bar through the cycle. Shoulder presses reach a full overhead position.
- Calf raises rotate a rigid foot around a planted toe. Seated variants place
  the toes on the platform. Foot geometry no longer stretches during heel lift.
- The camera fits the full movement/equipment envelope at each selected angle.
  Its framing stays fixed through a repetition, avoiding frame-to-frame zoom.

## Android renderer

The large demonstration uses an original OpenGL ES 2.0 mesh renderer hosted in
a TextureView. A 24-bit depth buffer resolves overlapping limbs, bars, plates
and machine surfaces. Perspective projection, mesh normals, directional shading
and a ground shadow provide depth. Mesh construction and EGL rendering run on
an owned worker thread, with cleanup when the view leaves composition. The
TextureView participates in ordinary page scrolling and clipping.

Playback, half speed, pause, scrub, start/end, four camera angles and the muscle
toggle remain Compose controls. Reduced-motion settings pause autoplay.
Thumbnails and the neutral muscle atlas retain the cached Canvas renderer.
Android uses a Canvas fallback if EGL initialization or drawing fails. The iOS
actual implementation currently uses Canvas and was not built or tested on
Windows; native GPU depth rendering is an Android improvement.

## Repeatable checks

Run `./gradlew :androidApp:assembleDebug :shared:testAndroidHostTest`.
The 0.5.1 Android build and all 51 host checks passed on Windows.

`AnimationMechanicsTest` samples every exercise at 65 positions and measures
all nine body segments. Separate checks cover fixed feet, the landmine rig,
Smith rails, machine pivots, floor body alignment, calf toe contacts and bench
support. A 180-frame cosine loop per exercise checks for discontinuous joint
jumps. These checks measure rig mechanics, not individual anatomical suitability.

`AnimationAuditTest` writes 11 contact sheets containing all 82 demonstrations
at five positions, plus a measured bone-length TSV, under
`shared/build/reports/animation-review/`. These host-rendered sheets use the
shared projection and Canvas face ordering; Android GPU depth must also be
reviewed in the actual app.

It also checks finite projections and viewport bounds for every exercise at
nine cycle positions across the four camera views.

`tools/review_animation_3d.py` exercises representative native GPU previews,
including camera angles, start/end, scrubbing, speed, highlighting and activity
resume. Screenshots, a result manifest and error logs go to
`tmp/prototype-review/`. Review artifacts are not bundled in the APK.
Set `TAMO_ADB_SERIAL` to select a dedicated emulator; otherwise the review
helpers use `emulator-5554`.

The native review passed 16 representative guides at start/end positions in
light/dark modes, all four T-bar cameras, play/pause, half speed, scrubbing,
muscle highlighting and activity resume. The isolated Android 13 emulator used
the native OpenGL renderer throughout, with no GPU fallback or fatal app errors.

`tools/review_animation_lifecycle.py` (Pillow required) also passed comparisons
of settled start/end images and actual animated viewport pixels. It verifies
that the owned `TAMO-3D` worker disappears after leaving the exercise page and
the navigation transition finishes. Its result is recorded in
`tmp/prototype-review/animation-frame-check.json`.

## References

- [Android OpenGL environment](https://developer.android.com/develop/ui/views/graphics/opengl/environment)
- [Android renderer lifecycle](https://developer.android.com/reference/android/opengl/GLSurfaceView.Renderer)
- [NASM exercise library](https://www.nasm.org/resource-center/exercise-library)
- [NASM bent-over row demonstration](https://www.youtube.com/watch?v=bm0_q9bR_HA)

Existing exercise setup and target-muscle references are retained in
[muscle-highlights.md](muscle-highlights.md) and [prototype.md](prototype.md).
