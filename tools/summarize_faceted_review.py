"""Build the follow-up report from retained device measurements and actual captures."""
import hashlib,html,json,statistics,xml.etree.ElementTree as ET
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1];OUT=ROOT/'output/faceted-reference'
def read(path):return json.loads(path.read_text(encoding='utf-8'))
def catalog(label):
    data=read(ROOT/'output/exercise-audit'/label/(label+'.json'))
    assert data['completed']==data['expected']==6
    moving=[r for r in data['results'] if not r['static']];assert len(moving)==5
    keys=('swap_fps','render_cpu_swap_p50_ms','render_cpu_swap_p95_ms','swap_interval_p50_ms','swap_interval_p95_ms','process_cpu_percent_one_core','pss_kib','maximum_triangles')
    return dict(source=label,**{k:statistics.median(r[k] for r in moving) for k in keys},cold_first_swap_ms=data['results'][0]['first_swap_ms'],warm_first_swap_median_ms=statistics.median(r['first_swap_ms'] for r in data['results'][1:]),minimum_case_fps=min(r['swap_fps'] for r in moving),maximum_case_fps=max(r['swap_fps'] for r in moving))
def avatar(label):
    data=read(ROOT/'output/industrial'/label/'measurement.json')
    data['pss_kib_median']=statistics.median(r['pss_kib'] for r in data['memory'])
    return data
apk=ROOT/'output/TAMO-faceted-reference-debug.apk'
summary={'scope':'Same six representative exercises: five moving cases and one on-demand static hold. Medians exclude the hold. Same 2-core/2-GiB SwiftShader emulator, sequential measurements after Gradle validation completed. Short observational runs; not hardware certification.',
    'exercise_before':catalog('faceted-before-female'),'exercise_female':catalog('faceted-final-female'),'exercise_male':catalog('faceted-final-male'),
    'intermediate_before_allocation_fix':{'female':catalog('faceted-after-female'),'male':catalog('faceted-after-male')},
    'avatar_before':avatar('faceted-avatar-before'),'avatar_after':avatar('faceted-avatar-final'),
    'ui_navigation':read(OUT/'ui-comparison/comparison.json'),
    'apk':{'path':str(apk.relative_to(ROOT)),'bytes':apk.stat().st_size,'sha256':hashlib.sha256(apk.read_bytes()).hexdigest()}}
assert summary['apk']['sha256']==summary['avatar_after']['sha256']==summary['ui_navigation']['after']['apk_sha256']
summary['production_integration']=read(ROOT/'output/industrial/faceted-final-integration-verified/integration.json')
summary['companion_stress']=read(ROOT/'output/industrial/faceted-final-runtime/runtime.json')
assert 'failure' not in summary['production_integration'] and summary['production_integration']['no_native_errors']
assert 'failure' not in summary['companion_stress'] and summary['companion_stress']['no_fatal_or_renderer_errors']
assert summary['companion_stress']['continuous_run']['seconds']>=120 and summary['companion_stress']['continuous_run']['workers']==1
summary['animation_proof']=read(OUT/'actual-video-validation.json')
if (OUT/'mobile-video/actual-video-validation.json').exists():summary['mobile_animation_proof']=read(OUT/'mobile-video/actual-video-validation.json')
summary['installed_verification']=read(OUT/'final-installed-verification.json')
assert summary['installed_verification']['installed_apk_sha256']==summary['apk']['sha256']
cases={}
for folder in ('final-test-results','bounds-refresh-results','optimized-test-results','accessory-camera-test-results'):
    for path in (OUT/folder).glob('TEST-*.xml'):
        for case in ET.parse(path).getroot().findall('testcase'):
            cases[(case.get('classname'),case.get('name'))]=case
summary['host_tests']={'tests':len(cases),**{tag+'s':sum(c.find(tag) is not None for c in cases.values()) for tag in ('failure','error')},'skipped':sum(c.find('skipped') is not None for c in cases.values()),'scope':'Latest actual result per test method; the final optimized full suite follows the camera-table refresh. Original earlier failure XML is retained.'}
assert summary['host_tests']['tests']==171 and summary['host_tests']['failures']==summary['host_tests']['errors']==0
summary['assets']=read(OUT/'glb-validation.json')
(OUT/'performance-summary.json').write_text(json.dumps(summary,indent=2),encoding='utf-8')
table=['| Exercise metric | Previous female | Faceted female | Faceted male |','| --- | ---: | ---: | ---: |']
for label,key,scale in [('Native swaps/s','swap_fps',1),('Swap interval p95 (ms)','swap_interval_p95_ms',1),('Render CPU + swap p50 (ms)','render_cpu_swap_p50_ms',1),('Render CPU + swap p95 (ms)','render_cpu_swap_p95_ms',1),('Whole-app CPU (% of one core)','process_cpu_percent_one_core',1),('Whole-app PSS (MiB)','pss_kib',1/1024),('Cold first swap (ms)','cold_first_swap_ms',1),('Later first swaps (ms)','warm_first_swap_median_ms',1)]:
    table.append('| '+label+' | '+' | '.join(f'{summary[n][key]*scale:.2f}' for n in ('exercise_before','exercise_female','exercise_male'))+' |')
table+=['','| Running companion metric | Previous | Faceted |','| --- | ---: | ---: |']
for label,key,scale in [('Native swaps/s','fps_median',1),('Render CPU + swap p50 (ms)','render_cpu_swap_p50_ms_median',1),('Render CPU + swap p95 (ms)','render_cpu_swap_p95_ms_median',1),('Whole-app CPU (% of one core)','process_cpu_percent_one_core',1),('Whole-app PSS (MiB)','pss_kib_median',1/1024)]:
    table.append('| '+label+' | '+' | '.join(f'{summary[n][key]*scale:.2f}' for n in ('avatar_before','avatar_after'))+' |')
table+=['','| Production You/Wardrobe UI, 12 navigation pairs | Previous | Faceted |','| --- | ---: | ---: |']
for label,key in [('HWUI frames','frames'),('Janky frames (%)','janky_percent'),('UI p50 (ms)','ui_p50_ms'),('UI p95 (ms)','ui_p95_ms')]:
    table.append('| '+label+' | '+' | '.join(str(summary['ui_navigation'][n][key]) for n in ('before','after'))+' |')
(OUT/'performance-tables.md').write_text('\n'.join(table)+'\n',encoding='utf-8')
cards=[f'<figure><img loading="lazy" src="../industrial/faceted-final-runtime/{gender}-front.png"><figcaption>Actual {gender} Character Studio</figcaption></figure>' for gender in ('male','female')]
for gender in ('female','male'):
    label='faceted-final-'+gender;data=read(ROOT/'output/exercise-audit'/label/(label+'.json'))
    for row in data['results']:
        for pose in ('start','end'):
            src=f'../exercise-audit/{label}/{row["index"]:03d}-{pose}.png'
            cards.append(f'<figure><img loading="lazy" src="{src}"><figcaption>{html.escape(row["exercise"])} · {gender} · {pose}</figcaption></figure>')
page='''<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>TAMO faceted reference — actual captures</title><style>body{background:#080809;color:#ddd;font:16px system-ui;margin:24px}a{color:#ef6b70}section{display:grid;grid-template-columns:repeat(auto-fit,minmax(290px,1fr));gap:16px}figure{margin:0;border:1px solid #333}img,video{display:block;width:100%}figcaption{padding:12px}</style><h1>TAMO / Faceted reference implementation</h1><p>Unmodified Android captures from the updated native renderer. <a href="../../docs/faceted-reference.md">Report and limits</a> · <a href="../TAMO-faceted-reference-debug.apk">APK</a></p><video controls preload="metadata" src="actual-exercise-animation.mp4"></video><section>'''+''.join(cards)+'''<figure><img src="blender-reference.png"><figcaption>Actual Blender authoring render, separate from app captures</figcaption></figure></section>'''
(OUT/'gallery.html').write_text(page,encoding='utf-8')
if 'mobile_animation_proof' in summary:
    page=page.replace('src="actual-exercise-animation.mp4"','src="mobile-video/actual-exercise-animation.mp4"')
    proof=summary['mobile_animation_proof'];video=proof['probe']
    page=page.replace('</video>',f'</video><p>Actual Android recording: {video["width"]}×{video["height"]}, {proof["capture_average_stream_fps"]:.2f} capture FPS. App display remains 1080×2400. This encoder rate is separate from native renderer FPS.</p>')
    (OUT/'gallery.html').write_text(page,encoding='utf-8')
print('\n'.join(table));print(summary['host_tests']);print(summary['apk'])
