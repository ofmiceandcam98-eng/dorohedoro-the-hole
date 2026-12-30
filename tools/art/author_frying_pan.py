"""The frying pan in vanilla's five tiers (Phase 5).

The iron pan is hand-placed: a pan in three-quarter view after vanilla's bowl (far rim catching the light, a dark cooking
surface with a little sheen, the near rim and a short side wall in shadow), iron's shades read off the bucket and the
iron ingot, the grip in the stick's browns. The other four tiers are recolored from it: each shade is placed by its
luminance on the iron sword's blade ramp and given the colour at the same place on that tier's own sword ramp, so the
five read like Mojang's tiers. Grips stay the stick's browns, as vanilla's tools' handles do.

Run: py tools/art/author_frying_pan.py <vanilla root> [preview folder]
The vanilla root is the folder that contains assets/minecraft, extracted from
~/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar (never commit it).
"""
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'dorohedoro', 'textures', 'item')

IRON_PAN = [
    '................',
    '................',
    '................',
    '................',
    '.......ooooo....',
    '.....ooRRRRRoo..',
    '....oRrjjiiirmo.',
    '....oRjhhiiiimo.',
    '....omiiiiiiiso.',
    '...nonmmmsssSSo.',
    '..nNonnNNNSSSo..',
    '.wd..oooooooo...',
    'Wk..............',
    'k...............',
    '................',
    '................',
]
IRON_PAL = {'o': '#262626', 'R': '#d8d8d8', 'r': '#a8a8a8', 'm': '#828282', 's': '#5e5e5e', 'S': '#454545',
            'i': '#3a3a3a', 'j': '#454545', 'h': '#5e5e5e', 'n': '#727272', 'N': '#545454',
            'w': '#896727', 'W': '#684e1e', 'd': '#493615', 'k': '#281e0b'}
GRIP = set('wWdk')
TIERS = ['wooden', 'stone', 'iron', 'diamond', 'netherite']


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def rgb(h):
    return int(h[1:3], 16), int(h[3:5], 16), int(h[5:7], 16)


def sword_ramp(vanilla, tier, minimum):
    """The blade's colours (the top-right half of the sword), darkest first; rare accent shades dropped."""
    im = Image.open(os.path.join(vanilla, 'assets', 'minecraft', 'textures', 'item', tier + '_sword.png')).convert('RGBA')
    counts = {}
    for y in range(16):
        for x in range(16):
            p = im.getpixel((x, y))
            if p[3] and x + (15 - y) > 17:
                counts[p[:3]] = counts.get(p[:3], 0) + 1
    return sorted([c for c, n in counts.items() if n >= minimum], key=lum)


def recolor(c, iron, tier):
    ls = [lum(k) for k in iron]
    l = lum(c)
    if l <= ls[0]:
        p = 0.0
    else:
        p = len(ls) - 1.0
        for k in range(len(ls) - 1):
            if l <= ls[k + 1]:
                p = k + (l - ls[k]) / (ls[k + 1] - ls[k])
                break
    p = p / (len(iron) - 1) * (len(tier) - 1)
    k = min(int(p), len(tier) - 2)
    f = p - k
    return tuple(round(tier[k][i] * (1 - f) + tier[k + 1][i] * f) for i in range(3))


def pan(vanilla, tier_name):
    iron = sword_ramp(vanilla, 'iron', 1)
    tier = None if tier_name == 'iron' else sword_ramp(vanilla, tier_name, 3 if tier_name == 'netherite' else 1)
    im = Image.new('RGBA', (16, 16))
    for y, row in enumerate(IRON_PAN):
        for x, ch in enumerate(row):
            if ch == '.':
                continue
            c = rgb(IRON_PAL[ch])
            if tier and ch not in GRIP:
                c = recolor(c, iron, tier)
            im.putpixel((x, y), c + (255,))
    return im


def main():
    assert len(IRON_PAN) == 16 and all(len(r) == 16 for r in IRON_PAN)
    vanilla = sys.argv[1]
    images = {('frying_pan' if t == 'iron' else t + '_frying_pan'): pan(vanilla, t) for t in TIERS}
    if len(sys.argv) > 2:
        sheet = Image.new('RGBA', (280, 136 * 5 + 8), (139, 139, 139, 255))
        draw = ImageDraw.Draw(sheet)
        for row, (t, (name, im)) in enumerate(zip(TIERS, images.items())):
            sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (4, row * 136 + 4))
            v = Image.open(os.path.join(vanilla, 'assets', 'minecraft', 'textures', 'item', t + '_sword.png')).convert('RGBA')
            sheet.alpha_composite(v.resize((128, 128), Image.NEAREST), (144, row * 136 + 4))
            draw.text((8, row * 136 + 6), name, fill=(255, 255, 255, 255))
            draw.text((148, row * 136 + 6), 'vanilla ' + t + '_sword', fill=(255, 255, 255, 255))
        os.makedirs(sys.argv[2], exist_ok=True)
        sheet.save(os.path.join(sys.argv[2], 'frying_pan_tiers_vs_vanilla.png'))
        print('wrote a preview sheet to', sys.argv[2])
        return
    for name, im in images.items():
        im.save(os.path.join(OUT, name + '.png'))
        print('wrote item/' + name)


if __name__ == '__main__':
    main()
