"""The Hole Militia as the manga draws them, on the MilitiaModel's 128x64 sheet, and their spear.

[CANON: the Militia panel (wiki "TheMilitia.jpg", the manga's flashback to the Militia's days)] pale, bulky protective
suits; a boxy helmet with a small box on its crown, dark goggle lenses and a grilled respirator; corrugated breathing
hoses from under the helmet down the chest; a rounded cowl over the shoulders; a big black number on the chest (15, 2
and 8 in the panel); long spears with heads impaled on them.
[INTERPRETATION] The mod's ranks are told apart by small marks only, so that a squad reads as the panel's uniform mass:
the captain's crown box and armbands are black, a hunter wears leather gloves, the Old Guard's suit is the grimiest, a
reformist wears a green-cross armband, a volunteer nothing. Each rank and face has its own number.

Drawn in a vanilla style: flat four-tone ramps lit from above, whole pixels, a fixed hash for the grain.
    py tools/art/author_militia.py            install the skins, the spear's texture and its item model
    py tools/art/author_militia.py <dir>      write them into <dir> instead, with an enlarged sheet
Deterministic: running it again gives identical files.
"""
import json
import os
import sys

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'dorohedoro')
OUT = sys.argv[1] if len(sys.argv) > 1 else None


def hx(c):
    c = c.lstrip('#')
    return (int(c[0:2], 16), int(c[2:4], 16), int(c[4:6], 16), 255)


def ramp(*cs):
    return [hx(c) for c in cs]


def hsh(x, y, s):
    h = (x * 374761393 + y * 668265263 + s * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFFFFFF) / 4294967296.0


# Light to dark. The suit sits between vanilla white and light grey wool; the helmet is a cooler painted metal.
SUIT = ramp('#e2ded2', '#d2cdc0', '#bfb9ab', '#a69f90')
GRIMY = ramp('#cfc8b8', '#bdb5a3', '#a69d8a', '#8c8371')
HELM = ramp('#e8e7e1', '#d6d4cc', '#c0bdb3', '#a4a197')
LENS = ramp('#2c3038', '#1f2228', '#16181c')
FRAME = ramp('#77756f', '#605e59', '#4b4945')
HOSE = ramp('#9a978f', '#7b7871', '#5e5b55')
RUBBER = ramp('#44403c', '#37332f', '#2a2724')
LEATHER = ramp('#7a5534', '#664529', '#523720')
INK = hx('#1d1b1a')
BLACK = ramp('#2f2d2b', '#252321', '#1c1a19')
GREEN = hx('#3f7a3a')
RED = ramp('#8e3a2e', '#6f2c23')
WOOD = ramp('#5a4029', '#4a3422', '#3a281a')
IRON = ramp('#d8d8d8', '#b2b2b2', '#8a8a8a', '#666666')
BONE = ramp('#e4ddc8', '#cfc6ac', '#b0a68a', '#857c62')
SOCKET = hx('#2a211b')
HAIR = ramp('#2e2620', '#241e19')

RANKS = ['volunteer', 'hunter', 'old_guard', 'reformist', 'captain']
# The chest numbers, by rank and face; the panel's 15, 2 and 8 among them.
NUMBERS = {'volunteer': [15, 2, 8], 'hunter': [23, 11, 6], 'old_guard': [1, 3, 9],
           'reformist': [40, 27, 34], 'captain': [5, 10, 12]}

DIGITS = {
    '0': ['111', '101', '101', '101', '111'], '1': ['010', '110', '010', '010', '111'],
    '2': ['111', '001', '111', '100', '111'], '3': ['111', '001', '111', '001', '111'],
    '4': ['101', '101', '111', '001', '001'], '5': ['111', '100', '111', '001', '111'],
    '6': ['111', '100', '111', '101', '111'], '7': ['111', '001', '010', '010', '010'],
    '8': ['111', '101', '111', '101', '111'], '9': ['111', '101', '111', '001', '111'],
}


def faces(u, v, w, h, d):
    """A cube's six faces on the sheet, Minecraft's box layout: {name: (x, y, width, height)}."""
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d),
            'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
            'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}


# The model's cubes and their sheet offsets: these must match MilitiaModel.
HELMET = faces(0, 0, 10, 9, 10)
CREST = faces(40, 0, 6, 2, 5)
RESPIRATOR = faces(40, 7, 4, 3, 2)
BODY = faces(0, 19, 10, 12, 6)
MANTLE = faces(64, 0, 12, 4, 8)
ARM = faces(32, 19, 4, 12, 4)
LEG = faces(48, 19, 4, 12, 5)
HOSE_C = faces(66, 19, 2, 6, 2)


class Sheet:
    def __init__(self, w, h):
        self.img = Image.new('RGBA', (w, h), (0, 0, 0, 0))

    def px(self, x, y, c):
        self.img.putpixel((x, y), c)


def shade(sheet, part, rmp, seed, grime=0.0):
    """Flat fill lit from above: tops a step lighter, undersides and the lowest rows a step darker, a little grain."""
    for name, (x, y, w, h) in part.items():
        base = {'top': 0, 'bottom': 2}.get(name, 1)
        for j in range(h):
            for i in range(w):
                t = base
                if name not in ('top', 'bottom') and j == h - 1 and h > 3:
                    t += 1
                r = hsh(x + i, y + j, seed)
                if r < 0.05:
                    t -= 1
                elif r > 0.95:
                    t += 1
                if grime and name not in ('top',) and hsh(x + i, y + j, seed + 7) < grime * (0.2 + j / max(h, 1)):
                    t += 1
                sheet.px(x + i, y + j, rmp[max(0, min(len(rmp) - 1, t))])


def band(sheet, part, rows, rmp, seed):
    for name in ('right', 'front', 'left', 'back'):
        x, y, w, h = part[name]
        for j in rows:
            for i in range(w):
                sheet.px(x + i, y + j, rmp[0 if hsh(x + i, y + j, seed) < 0.75 else 1])


def number(sheet, face, n, top):
    x, y, w, h = face
    s = str(n)
    width = len(s) * 3 + (len(s) - 1)
    x0 = x + (w - width + 1) // 2
    for k, ch in enumerate(s):
        for j, row in enumerate(DIGITS[ch]):
            for i, bit in enumerate(row):
                if bit == '1':
                    sheet.px(x0 + k * 4 + i, y + top + j, INK)


def suit(rank, face):
    seed = RANKS.index(rank) * 31 + face * 7 + 3
    sh = Sheet(128, 64)
    cloth = GRIMY if rank == 'old_guard' else SUIT
    grime = 0.22 if rank == 'old_guard' else 0.04

    # The helmet: a box a size up from the head, a seam above the goggles, the goggles, the respirator's plate.
    shade(sh, HELMET, HELM, seed + 1, grime * 0.6)
    fx, fy, fw, fh = HELMET['front']
    for i in range(1, 9):
        sh.px(fx + i, fy + 2, FRAME[1])
        sh.px(fx + i, fy + 5, FRAME[1])
    for j in (3, 4):
        sh.px(fx + 1, fy + j, FRAME[1])
        sh.px(fx + 8, fy + j, FRAME[1])
        sh.px(fx + 4, fy + j, FRAME[0])
        sh.px(fx + 5, fy + j, FRAME[0])
        for i in (2, 3, 6, 7):
            sh.px(fx + i, fy + j, LENS[1 if j == 3 else 2])
    if rank == 'old_guard' and face == 1:
        sh.px(fx + 6, fy + 3, FRAME[0])  # a cracked lens
    else:
        sh.px(fx + 2, fy + 3, LENS[0])  # the glint
        sh.px(fx + 6, fy + 3, LENS[0])
    for side in ('right', 'left'):
        x, y, w, h = HELMET[side]
        for i in range(w):
            sh.px(x + i, y + 2, HELM[2])  # the seam carries round
        for j in (6, 7):  # the filter's boss on each cheek
            sh.px(x + w // 2 - 1, y + j, FRAME[0])
            sh.px(x + w // 2, y + j, FRAME[1])
    x, y, w, h = HELMET['back']
    for i in range(w):
        sh.px(x + i, y + 2, HELM[2])

    # The crown box: two dark vents on its face. The captain's is black.
    shade(sh, CREST, BLACK if rank == 'captain' else HELM, seed + 2)
    x, y, w, h = CREST['front']
    sh.px(x + 1, y + 1, LENS[2] if rank != 'captain' else HELM[1])
    sh.px(x + 4, y + 1, LENS[2] if rank != 'captain' else HELM[1])

    # The respirator: a grey frame round three dark slots.
    shade(sh, RESPIRATOR, FRAME, seed + 3)
    x, y, w, h = RESPIRATOR['front']
    for j in range(h):
        for i in range(w):
            edge = j == 0 or j == h - 1 or i == 0 or i == w - 1
            sh.px(x + i, y + j, FRAME[0] if edge else (RUBBER[2] if (i + j) % 2 else RUBBER[1]))

    # The body: the suit, a seam at the waist, the number on the chest and the back.
    shade(sh, BODY, cloth, seed + 4, grime)
    for side in ('front', 'back', 'right', 'left'):
        x, y, w, h = BODY[side]
        for i in range(w):
            sh.px(x + i, y + 11, cloth[3])
    n = NUMBERS[rank][face]
    number(sh, BODY['front'], n, 5)
    number(sh, BODY['back'], n, 4)

    # The cowl over the shoulders: the suit's colour, its hem a step darker, a seam down the front.
    shade(sh, MANTLE, cloth, seed + 5, grime * 0.5)
    for side in ('front', 'back', 'right', 'left'):
        x, y, w, h = MANTLE[side]
        for i in range(w):
            sh.px(x + i, y + h - 1, cloth[2])
    x, y, w, h = MANTLE['front']
    for j in range(h - 1):
        sh.px(x + w // 2 - 1, y + j, cloth[2])

    # The arms: the suit, the gloves. Armbands for the captain (black) and a reformist (the green cross).
    shade(sh, ARM, cloth, seed + 6, grime)
    band(sh, ARM, (9, 10, 11), LEATHER if rank == 'hunter' else RUBBER, seed + 8)
    x, y, w, h = ARM['bottom']
    for j in range(h):
        for i in range(w):
            sh.px(x + i, y + j, (LEATHER if rank == 'hunter' else RUBBER)[1])
    if rank == 'captain':
        band(sh, ARM, (3, 4), BLACK, seed + 9)
    if rank == 'reformist':
        band(sh, ARM, (2, 3, 4), ramp('#e8e6e1', '#d6d3cc'), seed + 9)
        x, y, w, h = ARM['right']
        for (i, j) in ((1, 3), (2, 3), (1, 2), (1, 4)):
            sh.px(x + i + 0, y + j, GREEN)
        x, y, w, h = ARM['front']
        for (i, j) in ((1, 3), (2, 3), (2, 2), (2, 4)):
            sh.px(x + i, y + j, GREEN)

    # The legs: the suit to the shin, rubber boots below.
    shade(sh, LEG, cloth, seed + 10, grime)
    band(sh, LEG, (8, 9, 10, 11), RUBBER, seed + 11)
    x, y, w, h = LEG['bottom']
    for j in range(h):
        for i in range(w):
            sh.px(x + i, y + j, RUBBER[2])
    for side in ('right', 'front', 'left', 'back'):
        x, y, w, h = LEG[side]
        for i in range(w):
            sh.px(x + i, y + 7, RUBBER[0])  # the boot's turned-down top

    # The hoses: corrugated, light and dark rings in turn.
    for name, (x, y, w, h) in HOSE_C.items():
        for j in range(h):
            for i in range(w):
                c = HOSE[0] if name == 'top' else HOSE[2] if name == 'bottom' else HOSE[1 if j % 2 == 0 else 2]
                sh.px(x + i, y + j, c)
    return sh.img


def spear():
    """The held spear's 16x16 sheet: the shaft, the blade, and the impaled head's faces (5x5: front, sides, back,
    crown, the cut neck). The head is a sorcerer's skull, picked nearly clean [CANON: the panel's spears]."""
    sh = Sheet(16, 16)
    for j in range(16):
        sh.px(0, j, WOOD[0 if hsh(0, j, 5) < 0.6 else 1])
        sh.px(1, j, WOOD[1 if hsh(1, j, 5) < 0.6 else 2])
    for j in range(8):
        for i in range(2, 4):
            sh.px(i, j, IRON[0] if i == 2 and j < 6 else IRON[1] if j < 6 else IRON[2])
    for j in range(8, 12):
        sh.px(2, j, IRON[2])
        sh.px(3, j, IRON[3])
    for (u, v) in ((4, 0), (9, 0), (4, 5), (9, 5), (4, 10)):
        for j in range(5):
            for i in range(5):
                sh.px(u + i, v + j, BONE[1 if hsh(u + i, v + j, 9) < 0.7 else 2])
    # The face: sockets, the nose, the teeth, the jaw's shadow.
    for (i, j) in ((1, 1), (3, 1), (1, 2), (3, 2)):
        sh.px(4 + i, j, SOCKET)
    sh.px(6, 3, BONE[3])
    for i in (1, 2, 3):
        sh.px(4 + i, 4, BONE[3] if i != 2 else SOCKET)
    # Rags of hair on the crown and the back.
    for (u, v) in ((9, 5), (4, 5)):
        for i in range(5):
            if hsh(u + i, v, 4) < 0.6:
                sh.px(u + i, v, HAIR[0])
            if hsh(u + i, v + 1, 4) < 0.3:
                sh.px(u + i, v + 1, HAIR[1])
    # The cut neck, and blood down the shaft below it.
    for j in range(5):
        for i in range(5):
            sh.px(4 + i, 10 + j, RED[(i + j) % 2])
    sh.px(0, 9, RED[1])
    sh.px(1, 10, RED[1])
    return sh.img


def icon():
    """The inventory icon (the held model is too thin to read at slot size): the spear on the diagonal, the skull on it."""
    sh = Sheet(16, 16)
    for x in range(0, 11):
        y = 15 - x
        sh.px(x, y, WOOD[1])
        if y - 1 >= 0:
            sh.px(x, y - 1, WOOD[0] if x % 3 else WOOD[2])
    for k, (x, y) in enumerate(((11, 4), (12, 3), (13, 2), (14, 1))):
        sh.px(x, y, IRON[1])
        sh.px(x, y - 1, IRON[0])
        sh.px(x + 1, y, IRON[2])
    sh.px(15, 0, IRON[0])
    for (x, y) in ((10, 5), (11, 5)):
        sh.px(x, y, IRON[3])  # the socket of the blade
    # The skull, stuck on below the blade.
    for j in range(4):
        for i in range(4):
            sh.px(6 + i, 5 + j, BONE[1 if (i + j) % 3 else 0])
    for i in range(4):
        sh.px(6 + i, 9, BONE[3])
    sh.px(5, 6, BONE[3])
    sh.px(5, 7, BONE[3])
    sh.px(10, 6, BONE[2])
    sh.px(7, 6, SOCKET)
    sh.px(9, 6, SOCKET)
    sh.px(8, 8, SOCKET)
    for i in range(4):
        sh.px(6 + i, 4, HAIR[0] if i % 2 == 0 else BONE[2])
    sh.px(7, 10, RED[0])
    sh.px(6, 11, RED[1])
    return sh.img


def box(frm, to, uv):
    """An element whose six faces take the given [u0, v0, u1, v1] windows (dict of face -> uv)."""
    return {'from': frm, 'to': to, 'faces': {f: {'uv': u, 'texture': '#spear'} for f, u in uv.items()}}


def spear_held():
    shaft = {f: [0, 0, 1, 16] for f in ('north', 'south', 'east', 'west')}
    shaft.update({'up': [0, 0, 1, 1], 'down': [0, 15, 1, 16]})
    blade = {f: [2, 0, 4, 8] for f in ('north', 'south', 'east', 'west')}
    blade.update({'up': [2, 0, 4, 1], 'down': [2, 7, 4, 8]})
    head = {'north': [4, 0, 9, 5], 'east': [9, 0, 14, 5], 'west': [9, 0, 14, 5], 'south': [4, 5, 9, 10],
            'up': [9, 5, 14, 10], 'down': [4, 10, 9, 15]}
    return {
        'gui_light': 'front',
        'textures': {'spear': 'dorohedoro:item/militia_spear', 'particle': 'dorohedoro:item/militia_spear'},
        'elements': [
            box([7.5, -16, 7.5], [8.5, 0, 8.5], shaft),
            box([7.5, 0, 7.5], [8.5, 16, 8.5], shaft),
            box([7.5, 16, 7.5], [8.5, 25, 8.5], shaft),
            box([7, 25, 7.5], [9, 30, 8.5], blade),
            box([7.5, 30, 7.5], [8.5, 32, 8.5], blade),
            box([5.5, 17, 5.5], [10.5, 22, 10.5], head),
        ],
        'display': {
            # Held upright: after the hand's own turn (ItemInHandLayer), +90 about x stands the shaft on end, its foot near
            # the ground, the impaled head's face forward; +z here is up.
            'thirdperson_righthand': {'rotation': [90, 0, 0], 'translation': [0, 0, 8], 'scale': [0.85, 0.85, 0.85]},
            'thirdperson_lefthand': {'rotation': [90, 0, 0], 'translation': [0, 0, 8], 'scale': [0.85, 0.85, 0.85]},
            'firstperson_righthand': {'rotation': [0, -90, 20], 'translation': [-1, -1, 0], 'scale': [0.45, 0.45, 0.45]},
            'firstperson_lefthand': {'rotation': [0, 90, -20], 'translation': [1, -1, 0], 'scale': [0.45, 0.45, 0.45]},
        },
    }


def spear_variant(parent, tilt, along, first=None):
    """A held pose of the spear: the held model turned by {@code tilt} degrees about x (the hand's pitch, so the shaft
    lies level) and slid {@code along} pixels toward its tip, so the hand grips it a third of the way up."""
    import math
    t = math.radians(tilt)
    move = [0, round(along * math.cos(t), 2), round(along * math.sin(t), 2)]
    third = {'rotation': [tilt, 0, 0], 'translation': move, 'scale': [0.85, 0.85, 0.85]}
    display = {'thirdperson_righthand': third, 'thirdperson_lefthand': third}
    if first:
        # First person, mirrored for the left hand.
        r, t = first
        display['firstperson_righthand'] = {'rotation': r, 'translation': t, 'scale': [0.45, 0.45, 0.45]}
        display['firstperson_lefthand'] = {'rotation': [r[0], -r[1], -r[2]], 'translation': [-t[0], t[1], t[2]],
                                           'scale': [0.45, 0.45, 0.45]}
    return {'parent': parent, 'display': display}


FLAT = {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'dorohedoro:item/militia_spear_icon'}}


def separate(held):
    """The item as the game sees it: the held model in the hands, the flat icon in the inventory, on the ground, in frames."""
    return {'loader': 'neoforge:separate_transforms', 'base': {'parent': 'dorohedoro:item/' + held},
            'perspectives': {'gui': FLAT, 'ground': FLAT, 'fixed': FLAT}}


def spear_models():
    """Every model file of the spear: upright at rest, level in a member's guard (MilitiaModel.GUARD, -0.9 rad), over
    the shoulder while a player draws it (the arm straight up). The pose comes from dorohedoro:spear_pose."""
    top = separate('militia_spear_held')
    top['overrides'] = [{'predicate': {'dorohedoro:spear_pose': 0.5}, 'model': 'dorohedoro:item/militia_spear_lowered'},
                        {'predicate': {'dorohedoro:spear_pose': 1.0}, 'model': 'dorohedoro:item/militia_spear_raised'}]
    return {
        'militia_spear': top,
        'militia_spear_held': spear_held(),
        'militia_spear_lowered': separate('militia_spear_lowered_held'),
        'militia_spear_lowered_held': spear_variant('dorohedoro:item/militia_spear_held', -51.57, 6),
        'militia_spear_raised': separate('militia_spear_raised_held'),
        # First person the draw (vanilla's trident wind-up) would throw the head up into the eye: turned instead so the
        # tip points ahead just right of the crosshair, the shaft running back to the lower right corner (fitted against
        # ItemInHandRenderer's SPEAR transform).
        'militia_spear_raised_held': spear_variant('dorohedoro:item/militia_spear_held', -180, 6, ([0, -60, 15], [2, -3, -6])),
    }


# ------------------------------------------------------------------------------------------------- the wearables
# The masks and coats wear the suit's own model (MilitiaWearables) and so its own sheet: each rank's first suit is its
# armour layer. The trousers keep vanilla's leggings shape (64x32), drawn as the suit's legs and boots.

LEG_FACES = faces(0, 16, 4, 12, 4)
WAIST = faces(16, 16, 8, 12, 4)


def trousers():
    sh = Sheet(64, 32)
    shade(sh, LEG_FACES, SUIT, 71, 0.04)
    for name in ('right', 'front', 'left', 'back'):
        x, y, w, h = LEG_FACES[name]
        for j in range(8, 12):
            for i in range(w):
                sh.px(x + i, y + j, RUBBER[0 if hsh(x + i, y + j, 72) < 0.75 else 1])
        for i in range(w):
            sh.px(x + i, y + 7, RUBBER[0])
    x, y, w, h = LEG_FACES['bottom']
    for j in range(h):
        for i in range(w):
            sh.px(x + i, y + j, RUBBER[2])
    # The waist: the suit's lower rows under the coat, its seam.
    for name in ('right', 'front', 'left', 'back'):
        x, y, w, h = WAIST[name]
        for j in range(7, 12):
            for i in range(w):
                sh.px(x + i, y + j, SUIT[1] if hsh(x + i, y + j, 73) < 0.9 else SUIT[2])
        for i in range(w):
            sh.px(x + i, y + 11, SUIT[3])
    return sh.img


# Icons, 16x16, in vanilla's armour silhouettes: a dark outline, lit from the top left. Keys: k outline, s suit light,
# S suit, d suit shadow, H helmet, h helmet shade, C crown box, L lens, l glint, R respirator frame, r slot, O hose,
# o hose shade, B boot, b boot shade, N the number's ink.
MASK_ICON = [
    '................',
    '.....kkkkkk.....',
    '.....kCCCCk.....',
    '..kkkkkkkkkkkk..',
    '..kHHHHHHHHHHk..',
    '..khhhhhhhhhhk..',
    '..kHlLHHHHlLHk..',
    '..kHLLHHHHLLHk..',
    '..kHHHHHHHHHHk..',
    '..kHHHRRRRHHHk..',
    '..kHHHRrrRHHHk..',
    '..kHHHRRRRHHhk..',
    '..kkOkkkkkkOkk..',
    '...kOk....kOk...',
    '...kok....kok...',
    '...kkk....kkk...',
]
COAT_ICON = [
    '................',
    '.kkkkk....kkkkk.',
    'kSsssskkkksssSdk',
    'ksSSSSSSSSSSSSdk',
    'ksSOSSSSSSSSOSdk',
    'kssOSSSSSSSSOSdk',
    'kkkoSSSSSSSSokkk',
    '..ksSSSSSSSSdk..',
    '..ksSSSSSSSSdk..',
    '..ksSSSSSSSSdk..',
    '..ksSSSSSSSSdk..',
    '..ksSSSSSSSSdk..',
    '..ksSSSSSSSSdk..',
    '..ksSSSSSSSSdk..',
    '..kddddddddddk..',
    '..kkkkkkkkkkkk..',
]
LEGS_ICON = [
    '................',
    '..kkkkkkkkkkkk..',
    '..ksssssssssdk..',
    '..ksSSSSSSSSdk..',
    '..ksSSSkkSSSdk..',
    '..ksSSk..kSSdk..',
    '..ksSSk..kSSdk..',
    '..ksSSk..kSSdk..',
    '..ksSdk..ksSdk..',
    '..ksSdk..ksSdk..',
    '..kBBBk..kBBBk..',
    '..kBBbk..kBBbk..',
    '..kBBbk..kBBbk..',
    '..kBBbk..kBBbk..',
    '..kkkkk..kkkkk..',
    '................',
]


def paint(rows, keys):
    sh = Sheet(16, 16)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                sh.px(x, y, keys[ch])
    return sh


def icon_keys(rank):
    cloth = GRIMY if rank == 'old_guard' else SUIT
    return {'k': hx('#2b2826'), 's': cloth[0], 'S': cloth[1], 'd': cloth[3], 'H': HELM[1], 'h': HELM[2],
            'C': BLACK[0] if rank == 'captain' else HELM[0], 'L': LENS[1], 'l': LENS[0], 'R': FRAME[0], 'r': RUBBER[2],
            'O': HOSE[1], 'o': HOSE[2], 'B': RUBBER[0], 'b': RUBBER[1], 'N': INK}


def mask_icon(rank):
    return paint(MASK_ICON, icon_keys(rank)).img


def coat_icon(rank):
    sh = paint(COAT_ICON, icon_keys(rank))
    n = str(NUMBERS[rank][0])
    width = len(n) * 3 + len(n) - 1
    x0 = 3 + (10 - width + 1) // 2
    for k, ch in enumerate(n):
        for j, row in enumerate(DIGITS[ch]):
            for i, bit in enumerate(row):
                if bit == '1':
                    sh.px(x0 + k * 4 + i, 8 + j, INK)
    # The rank's marks on the sleeves: the captain's black bands, a reformist's green cross, a hunter's leather.
    if rank == 'captain':
        for x in (1, 2, 13, 14):
            sh.px(x, 4, BLACK[0])
    elif rank == 'reformist':
        sh.px(2, 4, GREEN)
        sh.px(13, 4, GREEN)
    elif rank == 'hunter':
        for x in (1, 2, 13, 14):
            sh.px(x, 5, LEATHER[0])
    return sh.img


def legs_icon():
    return paint(LEGS_ICON, icon_keys('volunteer')).img


def save(img, rel):
    dest = os.path.join(OUT, os.path.basename(rel)) if OUT else os.path.join(ASSETS, rel)
    os.makedirs(os.path.dirname(dest), exist_ok=True)
    img.save(dest)


def main():
    sheet = Image.new('RGBA', (128 * 5, 64 * 3), (0, 0, 0, 0))
    for ri, rank in enumerate(RANKS):
        for f in range(3):
            img = suit(rank, f)
            save(img, os.path.join('textures', 'entity', 'militia', f'{rank}_{f}.png'))
            sheet.paste(img, (ri * 128, f * 64))
    for rank in RANKS:
        save(suit(rank, 0), os.path.join('textures', 'models', 'armor', f'militia_{rank}_layer_1.png'))
        save(mask_icon(rank), os.path.join('textures', 'item', f'militia_{rank}_mask.png'))
        save(coat_icon(rank), os.path.join('textures', 'item', f'militia_{rank}_coat.png'))
    save(trousers(), os.path.join('textures', 'models', 'armor', 'militia_trousers_layer_2.png'))
    save(legs_icon(), os.path.join('textures', 'item', 'militia_trousers.png'))
    save(spear(), os.path.join('textures', 'item', 'militia_spear.png'))
    save(icon(), os.path.join('textures', 'item', 'militia_spear_icon.png'))
    for name, model in spear_models().items():
        dest = os.path.join(OUT, name + '.json') if OUT else os.path.join(ASSETS, 'models', 'item', name + '.json')
        with open(dest, 'w', newline='\n', encoding='utf-8') as fh:
            fh.write(json.dumps(model, indent=2) + '\n')
    if OUT:
        sheet.resize((sheet.width * 3, sheet.height * 3), Image.NEAREST).save(os.path.join(OUT, 'militia-sheet-3x.png'))
    print('wrote 15 militia suits, the spear\'s textures and its models')


if __name__ == '__main__':
    main()
