"""Summarize retained actual measurements; never substitutes targets for observations."""
import argparse,hashlib,html,json,statistics
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1];OUT=ROOT/'output/industrial'
parser=argparse.ArgumentParser();parser.add_argument('--prefix',default='industrial-efficient');parser.add_argument('--avatar',default='avatar-efficient');args=parser.parse_args()
def catalog(label):
    path=ROOT/'output/exercise-audit'/label/(label+'.json');data=json.loads(path.read_text())
    assert data['completed']==data['expected']==6
    rows=data['results'];moving=[r for r in rows if not r['static']];assert len(moving)==5
    fields=('swap_fps','render_cpu_swap_p50_ms','render_cpu_swap_p95_ms','swap_interval_p50_ms','swap_interval_p95_ms','process_cpu_percent_one_core','pss_kib','maximum_triangles')
    result={key:statistics.median(r[key] for r in moving) for key in fields}
    result.update(cold_first_swap_ms=rows[0]['first_swap_ms'],warm_first_swap_median_ms=statistics.median(r['first_swap_ms'] for r in rows[1:]),minimum_case_fps=min(r['swap_fps'] for r in moving),maximum_case_fps=max(r['swap_fps'] for r in moving),cases=6,animated_cases=5,static_holds=1)
    return result
summary={'scope':'Medians across the same five animated cases; static hold excluded from FPS/CPU distributions. Same 2-core/2-GiB SwiftShader AVD; no concurrent Gradle build during final measurements. Observational runs, not a phone certification.','exercise_before':catalog('industrial-before-female'),'exercise_female':catalog(args.prefix+'-female'),'exercise_male':catalog(args.prefix+'-male')}
for name,label in [('avatar_before','avatar-before'),('avatar_after',args.avatar)]:
    summary[name]=json.loads((OUT/label/'measurement.json').read_text())
    summary[name]['pss_kib_median']=statistics.median(x['pss_kib'] for x in summary[name]['memory'])
apk=ROOT/'output/TAMO-industrial-athletes-debug.apk'
summary['final_apk']={'path':str(apk),'bytes':apk.stat().st_size,'sha256':hashlib.sha256(apk.read_bytes()).hexdigest()}
assert summary['final_apk']['sha256']==summary['avatar_after']['sha256']
ui_file=OUT/'ui-comparison/comparison.json'
if ui_file.exists():summary['ui_navigation']=json.loads(ui_file.read_text())
(OUT/'performance-summary.json').write_text(json.dumps(summary,indent=2),encoding='utf-8')
table=['| Exercise metric | Previous female | Redesigned female | Redesigned male |','| --- | ---: | ---: | ---: |']
for label,key,scale,suffix in [('Swap FPS, median','swap_fps',1,''),('Swap interval p95, median','swap_interval_p95_ms',1,' ms'),('Render CPU + swap p50, median','render_cpu_swap_p50_ms',1,' ms'),('Render CPU + swap p95, median','render_cpu_swap_p95_ms',1,' ms'),('App CPU, one-core scale','process_cpu_percent_one_core',1,'%'),('App PSS, median','pss_kib',1/1024,' MiB'),('Cold first swap, first exercise','cold_first_swap_ms',1,' ms'),('Later first swaps, median','warm_first_swap_median_ms',1,' ms')]:
    table.append('| '+label+' | '+' | '.join(f'{summary[name][key]*scale:.2f}{suffix}' for name in ('exercise_before','exercise_female','exercise_male'))+' |')
table+=['','Static quadriceps hold renders on demand and is excluded from FPS summaries. The moving cases are Barbell squat, Seated dumbbell shoulder press, Barbell bench press, Push-up and Cat-cow. Figures summarize five short cases; individual observations and startup costs remain in the raw JSON.','', '| Native companion metric, Run | Previous | Redesigned |','| --- | ---: | ---: |']
for label,key,scale,suffix in [('Swap FPS, median','fps_median',1,''),('Observed FPS window range','fps_range',1,''),('Render CPU + swap p50','render_cpu_swap_p50_ms_median',1,' ms'),('Render CPU + swap p95','render_cpu_swap_p95_ms_median',1,' ms'),('App CPU, one-core scale','process_cpu_percent_one_core',1,'%'),('App PSS, median','pss_kib_median',1/1024,' MiB')]:
    def cell(name):
        row=summary[name]
        return f'{row["fps_min"]:.1f}–{row["fps_max"]:.1f}' if key=='fps_range' else f'{row[key]*scale:.2f}{suffix}'
    table.append('| '+label+' | '+cell('avatar_before')+' | '+cell('avatar_after')+' |')
table+=['','Companion measurements follow five seconds of warm-up and last about 31 seconds. Adaptive 30→60 Hz promotion may appear in the range. CPU/swap durations include driver blocking and are not GPU occupancy.','',f'Final APK SHA256: `{summary["final_apk"]["sha256"]}`.']
if 'ui_navigation' in summary and 'after' in summary['ui_navigation']:
    table+=['','| Scripted You / Wardrobe UI, 12 navigation pairs | Previous | Redesigned |','| --- | ---: | ---: |']
    for label,key,suffix in [('Observed Java/HWUI frames','frames',''),('Frames marked janky','janky_percent','%'),('UI frame p50','ui_p50_ms',' ms'),('UI frame p95','ui_p95_ms',' ms')]:
        table.append('| '+label+' | '+' | '.join(str(summary['ui_navigation'][name][key])+suffix for name in ('before','after'))+' |')
    table+=['','These are Android gfxinfo UI timings from the same production navigation loop, including 30 Hz idle-character updates. They are distinct from native swap cadence. High UI jank remains on this software-GPU emulator; neither a smooth-phone claim nor a claim that every UI target passed is warranted.']
(OUT/'performance-tables.md').write_text('\n'.join(table)+'\n',encoding='utf-8')
cards=[]
for gender in ('female','male'):
    label=args.prefix+'-'+gender;data=json.loads((ROOT/'output/exercise-audit'/label/(label+'.json')).read_text())
    for row in data['results']:
        index=str(row['index']).zfill(3)
        for endpoint in ('start','end'):
            src=f'../exercise-audit/{label}/{index}-{endpoint}.png'
            cards.append(f'<figure><img loading="lazy" src="{src}" alt="{html.escape(row["exercise"])} {gender} {endpoint}"><figcaption>{html.escape(row["exercise"])} · {gender} · {endpoint}</figcaption></figure>')
page='''<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>TAMO — actual native character review</title><style>body{margin:24px;background:#000;color:#eee;font:15px system-ui}a{color:#ed4b51}h1{font-size:28px}section{display:grid;grid-template-columns:repeat(auto-fit,minmax(300px,1fr));gap:16px}figure{margin:0;border:1px solid #34343b;border-radius:12px;overflow:hidden;background:#121214}img{width:100%;display:block;object-fit:contain}figcaption{padding:12px;color:#aaa}p{max-width:900px;line-height:1.6}</style><h1>TAMO / Actual native 3D captures</h1><p>Unmodified emulator captures from the final APK. Start/end labels identify the actual presented exercise poses. These are evidence frames, not generated concept art. <a href="../../docs/industrial-athletes.md">Implementation and limitations report</a> · <a href="../TAMO-industrial-athletes-debug.apk">Debug APK</a></p><section>'''+''.join(cards)+'''</section><h2>Companion and Blender authoring</h2><section><figure><img src="'''+args.avatar+'''/actual-running-character.png"><figcaption>Actual native companion, Run</figcaption></figure><figure><img src="native-companion-efficient/female-front.png"><figcaption>Actual female Character Studio</figcaption></figure><figure><img src="blender-studio.png"><figcaption>Editable Blender authoring studio — separate from app capture</figcaption></figure></section>'''
(OUT/'gallery.html').write_text(page,encoding='utf-8')
print('\n'.join(table))
