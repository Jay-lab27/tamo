# Character rendering and performance review — 12 December 2026

TAMO originally had two separate systems: a front-facing, layered XML avatar and
a procedural 3D exercise mannequin. There were no rigged GLB/FBX character assets
or authored rear-view wardrobe models. This implementation preserves that art
direction and saved wardrobe, adds an articulated **pixel relief** hero, and
optimizes the existing exercise renderer. The hero is real geometry with depth,
but it is deliberately limited to a ±38° turn; it is not a fully modeled 360° avatar.

## Implemented changes

- A shared wardrobe plan drives both static previews and the depth hero. Existing
  appearance keys, cosmetics, ownership, prices, progression and persistence stay
  compatible. Hair, headwear, face pieces and back items have explicit attachments;
  long hair and wings no longer inherit whichever limb happens to overlap their pixels.
- Ten hierarchical attachments animate breathing, walking, running, finite celebrations
  and a finite selection/equip acknowledgement. Time-based damping blends angles
  before constructing rigid transforms. Knee, elbow and shoulder seam blending
  avoids opening hard gaps between moving pieces.
- The character editor provides motion previews and horizontal touch rotation,
  including accessibility turn/reset actions. Shop previews and the owned wardrobe
  use the same stage. Ready, workout completion, cosmetic unlocks, unlocked
  achievements and actual level increases connect to the celebration motion.
- The Android hero uploads one interleaved vertex buffer per completed appearance
  change. Ordinary animation updates ten matrices, rather than rebuilding the mesh.
  Cosmetics switch inside the existing graphics context. The previous mesh remains
  visible until the next asynchronous build finishes. Transparent presentation and
  the existing vector preview cover initial loading and renderer failures.
- Vertex colors, inexpensive directional/fill lighting and a simple ground shadow
  supply depth without textures, shadow maps, postprocessing, network access or a
  new rendering dependency. Static grids and share exports retain vector rendering;
  their aura thumbnails no longer run independent particle animations.
- Exercise tubes merge coplanar intervals with identical anatomical regions;
  sphere poles use real triangles, and sphere/torso vertices are reused within
  each build. Muscle labels and the constant-length IK skeleton are preserved.
- Camera fitting caches one conservative model envelope, projects eight corners
  for each new angle and bounds its frame cache. It no longer rebuilds five entire
  meshes for every new camera angle. Drag rotation and angle buttons blend smoothly.
- Android exercise meshes use a reusable VBO. Changing only camera/background
  uniforms avoids rebuilding unchanged geometry; triangle packing avoids temporary
  per-triangle lists. Playback no longer adds a fixed delay after display vsync.
  Playback and scrubbing read their state in small child composables, so every
  animation frame does not recompose the surrounding guide and controls.
  Static anatomy maps project and rasterize off the UI thread into two
  composition-owned images (maximum 512×512 / 1 MiB each), replacing thousands
  of repeated path draw calls with two image draws. They are released with the
  screen; the Android GPU and iOS Canvas fallback share that cache path.
- Visibility and lifecycle gating stop animation clocks when offscreen or
  backgrounded. Workers coalesce requests and retain only the newest scene.
  Renderer teardown releases buffers, shaders, surfaces, contexts and its worker.
  A reference-counted EGL display prevents one view from terminating another view's
  graphics connection. Partial initialization and repeated teardown are handled.
- A measured frame-budget governor selects 60/30 updates with hysteresis;
  low-RAM Android devices start at 30. Exercise render targets also reduce resolution
  under sustained pressure. Breathing uses 30 updates by design. The bounded mesh
  cache holds at most four looks / 3 MiB and clears on Android memory pressure.
  The iOS Canvas fallback requests 30 updates and shares the same wardrobe/rig.
  Delivered exercise frames are measured as well as render cost: if 60 Hz cannot
  be sustained, the viewport keeps a stable 30 Hz policy for its remaining lifetime.
  A single display clock controls animation pacing, avoiding duplicate worker-side
  throttling. Celebrations settle back to 30 Hz breathing after their finite motion.

## Assets and reproducibility

`tools/build_character_atlas.py` packs **195 existing layers** into lossless
rectangles: **360,345 bytes**, **127,831 compressed bytes inside the debug APK**.
It checks the vector viewport and every supported path/rectangle, and supports
`--check`. The original 44 base exports and 154 cosmetic exports still pass their
own consistency checks. The atlas excludes the three complete-character aliases;
it does not replace the editable source artwork.

The tested 186 male/female starter, catalog and mixed fits use **1,774–5,334
triangles**, at most **640,080 bytes** of interleaved vertex data per fit. Hidden
wardrobe pixels, internal side walls and per-pixel cube interiors are removed.
There are no imported material texture maps to compress or unused animation bones
to import. The two static anatomy-map image caches are generated locally at runtime.

## Measured host baseline

These are real JVM CPU measurements, **not device GPU frame times or FPS**.
Each mesh case uses 80 warm-up builds and 240 timed builds. Allocation comes from
the JVM thread-allocation counter. Raw results are preserved in
`output/character-performance/before.tsv` and `after-final.tsv`. The earlier
concurrent run is retained separately as `after.tsv`.

| Exercise | Mesh median before → after | Allocated bytes before → after | Triangles before → after |
| --- | --- | --- | --- |
| Leg extension | 1.069 → 0.403 ms | 554,622 → 325,952 | 4,126 → 3,026 |
| Barbell bench press | 0.762 → 0.463 ms | 502,726 → 325,638 | 4,168 → 3,048 |
| Landmine T-bar row | 0.808 → 0.539 ms | 496,748 → 319,570 | 4,110 → 2,998 |

Median construction improved 33–62%, allocation fell 35–41%, and triangles fell
about 27%. Novel-angle fitting averaged 9.0–11.8 ms before and 0.008–0.014 ms after
with the envelope cache populated. Initial envelope construction still samples
five poses on the renderer worker. The benchmark's CPU p95 initially worsened
(before 1.01–2.06 ms; after 1.58–3.07 ms) during concurrent emulator work. This is
recorded, not hidden. Repeating the final suite with the app stopped produced
0.569 / 0.645 / 0.641 ms p95 respectively, improving 36–72% over baseline. These
workstation microbenchmarks are noisy and do not establish mobile frame pacing.

## Validation and limits

The full host suite passed **all 126 checks**, with zero failures/errors across
21 suites. The final visual refinements also passed all seven character-pipeline
checks and the Android debug build. Host checks cover every exercise's skeleton and loop continuity,
camera bounds, anatomical highlights, saved appearance/progression compatibility,
186 wardrobe fits, malformed atlas input, rigid transforms, seam weights,
reduced motion, hidden-face removal and quality-governor hysteresis.

The Android test environment is the existing Medium Phone AVD: Android 13,
x86_64, four virtual CPUs, 2 GiB configured RAM, 1080×2400, SwiftShader OpenGL ES.
This is software GPU emulation, not a certified low-end or mid-range physical
device. Device captures, live-render checks and their raw logs are produced by:

```powershell
python -X utf8 tools/review_character_pipeline.py
python tools/benchmark_character_device.py --label before --install --apk tmp/character-before.apk
python tools/benchmark_character_device.py --label after --install
```

Device results and the final host run are recorded alongside this report in
`output/character-performance/`. Render telemetry measures completed swaps and
CPU/driver time including swap blocking. Android `gfxinfo` separately measures
Compose UI frames. Neither is a GPU occupancy measurement. Process CPU is sampled
from `/proc` counters and PSS comes from `dumpsys meminfo`.

### Actual emulator results

The original existing debug APK and final APK each ran the same autoplaying
Leg extension screen for 30 seconds with build tools idle. Captures are in
`output/character-performance/device-before/` and `device-final/`.

| Measurement | Original APK | Final APK |
| --- | ---: | ---: |
| Whole-window Android gfxinfo p95 | 81 ms | 32 ms |
| Android FrameTimeline janky frames | 86.87% | 11.94% |
| Process PSS mean | 110.40 MiB | 102.71 MiB |
| Process CPU, percent of one core | 154.26% | 122.48% |
| Activity start command elapsed | 4.46 s | 3.73 s |
| Recent FrameCompleted p95, rolling buffer | 69.03 ms | 34.66 ms |
| Native completed-swap FPS windows | Not instrumented | Startup 21.2; then 29.6–30.0 |

Whole-window p95 improved about 60%, mean PSS fell about 7%, and process CPU fell
about 21%. The recent rolling frame-completion p95 improved about 50%. Process CPU
includes SwiftShader software-GPU threads and can exceed 100% of one core. The
emulator still misses some UI deadlines, and the initial native window was below
30 FPS before settling. This does **not** certify all requested performance
targets. Activity-start elapsed includes ADB/system overhead and is not an isolated
asset-decode or time-to-first-character measurement. These are individual captures,
not statistically controlled physical-device trials.

An intermediate implementation showed 210% process CPU and worse UI timing.
Caching the static anatomy projections improved uncapped native delivery to
about 46–52 FPS. Measuring delivered frames, reducing the render target, choosing
30 Hz when 60 Hz was unsustainable, and removing a duplicate worker throttle
improved pacing, but still left CPU above baseline. Replacing the cached path
draws with two asynchronously rasterized image caches then produced the final CPU,
memory and frame-time improvements. Raw intermediate captures are retained in the adjacent
`device-intermediate`, `device-cached-unlimited`, `device-paced-intermediate` and `device-single-clock`
directories; the final sample was not selected by discarding those regressions.

The new hero's captured walk/run windows reached 59.3–60.1 FPS and settled idle
windows reached 29.8–30.0 FPS. Those are new-stage measurements, not a before/after
comparison against the original pixel avatar. The 90-second idle soak recorded
PSS samples from 101.92–108.80 MiB, ending at 105.52 MiB. There was no monotonic
increase across that short run, but that is not proof of leak-free long-term use.
The final run smoke test additionally captured roughly 59–60 FPS and verified
review/save navigation. Ready-screen screenshots verify the connected finite
celebration and its settled pose. The torso's blend is anchored at the waist so
the celebration cannot separate the torso from the legs.

Actual integration checks passed: 20 rapid look changes without recreating EGL,
touch-turn and run frames changing actual rendered pixels, offline loading with
Wi-Fi/data disabled, five navigation cycles without worker accumulation,
offscreen exercise and background hero worker CPU becoming idle, a simulated
RUNNING_LOW callback followed by a new look, 90 seconds of continuous playback,
and zero fatal/GPU errors. The final exercise endpoint/playback/teardown check is
recorded in `animation-frame-check.json` alongside the other artifacts.

Remaining limits: no physical-device or iOS build validation was available; the
Canvas iOS renderer still needs on-device profiling/native GPU work. GPU occupancy,
energy draw, battery life, thermal throttling and hours-long leak behavior are
unmeasured. A 90-second soak and simulated memory-pressure callback do not certify
those properties. 60 FPS / minimum 30 FPS are targets rather than guarantees.
Full rear-view modeling, cloth simulation and exercise-specific retargeting of
every cosmetic remain outside this pixel-relief implementation; exercise guides
continue to use their dedicated anatomical mannequin.
