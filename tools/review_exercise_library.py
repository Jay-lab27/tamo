"""Check the new catalog entries, bounded raster previews and additive templates."""
import io
import json
import os
import time
from PIL import Image, ImageStat
import review_prototype as ui

out=(ui.ROOT/os.environ.get('TAMO_EXERCISE_REVIEW_OUT','output/exercise-audit/runtime')).resolve()
assert out.is_relative_to(ui.ROOT.resolve())
out.mkdir(parents=True,exist_ok=True)
checks=[]
for query,name in [('cat-cow','Cat-cow'),('lateral','Lateral lunge'),('quadriceps','Standing quadriceps stretch')]:
    ui.launch('Library')
    ui.tap('Search exercises')
    ui.adb('shell','input','text',query)
    ui.adb('shell','input','keyevent','4')
    time.sleep(1)
    root=ui.dump()
    assert any(n.get('text')==name for n in root.iter('node')),(name,[n.get('text') for n in root.iter('node')])
    preview=next(n for n in root.iter('node') if name+' movement preview' in n.get('content-desc',''))
    import re
    bounds=list(map(int,re.findall(r'\d+',preview.get('bounds'))))
    data=ui.adb('exec-out','screencap','-p',binary=True)
    (out/f'library-{query}.png').write_bytes(data)
    image=Image.open(io.BytesIO(data)).convert('RGB').crop(bounds)
    assert max(ImageStat.Stat(image).stddev)>4,'Raster preview stayed blank'
    checks.append({'exercise':name,'searchable':True,'actual_preview_pixels':True})
    print('PASS library search and asynchronous preview:',name,flush=True)

for purpose,title in [('Warm-up','Gentle Mobility Warm-up'),('Cooldown','Lower Body Recovery')]:
    ui.launch('Templates',purpose)
    ui.tap(title)
    root=ui.dump()
    assert any(n.get('text')==title for n in root.iter('node'))
    checks.append({'template':title,'navigable':True})
    (out/f'template-{purpose}.png').write_bytes(ui.adb('exec-out','screencap','-p',binary=True))
    print('PASS additive template:',title,flush=True)

(out/'library-validation.json').write_text(json.dumps(checks,indent=2),encoding='utf-8')
