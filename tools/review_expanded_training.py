"""Review the new native guides, progression route and warm-up/cooldown templates."""
import sys,time,re,json
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parent))
import review_prototype as ui

source=(ui.ROOT/'shared/src/commonMain/kotlin/com/example/tamo/ui/ExpandedCatalog.kt').read_text(encoding='utf-8')
names=re.findall(r'^    entry\("([^"]+)"',source,re.M)+['Incline dumbbell press']
results=[]
ui.adb('shell','input','keyevent','224');ui.adb('shell','wm','dismiss-keyguard');ui.adb('logcat','-c')

def labels(root):return [n.get('text') for n in root.iter('node') if n.get('text')]
def hit(root,label):
    node=next(n for n in root.iter('node') if n.get('text')==label)
    a,b,c,d=map(int,re.findall(r'\d+',node.get('bounds')))
    ui.adb('shell','input','tap',str((a+c)//2),str((b+d)//2));time.sleep(.4)

for i,name in enumerate(names):
    ui.launch('Exercise',name,'Dark' if i%4==0 else 'Light');time.sleep(.6)
    root=ui.dump();texts=labels(root)
    expected='Incline dumbbell chest press' if name=='Incline dumbbell press' else name
    assert expected in texts,(name,texts)
    static='HOLD' in texts
    if not static:
        ui.tap('Pause demo');root=ui.dump()
    hit(root,'Angle');time.sleep(1.2)
    if not static:
        # Refresh after scrolling, because the taller negative-pull-up intro
        # can move the endpoint controls below the fold.
        ui.tap('Start position');time.sleep(1)
    ui.adb('shell','input','swipe','990','600','990','2000','220');time.sleep(.4)
    ui.shot(f'expanded-{i:02}-start')
    if not static:
        ui.tap('End position');time.sleep(1.2)
        ui.adb('shell','input','swipe','990','600','990','2000','220');time.sleep(.3)
        ui.shot(f'expanded-{i:02}-end')
    results.append({'exercise':name,'static':static,'status':'PASS'})
    print('PASS expanded guide:',name,flush=True)

ui.launch('Progressions');root=ui.dump();assert 'Build the movement.' in labels(root);ui.shot('expanded-progressions')
ui.launch('Templates','Warm-up');root=ui.dump();assert 'Full Body Warm-up' in labels(root);ui.shot('expanded-warmups')
ui.tap('Cooldown');root=ui.dump();assert 'Gentle Cooldown' in labels(root);ui.shot('expanded-cooldown')
ui.launch('Routine','Floor Dumbbells');ui.tap('Start workout');root=ui.dump();assert 'SESSION IN PROGRESS' in labels(root)
logs=ui.adb('logcat','-d','-s','TAMO-3D:I','AndroidRuntime:E')
(ui.OUT/'expanded-render-log.txt').write_text(logs,encoding='utf-8')
assert 'FATAL EXCEPTION' not in logs and 'failed' not in logs and 'Could not' not in logs,logs
assert logs.count('Native depth viewport initialized')>=len(names),logs
(ui.OUT/'expanded-training-review.json').write_text(json.dumps(results,indent=2),encoding='utf-8')
print(f'PASS {len(names)} native guides, progression route, warm-up/cooldown filters and routine start; no GPU fallback or app crashes.',flush=True)
