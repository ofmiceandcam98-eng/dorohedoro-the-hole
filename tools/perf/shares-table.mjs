// Pivots gen-shares.sh outputs into one Markdown table per realm: each group's share of worker samples in every run,
// then the mean and range of each named set of runs.
//   node tools/perf/shares-table.mjs before=a.tsv,b.tsv after=c.tsv,d.tsv
import fs from 'node:fs';

const sets = process.argv.slice(2).map(arg => {
  const [name, files] = arg.split('=');
  return { name, runs: files.split(',').map(read) };
});

function read(file) {
  const out = {};
  for (const line of fs.readFileSync(file, 'utf8').split(/\r?\n/)) {
    const [realm, group, pct] = line.split('\t');
    if (!pct) continue;
    (out[realm] ??= {})[group] = Number(pct);
  }
  return out;
}

const realms = [...new Set(sets.flatMap(s => s.runs.flatMap(r => Object.keys(r))))];
for (const realm of realms) {
  const groups = [...new Set(sets.flatMap(s => s.runs.flatMap(r => Object.keys(r[realm] ?? {}))))];
  console.log(`\n${realm} (% of worker samples)\n`);
  console.log(`| group | ${sets.map(s => `${s.name} mean (range)`).join(' | ')} |`);
  console.log(`|---|${sets.map(() => '---:').join('|')}|`);
  for (const g of groups) {
    const cells = sets.map(s => {
      const v = s.runs.map(r => r[realm]?.[g]).filter(x => x !== undefined);
      if (!v.length) return '-';
      const mean = v.reduce((a, b) => a + b, 0) / v.length;
      return `${mean.toFixed(1)} (${Math.min(...v).toFixed(1)}–${Math.max(...v).toFixed(1)})`;
    });
    console.log(`| ${g} | ${cells.join(' | ')} |`);
  }
}
