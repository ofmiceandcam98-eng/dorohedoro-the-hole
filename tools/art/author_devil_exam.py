"""Author the Devil Exam's art: Hell's own (the giant bat, the church fruit on its tree) and the proposals that wait for
the owner's yes (the training suit, the certificate, the two foods, the player's horns and tail).

Everything starts from the vanilla texture it stands beside. The giant bat uses the vanilla bat's thirteen colors and its
sheet's idiom (fur lit from above, purple in the ears, pale bones over a dark membrane) on a body drawn at its own size,
so its pixels are the game's pixels and not the small bat's blown up. The church fruit is the cocoa pod's three stages,
ramp for ramp, in soot, bruise and blood.

    py tools/art/author_devil_exam.py <vanilla textures root> <out folder> [--proposals <folder>] [--sheet <preview.png>]

The vanilla root is the folder holding item/, block/, models/ and entity/ (from the client jar:
assets/minecraft/textures). <out folder> gets entity/giant_bat.png and block/church_fruit_stage*.png, which go into the
mod's textures. --proposals writes the rest elsewhere: copy those in only once the owner has approved the sheet.
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont


def load(vanilla, path):
    return Image.open(os.path.join(vanilla, path)).convert('RGBA')


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def noise(x, y, seed=0):
    n = (x * 374761393 + y * 668265263 + seed * 974634777) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


# ---------------------------------------------------------------------------------------------------------- the bat

def bat_palette(vanilla):
    """The vanilla bat's own colors: five furs from dark to light, three purples, white and black."""
    im = load(vanilla, 'entity/bat.png')
    seen = {im.getpixel((x, y))[:3] for x in range(im.width) for y in range(im.height) if im.getpixel((x, y))[3]}
    purple = sorted((c for c in seen if c[2] > c[1] + 15), key=lum)
    fur = sorted((c for c in seen if c not in purple and c not in ((255, 255, 255), (0, 0, 0))), key=lum)
    assert len(purple) == 3 and len(fur) >= 5, (purple, fur)
    ramp = [fur[0], fur[len(fur) // 3], fur[-3], fur[-2], fur[-1]]
    return ramp, purple


FACE = ["MMLMMMLMM",
        "MLMMLMMLM",
        "KKMMDMMKK",
        "WBKDDDKBW",
        "BBKDDDKBB",
        "MKDDDDDKM",
        "DMDDDDDMD"]
SNOUT = ["MPQPM",
         "KKKKK",
         "WKRKW"]
EAR = ["..MM...",
       ".MMMM..",
       ".MPPMM.",
       "MMPPPM.",
       "MPPpPMM",
       "MPPppPM",
       "MPpppPM",
       "MMpppPM",
       ".MMppMM",
       "..MMMM."]


def bat(vanilla):
    fur, purple = bat_palette(vanilla)
    k, d, m, l, h = fur
    key = {'K': k, 'D': d, 'M': m, 'L': l, 'H': h, 'P': purple[0], 'p': purple[1], 'Q': purple[2],
           'W': (255, 255, 255), 'B': (0, 0, 0), 'R': purple[0]}
    im = Image.new('RGBA', (128, 64), (0, 0, 0, 0))

    def put(x, y, c):
        im.putpixel((x, y), c + (255,))

    def pelt(x0, y0, w, hh, seed, dark=0.0):
        """Fur lit from above: light tufts high on the face, dark ones low, in short vertical strokes."""
        for y in range(hh):
            for x in range(w):
                stroke = noise(x, y // 2, seed)
                t = (y + 0.5) / hh * 2.6 + stroke * 1.7 + dark
                put(x0 + x, y0 + y, l if t < 0.95 else m if t < 2.2 else d if t < 3.3 else k)

    def box(u, v, w, hh, dd, seed, dark=0.0):
        """All six faces of a box, in the layout every vanilla model uses."""
        pelt(u + dd, v, w, dd, seed, -0.6 + dark)                       # top
        for y in range(dd):
            for x in range(w):
                put(u + dd + w + x, v + y, k if noise(x, y, seed + 9) < 0.6 else d)   # bottom
        pelt(u, v + dd, dd, hh, seed + 1, 0.3 + dark)
        pelt(u + dd, v + dd, w, hh, seed + 2, dark)
        pelt(u + dd + w, v + dd, dd, hh, seed + 3, 0.3 + dark)
        pelt(u + 2 * dd + w, v + dd, w, hh, seed + 4, 0.15 + dark)

    def grid(rows, x0, y0, flip=False):
        for y, row in enumerate(rows):
            for x, ch in enumerate(row[::-1] if flip else row):
                if ch != '.':
                    put(x0 + x, y0 + y, key[ch])

    box(0, 0, 8, 12, 6, 11)
    # The belly: a paler, thinner coat down the middle of the front.
    for y in range(12):
        half = 2 if 2 <= y <= 8 else 1
        for x in range(4 - half, 4 + half):
            put(6 + x, 6 + y, m if noise(x, y, 77) < 0.55 else l if y < 7 else d)
    box(0, 18, 9, 7, 7, 23, -0.2)
    grid(FACE, 7, 25)
    box(0, 32, 5, 3, 2, 31, 0.4)
    grid(SNOUT, 2, 34)
    box(0, 38, 10, 4, 8, 41, -0.7)                                         # the ruff
    for x in range(36):                                                    # its lower edge hangs in tufts
        if noise(x, 0, 5) < 0.45:
            im.putpixel((x, 49), (0, 0, 0, 0))
    for v, flip in ((0, False), (10, True)):
        grid(EAR, 36, v, flip)
        for y, row in enumerate(EAR):
            for x, ch in enumerate(row[::-1] if not flip else row):
                if ch != '.':
                    put(43 + x, v + y, l if y < 2 else m if noise(x, y, 61) < 0.6 else d)
    # The feet: three toes a side.
    for face in range(2):
        for x in range(7):
            put(16 + face * 7 + x, 32, d if x != 3 else k)
            if x in (0, 2, 4, 6):
                put(16 + face * 7 + x, 33, k)
                put(16 + face * 7 + x, 34, h)

    def wing(w, hh, bones, edge):
        """One wing panel, its joint on the right: membrane, then bones over it, then the scalloped edge cut away."""
        panel = {}
        for x in range(w):
            for y in range(hh):
                if edge(x) >= y >= top(x, w):
                    t = (y - top(x, w)) / max(1, edge(x) - top(x, w)) + noise(x // 2, y // 2, 91) * 0.35
                    panel[x, y] = d if t < 0.75 else k
        for pts, tip in bones:
            for (ax, ay), (bx, by) in zip(pts, pts[1:]):
                steps = max(abs(bx - ax), abs(by - ay), 1)
                for i in range(steps + 1):
                    p = (round(ax + (bx - ax) * i / steps), round(ay + (by - ay) * i / steps))
                    if 0 <= p[0] < w and 0 <= p[1] < hh:
                        panel[p] = l if i < steps * 0.7 or not tip else m
            if tip:
                panel[pts[-1]] = h
        return panel

    def top(x, w):
        return 0 if w == 6 else max(0, 3 - (w - 1 - x) // 2) if x > w - 7 else 0

    def inner_edge(x):
        return 14 + (x * 3) // 5

    ends = [(1, 12), (6, 18), (11, 17)]

    def outer_edge(x):
        """Scallops: the skin hangs between one finger's end and the next."""
        points = [(0, 8)] + ends + [(16, 15)]
        for (ax, ay), (bx, by) in zip(points, points[1:]):
            if ax <= x <= bx:
                f = (x - ax) / (bx - ax)
                sag = 4 * f * (1 - f) * 3.2
                return int(ay + (by - ay) * f - sag)
        return 15

    inner = wing(6, 18, [([(5, 1), (0, 0)], False), ([(5, 2), (0, 1)], False), ([(2, 1), (3, 14)], False)], inner_edge)
    outer = wing(16, 20, [([(15, 3), (9, 1), (1, 0)], False), ([(15, 4), (9, 2), (3, 1)], False), ([(12, 2), (11, 17)], True),
                          ([(11, 2), (6, 18)], True), ([(10, 2), (4, 6), (1, 12)], True)], outer_edge)
    outer[1, 0] = outer[0, 0] = h
    outer[0, 1] = h
    for panel, w, u, v in ((inner, 6, 52, 0), (outer, 16, 64, 0)):
        rise = 18 if w == 6 else 20
        for (x, y), c in panel.items():
            put(u + x, v + y, c)                         # right wing, front
            put(u + w + (w - 1 - x), v + y, c)           # right wing, back: the same outline seen from behind
            put(u + (w - 1 - x), v + rise + y, c)        # left wing
            put(u + w + x, v + rise + y, c)
    return im


# ---------------------------------------------------------------------------------------------------------- the fruit

FRUIT_RAMPS = [
    [(30, 30, 26), (47, 48, 40), (66, 66, 54), (90, 88, 71)],                                   # soot
    [(34, 22, 28), (56, 33, 42), (82, 45, 55), (112, 63, 70)],                                  # bruise
    [(48, 10, 14), (84, 14, 18), (124, 24, 24), (164, 44, 36), (200, 84, 62), (226, 134, 98)],  # blood
]


def ramp_map(im, ramp):
    """Every color of the source goes to the ramp by its place in the source's own order of brightness."""
    colors = sorted({im.getpixel((x, y))[:3] for x in range(im.width) for y in range(im.height) if im.getpixel((x, y))[3]}, key=lum)
    to = {c: ramp[min(len(ramp) - 1, i * len(ramp) // len(colors))] for i, c in enumerate(colors)}
    out = im.copy()
    for x in range(im.width):
        for y in range(im.height):
            p = im.getpixel((x, y))
            if p[3]:
                out.putpixel((x, y), to[p[:3]] + (p[3],))
    return out


def fruit(vanilla, stage):
    im = ramp_map(load(vanilla, f'block/cocoa_stage{stage}.png'), FRUIT_RAMPS[stage])
    # The stalk is wood, whatever the fruit is doing.
    bark = [(38, 28, 22), (58, 43, 32), (76, 58, 43)]
    for x in range(12, 16):
        for y in range(4):
            p = im.getpixel((x, y))
            if p[3]:
                im.putpixel((x, y), bark[min(2, int(lum(p) / 60))] + (255,))
    return im


# ------------------------------------------------------------------------------------------ proposals: the items

# Cold, dark pig iron: heavier than vanilla's iron, bluer and flatter than its netherite.
IRON = [(23, 24, 27), (41, 42, 47), (60, 62, 68), (77, 80, 87), (95, 98, 106), (121, 124, 132), (163, 166, 173)]
STRAP = [(52, 32, 20), (78, 50, 31), (104, 70, 44)]
WAX = [(74, 10, 12), (122, 20, 20), (168, 44, 36)]
MEAT = [(26, 7, 16), (52, 16, 34), (82, 21, 46), (116, 30, 58), (142, 46, 72), (166, 70, 88), (188, 100, 110), (210, 142, 144)]
HORN = [(24, 20, 22), (38, 32, 34), (55, 47, 48), (76, 66, 64), (112, 100, 92)]


def index_map(im, ramp):
    """The source's shades in order, each to the ramp's shade of the same place."""
    colors = sorted({im.getpixel((x, y))[:3] for x in range(im.width) for y in range(im.height) if im.getpixel((x, y))[3]}, key=lum)
    out = im.copy()
    for x in range(im.width):
        for y in range(im.height):
            p = im.getpixel((x, y))
            if p[3]:
                i = colors.index(p[:3])
                out.putpixel((x, y), ramp[round(i * (len(ramp) - 1) / max(1, len(colors) - 1))] + (255,))
    return out


def dots(im, points, color):
    for x, y in points:
        if im.getpixel((x, y))[3]:
            im.putpixel((x, y), color + (255,))


def suit_icon(vanilla, piece):
    im = index_map(load(vanilla, f'item/iron_{piece}.png'), IRON)
    if piece == 'helmet':
        dots(im, [(5, 7), (10, 6)], IRON[6])                                    # rivets on the brow
        dots(im, [(4, 6), (4, 7), (11, 6), (11, 7)], IRON[1])
    elif piece == 'chestplate':
        dots(im, [(8, y) for y in range(7, 13)] + [(7, 11), (9, 11)], IRON[0])  # the church's cross
        dots(im, [(3, 3), (12, 3), (5, 12), (10, 12)], IRON[6])
        dots(im, [(5, 4), (5, 5), (10, 4), (10, 5)], STRAP[1])
    elif piece == 'leggings':
        dots(im, [(x, 9) for x in (4, 5, 6, 9, 10, 11)], STRAP[1])
        dots(im, [(4, 9), (11, 9)], STRAP[2])
        dots(im, [(5, 3), (10, 3)], IRON[6])
    else:
        dots(im, [(5, 6), (6, 6), (9, 6), (10, 6), (11, 6), (4, 6)], STRAP[1])
        dots(im, [(3, 10), (12, 10)], IRON[6])
    return im


def suit_layer(vanilla, layer):
    """The worn suit: iron's own plates and gaps in the dark iron, banded and riveted, the cross on the chest."""
    im = index_map(load(vanilla, f'models/armor/iron_layer_{layer}.png'), IRON[1:])
    if layer == 1:
        dots(im, [(x, y) for x in (23, 24) for y in range(21, 30)] + [(x, 27) for x in (21, 22, 25, 26)], IRON[0])
        dots(im, [(20, 21), (27, 21), (20, 27), (27, 27), (33, 21), (38, 21), (33, 27), (38, 27)], IRON[6])
        dots(im, [(x, 24) for x in range(28, 40)], STRAP[1])                    # the harness across the back
        dots(im, [(x, 25) for x in range(28, 40)], STRAP[0])
        dots(im, [(x, 23) for x in range(40, 56)], STRAP[1])
        dots(im, [(x, 28) for x in range(0, 16)], STRAP[1])
        dots(im, [(8, 9), (15, 9), (25, 9), (30, 9)], IRON[6])
    else:
        dots(im, [(x, 24) for x in range(0, 16)], STRAP[1])
        dots(im, [(x, 25) for x in range(0, 16)], STRAP[0])
        dots(im, [(5, 24), (13, 24)], STRAP[2])
    return im


def certificate(vanilla):
    im = load(vanilla, 'item/paper.png').copy()
    ink = (142, 132, 122)                                                       # two lines of writing, along the paper's tilt
    dots(im, [(6, 6), (7, 6), (8, 5), (9, 5), (4, 8), (5, 8), (6, 7), (7, 7), (6, 9), (7, 9)], ink)
    for y, row in enumerate(['0..0', '0120', '0110', '.00.']):                  # a wax seal with two horns
        for x, ch in enumerate(row):
            if ch != '.':
                im.putpixel((9 + x, 6 + y), WAX[int(ch)] + (255,))
    return im


FRUIT_ICON = [
    "................",
    ".........bB.....",
    "........bB......",
    ".......0b0......",
    ".....0012100....",
    "....013243210...",
    "...01354432210..",
    "...02454433210..",
    "...02454432210..",
    "...02344432210..",
    "...02343332110..",
    "...01233322110..",
    "....012332110...",
    ".....0122110....",
    "......00000.....",
    "................"]


def fruit_icon():
    ramp = FRUIT_RAMPS[2]
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(FRUIT_ICON):
        for x, ch in enumerate(row):
            if ch in 'bB':
                im.putpixel((x, y), ((58, 43, 32) if ch == 'b' else (92, 70, 50)) + (255,))
            elif ch != '.':
                im.putpixel((x, y), ramp[int(ch)] + (255,))
    return im


def horn_sheet(vanilla):
    """The horns and the tail, on the goat's sheet at the goat's own horn: the same strokes in a Devil's dark horn."""
    goat = load(vanilla, 'entity/goat/goat.png')
    im = Image.new('RGBA', goat.size, (0, 0, 0, 0))
    region = goat.crop((12, 55, 20, 64))
    im.paste(index_map(region, HORN), (12, 55))
    return im


def proposals(vanilla):
    out = {f'item/devil_training_{p}': suit_icon(vanilla, p) for p in ('helmet', 'chestplate', 'leggings', 'boots')}
    out['item/church_fruit'] = fruit_icon()
    out['item/devil_meat'] = index_map(load(vanilla, 'item/beef.png'), MEAT)
    out['item/devil_certificate'] = certificate(vanilla)
    out['models/armor/devil_training_armor_layer_1'] = suit_layer(vanilla, 1)
    out['models/armor/devil_training_armor_layer_2'] = suit_layer(vanilla, 2)
    out['entity/devil_look'] = horn_sheet(vanilla)
    return out


# ------------------------------------------------------------------------------------------ the preview sheet

def mat(rx, ry, rz):
    """Minecraft's model part rotation: z, then y, then x."""
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    return [[cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx],
            [sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx],
            [-sy, cy * sx, cy * cx]]


def apply(chain, p):
    """Through a part and its parents, innermost first."""
    for (ox, oy, oz), m in chain:
        p = tuple(sum(m[i][k] * p[k] for k in range(3)) + (ox, oy, oz)[i] for i in range(3))
    return p


def box_quads(tex, u, v, origin, size, chain, grow=0.0, mirror=False):
    """Every texel of a box as a quad in model space (y down, front toward -z), with its color and its side's light."""
    (x0, y0, z0), (w, h, d) = origin, size
    X0, X1, Y0, Y1, Z0, Z1 = x0 - grow, x0 + w + grow, y0 - grow, y0 + h + grow, z0 - grow, z0 + d + grow
    if mirror:
        X0, X1 = X1, X0
    lx, ly, lz = X1 - X0, Y1 - Y0, Z1 - Z0
    sides = [((u + d, v + d), w, h, lambda a, b: (X0 + a * lx, Y0 + b * ly, Z0), 1.0),
             ((u + 2 * d + w, v + d), w, h, lambda a, b: (X1 - a * lx, Y0 + b * ly, Z1), 0.86),
             ((u, v + d), d, h, lambda a, b: (X0, Y0 + b * ly, Z1 - a * lz), 0.72),
             ((u + d + w, v + d), d, h, lambda a, b: (X1, Y0 + b * ly, Z0 + a * lz), 0.72),
             ((u + d, v), w, d, lambda a, b: (X0 + a * lx, Y0, Z1 - b * lz), 1.08),
             ((u + d + w, v), w, d, lambda a, b: (X0 + a * lx, Y1, Z1 - b * lz), 0.55)]
    quads = []
    for (su, sv), nu, nv, at, light in sides:
        for i in range(nu):
            for j in range(nv):
                if su + i >= tex.width or sv + j >= tex.height:
                    continue
                c = tex.getpixel((su + i, sv + j))
                if c[3]:
                    corners = [at(a / nu, b / nv) for a, b in ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1))]
                    quads.append(([apply(chain, p) for p in corners], tuple(min(255, int(k * light)) for k in c[:3])))
    return quads


FLAT = mat(0, 0, 0)
LIMBS = [('head', (-4, -8, -4), (8, 8, 8), (0, 0, 0)), ('body', (-4, 0, -2), (8, 12, 4), (0, 0, 0)),
         ('right_arm', (-3, -2, -2), (4, 12, 4), (-5, 2, 0)), ('left_arm', (-1, -2, -2), (4, 12, 4), (5, 2, 0)),
         ('right_leg', (-2, 0, -2), (4, 12, 4), (-1.9, 12, 0)), ('left_leg', (-2, 0, -2), (4, 12, 4), (1.9, 12, 0))]
SKIN_UV = {'head': (0, 0), 'body': (16, 16), 'right_arm': (40, 16), 'left_arm': (32, 48), 'right_leg': (0, 16), 'left_leg': (16, 48)}
ARMOR_UV = {'head': (0, 0), 'body': (16, 16), 'right_arm': (40, 16), 'left_arm': (40, 16), 'right_leg': (0, 16), 'left_leg': (0, 16)}
ROOT, TIP, JOINTS = [0, 1, 2, 3, 4, 4], [0, 0, 0, 1, 2, 4], [0, 1, 2, 3, 4, 5]


def body_quads(skin):
    return [q for name, o, s, at in LIMBS for q in box_quads(skin, *SKIN_UV[name], o, s, [(at, FLAT)])]


def suit_quads(one, two):
    quads = []
    for name, o, s, at in LIMBS:
        mirror = name.startswith('left')
        if name in ('body', 'right_leg', 'left_leg'):
            quads += box_quads(two, *ARMOR_UV[name], o, s, [(at, FLAT)], 0.5, mirror)
        quads += box_quads(one, *ARMOR_UV[name], o, s, [(at, FLAT)], 1.0 if 'leg' not in name else 0.9, mirror)
    return quads


def look_quads(tex, step):
    """Horns and tail as DevilLookLayer builds them, standing still."""
    quads = []
    for side in (-1, 1):
        base = ((side * 2.8, -7.4, -1.5), mat(-0.15, 0, side * 0.6))
        quads += box_quads(tex, 12, 55, (-1, -ROOT[step], -1), (2, ROOT[step], 2), [base])
        if TIP[step]:
            quads += box_quads(tex, 12, 57, (-0.5, -TIP[step], -0.5), (1, TIP[step], 1), [((0, -ROOT[step] + 0.3, 0), mat(-0.1, 0, side * -0.65)), base])
    chain = []
    for i in range(JOINTS[step]):
        rx = 0.65 if i == 0 else 0.12 if i < 3 else 0.75
        chain = [((0, 10.5, 2) if i == 0 else (0, 4.7, 0), mat(rx, 0, 0))] + chain
        if i < 2:
            boxes = [((-1, 0, -1), (2, 5, 2))]
        elif i < 4:
            boxes = [((-0.5, 0, -0.5), (1, 5, 1))]
        else:
            boxes = [((-1.5, 0, -0.5), (3, 3, 1)), ((-0.5, 3, -0.5), (1, 1, 1))]
        for o, s in boxes:
            quads += box_quads(tex, 12, 55 if i < 2 else 57, o, s, chain)
    return quads


def draw_model(quads, yaw, pitch, scale, size, middle=6.0):
    """An orthographic picture of the quads, far ones first."""
    w, h = size
    im = Image.new('RGBA', size, (0, 0, 0, 0))
    pen = ImageDraw.Draw(im)
    turn, tilt = mat(0, yaw, 0), mat(pitch, 0, 0)
    seen = []
    for corners, color in quads:
        pts = [apply([((0, 0, 0), turn), ((0, 0, 0), tilt)], (x, y - middle, z)) for x, y, z in corners]
        seen.append((sum(p[2] for p in pts) / 4, [(w / 2 + p[0] * scale, h / 2 + p[1] * scale) for p in pts], color))
    for _, pts, color in sorted(seen, key=lambda q: -q[0]):
        pen.polygon(pts, fill=color + (255,))
    return im


def sheet(vanilla, art, path):
    ground, ink, quiet = (139, 139, 139), (24, 24, 24), (70, 70, 70)
    im = Image.new('RGB', (1500, 1530), ground)
    pen = ImageDraw.Draw(im)
    big, small = ImageFont.load_default(26), ImageFont.load_default(17)

    def put(pic, x, y, k=1):
        pic = pic.resize((pic.width * k, pic.height * k), Image.NEAREST)
        im.paste(pic, (x, y), pic)

    def title(y, text, note):
        pen.text((30, y), text, ink, big)
        pen.text((30, y + 34), note, quiet, small)

    title(20, 'Devil Exam: art waiting for your yes', 'Until then the game shows the vanilla stand-ins on the left of each pair. All of it is my design; the manga gives no plan for these items.')
    pairs = [('devil_training_helmet', 'netherite_helmet', 'Helmet'), ('devil_training_chestplate', 'netherite_chestplate', 'Chestplate'),
             ('devil_training_leggings', 'netherite_leggings', 'Leggings'), ('devil_training_boots', 'netherite_boots', 'Boots'),
             ('devil_certificate', 'paper', 'Certificate'), ('church_fruit', 'chorus_fruit', 'Church Fruit'), ('devil_meat', 'rabbit', 'Devil Meat')]
    for i, (ours, stand_in, name) in enumerate(pairs):
        x = 30 + (i % 4) * 365
        y = 105 + (i // 4) * 190
        pen.text((x, y), name, ink, small)
        put(load(vanilla, f'item/{stand_in}.png'), x, y + 28, 5)
        put(art[f'item/{ours}'], x + 100, y + 28, 8)
        put(art[f'item/{ours}'], x + 245, y + 28, 2)
    pen.text((30 + 3 * 365, 325), 'left: stand-in now', quiet, small)
    pen.text((30 + 3 * 365, 350), 'middle: proposed, enlarged', quiet, small)
    pen.text((30 + 3 * 365, 375), 'right: proposed, small', quiet, small)

    title(490, 'The training suit, worn', 'Left pair: the netherite stand-in. Right three: proposed.')
    skin = load(vanilla, 'entity/player/wide/steve.png')
    old = [load(vanilla, f'models/armor/netherite_layer_{n}.png') for n in (1, 2)]
    new = [art[f'models/armor/devil_training_armor_layer_{n}'] for n in (1, 2)]
    for i, (layers, yaw) in enumerate(((old, 0.5), (old, math.pi + 0.5), (new, 0.5), (new, -0.5), (new, math.pi + 0.5))):
        put(draw_model(body_quads(skin) + suit_quads(*layers), yaw, 0.2, 9, (280, 370), 8), 40 + i * 285, 555)

    title(945, 'Horns and tail, growing over the ten days (day 2, 4, 6, 8 and 10)', 'Top: from the front. Bottom: from behind. Far right: the goat-horn stand-in at full size.')
    for i in range(1, 7):
        tex, step = (art['entity/devil_look'], i) if i < 6 else (load(vanilla, 'entity/goat/goat.png'), 5)
        quads = body_quads(skin) + look_quads(tex, step)
        put(draw_model(quads, 0.45, 0.15, 7, (240, 250), 5), 10 + (i - 1) * 245, 1010)
        put(draw_model(quads, math.pi + 0.7, 0.15, 7, (240, 250), 8), 10 + (i - 1) * 245, 1260)
    im.save(path)


def main():
    args = sys.argv[1:]
    options = {}
    for flag in ('--proposals', '--sheet'):
        if flag in args:
            i = args.index(flag)
            options[flag] = args[i + 1]
            del args[i:i + 2]
    vanilla, out = args[0], args[1]
    os.makedirs(os.path.join(out, 'entity'), exist_ok=True)
    os.makedirs(os.path.join(out, 'block'), exist_ok=True)
    bat(vanilla).save(os.path.join(out, 'entity', 'giant_bat.png'))
    for stage in range(3):
        fruit(vanilla, stage).save(os.path.join(out, 'block', f'church_fruit_stage{stage}.png'))
    if options:
        art = proposals(vanilla)
        for name, im in art.items() if '--proposals' in options else ():
            path = os.path.join(options['--proposals'], name + '.png')
            os.makedirs(os.path.dirname(path), exist_ok=True)
            im.save(path)
        if '--sheet' in options:
            sheet(vanilla, art, options['--sheet'])


if __name__ == '__main__':
    main()
