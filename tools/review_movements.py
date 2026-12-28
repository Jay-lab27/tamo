"""Exercise guide render and interaction review for the TAMO debug build."""
import sys,time,json,re
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parent))
import review_prototype as ui

names=re.findall(r'    Exercise\("([^"]+)"',(ui.ROOT/'shared/src/commonMain/kotlin/com/example/tamo/ui/PrototypeState.kt').read_text(encoding='utf-8'))
results=[]
ui.adb('logcat','-c')
for i,name in enumerate(names):
 ui.launch('Exercise',name)
 ui.tap('Pause demo')
 root=ui.dump()
 assert any(name==n.get('text') for n in root.iter('node'))
 assert any('shaded 3D movement demonstration' in n.get('content-desc','') for n in root.iter('node'))
 ui.shot(f'guide-{i:02}')
 results.append(name);print('PASS guide:',name,flush=True)
(ui.OUT/'movement-guide-review.json').write_text(json.dumps(results,indent=2))
print(ui.adb('logcat','-d','-s','AndroidRuntime:E'),flush=True)
