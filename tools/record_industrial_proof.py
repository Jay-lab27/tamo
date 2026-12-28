"""Record real animated geometry and a live gender switch on the test emulator.

Encoder cadence is measured separately and never reported as native renderer FPS.
"""
import argparse,io,json,re,subprocess,sys,time
from pathlib import Path
from PIL import Image
p=argparse.ArgumentParser();p.add_argument('--output',default='output/industrial');p.add_argument('--capture-size');args=p.parse_args();sys.argv=[sys.argv[0]]
assert args.capture_size is None or re.fullmatch(r'\d{3,4}x\d{3,4}',args.capture_size)
import review_prototype as ui
assert ui.SERIAL.startswith('emulator-')
out=(ui.ROOT/args.output).resolve();assert out.is_relative_to(ui.ROOT.resolve());out.mkdir(parents=True,exist_ok=True)
video=out/'actual-exercise-animation.mp4';assert not video.exists()
ui.launch('Exercise','Bodyweight squat','Dark');root=ui.dump()
female=next(n for n in root.iter('node') if n.get('content-desc')=='Female exercise character')
male=next(n for n in root.iter('node') if n.get('content-desc')=='Male exercise character')
def hit(n):
    a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')));ui.adb('shell','input','tap',str((a+c)//2),str((b+d)//2))
hit(female);time.sleep(.7)
stage=next(n for n in root.iter('node') if 'shaded 3D movement demonstration' in n.get('content-desc',''))
area=list(map(int,re.findall(r'\d+',stage.get('bounds'))))
native=Image.open(io.BytesIO(ui.adb('exec-out','screencap','-p',binary=True))).size
remote='/sdcard/tamo-industrial-animation-proof.mp4'
command=[ui.ADB,'-s',ui.SERIAL,'shell','screenrecord','--time-limit','12','--bit-rate','3000000']
if args.capture_size:command+=['--size',args.capture_size]
process=subprocess.Popen(command+[remote],stdout=subprocess.PIPE,stderr=subprocess.PIPE)
time.sleep(6);hit(male)
stdout,stderr=process.communicate(timeout=35);assert process.returncode==0,stderr.decode(errors='replace')
ui.adb('pull',remote,str(video));ui.adb('shell','rm','-f',remote)
probe=json.loads(subprocess.run(['ffprobe','-v','error','-select_streams','v:0','-show_entries','stream=width,height,nb_frames,avg_frame_rate,duration','-of','json',str(video)],capture_output=True,check=True).stdout)['streams'][0]
import cv2,numpy as np
capture=cv2.VideoCapture(str(video));assert capture.isOpened()
count=int(capture.get(cv2.CAP_PROP_FRAME_COUNT));fps=capture.get(cv2.CAP_PROP_FPS);duration=count/fps
assert count>12 and duration>5
frames=[];times=[];targets=[duration*f for f in (.15,.30,.65,.80)]
folder=out/'proof-frames';folder.mkdir(exist_ok=True)
while len(frames)<len(targets):
    ok,frame=capture.read()
    if not ok:break
    t=capture.get(cv2.CAP_PROP_POS_MSEC)/1000
    if t<targets[len(frames)]:continue
    cv2.imwrite(str(folder/f'actual-{len(frames)}.png'),frame)
    # Central body within viewport; omit the segmented control and status bar.
    a,b,c,d=area;sx=int(probe['width'])/native[0];sy=int(probe['height'])/native[1]
    left=int((a+(c-a)*.15)*sx);right=int((a+(c-a)*.85)*sx);top=int((b+(d-b)*.08)*sy);bottom=int((b+(d-b)*.93)*sy)
    frames.append(frame[top:bottom,left:right].copy());times.append(t)
capture.release();assert len(frames)==4
changes=[float((np.max(cv2.absdiff(frames[i],frames[i+1]),axis=2)>24).mean()) for i in (0,2)]
assert min(changes)>.005,'Both variants must show body motion, not merely a changed gender label'
result={'file':str(video.relative_to(ui.ROOT)),'requested_seconds':12,'native_display_size':native,'requested_encoder_size':args.capture_size,'probe':probe,'encoded_frames':count,'encoded_duration_seconds':duration,'capture_average_stream_fps':fps,'sample_seconds':times,'female_then_male_body_changed_fraction_threshold24':changes,'scope':'Actual Android screenrecord; live gender switch at about 6s; existing exercise clock continues. Optional size changes only the recording, not app rendering. Capture/encoding cadence is not renderer FPS.'}
(out/'actual-video-validation.json').write_text(json.dumps(result,indent=2),encoding='utf-8');print(json.dumps(result,indent=2))
