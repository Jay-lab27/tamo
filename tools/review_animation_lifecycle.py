"""Verify native animated pixels and cleanup after the navigation transition.

Requires Pillow and the debug app installed on TAMO_ADB_SERIAL (default 5554).
"""
import sys,time,re,json,io
from pathlib import Path
from PIL import Image,ImageChops
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'tools'))
import review_prototype as ui
ui.launch('Exercise','Leg extension')
time.sleep(1)
ui.tap('Pause demo')
ui.tap('Side')
ui.tap('Start position')
time.sleep(2.5)
ui.shot('depth-05-start')
root=ui.dump()
node=next(n for n in root.iter('node') if 'shaded 3D movement demonstration' in n.get('content-desc',''))
bounds=list(map(int,re.findall(r'\d+',node.get('bounds'))))
start=Image.open(ui.OUT/'depth-05-start.png').convert('RGB').crop(bounds)
ui.tap('End position')
time.sleep(2.5)
ui.shot('depth-05-end')
end=Image.open(ui.OUT/'depth-05-end.png').convert('RGB').crop(bounds)
assert ImageChops.difference(start,end).getbbox(),'Native mesh did not reach distinct paused positions'
ui.tap('Play demo')
time.sleep(.5)
a=Image.open(io.BytesIO(ui.adb('exec-out','screencap','-p',binary=True))).convert('RGB').crop(bounds)
time.sleep(.8)
b=Image.open(io.BytesIO(ui.adb('exec-out','screencap','-p',binary=True))).convert('RGB').crop(bounds)
assert ImageChops.difference(a,b).getbbox(),'Native animated surface did not change while playing'
ui.tap('Pause demo')
pid=ui.adb('shell','pidof','com.example.tamo').strip()
before=ui.adb('shell','ps','-T','-p',pid)
assert 'TAMO-3D' in before,before
ui.tap('Go back',attr='content-desc')
deadline=time.monotonic()+10
after=ui.adb('shell','ps','-T','-p',pid)
while 'TAMO-3D' in after and time.monotonic()<deadline:
    time.sleep(.3)
    after=ui.adb('shell','ps','-T','-p',pid)
assert 'TAMO-3D' not in after,after
logs=ui.adb('logcat','-d','-s','TAMO-3D:I','AndroidRuntime:E')
assert 'FATAL EXCEPTION' not in logs and 'failed' not in logs and 'Could not' not in logs,logs
(ui.OUT/'animation-frame-check.json').write_text(json.dumps({'paused_positions_distinct':True,'native_playback_pixels_changed':True,'render_worker_released_on_back':True,'gpu_errors':False},indent=2))
print('PASS settled endpoints, actual native animation pixels, and render-thread release on navigation',flush=True)
