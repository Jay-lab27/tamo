"""Capture comparable original/final app pixels on an isolated test emulator.

Installs only preserved task APKs; debug previews never write saved progress.
Always restores the final build, including if a capture fails.
"""
import io
import time
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageOps
import review_prototype as ui

assert ui.SERIAL.startswith('emulator-')
out=ui.ROOT/'output/exercise-audit/comparison'
out.mkdir(exist_ok=True)
before=ui.ROOT/'tmp/exercise-catalog-before.apk'
after=ui.ROOT/'output/TAMO-athlete-120-debug.apk'
assert before.is_file() and after.is_file()
images=[]
try:
    for label,apk in [('before',before),('after',after)]:
        ui.adb('install','-r',str(apk))
        ui.launch('Exercise','Bodyweight squat','Dark')
        ui.tap('Pause demo')
        ui.tap('Start position')
        ui.tap('Angle')
        ui.tap('Highlight target muscles')
        for _ in range(2):ui.adb('shell','input','swipe','990','550','990','2150','240')
        time.sleep(1)
        root=ui.dump()
        node=next(n for n in root.iter('node') if 'shaded 3D movement demonstration' in n.get('content-desc',''))
        import re
        bounds=list(map(int,re.findall(r'\d+',node.get('bounds'))))
        data=ui.adb('exec-out','screencap','-p',binary=True)
        (out/f'{label}-screen.png').write_bytes(data)
        image=Image.open(io.BytesIO(data)).convert('RGB').crop(bounds)
        image.save(out/f'{label}-viewport.png')
        images.append(image)
        print('Captured actual app:',label,flush=True)
finally:
    ui.adb('install','-r',str(after))

canvas=Image.new('RGB',(1400,650),'#141416')
draw=ImageDraw.Draw(canvas)
font=ImageFont.truetype('C:/Windows/Fonts/arial.ttf',25)
for i,(title,src) in enumerate(zip(['BEFORE · original mannequin','AFTER · stylized athlete'],images)):
    draw.text((i*700+24,15),title,fill='#e6e3e7',font=font)
    image=ImageOps.contain(src,(700,590),Image.Resampling.LANCZOS)
    canvas.paste(image,(i*700+(700-image.width)//2,54+(590-image.height)//2))
canvas.save(out/'before-after.png')
print('Saved labeled comparison; source pixels are preserved separately',flush=True)
