// The En Family's goons: [RECON] the family's dark suits and ties, and a plain pale cloth mask (sorcerers go masked), a
// small red mushroom pin on the lapel for En's magic. An original design, drawn on Minecraft's 64x64 player skin layout
// in a vanilla-style palette (flat 3-4 tone ramps, per-pixel variation from a fixed hash, no gradients).
//   roles: guard, steward, doorman   x   faces: 0, 1, 2   = 9 skins
//   node tools/ui/gen-en-goons.mjs                 install textures/entity/en_goon/<role>_<face>.png
//   node tools/ui/gen-en-goons.mjs <previewDir>    candidates only, plus an enlarged sheet
// Deterministic: running it again gives identical files.
import { Img } from './png.mjs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const preview = process.argv[2];

const hash = (x, y, s) => { let h = (x * 374761393 + y * 668265263 + s * 2147483647) | 0; h = (h ^ (h >>> 13)) * 1274126177 | 0; return ((h ^ (h >>> 16)) >>> 0) / 4294967296; };
const pick = (ramp, x, y, s, bias = 0) => ramp[Math.max(0, Math.min(ramp.length - 1, Math.floor(hash(x, y, s) * ramp.length * 0.75 + bias)))];

const SKIN = [['#c99a7b', '#b5856a', '#9c6f56'], ['#8d5d43', '#7a4e37', '#663f2c'], ['#e0b597', '#cfa184', '#b88a6e']];
const HAIR = [['#2a2a2a', '#1c1c1c'], ['#3b2a1f', '#2c1f17'], ['#5a5048', '#4a423b']];
const R = {
  suit: ['#2c2b30', '#252429', '#1e1d22', '#18171b'],
  burgundy: ['#5c2228', '#4e1c22', '#40171c', '#331216'],
  trousers: ['#26252a', '#1f1e23', '#19181c'],
  shoes: ['#141313', '#0e0d0d'],
  shirt: ['#e6e2da', '#d4cfc5', '#bfb9ae'],
  gloves: ['#ebe8e2', '#d8d4cc'],
  apron: ['#dcd7cc', '#cbc5b9', '#b6afa2'],
  black: ['#1f1f1f', '#171717'],
};
const MASKS = [['#e9e3d3', '#dcd5c3', '#c9c1ad'], ['#d8d4cc', '#c8c3b9', '#b3ada2'], ['#e4d7bd', '#d4c6aa', '#bfb194']];
const TIE = { guard: ['#8c1f1f', '#6e1818'], steward: ['#1a1a1a', '#111111'], doorman: ['#c9a43a', '#a8882e'] };
const GOLD = '#c9a43a', MUSH = ['#b3241f', '#e8e2d6'];

const PARTS = {
  head: { top: [8, 0, 8, 8], bottom: [16, 0, 8, 8], right: [0, 8, 8, 8], front: [8, 8, 8, 8], left: [16, 8, 8, 8], back: [24, 8, 8, 8] },
  body: { top: [20, 16, 8, 4], bottom: [28, 16, 8, 4], right: [16, 20, 4, 12], front: [20, 20, 8, 12], left: [28, 20, 4, 12], back: [32, 20, 8, 12] },
  rarm: { top: [44, 16, 4, 4], bottom: [48, 16, 4, 4], right: [40, 20, 4, 12], front: [44, 20, 4, 12], left: [48, 20, 4, 12], back: [52, 20, 4, 12] },
  larm: { top: [36, 48, 4, 4], bottom: [40, 48, 4, 4], right: [32, 52, 4, 12], front: [36, 52, 4, 12], left: [40, 52, 4, 12], back: [44, 52, 4, 12] },
  rleg: { top: [4, 16, 4, 4], bottom: [8, 16, 4, 4], right: [0, 20, 4, 12], front: [4, 20, 4, 12], left: [8, 20, 4, 12], back: [12, 20, 4, 12] },
  lleg: { top: [20, 48, 4, 4], bottom: [24, 48, 4, 4], right: [16, 52, 4, 12], front: [20, 52, 4, 12], left: [24, 52, 4, 12], back: [28, 52, 4, 12] },
};
const OUTER = { head: [32, 0], body: [0, 16], rarm: [0, 16], larm: [16, 0], rleg: [0, 16], lleg: [-16, 0] };

function fillPart(img, part, ramp, seed, outer = false) {
  const [ox, oy] = outer ? OUTER[part] : [0, 0];
  for (const [face, [x, y, w, h]] of Object.entries(PARTS[part])) {
    for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) {
      const bias = face === 'top' ? -0.6 : face === 'bottom' ? 1.6 : j / h * 0.9;
      img.px(x + i + ox, y + j + oy, pick(ramp, x + i, y + j, seed, bias));
    }
  }
}
function band(img, part, y0, y1, ramp, seed, outer = false) {
  const [ox, oy] = outer ? OUTER[part] : [0, 0];
  for (const face of ['front', 'right', 'left', 'back']) {
    const [x, y, w] = PARTS[part][face];
    for (let j = y0; j <= y1; j++) for (let i = 0; i < w; i++) img.px(x + i + ox, y + j + oy, pick(ramp, x + i, j, seed, 0.3));
  }
}

function head(img, f, role) {
  const skin = SKIN[f], hair = HAIR[f], mask = MASKS[f];
  fillPart(img, 'head', skin, 11 + f);
  // Hair: crown, back and the sides' top rows (seen above the mask's ties).
  for (const k of ['top', 'back']) { const [x, y, w, h] = PARTS.head[k]; for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) img.px(x + i, y + j, hair[(i + j + f) % 2]); }
  for (const k of ['right', 'left']) { const [x, y, w] = PARTS.head[k]; for (let j = 0; j < 3; j++) for (let i = 0; i < w; i++) img.px(x + i, y + j, hair[(i + j) % 2]); }
  // The mask on the hat layer: the whole face from the brow down, wrapping the cheeks, tied at the back.
  const [fx, fy] = [40, 8];
  for (let j = 1; j <= 7; j++) for (let i = 0; i < 8; i++) img.px(fx + i, fy + j, pick(mask, i, j, 7 + f, j / 8));
  for (const sx of [32, 48]) for (let j = 1; j <= 7; j++) for (let i = 0; i < 8; i++)
    if ((sx === 32 ? i >= 3 : i <= 4)) img.px(sx + i, 8 + j, pick(mask, sx + i, j, 9 + f, 0.4));
  // Ties across the back of the head.
  for (let i = 0; i < 8; i++) img.px(56 + i, 12, mask[2]);
  img.px(59, 13, mask[2]); img.px(60, 13, mask[2]);
  // Eyeholes (dark, a glint), a stitched mouth seam, a stain or mark per face.
  const eye = '#141210';
  img.px(fx + 1, fy + 4, eye); img.px(fx + 2, fy + 4, eye); img.px(fx + 5, fy + 4, eye); img.px(fx + 6, fy + 4, eye);
  img.px(fx + 2, fy + 4, '#3a2f2a'); img.px(fx + 5, fy + 4, '#3a2f2a');
  for (let i = 2; i <= 5; i++) img.px(fx + i, fy + 6, i % 2 ? mask[2] : '#6f665a');
  if (f === 1) { img.px(fx + 6, fy + 2, '#8c7a62'); img.px(fx + 6, fy + 3, '#8c7a62'); }
  if (f === 2) { img.px(fx + 1, fy + 6, '#7a2a24'); }
  // The doorman's black cap with a gold band; the steward's hair is combed flat (no cap).
  if (role === 'doorman') {
    for (const k of ['top', 'front', 'left', 'right', 'back']) { const [x, y, w, h] = PARTS.head[k]; const rows = k === 'top' ? h : 2; for (let j = 0; j < rows; j++) for (let i = 0; i < w; i++) img.px(x + i + 32, y + j, pick(R.black, x + i, j, 21)); }
    for (const k of ['front', 'left', 'right', 'back']) { const [x, y, w] = PARTS.head[k]; for (let i = 0; i < w; i++) img.px(x + i + 32, y + 1, GOLD); }
  }
}

function goon(role, f) {
  const img = new Img(64, 64);
  const s = role.length * 5 + f;
  const jacket = role === 'doorman' ? R.burgundy : R.suit;
  head(img, f, role);
  fillPart(img, 'body', jacket, s);
  fillPart(img, 'rarm', jacket, s + 1);
  fillPart(img, 'larm', jacket, s + 2);
  fillPart(img, 'rleg', R.trousers, s + 3);
  fillPart(img, 'lleg', R.trousers, s + 4);
  // Shirt collar and tie in the jacket's V, lapels either side.
  const [bx, by] = [20, 20];
  for (let j = 0; j <= 4; j++) for (let i = 3 - Math.min(j, 1); i <= 4 + Math.min(j, 1); i++) if (j <= 3 || i === 3 || i === 4) img.px(bx + i, by + j, R.shirt[j === 0 ? 0 : 1]);
  for (let j = 1; j <= 6; j++) { img.px(bx + 3, by + j, TIE[role][j % 2]); img.px(bx + 4, by + j, TIE[role][(j + 1) % 2]); }
  img.px(bx + 3, by + 7, TIE[role][1]);
  img.px(bx + 2, by + 1, jacket[3]); img.px(bx + 5, by + 1, jacket[3]); img.px(bx + 1, by + 2, jacket[3]); img.px(bx + 6, by + 2, jacket[3]);
  // The mushroom pin on the left lapel.
  img.px(bx + 6, by + 3, MUSH[0]); img.px(bx + 6, by + 4, MUSH[1]);
  // Buttons, a belt line, cuffs: shirt cuffs then hands (gloves for the steward and doorman).
  for (const y of [by + 8, by + 10]) img.px(bx + 3, y, role === 'doorman' ? GOLD : R.black[0]);
  if (role === 'doorman') for (const y of [by + 8, by + 10]) img.px(bx + 4, y, GOLD);
  const hand = role === 'guard' ? SKIN[f] : R.gloves;
  for (const arm of ['rarm', 'larm']) for (const k of ['front', 'right', 'left', 'back']) {
    const [x, y, w, h] = PARTS[arm][k];
    for (let i = 0; i < w; i++) { img.px(x + i, y + h - 3, R.shirt[1]); img.px(x + i, y + h - 2, hand[0]); img.px(x + i, y + h - 1, hand[1]); }
  }
  for (const arm of ['rarm', 'larm']) { const [x, y, w, h] = PARTS[arm].bottom; for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) img.px(x + i, y + j, hand[1]); }
  // Shoes on the lowest two rows; a crease down the trouser fronts.
  band(img, 'rleg', 10, 11, R.shoes, 31); band(img, 'lleg', 10, 11, R.shoes, 32);
  for (let j = 0; j <= 9; j++) { img.px(5, 20 + j, R.trousers[2]); img.px(21, 52 + j, R.trousers[2]); }
  // The steward's apron over the trousers' front (pants layer, front faces only) and the jacket's lower front.
  if (role === 'steward') {
    for (const [x, y] of [[4, 36], [4, 52]]) for (let j = 0; j <= 7; j++) for (let i = 0; i < 4; i++) img.px(x + i, y + j, pick(R.apron, x + i, j, 41, j / 8));
    for (let j = 8; j <= 11; j++) for (let i = 0; i < 8; i++) img.px(20 + i, 36 + j, pick(R.apron, i, j, 42, 0.2));
  }
  // The guard's long coat to the knee over the trousers (pants layer).
  if (role === 'guard') { band(img, 'rleg', 0, 4, R.suit, 51, true); band(img, 'lleg', 0, 4, R.suit, 52, true); }
  return img;
}

const ROLES = ['guard', 'steward', 'doorman'];
const sheet = new Img(64 * 3, 64 * 3);
for (const [ri, role] of ROLES.entries()) for (let f = 0; f < 3; f++) {
  const img = goon(role, f);
  const dest = preview ? path.join(preview, `en_goon/${role}_${f}.png`)
    : path.join(ROOT, `src/main/resources/assets/dorohedoro/textures/entity/en_goon/${role}_${f}.png`);
  img.save(dest);
  for (let y = 0; y < 64; y++) for (let x = 0; x < 64; x++) { const c = img.get(x, y); if (c) sheet.px(ri * 64 + x, f * 64 + y, c); }
}
if (preview) sheet.scaled(4).save(path.join(preview, 'en-goon-sheet-4x.png'));
console.log('wrote', ROLES.length * 3, 'En Family goon skins');
