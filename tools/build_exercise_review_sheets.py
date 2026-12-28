"""Arrange unmodified native captures into a labeled visual-review ledger."""
import argparse
import json
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

p=argparse.ArgumentParser()
p.add_argument('run')
args=p.parse_args()
root=Path(__file__).resolve().parents[1]/'output/exercise-audit'/args.run
data=json.loads((root/f'{args.run}.json').read_text(encoding='utf-8'))
assert data['completed']==data['expected']
out=root/'contact-sheets'
out.mkdir(exist_ok=True)
try:
    font=ImageFont.truetype('C:/Windows/Fonts/arial.ttf',17)
except OSError:
    font=ImageFont.load_default()
rows=data['results']
for offset in range(0,len(rows),8):
    page=Image.new('RGB',(1200,1160),'#e7e7e5')
    draw=ImageDraw.Draw(page)
    for slot,record in enumerate(rows[offset:offset+8]):
        x=(slot%2)*600;y=(slot//2)*290
        draw.text((x+8,y+5),f'{record["index"]+1}. {record["exercise"]}',fill='#202026',font=font)
        for side,endpoint in enumerate(['start','end']):
            src=Image.open(root/f'{record["index"]:03}-{endpoint}.png').convert('RGB')
            src.thumbnail((294,242),Image.Resampling.LANCZOS)
            page.paste(src,(x+side*300+(300-src.width)//2,y+31+(242-src.height)//2))
        rate = record.get('swap_fps')
        detail = 'static hold' if record['static'] else (f'{rate:.2f} completed swaps/s' if rate is not None else 'fixed poses')
        draw.text((x+8,y+269),'START / END · '+detail,fill='#484851',font=font)
    page.save(out/f'native-{offset//8+1:02}.png')
print(f'Arranged {len(rows)} actual rendered exercises into {(len(rows)+7)//8} sheets')
