"""Review the guided journey on TAMO_Beginner only. Never seed a user's device."""
from pathlib import Path
import sys,time,json,subprocess,re,os
sys.path.insert(0,str(Path(__file__).resolve().parent))
import review_prototype as ui
exec(Path('tools/review_layout_completion.py').read_text(encoding='utf-8').split('out=ui.OUT/')[0])
assert 'TAMO_Beginner' in ui.adb('emu','avd','name')
out=ui.OUT/'beginner-flows.json'
results=json.loads(out.read_text(encoding='utf-8')) if out.exists() else {}
def passed(name):
    results[name]=True;out.write_text(json.dumps(results,indent=2),encoding='utf-8');print('PASS',name,flush=True)
def launch():
    ui.adb('shell','am','start','-S','-W','-n','com.example.tamo/.MainActivity','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-f','0x10008000')
    time.sleep(3)
def top():
    for _ in range(6):ui.adb('shell','input','swipe','1040','700','1040','2100','120')
def bottom():
    for _ in range(6):ui.adb('shell','input','swipe','1040','2100','1040','700','120')
def check_text(value):
    assert value.casefold() in [t.casefold() for t in texts()],(value,texts())
def toggle(label):
    ui.tap(label);time.sleep(.4)
def write_rows(rows):
    ui.adb('shell','am','force-stop','com.example.tamo')
    ui.adb('shell','run-as','com.example.tamo','mkdir','-p','files')
    data='TAMO1:'+str(len(rows))+':'+''.join(str(len(r))+':'+''.join(str(len(v))+':'+v for v in r) for r in rows)
    subprocess.run([ui.ADB,'-s',ui.SERIAL,'shell','run-as','com.example.tamo','sh','-c',"'cat > files/training-state-v1.txt'"],input=data.encode('utf-8'),check=True)
stage=os.environ.get('TAMO_BEGINNER_STAGE','first')
if stage=='first':
    ui.adb('logcat','-c')
    write_rows([['profile','','','','','Prefer not to say','Metric','Beginner','Home','No equipment','Light','true','1','0','0','0'],['prefs','true','true','false','false','90'],['experiencePrefs','true','20','false']])
    launch();ui.shot('beginner-welcome');ui.tap('Get started');check_text('Start simple.');ui.shot('beginner-quick-setup')
    assert 'Age (optional)' not in texts()
    ui.tap('See my workout');check_text('Home Foundations');ui.shot('beginner-preparation')
    assert not any(r[0]=='saved' for r in records());assert next(r for r in records() if r[0]=='profile')[12:15]==['1','0','0']
    ui.tap('Begin workout');check_text('Incline push-up');ui.shot('beginner-first-exercise')
    root=ui.dump();tap_node(next(n for n in root.iter('node') if n.get('class')=='android.widget.CheckBox'))
    wait_record('set',lambda r:r[1]=='Incline push-up' and r[4]=='true')
    launch();ui.tap('Resume workout');check_text('Incline push-up')
    assert next(r for r in records() if r[0]=='profile')[12:15]==['1','0','0']
    passed('quick_setup_and_partial_session_restore_without_fake_rewards')
    ui.tap('Finish');root=ui.dump();tap_node([n for n in root.iter('node') if n.get('text')=='Finish'][-1])
    ui.tap('Save workout');wait_record('saved',lambda r:r[2]=='Home Foundations');check_text('That counts.');ui.shot('beginner-saved-summary')
    rows=records();assert len([r for r in rows if r[0]=='saved'])==1;assert next(r for r in rows if r[0]=='profile')[12:15]==['1','5','1']
    ui.adb('shell','input','keyevent','4');check_text('Home');assert 'Watch form guide' not in texts();ui.shot('beginner-home-after-save')
    launch();assert len([r for r in records() if r[0]=='saved'])==1;assert next(r for r in records() if r[0]=='profile')[12:15]==['1','5','1']
    passed('first_save_is_once_and_back_does_not_reopen_saved_logger')
elif stage=='navigation':
    launch();ui.tap('Train');ui.shot('beginner-train');prefix('+  Change training setup');check_text('WHERE & HOW YOU TRAIN');ui.shot('beginner-training-options')
    ui.tap('Home');ui.tap('Move');ui.shot('beginner-move');prefix('+  All activities');ui.tap('Swimming');ui.shot('beginner-extra-activity');ui.adb('shell','input','keyevent','4')
    ui.tap('Stats');ui.shot('beginner-stats');ui.tap('You');ui.shot('beginner-you')
    prefix('+  Character & rewards');check_text('The TAMO edit');ui.shot('beginner-rewards-disclosed')
    ui.tap('The TAMO edit');check_text('Wear the work.');ui.shot('beginner-shop-still-available')
    passed('advanced_training_activities_rewards_and_shop_remain_accessible')
elif stage=='preferences':
    launch();ui.tap('You');ui.tap('Settings');toggle('Guided view');time.sleep(1);wait_record('experiencePrefs',lambda r:r[1]=='false');ui.shot('beginner-full-view-setting')
    launch();ui.tap('Train');check_text('Put in the work.');ui.shot('beginner-full-train')
    ui.tap('You');ui.tap('Settings');toggle('Guided view');wait_record('experiencePrefs',lambda r:r[1]=='true')
    passed('guided_and_full_views_persist_without_resetting_records')
elif stage=='share':
    launch();ui.tap('Stats');ui.tap('Session history');ui.tap('Home Foundations');ui.tap('Share this session');ui.shot('beginner-simple-sharing')
    assert 'PHOTO CONTRAST' not in texts()
    bottom();prefix('+  More options');ui.shot('beginner-share-options');check_text('The composition')
    passed('sharing_defaults_simple_and_advanced_controls_expand')
assert 'FATAL EXCEPTION' not in ui.adb('logcat','-d','-s','AndroidRuntime:E')
