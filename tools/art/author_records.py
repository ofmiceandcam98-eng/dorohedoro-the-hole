"""The militia record item (MilitiaRecords): two of the old militia's papers, written on, tied with the militia's
yellow cord, a red seal on the top sheet, the corner charred by the fire that took the headquarters. Hand-drawn
16x16 in the vanilla item style: one light from the top left, an outline in the material's own darkest shade. Run:
py tools/art/author_records.py  (or with a folder to write an enlarged preview there instead)
"""
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'dorohedoro', 'textures')

RECORD = [
    '................',
    '................',
    '...oooooooooooo.',
    '...oqqqqqqqqqqo.',
    '.oooooosoooooqo.',
    '.oPPPPPSPPPPoqo.',
    '.olllllSlllpoqo.',
    '.opppppSppppoqo.',
    '.olllppSlllloqo.',
    '.sSSSSSnSSSSsqo.',
    '.oppppnSnRRpoqo.',
    '.ollllpSprRpbob.',
    '.opppppSpppbc...',
    '.oooooosoobcc...',
    '................',
    '................',
]
PAL = {'o': '#4a4033', 'p': '#ddd3b8', 'P': '#ece5cf', 'q': '#c2b797', 'l': '#8f8570',
       'S': '#d9b443', 's': '#a8862a', 'n': '#8c6f20', 'R': '#a8322a', 'r': '#7c211b', 'b': '#5a4430', 'c': '#2a2119'}


def grid(rows, pal):
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    im = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                c = pal[ch]
                im.putpixel((x, y), (int(c[1:3], 16), int(c[3:5], 16), int(c[5:7], 16), 255))
    return im


def main():
    im = grid(RECORD, PAL)
    if len(sys.argv) > 1:
        os.makedirs(sys.argv[1], exist_ok=True)
        bg = Image.new('RGBA', (256, 256), (139, 139, 139, 255))
        bg.alpha_composite(im.resize((256, 256), Image.NEAREST))
        bg.save(os.path.join(sys.argv[1], 'militia_record.png'))
        print('wrote preview')
        return
    im.save(os.path.join(RES, 'item', 'militia_record.png'))
    print('wrote item/militia_record')


if __name__ == '__main__':
    main()
