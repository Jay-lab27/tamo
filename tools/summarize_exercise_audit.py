"""Build reproducible summaries from actual collector output; never invent data."""
import csv
import json
import statistics as stats
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "output/exercise-audit"

def host(label):
    return list(csv.DictReader((OUT / f"{label}-host.tsv").open(encoding="utf-8"), delimiter="\t"))

def median(rows, key):
    values = [float(r[key]) for r in rows if r.get(key) is not None]
    return stats.median(values) if values else None

def native(label):
    path = OUT / label / f"{label}.json"
    if not path.exists():
        return None
    data = json.loads(path.read_text(encoding="utf-8"))
    assert data["completed"] == data["expected"]
    assert data["expected"] == (112 if label in ("before-native", "after-native-light") else len(recipes))
    assert all(r["status"] == "rendered" for r in data["results"])
    return data["results"]

recipes = json.loads((ROOT / "tools/exercise_animation_manifest.json").read_text(encoding="utf-8"))
hosts = {label: host(label) for label in ("before", "after")}
runs = {label: rows for label in ("before-native", "after-native-light", "athlete-light", "athlete-budget-dark") if (rows := native(label)) is not None}
summary = {"scope": "Debug Android viewport on software GPU; host mesh timings are JVM micro-measurements, not device FPS",
           "professional_form_validation": f"Pending for all {len(recipes)} exercises", "host": {}, "native": {}}
for label, rows in hosts.items():
    summary["host"][label] = {key: median(rows, key) for key in ("triangles", "mesh_p50_ms", "mesh_p95_ms", "allocated_bytes","economical_triangles","economical_mesh_p50_ms","economical_mesh_p95_ms","economical_allocated_bytes")}
original_names={r["exercise"] for r in hosts["before"]}
summary["host_original112"]={label:{key:median([r for r in rows if r["exercise"] in original_names],key) for key in ("triangles","mesh_p50_ms","mesh_p95_ms","allocated_bytes","economical_triangles","economical_mesh_p50_ms","economical_mesh_p95_ms","economical_allocated_bytes")} for label,rows in hosts.items()}
for label, rows in runs.items():
    moving = [r for r in rows if not r["static"]]
    summary["native"][label] = {
        "cases": len(rows), "animated_cases": len(moving),
        "median_swap_fps": median(moving, "swap_fps"),
        "min_swap_fps": min(r["swap_fps"] for r in moving),
        "max_swap_fps": max(r["swap_fps"] for r in moving),
        "median_case_render_cpu_swap_p50_ms": median(moving, "render_cpu_swap_p50_ms"),
        "median_case_render_cpu_swap_p95_ms": median(moving, "render_cpu_swap_p95_ms"),
        "median_case_swap_interval_p50_ms": median(moving, "swap_interval_p50_ms"),
        "median_case_swap_interval_p95_ms": median(moving, "swap_interval_p95_ms"),
        "median_process_cpu_percent_one_core": median(moving, "process_cpu_percent_one_core"),
        "median_pss_mib": median(rows, "pss_kib") / 1024,
        "max_pss_mib": max(r["pss_kib"] for r in rows) / 1024,
        "median_first_swap_ms": median(rows, "first_swap_ms"),
        "first_case_cold_swap_ms": rows[0]["first_swap_ms"],
        "pss_first_20_median_mib": median(rows[:20], "pss_kib") / 1024,
        "pss_last_20_median_mib": median(rows[-20:], "pss_kib") / 1024,
        "observation_seconds": sum(r["observation_ms"] for r in rows) / 1000,
        "gpu_occupancy": None,
    }
summary["native_original112"]={}
for label,rows in runs.items():
    original=[r for r in rows if r["exercise"] in original_names]
    moving=[r for r in original if not r["static"]]
    summary["native_original112"][label]={key:median(moving,key) for key in ("swap_fps","render_cpu_swap_p50_ms","render_cpu_swap_p95_ms","swap_interval_p50_ms","swap_interval_p95_ms","process_cpu_percent_one_core")}
    summary["native_original112"][label].update(cases=len(original),pss_mib=median(original,"pss_kib")/1024,first_swap_ms=median(original,"first_swap_ms"))
(OUT / "summary.json").write_text(json.dumps(summary, indent=2) + "\n", encoding="utf-8")

before = {r["exercise"]: r for r in hosts["before"]}
after = {r["exercise"]: r for r in hosts["after"]}
native_maps = {label: {r["exercise"]: r for r in rows} for label, rows in runs.items()}
notes = {
    "Bench": "Wrist-over-elbow bottom; DB convergence; distinct incline/decline/close grip and fixed Smith rail",
    "ShoulderPress": "Raised DB starting rack and aligned forearm path; standing/seated/barbell distinctions retained",
    "Curl": "Stable elbow and exact forearm arc; preacher, concentration, incline and grip variants distinguished",
    "Lunge": "Front stance fixed; rear toe lift, backward step, descent and toe pivot",
    "StepUp": "Leading foot fixed; trailing shoe lifts before crossing the step riser",
    "Carry": "Grounded stance foot fixed; smooth swing contact; neutral carry load clearance",
    "FloorPress": "Elbow contact at floor limits depth; wrist-over-elbow bottom",
    "AnkleRock": "Both feet remain grounded throughout the mobility range",
    "CalfStretch": "Nearly straight rear knee, bent front leg, wall support and both-side preview",
    "DeadBug": "Supported head and opposite arm/leg; both-side playback switches at neutral",
    "BirdDog": "Opposite arm/leg and both-side playback switches at neutral; grounded supports",
    "Fly": "Separated DB top grip and controlled opening arc; cable/machine support retained",
    "Hinge": "DB grip clearance and close load path; shared constant-length retargeting",
    "Pulldown": "Lower upper-chest endpoint and grounded kneeling band setup",
    "Deadlift": "Ground-reaching plates, conventional hinge and sumo knee/toe alignment",
    "Squat": "Rack/bar clearance and front-rack forearm/finger support; separate Smith path",
}
specific = {
    "Negative pull-up": "5.76-second descent; placed foot, step-assisted ascent and lifted return; no teleport reset",
    "Scapular push-up": "Fixed palms/feet, near-straight arms and shoulder-girdle movement",
    "Shoulder circles": "Controlled 5.5-second orbit with forward/reverse control",
    "Incline dumbbell chest fly": "Separated top grip, supported incline and controlled opening arc",
    "Arm swings": "Authored controlled shoulder arc with steady trunk",
    "Alternating knee hug": "Opposite-side cycles, standing foot fixed and hands meet upper shin",
    "Standing leg swing": "Authored hip swing and fixed stance foot with side-wall support",
    "Cat-cow": "Fixed palms and knees; curved spine surface, cervical pitch and breathing guidance",
    "Lateral lunge": "Wide planted stance, lateral hip shift and independent bent/longer-leg mechanics",
    "Single-leg calf raise": "Toe pivot and ankle lift on one working leg; opposite foot lifted and wall support",
    "Standing quadriceps stretch": "Supported static ankle hold, upright trunk and folded knee",
    "Seated hamstring stretch": "Static seated hinge, extended legs, supported hand reach",
    "Decline dumbbell chest press": "Decline support with DB convergence rather than rigid bar grip",
}
lines = ["# Complete exercise validation ledger", "", f"{len(recipes)} built-in entries (112 original and eight added). Every row receives the shared styled athlete, smooth surface normals, fitted training top/shorts, refined face/hair, grip/palm geometry, material update, cached metadata, explicit recipe and tempo. Similar movements share compatible rig logic. A rendering or constraint pass is not professional fitness-form approval.", "",
         "Host triangles exclude the native floor-shadow fan. FPS below means completed native swaps in the debug viewport. Static holds intentionally have no continuous FPS. See summary.json and each run's JSON for CPU, memory, load time and interval data.", "",
         "| ID / exercise | Movement-specific work / retained authored mechanics | Triangles before → normal / economical | Light FPS before → after | Budget dark FPS | Fitness review |",
         "| --- | --- | ---: | ---: | ---: | --- |"]
def fps(label, name):
    value = native_maps.get(label, {}).get(name, {}).get("swap_fps")
    return f"{value:.2f}" if value is not None else "—"
for recipe in recipes:
    name = recipe["name"]
    note = specific.get(name, notes.get(recipe["movement"], "Authored exercise trajectory/equipment retained; explicit grip, camera, timing and shared mannequin improvements"))
    if recipe["sided"]:
        note += "; left/right preview"
    lines.append(f'| `{recipe["id"]}`<br>{name} | {note} | {before.get(name,{}).get("triangles","New")} → {after[name]["triangles"]} / {after[name].get("economical_triangles","—")} | {fps("before-native", name)} → {fps("athlete-light", name)} | {fps("athlete-budget-dark", name)} | Pending |')
(OUT / "exercise-validation.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
print(json.dumps(summary, indent=2))
