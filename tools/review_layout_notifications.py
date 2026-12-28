"""Finish notification and preparation integration checks on the disposable device."""
from pathlib import Path
import sys,re
sys.path.insert(0,str(Path(__file__).resolve().parent))
source=Path('tools/review_layout_completion.py').read_text(encoding='utf-8')
exec(source.split('stage=os.environ.get')[0])

def open_reminders():
    normal();ui.tap('You');ui.tap('Settings');ui.tap('Notifications');ui.tap('Training reminder schedules')

open_reminders();assert 'Native training reminder' in texts()
ui.tap('Send test notification');time.sleep(1)
assert 'TAMO · Your reminder is ready' in ui.adb('shell','dumpsys','notification','--noredact')
ui.tap('Add reminder');edit('Reminder title','Second training reminder');ui.tap('Save reminder')
wait_record('reminder',lambda r:r[2]=='Second training reminder')
rules=[r for r in records() if r[0]=='reminder'];assert len(rules)==2,rules
alarms=ui.adb('shell','dumpsys','alarm')
assert len(re.findall(r'RTC_WAKEUP #[^\n]*com\.example\.tamo\}',alarms))>=len(rules),'Expected independent queued alarms'
open_reminders();assert 'Native training reminder' in texts() and 'Second training reminder' in texts()
ui.shot('layouts-reminder-schedule');passed('notification_permission_schedule_delivery_and_restore');passed('overlapping_reminders_have_independent_alarms')

ui.adb('shell','pm','revoke','com.example.tamo','android.permission.POST_NOTIFICATIONS')
open_reminders();assert 'Allow notifications' in texts();ui.shot('layouts-notification-blocked');passed('blocked_notification_state')
ui.adb('shell','pm','grant','com.example.tamo','android.permission.POST_NOTIFICATIONS')
normal()

ui.launch('WorkoutPrep');ui.tap('Shoulder circles');ui.tap('Standing calf stretch');ui.tap('Begin workout')
assert 'Shoulder circles' in texts()
if 'WU' not in texts():ui.adb('shell','input','swipe','980','1800','980','1150','250')
assert 'WU' in texts();assert 'Finish' in texts();ui.shot('layouts-prepared-workout');passed('preparation_selection_and_warmup_classification')
assert 'FATAL EXCEPTION' not in ui.adb('logcat','-d','-s','AndroidRuntime:E')
print('PASS notifications, independent alarms, blocked permission and prepared workout footer.',flush=True)
