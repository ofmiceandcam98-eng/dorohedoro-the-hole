// The rebuilt Hole Militia's look: an original design (owner-approved concept, 2026-11-26), not copied from the manga.
// Ordinary Hole humans in improvised, scavenged paramilitary gear, drawn on Minecraft's 64x64 player skin layout in a
// vanilla-style palette (flat 3-4 tone ramps, per-pixel variation from a fixed hash, no gradients or photo texture).
//   ranks: volunteer, hunter, old_guard, reformist, captain   x   faces: 0, 1, 2   = 15 skins
//   node tools/ui/gen-militia.mjs                 install textures/entity/militia/<rank>_<face>.png
//   node tools/ui/gen-militia.mjs <previewDir>    candidates only, plus an enlarged sheet
// Deterministic: running it again gives identical files.
import { Img } from './png.mjs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const preview = process.argv[2];

const hash = (x, y, s) => { let h = (x * 374761393 + y * 668265263 + s * 2147483647) | 0; h = (h ^ (h >>> 13)) * 1274126177 | 0; return ((h ^ (h >>> 16)) >>> 0) / 4294967296; };
const pick = (ramp, x, y, s, bias = 0) => ramp[Math.max(0, Math.min(ramp.length - 1, Math.floor(hash(x, y, s) * ramp.length * 0.75 + bias)))];

// Ramps, light to dark, chosen to sit beside vanilla wool, leather and iron.
const SKIN = [['#c99a7b', '#b5856a', '#9c6f56'], ['#8d5d43', '#7a4e37', '#663f2c'], ['#e0b597', '#cfa184', '#b88a6e']];
const HAIR = [['#3b2a1f', '#2c1f17'], ['#6b4a2b', '#553a22'], ['#2a2a2a', '#1c1c1c']];
const R = {
  canvas: ['#8a7a62', '#7a6b55', '#6a5c48', '#5a4e3d'],
  olive: ['#5f6440', '#535736', '#464a2d', '#3a3d25'],
  coat: ['#35363a', '#2c2d31', '#232428', '#1b1c1f'],
  tan: ['#a08c69', '#917e5d', '#806e51', '#6e5f45'],
  greycoat: ['#4d5552', '#424946', '#383e3b', '#2e3331'],
  trousers: ['#3e3b38', '#34312f', '#2a2826', '#211f1e'],
  boots: ['#2a2420', '#211c19', '#181412'],
  rust: ['#9c5a32', '#86492a', '#6e3b22', '#56301c'],
  iron: ['#8f8f8f', '#7a7a7a', '#646464', '#4f4f4f'],
  cloth: ['#b8b2a6', '#a59f93', '#8f897e'],
  black: ['#2b2b2b', '#222222', '#1a1a1a'],
  white: ['#e8e6e1', '#d6d3cc', '#c2beb6'],
  strap: ['#5a3d26', '#4a321f'],
};
const YELLOW = ['#c9a43a', '#b08e30'], RED = ['#9c2a24', '#7e211c'], GREEN = '#3f7a3a', GOLD = '#c9a43a';

// Faces of the 64x64 layout: [x, y, w, h] of each part's six faces (top, bottom, right, front, left, back).
const PARTS = {
  head: { top: [8, 0, 8, 8], bottom: [16, 0, 8, 8], right: [0, 8, 8, 8], front: [8, 8, 8, 8], left: [16, 8, 8, 8], back: [24, 8, 8, 8] },
  body: { top: [20, 16, 8, 4], bottom: [28, 16, 8, 4], right: [16, 20, 4, 12], front: [20, 20, 8, 12], left: [28, 20, 4, 12], back: [32, 20, 8, 12] },
  rarm: { top: [44, 16, 4, 4], bottom: [48, 16, 4, 4], right: [40, 20, 4, 12], front: [44, 20, 4, 12], left: [48, 20, 4, 12], back: [52, 20, 4, 12] },
  larm: { top: [36, 48, 4, 4], bottom: [40, 48, 4, 4], right: [32, 52, 4, 12], front: [36, 52, 4, 12], left: [40, 52, 4, 12], back: [44, 52, 4, 12] },
  rleg: { top: [4, 16, 4, 4], bottom: [8, 16, 4, 4], right: [0, 20, 4, 12], front: [4, 20, 4, 12], left: [8, 20, 4, 12], back: [12, 20, 4, 12] },
  lleg: { top: [20, 48, 4, 4], bottom: [24, 48, 4, 4], right: [16, 52, 4, 12], front: [20, 52, 4, 12], left: [24, 52, 4, 12], back: [28, 52, 4, 12] },
};
// Outer-layer offsets for each part (hat, jacket, sleeves, pants).
const OUTER = { head: [32, 0], body: [0, 16], rarm: [0, 16], larm: [16, 0], rleg: [0, 16], lleg: [-16, 0] };

function fillPart(img, part, ramp, seed, outer = false, rows = null) {
  const [ox, oy] = outer ? OUTER[part] : [0, 0];
  for (const [face, [x, y, w, h]] of Object.entries(PARTS[part])) {
    for (let j = 0; j < h; j++) {
      if (rows && (face === 'front' || face === 'back' || face === 'left' || face === 'right') && !rows(j)) continue;
      for (let i = 0; i < w; i++) {
        // Light from above: tops lighter, undersides darker, a little per-pixel grain.
        const bias = face === 'top' ? -0.6 : face === 'bottom' ? 1.6 : j / h * 0.9;
        img.px(x + i + ox, y + j + oy, pick(ramp, x + i, y + j, seed, bias));
      }
    }
  }
}

// Paints rows [y0, y1] (inclusive, in face-local rows) of every side face of a part.
function band(img, part, y0, y1, ramp, seed, outer = true) {
  const [ox, oy] = outer ? OUTER[part] : [0, 0];
  for (const face of ['front', 'right', 'left', 'back']) {
    const [x, y, w] = PARTS[part][face];
    for (let j = y0; j <= y1; j++) for (let i = 0; i < w; i++) img.px(x + i + ox, y + j + oy, pick(ramp, x + i, j, seed, 0.3));
  }
}

function face(img, f, opts) {
  const skin = SKIN[f], hair = HAIR[f];
  fillPart(img, 'head', skin, 11 + f);
  const [hx, hy] = [8, 8];
  // Hair: crown and sides, a short fringe.
  for (const k of ['top', 'back']) { const [x, y, w, h] = PARTS.head[k]; for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) img.px(x + i, y + j, hair[(i + j + f) % 2]); }
  for (const k of ['right', 'left']) { const [x, y, w] = PARTS.head[k]; for (let j = 0; j < 3; j++) for (let i = 0; i < w; i++) img.px(x + i, y + j, hair[(i + j) % 2]); }
  for (let i = 0; i < 8; i++) img.px(hx + i, hy, hair[i % 2]);
  img.px(hx, hy + 1, hair[1]); img.px(hx + 7, hy + 1, hair[1]);
  // Eyes on row 12 as vanilla, brows above.
  img.px(hx + 1, hy + 4, '#ffffff'); img.px(hx + 2, hy + 4, '#3a2a20');
  img.px(hx + 5, hy + 4, '#3a2a20'); img.px(hx + 6, hy + 4, '#ffffff');
  img.px(hx + 1, hy + 3, hair[1]); img.px(hx + 2, hy + 3, hair[1]); img.px(hx + 5, hy + 3, hair[1]); img.px(hx + 6, hy + 3, hair[1]);
  img.px(hx + 3, hy + 5, skin[2]); img.px(hx + 4, hy + 5, skin[2]);
  img.px(hx + 3, hy + 6, '#6b3f33'); img.px(hx + 4, hy + 6, '#6b3f33');
  // Respirator: a cloth mask over nose and mouth on the hat layer, strapped round the head.
  if (opts.mask) {
    const m = opts.mask;
    for (let j = 5; j <= 7; j++) for (let i = 1; i <= 6; i++) img.px(40 + i, 8 + j, pick(m, i, j, 5, 0.2));
    img.px(43, 14, R.iron[2]); img.px(44, 14, R.iron[2]); // filter
    for (const [x, w] of [[32, 8], [48, 8], [56, 8]]) for (let i = 0; i < w; i++) img.px(x + i, 13, m[m.length - 1]);
  }
}

function armband(img, colors, mark) {
  band(img, 'larm', 2, 3, colors, 21);
  if (mark) for (const [dx, dy] of mark) img.px(52 + dx, 52 + 2 + dy, '#1e1e1e');
}

// The militia's own mark: a small watchtower (two legs, a cabin) on the left armband. Original.
const TOWER = [[1, 0], [2, 0], [1, 1], [2, 1]];

function rank(name, f) {
  const img = new Img(64, 64);
  const s = name.length * 7 + f;
  const jacket = { volunteer: R.canvas, hunter: R.olive, old_guard: R.coat, reformist: R.tan, captain: R.greycoat }[name];
  face(img, f, { mask: name === 'captain' ? R.coat : name === 'reformist' ? R.white : name === 'old_guard' ? R.black : R.cloth });
  fillPart(img, 'body', jacket, s);
  fillPart(img, 'rarm', jacket, s + 1);
  fillPart(img, 'larm', jacket, s + 2);
  fillPart(img, 'rleg', R.trousers, s + 3);
  fillPart(img, 'lleg', R.trousers, s + 4);
  // Bare hands at the cuff ends (bottom faces and the last row of each arm face).
  for (const arm of ['rarm', 'larm']) for (const k of ['front', 'right', 'left', 'back']) { const [x, y, w, h] = PARTS[arm][k]; for (let i = 0; i < w; i++) img.px(x + i, y + h - 1, SKIN[f][1]); }
  // Boots: the lower four rows of each leg, and a belt with a buckle.
  band(img, 'rleg', 8, 11, R.boots, 31, false); band(img, 'lleg', 8, 11, R.boots, 32, false);
  for (let i = 0; i < 8; i++) { img.px(20 + i, 28, R.strap[i % 2]); img.px(32 + i, 28, R.strap[i % 2]); }
  img.px(23, 28, R.iron[1]); img.px(24, 28, R.iron[1]);
  // Patches: scavenged repairs on the jacket front and sleeves.
  const patch = name === 'old_guard' ? R.greycoat : R.cloth;
  img.px(21, 24, patch[1]); img.px(22, 24, patch[2]); img.px(21, 25, patch[2]);
  img.px(45, 25, patch[1]); img.px(46, 26, patch[2]);
  // Buttons down the front.
  for (let y = 21; y <= 27; y += 2) img.px(24, y, name === 'captain' ? GOLD : R.iron[2]);

  if (name === 'volunteer') armband(img, YELLOW, TOWER);
  if (name === 'hunter') {
    armband(img, YELLOW, TOWER);
    // Rusted shoulder plates over both upper arms, a dented helmet, a crossbow strap across the chest.
    band(img, 'rarm', 0, 2, R.rust, 41); band(img, 'larm', 0, 2, R.rust, 42);
    for (const k of ['top', 'front', 'left', 'right', 'back']) { const [x, y, w, h] = PARTS.head[k]; const rows = k === 'top' ? h : 2; for (let j = 0; j < rows; j++) for (let i = 0; i < w; i++) img.px(x + i + 32, y + j, pick(R.iron, x + i, j, 43, 0.4)); }
    img.px(44, 9, R.iron[3]);
    for (let k = 0; k < 8; k++) img.px(20 + k, 20 + Math.min(11, k + 1), R.strap[k % 2]);
  }
  if (name === 'old_guard') {
    armband(img, RED, null);
    // A long coat to the knee (pants layer), a chain across the chest.
    band(img, 'rleg', 0, 5, R.coat, 51); band(img, 'lleg', 0, 5, R.coat, 52);
    for (let k = 0; k < 8; k++) img.px(20 + k, 22 + (k % 2), R.iron[k % 2 ? 2 : 1]);
  }
  if (name === 'reformist') {
    armband(img, R.white, null);
    // A stitched green cross on the white armband: the medics' mark.
    img.px(53, 54, GREEN); img.px(53, 55, GREEN); img.px(52, 55, GREEN); img.px(54, 55, GREEN);
    // A satchel strap and bag at the hip.
    for (let k = 0; k < 8; k++) img.px(27 - k, 20 + Math.min(11, k + 1), R.strap[k % 2]);
    img.px(20, 29, R.strap[0]); img.px(21, 29, R.strap[1]); img.px(20, 30, R.strap[1]);
  }
  if (name === 'captain') {
    armband(img, YELLOW, TOWER);
    // A peaked cap on the hat layer, a long coat, a whistle on a cord.
    for (const k of ['top', 'front', 'left', 'right', 'back']) { const [x, y, w, h] = PARTS.head[k]; const rows = k === 'top' ? h : 2; for (let j = 0; j < rows; j++) for (let i = 0; i < w; i++) img.px(x + i + 32, y + j, pick(R.greycoat, x + i, j, 61, 0.5)); }
    for (let i = 0; i < 8; i++) img.px(40 + i, 10, R.black[0]);
    img.px(43, 8, GOLD); img.px(44, 8, GOLD);
    band(img, 'rleg', 0, 6, R.greycoat, 62); band(img, 'lleg', 0, 6, R.greycoat, 63);
    img.px(26, 21, R.white[1]); img.px(26, 22, R.white[1]); img.px(26, 23, R.iron[0]);
  }
  return img;
}

const RANKS = ['volunteer', 'hunter', 'old_guard', 'reformist', 'captain'];
const sheet = new Img(64 * 5, 64 * 3);
for (const [ri, name] of RANKS.entries()) {
  for (let f = 0; f < 3; f++) {
    const img = rank(name, f);
    // The mobs' skins are tools/art/author_militia.py's now (the suits of the manga's panel); these old player-model
    // skins are kept as previews only, for the wearables drawn from the same code below.
    if (preview) img.save(path.join(preview, `militia/${name}_${f}.png`));
    for (let y = 0; y < 64; y++) for (let x = 0; x < 64; x++) { const c = img.get(x, y); if (c) sheet.px(ri * 64 + x, f * 64 + y, c); }
  }
}
if (preview) sheet.scaled(4).save(path.join(preview, 'militia-sheet-4x.png'));
console.log('wrote', RANKS.length * 3, 'militia skins');

// ======================= Wearables: what members drop, in exactly the gear the skins show =======================
// Armour layers (64x32, vanilla's humanoid armour layout, which is the top half of the 64x64 skin layout):
//   <rank>_layer_1: the mask or headgear (the skin's hat layer) and the jacket (body and right arm, jacket and sleeve
//                   layers merged, the armband drawn round the sleeve, the bare-hand cuff left clear);
//   militia_trousers_layer_2: trousers and belt; cross_eyes_layer_1: a dark jacket with the gang's scarf, back cross and
//                   armband (the Cross-Eyes wear no masks).
// Icons (16x16): vanilla armour silhouettes, shaded top-light with a darker outline, then the rank's own details.
const ARMOR = (n) => preview ? path.join(preview, `armor/${n}.png`) : path.join(ROOT, `src/main/resources/assets/dorohedoro/textures/models/armor/${n}.png`);
const ICON = (n) => preview ? path.join(preview, `item/${n}.png`) : path.join(ROOT, `src/main/resources/assets/dorohedoro/textures/item/${n}.png`);
const opaque = (img, x, y) => img.get(x, y)[3] > 0;
function copyRegion(src, dst, x0, y0, w, h, dx = 0, dy = 0) {
  for (let y = y0; y < y0 + h; y++) for (let x = x0; x < x0 + w; x++) if (opaque(src, x, y)) dst.px(x + dx, y + dy, src.get(x, y));
}
const darken = (hex, k) => '#' + [1, 3, 5].map(i => Math.round(parseInt(hex.slice(i, i + 2), 16) * k).toString(16).padStart(2, '0')).join('');

const ARMBAND = { volunteer: YELLOW, hunter: YELLOW, old_guard: RED, reformist: R.white, captain: YELLOW };
const JACKET = { volunteer: R.canvas, hunter: R.olive, old_guard: R.coat, reformist: R.tan, captain: R.greycoat };
const MASK = { volunteer: R.cloth, hunter: R.cloth, old_guard: R.black, reformist: R.white, captain: R.coat };

function armourLayer1(name) {
  const skin = rank(name, 0), out = new Img(64, 32);
  copyRegion(skin, out, 32, 0, 32, 16);                       // hat layer: mask, straps, helmet or cap
  copyRegion(skin, out, 16, 16, 24, 16);                      // body
  copyRegion(skin, out, 16, 32, 24, 16, 0, -16);              // jacket layer over it
  copyRegion(skin, out, 40, 16, 16, 16);                      // right arm
  copyRegion(skin, out, 40, 32, 16, 16, 0, -16);              // sleeve layer over it
  band(out, 'rarm', 2, 3, ARMBAND[name], 21, false);          // the armband, round both sleeves when worn
  if (name === 'hunter') band(out, 'rarm', 0, 1, R.rust, 41, false);
  for (const k of ['front', 'right', 'left', 'back']) { const [x, y, w, h] = PARTS.rarm[k]; for (let i = 0; i < w; i++) out.d.fill(0, ((y + h - 1) * 64 + x + i) * 4, ((y + h - 1) * 64 + x + i) * 4 + 4); }
  for (let j = 16; j < 20; j++) for (let i = 48; i < 52; i++) out.d.fill(0, (j * 64 + i) * 4, (j * 64 + i) * 4 + 4); // arm bottom: hands
  return out;
}

function trousersLayer2() {
  const out = new Img(64, 32);
  fillPart(out, 'rleg', R.trousers, 71);
  // Waist: the belt round the body's lower rows, trousers below it.
  for (const k of ['front', 'right', 'left', 'back']) {
    const [x, y, w] = PARTS.body[k];
    for (let i = 0; i < w; i++) { out.px(x + i, y + 8, R.strap[i % 2]); for (let j = 9; j <= 11; j++) out.px(x + i, y + j, pick(R.trousers, x + i, j, 72, 0.3)); }
  }
  out.px(23, 28, R.iron[1]); out.px(24, 28, R.iron[1]);
  return out;
}

function crossEyesLayer1() {
  const CE_RED = '#b3241f', CE_RED_DARK = '#7e1a16', SCARF = ['#9a2723', '#7e1c1a', '#5f1412'];
  const JKT = ['#3a3533', '#302c2a', '#272321', '#1f1c1a'];
  const out = new Img(64, 32);
  fillPart(out, 'body', JKT, 81);
  fillPart(out, 'rarm', JKT, 82);
  for (const k of ['front', 'right', 'left', 'back']) { const [x, y, w, h] = PARTS.rarm[k]; for (let i = 0; i < w; i++) out.d.fill(0, ((y + h - 1) * 64 + x + i) * 4, ((y + h - 1) * 64 + x + i) * 4 + 4); }
  for (let j = 16; j < 20; j++) for (let i = 48; i < 52; i++) out.d.fill(0, (j * 64 + i) * 4, (j * 64 + i) * 4 + 4);
  // Scarf at the collar (top and front), the cross across the back, the armband.
  for (let x = 22; x <= 25; x++) { out.px(x, 16, SCARF[1]); out.px(x, 17, SCARF[0]); }
  for (let x = 21; x <= 26; x++) out.px(x, 20, SCARF[1]);
  for (let x = 22; x <= 25; x++) out.px(x, 21, SCARF[0]);
  out.px(23, 22, SCARF[1]); out.px(24, 22, SCARF[2]); out.px(23, 23, SCARF[2]);
  for (let y = 21; y <= 27; y++) { out.px(35, y, CE_RED); out.px(36, y, y % 3 === 0 ? CE_RED_DARK : CE_RED); }
  for (let x = 33; x <= 38; x++) { out.px(x, 23, CE_RED); out.px(x, 24, x % 3 === 0 ? CE_RED_DARK : CE_RED); }
  band(out, 'rarm', 2, 3, [CE_RED, CE_RED_DARK], 83, false);
  return { out, JKT, SCARF, CE_RED };
}

// Icon silhouettes: '#' fill, 'o' outline. Shaded by row, top light.
const CHEST = [
  '................', '..ooo......ooo..', '.o###o....o###o.', '.o####oooo####o.', '.o############o.', '.oo##########oo.',
  '..o##########o..', '...o########o...', '...o########o...', '...o########o...', '...o########o...', '...o########o...',
  '...o########o...', '...oooooooooo...', '................', '................'];
const LEGS = [
  '................', '..oooooooooooo..', '..o##########o..', '..o##########o..', '..o####oo####o..', '..o###o..o###o..',
  '..o###o..o###o..', '..o###o..o###o..', '..o###o..o###o..', '..o###o..o###o..', '..o###o..o###o..', '..o###o..o###o..',
  '..ooooo..ooooo..', '................', '................', '................'];
const MASKSHAPE = [
  '................', '................', '................', '................', '................', '................',
  '................', 'oo............oo', '.oo..oooooo..oo.', '...oo######oo...', '...o########o...', '...o###ff###o...',
  '...o###ff###o...', '....o######o....', '.....oooooo.....', '................'];
function icon(shape, ramp, extra) {
  const img = new Img(16, 16), outline = darken(ramp[ramp.length - 1], 0.7);
  shape.forEach((row, y) => [...row].forEach((ch, x) => {
    if (ch === 'o') img.px(x, y, outline);
    else if (ch === '#') img.px(x, y, ramp[Math.min(ramp.length - 1, Math.floor(y / 16 * ramp.length + hash(x, y, 9) * 0.6))]);
    else if (ch === 'f') img.px(x, y, R.iron[y % 2 ? 2 : 1]);
  }));
  if (extra) extra(img, outline);
  return img;
}
function headgear(name) {
  return icon(MASKSHAPE, MASK[name], (img) => {
    if (name === 'hunter') {
      // A dented iron helmet above the mask.
      const dome = ['.....oooooo.....', '...oo######oo...', '..o##########o..', '..o##########o..', '..oooooooooooo..'];
      dome.forEach((row, y) => [...row].forEach((ch, x) => { if (ch !== '.') img.px(x, y + 1, ch === 'o' ? darken(R.iron[3], 0.7) : R.iron[Math.min(3, y)]); }));
      img.px(9, 3, R.iron[3]);
    }
    if (name === 'captain') {
      // A peaked cap with a gold badge, the black peak over the brow.
      const cap = ['....oooooooo....', '...o########o...', '...o###gg###o...', '..oooooooooooo..', '.obbbbbbbbbbbbo.'];
      cap.forEach((row, y) => [...row].forEach((ch, x) => {
        const c = ch === 'o' ? darken(R.greycoat[3], 0.7) : ch === '#' ? R.greycoat[Math.min(3, y)] : ch === 'g' ? GOLD : ch === 'b' ? R.black[1] : null;
        if (c) img.px(x, y + 1, c);
      }));
    }
  });
}
function coat(name) {
  return icon(CHEST, JACKET[name], (img) => {
    const btn = name === 'captain' ? GOLD : R.iron[1];
    for (let y = 5; y <= 11; y += 2) img.px(8, y, btn);
    // The armband on the item's left sleeve.
    img.px(2, 4, ARMBAND[name][0]); img.px(3, 4, ARMBAND[name][0]); img.px(4, 4, ARMBAND[name][1] || ARMBAND[name][0]);
    if (name === 'reformist') img.px(3, 4, GREEN);
    if (name === 'hunter') { img.px(2, 2, R.rust[0]); img.px(3, 2, R.rust[1]); img.px(12, 2, R.rust[0]); img.px(13, 2, R.rust[1]); }
    if (name === 'old_guard') for (let x = 4; x <= 11; x++) img.px(x, 6, R.iron[x % 2 ? 2 : 1]);
    if (name === 'reformist') for (let k = 0; k < 6; k++) img.px(11 - k, 5 + k, R.strap[k % 2]);
  });
}

// The Militia's own wearables follow their suits now (tools/art/author_militia.py, 2026-12-03); the old gear is drawn
// only into a preview folder. The Cross-Eyes' jacket is still this file's.
if (preview) {
  for (const name of RANKS) {
    armourLayer1(name).save(ARMOR(`militia_${name}_layer_1`));
    headgear(name).save(ICON(`militia_${name}_mask`));
    coat(name).save(ICON(`militia_${name}_coat`));
  }
  trousersLayer2().save(ARMOR('militia_trousers_layer_2'));
  icon(LEGS, R.trousers, (img) => { for (let x = 3; x <= 12; x++) img.px(x, 2, R.strap[x % 2]); img.px(7, 2, R.iron[1]); img.px(8, 2, R.iron[1]); }).save(ICON('militia_trousers'));
}
const ce = crossEyesLayer1();
ce.out.save(ARMOR('cross_eyes_layer_1'));
icon(CHEST, ce.JKT, (img) => {
  for (let x = 6; x <= 9; x++) { img.px(x, 4, ce.SCARF[0]); img.px(x, 5, ce.SCARF[1]); }
  img.px(7, 6, ce.SCARF[1]); img.px(8, 6, ce.SCARF[2]);
  img.px(2, 4, ce.CE_RED); img.px(3, 4, ce.CE_RED); img.px(4, 4, ce.CE_RED);
}).save(ICON('cross_eyes_jacket'));
console.log(preview ? 'wrote the old militia wearables and the Cross-Eyes jacket' : 'wrote the Cross-Eyes jacket');
