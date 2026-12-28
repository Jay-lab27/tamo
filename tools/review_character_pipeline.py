"""Exercise real GPU frames, wardrobe hot swaps, lifecycle and offline recovery.

Uses existing isolated debug previews. Does not seed or modify saved progress.
Artifacts: tmp/prototype-review/character-*.png and character-pipeline.json.
"""
import io,json,re,time
from PIL import Image,ImageChops
import review_prototype as ui

result={}
def capture(): return Image.open(io.BytesIO(ui.adb('exec-out','screencap','-p',binary=True))).convert('RGB')
def bounds(node): return list(map(int,re.findall(r'\d+',node.get('bounds'))))
def tap_node(node):
    x1,y1,x2,y2=bounds(node)
    ui.adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2))
def find(root,label,attr='text'):
    return next(n for n in root.iter('node') if n.get(attr)==label)
def threads():
    pid=ui.adb('shell','pidof','com.example.tamo').strip()
    return ui.adb('shell','ps','-T','-p',pid)
def logs(): return ui.adb('logcat','-d','-s','TAMO-3D:I','AndroidRuntime:E')
def worker_ticks(name):
    pid=ui.adb('shell','pidof','com.example.tamo').strip()
    rows=ui.adb('shell','ps','-T','-p',pid,'-o','TID,NAME').splitlines()[1:]
    total=0
    for row in rows:
        fields=row.split()
        if name not in row:continue
        stat=ui.adb('shell','run-as','com.example.tamo','cat',f'/proc/{pid}/task/{fields[0]}/stat').split(') ',1)[1].split()
        total+=int(stat[11])+int(stat[12])
    return total

ui.adb('logcat','-c')
ui.launch('Character','wardrobe')
root=ui.dump()
stage=next(n for n in root.iter('node') if 'Drag horizontally to turn' in n.get('content-desc',''))
box=bounds(stage)
time.sleep(2)
assert 'Character depth viewport initialized' in logs(),logs()
assert 'TAMO-Avatar' in threads()
initializations=logs().count('Character depth viewport initialized')
random=find(root,'Randomize')
before=capture().crop(box)
for i in range(20):
    tap_node(random)
    time.sleep(.15)
time.sleep(1)
after=capture().crop(box)
assert ImageChops.difference(before,after).getbbox(),'Wardrobe did not change pixels'
assert logs().count('Character depth viewport initialized')==initializations,'Hot swap recreated the renderer'
result['twenty_customizations_without_context_recreation']=True
ui.shot('character-hot-swap')

x1,y1,x2,y2=box
ui.adb('shell','input','swipe',str((x1+x2)//2),str((y1+y2)//2),str(x2-25),str((y1+y2)//2),'350')
time.sleep(.4)
turned=capture().crop(box)
assert ImageChops.difference(after,turned).getbbox(),'Turn did not change the image'
result['touch_turn_changed_rendered_pixels']=True
ui.shot('character-turned')
ui.tap('Run')
time.sleep(.3)
a=capture().crop(box);time.sleep(.4);b=capture().crop(box)
assert ImageChops.difference(a,b).getbbox(),'Run did not animate'
result['run_changes_actual_gpu_pixels']=True
ui.shot('character-running')
ui.tap('Walk');ui.shot('character-walking')

# Offline is a real disabled transport check on the selected emulator.
wifi=ui.adb('shell','settings','get','global','wifi_on').strip()
mobile=ui.adb('shell','settings','get','global','mobile_data').strip()
try:
    ui.adb('shell','svc','wifi','disable');ui.adb('shell','svc','data','disable')
    ui.launch('Character','wardrobe')
    ui.dump();time.sleep(2)
    assert 'TAMO-Avatar' in threads()
    result['offline_character_load']=True
finally:
    if wifi=='1':ui.adb('shell','svc','wifi','enable')
    if mobile=='1':ui.adb('shell','svc','data','enable')

# Render worker release is checked using in-app navigation, without force-stop.
ui.launch('Exercise','Leg extension')
ui.dump();time.sleep(1)
assert 'TAMO-3D' in threads()
ui.adb('shell','input','swipe','1000','2000','1000','300','300')
ui.adb('shell','input','swipe','1000','2000','1000','300','300')
time.sleep(.6)
ticks=worker_ticks('TAMO-3D');time.sleep(1.5)
assert worker_ticks('TAMO-3D')-ticks<=2,'Offscreen exercise kept consuming render CPU'
result['offscreen_exercise_worker_idle']=True
ui.tap('Go back',attr='content-desc')
deadline=time.monotonic()+8
while 'TAMO-3D' in threads() and time.monotonic()<deadline: time.sleep(.2)
assert 'TAMO-3D' not in threads(),'Exercise worker retained after navigation'
result['exercise_worker_released_on_navigation']=True
ui.launch('Wardrobe');ui.dump();time.sleep(1)
assert 'TAMO-Avatar' in threads()
ui.tap('Go back',attr='content-desc');time.sleep(1)
# Home has one intentional avatar worker. Repeated transitions must not accumulate workers.
home_count=threads().count('TAMO-Avatar')
ui.tap('YOU')
you_root=ui.dump()
wardrobe_button=find(you_root,'Wardrobe')
tap_node(wardrobe_button);time.sleep(.5)
back_button=next(n for n in ui.dump().iter('node') if n.get('content-desc')=='Go back')
tap_node(back_button);time.sleep(.5)
for _ in range(5):
    tap_node(wardrobe_button);time.sleep(.35)
    tap_node(back_button);time.sleep(.35)
time.sleep(1)
assert threads().count('TAMO-Avatar')<=max(1,home_count),threads()
result['five_rapid_navigation_cycles_no_worker_accumulation']=True

ui.launch('Character','wardrobe');ui.dump();time.sleep(1)
ui.adb('shell','am','send-trim-memory','com.example.tamo','RUNNING_LOW')
root=ui.dump();tap_node(find(root,'Randomize'));time.sleep(1)
assert 'TAMO-Avatar' in threads()
result['running_low_memory_trim_and_new_look']=True
ui.adb('shell','input','keyevent','3');time.sleep(.8)
ticks=worker_ticks('TAMO-Avatar');time.sleep(2)
assert worker_ticks('TAMO-Avatar')-ticks<=2,'Background avatar kept consuming render CPU'
result['background_avatar_worker_idle']=True
ui.adb('shell','am','start','-n','com.example.tamo/.MainActivity','-f','0x20020000')
time.sleep(1)
memory=[]
for i in range(6):
    time.sleep(15)
    memory.append(ui.adb('shell','dumpsys','meminfo','com.example.tamo'))
    print('Continuous playback:',(i+1)*15,'seconds',flush=True)
ui.shot('character-soak-end')
(ui.OUT/'character-soak-memory.txt').write_text('\n\n'.join(memory),encoding='utf-8')
result['continuous_playback_seconds']=90
errors=logs()
assert 'FATAL EXCEPTION' not in errors and 'failed' not in errors and 'Could not' not in errors,errors
(ui.OUT/'character-renderer-log.txt').write_text(errors,encoding='utf-8')
result['fatal_or_gpu_errors']=False
(ui.OUT/'character-pipeline.json').write_text(json.dumps(result,indent=2),encoding='utf-8')
print(json.dumps(result,indent=2),flush=True)
