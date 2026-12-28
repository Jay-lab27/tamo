"""Arrange actual four-camera native captures without modifying source pixels."""
import argparse,json
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont

p=argparse.ArgumentParser();p.add_argument('run');args=p.parse_args()
root=Path(__file__).resolve().parents[1]/'output/exercise-audit'/args.run
data=json.loads((root/f'{args.run}.json').read_text(encoding='utf-8'))
assert data['completed']==data['expected']
out=root/'four-view-sheets';out.mkdir(exist_ok=True)
font=ImageFont.truetype('C:/Windows/Fonts/arial.ttf',18)
for offset in range(0,len(data['results']),2):
    sheet=Image.new('RGB',(1200,1160),'#e7e7e5');draw=ImageDraw.Draw(sheet)
    for slot,record in enumerate(data['results'][offset:offset+2]):
        y=slot*580
        draw.text((8,y+7),f'{record["index"]+1}. {record["exercise"]}',font=font,fill='#202026')
        for view in record['views']:
            col=[0,35,90,180].index(int(view['angle']));row=0 if view['endpoint']=='start' else 1
            image=Image.open(root/view['png']).convert('RGB');image.thumbnail((294,242),Image.Resampling.LANCZOS)
            sheet.paste(image,(col*300+(300-image.width)//2,y+32+row*270+(242-image.height)//2))
            draw.text((col*300+7,y+277+row*270),f'{view["endpoint"]} / {view["angle"]:.0f} degrees',font=font,fill='#484851')
    sheet.save(out/f'views-{offset//2+1:02}.png')
print(f'Created {(len(data["results"])+1)//2} sheets from real four-camera captures')
