# Roadmap (status as of the swarm merge, 2026-12-30)

`hell-integration` now holds every finished branch: seamless doors, the quest book, canon magic, the crafting seed with
its approved art, the sewers QA fixes, the walk checks and the performance pass. The jar's version is still BETA 0.7.1.

**The owner's decisions (2026-12-30):**
- Approved: the art previews (magic items and flasks, five-tier tools and pans, twin knives, masks and mask bench, smoke
  still, stew special), all wired in, and the reed beds of world_detail_version 61.
- The new city walls (world_detail_version 62) are to be redone in a rough block that ore and blob features cannot
  replace, not polished andesite and tuff. Redone the same day in cobblestone and cobbled deepslate (open item 7);
  the owner approved them the same day and new worlds use 62.
- The rusted pipe stays a single scrap weapon, the one exception to the five tiers.
- The frying pan shakes slightly while it fries. Done the same day.
- The Hole's villagers become townsfolk, drawn from vanilla's villager skins. Preview first, before any texture is committed.
- The Devil Exam is built (`docs/DEVIL_EXAM.md`). Its test without magic lasts 10 in-game days. Its item,
  armor and horn art, approved by the owner on 2026-12-30, is in. Open: pictures of it and of the new gate in the real client.
- Unnamed hostile sorcerers are to be added to the world: generic enemies, no named original characters.

The current handoffs are `docs/HANDOFF_NEXT_ASSISTANT.md` (start here) and `docs/PASS71_HANDOFF.md` (§18 to §21 cover the
militia, headquarters, clothing, doors and the militia's restoration). Older checkpoint notes are under History at the end of this file.

The phase order comes from `docs/spec/SANDBOX_DIRECTIVE.md`. Status values are `planned`, `implemented`, `build_verified`, `gametest_verified`, `client_verified` and `server_verified`. Evidence for anything past `implemented` is in `docs/TEST_RESULTS.md` and `docs/evidence/`.

| Phase | Scope | Status |
| --- | --- | --- |
| 1 | Project audit | Done, see `docs/PROJECT_AUDIT.md` |
| 2 | Hole sandbox foundation | **client_verified, server_verified.** The city is at world_detail_version 62 (v62 weathers walls in blocks ore cannot replace): v57 adds militia headquarters, v58 the Cross-Eyes headquarters, v60 the militia's ruined original headquarters beside the Torture Square, v61 sugar cane reed beds on the river banks; older worlds keep their own version. Continuing |
| 2.5 | Sewer–cave hybrid | **client_verified** (2026-12-16, `-Pqa_mode=sewers`, seed 8675309): street kiosk and shaft, brick street sewer, junction, a cave-leading branch through lined, ruined and mined stages into a carved cavern joined to a vanilla lush cave; every vanilla ore and open natural caves below Y=24 around it. Evidence in `docs/evidence/sewers-2.5/` (see below) |
| 3 | Sorcerers' World and Hell generation | Hell: **client_verified**. Sorcerers' World: vanilla Overworld terrain, never rains, its own cities, towns, hamlets and capitals in place of villages (16 building types, including the community-built Exchange). **server_verified** on two seeds, seen in the client. World seeds drive both realms |
| 4 | Portals | **client_verified.** Craftable Sorcerers' World Door and Hell Gate Door, Nether-style: same coordinates, the far door is built if missing (`-Pqa_mode=realmdoors`, 5 of 5). Frame gates, Smoke Door, Door Linking Key and door reopening also work (`-Pqa_mode=doors`, 8 of 8). The seamless doors on Immersive Portals (a required mod) replaced the Nether-style ones and include the **En Family Door**. Open: the goons barring that door to a player they are fighting |
| 5 | Resources, crafting, wood sources, gyoza | **Three batches client_verified** (2026-12-04): scrap wood (from debris and junk loot, into planks and sticks, a fuel), the gyoza chain (wrapper, filling, raw, cooked; stocked at the Hungry Bug), the scavenged weapons (rusted pipe, combat knife, pipe wrench, industrial hatchet; 17 of 17 in game), and gear against the Hole (respirator, rain cloak, medical bandage; 19 of 19). See `docs/CRAFTING_RECIPES.md`. Since then (2026-12-16 to 12-18): five tiers for the pan and the four weapons, the twin knives, the pipe wrench on machines, the smoke detector, the smoke still (refinery, reagent jar, smoke canister) and the mushroom stew special. Their art was approved and wired in on 2026-12-30. Open: the seed items that belong with the magic system, the doors or the quest book (listed item by item at the top of `docs/CRAFTING_RECIPES.md`) |
| 6 | Structures, NPCs, trading, environment | **Mostly client_verified:** Cross-Eyes headquarters (gang of 6 to 8); the Hole Militia (5 ranks, patrols that grow with the restoration stage, headquarters with garrisons of 6 to 8); faction standing for residents, the Cross-Eyes and the militia, with opposed gains; trades that differ by rank and dealer role; faction clothing drops; a Factions tab in the menu. The militia's own content is **client_verified** (2026-12-04): world-shared orders that raise the restoration stage through play (three per stage, `-Pqa_mode=restoration`, 20 of 20), eight historical records read as books, the ruined original headquarters (`-Pqa_mode=hole:MILITIA_RUIN`, three ruins toured), and recruitment of jobless villagers with a militia spear. See `docs/PASS71_HANDOFF.md` §21 |
| 7 | Combat, magic, masks, hostile sorcerers | **In progress** through the queued magic system. The cast, goons, Cross-Eyes and militia fight like players and the cast use their canon magic (**client_verified**, `-Pqa_mode=fights`, `docs/CAST_COMBAT_AND_MAGIC.md`). 37 more canon magic types are in, three techniques each (45 types in all, `docs/MAGIC_CANON_COVERAGE.md`): **build_verified**, not yet run in the client. Open: the Devil Exam, the personality test for all 45 types, masks that help magic, hostile sorcerers, rare powers |
| 8 | Optimization and full survival testing | **In progress**: the generation pass and its client checks are done (2026-12-30, `docs/PERFORMANCE_PHASE8.md`): new terrain fills the view about a quarter sooner, and two worlds in one session keep their own cities and biomes. Open: the hitches while new terrain comes in, the survival run |
| Deferred | Ash-Snow, Sludge-Ice, environmental poisoning, faction and villager overhaul | **Implemented and client_verified** (Pass 78, `docs/PASS78_DEFERRED_FEATURES.md`) |
| Deferred | FTB Quests integration | 215 quests. Open: chapters for Hell, the Devil Exam and the new magic |
| Queued | Complete magic system. Expands Phase 7 | In progress |

## Open items, in rough order of size

1. **Phase 5:** scrap wood, gyoza, the four scavenged weapons, and the respirator, rain cloak and bandage are in
   (2026-12-04). The frying pan is in, in all five tiers, on the shared five-tier pattern (2026-12-16). The combat
   knife, pipe wrench, industrial hatchet, claw hammer and militia spear are on the five tiers. The pipe wrench turns
   machines. The twin knives (born in five tiers) and the smoke detector are in (2026-12-18). So is the smoke still:
   the smoke refinery, the reagent jar, refined smoke and the four-charge smoke canister (2026-12-18), and the mushroom
   stew special (2026-12-18, seen in the real client 2026-12-19). The mask bench and its home-made masks (the mask
   blank, heart mask and mushroom mask: cosmetic helmets, dyeable, nothing for magic) are in (2026-12-19). See
   `docs/CRAFTING_RECIPES.md`. Still open:
   - client pictures of the devil training armor's own art (in since 2026-12-30, with the Devil Exam).
2. **Phase 7 / magic system:** the personality test for all 45 types, client checks of the 37 new types,
   masks that help magic, hostile sorcerers and rare powers.
3. **The militia's own content:** done (2026-12-04, §21 of the handoff). The orders could later become FTB quests
   in the militia chapter (they are tracked in the world state, so a quest can read them).
4. **The quest book:** 215 quests; chapters for Hell, the Devil Exam and the new magic are still to come.
5. **The En Family Door:** in, with the seamless doors; the goons do not bar it yet.
6. **Phase 8:** a full survival playthrough. The client checks are done (2026-12-30). They found frames over 50 ms about
   twice a second while new terrain comes in, with or without the Phase 8 changes; the cause is not known yet.
7. **Checks still owed:** done (2026-12-16). Phase 2.5 is client_verified. `multiple_districts` was a test-map-size
   artifact (districts are 128-block cells) and now counts the lots within 384 blocks of the test map.
   `resource_sugar_cane` found a real gap: river channels (sewer_cavern_version 5) had dropped the reed beds, the only
   wild sugar cane. world_detail_version 61 grows them again, and the check now counts the cane at the nearest canal.
   Both pass on seeds 42, 12345 and 8675309.
   2026-12-18: the server QA no longer hangs. `SorcererTownQa`'s village check passed a radius in chunks to
   `findNearestMapStructure`, which counts placement-grid rings, so it probed region files ~3,500 chunks out; the report
   is written again (seed 8675309: 2m20s). `no_ore_in_city` and `no_replaceable_rock_in_city` are a real generation
   problem: the concrete palette (`HoleKit.concrete()`) weathers walls with raw andesite and tuff, which the vanilla ore
   and blob features vein after the city is painted (seed 12345: 2,318 rock and 17 ore blocks, all in tenement, shop and
   apartment lots). world_detail_version 62 first drew polished andesite and tuff instead; on 2026-12-30 the owner
   chose a rougher block (`docs/evidence/city-v62/tenement-gallery-v61-v62.png`: the polished blocks read as
   framed panels rather than grime). 62 now draws cobblestone for the worn patches and cobbled deepslate for the
   rain streaks: neither is in `base_stone_overworld` or the two ore tags, so no ore, blob or spring feature replaces
   them. At 62 the server world check has 0 failures on seeds 42, 12345 and 8675309; at 61 all 169 chunk hashes on
   12345 and 8675309 are what they were before. The owner approved the look on 2026-12-30
   (`docs/evidence/city-v62/tenement-gallery-v61-v62-rough.png`), so **the preset is at 62**. Existing worlds keep the
   version they were made with.

## Queued: complete magic system

Added at the owner's request on 2026-10-31. The full requirements are in `docs/spec/MAGIC_SYSTEM_DIRECTIVE.md`. It expands Phase 7 of this roadmap with its own 12 internal phases: lore audit, sorcerer biology, magic engine, six first types (Mushroom, Healing, Dismemberment, Reptile Transformation, Destruction, Dispelling), world interaction, smoke economy and equipment, mastery, doors, NPCs and environment, rare powers, FTB Quests, verification.

Ordering conflict to settle: that directive puts magical doors at its Phase 8, while the sandbox directive puts portals at Phase 4. The Artificial Door and Devil Gate need no magic, so they stay at Phase 4. The Smoke Door needs smoke, so it should ship with sorcerer biology, on the shared portal backend.

## FTB Quests integration

Added at the owner's request on 2026-10-31 and built in Pass 78 (first batch: 30 quests in 4 chapters; see `docs/FTB_QUESTS_INTEGRATION.md`). The full requirements are in `docs/spec/FTB_QUESTS_DIRECTIVE.md`.

It is an optional guide and achievement layer on the real FTB Quests mod. It must never gate recipes, dimensions, portals, trading or abilities, so it does not conflict with the no-quests sandbox rule.

Dependencies: it references real registry IDs, so it needs Phases 3 to 5 in place first (dimensions, biomes, portal blocks and items, gyoza, scrap wood). Its custom portal triggers need the Phase 4 events to exist.

First batch when started: audit supported FTB versions for NeoForge 1.21.1, then 20 to 30 tested quests covering survival, farming, industry, smoke materials, Artificial Door construction, dimension travel, forests and Hell. Later batches grow to about 150 to 200 quests across 15 chapters.

## Phase 3 and 4 status

See `docs/PHASE3_REALMS_IMPLEMENTATION.md` for the realm definitions. Pass 78 verified Hell and the portals in the real client (`-Pqa_mode=realms`, `-Pqa_mode=doors`); the Sorcerers' World moved to vanilla generation and gained settlements in the merge of `sorcerers-world/towns` (see `docs/sorcerers-world/CLAUDE_HANDOFF.md`).

### Phase 2.5: sewer–cave hybrid

Source-integrated: shallow connected sewers and flood infrastructure, ordinary natural caves below Y=24, deliberately rare long branches into caverns. **Mining and Minecraft vanilla resource progression must remain intact.** See `docs/SEWER_UNDERWORLD.md`. Do not regress to the previous cave-suppression design.

**client_verified 2026-12-16** with `./gradlew runQaClient -Pqa_mode=sewers` (`SewerClientQa`) on seed 8675309, a fresh
world at sewer_cavern_version 5 and world_detail_version 61. From the world's plan it finds the nearest access shaft and
the nearest cave-leading branch to spawn, then photographs them as a spectator. Cave-leading branches came up at 78 of 240 non-canal crossings
near spawn (32.5%, design 30%). Below Y=24 in the 11 by 11 chunks around the cavern: coal 1,630, iron 5,932, copper
2,904, gold 2,632, redstone 3,999, lapis 2,158, diamond 2,846, emerald 39, and 12.3 open cave blocks per column. Screenshots
and the run log are in `docs/evidence/sewers-2.5/`. Notes from the run:
- On a broad cavern the chamber's edge reaches back to about step 34 of the branch, so the "mined rock" stage between
  the ruined masonry and the cavern is only a few blocks long there.
- `docs/SEWER_CAVERN_TRAVERSAL.md` now has a dated section for versions 2 to 5 (2026-12-19). Its server check,
  `sewer_cavern_walkable_descent`, had run at version 1 only and so never on new worlds; it now runs from version 1
  and passes on seeds 42 and 8675309.
- The same run walks the Sewer Cockroach and Scrap Rat past a low side camera. Both step at a rate tied to ground speed
  (limb swing 4 times ground speed) and stop at rest; the roach uses a tripod gait, the rat a trot. A closer look on
  2026-12-18 found the roach's leg lift on the wrong half of the stride: the three feet swinging forward dipped into the
  floor while the three pushing back floated over it. Fixed in `SewerRoachModel` (lift on the forward swing, faster
  cadence, full stride from half walking pace). `SewerClientQa` now traces every foot of the real model as the
  renderer poses it, 4 samples a tick, and logs each sole's height and slip. Real client, seed 8675309: before, soles
  down to 3.7 px into the floor and planted feet slipping 2.5 to 3.3 px a step; after, never below the rest pose, 0.9 to
  1.2 px clear on the forward swing, 0.9 to 1.2 px of slip a step (the most the 6 px between its hips allows without
  neighboring claw pads meeting). Zoomed frames: `roach-gait-before-frames-3-4.png`, `roach-gait-after-frames-3-4.png`.
  The roach's soles also sat 2 px into the floor at rest. Its hips (leg pivots) moved from y 19.5 to 17.5, still on the
  body's flank: the trace now reads +0.02 to +3.2 px with 0.8 px of slip a step, and the walk check shows the planted
  pads on the floor (`roach-walk-check-hips-before-after.png`, `roach-standing-hips-before-after.png`).
  Not changed, for the owner of `client/entity`: the rat's paw lift peaks when the paw is furthest back (it rises on
  `sin`, in phase with its swing) instead of halfway through the forward swing, so a paw drags forward along the floor
  for the second half of every swing. The trace confirms it: its paws never clear the floor (-1.0 to +0.1 px) and slip 2.2 to 2.7 px a step.
  Fixed 2026-12-30: each paw lifts halfway through its forward swing and pushes back along the floor. The same trace
  now reads +0.02 to +1.74 px with 0.32 to 0.46 px of slip a step (`rat-gait-before-after.png`; walk check, 0 flagged).
- 2026-12-19: the walk check (`-Pqa_mode=walk`) has a flier mode. A bat, flying mob or flying animal flies free inside
  the fence (now 5 blocks tall) while the camera follows it, level with the middle of its model and as far back as the
  model is wide; its wing parts are traced through the model's own animation instead of its legs. Glow moth, real
  client: forewings sweep 79 deg and hindwings 64 deg at 4 beats a second, left mirroring right exactly, and they
  stay still at rest; 0 flagged (`glow-moth-walk-check.png`). Found, for the owner of `client/entity`: the moth rests
  bat-style, with the top of its 0.45-block hitbox against the block above, but its model stays upright with the
  folded wings raised, so the wings rise through the block it hangs from (`glow-moth-perch-clipping.png`).
  Fixed 2026-12-30: at rest the model turns over and hangs by its feet, wings folded below it
  (`glow-moth-perch-before-after.png`; walk check, 0 flagged).
- The green sprite seen once beside the rat's head was the roach's Reinforced Chitin: the script killed each walker
  with `/kill`, which drops its loot where the next one walks. It now clears dropped items after each kill.
- 2026-12-18 reruns found `natural_caves_below_24` site-dependent. Spawn shifts a little between runs, so the "nearest"
  cave branch is sometimes the one heading south to the cavern at 4531,953 (12.3 open blocks per column, PASS) and
  sometimes the one heading north to 4531,694 (3.6 per column, under the check's 4, FAIL). Investigated 2026-12-19:
  genuinely thin, not flooded, and not the Hole's doing. A survey of four caverns and two city blocks with no cavern
  near compared what was generated with what the noise router alone leaves open (density below zero). They agree
  everywhere: 4531,694 has 2.5 open per column where the noise leaves 1.6, the city block at 4599,700 has 3.1 where
  it leaves 4.3, and the cavern at 4692,812 has 16.2 where it leaves 17.8. The Hole's cheese caves simply come and go
  by region, and every cavern is carved. The check now compares the 11x11 chunks round the photographed cavern with
  the noise (the Hole may fill at most 4 per column) instead of asking for a fixed 4, and the survey stays in the log.

## History: older checkpoint notes

These are earlier handoffs, kept for the record. Their "not verified" warnings are superseded by the statuses above.

### Pass 18 handoff / DISTRICT VISUAL IDENTITY (2026-10-31)

**Source checkpoint, NOT a verified playable release.** The user has approved continuing visual/world-generation work, but has **not approved** overall city quality. Fresh worlds use `world_detail_version: 7` with optional winter districts retained from Pass 17. Existing world versions 0–6 must remain backwards compatible; NEVER switch an existing save to version 7.

## User's required development order

1. FIRST: visibly differentiate every Hole district via architecture, landmark forms, street layouts, materials and atmosphere; preserve playable rooms, terrain, survival resources, mine/sewer access and prior features. User will test after this quality phase is prepared.
2. AFTER user is satisfied with districts: Ash-Snow, Sludge-Ice, toxic snowballs, environmental poisoning and Cross-Eye camps (all deferred; **not implemented**).
3. LATER: faction, villager/citizen/profession/economy overhaul. Do not implement during this pass. Preserve emerald usefulness.

## Pass 18 source changes

- `DistrictIdentity18.java` introduces seven seed-selected district signature landmarks plus district-specific ground/street/edge palettes. Landmark types: `COMMUNAL_COURT`, `BAZAAR`, `MACHINE_YARD`, `CANAL_DEPOT`, `RUIN_COURT`, `BURIAL_GROUND`, `FRINGE_YARD`.
- `CityPlan.landmarkSite` keeps the existing hospital/department-store/manor/refuse rotation for most regions and selects a district-specific anchor in some regions. This does not change saved v0–v6 worlds.
- `LotPainter`, `OpenLots`, `WorldDetail`, `LotType`, `Canvas`, `CityPopulator`, `CitySettings`, and default normal preset integrated for version 7; Bazaar uses existing villager behavior only (no overhaul).
- See `docs/DISTRICT_IDENTITY_PASS18.md` and `docs/TEST_CHECKLIST_ACCUMULATED.md`.

## Tests actually executed in this source checkpoint

Offline static scripts passed: world detail 25/25, irregular city 54/54, interiors 23/23, derelict buildings 24/24. ZIP CRC/integrity check passed. These are SOURCE assertions, not runtime tests. **Full NeoForge `runData`, `build`, `runClient`, `runServer`, worldgen, FPS/TPS or multiplayer tests have NOT been run successfully here**. A previous checkpoint reported Gradle download unavailable. Claude must compile/build and fix blockers before promising an installable JAR.

## Claude's immediate instructions

1. Unzip full source; read this file and `docs/DISTRICT_IDENTITY_PASS18.md`, `docs/BIOMES_COLD_AND_DISTRICTS_PASS17.md`, `docs/INTERIOR_ARCHITECTURE_PASS15.md`.
2. Install/use Java 21 and project's matching NeoForge dependencies; run `gradlew.bat runData` and `gradlew.bat build` on Windows; diagnose and repair compilation/registry/worldgen defects rather than hiding them.
3. Run client and dedicated-server tests on multiple **NEW** worlds; compare districts at street level and rooftop level; verify all seven new landmarks, atmosphere, building entrances, stairs, shops, interiors, sewage, rivers/canals, rail crossing, ores, saplings, mob eggs, recipes, and legacy v0–v6 saves.
4. Find and fix performance, water leaks, floating decor, inaccessible fences/structures, save compatibility, generation seams, chunk-order mismatch, and visual repetition. Do not alter live save generation version.
5. Provide real game screenshots, a verified build output if successful, logs/results, and a change report. Keep deferred mechanics untouched until user approval.

---

**Pass 14 — Irregular City / Structural Building Forms:** source-integrated, NOT NeoForge compiled or visually verified. New-world `world_detail_version=3` changes 120×120 square arterial pitch to 144×104, preserves canals/trams and starter infrastructure, adds gently bending avenues, connected offset local streets and true 45° cross-city boulevards with safe open-lot reservations. Building shells now include L-shaped recesses, inner courtyards, upper-floor terraces, independent factory service sheds and elevated offices. Old-world v0/v1/v2 behavior remains encoded; use a NEW world. Geometry/static tests pass; full build blocked by Gradle. See `docs/IRREGULAR_CITY_AND_BUILDING_FORMS_PASS14.md` and accumulated test checklist.

**Current source checkpoint Pass 13:** Add coherent neighborhood identities and six facade geometries, five skyline variants, eight lot setbacks, and revised block mix to the Hole. Test in new worlds, do not upgrade an old save worldgen flag; full build and screenshots remain outstanding. See `docs/WORLD_ARCHITECTURE_PASS13.md`.

**Pass 12 ruins integration:** Abandoned and crumbling buildings vary by district and lot: boarded shops, fractured roofs and upper walls, remnant walls, debris, damaged façades. First in-game review must evaluate whether ruin density and variation look organic, verify roof access and loot/shops, and test chunk seams.

**Pass 12 integrated (not verified in-game):** whole-world structural detail pass for city palettes, shapes, roofs, service yards, street wear, drainage, and neighborhood-level variation. Follow with a fresh-world visual review and build before calling release-ready.


## October 31 — Fauna and Mineral Batch 01 source update

Native NeoForge entity registration, models/animation and textures for an original Sewer Cockroach and Scrap Rat; thematic loot and concrete survival uses. Mineable sulfur, rock salt and limestone; chitin masonry; 10 item sprites, resources and generated data. **Offline-only:** 93/93 content cross-checks, 58 Java files parse. Gradle cannot download distribution here; no compiled/runtime proof. Full details and exact QA instructions in `docs/FAUNA_AND_MINERAL_BATCH_01.md`. Proceed with on-PC `runData`, `build`, `runClient`, `runServer` and cross-client verification before calling playable. The current 30% sewer-to-cave layout, deep mining, original Hole atmosphere and portal work are preserved. FTB Quests remain deferred.

### Cavern traversal extension (source-only checkpoint, 2026-10-31)

Added larger deterministic cave destinations and a graded entry walk to the cavern floor; 30% junction frequency unchanged. Saved `sewer_cavern_version` preserves existing saves' old geometry. Vanilla deep mining is unchanged. Requires real NeoForge build, client, and server traversal verification before advancing phase status. See `docs/SEWER_CAVERN_TRAVERSAL.md`.

### Sewer frequency update (2026-10-31)

The source now targets **30%** of arterial sewer intersections for long cave-leading routes (previously ~9%); 18% are inspection branches and ~52% remain ordinary sewers. Saved generator field keeps the old selection for existing worlds. This is **source integrated / offline tested only**, not verified in-game. No changes to vanilla mining or cave noise.
