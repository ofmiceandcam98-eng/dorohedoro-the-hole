"""Author the mushroom stew special's sprite.

Vanilla's stews share one bowl and differ in what is in it: mushroom stew is a flat broth in the brown mushroom's tans,
rabbit stew heaps carrot and rabbit over the rim. The special is that broth in the same bowl, read from vanilla's
mushroom stew and never copied whole: a chunk of red mushroom cap (the red mushroom's reds) and two grains of rock salt
(the mod's rock salt whites) are set into the broth's surface.

    py tools/art/author_stew.py <vanilla textures root> <out folder> [--sheet <preview.png>]

The vanilla root is the folder holding item/ and block/ (from the client jar: assets/minecraft/textures). Nothing is
written into the mod's assets: copy the sprite into src/main/resources/assets/dorohedoro/textures/item once the owner
says yes.
"""
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
SALT = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'dorohedoro', 'textures', 'item', 'rock_salt.png')


def colors(im):
    return sorted({im.getpixel((x, y))[:3] for x in range(16) for y in range(16) if im.getpixel((x, y))[3]},
                  key=lambda c: 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2])


def author(vanilla, out):
    stew = Image.open(os.path.join(vanilla, 'item', 'mushroom_stew.png')).convert('RGBA')
    red = colors(Image.open(os.path.join(vanilla, 'block', 'red_mushroom.png')).convert('RGBA'))
    salt = colors(Image.open(SALT).convert('RGBA'))
    # The red mushroom's cap reds, darkest to brightest, and the rock salt's two lightest whites.
    reds = [c for c in red if c[0] > 150 and c[1] < 60]
    whites = salt[-2:]
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for x in range(16):
        for y in range(16):
            im.putpixel((x, y), stew.getpixel((x, y)))
    # A chunk of cap in the broth, lit from the top left as every item is: bright over dark.
    cap = {(6, 6): reds[-1], (7, 6): reds[-2], (5, 7): reds[-2], (6, 7): reds[-2], (7, 7): reds[0]}
    for (x, y), c in cap.items():
        im.putpixel((x, y), c + (255,))
    # Two grains of salt on the surface.
    im.putpixel((10, 7), whites[-1] + (255,))
    im.putpixel((9, 6), whites[-2] + (255,))
    os.makedirs(out, exist_ok=True)
    im.save(os.path.join(out, 'mushroom_stew_special.png'))
    return im


def sheet(vanilla, made, path):
    scale = 8
    cell = 16 * scale + 40
    items = [('mushroom_stew', Image.open(os.path.join(vanilla, 'item', 'mushroom_stew.png')).convert('RGBA')),
             ('rabbit_stew', Image.open(os.path.join(vanilla, 'item', 'rabbit_stew.png')).convert('RGBA')),
             ('beetroot_soup', Image.open(os.path.join(vanilla, 'item', 'beetroot_soup.png')).convert('RGBA')),
             ('red_mushroom', Image.open(os.path.join(vanilla, 'block', 'red_mushroom.png')).convert('RGBA')),
             ('rock_salt (mod)', Image.open(SALT).convert('RGBA')),
             ('mushroom_stew_special', made)]
    im = Image.new('RGBA', (cell * len(items) + 8, cell + 30), (139, 139, 139, 255))
    d = ImageDraw.Draw(im)
    d.text((6, 4), 'Vanilla sources, then the new sprite at 8x and at 1x and 2x', fill=(0, 0, 0))
    for n, (name, sprite) in enumerate(items):
        x0, y0 = 6 + n * cell, 24
        d.text((x0, y0), name, fill=(0, 0, 0))
        im.alpha_composite(sprite.resize((16 * scale, 16 * scale), Image.NEAREST), (x0, y0 + 16))
        im.alpha_composite(sprite.resize((32, 32), Image.NEAREST), (x0 + 16 * scale - 40, y0 + 16 * scale))
        im.alpha_composite(sprite, (x0 + 16 * scale - 4, y0 + 16 * scale + 14))
    im.save(path)


if __name__ == '__main__':
    vanilla, out = sys.argv[1], sys.argv[2]
    made = author(vanilla, out)
    if '--sheet' in sys.argv:
        sheet(vanilla, made, sys.argv[sys.argv.index('--sheet') + 1])
    print('wrote mushroom_stew_special to', out)
