"""Android UI review helper for TAMO's debug-only screen entry points.

python tools/review_prototype.py --routes Home,Train,Move,Stats,You
Omit --routes to render every route. Screenshots and a compact result manifest
are review artifacts under tmp/prototype-review, never app resources.
"""
from pathlib import Path
import argparse,json,os,re,shlex,subprocess,time,xml.etree.ElementTree as ET

ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'tmp/prototype-review'
OUT.mkdir(parents=True,exist_ok=True)
ADB=r'D:/AndroidSdk/platform-tools/adb.exe'
SERIAL=os.environ.get('TAMO_ADB_SERIAL','emulator-5554')
PARSER=argparse.ArgumentParser()
PARSER.add_argument('--routes',default='')
PARSER.add_argument('--theme',default='Light')
PARSER.add_argument('--suffix',default='')
ARGS=PARSER.parse_args()

def adb(*args,binary=False):
    result=subprocess.run([ADB,'-s',SERIAL,*args],stdout=subprocess.PIPE,stderr=subprocess.PIPE,check=True)
    return result.stdout if binary else result.stdout.decode('utf-8',errors='replace')

def dump():
    for attempt in range(4):
        adb('shell','rm','-f','/sdcard/tamo-review.xml')
        try:
            value=adb('shell','uiautomator','dump','--compressed','/sdcard/tamo-review.xml')
        except subprocess.CalledProcessError:
            time.sleep(.6)
            continue
        if 'dumped' in value:
            return ET.fromstring(adb('shell','cat','/sdcard/tamo-review.xml'))
        time.sleep(.5)
    raise AssertionError('No fresh UI tree')

def launch(route,arg='',theme='Light'):
    adb('shell','am','start','-S','-n','com.example.tamo/.MainActivity','-f','0x10008000','--es','preview_route',route,'--es','preview_arg',shlex.quote(arg or '_'),'--es','preview_theme',theme)
    time.sleep(.7)

def shot(name):
    (OUT/(name+'.png')).write_bytes(adb('exec-out','screencap','-p',binary=True))

def tap(value,attr='text',scroll=True):
    for attempt in range(20 if scroll else 1):
        root=dump()
        candidates=[n for n in root.iter('node') if n.get(attr)==value]
        if candidates:
            n=candidates[0];x1,y1,x2,y2=map(int,re.findall(r'\d+',n.get('bounds')))
            if x2>x1 and y2>y1:
                adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2));time.sleep(.35);print('TAP',value,flush=True);return
        if scroll:adb('shell','input','swipe','980','2000','980','1100','250')
    raise AssertionError(f'Not visible: {attr}={value}')

if __name__=='__main__':
    text=(ROOT/'shared/src/commonMain/kotlin/com/example/tamo/ui/PrototypeState.kt').read_text(encoding='utf-8')
    routes=ARGS.routes.split(',') if ARGS.routes else [s.strip() for s in text.split('enum class Route {')[1].split('}')[0].replace('\n','').split(',') if s.strip() and s.strip()!='Splash']
    args={'Routine':'Push Day','Exercise':'Barbell bench press','MuscleDetail':'Chest','HistoryDetail':'Push Day','ShopItem':'Signal training tee','Achievement':'First lift','Legal':'Privacy policy'}
    adb('logcat','-c')
    results=[]
    for route in routes:
        try:
            launch(route,args.get(route,''),ARGS.theme)
            root=dump()
            texts=[n.get('text') for n in root.iter('node') if n.get('text')]
            assert any(n.get('package')=='com.example.tamo' for n in root.iter('node')), 'App is not visible'
            assert len(texts)>=2,'Screen has no useful content'
            shot(route+ARGS.suffix)
            results.append({'route':route,'status':'PASS','labels':texts})
            print('PASS',route,flush=True)
        except Exception as exc:
            results.append({'route':route,'status':'FAIL','error':str(exc)})
            print('FAIL',route,str(exc),flush=True)
    (OUT/f'results{ARGS.suffix}.json').write_text(json.dumps(results,indent=2),encoding='utf-8')
    errors=adb('logcat','-d','-s','AndroidRuntime:E')
    (OUT/f'crash-log{ARGS.suffix}.txt').write_text(errors,encoding='utf-8')
    print('Reviewed',len(results),'screens;',sum(r['status']=='FAIL' for r in results),'failures; fatal crashes:',errors.count('FATAL EXCEPTION'),flush=True)
