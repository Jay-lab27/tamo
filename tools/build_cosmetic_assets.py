"""Author editable pixel clothing as XML vectors. No bitmap assets are generated."""
from pathlib import Path
from collections import defaultdict
import re,sys,xml.etree.ElementTree as ET

ROOT=Path(__file__).resolve().parents[1]
DEST=ROOT/'shared/src/commonMain/composeResources/drawable'
NS='{http://schemas.android.com/apk/res/android}'
INK='#211C25';CREAM='#F2E7D3';GOLD='#DBAE59';DARK='#35303D'
def blank():return [[None]*80 for _ in range(112)]
def rect(g,x,y,w,h,c):
 for yy in range(max(0,y),min(112,y+h)):
  for xx in range(max(0,x),min(80,x+w)):g[yy][xx]=c
def poly(g,pts,c):
 for y in range(max(0,min(p[1] for p in pts)),min(112,max(p[1] for p in pts))):
  cuts=[]
  for (x1,y1),(x2,y2) in zip(pts,pts[1:]+pts[:1]):
   if min(y1,y2)<=y+.5<max(y1,y2):cuts.append(x1+(y+.5-y1)*(x2-x1)/(y2-y1))
  cuts.sort()
  for a,b in zip(cuts[::2],cuts[1::2]):
   for x in range(max(0,int(a+.5)),min(80,int(b+.5))):g[y][x]=c
def star(g,x,y,c):rect(g,x,y-2,1,5,c);rect(g,x-2,y,5,1,c)
def base(name,tint=None):
 g=blank()
 for p in ET.parse(DEST/(name+'.xml')).getroot():
  c=p.get(NS+'fillColor')
  if tint and max(int(c[i:i+2],16) for i in (1,3,5))>80:
   c='#'+''.join(f'{int(c[i:i+2],16)*int(tint[i:i+2],16)//255:02X}' for i in (1,3,5))
  for x,y,w in re.findall(r'M(\d+),(\d+)h(\d+)v1h-\d+Z',p.get(NS+'pathData','')):rect(g,int(x),int(y),int(w),1,c)
 return g
def over(a,b):
 for y,row in enumerate(b):
  for x,c in enumerate(row):
   if c is not None:a[y][x]=c
 return a
def belt(g,c=INK):rect(g,28,81,25,4,c);rect(g,38,81,5,4,GOLD);rect(g,39,82,3,2,DARK)
def buttons(g,c=GOLD):
 for y in (69,74,79):rect(g,40,y,2,2,c)
def boots(g,c='#46313B'):
 for x in (26,44):rect(g,x,99,12,11,INK);rect(g,x+2,100,8,7,c);rect(g,x+2,101,6,2,'#8A6864')
def torso(sex,color,style='sweatshirt'):return base('character_top_'+style+'_'+sex,color)
def trousers(sex,color):return base('character_bottom_joggers_'+sex,color)

outputs={}
def save(name,g):
 assert any(c for row in g for c in row),name
 colors=defaultdict(list)
 for y,row in enumerate(g):
  x=0
  while x<80:
   c=row[x];end=x+1
   while end<80 and row[end]==c:end+=1
   if c:colors[c].append(f'M{x},{y}h{end-x}v1h{x-end}Z')
   x=end
 root=ET.Element('vector',{NS+'width':'80dp',NS+'height':'112dp',NS+'viewportWidth':'80',NS+'viewportHeight':'112'})
 for i,(color,paths) in enumerate(colors.items()):ET.SubElement(root,'path',{NS+'name':f'cluster_{i}',NS+'fillColor':color,NS+'pathData':''.join(paths)})
 ET.register_namespace('android',NS[1:-1]);ET.indent(root,space='  ')
 outputs[name+'.xml']='<!-- Native TAMO shop artwork. Edit tools/build_cosmetic_assets.py. -->\n'+ET.tostring(root,encoding='unicode')+'\n'

costumes={
'santa':('#C64448','#AB343C'),'elf':('#438B6B','#9F3748'),'snowparka':('#6A96B2','#4B5369'),'gingerbread':('#B88053','#95603D'),
'vampire':('#572E43','#292535'),'witch':('#72518D','#3A304E'),'skeleton':('#30303B','#30303B'),'pumpkin':('#D88B47','#527052'),
'wizard':('#46678E','#344663'),'knight':('#AAB4BE','#555F72'),'ninja':('#394254','#343D50'),'samurai':('#A8464B','#333C53'),
'astronaut':('#E2E4DF','#C0CBD0'),'spacepilot':('#CE8351','#465879'),'pirate':('#714453','#424052'),'detective':('#B49B73','#5E5662'),
'medic':('#E3E8E4','#5F9499'),'firefighter':('#B8A06C','#566173'),'cyberrunner':('#394253','#313B50'),'champion':('#CBA75D','#625C66')}
for sex in ('male','female'):
 for name,(coat,pants) in costumes.items():
  g=trousers(sex,pants);over(g,torso(sex,coat,'hoodie' if name in ('snowparka','gingerbread','ninja') else 'sweatshirt'));boots(g)
  if name=='santa':
   rect(g,38,64,5,19,CREAM);rect(g,28,85,25,3,CREAM);rect(g,19,85,7,3,CREAM);rect(g,56,85,7,3,CREAM);belt(g)
  elif name=='elf':
   poly(g,[(32,59),(40,67),(48,59),(47,69),(41,65),(35,69)],CREAM);belt(g,'#9E3B44')
   for y in (89,94,99):rect(g,29,y,7,2,CREAM);rect(g,46,y,7,2,CREAM)
   buttons(g)
  elif name=='snowparka':
   for y in (66,73,79):rect(g,29,y,24,2,'#4D708E')
   rect(g,39,61,3,23,'#CBDCE2');rect(g,29,58,24,3,CREAM);rect(g,19,85,7,3,CREAM);rect(g,56,85,7,3,CREAM)
  elif name=='gingerbread':
   for x in (28,51):rect(g,x,65,2,17,CREAM)
   for y,c in ((68,'#A43C4D'),(74,'#518561'),(80,CREAM)):rect(g,39,y,3,3,c)
   for x in (20,57,29,46):rect(g,x,86 if x in (20,57) else 96,5,2,CREAM)
  elif name in ('vampire','detective','pirate'):
   poly(g,[(28,78),(53,78),(57,99),(43,99),(40,87),(37,99),(24,99)],INK)
   poly(g,[(30,79),(51,79),(54,96),(44,96),(40,84),(36,96),(27,96)],coat)
   poly(g,[(34,60),(46,60),(44,78),(37,78)],CREAM);poly(g,[(27,59),(35,60),(40,78),(32,73)],'#3C303C');poly(g,[(54,59),(46,60),(41,78),(49,73)],'#3C303C')
   rect(g,39,64,3,13,'#A34848');belt(g);buttons(g)
  elif name in ('witch','wizard'):
   poly(g,[(29,76),(52,76),(61,104),(21,104)],INK);poly(g,[(31,78),(50,78),(57,101),(25,101)],coat)
   rect(g,39,64,3,37,GOLD);belt(g)
   for x,y in ((32,71),(47,76),(30,92),(49,97)):star(g,x,y,'#D8C99B')
  elif name=='skeleton':
   rect(g,39,65,3,16,CREAM)
   for y in (67,72,77):rect(g,32,y,6,2,CREAM);rect(g,43,y,6,2,CREAM)
   for x in (21,58):rect(g,x,72,2,12,CREAM)
   for x in (32,49):rect(g,x,88,2,13,CREAM)
   rect(g,32,83,17,2,CREAM)
  elif name=='pumpkin':
   rect(g,29,60,4,20,'#4D775A');rect(g,48,60,4,20,'#4D775A');belt(g,'#4D775A')
   poly(g,[(33,70),(37,73),(33,74)],INK);poly(g,[(47,70),(43,73),(47,74)],INK);rect(g,35,77,12,3,INK);rect(g,38,77,2,1,GOLD);rect(g,44,79,2,1,GOLD)
  elif name=='knight':
   for x in (18,53):rect(g,x,61,10,10,INK);rect(g,x+2,63,6,5,'#B8C4CA');rect(g,x+2,63,6,1,'#E1E3DB')
   rect(g,30,66,22,15,'#889BAA');rect(g,31,66,20,2,'#E1E3DB');poly(g,[(36,69),(45,69),(45,76),(40,80),(36,76)],GOLD);rect(g,39,71,3,6,'#8B454C');belt(g)
  elif name in ('ninja','samurai'):
   for y in (65,70,75):rect(g,29,y,24,2,'#202A39' if name=='ninja' else '#672E3C')
   poly(g,[(28,59),(31,59),(52,81),(49,83)],'#8B969E');belt(g,'#B44A4F')
   for x in (19,57):rect(g,x,77,6,10,INK);rect(g,x+1,78,4,2,GOLD if name=='samurai' else '#82929E')
   if name=='samurai':
    for x in (29,35,45,51):rect(g,x,86,2,16,'#182334')
  elif name in ('astronaut','spacepilot'):
   rect(g,31,66,20,15,INK);rect(g,33,68,16,11,'#7E9CA8');rect(g,35,70,7,4,'#9FDBE4');rect(g,45,70,2,2,'#C85F56');rect(g,45,75,2,2,GOLD)
   for x in (20,57):rect(g,x,76,5,3,'#D3DBD9');rect(g,x,83,5,3,'#687F91')
   for x in (29,46):rect(g,x,95,8,3,'#8C9EAC')
  elif name=='medic':
   rect(g,38,61,5,23,'#8CABB0');rect(g,29,76,7,7,'#B5CDD0');rect(g,46,76,7,7,'#B5CDD0');rect(g,32,67,3,7,'#56846E');rect(g,30,69,7,3,'#56846E')
  elif name=='firefighter':
   for y in (72,81):rect(g,19,y,44,3,'#D9D875');rect(g,20,y+1,42,1,'#EFF0C3')
   rect(g,39,61,3,24,INK);rect(g,29,66,7,4,'#465563');boots(g,'#45434B')
  elif name=='cyberrunner':
   for x in (29,50):rect(g,x,64,2,17,'#77CDD3')
   poly(g,[(33,66),(40,72),(48,66),(46,73),(40,77),(34,72)],'#C873A6');rect(g,39,72,3,11,'#77CDD3')
   for x in (29,51):rect(g,x,89,2,11,'#77CDD3')
  elif name=='champion':
   poly(g,[(31,63),(50,63),(53,78),(41,85),(28,78)],'#8B683B');poly(g,[(33,65),(48,65),(50,77),(41,82),(31,77)],'#E0BD75')
   rect(g,36,69,10,3,CREAM);rect(g,40,71,3,7,CREAM);belt(g);boots(g,'#A18751')
  save(f'cos_costume_{name}_{sex}',g)

tops={'signaltee':('#B8474F','tee'),'slatetrack':('#657D99','sweatshirt'),'stonehood':('#B3A18B','hoodie'),'levelten':('#493C58','hoodie'),
'varsity':('#536C89','sweatshirt'),'jersey':('#BD5254','tank'),'tech':('#465665','hoodie'),'denim':('#668BA7','sweatshirt'),
'puffer':('#94AEBB','hoodie'),'flannel':('#A35B57','sweatshirt'),'dragon':('#3D5261','sweatshirt'),'knit':('#628574','sweatshirt')}
for sex in ('male','female'):
 for name,(color,style) in tops.items():
  g=torso(sex,color,style)
  if name in ('signaltee','jersey'):rect(g,36,69,3,9,CREAM);rect(g,42,69,5,2,CREAM);rect(g,45,71,2,7,CREAM)
  if name in ('slatetrack','tech'):rect(g,39,66,2,18,CREAM);rect(g,20,68,2,15,'#77CFCC');rect(g,59,68,2,15,'#77CFCC')
  if name in ('stonehood','levelten'):rect(g,34,70,14,8,'#E7D7B3');rect(g,37,72,8,2,'#786451');rect(g,40,73,2,4,'#786451')
  if name=='levelten':star(g,40,63,GOLD);rect(g,29,81,23,2,GOLD)
  if name=='varsity':
   for x in (19,56):rect(g,x,68,6,17,'#CFC3AE')
   rect(g,40,66,2,18,CREAM);rect(g,31,69,3,7,CREAM);rect(g,30,69,7,2,CREAM)
  if name=='denim':rect(g,30,68,7,6,'#49647E');rect(g,45,68,7,6,'#49647E');rect(g,39,64,2,19,'#A4C0CD');buttons(g)
  if name=='puffer':
   for y in (67,73,79):rect(g,29,y,24,2,'#60798E')
   rect(g,39,65,2,19,CREAM)
  if name=='flannel':
   for x in (30,37,44,51):rect(g,x,64,2,19,'#4E424B')
   for y in (68,75,81):rect(g,28,y,25,2,'#D3AC8B')
  if name=='dragon':poly(g,[(33,68),(43,67),(47,72),(43,76),(47,79),(37,79),(34,75),(39,72)],GOLD);rect(g,34,72,7,2,'#C55B54')
  if name=='knit':
   for y in (69,77):
    for x in range(30,51,5):poly(g,[(x,y+2),(x+2,y),(x+4,y+2),(x+2,y+4)],CREAM)
  save(f'cos_top_{name}_{sex}',g)
 for name,color in {'burgundy':'#A25B74','cargo':'#75816B','racing':'#475B74','armored':'#6F7E8C','winter':'#8C6577','galaxy':'#635A87'}.items():
  g=trousers(sex,color)
  if name=='burgundy':g=base('character_bottom_shorts_'+sex,color);rect(g,29,92,8,2,CREAM);rect(g,46,92,8,2,CREAM)
  elif name=='cargo':
   for x in (28,47):rect(g,x,91,7,7,INK);rect(g,x+1,92,5,4,'#94A080')
  elif name=='racing':rect(g,28,89,2,13,'#D6DCD5');rect(g,51,89,2,13,'#D6DCD5')
  elif name=='armored':
   for x in (29,46):rect(g,x,92,8,7,INK);rect(g,x+1,93,6,4,'#AFBBC4')
  elif name=='winter':
   for y in (91,97):rect(g,29,y,7,2,CREAM);rect(g,46,y,7,2,CREAM)
  else:
   for x,y in ((31,91),(49,95),(33,101)):star(g,x,y,'#B5C6E5')
  save(f'cos_bottom_{name}_{sex}',g)

for name,color in {'chalk':'#D9D5C8','hightops':'#866674','runner':'#5F8C9A','boots':'#947657','flame':'#B75A47','crystal':'#88BAC8'}.items():
 g=blank()
 for x in (26,44):
  rect(g,x,101 if name!='hightops' else 97,12,10 if name!='hightops' else 14,INK);rect(g,x+2,102 if name!='hightops' else 99,8,6 if name!='hightops' else 9,color);rect(g,x+1,108,10,2,CREAM)
  for y in (103,105):rect(g,x+4,y,4,1,'#D7DBD7')
  if name=='flame':poly(g,[(x+2,107),(x+3,102),(x+5,105),(x+7,100),(x+9,107)],'#E4B45A')
  if name=='crystal':star(g,x+5,102,'#DCF5EB')
 save('cos_shoes_'+name,g)

for name in ('signalband','beanie','cap','bucket','santa','elf','witch','pumpkin','wizard','crown','catears','antlers','space','pirate','laurel','ninja','samurai','detective','medic','firefighter','spacepilot','cyber'):
 g=blank()
 if name in ('santa','elf'):
  poly(g,[(19,24),(24,10),(43,1),(58,10),(64,24)],INK);poly(g,[(22,22),(27,11),(43,4),(55,12),(60,23)],'#B7434B' if name=='santa' else '#4B8968');rect(g,19,22,45,6,CREAM);rect(g,20,23,43,2,'#FCF2DE');rect(g,55,9,7,7,CREAM)
 elif name in ('witch','wizard'):
  color='#6A4A83' if name=='witch' else '#52749A';poly(g,[(22,23),(36,1),(45,1),(58,23)],INK);poly(g,[(26,22),(38,4),(43,4),(54,22)],color);rect(g,11,22,59,5,INK);rect(g,14,23,53,2,color);rect(g,26,18,28,3,'#AE8353');rect(g,38,18,6,4,GOLD)
  if name=='wizard':star(g,39,12,'#E2D4A3')
 elif name in ('cap','spacepilot','detective'):
  color='#66879C' if name!='detective' else '#B29A78';poly(g,[(21,23),(23,10),(30,6),(51,6),(59,12),(61,24)],INK);poly(g,[(24,22),(26,12),(32,9),(50,9),(56,14),(58,23)],color);rect(g,17,23,49,4,INK);rect(g,20,23,44,2,color)
  if name=='detective':rect(g,24,19,34,3,'#66535A');rect(g,12,25,59,2,INK)
 elif name in ('beanie','bucket'):
  color='#78677D' if name=='beanie' else '#B6A387';poly(g,[(20,24),(23,9),(30,5),(53,5),(60,12),(62,25)],INK);poly(g,[(23,23),(26,11),(31,8),(51,8),(57,14),(59,23)],color);rect(g,18,22,46,6,INK);rect(g,21,23,40,3,'#A6939E' if name=='beanie' else '#D0BE9A')
  if name=='beanie':
   for x in range(26,58,5):rect(g,x,12,1,10,'#524856')
  else:rect(g,12,26,58,2,INK)
 elif name=='pumpkin':
  poly(g,[(17,21),(22,9),(33,5),(49,5),(60,10),(65,22),(60,27),(22,27)],INK);poly(g,[(21,21),(25,12),(34,8),(48,8),(57,13),(61,23),(23,24)],'#CF8849');rect(g,38,1,5,9,'#54734E')
  for x in (29,48):rect(g,x,13,3,4,'#805338')
 elif name in ('crown','laurel'):
  if name=='crown':poly(g,[(20,15),(28,20),(33,11),(41,19),(49,11),(54,20),(63,15),(59,28),(24,28)],INK);poly(g,[(24,19),(29,23),(33,16),(41,23),(49,16),(54,23),(59,19),(56,25),(26,25)],GOLD);rect(g,38,23,6,3,'#B44E58')
  else:
   for x,y in ((20,18),(23,22),(27,25),(55,25),(59,22),(62,18)):poly(g,[(x-3,y),(x,y-3),(x+3,y),(x,y+3)],GOLD)
 elif name=='catears':
  for x in (18,52):poly(g,[(x,22),(x,3),(x+12,16),(x+12,24)],INK);poly(g,[(x+3,18),(x+3,8),(x+8,17)],'#BD8294')
 elif name=='antlers':
  for side in (-1,1):
   x=40+side*20;rect(g,x,6,3,19,'#916447');rect(g,x-4 if side<0 else x+2,8,6,3,'#B48A59');rect(g,x-3 if side<0 else x+5,2,3,8,'#B48A59')
  rect(g,20,25,43,3,'#6E454D')
 elif name=='space':
  poly(g,[(10,19),(16,6),(26,1),(55,1),(66,8),(71,21),(69,48),(60,57),(20,57),(11,47)],INK);poly(g,[(13,20),(19,9),(27,4),(54,4),(63,10),(68,22),(66,46),(59,54),(21,54),(14,45)],'#C7DADF');poly(g,[(17,20),(22,11),(28,8),(53,8),(59,13),(64,23),(62,44),(56,50),(24,50),(18,43)],None);rect(g,11,29,5,10,'#6C95AD');rect(g,65,29,5,10,'#6C95AD')
 elif name=='pirate':
  poly(g,[(10,12),(22,20),(31,8),(50,8),(59,20),(71,12),(65,29),(17,29)],INK);poly(g,[(14,17),(23,24),(33,12),(48,12),(58,24),(67,17),(62,26),(20,26)],'#55444F');rect(g,20,25,43,2,GOLD);rect(g,37,16,7,6,CREAM);rect(g,38,18,2,2,INK);rect(g,42,18,2,2,INK)
 elif name=='medic':rect(g,20,13,43,14,INK);rect(g,23,15,37,9,CREAM);rect(g,39,16,4,7,'#50875F');rect(g,37,18,8,3,'#50875F')
 elif name=='firefighter':poly(g,[(17,24),(21,9),(29,3),(53,3),(62,11),(65,24)],INK);poly(g,[(21,22),(25,11),(31,7),(51,7),(58,13),(61,23)],'#C8AD5C');rect(g,11,24,60,5,INK);rect(g,14,24,54,2,GOLD);rect(g,36,10,9,11,'#6F5946');rect(g,39,12,3,7,CREAM)
 else:
  rect(g,19,23,44,6,INK);rect(g,22,24,38,3,'#BD535A' if name in ('signalband','ninja','samurai') else '#7ED1D4');rect(g,38,24,6,3,GOLD if name=='samurai' else CREAM)
  if name in ('ninja','samurai'):poly(g,[(60,25),(71,29),(68,34),(61,28)],'#B54C55')
 save('cos_hat_'+name,g)

for name in ('studio','roundframes','shades','starshades','visor','masquerade','monocle'):
 g=blank()
 for x in (23,44):
  if name=='monocle' and x==44:continue
  rect(g,x,34,17,13,INK);rect(g,x+2,36,13,9,'#97BAC1' if name in ('shades','visor') else None)
  if name in ('studio','roundframes','monocle'):rect(g,x,34,17,2,GOLD if name!='studio' else '#85738E');rect(g,x,45,17,2,GOLD if name!='studio' else '#85738E');rect(g,x,36,2,9,GOLD);rect(g,x+15,36,2,9,GOLD)
  if name=='starshades':star(g,x+8,40,GOLD);rect(g,x+6,38,5,5,'#816D9B')
  if name=='masquerade':rect(g,x+2,36,13,9,None);rect(g,x,34,17,2,'#885D91');poly(g,[(x,33),(x-3,29),(x+5,34)],'#885D91')
 rect(g,39,36,5,2,'#7DA6BC' if name=='visor' else INK)
 if name=='monocle':rect(g,23,46,1,10,GOLD);rect(g,24,55,4,1,GOLD)
 save('cos_face_'+name,g)

for name in ('cape','batwings','angelwings','jetpack','katana','backpack'):
 g=blank()
 if name=='cape':poly(g,[(28,53),(53,53),(66,104),(45,99),(39,105),(16,102)],INK);poly(g,[(30,56),(51,56),(62,99),(45,95),(39,101),(20,98)],'#8D4055');poly(g,[(34,57),(40,65),(34,98),(25,97)],'#B75464')
 elif name in ('batwings','angelwings'):
  for flip in (False,True):
   wing=blank();poly(wing,[(29,64),(18,48),(5,42),(7,65),(2,84),(12,78),(18,90),(27,81),(34,85)],INK)
   poly(wing,[(28,65),(17,52),(9,48),(11,66),(7,78),(13,73),(19,84),(26,76),(31,81)],'#77547F' if name=='batwings' else '#D4D7CB')
   if name=='angelwings':
    for x in (11,16,21):rect(wing,x,58+x//2,2,15,CREAM)
   for y,row in enumerate(wing):
    for x,c in enumerate(row):
     if c:g[y][79-x if flip else x]=c
 elif name=='jetpack':
  for x in (11,57):rect(g,x,58,13,34,INK);rect(g,x+2,61,9,24,'#889DAA');rect(g,x+3,64,3,17,'#D1DDDF');poly(g,[(x+3,91),(x+6,103),(x+10,91)],'#D3A65B')
 elif name=='katana':poly(g,[(63,40),(68,43),(20,105),(16,102)],INK);poly(g,[(63,44),(65,45),(20,102),(19,101)],'#A5B2BC');poly(g,[(57,44),(68,52),(66,55),(55,47)],GOLD)
 else:rect(g,16,58,48,36,INK);rect(g,19,61,42,29,'#7F745A');rect(g,18,68,7,19,'#AD9A70');rect(g,56,68,6,19,'#AD9A70')
 save('cos_back_'+name,g)

for name,color,light in [('ember','#B9604B','#E6BE70'),('frost','#7BAABF','#D4E7E2'),('volt','#9ABD6B','#DCE6AB'),('starlight','#A38EC2','#D9CCEA'),('champion','#BD9854','#E8D1A0')]:
 g=blank()
 for i,(x,y) in enumerate(((8,27),(71,39),(5,67),(74,83),(12,102),(67,11))):
  if name in ('ember','volt'):poly(g,[(x,y-5),(x-3,y+1),(x,y),(x-1,y+5),(x+4,y-2),(x+1,y-1)],color);rect(g,x,y,1,2,light)
  elif name=='frost':poly(g,[(x,y-4),(x+3,y),(x,y+4),(x-3,y)],color);star(g,x,y,light)
  else:star(g,x,y,color);rect(g,x,y,1,1,light)
 if name=='champion':
  for x in (6,71):
   for y in (50,57,64,71,78):poly(g,[(x,y),(x+2,y-2),(x+4,y),(x+2,y+2)],GOLD)
 save('cos_aura_'+name,g)

# Give the paid club band a double trim and badge that the free starter band lacks.
g=blank();rect(g,19,22,44,9,INK);rect(g,21,23,40,2,CREAM);rect(g,21,26,40,3,'#B44951');rect(g,21,29,40,1,GOLD);rect(g,37,23,8,7,'#4C566A');rect(g,39,24,4,2,CREAM);rect(g,40,25,2,3,CREAM)
save('cos_hat_signalband',g)
g=blank()
for x in (26,44):
 rect(g,x,101,12,10,INK);rect(g,x+2,102,8,6,'#DFDCD1');rect(g,x+1,108,10,2,'#F4EFE0');rect(g,x+2,103,2,4,'#6F8190');rect(g,x+5,104,4,1,'#BC5961');rect(g,x+5,106,4,1,'#7D8E98')
save('cos_shoes_chalk',g)
from darkforge_assets import add_darkforge_layers
add_darkforge_layers(blank,rect,poly,star,save)
from maharlika_assets import add_maharlika_layers
add_maharlika_layers(blank,rect,poly,star,save)

for name,text in outputs.items():
 path=DEST/name
 if '--check' in sys.argv:assert path.read_text(encoding='utf-8')==text,name
 else:path.write_bytes(text.encode('utf-8'))
print(('Checked' if '--check' in sys.argv else 'Wrote')+f' {len(outputs)} native cosmetic XML layers.')
