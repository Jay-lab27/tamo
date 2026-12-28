"""Summarize actual reference-redesign measurements and verification receipts."""
import csv,hashlib,json,re,shutil,statistics as stats,xml.etree.ElementTree as ET
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'output/reference-athlete'
RUNTIME=OUT/'runtime-final'
RETRY=OUT/'runtime-retry'
VERIFIED=OUT/'runtime-verified'

def median(rows,key):
    values=[float(r[key]) for r in rows if r.get(key) is not None]
    return stats.median(values) if values else None

hosts={label:list(csv.DictReader((OUT/f'{label}-host.tsv').open(encoding='utf-8'),delimiter='\t')) for label in ('before','after')}
assert {r['exercise'] for r in hosts['before']}=={r['exercise'] for r in hosts['after']}
report={'date':'2026-12-13','scope':'Same 120-entry catalog; host JVM micro-measurements and real native debug viewport observations, not hardware GPU timings','host':{},'native':{}}
for label,rows in hosts.items():
    report['host'][label]={key:median(rows,key) for key in ('triangles','mesh_p50_ms','mesh_p95_ms','allocated_bytes','economical_triangles','economical_mesh_p50_ms','economical_mesh_p95_ms','economical_allocated_bytes')}
representative_names=set((OUT/'representative-exercises.txt').read_text(encoding='utf-8').splitlines())
for label in ('athlete-budget-dark','reference-poses-dark','reference-budget-light','reference-final-light','reference-optimized-light','reference-paced-light','reference-vertex-light','reference-verified-light'):
    folder=ROOT/'output/exercise-audit'/label
    data=json.loads((folder/f'{label}.json').read_text(encoding='utf-8'))
    assert data['completed']==data['expected']==(120 if label=='athlete-budget-dark' else 24)
    assert all(r['status']=='rendered' for r in data['results'])
    rows=[r for r in data['results'] if r['exercise'] in representative_names]
    assert len(rows)==24
    moving=[r for r in rows if not r['static']]
    env=json.loads((folder/'environment.json').read_text(encoding='utf-8'))
    report['native'][label]={
        'stage':{'athlete-budget-dark':'Historical previous model, same 24 selected from the 120-case dark-theme run; different boot/session','reference-poses-dark':'Before backed-seat hair clearance fix','reference-budget-light':'Before final floor-contact corrections','reference-final-light':'Before upload/shadow optimizations, with 2x multisampling','reference-optimized-light':'Original EGL config and optimized vertex uploads, before deadline pacing','reference-paced-light':'Retained renderer before experimental shader build: original EGL config, optimized vertex uploads and deadline pacing','reference-vertex-light':'Rejected vertex-lighting experiment; final renderer retains pixel lighting','reference-verified-light':'Final packaged APK: original EGL config, optimized vertex uploads, deadline pacing and retained pixel lighting'}[label],
        'theme':data.get('theme'),
        'cases':len(rows),'animated_cases':len(moving),'virtual_cpu_cores':len(re.findall(r'^processor\s*:',env['cpu'],flags=re.M)),
        'median_swap_fps':median(moving,'swap_fps'),'minimum_case_swap_fps':min(r['swap_fps'] for r in moving),'maximum_case_swap_fps':max(r['swap_fps'] for r in moving),
        'render_cpu_swap_p50_ms':median(moving,'render_cpu_swap_p50_ms'),'render_cpu_swap_p95_ms':median(moving,'render_cpu_swap_p95_ms'),
        'swap_interval_p50_ms':median(moving,'swap_interval_p50_ms'),'swap_interval_p95_ms':median(moving,'swap_interval_p95_ms'),
        'process_cpu_percent_one_core':median(moving,'process_cpu_percent_one_core'),'median_pss_mib':median(rows,'pss_kib')/1024,
        'maximum_pss_mib':max(r['pss_kib'] for r in rows)/1024,'median_first_swap_ms':median(rows,'first_swap_ms'),
        'first_case_swap_ms':rows[0]['first_swap_ms'],'observation_seconds':sum(r['observation_ms'] for r in rows)/1000,
        'actual_captured_pngs':len(list(folder.glob('[0-9][0-9][0-9]-*.png'))),'four_camera_captures':sum(len(r.get('views',[])) for r in rows),
        'offline':env['offline'],'hardware_gpu_occupancy':None,
        'renderer_initializations':(folder/'renderer-log.txt').read_text(encoding='utf-8').count('Native depth viewport initialized'),
        'edge_samples':re.findall(r'Exercise edge samples: (\d+)',(folder/'renderer-log.txt').read_text(encoding='utf-8')),
        'slowest_cases':[{'exercise':r['exercise'],'swap_fps':r['swap_fps']} for r in sorted(moving,key=lambda r:r['swap_fps'])[:4]],
    }

roots=[]
tests_dir=OUT/'host-tests';tests_dir.mkdir(exist_ok=True)
for p in (ROOT/'shared/build/test-results/testAndroidHostTest').glob('TEST-*.xml'):
    roots.append(ET.parse(p).getroot());shutil.copy2(p,tests_dir/p.name)
report['host_tests']={key:sum(int(r.get(key,0)) for r in roots) for key in ('tests','failures','errors','skipped')}
assert report['host_tests']=={'tests':154,'failures':0,'errors':0,'skipped':0}
release=(ROOT/'androidApp/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml').read_text(encoding='utf-8')
assert 'ExerciseAuditActivity' not in release
assert 'BUILD SUCCESSFUL' in (OUT/'release-check.log').read_text(encoding='utf-8')
assert 'BUILD SUCCESSFUL' in (OUT/'final-lighting-build.log').read_text(encoding='utf-8')
report['android_debug_and_release_builds']='passed'
report['release_excludes_audit_activity']=True
apk=ROOT/'output/TAMO-reference-athlete-debug.apk'
report['apk']={'bytes':apk.stat().st_size,'sha256':hashlib.sha256(apk.read_bytes()).hexdigest()}
final_env=json.loads((ROOT/'output/exercise-audit/reference-verified-light/environment.json').read_text(encoding='utf-8'))
assert final_env['installed_apk_sha256']==report['apk']['sha256']
assert final_env['offline_observed_settings']=={'wifi_on':'0','mobile_data':'0'}
assert report['native']['reference-verified-light']['renderer_initializations']==1
assert report['native']['reference-verified-light']['edge_samples']==['0']
report['ui_checks']=json.loads((RUNTIME/'check-status.json').read_text(encoding='utf-8'))
assert report['ui_checks']['apk_sha256']==report['apk']['sha256']
report['ui_retry']=json.loads((RETRY/'check-status.json').read_text(encoding='utf-8'))
assert report['ui_retry']['apk_sha256']==report['apk']['sha256']
report['ui_runtime_verified']=json.loads((VERIFIED/'check-status.json').read_text(encoding='utf-8'))
assert report['ui_runtime_verified']['apk_sha256']==report['apk']['sha256']
report['ui_effective_checks']={**report['ui_checks']['checks'],**report['ui_retry']['checks'],**report['ui_runtime_verified']['checks']}
def validation(name,filename,global_file=False):
    check=report['ui_effective_checks'][name]
    folder=VERIFIED if name in report['ui_runtime_verified']['checks'] else RETRY if name in report['ui_retry']['checks'] else RUNTIME
    path=(OUT if global_file else folder)/filename
    return json.loads(path.read_text(encoding='utf-8')) if check['state']=='passed' else {'status':check['state'],'log':check.get('log'),'reason':check.get('reason')}
report['runtime']=validation('runtime','runtime-validation.json')
if report['ui_effective_checks']['runtime']['state']=='passed':
    assert report['runtime']['fatal_or_gpu_errors'] is False
    assert report['runtime']['production_screen_soak']['requested_seconds']==600
    assert report['runtime']['production_screen_soak']['seconds']>=600
    assert report['runtime']['production_screen_soak']['actual_visible_motion_at_start_and_end'] is True
    assert report['runtime']['production_screen_soak']['anr_detected'] is False
    assert all(r['worker_cpu_ticks']>0 for r in report['runtime']['production_screen_soak']['memory'])
report['continuous_playback']=validation('continuous_playback','continuous-playback-proof.json')
if report['ui_effective_checks']['continuous_playback']['state']=='passed':
    assert len(report['continuous_playback'])==3
    assert all(r['viewport_pixels_changed'] and r['worker_cpu_ticks']>0 for r in report['continuous_playback'])
report['scrubber']=validation('scrubber','scrubber-validation.json')
if report['ui_effective_checks']['scrubber']['state']=='passed':
    assert report['scrubber']['actual_3d_pose_changed'] and not report['scrubber']['anr_detected']
report['library']=validation('library','library-validation.json')
report['touch']=validation('capture','touch-validation.json',True)
if report['ui_effective_checks']['capture']['state']=='passed':
    report['video']=json.loads((OUT/'actual-video-validation.json').read_text(encoding='utf-8'))
    assert report['video']['actual_body_motion_detected'] is True
report['visual_review']=json.loads((OUT/'visual-review.json').read_text(encoding='utf-8'))
report['host_environment']=json.loads((OUT/'host-test-conditions.json').read_text(encoding='utf-8'))
report['system_ui_interruption']={'dialog':'Android System UI is not responding','initial_checks_blocked':True,'screen':'output/reference-athlete/runtime-final/ui-inspection.png','diagnostic':'output/reference-athlete/runtime-final/system-ui-anr-last.txt','recovery':'Observed Wait did not recover the UI; selected its Close app button, then retried the blocked checks once','recovery_record':'output/reference-athlete/runtime-final/system-ui-restart.json'}
report['test_harness_correction']={'issue':'Toybox ps NAME returned the executable name for all threads, making the previous filtered CPU counter always zero','correction':'Use ps -T -o TID,CMD; verified the real TAMO-3D thread before the final lifecycle/soak run','excluded_results':'Earlier zero-tick idle claims and zero-tick foreground failure are not valid CPU measurements; preserved raw attempts are not substituted for the corrected run'}
report['test_harness_correction']['observer_status_timing']='The recorded asynchronous observer status seconds includes the wait until its result was collected by the wrapper; it is not observer runtime. The three motion probes and their CPU ticks are the proof. Future wrapper runs collect its exit immediately.'
if report['ui_effective_checks']['runtime']['state']=='passed':
    telemetry=(VERIFIED/'renderer-log.txt').read_text(encoding='utf-8')
    windows=[{'swap_fps':float(a),'render_cpu_swap_p50_ms':float(b),'render_cpu_swap_p95_ms':float(c)} for a,b,c in re.findall(r'exercise measured swaps=120 fps=([\d.]+) render_p50_ms=([\d.]+) render_p95_ms=([\d.]+)',telemetry)]
    report['production_swap_windows']={'cases':1,'exercise':'Wall push-up','window_size':120,'windows':len(windows),'median_swap_fps':median(windows,'swap_fps'),'minimum_window_swap_fps':min((w['swap_fps'] for w in windows),default=None),'maximum_window_swap_fps':max((w['swap_fps'] for w in windows),default=None),'median_render_cpu_swap_p50_ms':median(windows,'render_cpu_swap_p50_ms'),'median_render_cpu_swap_p95_ms':median(windows,'render_cpu_swap_p95_ms'),'scope':'Includes production-page rendering after System UI recovery; 120-swap windows, not full-catalog certification'}
    gfx=(VERIFIED/'ui-gfxinfo.txt').read_text(encoding='utf-8')
    def number(pattern):
        match=re.search(pattern,gfx);return float(match.group(1)) if match else None
    report['production_ui_gfxinfo']={'total_frames':number(r'Total frames rendered:\s*(\d+)'),'janky_percent':number(r'Janky frames:\s*\d+\s*\(([\d.]+)%\)'),'p50_ms':number(r'50th percentile:\s*(\d+)ms'),'p95_ms':number(r'95th percentile:\s*(\d+)ms'),'scope':'Android UI/RenderThread statistics, not independent native GPU occupancy or time'}
report['limitations']=['Software-GPU Android emulator, not a physical phone','iOS runtime, hardware GPU occupancy, thermals and battery unmeasured','Professional exercise-form review pending','Finite visual and contact checks are not a full collision simulation']
report['prior_failed_runtime']={'anr_observed':True,'input_dispatch_timeout_ms':6017,'trace':'output/reference-athlete/runtime/anr-dropbox.txt','screen':'output/reference-athlete/runtime/soak-inspection.png','follow_up':'Removed live Material Slider remeasurement; strengthened ANR/visible-motion checks and repeated from a fresh emulator boot. A repeat pass does not prove the original ANR had a single cause.'}
(OUT/'results.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print(json.dumps(report,indent=2))
