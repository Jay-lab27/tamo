"""Measure actual native companion swaps on the currently installed test APK."""
import argparse,hashlib,json,re,statistics,sys,time
from pathlib import Path
parser=argparse.ArgumentParser();parser.add_argument('--label',required=True);parser.add_argument('--apk',required=True);parser.add_argument('--seconds',type=int,default=30);parser.add_argument('--verify-motion',action='store_true');args=parser.parse_args()
assert args.seconds>=30
sys.argv=[sys.argv[0]]
import review_prototype as ui
assert ui.SERIAL.startswith('emulator-')
assert re.fullmatch(r'[A-Za-z0-9_-]{1,60}',args.label)
out=ui.ROOT/'output/industrial'/args.label;assert not out.exists();out.mkdir(parents=True);ui.OUT=out
ui.adb('logcat','-c');ui.launch('Character','wardrobe','Dark');ui.dump();ui.tap('Run')
time.sleep(5)
pid=ui.adb('shell','pidof','com.example.tamo').strip()
def cpu():
    s=ui.adb('shell','run-as','com.example.tamo','cat',f'/proc/{pid}/stat').split(') ',1)[1].split();return int(s[11])+int(s[12])
ui.adb('logcat','-c');samples=[];began=time.monotonic();before=cpu()
while time.monotonic()-began<args.seconds:
    time.sleep(5);raw=ui.adb('shell','dumpsys','meminfo','com.example.tamo');(out/f'memory-{len(samples)}.txt').write_text(raw,encoding='utf-8')
    m=re.search(r'TOTAL PSS:\s+(\d+)',raw) or re.search(r'TOTAL\s+(\d+)',raw)
    samples.append({'seconds':time.monotonic()-began,'pss_kib':int(m.group(1)) if m else None})
elapsed=time.monotonic()-began;after=cpu();raw=ui.adb('logcat','-d','--pid',pid,'-s','TAMO-3D:I','AndroidRuntime:E');(out/'renderer-log.txt').write_text(raw,encoding='utf-8')
rows=re.findall(r'avatar measured swaps=120 fps=([\d.]+) render_p50_ms=([\d.]+) render_p95_ms=([\d.]+)',raw)
assert len(rows)>=3,'Too few completed native frame windows'
assert not any(x in raw for x in ('FATAL EXCEPTION','rendering failed','Could not'))
fps=[float(x[0]) for x in rows]
clock=ui.adb('shell','getconf','CLK_TCK').strip();assert clock.isdigit()
result={'scope':'Actual native companion in Character Studio, Run motion; 5s warm-up; CPU includes whole app','apk':args.apk,'sha256':hashlib.sha256(Path(args.apk).read_bytes()).hexdigest(),'seconds':elapsed,'process_cpu_percent_one_core':(after-before)/int(clock)/elapsed*100,'windows':len(rows),'fps_median':statistics.median(fps),'fps_min':min(fps),'fps_max':max(fps),'render_cpu_swap_p50_ms_median':statistics.median(float(x[1]) for x in rows),'render_cpu_swap_p95_ms_median':statistics.median(float(x[2]) for x in rows),'memory':samples,'gpu_occupancy':'Unavailable on SwiftShader emulator','model':ui.adb('shell','getprop','ro.product.model').strip()}
ui.shot('actual-running-character')
if args.verify_motion:
    import io
    from PIL import Image,ImageChops
    root=ui.dump();node=next(n for n in root.iter('node') if 'Drag horizontally to turn' in n.get('content-desc',''));area=list(map(int,re.findall(r'\d+',node.get('bounds'))))
    def body():return Image.open(io.BytesIO(ui.adb('exec-out','screencap','-p',binary=True))).convert('RGB').crop(area)
    a=body();time.sleep(.7);b=body();assert ImageChops.difference(a,b).getbbox(),'Body stopped moving at the end of the soak'
    task_rows=ui.adb('shell','ps','-T','-p',pid,'-o','TID,CMD');assert task_rows.count('TAMO-Avatar')==1
    result['end_motion_changed_actual_pixels']=True;result['render_workers_at_end']=1
(out/'measurement.json').write_text(json.dumps(result,indent=2),encoding='utf-8');print(json.dumps(result,indent=2),flush=True)
