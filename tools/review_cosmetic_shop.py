"""Shop integration on a dedicated, disposable emulator; never seeds a user device."""
from pathlib import Path
import sys,time,json,subprocess,re,os
sys.path.insert(0,str(Path(__file__).resolve().parent))
import review_prototype as ui
helpers=Path('tools/review_layout_completion.py').read_text(encoding='utf-8').split('out=ui.OUT/')[0]
exec(helpers)

def seed_review_wallet():
    assert 'TAMO_Shop' in ui.adb('emu','avd','name'),'Only the disposable shop device may be seeded'
    normal();time.sleep(1);rows=records()
    for r in rows:
        if r[0]=='profile':r[12:16]=['8','0','2000','0']
    ui.adb('shell','am','force-stop','com.example.tamo')
    data='TAMO1:'+str(len(rows))+':'+''.join(str(len(r))+':'+''.join(str(len(v))+':'+v for v in r) for r in rows)
    subprocess.run([ui.ADB,'-s',ui.SERIAL,'shell','run-as','com.example.tamo','sh','-c',"'cat > files/training-state-v1.txt'"],input=data.encode('utf-8'),check=True)
    normal();assert next(r for r in records() if r[0]=='profile')[14]=='2000'

def view_item(name):
    ui.tap('Search clothes and costumes');ui.adb('shell','input','keyevent',*(['67']*90));ui.adb('shell','input','keyevent',*(['112']*90));ui.adb('shell','input','text',name.split("'")[0].replace(' ','%s'));ui.adb('shell','input','keyevent','4');ui.tap(name)

ui.adb('shell','input','keyevent','224');ui.adb('shell','wm','dismiss-keyguard');ui.adb('logcat','-c')
stage=os.environ.get('TAMO_SHOP_STAGE','purchase')
if stage=='purchase':
    seed_review_wallet();ui.tap('You');ui.tap('The TAMO edit');ui.shot('shop-main')
    ui.tap('Christmas');view_item("Santa's training suit")
    ui.tap('Add to wishlist');ui.tap('Save coins for this item');time.sleep(1)
    assert any(r[0]=='wishlist' and "Santa's training suit" in r for r in records())
    ui.shot('shop-santa-before');ui.tap('Buy for 360 coins');ui.tap('Buy & equip');ui.shot('shop-unlocked')
    wait_record('purchase',lambda r:r[1]=="Santa's training suit")
    assert next(r for r in records() if r[0]=='profile')[14]=='1640'
    normal();ui.tap('You');ui.tap('Wardrobe');assert 'Santa' in ' '.join(n.get('content-desc','') for n in ui.dump().iter('node'))
    ui.shot('shop-owned-after-restart');ui.tap("Santa's training suit");ui.tap('Equip owned item');time.sleep(1)
    assert next(r for r in records() if r[0]=='profile')[14]=='1640'
    assert len([r for r in records() if r[0]=='purchase' and r[1]=="Santa's training suit"])==1
    ui.tap('Open wardrobe');ui.tap('Save current outfit');time.sleep(1);normal()
    assert any(r[0]=='outfit' and 'Santa' in r for r in records())
    ui.launch('ShopItem',"Champion's radiance");ui.tap('View unlock progress');assert 'Earn your next chapter.' in texts()
    (ui.OUT/'shop-purchase-review.json').write_text(json.dumps({'disposable_wallet_fixture':True,'purchase_deducts_once':True,'ownership_and_equipment_restore':True,'saved_outfit_restores':True,'wishlist_and_saving_goal':True,'locked_item_routes_to_progress':True},indent=2),encoding='utf-8')
    print('PASS purchase, one-time deduction, restart ownership/equipment, outfit, wishlist and unlock requirements.',flush=True)
elif stage=='artwork':
    source=Path('shared/src/commonMain/kotlin/com/example/tamo/ui/CosmeticShop.kt').read_text(encoding='utf-8')
    names=re.findall(r'^    costume\("([^"]+)"',source,re.M)
    names+=['Dragon embroidered jacket','Nebula joggers','Ember sneakers','Sovereign crown','Holographic visor','Twilight bat wings','Dawn feather wings','Orbital jetpack','Ember resolve','Frost focus',"Champion's radiance"]
    results=[]
    for i,name in enumerate(names):
        ui.launch('ShopItem',name);root=ui.dump();assert name in texts(root),texts(root)
        ui.shot('cosmetic-review-'+str(i)+'-male')
        ui.tap('Female');root=ui.dump();assert any('Female character' in n.get('content-desc','') for n in root.iter('node'));ui.shot('cosmetic-review-'+str(i)+'-female')
        results.append({'item':name,'both_fits':'PASS'});print('PASS artwork',name,flush=True)
    (ui.OUT/'shop-artwork-review.json').write_text(json.dumps(results,indent=2),encoding='utf-8')
assert 'FATAL EXCEPTION' not in ui.adb('logcat','-d','-s','AndroidRuntime:E')
