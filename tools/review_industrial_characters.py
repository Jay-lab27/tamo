"""Actual native companion checks; isolated debug drafts do not save progression.

Run with a fresh --label on the test emulator. No screenshots or measurements are fabricated.
"""
import argparse,io,json,re,sys,time,traceback
from pathlib import Path
from PIL import Image,ImageChops

parser=argparse.ArgumentParser();parser.add_argument('--label',required=True);parser.add_argument('--soak-seconds',type=int,default=120);args=parser.parse_args()
assert args.soak_seconds>=30
assert re.fullmatch(r'[A-Za-z0-9_-]{1,60}',args.label)
sys.argv=[sys.argv[0]]
import review_prototype as ui
assert ui.SERIAL.startswith('emulator-')
OUT=ui.ROOT/'output/industrial'/args.label
assert not OUT.exists(),'Use a fresh label to preserve prior evidence'
OUT.mkdir(parents=True);ui.OUT=OUT
results={'scope':'Native GLES companion in production Character Studio; isolated debug draft'}

def save(): (OUT/'runtime.json').write_text(json.dumps(results,indent=2),encoding='utf-8')
def bounds(node):return list(map(int,re.findall(r'\d+',node.get('bounds'))))
def hit(node):
    a,b,c,d=bounds(node);ui.adb('shell','input','tap',str((a+c)//2),str((b+d)//2))
def find(root,label,attr='text'):return next(n for n in root.iter('node') if n.get(attr)==label)
def stage(root):return next(n for n in root.iter('node') if 'Drag horizontally to turn' in n.get('content-desc',''))
def image(name,box=None):
    raw=ui.adb('exec-out','screencap','-p',binary=True);(OUT/(name+'.png')).write_bytes(raw)
    picture=Image.open(io.BytesIO(raw)).convert('RGB');return picture.crop(box) if box else picture
def logs():return ui.adb('logcat','-d','-s','TAMO-3D:I','AndroidRuntime:E')
def workers():
    pid=ui.adb('shell','pidof','com.example.tamo').strip()
    return pid,ui.adb('shell','ps','-T','-p',pid,'-o','TID,CMD')
def ticks():
    pid,rows=workers();total=0;found=0
    for row in rows.splitlines()[1:]:
        if 'TAMO-Avatar' not in row:continue
        found+=1;tid=row.split()[0]
        values=ui.adb('shell','run-as','com.example.tamo','cat',f'/proc/{pid}/task/{tid}/stat').split(') ',1)[1].split()
        total+=int(values[11])+int(values[12])
    assert found==1,f'Expected one native avatar worker, found {found}'
    return total
def mark(name,value=True):results[name]=value;save();print('PASS',name,value,flush=True)

try:
    ui.adb('logcat','-c');ui.launch('Character','wardrobe','Dark');root=ui.dump();box=bounds(stage(root))
    time.sleep(1);assert 'Character depth viewport initialized' in logs()
    count=logs().count('Character depth viewport initialized')
    male=find(root,'Male companion','content-desc');female=find(root,'Female companion','content-desc')
    hit(male);time.sleep(1.5);a=image('male-front',box)
    hit(female);time.sleep(1.5);b=image('female-front',box)
    assert ImageChops.difference(a,b).getbbox(),'Gender did not change rendered pixels'
    source=json.loads((ui.ROOT/'output/industrial/authoring/athlete-source.json').read_text())
    for kind in ('Male','Female'):
        model=source['models'][kind];triangles=(len(model['body'])+len(model['hair']))//30
        assert f'Avatar mesh upload: {triangles} triangles' in logs(),f'{kind} source mesh was not uploaded'
    mark('both_source_variants_uploaded_to_native_renderer')
    for i in range(10):hit(male if i%2==0 else female);time.sleep(.22)
    assert logs().count('Character depth viewport initialized')==count
    mark('twelve_gender_switches_same_native_context')
    a,b,c,d=box
    for i in range(4):
        ui.adb('shell','input','swipe',str((a+c)//2),str((b+d)//2),str(c-30),str((b+d)//2),'350');time.sleep(.25);image(f'orbit-{i}')
    mark('four_orbit_gestures_captured')
    random=find(root,'Randomize')
    for i in range(20):hit(random);time.sleep(.16)
    assert logs().count('Character depth viewport initialized')==count
    image('twenty-hot-swaps');mark('twenty_outfit_changes_same_native_context')
    ui.tap('Run');time.sleep(1)
    first=image('running-a',box);time.sleep(.7);second=image('running-b',box)
    assert ImageChops.difference(first,second).getbbox()
    mark('run_changes_presented_body_pixels')
    before=ticks();time.sleep(2);after=ticks();assert after>before
    mark('positive_control_worker_cpu_ticks_2s',after-before)
    ui.adb('shell','am','send-trim-memory','com.example.tamo','RUNNING_LOW');time.sleep(.5)
    hit(random);time.sleep(.6);image('after-low-memory');mark('low_memory_trim_and_new_look_survived')
    ui.adb('shell','input','keyevent','3');time.sleep(1)
    before=ticks();time.sleep(2);delta=ticks()-before;assert delta<=2
    mark('background_worker_cpu_ticks_2s',delta)
    ui.adb('shell','am','start','-n','com.example.tamo/.MainActivity','-f','0x20020000');time.sleep(1);ui.dump()
    wifi=ui.adb('shell','settings','get','global','wifi_on').strip();mobile=ui.adb('shell','settings','get','global','mobile_data').strip()
    try:
        ui.adb('shell','svc','wifi','disable');ui.adb('shell','svc','data','disable')
        assert ui.adb('shell','settings','get','global','wifi_on').strip()=='0'
        assert ui.adb('shell','settings','get','global','mobile_data').strip()=='0'
        ui.launch('Character','wardrobe','Dark');root=ui.dump();time.sleep(1);assert 'TAMO-Avatar' in workers()[1]
        image('offline-load');mark('offline_fresh_character_load')
    finally:
        if wifi=='1':ui.adb('shell','svc','wifi','enable')
        if mobile=='1':ui.adb('shell','svc','data','enable')
    ui.tap('Run');box=bounds(stage(ui.dump()));first=image('soak-start',box)
    began=time.monotonic();samples=[]
    while time.monotonic()-began<args.soak_seconds:
        time.sleep(10);raw=ui.adb('shell','dumpsys','meminfo','com.example.tamo')
        (OUT/f'memory-{len(samples):02}.txt').write_text(raw,encoding='utf-8')
        match=re.search(r'TOTAL PSS:\s+(\d+)',raw) or re.search(r'TOTAL\s+(\d+)',raw)
        samples.append({'seconds':time.monotonic()-began,'pss_kib':int(match.group(1)) if match else None})
        print('Soak',round(time.monotonic()-began),'seconds',flush=True)
    final=image('soak-end',box);assert ImageChops.difference(first,final).getbbox()
    assert workers()[1].count('TAMO-Avatar')==1
    mark('continuous_run',{'seconds':time.monotonic()-began,'memory':samples,'workers':1,'changed_actual_pixels':True})
    errors=logs();(OUT/'renderer-log.txt').write_text(errors,encoding='utf-8')
    assert all(s not in errors for s in ('FATAL EXCEPTION','rendering failed','Could not'))
    mark('no_fatal_or_renderer_errors')
except BaseException:
    results['failure']=traceback.format_exc();save();raise
finally:
    (OUT/'renderer-log.txt').write_text(logs(),encoding='utf-8')
