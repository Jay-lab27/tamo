"""Decode exported motion videos and summarize temporal and rig measurements.

Run after MotionVideoExportTest with Python, OpenCV and NumPy installed.
The optical flow regions are image regions, not anatomical segmentation.
"""
import argparse
import csv
import html
import json
from pathlib import Path

import cv2
import numpy as np


def analyze(video, hold_ids=frozenset()):
    cap = cv2.VideoCapture(str(video))
    if not cap.isOpened():
        raise ValueError(f"Cannot open {video}")
    fps = cap.get(cv2.CAP_PROP_FPS)
    flow = cv2.DISOpticalFlow_create(cv2.DISOPTICAL_FLOW_PRESET_ULTRAFAST)
    previous = first = last = None
    motions, regions = [], []
    count = 0
    while True:
        ok, frame = cap.read()
        if not ok:
            break
        # Remove labels and combine the two views vertically for motion analysis.
        views = [cv2.resize(cv2.cvtColor(frame[22:262, x:x+240], cv2.COLOR_BGR2GRAY), (120,120))
                 for x in (8,264)]
        current = np.vstack(views)
        if first is None:
            first = current.copy()
        if previous is not None:
            vectors = flow.calc(previous, current, None)
            magnitude = np.linalg.norm(vectors, axis=2)
            regions.append([float(np.mean(magnitude[y:y+40])) for offset in (0,120)
                            for y in (offset,offset+40,offset+80)])
            motions.append(float(np.mean(cv2.absdiff(previous,current))))
        previous = last = current
        count += 1
    cap.release()
    if count < 2:
        raise ValueError(f"Too few decoded frames: {video}")
    seam = float(np.mean(cv2.absdiff(last,first)))
    trace = video.with_name(video.stem + "-trace.tsv")
    if not trace.exists():
        trace = video.with_suffix(".tsv")
    with trace.open(encoding="utf-8", newline="") as f:
        samples = list(csv.DictReader(f, delimiter="\t"))
    if len(samples) != count:
        raise ValueError(f"Frame mismatch {video.name}: {count} vs {len(samples)}")
    columns = [key for key in samples[0] if key.endswith("_deg")]
    angles = np.array([[float(r[k]) for k in columns] for r in samples])
    steps = [float(r["max_joint_step_m"]) for r in samples]
    flags = []
    if not np.isfinite(angles).all():
        flags.append("nonfinite angles")
    # Joint flexion angles are unsigned 0–180 measurements. Trunk rotation and
    # pelvis pitch are signed orientation measures and legitimately cross zero.
    unsigned = [i for i, key in enumerate(columns)
                if key not in {"trunk_rotation_deg", "pelvis_pitch_deg"}]
    signed_orientation = [i for i, key in enumerate(columns)
                          if key in {"trunk_rotation_deg", "pelvis_pitch_deg"}]
    if unsigned and (angles[:, unsigned].min() < -.01 or angles[:, unsigned].max() > 180.01):
        flags.append("angle outside 0–180")
    if signed_orientation and (angles[:, signed_orientation].min() < -180.01
                               or angles[:, signed_orientation].max() > 180.01):
        flags.append("orientation outside ±180")
    if np.abs(np.diff(angles,axis=0)).max() > 40:
        flags.append("large angular step")
    if max(steps) > .35:
        flags.append("large joint step")
    if seam > 4.0:
        flags.append("large loop-image difference")
    expected_hold = video.stem.split("-",1)[1] in hold_ids
    max_angle_range = float(np.max(np.ptp(angles,axis=0)))
    if max(motions) < 0.08 and max_angle_range < 8 and not expected_hold:
        flags.append("little visible motion")
    means = np.mean(regions,axis=0)
    result = dict(video=video.name, expected_hold=expected_hold, frames=count, fps=round(fps,2), seconds=round(count/fps,2),
                  mean_frame_difference=round(float(np.mean(motions)),3),
                  loop_difference=round(seam,3), max_joint_step_m=round(max(steps),4),
                  max_angle_step_deg=round(float(np.abs(np.diff(angles,axis=0)).max()),2),
                  max_joint_speed_m_s=round(max(steps)*fps,3),
                  max_angle_speed_deg_s=round(float(np.abs(np.diff(angles,axis=0)).max())*fps,2),
                  review_flags="; ".join(flags) or "none")
    result.update({f"{k}_range":round(float(angles[:,i].max()-angles[:,i].min()),2)
                   for i,k in enumerate(columns)})
    result.update({f"{view}_{region}_flow":round(float(means[i]),3)
                   for i,(view,region) in enumerate((v,r) for v in ("front","side")
                                                     for r in ("upper","middle","lower"))})
    return result


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("directory", type=Path)
    args = parser.parse_args()
    cv2.setNumThreads(1)
    manifest = Path(__file__).resolve().with_name("exercise_animation_manifest.json")
    hold_ids = {r["id"].removeprefix("exercise.") for r in json.loads(manifest.read_text(encoding="utf-8"))
                if r["motion"] == "Hold"}
    videos = sorted(args.directory.glob("*.mp4"))
    if not videos:
        raise SystemExit("No videos found")
    results = []
    for video in videos:
        results.append(analyze(video,hold_ids))
        print(f"{len(results)}/{len(videos)} {video.name}", flush=True)
    with (args.directory/"motion-analysis.tsv").open("w",encoding="utf-8",newline="") as f:
        writer = csv.DictWriter(f,fieldnames=list(results[0]),delimiter="\t")
        writer.writeheader()
        writer.writerows(results)
    cards = []
    for result in results:
        name = html.escape(result["video"])
        detail = html.escape(str(result["review_flags"]))
        cards.append(f'<article><h3>{name}</h3><video controls preload="none" src="{name}"></video>'
                     f'<p>{result["frames"]} frames · flags {detail}</p>'
                     f'<a href="{name[:-4]}-trace.tsv">Per-frame joint measurements</a></article>')
    page = """<!doctype html><meta charset="utf-8"><title>TAMO motion video audit</title>
    <style>body{background:#18191c;color:#eee;font:15px system-ui;margin:24px}
    main{display:grid;grid-template-columns:repeat(auto-fit,minmax(360px,1fr));gap:16px}
    article{background:#25272b;padding:12px;border-radius:8px}video{width:100%}a{color:#ff8585}</style>
    <h1>TAMO motion video audit</h1><p>Production rig, front female and side male. Videos use
    the exercise cycle duration at 8 fps. Flags are screening heuristics and require review.
    <a href="motion-analysis.tsv">Measurements</a></p><main>""" + "".join(cards) + "</main>"
    (args.directory/"index.html").write_text(page,encoding="utf-8")


if __name__ == "__main__":
    main()
