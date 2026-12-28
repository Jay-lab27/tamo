"""Check single-slot removal on the dedicated shop test device after a purchase."""
from pathlib import Path
import sys,time,json
sys.path.insert(0,str(Path(__file__).resolve().parent))
exec(Path('tools/review_layout_completion.py').read_text(encoding='utf-8').split('out=ui.OUT/')[0])
assert 'TAMO_Shop' in ui.adb('emu','avd','name')
normal();ui.tap('You');ui.tap('Wardrobe');ui.tap("Santa's training suit")
before=next(r for r in records() if r[0]=='profile')[14]
ui.tap('Unequip this item');wait_record('appearance',lambda r:r[12]=='None')
assert 'Santa' not in next(r for r in records() if r[0]=='appearance')[12:]
assert "Santa's training suit" in next(r for r in records() if r[0]=='owned')
ui.tap('Equip owned item');wait_record('appearance',lambda r:r[12]=='Santa')
assert next(r for r in records() if r[0]=='profile')[14]==before
normal();assert next(r for r in records() if r[0]=='appearance')[12]=='Santa'
(ui.OUT/'shop-unequip-review.json').write_text(json.dumps({'unequip_preserves_ownership':True,'re_equip_is_free':True,'outfit_restores':True},indent=2),encoding='utf-8')
print('PASS removing an owned item, retaining ownership, free re-equip and restart restoration.',flush=True)
