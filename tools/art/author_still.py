"""Author the smoke still's item sprites: the reagent jar, refined smoke, and the smoke canisters.

Each starts from a vanilla sprite's palette, referenced and never copied: the jar is drawn in the glass bottle's glass
blues with the clay ball's grays for its seal and the scrap wood's browns for the stopper; refined smoke is that jar
filled with the potion overlay's swirl, worked in pale smoke grays; the canister is drawn in the bucket's iron grays,
with a window band in each smoke's own color from its flask (dark glass when empty).

    py tools/art/author_still.py <vanilla textures root> <out folder> [--sheet <preview.png>]

The refinery's block textures are vanilla's cauldron textures, each pixel moved to the copper of the same brightness
(copper_block's colors, and the copper ingot's darker browns for the shadows), so the vessel keeps the cauldron's rim, legs and rivets in copper.

The vanilla root is the folder holding item/ and block/ (from the client jar: assets/minecraft/textures). Nothing is written into
the mod's assets: copy the sprites into src/main/resources/assets/dorohedoro/textures/item once the owner says yes.
"""
import os
import sys

from PIL import Image, ImageDraw

MOD_ITEMS = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'dorohedoro',
                         'textures', 'item')

# The jar's outline: light glass up the left, shadow glass down the right and along the foot, as the glass bottle does.
JAR = [
    '................',
    '................',
    '......wwwW......',
    '.....wWWWWD.....',
    '....kkkkkkkK....',
    '....KKKKKKKQ....',
    '....e......g....',
    '...ce.......g...',
    '...c.e......g...',
    '...c........g...',
    '...e........g...',
    '...e.......hg...',
    '...e.......hg...',
    '...g......hg....',
    '....gggggggg....',
    '................',
]
# What fills the jar for refined smoke: rows 7 to 13, the inside only.
SMOKE = [
    '................',
    '................',
    '................',
    '................',
    '................',
    '................',
    '................',
    '.....2321332....',
    '....12443221....',
    '....23441321....',
    '....32211243....',
    '....13321432....',
    '....12234432....',
    '....3322333.....',
    '................',
    '................',
]
CANISTER = [
    '................',
    '.......aa.......',
    '......abba......',
    '.......ab.......',
    '.....aaaaaa.....',
    '....ahggddca....',
    '....aggddcba....',
    '....aaaaaaaa....',
    '....aLMMMMDa....',
    '....aMMMMDDa....',
    '....aaaaaaaa....',
    '....ahgddcba....',
    '....aggddcba....',
    '....agddccba....',
    '.....aaaaaa.....',
    '................',
]
# Each smoke's window: light, mid, dark, from its flask.
KINDS = {
    'mushroom': ('#e9e4c2', '#d3cb8d', '#7c845b'),
    'reptile': ('#c9e0a3', '#82ca8c', '#456e56'),
    'dismemberment': ('#fce3c8', '#e8a8af', '#714c5c'),
    'healing': ('#fcf4c7', '#e6d6a4', '#b5ab8b'),
    'curse': ('#dab9ee', '#a989c9', '#644a74'),
    'protection': ('#e1f5d6', '#8fb5ad', '#466b6e'),
    'time': ('#fcedcc', '#fae8b5', '#71654c'),
    'destruction': ('#fff0b3', '#f4b078', '#8d543d'),
    'bug': ('#a89d4e', '#837a3d', '#5d572b'),
    'metamorphosis': ('#bc8fbc', '#926f92', '#684f68'),
    'face_transformation': ('#f9be9d', '#c1947a', '#8a6957'),
    'living_doll': ('#d58945', '#b5743b', '#764c26'),
    'strength': ('#d55c4e', '#a5473d', '#76332b'),
    'power_control': ('#8694b8', '#68738f', '#4a5266'),
    'dissolving': ('#cce048', '#9eae38', '#717c28'),
    'revival': ('#ffffff', '#e9e9e3', '#979794'),
    'revitalization': ('#9fe27b', '#7cb060', '#587d44'),
    'carpet': ('#ce3a34', '#a02d28', '#72201d'),
    'teleportation': ('#a87beb', '#8360b7', '#5d4482'),
    'dispelling': ('#e0fdff', '#aec5ca', '#7c8c90'),
    'surgery_time': ('#67c1b3', '#50968b', '#396b63'),
    'meat_pie': ('#e7a85c', '#b38347', '#805d33'),
    'invisibility': ('#dce7f2', '#abb3bc', '#7a8086'),
    'explosive': ('#ff892f', '#ca6a25', '#904c1a'),
    'tranquilizer': ('#ccc1f9', '#9e96c1', '#716b8a'),
    'erasure': ('#a4a4a4', '#7f7f7f', '#5b5b5b'),
    'elongation': ('#f99fa8', '#c17c83', '#8a585d'),
    'flight': ('#9fd7ff', '#7ca7ca', '#587790'),
    'rot': ('#7d8945', '#616a36', '#454c26'),
    'clone': ('#e2cee2', '#b0a0b0', '#7d727d'),
    'heavy_ball': ('#747480', '#5a5a63', '#404047'),
    'reduction': ('#72b594', '#598d73', '#3f6452'),
    'inside_out': ('#e2677d', '#b05061', '#7d3945'),
    'enlargement': ('#72d75c', '#59a747', '#3f7733'),
    'gravity': ('#6055a4', '#4b427f', '#352f5b'),
    'liquid': ('#457de2', '#3661b0', '#26457d'),
    'transformation': ('#e2c167', '#b09650', '#7d6b39'),
    'telepathy': ('#ed89e2', '#b86ab0', '#834c7d'),
    'exorcism': ('#67e2ed', '#58c1ca', '#397d83'),
    'speed': ('#fff95c', '#d1c147', '#958a33'),
    'precognition': ('#f9c145', '#c19636', '#8a6b26'),
    'restoration': ('#ed9f67', '#ca8758', '#835839'),
    'absorption': ('#9f2f45', '#7c2536', '#581a26'),
    'sabotage': ('#c1673a', '#96502d', '#6b3920'),
    'beauty': ('#ffaacc', '#e591ae', '#955e71'),
}


def hexrgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def sample(path, x, y):
    return Image.open(path).convert('RGBA').getpixel((x, y))


def draw(rows, palette):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in palette:
                im.putpixel((x, y), palette[ch])
    return im


def palettes(vanilla):
    item = os.path.join(vanilla, 'item')
    bottle = os.path.join(item, 'glass_bottle.png')
    clay = os.path.join(item, 'clay_ball.png')
    bucket = os.path.join(item, 'bucket.png')
    overlay = os.path.join(item, 'potion_overlay.png')
    wood = os.path.join(MOD_ITEMS, 'scrap_wood.png')
    glass = {
        'c': sample(bottle, 6, 3),   # the bottle's brightest glass
        'e': sample(bottle, 7, 5),   # light glass
        'g': sample(bottle, 9, 14),  # shadow glass
        'h': sample(bottle, 10, 11),  # mid glass
        'k': sample(clay, 7, 5), 'K': sample(clay, 7, 10), 'Q': sample(clay, 11, 11),
        'w': sample(wood, 9, 6), 'W': sample(wood, 7, 9), 'D': sample(wood, 4, 12),
    }
    iron = {
        'a': sample(bucket, 5, 1), 'b': sample(bucket, 4, 2), 'c': sample(bucket, 6, 2),
        'd': sample(bucket, 9, 2), 'g': sample(bucket, 3, 7), 'h': sample(bucket, 4, 8),
    }
    # The potion overlay's grays, from light to dark, become pale smoke.
    grays = sorted({sample(overlay, x, y)[0] for x in range(16) for y in range(16) if sample(overlay, x, y)[3]}, reverse=True)
    smoke = {}
    for n, ch in enumerate('1234'):
        g = grays[min(n * (len(grays) - 1) // 3, len(grays) - 1)]
        # Pale and a little blue, as the refinery's white smoke.
        smoke[ch] = (min(255, 120 + g // 2), min(255, 126 + g // 2), min(255, 132 + g // 2), 255)
    return glass, iron, smoke


def luminance(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def copper_cauldron(vanilla):
    """Vanilla's cauldron side, top, inner and bottom, each pixel moved to the copper of the same brightness."""
    block = os.path.join(vanilla, 'block')
    # Copper's ramp: the block's colors, with the copper ingot's darker browns below them for the shadows (none of the
    # ingot's highlights, which are brighter than any copper block).
    copper = Image.open(os.path.join(block, 'copper_block.png')).convert('RGBA')
    colors = {copper.getpixel((x, y))[:3] for x in range(16) for y in range(16)}
    top = max(luminance(c) for c in colors)
    ingot = Image.open(os.path.join(vanilla, 'item', 'copper_ingot.png')).convert('RGBA')
    colors |= {ingot.getpixel((x, y))[:3] for x in range(16) for y in range(16)
               if ingot.getpixel((x, y))[3] and luminance(ingot.getpixel((x, y))) <= top}
    ramp = sorted(colors, key=luminance)
    lo, hi = luminance(ramp[0]), luminance(ramp[-1])
    parts = {part: Image.open(os.path.join(block, 'cauldron_' + part + '.png')).convert('RGBA')
             for part in ('side', 'top', 'inner', 'bottom')}
    # One scale across all four, so the dark inside stays dark copper and the rim stays bright.
    lums = [luminance(im.getpixel((x, y))) for im in parts.values() for x in range(16) for y in range(16)
            if im.getpixel((x, y))[3]]
    cmin, cmax = min(lums), max(lums)
    made = {}
    for part, src in parts.items():
        im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        for x in range(16):
            for y in range(16):
                c = src.getpixel((x, y))
                if not c[3]:
                    continue
                want = lo + (luminance(c) - cmin) / (cmax - cmin) * (hi - lo)
                r = min(ramp, key=lambda k: abs(luminance(k) - want))
                im.putpixel((x, y), r + (c[3],))
        made['smoke_refinery_' + part] = im
    return made


def author(vanilla, out):
    glass, iron, smoke = palettes(vanilla)
    os.makedirs(out, exist_ok=True)
    sprites = {}
    sprites['reagent_jar'] = draw(JAR, glass)
    filled = draw(JAR, glass)
    filled.alpha_composite(draw(SMOKE, smoke))
    sprites['refined_smoke'] = filled
    empty = dict(iron)
    empty.update({'L': iron['c'], 'M': iron['a'], 'D': iron['a']})
    empty['L'] = (95, 95, 95, 255)
    sprites['smoke_canister'] = draw(CANISTER, empty)
    for kind, (light, mid, dark) in KINDS.items():
        pal = dict(iron)
        pal.update({'L': hexrgb(light), 'M': hexrgb(mid), 'D': hexrgb(dark)})
        sprites[kind + '_smoke_canister'] = draw(CANISTER, pal)
    for name, im in sprites.items():
        im.save(os.path.join(out, name + '.png'))
    blocks = copper_cauldron(vanilla)
    os.makedirs(os.path.join(out, 'block'), exist_ok=True)
    for name, im in blocks.items():
        im.save(os.path.join(out, 'block', name + '.png'))
    return sprites, blocks


def sheet(vanilla, sprites, blocks, path):
    """The sprites big and at hotbar size, beside the vanilla sprites they come from and the mod's flasks."""
    item = os.path.join(vanilla, 'item')
    refs = [('glass_bottle', os.path.join(item, 'glass_bottle.png')), ('clay_ball', os.path.join(item, 'clay_ball.png')),
            ('potion', os.path.join(item, 'potion.png')), ('bucket', os.path.join(item, 'bucket.png')),
            ('scrap_wood (mod)', os.path.join(MOD_ITEMS, 'scrap_wood.png')),
            ('healing flask (mod)', os.path.join(MOD_ITEMS, 'healing_smoke_flask.png'))]
    scale, cell = 8, 16 * 8 + 24
    names = list(sprites)
    cols = 6
    rows = 3 + (len(names) + cols - 1) // cols
    im = Image.new('RGBA', (cols * cell, rows * (cell + 26) + 40), (139, 139, 139, 255))
    d = ImageDraw.Draw(im)
    d.text((6, 6), 'Vanilla and mod sources (top row), then the new sprites at 8x and at 1x and 2x', fill=(0, 0, 0, 255))

    def put(n, label, sprite):
        x, y = (n % cols) * cell + 8, (n // cols) * (cell + 26) + 30
        im.alpha_composite(sprite.resize((16 * scale, 16 * scale), Image.NEAREST), (x, y + 14))
        im.alpha_composite(sprite, (x + 16 * scale - 18, y + 16 * scale + 16))
        im.alpha_composite(sprite.resize((32, 32), Image.NEAREST), (x + 16 * scale - 56, y + 16 * scale + 0))
        d.text((x, y), label, fill=(0, 0, 0, 255))

    for n, (label, p) in enumerate(refs):
        put(n, label, Image.open(p).convert('RGBA'))
    for n, name in enumerate(names):
        put(cols + n, name, sprites[name])
    first = cols * (rows - 2)
    block = os.path.join(vanilla, 'block')
    for n, part in enumerate(('side', 'top', 'inner', 'bottom')):
        put(first + n, 'cauldron_' + part, Image.open(os.path.join(block, 'cauldron_' + part + '.png')).convert('RGBA'))
        put(first + cols + n, 'smoke_refinery_' + part, blocks['smoke_refinery_' + part])
    im.save(path)


if __name__ == '__main__':
    vanilla, out = sys.argv[1], sys.argv[2]
    made, blocks = author(vanilla, out)
    if '--sheet' in sys.argv:
        sheet(vanilla, made, blocks, sys.argv[sys.argv.index('--sheet') + 1])
    print('wrote', len(made), 'item sprites and', len(blocks), 'block textures to', out)
