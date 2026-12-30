// Checks every ID the generated quest book uses, offline, with no game running.
//   node tools/ftbquests/check-ids.mjs [<minecraft 1.21.1 client jar>]
// Checks:
//   - items, icons and rewards: an item.* or block.* lang key, in this mod's en_us.json or vanilla's;
//   - kill tasks: an entity.* lang key;
//   - advancement tasks: a JSON file under data/<ns>/advancement;
//   - biome tasks: a file under data/<ns>/worldgen/biome;
//   - structure tasks: a file under data/<ns>/worldgen/structure. A wrong structure key in FTB silently becomes
//     minecraft:mineshaft, so this check matters;
//   - every dependency names a quest in the book, and no object ID is used twice.
// Vanilla IDs are checked against the client jar (it holds both assets and data). Without a jar argument, the script
// looks in the NeoForm cache. Exits 1 on any failure.
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const BOOK = path.join(ROOT, 'src/main/resources/dorohedoro_compat/ftbquests/quests');
const DATA_ROOTS = ['src/main/resources/data', 'src/generated/resources/data'].map(d => path.join(ROOT, d));
const jar = process.argv[2] || path.join(os.homedir(), '.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar');
if (!fs.existsSync(jar)) {
  console.error('no Minecraft client jar at ' + jar + '; pass its path');
  process.exit(2);
}

const vanillaLang = JSON.parse(execFileSync('unzip', ['-p', jar, 'assets/minecraft/lang/en_us.json'], { maxBuffer: 64 << 20 }).toString());
const vanillaFiles = new Set(execFileSync('unzip', ['-Z1', jar], { maxBuffer: 64 << 20 }).toString().split(/\r?\n/));
const modLang = JSON.parse(fs.readFileSync(path.join(ROOT, 'src/main/resources/assets/dorohedoro/lang/en_us.json'), 'utf8'));

const split = id => { const [ns, p] = id.includes(':') ? id.split(':') : ['minecraft', id]; return [ns, p]; };
const lang = ns => (ns === 'minecraft' ? vanillaLang : ns === 'dorohedoro' ? modLang : null);
const hasLang = (id, kinds) => { const [ns, p] = split(id); const l = lang(ns); return !!l && kinds.some(k => `${k}.${ns}.${p}` in l); };
const hasData = (id, folder) => {
  const [ns, p] = split(id);
  const rel = `data/${ns}/${folder}/${p}.json`;
  if (ns === 'minecraft') return vanillaFiles.has(rel);
  return DATA_ROOTS.some(r => fs.existsSync(path.join(r, ns, folder, p + '.json')));
};

const VARIANTS = {
  long: new Set(['night_vision', 'invisibility', 'leaping', 'fire_resistance', 'swiftness', 'slowness', 'turtle_master',
    'water_breathing', 'poison', 'regeneration', 'strength', 'weakness', 'slow_falling']),
  strong: new Set(['leaping', 'swiftness', 'slowness', 'turtle_master', 'healing', 'harming', 'poison', 'regeneration',
    'strength']),
};
const checks = { item: 0, potion: 0, entity: 0, advancement: 0, biome: 0, structure: 0, dependency: 0 };
let failures = 0;
const fail = msg => { console.log('  FAIL ' + msg); failures++; };

const questIds = new Set();
const allIds = new Map();
const deps = [];
for (const file of fs.readdirSync(path.join(BOOK, 'chapters'))) {
  const text = fs.readFileSync(path.join(BOOK, 'chapters', file), 'utf8');
  const where = id => `${file}: ${id}`;
  // Object IDs: the quests' own, and their tasks' and rewards'.
  for (const m of text.matchAll(/^\t*id: "(0D0E0B0E[0-9A-F]{8})"/gm)) {
    if (allIds.has(m[1])) fail(`object ID ${m[1]} used twice (${allIds.get(m[1])} and ${file})`);
    allIds.set(m[1], file);
    if (m[1].endsWith('0000') && m[1].slice(10, 12) !== '00') questIds.add(m[1]); // chapter IDs end in 0000 too
  }
  // Item stacks and icons: `id: "ns:path"` that are not object IDs.
  for (const m of text.matchAll(/\bid: "([a-z0-9_.-]+:[a-z0-9_/.-]+)"/g)) {
    checks.item++;
    if (!hasLang(m[1], ['item', 'block'])) fail(where(`item ${m[1]} has no item or block name`));
  }
  for (const m of text.matchAll(/\bentity: "([^"]+)"/g)) {
    checks.entity++;
    if (!hasLang(m[1], ['entity'])) fail(where(`entity ${m[1]} not found`));
  }
  for (const m of text.matchAll(/\badvancement: "([^"]+)"/g)) {
    checks.advancement++;
    if (!hasData(m[1], 'advancement')) fail(where(`advancement ${m[1]} not found`));
  }
  for (const m of text.matchAll(/\bbiome: "([^"]+)"/g)) {
    checks.biome++;
    if (!hasData(m[1], 'worldgen/biome')) fail(where(`biome ${m[1]} not found`));
  }
  for (const m of text.matchAll(/\bstructure: "([^"]+)"/g)) {
    checks.structure++;
    if (!hasData(m[1], 'worldgen/structure')) fail(where(`structure ${m[1]} not found`));
  }
  // Potion contents in an item's components: a vanilla potion type, which has an item.minecraft.potion.effect.* name.
  // The long_ and strong_ variants share their base potion's name, so they are checked against vanilla 1.21.1's own
  // list of variants (net.minecraft.world.item.alchemy.Potions) and then by the base name.
  for (const m of text.matchAll(/\bpotion: "minecraft:([a-z_]+)"/g)) {
    checks.potion++;
    const variant = /^(long|strong)_(.+)$/.exec(m[1]);
    const ok = variant ? VARIANTS[variant[1]].has(variant[2]) && vanillaLang['item.minecraft.potion.effect.' + variant[2]]
        : vanillaLang['item.minecraft.potion.effect.' + m[1]];
    if (!ok) fail(where(`potion minecraft:${m[1]} not found`));
  }
  const block = text.match(/dependencies: \[([^\]]*)\]/g) || [];
  for (const b of block) for (const m of b.matchAll(/"(0D0E0B0E[0-9A-F]{8})"/g)) deps.push([m[1], file]);
}
for (const [d, file] of deps) {
  checks.dependency++;
  if (!questIds.has(d)) fail(`${file}: dependency ${d} is not a quest in the book`);
}
console.log(`  ${questIds.size} quests; checked ${Object.entries(checks).map(([k, v]) => `${v} ${k}`).join(', ')}`);
console.log(failures ? `  ${failures} FAILED` : '  all IDs found');
process.exit(failures ? 1 : 0);
