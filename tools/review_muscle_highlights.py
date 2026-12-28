"""Android interaction review; the host tests render the full 40-exercise audit."""
import json,re,sys,time
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parent))
import review_prototype as ui

names=['Barbell bench press','Dumbbell curl','Triceps pushdown','Leg extension','Seated leg curl','Standing calf raise','Cable face pull','Dead hang','Plank']
results=[]
ui.adb('logcat','-c')
for i,name in enumerate(names):
    ui.launch('Exercise',name,'Dark' if i==8 else 'Light')
    ui.tap('Pause demo')
    for attempt in range(6):
        root=ui.dump()
        maps=[n for n in root.iter('node') if name in n.get('content-desc','') and 'muscle map.' in n.get('content-desc','')]
        if len(maps)==2:
            boxes=[list(map(int,re.findall(r'\d+',n.get('bounds')))) for n in maps]
            if all(b[1]>200 and b[3]<2250 and b[3]-b[1]>100 for b in boxes):
                break
        ui.adb('shell','input','swipe','980','2000','980','1100','250')
    else:
        raise AssertionError('Front/back maps not visible: '+name)
    ui.shot(f'muscle-phone-{i:02}')
    if i in [0,4,8]:
        ui.tap('Highlight target muscles')
        root=ui.dump()
        assert not any('muscle map.' in n.get('content-desc','') for n in root.iter('node')),name
        ui.shot(f'muscle-phone-{i:02}-off')
        ui.tap('Highlight target muscles')
    results.append(name)
    print('PASS muscle maps:',name,flush=True)
errors=ui.adb('logcat','-d','-s','AndroidRuntime:E')
assert 'FATAL EXCEPTION' not in errors,errors
(ui.OUT/'muscle-interaction-review.json').write_text(json.dumps(results,indent=2))
print('PASS 9 native guide checks, highlight toggles and dark mode; no fatal app errors.',flush=True)
