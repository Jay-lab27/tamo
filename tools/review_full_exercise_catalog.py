"""Run the real depth renderer for EVERY registered exercise, without seeding data.

The review Activity exists only in the debug manifest. Native completed swaps,
render CPU/driver time, per-case process CPU/PSS, loading time and actual presented
start/end screenshots are recorded. GPU occupancy is explicitly unavailable.
"""
from pathlib import Path
import argparse,hashlib,io,json,os,re,subprocess,tarfile,time

p=argparse.ArgumentParser()
p.add_argument('--label',required=True)
p.add_argument('--dark',action='store_true')
p.add_argument('--offline',action='store_true')
p.add_argument('--install',action='store_true')
p.add_argument('--apk',help='Explicit local APK for a controlled baseline comparison')
p.add_argument('--athlete',choices=['Male','Female'],default='Female')
p.add_argument('--timeout',type=int,default=1800)
p.add_argument('--exercises',help='Optional exact built-in names separated by |; otherwise the full catalog')
p.add_argument('--views',action='store_true',help='Also capture start/end from all four camera presets')
p.add_argument('--phases',help='Comma-separated loop phases to capture at the default angle, or front/side/rear with --views')
p.add_argument('--snapshots-only',action='store_true',help='Capture the catalog without timing a full loop per exercise')
p.add_argument('--no-highlight',action='store_true',help='Inspect the reference outfit without target overlays')
args=p.parse_args()
assert re.fullmatch(r'[a-zA-Z0-9_-]{1,60}',args.label)
root=Path(__file__).resolve().parents[1]
out=root/'output/exercise-audit'/args.label
assert not (out/f'{args.label}.json').exists() and not (out/'progress.json').exists(),'Use a fresh review label; previous measurements must be retained'
out.mkdir(parents=True,exist_ok=True)
serial=os.environ.get('TAMO_ADB_SERIAL','emulator-5554')
assert serial.startswith('emulator-'),'This script is limited to test emulators'
def adb(*argv,binary=False,check=True):
    r=subprocess.run(['D:/AndroidSdk/platform-tools/adb.exe','-s',serial,*argv],capture_output=True,check=check,timeout=60)
    return r.stdout if binary else r.stdout.decode(errors='replace')
deadline=time.monotonic()+120
while adb('shell','getprop','sys.boot_completed',check=False).strip()!='1':
    assert time.monotonic()<deadline,'Android did not complete boot'
    time.sleep(1)
adb('shell','input','keyevent','224')
adb('shell','wm','dismiss-keyguard')
apk=Path(args.apk).resolve() if args.apk else root/'androidApp/build/outputs/apk/debug/androidApp-debug.apk'
if args.install:adb('install','-r',str(apk))
meta={k:adb('shell','getprop',k).strip() for k in ['ro.product.model','ro.build.version.release','ro.hardware','ro.kernel.qemu','ro.opengles.version']}
meta['memory']=adb('shell','cat','/proc/meminfo')
meta['cpu']=adb('shell','cat','/proc/cpuinfo')
meta['display']=adb('shell','dumpsys','display')
if args.install:meta['installed_apk_sha256']=hashlib.sha256(apk.read_bytes()).hexdigest();meta['installed_apk']=str(apk)
meta.update(label=args.label,dark=args.dark,offline=args.offline,athlete=args.athlete,scope='Actual native exercise viewport; debug review UI, not the full production screen',gpu_occupancy='Not measured')
(out/'environment.json').write_text(json.dumps(meta,indent=2),encoding='utf-8')
wifi=adb('shell','settings','get','global','wifi_on').strip()
mobile=adb('shell','settings','get','global','mobile_data').strip()
try:
    if args.offline:
        adb('shell','svc','wifi','disable');adb('shell','svc','data','disable')
        meta['offline_observed_settings']={key:adb('shell','settings','get','global',key).strip() for key in ('wifi_on','mobile_data')}
        assert all(value=='0' for value in meta['offline_observed_settings'].values()),'Network disabling did not complete'
        (out/'environment.json').write_text(json.dumps(meta,indent=2),encoding='utf-8')
    adb('logcat','-c')
    import shlex
    extras=['--es','exercises',shlex.quote(args.exercises)] if args.exercises else []
    if args.phases:extras.extend(['--es','phases',args.phases])
    adb('shell','am','start','-S','-n','com.example.tamo/.ExerciseAuditActivity','--es','label',args.label,'--es','athlete',args.athlete,'--ez','dark',str(args.dark).lower(),'--ez','views',str(args.views).lower(),'--ez','highlight',str(not args.no_highlight).lower(),'--ez','measure',str(not args.snapshots_only).lower(),*extras)
    deadline=time.monotonic()+args.timeout
    previous=-1
    while time.monotonic()<deadline:
        time.sleep(2)
        try:
            raw=adb('shell','run-as','com.example.tamo','cat',f'files/exercise-review/{args.label}/{args.label}.json',check=False)
            data=json.loads(raw)
        except (ValueError,subprocess.SubprocessError):continue
        completed=data.get('completed',0)
        if completed!=previous:
            previous=completed
            print(f'{args.label}: {completed}/{data["expected"]} '+data['results'][-1]['exercise'],flush=True)
            (out/'progress.json').write_text(json.dumps(data,indent=2),encoding='utf-8')
        if completed==data.get('expected'):break
    else:raise AssertionError('Catalog review timed out; partial progress retained')
    archive=adb('exec-out','run-as','com.example.tamo','tar','-cf','-','-C',f'files/exercise-review/{args.label}','.',binary=True)
    with tarfile.open(fileobj=io.BytesIO(archive)) as tar:
        for member in tar.getmembers():
            if not member.isfile():continue
            dest=(out/member.name).resolve()
            assert dest.is_relative_to(out.resolve()),'Unsafe archive path'
            dest.parent.mkdir(parents=True,exist_ok=True)
            dest.write_bytes(tar.extractfile(member).read())
    logs=adb('logcat','-d','-s','TAMO-3D:I','TAMO-AUDIT:I','AndroidRuntime:E')
    (out/'renderer-log.txt').write_text(logs,encoding='utf-8')
    assert 'FATAL EXCEPTION' not in logs and 'failed' not in logs and 'Could not' not in logs,logs[-4000:]
    assert all(r['status']=='rendered' for r in data['results']),data
    print(f'PASS {len(data["results"])} individually rendered cases and their actual screenshots',flush=True)
finally:
    if args.offline:
        if wifi=='1':adb('shell','svc','wifi','enable')
        if mobile=='1':adb('shell','svc','data','enable')
