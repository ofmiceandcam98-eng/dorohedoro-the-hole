# Phase 8: server performance

Roadmap Phase 8 asked for the mod's biggest server-side costs to be found and fixed without changing what the mod
generates or how it plays. This is the record: how it was measured, what cost most, what changed, the proof that
generation is unchanged, and the checks in a real client.

## Summary

- **The mod's biggest server costs were in world generation, not in ticking.** Before this phase the mod's own code
  was about a quarter of all worldgen CPU in the Hole (24% near spawn, 29% far out), and almost half of that was asking
  the climate noise the same question again and again.
- **Two changes** remember answers that depend only on the world's climate and a cell or column:
  - the city plan's climate cells (30a94e5);
  - the biome sources' columns (d2f491b).
- **Mod code's share of worldgen CPU fell:**
  - the Hole, from 24.1% to 10.0%;
  - far out, from 29.2% to 11.1%;
  - Hell, from 6.3% to 2.9%.
- **Process CPU per chunk fell by about 11% in the Hole and 16% far out.** These are rough numbers; the machine was
  shared.
- **Generation is unchanged.** Every remembered answer was checked against a fresh computation over every column and
  biome cell of the test areas: 0 mismatches in 8 runs on 2 seeds. Chunk-by-chunk hashes show biomes identical
  everywhere, and blocks differing only as much as two runs of the same build already differ. The existing server QA
  gives the same results before and after.
- **Steady-state ticking:** the mod's own code is 4.0–4.5% of the server thread. Vanilla dominates: entities
  46–54%, chunk ticking 25–35%. No safe change there was worth making.

## How it was measured

### The harness

`tools/soak.sh <gen|tick> <seed> <label> [-P...]` runs a real dedicated server with no window (`runQaSoak`,
`qa/SoakQa`).
- **CPUs:** the server sees 6, so vanilla runs 5 worldgen workers.
- **Isolation:** it uses its own port and deletes the world afterwards. Its reports land in
  `runs/soak/<mode>/<seed>/<label>/soak/`.

**`gen`** generates a 21×21-chunk square (441 chunks) at four sites:
- `hole`: the Hole, 48 chunks east of spawn;
- `hole_far`: the Hole at chunk (500, 500), with oceans, coasts and frontier provinces;
- `sorcerers_world`: around the nearest Sorcerers' World settlement;
- `hell`: around the nearest Hell structure.

For each site it records:
- a flight recording (JFR, "profile" settings, stack depth 256);
- the wall time and the server process's CPU time per chunk;
- one hash per chunk in three parts: every block state, every biome cell and every block entity's saved data;
- for the Hole and Hell, the memo check (see "The proof").

`-Pqa_memo=false` runs the same build with the new memos off: the cost as it was before them, so before and after
can be measured interleaved on one build.

**`tick`** pre-generates the view distance around one player in each realm (three mock players: real `ServerPlayer`s on
an in-memory connection). It then stages fights every minute: a militia patrol, four Cross-Eyes, and three pairs of cast
members (En and Noi, Shin and Fujita, Ebisu and Turkey) set on each other. It measures 6,000 ticks after a 1,200-tick
warmup and reports MSPT mean and percentiles, an entity census and a flight recording of the server thread.

### The numbers used

- **Share of CPU samples per cost group** (`tools/perf/gen-shares.sh`, `tools/perf/tick-shares.sh`) is the main
  measure. The machine was shared with other workers' builds and QA servers throughout. A share is a ratio inside one
  run, so machine load mostly cancels out. A sample counts once per group. Groups overlap: `climate_plan` and
  `climate_fill` are the two callers of `climate_cells`.
- **The Sorcerers' World is the control.** These changes do not touch it, and its shares are the same before and after.
- **CPU and wall time per chunk** are reported too, but marked rough: other workers' builds ran during every timed run.
- Every number below is a mean with its range over at least four runs (two seeds, two runs each) unless stated.

| Group | Samples counted |
|---|---|
| mod_code | any frame in the mod's code, except QA and the vanilla surface call the generator wraps |
| city_painter | `CityPainter.paint`: the city's blocks, streets and lots |
| biome_source | the Hole's, Hell's or the Sorcerers' World's `getNoiseBiome` |
| climate_cells | `HoleRegions42.regionInCell*`, `District.ofCell`, `ColdDistricts17.isCold` |
| climate_plan / climate_fill | climate_cells under `CityPlan` / under vanilla's biome fill |
| ocean_coast (plan / fill) | `OceanRegions65.depthAt`, `CoastalShelf66.distanceAt` (and their callers) |
| biome_fill | vanilla's `fillBiomesFromNoise` |
| vanilla_noise | vanilla's terrain noise fill (`doFill`) |
| vanilla_surface | vanilla's surface rules (`SurfaceSystem.buildSurface`) |
| vanilla_features | vanilla's feature placement (`applyBiomeDecoration`) |
| beardifier | vanilla's terrain adaptation around structures |

### When

- **"Before":** the worldgen code before this phase (24b81cd, no memos; the soak harness as committed in a954760).
  Seeds 12345 and 8675309, two runs each, on 2026-12-18 between 12:09 and 12:18, with other workers building. Their
  chunk hashes are in an older one-part format, so these runs are compared by cost shares only.
- **"Off" and "on":** the finished build with the memos off and on, run off, on, off, on per seed, on 2026-12-18 23:47
  to 2026-12-19 00:07, with other workers building. "Off" matches "before" within run-to-run spread in every
  group, so the memo switch reproduces the old cost.
- **Block files:** memos off, on, off per seed, on 2026-12-19 between 03:00 and 03:45.
- **Tick:** seed 12345 before this phase on 2026-12-18 at 07:32; seeds 12345 and 8675309 after it on 2026-12-19
  between 08:00 and 08:20. Other workers were building during all of them.

## What cost most before

Worldgen, % of worker CPU samples, "before" (four runs):

| Group | Hole | Hole, far out | Hell | Sorcerers' World |
|---|---:|---:|---:|---:|
| mod_code | 23.3 (20.7–25.7) | 30.0 (25.8–34.3) | 6.0 (5.5–7.2) | 7.4 (6.1–8.7) |
| city_painter | 17.4 (16.5–18.3) | 15.2 (13.7–16.9) | – | – |
| climate_cells | 11.7 (11.1–12.3) | 11.6 (10.1–13.8) | – | – |
| · via the city plan | 8.9 (8.7–9.0) | 8.1 (7.5–8.9) | – | – |
| · via biome fill | 2.8 (2.4–3.3) | 3.5 (2.5–4.9) | – | – |
| biome_source | 5.4 (4.2–6.9) | 13.2 (10.8–16.1) | 3.6 (2.9–4.8) | 7.1 (5.8–8.3) |
| ocean_coast | 2.0 (0.0–4.3) | 11.7 (9.6–14.7) | – | – |
| · via biome fill | 1.3 (0.0–2.9) | 8.6 (6.9–11.5) | – | – |
| vanilla_noise | 54.5 (51.8–57.4) | 52.5 (47.2–58.3) | 67.1 (64.3–69.1) | 61.0 (57.3–64.7) |
| vanilla_surface | 9.4 (9.2–9.7) | 8.4 (7.5–9.2) | 18.5 (17.7–19.9) | 12.8 (10.6–15.1) |
| vanilla_features | 6.5 (6.1–6.8) | 5.1 (4.7–5.6) | 4.4 (4.1–5.1) | 8.0 (6.2–10.0) |
| beardifier | 1.8 (0.9–2.8) | 11.3 (1.7–21.8) | 1.9 (1.0–2.6) | 10.2 (0.7–20.4) |

The mod's costs, ranked:

1. **Climate cells: 11.7% in the Hole.** The province of a 512-block cell, the district of a 128-block cell, and
   whether a district cell is cold: two to five climate noise samples each. The city plan asked again for every block
   column it painted, 256 times per chunk for the same one or two cells. Vanilla's biome fill asked again at every
   height of every biome column.
2. **Biome lookups: 5.4% in the Hole, 13.2% far out, 3.6% in Hell.** Vanilla asks the biome source for every 4×4×4
   cell, bottom to top: about 96 heights per column in the Hole. Above the cave line the Hole's answer depends only on
   the column. That answer covers oceans, coasts, provinces, cold districts and districts, so far out (oceans and
   coasts) it is costly. Below the line, the cave climate also depends only on the column. Hell's surface biome
   depends only on the column.
3. **The city painter's own work, about 8%.** Most of it is vanilla's `ProtoChunk.setBlockState`. Left alone.
4. **The ocean and coast geometry the city plan asks per block column: 3% far out.** Per-column trigonometry over
   already-cached basins; there is no exact cheap memo. Left alone (see follow-ups).

Vanilla's own costs dominate everywhere: the terrain noise fill (52–67%), surface rules (8–20%) and features (4–8%).
**Beardifier** (terrain adaptation around structures) jumps to 20–36% in some runs in the Sorcerers' World and far out.
That comes from vanilla structures: every mod structure uses `terrain_adaptation: none`.

## What changed, and why it is safe

### 1. Climate cells remembered for the city plan (30a94e5)

`worldgen/city/ClimateCells` is a fixed-size table, keyed by the climate sampler and the cell, of immutable entries.
`HoleRegions42.regionInCell` and `regionInCellAnywhere` (1,024 slots each), `District.ofCell` (4,096) and
`ColdDistricts17.isCold` (4,096, after its unchanged safe-start check) now read through it. The original bodies moved
unchanged into `compute*` methods.

Why the answers cannot change:
- **The answers are pure functions.** Each depends only on the sampler and the cell coordinates. The functions use no
  random state, no generation order and no mutable data. The table returns exactly what the function returned for the
  same key.
- **The key is exact.** It is the sampler compared by identity plus both cell coordinates, so a different world, or
  one hash slot shared by two cells, never returns a wrong answer. A collision only costs a recomputation.
- **Workers can share it safely.** Entries are records with final fields, so a worker sees either a complete entry or
  none. Two workers that compute the same missing cell at once store equal answers.
- **Only the world's own sampler is kept.** That is the sampler `CityPlan` is built from (`ClimateCells.share`).
  Vanilla's biome fill passes a sampler made for one chunk, whose caches belong to that chunk's noise state. Keeping
  that sampler would keep every dead chunk's noise state alive, so any sampler other than the shared one is computed
  directly, as before. Memory is bounded: four fixed tables, about 10,000 entries in all.

### 2. Biome columns, once per chunk (d2f491b)

`worldgen/BiomeColumns` gives each worldgen thread 16 slots, one per biome column of the chunk it is filling, keyed by
the sampler (identity) and the column. The following now read through it:
- `HoleBiomeSource`: the whole answer at or above y 40, which moved unchanged into `surfaceColumn`, and the cave
  humidity and temperature below it;
- `HellBiomeSource`: the answer above its caverns.

The height checks, the ocean-floor branch for monuments and every threshold are unchanged.

Why the answers cannot change:
- **The memo only applies where height is not an input.** Those branches never read y; the code reads only x, z, the
  sampler and the source's final fields.
- **Each thread owns its slots**, so nothing is shared.
- **Nothing outlives the next chunk.** A slot holds at most the thread's last chunk's sampler, which the next chunk
  replaces.

### The proof

Two runs of the same build and seed do not generate exactly the same chunks, even before this phase.
- With 5 workers, between 1 in 441 chunks (Hell) and about half of them (the Sorcerers' World, which this phase does
  not touch) differ in some blocks or block entities. With one worker there are fewer, but still some: 7 of 169 chunks
  in the Hole.
- The differences are features that overlap across chunk edges (ores, stone blobs, trees), placed in a different
  order, and the mob in some dungeon spawners.
- Biomes have never differed.

So the test is: identical biomes everywhere, and block differences no larger and of no other kind than two runs with
identical settings already show.

1. **Every remembered answer against a fresh one.** After timing, `SoakQa` recomputes the whole site with the memos
   off. It then compares, with the memos on, in vanilla's fill order and again in a shuffled order:
   - all 10 climate functions (`CityPlan.regionAt`, `terrainBlendAt`, `districtAt`, `isColdDistrict`, and the
     underlying `HoleRegions42.at`, `atAnywhere`, `terrainBlend`, `terrainBlendAnywhere`, `District.at` and
     `ColdDistricts17.isCold`) for each of the 112,896 block columns of both Hole sites;
   - `getNoiseBiome` for each of the 677,376 biome cells of both Hole sites and Hell.

   **0 mismatches in all 8 runs, on both seeds.**
2. **Chunk by chunk, the same build with memos off and on** (`tools/perf/compare-gen.mjs`), 441 chunks per realm.
   Chunks differing, as blocks / block entities, with **biomes identical in every chunk of every comparison**:

   | Seed, realm | off vs on (run 1) | off vs on (run 2) | off vs off | on vs on |
   |---|---:|---:|---:|---:|
   | 12345 Hole | 63 / 0 | 72 / 4 | 70 / 0 | 73 / 4 |
   | 12345 Hole, far out | 20 / 0 | 16 / 2 | 12 / 0 | 20 / 2 |
   | 12345 Hell | 5 / 0 | 4 / 0 | 1 / 0 | 2 / 0 |
   | 12345 Sorcerers' World (control) | 213 / 2 | 140 / 7 | 227 / 2 | 169 / 6 |
   | 8675309 Hole | 34 / 1 | 51 / 5 | 39 / 5 | 65 / 4 |
   | 8675309 Hole, far out | 30 / 2 | 17 / 7 | 13 / 8 | 28 / 4 |
   | 8675309 Hell | 11 / 0 | 11 / 0 | 9 / 0 | 11 / 0 |
   | 8675309 Sorcerers' World (control) | 19 / 7 | 15 / 8 | 13 / 12 | 25 / 6 |

   Off-vs-on differences fall in the same range as off-vs-off and on-vs-on.
3. **Block by block.** Three more runs per seed (memos off, on, off, with `-Pqa_blocks=true`) wrote every block of
   every site, and `tools/perf/diff-blocks.mjs` compared them. Blocks differing, and the chunks they are in:

   | Seed, realm | off 1 vs on | off 1 vs off 2 | on vs off 2 |
   |---|---:|---:|---:|
   | 12345 Hole | 9,219 in 49 | 8,749 in 57 | 1,040 in 32 |
   | 12345 Hole, far out | 1,046 in 25 | 503 in 16 | 1,413 in 28 |
   | 12345 Hell | 130 in 4 | 130 in 4 | 0 |
   | 8675309 Hole | 18,173 in 70 | 17,511 in 57 | 10,065 in 65 |
   | 8675309 Hole, far out | 482 in 25 | 722 in 20 | 864 in 31 |
   | 8675309 Hell | 411 in 7 | 394 in 7 | 39 in 8 |

   Out of 43,352,064 blocks per realm, the differences are the same kinds in all three comparisons, and most sit
   near chunk edges:
   - lush-cave decoration below y 32 (clay, moss, cave vines);
   - stone and ore blobs (granite, diorite, andesite, tuff, coal);
   - in Hell, blood pools, cave air and ash soil.

   Each is a feature that reaches over a chunk edge, so a different worker order leaves a different block on top. The
   run with the memos on is often closer to one memos-off run than the two memos-off runs are to each other. In Hell
   on 12345 it is identical to the second.
4. **The existing server QA, before and after** (`tools/qa-world.sh` settings, radius 4, forward order), old build
   against new, both seeds:
   - the same checks fail as before. On 12345: `multiple_districts`, `resource_sugar_cane`, `no_ore_in_city` 11 and
     `no_replaceable_rock_in_city` 1302. On 8675309: `multiple_districts` and `resource_sugar_cane`. These failures
     predate this phase.
   - These are identical: all 81 city chunk hashes, surface biomes, district blocks, lot types, spawn, street columns,
     enclosed lots and the starter cavern floor.
   - Sorcerers' World settlements are identical apart from their timing fields, and the militia report is identical.
   - What differs is the same vanilla noise: underground ore and stone-blob counts in the block census (andesite,
     diorite, granite, gravel, tuff and ores, a few per thousand), the full-depth chunk hashes that include them, 3
     raw above-y-64 hashes on 8675309, and one random militia loot roll.

## After

Worldgen, % of worker CPU samples: "before" (old build), "off" and "on" (new build, memos off and on), four runs each:

| Realm, group | before | off | on |
|---|---:|---:|---:|
| Hole, mod_code | 23.3 (20.7–25.7) | 24.1 (21.2–27.1) | **10.0** (8.6–11.2) |
| Hole, climate_cells | 11.7 (11.1–12.3) | 12.5 (11.5–13.1) | **0.1** (0.0–0.2) |
| Hole, biome_source | 5.4 (4.2–6.9) | 6.4 (4.6–8.5) | **0.2** (0.0–0.3) |
| Hole, city_painter | 17.4 (16.5–18.3) | 17.3 (16.5–17.9) | **9.3** (8.2–9.9) |
| Hole far out, mod_code | 30.0 (25.8–34.3) | 29.2 (23.0–35.0) | **11.1** (8.5–13.5) |
| Hole far out, climate_cells | 11.6 (10.1–13.8) | 10.8 (8.1–13.9) | **0.2** (0.1–0.4) |
| Hole far out, biome_source | 13.2 (10.8–16.1) | 12.8 (9.5–17.0) | **0.5** (0.4–0.7) |
| Hole far out, ocean_coast | 11.7 (9.6–14.7) | 11.2 (8.8–13.3) | **3.8** (2.7–4.8) |
| Hell, mod_code | 6.0 (5.5–7.2) | 6.3 (5.7–7.0) | **2.9** (2.3–3.5) |
| Hell, biome_source | 3.6 (2.9–4.8) | 3.6 (2.8–5.0) | **0.3** (0.1–0.7) |
| Sorcerers' World, mod_code (control) | 7.4 (6.1–8.7) | 7.8 (6.8–8.5) | 7.7 (6.3–8.3) |
| Sorcerers' World, biome_source (control) | 7.1 (5.8–8.3) | 7.3 (6.5–7.8) | 7.3 (5.9–7.9) |

What is left of the mod's worldgen cost is mostly the city painter's own block work (about 8–9%) and the ocean and
coast geometry the city plan asks per block column far out (3.3%).

Per chunk, the same build with the memos off and on, interleaved, four runs each. **Rough:** other workers' builds
were running.

| Realm | wall ms, off | wall ms, on | CPU ms, off | CPU ms, on | CPU change |
|---|---:|---:|---:|---:|---:|
| Hole | 70.0 (57.1–91.7) | 53.8 (50.0–64.7) | 153.4 (136.1–170.7) | 136.1 (126.5–154.0) | −11% |
| Hole, far out | 72.0 (56.5–92.4) | 57.1 (46.0–81.0) | 123.7 (101.9–137.6) | 103.4 (85.2–111.7) | −16% |
| Hell | 18.8 (18.1–19.7) | 25.6 (17.4–48.7) | 43.3 (41.6–46.5) | 45.5 (38.9–59.0) | +5%* |
| Sorcerers' World (control) | 89.9 (55.0–170.1) | 83.2 (52.6–147.4) | 137.6 (110.9–184.5) | 134.5 (105.9–182.5) | −2% |

\* One Hell run (12345, on, run 1) took 48.7 ms per chunk while the others took 17–20: machine load. Without it, Hell is
about −5%, against the 3.4 points by which the mod's share of Hell's worldgen fell.

CPU time is the whole server process, including the server thread, garbage collection and the recorder, so it
understates the worker saving. The shares agree: vanilla's noise fill does the same work in both, and its share rose
from 53.7% to 64.6% in the Hole and from 54.3% to 68.5% far out. That puts worker CPU about 17% and 21% lower.

## Steady-state ticking

Three runs: seed 12345 before this phase, then seeds 12345 and 8675309 after it.
- **Setup:** one mock player in each realm, view and simulation distance 8, rain in the overworld, staged fights every
  minute.
- **Measured:** 6,000 ticks after a 1,200-tick warmup.
- **What changed between runs:** nothing on the tick path. The memo classes never appear on the server thread while
  ticking (0 samples in every run).

| | 12345, before | 12345, after | 8675309, after |
|---|---:|---:|---:|
| MSPT mean | 15.2 | 26.3* | 15.7 |
| MSPT p50 / p95 / p99 | 13.7 / 21.7 / 44.6 | 20.7 / 54.5 / 110.7* | 13.2 / 25.7 / 59.4 |
| MSPT max | 340 | 1,155* | 328 |
| Entities: Hole / Sorcerers' World / Hell | 303 / 237 / 10 | 288 / 242 / 10 | 153 / 286 / 10 |

\* Another worker's Minecraft was running alongside this run. Its server thread was sampled 9,352 times for the same
6,000 ticks, against 5,828 and 6,140 in the others. Its phase shares match the other runs', so its ticks most likely
took longer in wall time rather than doing more work. All MSPT figures are rough: the machine was shared in every run.

The server thread's CPU samples by tick phase (%):

| Phase | 12345, before | 12345, after | 8675309, after |
|---|---:|---:|---:|
| The mod's own code (without the soak harness) | 4.2 | 4.0 | 4.5 |
| · glow moths | 1.0 | 0.7 | 1.0 |
| · cast members (staged fights) | 1.0 | 1.1 | 1.9 |
| · militia (staged patrol) | 0.9 | 0.8 | 0.5 |
| · rust eater beetles | 0.9 | 0.7 | 0.7 |
| Entity ticking (vanilla and mod entities) | 53.5 | 46.7 | 45.9 |
| · villager brains | 12.3 | 9.7 | 7.3 |
| · entity movement and collision | 18.1 | 15.3 | 15.9 |
| Chunk ticking | 25.0 | 32.1 | 34.6 |
| · natural spawning | 11.3 | 14.0 | 16.5 |
| · random ticks and weather | 5.8 | 7.8 | 8.7 |
| Block entities | 8.1 | 6.5 | 2.5 |
| Chunk unloading and saving | 7.7 | 7.7 | 9.5 |
| The soak harness itself | 0.8 | 0.7 | 0.7 |

The mod's own code is 4.0–4.5% of the server thread, and no single piece of it is above 2%.
- **Glow moths:** placing a light block every 10 ticks.
- **Cast members and militia:** their fight AI, during fights staged far more often than in play.
- **Rust eater beetles:** their `tick` is vanilla's own, so the cost is how many there are (5–22 per Hole site).

The rest is vanilla: entity movement, villager brains, natural spawning, random ticks. **No change to the mod's tick
code is worth its risk:** removing all of the mod's own tick work would save at most about 4% of the server thread.

Two things in the census are worth knowing:
- **Loose items:** 40–108 lie around each Hole site. They are ordinary item entities, which despawn after five
  minutes. Where they come from was not traced.
- **Villagers:** the site on seed 12345 holds 47–48 (seed 8675309's holds 1). Where there are that many, their brains
  are the single biggest vanilla entity cost.

## Left alone, and follow-ups

- **Ocean and coast geometry per block column** (3.3% far out): `CityPlan.oceanDepthAt` and `coastalDistanceAt`,
  which the painter calls for every block column. A per-chunk precompute could remove most of it, but it is not a pure
  memo and needs its own proof.
- **The city painter's block writes** (about 8%): mostly vanilla `ProtoChunk.setBlockState`.
- **Beardifier** in the Sorcerers' World and far out (up to 36% in a run): vanilla structures' terrain adaptation.
  Nothing of the mod's.
- **`Move.values()`** in the fight code allocated a new array on every call (0.12% of allocation). Cached on 2026-12-30.
- **The settlement survey in the existing server QA** (`SorcererTownQa`) takes about 10 minutes per seed, blocking on
  structure lookups. A QA-tool speed problem, not a game one.

## Repeating it

Run these one at a time, from the repository root, at `--max-workers=2`. The outputs in `runs/` are not committed.

```
bash tools/soak.sh gen 12345 off1 -Pqa_memo=false          # memos off: the cost before this phase
bash tools/soak.sh gen 12345 on1                           # memos on (the default)
node tools/perf/compare-gen.mjs runs/soak/gen/12345/off1/soak/gen-report.json runs/soak/gen/12345/on1/soak/gen-report.json
bash tools/perf/gen-shares.sh runs/soak/gen/12345/on1 > on1.tsv
node tools/perf/shares-table.mjs off=off1.tsv on=on1.tsv
bash tools/soak.sh gen 12345 blk1 -Pqa_blocks=true -Pqa_jfr=false
node tools/perf/diff-blocks.mjs runs/soak/gen/12345/blk1/soak/blocks-hole.bin.gz runs/soak/gen/12345/blk2/soak/blocks-hole.bin.gz
bash tools/soak.sh tick 12345 t1 && bash tools/perf/tick-shares.sh runs/soak/tick/12345/t1
bash tools/heavy.sh ./gradlew --max-workers=2 runQaClient -Pqa_mode=explore      # the client check below, about 15 minutes
```

## Client checks

Done 2026-12-30 in a real client with `-Pqa_mode=explore` (`ExploreClientQa`): several new worlds opened one after
another in one game session, with worldgen's memos on or off in each. The numbers are in
`docs/evidence/phase8-client/explore-flights.json`.

- **Two worlds in one session: each is its own.** Seeds 12345 and 8675309, opened in turn, five worlds in the session.
  Every world had its own seed's city plan (provinces, districts and cold districts over 8 by 8 km), the same each
  time that seed came up. Remembered answers matched fresh ones near spawn and at chunk 500, 500: 0 mismatches.
- **The look is unchanged.** A snow district, a coast and a province, photographed from the same spots with the memos on
  and off, match in more than 99.7% of pixels on both seeds (what differs looks like drifting ash and moving water):
  `docs/evidence/phase8-client/two-seeds-caches-on-off.png`.
- **New terrain appears sooner; frame time is not measurably better.** Spectator flights at 10 blocks a second (creative
  flight) over new terrain from (8000, 8000) and (8000, 10000), render distance 12, 20 seconds each, four with the memos
  on and four with them off, after a warm-up world:

  | Average of 4 flights (lowest to highest) | Memos on | Memos off |
  |---|---|---|
  | View filled after teleporting there | 18.4 s (16.3–19.9) | 24.7 s (21.6–28.9) |
  | Chunks loaded in view while flying | 99.7% | 98.9% |
  | Mean frame | 2.46 ms (2.00–2.79) | 2.30 ms (1.61–2.73) |
  | Frames over 50 ms in 20 s | 38 (29–52) | 44 (28–59) |
  | Frames over 100 ms in 20 s | 9 (8–10) | 14 (8–21) |

  The view fills about a quarter sooner, and each of the four times with the memos on is shorter than all four with them off. The
  frame times overlap: the memos save time on worldgen's threads, not on the render thread.
- **At 30 blocks a second** (an elytra with rockets) the camera outruns generation with the memos on and off: only 43% to
  61% of the view was loaded over 40 seconds, and the flights ended over empty sky. Its frame times say nothing.

**Follow-up, not looked into:** with the memos on or off, about two frames a second take more than 50 ms while new
terrain comes in, and the longest took 158 to 304 ms. A player would see those as hitches. The cause is not known; a
client profile (chunk meshing, garbage collection, Immersive Portals' chunk loading) would be the place to start.
