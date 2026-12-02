// Hell's own art, in the vanilla style (short palettes, hand-placed pixels).
//   node tools/ui/gen-hell.mjs                install into src/main/resources/assets/dorohedoro/textures
//   node tools/ui/gen-hell.mjs <previewDir>   candidates only
// The falling dead [CANON: "a constant rain of dead sorcerers", ant-sized]: four 8x8 particle poses of a tiny
// tumbling figure, a pale head on a dark body.
import { Img } from './png.mjs';
import path from 'node:path';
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
