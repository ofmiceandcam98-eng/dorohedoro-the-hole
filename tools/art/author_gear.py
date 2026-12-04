"""Gear against the Hole's air and rain (Phase 5): the respirator and rain cloak, as worn (64x64 armour sheets for the
models in client/entity/HoleGearModels) and as items, and the medical bandage item.

The sheets are painted face by face on the boxes' UV layout (box_faces below, vanilla's layout: top and bottom along the
first row, then the four sides). Shading follows vanilla armour: light from above, the top faces lightest, a few close
tones of one material with a little noise, outlines in the material's own darkest shade. Run:
py tools/art/author_gear.py  (or with a folder to write enlarged previews there instead)
"""
import os
import random
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'dorohedoro', 'textures')

RUBBER = ['#18181c', '#29292f', '#36363d', '#47474f', '#5a5a63']
STRAP = ['#24170e', '#3a2618', '#4f3421', '#634330', '#76523b']
BRASS = ['#4f3a16', '#7a5a22', '#a37c33', '#c9a04a', '#e2c070']
GLASS = ['#2c403f', '#5f7f80', '#7fa3a3', '#a9c9c5', '#d6ece8']
CANISTER = ['#2a2e22', '#3d4231', '#535a42', '#6b7356', '#858d6c']
OILCLOTH = ['#22241a', '#2f3121', '#3e4129', '#4c5033', '#5b5f3e', '#6d7149']
TOGGLE = ['#5a4a32', '#9c8462', '#c9b48a']


def hexa(c):
    return int(c[1:3], 16), int(c[3:5], 16), int(c[5:7], 16), 255


def box_faces(u, v, w, h, d):
    """Vanilla's UV layout of a box: name -> (x, y, width, height)."""
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
            'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}


def fill(im, rect, paint):
    """paint(x, y, w, h) -> colour or None for each pixel of a face, x and y counted within the face."""
    fx, fy, fw, fh = rect
    for y in range(fh):
        for x in range(fw):
            c = paint(x, y, fw, fh)
            if c:
                im.putpixel((fx + x, fy + y), hexa(c))


def respirator_sheet():
    im = Image.new('RGBA', (64, 64))
    rnd = random.Random(7)
    # The strap: a leather band round the head at the eyes, stitched along both edges, buckled at the back.
    strap = box_faces(0, 0, 8, 2, 8)
    for side in ('right', 'front', 'left', 'back'):
        fill(im, strap[side], lambda x, y, w, h: STRAP[3] if y == 0 else STRAP[2 - (rnd.random() < 0.25)])
    bx, by, _, _ = strap['back']
    for x, c in ((3, BRASS[3]), (4, BRASS[2])):
        im.putpixel((bx + x, by), hexa(c))
        im.putpixel((bx + x, by + 1), hexa(BRASS[1]))
    # Eyepieces: glass in a brass cup; the glass catches the light at its top left.
    lens = box_faces(0, 12, 2, 2, 1)
    fill(im, lens['front'], lambda x, y, w, h: GLASS[4] if (x, y) == (0, 0) else (GLASS[2] if x + y == 1 else GLASS[1]))
    for side in ('top', 'bottom', 'right', 'left', 'back'):
        fill(im, lens[side], lambda x, y, w, h: BRASS[3] if side == 'top' else BRASS[2] if side in ('right', 'left') else BRASS[1])
    # The face plate: moulded rubber over nose and mouth, a raised rim, darker toward the chin.
    plate = box_faces(0, 16, 6, 3, 1)

    def plate_front(x, y, w, h):
        if x in (0, w - 1):
            return RUBBER[2]
        return RUBBER[4] if y == 0 else RUBBER[3] if y == 1 else RUBBER[2]
    fill(im, plate['front'], plate_front)
    for side in ('top', 'bottom', 'right', 'left', 'back'):
        fill(im, plate[side], lambda x, y, w, h: RUBBER[3] if side == 'top' else RUBBER[1])
    # The filter canister: olive steel, ribbed round its sides, a round intake on its face.
    can = box_faces(0, 22, 3, 3, 2)
    fill(im, can['front'], lambda x, y, w, h: CANISTER[1] if (x, y) == (1, 1) else CANISTER[4] if (x == 0 or y == 0) else CANISTER[2])
    for side in ('right', 'left', 'back'):
        fill(im, can[side], lambda x, y, w, h: CANISTER[1] if y == 1 else CANISTER[3] if y == 0 else CANISTER[2])
    fill(im, can['top'], lambda x, y, w, h: CANISTER[4])
    fill(im, can['bottom'], lambda x, y, w, h: CANISTER[1])
    return im


def oilcloth(rnd, x, y, w, h, top=False):
    """Waxed cloth: a mid tone with faint vertical sheen streaks, darker toward the bottom of each face."""
    if top:
        return OILCLOTH[4] if rnd.random() < 0.8 else OILCLOTH[5]
    base = 4 if y < h * 0.3 else 3
    if (x * 7 + 3) % 5 == 0 and y < h - 1:
        base += 1
    if rnd.random() < 0.05:
        base -= 1
    return OILCLOTH[max(1, min(5, base))]


def cloak_sheet():
    im = Image.new('RGBA', (64, 64))
    rnd = random.Random(11)
    # The hood, up: open at the face and at the neck; a hem round the opening.
    hood = box_faces(0, 0, 8, 8, 8)
    fill(im, hood['top'], lambda x, y, w, h: oilcloth(rnd, x, y, w, h, top=True))
    for side in ('right', 'left', 'back'):
        fill(im, hood[side], lambda x, y, w, h: OILCLOTH[2] if y == h - 1 else oilcloth(rnd, x, y, w, h))
    fill(im, hood['front'], lambda x, y, w, h: (OILCLOTH[2] if y == 0 or x in (0, w - 1) else None) if (y == 0 or x in (0, w - 1)) else None)
    # The coat: a seam down the front closed with three toggles, a darker shoulder yoke, the back plain.
    body = box_faces(16, 16, 8, 12, 4)
    fill(im, body['top'], lambda x, y, w, h: oilcloth(rnd, x, y, w, h, top=True))

    def body_front(x, y, w, h):
        if x == 3 and y in (2, 6, 10):
            return TOGGLE[2]
        if x == 4 and y in (2, 6, 10):
            return TOGGLE[1]
        if x == 4:
            return OILCLOTH[1]
        if y == 0:
            return OILCLOTH[2]
        return oilcloth(rnd, x, y, w, h)
    fill(im, body['front'], body_front)
    for side in ('right', 'left', 'back'):
        fill(im, body[side], lambda x, y, w, h: OILCLOTH[2] if y == 0 else oilcloth(rnd, x, y, w, h))
    # Sleeves to the wrist, a turned-back cuff.
    arm = box_faces(40, 16, 4, 12, 4)
    fill(im, arm['top'], lambda x, y, w, h: oilcloth(rnd, x, y, w, h, top=True))
    for side in ('right', 'front', 'left', 'back'):
        fill(im, arm[side], lambda x, y, w, h: OILCLOTH[2] if y >= h - 2 else oilcloth(rnd, x, y, w, h))
    # The skirt, to the knee: carries the front seam down each half and ends in a dark hem.
    leg = box_faces(0, 16, 4, 9, 4)

    def skirt_front(x, y, w, h):
        if y == h - 1:
            return OILCLOTH[1]
        return oilcloth(rnd, x, y, w, h)
    for side in ('right', 'front', 'left', 'back'):
        fill(im, leg[side], skirt_front)
    return im


def grid(rows, pal):
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    im = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                im.putpixel((x, y), hexa(pal[ch]))
    return im


# The respirator front on: brass-rimmed eyepieces over the rubber face, the canister hanging at the mouth, the strap
# showing at either side.
RESPIRATOR_ICON = [
    '................',
    '................',
    '................',
    '.....oooooo.....',
    '...oo444444oo...',
    '..sbbb4443bbbs..',
    '.sbGgbb43bgGbbs.',
    '.sbggbb32bggbbs.',
    '..sbbb3322bbbs..',
    '...o33322221o...',
    '...o3322c211o...',
    '....o2cCCc1o....',
    '.....cCkCCc.....',
    '.....cCCCkc.....',
    '......cccc......',
    '................',
]
RESPIRATOR_PAL = {'o': RUBBER[0], '1': RUBBER[1], '2': RUBBER[2], '3': RUBBER[3], '4': RUBBER[4],
                  'b': BRASS[2], 's': STRAP[2], 'G': GLASS[4], 'g': GLASS[1],
                  'c': CANISTER[1], 'C': CANISTER[3], 'k': CANISTER[0]}

# The cloak hung up: the hood's peak and its dark opening, shoulders, toggles down the front, the hem flared.
RAIN_CLOAK_ICON = [
    '................',
    '......oooo......',
    '.....o5544o.....',
    '....o54dd43o....',
    '....o4dddd3o....',
    '..oo44dddd33oo..',
    '.o554443333322o.',
    '.o54o44t333o22o.',
    '.o44o443333o32o.',
    '.o22o44t333o22o.',
    '..ooo443333ooo..',
    '....o443333o....',
    '...o444t33332o..',
    '..o44443333322o.',
    '..o22222222222o.',
    '...ooooooooooo..',
]
RAIN_CLOAK_PAL = {'o': OILCLOTH[0], '2': OILCLOTH[2], '3': OILCLOTH[3], '4': OILCLOTH[4], '5': OILCLOTH[5],
                  'd': '#141510', 't': TOGGLE[2], 'l': OILCLOTH[5]}

# A roll of bandage, its loose end trailing: clean cloth, the spiral at its end.
BANDAGE_ICON = [
    '................',
    '................',
    '................',
    '....ooooooo.....',
    '...osss44443o...',
    '..osSSSs44432o..',
    '..osSoSs44332o..',
    '..osSSSs43321o..',
    '...osss443321o..',
    '....ooooo2221o..',
    '.........oo443o.',
    '..........oo32o.',
    '...........o32o.',
    '............oo..',
    '................',
    '................',
]
BANDAGE_PAL = {'o': '#8f8a7e', '1': '#bdb7a8', '2': '#d2ccbd', '3': '#e4dfd2', '4': '#f6f3ea', 'S': '#b7b0a0',
               's': '#d9d3c4'}


def main():
    sheets = {'models/armor/respirator_layer_1': respirator_sheet(), 'models/armor/rain_cloak_layer_1': cloak_sheet()}
    icons = {'item/respirator': grid(RESPIRATOR_ICON, RESPIRATOR_PAL), 'item/rain_cloak': grid(RAIN_CLOAK_ICON, RAIN_CLOAK_PAL),
             'item/medical_bandage': grid(BANDAGE_ICON, BANDAGE_PAL)}
    if len(sys.argv) > 1:
        out = sys.argv[1]
        os.makedirs(out, exist_ok=True)
        sheet = Image.new('RGBA', (136 * len(icons) - 8, 128), (139, 139, 139, 255))
        for i, im in enumerate(icons.values()):
            sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (i * 136, 0))
        sheet.save(os.path.join(out, 'gear_icons.png'))
        for name, im in sheets.items():
            bg = Image.new('RGBA', (512, 512), (139, 139, 139, 255))
            bg.alpha_composite(im.resize((512, 512), Image.NEAREST))
            bg.save(os.path.join(out, name.split('/')[-1] + '.png'))
        print('wrote previews to', out)
        return
    for name, im in list(sheets.items()) + list(icons.items()):
        im.save(os.path.join(RES, name + '.png'))
        print('wrote', name)


if __name__ == '__main__':
    main()
