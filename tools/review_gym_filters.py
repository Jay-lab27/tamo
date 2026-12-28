"""Focused review of gym discovery and the corrected leg-press foot placement."""
import sys
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parent))
import review_prototype as ui

def has(text):
    for _ in range(5):
        if any(n.get('text')==text for n in ui.dump().iter('node')):
            return
        ui.adb('shell','input','swipe','980','2000','980','1100','250')
    raise AssertionError(text)

ui.launch('Templates')
has('24 ROUTINES')
ui.tap('Search routines')
ui.adb('shell','input','text','machines')
ui.adb('shell','input','keyevent','4')
has('1 ROUTINE')
ui.shot('gym-routine-search')
ui.tap('Gym Machines')
has('Gym Machines')
ui.tap('Start workout')
has('SESSION IN PROGRESS')
has('Machine chest press')
ui.shot('gym-machine-workout')

ui.launch('Library')
ui.tap('Search exercises')
ui.adb('shell','input','text','chest')
ui.adb('shell','input','keyevent','4')
ui.tap('Equipment & difficulty filters')
ui.tap('Machine')
has('1 MOVEMENT')
ui.shot('gym-machine-filter')
ui.tap('Machine chest press')
has('Machine chest press')

ui.launch('Exercise','Horizontal leg press','Dark')
ui.tap('Pause demo')
ui.tap('Side')
for position in ['Start','End']:
    ui.tap(position+' position')
    ui.shot('gym-leg-press-final-'+position.lower())
print('PASS routine search, machine filter, workout start and dark side-view leg press.',flush=True)
ui.launch('Train')
has('Put in the work.')
ui.shot('gym-train-final')
