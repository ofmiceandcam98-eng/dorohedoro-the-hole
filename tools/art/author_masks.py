"""Author the home-made masks (mask blank, heart mask, mushroom mask) and the mask bench.

The masks are leather, so they are built the way vanilla builds leather armor: a base layer in vanilla's leather grays,
which the dye color multiplies, and an undyed overlay for what dye does not touch (vanilla's laces; here the strap, the
eye holes and the painted design). The item sprites use the leather cap's six item grays and its lace browns; the worn
layers use the leather armor layer's grays and lace browns, on the head only: a face plate over the front, eye holes
where every head's eyes are, and a strap round the head at eye level with an iron clasp at the back (the recipe's iron
nugget). The heart mask's paint is the red dye's reds, an anatomical heart [AU, after Shin's]; the mushroom mask's cap
is the red mushroom block's red and spots [AU, after the En Family's mushrooms].

The bench is a workstation in the crafting table's idiom: its planks, frame, seams and center post, with masks hanging
where the crafting table hangs its tools (a plain one and a heart on the front; the shears' side keeps its shears and
gains a paper pattern), and a mask blank on paper on the worktop inside the crafting table's ring.

    py tools/art/author_masks.py <vanilla textures root> <out folder> [--sheet <preview.png>]

The vanilla root is the folder holding item/, block/, models/ and entity/ (from the client jar:
assets/minecraft/textures). Nothing is written into the mod's assets: copy the textures in (item/, models/armor/,
block/) once the owner says yes.
"""
import os
import sys

from PIL import Image, ImageDraw

LEATHER = (0xA0, 0x65, 0x40)
BLUE = (0x3C, 0x44, 0xAA)
WHITE = (0xF9, 0xFF, 0xFE)


def load(vanilla, path):
    return Image.open(os.path.join(vanilla, path)).convert('RGBA')


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def colors(im, box=None):
    if box:
        im = im.crop(box)
    return sorted({im.getpixel((x, y))[:3] for x in range(im.width) for y in range(im.height) if im.getpixel((x, y))[3]},
                  key=lum)


def paint(im, grid, palette, ox=0, oy=0):
    """Paints an ASCII grid onto im: '.' and ' ' leave a pixel alone, '_' clears it, any other key is a palette color."""
    for y, row in enumerate(grid):
        for x, ch in enumerate(row):
            if ch in '. ':
                continue
            im.putpixel((ox + x, oy + y), (0, 0, 0, 0) if ch == '_' else palette[ch] + (255,))


# ---------------------------------------------------------------------------------------------------------- items

ITEM_PLATE = [
    "................",
    "................",
    "................",
    ".....OOOOOO.....",
    "....O554444X....",
    "...O55444443X...",
    "...O54444433X...",
    "...O4HH44HH3X...",
    "...O4HH44HH3X...",
    "...O44454332X...",
    "...O44443332X...",
    "....O433332X....",
    ".....O3322X.....",
    "......XXXX......",
    "................",
    "................",
]
# The strap's ends, tied off at the plate's sides, and the eye holes (vanilla's undyed cap-inside black).
ITEM_STRAP = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "..lk.hh..hh..kl.",
    ".ld..hh..hh..dl.",
    ".d............d.",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
]
ITEM_HEART = [
    "................",
    "......LR........",
    "......RR........",
    "......Rr.V......",
    "....rRRrrVRr....",
    "....RLRRRRRr....",
    "....RRRRRRRr....",
    "....Rhh..hhr....",
    "....rhhRRhhr....",
    ".....RRRRRr.....",
    "......rRRr......",
    ".......rr.......",
    "................",
    "................",
    "................",
    "................",
]
ITEM_MUSHROOM = [
    "................",
    "......cccc......",
    "....cCCWCCCc....",
    "...cCCCCCCWCc...",
    "..cWCCCCCCCCCc..",
    "..cgggggggggggc.",
    "....g......g....",
    "....hh....hh....",
    "....hh....hh....",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
]


def item_palettes(vanilla):
    grays = colors(load(vanilla, 'item/leather_helmet.png'))
    laces = colors(load(vanilla, 'item/leather_helmet_overlay.png'))
    reds = [c for c in colors(load(vanilla, 'item/red_dye.png')) if c[0] > c[1] + 40]
    cap = colors(load(vanilla, 'block/red_mushroom_block.png'))
    capreds = [c for c in cap if c[0] > c[1] + 60]
    spots = [c for c in cap if min(c) > 180]
    base = {'X': grays[0], 'O': grays[1], '2': grays[2], '3': grays[3], '4': grays[4], '5': grays[5]}
    strap = {'h': laces[0], 'd': laces[1], 'k': laces[2], 'l': laces[4]}
    heart = {'v': reds[0], 'V': reds[1], 'r': reds[len(reds) // 3], 'R': reds[2 * len(reds) // 3], 'L': reds[-1], 'h': laces[0]}
    mushroom = {'c': capreds[0], 'C': capreds[len(capreds) // 2], 'W': spots[-1], 'g': capreds[0], 'h': laces[0]}
    # The cap's underside in the brown mushroom's dark browns: the gills.
    brown = colors(load(vanilla, 'block/brown_mushroom_block.png'))
    mushroom['g'] = brown[1]
    return base, strap, heart, mushroom


def items(vanilla):
    base, strap, heart, mushroom = item_palettes(vanilla)
    plate = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    paint(plate, [r.replace('H', '4') for r in ITEM_PLATE], base)
    out = {}
    for name, design, pal in (('mask_blank', None, None), ('heart_mask', ITEM_HEART, heart), ('mushroom_mask', ITEM_MUSHROOM, mushroom)):
        over = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        paint(over, ITEM_STRAP, strap)
        if design:
            paint(over, design, pal)
        out[name] = plate.copy()
        out[name + '_overlay'] = over
    return out


# ---------------------------------------------------------------------------------------------------------- worn

# The head's front face (8..15, 8..15 of the armor layer): the plate, eye holes where heads have eyes (row 12).
LAYER_FRONT = [
    ".eeeeee.",
    "eddddcce",
    "edcccbbE",
    "ecbbbbmE",
    "e__bb__E",
    "ecbmmbmE",
    ".ebmmmE.",
    "..EEEE..",
]


def layer_palettes(vanilla):
    grays = colors(load(vanilla, 'models/armor/leather_layer_1.png'))
    laces = colors(load(vanilla, 'models/armor/leather_layer_1_overlay.png'))
    iron = colors(load(vanilla, 'item/iron_nugget.png'))
    base = {'E': grays[0], 'e': grays[1], 'm': grays[2], 'b': grays[3], 'c': grays[4], 'd': grays[5]}
    lace = {'1': laces[0], '2': laces[1], '3': laces[2], '4': laces[-1], 'i': iron[-2], 'I': iron[len(iron) // 2]}
    return base, lace


def worn(vanilla, item_pal):
    base, lace = layer_palettes(vanilla)
    _, _, heart, mushroom = item_pal
    plate = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    paint(plate, LAYER_FRONT, base, 8, 8)
    strap = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    # Round the head at eye level: the right side, the left side and the back, with the iron clasp at the back.
    paint(strap, ["13333334"], lace, 0, 12)
    paint(strap, ["43333331"], lace, 16, 12)
    paint(strap, ["3332II33"], lace, 24, 12)
    out = {}
    for name in ('mask_blank', 'heart_mask', 'mushroom_mask'):
        over = strap.copy()
        if name == 'heart_mask':
            paint(over, [
                "..rR.V..",
                ".rRrrRr.",
                "rLRRRRRr",
                "RRRRRRRr",
                "R..RR..r",
                ".rRRRRr.",
                "..rRRr..",
                "...rr...",
            ], heart, 8, 8)
            # The great vessels where they leave the heart, painted on the top of the head at its front: the aorta, two
            # wide, and the narrower pulmonary trunk beside it.
            paint(over, ["..RR....", "..rR.V.."], heart, 8, 6)
        elif name == 'mushroom_mask':
            # The cap over the top of the head and down to the brow, spotted; its gills a row under, at the front.
            paint(over, [
                "CCCCCCCC",
                "CWCCCCWC",
                "CCCCCCCC",
                "CCCWCCCC",
                "CCCCCCWC",
                "CWCCCCCC",
                "CCCCWCCC",
                "CCCCCCCC",
            ], mushroom, 8, 0)
            paint(over, ["cCWCCCWc", "gggggggg"], mushroom, 8, 8)
            for ox in (0, 16, 24):
                paint(over, ["cCCWCCCc", "gggggggg"], mushroom, ox, 8)
        out[name] = (plate.copy(), over)
    return out


# ---------------------------------------------------------------------------------------------------------- bench

def bench(vanilla, item_tex):
    front = load(vanilla, 'block/crafting_table_front.png')
    side = load(vanilla, 'block/crafting_table_side.png')
    table_top = load(vanilla, 'block/crafting_table_top.png')
    planks = set(colors(side, (0, 0, 16, 5))) | set(colors(side, (8, 0, 16, 16)))
    paper = colors(load(vanilla, 'item/paper.png'))
    leather = colors(load(vanilla, 'item/leather.png'))
    leather = [c for c in leather if lum(c) > 10]

    def clear_tools(im, cols):
        """The crafting table's tools taken off: each tool pixel becomes the plank pixel two columns over in its row."""
        im = im.copy()
        for y in range(16):
            for x in cols:
                if im.getpixel((x, y))[:3] not in planks:
                    for dx in (2, -2, 4, -4, 1, -1):
                        if 0 < x + dx < 15 and (x + dx) not in cols and im.getpixel((x + dx, y))[:3] in planks:
                            im.putpixel((x, y), im.getpixel((x + dx, y)))
                            break
        return im

    # The crafting table's own darkest wood for the pegs.
    peg = colors(front)[1]
    lp = {'o': leather[0], 'd': leather[1], 'm': leather[len(leather) // 2], 'l': leather[-2], 'L': leather[-1],
          'h': (0x07, 0x04, 0x03), 'n': peg}
    _, _, heart, mushroom = item_palettes(vanilla)
    pp = {'p': paper[-1], 'P': paper[-3], 'q': paper[len(paper) // 3], 'h': (0x50, 0x50, 0x50)}

    f = clear_tools(front, [1, 2, 3, 4, 5, 10, 11, 12, 13, 14])
    # A peg each side of the post, and a mask hanging from each: a plain one left, a heart right.
    paint(f, [
        "..n..",
        ".olo.",
        "oLlmd",
        "lhmhd",
        "ommmd",
        ".omd.",
        "..d..",
    ], lp, 1, 4)
    hp = dict(lp)
    hp.update({'r': heart['r'], 'R': heart['R'], 'v': heart['v'], 'V': heart['V']})
    paint(f, [
        "..n..",
        ".RrV.",
        "rRrRr",
        "RhRhr",
        "rRRRr",
        ".rRr.",
        "..r..",
    ], hp, 10, 4)
    s = side.copy()
    # The shears stay; a paper pattern, a mask's outline with its eye holes, is pinned on the other side of the post.
    s = clear_tools(s, [10, 11, 12, 13, 14])
    paint(s, [
        "..n..",
        "pPPPp",
        "pqqqP",
        "phPhP",
        "pqPqP",
        "PpqpP",
        "PPPPP",
    ], dict(pp, n=peg), 10, 4)

    # The worktop: the crafting table's ring, its grid covered by a sheet of paper with a mask blank on it.
    t = table_top.copy()
    paint(t, [
        "PPpppppP",
        "PppppppP",
        "PpppppPq",
        "PppppPPq",
        "PpppPPPq",
        "PppPPPPq",
        "PPPPPPqq",
        "PqqqqqqP",
    ], pp, 4, 4)
    paint(t, [
        ".lLLl.",
        "lLmmmo",
        "mhmmho",
        "mmmmmo",
        ".mmmo.",
        "..oo..",
    ], lp, 5, 5)
    return {'mask_bench_front': f, 'mask_bench_side': s, 'mask_bench_top': t}


# ---------------------------------------------------------------------------------------------------------- write

def author(vanilla, out):
    it = items(vanilla)
    wo = worn(vanilla, item_palettes(vanilla))
    be = bench(vanilla, it)
    for sub in ('item', 'models/armor', 'block'):
        os.makedirs(os.path.join(out, sub), exist_ok=True)
    for name, im in it.items():
        im.save(os.path.join(out, 'item', name + '.png'))
    for name, (plate, over) in wo.items():
        plate.save(os.path.join(out, 'models/armor', name + '_layer_1.png'))
        over.save(os.path.join(out, 'models/armor', name + '_layer_1_overlay.png'))
    for name, im in be.items():
        im.save(os.path.join(out, 'block', name + '.png'))
    return it, wo, be


def tint(im, color):
    im = im.copy()
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a:
                px[x, y] = (r * color[0] // 255, g * color[1] // 255, b * color[2] // 255, a)
    return im


def face(tex, x, y, n=8):
    return tex.crop((x, y, x + n, y + n))


def iso(top, front, side, scale, height=None):
    """A cube seen from above its front corner: top lit fully, front at 0.8, side at 0.6 (as the inventory lights it)."""
    n = top.width
    w = 2 * n * scale
    hs = height or n * scale * 1.15
    img = Image.new('RGBA', (int(w) + 1, int(n * scale + hs) + 1), (0, 0, 0, 0))
    lt, tp, rt, c = (0, n * scale / 2), (w / 2, 0), (w, n * scale / 2), (w / 2, n * scale)
    faces = [
        (top, tp, (rt[0] - tp[0], rt[1] - tp[1]), (lt[0] - tp[0], lt[1] - tp[1]), 1.0),
        (front, lt, (c[0] - lt[0], c[1] - lt[1]), (0, hs), 0.8),
        (side, c, (rt[0] - c[0], rt[1] - c[1]), (0, hs), 0.6),
    ]
    px = img.load()
    for tex, o, u, v, shade in faces:
        det = u[0] * v[1] - u[1] * v[0]
        tx = tex.load()
        for y in range(img.height):
            for x in range(img.width):
                dx, dy = x + 0.5 - o[0], y + 0.5 - o[1]
                a = (dx * v[1] - dy * v[0]) / det
                b = (u[0] * dy - u[1] * dx) / det
                if 0 <= a < 1 and 0 <= b < 1:
                    r, g, bl, al = tx[int(a * n), int(b * n)]
                    if al:
                        px[x, y] = (int(r * shade), int(g * shade), int(bl * shade), 255)
    return img


def head(skin, layers, color, scale=14):
    """A head seen from its front left, with the mask over it at armor size (an 8 pixel head, a 10 pixel helmet)."""
    under = iso(face(skin, 8, 0), face(skin, 8, 8), face(skin, 16, 8), scale)
    plate, over = layers
    worn_tex = tint(plate, color)
    worn_tex.alpha_composite(over)
    big = iso(face(worn_tex, 8, 0), face(worn_tex, 8, 8), face(worn_tex, 16, 8), scale * 1.25)
    img = Image.new('RGBA', big.size, (0, 0, 0, 0))
    img.alpha_composite(under, ((big.width - under.width) // 2, (big.height - under.height) // 2))
    img.alpha_composite(big)
    return img


def front_view(skin, layers, color, scale=16):
    plate, over = layers
    worn_tex = tint(plate, color)
    worn_tex.alpha_composite(over)
    f = face(skin, 8, 8).copy()
    f.alpha_composite(face(worn_tex, 8, 8))
    return f.resize((8 * scale, 8 * scale), Image.NEAREST)


def sheet(vanilla, made, path):
    it, wo, be = made
    bg = (139, 139, 139, 255)
    s = 8
    rows = []

    def label_row(title, cells):
        h = max(c.height for c, _ in cells) + 34
        w = sum(c.width + 24 for c, _ in cells) + 24
        row = Image.new('RGBA', (max(w, 400), h + 20), bg)
        d = ImageDraw.Draw(row)
        d.text((8, 4), title, fill=(255, 255, 255, 255))
        x = 16
        for c, name in cells:
            row.alpha_composite(c, (x, 20 + (h - 34 - c.height) // 2))
            d.text((x, h - 2), name, fill=(255, 255, 255, 255))
            x += c.width + 24
        return row

    def item(name, color):
        im = tint(it[name], color)
        im.alpha_composite(it[name + '_overlay'])
        return im.resize((16 * s, 16 * s), Image.NEAREST)

    helm = tint(load(vanilla, 'item/leather_helmet.png'), LEATHER)
    helm.alpha_composite(load(vanilla, 'item/leather_helmet_overlay.png'))
    rows.append(label_row('Items (vanilla leather cap for reference; undyed, blue, white)', [
        (helm.resize((16 * s, 16 * s), Image.NEAREST), 'leather cap (vanilla)'),
        (item('mask_blank', LEATHER), 'mask blank'), (item('mask_blank', BLUE), 'blue'),
        (item('heart_mask', LEATHER), 'heart mask'), (item('heart_mask', BLUE), 'blue'),
        (item('mushroom_mask', LEATHER), 'mushroom mask'), (item('mushroom_mask', WHITE), 'white')]))
    steve = load(vanilla, 'entity/player/wide/steve.png')
    zombie = load(vanilla, 'entity/zombie/zombie.png')
    rows.append(label_row('Worn (an inventory-lit 3/4 view, the mask at helmet size over the head)', [
        (head(steve, wo['mask_blank'], LEATHER), 'mask blank'), (head(steve, wo['mask_blank'], BLUE), 'blue'),
        (head(steve, wo['heart_mask'], LEATHER), 'heart mask'), (head(steve, wo['mushroom_mask'], LEATHER), 'mushroom mask'),
        (head(zombie, wo['mushroom_mask'], WHITE), 'on a zombie, white')]))
    rows.append(label_row('Worn, face on', [
        (front_view(steve, wo['mask_blank'], LEATHER), 'mask blank'), (front_view(steve, wo['heart_mask'], LEATHER), 'heart mask'),
        (front_view(steve, wo['mushroom_mask'], LEATHER), 'mushroom mask'), (front_view(zombie, wo['heart_mask'], BLUE), 'zombie, blue heart')]))
    ct = [load(vanilla, 'block/crafting_table_' + n + '.png') for n in ('top', 'front', 'side')]
    rows.append(label_row('Mask bench (vanilla crafting table for reference)', [
        (iso(ct[0], ct[1], ct[2], 7), 'crafting table (vanilla)'),
        (iso(be['mask_bench_top'], be['mask_bench_front'], be['mask_bench_side'], 7), 'mask bench'),
        (be['mask_bench_top'].resize((16 * s, 16 * s), Image.NEAREST), 'top'),
        (be['mask_bench_front'].resize((16 * s, 16 * s), Image.NEAREST), 'front'),
        (be['mask_bench_side'].resize((16 * s, 16 * s), Image.NEAREST), 'side')]))
    w = max(r.width for r in rows)
    img = Image.new('RGBA', (w, sum(r.height for r in rows)), bg)
    y = 0
    for r in rows:
        img.alpha_composite(r, (0, y))
        y += r.height
    img.save(path)


if __name__ == '__main__':
    args = sys.argv[1:]
    sheet_path = None
    if '--sheet' in args:
        i = args.index('--sheet')
        sheet_path = args[i + 1]
        del args[i:i + 2]
    vanilla, out = args
    made = author(vanilla, out)
    if sheet_path:
        sheet(vanilla, made, sheet_path)
