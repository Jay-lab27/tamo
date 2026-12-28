"""Render a contact sheet of the free character customization artwork.

Run with Python and Pillow after build_character_assets.py. The sheet uses the
same vector layers and tint multiplication as the character editor.
"""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
DRAWABLE = ROOT / 'shared/src/commonMain/composeResources/drawable'
NS = '{http://schemas.android.com/apk/res/android}'
RECT = re.compile(r'M(-?\d+),(-?\d+)h(\d+)v(\d+)h-(\d+)Z')


def layer(name, tint=None):
    image = Image.new('RGBA', (80, 112))
    draw = ImageDraw.Draw(image)
    tint_rgb = tuple(bytes.fromhex(tint.lstrip('#'))) if tint else (255, 255, 255)
    for path in ET.parse(DRAWABLE / (name + '.xml')).getroot():
        rgb = bytes.fromhex(path.get(NS + 'fillColor').lstrip('#')[-6:])
        color = tuple(a * b // 255 for a, b in zip(rgb, tint_rgb)) + (255,)
        for x, y, w, h, _ in (map(int, m.groups()) for m in RECT.finditer(path.get(NS + 'pathData'))):
            draw.rectangle((x, y, x + w - 1, y + h - 1), fill=color)
    return image


def character(sex, hair, sprint=False, hair_color='#AD5345'):
    image = Image.new('RGBA', (80, 112))
    skin = '#FFC3A1'
    layers = []
    if hair in ('ponytail', 'bun', 'bob', 'long', 'space_buns', 'wavy_lob', 'high_puff'):
        layers.append(('character_hair_' + hair + '_back', hair_color))
    layers += [('character_body_' + sex, skin)]
    if hair in ('space_buns', 'twin_braids', 'wavy_lob', 'high_puff', 'side_braid'):
        layers.append(('character_hair_part_scalp', skin))
    if hair == 'curtains':
        layers.append(('character_hair_curtains_scalp', skin))
    layers += [('character_face_' + sex, None), ('character_brows_' + sex, None), ('character_eyes_white_' + sex, None),
               ('character_eyes_' + sex, '#201217'), ('character_eye_highlights_' + sex, None)]
    if sprint:
        layers += [('character_bottom_track_pants_' + sex, '#535463'),
                   ('character_bottom_track_pants_details', None),
                   ('character_top_zip_vest_' + sex, '#CE4C4E'),
                   ('character_top_zip_vest_details', None)]
    else:
        layers += [('character_bottom_joggers_' + sex, '#535463'),
                   ('character_top_tee_' + sex, '#E3DED7'), ('character_top_tee_details', None)]
    layers += [('character_shoes', '#E3DED7' if sprint else '#535463'), ('character_shoe_details', None),
               ('character_hair_' + hair, hair_color)]
    for name, tint in layers:
        image.alpha_composite(layer(name, tint))
    return image


def font(size, bold=False):
    windows = Path('C:/Windows/Fonts') / ('segoeuib.ttf' if bold else 'segoeui.ttf')
    return ImageFont.truetype(str(windows), size) if windows.exists() else ImageFont.load_default(size)


def main():
    canvas = Image.new('RGB', (1440, 1010), '#151d25')
    draw = ImageDraw.Draw(canvas)
    draw.text((36, 22), 'New character options', font=font(42, True), fill='#f1f5f9')
    draw.text((38, 81), 'Free customization  /  Character editor previews', font=font(21), fill='#a9bacb')
    draw.text((38, 122), 'HAIRSTYLES', font=font(18, True), fill='#91c5ff')
    styles = [('male', 'curly_top', 'Curly top'), ('male', 'top_knot', 'Top knot'),
              ('female', 'high_puff', 'High puff'), ('female', 'side_braid', 'Side braid')]
    for index, (sex, hair, label) in enumerate(styles):
        x, y = 36 + index * 345, 155
        draw.rounded_rectangle((x, y, x + 333, y + 377), 16, fill='#222e39', outline='#394959', width=2)
        draw.rounded_rectangle((x + 9, y + 9, x + 324, y + 306), 12, fill='#d8e0e9')
        art = character(sex, hair).crop((0, 0, 80, 73)).resize((292, 266), Image.Resampling.NEAREST)
        canvas.paste(art, (x + 21, y + 22), art)
        draw.text((x + 16, y + 313), label, font=font(25, True), fill='#f1f5f9')
        draw.text((x + 17, y + 346), sex.capitalize(), font=font(17), fill='#a9bacb')
    draw.text((38, 553), 'FREE OUTFIT', font=font(18, True), fill='#91c5ff')
    for index, sex in enumerate(('male', 'female')):
        x, y = 36 + index * 692, 587
        draw.rounded_rectangle((x, y, x + 676, 974), 16, fill='#222e39', outline='#394959', width=2)
        draw.rounded_rectangle((x + 12, y + 12, x + 290, 375 + y), 12, fill='#d8e0e9')
        art = character(sex, 'curly_top' if sex == 'male' else 'side_braid', True)
        art = art.resize((240, 336), Image.Resampling.NEAREST)
        canvas.paste(art, (x + 31, y + 24), art)
        draw.text((x + 312, y + 91), 'Sprint set', font=font(30, True), fill='#f1f5f9')
        draw.text((x + 313, y + 137), sex.capitalize() + ' fit', font=font(19), fill='#a9bacb')
        draw.text((x + 313, y + 187), 'Zip vest', font=font(21), fill='#d9e3ed')
        draw.text((x + 313, y + 218), 'Striped track pants', font=font(21), fill='#d9e3ed')
        draw.text((x + 313, y + 249), 'Chalk trainers', font=font(21), fill='#d9e3ed')
        draw.text((x + 313, y + 305), 'FREE', font=font(18, True), fill='#91c5ff')
    target = ROOT / 'output/new-customization-preview.png'
    target.parent.mkdir(exist_ok=True)
    canvas.save(target)
    print(target)

    brows = Image.new('RGB', (1080, 475), '#151d25')
    pen = ImageDraw.Draw(brows)
    pen.text((28, 17), 'Eyebrow previews', font=font(37, True), fill='#f1f5f9')
    pen.text((30, 68), 'Updated female character artwork', font=font(20), fill='#a9bacb')
    for i, (hair, label) in enumerate((('space_buns', 'Space buns'), ('twin_braids', 'Twin braids'),
                                        ('wavy_lob', 'Wavy lob'))):
        x = 28 + i * 350
        pen.rounded_rectangle((x, 112, x + 324, 455), 15, fill='#222e39', outline='#394959', width=2)
        pen.rounded_rectangle((x + 9, 121, x + 315, 405), 11, fill='#d8e0e9')
        art = character('female', hair).crop((0, 0, 80, 72)).resize((288, 260), Image.Resampling.NEAREST)
        brows.paste(art, (x + 18, 133), art)
        pen.text((x + 15, 414), label, font=font(23, True), fill='#f1f5f9')
    target = ROOT / 'output/eyebrow-preview.png'
    brows.save(target)
    print(target)

    faces = Image.new('RGB', (960, 500), '#151d25')
    pen = ImageDraw.Draw(faces)
    pen.text((30, 18), 'Restored face artwork', font=font(38, True), fill='#f1f5f9')
    pen.text((32, 70), 'Character editor previews', font=font(20), fill='#a9bacb')
    for i, (sex, hair) in enumerate((('male', 'crop'), ('female', 'space_buns'))):
        x = 30 + i * 465
        pen.rounded_rectangle((x, 112, x + 435, 478), 16, fill='#222e39', outline='#394959', width=2)
        pen.rounded_rectangle((x + 10, 122, x + 425, 430), 12, fill='#d8e0e9')
        art = character(sex, hair, hair_color='#805444').crop((8, 0, 72, 60)).resize((320, 300), Image.Resampling.NEAREST)
        faces.paste(art, (x + 57, 126), art)
        pen.text((x + 16, 441), sex.capitalize(), font=font(23, True), fill='#f1f5f9')
    target = ROOT / 'output/face-reference-preview.png'
    faces.save(target)
    print(target)

    men = Image.new('RGB', (1080, 475), '#151d25')
    pen = ImageDraw.Draw(men)
    pen.text((28, 17), 'Men’s hairstyles', font=font(37, True), fill='#f1f5f9')
    pen.text((30, 68), 'Center-parted curtains alongside existing cuts', font=font(20), fill='#a9bacb')
    for i, (hair, label) in enumerate((('curtains', 'Curtains'), ('swept', 'Side sweep'), ('quiff', 'High quiff'))):
        x = 28 + i * 350
        pen.rounded_rectangle((x, 112, x + 324, 455), 15, fill='#222e39', outline='#394959', width=2)
        pen.rounded_rectangle((x + 9, 121, x + 315, 405), 11, fill='#d8e0e9')
        art = character('male', hair, hair_color='#805444').crop((0, 0, 80, 72)).resize((288, 260), Image.Resampling.NEAREST)
        men.paste(art, (x + 18, 133), art)
        pen.text((x + 15, 414), label, font=font(23, True), fill='#f1f5f9')
    target = ROOT / 'output/men-hairstyle-preview.png'
    men.save(target)
    print(target)


if __name__ == '__main__':
    main()
