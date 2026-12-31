// Block-by-block comparison of two soak generation runs' block files (SoakQa, -Pqa_blocks=true: soak/blocks-<site>.bin.gz).
//   node tools/perf/diff-blocks.mjs <a/blocks-hole.bin.gz> <b/blocks-hole.bin.gz> [top]
// Prints how many blocks differ, then what changed into what, at which heights and how far from a chunk edge, so two
// runs' differences can be told apart: vanilla's own run-to-run noise (features overlapping across chunk edges, placed
// in a different order) looks the same whichever build made it.
import fs from 'node:fs';
import zlib from 'node:zlib';

const [fa, fb, topArg] = process.argv.slice(2);
const top = Number(topArg ?? 15);

function read(file) {
  const buf = zlib.gunzipSync(fs.readFileSync(file));
  let at = 0;
  const int = () => { const v = buf.readInt32BE(at); at += 4; return v; };
  if (buf.toString('latin1', 0, 4) !== 'DHB1') throw new Error(`${file}: not a block file`);
  at = 4;
  const minY = int();
  const count = int();
  const chunks = new Map();
  for (let i = 0; i < count; i++) {
    const x = int(), z = int(), sections = int();
    chunks.set(`${x},${z}`, { offset: at, sections });
    at += sections * 4096 * 2;
  }
  const palette = [];
  const size = int();
  for (let i = 0; i < size; i++) {
    const len = buf.readUInt16BE(at); at += 2;
    palette.push(buf.toString('utf8', at, at + len)); at += len;
  }
  return { buf, minY, chunks, palette };
}

const a = read(fa), b = read(fb);
const transitions = new Map(), byY = new Map(), byEdge = new Map(), byChunk = new Map();
let differing = 0, compared = 0;
const bump = (m, k) => m.set(k, (m.get(k) ?? 0) + 1);
// Block names without properties, for the summary of what changed into what.
const plain = s => s.replace(/^Block\{|\}.*$/g, '').replace(/\[.*$/, '');
for (const [key, ca] of a.chunks) {
  const cb = b.chunks.get(key);
  if (!cb) continue;
  const n = Math.min(ca.sections, cb.sections) * 4096;
  for (let i = 0; i < n; i++) {
    compared++;
    const sa = a.palette[a.buf.readUInt16BE(ca.offset + i * 2)];
    const sb = b.palette[b.buf.readUInt16BE(cb.offset + i * 2)];
    if (sa === sb) continue;
    differing++;
    const section = Math.floor(i / 4096), r = i % 4096;
    const y = a.minY + section * 16 + Math.floor(r / 256), z = Math.floor(r / 16) % 16, x = r % 16;
    bump(transitions, `${plain(sa)} -> ${plain(sb)}`);
    bump(byY, `${Math.floor(y / 16) * 16}..${Math.floor(y / 16) * 16 + 15}`);
    bump(byEdge, Math.min(x, 15 - x, z, 15 - z));
    bump(byChunk, key);
  }
}
console.log(`chunks ${a.chunks.size} vs ${b.chunks.size}, blocks compared ${compared}, differing ${differing} in ${byChunk.size} chunks`);
const show = (title, m, limit, sortKey = false) => {
  const rows = [...m.entries()].sort(sortKey ? (p, q) => parseInt(p[0]) - parseInt(q[0]) : (p, q) => q[1] - p[1]);
  console.log(`  ${title}`);
  for (const [k, v] of rows.slice(0, limit)) console.log(`    ${String(v).padStart(8)}  ${k}`);
};
if (differing) {
  show('changed from -> to', transitions, top);
  show('by height band', byY, 40, true);
  show('by distance from the chunk edge (0 = edge column)', byEdge, 8, true);
  show('chunks with the most differences', byChunk, 8);
}
