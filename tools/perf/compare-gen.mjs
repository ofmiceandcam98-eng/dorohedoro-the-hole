// Compares the chunk hashes of two soak generation reports (tools/soak.sh gen ...), realm by realm.
//   node tools/perf/compare-gen.mjs <a/gen-report.json> <b/gen-report.json>
// Each chunk's hash is "blocks/biomes/block entities": every block state, every biome cell and every block entity's
// saved data. Prints, per realm, how many chunks match and which part differs. Exit code 1 if any chunk differs.
import fs from 'node:fs';

const [fa, fb] = process.argv.slice(2);
const a = JSON.parse(fs.readFileSync(fa, 'utf8'));
const b = JSON.parse(fs.readFileSync(fb, 'utf8'));
let bad = 0;
if (a.seed !== b.seed) { console.log(`seed differs: ${a.seed} vs ${b.seed}`); bad++; }
for (const name of new Set([...Object.keys(a.phases), ...Object.keys(b.phases)])) {
  const pa = a.phases[name], pb = b.phases[name];
  if (!pa || !pb) { console.log(`${name}: only in ${pa ? 'first' : 'second'} report`); bad++; continue; }
  const ha = pa.chunk_hashes, hb = pb.chunk_hashes;
  const keys = new Set([...Object.keys(ha), ...Object.keys(hb)]);
  const diff = [...keys].filter(k => ha[k] !== hb[k]);
  const parts = { blocks: 0, biomes: 0, block_entities: 0 };
  for (const k of diff) {
    const x = String(ha[k]).split('/'), y = String(hb[k]).split('/');
    if (x[0] !== y[0]) parts.blocks++;
    if (x[1] !== y[1]) parts.biomes++;
    if (x[2] !== y[2]) parts.block_entities++;
  }
  console.log(`${name.padEnd(16)} chunks=${keys.size} identical=${keys.size - diff.length} differing=${diff.length}`
    + (diff.length ? ` (blocks ${parts.blocks}, biomes ${parts.biomes}, block entities ${parts.block_entities})` : '')
    + `  ms/chunk ${pa.ms_per_chunk.toFixed(1)} -> ${pb.ms_per_chunk.toFixed(1)}`
    + (diff.length ? `\n${' '.repeat(17)}e.g. ${diff.slice(0, 8).join(' ')}` : ''));
  bad += diff.length;
  // SoakQa's memo check: every remembered answer against a fresh computation, in the second report's run.
  const eq = pb.memo_equivalence;
  if (eq) {
    console.log(`${' '.repeat(17)}memo check: columns ${eq.columns ?? '-'} mismatches ${eq.column_mismatches ?? '-'}, `
      + `biome cells ${eq.biome_cells} mismatches ${eq.biome_mismatches}`);
    bad += (eq.column_mismatches ?? 0) + eq.biome_mismatches;
  }
}
process.exit(bad ? 1 : 0);
