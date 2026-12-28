"""Native photo/GPX/PNG review. Use only the disposable TAMO_Stories emulator."""
from pathlib import Path
import sys,time,json,subprocess,os,math
sys.path.insert(0,str(Path(__file__).resolve().parent))
exec(Path('tools/review_layout_completion.py').read_text(encoding='utf-8').split('out=ui.OUT/')[0])
assert 'TAMO_Stories' in ui.adb('emu','avd','name')
ui.adb('shell','input','keyevent','224');ui.adb('shell','wm','dismiss-keyguard')
stage=os.environ.get('TAMO_STORY_STAGE','seed')
def top():
    for _ in range(7):ui.adb('shell','input','swipe','1000','650','1000','2100','120')
def bottom():
    for _ in range(7):ui.adb('shell','input','swipe','1000','2100','1000','650','120')
def visible():return [(n.get('text'),n.get('content-desc'),n.get('resource-id'),n.get('bounds')) for n in ui.dump().iter('node') if n.get('text') or n.get('content-desc')]
def export(name):
    try:before=set(ui.adb('shell','ls','/sdcard/Pictures/TAMO').split())
    except subprocess.CalledProcessError:before=set()
    bottom();ui.tap('Save PNG');time.sleep(2)
    for _ in range(20):
        added=set(ui.adb('shell','ls','/sdcard/Pictures/TAMO').split())-before
        if added:break
        time.sleep(.5)
    assert len(added)==1,added
    target=ui.OUT/(name+'.png');subprocess.run([ui.ADB,'-s',ui.SERIAL,'pull','/sdcard/Pictures/TAMO/'+added.pop(),str(target)],check=True)
    print('PASS exported PNG:',name,flush=True)
if stage=='seed':
    normal();time.sleep(1);rows=records()
    for r in rows:
        if r[0]=='prefs':r[1]='true'
        if r[0]=='profile':r[11]='false'
    rows=[r for r in rows if r[0] not in ('activity',)]
    stamp=str(int(time.time()*1000))
    rows += [['activity','story-cycle','Cycling','3600','20.0','Native review',stamp,'30'],['activity','story-run','Running','1371','4.84412544','Native review',stamp,'22']]
    ui.adb('shell','am','force-stop','com.example.tamo')
    data='TAMO1:'+str(len(rows))+':'+''.join(str(len(r))+':'+''.join(str(len(v))+':'+v for v in r) for r in rows)
    subprocess.run([ui.ADB,'-s',ui.SERIAL,'shell','run-as','com.example.tamo','sh','-c',"'cat > files/training-state-v1.txt'"],input=data.encode('utf-8'),check=True)
    points=[(14.60+.014*math.sin(i/80*2*math.pi),121.02+.018*math.cos(i/80*2*math.pi)) for i in range(81)]
    gpx='<gpx><trk><trkseg>'+''.join(f'<trkpt lat="{a}" lon="{b}"/>' for a,b in points)+'</trkseg></trk></gpx>'
    route=Path('tmp/TAMO-review-route.gpx');route.write_text(gpx,encoding='utf-8')
    subprocess.run([ui.ADB,'-s',ui.SERIAL,'push',str(route),'/sdcard/Download/TAMO-review-route.gpx'],check=True)
    normal();ui.tap('Move');ui.tap('Activity story');prefix('Saved session ·');ui.tap('2. Running · 22m 51s');ui.tap('Add your photo')
    print(visible(),flush=True);ui.shot('story-device-photo-picker')
elif stage=='describe':
    print(visible(),flush=True)
elif stage=='photo':
    root=ui.dump();tap_node(next(n for n in root.iter('node') if n.get('content-desc','').startswith('Photo taken on Dec 6, 2026')))
    time.sleep(2);ui.shot('story-photo-editor');ui.tap('Frame photo');ui.adb('shell','input','swipe','450','2000','750','2000','400');ui.tap('Done framing');ui.tap('Miles');bottom();ui.tap('Preview share card');ui.shot('story-photo-preview');export('story-export-story')
elif stage=='story':
    ui.tap('Preview share card');ui.shot('story-photo-preview');export('story-export-story')
    ui.tap('Share image');print(visible(),flush=True);ui.shot('story-native-share-sheet')
elif stage=='square':
    top();ui.tap('Square');bottom();ui.tap('Preview share card');export('story-export-square')
elif stage=='portrait':
    top();ui.tap('Portrait');bottom();ui.tap('Preview share card');export('story-export-portrait')
elif stage=='transparent':
    top();ui.tap('Transparent');bottom();ui.tap('Preview share card');export('story-export-transparent')
elif stage=='gpx':
    top();ui.tap('Photo');ui.tap('Story');ui.tap('Import GPX route');print(visible(),flush=True);ui.shot('story-native-gpx-picker')
elif stage=='route':
    bottom();ui.tap('Preview share card');export('story-export-route');ui.shot('story-route-preview')
elif stage=='pickroute':
    ui.tap('Show roots',attr='content-desc');ui.tap('Downloads');ui.tap('TAMO-review-route.gpx');time.sleep(1)
    assert any('imported points' in t for t in texts());bottom();ui.tap('Preview share card');export('story-export-route');ui.shot('story-route-preview')
elif stage=='back':
    ui.adb('shell','input','keyevent','4');time.sleep(.5);ui.tap('Keep editing')
    print('Returned to editor',flush=True)
elif stage=='edit':
    ui.tap('Keep editing')
elif stage=='replace':
    ui.tap('Keep editing');top();ui.tap('Change photo')
assert 'FATAL EXCEPTION' not in ui.adb('logcat','-d','-s','AndroidRuntime:E')
