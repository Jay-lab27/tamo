"""Original Darkforge pixel armor. Extends TAMO's native XML layer generator."""
def add_darkforge_layers(blank,rect,poly,star,save):
 ink='#1C1B22'
 # Metal uses distinct shadow, body, rim and cloth palettes for each silhouette.
 palettes={
  'ashenwarden':('#333941','#616A70','#A5ADA7','#947557','#713B3E'),
  'briarexile':('#293934','#52675A','#96A48A','#9E8D61','#48503B'),
  'cathedralsentinel':('#626A72','#AAB7BB','#E0DED0','#BAA176','#666C77'),
  'duskronin':('#252B36','#485363','#939DA6','#AC6558','#642F3A'),
  'frostgrave':('#354B61','#6F93A8','#CFD8D0','#A3B6B9','#465B72'),
  'dawnrelic':('#65543E','#A88B57','#E2C985','#CEAF6D','#37364F'),
 }
 def plate(g,points,color,edge):
  poly(g,points,ink);x=min(p[0] for p in points);y=min(p[1] for p in points)
  # Separate authored facets keep corners hard and pixel-aligned.
  cx=sum(p[0] for p in points)/len(points);cy=sum(p[1] for p in points)/len(points)
  inner=[(round(x+(cx-x)*.19),round(y+(cy-y)*.19)) for x,y in points];poly(g,inner,color)
  if len(points)>2:
   a,b=inner[0],inner[1];poly(g,[a,b,(b[0],b[1]+1),(a[0],a[1]+1)],edge)
 def cape(name,cloth,rim):
  g=blank()
  poly(g,[(26,55),(54,55),(62,67),(68,103),(59,100),(55,108),(44,103),(38,109),(27,104),(15,108),(19,72)],ink)
  poly(g,[(28,58),(52,58),(59,69),(64,100),(58,97),(53,104),(44,99),(38,105),(28,100),(20,103),(23,73)],cloth)
  poly(g,[(29,60),(34,63),(27,99),(23,100)],rim)
  poly(g,[(50,60),(55,67),(60,98),(56,97),(49,70)],'#292B34')
  for x,y in ((22,91),(28,99),(53,96),(60,90)):rect(g,x,y,2,3,ink)
  for x,y in ((25,77),(55,84),(31,94)):rect(g,x,y,1,4,rim)
  # Split the hem behind the stance so cloth cannot join the two greaves.
  poly(g,[(39,94),(43,94),(48,112),(33,112)],None)
  return g
 for name,(shadow,metal,rim,trim,cloth) in palettes.items():
  g=cape(name,cloth,shadow)
  if name=='cathedralsentinel':
   poly(g,[(27,58),(53,58),(61,101),(54,104),(40,99),(27,103),(20,101)],'#CECBB7')
   for x in (26,55):rect(g,x,70,2,28,trim)
  if name=='frostgrave':
   for x in (24,29,34,39,44,49,54):poly(g,[(x,56),(x+4,56),(x+5,63),(x+2,65),(x,62)],'#D6D6C9')
  if name=='dawnrelic':
   for x,y in ((23,83),(58,94),(30,100)):star(g,x,y,trim)
  poly(g,[(39,94),(43,94),(48,112),(33,112)],None)
  save('cos_armorback_'+name,g)
  for sex in ('male','female'):
   g=blank();female=sex=='female'
   # Dark padded under-suit and joint gaps, all in front-facing neutral stance.
   poly(g,[(27,59),(54,59),(61,67),(63,90),(55,91),(52,84),(29,84),(26,91),(17,90),(19,67)],ink)
   for x in (20,57):rect(g,x,68,5,20,shadow)
   # Padded gorget closes the skin gap below a full helm.
   rect(g,33,56,15,8,shadow)
   # Neck guard and three chest facets.
   poly(g,[(31,57),(36,57),(37,61),(44,61),(46,57),(50,57),(52,64),(46,68),(34,68),(29,63)],ink)
   poly(g,[(32,59),(35,60),(38,64),(44,64),(48,59),(49,63),(44,66),(36,66)],metal)
   if female:
    # A single pointed cuirass, raised collar and swept shoulder guards.
    # Full coverage; a different construction, not just a scaled male sprite.
    plate(g,[(29,64),(37,63),(41,66),(46,63),(53,65),(53,70),(48,78),(41,82),(33,78),(28,70)],metal,rim)
    poly(g,[(31,66),(40,69),(48,66),(45,74),(41,78),(35,74)],shadow)
    poly(g,[(33,66),(41,69),(49,66),(47,69),(41,72),(35,69)],rim)
    plate(g,[(16,63),(23,60),(29,63),(27,67),(20,70),(14,68)],metal,rim)
    plate(g,[(53,64),(59,60),(66,64),(65,68),(58,71),(54,69)],metal,rim)
    rect(g,18,69,7,2,shadow);rect(g,57,69,7,2,shadow)
   else:
    # Broad, twin-faceted breastplate and heavy overlapping pauldrons.
    plate(g,[(28,64),(38,62),(41,68),(40,78),(29,81),(25,72)],metal,rim)
    plate(g,[(42,68),(48,62),(54,64),(57,72),(52,81),(42,78)],metal,rim)
    poly(g,[(40,66),(43,66),(44,79),(40,82),(38,78)],shadow);rect(g,40,68,1,10,rim)
    plate(g,[(14,63),(23,59),(30,63),(29,70),(17,73),(12,69)],metal,rim)
    plate(g,[(52,63),(60,59),(68,64),(66,71),(54,72)],metal,rim)
    rect(g,17,69,10,2,shadow);rect(g,55,69,10,2,shadow)
   # Elbow plates, vambraces and enclosed gauntlets.
   for x in (18,56):
    plate(g,[(x,73),(x+7,72),(x+9,77),(x+6,80),(x-1,78)],metal,rim)
    plate(g,[(x,80),(x+7,79),(x+8,88),(x+5,92),(x-1,90)],metal,rim)
    rect(g,x+2,82,1,6,rim);rect(g,x,88,6,1,shadow)
   # Two fauld bands leave enough height for continuous thigh/knee/shin forms.
   for y,width in ((78,21 if female else 25),(81,23 if female else 27)):
    x=41-width//2;rect(g,x,y,width,3,ink);rect(g,x+1,y,width-2,1,metal);rect(g,x+2,y+1,width-4,1,rim)
   # Grounded parallel legs: short tassets, clear knees, long greaves, flat soles.
   # The old overlapping polygon stack made the shin look like another joint.
   for side in (0,1):
    x=(28 if female else 27)+side*17;w=10 if female else 12
    rect(g,x-1,84,w+2,27,ink);rect(g,x,85,w,23,shadow)
    plate(g,[(x,85),(x+w,85),(x+w-1,92),(x+2,94),(x,91)],metal,rim)
    rect(g,x+2,87,w-4,1,trim)
    # Compact knee sits between thigh and shin, not over the foot.
    poly(g,[(x,94),(x+w-1,94),(x+w,97),(x+w-2,99),(x+1,99),(x-1,97)],ink)
    rect(g,x+1,95,w-2,2,metal);rect(g,x+2,95,w-4,1,rim)
    poly(g,[(x+1,99),(x+w-1,99),(x+w-2,107),(x,107)],metal)
    rect(g,x+2,100,2 if not female else 1,7,rim)
    rect(g,x+w-3,100,2,7,shadow)
    # Foot attaches to the shin; dark sole gives both feet one ground line.
    rect(g,x-1,107,w+2,5,ink);rect(g,x,107,w,3,shadow)
    rect(g,x+1,107,w-2,1,metal);rect(g,x+1,108,w-3,1,rim)
   if female:
    # Split hip guards and side panels distinguish the entire lower silhouette.
    for flip in (False,True):
     points=[(28,83),(32,85),(30,94),(26,98),(24,96),(25,88)]
     poly(g,[(82-x if flip else x,y) for x,y in points],ink)
     points=[(28,85),(30,86),(28,94),(26,96),(26,89)]
     poly(g,[(82-x if flip else x,y) for x,y in points],cloth)
    rect(g,35,81,12,2,trim);rect(g,40,80,3,4,rim)
   # Rivets, chips and shallow dents vary by set; avoid random noise.
   for x,y in ((18,65),(25,65),(57,65),(64,66),(30,70),(51,76),(22,84),(60,87)):rect(g,x,y,1,1,trim)
   for x,y in ((32,68),(49,72),(19,67),(61,82)):rect(g,x,y,2,1,shadow);rect(g,x,y+1,1,1,rim)
   if name=='ashenwarden':
    poly(g,[(28,62),(32,64),(31,78),(28,80)],'#6A342F');rect(g,32,71,2,5,trim);rect(g,44,85,6,2,cloth)
   elif name=='briarexile':
    for x,y in ((17,62),(59,62),(32,69),(47,72),(31,88)):
     poly(g,[(x,y),(x+4,y-3),(x+6,y+2),(x+2,y+5)],shadow);rect(g,x+2,y,1,3,trim)
    poly(g,[(25,76),(35,83),(31,98),(26,94)],cloth)
   elif name=='cathedralsentinel':
    if female:
     poly(g,[(36,70),(46,70),(45,81),(49,91),(45,97),(42,87),(38,96),(34,92),(37,81)],'#D6D2BF')
     rect(g,39,72,3,14,trim);rect(g,37,76,7,2,trim)
    else:
     poly(g,[(36,66),(45,66),(47,93),(43,96),(41,91),(37,96),(34,93)],'#D6D2BF')
     rect(g,39,70,3,18,trim);rect(g,36,75,9,2,trim)
    for x in (16,22,56,62):rect(g,x,64,1,5,rim)
   elif name=='duskronin':
    for y in (67,71,75):rect(g,31 if female else 29,y,20 if female else 24,2,shadow);rect(g,32 if female else 30,y,18 if female else 22,1,rim)
    rect(g,29 if female else 27,82,24 if female else 28,3,cloth)
    for x in ((26,50) if female else (30,46)):
     poly(g,[(x,84),(x+5,84),(x+7,95),(x+2,97)],cloth);rect(g,x+2,87,1,7,trim)
   elif name=='frostgrave':
    for x in (27,32,37,42,47,52):poly(g,[(x,58),(x+4,58),(x+3,65),(x+1,67),(x-1,63)],'#DBDCD0')
    poly(g,[(48,62),(51,64),(46,79),(44,79)],'#A9BFC7')
    rect(g,30,69,2,7,rim);rect(g,49,91,2,3,rim)
   else:
    poly(g,[(35,66),(46,66),(48,76),(41,81),(33,76)],trim)
    star(g,40,72,'#F0D8A1');rect(g,40,68,1,10,'#8C693D')
    for x in (16,22,56,62):rect(g,x,64,2,5,trim)
    if female:
     for x in (25,50):poly(g,[(x,84),(x+6,85),(x+7,96),(x+3,100),(x-1,96)],cloth);rect(g,x+2,87,1,9,trim)
    else:
     poly(g,[(36,85),(45,85),(46,94),(42,98),(41,93),(37,98),(34,94)],cloth);rect(g,40,86,1,8,trim)
   # Asset-level safeguards for the corrected stance: no detached knees/feet,
   # a clear centre gap below the cloth, and both soles on the same ground.
   for x in ((32,49) if female else (32,50)):
    assert all(g[y][x] is not None for y in range(85,112)),(name,sex,'disconnected leg')
   assert all(g[y][41] is None for y in range(100,112)),(name,sex,'joined feet')
   assert g[111][32]==ink and g[111][50]==ink,(name,sex,'uneven soles')
   save('cos_costume_'+name+'_'+sex,g)
  # Closed helm fills the face, with narrow eye slits and a sculpted visor.
  h=blank()
  poly(h,[(23,9),(31,3),(49,3),(59,10),(65,23),(63,47),(55,57),(26,57),(18,49),(16,25)],ink)
  poly(h,[(25,11),(32,6),(48,6),(56,12),(62,25),(60,46),(53,54),(28,54),(21,47),(19,26)],metal)
  poly(h,[(25,12),(33,7),(40,7),(39,28),(22,33),(20,26)],rim)
  poly(h,[(42,7),(48,7),(56,14),(61,26),(59,43),(51,49),(43,45)],shadow)
  poly(h,[(21,31),(39,27),(60,31),(59,42),(42,50),(23,43)],ink)
  poly(h,[(24,33),(39,30),(57,33),(56,40),(42,47),(25,41)],metal)
  rect(h,25,34,12,3,ink);rect(h,44,34,12,3,ink);rect(h,28,35,8,1,'#AD9470');rect(h,45,35,8,1,'#AD9470')
  poly(h,[(39,28),(42,28),(46,45),(40,51),(37,45)],shadow);rect(h,40,30,1,16,rim)
  for x,y in ((23,29),(57,29),(25,44),(54,44)):rect(h,x,y,2,2,trim)
  for x in (30,34,46,50):rect(h,x,41,1,4,ink)
  if name=='ashenwarden':rect(h,29,13,2,13,shadow);rect(h,49,17,3,7,trim)
  elif name=='briarexile':
   for x in (24,35,47,57):poly(h,[(x,17),(x+1,3),(x+4,15),(x+3,21)],trim)
   poly(h,[(23,39),(31,42),(28,50),(24,46)],shadow)
  elif name=='cathedralsentinel':rect(h,38,1,5,28,trim);rect(h,40,4,1,20,rim);rect(h,25,30,32,2,trim)
  elif name=='duskronin':
   poly(h,[(18,26),(24,8),(41,1),(58,8),(65,26),(59,30),(22,30)],ink);poly(h,[(22,25),(27,11),(41,5),(55,11),(61,25)],metal)
   rect(h,21,27,41,3,trim);poly(h,[(32,29),(41,19),(49,29),(45,30),(41,25),(36,31)],trim)
  elif name=='frostgrave':
   for flip in (False,True):
    pts=[(20,26),(13,16),(12,5),(16,7),(17,16),(25,23)]
    poly(h,[(79-x if flip else x,y) for x,y in pts],rim)
   rect(h,23,28,35,2,rim)
  else:
   for x,top in ((24,9),(32,3),(41,1),(50,7),(57,11)):poly(h,[(x-2,18),(x-2,top),(x+1,top-1 if top>1 else 1),(x+3,19)],trim)
   rect(h,24,28,34,2,trim);rect(h,38,24,6,5,'#BC7755')
  save('cos_armorhelm_'+name,h)
 # Standalone pieces have their own silhouettes, rather than copies of set parts.
 h=blank();poly(h,[(20,9),(28,4),(54,4),(62,10),(64,45),(56,56),(25,56),(17,46)],ink)
 poly(h,[(23,11),(29,7),(52,7),(59,12),(61,44),(54,53),(27,53),(20,44)],'#6F6B63')
 rect(h,22,28,38,7,ink);rect(h,24,29,34,2,'#A89474');rect(h,39,7,3,45,'#A38C69')
 for x in (25,29,33,47,51,55):rect(h,x,39,2,7,ink)
 for x,y in ((24,14),(54,15),(25,49),(54,49)):rect(h,x,y,2,2,'#C1A37B')
 save('cos_hat_rustedhelm',h)
 h=blank();poly(h,[(28,6),(42,1),(56,8),(65,27),(65,52),(59,61),(48,56),(31,58),(17,60),(14,49),(17,27)],ink)
 poly(h,[(30,9),(42,5),(53,11),(61,28),(61,50),(57,57),(48,52),(31,54),(20,56),(18,47),(21,28)],'#4F5051')
 poly(h,[(29,24),(41,16),(52,24),(56,36),(54,49),(44,53),(28,51),(24,40)],None)
 poly(h,[(24,28),(29,17),(41,8),(35,18),(28,29),(23,45),(20,47)],'#797970')
 for x,y in ((19,50),(57,51),(24,56)):rect(h,x,y,2,4,ink)
 save('cos_hat_pilgrimhood',h)
 h=blank();poly(h,[(20,24),(27,26),(30,22),(37,26),(42,22),(47,26),(54,23),(62,25),(61,29),(20,29)],ink)
 rect(h,22,26,38,2,'#8A8C86');rect(h,39,24,6,5,'#BA8B58');rect(h,41,25,2,2,'#E7C78B');save('cos_hat_hollowcirclet',h)
 for name,cloth,edge in [('cindermantle','#813C42','#B36A58'),('mosscloak','#55624B','#919575'),('ivorycape','#BDBBA8','#DDD6BC')]:
  g=cape(name,cloth,edge)
  if name=='cindermantle':
   for x in (22,27,54,60):poly(g,[(x,90),(x+3,100),(x+4,93),(x+6,106),(x,109)],ink)
  elif name=='mosscloak':
   for y in (62,66,70):poly(g,[(23,y),(40,y+3),(58,y),(57,y+2),(40,y+6),(22,y+2)],edge)
  else:
   for x in (24,57):rect(g,x,71,2,28,'#8C805F')
  save('cos_back_'+name,g)
 for name in ('ashfall','wisp'):
  g=blank()
  for i,(x,y) in enumerate(((7,25),(70,34),(11,52),(72,61),(6,81),(69,93),(17,102))):
   if name=='ashfall':rect(g,x,y,2,2,'#C48755');rect(g,x-1,y+4,1,2,'#7A7874');rect(g,x+3,y-6,1,2,'#ADA08A')
   else:poly(g,[(x,y-4),(x-2,y+1),(x,y+4),(x+2,y+1)],'#8CAEB8');rect(g,x,y-1,1,3,'#D6E4DE')
  if name=='wisp':
   for x,y,w in ((16,108,13),(50,108,13),(11,105,7),(63,105,6),(27,110,10),(43,110,10)):rect(g,x,y,w,1,'#87A7B0')
  save('cos_aura_'+name,g)
