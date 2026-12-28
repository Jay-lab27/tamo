"""Normal-launch local saving review. Run on a dedicated disposable emulator."""
import sys,time,re,json
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parent))
import review_prototype as ui

def labels(root=None):
    return [n.get('text') for n in (root or ui.dump()).iter('node') if n.get('text')]
def normal_launch():
    ui.adb('shell','am','start','-S','-n','com.example.tamo/.MainActivity','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-f','0x10008000')
    time.sleep(3)
def tap_node(node):
    a,b,c,d=map(int,re.findall(r'\d+',node.get('bounds')))
    ui.adb('shell','input','tap',str((a+c)//2),str((b+d)//2));time.sleep(.4)
def saved_text():return ui.adb('shell','run-as','com.example.tamo','cat','files/training-state-v1.txt')

normal_launch()
if 'Explore the demo' in labels():ui.tap('Explore the demo')
ui.tap('Train');ui.tap('Quick start workout');ui.tap('Begin workout')
root=ui.dump()
checkbox=next(n for n in root.iter('node') if n.get('class')=='android.widget.CheckBox')
tap_node(checkbox)
ui.tap('Workout notes');ui.adb('shell','input','text','Native%spersistence%scheck');ui.adb('shell','input','keyevent','4');time.sleep(1)
before=saved_text();assert 'Native persistence check' in before,before
# Force-stop restores the incomplete workout paused with its checked set.
normal_launch();ui.tap('Train');ui.tap('Resume saved session')
root=ui.dump();assert '1 set complete' in labels(root)
# Playback controls are below the set table; locate the paused-state action
# through scrolling instead of assuming it is in the initial viewport.
ui.tap('Resume');ui.tap('Pause')
assert 'Native persistence check' in saved_text()
ui.shot('persistence-resumed-workout')
ui.tap('Finish')
root=ui.dump();tap_node([n for n in root.iter('node') if n.get('text')=='Finish'][-1])
ui.tap('Save workout');time.sleep(1)
after=saved_text();assert 'logged' in after and 'Native persistence check' in after,after
# Ensure debug previews never replace the normal saved state.
ui.launch('Exercise','Dead bug');time.sleep(1)
assert saved_text()==after,'Debug preview overwrote normal training data'
normal_launch();ui.tap('Train')
assert 'Resume saved session' not in labels(),'Completed workout offered as unfinished'
ui.tap('History')
root=ui.dump();names=[n for n in root.iter('node') if n.get('text')=='Quick workout'];assert names
tap_node(names[0]);root=ui.dump()
assert 'Native persistence check' in labels(root),labels(root)
assert any('40 kg' in t and '10' in t for t in labels(root)),labels(root)
ui.shot('persistence-saved-history')
(ui.OUT/'training-persistence-review.json').write_text(json.dumps({'interrupted_workout_restored_paused':True,'checked_sets_restored':True,'notes_restored':True,'completed_history_restored':True,'preview_isolated':True},indent=2),encoding='utf-8')
print('PASS normal-launch persistence across force-stop: checked sets, notes, paused resume, completed history and isolated debug previews.',flush=True)
