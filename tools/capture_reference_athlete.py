"""Capture real before/after production pixels and a live animation recording.

Only task-owned emulator APKs are installed. Isolated debug routes do not seed
progress. Always restore the final build even when a capture fails.
"""
import io
import json
import re
import time
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageOps, ImageChops
import review_prototype as ui

assert ui.SERIAL.startswith('emulator-')
out=ui.ROOT/'output/reference-athlete'
out.mkdir(exist_ok=True)
before=ui.ROOT/'tmp/reference-athlete-before.apk'
after=ui.ROOT/'output/TAMO-reference-athlete-debug.apk'
assert before.is_file() and after.is_file()
captures=[]
try:
    for label,apk in [('before',before),('after',after)]:
        ui.adb('install','-r',str(apk))
        ui.launch('Exercise','Bodyweight squat','Dark')
        ui.tap('Pause demo');ui.tap('Start position');ui.tap('Angle');ui.tap('Highlight target muscles')
        for _ in range(2):ui.adb('shell','input','swipe','990','550','990','2150','240')
        time.sleep(1)
        node=next(n for n in ui.dump().iter('node') if 'shaded 3D movement demonstration' in n.get('content-desc',''))
        bounds=list(map(int,re.findall(r'\d+',node.get('bounds'))))
        data=ui.adb('exec-out','screencap','-p',binary=True)
        (out/f'{label}-screen.png').write_bytes(data)
        crop=Image.open(io.BytesIO(data)).convert('RGB').crop(bounds)
        crop.save(out/f'{label}-viewport.png');captures.append(crop)
        print('Captured actual production viewport:',label,flush=True)
finally:
    ui.adb('install','-r',str(after))

page=Image.new('RGB',(1400,720),'#141416');draw=ImageDraw.Draw(page)
font=ImageFont.truetype('C:/Windows/Fonts/arial.ttf',24)
for i,(title,src) in enumerate(zip(['BEFORE · previous athlete','AFTER · reference redesign'],captures)):
    draw.text((i*700+24,18),title,fill='#e6e3e7',font=font)
    image=ImageOps.contain(src,(690,650),Image.Resampling.LANCZOS)
    page.paste(image,(i*700+(700-image.width)//2,62+(650-image.height)//2))
page.save(out/'before-after.png')

ui.launch('Exercise','Bodyweight squat','Dark')
ui.tap('Pause demo');ui.tap('Start position');ui.tap('Angle')
ui.tap('Highlight target muscles')
for _ in range(2):ui.adb('shell','input','swipe','990','550','990','2150','240')
time.sleep(.5)
node=next(n for n in ui.dump().iter('node') if 'shaded 3D movement demonstration' in n.get('content-desc',''))
a,b,c,d=map(int,re.findall(r'\d+',node.get('bounds')))
first=Image.open(io.BytesIO(ui.adb('exec-out','screencap','-p',binary=True))).crop((a,b,c,d)).convert('RGB')
ui.adb('logcat','-c')
ui.adb('shell','input','swipe',str(a+(c-a)//3),str((b+d)//2),str(a+(c-a)*2//3),str((b+d)//2),'700')
time.sleep(.8)
second=Image.open(io.BytesIO(ui.adb('exec-out','screencap','-p',binary=True))).crop((a,b,c,d)).convert('RGB')
changed=ImageChops.difference(first,second).getbbox() is not None
assert changed,'Horizontal touch drag did not rotate the paused model'
first.save(out/'rotation-before.png');second.save(out/'rotation-after.png')
log=ui.adb('logcat','-d','-s','TAMO-3D:I','AndroidRuntime:E')
assert 'Native depth viewport initialized' not in log,'Touch rotation recreated the renderer'
(out/'touch-validation.json').write_text(json.dumps({'paused_horizontal_drag_changed_actual_pixels':changed,'renderer_reinitializations_during_drag':0},indent=2),encoding='utf-8')
ui.tap('Play demo')
for _ in range(2):ui.adb('shell','input','swipe','990','550','990','2150','240')
ui.adb('shell','screenrecord','--time-limit','10','--bit-rate','4000000','/sdcard/tamo-reference-athlete.mp4')
ui.adb('pull','/sdcard/tamo-reference-athlete.mp4',str(out/'live-squat.mp4'))
ui.adb('shell','rm','-f','/sdcard/tamo-reference-athlete.mp4')
print('Saved real comparison captures and ten-second live animation recording',flush=True)
