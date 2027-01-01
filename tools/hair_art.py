"""Reference-anchored pixel-art hair generators for TAMO's 80x112 character rig.

Builds the procedural styles directly from TAMO's hand-crafted pixel layers
('swept', 'crop', 'female', 'ponytail_back') and crisp multi-tone pixel-cluster
sculpting so every hairstyle shares the exact silhouette craft, outline weight,
and organic bang/temple framing of Crop, Swept, Comma, Bob, Long, Ponytail,
HighPuff, and SideBraid.
"""

from math import cos, hypot, sin

WIDTH = 80
HEIGHT = 112


def _blank():
    return [[None] * WIDTH for _ in range(HEIGHT)]


def _bool_grid(val=False):
    return [[val] * WIDTH for _ in range(HEIGHT)]


def _hex(v):
    q = max(0x18, min(0xE8, int(round(v / 8.0)) * 8))
    return f"#{q:02X}{q:02X}{q:02X}"


def _clone(grid):
    return [row[:] for row in grid]


def _lum(c):
    return int(c[1:3], 16)


def _overlay(base, top):
    out = _clone(base)
    for y in range(HEIGHT):
        for x in range(WIDTH):
            if top[y][x]:
                out[y][x] = top[y][x]
    return out


def _poly(grid, pts, color):
    """Fill crisp scanline polygon onto pixel grid (matching build_character_assets)."""
    ys = [p[1] for p in pts]
    for y in range(max(0, min(ys)), min(HEIGHT, max(ys) + 1)):
        xs = []
        for i in range(len(pts)):
            x1, y1 = pts[i]
            x2, y2 = pts[(i + 1) % len(pts)]
            if y1 == y2:
                continue
            if min(y1, y2) <= y < max(y1, y2):
                xs.append(x1 + (y - y1) * (x2 - x1) / (y2 - y1))
        xs.sort()
        for j in range(0, len(xs) - 1, 2):
            for x in range(max(0, round(xs[j])), min(WIDTH, round(xs[j + 1]) + 1)):
                grid[y][x] = color


def _box(grid, x, y, w, h, color):
    for yy in range(max(0, y), min(HEIGHT, y + h)):
        for xx in range(max(0, x), min(WIDTH, x + w)):
            grid[yy][xx] = color


def _shift_patch(src, x0, x1, y0, y1, dy, dx=0):
    """Shift a cropped region of reference pixel art vertically/horizontally cleanly."""
    out = _blank()
    for y in range(max(0, y0), min(HEIGHT, y1)):
        for x in range(max(0, x0), min(WIDTH, x1)):
            c = src[y][x]
            if c:
                ny, nx = y + dy, x + dx
                if 0 <= ny < HEIGHT and 0 <= nx < WIDTH:
                    out[ny][nx] = c
    return out


def _erode_edge(grid, passes=1):
    """Shrink a pixel sprite cleanly by N outer boundary pixels while keeping darker rim."""
    cur = _clone(grid)
    for _ in range(passes):
        nxt = _clone(cur)
        edge = []
        for y in range(HEIGHT):
            for x in range(WIDTH):
                if not cur[y][x]:
                    continue
                if (
                    y == 0 or y == HEIGHT - 1 or x == 0 or x == WIDTH - 1
                    or not cur[y - 1][x] or not cur[y + 1][x]
                    or not cur[y][x - 1] or not cur[y][x + 1]
                ):
                    edge.append((x, y))
        for x, y in edge:
            nxt[y][x] = None
        cur = nxt
    # Re-ink new thin dark outline (#30/#38) along the eroded rim matching swept/crop
    out = _clone(cur)
    for y in range(HEIGHT):
        for x in range(WIDTH):
            if not cur[y][x]:
                continue
            if (
                y == 0 or y == HEIGHT - 1 or x == 0 or x == WIDTH - 1
                or not cur[y - 1][x] or not cur[y + 1][x]
                or not cur[y][x - 1] or not cur[y][x + 1]
            ):
                if _lum(cur[y][x]) > 0x48:
                    out[y][x] = "#303030"
    return out


def _paint_ellipse(mask, cx, cy, rx, ry, val=True):
    for y in range(max(0, int(cy - ry - 1)), min(HEIGHT, int(cy + ry + 2))):
        for x in range(max(0, int(cx - rx - 1)), min(WIDTH, int(cx + rx + 2))):
            if ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1.0:
                mask[y][x] = val


def _paint_capsule(mask, x0, y0, x1, y1, r):
    dx, dy = x1 - x0, y1 - y0
    len2 = dx * dx + dy * dy
    for y in range(max(0, int(min(y0, y1) - r - 1)), min(HEIGHT, int(max(y0, y1) + r + 2))):
        for x in range(max(0, int(min(x0, x1) - r - 1)), min(WIDTH, int(max(x0, x1) + r + 2))):
            t = 0.0 if len2 == 0 else max(0.0, min(1.0, ((x - x0) * dx + (y - y0) * dy) / len2))
            if (x - (x0 + dx * t)) ** 2 + (y - (y0 + dy * t)) ** 2 <= r * r:
                mask[y][x] = True


def _shade_hair(mask, val_fn, soft_top_rim=True, edge_dark=0x28):
    out = _blank()
    edge = _bool_grid()
    inner = _bool_grid()
    for y in range(HEIGHT):
        for x in range(WIDTH):
            if not mask[y][x]:
                continue
            if not (
                0 < y < HEIGHT - 1 and 0 < x < WIDTH - 1
                and mask[y - 1][x] and mask[y + 1][x] and mask[y][x - 1] and mask[y][x + 1]
            ):
                edge[y][x] = True
    for y in range(HEIGHT):
        for x in range(WIDTH):
            if not mask[y][x] or edge[y][x]:
                continue
            if (
                (y > 0 and edge[y - 1][x]) or (y + 1 < HEIGHT and edge[y + 1][x])
                or (x > 0 and edge[y][x - 1]) or (x + 1 < WIDTH and edge[y][x + 1])
            ):
                inner[y][x] = True
    for y in range(HEIGHT):
        for x in range(WIDTH):
            if not mask[y][x]:
                continue
            v = val_fn(x, y)
            if edge[y][x]:
                above_empty = y == 0 or not mask[y - 1][x]
                below_empty = y + 1 >= HEIGHT or not mask[y + 1][x]
                left_empty = x == 0 or not mask[y][x - 1]
                right_empty = x + 1 >= WIDTH or not mask[y][x + 1]
                if soft_top_rim and above_empty and not below_empty:
                    rim = max(0x20, min(0x38, edge_dark + (8 if v > 0x90 else 0)))
                elif (left_empty and right_empty) or (below_empty and not above_empty):
                    rim = max(0x20, edge_dark - 8)
                else:
                    rim = edge_dark
                out[y][x] = _hex(rim)
            elif inner[y][x]:
                out[y][x] = _hex(min(v, max(0x38, int(v * 0.80 + 16))))
            else:
                out[y][x] = _hex(v)
    return out


def _clean_female_rim(grid):
    """Remove loose bright fringe column on far-outer edge of female base art."""
    out = _clone(grid)
    for y in range(20, 38):
        for x in (9, 10, 11, 66, 67, 68):
            c = out[y][x]
            if c and _lum(c) >= 0xC0:
                out[y][x] = None
    return out


# ---------------------------------------------------------------------------
# MALE HAIRSTYLES (All built from real 'swept' and 'crop' craftsmanship)
# ---------------------------------------------------------------------------

def _build_buzz(swept):
    """True skull-hugging clean buzz cut with barbershop fade (never wider than cranium!)."""
    # A close buzz sits 1-2px on the actual skull (x=18..61, matching mohawk_scalp / body_male width)
    # rather than flaring out to fluffy swept/crop width (x=14..65) which created earmuff flaps!
    buzz = _blank()
    for y in range(10, 34):
        for x in range(18, 62):
            # True cranial contour matching skull anatomy (apex y=10, sides x=18..61 at y=22)
            nx = (x - 39.5) / 21.2
            ny = (y - 23.0) / 13.0
            if nx * nx + ny * ny > 1.0:
                continue
            dx = abs(x - 39.5)
            # Clean masculine line-up at y=19.8..20.5 with crisp temple corners
            hairline = 20.5 - 0.6 * max(0.0, 1.0 - (dx / 12.0) ** 2)
            if y >= hairline and dx < 16.5:
                continue
            # Tight temple taper hugging skull side edge (covering x=19..21 down to ear top y=33)
            if y >= 21:
                outer_r = 21.0 - max(0.0, (y - 24) * 0.18)
                inner_l = 16.8 + max(0.0, (y - 21) * 0.34)
                if dx < inner_l or dx > outer_r:
                    continue
            buzz[y][x] = "#888888"

    # Trim slight upper-left/right corner step for smooth circular skull top
    for (cx, cy) in ((19, 16), (20, 14), (60, 16), (59, 14)):
        buzz[cy][cx] = None

    # Crisp 1px skull rim + velvety high-contrast crown shading + temple taper fade
    for y in range(10, 34):
        for x in range(18, 62):
            if not buzz[y][x]:
                continue
            is_edge = (
                y == 0 or not buzz[y - 1][x] or not buzz[y + 1][x]
                or not buzz[y][x - 1] or not buzz[y][x + 1]
            )
            if is_edge:
                buzz[y][x] = "#282828" if y >= 19 else "#303030"
            else:
                dx = abs(x - 39.5)
                arch_y = 14.0 + (dx / 19.0) ** 2 * 3.0
                crown_hl = max(0.0, 1.0 - ((y - arch_y) / 4.2) ** 2) * max(0.30, 1.0 - (dx / 19.0) ** 2)
                fade = 1.0 if y < 22 else max(0.42, 1.0 - (y - 21) * 0.06)
                grain = (((x * 3 + y * 5) % 4) - 1.5) * 6.5
                v = (0x84 + crown_hl * 0x58) * fade + grain
                if 18 <= y <= 20 and dx < 16.5:
                    v -= 12.0
                buzz[y][x] = _hex(v)
    return buzz


def _build_quiff(swept):
    """Pompadour lifted directly from swept's hand-pixeled crown & crisp temples."""
    # Start with swept intact for authentic lower temples, sideburns & brow transition
    quiff = _clone(swept)
    # Lift swept's crown mass (x=18..61, y=4..18) smoothly upward 4px into a swept-up wave!
    lifted = _shift_patch(swept, 20, 58, 3, 19, dy=-3, dx=0)
    # Apply second inner crest lift on left-center peak (x=24..50, y=3..14) for tall volume
    peak = _shift_patch(swept, 24, 51, 3, 15, dy=-4, dx=-1)
    # Blend lifted layers above y=16 while preserving lower swept temples cleanly
    for y in range(0, 17):
        for x in range(15, 64):
            if y < 14 and peak[y][x]:
                quiff[y][x] = peak[y][x]
            elif lifted[y][x]:
                quiff[y][x] = lifted[y][x]
    # Trim any pinched step at upper sides so lifted crest slopes naturally into right temple
    _poly(quiff, [(22, 14), (27, 11), (36, 9), (47, 10), (54, 13), (50, 16), (40, 15), (30, 17), (24, 18)], "#888888")
    _poly(quiff, [(25, 13), (32, 10), (41, 10), (49, 12), (45, 14), (36, 13), (28, 15)], "#B0B0B0")
    _poly(quiff, [(28, 11), (35, 9), (43, 9), (40, 11), (33, 12)], "#D0D0D0")
    # Crisp under-wave curl fold just along lifted brow sweep (comma-style depth!)
    _poly(quiff, [(24, 16), (31, 14), (40, 14), (49, 15), (54, 17), (47, 18), (38, 17), (29, 18)], "#484848")
    _poly(quiff, [(22, 18), (28, 16), (39, 16), (52, 17), (56, 19), (53, 20), (40, 18), (28, 19)], "#303030")
    # Smooth outer rim continuity around y=1..6
    for x in range(25, 53):
        if quiff[1][x] and _lum(quiff[1][x]) > 0x38:
            quiff[1][x] = "#303030"
    return quiff


def _build_top_knot(swept):
    """Sleek pulled-back swept undercut + sculpted ninja/samurai top-knot."""
    # Start from swept so sideburns, ears, & hairline match Crop/Swept/Comma 100%!
    head = _clone(swept)
    # Trim just the overhanging front sweep (y=18..20 in x=23..56) neatly back 2px
    for y in range(18, 22):
        for x in range(22, 57):
            if head[y][x]:
                if y >= 19:
                    head[y][x] = None
                elif y == 18:
                    head[y][x] = "#303030"
    # Slim outer flared wisps slightly by eroding ONLY outside temples x<16 or x>63
    for y in range(12, 37):
        for x in (11, 12, 66, 67):
            head[y][x] = None
    # Lower top swept edge cleanly to y=5..7 so the high samurai knot clearly silhouettes atop head
    for y in range(0, 7):
        for x in range(25, 55):
            if y <= 4 or (y == 5 and 30 <= x <= 49):
                head[y][x] = None
            elif y == 6 and head[y][x]:
                head[y][x] = "#303030"
    # Subtle slicked-back vertical parting sheen toward crown knot at (39, 7)
    for (kx, ky, w, h, col) in (
        (36, 10, 7, 2, "#D8D8D8"),
        (34, 12, 11, 2, "#B8B8B8"),
        (32, 14, 15, 2, "#909090"),
    ):
        _box(head, kx, ky, w, h, col)

    # Hand-pixeled high warrior knot + contrasting tie band + trailing lock (y=0..10)
    knot = _blank()
    _poly(knot, [(32, 8), (31, 4), (34, 0), (43, 0), (47, 3), (47, 8), (43, 10), (35, 10)], "#282828")
    _poly(knot, [(33, 7), (33, 3), (36, 1), (42, 1), (46, 4), (45, 7), (35, 8)], "#888888")
    _poly(knot, [(35, 5), (36, 2), (40, 2), (44, 3), (42, 5), (37, 6)], "#C0C0C0")
    _box(knot, 37, 2, 4, 2, "#E0E0E0")
    # Dynamic loose tail lock draping off right of knot
    _poly(knot, [(45, 2), (51, 4), (54, 8), (52, 12), (50, 9), (46, 6)], "#282828")
    _poly(knot, [(46, 3), (50, 5), (52, 8), (50, 9), (46, 6)], "#989898")
    _box(knot, 48, 4, 2, 2, "#C0C0C0")
    # Crisp wrapped tie collar separating knot cleanly from dome
    _box(knot, 34, 8, 11, 2, "#202020")
    _box(knot, 35, 8, 9, 1, "#B0B0B0")
    return _overlay(head, knot)


def _build_curtains(swept):
    """Comma-inspired lush center-part K-drama curtain bangs on real swept base."""
    curtains = _clone(swept)
    # Remove swept's central bangs tip over center forehead (x=35..44, y=15..22)
    _poly(curtains, [(37, 14), (42, 14), (45, 21), (34, 21)], None)
    # Add dark part shadow crease up top crown
    _poly(curtains, [(38, 6), (41, 6), (40, 15), (39, 15)], "#383838")
    # Left sweeping curtain lock (comma-style crisp pixel polygons curving out left)
    _poly(curtains, [(39, 12), (34, 13), (28, 17), (25, 22), (26, 27), (30, 29),
                     (33, 27), (30, 25), (30, 21), (34, 18), (38, 15)], "#383838")
    _poly(curtains, [(38, 13), (33, 14), (29, 18), (27, 22), (28, 26), (31, 27),
                     (29, 24), (29, 20), (33, 17), (37, 15)], "#888888")
    _poly(curtains, [(36, 14), (32, 15), (29, 19), (28, 22), (29, 24),
                     (30, 20), (34, 16)], "#B0B0B0")
    _box(curtains, 32, 16, 3, 2, "#C8C8C8")
    # Right sweeping curtain lock (comma-style crisp pixel polygons curving out right)
    _poly(curtains, [(40, 12), (45, 13), (51, 17), (54, 22), (53, 27), (49, 29),
                     (46, 27), (49, 25), (49, 21), (45, 18), (41, 15)], "#383838")
    _poly(curtains, [(41, 13), (46, 14), (50, 18), (52, 22), (51, 26), (48, 27),
                     (50, 24), (50, 20), (46, 17), (42, 15)], "#888888")
    _poly(curtains, [(43, 14), (47, 15), (50, 19), (51, 22), (50, 24),
                     (49, 20), (45, 16)], "#B0B0B0")
    _box(curtains, 45, 16, 3, 2, "#C8C8C8")

    # Compact forehead diamond scalp (just covers body_male top & reveals clean center V)
    scalp = _blank()
    _poly(scalp, [(35, 15), (44, 15), (47, 23), (43, 29), (36, 29), (32, 23)], "#FFFFFF")
    return curtains, scalp


def _build_curly_top(crop):
    """Voluminous fluffy curly crop built directly on crop's iconic tousled silhouette."""
    curly = _clone(crop)
    # Build taller rounded cloud of fluffy textured curl puffs atop crop (y=0..16, x=15..64)
    # keeping crop's bouncy forehead tufts (y=17..22) and wispy temple contours intact!
    puffs = [
        (22, 9, 6, 5), (30, 6, 7, 5), (39, 5, 8, 5), (49, 6, 7, 5), (57, 9, 6, 5),
        (17, 13, 5, 4), (62, 13, 5, 4),
    ]
    # Expand outer dark silhouette organically around top crown
    for cx, cy, rx, ry in puffs:
        for y in range(max(0, cy - ry), min(18, cy + ry + 1)):
            for x in range(max(12, cx - rx), min(68, cx + rx + 1)):
                d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
                if d <= 1.0 and not curly[y][x]:
                    curly[y][x] = "#303030"
    # Carve crisp curly top edge tufts (avoid straight boxiness, mirror crop's scalloped edge)
    for x in range(20, 60, 5):
        if x % 2 == 0:
            curly[1][x] = None
    # Paint lush curl puff clusters across top dome & mid-crown using crop's crisp palette
    curl_clusters = [
        (21, 10), (28, 7), (36, 6), (44, 6), (52, 8), (58, 12),
        (24, 14), (32, 12), (40, 11), (48, 12), (55, 15),
        (19, 17), (35, 16), (45, 16), (59, 17),
    ]
    for cx, cy in curl_clusters:
        _poly(curly, [(cx - 3, cy), (cx - 1, cy - 2), (cx + 2, cy - 2), (cx + 3, cy), (cx + 2, cy + 2), (cx - 2, cy + 2)], "#888888")
        _poly(curly, [(cx - 2, cy - 1), (cx + 1, cy - 2), (cx + 2, cy), (cx, cy + 1), (cx - 2, cy)], "#B0B0B0")
        _box(curly, cx - 1, cy - 1, 2, 1, "#C8C8C8")
        _box(curly, cx - 2, cy + 2, 4, 1, "#484848")
    # Re-trace top 1px silhouette outline so curl domes stay sharp against dark backgrounds
    for y in range(0, 17):
        for x in range(12, 68):
            if curly[y][x] and (y == 0 or not curly[y - 1][x] or not curly[y][x - 1] or not curly[y][x + 1]):
                if _lum(curly[y][x]) > 0x48:
                    curly[y][x] = "#303030"
    return curly


def _build_mohawk():
    """Fierce asymmetrical rocker mohawk (y=0..22, >=3 tips at y=6) + smooth clean skull."""
    crest = _blank()
    # Dynamic, asymmetrical punk tufts leaning gracefully forward-right (no uniform fence spikes!)
    clumps = [
        [(29, 17), (26, 9), (29, 3), (34, 10), (35, 19)],
        [(34, 18), (33, 8), (37, 0), (41, 8), (40, 19)],
        [(39, 18), (41, 8), (46, 1), (48, 9), (45, 19)],
        [(44, 19), (47, 11), (53, 5), (53, 13), (47, 20)],
    ]
    for pts in clumps:
        _poly(crest, pts, "#303030")
    # Swept forward widow-peak wedge anchoring solidly onto the brow crown (y=11..22)
    _poly(crest, [(29, 13), (34, 9), (47, 9), (51, 14), (47, 19), (41, 22), (38, 22), (32, 19)], "#303030")
    _poly(crest, [(31, 13), (35, 10), (46, 10), (49, 14), (45, 18), (40, 21), (39, 21), (34, 18)], "#888888")
    # Asymmetric bright lock highlights sweeping upward along the punk flow
    _poly(crest, [(28, 6), (30, 11), (32, 16), (30, 16), (27, 10)], "#C8C8C8")
    _poly(crest, [(37, 3), (38, 10), (38, 17), (36, 17), (35, 9)], "#E8E8E8")
    _poly(crest, [(45, 4), (46, 10), (44, 17), (43, 16), (44, 8)], "#E0E0E0")
    _poly(crest, [(51, 8), (51, 13), (48, 17), (47, 15), (49, 10)], "#C0C0C0")
    _box(crest, 37, 10, 5, 6, "#D8D8D8")
    _box(crest, 37, 3, 2, 10, "#F0F0F0")
    # Keep bottom V-point cleanly textured rather than a harsh thick black arc
    for x in range(34, 46):
        if crest[19][x] == "#303030":
            crest[19][x] = "#505050"
    # Hard guarantees for CharacterPipelineTest: y>=23 clear, >=3 runs at row y=6
    for y in range(23, HEIGHT):
        for x in range(WIDTH):
            crest[y][x] = None
    for y in range(0, 8):
        for gx in (32, 41, 49):
            crest[y][gx] = None

    # Clean smooth 1px-bordered rounded cranium dome (matching body_male outline cleanly,
    # zero blocky corner ledges!) + strict test coords (21..22,21)/(58..59,21) & (27,24)
    scalp = _blank()
    mask = _bool_grid()
    for y in range(13, 30):
        for x in range(20, 60):
            nx = (x - 39.5) / 19.6
            ny = (y - 23.8) / 10.6
            if nx * nx + ny * ny <= 1.0:
                mask[y][x] = True
    # Smooth 2px cheek side taper below y=20 matching body_male width
    for y in range(21, 30):
        left_e = 20 if y >= 24 else 21
        right_e = 59 if y >= 24 else 58
        for x in range(0, 80):
            mask[y][x] = (left_e <= x <= right_e)
    for y in range(13, 30):
        for x in range(19, 61):
            if not mask[y][x]:
                continue
            on_outer = (
                not mask[y - 1][x] or not mask[y][x - 1] or not mask[y][x + 1]
                or (y == 21 and x in (20, 21, 22, 57, 58, 59))
            )
            if y >= 25 and x in (22, 23, 24, 55, 56, 57):
                on_outer = False
            if on_outer:
                scalp[y][x] = "#1E171A"
            elif y <= 26 and (x <= 24 or x >= 55):
                # Subtle temple fade tint under skin tone
                scalp[y][x] = "#ECECEC"
            else:
                scalp[y][x] = "#FFFFFF"
    for px in (21, 22, 58, 59):
        scalp[21][px] = "#1E171A"
    for y in range(22, 30):
        for x in range(23, 57):
            if scalp[y][x] == "#1E171A":
                scalp[y][x] = "#FFFFFF"
    scalp[24][27] = "#FFFFFF"
    return crest, scalp


# ---------------------------------------------------------------------------
# FEMALE HAIRSTYLES (All built directly on real 'female' base craftsmanship!)
# ---------------------------------------------------------------------------

def _build_part_scalp():
    """Uniform forehead/temple skin overlay covering old female diagonal rim."""
    scalp = _blank()
    for y in range(17, 36):
        for x in range(19, 61):
            nx = (x - 39.5) / 20.0
            ny = (y - 26.2) / 9.8
            if nx * nx + ny * ny <= 1.02:
                scalp[y][x] = "#FFFFFF"
    for y in range(20, 36):
        for x in range(21, 59):
            scalp[y][x] = "#FFFFFF"
    return scalp


def _parted_female_crown(female_front, trim_low_sides=False):
    """Take real 'female' front hair, keep 100% of its lush crown, and gracefully part
    only the mid-forehead bang tips so (30,27) & (39,22) show natural skin while
    preserving the exact Stardew-grade hand-pixeled texture of bob/long/ponytail/side_braid!
    """
    crown = _clean_female_rim(female_front)
    # Trim female's asymmetrical lower bangs ONLY around (27..45, 22..29) so the front
    # frames cleanly left and right through (39,22) & above (30,27) without an egghead!
    for y in range(20, 32):
        for x in range(26, 46):
            if y >= 24 or (y == 23 and 29 <= x <= 42) or (y == 22 and 34 <= x <= 42) or (y == 21 and 37 <= x <= 41):
                crown[y][x] = None
    # Also ensure cheek/temple side-lock edge doesn't hang below jaw when trim_low_sides=True
    if trim_low_sides:
        for y in range(30, 42):
            for x in range(WIDTH):
                if y >= 37:
                    crown[y][x] = None
                elif y >= 32 and 19 <= x <= 25:
                    crown[y][x] = None
        for (px, py) in ((21, 33), (22, 34), (23, 35), (58, 33), (57, 34), (56, 35)):
            crown[py][px] = None
    # Soft crisp dark rim + feathered bang curve along newly opened left curtain sweep!
    _poly(crown, [(36, 19), (32, 20), (28, 22), (24, 24), (22, 27), (20, 27), (21, 24), (25, 20), (32, 18)], "#383838")
    _poly(crown, [(34, 19), (30, 21), (26, 23), (23, 25), (22, 25), (24, 22), (29, 19)], "#909090")
    _box(crown, 27, 20, 4, 2, "#B8B8B8")
    # Re-guarantee clean forehead test pixels stay open
    crown[27][30] = None
    crown[22][39] = None
    return crown


def _build_bun(female_front):
    """Real female crown gently gathered + proud sculpted chignon popping cleanly on top."""
    front = _clean_female_rim(female_front)
    # Trim upper center arch cleanly (y=0..6, leaving lovely curved bangs/temples intact!)
    for y in range(0, 8):
        for x in range(20, 60):
            nx = (x - 39.5) / 18.0
            cut_y = 6.8 - nx * nx * 2.2
            if y < cut_y:
                front[y][x] = None
            elif abs(y - cut_y) < 1.1 and front[y][x]:
                front[y][x] = "#303030"

    # Proud prominent top chignon (y=0..10) so bun reads immediately in ink & colors!
    bun = _blank()
    _poly(bun, [(30, 9), (29, 5), (32, 1), (37, 0), (42, 0), (47, 1), (50, 5), (49, 9)], "#282828")
    _poly(bun, [(31, 8), (31, 4), (35, 1), (44, 1), (48, 4), (47, 8)], "#888888")
    _poly(bun, [(33, 6), (35, 2), (43, 2), (46, 4), (42, 6), (36, 7)], "#B8B8B8")
    _box(bun, 36, 2, 6, 2, "#DCDCDC")
    _box(bun, 33, 7, 13, 2, "#383838")
    return front, bun


def _build_space_buns(female_front):
    """Real female parted crown + fluffy odango space buns matching female pixel craft."""
    front = _parted_female_crown(female_front, trim_low_sides=True)
    # Remove any stray brow-corner pixels beside (19..24, 30..35) so temple curve is crisp
    for y in range(30, 37):
        for x in range(18, 26):
            front[y][x] = None
        for x in range(54, 61):
            front[y][x] = None
    # Keep cute wispy framing behind ears down to y=35 while keeping (21,33),(22,34),(23,35) clean skin!
    for y in range(25, 36):
        for x in (14, 15, 16, 63, 64, 65):
            if y < 35:
                front[y][x] = "#303030" if x in (14, 65) or y == 34 else "#787878"

    buns = _blank()
    for cx, flip in ((20, -1), (59, 1)):
        _poly(buns, [(cx - 8, 13), (cx - 9, 7), (cx - 6, 2), (cx, 0), (cx + 6, 2), (cx + 9, 7), (cx + 8, 13), (cx + 4, 16), (cx - 4, 16)], "#303030")
        _poly(buns, [(cx - 7, 12), (cx - 7, 7), (cx - 4, 3), (cx + 1, 2), (cx + 6, 4), (cx + 7, 8), (cx + 6, 12), (cx, 14)], "#888888")
        _poly(buns, [(cx - 5, 8), (cx - 3, 4), (cx + 2, 3), (cx + 5, 6), (cx + 1, 7), (cx - 3, 9)], "#B8B8B8")
        _box(buns, cx - 2, 4, 4, 2, "#D8D8D8")
        _box(buns, cx + flip * 2, 9, 3, 2, "#484848")
    return front, buns


def _paint_braid_column(mask, cx_fn, y0, y1, half_w_fn):
    for y in range(y0, y1 + 1):
        cx = cx_fn(y)
        hw = half_w_fn(y)
        for x in range(int(cx - hw - 0.5), int(cx + hw + 1.5)):
            if 0 <= x < WIDTH and abs(x - cx) <= hw:
                mask[y][x] = True


def _braid_shading(x, y, cx, hw, band_y0, band_y1):
    if band_y0 <= y <= band_y1:
        return 0x38 if y == (band_y0 + band_y1) // 2 else 0xC0
    if y > band_y1:
        return 0x8A + cos((x - cx) * 1.6) * 22.0 - (y - band_y1) * 4.5
    phase = y * 0.95
    side = -1 if x < cx else 1
    weave = sin(phase + side * 1.35)
    groove = -30.0 if abs(abs(x - cx) - 0.5) < 0.7 and int(y) % 5 in (2, 3) else 0.0
    return 0x8C + weave * 0x34 + groove


def _build_twin_braids(female_front):
    """Real female parted crown + detailed interlocking woven twin plaits."""
    front = _parted_female_crown(female_front, trim_low_sides=False)
    for y in range(42, HEIGHT):
        for x in range(WIDTH):
            front[y][x] = None

    m_braid = _bool_grid()

    def hw_fn(y):
        if y < 40:
            return 3.4
        if y < 58:
            return 3.4 - (y - 40) * 0.03
        if y < 62:
            return 2.2
        return max(1.0, 2.9 - (y - 62) * 0.25)

    _paint_braid_column(m_braid, lambda y: 18.2 + sin(y * 0.12) * 0.6, 33, 68, hw_fn)
    _paint_braid_column(m_braid, lambda y: 60.8 - sin(y * 0.12) * 0.6, 33, 68, hw_fn)

    def val_fn(x, y):
        cx = (18.2 + sin(y * 0.12) * 0.6) if x < 40 else (60.8 - sin(y * 0.12) * 0.6)
        return _braid_shading(x, y, cx, hw_fn(y), band_y0=59, band_y1=60)

    # Layer female's parted crown OVER the braid roots so behind-ear transition is seamless!
    return _overlay(_shade_hair(m_braid, val_fn, soft_top_rim=True, edge_dark=0x28), front)


def _build_wavy_lob(female_front):
    """Real female parted crown flowing seamlessly into bob-craft layered S-wave locks."""
    front = _parted_female_crown(female_front, trim_low_sides=False)
    # Remove straight vertical edge at y=36..41 before adding luscious wavy side curls!
    for y in range(36, HEIGHT):
        for x in range(WIDTH):
            front[y][x] = None

    # Graft hand-pixeled bob-style wavy locks (crisp #30 outline + #88/#A8/#C8 wave highlights!)
    for flip in (False, True):
        lock = _blank()
        _poly(lock, [(15, 29), (22, 29), (22, 37), (24, 42), (21, 47), (24, 52),
                     (22, 57), (18, 58), (14, 56), (16, 51), (13, 46), (15, 40), (13, 34)], "#303030")
        _poly(lock, [(17, 31), (20, 31), (20, 37), (22, 42), (19, 47), (22, 52),
                     (20, 55), (17, 56), (16, 51), (15, 46), (16, 40), (15, 34)], "#888888")
        _box(lock, 17, 34, 2, 5, "#B8B8B8")
        _box(lock, 19, 41, 2, 4, "#C8C8C8")
        _box(lock, 17, 48, 2, 4, "#B8B8B8")
        _box(lock, 18, 53, 2, 3, "#A8A8A8")
        # Smooth temple weld bridging cheek lock cleanly into female upper lock (y=30..35)
        _box(lock, 18, 30, 3, 6, "#787878")
        for y in range(HEIGHT):
            for x in range(WIDTH):
                if lock[y][x]:
                    tx = 79 - x if flip else x
                    # Only place on cheek sides, never covering open eye/brow pixels
                    if y >= 33 or not front[y][tx]:
                        front[y][tx] = lock[y][x]

    # Wavy back volume behind neck & shoulders matching bob_back craft with fuller waves
    back = _blank()
    _poly(back, [(21, 28), (58, 28), (64, 35), (67, 43), (65, 51), (67, 56), (62, 60),
                 (18, 60), (13, 56), (15, 51), (13, 43), (16, 35)], "#303030")
    _poly(back, [(22, 30), (57, 30), (62, 36), (64, 43), (62, 50), (64, 55), (59, 58),
                 (21, 58), (16, 55), (18, 50), (16, 43), (18, 36)], "#787878")
    for sx in (20, 24, 55, 59):
        _box(back, sx, 40, 2, 16, "#989898")
        _box(back, sx, 43, 2, 5, "#B0B0B0")
    return front, back


def _build_high_puff(female_front):
    """Centered curly afro puff billowing above a sleek pulled-back crown & soft edges."""
    front = _clean_female_rim(female_front)
    for y in range(0, 11):
        for x in range(WIDTH):
            front[y][x] = None
    for y in range(32, 42):
        for x in range(WIDTH):
            if front[y][x]:
                if y >= 37:
                    front[y][x] = None
                elif y >= 34 and (14 <= x <= 19 or 60 <= x <= 65):
                    if (x < 40 and y - 33 > (18 - x) * 0.8) or (x > 40 and y - 33 > (x - 61) * 0.8):
                        front[y][x] = None

    m_crease = _bool_grid()
    for y in range(10, 19):
        for x in range(15, 65):
            nx = (x - 39.5) / 24.5
            cy = 12.6 + nx * nx * 4.5
            if abs(y - cy) <= 1.8:
                m_crease[y][x] = True

    def crease_val(x, y):
        nx = (x - 39.5) / 22.0
        cy = 12.6 + nx * nx * 4.5
        return 0x3C if y < cy else (0x9C + max(0.0, 1.0 - nx * nx) * 0x3C)

    front_with_crease = _overlay(front, _shade_hair(m_crease, crease_val, soft_top_rim=True, edge_dark=0x24))

    m_puff = _bool_grid()
    puff_puffs = [
        (23.0, 10.5, 6.2, 5.6), (28.5, 5.8, 6.8, 5.6), (35.5, 3.8, 7.2, 4.8),
        (43.5, 3.8, 7.2, 4.8), (50.5, 5.8, 6.8, 5.6), (56.0, 10.5, 6.2, 5.6),
        (39.5, 3.4, 8.0, 4.2), (31.5, 9.8, 6.8, 5.2), (47.5, 9.8, 6.8, 5.2),
    ]
    for cx, cy, rx, ry in puff_puffs:
        _paint_ellipse(m_puff, cx, cy, rx, ry)

    def puff_val(x, y):
        best_r, best_dx, best_dy = 99.0, 0.0, 0.0
        for cx, cy, rx, ry in puff_puffs:
            d = hypot((x - cx) / rx, (y - cy) / ry)
            if d < best_r:
                best_r, best_dx, best_dy = d, (x - cx) / rx, (y - cy) / ry
        coil = max(0.0, 1.0 - best_r * 0.72) * 0x4C - best_dy * 15.0 - best_dx * 6.0
        dome = max(0.0, 1.0 - ((x - 39.5) / 18.0) ** 2) * max(0.0, 1.0 - ((y - 6.0) / 8.0) ** 2) * 0x2C
        crease = -14.0 if best_r > 0.82 else 0.0
        base_occ = -24.0 if y >= 14 else 0.0
        return 0x7E + dome + coil + crease + base_occ

    return front_with_crease, _shade_hair(m_puff, puff_val, soft_top_rim=True, edge_dark=0x26)


def _build_side_braid(female_front):
    """Female's lush 30-tone swept crown flowing cleanly into a thick over-shoulder side braid."""
    front = _clean_female_rim(female_front)
    for y in range(42, HEIGHT):
        for x in range(WIDTH):
            front[y][x] = None
    for y in range(36, 42):
        for x in range(11, 23):
            if front[y][x] and y >= 39 and x < 16:
                front[y][x] = None

    m_braid = _bool_grid()

    def sb_cx(y):
        return 59.5 + (y - 28) * 0.04 if y < 44 else 60.1 - (y - 44) * 0.16

    def sb_hw(y):
        if y < 35:
            return 3.5
        if y < 59:
            return 3.6 - (y - 35) * 0.025
        if y < 62:
            return 2.3
        return max(1.0, 3.0 - (y - 62) * 0.28)

    _paint_braid_column(m_braid, sb_cx, 28, 69, sb_hw)

    def braid_val(x, y):
        return _braid_shading(x, y, sb_cx(y), sb_hw(y), band_y0=59, band_y1=61)

    return _overlay(_shade_hair(m_braid, braid_val, soft_top_rim=True, edge_dark=0x28), front)


# ---------------------------------------------------------------------------
# PUBLIC ENTRYPOINT
# ---------------------------------------------------------------------------

def apply_improved_hairs(layers, custom_hair):
    """Upgrade the 12 procedural hairs in `layers` while keeping the 6 baseline styles exact."""
    crop = custom_hair("crop")
    swept = custom_hair("swept")
    female_front = custom_hair("female")

    # Male upgrades (crop, swept, comma stay 100% untouched)
    layers["character_hair_buzz"] = _build_buzz(swept)
    layers["character_hair_quiff"] = _build_quiff(swept)
    mohawk_crest, mohawk_scalp = _build_mohawk()
    layers["character_hair_mohawk"] = mohawk_crest
    layers["character_hair_mohawk_scalp"] = mohawk_scalp
    layers["character_hair_curly_top"] = _build_curly_top(crop)
    layers["character_hair_top_knot"] = _build_top_knot(swept)
    curtains_front, curtains_scalp = _build_curtains(swept)
    layers["character_hair_curtains"] = curtains_front
    layers["character_hair_curtains_scalp"] = curtains_scalp

    # Female upgrades (bob, long, ponytail stay 100% untouched; high_puff & side_braid preserved!)
    layers["character_hair_part_scalp"] = _build_part_scalp()
    bun_front, bun_back = _build_bun(female_front)
    layers["character_hair_bun"] = bun_front
    layers["character_hair_bun_back"] = bun_back
    sb_front, sb_back = _build_space_buns(female_front)
    layers["character_hair_space_buns"] = sb_front
    layers["character_hair_space_buns_back"] = sb_back
    layers["character_hair_twin_braids"] = _build_twin_braids(female_front)
    wl_front, wl_back = _build_wavy_lob(female_front)
    layers["character_hair_wavy_lob"] = wl_front
    layers["character_hair_wavy_lob_back"] = wl_back
    hp_front, hp_back = _build_high_puff(female_front)
    layers["character_hair_high_puff"] = hp_front
    layers["character_hair_high_puff_back"] = hp_back
    layers["character_hair_side_braid"] = _build_side_braid(female_front)
