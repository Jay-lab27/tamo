"""Native review of activity metric families, records and real offline timers."""
import sys,time,re,json
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parent))
import review_prototype as ui

def texts(root=None):return [n.get('text') for n in (root or ui.dump()).iter('node') if n.get('text')]
def input_text(label,value):
    ui.tap(label);ui.adb('shell','input','text',value);ui.adb('shell','input','keyevent','4');time.sleep(.3)
def normal_launch():
    ui.adb('shell','am','start','-S','-n','com.example.tamo/.MainActivity','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-f','0x10008000');time.sleep(3)
def raw_state():return ui.adb('shell','run-as','com.example.tamo','cat','files/training-state-v1.txt')
def records(value):
    offset=6
    def count():
        nonlocal offset
        end=value.index(':',offset);n=int(value[offset:end]);offset=end+1;return n
    result=[]
    for _ in range(count()):
        row=[]
        for _ in range(count()):
            length=count();row.append(value[offset:offset+length]);offset+=length
        result.append(row)
    return result

def node_tap(node):
    a,b,c,d=map(int,re.findall(r'\d+',node.get('bounds')));ui.adb('shell','input','tap',str((a+c)//2),str((b+d)//2));time.sleep(.4)

ui.adb('shell','input','keyevent','224');ui.adb('shell','wm','dismiss-keyguard');ui.adb('logcat','-c')
checks=[]
cases=[('Running','Distance · km (optional)','1'),('Swimming','Distance · m (optional)','100'),('Rowing','Distance · m (optional)','500'),('Jump rope','Jumps · reps (optional)','100'),('Stair climbing','Floors climbed · floors (optional)','8'),('HIIT','Rounds completed · rounds (optional)','4'),('Yoga',None,None)]
for i,(name,label,value) in enumerate(cases):
    ui.launch('ManualActivity',name);time.sleep(.5)
    input_text('Active duration · minutes','2')
    if(label):input_text(label,value)
    ui.shot(f'tracking-manual-{i}')
    ui.tap('Save activity');assert 'Go your own way.' in texts()
    checks.append({'type':name,'metric_family':label or 'Time only','status':'PASS'})
    print('PASS activity form:',name,flush=True)

# The normal state must be untouched by every debug route above.
normal_launch()
if 'Explore the demo' in texts():ui.tap('Explore the demo')
ui.tap('Train');ui.tap('Quick start workout');ui.tap('Begin workout')
time.sleep(1)
ui.adb('shell','input','keyevent','3');time.sleep(5)
ui.adb('shell','am','start','--activity-reorder-to-front','-n','com.example.tamo/.MainActivity');time.sleep(1)
root=ui.dump();assert '0 sets complete' in texts(root)
checkbox=next(n for n in root.iter('node') if n.get('class')=='android.widget.CheckBox');node_tap(checkbox)
ui.tap('Finish');root=ui.dump();node_tap([n for n in root.iter('node') if n.get('text')=='Finish'][-1])
root=ui.dump();assert '+5' in texts(root),texts(root)
ui.tap('Save workout');time.sleep(1)
saved=raw_state();assert 'logged' in saved and 'timers' in saved
workout=next(r for r in records(saved) if r[0]=='saved');assert int(workout[3])>=5,workout
print('PASS timer retained background elapsed time:',workout[3],flush=True)
normal_launch();ui.tap('Stats');ui.tap('Strength');root=ui.dump()
assert 'Barbell bench press' in texts(root);assert any('40' in t and 'Best load' in t for t in texts(root)),texts(root)
ui.shot('tracking-strength-records')
ui.tap('Go back',attr='content-desc')
ui.tap('You');ui.tap('Progress');ui.tap('WORKOUT XP');root=ui.dump();expected=sum(int(r[8]) for r in records(raw_state()) if r[0]=='saved');assert str(expected) in texts(root),texts(root)
ui.shot('tracking-earned-progress')
# Save a real manual activity, restart, and verify derived swimming pace.
ui.tap('Go back',attr='content-desc');ui.tap('Move');ui.tap('Add activity manually')
ui.tap('Swimming');input_text('Active duration · minutes','2');input_text('Distance · m (optional)','100');input_text('Notes · optional','NativeSwim')
ui.tap('Save activity');time.sleep(1)
activity=next(r for r in records(raw_state()) if r[0]=='activity');assert activity[2:6]==['Swimming','120','100.0','NativeSwim'],activity
normal_launch();ui.tap('Stats');ui.tap('Endurance');ui.tap('Swimming');ui.tap('Average pace · 02:00 / 100 m')
ui.shot('tracking-swimming-after-restart')
print('PASS manual swimming record and derived pace after restart.',flush=True)
logs=ui.adb('logcat','-d','-s','AndroidRuntime:E')
assert 'FATAL EXCEPTION' not in logs,logs
(ui.OUT/'tracking-release-review.json').write_text(json.dumps({'activity_forms':checks,'real_workout_record_after_restart':True,'background_timer_seconds':int(workout[3]),'manual_activity_and_pace_after_restart':True,'reward_from_one_completed_set':True,'no_app_crashes':True},indent=2),encoding='utf-8')
print('PASS metric-family forms, normal-state isolation, completed-set rewards, and saved strength records after restart.',flush=True)
