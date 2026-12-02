# Hell: handoff

Start here. Then read `HELL_MASTER_SPEC.md` (the brief), `HELL_CANON_AUDIT.md` (the research) and `HELL_MASTER_PLAN.md`
(status).

## Where
- **Branch and worktree:** `hell-integration` in the worktree `C:\dev\dorohedoro-hell`. It was branched from
  `sorcerers-world/towns` at 90fd8d3. Not merged into main. Nothing pushed.
- **Code:**
  - `src/main/java/com/dorohedoro/hole/worldgen/hell/`: features, the prison, structures, particles.
  - `client/hell/HellRain.java`: the rain of the dead.
  - `client/HoleAtmosphere.java`: the `HellHaze` dimension effects.
  - `client/qa/HellClientQa.java`: the Hell tour test.
- **Data:**
  - `src/main/resources/data/dorohedoro/worldgen/structure*/hell_prison*` and `tags/worldgen/biome/has_structure/hell_prison.json`.
  - `loot_table/chests/hell_prison.json` and `dimension_type/hell.json`.
- **Generated biome data:** `src/generated/.../worldgen/{biome,configured_feature,placed_feature}`, edited by hand to
  match what `datagen/RealmBiomeData.java` produces. If you change one, change the other.
- **Art:** `tools/ui/gen-hell.mjs` draws the falling-dead sprites.

## Test
- **Hell tour:** `rm -rf runs/qaclient/saves/* runs/qaclient/screenshots && ./gradlew --no-daemon runQaClient -Pqa_mode=hell`.
  It visits the Horns, Wastes and Soul Flats and the nearest Hell's Prison, logs `CLIENTQA PASS/FAIL` lines, and saves
  screenshots.
- **Mute first:** check that `runs/qaclient/options.txt` contains `soundCategory_master:0.0`. The owner insists.
- **Last run (2026-12-02), all passing:**
  - horn spires found in all three surface regions;
  - prison 257 blocks from the origin, with 471 iron bars, 8 smoke vents, 4 store containers, 8 skulls and the gate
    open.

## Rules
- Hell art is pre-approved, but still take screenshots of everything new.
- Never call alternate-universe content canon.
- Old worlds: the features apply to newly generated Hell chunks only. The haze and light apply everywhere.
- No mob spam: Devils are rare, named NPCs.

## Next
1. The Store facility.
2. Devil Church.
3. Named Devils: Haru, Duston, Moroku and GuraGura as wandering NPCs, Store inside its shop, Chidaruma as an event.
4. The FTB "Hell" chapters.
5. New biomes.
