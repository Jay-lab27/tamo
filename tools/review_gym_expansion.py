"""Focused Android review of the added gym content and native animations."""
import json,re,sys,time
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parent))
import review_prototype as ui

source=(ui.ROOT/'shared/src/commonMain/kotlin/com/example/tamo/ui/PrototypeState.kt').read_text(encoding='utf-8')
names=re.findall(r'    Exercise\("([^"]+)"',source)[25:]
routines=re.findall(r'    Routine\("([^"]+)"',source)[14:]
results=[]
ui.adb('logcat','-c')
for i,name in enumerate(names):
    ui.launch('Exercise',name)
    ui.tap('Pause demo')
    root=ui.dump()
    assert any(n.get('text')==name for n in root.iter('node')),name
    for position in ['Start','End']:
        ui.tap(position+' position')
        root=ui.dump()
        demo=next(n for n in root.iter('node') if 'shaded 3D movement demonstration' in n.get('content-desc',''))
        bounds=list(map(int,re.findall(r'\d+',demo.get('bounds'))))
        ui.shot(f'gym-{i:02}-{position.lower()}')
        results.append({'exercise':name,'position':position,'bounds':bounds})
    print('PASS guide:',name,flush=True)
for name in routines:
    ui.launch('Routine',name)
    root=ui.dump()
    assert any(n.get('text')==name for n in root.iter('node')),name
    ui.tap('Start workout')
    root=ui.dump()
    assert any(n.get('text')=='SESSION IN PROGRESS' for n in root.iter('node')),name
    assert any(n.get('text')=='KG' for n in root.iter('node')),name
    print('PASS routine:',name,flush=True)
errors=ui.adb('logcat','-d','-s','AndroidRuntime:E')
assert 'FATAL EXCEPTION' not in errors,errors
(ui.OUT/'gym-expansion-review.json').write_text(json.dumps(results,indent=2))
print(f'PASS {len(names)} guides at two positions and {len(routines)} routine starts; no fatal app crashes.',flush=True)
