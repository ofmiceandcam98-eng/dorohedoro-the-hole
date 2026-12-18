// Realm doors: the Sorcerers' World Door and the Hell Gate Door, in the style of the frame blocks they are crafted
// from (reinforced door frame: slate panels in bone trim; etched gate stone: dark red stone), on vanilla's door layout:
// a 16x16 top and bottom half, plus a 16x16 item icon drawn from the two halves as vanilla's door items are.
//   node tools/ui/gen-realm-doors.mjs              install into src/main/resources/assets/dorohedoro/textures
//   node tools/ui/gen-realm-doors.mjs <previewDir> candidates only
// Deterministic: running it again gives identical files.
import { Img } from './png.mjs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const preview = process.argv[2];
const out = (dir, n) => preview ? path.join(preview, dir, n + '.png') : path.join(ROOT, 'src/main/resources/assets/dorohedoro/textures', dir, n + '.png');
const hash = (x, y, s) => { let h = (x * 374761393 + y * 668265263 + s * 2147483647) | 0; h = (h ^ (h >>> 13)) * 1274126177 | 0; return ((h ^ (h >>> 16)) >>> 0) / 4294967296; };

const STYLES = {
  sorcerers_door: {
    trim: ['#c9bc98', '#b4a888', '#8f8468', '#6e6550'],
    panel: ['#41464d', '#3a3f46', '#30343a', '#272b30'],
    glow: ['#b8ecea', '#8fd6d2', '#5fb0ae', '#3e8c8c'],
    bar: '#24282c',
  },
  hell_door: {
    trim: ['#7a3a2c', '#6e3428', '#58291f', '#421e17'],
    panel: ['#4a2a26', '#40241f', '#36201c', '#2b1916'],
    glow: ['#ffd27a', '#ffb347', '#e86a2c', '#b8401c'],
    bar: '#1c1110',
  },
};

function shade(ramp, x, y, s, bias) { return ramp[Math.max(0, Math.min(ramp.length - 1, Math.floor(hash(x, y, s) * 1.6 + bias)))]; }

// The bottom half: two sunken panels in a trimmed frame, rivets at the panel corners, a handle near the top.
function bottom(st, s) {
  const img = new Img(16, 16);
  for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
    const edge = x === 0 || x === 15 || y === 15 || y === 7 || x === 7 || x === 8;
    if (edge) img.px(x, y, x === 0 || y === 7 ? st.trim[1] : st.trim[2]);
    else img.px(x, y, shade(st.panel, x, y, s, (x === 1 || x === 9 || y === 0 || y === 8) ? 1.4 : 0.6));
  }
  for (const [x, y] of [[2, 1], [5, 1], [10, 1], [13, 1], [2, 13], [5, 13], [10, 13], [13, 13]]) img.px(x, y, st.trim[0]);
  img.px(12, 4, st.trim[0]); img.px(13, 4, st.trim[1]); img.px(12, 5, st.trim[3]); img.px(13, 5, st.trim[3]);
  return img;
}

// The top half: a barred window onto the other world's light, in the same trim.
function top(st, s) {
  const img = new Img(16, 16);
  for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
    const edge = x === 0 || x === 15 || y === 0;
    if (edge) img.px(x, y, x === 0 || y === 0 ? st.trim[1] : st.trim[2]);
    else img.px(x, y, shade(st.panel, x, y, s, 0.6));
  }
  // Window frame, then glow inside it, brightest at the centre, with a cross of bars.
  for (let y = 2; y <= 11; y++) for (let x = 2; x <= 13; x++) {
    const rim = x === 2 || x === 13 || y === 2 || y === 11;
    if (rim) { img.px(x, y, y === 2 || x === 2 ? st.trim[2] : st.trim[1]); continue; }
    const d = Math.abs(x - 7.5) / 5 + Math.abs(y - 6.5) / 4;
    img.px(x, y, st.glow[Math.max(0, Math.min(3, Math.floor(d * 2 + hash(x, y, s + 5) * 0.8)))]);
  }
  for (let y = 3; y <= 10; y++) { img.px(7, y, st.bar); img.px(8, y, st.bar); }
  for (let x = 3; x <= 12; x++) img.px(x, 6, st.bar);
  for (const [x, y] of [[2, 13], [5, 13], [10, 13], [13, 13]]) img.px(x, y, st.trim[0]);
  return img;
}

// The item: the door seen whole, half width, as vanilla's door icons are drawn.
function item(t, b, st) {
  const img = new Img(16, 16);
  for (let y = 0; y < 16; y++) for (let x = 4; x < 12; x++) {
    const src = y < 8 ? t : b, sx = (x - 4) * 2, sy = (y % 8) * 2;
    const c = src.get(sx, sy);
    img.px(x, y, c);
  }
  for (let y = 0; y < 16; y++) { img.px(4, y, st.trim[1]); img.px(11, y, st.trim[3]); }
  for (let x = 4; x < 12; x++) { img.px(x, 0, st.trim[1]); img.px(x, 15, st.trim[3]); }
  return img;
}

for (const [name, st] of Object.entries(STYLES)) {
  const s = name.length;
  const b = bottom(st, s), t = top(st, s + 1);
  b.save(out('block', name + '_bottom'));
  t.save(out('block', name + '_top'));
  item(t, b, st).save(out('item', name));
}
console.log('wrote 2 realm doors');
