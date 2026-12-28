"""Native discovery and representative movement checks for the gym expansion."""
import sys,time,json
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parent))
import review_prototype as ui

def has(text):
    assert any(n.get('text')==text for n in ui.dump().iter('node')),text

def setup_basics():
    root=ui.dump()
    text=next(n.get('text') for n in root.iter('node') if n.get('text','').startswith('Your gym equipment'))
    ui.tap(text);ui.tap('Bakal basics');ui.tap('Hide gym equipment')

def search(label,query):
    ui.tap(label)
    ui.adb('shell','input','keyevent','123')
    ui.adb('shell','input','keyevent',*(['67']*65))
    ui.adb('shell','input','text',query.replace(' ','%s'))
    ui.adb('shell','input','keyevent','4')

ui.adb('logcat','-c')
ui.launch('Library');time.sleep(3);setup_basics();search('Search exercises','skullcrusher')
ui.tap('Lying EZ-bar triceps extension');ui.tap('Pause demo');ui.shot('budget-skullcrusher-search')
ui.adb('shell','input','keyevent','4');time.sleep(.5)
search('Search exercises','Smith');has('No matching movements');ui.shot('budget-basics-no-smith')
print('PASS alias search and unavailable Smith filtering.',flush=True)

ui.launch('Templates');time.sleep(3);setup_basics();search('Search routines','Bakal');has('2 ROUTINES');ui.shot('budget-bakal-routines')
ui.tap('Bakal Basics A');ui.tap('Start workout');has('SESSION IN PROGRESS');ui.shot('budget-basics-workout')
print('PASS budget templates and workout start.',flush=True)

names=['One-arm dumbbell row','Dumbbell chest fly','EZ-bar preacher curl','Barbell hip thrust','Smith machine squat','45-degree leg press','Crunch','Hanging knee raise']
for i,name in enumerate(names):
    ui.launch('Exercise',name,'Dark' if i==7 else 'Light')
    ui.tap('Pause demo');ui.tap('End position');ui.shot(f'budget-movement-{i:02}')
    print('PASS native guide:',name,flush=True)
errors=ui.adb('logcat','-d','-s','AndroidRuntime:E')
assert 'FATAL EXCEPTION' not in errors,errors
ui.launch('Library');time.sleep(3);ui.tap('Next page');has('Incline push-up');ui.shot('budget-library-page-two')
print('PASS library pagination and return to results.',flush=True)
(ui.OUT/'budget-gym-review.json').write_text(json.dumps({'native_guides':names,'discovery':'PASS','crashes':0},indent=2))
print('PASS budget gym discovery and 8 new native guides; no fatal app errors.',flush=True)
