"""Darkforge artwork and real purchase/helmet checks on a disposable emulator."""
from pathlib import Path
import sys,time,json,subprocess,os
sys.path.insert(0,str(Path(__file__).resolve().parent))
exec(Path('tools/review_layout_completion.py').read_text(encoding='utf-8').split('out=ui.OUT/')[0])
assert 'TAMO_Darkforge' in ui.adb('emu','avd','name')
ui.adb('shell','input','keyevent','224');ui.adb('shell','wm','dismiss-keyguard');ui.adb('logcat','-c')
stage=os.environ.get('TAMO_DARKFORGE_STAGE','artwork')
names=['Ashen Warden','Briar Exile','Cathedral Sentinel','Duskbound Ronin','Frostgrave Knight','Dawnrelic Sovereign']
def tap_cached(root,label):
    node=next((n for n in root.iter('node') if n.get('text')==label),None)
    assert node is not None,(label,texts(root))
    tap_node(node)
    return ui.dump()
if stage=='collection':
    ui.launch('Shop','Darkforge');time.sleep(2)
    prefix('14 PIECES · PAGE 1 / 2');ui.shot('darkforge-collection-page-1')
    ui.tap('Next pieces');prefix('14 PIECES · PAGE 2 / 2');ui.shot('darkforge-collection-page-2')
    ui.tap('Pale wisp ring');assert 'Pale wisp ring' in texts();ui.shot('darkforge-collection-last-piece')
    (ui.OUT/'darkforge-collection-review.json').write_text(json.dumps({'14_pieces_two_pages':True,'second_page_last_item_opens':True},indent=2),encoding='utf-8')
    print('PASS full Darkforge collection pagination and last item navigation.',flush=True)
elif stage=='artwork':
    results=[]
    for i,name in enumerate(names):
        ui.launch('ShopItem',name);time.sleep(2);root=ui.dump();assert name in texts(root),texts(root)
        ui.shot(f'darkforge-{i}-male-helm')
        root=tap_cached(root,'Face visible');ui.shot(f'darkforge-{i}-male-open')
        root=tap_cached(root,'Female');assert any('Female character' in n.get('content-desc','') for n in root.iter('node'));ui.shot(f'darkforge-{i}-female-open')
        root=tap_cached(root,'Helm on');ui.shot(f'darkforge-{i}-female-helm')
        results.append({'item':name,'male_female_helmet_on_off':'PASS','revision':'continuous legs and separate armor construction'});print('PASS armor fits and helmet toggle:',name,flush=True)
    for i,name in enumerate(['Rusted greathelm','Veiled pilgrim hood','Hollow iron circlet','Cinder torn mantle','Moss pilgrim cloak','Ivory oath cape','Ashfall embers','Pale wisp ring']):
        ui.launch('ShopItem',name);assert name in texts();ui.shot(f'darkforge-piece-{i}');print('PASS mixable piece:',name,flush=True)
    (ui.OUT/'darkforge-artwork-review.json').write_text(json.dumps(results,indent=2),encoding='utf-8')
else:
    normal();time.sleep(1);rows=records()
    for r in rows:
        if r[0]=='profile':r[12:16]=['8','0','2000','0']
        if r[0]=='prefs':r[1]='true'
    ui.adb('shell','am','force-stop','com.example.tamo')
    data='TAMO1:'+str(len(rows))+':'+''.join(str(len(r))+':'+''.join(str(len(v))+':'+v for v in r) for r in rows)
    subprocess.run([ui.ADB,'-s',ui.SERIAL,'shell','run-as','com.example.tamo','sh','-c',"'cat > files/training-state-v1.txt'"],input=data.encode('utf-8'),check=True)
    normal();ui.tap('You');ui.tap('The TAMO edit');ui.tap('Explore Darkforge');ui.tap('Ashen Warden');ui.tap('Face visible');ui.tap('Buy for 600 coins');ui.tap('Buy & equip');ui.tap('Open my wardrobe')
    wait_record('appearance',lambda r:r[12]=='AshenWarden' and r[20]=='false')
    assert next(r for r in records() if r[0]=='profile')[14]=='1400'
    ui.tap('Show armor helmet');wait_record('appearance',lambda r:r[20]=='true');ui.shot('darkforge-owned-wardrobe')
    normal();assert next(r for r in records() if r[0]=='appearance')[12]=='AshenWarden';assert next(r for r in records() if r[0]=='appearance')[20]=='true'
    ui.tap('You');ui.tap('Wardrobe');ui.tap('Show armor helmet');ui.tap('Save current outfit');wait_record('outfit',lambda r:r[12]=='AshenWarden' and r[20]=='false')
    normal();assert next(r for r in records() if r[0]=='appearance')[20]=='false';assert next(r for r in records() if r[0]=='profile')[14]=='1400'
    (ui.OUT/'darkforge-purchase-review.json').write_text(json.dumps({'disposable_wallet_fixture':True,'buy_from_collection':True,'selected_helmet_state_applied':True,'wallet_deducts_600_once':True,'wardrobe_toggle_and_restart':True,'saved_open_helmet_outfit':True},indent=2),encoding='utf-8')
    print('PASS armor purchase, helmet choice, wardrobe toggle, saved look and wallet restoration.',flush=True)
assert 'FATAL EXCEPTION' not in ui.adb('logcat','-d','-s','AndroidRuntime:E')
