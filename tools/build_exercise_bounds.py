"""Bundle the measured conservative envelopes; no device-side pose sampling on first load.

First run IndustrialAthleteTest.exportCameraEnvelopesForOfflineLoading.
The same test checks this table against regenerated geometry on subsequent runs.
"""
import hashlib,json
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
source=ROOT/'output/industrial/authoring/camera-bounds.json'
rows=json.loads(source.read_text(encoding='utf-8'));assert len(rows)==453
assert len({row['exercise'] for row in rows})==len(rows)
lines=[]
for row in rows:
    v=row['bounds'];assert len(v)==6 and all(v[i]<v[i+3] for i in range(3))
    values=[repr(float(x))+'f' for x in v]
    name=json.dumps(row['exercise'],ensure_ascii=False).replace('$','\\$')
    lines.append('        '+name+' to ModelBounds(V3('+','.join(values[:3])+'),V3('+','.join(values[3:])+'))')
text='''package com.example.tamo.ui

/** Generated from complete-motion meshes by tools/build_exercise_bounds.py.
 * Includes equipment, supported reset trajectories, both sides and the shared
 * gender margin. Geometry changes must regenerate and validate this small table.
 * Source SHA256: '''+hashlib.sha256(source.read_bytes()).hexdigest()+'''
 */
internal object BakedExerciseBounds {
    private val bounds:Map<String,ModelBounds> by lazy { mapOf(
'''+',\n'.join(lines)+'''
    ) }
    fun forExercise(name:String):ModelBounds?=bounds[name]
}
'''
dest=ROOT/'shared/src/commonMain/kotlin/com/example/tamo/ui/BakedExerciseBounds.kt'
dest.write_text(text,encoding='utf-8');print(f'Bundled {len(rows)} validated envelopes in {len(text.encode())} bytes')
