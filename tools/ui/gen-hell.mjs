// Hell's own art, in the vanilla style (short palettes, hand-placed pixels).
//   node tools/ui/gen-hell.mjs                install into src/main/resources/assets/dorohedoro/textures
//   node tools/ui/gen-hell.mjs <previewDir>   candidates only
// The falling dead [CANON: "a constant rain of dead sorcerers", ant-sized]: four 8x8 particle poses of a tiny
// tumbling figure, a pale head on a dark body.
import { Img } from './png.mjs';
import path from 'node:path';
import fs from 'node:fs';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const preview = process.argv[2];
const out = (dir, n) => preview ? path.join(preview, dir, n + '.png') : path.join(ROOT, 'src/main/resources/assets/dorohedoro/textures', dir, n + '.png');

const PAL = { H: '#c9b79a', h: '#a8957a', B: '#2b2523', b: '#3d3431', L: '#4a3f3b' };
const POSES = [
  ['...Hh...', '...hh...', 'L.BbbB.L', '.LBbbBL.', '..BbbB..', '..B..B..', '.L....L.', '........'],
  ['........', '..Hh....', '..hhBB..', '...BbBL.', '..LBbB..', '...B.B..', '...L.L..', '........'],
  ['........', '.L....L.', '..B..B..', '..BbbB..', '.LBbbBL.', 'L.BbbB.L', '...Hh...', '...hh...'],
  ['........', '.L......', '..LBB.Hh', '..BbbBhh', '..LBB...', '.L..L...', '........', '........'],
];
POSES.forEach((rows, i) => {
  const img = new Img(8, 8);
  rows.forEach((row, y) => [...row].forEach((ch, x) => { if (PAL[ch]) img.px(x, y, PAL[ch]); }));
  img.save(out('particle', 'falling_dead_' + i));
});
console.log('wrote', POSES.length, 'falling dead sprites');

// The Blood Bucket's fill: vanilla's water bucket with the blue turned red. The water's pixels are found by comparing
// vanilla's water_bucket.png with bucket.png in the Minecraft client jar, and only those pixels are recoloured and saved;
// the model draws vanilla's own bucket (item/bucket) underneath, so no vanilla art is copied into the mod.
//   MC_JAR=<path to minecraft client jar> overrides where the jar is looked for.
{
  const os = await import('node:os');
  const { readPng } = await import('./pngread.mjs');
  const jar = process.env.MC_JAR || path.join(os.homedir(), '.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar');
  // A minimal zip reader: find the entry in the central directory, inflate its data.
  const zlib = await import('node:zlib');
  const zip = fs.readFileSync(jar);
  let eocd = zip.length - 22;
  while (zip.readUInt32LE(eocd) !== 0x06054b50) eocd--;
  const entries = zip.readUInt16LE(eocd + 10);
  const read = (entry) => {
    let at = zip.readUInt32LE(eocd + 16);
    for (let i = 0; i < entries; i++) {
      const method = zip.readUInt16LE(at + 10), size = zip.readUInt32LE(at + 20);
      const nameLen = zip.readUInt16LE(at + 28), extra = zip.readUInt16LE(at + 30), comment = zip.readUInt16LE(at + 32);
      const local = zip.readUInt32LE(at + 42), name = zip.toString('utf8', at + 46, at + 46 + nameLen);
      if (name === entry) {
        const start = local + 30 + zip.readUInt16LE(local + 26) + zip.readUInt16LE(local + 28);
        const data = zip.subarray(start, start + size);
        const tmp = path.join(os.tmpdir(), 'dorohedoro-' + path.basename(entry));
        fs.writeFileSync(tmp, method === 8 ? zlib.inflateRawSync(data) : data);
        return readPng(tmp);
      }
      at += 46 + nameLen + extra + comment;
    }
    throw new Error(entry + ' not found in ' + jar);
  };
  const bucket = read('assets/minecraft/textures/item/bucket.png');
  const water = read('assets/minecraft/textures/item/water_bucket.png');
  const fill = new Img(16, 16);
  for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
    const a = bucket.get(x, y), b = water.get(x, y);
    if (b[3] === 0 || (a[0] === b[0] && a[1] === b[1] && a[2] === b[2] && a[3] === b[3])) continue;
    // Blue to dark red: the blue channel becomes red; green and red fall to a trace.
    fill.px(x, y, [Math.round(b[2] * 0.72), Math.round(b[0] * 0.2), Math.round(b[1] * 0.12), b[3]]);
  }
  fill.save(out('item', 'blood_bucket_fill'));
  console.log('wrote the blood bucket fill from vanilla water bucket pixels');
}
