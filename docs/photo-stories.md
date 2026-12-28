# TAMO 0.11.0 — Photo stories

The share editor now creates photo-based activity cards with bold overlaid
statistics and TAMO branding. It replaces the simulated export flow with real
Android PNG saving and a native share sheet.

## Entry points and controls

- Move → Activity story → choose a saved session → Add your photo.
- History details → Share this session keeps that exact session selected.
- Fitness flex, workout sharing, achievements and recaps use the same editor.
- Stacked statistics follow the first reference; Grid can place compact
  statistics beside an imported route outline.
- Story is 1080 × 1920, Square 1080 × 1080, Portrait 1080 × 1350.
- Photo, paper, dark, character and transparent compositions remain available.
- Frame photo enables pinch/drag framing; Done framing returns normal scrolling.
  Text position, photo contrast, white/black type, visible metrics, character,
  branding and earned XP are adjustable.
- Preview → Save PNG writes to Pictures/TAMO. Share image opens Android's
  chooser with a temporary read grant for the finished PNG. No destination is
  selected or message sent automatically.

## Truthful measurements and routes

The selected saved activity supplies its duration and entered distance. Running
and walking use pace; cycling uses speed. Swimming and rowing retain per-100 m
and per-500 m pace respectively. Kilometres/miles convert distance and pace
together. Unknown measurements stay absent; no calories, power, elevation or
heart rate is invented. Empty or deleted sessions cannot export fake results.
Saved workouts use recorded time, load volume and completed working sets.

TAMO still does not record live GPS. Optional GPX import draws an actual supplied
track or route, without replacing a session's saved distance or time. Import
preserves segment gaps, handles dateline crossings and is bounded to 5 MB and
20,000 points. Unsupported XML document types and malformed coordinates are
rejected without expanding entities or contacting external services.

Hide route start & end trims 200 m of recorded track length from each end.
Routes too short to preserve both margins disappear. Only the resulting outline
is rendered; the exported PNG does not contain the raw GPX file.

## Platform and draft scope

Android uses the system photo picker with no broad photo-library or storage
permission. Large photos are downsampled and EXIF orientation is respected.
The export records the card's graphics layer, not a screenshot of the whole
screen. Transparent compositions retain alpha. PNGs do not copy original photo
EXIF metadata. Export errors are reported and pending failed gallery rows removed.

Photos, routes, framing and share selections are editing-session state. They
are not saved into training history, uploaded or restored after process death.
The iOS shared layouts are present, but native photo/GPX import and export are
explicitly unavailable there; iOS was not built or verified on Windows.
Progress-photo and camera preview routes retain their earlier prototype scope.
There are still 86 routes, 112 exercises, 56 routines and 91 cosmetics.

## Verification

Android assembly and 105 host tests pass. Seven new tests verify activity-family
metrics, kilometre/mile pace conversion, exact-session selection with deleted
records, GPX bounds/segments/comments, distance-based endpoint trimming including
revisited coordinates, dateline projection, output dimensions and crop-aware photo framing limits.

Native review uses only the isolated TAMO_Stories emulator and two marked
activity fixtures. The bundled licensed gym photograph is selected through
the real system picker. A saved Story PNG was inspected at 1080 × 1920 with
3.01 mi, 07:35 /mi and 22m 51s; the native share sheet was also inspected without
choosing a destination. Square (1080 × 1080), Portrait (1080 × 1350),
transparent Portrait and a GPX/Grid Story also exported successfully and were
inspected. The transparent PNG has alpha values from 0 to 255; photo exports are
fully opaque. A real file-picker selection imported the 81-point review GPX, and
its endpoint-trimmed outline appeared beside the statistics.

The emulator System UI briefly stopped responding under host memory pressure;
its dialog was recovered and the affected checks were rerun. No TAMO fatal
exception was observed. Native artifacts are under `tmp/prototype-review`:
`stories-export-review.json`, `stories-host-review.json`, `story-export-*.png`
and `story-native-share-sheet.png`. A native horizontal photo pan changed the
background while the overlaid stats remained fixed.

Final layout checks passed for Share, SharePreview and Move in light mode,
and both share screens in dark mode. The packaged Android build is 0.11.0
(code 13), installed on the existing emulator without launching it or seeding
its records. The separate review emulator and all of its media/fixtures were
removed. Final manifest: `tmp/prototype-review/stories-delivery-review.json`.

Implementation references: [Android Photo Picker](https://developer.android.com/training/data-storage/shared/photo-picker)
and [Compose graphics-layer capture](https://developer.android.com/develop/ui/compose/graphics/draw/modifiers).
