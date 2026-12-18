# Dorohedoro: The Hole: complete handoff after Pass 71

Written 2026-11-04 by Claude, for whoever continues the project (ChatGPT or a new Claude session). Read this
first. It is self-contained; the older documents in `docs/` are history and reference.

---

## 1. Where things stand

- **Release:** `Dorohedoro The Hole-BETA0.2.jar` (mod version `0.2.0-beta`). It is built, tested in the real client
  and on a dedicated server, and ready to upload.
- **Source of truth:** GitHub `ofmiceandcam98-eng/dorohedoro-the-hole`, branch **`pass-70-neoforge-build`**.
  PR #1 into `gate-0-1-hole-world` is open and mergeable. The owner decides when to merge it.
- **CurseForge:** project **1777423** (`dorohedoro-the-hole`, owner `noremacxxi`) is approved and public, with one
  file, `dorohedoro-0.1.0.jar`. **BETA 0.2 is not uploaded yet.** The owner is uploading it by hand with the texts
  in `curseforge/`. The account has **no modpack project**; that question is still open with the owner.
- **Last verification:**
  - **Client run:** `./gradlew runQaClient`, with 0 errors, 0 exceptions and 51 screenshots.
  - **Dedicated-server QA:** seed 8675309. All stair, spawn and walkability checks pass. The only failure is
    "no sugar cane near this snowy start", which is the climate, not a bug.
  - **Unit-level:** `runData` and `build` are green, and GitHub CI is green.

## 2. Project facts

| | |
|---|---|
| Minecraft | Java 1.21.1 |
| Loader | NeoForge **21.1.265** (ModDevGradle, `disable_recompilation=true`) |
| Java | 21 |
| Gradle | 9.2.1, wrapper committed (`gradle/wrapper/gradle-wrapper.jar`) |
| Mod id / package | `dorohedoro` / `com.dorohedoro.hole` |
| Owner's machine | Windows 11, repo at `C:\dev\dorohedoro-the-hole` |
| Owner's game | Minecraft Launcher profile **"Dorohedoro"**, game dir `C:\Users\Cam\Dorohedoro-Minecraft`. Keep exactly one Dorohedoro jar in its `mods`; old jars go to `old-jars\` |
| World version | `world_detail_version` **53** for new worlds (`data/minecraft/worldgen/world_preset/normal.json`) |

### Release file naming (owner's rule)

Name release jars like the owner's other CurseForge projects: **`Dorohedoro The Hole-BETA0.2.jar`**. This comes from
`gradle.properties`:

```
mod_version=0.2.0-beta
release_title=Dorohedoro The Hole
release_channel=BETA
release_number=0.2
```

Bump `release_number` (and `mod_version`) for every upload. The channel is **BETA**, not alpha.

## 3. Build, run and test

```bash
./gradlew runData        # regenerate src/generated (models, loot, recipes, tags, worldgen JSON). Run after datagen edits.
./gradlew build          # jar -> build/libs/"Dorohedoro The Hole-BETA0.2.jar"
./gradlew runClient      # normal dev client
bash tools/qa-world.sh <seed> [radius]    # headless dedicated-server QA -> runs/qa/<seed>/forward/qa/report-forward.json
QA_STRUCTURES=true bash tools/qa-world.sh 12345 6   # also locates and inspects vanilla structures (slow: see §8)
./gradlew runQaClient    # unattended REAL client test, screenshots in runs/qaclient/screenshots/
```

- **Never run two Gradle processes in the same tree at once.** Concurrent compiles corrupted class files before.
- **`runQaClient`** (`client/qa/ClientQa.java`, active only with `-Ddorohedoro.clientqa=true`) runs in a
  1600×900 window and covers, in order:
  - The world: a fresh world on seed 8675309, the real origin screen (it picks "fate"), and a city tour.
  - Magic: all 8 smoke types rendered in one frame.
  - Interiors: two furnished rooms and a stairwell.
  - UI: the survival HUD and every character-record tab.
  - Art: an inventory of mod items and a floating wall of mod blocks and ores.
  - Mobs: every mob from 4 angles, plus the Glow Moth at night.

  Then it quits. Read the log for `CLIENTQA` lines and count `/ERROR]` lines.
- **CI:** `.github/workflows/neoforge-build.yml` builds on every push and PR to `pass-*` branches and uploads
  `build/libs/*.jar`. **If your sandbox cannot download Gradle, NeoForge or the Foojay toolchain plugin (ChatGPT's
  usually cannot), push to a branch and let CI compile**, or give the owner exact files to drop in and have them run
  `gradlew build`.

## 4. Architecture map

### World generation (`worldgen/`, mostly `worldgen/city/`)

- **Pure coordinate-based generation.** `CityPlan` decides streets, lots and districts from the seed. `Canvas` writes
  blocks for exactly one chunk at a time, clipped. Every decision must depend only on absolute coordinates and that
  chunk's own blocks:
  - `Canvas.get` returns void air outside the chunk.
  - A structure split across chunks must come out identical from both sides.
- **Version gating (critical):** existing saves keep generating with the version stored when they were created.
  Every change to what generates must be gated behind a **new** version. To add one:
  1. Bump the range in `CitySettings`, both the record check and the Codec `intRange`.
  2. Bump `world_detail_version` in `normal.json`.
  3. Add a `Canvas.hasXxx()` gate.
  4. Document it in the `CitySettings` javadoc.

  Never change old-version output, or players get seams in old worlds. Pass 71 added **v53**.
- **Key classes:**

  | Class | Role |
  |---|---|
  | `LotPainter` | Dispatches lot types |
  | `Tower` | Multi-storey building skeleton with the stair flights |
  | `RoomDressing71` | v53 room furnishing |
  | `CityTerrain40` | Relief (height offset) |
  | `Mix` | Weighted block palettes; v53 lays soil palettes in patches through `Canvas.patchHash` |
  | `Landmarks` | Starter landing and squares |
  | `DistrictIdentity18` | District materials |
  | `OceanRegions65` / `CoastalShelf66` | Oceans and coasts |
  | `DeepDarkBuffer63` / `VanillaStructureBuffer64` | Keep city writes off vanilla structures |
  | `Sewer*` | The sewer underworld |
- `WorldGuard.safeSpawn` finds a standable spawn point.
- **Ores:** `datagen/HoleMineralFeatures` replaces stone with the stone ore and deepslate with the deepslate twin.

### Magic and character

- `character/`: origins (Human or Sorcerer), the personality quiz, fate and ties. The screen is
  `client/character/CharacterCreationScreen`.
- `magic/`:
  - `SmokeSkill`: all techniques, with rank, cost and cooldown.
  - `SmokeEngine`: server authority.
  - `SmokeNetwork`: syncs a pipe-separated status line to the client.
  - `OtherMagicMechanics`: injuries and dismemberment; `injuryStatus()` builds the string shown in the Body tab.
  - `LimbReattachmentService`.
- `client/magic/`:
  - `SmokeClient`: keybinds Z/X/C, R to cycle, B for the ledger; it also hides the vanilla HUD layers.
  - `SmokeMeshClient`: magic visuals. Buffers must be fetched at draw time; see §7.
  - `SmokeLedgerScreen`: the B menu.

### Client UI (all original art)

- `client/ui/HoleHud`: the status plate (portrait and framed numeric bars for health, hunger, smoke and air), chips,
  the Z/X/C sockets and the XP gauge. It replaces the vanilla health, food, armor, air and XP layers in survival and
  adventure only.
- `client/ui/HoleUiTheme`: nine-sliced sprites for the window, panels, title plate, tabs, buttons and dividers, plus
  the gauge helpers. `HoleMenuButton` is the sprite button.
- `SmokeLedgerScreen` tabs. **Each tab must state its purpose**, which is the owner's rule:

  | Tab | Purpose |
  |---|---|
  | Status | Origin, smoke, rank and condition |
  | Techniques | Practice and equip |
  | Loadouts | 9 sets of 3 |
  | Body | Diagnosis and accurate treatments |
- `client/ui/ItemUseTooltips`: a gray "what it's for" line from the `item.dorohedoro.<id>.use` lang keys.
- **Art generators:** run from the repo root with Node; there are no dependencies.
  - `node tools/ui/gen-ui.mjs [previewDir]` writes every HUD and menu sprite into
    `assets/dorohedoro/textures/gui/sprites/{hud,menu}` and nine-slice `.mcmeta` files.
  - `node tools/ui/gen-ores.mjs` writes the ore mineral overlays to `textures/block/ore/`.
  - `node tools/ui/to-vanilla.mjs <src> <out> [--item]` converts 32px art to vanilla 16px by keeping each 2×2
    block's dominant color.
  - `tools/ui/png.mjs` and `tools/ui/pngread.mjs` are a minimal PNG writer and reader, including palette and 4-bit
    images.

### Content

- `registry/`: `ModBlocks`, `ModItems` (the creative tab lists every item automatically), `ModEntities`,
  `ModBlockEntities`, `ModWorldgen`, `ModSmokeParticles`.
- `entity/`: 8 mobs.

  | Mob | Base class | Behavior and sounds |
  |---|---|---|
  | SewerRoach | Monster | Pounces; silverfish sounds |
  | ScrapRat | PathfinderMob | Flees players |
  | SewerLeech | Monster | Water dweller; slows on bite |
  | GlowMoth | Bat | Places temporary light; shearable scales; full-bright glow layer |
  | SludgeCrawler | Monster | Slows on hit |
  | RustEaterBeetle | PathfinderMob | Tempted by scrap metal; brush for carapace |
  | CavernBurrower | Monster | Hoglin sounds |
  | SporeCrawler | Monster | Poisons; spore burst when hit |

  All hostiles alert others when hurt. Models and renderers are in `client/entity/`.
- `item/`: flasks, the reattachment kit, the poultice, and `HoleBrewing`. Its six brews start from Awkward:

  | Ingredient | Potion |
  |---|---|
  | Spore Sac | Poison |
  | Sludge Gland | Slowness |
  | Corrosive Gland | Harming |
  | Burrower Claw | Strength |
  | Fungal Membrane | Slow Falling |
  | Metallic Carapace | Turtle Master |
- `portal/`: door frames, cores, linking keys and the ritual tool. The two realms are the Sorcerer's World and Hell
  (`PHASE3`/`PHASE4` docs).
- `datagen/`: `ModModels` (ores use the `models/block/ore_overlay.json` parent: a vanilla stone or deepslate base plus
  a cutout overlay), `ModLoot`, `ModRecipes`, `ModDataGen` (tags), `HoleBiomeData`, `HoleMineralFeatures`.
  Fuel lives in `data/neoforge/data_maps/item/furnace_fuels.json`.

### QA

- `qa/HoleQa`: the headless server report. Checks spawn standability, street reachability, lot entry, **stair flights
  walkable** (each step needs 3 clear blocks above it), fluids, rock in the city, sewers, realms and chunk hashes.
  `qa/StructureQa` locates and inspects vanilla structures.
- `tools/qa-compare.mjs` compares chunk hashes between two reports. Use it to prove a change does not alter worlds.

## 5. The owner's rules and preferences (follow these)

1. **Quality over everything.** *Tensura Neo Otherworld* (a CurseForge pack the owner plays) is the polish bar for UI
   and menus. Use it as **reference only**: all UI must be **original and Dorohedoro-themed**, with no copied assets
   from any other mod.
2. **Never fake results.** Never claim something works until it has been tested in game. Show real screenshots.
   Don't publish broken files and don't create duplicate CurseForge projects or files.
3. **American spelling** in everything players read: practice, color, armor.
4. **Release naming** as in §2, on the BETA channel.
5. **No clutter.** Rooms and spawn areas must look deliberately arranged, not randomly filled. The owner rejected the
   first version of room furnishing ("this looks terrible") and the loose workstation row at spawn ("random shit").
6. **Every item must have a real use**: weapons, armor, potions, crafting, food or fuel. `ItemUseTooltips` lines must
   describe it accurately.
7. **Every menu tab needs a reason**, stated on the tab.
8. **Vanilla-quality art:** 16×16 items and blocks; ores look like vanilla stone with the mineral showing.
9. **Preserve vanilla progression** (strongholds, the End, Ancient Cities, trial chambers, the Nether) and **keep
   emeralds useful**.
10. **Deferred; do not implement unless asked:** Ash-Snow, Sludge-Ice, environmental poisoning, Cross-Eye camps, and
    the villager or faction overhaul. The roadmap (FTB Quests, the full magic system) is in `docs/ROADMAP.md`.
11. **Handoff rule:** when nearly out of usage, deliver an updated source ZIP and handoff. Refresh both after every
    milestone.
12. The owner tests by playing; take their screenshots seriously and fix what they point at first.

## 6. What changed in Passes 70 and 71

**Pass 70 takeover:**
- Fixed 3 compile errors.
- Fixed the "Not building!" smoke crash, which was the owner's Nov 1 crashes. A before-and-after client test proved
  it.
- Fixed barrel block entities going missing.
- Added `safeSpawn` and a QA re-center on spawn.
- Cached `OceanRegions65`; worlds are identical, 441 of 441 hashes.
- CI now runs on every push.

**Pass 71, from the owner's play-test** (commit `b54ee11` and later):
- **Stairs:** every flight had the floor slab over its first step, so players were blocked going up and down.
  `Tower.keepStairsWalkable` runs after all decoration. QA went from 14 of 14 blocked to 0 of 14.
- **Wall lamps:** the `CavernLampBlock` wall model was rotated 180° and the hitbox mirrored. Its placement fallback
  used look directions, not their opposites. All fixed.
- **Limb item icons** overflowed their slots; the GUI scale went from 1.5 to 0.95.
- **v53 worldgen:**
  - No regional escarpments: giant terraced stone pyramids came from up to 66 blocks of mountain-rim relief stepped in
    1-block terraces. Relief is now capped at 24.
  - Soil palettes are laid in patches.
  - `RoomDressing71`: one feature wall per room with a deliberate run of furniture, at most one or two table settings,
    and the rest of the floor open.
  - The spawn landing keeps only its supply barrel.
- **UI:** new HUD, menus, origin screen and XP gauge, all from generated sprites.
- **Art:** 50 items and 21 building blocks converted to 16px. The magic door and portal blocks stay at 32px on
  purpose, because conversion destroyed their thin glowing lines. Ores were rebuilt as overlays with 4 new deepslate
  variants and full loot, tags, lang and worldgen.
- **Items:**
  - Brewing for six creature parts.
  - New recipes: Antidote Poultice (it had none), Empty Smoke Flask (it had none, so the flask system was
    unreachable), tar torches, and hide to leather.
  - Cooking for severed limbs into cooked limbs (they were food with no source).
  - Tar is fuel, and items have use tooltips.
- **Mobs:** proper sounds, behaviors and the moth glow, as in the table above.
- **QA:** stair-flight check, snow-aware walkability, and much wider client coverage.

Evidence screenshots are in `docs/evidence/pass70/` and `docs/evidence/pass71/`. The running log is in
`docs/PASS70_TAKEOVER_LOG.md` and `docs/OVERNIGHT_DEBRIEF_2026-11-04.md`.

## 7. Hard-won technical lessons (avoid re-learning these)

**Rendering and UI**
- **1.21 render buffers:** `MultiBufferSource.BufferSource.getBuffer(newType)` ends the previous batch. Never hold a
  `VertexConsumer` across another `getBuffer` call; fetch it right before drawing. Doing otherwise caused the
  "Not building!" crash.
- **GUI draw order:** `blitSprite` draws immediately, while text is batched and drawn later. If you draw a panel
  sprite after a widget, it hides the widget's frame but not its label. Put all panel geometry in
  `renderBackground(...)`, which also replaces vanilla's background blur. Draw text after `super.render`.
- **Nine-slice:** the borders must leave a center. A 4px-tall sprite with a 2px border fails to load: the log shows
  "Nine-sliced texture has no vertical center slice" and the game renders magenta.
- **Glow layers:** use a full-bright layer (an `EyesLayer` with `RenderType.eyes`) with a mask texture of only the
  parts that should glow.

**Worldgen and QA**
- **Collision for walking up stairs:** mid-step, the player is half a block up with their head 2.3 blocks above the
  lower step, while still overlapping that step's column. So each step needs **three** clear blocks above it, not two.
- **QA passability:** "standable" must match the player. Thin snow layers and carpets are walkable; the old literal
  `isAir` check made snowy seeds report 0% reachability.
- **Block entities in worldgen:** `Canvas.set` registers a `DUMMY` block-entity tag for blocks that need one, the way
  vanilla does, and removes stale block entities when a container is replaced.
- **Ores** that span Y<0 need deepslate twins; `OreConfiguration` takes one target per rock type.
- **Vanilla textures:** reference them in models (`minecraft:block/stone`); never copy vanilla PNGs into the mod.
- **Server watchdog:** QA sets `max-tick-time=-1`, because structure searches can stall a tick.

**Tooling on Windows**
- Under Git Bash, Node resolves `/c/...` paths as `C:\c\...`. Pass Windows paths (`C:/...`) to Node scripts.
- `sed` misses lines in CRLF files.
- Complex patches are safer as script files than as quoted shell one-liners.
- Never run two Gradle processes in the same tree at once.

## 8. Known issues and next steps (priority order)

1. **Fixed in Pass 72 (see §10):** the monument search now takes 0.09 s instead of 708 s, and the pyramid searches
   about 3–5 s instead of about 120 s. Worlds are unchanged. **Still open, and an owner decision:** ocean monuments,
   desert pyramids and jungle pyramids **can never generate** in Hole worlds (v47+). The search was slow because it
   checked about 40,000 candidates that all fail. Making them generate is a worldgen change and needs a gated
   `world_detail_version` 54; see §10 for what that involves.
2. **CurseForge:** confirm the owner's BETA 0.2 upload went through and the gallery screenshots are in. Answer the
   modpack question (create one, or it lives on another account?).
3. **Iterate with the owner's play-test** on room furnishing, the HUD and menus, the mobs and the ores. Likely
   requests:
   - A vanilla-style repaint of the mob textures. The Cavern Burrower is the plainest model.
   - Real weapons and armor from mob materials. The owner mentioned weapons and armor as acceptable uses.
4. **Old interior passes** (Pass 24–39 furnishers in `Housing25`, `InteriorDetails24`, `ResidentialDetails26`,
   `ResidentialAtmosphere28` and others) still place their own pieces before `RoomDressing71`. If rooms still feel
   random, gate those off for v54+ and let `RoomDressing71` own interiors.
5. **Sewer QA:** 3 checks at the origin's starter crossing fail on some seeds. That area may be deliberately uncarved
   because of the Deep Dark buffer; this is not proven.
6. **Door linking, destination placement and return travel** are still being refined (see the PHASE4 docs).
7. No full survival playthrough has been done: the Ender Dragon, the Nether and natural Warden summons.

## 9. Package contents (the handoff ZIP)

- `HANDOFF.md`: this file.
- `source/`: the complete repository at the handoff commit, including the Gradle wrapper, `src/generated`, tools,
  docs and evidence. It is the same as branch `pass-70-neoforge-build`.
- `release/Dorohedoro The Hole-BETA0.2.jar`: the tested build.
- `curseforge/`: the changelog, project description and summary as written for the owner, plus `gallery/` with 19
  real screenshots.
- `owner-feedback.md`: the owner's requests from this session, in order, so the reasons behind each change are clear.

## 10. Pass 72: structure search speed (2026-11-04)

Branch `pass-70-neoforge-build`. Evidence: `docs/evidence/pass72/structure-search-seed-12345.txt`.

### What was wrong

`/locate` and explorer maps search **100 placement cells** in every direction, not 100 chunks. For the monument and
the pyramids that is about 40,000 candidate chunks across roughly ±50,000 blocks. (The QA label "within 100 chunks"
is vanilla's wording and is misleading.) Each candidate was expensive, and every one failed:

| Structure | Why every candidate fails in a Hole world | Why each failure was slow |
|---|---|---|
| Ocean monument | Vanilla requires every biome in a radius-29 cube around sea level (63) to be ocean or river. The cube reaches y = 32, below `HoleBiomeSource.UNDERGROUND_TOP` (40), where the Hole always returns cave biomes. | About 3,400 `getNoiseBiome` calls per candidate (about 5 µs each at street level) |
| Desert / jungle pyramid | Outside Dust Basin / Dead Taiga, the biome is wrong. Inside them, vanilla's `getLowestY` (four corners) must be at or above sea level, but the `hole_sewers` surface noise is a flat `y_clamped_gradient` that puts the noise surface just below sea level everywhere. | Five noise-column height evaluations per candidate |
| All three | (Same as above) | A blocking chunk read through the IO thread (`StructureCheck.tryLoadFromStorage`, about 1.4 ms) before each candidate |

### What changed (no worldgen change)

- `worldgen/StructurePrecheck72`: decides "vanilla would certainly reject this candidate" cheaply. It applies only in
  worlds using `HoleBiomeSource`.
  - **Monument:** one biome sample at the bottom layer of vanilla's own cube.
  - **Pyramids:** the surface biome (y-independent above `UNDERGROUND_TOP`) plus a check that no cave biome is valid.
    Failing that, one corner height (the first corner `getLowestY` reads) below sea level.
- `mixin/StructureMixin`: `Structure.findValidGenerationPoint` returns empty when the precheck proves it. This path
  is also used by chunk generation, so it speeds up normal world generation too, with identical results.
- `mixin/StructureCheckMixin`: skips the disk read in `StructureCheck.checkStart` for proven-absent candidates.
  Chunks already in memory keep vanilla's answer. Only `/locate` and maps use this class.
- **These are the mod's first mixins.** The config is `src/main/resources/dorohedoro.mixins.json`, enabled in
  `neoforge.mods.toml`.
- `-Ddorohedoro.structurePrecheck=false` turns the precheck off.
- `HoleBiomeSource` gained `surfaceBiome(...)` and `anyUndergroundBiome(...)`. `getNoiseBiome` is unchanged.
- **QA:** `StructureQa` now:
  - times `getNoiseBiome` (`biome_timing`);
  - runs vanilla's placement test on 441 real candidates per structure with the precheck off and then on, recording
    a `structure_precheck_matches_vanilla_*` check that fails on any difference in result or position;
  - records why candidates fail (`precheck_comparison`).

### Results, seed 12345, `QA_STRUCTURES=true bash tools/qa-world.sh 12345 6`

| Search | Before (Pass 70 run) | After |
|---|---|---|
| monument | 707,751 ms, not found | **93 ms**, not found (proved absent) |
| desert_pyramid | 119,336 ms, not found | **4,794 ms**, not found |
| jungle_pyramid | 120,605 ms, not found | **3,106 ms**, not found |
| all other structures | found as before, same positions | unchanged |

- **Equivalence:** 441 of 441 candidates per structure gave the same answer with and without the precheck (0
  mismatches). On those candidates the precheck took 2 ms where vanilla took 3,865–4,218 ms for the monument, and
  3 ms where vanilla took 873 ms for the desert pyramid.
- **Worlds unchanged:** the baseline `C:\dev\report-12345-before-cache.json` predates Pass 71's v53 changes, so it
  no longer matches any current build (0/169). The baseline was therefore regenerated from the unmodified HEAD
  `2272f9c`:

  | Comparison | City layer `chunk_hashes` | `y64_raw` | `full` |
  |---|---|---|---|
  | Pass 72 vs HEAD | 169/169 | 169/169 | 127–143 of 169 |
  | HEAD vs HEAD, two runs | 169/169 | 168/169 | 132/169 |

  The `full` and raw drift is pre-existing run-to-run nondeterminism below street level, not this change.
- **Logs and failures:** 0 ERROR lines. Seed 12345 has the same 4 failures as unmodified HEAD:
  `multiple_districts` at radius 6 and the 3 known sewer checks.
- **Seed 8675309:** only `resource_sugar_cane`, which is known and expected. 0 ERROR lines.
- `./gradlew build` is green and GitHub CI is green on `a439cb5`. `runData` was not needed, because no datagen changed.
- `./gradlew runQaClient` with the new mixins: tour complete, 51 screenshots, 0 ERROR lines, 0 exceptions.

### Open: monuments and pyramids never generate (owner decision, needs v54)

Vanilla progression loses prismarine, sponges, elder guardians and the pyramid loot in Hole worlds. To enable them:
- **Monuments:** ocean columns would need ocean biomes down to at least y ≈ 32 (sea level − 29, quart-aligned), and
  the ocean floor must not report a cave biome.
- **Pyramids:** they need a structure-height rule that reads the city surface rather than the flat noise, or their
  own placement.

Either change alters biomes or structures in new chunks, so it must sit behind `world_detail_version` 54 (or a new
biome-source flag that old saves lack, like `ocean_regions`), as §4 describes. Buried treasure (spacing 1, 100 chunks)
and warm ocean ruins were also not found near spawn on 12345; they were not investigated further.

## 11. Pass 73: monuments and pyramids generate again (v54, 2026-11-04)

The owner chose to bring them back. **New worlds only**: `world_detail_version` **54**, plus the biome-source flag
`ocean_monument_floors`, which is absent from older saves. Old worlds generate exactly as before.

- **Ocean monuments:** with the flag, `HoleBiomeSource` keeps open-sea columns' ocean biome down to y 32, the bottom
  of vanilla's radius-29 monument check, instead of cave biomes below `UNDERGROUND_TOP` (40). The monument then
  carves itself into the basin like vanilla.
- **Desert pyramids and jungle temples:** `worldgen/SurfaceStructures73` replaces vanilla's corner-height rule
  (`Structure.getLowestY`, mixin in `StructureMixin`) with the city ground. A footprint must sit inside one city
  block: no street or canal within 2 blocks, and no corner in the sea or within 12 blocks of the shore. Anything else
  reports "below sea level", so vanilla rejects it.
- **Clear lots:** `VanillaStructureLookup64` (v54) reserves accepted temple footprints as surface boxes.
  `Canvas.protectsVanillaWrite` then skips city writes above street level there, so the temple stands in a clear lot
  on city ground.
- **Precheck:** `StructurePrecheck72` skips its noise-corner shortcut in v54 worlds. The QA equivalence check is still
  441 of 441 per structure with 0 mismatches.
- **Results (seed 12345):**

  | Structure | Status | Position | Distance from spawn | Search time |
  |---|---|---|---|---|
  | Monument | **verified** (prismarine) | 6896, -1280 | 3,392 | 27 ms |
  | Desert pyramid | found | 3312, -2848 | 559 | 1 ms |
  | Jungle pyramid | found | 2288, -3856 | 1,894 | 0 ms |

  Raw output is in `docs/evidence/pass73/structures-seed-12345-v54.txt`.
- **Visual check:** `./gradlew runQaClient -Pqa_seed=12345 "-Pqa_visit=name:x:z;..."` is the new visit mode in
  `ClientQa`. All three look right: each pyramid in its own clear city lot, the monument complete underwater with
  guardians. Screenshots are in `docs/evidence/pass73/`.
- **Regression checks:**
  - Seed 12345 has the same 4 known failures (district count at radius 6, 3 sewer checks).
  - Seed 8675309 has only `resource_sugar_cane`.
  - 0 ERROR lines everywhere. `build` is green.
- **Release:** `Dorohedoro The Hole-BETA0.3.jar` (`0.3.0-beta`), because BETA 0.2 was already handed to the owner for
  upload.
- **Still not investigated:** buried treasure and warm ocean ruins near spawn.

## 12. Pass 74: curated interiors (v55, 2026-11-04)

This is the quality review (priority 2). The owner's "random stuff in rooms" came from six older furnishing passes:
`Housing25`, `ResidentialDetails26`, `ResidentialAtmosphere28`, `OccupiedInteriors35`, `RoomPurpose37` and
`LivedInRooms39`. Every home ran all six before `RoomDressing71`, stacking crafting, fletching, cartography and
smithing tables, looms, stonecutters and composters.

- **v55, new worlds only** (`Canvas.hasCuratedInteriors55`):
  - Home towers (tenements and apartments) skip all six older passes; `RoomDressing71` owns every storey.
  - Shop towers keep their shop ground floor; only the flats above are curated (`Tower.build(..., k -> k > 0)`).
  - Landmarks and clinic wards keep their own interiors (`k -> false`).
- **Fuller rooms in v55:**
  - The wall opposite the feature wall carries its own complementary run (`secondRun`): a pantry, diner booths, a
    second row of beds, crates, or sofas and shelves.
  - Kitchens get a dining table.
  - Workshops get a copper workbench, storerooms a crate stack, and bedrooms and clinics a rug (`centerpiece`).
- **Unchanged:** v53 and v54 worlds (BETA 0.2) dress exactly as before.
- **Evidence:** before and after shots are in `docs/evidence/pass74/`.
- **QA, seed 8675309:** only `resource_sugar_cane` fails; stairs 0 of 14 blocked, streets 100% reachable, lots 12 of
  12 enterable, 0 ERROR lines. The client run has 0 errors and 0 exceptions.
- **Still open from the review:** the Cavern Burrower model is plain (just a body, head and four paws) and needs a
  proper redesign with the owner's input. The HUD, menus, items, blocks and ores passed review.

## 13. Pass 75: Cavern Burrower redesign, rejected and reverted (2026-11-05)

A masked "failed sorcerer experiment" redesign (commit c8d25c5) was shown to the owner, who said it looked terrible and that they prefer the original. The original model and its 512x256 texture are restored exactly as of 337b70b, and the generator `tools/ui/gen-burrower.mjs` was removed. **Do not redesign existing mob art without first showing the owner a concept or mockup and getting approval.** The rejected attempt is still in history at c8d25c5 if it is ever wanted.

## 14. Pass 76: sewer QA failures resolved (2026-11-05)

None of the three long-standing sewer failures (seed 12345, starter crossing 78,55) was a generation bug. They were
city writes deliberately yielding to a **vanilla mineshaft** (`VanillaStructureBuffer64`), plus one QA flaw.

- **The starter cavern** lies above a mineshaft whose protected zone reaches about y -31. The city skipped its lower
  half (all 299 core floor columns) and carved the upper half. A vanilla lush cave then grew moss and short grass on
  the new floor at -31, and the old check failed on that grass because it demanded literal air.
- **The branch and cave-destination points** sit inside the same mineshaft.
- **The Deep Dark theory was wrong:** none of the points is in a Deep Dark-protected chunk.
- **QA changes in `HoleQa`:**
  - `sewerCheck` records the real block, the protection reason (Deep Dark or the named vanilla structure) and a
    column profile.
  - The chamber check accepts walkable space, so vegetation counts as open.
  - New check `sewer_starter_cavern_complete` (report key `starter_cavern_floor`) accounts for every core column of
    the guaranteed cavern as present (brick floor, sewer floor or open) or protected. It fails on anything missing.
- **Results:**

  | Seed | Present | Protected | Missing | Sewer checks |
  |---|---|---|---|---|
  | 12345 | 0 | 299 | 0 | all pass |
  | 8675309 | 214 | 85 | 0 | all pass |

  0 ERROR lines on both. The remaining failures are not sewer issues: `multiple_districts` (too strict at radius 6)
  and `resource_sugar_cane` (snowy start).
- **Still to do for priority 3:** real cave connections (do sewer cave branches open into noise caves?) and broader
  vanilla structure protection checks across more seeds.

## 15. Pass 77: full test pass and the seed-42 lot false alarm (2026-11-20)

- **Full suite run:** runData (reproduces the committed output exactly), build, server QA on seeds 12345 (with the
  structure survey), 8675309 and 42, plus the real client tour (51 screenshots, 0 errors). Every vanilla structure is
  found except warm ocean ruins and buried treasure near spawn on 12345, which were not investigated.
- **"Buried warehouse door" on seed 42 was a QA bug.** `HoleQa` expected lot floors at the height of the lot center,
  but since v25 the city grades lots to the street at the middle of the south frontage. Fixed in 9f3d9e3: lots are
  17/17 on 42, 47/47 on 12345 and 12/12 on 8675309.
- **Only known non-bugs remain:** `multiple_districts` (too strict at radius 6) and `resource_sugar_cane` (snowy
  starts).

## 16. Pass 78: FTB integration (2026-11-25)

The owner asked for, in order: FTB integration, the deferred features (Ash-Snow, Sludge-Ice, environmental poisoning,
Cross-Eye camps, villager/faction overhaul), then the roadmap phases (Phase 3 verification, Phase 4 portals). Item 10
of §5 (deferred) is lifted by that request.

- **Owner's FTB versions** come from the CurseForge instance "camTensura Neo Otherworld (1)". The owner's own pack,
  **"Official Dorohedoro Modpack"**, is the CurseForge instance folder **`das`** (105 mods, BETA 0.3 jar) and uses newer
  FTB versions without Ultimine. Both sets pass; see `docs/FTB_QUESTS_TEST_RESULTS.md`.
- **What was built** (details in `docs/FTB_QUESTS_INTEGRATION.md`):
  - A 30-quest optional book, generated by `tools/ftbquests/gen-quests.mjs`, with stable IDs prefixed `0D0E0B0E`.
  - `/dorohedoro quests install`, which only runs when FTB Quests is loaded.
  - Hidden progress advancements (`progress/HoleAdvancements`) for doors, origins, techniques, limb reattachment and
    returning from Hell.
  - `c:ores/*` tags for Ultimine.
  - Claim protection for every block the mod places (`world/BlockProtection`). It asks through a fake player in the
    target dimension for door far ends.
  - FTB Chunks minimap icon settings, off by default.
- **Door fix found by the test:** far ends failed in forests and over water. `PortalService` now does a ring search up
  to 32 blocks, clears natural cover only, and falls back to a platform.
  - **Still open for Phase 4:** players arrive facing back into the far door.
- **Test:** `bash tools/ftb-client.sh "<instance>/mods"`. The jars are copied into `runs/qaclient-ftb` and never
  committed.
- **Modpack question:** recommended yes, as the owner's existing local pack plus the book in its overrides. Not created
  on CurseForge; that is the owner's call.
- **Pack review (from the owner's ZIP):** no crash or error mentions this mod. The 2,369 errors in the pack's log all
  come from Villager Recruits' arrow cleaner meeting Sable (Create Aeronautics). `AllowArrowCleaning = false` in
  `recruits-server.toml` would stop them; that is a pack setting for the owner to decide.

## 17. Pass 78: deferred features and Phases 3 and 4 (2026-11-26)

- **Owner rules added this pass** (also in §5's spirit):
  - New things start from the vanilla texture they resemble and should look like Mojang added them. Models reference
    vanilla textures; nothing vanilla is copied into the jar.
  - The Sorcerers' World stays clean: no smog, ash, toxin, Ash-Snow, Sludge-Ice or camps there.
  - The Sorcerers' World may simply use base Minecraft generation, as long as it matches the integration brief.
- **Deferred features built** (full notes in `docs/PASS78_DEFERRED_FEATURES.md`), worldgen behind
  `world_detail_version` 56:
  - Ash-Snow and Sludge-Ice: vanilla snow and ice, tinted by `client/HazardColors`. The ash snowball is the vanilla
    snowball, tinted.
  - Hole Toxin exposure and effect, Overworld only.
  - Cross-Eye camps and the Cross-Eyes. Members wear eight vanilla default skins (all but Steve). Over them, an
    overlay adds the canon red cross tattooed through each eye, plus a scarf, an armband and a back cross.
  - Faction standing (residents, Cross-Eyes) with villager price shifts and Hole trades.
- **Phase 4:**
  - Smoke Door: sorcerers of rank 5 or higher press V. Costs 120 smoke, lasts 90 seconds, then a 60-second cooldown.
    Works between the Hole and the Sorcerers' World only.
  - The Door Linking Key links two hand-built doors.
  - A built door whose far end was destroyed opens a new one.
  - Players now arrive facing away from the far door (the item still open in §16 is fixed).
  - **En Family Door: not started.**
- **Height bug fixed:** `Level.getHeight` reports the world bottom for unloaded chunks. That was the real cause of the
  door far-end failures in §16. Use `PortalService.surfaceY`, which loads the chunk.
- **Real-client tests** (`./gradlew runQaClient -Pqa_mode=<mode>`; delete `runs/qaclient/saves/clientqa-8675309`
  first):
  - `hazards`
  - `crosseyes`: 12 of 12
  - `doors`: 8 of 8
  - `realms`: Hell passes. The Sorcerers' World Hydra Forest check fails because the realm's v1 surface rule places no
    soil (bare stone), so trees cannot grow.
- **Sorcerers' World:** `sorcerers-world/towns` is merged.
  - New worlds use vanilla Overworld terrain and biomes through `SorcererVanillaBiomeSource`, with no rain
    (`SorcererWeatherMixin`) and no vanilla villages or outposts (`SorcererStructureFilterMixin`).
  - Settlements are the `sorcerer_settlement` structure: 16 building types, including the community-built Exchange.
  - Old saves keep v1.
  - Full details: `docs/sorcerers-world/CLAUDE_HANDOFF.md`. Settlement QA: `bash tools/qa-sorcerers.sh <seed>`.

## 18. The Hole Militia, first step (2026-11-26)

- **What exists:** `entity/MilitiaMemberEntity` (`dorohedoro:militia_member`), drawn by `client/entity/MilitiaRenderer`
  on the vanilla player model with wide arms.
  - Five ranks: volunteer, hunter, Old Guard, reformist, captain. Each has three faces, synced as `Rank`/`Face` and
    saved under those NBT keys.
  - Skins are an original design in vanilla-style ramps, made by `node tools/ui/gen-militia.mjs` into
    `textures/entity/militia/<rank>_<face>.png`. Every rank wears a mask or respirator; the owner asked for the
    captain's.
  - The owner approved the look on 2026-11-26. Evidence: `docs/evidence/militia/`.
  - **Superseded 2026-12-03:** at the owner's word ("make the hole militia look exactly like they do in that pic", the
    manga's Militia panel on the wiki) the mobs wear the panel's suits on their own model, `MilitiaModel` (128x64,
    `tools/art/author_militia.py`), and carry the Militia Spear. The wearables (masks, coats, trousers, now "Suit
    Helmet", "Suit", "Militia Suit Trousers") are the same suits (`MilitiaWearables`); `gen-militia.mjs` draws only
    the Cross-Eyes jacket, and its old Militia art goes to a preview folder only. The shots in
    `docs/evidence/militia/qa-militia-{a,b}-*.png`, `-close` and `-spear-held` are of the suits; the spear's guard,
    stab and draw are in `docs/evidence/militia/spear/` (`-Pqa_mode=spear`), the wearables in
    `docs/evidence/militia/wearables/`. See the rebuild plan's 2026-12-03 (later) entry.
- **Behaviour:**
  - They patrol, open doors, defend each other and fight monsters.
  - Only the Old Guard attacks Cross-Eyes on sight.
  - Players are targets only after striking first.
  - They never despawn.
- **Test:** `./gradlew runQaClient -Pqa_mode=militia`, run muted, with `runs/qaclient/saves/*` cleared first. It takes
  front, back and above shots of all five ranks in two face sets.
- **Next, per the militia master prompt:**
  - historical records and the ruined headquarters;
  - recruitment;
  - FTB quest chapters through `tools/ftbquests/gen-quests.mjs`.

## 19. Militia world state, patrols, posts, trade and standing (2026-11-26)

Owner decisions this pass:
- Militia spawn naturally in the Hole. To stay close to canon (the militia is gone when the story starts), stage 0
  patrols are only one or two volunteers or hunters, the old militia's remnants.
- The militia get a real base.
- Killing one drops loot.
- Trading raises reputation.
- Siding with the Cross-Eyes costs militia reputation, and the other way round.

**World state** (`militia/MilitiaState`, saved as `data/dorohedoro_militia.dat` in the Hole's folder):
- Stage 0 to 4: Scattered, Regrouping, Organised, Restored, Mobilised.
- Civilian Support, Military Strength and Extremist Influence, 0 to 100. New worlds start at 10, 10 and 5.
- A patrol switch, on by default.

**Commands** (operators):
- `/dorohedoro militia` shows the state.
- `/dorohedoro militia stage|support|strength|extremism <n>` sets one value.
- `/dorohedoro militia spawning true|false` turns natural patrols on or off.
- `/dorohedoro militia patrol` calls a patrol near you now.

**Patrols** (`militia/MilitiaSpawner`). Every 30 seconds, each player in the Hole may meet one:
- Where: 32 to 56 blocks away, never within 24 blocks of a player, on a Hole surface district with a solid floor.
  Never in the undercity, the Sorcerers' World or Hell.
- How often: a 0.06 + 0.05 × stage + support/400 chance each time.
- Cap: no new patrol once 2 + 2 × stage members are within 128 blocks.
- Size by stage: 1–2, 2, 2–3, 3–4 or 3–5 members, plus one at strength 60 or more.
- Who: volunteers and hunters always. From stage 1, reformists (weighted by support) and the Old Guard (weighted by
  extremism). From stage 2, captains lead some patrols.
- Squads follow a leader, who waits for stragglers. If the leader dies, another member takes over.
- Patrol members despawn when no player is near; egg, command and garrison members stay.
- Respects `doMobSpawning`.

**Militia posts** (`worldgen/city/MilitiaPost57`). This raises `world_detail_version` to 57 in the preset and the
`CitySettings` bounds, so old saves keep v56.
- Placement: one in 10 vacant or rubble lots of at least 17×17, in residential, market, industrial, waterfront or
  outskirts districts.
  - At least 96 blocks from spawn.
  - Never on a Cross-Eye camp lot.
  - Never on a lot a diagonal boulevard crosses: those lots are left vacant for the road, which is painted after the
    lots and cut the first posts in half.
- Layout: a walled yard (masonry posts, galvanised plating, iron bars, lanterns) with a gate under yellow banners and a
  "HOLE MILITIA" sign.
  - Barracks: four bunks, a footlocker and a lantern.
  - Quartermaster's stall: counter, supply barrels, fletching and smithing tables.
  - Watchtower with ladder and railed platform.
  - Flagpole and two straw dummies.
- Loot: `chests/militia_post`.
- Garrison: the `camp_marker` block gained a `militia` property (false by default, so existing camp markers are
  unchanged). With it set, the marker brings a garrison of 3–4, led by a captain and tied to the post, the first time a
  player comes within 32 blocks.

**Standing:** `FactionStanding` now has a third faction, `militia`.
- Saved as `militia` and `militia_trades_today`. Old saves load at 0. The sync payload is now `faction_2`.
- The Status tab shows a Militia row.
- **Opposed gains:** `gainMilitia` and `gainCrossEyes` lower the other faction by the amount gained.
  - Tribute and trade with the Cross-Eyes use `gainCrossEyes`. Trading with them now also earns +1, sharing the
    4-a-day tribute cap.
  - Trading with the militia uses `gainMilitia`: +2 a trade, 5 standing trades a day.
- **Kills:**
  - Killing Cross-Eyes: militia +4.
  - Killing militia: militia −20, residents −10, Cross-Eyes +4, and the world's support and strength −1 each.
  - Each hit on militia: −5, at most once every 2 seconds.
- **Hostility and trade:** militia attack players at militia standing −40 or below, or residents −80 or below. They
  refuse to trade below −20.

**Trade** (`entity/MilitiaTrades`), restocking daily:
- The militia buy bread, iron, leather and scrap for emeralds.
- They sell arrows and shields.
- At standing 20: salve, poultice and crossbow.
- At standing 60: iron helmet and chestplate.

**Drops** when a player kills one:
- From the loot table: bread, plus iron nuggets or scrap, with looting.
- By rank: volunteers torches, hunters arrows and leather, the Old Guard chain, reformists a salve, captains 2–4
  emeralds.
- Weapons drop 8.5% of the time, and each kill gives 5 XP.

**Tests:**
- Headless `HoleQa` → `MilitiaQa`: 24 checks, all passing on seed 12345. They cover:
  - state round-trip;
  - patrols at every stage, only on Hole streets, sizes, ranks, leaders, despawn, none in other realms;
  - the nearest post (475 blocks from spawn): marker, beds, ladders, banners, dummies, loot containers;
  - opposed gains both ways, the trade cap, hostility, kill drops and the kill standing.
- Client runs, all muted:
  - `-Pqa_mode=patrol`: a 4-member patrol walked 14.7 blocks together.
  - `-Pqa_mode=militiapost`: a post 157 blocks from spawn, a garrison of 4 with a captain, trade opens at neutral.
  - `-Pqa_mode=crosseyes`: 11 of 12. `cleric_has_hole_trades` failed. That check picks 2 of the cleric's 3 starting
    trades at random, so it fails about a third of the time, and nothing in this pass touches villager trades.
- Evidence: `docs/evidence/militia/qa-patrol-*.png` and `qa-militia-post-*.png`.

## 20. Next: wearable faction drops and a militia headquarters (planned 2026-11-26, not started)

Owner request: militia and Cross-Eyes should drop masks, clothes matching what they wear, and weapons. The militia base
should look like a headquarters, not four walls. Paused at 95% plan usage, after BETA 0.5 was packaged. No code exists
yet.

**Wearables.** New art needs owner approval: show client screenshots before committing.
- One `ArmorMaterial` per look, with textures at `textures/models/armor/<name>_layer_1.png` (64×32).
  - The top half of a 64×64 player skin uses the same UV layout as armour layer 1. Generate the armour textures in
    `tools/ui/gen-militia.mjs` from the same drawing code as the skins:
    - head region: mask or headgear pixels only, the rest transparent;
    - body and arms: coat, with the skin's overlay merged in.
  - Militia materials: volunteer, hunter, old_guard, reformist and captain.
  - Shared militia trousers in `militia_layer_2`.
  - `cross_eyes`: the scarf on the head; the jacket with the red armband and back cross. Base these on
    `tools/ui/gen-cross-eyes.mjs`.
- Items: a mask or headgear (helmet) and a coat (chestplate) per rank, militia trousers, and a Cross-Eyes scarf and
  jacket. That's 13 items, each with a 16×16 icon drawn from the same palettes.
  - Leather-tier stats: helmet 1, chest 3, legs 2. Repair with leather.
- Drops, on a player kill only, in `dropCustomDeathLoot`: headgear about 15%, coat 10%, trousers 8%.
  - Raise the mainhand weapon drop to about 25% for both factions (`MilitiaMemberEntity.equip`,
    `CrossEyesEntity.populateDefaultEquipmentSlots`).
  - Mobs don't need to wear these: `MilitiaRenderer` has no armour layer, and the skins already show the gear.
- Optional lore hook: `hazard/ToxinExposure` already counts any helmet against Ash-Snow. Respirators could also cut
  rain toxin for sorcerers.

**Headquarters.** Rework `worldgen/city/MilitiaPost57.paint`. Posts are v57-only and nothing has shipped with v57 worlds
yet except BETA 0.5, so check whether anyone has played a v57 world before changing it in place. If they have, gate
the new layout behind v58.
- Lot minimum: 19 wide by 21 deep.
- Main building: 15×9, centred against the north wall, three floors.
  - Floor levels: ground floor at STREET_Y, first floor at GROUND_Y+4, second floor at GROUND_Y+8, roof at GROUND_Y+12
    with a parapet.
  - Facade: masonry pilasters, string courses, barred ground-floor windows, a door canopy, a
    "HOLE MILITIA HEADQUARTERS" sign, and yellow wall banners on the upper floors.
- Ground floor:
  - central hall with a straight stair (5 steps at x=cx+2, rising north, with a hole in the floor above);
  - west armoury (barrels with loot, smithing table, grindstone, anvil);
  - east mess (tables, stools, smoker).
- First floor: barracks with 6 bunks. Stair to the second floor: 4 steps at x=cx-2.
- Second floor: command room (cartography table, lectern, banners) and the captain's quarters.
- Roof: flagpole, and an antenna made of a lightning rod and iron bars.
- Courtyard: the gate, watchtowers at both south corners, the quartermaster's stall, dummies and sandbag barricades.
  The garrison marker goes in the middle of the courtyard.
- Update the `militia_post_is_built` counts in `MilitiaQa` and the camera positions in
  `MilitiaClientQa.militiaPost`.

**Owner additions (2026-11-26, later):**
- **Bigger garrisons at headquarters:** more than 4. Suggest 6–8 for the militia HQ, led by a captain, with an Old
  Guard or reformist per floor. The spawn count is in `world/CampMarkerBlock.tick` (`3 + nextInt(2)`); split it by
  marker kind. **Patrols stay as they are** (up to 4–5 by stage).
- **The same treatment for the Cross-Eyes:** replace the small camp (`worldgen/city/CrossEyeCamp56`) with a gang
  headquarters.
  - Garrison of 6–8 gang members.
  - Wearable drops: the scarf and jacket above.
  - Their camps are v56 and BETA 0.4/0.5 worlds may already contain them, so gate the new HQ behind a new detail
    version (v58) and keep `CrossEyeCamp56` for older worlds.
  - Suggested look: a fortified, half-ruined warehouse taken over by the gang. Rusted sheet and patchwork walls, red
    plus-shaped crosses painted on the facade, and a fire-lit ground-floor hall with a loot store. Add a lookout roof
    with barrels, bunks of bedrolls, and a tribute room where their trader stands.

**Done (2026-11-27):** all of section 20 is built and tested.
- Militia HQ: `MilitiaPost57`, v57, garrison 6–8.
- Cross-Eyes HQ: `CrossEyeHideout58`, v58, garrison 6–8.
- Clothing drops: `registry/ModWearables`, art approved by the owner; look-check with `-Pqa_mode=wearables`.
- Shipped in the rebuilt BETA 0.5 jar (commit 23f863c).

## 21. The militia's own content: orders, records, the ruined headquarters, recruitment (2026-12-04)

Owner request: quests that raise the restoration stage through play (until now only `/dorohedoro militia stage` did),
historical records, a ruined original headquarters, and recruitment. All four are built and tested in the real
client.

**Orders** (`militia/MilitiaOrders`). Each stage has three orders, shared by the whole world. Every player's deeds
count toward them. When all three are done, the stage goes up by one: +5 support, +5 strength, a broadcast and a bell.

| Stage | Orders |
| --- | --- |
| 0 Scattered | File the Charter (1); kill 5 Cross-Eyes; recruit 2 residents |
| 1 Regrouping | Hand over 32 iron or scrap metal; kill 20 monsters in the Hole; recruit 4 |
| 2 Organised | File 5 records; hand over 48 food; kill 15 Cross-Eyes |
| 3 Restored | Recruit 6; hand over 8 weapons; file all 8 records |

- **Effect on the measures:**
  - Cross-Eyes kill: strength +1, extremism +1.
  - Recruit: strength +3, support +1.
  - Supplies: +1 strength per 4.
  - Monsters: +1 support per 2.
  - Food: +1 support per 6.
  - Arms: +1 strength each.
  - New record: +2 support.
- **Taking part:**
  - Contributing needs militia standing of at least -20.
  - Handing over: sneak and right-click any militia member while holding the goods. Iron or scrap counts as supplies.
    A spear, sword or axe counts as arms. Food worth at least 2 hunger counts as food. Each record can be filed once.
  - Sneak-click with an empty hand, and the member reads out the orders.
  - The Factions tab shows the three orders under the measure gauges.
- **Saving and sync:** progress is saved in `MilitiaState` as `orders` (int[3], reset on every stage change) and
  `records` (a bitmask). The CHARTER and RECORDS orders are read from the bitmask. The client sync payload went to
  channel `faction_4`.
- **Commands:** `/dorohedoro militia orders` and `/dorohedoro militia record <n>` (gives a record).

**Recruitment** (`Militia.recruitInteract`, `Militia.recruit`).
- Sneak and right-click an adult villager while holding a militia spear.
- Needs standing of at least +20 with the militia.
- The villager must have no trade (NONE) or be a nitwit.
- The villager becomes a VOLUNTEER militia member: persistent, with its home set where it stood. Its POIs are
  released.
- Captains now sell the militia spear to players who are Liked (5 emeralds).
- Captains also sell a copy of the Charter to anyone they trade with (3 emeralds). A world made before 0.7 has no
  ruin, and the first order needs the Charter. Guard posts can likewise hold any of the eight records, so such a
  world can still find them all.
- Refusals have their own chat lines: stranger, employed, child.

**Records** (`militia/MilitiaRecords`, `item/MilitiaRecordItem`, `client/MilitiaRecordReader`).
- Eight documents, each a `militia_record` item with `custom_data {militia_record:n}`. Using one opens the vanilla
  book screen, with the text from the lang file.
- [CANON] background with [AU] wording; see the class javadoc.
- Where they are found:
  - the ruin's records room: 1 and 2;
  - its armoury: 3;
  - its filing barrels: 4 or 6;
  - its captain's office: 8;
  - the Neighborhood Council's records room: 7;
  - the Torture Square's chest: 5;
  - guard posts: a 35% chance of one record from 1 to 8;
  - captains: a copy of the Charter, for 3 emeralds.
- Icon: `tools/art/author_records.py`.

**The ruined headquarters** (`worldgen/hole/HoleMilitiaRuin`, LotType `MILITIA_RUIN`, world_detail_version 60).
- **Placement:** one per city, beside the Torture Square (`Superblock.beside`, which generalises the old `council()`
  placement). Older worlds keep their version.
- **The yard:**
  - a broken wall and the gate's pikes, the left with its skull, the right fallen;
  - the 自警団 本部 sign;
  - a cold drum fire and a toppled dummy.
- **The building (23×23):** three storeys. The back right corner has collapsed, and the upper storey has burned out
  over the right and back.
- **Wall look:** concrete, with soot running one to three blocks down from the broken tops and brick quoins. A window
  with no lintel left breaks open to the top. The first wall rule scattered three materials at random; the screenshots
  showed it as a checkerboard, so it was redone.
- **Ground floor:** hall (empty lectern, founding board); records room; armoury; assembly room; cells.
- **First floor:** captain's office (reached by ladder) and the barracks with numbered lockers.
- **Top:** a lookout with the militia bell.
- **Loot:** four chests, from the tables `militia_ruin_records`, `_armoury`, `_filing` and `_office`.
- **Probe:** `ruin`.

**QA.**
- `-Pqa_mode=restoration` (`client/qa/RestorationClientQa`) drives a survival player from stage 0 to stage 4 through
  real client clicks, then buys the Charter through the trade screen: **20 of 20 PASS**. Evidence: `docs/evidence/militia/restoration/`.
- `-Pqa_mode=hole:MILITIA_RUIN` tours three ruins (residential, industrial, waterfront). For each one, 10 walk legs, 4
  of 4 chests, the records and 3 of 3 skulls all PASS. Evidence: `docs/evidence/hole/militia_ruin/`.
- The tour no longer re-runs a lot's checks on the retaken first shot. The ruin's check unpacks the chest loot, so a
  second pass read 0.

**Compatibility fix (2026-12-05, BETA 0.7.1).** In the owner's `das` modpack, walking through a Sorcerers' World Door crashed
the server: Alex's Caves 2.0.4 hooks every vanilla multi-noise biome source and returns null outside the real
Overworld, and `SorcererVanillaBiomeSource` wraps one. It now falls back to the vanilla parameter lookup on null. To
reproduce, put `alexscaves` and `citadel` jars in `runs/qaclient/mods` and run `-Pqa_mode=realmdoors`.
