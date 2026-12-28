"""Run final UI checks sequentially and retain failures as reportable results."""
import datetime,hashlib,json,os,subprocess,sys,time
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
OUT=(ROOT/os.environ.get('TAMO_REFERENCE_UI_OUT','output/reference-athlete/runtime-final')).resolve()
assert OUT.is_relative_to(ROOT.resolve())
checks=set(os.environ.get('TAMO_REFERENCE_UI_CHECKS','scrubber,runtime,library,capture').split(','))
assert checks <= {'scrubber','runtime','library','capture'}
OUT.mkdir(parents=True,exist_ok=True)
env=os.environ.copy()
env.update(TAMO_EXERCISE_REVIEW_OUT=str(OUT.relative_to(ROOT)),TAMO_EXERCISE_SOAK_SECONDS='600')
results={'apk_sha256':hashlib.sha256((ROOT/'output/TAMO-reference-athlete-debug.apk').read_bytes()).hexdigest(),'checks':{}}

def save():
    (OUT/'check-status.json').write_text(json.dumps(results,indent=2)+'\n',encoding='utf-8')

def start(name,script):
    log=OUT/f'{name}-run.log'
    stream=log.open('w',encoding='utf-8')
    proc=subprocess.Popen([sys.executable,'-X','utf8',str(ROOT/'tools'/script)],cwd=ROOT,env=env,stdout=stream,stderr=subprocess.STDOUT)
    results['checks'][name]={'state':'running','started_utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'log':str(log.relative_to(ROOT))}
    save()
    return proc,stream,time.monotonic()

def finish(name,task,timeout):
    proc,stream,began=task
    timed_out=False
    try:code=proc.wait(timeout=max(1,timeout-(time.monotonic()-began)))
    except subprocess.TimeoutExpired:
        proc.kill();code=proc.wait();timed_out=True
    stream.close()
    results['checks'][name].update(state='timed_out' if timed_out else 'passed' if code==0 else 'failed',exit_code=code,seconds=round(time.monotonic()-began,2))
    save();print(name,results['checks'][name]['state'],flush=True)

if 'scrubber' in checks:finish('scrubber',start('scrubber','validate_exercise_scrubber.py'),180)
if 'runtime' in checks:
    runtime=start('runtime','review_exercise_runtime.py')
    observer=None
    observer_finished=False
    while runtime[0].poll() is None and time.monotonic()-runtime[2]<1000:
        log=(OUT/'runtime-run.log').read_text(encoding='utf-8')
        if observer is None and 'Production screen playback soak:' in log:
            observer=start('continuous_playback','observe_exercise_playback.py')
        if observer is not None and not observer_finished and observer[0].poll() is not None:
            finish('continuous_playback',observer,120)
            observer_finished=True
        time.sleep(2)
    finish('runtime',runtime,1000)
    if observer is not None and not observer_finished:finish('continuous_playback',observer,120)
    elif observer is None:
        results['checks']['continuous_playback']={'state':'not_run','reason':'Production soak did not reach its first sample'}
        save()
if 'library' in checks:finish('library',start('library','review_exercise_library.py'),240)
if 'capture' in checks:finish('capture',start('capture','capture_reference_athlete.py'),300)
print(json.dumps(results,indent=2),flush=True)
