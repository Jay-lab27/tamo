"""Production-screen exercise lifecycle, side controls and short soak on a test AVD.

Uses isolated debug previews; records actual pixels and process/thread observations.
Does not modify saved routines, progression, cosmetics or exercise records.
"""
import io
import json
import os
import re
import time
from pathlib import Path
from PIL import Image, ImageChops
import review_prototype as ui

assert ui.SERIAL.startswith('emulator-')
OUT = (ui.ROOT / os.environ.get('TAMO_EXERCISE_REVIEW_OUT','output/exercise-audit/runtime')).resolve()
assert OUT.is_relative_to(ui.ROOT.resolve())
OUT.mkdir(parents=True, exist_ok=True)
result = {}

def box(node):
    return list(map(int, re.findall(r'\d+', node.get('bounds'))))

def hit(node):
    a, b, c, d = box(node)
    ui.adb('shell', 'input', 'tap', str((a+c)//2), str((b+d)//2))

def find(root, text, attr='text'):
    return next(n for n in root.iter('node') if n.get(attr) == text)

def stage(root):
    return next(n for n in root.iter('node') if 'shaded 3D movement demonstration' in n.get('content-desc', ''))

def threads():
    pid = ui.adb('shell', 'pidof', 'com.example.tamo').strip()
    return ui.adb('shell', 'ps', '-T', '-p', pid)

def ticks():
    pid = ui.adb('shell', 'pidof', 'com.example.tamo').strip()
    total = 0
    # Toybox NAME is the executable name for every task; CMD is the thread comm.
    for row in ui.adb('shell', 'ps', '-T', '-p', pid, '-o', 'TID,CMD').splitlines()[1:]:
        if 'TAMO-3D' not in row:
            continue
        tid = row.split()[0]
        stat = ui.adb('shell', 'run-as', 'com.example.tamo', 'cat', f'/proc/{pid}/task/{tid}/stat').split(') ', 1)[1].split()
        total += int(stat[11]) + int(stat[12])
    return total

def capture(name, bounds=None):
    data = ui.adb('exec-out', 'screencap', '-p', binary=True)
    (OUT / f'{name}.png').write_bytes(data)
    image = Image.open(io.BytesIO(data)).convert('RGB')
    return image.crop(bounds) if bounds else image

def top():
    ui.adb('shell', 'input', 'swipe', '990', '550', '990', '2100', '220')
    time.sleep(.4)

def logs():
    return ui.adb('logcat', '-d', '-s', 'TAMO-3D:I', 'AndroidRuntime:E')


def assert_no_anr():
    raw = ui.adb('logcat', '-d', '-b', 'main', '-b', 'system', '-b', 'crash', '-s', 'ActivityManager:E', 'InputDispatcher:W')
    (OUT / 'anr-system-errors.txt').write_text(raw, encoding='utf-8')
    assert 'ANR in com.example.tamo' not in raw and not re.search(r'com\.example\.tamo[^\n]*not responding', raw), 'Android reported a TAMO ANR; see anr-system-errors.txt'


def assert_visible_motion(name):
    assert_no_anr()
    bounds = box(stage(ui.dump()))
    first = capture(name+'-a', bounds)
    time.sleep(.9)
    second = capture(name+'-b', bounds)
    assert ImageChops.difference(first, second).getbbox(), 'Visible production viewport stopped animating'

ui.adb('logcat', '-c')
ui.launch('Exercise', 'One-arm dumbbell row')
ui.tap('Pause demo')
ui.tap('Left')
top()
bounds = box(stage(ui.dump()))
time.sleep(.7)
left = capture('left-row', bounds)
initializations = logs().count('Native depth viewport initialized')
ui.tap('Right')
top()
time.sleep(.7)
right = capture('right-row', bounds)
assert ImageChops.difference(left, right).getbbox(), 'Side selection did not change the presented geometry'
assert logs().count('Native depth viewport initialized') == initializations, 'Side selection recreated EGL'
result['left_right_actual_pixels_without_renderer_reinitialization'] = True
print('PASS actual side controls and retained renderer', flush=True)

ui.launch('Progressions')
root = ui.dump()
entry = find(root, 'Wall push-up')
hit(entry)
time.sleep(.6)
back = find(ui.dump(), 'Go back', 'content-desc')
hit(back)
time.sleep(.6)
assert box(find(ui.dump(), 'Wall push-up')) == box(entry)
initializations = logs().count('Native depth viewport initialized')
began = time.monotonic()
for i in range(12):
    hit(entry)
    time.sleep(.25)
    hit(back)
    time.sleep(.25)
time.sleep(1)
assert 'TAMO-3D' not in threads(), 'Navigation retained exercise workers'
# Leaving during asynchronous setup may correctly cancel initialization. Count
# actual creations instead of claiming every short-lived navigation rendered.
created = logs().count('Native depth viewport initialized') - initializations
assert 0 < created <= 12, f'Unexpected viewport creation count: {created}'
assert find(ui.dump(), 'Wall push-up') is not None
assert_no_anr()
result['rapid_navigation'] = {'attempt_pairs': 12, 'initialized_viewports': created, 'elapsed_seconds': time.monotonic()-began, 'retained_exercise_workers': 0, 'returned_to_progressions': True}
print(f'PASS 12 rapid enter/back requests, {created} initialized viewports and zero retained workers', flush=True)

hit(entry)
time.sleep(1)
assert 'TAMO-3D' in threads()
ui.adb('shell', 'am', 'send-trim-memory', 'com.example.tamo', 'RUNNING_LOW')
time.sleep(.7)
bounds = box(stage(ui.dump()))
a = capture('after-memory-trim-a', bounds)
time.sleep(.7)
b = capture('after-memory-trim-b', bounds)
assert ImageChops.difference(a, b).getbbox(), 'Playback failed after low-memory trim'
result['running_low_memory_callback_playback_survived'] = True

for _ in range(2):
    ui.adb('shell', 'input', 'swipe', '990', '2050', '990', '350', '250')
time.sleep(.8)
start = ticks()
time.sleep(2)
delta = ticks()-start
assert delta <= 2, f'Offscreen renderer kept running: {delta} ticks'
result['offscreen_worker_cpu_ticks_over_2_seconds'] = delta
top()
top()
time.sleep(1)
ui.adb('shell', 'input', 'keyevent', '3')
time.sleep(.8)
start = ticks()
time.sleep(2)
delta = ticks()-start
assert delta <= 2, f'Background renderer kept running: {delta} ticks'
result['background_worker_cpu_ticks_over_2_seconds'] = delta
ui.adb('shell', 'am', 'start', '-n', 'com.example.tamo/.MainActivity', '-f', '0x20020000')
time.sleep(1)
print('PASS low-memory callback, offscreen and background idle', flush=True)
assert_visible_motion('soak-start-motion')

memory = []
ui.adb('shell', 'dumpsys', 'gfxinfo', 'com.example.tamo', 'reset')
soak_seconds = int(os.environ.get('TAMO_EXERCISE_SOAK_SECONDS', '120'))
assert 60 <= soak_seconds <= 1800
soak_started = time.monotonic()
while time.monotonic() - soak_started < soak_seconds:
    before_ticks = ticks()
    time.sleep(min(20, max(0, soak_seconds - (time.monotonic() - soak_started))))
    raw = ui.adb('shell', 'dumpsys', 'meminfo', 'com.example.tamo')
    (OUT / f'soak-memory-{len(memory)}.txt').write_text(raw, encoding='utf-8')
    match = re.search(r'TOTAL PSS:\s+(\d+)', raw)
    worker_ticks = ticks()-before_ticks
    assert worker_ticks > 0, 'Production renderer stopped doing work during the foreground soak'
    memory.append({'seconds': round(time.monotonic() - soak_started, 2), 'pss_kib': int(match.group(1)) if match else None, 'worker_cpu_ticks': worker_ticks})
    assert threads().count('TAMO-3D') == 1, 'Exercise workers accumulated'
    if len(memory) % 3 == 0:
        assert_no_anr()
        stage(ui.dump())
    print(f'Production screen playback soak: {memory[-1]["seconds"]} seconds', flush=True)
assert_visible_motion('soak-end-motion')
result['production_screen_soak'] = {'seconds': round(time.monotonic() - soak_started, 2), 'requested_seconds': soak_seconds, 'memory': memory, 'exercise_workers': 1, 'actual_visible_motion_at_start_and_end': True, 'anr_detected': False}
(OUT / 'ui-gfxinfo.txt').write_text(ui.adb('shell', 'dumpsys', 'gfxinfo', 'com.example.tamo', 'framestats'), encoding='utf-8')
capture('production-soak-end')
errors = logs()
(OUT / 'renderer-log.txt').write_text(errors, encoding='utf-8')
assert 'FATAL EXCEPTION' not in errors and 'failed' not in errors and 'Could not' not in errors, errors
result['fatal_or_gpu_errors'] = False
(OUT / 'runtime-validation.json').write_text(json.dumps(result, indent=2), encoding='utf-8')
print(json.dumps(result, indent=2), flush=True)
