"""Real male/female switching, cached previews and normal-launch preference saving.

Limited to a task emulator. Normal saved data is read through the app's codec;
only the requested preference is changed through UI, then its original choice is
restored. Other profile, progression, cosmetic and completed-history rows must match.
"""
import io,json,re,subprocess,time
from pathlib import Path
from PIL import Image,ImageChops,ImageDraw,ImageOps,ImageFont
import review_prototype as ui

assert ui.SERIAL.startswith('emulator-')
OUT=ui.ROOT/'output/exercise-variants';OUT.mkdir(parents=True,exist_ok=True)
results={}

def records():
    raw=ui.adb('shell','run-as','com.example.tamo','cat','files/training-state-v1.txt')
    data=raw.encode('utf-16-le');offset=12
    assert raw.startswith('TAMO1:')
    def count():
        nonlocal offset
        end=data.index(b':\x00',offset)
        value=int(data[offset:end].decode('utf-16-le'));offset=end+2;return value
    rows=[]
    for _ in range(count()):
        row=[]
        for _ in range(count()):
            length=count()*2;row.append(data[offset:offset+length].decode('utf-16-le'));offset+=length
        rows.append(row)
    assert offset==len(data)
    return rows

def choice(rows):return next((r[1] for r in rows if r[0]=='exerciseAthlete'),'Female')
def normal():
    ui.adb('shell','am','force-stop','com.example.tamo')
    ui.adb('shell','am','start','-n','com.example.tamo/.MainActivity','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-f','0x10008000')
    deadline=time.monotonic()+45
    while True:
        root=ui.dump()
        if any(n.get('content-desc')=='Settings' for n in root.iter('node')):break
        assert time.monotonic()<deadline,'Normal launch did not reach the main page'
        time.sleep(.5)
    pid=ui.adb('shell','pidof','com.example.tamo').strip()
    results.setdefault('normal_launch_process_ids',[]).append(pid)
    print('NORMAL launch ready',pid,flush=True)
def await_saved(value):
    deadline=time.monotonic()+10
    while choice(records())!=value:
        assert time.monotonic()<deadline,'Preference did not reach local storage'
        time.sleep(.3)
def shot(name,node=None):
    image=Image.open(io.BytesIO(ui.adb('exec-out','screencap','-p',binary=True))).convert('RGB')
    if node is not None:image=image.crop(tuple(map(int,re.findall(r'\d+',node.get('bounds')))))
    image.save(OUT/f'{name}.png');return image
def viewport(name):
    node=next(n for n in ui.dump().iter('node') if 'shaded 3D movement demonstration' in n.get('content-desc',''))
    return shot(name,node)
def top():
    for _ in range(2):ui.adb('shell','input','swipe','990','550','990','2150','240')
    time.sleep(.7)
def logs():return ui.adb('logcat','-d','-s','TAMO-3D:I','AndroidRuntime:E')
def thumbnail(name):
    time.sleep(.9)
    node=next(n for n in ui.dump().iter('node') if 'Bodyweight squat movement preview' in n.get('content-desc',''))
    return shot(name,node)
def search_squat():
    root=ui.dump()
    if not any(n.get('text')=='Bodyweight squat' for n in root.iter('node')):
        ui.tap('Search exercises');ui.adb('shell','input','text','squat');ui.adb('shell','input','keyevent','4')

ui.adb('shell','input','keyevent','224');ui.adb('shell','wm','dismiss-keyguard')
try:before=records()
except subprocess.CalledProcessError:before=None
if before and next(r for r in before if r[0]=='profile')[11]=='false':
    original=choice(before)
    try:
        normal();ui.tap('Settings','content-desc');ui.tap('Male');await_saved('Male')
        normal();ui.tap('Settings','content-desc');time.sleep(.7)
        assert choice(records())=='Male','Saved male choice did not survive a normal process restart'
        shot('settings-male-restored')
        ui.tap('Female');await_saved('Female')
        normal();ui.tap('Settings','content-desc');time.sleep(.7)
        assert choice(records())=='Female'
        shot('settings-female-restored')
        protected={'profile','appearance','companionStats','owned','outfit','saved','logged','activity','routine','routineMeta','favorites'}
        assert [r for r in before if r[0] in protected]==[r for r in records() if r[0] in protected],'Changing the demonstrator altered saved profile/progress/history'
        results['normal_launch_persistence']={'male_and_female_survived_force_stop':True,'profile_progress_cosmetics_history_preserved':True}
    finally:
        if choice(records())!=original:
            normal();ui.tap('Settings','content-desc');ui.tap(original);await_saved(original)
else:
    results['normal_launch_persistence']={'tested':False,'reason':'No existing completed test profile; save/restore compatibility is covered by host tests'}

ui.adb('logcat','-c')
ui.launch('Library');search_squat();female_thumb=thumbnail('female-library-preview')
ui.tap('Bodyweight squat');ui.tap('Pause demo');ui.tap('Start position');ui.tap('Angle');ui.tap('Highlight target muscles')
top();female=viewport('female-demo')
initializations=logs().count('Native depth viewport initialized')
ui.tap('Male');time.sleep(.8);male=viewport('male-demo')
assert ImageChops.difference(female,male).getbbox(),'Variant did not change native geometry'
root=ui.dump()
buttons={}
for label in ['Male','Female']:
    node=next(n for n in root.iter('node') if n.get('text')==label)
    a,b,c,d=map(int,re.findall(r'\d+',node.get('bounds')));buttons[label]=(str((a+c)//2),str((b+d)//2))
for _ in range(6):
    for label in ['Male','Female']:
        ui.adb('shell','input','tap',*buttons[label]);time.sleep(.12)
time.sleep(.8)
restored=viewport('female-after-switches')
assert ImageChops.difference(female,restored).getbbox() is None,'Returning to female changed framing or pose'
assert logs().count('Native depth viewport initialized')==initializations,'Switching recreated the native renderer'
results['switching']={'rapid_switches':12,'actual_native_geometry_changed':True,'female_round_trip_pixels_identical':True,'renderer_reinitializations':0,'camera_pose_retained':True}
for label in ['Male','Female']:
    ui.tap(label);ui.tap('Play demo');top()
    a=viewport(label.lower()+'-motion-a');time.sleep(.8);b=viewport(label.lower()+'-motion-b')
    assert ImageChops.difference(a,b).getbbox(),label+' did not animate'
    ui.tap('Pause demo')
results['both_variants_animated']=True
ui.tap('Male');ui.tap('Go back','content-desc');search_squat();male_thumb=thumbnail('male-library-preview')
assert ImageChops.difference(female_thumb,male_thumb).getbbox(),'Library cache kept the female preview after selecting male'
results['library_preview_followed_global_choice']=True
assert 'FATAL EXCEPTION' not in logs() and 'Could not' not in logs()
system=ui.adb('logcat','-d','-b','main','-b','system','-s','ActivityManager:E','InputDispatcher:W')
(OUT/'ui-system-log.txt').write_text(system,encoding='utf-8')
assert 'ANR in com.example.tamo' not in system
(OUT/'ui-renderer-log.txt').write_text(logs(),encoding='utf-8')
results['anr_or_fatal_error']=False
page=Image.new('RGB',(1400,750),'#f3f3f1');draw=ImageDraw.Draw(page);font=ImageFont.truetype('C:/Windows/Fonts/arial.ttf',24)
for i,(label,src) in enumerate([('MALE',male),('FEMALE',female)]):
    draw.text((i*700+24,20),label,font=font,fill='#141416')
    image=ImageOps.contain(src,(690,670),Image.Resampling.LANCZOS)
    page.paste(image,(i*700+(700-image.width)//2,65+(670-image.height)//2))
page.save(OUT/'male-female.png')
(OUT/'ui-validation.json').write_text(json.dumps(results,indent=2)+'\n',encoding='utf-8')
print(json.dumps(results,indent=2),flush=True)
