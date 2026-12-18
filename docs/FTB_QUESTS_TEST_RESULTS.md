# FTB integration: test results

All runs used the real client (`./gradlew runQaClientFtb` through `tools/ftb-client.sh`) on a fresh world, seed 8675309.
FTB's own jars came from the owner's CurseForge instances. Evidence is in `docs/evidence/pass78/`, with the full
console output of each run in `ftb-run-*.txt`.

## Run A: the owner's listed versions (2026-11-25)

FTB Library 2101.1.33, Teams 2101.1.10, Quests 2101.1.27, Chunks 2101.1.20, Ultimine 2101.1.15, XMod Compat 21.1.9,
Essentials 2101.1.10, Filter System 21.1.4, PlayerNBT Quests 1.0.1.1, Architectury 13.0.8.

| Check | Result |
|---|---|
| All 10 mods load with the mod | PASS |
| `/dorohedoro quests install` writes all 7 book files | PASS |
| Book opens in FTB's own screen (`ftbquests open_book`) | PASS |
| Ultimine, creative: 18-block zinc vein, stone over deepslate, mined in one go | PASS (0 of 18 left) |
| Ultimine, control: same vein without the key mines 1 block | PASS (17 of 18 left) |
| Ultimine, survival: 3-block mixed column started on deepslate | PASS (0 of 3 left, 3 raw zinc dropped) |
| A rival team's claim blocks the mod's own block placement | PASS |
| The same check outside any claim allows placement | PASS |
| A player's explosion (Destruction magic path) breaks nothing in the claim | PASS (9 of 9 survived) |
| A door's far end is refused inside a rival claim in the Sorcerers' World | PASS |
| A door's far end opens inside the player's own team's claim | PASS |
| Travel through the door to the Sorcerers' World, then back | PASS |
| Quests completed from ordinary play | PASS: 10 of 10 expected (see below) |
| Quests that should not complete (Hydra Forest, Safe Return) | PASS: not completed |
| `/ERROR]` lines in the log | 0 |

## Run B: the Official Dorohedoro Modpack's versions (2026-11-25)

FTB Library 2101.1.40, Teams 2101.1.12, Quests 2101.1.39, Chunks 2101.1.24, Architectury 13.0.12. The pack does not
include Ultimine, XMod Compat, Essentials, Filter System or PlayerNBT Quests, so the Ultimine checks were skipped.

Every other check in the table above: **PASS**. 0 errors, 0 exceptions. A position trace confirmed the player stays
where they land at the far end.

## Quest completion

Completion was read from FTB's own saved team progress (`<world>/ftbquests/<team>.snbt`) after the game closed, by
`tools/ftbquests/check-progress.mjs`.

- Origin choice, "Scrap Is Currency" and "Salt and Sulfur" completed from items and the origin advancement.
- The whole "Doors Between Worlds" chapter up to "The Sorcerers' World" completed. The door was deliberately opened and
  used before the earlier door quests were done, and those two quests completed by themselves once their prerequisites
  were finished. That shows credit for organic play under FTB's flexible progression.

## Run C: the book at 85 quests (2026-12-18)

The owner's listed versions (FTB Quests 2101.1.27), `bash tools/ftb-client.sh`. Every CLIENTQA check passes, and
27 of 27 progress expectations.
- **The book:** all 11 chapter files install.
- **Item quests:** Scrap Wood, Ash-Snow, a numbered Militia Record (5:40, 5:46, 6:50), Scrap Rat Fur and Bitumen (8:70,
  8:75), and Limestone (10:94) complete from the inventory.
- **Structure and biome tasks:** the player stands inside a sorcerers' town (17 pieces; on the roads piece), inside the
  Store (one piece) and on the Hell Wastes. The test checks each spot the way FTB does
  (`getStructureWithPieceAt`, the biome at the player's feet).
  - The town quest (7:60) completes.
  - The Hell quests (4:33, 7:63, 7:66) have their tasks done and wait for the Devil Gate quests the test never does,
    as flexible mode intends. `check-progress.mjs` checks them by task (`c:q:t`).
- **Quests that must stay open** (En's Mansion, Sewer Sealant, Lime Powder) stay open.
- **Log:** the 18 errors are all FTB Chunks "missing entity icon settings" for mobs added since the icon pass. The 2
  exceptions are JEI mixin warnings with JEI absent.

The militia markers: `./gradlew runQaClient -Pqa_mode=restoration`, 21 of 21, including `quest_markers_earned`
(all eight markers by stage 4).

## Run D: the book at 106 quests (2026-12-18)

Same versions and script as Run C, with three new chapters. Every CLIENTQA check passes, and 35 of 35 progress
expectations.
- **Frontier:** the test stands the player on the Hole Snowfields (`frontier_on_hole_snowfields`), and the task
  (12:110) is done.
  - On seed 8675309, the nearest Snowfields column is the spawn town itself (4596, 818). FTB Chunks' minimap shows the
    new "Hole Snowfields" name there.
- **Glands and Claws:** Leech Mucus and Sludge Glands complete their tasks (13:120, 13:122). Leech Suckers, never held,
  do not (13:121).
- **Hole Brews:** an Awkward Potion completes its task (14:130). The Strength, Slowness and Splash Harming tasks
  (14:131, 14:132, 14:137) stay at zero. All three are potions too, so this shows the `potion_contents` match works.
- **Log:** the same 18 FTB Chunks icon lines and 2 JEI mixin warnings as Run C, and nothing else.

## Run E: the book at 150 quests (2026-12-18)

Same versions and script, with the uniform quests and three more chapters. Every CLIENTQA check passes, and 41 of 41
progress expectations.
- **Across the Sorcerers' World:** the test stands the player on vanilla Plains in the Sorcerers' World
  (`sorcerers_world_on_plains`). Its prerequisite, the Sorcerers' World, is done, so the quest completes (16:160).
- **Item tasks:** a Volunteer's Suit Helmet, Fujita's Tengu Mask and a Pipe Wrench complete their tasks (6:140, 15:150,
  17:197). The Volunteer's Suit and Ebisu's mask, never held, do not.
- **Chapters 14 to 17 open and draw:** the test opens each with `/ftbquests open_book <chapter id>` and takes a picture.
  - Each potion quest shows its own potion's color.
  - The masks and uniforms show their own art.
  - Across the Sorcerers' World drew twelve lines fanned from one quest, some behind other quests. Its layout was
    reworked afterwards, along with the crossing lines in Masks.
- **Log:** the same 18 FTB Chunks icon lines and 2 JEI mixin warnings, and nothing else.

## Run F: the book at 162 quests (2026-12-18)

Run E plus Landmarks of the Hole, the reworked Sorcerers' World and Masks layouts, and `LandmarkVisits`. Every
CLIENTQA check passes, and 43 of 43 progress expectations.
- **Landmark markers:** the test stands the player on Hungry Bug's lot, on the plaza at the world's middle (0, 82, -25).
  - The hidden marker `landmarks/hungry_bug` is granted (`landmark_hungry_bug_marker`).
  - The quest (18:200) completes through FTB's advancement task.
  - The Central Hospital, never visited, stays at zero (18:201).
- **Layouts:** Across the Sorcerers' World now draws three short chains, and Masks has no crossing lines. The Landmarks
  chapter's lines crossed, so its layout was reworked afterwards.
- **Log:** the same 18 FTB Chunks icon lines and 2 JEI mixin warnings, and nothing else.

## Problems found and fixed during testing

- **Door far ends often had nowhere to go:** "No safe unoccupied location found" in forests and over water. Fixed in
  `PortalService` (ring search, natural cover cleared, fallback platform).
- **Claims in another dimension were ignored:** claim mods judge by the dimension the player stands in. Fixed in
  `BlockProtection` by asking through a fake player with the same identity standing in the target dimension.
- **8 FTB Chunks errors about missing minimap icon settings** for the mod's mobs. Fixed with icon settings that are off
  by default.

## Known limits

- Kill tasks only count kills made while the book is loaded (FTB has no kill history). Two quests use one.
- Biome and structure tasks only count while the player stands there. Places visited before the book was installed
  count once the player goes back.
- Reward claiming and team sharing are FTB's own features and were not exercised beyond completion: the test is
  singleplayer.
- Survival Ultimine skips blocks harder than the first one mined. Starting on a stone ore leaves the deepslate part of
  a mixed vein, exactly as with vanilla ores.
