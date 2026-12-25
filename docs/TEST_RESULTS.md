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

**Fix applied, rerun pending at the time of writing:** seeds -987654321 and 555 failed `multiple_districts` with only `[MARKET, OUTSKIRTS]` in range. `District.ofCell` now keeps outskirts at least 6 cells (768 blocks) from the origin. See `docs/evidence/qa-summary.txt` for the rerun. If that file does not show all seeds passing, this is not yet confirmed.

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

**Resolved false alarm, seed 8675309:** the 624 of 625 result came from the test, not the world. The mismatch moved between runs, which pointed at the measurement. `HoleQa.hash` still counted whether sections below the cutoff were all air, so one vanilla cave vine in an empty cavern section changed the city hash. With that fixed, seed 8675309 gives **625 of 625 identical**, and direct block comparison of chunks -3,12, -2,12 and 1,2 found 0 differences at y≥64. Evidence: `docs/evidence/hash-fix-test.txt`. Earlier city-layer numbers in the table used the flawed hash, which can only have overstated differences.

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

## Doors from both sides, Door Linking Key removed (2026-12-25)

Same container and seed as the 2026-12-18 runs below. The server run is from 2026-12-19; the client runs from 2026-12-25, on the same code.

| Command | Result |
| --- | --- |
| `gradlew compileJava`, `gradlew runData` | Passed. The key's recipe, item model and recipe advancement are gone from the generated data |
| `tools/door-qa.sh 12345`, fresh phase | **140/140.** New: each Nether Door end has a front and a back portal; the back portal faces someone behind the door; walking in from behind continues out behind the far door; the back portals map doorway to doorway. Realm doors with room behind both ends have both portals, and an entity pushed in from behind comes out behind the far door. The Devil Church door, set against its wall, keeps one portal. Longest tick while linking: 77 ms |
| `tools/door-qa.sh 12345`, restart phase | **20/20** |
| `tools/door-qa-client.sh 12345` | Passed: Nether Door walked there and back (2 crossings, eye step 0.065 blocks, no screen); Sorcerers' World Door warm while shut, opened, walked into `dorohedoro:sorcerers_world` |
| `gradlew runQaClient -Pqa_mode=realmdoors` | **6/6.** New check `walks_in_from_behind`: the player walked into the Hole's Sorcerers' World Door from behind and came out behind the far door in the Sorcerers' World (shot `realm-door-from-behind`: the Hole seen back through the door from its new back deck). `docs/evidence/portals/realm-doors/` |
| `gradlew runQaClient -Pqa_mode=hell` | **35/35**, door walks included. `docs/evidence/portals/hell-tour/results.txt` |

**Found on the way:** on a door's very first trip the player can be held at the doorway for a moment, until the far side's chunks reach the client (Immersive Portals' rule; the log says "client movement stagnated"). A player who keeps walking goes through. The client tests now keep walking until the world changes, as a player would, and do not start walking while a loading screen is up.

**Not covered:** two players (`tools/mp-qa.sh`) were not rerun; a player standing exactly in the doorway while a second walks in from the other side; real GPUs, shaders, Create.

## Doors after the hell-integration merge (2026-12-18)

Linux cloud container, Java 21, NeoForge 21.1.265, Immersive Portals 6.0.7 (now required). Seed 12345 for the door tests. Graphics: Mesa llvmpipe under Xvfb. This supersedes "All five doors" below: the Artificial Door, Devil Gate, this branch's En Family Door and Smoke Door are gone, and the frame gates are doors now. Design and state: `docs/portals/DOOR_TYPES_PLAN.md`.

| Command | Result |
| --- | --- |
| `gradlew compileJava`, `gradlew runData` | Passed |
| `tools/door-qa.sh 12345`, fresh phase (dedicated server) | **129/129.** Nether Door 62 checks; Sorcerers' World Door from the Hole 15; Hell Gate Door from the Hole 15; Devil Church Hell Door 19 (set facing its wall, as older worlds have it: it turns to face the room, an entity walks through it into Hell, its Hell end leads back, and it relinks after one end is broken); old frame gate saved in a world 15 (both ends become joined doors, an entity crosses); activated frame takes a door 3. Every far door stands on dry solid ground with no obsidian, crying obsidian or Nether portal within 5 blocks. Longest server tick while linking: 70 ms. `docs/evidence/portals/server-report-fresh.json` |
| `tools/door-qa.sh 12345`, restart phase | **16/16.** `docs/evidence/portals/server-report-restart.json` |
| `tools/door-qa-client.sh 12345` (graphical client) | Passed. The Nether Door was walked there and back: 2 crossings, eye step 0.065 blocks at each crossing, no screen shown. The Sorcerers' World Door shows its portal while shut, opens, and was walked into `dorohedoro:sorcerers_world` (shot `14c_gate_open`: the landing deck over the sea through the doorway). `docs/evidence/portals/client/`, `client-report.json` |
| `gradlew runQaClient -Pqa_mode=realmdoors` | **5/5.** Recipes load; walked through a Sorcerers' World Door, arrived at a far door made at the same coordinates, walked back through it; walked through a Hell Gate Door into Hell. `docs/evidence/portals/realm-doors/` |
| `gradlew runQaClient -Pqa_mode=hell` (hell-integration's tour) | **35/35 checks passed.** Door checks: the En Family Door stays shut at 10:00 and says when it opens next; at noon the player walks through it into the Hole and a far door stands there. The Devil Church's Hell Door: walked through into Hell (its far door is marked to lead back to the Sorcerers' World), then walked back to the church basement. Before the fixes below, both walks failed. `docs/evidence/portals/hell-tour/` |

**Bugs found by these runs and fixed:**
- **Doors flat against a wall could not be walked through.** The portal plane sat on the door's far face. A body is 0.6 wide, so it met the wall behind before its middle reached the plane, and Immersive Portals ignores blocks behind a portal only for a body already overlapping it. The plane now sits 3/16 of a block in from the far face.
- **The Devil Church's Hell Door faced the basement wall.** Its entry side was the wall. The church now generates it facing the room, and a door whose entry side is walled in while its other side is open turns round the first time it links, which fixes the church in existing worlds.
- **The far Sorcerers' World Door could be built in the sea**, on an obsidian pad two blocks deep. Landings now stand on the water's surface with a stone floor 5 blocks deep.
- **The Nether Door test read the ground height of an unloaded chunk** and built its door at y = -95. The chunk is now loaded first.

**Not covered:** the open panel's tip passes behind the moved portal plane for part of its swing, which may show as a brief clip of the panel; not looked at frame by frame. Two players were not rerun after the merge (`tools/mp-qa.sh`, last passed 2026-12-05). Also not run: real GPUs, shaders, Create, three or more players.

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

## All five doors (2026-12-05, superseded by 2026-12-18)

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

Rendering, Create World screen, experimental warning, survival play, stairs beyond ground entry, chest loot in game, mob behaviour, vanilla structures, End access, multiplayer with real clients, tick performance, restart and save integrity.

## Post-handoff source-only check (2026-10-31)

Java 21 `javac` compiled the independent `CityHash` and new `CityElevation` classes.
Five seed samples showed 0..11 blocks broad relief, zero spawn offset, and no >1-block
adjacent elevation jumps in the sampled grid. Java compiler parsed all 34 active `.java`
files without syntax errors. All biome JSON files and new preset JSON parsed successfully.
Full NeoForge Gradle build could **not** run: Gradle 9.2.1 distribution was not cached and
`services.gradle.org` could not be resolved. New content has **not been client/server tested**.
See `docs/HANDOFF_TAKEOVER_2026-10-31.md`.

## Opaque-smog atmosphere patch — 2026-10-31

- New `HoleAtmosphere.java` and updated mod constructor: Java 21 parser accepted all 35 Java source files with 0 syntax errors.
- Confirmed proposed API signatures in NeoForge 1.21.1 published javadocs.
- Real NeoForge compile and client rendering **NOT RUN** here (Gradle wrapper distribution cannot be downloaded; network DNS unavailable).
- Requires `/time set noon` and `/time set midnight` in a freshly loaded Hole to confirm no sky, sun, moon, or stars are rendered; verify rain, skylight, crops, mods and dimension transitions.


## October 31 — Offline Phase 4 materials and portals checkpoint

- `python tools/qa-phase4-materials.py`: 86/86 structure/source/reference checks pass, **not** Minecraft tests.
- `python tools/qa-phase3-static.py`: 81/81 offline realm checks pass.
- JDK 21 `JavacTask.parse`: 45 Java files, 0 syntax errors. Does NOT validate NeoForge API types or linking.
- `node tools/make-textures.mjs`: produces nine distinct 16x item sprites plus existing block textures.
- NeoForge `runData/build/runClient/runServer`: **not verified** due Gradle distribution missing on isolated environment.

## Pass 45 — 2026-11-02 (offline only)

- Pass45 source integration QA: 18/18.
- Actual Pass45 Java class compiled on JDK21 with lightweight Minecraft API stubs; 3,780 parcels and 858 selected courts; 1,195,956 clipped block writes; chunk splitting, individual room entries and unobstructed outdoor approaches verified.
- Prior Pass44/43/42/41/35 offline suites passed after updating version-aware *test* expectations.
- Actual Gradle invocation failed: missing official `gradle/wrapper/gradle-wrapper.jar`. No full NeoForge compile, client test, or true runtime verification was performed.
- The user-supplied November 1 screenshots are a baseline and **not images of Pass45**.
