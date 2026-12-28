"""Interrupted offline activity review on a dedicated disposable emulator."""
import sys,time,re,json
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parent))
import review_prototype as ui

def labels():return [n.get('text') for n in ui.dump().iter('node') if n.get('text')]
def normal_launch():
    ui.adb('shell','am','start','-S','-n','com.example.tamo/.MainActivity','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-f','0x10008000');time.sleep(3)
def timer():
    value=ui.adb('shell','run-as','com.example.tamo','cat','files/training-state-v1.txt');offset=6
    def count():
        nonlocal offset
        end=value.index(':',offset);n=int(value[offset:end]);offset=end+1;return n
    for _ in range(count()):
        row=[]
        for _ in range(count()):
            length=count();row.append(value[offset:offset+length]);offset+=length
        if row[0]=='timers':return row
    raise AssertionError('No saved timer')

normal_launch();ui.tap('Move');ui.tap('Jump rope');ui.tap('Start activity');time.sleep(5)
ui.tap('Jumps · reps (optional)');ui.adb('shell','input','text','500');ui.adb('shell','input','keyevent','4')
ui.adb('shell','input','keyevent','3');time.sleep(5)
ui.adb('shell','am','start','--activity-reorder-to-front','-n','com.example.tamo/.MainActivity');time.sleep(1)
ui.tap('Pause');time.sleep(1);before=timer();assert before[2]=='true' and before[3]=='Jump rope' and int(before[4])>=5 and before[5]=='500.0',before
normal_launch();ui.tap('Move');ui.tap('Yoga');assert 'Yoga' in labels()
ui.tap('Go back',attr='content-desc');ui.tap('Resume activity');assert 'Jump rope' in labels() and 'PAUSED' in labels()
time.sleep(3);after=timer();assert after[3:7]==before[3:7],(before,after)
ui.shot('tracking-restored-activity')
ui.tap('Discard activity');root=ui.dump();node=[n for n in root.iter('node') if n.get('text')=='Discard'][-1]
a,b,c,d=map(int,re.findall(r'\d+',node.get('bounds')));ui.adb('shell','input','tap',str((a+c)//2),str((b+d)//2));time.sleep(1)
assert timer()[2]=='false'
(ui.OUT/'activity-timer-review.json').write_text(json.dumps({'background_time_retained':True,'type_and_measurement_restored':True,'restart_paused':True,'browsing_does_not_change_active_type':True,'discard_clears_timer':True},indent=2),encoding='utf-8')
print('PASS activity background timing, paused restart, preserved measurement, browse isolation and discard.',flush=True)
