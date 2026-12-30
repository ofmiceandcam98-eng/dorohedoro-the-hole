"""The scavenged weapons in vanilla's five tiers: wooden, stone, diamond and netherite versions of the combat knife, pipe
wrench and industrial hatchet, recolored from the iron sprites `author_tools.py` draws; of the claw hammer and the
militia spear (its icon and its 3D spear's texture), recolored from their iron PNGs, where the metal is every gray
pixel; and the twin knives, a pair of the tier's combat knives crossed.

Only the metal is recolored (the knife's blade and guard, the wrench's steel jaws, the hatchet's head); grips stay as
they are drawn (the knife's cord, the wrench's red paint, the hatchet's haft), as vanilla's tools keep the stick. Each
metal shade is placed by its luminance on the iron sword's blade ramp and given the colour at the same place on the
tier's own sword ramp, the same rule `author_frying_pan.py` uses, so every family reads like Mojang's tiers.

Run: py tools/art/author_tiers.py <vanilla root> [preview folder]
With a preview folder it writes one sheet instead: vanilla's five swords along the top, then every tier of the frying
pan and the three weapons beneath. The vanilla root is the folder that contains assets/minecraft (see
author_frying_pan.py).
"""
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import author_frying_pan as pan  # noqa: E402
import author_tools as tools  # noqa: E402

OUT = pan.OUT
METAL = {
    'combat_knife': (tools.COMBAT_KNIFE, tools.COMBAT_KNIFE_PAL, set('abdcgGiI')),
    'pipe_wrench': (tools.PIPE_WRENCH, tools.PIPE_WRENCH_PAL, set('gIinNtW')),
    'industrial_hatchet': (tools.INDUSTRIAL_HATCHET, tools.INDUSTRIAL_HATCHET_PAL, set('gIiW')),
}


def sprite(vanilla, name, tier_name):
    rows, pal, metal = METAL[name]
    iron = pan.sword_ramp(vanilla, 'iron', 1)
    tier = None if tier_name == 'iron' else pan.sword_ramp(vanilla, tier_name, 3 if tier_name == 'netherite' else 1)
    im = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == '.':
                continue
            c = pan.rgb(pal[ch])
            if tier and ch in metal:
                c = pan.recolor(c, iron, tier)
            im.putpixel((x, y), c + (255,))
    return im


TEXTURES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets',
                        'dorohedoro', 'textures', 'item')
# PNG-drawn iron sprites whose metal is their grays (saturation under 0.1, neither outline-dark nor blank white).
PNG_METAL = ['claw_hammer', 'militia_spear_icon', 'militia_spear']


def gray(c):
    hi, lo = max(c), min(c)
    return hi > 60 and (hi - lo) / hi < 0.1


def png_sprite(vanilla, name, tier_name):
    im = Image.open(os.path.join(TEXTURES, name + '.png')).convert('RGBA')
    if tier_name == 'iron':
        return im
    iron = pan.sword_ramp(vanilla, 'iron', 1)
    tier = pan.sword_ramp(vanilla, tier_name, 3 if tier_name == 'netherite' else 1)
    out = im.copy()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = im.getpixel((x, y))
            if a and gray((r, g, b)):
                out.putpixel((x, y), pan.recolor((r, g, b), iron, tier) + (a,))
    return out


def twin_knives(vanilla, tier_name):
    """Two of the tier's combat knives crossed: the second, mirrored, under the first."""
    knife = sprite(vanilla, 'combat_knife', tier_name)
    im = knife.transpose(Image.FLIP_LEFT_RIGHT)
    im.alpha_composite(knife)
    return im


def item_id(name, tier_name):
    return name if tier_name == 'iron' else tier_name + '_' + name


def main():
    vanilla = sys.argv[1]
    if len(sys.argv) > 2:
        cell, gap, label = 128, 36, 16
        rows = ['frying_pan'] + list(METAL) + ['twin_knives'] + PNG_METAL
        sheet = Image.new('RGBA', (gap + 5 * (cell + gap), gap + (len(rows) + 1) * (cell + gap + label)), (139, 139, 139, 255))
        draw = ImageDraw.Draw(sheet)
        for col, t in enumerate(pan.TIERS):
            x = gap + col * (cell + gap)
            v = Image.open(os.path.join(vanilla, 'assets', 'minecraft', 'textures', 'item', t + '_sword.png')).convert('RGBA')
            sheet.alpha_composite(v.resize((cell, cell), Image.NEAREST), (x, gap + label))
            draw.text((x, gap), 'vanilla ' + t + '_sword', fill=(255, 255, 255, 255))
            for r, name in enumerate(rows):
                y = gap + (r + 1) * (cell + gap + label)
                if name == 'frying_pan':
                    im = pan.pan(vanilla, t)
                elif name == 'twin_knives':
                    im = twin_knives(vanilla, t)
                elif name in PNG_METAL:
                    im = png_sprite(vanilla, name, t)
                else:
                    im = sprite(vanilla, name, t)
                sheet.alpha_composite(im.resize((cell, cell), Image.NEAREST), (x, y + label))
                draw.text((x, y), item_id(name, t), fill=(255, 255, 255, 255))
        os.makedirs(sys.argv[2], exist_ok=True)
        sheet.save(os.path.join(sys.argv[2], 'all_tiers_vs_vanilla.png'))
        print('wrote a preview sheet to', sys.argv[2])
        return
    for name in METAL:
        for t in pan.TIERS:
            if t == 'iron':
                continue  # the iron sprites are author_tools.py's
            sprite(vanilla, name, t).save(os.path.join(OUT, item_id(name, t) + '.png'))
            print('wrote item/' + item_id(name, t))
    for t in pan.TIERS:
        twin_knives(vanilla, t).save(os.path.join(OUT, item_id('twin_knives', t) + '.png'))
        print('wrote item/' + item_id('twin_knives', t))
        if t == 'iron':
            continue
        for name in PNG_METAL:
            png_sprite(vanilla, name, t).save(os.path.join(OUT, t + '_' + name + '.png'))
            print('wrote item/' + t + '_' + name)


if __name__ == '__main__':
    main()
