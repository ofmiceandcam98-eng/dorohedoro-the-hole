# Test results

Only what actually ran. Environment: Windows 11, Ryzen 7 3700X, 32 GB RAM, Microsoft OpenJDK 21.0.12, NeoForge 21.1.265. Server runs used `-Xmx3G`.

## Build

| Command | Result | Date |
| --- | --- | --- |
| `gradlew build` (full decompile pipeline) | Passed after clearing a corrupt Gradle lock | 2026-10-30 |
| `gradlew compileJava` | Passed | 2026-10-31 |
| `gradlew runData` | Passed, 42 generated files at the time | 2026-10-31 |

Not run: `runClient`, `runGameTestServer`, plain interactive `runServer`. No GameTests exist.

## World validation

Command: `bash tools/qa-world.sh <seed> <radius> <order>`. Each run is a real dedicated server creating a brand-new world. It has 26 checks: generator class, spawn position, standing room, open sky, surface biomes, street reachability, enclosed lots enterable, at least 3 districts, 15 resource presence checks, flowing water near the surface, ore in the city, and replaceable rock in the city.

### 10-seed batch at radius 12 (625 chunks), code at commit `79f3198`

| Seed | Failures | ms per chunk |
| --- | --- | --- |
| 1 | 0 | 33.3 |
| 2 | 0 | 42.2 |
| 3 | 0 | 41.6 |
| 42 | 0 | 47.7 |
| 777 | 0 | 32.9 |
| 1234567 | 0 | 57.2 |
| -987654321 | **1** | 42.6 |
| 20261030 | 0 | 32.2 |
| 555 | **1** | 44.3 |
| 8675309 | 0 | 38.5 |

Result: **8 of 10 seeds passed all 26 checks. 2 of 10 failed one check.** Raw output is in `docs/evidence/qa-summary.txt`.

That table is the run before the district fix. Seeds -987654321 and 555 failed `multiple_districts` with only `[MARKET, OUTSKIRTS]` in range. `District.ofCell` now keeps outskirts at least 6 cells (768 blocks) from the origin.

### 10-seed rerun with the district fix, commit `ca5eb9b`

**All 10 seeds passed all 26 checks, 0 failures.** Seeds 2, 3, 42, 777, 1234567, -987654321, 20261030, 555 and 8675309 ran in the batch. Seed 1 failed to start because a concurrent `gradlew build` corrupted its compile, then passed when rerun alone (0 failures, 34.3 ms per chunk). ms per chunk ranged from 34.3 to 42.1. Raw output: `docs/evidence/qa-summary.txt`.

On every one of the 10 seeds, all other checks passed, including spawn, street reachability, building entry, resources, fluid leaks and ore in the city.

ms per chunk is wall-clock time for blocking loads on the main thread. It is not tick time, and no vanilla baseline has been measured.

### Seed 12345 at radius 16 (1,089 chunks), commit `1f0f865`

26 of 26 checks passed. Streets 100% reachable, 400 of 400 enclosed lots enterable, districts: Residential, Market, Industrial, Waterfront.

### Determinism

Same seed, chunks requested in opposite orders, per-chunk block-state hashes compared with `tools/qa-compare.mjs`.

| Test | City layer (y≥64) | Whole chunk |
| --- | --- | --- |
| Seed 12345, radius 8, shell-only city, before the ore fix | 284 of 289 identical | |
| Same, after the fix | 289 of 289 identical | 31 of 289 identical |
| Full city, seed 1, radius 12 | **625 of 625 identical** | 81 of 625 identical |
| Full city, seed 42, radius 12 | **625 of 625 identical** | 75 of 625 identical |
| Full city, seed 8675309, radius 12 | **624 of 625 identical** | 19 of 625 identical |

With the district fix and the corrected hash:

| Run | City layer (y≥64) |
| --- | --- |
| Seed 1 | 625 of 625 identical |
| Seed 555 | 625 of 625 identical |
| Seed 8675309, batch | **623 of 625 identical**, chunks -3,12 and -2,12 |
| Seed 8675309, immediate rerun | 625 of 625 identical |

**Open bug, cause unknown: intermittent mismatch on seed 8675309.** It has appeared in 3 of 5 comparisons on this seed, on chunks 1,2, then -3,12 and -2,12, then -3,12 and -2,12 again. Same seed and same code sometimes match fully, so this is not simply forward versus reverse order. Every direct block dump so far landed on a run that matched, so **the differing blocks have never been seen**.

One real defect was found and fixed along the way: `HoleQa.hash` counted whether sections below the cutoff were all air, so a cave vine in an empty cavern section changed the city hash. That fix did not end the mismatch.

What is known: seeds 1, 42 and 555 have not shown it, though they had only 1 to 2 comparisons each. The flagged result does not fail any gameplay check.

Next step: make `HoleQa` write a per-column hash of y≥64 for every chunk on each run, so a bad run can be diffed afterwards without needing to predict which chunk to dump. Then loop seed 8675309 until it fires. Likely suspects to check first: something ticking or post-processing before the hash is taken, entities acting on blocks, and thread timing in chunk promotion. These are untested guesses.

Bug found by this test: vanilla ore features replaced `tuff` in road surfaces, putting `deepslate_coal_ore` in the streets. Fixed by removing every feature-replaceable block from city palettes. QA now enforces this.

Below the city, whole-chunk hashes differ. A block-level diff of one chunk showed vanilla decoration overlapping across chunk borders (moss, cave vines, clay in lush caves, and an `ore_gravel` and `ore_dirt` overlap), which depends on generation order. Vanilla worlds have the same property.

## Sorcerers' World and Hell (2026-12-04)

Command: `tools/realm-qa.sh 12345 3`, a real dedicated server in the cloud container (Linux, Java 21), code at commit `2e7b829`. `RealmQa` generates a 7 by 7 chunk square at each realm's origin and 8 small sites on a 1,600-block grid, samples every 4th column of the live surface, then checks the spec's rules. Raw report: `docs/evidence/realms/report-12345.json`.

**16 of 16 checks passed.**

| Realm, area | Chunks | ms per chunk | Surface y | Land share | Surface biomes |
| --- | --- | --- | --- | --- | --- |
| Sorcerers' World, origin | 49 | 84.8 | 62 to 71 | 1.00 | sw_city |
| Sorcerers' World, far sites | 72 | 142.3 | 18 to 126 | 0.93 | sw_woodland, sw_city, sw_city_edge, sw_hydra_forest, sw_caves |
| Hell, origin | 49 | 35.0 | 65 to 100 | 1.00 | hell_soul_flats |
| Hell, far sites | 72 | 53.8 | 65 to 250 | 0.96 | hell_horns, hell_soul_flats, hell_wastes |

Checks: both realms load; the Sorcerers' World has no precipitating biome, at least 3 surface biomes, trees, stone and ore underground, no Hole or Hell blocks, land at the origin and mostly land overall; Hell's surface is Ash Soil and Hell Rock, with no water, no netherrack or soul sand, no trees, ore in Hell Rock, an open sky and at least 2 surface biomes. ms per chunk is wall clock on a blocking load in this container, not tick time. Only one seed has been surveyed, and neither realm has been looked at in a client.

## Dimensional doors (2026-12-03)

Environment: Linux cloud container, Java 21, Gradle 9.2.1, NeoForge 21.1.265, Immersive Portals 6.0.7, Cloth Config 15.0.140. Client graphics: Mesa llvmpipe (software GL 4.5) under Xvfb.

| Command | Result |
| --- | --- |
| `gradlew compileJava`, `gradlew runData` (data run without IP) | Passed |
| `tools/door-qa.sh 12345` (dedicated server, fresh phase) | 58/58 checks passed. First attune 997 ms, re-attune 0.4 ms, attune from the Nether 666 ms |
| `tools/door-qa.sh 12345` (restart phase, same world) | 14/14 checks passed. Open pair and link survive a restart |
| `tools/door-qa-client.sh 12345` (graphical client) | Door renders and swings. Live Nether visible through the doorway. Player walked Hole → Nether → Hole with no screen shown and a ≤0.065-block eye step at each crossing. 15 screenshots |

Full tables: `docs/portals/PORTAL_QA_REPORT.md`. Evidence: `docs/evidence/portals/`.

Not run for doors: multiplayer with real clients, real GPU, shader packs, Create, vanilla Nether portal with IP installed.

## All five doors (2026-12-05)

Linux cloud container, Java 21, NeoForge 21.1.265, Immersive Portals 6.0.7. Seed 12345. Graphics: Mesa llvmpipe under Xvfb.

| Command | Result |
| --- | --- |
| `gradlew compileJava`, `gradlew runData` | Passed |
| `tools/realm-qa.sh 12345 3` | **18/18.** The two new checks find the guaranteed En Family gatehouse (door at 8, 72, 37) and confirm generated En doors are ownerless and unlinked. `docs/evidence/realms/report-12345.json` |
| `tools/door-qa.sh 12345`, fresh phase | **149/149.** Nether Door 60 checks, Artificial Door 33, Devil Gate 29, En Family Door 14, Smoke Door 10, and 3 that the test sites and dimensions loaded. `docs/evidence/portals/server-report-fresh.json` |
| `tools/door-qa.sh 12345`, restart phase | **18/18.** Nether pair still open and working, Artificial Door still formed, linked and shut, En door still linked. `docs/evidence/portals/server-report-restart.json` |
| `tools/door-qa-client.sh 12345` | Passed. Nether Door walked both ways (eye step 0.065 blocks at the crossing, no screen). Artificial Door: portal present while shut, opened, walked into `dorohedoro:sorcerers_world`, looked back. 21 screenshots in `docs/evidence/portals/client/`, report `client-report.json` |

**Experimental-settings prompt, seen in the client:** opening the test world shows vanilla's "Worlds using Experimental Settings are not supported" screen once, because of the mod's data-driven dimensions. The client driver now clicks through it. This settles the earlier open question: the warning does appear.

Longest gap between two server tick starts while a link was pending: **83 ms** (Nether Door), **55 ms** (Artificial Door), **71 ms** (Devil Gate). The old synchronous attune stalled about 1 s.

**Correction to the 2026-12-03 numbers and to earlier stall checks.** The test's first stall check read `MinecraftServer.tickTimesNanos`, which is recorded before `ServerTickEvent.Post` runs, so the door work there was invisible to it and the check passed while the server was stalling. The check now measures gaps between tick starts. That exposed a real stall of 0.5 to 1.6 s in the first background-attune version (`ServerChunkCache.hasChunk` reports a chunk before it has generated). It was fixed with `getChunkNow` before the numbers above were taken.

Not covered by these runs: an entity crossing a Smoke Door or En Family Door (both open, place their portals and map opening to opening, but no item was pushed through), the Devil Gate in a client, real GPUs, shaders, Create, three or more players.

## Two-player door test (2026-12-05)

Command: `tools/mp-qa.sh 12345`. A real dedicated server (offline mode, port 25565) on a copy of the world the door test left, and two real graphical clients (llvmpipe under Xvfb, 854×480) joined as `MpqaOne` and `MpqaTwo`. The server drives both players and sends each client a scripted walk or screenshot through chat. Evidence: `docs/evidence/portals/mp/`.

**Server: 8 of 8 checks passed.**

| Check | Detail |
| --- | --- |
| The attuned Nether Door is there | 24, 69, 24 |
| With both players near, the shut door already has its portal | Warm portal present before anyone opened it |
| Player 1 opens the pair for both | OPEN / OPEN |
| Player 1 walks through to the Nether | `minecraft:the_nether` |
| Player 2 stays in the Hole meanwhile | |
| Player 2 walks through too | `minecraft:the_nether` |
| Player 2 closes the pair from the Nether side | CLOSED / CLOSED |
| After closing, the Nether side (players there) keeps its portal and the empty Hole side drops it | |

**Clients:** each crossed by walking, under its own input, with **no screen shown while walking**. Shots: `mpqa_open_seen_by_p1` (netherrack visible through the open doorway from the Hole), `mpqa_open_seen_by_p2` and `mpqa_p2_watching_p1_beyond` (the open door from the second player's position; the angle doesn't show the first player beyond it), `mpqa_both_in_nether_p1` (in the Nether, the first player looking straight at the second, who arrived after).

Launcher bugs fixed on the way, all in `tools/mp-qa.sh`: the clients need DevLaunch's full classpath and `fml.modFolders` (now written by the `writeQaClasspath` Gradle task); `xvfb-run` is a `/bin/sh` script and drops exported bash functions; and the launch files have no trailing newline, so an appended `-D` switch was glued onto the previous line and the test never started.

Not covered: three or more players, players watching each other mid-crossing in third person, partial-body rendering seen from the other client, a real network.

## Known not verified

Rendering (except the Nether Door and Artificial Door), Create World screen, survival play, stairs beyond ground entry, chest loot in game, mob behaviour, vanilla structures, End access, three or more real clients, tick performance outside door linking, restart and save integrity.
