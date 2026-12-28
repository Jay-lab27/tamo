"""Verify actual production seeking after removing per-frame slider layout."""
import io,json,os,re,time
from PIL import Image,ImageChops
import review_prototype as ui

assert ui.SERIAL.startswith('emulator-')
out=(ui.ROOT/os.environ.get('TAMO_EXERCISE_REVIEW_OUT','output/reference-athlete/runtime-final')).resolve()
assert out.is_relative_to(ui.ROOT.resolve())
out.mkdir(parents=True,exist_ok=True)

def top():
    for _ in range(2):ui.adb('shell','input','swipe','990','550','990','2150','240')
    time.sleep(.6)

def capture(name):
    node=next(n for n in ui.dump().iter('node') if 'shaded 3D movement demonstration' in n.get('content-desc',''))
    bounds=tuple(map(int,re.findall(r'\d+',node.get('bounds'))))
    value=Image.open(io.BytesIO(ui.adb('exec-out','screencap','-p',binary=True))).convert('RGB').crop(bounds)
    value.save(out/f'{name}.png')
    return value

ui.adb('logcat','-c')
ui.launch('Exercise','Bodyweight squat','Dark')
ui.tap('Pause demo');ui.tap('Start position')
top();before=capture('scrub-before')
initial=ui.adb('logcat','-d','-s','TAMO-3D:I').count('Native depth viewport initialized')
ui.tap('Play demo')
node=None
for _ in range(8):
    node=next((n for n in ui.dump().iter('node') if n.get('content-desc')=='Exercise position'),None)
    if node is not None:break
    ui.adb('shell','input','swipe','980','2000','980','1100','250')
assert node is not None,'Scrubber accessibility node missing'
assert node.get('class')=='android.widget.SeekBar','Adjustable progress semantics missing'
a,b,c,d=map(int,re.findall(r'\d+',node.get('bounds')))
ui.adb('shell','input','swipe',str(a+(c-a)//4),str((b+d)//2),str(a+(c-a)*4//5),str((b+d)//2),'550')
assert any(n.get('text')=='Play demo' for n in ui.dump().iter('node')),'Drag did not pause playback'
top();after=capture('scrub-after')
assert ImageChops.difference(before,after).getbbox(),'Seeking did not change the actual 3D pose'
log=ui.adb('logcat','-d','-s','TAMO-3D:I','AndroidRuntime:E')
assert log.count('Native depth viewport initialized')==initial,'Seeking recreated the renderer'
system=ui.adb('logcat','-d','-b','main','-b','system','-s','ActivityManager:E','InputDispatcher:W')
assert 'ANR in com.example.tamo' not in system and 'FATAL EXCEPTION' not in log
result={'drag_pauses_playback':True,'actual_3d_pose_changed':True,'adjustable_seekbar_accessibility_node':True,'renderer_reinitialized':False,'anr_detected':False}
(out/'scrubber-validation.json').write_text(json.dumps(result,indent=2)+'\n',encoding='utf-8')
print(json.dumps(result,indent=2),flush=True)
