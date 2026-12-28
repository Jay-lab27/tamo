"""Same production You/Wardrobe navigation on both APKs; restore final APK on failure."""
import argparse,hashlib,json,re,sys,time
from pathlib import Path
p=argparse.ArgumentParser()
p.add_argument('--before',default='output/TAMO-reference-athlete-debug.apk')
p.add_argument('--after',default='output/TAMO-industrial-athletes-debug.apk')
p.add_argument('--output',default='output/industrial/ui-comparison')
args=p.parse_args();sys.argv=[sys.argv[0]]
import review_prototype as ui
assert ui.SERIAL.startswith('emulator-')
out=(ui.ROOT/args.output).resolve();assert out.is_relative_to(ui.ROOT.resolve()) and not out.exists();out.mkdir(parents=True);ui.OUT=out
final=ui.ROOT/args.after;installed=None;results={}
def hit(node):
    a,b,c,d=map(int,re.findall(r'\d+',node.get('bounds')));ui.adb('shell','input','tap',str((a+c)//2),str((b+d)//2))
def find(root,label,attr='text'):return next(n for n in root.iter('node') if n.get(attr)==label)
try:
    for label,apk in [('before',ui.ROOT/args.before),('after',final)]:
        ui.adb('install','-r',str(apk));installed=label;ui.adb('logcat','-c');ui.launch('You',theme='Dark');root=ui.dump();entry=find(root,'Wardrobe')
        hit(entry);time.sleep(.7);back=find(ui.dump(),'Go back','content-desc');hit(back);time.sleep(.7)
        ui.adb('shell','dumpsys','gfxinfo','com.example.tamo','reset');began=time.monotonic()
        for i in range(12):hit(entry);time.sleep(.25);hit(back);time.sleep(.25)
        time.sleep(1);elapsed=time.monotonic()-began
        raw=ui.adb('shell','dumpsys','gfxinfo','com.example.tamo');(out/(label+'-gfxinfo.txt')).write_text(raw,encoding='utf-8')
        jank=re.search(r'Janky frames:\s+(\d+)\s+\(([\d.]+)%\)',raw)
        assert jank,raw[:1000]
        results[label]={'apk_sha256':hashlib.sha256(apk.read_bytes()).hexdigest(),'navigation_pairs':12,'seconds':elapsed,'frames':int(re.search(r'Total frames rendered:\s+(\d+)',raw).group(1)),'janky_frames':int(jank.group(1)),'janky_percent':float(jank.group(2)),'ui_p50_ms':int(re.search(r'50th percentile:\s+(\d+)ms',raw).group(1)),'ui_p95_ms':int(re.search(r'95th percentile:\s+(\d+)ms',raw).group(1)),'scope':'Android gfxinfo Java/HWUI frames during scripted production navigation; includes 30Hz idle character updates; not native swap FPS'}
        errors=ui.adb('logcat','-d','-b','main','-b','system','-b','crash','-s','ActivityManager:E','InputDispatcher:W','AndroidRuntime:E','TAMO-3D:E');(out/(label+'-errors.txt')).write_text(errors,encoding='utf-8')
        assert 'ANR in com.example.tamo' not in errors and 'FATAL EXCEPTION' not in errors and 'rendering failed' not in errors
        ui.shot(label+'-you');(out/'comparison.json').write_text(json.dumps(results,indent=2),encoding='utf-8');print(label,json.dumps(results[label]),flush=True)
finally:
    if installed!='after':ui.adb('install','-r',str(final))
