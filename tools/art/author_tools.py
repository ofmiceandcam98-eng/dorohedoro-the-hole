"""Hand-drawn 16x16 sprites for the Hole's scavenged weapons and tools (Phase 5): rusted pipe, combat knife, pipe wrench,
industrial hatchet.

Vanilla tool conventions (read off iron_sword, iron_axe and stick): the tool lies on the diagonal, grip at the bottom
left, working end at the top right; a handle is a band one pixel per row wider than the stick, its lit edge a mid-dark
outline on the top left and its shadow edge the darkest shade on the bottom right; outlines are the material's own
darkest shade, never black. Run: py tools/art/author_tools.py  (or with a folder for an enlarged preview sheet)
"""
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'dorohedoro', 'textures', 'item')

# Grimy iron pipe gone brown with rust, a threaded coupling near the end, the grip bound in black tape.
RUSTED_PIPE = [
    '................',
    '................',
    '............aoo.',
    '...........a42o.',
    '.........aCCcdo.',
    '........aCCcdo..',
    '........a4ro....',
    '.......aR2o.....',
    '......a42o......',
    '.....a4ro.......',
    '....kTtq........',
    '...kttq.........',
    '..kTtq..........',
    '.kttq...........',
    '.qq.............',
    '................',
]
RUSTED_PIPE_PAL = {'a': '#4a3a31', '4': '#8f7565', '2': '#664f42', 'o': '#2a1e18', 'r': '#a05f32', 'R': '#bf7a40',
                   'C': '#a59d95', 'c': '#7a716a', 'd': '#544c46',
                   'k': '#2c2926', 'T': '#5f5a52', 't': '#403b36', 'q': '#191715'}

# A single-edged fighting knife: the edge bright on the lit side, a small iron guard, a cord-wrapped grip.
COMBAT_KNIFE = [
    '................',
    '................',
    '.............aa.',
    '............abc.',
    '...........abdc.',
    '..........abdc..',
    '.........abdc...',
    '........abdc....',
    '.....ggabdc.....',
    '....giGbdc......',
    '.....kiGg.......',
    '....kHqiGg......',
    '...kKq.gg.......',
    '..kHq...........',
    '.gIIg...........',
    '..gg............',
]
COMBAT_KNIFE_PAL = {'a': '#444444', 'b': '#ffffff', 'd': '#bebebe', 'c': '#181818',
                    'g': '#2e3035', 'G': '#8a8e95', 'i': '#5c6068', 'I': '#a9adb3',
                    'k': '#2a1d16', 'H': '#6f5341', 'K': '#4f3a2d', 'h': '#3a2a20', 'q': '#160f0b'}

# A red-painted pipe wrench: the hook jaw at the top overhangs the open mouth, its teeth facing the heel jaw's; the
# knurled nut that sets the gap sits in the housing below, and the handle is plain painted steel.
PIPE_WRENCH = [
    '................',
    '.........gg.....',
    '........gIWg....',
    '........tiIWg...',
    '.........tiIWg..',
    '......g...tiIig.',
    '.....gIt..gIig..',
    '.....giItgIig...',
    '......ginIig....',
    '.......gNng.....',
    '......aR2Nng....',
    '.....aR2ogNg....',
    '....aR2o..g.....',
    '...aR2o.........',
    '..aR2o..........',
    '.aoo............',
]
PIPE_WRENCH_PAL = {'g': '#2e3035', 'I': '#8a8e95', 'i': '#5c6068', 'n': '#4c4f56', 'N': '#a9adb3', 't': '#5c6068', 'W': '#a9adb3',
                   'a': '#4a1512', 'R': '#b8352c', '4': '#d24a3d', '2': '#7e2019', 'o': '#2e0c0a'}

# A short axe for prising crates and breaking doors: a narrow iron head, a wooden haft with an iron ferrule.
INDUSTRIAL_HATCHET = [
    '.........gg.....',
    '........gWWg....',
    '.......gWWIg....',
    '......gWWIIIe...',
    '......gWIIIe4o..',
    '.......ggIe4o...',
    '.........e4oig..',
    '........e4o.g...',
    '.......e4o......',
    '......e4o.......',
    '.....e4o........',
    '....e4o.........',
    '...e4o..........',
    '..e4o...........',
    '..eo............',
    '................',
]
INDUSTRIAL_HATCHET_PAL = {'g': '#2e3035', 'I': '#7d8189', 'i': '#55585f', 'W': '#c9cdd2',
                          'e': '#493615', 'f': '#684e1e', '4': '#896727', '2': '#684e1e', 'o': '#281e0b', 'q': '#281e0b'}

SPRITES = {
    'rusted_pipe': (RUSTED_PIPE, RUSTED_PIPE_PAL),
    'combat_knife': (COMBAT_KNIFE, COMBAT_KNIFE_PAL),
    'pipe_wrench': (PIPE_WRENCH, PIPE_WRENCH_PAL),
    'industrial_hatchet': (INDUSTRIAL_HATCHET, INDUSTRIAL_HATCHET_PAL),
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
        sheet = Image.new('RGBA', (136 * len(images) - 8, 128), (139, 139, 139, 255))
        for i, im in enumerate(images.values()):
            sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (i * 136, 0))
        os.makedirs(sys.argv[1], exist_ok=True)
        sheet.save(os.path.join(sys.argv[1], 'tools_sheet.png'))
        print('wrote a preview sheet to', sys.argv[1])
        return
    for name, im in images.items():
        im.save(os.path.join(OUT, name + '.png'))
        print('wrote item/' + name)


if __name__ == '__main__':
    main()
