"""Export decimated, rigged male and female Blender athletes into TAMO KMP.

Reads the open TAMO_MPFB_Character_Preview.blend (or loads it if run headless),
decimates temporary duplicates cleanly while preserving clothing borders,
bakes reference panel/hem/coral-seam colors, unifies
the shared 15-bone BodyPose skeleton and shared footwear mesh, and writes:
  shared/src/commonMain/kotlin/com/example/tamo/ui/BakedBlenderAthletes.kt
"""
import base64
import math
import struct
import zlib
from pathlib import Path

import bmesh
import bpy
from mathutils import Vector

ROOT = Path(__file__).resolve().parents[1]
OUT_KT = ROOT / "shared/src/commonMain/kotlin/com/example/tamo/ui/BakedBlenderAthletes.kt"

# Canonical 15-bone BodyPose skeleton (matches TAMO Kotlin indices 0..14)
BONE_NAMES = [
    "head",        # 0
    "pelvis",      # 1
    "chest",       # 2
    "upperarm_r",  # 3  (TAMO i=0, -X)
    "upperarm_l",  # 4  (TAMO i=1, +X)
    "forearm_r",   # 5  (TAMO i=0)
    "forearm_l",   # 6  (TAMO i=1)
    "hand_r",      # 7  (TAMO i=0)
    "hand_l",      # 8  (TAMO i=1)
    "thigh_r",     # 9  (TAMO i=0)
    "thigh_l",     # 10 (TAMO i=1)
    "calf_r",      # 11 (TAMO i=0)
    "calf_l",      # 12 (TAMO i=1)
    "foot_r",      # 13 (TAMO i=0)
    "foot_l",      # 14 (TAMO i=1)
]

PART_SKIN = 0
PART_TOP_DARK = 1
PART_TOP_PANEL = 2
PART_BOTTOM_DARK = 3
PART_BOTTOM_PANEL = 4
PART_BLACK_HEM = 5
PART_CORAL_SEAM = 6
PART_HAIR = 7
PART_PONYTAIL = 8
PART_SHOE = 9
PART_SHOE_SOLE = 10


def bl_to_tamo(p: Vector) -> Vector:
    """Right-handed Blender (X right/left, Y back, Z up) -> TAMO (X, Y=up, Z=front)."""
    return Vector((p.x, p.z, -p.y))


def bl_dir_to_tamo(v: Vector) -> Vector:
    t = Vector((v.x, v.z, -v.y))
    return t.normalized() if t.length > 1e-6 else Vector((0.0, 1.0, 0.0))


def classify_finger_tag(vgroups, dlayer, vert, pos_tamo: Vector, hand_info: dict) -> int:
    """Return 0 (not curling), 1..100 (4 fingers curl factor), or 101..200 (thumb curl factor)."""
    if dlayer is None:
        return 0
    four_w = 0.0
    thumb_w = 0.0
    palm_w = 0.0
    side = None
    for gi, gw in vert[dlayer].items():
        n = vgroups[gi].name.lower()
        if any(k in n for k in ("index_0", "middle_0", "ring_0", "pinky_0")):
            four_w += gw
            side = "r" if n.endswith("_r") else ("l" if n.endswith("_l") else side)
        elif "thumb_0" in n:
            thumb_w += gw
            side = "r" if n.endswith("_r") else ("l" if n.endswith("_l") else side)
        elif n in ("hand_r", "hand_l", "lowerarm_r", "lowerarm_l") or "metacarpal" in n:
            palm_w += gw
            if n.endswith("_r"):
                side = "r"
            elif n.endswith("_l"):
                side = "l"
    if side is None:
        side = "r" if pos_tamo.x < 0 else "l"
    info = hand_info[side]
    if thumb_w > 0.25 and thumb_w >= four_w:
        frac = min(1.0, thumb_w / max(0.01, thumb_w + palm_w))
        d = (pos_tamo - info["thumb"]).length
        dist_frac = min(1.0, max(0.0, d / 0.085))
        t = min(1.0, max(0.05, 0.45 * frac + 0.55 * dist_frac))
        return 101 + min(99, int(round(t * 99.0)))
    if four_w > 0.20:
        s = (pos_tamo - info["mcp"]).dot(info["along"])
        if s > -0.006:
            frac = min(1.0, four_w / max(0.01, four_w + palm_w))
            dist_frac = min(1.0, max(0.0, s / info["finger_len"]))
            t = min(1.0, max(0.04, 0.35 * frac + 0.65 * dist_frac))
            return 1 + min(99, int(round(t * 99.0)))
    return 0


def map_vertex_group_to_bone15(vg_name: str):
    """Map MPFB bone weight names onto our 15-bone BodyPose skeleton."""
    n = vg_name.lower()
    if n in ("head",):
        return [(0, 1.0)]
    if n in ("neck_01",):
        return [(0, 0.55), (2, 0.45)]
    if n in ("pelvis", "spine_01"):
        return [(1, 1.0)]
    if n in ("spine_02",):
        return [(1, 0.5), (2, 0.5)]
    if n in ("spine_03",):
        return [(2, 1.0)]
    if n == "clavicle_r":
        return [(2, 0.72), (3, 0.28)]
    if n == "clavicle_l":
        return [(2, 0.72), (4, 0.28)]
    if n == "upperarm_r":
        return [(3, 1.0)]
    if n == "upperarm_l":
        return [(4, 1.0)]
    if n == "lowerarm_r":
        return [(5, 1.0)]
    if n == "lowerarm_l":
        return [(6, 1.0)]
    if n == "hand_r" or n.endswith("_r") and any(k in n for k in ("thumb", "index", "middle", "ring", "pinky", "metacarpal")):
        return [(7, 1.0)]
    if n == "hand_l" or n.endswith("_l") and any(k in n for k in ("thumb", "index", "middle", "ring", "pinky", "metacarpal")):
        return [(8, 1.0)]
    if n == "thigh_r":
        return [(9, 1.0)]
    if n == "thigh_l":
        return [(10, 1.0)]
    if n == "calf_r":
        return [(11, 1.0)]
    if n == "calf_l":
        return [(12, 1.0)]
    if n == "foot_r" or ("toe" in n and n.endswith("_r")) or n == "ball_r":
        return [(13, 1.0)]
    if n == "foot_l" or ("toe" in n and n.endswith("_l")) or n == "ball_l":
        return [(14, 1.0)]
    return []


def classify_part_tag(pname: str, p_bl: Vector, bounds: dict, gender: str) -> int:
    """Reproduce the Blender procedural panel/hem/coral-seam styling cleanly as part IDs."""
    x, y, z = p_bl.x, p_bl.y, p_bl.z
    ax = abs(x)
    if pname == "Body":
        return PART_SKIN
    if pname == "Hair":
        # Female hanging ponytail starts behind skull (y > 0.025) and/or z < 1.57
        if gender == "Female" and (z < 1.565 or y > 0.045 and z < 1.66):
            return PART_PONYTAIL
        return PART_HAIR
    if pname == "Shoes":
        zmin = bounds["Shoes"][0]
        if z < zmin + 0.028:
            return PART_SHOE_SOLE
        return PART_SHOE
    if pname == "Shirt":
        zmin, zmax, xmax = bounds["Shirt"]
        zh = max(0.01, zmax - zmin)
        z_yoke = zmin + zh * 0.68
        z_hem = zmin + zh * 0.045
        z_col = zmax - zh * 0.07
        if (z_hem <= z <= z_hem + 0.006) or (z_yoke - 0.005 <= z <= z_yoke + 0.004):
            return PART_CORAL_SEAM
        if z < z_hem or (z > z_col and ax < 0.11):
            return PART_BLACK_HEM
        return PART_TOP_PANEL if z > z_yoke else PART_TOP_DARK
    if pname == "Shorts":
        zmin, zmax, xmax = bounds["Shorts"]
        zh = max(0.01, zmax - zmin)
        z_wb = zmax - zh * 0.09
        z_bh = zmin + zh * 0.08
        if z_bh - 0.004 <= z <= z_bh + 0.004:
            return PART_CORAL_SEAM
        if z > z_wb or z < z_bh:
            return PART_BLACK_HEM
        return PART_BOTTOM_PANEL if ax > xmax * 0.74 else PART_BOTTOM_DARK
    if pname == "Sportsuit":
        zmin, zmax, xmax = bounds["Sportsuit"]
        zh = max(0.01, zmax - zmin)
        z_top_lo = zmax - zh * 0.22
        z_top_band = z_top_lo + 0.025
        z_top_chest = z_top_lo + zh * 0.105
        z_leg_hi = zmin + zh * 0.66
        z_leg_hem = zmin + 0.025
        is_coral = (
            (z_top_band <= z <= z_top_band + 0.006)
            or (z_leg_hem <= z <= z_leg_hem + 0.006)
        )
        if is_coral:
            return PART_CORAL_SEAM
        if (z_top_lo - 0.03 <= z <= z_top_band) or (z_leg_hi - 0.055 <= z <= z_leg_hi + 0.02) or (z < z_leg_hem):
            return PART_BLACK_HEM
        if z > 1.15:
            return PART_TOP_PANEL if z > z_top_chest else PART_TOP_DARK
        return PART_BOTTOM_PANEL if (ax > 0.145 and z < z_leg_hi - 0.05) else PART_BOTTOM_DARK
    return PART_SKIN


def get_rig_skeleton(rig):
    """Extract rest heads/tails/arms in TAMO coordinates for the 15 canonical bones."""
    # Source bones in MPFB rig
    b = rig.data.bones
    foot_l_z = b["foot_l"].head_local.z
    shoes = bpy.data.objects[rig.name.replace("_Rig", "_Shoes")]
    shoe_zmin = min(v.co.z for v in shoes.data.vertices)
    # Shift so shoe soles sit at y = 0.000 in TAMO!
    y_shift = -shoe_zmin

    def pt(v_bl: Vector) -> Vector:
        t = bl_to_tamo(v_bl)
        return Vector((t.x, t.y + y_shift, t.z))

    # Pelvis head -> torso top (`spine_03` -> neck base)
    pelvis_h = pt(b["pelvis"].head_local)
    chest_h = pt(b["neck_01"].head_local)
    head_h = pt(b["head"].head_local)
    head_t = pt(b["head"].tail_local)

    # Shared Shoe bones 13/14 match shared_shoes rest height when used
    male_b = bpy.data.objects["TAMO_Male_Rig"].data.bones
    male_shoe_zmin = min(v.co.z for v in bpy.data.objects["TAMO_Male_Shoes"].data.vertices)
    def pt_m_shoe(v_bl: Vector) -> Vector:
        t = bl_to_tamo(v_bl)
        return Vector((t.x, t.y - male_shoe_zmin, t.z))

    # Rest origins & tails for all 15 bones
    # Hand 7/8 use wrist -> middle_03.tail so along direction aligns with the actual fingers
    specs = {
        0: (head_h, head_t),
        1: (pelvis_h, chest_h),
        2: (pt(b["spine_03"].head_local), chest_h),
        3: (pt(b["upperarm_r"].head_local), pt(b["upperarm_r"].tail_local)),
        4: (pt(b["upperarm_l"].head_local), pt(b["upperarm_l"].tail_local)),
        5: (pt(b["lowerarm_r"].head_local), pt(b["lowerarm_r"].tail_local)),
        6: (pt(b["lowerarm_l"].head_local), pt(b["lowerarm_l"].tail_local)),
        7: (pt(b["hand_r"].head_local), pt(b["middle_03_r"].tail_local)),
        8: (pt(b["hand_l"].head_local), pt(b["middle_03_l"].tail_local)),
        9: (pt(b["thigh_r"].head_local), pt(b["thigh_r"].tail_local)),
        10: (pt(b["thigh_l"].head_local), pt(b["thigh_l"].tail_local)),
        11: (pt(b["calf_r"].head_local), pt(b["calf_r"].tail_local)),
        12: (pt(b["calf_l"].head_local), pt(b["calf_l"].tail_local)),
        13: (pt_m_shoe(male_b["foot_r"].head_local), pt_m_shoe(male_b["foot_r"].tail_local)),
        14: (pt_m_shoe(male_b["foot_l"].head_local), pt_m_shoe(male_b["foot_l"].tail_local)),
    }

    hand_info = {}
    for side in ("r", "l"):
        w_bl = b[f"hand_{side}"].head_local
        idx_bl = b[f"index_01_{side}"].head_local
        mid_bl = b[f"middle_01_{side}"].head_local
        ring_bl = b[f"ring_01_{side}"].head_local
        pnk_bl = b[f"pinky_01_{side}"].head_local
        tip_bl = b[f"middle_03_{side}"].tail_local
        thm_bl = b[f"thumb_01_{side}"].head_local

        along_bl = (tip_bl - w_bl).normalized()
        thumb_dir_bl = (idx_bl - pnk_bl).normalized()
        # Verified: right hand palm = to_thumb x along (+X_bl inward); left hand palm = along x to_thumb (-X_bl inward)
        palm_bl = (thumb_dir_bl.cross(along_bl) if side == "r" else along_bl.cross(thumb_dir_bl)).normalized()

        mcp_bl = (idx_bl + mid_bl + ring_bl + pnk_bl) * 0.25
        wrist_t = pt(w_bl)
        mcp_t = pt(mcp_bl)
        tip_t = pt(tip_bl)
        along_t = (tip_t - wrist_t).normalized()
        palm_t = bl_dir_to_tamo(palm_bl)
        # Re-orthogonalize palm against along_t cleanly
        palm_t = (palm_t - along_t * palm_t.dot(along_t)).normalized()
        # Grip center: inside palm hollow just proximal-palmar to MCP crease
        grip_t = mcp_t - along_t * 0.012 + palm_t * 0.018
        hand_info[side] = {
            "wrist": wrist_t,
            "mcp": mcp_t,
            "thumb": pt(thm_bl),
            "along": along_t,
            "palm": palm_t,
            "grip": grip_t,
            "finger_len": max(0.05, (tip_t - mcp_t).dot(along_t)),
        }

    return [specs[i] for i in range(15)], y_shift, hand_info


def export_decimated_athlete(gender: str, shared_shoes_obj=None, ratios=None) -> bytes:
    rig = bpy.data.objects[f"TAMO_{gender}_Rig"]
    bone_specs, y_shift, hand_info = get_rig_skeleton(rig)

    if ratios is None:
        ratios = {
            "Body": 0.20,
            "Hair": 0.22,
            "Shirt": 0.48,
            "Shorts": 1.00,
            "Sportsuit": 0.28,
            "Shoes": 0.28,
        }
    # Export clothing before Body so we can recess any covered Body vertex that would poke through decimated clothes
    parts = (["Shirt", "Shorts"] if gender == "Male" else ["Sportsuit"]) + ["Body", "Hair", "Shoes"]

    # Compute local rest bounds BEFORE decimation for crisp shader seam/panel evaluation
    bounds = {}
    for pname in parts:
        o = shared_shoes_obj if (pname == "Shoes" and shared_shoes_obj is not None) else bpy.data.objects[f"TAMO_{gender}_{pname}"]
        vs = [v.co for v in o.data.vertices]
        bounds[pname] = (min(p.z for p in vs), max(p.z for p in vs), max(abs(p.x) for p in vs))

    col = bpy.data.collections.new("Tmp_Export")
    bpy.context.scene.collection.children.link(col)

    all_verts = []   # (x_tamo, y_tamo, z_tamo, b0, b1, w0_u8)
    all_tris = []    # (v0, v1, v2, part_u8, reserved)
    clothing_samples = []  # (center_bl, normal_bl) for anti-poke-through recessing on Body

    try:
        for pname in parts:
            src = shared_shoes_obj if (pname == "Shoes" and shared_shoes_obj is not None) else bpy.data.objects[f"TAMO_{gender}_{pname}"]
            dup = src.copy()
            dup.data = src.data.copy()
            col.objects.link(dup)
            dup.location = (0, 0, 0)
            dup.parent = None
            for m in list(dup.modifiers):
                if m.type == 'ARMATURE':
                    dup.modifiers.remove(m)
            bpy.context.view_layer.objects.active = dup
            for m in list(dup.modifiers):
                try:
                    bpy.ops.object.modifier_apply(modifier=m.name)
                except Exception:
                    dup.modifiers.remove(m)

            r = ratios[pname]
            if r < 0.99:
                dec = dup.modifiers.new("Dec", 'DECIMATE')
                dec.decimate_type = 'COLLAPSE'
                dec.ratio = r
                dec.use_collapse_triangulate = True
                if pname != "Shoes":
                    dec.use_symmetry = True
                    dec.symmetry_axis = 'X'
                bpy.ops.object.modifier_apply(modifier="Dec")
            else:
                bm_t = bmesh.new(); bm_t.from_mesh(dup.data)
                bmesh.ops.triangulate(bm_t, faces=bm_t.faces)
                bm_t.to_mesh(dup.data); bm_t.free()

            bm = bmesh.new()
            bm.from_mesh(dup.data)
            bm.verts.ensure_lookup_table(); bm.faces.ensure_lookup_table()
            bm.normal_update()
            if pname in ("Shirt", "Shorts", "Sportsuit"):
                for f_c in bm.faces:
                    if len(f_c.verts) == 3:
                        clothing_samples.append((f_c.calc_center_median().copy(), f_c.normal.copy()))
            elif pname == "Body" and clothing_samples:
                # Gently recess any Body vertex covered by opaque clothing so decimated chords never poke through
                for vb in bm.verts:
                    pb = vb.co
                    nb = vb.normal
                    best_d2 = 0.025 * 0.025
                    best_n = None
                    best_c = None
                    for cc, cn in clothing_samples:
                        dx = pb.x - cc.x; dy = pb.y - cc.y; dz = pb.z - cc.z
                        d2 = dx*dx + dy*dy + dz*dz
                        if d2 < best_d2 and nb.dot(cn) > 0.55:
                            best_d2 = d2; best_n = cn; best_c = cc
                    if best_n is not None:
                        off = (pb - best_c).dot(best_n)
                        if off > -0.0045:
                            vb.co = pb - best_n * (off + 0.0048)
                bm.normal_update()
            vgroups = dup.vertex_groups
            dlayer = bm.verts.layers.deform.active

            # Keep shared Shoes in identical TAMO coordinates matching bone_specs[13/14] (with sole bottom >= 0.0000)
            if pname == "Shoes" and shared_shoes_obj is not None:
                shoe_min_y = min(bl_to_tamo(v.co).y for v in bm.verts)
                pre_shoe_min_y = min(v.co.z for v in shared_shoes_obj.data.vertices)
                male_shoe_shift = -pre_shoe_min_y
                clamp_sole_y = (shoe_min_y - pre_shoe_min_y) > 0.0001
            else:
                male_shoe_shift = y_shift
                clamp_sole_y = False

            # Compute normalized 15-bone weight dict per vertex, then smooth transition boundaries
            # so decimation never leaves sudden single-edge weight cliffs in armpits or hips!
            v_base = len(all_verts)
            raw_w15_list = []
            part_pos_list = []
            part_ftag_list = []
            for v in bm.verts:
                p_bl = v.co.copy()
                t_pos = bl_to_tamo(p_bl)
                t_pos.y += male_shoe_shift
                if pname == "Shoes" and shared_shoes_obj is not None:
                    if abs(t_pos.y - (shoe_min_y + male_shoe_shift)) < 0.001:
                        t_pos.y = 0.0
                    elif t_pos.y < 0.0:
                        t_pos.y = 0.0

                w15 = {}
                if pname == "Shoes":
                    w15 = {13 if p_bl.x < 0 else 14: 1.0}
                elif pname == "Hair":
                    w15 = {0: 1.0}
                elif dlayer is not None:
                    for gi, gw in v[dlayer].items():
                        gname = vgroups[gi].name
                        for bi, bw in map_vertex_group_to_bone15(gname):
                            w15[bi] = w15.get(bi, 0.0) + gw * bw
                    if p_bl.z < 1.05 and (9 in w15 or 10 in w15 or 1 in w15):
                        if abs(p_bl.x) < 0.055 and (9 in w15 or 10 in w15):
                            t_lat = max(0.0, min(1.0, (abs(p_bl.x) - 0.015) / 0.040))
                            moved = 0.0
                            for tb in (9, 10):
                                if tb in w15:
                                    drop = w15[tb] * (1.0 - t_lat)
                                    w15[tb] -= drop
                                    moved += drop
                                    if w15[tb] < 0.01:
                                        del w15[tb]
                            if moved > 0.0:
                                w15[1] = w15.get(1, 0.0) + moved
                        # Below crotch level on Shorts/Body (z < 0.89), fade excessive Pelvis weight smoothly into the leg side
                        if p_bl.z < 0.89 and abs(p_bl.x) >= 0.032 and 1 in w15:
                            leg_b = 9 if p_bl.x < 0 else 10
                            fade = max(0.0, min(1.0, (0.89 - p_bl.z) / 0.07)) * max(0.0, min(1.0, (abs(p_bl.x) - 0.032) / 0.055))
                            shift = w15[1] * 0.80 * fade
                            if shift > 0.01:
                                w15[1] -= shift
                                w15[leg_b] = w15.get(leg_b, 0.0) + shift
                    # Keep collarbone/strap/neck border AND underarm rib-pit cleanly tethered so 9mm armpit folds don't snap 5x
                    if p_bl.z > 1.43 and abs(p_bl.x) < 0.145 and (3 in w15 or 4 in w15):
                        t_sh = max(0.0, min(1.0, (abs(p_bl.x) - 0.095) / 0.050))
                        moved = 0.0
                        for ab in (3, 4):
                            if ab in w15:
                                drop = w15[ab] * (1.0 - t_sh)
                                w15[ab] -= drop
                                moved += drop
                                if w15[ab] < 0.01:
                                    del w15[ab]
                        if moved > 0.0:
                            w15[2] = w15.get(2, 0.0) + moved
                    sh_x = 0.153 if gender == "Female" else 0.177
                    sh_z = 1.403 if gender == "Female" else 1.383
                    if p_bl.z < sh_z - 0.015 and abs(p_bl.x) < sh_x + 0.048 and (3 in w15 or 4 in w15):
                        t_lat = max(0.0, min(1.0, (abs(p_bl.x) - (sh_x - 0.008)) / 0.056))
                        t_ver = max(0.0, min(1.0, (p_bl.z - (sh_z - 0.095)) / 0.080))
                        cap = t_lat * t_ver
                        max_arm = cap * cap * (3.0 - 2.0 * cap)
                        for ab in (3, 4):
                            if ab in w15 and w15[ab] > max_arm:
                                drop = w15[ab] - max_arm
                                if max_arm < 0.01:
                                    del w15[ab]
                                else:
                                    w15[ab] = max_arm
                                w15[2] = w15.get(2, 0.0) + drop
                if not w15:
                    w15 = {1: 1.0}
                tot = sum(w15.values())
                if tot > 0:
                    w15 = {k: val / tot for k, val in w15.items()}
                raw_w15_list.append(w15)
                part_pos_list.append(t_pos)
                b_dom = max(w15.items(), key=lambda kv: kv[1])[0]
                f_tag = classify_finger_tag(vgroups, dlayer, v, t_pos, hand_info) if (pname == "Body" and b_dom in (7, 8)) else 0
                part_ftag_list.append(f_tag)

            if pname in ("Body", "Shirt", "Shorts", "Sportsuit"):
                n_passes = 2
                for _pass in range(n_passes):
                    smoothed = []
                    for vi_s, v in enumerate(bm.verts):
                        cur = raw_w15_list[vi_s]
                        if max(cur.values()) >= 0.999 and all(
                            raw_w15_list[e.other_vert(v).index] == cur for e in v.link_edges
                        ):
                            smoothed.append(cur)
                            continue
                        if part_ftag_list[vi_s] != 0:
                            smoothed.append(cur)
                            continue
                        n_verts_adj = [e.other_vert(v).index for e in v.link_edges]
                        if not n_verts_adj:
                            smoothed.append(cur)
                            continue
                        acc = {k: val * 0.56 for k, val in cur.items()}
                        share = 0.44 / len(n_verts_adj)
                        for ni in n_verts_adj:
                            for k, val in raw_w15_list[ni].items():
                                acc[k] = acc.get(k, 0.0) + val * share
                        tot_s = sum(acc.values())
                        smoothed.append({k: val / tot_s for k, val in acc.items()} if tot_s > 0 else cur)
                    raw_w15_list = smoothed

            for vi_s in range(len(bm.verts)):
                t_pos = part_pos_list[vi_s]
                w15 = raw_w15_list[vi_s]
                sorted_w = sorted(w15.items(), key=lambda kv: kv[1], reverse=True)
                b0, w0 = sorted_w[0]
                if len(sorted_w) > 1 and sorted_w[1][1] > 0.02:
                    b1, w1 = sorted_w[1]
                    tot = w0 + w1
                    w0_u8 = max(1, min(254, int(round((w0 / tot) * 255.0))))
                else:
                    b1 = b0
                    w0_u8 = 255
                all_verts.append((t_pos.x, t_pos.y, t_pos.z, b0, b1, w0_u8, part_ftag_list[vi_s]))

            for f in bm.faces:
                if len(f.verts) != 3:
                    continue
                vi = [v.index for v in f.verts]
                # Ensure outward winding in TAMO matches Blender normal (since det(bl_to_tamo) == +1, winding matches!)
                c_bl = f.calc_center_median()
                if pname == "Shoes":
                    c_bl_eval = c_bl.copy()
                    # Classify using original shared Shoes bounds
                else:
                    c_bl_eval = c_bl
                part_u8 = classify_part_tag(pname, c_bl_eval, bounds, gender)
                all_tris.append((v_base + vi[0], v_base + vi[1], v_base + vi[2], part_u8, 0))

            bm.free()
    finally:
        for o in list(col.objects):
            bpy.data.objects.remove(o, do_unlink=True)
        bpy.data.collections.remove(col)
        bpy.ops.outliner.orphans_purge(do_recursive=True)

    # Pack compact TEA3 binary:
    # Header: "TEA3" (4s) + nBones (u8=15) + nVerts (u16) + nTris (u16)
    # Per bone (15): restHead(3xf) + restTail(3xf) -> 360 bytes
    # Hand anchors (8 x 3xf = 96 bytes): palmR, palmL, mcpR, mcpL, thumbR, thumbL, gripR, gripL
    # Per vert: pos(3xh) + b0(B) + b1(B) + w0(B) + fingerTag(B) = 10 bytes
    # Per tri: v0, v1, v2 (3xH) + part(B) + reserved(B) = 8 bytes. Muscle masks are sampled at runtime in rest space.
    buf = bytearray()
    buf.extend(b"TEA3")
    buf.extend(struct.pack("<BHH", len(bone_specs), len(all_verts), len(all_tris)))
    for h, t in bone_specs:
        buf.extend(struct.pack("<ffffff", h.x, h.y, h.z, t.x, t.y, t.z))
    for k_side in ("r", "l"):
        v = hand_info[k_side]["palm"]
        buf.extend(struct.pack("<fff", v.x, v.y, v.z))
    for k_side in ("r", "l"):
        v = hand_info[k_side]["mcp"]
        buf.extend(struct.pack("<fff", v.x, v.y, v.z))
    for k_side in ("r", "l"):
        v = hand_info[k_side]["thumb"]
        buf.extend(struct.pack("<fff", v.x, v.y, v.z))
    for k_side in ("r", "l"):
        v = hand_info[k_side]["grip"]
        buf.extend(struct.pack("<fff", v.x, v.y, v.z))
    for x, y, z, b0, b1, w0, ftag in all_verts:
        qx = max(-32767, min(32767, int(round(x * 10000.0))))
        qy = max(-32767, min(32767, int(round(y * 10000.0))))
        qz = max(-32767, min(32767, int(round(z * 10000.0))))
        buf.extend(struct.pack("<hhhBBBB", qx, qy, qz, b0, b1, w0, ftag))
    for v0, v1, v2, p_u8, reserved in all_tris:
        buf.extend(struct.pack("<HHHBB", v0, v1, v2, p_u8, reserved))

    print(f"Exported {gender}: verts={len(all_verts)}, tris={len(all_tris)}, raw={len(buf)}B")
    return bytes(buf)


def run_export():
    shared_shoes = bpy.data.objects["TAMO_Male_Shoes"]
    econ_ratios = {
        "Body": 0.14,
        "Hair": 0.16,
        "Shirt": 0.34,
        "Shorts": 0.75,
        "Sportsuit": 0.21,
        "Shoes": 0.18,
    }
    male_bytes = export_decimated_athlete("Male", shared_shoes_obj=shared_shoes)
    female_bytes = export_decimated_athlete("Female", shared_shoes_obj=shared_shoes)
    male_econ_bytes = export_decimated_athlete("Male", shared_shoes_obj=shared_shoes, ratios=econ_ratios)
    female_econ_bytes = export_decimated_athlete("Female", shared_shoes_obj=shared_shoes, ratios=econ_ratios)

    # Encode cleanly as Base64 chunks inside commonMain Kotlin source so Android, iOS & hostTest decode synchronously!
    def kt_chunks(name: str, data: bytes) -> str:
        b64 = base64.b64encode(data).decode("ascii")
        lines = [f'"{b64[i:i+110]}"' for i in range(0, len(b64), 110)]
        return f"    internal val {name}Parts: Array<String> = arrayOf(\n        " + ",\n        ".join(lines) + "\n    )"

    kt_src = (
        "package com.example.tamo.ui\n\n"
        "// Auto-generated by tools/export_tamo_athletes.py from TAMO_MPFB_Character_Preview.blend.\n"
        "// Do not edit manually; re-run exporter after modifying Blender athlete models.\n"
        "internal object BakedBlenderAthletesData {\n"
        + kt_chunks("maleTea2", male_bytes) + "\n"
        + kt_chunks("femaleTea2", female_bytes) + "\n"
        + kt_chunks("maleEconTea2", male_econ_bytes) + "\n"
        + kt_chunks("femaleEconTea2", female_econ_bytes) + "\n"
        "}\n"
    )
    OUT_KT.write_text(kt_src, encoding="utf-8")
    print(f"Wrote {OUT_KT} ({OUT_KT.stat().st_size} bytes)")


if __name__ == "__main__":
    run_export()
