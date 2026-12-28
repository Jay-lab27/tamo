"""End-to-end review on a dedicated disposable Android emulator."""
import sys,time,re,json,os
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parent))
import review_prototype as ui

def texts(root=None):return [n.get('text') for n in (root or ui.dump()).iter('node') if n.get('text')]
def tap_node(node):
    a,b,c,d=map(int,re.findall(r'\d+',node.get('bounds')));ui.adb('shell','input','tap',str((a+c)//2),str((b+d)//2));time.sleep(.4)
def prefix(value):
    for _ in range(10):
        root=ui.dump();node=next((n for n in root.iter('node') if n.get('text','').startswith(value)),None)
        if node is not None:tap_node(node);return
        ui.adb('shell','input','swipe','980','2000','980','1000','250')
    raise AssertionError('Not visible prefix: '+value)
def edit(label,value):
    ui.tap(label);ui.adb('shell','input','keyevent',*(['KEYCODE_DEL']*100));ui.adb('shell','input','keyevent',*(['KEYCODE_FORWARD_DEL']*100));ui.adb('shell','input','text',value.replace(' ','%s'));ui.adb('shell','input','keyevent','4');time.sleep(.4)
def normal():
    ui.adb('shell','am','start','-S','-n','com.example.tamo/.MainActivity','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-f','0x10008000');time.sleep(3)
    for _ in range(6):
        labels=texts()
        if 'Explore the demo' in labels or 'Explore first' in labels:
            ui.tap('Explore first' if 'Explore first' in labels else 'Explore the demo');time.sleep(1);return
        if 'Train' in labels:return
        time.sleep(1)
    raise AssertionError('Normal launch did not reach welcome or Home')
def records():
    value=ui.adb('shell','run-as','com.example.tamo','cat','files/training-state-v1.txt');offset=6
    def count():
        nonlocal offset
        end=value.index(':',offset);n=int(value[offset:end]);offset=end+1;return n
    rows=[]
    for _ in range(count()):
        row=[]
        for _ in range(count()):
            length=count();row.append(value[offset:offset+length]);offset+=length
        rows.append(row)
    return rows
def profile():return next(r for r in records() if r[0]=='profile')[12:16]
def wait_record(kind,predicate):
    for _ in range(30):
        rows=[r for r in records() if r[0]==kind]
        if any(predicate(r) for r in rows):return
        time.sleep(.5)
    raise AssertionError('Saved record did not settle: '+kind)


out=ui.OUT/'layout-completion-flows.json'
results=json.loads(out.read_text(encoding='utf-8')) if out.exists() else {}
def passed(key):
    results[key]=True;out.write_text(json.dumps(results,indent=2),encoding='utf-8');print('PASS',key,flush=True)
stage=os.environ.get('TAMO_LAYOUT_STAGE','all')
ui.adb('shell','input','keyevent','224');ui.adb('shell','wm','dismiss-keyguard');ui.adb('logcat','-c')

if stage in ('all','planner'):
    normal()
    if 'Explore the demo' in texts():ui.tap('Explore the demo')
    ui.tap('Train');ui.tap('Weekly planner');ui.tap('Add to plan')
    prefix('Choose date ·');ui.tap('Use date');edit('Plan notes · optional','Native plan')
    ui.tap('Save plan');ui.tap('View day');ui.tap('Start planned session');ui.tap('Begin workout')
    root=ui.dump();tap_node(next(n for n in root.iter('node') if n.get('class')=='android.widget.CheckBox'))
if stage in ('all','planner','finish-planner'):
    ui.tap('Finish');root=ui.dump();tap_node([n for n in root.iter('node') if n.get('text')=='Finish'][-1]);ui.tap('Save workout');time.sleep(1)
    plan=next(r for r in records() if r[0]=='plan');assert plan[7]
    normal();ui.tap('Train');ui.tap('Weekly planner');ui.tap('View day');assert 'COMPLETED' in texts()
    ui.shot('layouts-completed-plan');ui.tap('View completed session');ui.tap('Edit session details')
    before=profile();edit('Session title','Reviewed bench');edit('Session duration · minutes','2');edit('Additional seconds · 0–59','5');edit('Session notes · optional','Corrected workout');edit('Load · kg','50')
    ui.tap('Save session changes');time.sleep(1);assert profile()==before
    w=next(r for r in records() if r[0]=='saved');assert w[2:5]==['Reviewed bench','125','Corrected workout'];assert float(w[7])==500,w
    normal();ui.tap('Stats');ui.tap('Strength');ui.tap('Barbell bench press');assert 'Your completed working sets, compared over time.' in texts()
    ui.shot('layouts-exercise-progress');passed('planner_completion_workout_edit_and_progress')

if stage in ('all','goals','remaining'):
    normal();ui.tap('You');ui.tap('Weekly fitness goals');ui.tap('Edit weekly targets')
    edit('Workouts per week · 0–14','3');edit('Active minutes per week · 0–10080','60');edit('Distance per week · km · 0–1000','5');ui.tap('Save weekly targets');time.sleep(1)
    wait_record('weeklyTargets',lambda r:r[1:]==['3','60','5.0']);normal();assert next(r for r in records() if r[0]=='weeklyTargets')[1:]==['3','60','5.0']
    ui.tap('You');ui.tap('Weekly fitness goals');ui.shot('layouts-weekly-goals');passed('goals_saved_and_restored')

if stage in ('all','activity','remaining','after-goals'):
    normal();ui.tap('Move');ui.tap('Add activity manually');ui.tap('Swimming');edit('Active duration · minutes','2');edit('Distance · m (optional)','100');ui.tap('Save activity');time.sleep(1)
    normal();ui.tap('Stats');ui.tap('Activity history');ui.tap('Swimming');ui.tap('Edit session details')
    before=profile();edit('Session duration · minutes','3');edit('Additional seconds · 0–59','0');edit('Session notes · optional','Corrected swim');edit('Distance · m (optional)','150');ui.tap('Save session changes');time.sleep(1)
    assert profile()==before
    a=next(r for r in records() if r[0]=='activity');assert a[2:6]==['Swimming','180','150.0','Corrected swim'],a
    ui.shot('layouts-corrected-activity');passed('activity_edit_preserves_reward')

if stage in ('all','reminders','remaining','after-goals'):
    normal();ui.tap('You');ui.tap('Settings');ui.tap('Notifications');ui.tap('Training reminder schedules')
    ui.shot('layouts-notification-permission')
    if 'Allow notifications' in texts():ui.tap('Allow notifications');ui.tap('Allow')
    ui.tap('Add reminder');edit('Reminder title','Native training reminder');ui.tap('Save reminder');time.sleep(1)
    wait_record('reminder',lambda r:r[2]=='Native training reminder');assert any(r[0]=='reminder' and r[2]=='Native training reminder' for r in records())
    ui.tap('Send test notification');assert 'TAMO · Your reminder is ready' in ui.adb('shell','dumpsys','notification','--noredact')
    assert 'com.example.tamo.TRAINING_REMINDER' in ui.adb('shell','dumpsys','alarm')
    normal();ui.tap('You');ui.tap('Settings');ui.tap('Notifications');ui.tap('Training reminder schedules');assert 'Native training reminder' in texts()
    ui.shot('layouts-reminder-schedule');passed('notification_permission_schedule_delivery_and_restore')

if stage in ('all','preparation','remaining','after-goals'):
    ui.launch('WorkoutPrep');ui.tap('Shoulder circles');ui.tap('Standing calf stretch');ui.tap('Begin workout')
    assert 'Shoulder circles' in texts()
    if 'WU' not in texts():ui.adb('shell','input','swipe','980','1800','980','1150','250')
    assert 'WU' in texts();ui.shot('layouts-prepared-workout');passed('preparation_selection_and_warmup_classification')

assert 'FATAL EXCEPTION' not in ui.adb('logcat','-d','-s','AndroidRuntime:E')
print('Layout completion flow review finished.',flush=True)
