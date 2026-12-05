# Dorohedoro: The Hole — handoff

Handoff written 2026-10-31 by Claude Code, last updated 2026-12-05, for the next developer or AI assistant.

> **Latest work (2026-12-05):** all five dimensional doors are built on one backend and tested on a dedicated server; the Nether Door and Artificial Door also in a graphical client. The first-attune stall and first-open blank doorway are fixed. `docs/portals/DOOR_TYPES_PLAN.md` has the per-door state, the evidence and the owner's open questions. The branch head builds.

 Read this section fully, then use the rest of the file as reference. Everything after the brief is the complete source of the project at the time of writing.

**Do not trust a claim about this project unless it appears under "Verified" below or in `docs/TEST_RESULTS.md`.**

## What this project is

A Minecraft Java total-conversion mod. The Overworld becomes the Hole, the endless polluted city from Dorohedoro by Q Hayashida, with the Sorcerers' World and Hell as further infinite dimensions. It is a **survival sandbox, not a story mod**. There are no mandatory quests. All of vanilla survival must keep working.

- Minecraft 1.21.1, NeoForge 21.1.265, ModDevGradle 2.0.148, Gradle 9.2.1, Java 21, Parchment 2024.11.17. Mod ID `dorohedoro`, base package `com.dorohedoro.hole`.
- Git: current work is on `claude/seamless-dimensional-doors-wg81cx`, pushed to GitHub (`ofmiceandcam98-eng/dorohedoro-the-hole`). It branched from `gate-0-1-hole-world`. `main` holds only the unmodified template import. No pull request has been opened.
- Required dependency: Immersive Portals 6.0.7 (with Cloth Config at runtime) for the seamless doors. GeckoLib 4.9.3 is the planned choice when the first animated entity needs it.

## Spec documents, in priority order

1. `docs/spec/SANDBOX_DIRECTIVE.md`: current direction. Wins any conflict.
2. `docs/spec/MAGIC_SYSTEM_DIRECTIVE.md`: queued, not started.
3. `docs/spec/FTB_QUESTS_DIRECTIVE.md`: **deferred. The owner said not to start it until asked.**
4. `docs/spec/CLAUDE_MASTER_PROMPT.md`: the original spec. Still applies where not contradicted. Its quest campaign is dropped.
5. `docs/spec/*.csv`: seed data, explicitly not proof that anything exists.

The first three are digests of longer prompts from the owner. They keep every concrete requirement, number and recipe, but ask the owner for the original text if wording matters.

## Status

### Verified, with evidence

Evidence is in `docs/TEST_RESULTS.md` and `docs/evidence/`. All of this ran on a real headless dedicated server.

| Claim | Result |
| --- | --- |
| Project builds | `gradlew build`, `compileJava` and `runData` pass |
| 10-seed world validation | **All 10 seeds pass all 26 checks** at commit `ca5eb9b` |
| New world's `minecraft:overworld` uses `HoleChunkGenerator` | Passed on every seed |
| Spawn on the plaza at 0, 65, 0, standable, open sky | Passed on every seed |
| No vanilla surface biome near spawn | Passed on all 10 seeds |
| Streets all reachable on foot from spawn | Passed on all 10 seeds |
| Enclosed buildings enterable on foot | Passed on all 10 seeds |
| All vanilla ores plus water, lava, clay, sand, gravel, dirt and sugar cane in a generated region | Passed |
| No flowing water from y=46 to y=66 | Passed |
| No ore or replaceable rock at street level or above | Passed |
| City layer identical when chunks generate in opposite order | Seeds 1 and 555: 625 of 625 chunks. **Seed 8675309 is intermittent, see Known defects** |
| Generation speed | About 33 to 57 ms per chunk on this machine, by wall clock on a blocking load. Not a tick-time measurement |
| Sorcerers' World and Hell generate on a dedicated server | 18/18 realm checks on seed 12345, including the guaranteed En Family gatehouse (dry Sorcerers' World with land at the origin; Hell with ash, horns, ore, no water or Nether blocks). See `docs/TEST_RESULTS.md` |
| Five seamless dimensional doors on Immersive Portals 6.0.7 (Nether, Smoke, Artificial, En Family, Devil Gate) | 149/149 fresh + 18/18 restart dedicated-server checks. Linking keeps every tick under 85 ms. Graphical client: Nether Door walked both ways, no screen, eye step ≤0.065 blocks; Artificial Door walked into the Sorcerers' World. Two real clients on a dedicated server both crossed the Nether Door (8/8). See `docs/portals/PORTAL_QA_REPORT.md` |

### Implemented but NOT verified

Do not describe these as working yet.

- **The client has only been launched by the automated door test** (`tools/door-qa-client.sh`, software GL). Its screenshots in `docs/evidence/portals/client/` show the Hole's market district around the test door, but nobody has looked around the world in a client. The Create World screen, the "The Hole" label, textures, lighting, fog and any visual result are unconfirmed.
- **The "Experimental Settings" warning does appear.** The door client test (2026-12-05) sees vanilla's "Worlds using Experimental Settings are not supported" screen once when it opens the world, from the mod's data-driven dimensions. Whether to suppress it is an open decision.
- No GameTests exist, and `runGameTestServer` has not been run.
- Nobody has played a survival loop by hand. Sleeping, respawning, crafting, smelting, villager trading, breeding and redstone are vanilla and should work, but no test has shown it.
- Stairs are confirmed only by the column flood fill. It proves a player can get inside a building at ground level, not that every stair flight is climbable.
- Loot tables load in datagen, but no chest has been opened in game.
- Villager, golem, animal, bee and cat population runs without log errors, but no one has checked that they behave.
- Strongholds, mineshafts and trial chambers are wired through biome tags. No QA check locates them, and End access is untested.
- Landmarks other than the Research Manor have not been inspected on a map. Hospital, Department Store and Lake of Refuse exist in code.

### Known defects and gaps

- **Doors:** the En Family Door's reputation guard is not built (no reputation system exists). The Smoke Door is an interim bottle item until the magic system exists. Gates are entered from the front only. The Smoke and En doors have no entity crossing test. The Devil Gate has not been seen in a client. Real GPUs, shaders, Create and three or more players are untested. Two real clients on a dedicated server passed with the Nether Door (8/8). Warm portals keep the far side loaded for players near any linked door, even a shut one. Every door recipe is a gameplay adaptation awaiting owner approval. Vanilla shows a one-time "Experimental Settings" prompt per world because of the data-driven dimensions.

- **Open bug, cause unknown:** on seed 8675309, 1 to 2 of 625 chunks intermittently differ at y≥64 between runs, in 3 of 5 comparisons. The differing blocks have never been captured. Read the plan in `docs/TEST_RESULTS.md` under Determinism before relying on strict order independence.
- The street layout is still fairly regular despite 32-block jitter. The owner explicitly said to avoid repetitive grids. Next idea: merge some superblocks or terminate some lines at T-junctions.
- Buildings have no basements, and there are no elevated walkways, power lines, or pipe bridges. Reference art for the Hole is far denser.
- `Tower.pipes` is a single chain. Facades are simple.
- Hole rain has no effect yet, because sorcerers do not exist yet.
- Wood sources from the spec (pallets, crates, scrap lumber) are not built. Wood currently comes from building materials, loot, junkyards, trees and saplings.
- Vanilla decoration below y=64 is **not** order independent. Ore and cave decoration overlap across chunk borders exactly as in vanilla, so only 31 of 289 whole-chunk hashes matched in one early test. This comes from vanilla features, not the city painter. If the owner wants strict determinism underground, that needs separate work.
- The first commit's `.gitignore` covers `run/` and `runs/`. Evidence worth keeping must be copied to `docs/evidence/`.

## Installed on the owner's PC

NeoForge 21.1.265 is installed in the normal `.minecraft`. The launcher has a **Dorohedoro** profile with game directory `C:\Users\Cam\Dorohedoro-Minecraft`, and the jar is in its `mods` folder. The backup of the launcher file is `.minecraft\launcher_profiles.json.before-dorohedoro`. Testers follow `docs/INSTALL_FOR_FRIENDS.md`. Rebuild with `./gradlew build` and copy `build/libs/dorohedoro-0.1.0.jar` to update it. Never run Gradle twice at once in this folder: two compiles corrupt class files.

## How to run things

From the repo root, in Git Bash on Windows:

```bash
./gradlew --no-daemon build
./gradlew --no-daemon runData
./gradlew --no-daemon runClient
bash tools/qa-world.sh 12345 16 forward
bash tools/qa-world.sh 12345 16 reverse
node tools/qa-compare.mjs runs/qa/12345/forward/qa/report-forward.json runs/qa/12345/reverse/qa/report-reverse.json
```

Door and realm tests (Linux or Git Bash; the client ones need `xvfb-run`):

```bash
tools/realm-qa.sh 12345 3       # Sorcerers' World and Hell survey
tools/door-qa.sh 12345          # all five doors on a dedicated server, fresh then restart
tools/door-qa-client.sh 12345   # one graphical client on the world the server test left
tools/mp-qa.sh 12345            # dedicated server plus two graphical clients
```

Run them one at a time: each one compiles through Gradle first.

`tools/qa-world.sh <seed> [radius] [forward|reverse]` starts a real dedicated server through the `qaServer` run, generates chunks, writes `qa/report-<order>.json` and `qa/map-<order>.png` under `runs/qa/<seed>/<order>/`, then stops. The owner approved `eula=true` for local test folders. `QA_DUMP="x,z;x,z"` also dumps blocks of those chunks for diffing.

`tools/make-noise-settings.ps1` regenerates the Hole noise settings from the local client jar. `tools/make-textures.mjs` regenerates original textures. `tools/make-handoff.mjs` rebuilds this file.

## Environment traps

- **Windows commit charge.** LM Studio's `llama-server` once used enough commit to fail the JVM with error 1455 at 58.8 of 63.9 GB. Check free commit if builds die. `disable_recompilation=true` in `gradle.properties` skips the decompile. It is `false` now.
- **Background shell exit codes lie** when a command ends in `| tail`. Read `BUILD SUCCESSFUL` in the log.
- **Interrupted Gradle** can leave a corrupt `~/.gradle/caches/9.2.1/javaCompile/javaCompile.lock`. Delete just that file.
- **Long paths.** The folder is deep inside the Claude app's scratch space. `core.longpaths=true` is set. Moving the repo to a short path is recommended.
- **Large bash heredocs** with mixed quotes failed once. Put patch scripts in files.
- `python.exe` is only the Windows Store stub. Use Node or PowerShell.
- **Immersive Portals is a required dependency.** It is pulled from Modrinth's maven (`api.modrinth.com/maven`), with Cloth Config at runtime. The data run cannot load it: IP's client init needs a `Minecraft` instance. So `build.gradle` drops it from `runData`'s classpath, and `prepareDataRunConfig` copies `tools/datagen-fml.toml` (a `dependencyOverrides` entry) into `runs/data/config/`. Never ship that override.
- **IP shows a welcome screen on a client's first launch.** It blocks `--quickPlaySingleplayer`. `tools/door-qa-client.sh` presets `initialScreenShown` in `config/immersive_portals.json`.
- **Fandom blocks automated fetching with HTTP 402.** The lore wiki pages were not read. Do not assume their contents. See `docs/LORE_REFERENCE.md`.

## Architecture

The core idea: **the city is a pure function of seed and coordinates.**

- `CityPlan` computes arterial `Line`s per axis from a hash of seed and index, so roads and canals cannot disagree across a chunk border. Lines cut the plane into `Superblock`s.
- `Superblock` subdivides itself with a binary space partition. Every cut leaves a street, so every lot touches a street on all sides. Superblock (-1,-1) is always the starting quarter.
- `District` comes from the seeded climate sampler, so the biome source and the planner agree without sharing state. `Climate.Sampler` instances differ per chunk because they wrap `NoiseChunk` caches, but their values do not.
- `CityPainter.paint` runs at the surface step, inside `HoleChunkGenerator.buildSurface`: galleries, sewers, ground and roads, canals, lots, then shafts.
- `Canvas` clips every write to the current chunk, so a structure drawn in absolute coordinates is correct however it splits across chunks. **Variation must come from `Canvas.hash` or the lot hash, never from a stateful random.**
- `Tower` is the shared building skeleton: walls, floors, stair route, windows, door, roof. A `Furnisher` callback fills each storey.
- `CityPopulator` adds residents once per lot, from the chunk holding the lot's center.
- `HoleChunkGenerator extends NoiseBasedChunkGenerator`, which is non-final in NeoForge 21.1.265. Vanilla noise gives caves, aquifers, veins, bedrock and deepslate. `applyCarvers` is a no-op because carvers run after painting and would cut the city.
- `data/minecraft/worldgen/world_preset/normal.json` is overridden, which covers both the Create World default and dedicated servers. The `normal` preset tag is replaced so only the Hole shows in the cycle. Other presets moved to `extended` (Alt-click).
- `WorldGuard` sets the spawn through `LevelEvent.CreateSpawnPosition` and warns on worlds that are not the Hole. It never converts them.
- `HoleQa` is the test harness and does nothing without `-Ddorohedoro.qa=true`.

### Rules that must not be broken

1. **At street level and above, never place stone, tuff, deepslate, andesite, granite or diorite.** Vanilla ore features replace them up to the build limit. This put coal ore in roads before it was fixed. Use polished or brick variants. QA enforces it.
2. Vanilla feature order must be kept in biomes, or the feature sorter crashes. Follow `OverworldBiomes`.
3. Do not add water springs to Hole biomes. They can flood basements.
4. Water above an open room needs a solid block under it. See the beam in `Tower.garden`.
5. Worldgen tuning belongs in the generator codec (`CitySettings`, saved in level.dat), not in a config file, or editing a config puts seams into existing worlds.
6. GameTests run on a hard-coded flat world, so generator tests must use the plan directly or go through `qaServer`.
7. Weather is shared across dimensions, so the Sorcerers' World stays dry only through `has_precipitation: false` on every biome.
8. The extra dimensions make the world `Lifecycle.experimental` (`WorldDimensions.java:121,180`), and the client confirms the warning appears once per world. Decide with the owner whether to suppress it.

## What to do next, in order

1. If the owner has launched the client, read their feedback first. It outranks everything below.
2. **Doors:** get the owner's answers to the open questions in `docs/portals/DOOR_TYPES_PLAN.md` (recipes, Smoke Door item, front-only gates). Then a real-GPU check and a three-player test. The En reputation guard waits for a reputation system; the Smoke Door ability waits for magic.
3. **Look around the world in a client.** Add an automatic path that opens `CreateWorldScreen`, creates a default world, takes screenshots with `Screenshot.grab`, and quits, or use `--quickPlaySingleplayer`. Confirm the world really renders as the Hole. This is the largest unverified risk.
4. Add GameTests. Purity of the plan, recipes, loot tables, door and bed placement.
5. Phase 3 is applied and survey-verified. Still to do there: cities in the Sorcerers' World, custom Hydra Forest trees, and a client look at both realms.
6. Then Phases 5 to 8 in `docs/ROADMAP.md`.

### Phase 3, applied

The draft was applied in commit `2e7b829` and deleted. `tools/make-realm-settings.mjs` (Node) builds both noise settings from the pinned client jar; `OriginBasin` (`dorohedoro:origin_basin`) keeps the Sorcerers' World origin on land so one-to-one doors from the Hole's spawn arrive on ground. `tools/realm-qa.sh [seed] [radius]` runs the survey.

Phase 3 limits to keep in mind: Hydra Forest uses vanilla dark forest trees for now, so custom tree species are still needed. City land in the Sorcerers' World is flat basin with no buildings yet. Cities belong to Phase 6. Hell has an empty mob table on purpose, because the spec bans reskinned zombies and Devils arrive in Phase 7. Rule 8 below (the experimental-settings warning) is still untested in a client.

### Phase 4 design (original plan, superseded)

The seamless door backend replaced the `changeDimension` teleport plan below: doors are Immersive Portals portals between two physical door blocks, with `DoorLinks` as the registry. See `docs/portals/`. The current plan for the remaining doors is `docs/portals/DOOR_TYPES_PLAN.md`; the list below is kept for history.


- `PortalRecord`: UUID, type (`SMOKE_DOOR`, `ARTIFICIAL_DOOR`, `EN_FAMILY_DOOR`, `DEVIL_GATE`), owner or faction, source and destination `GlobalPos`, state, cost, expiry, access rules, linked return UUID, cooldown.
- `PortalRegistry extends SavedData` on the overworld data store, codec-backed.
- `DimensionTravelService`: server only. Force-load the destination chunk with a ticket, find a safe position one-to-one with the source, then call `entity.changeDimension(new DimensionTransition(level, pos, Vec3.ZERO, yaw, pitch, post))`. Per-player cooldown stops loops.
- Blocks: `reinforced_door_frame`, `artificial_door_core` with a block entity holding the portal UUID, a non-solid door-surface block that triggers travel from `entityInside`, `etched_gate_stone`, `infernal_door_core`.
- Items: `smoke_residue`, `smoke_condenser`, `smoke_conduit`, `preserved_smoke_conduit`, `door_activation_tool`, `door_linking_key`, `devil_sigil`, ritual tool.
- Multiblock validation on both horizontal axes. Artificial Door frame 4 by 5 with a 2 by 3 opening. Devil Gate frame 5 by 5 with a 3 by 3 opening.
- Create the paired exit in the destination on first use, and never duplicate it.
- Recipes and sizes are in `docs/spec/SANDBOX_DIRECTIVE.md`.
- The Artificial Door and Devil Gate need no magic, so build them first. The Smoke Door needs smoke data, so ship it with sorcerer biology on the same backend.

## Honesty rules the owner requires

Do not claim something works without evidence. Separate verified, implemented and planned. Do not invent API calls: check the 1.21.1 sources in `build/moddev/artifacts/neoforge-21.1.265-sources.jar`. Keep canon and gameplay adaptation labelled. Use original art only. After each work session report what was completed, files changed, build result, test results, blockers and the next smallest milestone.

## Files still required by the specs

`README.md` (real one, the template's is still present), `WORLD_GENERATION.md`, `PORTAL_SYSTEM.md` (largely covered by `docs/portals/`), `SURVIVAL_BALANCE.md`, `CRAFTING_RECIPES.md`, `VANILLA_COMPATIBILITY_MATRIX.csv` built from the real registry, and the magic documents once that work begins. `docs/LORE_REFERENCE.md`, `docs/ROADMAP.md`, `docs/IMPLEMENTATION_STATUS.md` and `docs/TEST_RESULTS.md` exist.

---
