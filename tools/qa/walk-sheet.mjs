// Contact sheets for the walk check (-Pqa_mode=walk):
//   node tools/qa/walk-sheet.mjs <screenshotDir> <outDir> [charactersPerSheet]
// One row per character: side1 side2 side3 front still, each cropped to the middle of the frame and halved, so a
// stride can be read across the row and the legs compared character to character.
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';

function decode(file) {
  const buf = fs.readFileSync(file);
  let p = 8, w, h, ct;
  const idat = [];
  while (p < buf.length) {
    const len = buf.readUInt32BE(p), type = buf.toString('latin1', p + 4, p + 8), data = buf.subarray(p + 8, p + 8 + len);
    if (type === 'IHDR') {
      w = data.readUInt32BE(0); h = data.readUInt32BE(4); ct = data[9];
      if (data[8] !== 8 || data[12] !== 0) throw new Error('unsupported PNG ' + file);
    } else if (type === 'IDAT') idat.push(data);
    else if (type === 'IEND') break;
    p += 12 + len;
  }
  const bpp = ct === 6 ? 4 : ct === 2 ? 3 : 0;
  if (!bpp) throw new Error('color type ' + ct + ' in ' + file);
  const raw = zlib.inflateSync(Buffer.concat(idat)), stride = w * bpp, out = Buffer.alloc(w * h * 3);
  let prev = Buffer.alloc(stride), cur = Buffer.alloc(stride);
  for (let y = 0; y < h; y++) {
    const f = raw[y * (stride + 1)], line = raw.subarray(y * (stride + 1) + 1, (y + 1) * (stride + 1));
    for (let i = 0; i < stride; i++) {
      const a = i >= bpp ? cur[i - bpp] : 0, b = prev[i], c = i >= bpp ? prev[i - bpp] : 0;
      let v = line[i];
      if (f === 1) v += a;
      else if (f === 2) v += b;
      else if (f === 3) v += (a + b) >> 1;
      else if (f === 4) {
        const pp = a + b - c, pa = Math.abs(pp - a), pb = Math.abs(pp - b), pc = Math.abs(pp - c);
        v += pa <= pb && pa <= pc ? a : pb <= pc ? b : c;
      }
      cur[i] = v & 255;
    }
    for (let x = 0; x < w; x++) for (let k = 0; k < 3; k++) out[(y * w + x) * 3 + k] = cur[x * bpp + k];
    [prev, cur] = [cur, prev];
  }
  return { w, h, px: out };
}

function encode(w, h, px) {
  const raw = Buffer.alloc((w * 3 + 1) * h);
  for (let y = 0; y < h; y++) px.copy(raw, y * (w * 3 + 1) + 1, y * w * 3, (y + 1) * w * 3);
  const chunk = (t, d) => {
    const b = Buffer.alloc(12 + d.length);
    b.writeUInt32BE(d.length, 0); b.write(t, 4, 'latin1'); d.copy(b, 8);
    b.writeUInt32BE(zlib.crc32(Buffer.concat([Buffer.from(t, 'latin1'), d])) >>> 0, 8 + d.length);
    return b;
  };
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(w, 0); ihdr.writeUInt32BE(h, 4); ihdr[8] = 8; ihdr[9] = 2;
  return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', ihdr),
    chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0))]);
}

const [dir, outDir, per = '5'] = process.argv.slice(2);
if (!dir || !outDir) {
  console.error('usage: node tools/qa/walk-sheet.mjs <screenshotDir> <outDir> [charactersPerSheet]');
  process.exit(1);
}
const VIEWS = ['side1', 'side2', 'side3', 'front', 'still'];
const NAME = /^qa-walk-(\d\d-.+?)-(side\d|front|still)\.png$/;
const chars = [...new Set(fs.readdirSync(dir).map(f => f.match(NAME)?.[1]).filter(Boolean))].sort();
fs.mkdirSync(outDir, { recursive: true });
let cellW = 0, cellH = 0;
const cells = {};
for (const c of chars) for (const v of VIEWS) {
  const f = path.join(dir, `qa-walk-${c}-${v}.png`);
  if (!fs.existsSync(f)) continue;
  const img = decode(f);
  // The middle 46% of the width and 80% of the height, halved with a 2x2 box filter.
  const cw = Math.floor(img.w * 0.46), ch = Math.floor(img.h * 0.8);
  const x0 = Math.floor((img.w - cw) / 2), y0 = Math.floor((img.h - ch) / 2), ow = cw >> 1, oh = ch >> 1;
  const px = Buffer.alloc(ow * oh * 3);
  for (let y = 0; y < oh; y++) for (let x = 0; x < ow; x++) for (let k = 0; k < 3; k++) {
    let s = 0;
    for (const [dx, dy] of [[0, 0], [1, 0], [0, 1], [1, 1]]) s += img.px[((y0 + y * 2 + dy) * img.w + x0 + x * 2 + dx) * 3 + k];
    px[(y * ow + x) * 3 + k] = s >> 2;
  }
  cells[`${c}/${v}`] = { w: ow, h: oh, px };
  cellW = Math.max(cellW, ow);
  cellH = Math.max(cellH, oh);
}
const pad = 4, n = Number(per);
for (let s = 0; s * n < chars.length; s++) {
  const group = chars.slice(s * n, s * n + n);
  const W = VIEWS.length * (cellW + pad) + pad, H = group.length * (cellH + pad) + pad;
  const px = Buffer.alloc(W * H * 3, 40);
  group.forEach((c, r) => VIEWS.forEach((v, i) => {
    const cell = cells[`${c}/${v}`];
    if (!cell) return;
    const ox = pad + i * (cellW + pad), oy = pad + r * (cellH + pad);
    for (let y = 0; y < cell.h; y++) cell.px.copy(px, ((oy + y) * W + ox) * 3, y * cell.w * 3, (y + 1) * cell.w * 3);
  }));
  const name = path.join(outDir, `walk-sheet-${s + 1}.png`);
  fs.writeFileSync(name, encode(W, H, px));
  console.log(name + ': ' + group.join(', '));
}
