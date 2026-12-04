"""Hand-drawn 16x16 sprites for Phase 5: scrap wood and the gyoza chain (wrapper, filling, raw gyoza, gyoza).

Vanilla item conventions as in author_items.py: the sprite fills most of the canvas, the outline is the darkest shade
of the material (never pure black), light from the top left. The two gyoza share one silhouette, as vanilla's raw and
cooked meats do. Run: py tools/art/author_food.py  (or with a folder to write an enlarged preview sheet there)
"""
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'dorohedoro', 'textures', 'item')

# A broken board on the diagonal, like vanilla's stick: splintered at the top, sawn at the foot, a bent nail through it.
SCRAP_WOOD = [
    '................',
    '............o.o.',
    '...........o4o4o',
    '..........o443o.',
    '.........o4432o.',
    '........o44321o.',
    '.......o4432nmo.',
    '......o44321mo..',
    '.....o44321o....',
    '....o4n3321o....',
    '...o44m321o.....',
    '..o44321o.......',
    '.o44321o........',
    '.o4321o.........',
    '..oooo..........',
    '................',
]
SCRAP_WOOD_PAL = {'o': '#2f2116', '1': '#4c3522', '2': '#634630', '3': '#7c5a3c', '4': '#9a744d',
                  'n': '#a3a3a0', 'm': '#5d5c58'}

# Side on, a half-moon with its pleated seam along the top: scallops at the crest, the pleats running down the face.
# 'p' is a pleat's shadow; on the cooked one the foot ('b', 'c') is fried.
GYOZA = [
    '................',
    '................',
    '................',
    '................',
    '......o.o.o.....',
    '....oo4o4o4oo...',
    '...o44p4p4p43o..',
    '..o444p4p4p433o.',
    '.o4444p3p3p3332o',
    '.o44333p3p33322o',
    'o43333333332221o',
    'o32222222221111o',
    '.obbbbbbbbbbbbo.',
    '..occcccccccco..',
    '...oooooooooo...',
    '................',
]
RAW_PAL = {'o': '#8c8577', '1': '#bdb6a4', '2': '#d2cbb8', '3': '#e3ddcb', '4': '#f3efe3', 'p': '#b0a994',
           'b': '#cbc4b0', 'c': '#b3ac98'}
COOKED_PAL = {'o': '#5a3d1c', '1': '#c9a978', '2': '#dcc093', '3': '#ead4ab', '4': '#f6e8c8', 'p': '#bf9d6a',
              'b': '#b97c34', 'c': '#7e4c1d'}

# A round sheet of dough, seen from above and a little in front: thin, its near rim showing, dusted with flour.
WRAPPER = [
    '................',
    '................',
    '................',
    '................',
    '................',
    '.....oooooo.....',
    '...oo444444oo...',
    '..o44f4444443o..',
    '.o44444f444433o.',
    '.o344444443332o.',
    '..o3333333322o..',
    '...oorrrrrroo...',
    '.....oooooo.....',
    '................',
    '................',
    '................',
]
WRAPPER_PAL = {'o': '#9a8e72', 'r': '#c2b591', '2': '#d4c8a8', '3': '#e4dabd', '4': '#f2ead3', 'f': '#fffdf6'}

# A heap of minced filling: pink meat flecked with green and pale fat.
FILLING = [
    '................',
    '................',
    '................',
    '................',
    '.......ooo......',
    '.....oo44go.....',
    '....o44g34fo....',
    '...o4f433g32o...',
    '..o43g3f32g32o..',
    '.o4433g332f321o.',
    '.o33f3322g3221o.',
    'o3g332f2222g211o',
    'o2222g2222f2111o',
    '.oooooooooooooo.',
    '................',
    '................',
]
FILLING_PAL = {'o': '#5c2b2b', '1': '#9a4d48', '2': '#b8625b', '3': '#cf7d73', '4': '#e39a8e', 'g': '#5f8a3a',
               'f': '#f0d8c8'}

SPRITES = {
    'scrap_wood': (SCRAP_WOOD, SCRAP_WOOD_PAL),
    'gyoza_wrapper': (WRAPPER, WRAPPER_PAL),
    'gyoza_filling': (FILLING, FILLING_PAL),
    'raw_gyoza': (GYOZA, RAW_PAL),
    'gyoza': (GYOZA, COOKED_PAL),
}


def draw(rows, pal):
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    im = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                c = pal[ch]
                im.putpixel((x, y), (int(c[1:3], 16), int(c[3:5], 16), int(c[5:7], 16), 255))
    return im


def main():
    images = {name: draw(rows, pal) for name, (rows, pal) in SPRITES.items()}
    if len(sys.argv) > 1:
        sheet = Image.new('RGBA', (16 * len(images) * 8 + 8 * (len(images) - 1), 128), (139, 139, 139, 255))
        for i, im in enumerate(images.values()):
            sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (i * 136, 0))
        os.makedirs(sys.argv[1], exist_ok=True)
        sheet.save(os.path.join(sys.argv[1], 'food_sheet.png'))
        print('wrote a preview sheet to', sys.argv[1])
        return
    for name, im in images.items():
        im.save(os.path.join(OUT, name + '.png'))
        print('wrote item/' + name)


if __name__ == '__main__':
    main()
