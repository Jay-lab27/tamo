"""Native Android depth-renderer smoke and visual review; requires a running emulator."""
import json, re, sys, time
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
import review_prototype as ui

cases = [
    ('Landmine T-bar row', 'Side'), ('Barbell squat', 'Angle'),
    ('Push-up', 'Side'), ('Inverted row', 'Side'),
    ('One-arm dumbbell row', 'Angle'), ('Leg extension', 'Side'),
    ('Seated leg curl', 'Side'), ('Lying leg curl', 'Side'),
    ('Machine chest press', 'Angle'), ('Pec deck fly', 'Front'),
    ('EZ-bar preacher curl', 'Side'), ('Dumbbell calf raise', 'Side'),
    ('Barbell hip thrust', 'Side'), ('45-degree leg press', 'Side'),
    ('Pull-up', 'Angle'), ('Dumbbell shoulder press', 'Angle'),
]
results = []
ui.adb('shell', 'input', 'keyevent', '224')
ui.adb('shell', 'wm', 'dismiss-keyguard')
ui.adb('logcat', '-c')

def screenshot(name, root=None):
    ui.adb('shell', 'input', 'swipe', '990', '600', '990', '2000', '200')
    # EGL work is asynchronous; allow the first camera's cached mesh bounds
    # and the requested paused pose to reach the surface on slow emulators.
    time.sleep(1.5)
    ui.shot(name)
    root = root if root is not None else ui.dump()
    demo = next(n for n in root.iter('node') if 'shaded 3D movement demonstration' in n.get('content-desc', ''))
    bounds = list(map(int, re.findall(r'\d+', demo.get('bounds'))))
    return bounds

def tap_in(root, label):
    node = next(n for n in root.iter('node') if n.get('text') == label)
    x1, y1, x2, y2 = map(int, re.findall(r'\d+', node.get('bounds')))
    ui.adb('shell', 'input', 'tap', str((x1+x2)//2), str((y1+y2)//2))
    time.sleep(.3)

for i, (name, camera) in enumerate(cases):
    theme = 'Dark' if i % 4 == 3 else 'Light'
    ui.launch('Exercise', name, theme)
    time.sleep(1)
    ui.tap('Pause demo')
    root = ui.dump()
    assert any(n.get('text') == 'Play demo' for n in root.iter('node'))
    tap_in(root, camera)
    tap_in(root, 'Start position')
    start = screenshot(f'depth-{i:02}-start', root)
    tap_in(root, 'End position')
    end = screenshot(f'depth-{i:02}-end', root)
    results.append({'exercise': name, 'camera': camera, 'theme': theme, 'bounds': end})
    print('PASS native:', name, flush=True)

# Exercise the full control set and recreate/resume the native surface.
ui.launch('Exercise', 'Landmine T-bar row')
ui.tap('Pause demo')
for camera in ['Front', 'Side', 'Back', 'Angle']:
    ui.tap(camera)
    screenshot('depth-tbar-' + camera.lower())
ui.tap('1×')
ui.tap('Play demo')
time.sleep(1)
ui.tap('Pause demo')
root = ui.dump()
slider = next(n for n in root.iter('node') if n.get('class') == 'android.widget.SeekBar')
x1, y1, x2, y2 = map(int, re.findall(r'\d+', slider.get('bounds')))
ui.adb('shell', 'input', 'swipe', str(x1+30), str((y1+y2)//2), str(x2-30), str((y1+y2)//2), '600')
ui.tap('Highlight target muscles')
screenshot('depth-tbar-unhighlighted')
ui.adb('shell', 'input', 'keyevent', '3')
time.sleep(.5)
ui.adb('shell', 'am', 'start', '--activity-reorder-to-front', '-n', 'com.example.tamo/.MainActivity')
time.sleep(1)
screenshot('depth-tbar-resumed')
logs = ui.adb('logcat', '-d', '-s', 'TAMO-3D:I', 'AndroidRuntime:E')
(ui.OUT/'animation-3d-log.txt').write_text(logs, encoding='utf-8')
assert 'FATAL EXCEPTION' not in logs and 'failed' not in logs and 'Could not' not in logs, logs
assert logs.count('Native depth viewport initialized') >= len(cases), logs
(ui.OUT/'animation-3d-review.json').write_text(json.dumps(results, indent=2), encoding='utf-8')
print(f'PASS {len(cases)} native guides, four T-bar cameras, playback, half speed, scrub, highlight, and resume; no GPU fallback or fatal crashes.', flush=True)
