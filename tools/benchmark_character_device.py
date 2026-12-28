"""Real Android frame/memory captures. GPU occupancy is deliberately not inferred.

Run before and after on the SAME emulator/device, build type and power state.
The raw gfxinfo data includes Compose UI frames; it is not a native GPU timer.
"""
import argparse, json, os, re, statistics, subprocess, time
from pathlib import Path

p = argparse.ArgumentParser()
p.add_argument('--label', required=True)
p.add_argument('--seconds', type=int, default=20)
p.add_argument('--install', action='store_true')
p.add_argument('--apk', default='androidApp/build/outputs/apk/debug/androidApp-debug.apk')
args = p.parse_args()
root = Path(__file__).resolve().parents[1]
out = root/'tmp/character-performance'/args.label
out.mkdir(parents=True, exist_ok=True)
serial = os.environ.get('TAMO_ADB_SERIAL', 'emulator-5554')
def adb(*argv, binary=False):
    r = subprocess.run(['D:/AndroidSdk/platform-tools/adb.exe', '-s', serial, *argv], capture_output=True, check=True, timeout=45)
    return r.stdout if binary else r.stdout.decode(errors='replace')
if args.install:
    adb('install', '-r', str(root/args.apk))
meta = {k: adb('shell','getprop',k).strip() for k in ['ro.product.model','ro.build.version.release','ro.hardware','ro.kernel.qemu','ro.opengles.version']}
adb('logcat','-c')
start = time.perf_counter()
adb('shell','am','start','-S','-W','-n','com.example.tamo/.MainActivity','--es','preview_route','Exercise','--es','preview_arg',"'Leg extension'")
meta['activity_start_seconds'] = time.perf_counter()-start
time.sleep(4)
adb('shell','dumpsys','gfxinfo','com.example.tamo','reset')
pid=adb('shell','pidof','com.example.tamo').strip()
ticks_per_second=int(adb('shell','getconf','CLK_TCK').strip())
def cpu_ticks():
    fields=adb('shell','run-as','com.example.tamo','cat',f'/proc/{pid}/stat').split(') ',1)[1].split()
    return int(fields[11])+int(fields[12])
cpu_start=cpu_ticks();cpu_began=time.perf_counter()
samples=[]
for _ in range(args.seconds//5):
    time.sleep(5)
    samples.append(adb('shell','dumpsys','meminfo','com.example.tamo'))
meta['process_cpu_percent_of_one_core']=(cpu_ticks()-cpu_start)/ticks_per_second/(time.perf_counter()-cpu_began)*100
pss=[int(re.search(r'TOTAL PSS:\s+(\d+)',s).group(1)) for s in samples]
meta['process_pss_kib_samples']=pss
meta['process_pss_kib_mean']=statistics.mean(pss)
gfx=adb('shell','dumpsys','gfxinfo','com.example.tamo','framestats')
for key,pattern in {
    'gfxinfo_total_frames':r'Total frames rendered:\s+(\d+)',
    'gfxinfo_frame_p95_ms':r'95th percentile:\s+(\d+)ms',
    'gfxinfo_janky_percent':r'Janky frames:\s+\d+\s+\(([\d.]+)%\)',
}.items():
    match=re.search(pattern,gfx)
    if match:meta[key]=float(match.group(1))
(out/'gfxinfo.txt').write_text(gfx)
(out/'memory.txt').write_text('\n\n'.join(samples))
(out/'cpu.txt').write_text(adb('shell','dumpsys','cpuinfo'))
(out/'viewport.png').write_bytes(adb('exec-out','screencap','-p',binary=True))
render_log=adb('logcat','-d','-s','TAMO-3D:I','AndroidRuntime:E')
(out/'renderer-log.txt').write_text(render_log)
meta['native_swap_fps_windows']=[float(x) for x in re.findall(r'exercise measured swaps=\d+ fps=([\d.]+)',render_log)]
times=[]
for block in gfx.split('---PROFILEDATA---')[1::2]:
    lines=[x.strip() for x in block.strip().splitlines() if x.strip()]
    if not lines: continue
    columns=lines[0].split(',')
    if 'FrameCompleted' not in columns: continue
    for line in lines[1:]:
        values=line.split(',')
        if len(values)<len(columns): continue
        row=dict(zip(columns,values))
        if row.get('Flags')!='0': continue
        duration=(int(row['FrameCompleted'])-int(row['IntendedVsync']))/1e6
        if 0<duration<1000: times.append(duration)
times.sort()
meta['compose_frame_count']=len(times)
if times:
    meta.update(compose_frame_p50_ms=statistics.median(times),compose_frame_p95_ms=times[int((len(times)-1)*.95)],compose_frame_over_16_67_percent=100*sum(t>16.667 for t in times)/len(times))
meta['observation_seconds']=args.seconds
meta['gpu_occupancy']='unavailable: no GPU profiler attached'
(out/'summary.json').write_text(json.dumps(meta,indent=2))
print(json.dumps(meta,indent=2))
