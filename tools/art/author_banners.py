"""Hand-authored banner patterns for Dorohedoro: The Hole (Mojang-standard pass).

A banner pattern is a mask: white where the dye shows, alpha for how much. Vanilla draws the banner's cloth from the
20x40 region at (1, 1) of a 64x64 sheet, and a shield's face from the 12x22 region at (1, 1) of its own 64x64 sheet.
Each pattern here is an explicit pixel map of the banner face ('#' full, '+' a soft edge, '.' nothing); the shield
version is the same drawing sampled down.

  flayed_face  Kasukabe's door [CANON: "crafted with the flesh and bones of Magic Users", skins with faces]: the face
               of a flayed skin, hung up and stretched, the eyes and mouth sagging open.

Run:  py tools/art/author_banners.py            (writes into src/main/resources)
      py tools/art/author_banners.py --out DIR  (writes into DIR for review)
"""
import argparse
import os
import sys

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources',
                    'assets', 'dorohedoro', 'textures', 'entity')

ALPHA = {'.': 0, '+': 140, '#': 255}

FLAYED_FACE = [
    '....................',
    '....................',
    '....................',
    '....................',
    '....................',
    '....................',
    '...++........++.....',
    '..+##+......+##+....',
    '..+###+....+###+....',
    '..+###+....+###+....',
    '...+##+....+##+.....',
    '...+##+....+##+.....',
    '....+#+.....+#+.....',
    '....+#......+#......',
    '.....+.......+......',
    '........+..+........',
    '........+..+........',
    '.......+#..#+.......',
    '.......+#..#+.......',
    '....................',
    '....................',
    '.....++++++++++.....',
    '....+##########+....',
    '....+##########+....',
    '.....+########+.....',
    '.....+########+.....',
    '......+######+......',
    '.......+####+.......',
    '........+##+........',
    '.........##.........',
    '.........+#.........',
    '..........+.........',
    '....................',
    '....................',
    '....................',
    '....................',
    '....................',
    '....................',
    '....................',
    '....................',
]

PATTERNS = {'flayed_face': FLAYED_FACE}


def face(name, rows):
    if len(rows) != 40 or any(len(r) != 20 for r in rows):
        raise SystemExit(f'{name}: a banner face is 20x40')
    im = Image.new('RGBA', (20, 40))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch not in ALPHA:
                raise SystemExit(f'{name}: key {ch!r} at {x},{y}')
            im.putpixel((x, y), (255, 255, 255, ALPHA[ch]))
    return im


def sheet(region, size):
    """A 64x64 sheet with the drawing at (1, 1), sized to the face."""
    out = Image.new('RGBA', (64, 64))
    out.paste(region.resize(size, Image.NEAREST), (1, 1))
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--out', default=ROOT)
    a = ap.parse_args()
    for name, rows in PATTERNS.items():
        f = face(name, rows)
        for kind, size in (('banner', (20, 40)), ('shield', (12, 22))):
            dest = os.path.join(a.out, kind, name + '.png')
            os.makedirs(os.path.dirname(dest), exist_ok=True)
            sheet(f, size).save(dest)
            print('wrote', os.path.relpath(dest))


if __name__ == '__main__':
    sys.exit(main())
