"""Read-only proof that the production viewport is moving during the soak.

Run while review_exercise_runtime.py is in its playback soak. Captures only;
does not navigate, tap, change animation phase or initialize another viewport.
"""
import io,json,os,re,time
from PIL import Image,ImageChops
import review_prototype as ui

assert ui.SERIAL.startswith('emulator-')
out=(ui.ROOT/os.environ.get('TAMO_EXERCISE_REVIEW_OUT','output/reference-athlete/runtime')).resolve()
assert out.is_relative_to(ui.ROOT.resolve())
out.mkdir(parents=True,exist_ok=True)
root=ui.dump()
stage=next(n for n in root.iter('node') if 'shaded 3D movement demonstration' in n.get('content-desc',''))
bounds=tuple(map(int,re.findall(r'\d+',stage.get('bounds'))))

def ticks():
    pid=ui.adb('shell','pidof','com.example.tamo').strip()
    rows=ui.adb('shell','ps','-T','-p',pid,'-o','TID,CMD').splitlines()[1:]
    workers=[row.split()[0] for row in rows if 'TAMO-3D' in row]
    assert len(workers)==1
    stat=ui.adb('shell','run-as','com.example.tamo','cat',f'/proc/{pid}/task/{workers[0]}/stat').split(') ',1)[1].split()
    return int(stat[11])+int(stat[12])

def frame(name):
    data=ui.adb('exec-out','screencap','-p',binary=True)
    image=Image.open(io.BytesIO(data)).convert('RGB').crop(bounds)
    image.save(out/f'{name}.png')
    return image

checks=[]
for sample in range(3):
    if sample:time.sleep(20)
    first_ticks=ticks();first=frame(f'live-proof-{sample}-a')
    time.sleep(.9)
    second=frame(f'live-proof-{sample}-b');delta=ticks()-first_ticks
    changed=ImageChops.difference(first,second).getbbox() is not None
    assert changed and delta>0,'Foreground viewport stopped animating'
    checks.append({'sample':sample,'viewport_pixels_changed':changed,'worker_cpu_ticks':delta})
    print('PASS actual production viewport motion',sample,'worker ticks',delta,flush=True)
(out/'continuous-playback-proof.json').write_text(json.dumps(checks,indent=2)+'\n',encoding='utf-8')
