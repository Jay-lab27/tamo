"""Production navigation, gender/phase retention and offscreen worker checks.

Debug previews create isolated in-memory state; this never saves a new profile.
"""
import io,json,re,sys,time,traceback,argparse
from pathlib import Path
from PIL import Image,ImageChops
p=argparse.ArgumentParser();p.add_argument('--label',required=True);args=p.parse_args();sys.argv=[sys.argv[0]]
import review_prototype as ui
assert ui.SERIAL.startswith('emulator-') and re.fullmatch(r'[A-Za-z0-9_-]+',args.label)
out=ui.ROOT/'output/industrial'/args.label;assert not out.exists();out.mkdir(parents=True);ui.OUT=out
result={}
def save(): (out/'integration.json').write_text(json.dumps(result,indent=2),encoding='utf-8')
def box(n):return list(map(int,re.findall(r'\d+',n.get('bounds'))))
def hit(n):
    a,b,c,d=box(n);ui.adb('shell','input','tap',str((a+c)//2),str((b+d)//2))
def find(root,label,attr='text'):
    deadline=time.monotonic()+8
    while True:
        match=next((n for n in root.iter('node') if n.get(attr)==label),None)
        if match is not None:return match
        assert time.monotonic()<deadline,f'Expected visible {attr}={label!r}'
        time.sleep(.2);root=ui.dump()
def stage(root):return next(n for n in root.iter('node') if 'shaded 3D movement demonstration' in n.get('content-desc',''))
def top():
    ui.adb('shell','input','swipe','990','550','990','2100','220');time.sleep(.35)
def capture(name,area=None):
    raw=ui.adb('exec-out','screencap','-p',binary=True);(out/(name+'.png')).write_bytes(raw)
    a=Image.open(io.BytesIO(raw)).convert('RGB');return a.crop(area) if area else a
def logs():return ui.adb('logcat','-d','-s','TAMO-3D:I','AndroidRuntime:E')
def workers():
    pid=ui.adb('shell','pidof','com.example.tamo').strip();return pid,ui.adb('shell','ps','-T','-p',pid,'-o','TID,CMD')
def ticks():
    pid,rows=workers();total=0;found=0
    for row in rows.splitlines()[1:]:
        if 'TAMO-3D' not in row:continue
        found+=1;tid=row.split()[0];v=ui.adb('shell','run-as','com.example.tamo','cat',f'/proc/{pid}/task/{tid}/stat').split(') ',1)[1].split();total+=int(v[11])+int(v[12])
    assert found==1,rows
    return total
def mark(k,v=True):result[k]=v;save();print('PASS',k,v,flush=True)
try:
    ui.adb('logcat','-c');ui.launch('Exercise','Barbell squat','Dark')
    ui.tap('Pause demo');ui.tap('End position');root=ui.dump();before_position=find(root,'Exercise position','content-desc').attrib
    top();top();root=ui.dump();area=box(stage(root));initializations=logs().count('Native depth viewport initialized')
    hit(find(root,'Female exercise character','content-desc'));time.sleep(.4);a=capture('female-paused-squat',area)
    hit(find(root,'Male exercise character','content-desc'));time.sleep(.4);b=capture('male-paused-squat',area)
    assert ImageChops.difference(a,b).getbbox()
    assert logs().count('Native depth viewport initialized')==initializations
    # UIAutomator exposes a SeekBar but not RangeInfo.current. Test the paused
    # presented pose too: switching back must reproduce the original female image.
    top();top();root=ui.dump();hit(find(root,'Female exercise character','content-desc'));time.sleep(.5)
    c=capture('female-roundtrip-squat',area)
    difference=ImageChops.difference(a,c);ratio=sum(max(pixel)>12 for pixel in difference.getdata())/(difference.width*difference.height)
    assert ratio<.01,f'Paused roundtrip changed {ratio:.2%} of body region'
    mark('paused_gender_roundtrip_same_rep_pose',{'changed_pixel_fraction_threshold12':ratio,'renderer_initializations':initializations,'range_current':'Not exposed by UIAutomator; verified through paused pose pixels'})
    for preset in ('Front','Side','Back','45° ISO'):
        ui.tap(preset);top();top();time.sleep(.3);capture('preset-'+preset.replace('°','').replace(' ','-'))
    mark('four_production_camera_presets_captured')
    ui.tap('Play demo');top();top();time.sleep(.7);before=ticks();time.sleep(2);delta=ticks()-before;assert delta>0
    mark('active_exercise_positive_control_ticks_2s',delta)
    for _ in range(3):ui.adb('shell','input','swipe','990','2050','990','350','250')
    time.sleep(.7);before=ticks();time.sleep(2);delta=ticks()-before;assert delta<=2
    mark('offscreen_exercise_ticks_2s',delta)
    ui.launch('Progressions',theme='Dark');root=ui.dump();entry=find(root,'Wall push-up');hit(entry);time.sleep(.5);back=find(ui.dump(),'Go back','content-desc');hit(back);time.sleep(.5)
    start=logs().count('Native depth viewport initialized');began=time.monotonic()
    for i in range(12):hit(entry);time.sleep(.25);hit(back);time.sleep(.25)
    time.sleep(1);assert 'TAMO-3D' not in workers()[1]
    created=logs().count('Native depth viewport initialized')-start;assert 0<created<=12
    mark('rapid_exercise_navigation',{'pairs':12,'initialized':created,'retained_workers':0,'seconds':time.monotonic()-began})
    ui.launch('You',theme='Dark');root=ui.dump();wardrobe=find(root,'Wardrobe');hit(wardrobe);time.sleep(.8);back=find(ui.dump(),'Go back','content-desc');hit(back);time.sleep(.6)
    for i in range(6):hit(wardrobe);time.sleep(.3);hit(back);time.sleep(.3)
    time.sleep(.8);assert workers()[1].count('TAMO-Avatar')<=1
    capture('you-after-navigation');mark('six_wardrobe_navigation_pairs_no_worker_growth')
    raw=logs();assert not any(x in raw for x in ('FATAL EXCEPTION','rendering failed','Could not'))
    system=ui.adb('logcat','-d','-b','main','-b','system','-b','crash','-s','ActivityManager:E','InputDispatcher:W')
    (out/'system-errors.txt').write_text(system,encoding='utf-8')
    assert 'ANR in com.example.tamo' not in system and not re.search(r'com\.example\.tamo[^\n]*not responding',system)
    (out/'ui-gfxinfo.txt').write_text(ui.adb('shell','dumpsys','gfxinfo','com.example.tamo'),encoding='utf-8')
    mark('no_native_errors')
except BaseException:result['failure']=traceback.format_exc();save();raise
finally:(out/'renderer-log.txt').write_text(logs(),encoding='utf-8')
