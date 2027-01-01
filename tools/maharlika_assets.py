"""Original Maharlika (Warriors of the Islands) pixel-art clothing & regalia.

Extends TAMO's native 80x112 XML layer generator with six culturally researched
Filipino warrior sets (distinct Male & Female tailoring, toggleable open-face
headgear, and regional back gear) plus nine mix-and-match pieces across Headwear,
Shoes, Back pieces, and Auras.
"""


def add_maharlika_layers(blank, rect, poly, star, save):
    ink = '#1C161A'
    gold = '#D9A74A'
    gold_hi = '#F3D687'
    gold_dk = '#8C6226'
    cream = '#EFE6D5'
    cream_sh = '#C6B79F'

    sets = {
        'visayanpintado': {
            'pri': '#B83338', 'pri_dk': '#7A1E24', 'pri_hi': '#E35B5B',
            'sec': '#2B3F56', 'sec_lt': '#4D6B8A', 'sec_dk': '#1B2738',
            'tri': '#C98A42', 'acc': '#DFC496', 'tat': '#2A394A',
        },
        'highlandkalasag': {
            'pri': '#A62328', 'pri_dk': '#681519', 'pri_hi': '#D9433E',
            'sec': '#232026', 'sec_lt': '#46404A', 'sec_dk': '#141216',
            'tri': '#DF9E36', 'acc': '#EFE3CF', 'tat': '#8C5B32',
        },
        'tagalogmaginoo': {
            'pri': '#9E1F2A', 'pri_dk': '#63121B', 'pri_hi': '#D13B47',
            'sec': '#27314A', 'sec_lt': '#47567B', 'sec_dk': '#181E30',
            'tri': '#E3BA58', 'acc': '#F1E6D2', 'tat': '#B3433B',
        },
        'lanaolangkit': {
            'pri': '#A81C3E', 'pri_dk': '#630E24', 'pri_hi': '#D63D62',
            'sec': '#361B4D', 'sec_lt': '#613485', 'sec_dk': '#1F112E',
            'tri': '#208A73', 'acc': '#E8BF5B', 'tat': '#48D4B2',
        },
        'tbolidreamweaver': {
            'pri': '#1E1719', 'pri_dk': '#120D0F', 'pri_hi': '#413236',
            'sec': '#9E2D29', 'sec_lt': '#CC4840', 'sec_dk': '#631917',
            'tri': '#ECE0CA', 'acc': '#D5A248', 'tat': '#4E9A8B',
        },
        'lakanbukangliwayway': {
            'pri': '#1C1B24', 'pri_dk': '#100F15', 'pri_hi': '#3C3A4C',
            'sec': '#B51D27', 'sec_lt': '#DF3841', 'sec_dk': '#6B0F17',
            'tri': '#E4B852', 'acc': '#F9E6A2', 'tat': '#6D5422',
        },
    }

    def draw_sandals(g, leather_col, cord_col, calf_wrap=False):
        # Strapped abaca/leather sandals grounded cleanly at y = 109..110 (matching character_shoes)
        for side in (0, 1):
            x0 = 26 if side == 0 else 43
            if calf_wrap:
                # Criss-cross rattan & leather shin thongs (leaves skin visible between straps)
                for off_x, yy in ((2, 98), (7, 98), (4, 99), (6, 100), (2, 101), (7, 101)):
                    rect(g, x0 + off_x, yy, 2, 1, cord_col)
                rect(g, x0 + 1, 97, 9, 1, leather_col)
                rect(g, x0 + 1, 102, 9, 1, leather_col)
            # Leather sole & toe-post anchored tightly onto lower foot (y=105..110)
            rect(g, x0, 105, 11, 6, ink)
            rect(g, x0 + 1, 106, 9, 3, leather_col)
            rect(g, x0 + 2, 106, 7, 1, cord_col)
            rect(g, x0 + 4, 104, 3, 2, cord_col)
            rect(g, x0 + 1, 109, 9, 1, '#5A3A22')

    def draw_trousers(g, base_col, hi_col, sh_col, trim_col, trim2_col, tight=False, hem_y=105):
        for side in (0, 1):
            x = (27 if side == 0 else (44 if tight else 43))
            w = 10 if tight else 11
            rect(g, x - 1, 84, w + 2, hem_y - 83, ink)
            rect(g, x, 85, w, hem_y - 85, sh_col)
            rect(g, x + 1, 85, w - 3, hem_y - 86, base_col)
            rect(g, x + 2, 86, 1 if tight else 2, hem_y - 88, hi_col)
            if trim_col:
                rect(g, x, hem_y - 3, w, 2, trim_col)
            if trim2_col:
                rect(g, x + 1, hem_y - 1, w - 2, 1, trim2_col)

    def draw_waist_sash(g, sash_col, hi_col, trim_col, belt_y=80, female=False):
        bx = 27 if female else 26
        bw = 27 if female else 29
        rect(g, bx - 1, belt_y - 1, bw + 2, 6, ink)
        rect(g, bx, belt_y, bw, 4, sash_col)
        rect(g, bx + 1, belt_y, bw - 2, 1, hi_col)
        rect(g, bx + 2, belt_y + 2, bw - 4, 1, trim_col)
        rect(g, 37, belt_y - 1, 7, 6, ink)
        rect(g, 38, belt_y, 5, 4, gold)
        rect(g, 39, belt_y + 1, 3, 2, trim_col)

    def draw_female_tapis(g, base_col, sh_col, hi_col, border_col, border2_col, split_y=95, bottom_y=102):
        # Asymmetric overlapping tapis/malong wrap skirt: keeps clean interior fold down to mid-shin
        # and splits strictly at x=40 below y=95 so Walk/Run legs never stretch across center.
        poly(g, [(26, 82), (55, 82), (57, split_y), (55, bottom_y), (42, bottom_y + 1),
                 (41, split_y), (39, split_y), (38, bottom_y + 1), (26, bottom_y), (24, split_y)], ink)
        poly(g, [(28, 83), (53, 83), (55, split_y), (53, bottom_y - 1), (42, bottom_y),
                 (41, split_y), (39, split_y), (38, bottom_y), (27, bottom_y - 1), (26, split_y)], base_col)
        poly(g, [(28, 84), (34, 84), (33, bottom_y - 2), (27, bottom_y - 2)], hi_col)
        poly(g, [(48, 84), (53, 84), (54, bottom_y - 2), (49, bottom_y - 2)], sh_col)
        # Diagonal overlapping wrap crease crossing above split_y
        poly(g, [(28, 84), (31, 84), (42, split_y - 1), (40, split_y)], ink)
        poly(g, [(29, 84), (32, 84), (42, split_y - 2), (40, split_y - 1)], border2_col)
        for sx, sw in ((27, 10), (44, 9)):
            rect(g, sx, bottom_y - 3, sw, 2, border_col)
            rect(g, sx + 1, bottom_y - 1, sw - 2, 1, border2_col)
        for yy in range(split_y, 112):
            g[yy][40] = None

    def draw_cuffs(g, c1, c2, y=82, h=4, on_female=False):
        for x in ((18, 56) if on_female else (17, 57)):
            rect(g, x, y - 1, 6, h + 2, ink)
            rect(g, x + 1, y, 4, h, c1)
            rect(g, x + 1, y + 1, 4, 1, c2)

    def draw_long_sleeves(g, col, sh, rim, cuff, female=False):
        for side in (0, 1):
            x = (18 if female else 17) if side == 0 else 56
            w = 7 if female else 8
            rect(g, x - 1, 60, w + 2, 24, ink)
            rect(g, x, 61, w, 22, col if side == 0 else sh)
            rect(g, x + (1 if side == 0 else w - 2), 62, 1, 18, rim)
            rect(g, x, 80, w, 3, cuff)
            # Crisp inner sleeve seam separating torso from arm
            seam_x = (x + w) if side == 0 else (x - 1)
            rect(g, seam_x, 65, 1, 17, ink)

    # =========================================================================
    # 1. VISAYAN PINTADO (Everyday / Tier 1)
    # =========================================================================
    p = sets['visayanpintado']
    # Male: Open-chest scarlet badu vest + sculpted batok shoulder/torso tattoos + plaid patadyong wrap
    g = blank()
    for bx in (19, 57):
        for yy in (69, 73, 77):
            rect(g, bx, yy, 5, 2, p['tat'])
    poly(g, [(24, 58), (34, 58), (35, 79), (25, 79)], ink)
    poly(g, [(47, 58), (57, 58), (56, 79), (46, 79)], ink)
    poly(g, [(25, 59), (33, 59), (34, 78), (26, 78)], p['pri'])
    poly(g, [(48, 59), (56, 59), (55, 78), (47, 78)], p['pri_dk'])
    rect(g, 27, 60, 2, 17, p['pri_hi'])
    rect(g, 52, 60, 2, 17, p['pri'])
    for yy in (62, 68, 74):
        poly(g, [(40, yy), (43, yy + 2), (40, yy + 4), (37, yy + 2)], p['tat'])
    draw_cuffs(g, gold, gold_hi, y=82, h=3)
    draw_trousers(g, p['sec'], p['sec_lt'], p['sec_dk'], p['pri'], gold, tight=True, hem_y=96)
    for x in (29, 34, 46, 51):
        rect(g, x, 85, 1, 9, p['pri'])
    poly(g, [(36, 83), (45, 83), (45, 97), (41, 99), (36, 97)], ink)
    poly(g, [(37, 84), (44, 84), (44, 96), (41, 97), (37, 96)], p['pri'])
    rect(g, 39, 85, 3, 10, gold)
    draw_waist_sash(g, p['tri'], gold_hi, p['pri'])
    draw_sandals(g, '#70492B', '#C2985A', calf_wrap=True)
    save('cos_costume_visayanpintado_male', g)

    # Female: Flared cream piña kimona blouse (symmetric angled drape sleeves) + indigo/scarlet patadyong tapis
    g = blank()
    for side in (0, 1):
        if side == 0:
            poly(g, [(17, 63), (26, 59), (28, 74), (17, 74)], ink)
            poly(g, [(18, 64), (26, 60), (27, 72), (18, 72)], cream)
            rect(g, 18, 72, 8, 1, gold_dk)
        else:
            poly(g, [(53, 59), (63, 63), (63, 74), (53, 74)], ink)
            poly(g, [(54, 60), (62, 64), (62, 72), (54, 72)], cream_sh)
            rect(g, 55, 72, 7, 1, gold_dk)
    poly(g, [(27, 58), (36, 58), (40, 62), (45, 58), (54, 58), (54, 81), (27, 81)], ink)
    poly(g, [(28, 59), (35, 59), (40, 64), (46, 59), (53, 59), (53, 80), (28, 80)], cream)
    poly(g, [(42, 64), (52, 60), (52, 79), (42, 79)], cream_sh)
    rect(g, 26, 65, 1, 14, ink); rect(g, 54, 65, 1, 14, ink)
    rect(g, 36, 68, 9, 1, gold); rect(g, 38, 66, 5, 1, p['pri'])
    draw_cuffs(g, p['tri'], gold, y=82, h=3, on_female=True)
    draw_female_tapis(g, p['sec'], p['sec_dk'], p['sec_lt'], p['pri'], gold, split_y=95, bottom_y=101)
    for yy in (87, 92):
        rect(g, 28, yy, 25, 1, p['pri'])
    for xx in (31, 36, 45, 50):
        rect(g, xx, 85, 1, 13, p['acc'])
    draw_waist_sash(g, p['pri'], p['pri_hi'], gold, belt_y=80, female=True)
    draw_sandals(g, '#70492B', '#C2985A', calf_wrap=False)
    save('cos_costume_visayanpintado_female', g)

    # =========================================================================
    # 2. HIGHLAND KALASAG (Rare / Tier 2 - Cordillera)
    # =========================================================================
    p = sets['highlandkalasag']
    # Male: Mountain woven alampay shoulder sash + boar-tusk necklace + striped bahag flap & woven leggings
    g = blank()
    poly(g, [(26, 58), (55, 58), (55, 82), (26, 82)], ink)
    rect(g, 27, 59, 27, 22, p['sec'])
    rect(g, 28, 60, 10, 19, p['sec_lt'])
    poly(g, [(25, 58), (33, 58), (55, 79), (55, 82), (46, 82), (25, 62)], ink)
    poly(g, [(26, 59), (32, 59), (54, 80), (47, 80), (26, 61)], p['pri'])
    for d in range(18):
        if d % 3 == 0:
            rect(g, 27 + d, 60 + d, 2, 2, p['tri'])
    poly(g, [(34, 60), (40, 64), (47, 60), (46, 66), (40, 68), (35, 66)], p['acc'])
    rect(g, 39, 65, 3, 2, p['tri'])
    for bx in (18, 57):
        rect(g, bx, 65, 6, 4, ink); rect(g, bx + 1, 66, 4, 2, p['acc'])
    draw_cuffs(g, p['pri'], p['tri'], y=82, h=4)
    draw_trousers(g, p['sec_lt'], p['sec_lt'], p['sec'], p['pri'], p['tri'], tight=True, hem_y=103)
    poly(g, [(35, 83), (46, 83), (45, 99), (41, 101), (36, 99)], ink)
    poly(g, [(36, 84), (45, 84), (44, 98), (41, 99), (37, 98)], p['pri'])
    for y in (88, 92, 96):
        rect(g, 37, y, 7, 1, p['tri'])
    rect(g, 40, 85, 1, 12, p['acc'])
    draw_waist_sash(g, p['pri_dk'], p['pri'], p['tri'])
    draw_sandals(g, '#6D4325', '#C28D49', calf_wrap=True)
    save('cos_costume_highlandkalasag_male', g)

    # Female: Cropped Cordillera lambong bodice + bongol bead collar + banded horizontal kain/tapis
    g = blank()
    poly(g, [(28, 58), (53, 58), (53, 81), (28, 81)], ink)
    rect(g, 29, 59, 23, 21, p['sec'])
    rect(g, 30, 68, 21, 5, p['pri'])
    for x in range(30, 51, 4):
        rect(g, x, 69, 2, 2, p['tri'])
        rect(g, x + 2, 71, 2, 1, p['acc'])
    rect(g, 33, 59, 15, 2, p['acc'])
    rect(g, 35, 61, 11, 2, p['pri'])
    rect(g, 37, 63, 7, 2, p['tri'])
    for bx in (18, 57):
        rect(g, bx, 69, 6, 3, ink); rect(g, bx + 1, 70, 4, 1, p['tri'])
    draw_cuffs(g, gold, p['tri'], y=80, h=4, on_female=True)
    draw_female_tapis(g, p['sec'], p['sec_dk'], p['sec_lt'], p['pri'], p['tri'], split_y=95, bottom_y=102)
    for y in (87, 91, 95):
        if y < 95:
            rect(g, 27, y, 27, 2, p['pri'] if y != 91 else p['acc'])
        else:
            rect(g, 27, y, 12, 2, p['pri']); rect(g, 42, y, 12, 2, p['pri'])
    rect(g, 28, 89, 25, 1, p['tri'])
    draw_waist_sash(g, p['pri'], p['pri_hi'], p['tri'], belt_y=80, female=True)
    draw_sandals(g, '#6D4325', '#C28D49', calf_wrap=False)
    save('cos_costume_highlandkalasag_female', g)

    # =========================================================================
    # 3. TAGALOG MAGINOO (Rare / Tier 3 - Luzon Boxer Codex)
    # =========================================================================
    p = sets['tagalogmaginoo']
    g = blank()
    draw_long_sleeves(g, p['pri'], p['pri_dk'], p['pri_hi'], gold, female=False)
    poly(g, [(26, 58), (55, 58), (55, 83), (26, 83)], ink)
    rect(g, 27, 59, 27, 23, p['pri'])
    rect(g, 28, 60, 11, 21, p['pri_hi'])
    rect(g, 44, 60, 9, 21, p['pri_dk'])
    rect(g, 33, 57, 15, 3, gold)
    rect(g, 39, 59, 3, 21, gold_dk)
    for y in (62, 67, 72, 77):
        rect(g, 40, y, 1, 2, p['acc'])
    poly(g, [(47, 58), (55, 58), (33, 81), (26, 81)], ink)
    poly(g, [(48, 59), (54, 59), (33, 80), (28, 80)], p['tri'])
    rect(g, 43, 64, 5, 2, p['acc']); rect(g, 36, 71, 5, 2, p['acc'])
    draw_trousers(g, p['sec'], p['sec_lt'], p['sec_dk'], gold, p['pri'], tight=False, hem_y=106)
    draw_waist_sash(g, p['sec_dk'], p['tri'], gold_hi)
    draw_sandals(g, '#523228', gold, calf_wrap=False)
    save('cos_costume_tagalogmaginoo_male', g)

    # Female: Ivory bell-sleeved baro jacket over indigo bodice + layered crimson tapis wrap
    g = blank()
    draw_long_sleeves(g, p['acc'], cream_sh, '#FFFFFF', gold, female=True)
    for x in (16, 56):
        rect(g, x, 79, 8, 5, ink); rect(g, x + 1, 80, 6, 3, cream); rect(g, x + 1, 82, 6, 1, gold)
    poly(g, [(28, 58), (53, 58), (53, 81), (28, 81)], ink)
    rect(g, 29, 59, 23, 21, p['sec'])
    poly(g, [(29, 59), (36, 59), (38, 79), (29, 79)], p['acc'])
    poly(g, [(45, 59), (52, 59), (52, 79), (43, 79)], cream_sh)
    rect(g, 35, 59, 11, 2, gold)
    star(g, 40, 63, p['tri'])
    draw_female_tapis(g, p['pri'], p['pri_dk'], p['pri_hi'], gold, p['acc'], split_y=95, bottom_y=103)
    for x, y in ((30, 88), (47, 88), (31, 95), (48, 95)):
        star(g, x, y, gold)
    draw_waist_sash(g, p['sec_dk'], gold, p['pri'], belt_y=80, female=True)
    draw_sandals(g, '#5B392C', gold, calf_wrap=False)
    save('cos_costume_tagalogmaginoo_female', g)

    # =========================================================================
    # 4. LANAO LANGKIT (Epic / Tier 4 - Maranao Warrior Heritage)
    # =========================================================================
    p = sets['lanaolangkit']
    g = blank()
    draw_long_sleeves(g, p['sec'], p['sec_dk'], p['sec_lt'], p['acc'], female=False)
    poly(g, [(26, 58), (55, 58), (55, 83), (26, 83)], ink)
    rect(g, 27, 59, 27, 23, p['pri'])
    rect(g, 28, 60, 12, 21, p['pri_hi'])
    rect(g, 43, 60, 10, 21, p['pri_dk'])
    rect(g, 33, 56, 15, 4, p['acc']); rect(g, 35, 57, 11, 2, p['sec'])
    poly(g, [(26, 62), (32, 58), (55, 76), (55, 82), (48, 82), (26, 67)], ink)
    poly(g, [(27, 63), (31, 59), (54, 77), (49, 81), (27, 66)], p['sec'])
    poly(g, [(28, 64), (31, 61), (53, 78), (51, 80)], p['tri'])
    for k in range(5):
        rect(g, 31 + k * 4, 63 + k * 3, 2, 2, p['acc'])
    draw_trousers(g, p['sec_dk'], p['sec'], p['sec_dk'], p['acc'], p['tri'], tight=False, hem_y=106)
    draw_waist_sash(g, p['tri'], p['tat'], p['acc'])
    draw_sandals(g, p['sec_dk'], p['acc'], calf_wrap=False)
    save('cos_costume_lanaolangkit_male', g)

    g = blank()
    draw_long_sleeves(g, p['sec'], p['sec_dk'], p['sec_lt'], p['acc'], female=True)
    poly(g, [(28, 58), (53, 58), (53, 81), (28, 81)], ink)
    rect(g, 29, 59, 23, 21, p['sec'])
    rect(g, 30, 60, 10, 19, p['sec_lt'])
    for y in (62, 66, 70, 74):
        rect(g, 39, y, 3, 2, p['acc'])
    poly(g, [(28, 60), (35, 60), (41, 79), (33, 79)], p['pri'])
    poly(g, [(30, 61), (34, 61), (39, 78), (35, 78)], p['tri'])
    draw_cuffs(g, p['acc'], gold_hi, y=80, h=4, on_female=True)
    draw_female_tapis(g, p['sec_dk'], p['sec_dk'], p['sec'], p['acc'], p['pri'], split_y=95, bottom_y=103)
    rect(g, 28, 83, 5, 16, p['pri']); rect(g, 30, 84, 2, 14, p['tri'])
    for y in (85, 89, 93, 97):
        rect(g, 29, y, 3, 2, p['acc'])
    draw_waist_sash(g, p['pri'], p['pri_hi'], p['acc'], belt_y=80, female=True)
    draw_sandals(g, p['pri_dk'], p['acc'], calf_wrap=False)
    save('cos_costume_lanaolangkit_female', g)

    # =========================================================================
    # 5. DREAMWEAVER T'NALAK (Epic / Tier 5 - T'boli South Cotabato Tradition)
    # =========================================================================
    p = sets['tbolidreamweaver']
    g = blank()
    poly(g, [(26, 58), (55, 58), (55, 83), (26, 83)], ink)
    rect(g, 27, 59, 27, 23, p['pri']); rect(g, 28, 60, 25, 20, p['pri_hi'])
    rect(g, 32, 62, 17, 17, p['pri_dk'])
    for yy in (63, 71):
        poly(g, [(40, yy), (45, yy + 3), (40, yy + 6), (35, yy + 3)], p['tri'])
        poly(g, [(40, yy + 1), (43, yy + 3), (40, yy + 5), (37, yy + 3)], p['sec'])
        rect(g, 40, yy + 3, 1, 1, p['acc'])
    rect(g, 32, 58, 17, 3, p['sec'])
    for x in (33, 36, 39, 42, 45):
        rect(g, x, 60, 2, 2, p['acc'])
    for bx in (18, 57):
        rect(g, bx, 65, 6, 4, ink); rect(g, bx + 1, 66, 4, 2, p['sec'])
    draw_cuffs(g, p['acc'], gold_hi, y=82, h=4)
    draw_trousers(g, p['pri'], p['pri_hi'], p['pri_dk'], p['sec'], p['tri'], tight=False, hem_y=105)
    for x in (28, 50):
        for y in (87, 92, 97):
            rect(g, x, y, 2, 2, p['tri'])
    draw_waist_sash(g, p['sec'], p['sec_lt'], p['tri'])
    draw_sandals(g, '#52342A', p['acc'], calf_wrap=False)
    save('cos_costume_tbolidreamweaver_male', g)

    g = blank()
    draw_long_sleeves(g, p['sec'], p['sec_dk'], p['sec_lt'], p['acc'], female=True)
    poly(g, [(28, 58), (53, 58), (53, 81), (28, 81)], ink)
    rect(g, 29, 59, 23, 21, p['pri'])
    poly(g, [(31, 58), (50, 58), (47, 68), (34, 68)], ink)
    rect(g, 33, 59, 15, 2, p['tri']); rect(g, 34, 61, 13, 2, p['sec_lt']); rect(g, 35, 63, 11, 2, p['tat']); rect(g, 37, 65, 7, 2, p['acc'])
    draw_female_tapis(g, p['pri'], p['pri_dk'], p['pri_hi'], p['sec'], p['tri'], split_y=95, bottom_y=102)
    for x in (29, 34, 46, 51):
        for y in (86, 92):
            poly(g, [(x, y), (x + 2, y + 2), (x, y + 4), (x - 2, y + 2)], p['tri'])
            rect(g, x, y + 2, 1, 1, p['sec_lt'])
    draw_waist_sash(g, p['sec'], p['acc'], p['tri'], belt_y=80, female=True)
    for x in (30, 35, 45, 50):
        rect(g, x, 85, 2, 2, p['acc'])
    draw_sandals(g, '#52342A', p['acc'], calf_wrap=False)
    save('cos_costume_tbolidreamweaver_female', g)

    # =========================================================================
    # 6. LAKAN BUKANG-LIWAYWAY (Legendary / Tier 6 - Dawn War Sovereign)
    # =========================================================================
    p = sets['lakanbukangliwayway']
    g = blank()
    draw_long_sleeves(g, p['sec'], p['sec_dk'], p['sec_lt'], p['tri'], female=False)
    for side in (0, 1):
        if side == 0:
            poly(g, [(12, 62), (22, 56), (30, 61), (28, 69), (16, 71), (11, 67)], ink)
            poly(g, [(14, 63), (22, 58), (28, 62), (27, 67), (17, 69)], p['tri']); rect(g, 16, 61, 8, 2, p['acc'])
        else:
            poly(g, [(51, 61), (59, 56), (69, 62), (69, 67), (64, 71), (52, 69)], ink)
            poly(g, [(53, 62), (59, 58), (67, 63), (63, 69), (53, 67)], p['tri']); rect(g, 56, 61, 8, 2, p['acc'])
    poly(g, [(26, 58), (55, 58), (55, 83), (26, 83)], ink)
    rect(g, 27, 59, 27, 23, p['pri'])
    poly(g, [(28, 61), (38, 61), (41, 65), (43, 61), (53, 61), (52, 77), (41, 81), (29, 77)], p['tri'])
    poly(g, [(31, 63), (38, 63), (41, 66), (43, 63), (50, 63), (49, 75), (41, 78), (32, 75)], p['sec'])
    star(g, 40, 70, p['acc']); rect(g, 39, 67, 3, 7, p['acc']); rect(g, 37, 70, 7, 1, p['acc'])
    draw_cuffs(g, p['tri'], p['acc'], y=80, h=5)
    draw_trousers(g, p['pri'], p['pri_hi'], p['pri_dk'], p['tri'], p['acc'], tight=False, hem_y=107)
    for x in (30, 50):
        rect(g, x, 86, 2, 16, p['sec_lt']); rect(g, x + 3, 94, 4, 3, p['tri'])
    draw_waist_sash(g, p['sec'], p['sec_lt'], p['acc'])
    for tx in (29, 44):
        rect(g, tx, 84, 8, 8, ink); rect(g, tx + 1, 85, 6, 5, p['tri']); rect(g, tx + 2, 86, 4, 2, p['acc'])
    for side in (0, 1):
        bx = 26 + side * 17
        rect(g, bx, 105, 11, 6, ink); rect(g, bx + 1, 106, 9, 3, p['tri']); rect(g, bx + 2, 106, 7, 1, p['acc'])
    save('cos_costume_lakanbukangliwayway_male', g)

    g = blank()
    draw_long_sleeves(g, p['pri'], p['pri_dk'], p['sec_lt'], p['tri'], female=True)
    for side in (0, 1):
        if side == 0:
            poly(g, [(14, 62), (23, 57), (29, 61), (27, 68), (16, 68)], ink)
            poly(g, [(16, 63), (23, 59), (27, 62), (26, 66), (18, 66)], p['tri'])
        else:
            poly(g, [(52, 61), (58, 57), (67, 62), (65, 68), (54, 68)], ink)
            poly(g, [(54, 62), (58, 59), (65, 63), (63, 66), (55, 66)], p['tri'])
    poly(g, [(28, 58), (53, 58), (53, 81), (28, 81)], ink)
    rect(g, 29, 59, 23, 21, p['sec'])
    poly(g, [(29, 62), (37, 60), (41, 64), (45, 60), (52, 62), (50, 75), (41, 79), (31, 75)], p['tri'])
    poly(g, [(33, 64), (41, 67), (48, 64), (45, 73), (41, 76), (36, 73)], p['pri'])
    star(g, 41, 70, p['acc'])
    draw_cuffs(g, p['tri'], p['acc'], y=79, h=5, on_female=True)
    draw_trousers(g, p['pri'], p['pri_hi'], p['pri_dk'], p['tri'], p['acc'], tight=True, hem_y=107)
    draw_female_tapis(g, p['sec'], p['sec_dk'], p['sec_lt'], p['tri'], p['acc'], split_y=95, bottom_y=100)
    for flip in (False, True):
        pts = [(26, 82), (31, 83), (29, 95), (24, 97), (23, 89)]
        poly(g, [(81 - x if flip else x, y) for x, y in pts], ink)
        pts2 = [(27, 83), (30, 84), (28, 94), (25, 95), (24, 90)]
        poly(g, [(81 - x if flip else x, y) for x, y in pts2], p['tri'])
    draw_waist_sash(g, p['pri_dk'], p['tri'], p['acc'], belt_y=80, female=True)
    for side in (0, 1):
        bx = 27 + side * 17
        rect(g, bx, 105, 10, 6, ink); rect(g, bx + 1, 106, 8, 3, p['tri']); rect(g, bx + 2, 106, 6, 1, p['acc'])
    save('cos_costume_lakanbukangliwayway_female', g)

    # =========================================================================
    # DISTINCT MALE + FEMALE TRADITIONAL HEADGEAR PER REGIONAL TRADITION
    # =========================================================================
    def make_helm_male_putong(col, hi, rim):
        h = blank()
        poly(h, [(17, 25), (20, 15), (29, 12), (52, 12), (61, 15), (64, 25), (59, 28), (22, 28)], ink)
        poly(h, [(19, 24), (22, 17), (30, 14), (51, 14), (59, 17), (62, 24)], col)
        rect(h, 23, 16, 35, 2, hi)
        rect(h, 20, 24, 41, 3, rim)
        poly(h, [(60, 19), (69, 16), (71, 22), (64, 28), (60, 26)], ink)
        poly(h, [(61, 20), (67, 18), (69, 21), (64, 26)], col)
        rect(h, 62, 21, 4, 2, rim)
        return h

    # 1. Visayan Pintado: Male indigo-crimson pudong vs Female tortoiseshell payneta side-comb
    save('cos_armorhelm_visayanpintado_male', make_helm_male_putong(sets['visayanpintado']['sec'], sets['visayanpintado']['sec_lt'], sets['visayanpintado']['pri']))
    h = blank()
    # Sculpted curved side payneta comb resting on right crown with pearl drops (asymmetrical feminine accent)
    poly(h, [(45, 23), (50, 13), (59, 13), (64, 19), (62, 25), (46, 25)], ink)
    poly(h, [(47, 22), (51, 15), (58, 15), (62, 20), (60, 24)], '#7D412A')
    for x, y in ((52, 17), (56, 17), (59, 20)):
        rect(h, x, y, 2, 2, cream)
    rect(h, 48, 22, 11, 2, gold)
    save('cos_armorhelm_visayanpintado_female', h)

    # 2. Highland Kalasag: Male lawi twin feathers vs Female beaded terracotta apong fillet with bead drops
    h = blank()
    rect(h, 19, 22, 43, 6, ink); rect(h, 21, 23, 39, 4, sets['highlandkalasag']['pri']); rect(h, 24, 25, 33, 1, sets['highlandkalasag']['tri'])
    for side, ox in ((-1, 22), (1, 56)):
        poly(h, [(ox, 23), (ox + side * 6, 8), (ox + side * 11, 13), (ox + side * 3, 24)], ink)
        poly(h, [(ox + side, 22), (ox + side * 5, 11), (ox + side * 9, 14), (ox + side * 2, 23)], cream)
        rect(h, ox + side * 4, 13, 2, 3, sets['highlandkalasag']['pri'])
    save('cos_armorhelm_highlandkalasag_male', h)
    h = blank()
    rect(h, 18, 22, 45, 6, ink); rect(h, 20, 23, 41, 4, sets['highlandkalasag']['pri'])
    for x in range(22, 59, 4):
        rect(h, x, 24, 2, 2, cream)
        rect(h, x + 2, 24, 2, 2, gold)
    # Dangling temple shell/bead tassels on both sides
    for x in (17, 61):
        rect(h, x, 27, 2, 6, ink); rect(h, x, 28, 2, 2, cream); rect(h, x, 31, 2, 2, sets['highlandkalasag']['pri'])
    save('cos_armorhelm_highlandkalasag_female', h)

    # 3. Tagalog Maginoo: Male scarlet/gold putong turban vs Female gilded filigree lakambini comb diadem
    h = make_helm_male_putong(sets['tagalogmaginoo']['pri'], sets['tagalogmaginoo']['pri_hi'], gold_hi)
    star(h, 40, 19, gold_hi)
    save('cos_armorhelm_tagalogmaginoo_male', h)
    h = blank()
    rect(h, 21, 22, 39, 5, ink); rect(h, 23, 23, 35, 3, gold); rect(h, 26, 24, 29, 1, cream)
    for px, top in ((29, 17), (35, 14), (40, 11), (46, 14), (52, 17)):
        poly(h, [(px - 2, 22), (px, top), (px + 2, 22)], ink)
        rect(h, px - 1, top + 2, 2, 22 - top - 2, gold_hi)
    rect(h, 39, 18, 3, 4, sets['tagalogmaginoo']['pri_hi'])
    save('cos_armorhelm_tagalogmaginoo_female', h)

    # 4. Lanao Langkit: Male embroidered okir kopiya vs Female winged seriyaw gold pin + langkit fillet
    h = blank()
    poly(h, [(20, 26), (22, 13), (29, 10), (52, 10), (59, 13), (61, 26)], ink)
    poly(h, [(22, 25), (24, 15), (30, 12), (51, 12), (57, 15), (59, 25)], sets['lanaolangkit']['pri'])
    rect(h, 23, 22, 35, 3, sets['lanaolangkit']['sec'])
    for x in range(25, 57, 5):
        rect(h, x, 17, 3, 2, sets['lanaolangkit']['acc'])
    rect(h, 23, 24, 35, 1, sets['lanaolangkit']['tri'])
    save('cos_armorhelm_lanaolangkit_male', h)
    h = blank()
    rect(h, 19, 22, 43, 5, ink); rect(h, 21, 23, 39, 3, sets['lanaolangkit']['sec']); rect(h, 23, 24, 35, 1, sets['lanaolangkit']['acc'])
    # Twin carved golden okir wing ornaments arched behind crown + emerald tassel pins
    for side, px in ((-1, 26), (1, 54)):
        poly(h, [(px, 22), (px + side * 8, 12), (px + side * 10, 16), (px + side * 2, 22)], ink)
        poly(h, [(px + side, 21), (px + side * 7, 14), (px + side * 8, 16), (px + side * 2, 21)], sets['lanaolangkit']['acc'])
    star(h, 40, 21, sets['lanaolangkit']['tat'])
    save('cos_armorhelm_lanaolangkit_female', h)

    # 5. T'boli Dreamweaver: Male ikat beaded band vs Female iconic suwat comb + dangling beaded temple curtains
    h = blank()
    rect(h, 19, 22, 43, 6, ink); rect(h, 21, 23, 39, 4, sets['tbolidreamweaver']['pri'])
    for x in range(23, 58, 4):
        rect(h, x, 24, 2, 2, sets['tbolidreamweaver']['tri']); rect(h, x + 2, 25, 2, 1, sets['tbolidreamweaver']['sec_lt'])
    rect(h, 39, 21, 4, 6, sets['tbolidreamweaver']['acc'])
    save('cos_armorhelm_tbolidreamweaver_male', h)
    h = blank()
    # Sculpted semicircular bamboo-and-brass suwat comb + long red/gold hanging bead tassels along temples!
    poly(h, [(22, 22), (28, 12), (53, 12), (59, 22)], ink)
    poly(h, [(25, 22), (30, 14), (51, 14), (56, 22)], sets['tbolidreamweaver']['acc'])
    rect(h, 29, 17, 23, 2, sets['tbolidreamweaver']['sec'])
    rect(h, 19, 22, 43, 5, ink); rect(h, 21, 23, 39, 3, sets['tbolidreamweaver']['sec']); rect(h, 23, 24, 35, 1, sets['tbolidreamweaver']['tri'])
    for x in (17, 61):
        rect(h, x, 26, 2, 14, ink)
        for yy in (27, 30, 33, 36):
            rect(h, x, yy, 2, 2, sets['tbolidreamweaver']['sec_lt'] if yy % 2 == 1 else sets['tbolidreamweaver']['acc'])
    save('cos_armorhelm_tbolidreamweaver_female', h)

    # 6. Lakan Bukang-Liwayway: Male spiked open Sun-Putong vs Female Crescent & 8-Rayed Sinag Halo Crown
    h = blank()
    rect(h, 18, 21, 45, 7, ink); rect(h, 20, 22, 41, 5, sets['lakanbukangliwayway']['sec']); rect(h, 22, 25, 37, 2, gold)
    for px, top in ((25, 13), (32, 9), (40, 5), (49, 9), (56, 13)):
        poly(h, [(px - 2, 22), (px, top), (px + 2, 22)], ink); rect(h, px - 1, top + 2, 2, 22 - top - 2, gold_hi)
    star(h, 40, 21, gold_hi); rect(h, 39, 21, 3, 3, sets['lakanbukangliwayway']['sec_lt'])
    save('cos_armorhelm_lakanbukangliwayway_male', h)
    h = blank()
    rect(h, 19, 22, 43, 5, ink); rect(h, 21, 23, 39, 3, gold); rect(h, 23, 24, 35, 1, sets['lakanbukangliwayway']['sec'])
    for side, ox in ((-1, 23), (1, 57)):
        poly(h, [(ox, 23), (ox + side * 8, 9), (ox + side * 11, 14), (ox + side * 3, 23)], ink)
        poly(h, [(ox + side, 22), (ox + side * 7, 12), (ox + side * 9, 15), (ox + side * 2, 22)], gold_hi)
    for px, top in ((32, 13), (40, 7), (49, 13)):
        poly(h, [(px - 2, 22), (px, top), (px + 2, 22)], ink); rect(h, px - 1, top + 2, 2, 22 - top - 2, sets['lakanbukangliwayway']['acc'])
    rect(h, 39, 19, 3, 4, sets['lakanbukangliwayway']['sec_lt'])
    save('cos_armorhelm_lakanbukangliwayway_female', h)

    # =========================================================================
    # WIDE-SILHOUETTE BACK GEAR (CLEARLY VISIBLE BEHIND SHOULDERS & HIPS!)
    # =========================================================================
    def draw_back_kalasag(base, trim, boss):
        g = blank()
        # Angled hexagonal hardwood Kalasag shield jutting prominently outside left shoulder (x=8..28) & right hip (x=52..71)
        poly(g, [(10, 48), (33, 44), (69, 55), (67, 89), (46, 94), (11, 82)], ink)
        poly(g, [(12, 50), (32, 46), (67, 57), (65, 87), (46, 91), (13, 80)], base)
        # Carved white/ivory okir cross-straps and shield rim visible on protruding wings
        rect(g, 13, 56, 13, 3, trim); rect(g, 14, 74, 12, 3, trim)
        rect(g, 54, 62, 12, 3, trim); rect(g, 54, 80, 11, 3, trim)
        star(g, 19, 66, boss); star(g, 60, 71, boss)
        poly(g, [(39, 92), (43, 92), (48, 112), (33, 112)], None)
        return g

    def draw_back_shawl(cloth, hi, trim):
        g = blank()
        # Broad draped warrior shawl / cloak flaring past arms (x=10..70)
        poly(g, [(22, 53), (58, 53), (69, 69), (71, 102), (59, 99), (53, 106), (43, 101),
                 (38, 106), (27, 100), (14, 105), (10, 72)], ink)
        poly(g, [(24, 55), (56, 55), (66, 70), (67, 99), (58, 96), (52, 103), (44, 98),
                 (37, 103), (27, 97), (17, 101), (13, 73)], cloth)
        poly(g, [(16, 67), (26, 60), (22, 96), (17, 98)], hi)
        poly(g, [(57, 62), (65, 71), (66, 96), (59, 94)], hi)
        for sx in (17, 57):
            rect(g, sx, 94, 7, 3, trim)
        poly(g, [(39, 94), (43, 94), (48, 112), (33, 112)], None)
        return g

    def draw_back_blade(scabbard, hilt_col, trim):
        g = blank()
        # Dramatic long Kampilan blade protruding both above right shoulder (x=59..76, y=32..56) and past left hip (x=7..19, y=85..104)
        poly(g, [(62, 39), (69, 43), (18, 105), (11, 100)], ink)
        poly(g, [(61, 42), (65, 45), (17, 102), (14, 99)], scabbard)
        rect(g, 13, 95, 6, 3, trim)
        # Signature bifurcated jaw hilt + flowing crimson horsehair tuft above shoulder
        poly(g, [(60, 41), (69, 32), (76, 35), (71, 41), (77, 45), (66, 48)], ink)
        poly(g, [(62, 41), (69, 34), (73, 36), (69, 41), (74, 44), (66, 46)], hilt_col)
        poly(g, [(69, 34), (75, 31), (78, 36), (72, 39)], '#D92E3A')  # crimson horsehair tuft
        return g

    save('cos_armorback_visayanpintado', draw_back_shawl(sets['visayanpintado']['sec'], sets['visayanpintado']['sec_lt'], sets['visayanpintado']['pri']))
    save('cos_armorback_highlandkalasag', draw_back_kalasag('#5A3422', sets['highlandkalasag']['acc'], sets['highlandkalasag']['pri']))
    save('cos_armorback_tagalogmaginoo', draw_back_shawl(sets['tagalogmaginoo']['pri'], sets['tagalogmaginoo']['pri_hi'], gold))
    save('cos_armorback_lanaolangkit', draw_back_blade('#472420', sets['lanaolangkit']['acc'], sets['lanaolangkit']['tri']))
    save('cos_armorback_tbolidreamweaver', draw_back_shawl(sets['tbolidreamweaver']['sec'], sets['tbolidreamweaver']['sec_lt'], sets['tbolidreamweaver']['tri']))
    g = draw_back_shawl(sets['lakanbukangliwayway']['sec'], sets['lakanbukangliwayway']['sec_lt'], gold_hi)
    for x, y in ((18, 82), (61, 88)):
        star(g, x, y, gold_hi)
    save('cos_armorback_lakanbukangliwayway', g)

    # =========================================================================
    # 9 STANDALONE MIX-AND-MATCH PIECES
    # =========================================================================
    # Headwear 1: Crimson Putong (sculpted layered warrior turban leaving face & lower locks clear)
    h = blank()
    poly(h, [(17, 26), (19, 16), (29, 13), (52, 13), (62, 16), (64, 26), (59, 28), (22, 28)], ink)
    poly(h, [(19, 25), (21, 18), (30, 15), (51, 15), (60, 18), (62, 25)], '#A8222B')
    rect(h, 23, 17, 35, 2, '#D8484F'); rect(h, 21, 24, 39, 3, gold)
    star(h, 40, 20, gold_hi)
    poly(h, [(60, 20), (70, 17), (72, 24), (65, 29), (60, 26)], ink)
    poly(h, [(61, 21), (68, 19), (70, 23), (65, 27)], '#A8222B')
    save('cos_hat_putongcrimson', h)

    # Headwear 2: Pis Siyabit Headwrap
    h = make_helm_male_putong('#8B2232', '#C7384B', gold)
    for x, c in ((26, '#23826A'), (32, gold), (39, '#23826A'), (46, gold), (52, '#23826A')):
        rect(h, x, 19, 4, 3, c)
    save('cos_hat_pissiyabit', h)

    # Headwear 3: Gilded Sinag Diadem
    h = blank()
    rect(h, 20, 22, 41, 5, ink); rect(h, 22, 23, 37, 3, gold); rect(h, 24, 24, 33, 1, gold_hi)
    for px, top in ((25, 15), (32, 12), (40, 8), (49, 12), (56, 15)):
        poly(h, [(px - 2, 22), (px, top), (px + 2, 22)], ink)
        rect(h, px - 1, top + 2, 2, 22 - top - 2, gold_hi)
    rect(h, 39, 18, 3, 4, '#C62B34'); rect(h, 40, 19, 1, 2, cream)
    save('cos_hat_sinagcrown', h)

    # Shoes: Woven Anahaw Sandals
    g = blank()
    draw_sandals(g, '#7A5132', '#C79B58', calf_wrap=True)
    save('cos_shoes_sandals', g)

    # Back pieces: Standalone wide silhouettes so they read unmistakably behind ANY outfit!
    save('cos_back_alampay', draw_back_shawl('#9E2430', '#C9444B', '#DFB15B'))
    save('cos_back_kalasag', draw_back_kalasag('#3C251C', '#EAE0CE', '#D9383E'))
    save('cos_back_kampilan', draw_back_blade('#34221C', gold, '#C83B3B'))

    # Auras
    g = blank()
    for i, (x, y) in enumerate(((8, 25), (71, 33), (9, 54), (72, 64), (7, 83), (69, 92), (16, 101))):
        rect(g, x - 1, y - 1, 3, 3, '#6EA832'); rect(g, x, y, 2, 2, '#E9FF78')
        if i % 2 == 0:
            rect(g, x, y + 3, 1, 2, '#FFB547')
    save('cos_aura_fireflies', g)

    g = blank()
    for x, y in ((10, 22), (70, 22), (6, 52), (73, 52), (11, 84), (68, 84), (40, 6)):
        star(g, x, y, gold); rect(g, x, y, 1, 1, '#FFF6CC')
    for x, w in ((15, 14), (51, 14), (27, 10), (43, 10)):
        rect(g, x, 109, w, 1, gold)
    save('cos_aura_sinag', g)
