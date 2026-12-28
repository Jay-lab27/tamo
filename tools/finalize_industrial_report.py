"""Assemble the final report only after the complete final suite passes."""
import hashlib,json,statistics,xml.etree.ElementTree as ET
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1];OUT=ROOT/'output/industrial';report=ROOT/'docs/industrial-athletes.md'
results=[ET.parse(p).getroot() for p in (ROOT/'shared/build/test-results/testAndroidHostTest').glob('*.xml')]
counts={key:sum(int(r.get(key,0)) for r in results) for key in ('tests','failures','errors','skipped')}
assert counts=={'tests':170,'failures':0,'errors':0,'skipped':0},counts
soak=json.loads((OUT/'final-sustained-playback/measurement.json').read_text())
assert soak['end_motion_changed_actual_pixels'] and soak['render_workers_at_end']==1
assert soak['sha256']==hashlib.sha256((ROOT/'output/TAMO-industrial-athletes-debug.apk').read_bytes()).hexdigest()
memory=[x['pss_kib']/1024 for x in soak['memory']]
text=report.read_text(encoding='utf-8').split('\n## Measured performance')[0].split('\nThe exact final APK also completed')[0]
text=text.replace('The full host suite passed **167 tests, zero failures/errors/skips**.','The complete final host suite passed **170 tests, zero failures/errors/skips**.')
text=text.replace('`output/industrial/test-results`; build receipts are `output/industrial-validation-complete.log`\nand `output/industrial-final-build.log`.','`output/industrial/full-final-test-results`; the final full-suite receipt is\n`output/industrial-full-final-tests.log`.')
text=text.replace('The full-suite receipt precedes these final style refinements;\nthe follow-up receipt is','The focused follow-up receipt is')
text=text.replace('SwiftShader AVD. Final measurement tables are added below after the runs complete.','SwiftShader AVD. The tables below retain their actual measured values and include\nresults that did not improve.')
text=text.replace('Continuous playback lasted 123.77 seconds with one worker and\n12 PSS samples spanning 104.92–121.72 MiB; final PSS was 104.93 MiB.','An earlier design-pass run lasted 123.77 seconds with one worker and\n12 PSS samples spanning 104.92–121.72 MiB; final PSS was 104.93 MiB.')
text+=f'''\nThe exact final APK also completed **{soak['seconds']:.2f} seconds** of sustained Run
playback after warm-up, with one render worker, changing body pixels at the end
and {len(memory)} PSS samples spanning {min(memory):.2f}–{max(memory):.2f} MiB
(final {memory[-1]:.2f} MiB). Raw observations are in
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

'''+(OUT/'performance-tables.md').read_text(encoding='utf-8')+'''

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
'''
report.write_text(text,encoding='utf-8');print(counts);print('Final report assembled:',report)
