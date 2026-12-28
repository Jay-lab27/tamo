"""Check real body motion in the local recording; OpenCV is a host tool only."""
import cv2,json,numpy as np
from pathlib import Path

out=Path(__file__).resolve().parents[1]/'output/reference-athlete'
capture=cv2.VideoCapture(str(out/'live-squat.mp4'))
assert capture.isOpened()
width=int(capture.get(cv2.CAP_PROP_FRAME_WIDTH));height=int(capture.get(cv2.CAP_PROP_FRAME_HEIGHT))
fps=capture.get(cv2.CAP_PROP_FPS);count=int(capture.get(cv2.CAP_PROP_FRAME_COUNT));duration=count/fps
targets=[duration*f for f in (.1,.3,.5,.7,.9)]
folder=out/'video-frames';folder.mkdir(exist_ok=True)
samples=[];times=[]
while len(samples)<len(targets):
    ok,frame=capture.read()
    if not ok:break
    seconds=capture.get(cv2.CAP_PROP_POS_MSEC)/1000
    if seconds<targets[len(samples)]:continue
    cv2.imwrite(str(folder/f'sample-{len(samples)+1}.png'),frame)
    samples.append(frame[int(height*.20):int(height*.55),int(width*.15):int(width*.85)].copy())
    times.append(seconds)
capture.release()
assert len(samples)>=3
changes=[float((np.max(cv2.absdiff(a,b),axis=2)>24).mean()) for a,b in zip(samples,samples[1:])]
result={'file':'output/reference-athlete/live-squat.mp4','width':width,'height':height,'capture_average_stream_fps':fps,'encoded_frames':count,'encoded_duration_seconds':duration,'requested_screenrecord_seconds':10,'sample_seconds':times,'roi':'Central body area x15–85%, y20–55%; status bar and playback controls excluded','adjacent_samples_changed_pixel_fraction_above_24_rgb':changes,'actual_body_motion_detected':max(changes)>.01,'note':'Recording cadence includes screen capture/encoding overhead and is not a native rendering FPS measurement'}
assert result['actual_body_motion_detected']
(out/'actual-video-validation.json').write_text(json.dumps(result,indent=2)+'\n',encoding='utf-8')
print(json.dumps(result,indent=2))
