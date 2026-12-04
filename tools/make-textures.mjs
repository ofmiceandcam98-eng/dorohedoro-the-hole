// Generates the mod's block and item textures as 16x PNGs, using only Node built-ins.
// All art here is procedural and original. Re-run with: node tools/make-textures.mjs
import { deflateSync } from 'node:zlib';
import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname } from 'node:path';

const crcTable = Array.from({ length: 256 }, (_, n) => {
  let c = n;
  for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
  return c >>> 0;
});
const crc = (buf) => {
  let c = 0xffffffff;
  for (const b of buf) c = crcTable[(c ^ b) & 255] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
};
function chunk(type, data) {
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length);
  const body = Buffer.concat([Buffer.from(type), data]);
  const sum = Buffer.alloc(4);
  sum.writeUInt32BE(crc(body));
  return Buffer.concat([len, body, sum]);
}
function png(size, pixel) {
  const rows = [];
  for (let y = 0; y < size; y++) {
    const row = Buffer.alloc(1 + size * 4);
    for (let x = 0; x < size; x++) row.set(pixel(x, y), 1 + x * 4);
    rows.push(row);
  }
  const header = Buffer.alloc(13);
  header.writeUInt32BE(size, 0);
  header.writeUInt32BE(size, 4);
  header[8] = 8;
  header[9] = 6;
  return Buffer.concat([
    Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
    chunk('IHDR', header),
    chunk('IDAT', deflateSync(Buffer.concat(rows))),
    chunk('IEND', Buffer.alloc(0)),
  ]);
}
const noise = (x, y, s) => {
  let h = Math.imul((x * 73856093) ^ (y * 19349663) ^ (s * 83492791), 0x5bd1e995);
  h ^= h >>> 13;
  h = Math.imul(h, 0x5bd1e995);
  return ((h ^ (h >>> 15)) >>> 0) / 4294967295;
};
const mix = (a, b, t) => a.map((v, i) => Math.round(v + (b[i] - v) * t));
const save = (path, data) => {
  mkdirSync(dirname(path), { recursive: true });
  writeFileSync(path, data);
};
const root = 'src/main/resources/assets/dorohedoro/textures';

// Riveted sheet steel, streaked with rust running down from the seams.
save(`${root}/block/rusted_plating.png`, png(16, (x, y) => {
  const steel = [92, 74, 62];
  const rust = [146, 76, 38];
  const dark = [48, 38, 34];
  const streak = noise(x, 0, 5) * 0.7 + noise(x, y >> 2, 6) * 0.3;
  let c = mix(steel, rust, Math.min(1, streak * 1.1 + y / 40));
  c = mix(c, [c[0] + 14, c[1] + 10, c[2] + 8], noise(x, y, 7) * 0.5);
  if (y === 0 || y === 15 || x === 0 || x === 15) c = dark;
  if ((x === 2 || x === 13) && (y === 2 || y === 13)) c = [176, 150, 120];
  return [...c, 255];
}));

// A compacted heap of pipe ends, gears and sheet offcuts.
save(`${root}/block/industrial_debris.png`, png(16, (x, y) => {
  const cell = noise(x >> 2, y >> 2, 11);
  const palette = [[70, 62, 56], [112, 72, 44], [58, 66, 62], [134, 96, 58], [40, 36, 34]];
  let c = palette[Math.floor(cell * palette.length) % palette.length];
  c = mix(c, [24, 20, 18], noise(x, y, 12) * 0.45);
  if ((x & 3) === 0 && noise(x, y, 13) > 0.55) c = [22, 18, 16];
  return [...c, 255];
}));

// A twisted shard of salvaged metal.
save(`${root}/item/scrap_metal.png`, png(16, (x, y) => {
  const inShard = Math.abs(x - y) < 5 && x + y > 7 && x + y < 24 && noise(x, y, 21) > 0.12;
  if (!inShard) return [0, 0, 0, 0];
  const edge = Math.abs(x - y) === 4;
  const base = mix([120, 112, 104], [150, 84, 44], noise(x, y, 22));
  return [...(edge ? mix(base, [40, 34, 30], 0.6) : base), 255];
}));

// Nether Door: blackened iron plates over obsidian, with a riveted crimson-gold frame.
// The upper panel has a narrow grille that glows ember red; the lower panel carries a heavy crossbar.
const netherDoor = (upper) => (x, y) => {
  const obsidian = mix([20, 12, 30], [44, 26, 58], noise(x >> 1, y >> 1, upper ? 31 : 32) * 0.8);
  const trim = mix([118, 32, 26], [170, 120, 48], noise(x, y, 33) * 0.6);
  let c = (y % 8 === 0 || x === 8) ? mix(obsidian, [8, 4, 12], 0.6) : obsidian;
  if (x === 0 || x === 15 || (upper && y === 0) || (!upper && y === 15)) c = trim;
  if ((x === 1 || x === 14) && (y % 5 === 2)) c = [214, 168, 72];
  if (upper && x >= 5 && x <= 10 && y >= 4 && y <= 10) {
    const bar = x % 2 === 1;
    c = bar ? [36, 24, 28] : mix([255, 96, 32], [180, 30, 20], noise(x, y, 34));
  }
  if (!upper && y >= 6 && y <= 8 && x >= 1 && x <= 14) c = mix(trim, [60, 22, 18], y === 7 ? 0.2 : 0.5);
  if (!upper && x === 12 && (y === 4 || y === 10)) c = [214, 168, 72];
  return [...c, 255];
};
save(`${root}/block/nether_door_top.png`, png(16, netherDoor(true)));
save(`${root}/block/nether_door_bottom.png`, png(16, netherDoor(false)));

// Item icon: the door seen head-on, two storeys tall in one tile.
save(`${root}/item/nether_door.png`, png(16, (x, y) => {
  if (x < 3 || x > 12) return [0, 0, 0, 0];
  const lx = Math.round((x - 3) * 15 / 9);
  const top = y < 8;
  const [r, g, b] = netherDoor(top)(lx, top ? y * 2 : (y - 8) * 2);
  return [r, g, b, 255];
}));
// Hell Rock: near-black stone with faint rust-red veins and pale fracture lines.
save(`${root}/block/hell_rock.png`, png(16, (x, y) => {
  let c = mix([30, 26, 26], [52, 44, 42], noise(x >> 1, y >> 1, 41));
  c = mix(c, [24, 20, 20], noise(x, y, 42) * 0.5);
  const vein = Math.abs(((x * 3 + y * 5 + Math.floor(noise(x >> 2, y >> 2, 43) * 9)) % 17) - 8) < 1;
  if (vein) c = mix(c, [110, 38, 30], 0.55);
  if (noise(x, y, 44) > 0.94) c = [92, 86, 82];
  return [...c, 255];
}));

// Ash Soil: grey ash with darker cinders and a few pale flecks.
save(`${root}/block/ash_soil.png`, png(16, (x, y) => {
  let c = mix([96, 92, 88], [128, 124, 120], noise(x, y, 51));
  if (noise(x >> 1, y >> 1, 52) > 0.78) c = mix(c, [54, 50, 48], 0.6);
  if (noise(x, y, 53) > 0.95) c = [176, 172, 166];
  return [...c, 255];
}));
console.log('textures written');
