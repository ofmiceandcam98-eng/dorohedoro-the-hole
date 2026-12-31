# FTB integration

Added in Pass 78 (2026-11-25). The mod runs with or without any FTB mod installed; nothing here is required.

## Supported versions (tested in the real client)

| Mod | Owner's listed versions | Official Dorohedoro Modpack ("das" instance) |
|---|---|---|
| FTB Library | 2101.1.33 | 2101.1.40 |
| FTB Teams | 2101.1.10 | 2101.1.12 |
| FTB Quests | 2101.1.27 | 2101.1.39 |
| FTB Chunks | 2101.1.20 | 2101.1.24 |
| FTB Ultimine | 2101.1.15 | not in the pack |
| FTB XMod Compat | 21.1.9 | not in the pack |
| FTB Essentials | 2101.1.10 | not in the pack |
| FTB Filter System | 21.1.4 | not in the pack |
| PlayerNBT Quests | 1.0.1.1 | not in the pack |
| Architectury | 13.0.8 | 13.0.12 |

Results are in `docs/FTB_QUESTS_TEST_RESULTS.md`. Run the test with `bash tools/ftb-client.sh <folder with the jars>`
(a CurseForge instance's `mods` folder works). FTB jars are copied into `runs/` only and are never committed.

## What the integration does

### FTB Quests: the optional Dorohedoro quest book

- **215 quests in 19 chapters** under one chapter group, "Dorohedoro: The Hole" (the plan was 150 to 200):
  - Welcome to the Hole (9): includes Emeralds (the Hole has emerald ore everywhere, not just in mountains) and
    Bottled Smoke, the Empty Smoke Flask a sorcerer fills with their own smoke for anyone to use once
    (`item/EmptySmokeFlaskItem`)
  - Under the Streets (20): the Undercity and its creatures, medicine, the silverfish in the Hole's infested stone, the
    slimes that come up from below y 40, and the monster rooms in its stone. Also the vanilla cave biomes the city's
    underground keeps where the rock runs damp, dry or deep (`worldgen/HoleBiomeSource`): the Lush Caves, the
    Dripstone Caves and the Deep Dark. There is an axolotl to catch, a sculk sensor to sneak past and a catalyst to
    feed, and the Sorcerers' World has these caves too. Then the amethyst geodes in the Hole's stone, a spyglass from
    them, and a parrot to spot
  - Doors Between Worlds (8)
  - Hell (7)
  - Hard Living (10): scrap wood, scavenged weapons, gyoza, bandages, Ash-Snow and Hole Toxin, the respirator, the
    rain cloak, and Sludge-Ice, which only Silk Touch lifts
  - The Old Militia (12): militia records, the spear, the suit, the Cross-Eyes, and the volunteer's and captain's
    uniforms that captains sell as the militia comes to like and trust you. Also the hunter's, Old Guard and
    reformist's uniforms, which each rank sells for itself (`entity/MilitiaTrades`)
  - Towns and Landmarks (10): a sorcerers' town, trading, En's Mansion, the Hell Wastes, Soul Flats and Caverns, the
    Store, Hell's Prison, the Devils' Hall, and a lake of Blood
  - Creature Parts (8): Scrap Rats, Rust Eaters, Sludge Crawlers, Cavern Burrowers, Spore Crawlers, Oil Shale, Sewer
    Sealant and Galvanized Plating
  - Restoring the Militia (8): hear the orders, file a record, help with an order, recruit, and the four restoration
    stages
  - Sewer Craft (8): Roach Chitin and Chitin-Reinforced Plating, Moth Silk and the Cavern Glow Tonic, Limestone, Lime
    Powder and Sewer Brickwork, and Industrial Gunpowder
  - Districts of the Hole (7): the Tenements, Market Quarter, Foundries, Canalside, Burial Ground, Hole Wastes and
    Outskirts
  - The Frontier (6): the Hole's climate provinces outside the city core (Snowfields, Dead Taiga, Dust Basin, Iron
    Badlands, Mountain Rim) and the rare Frozen Foundries
  - Glands and Claws (7): Leech Mucus and Suckers, Sludge and Corrosive Glands, Burrower Claws, Spore Sacs and Roach
    Antennae, each with what it makes
  - Hole Brews (12): the Awkward Potion, then the six vanilla potions the creature parts brew, a splash potion,
    longer and stronger brews from redstone and from the glowstone witches drop, and Weakness, with the zombie villager
    cure (the Hole's monster table includes zombie villagers, `datagen/HoleBiomeData`)
  - Masks (10, all optional): En's goons, the masks En's family drop (Fujita, Ebisu, Turkey, Shin, Noi, En), and the
    Devils' spare masks in the Devils' Hall chests (Beelzebub, Moroku, Duston)
  - Across the Sorcerers' World (15): vanilla surface biomes, which only the Sorcerers' World has: Plains, Forest,
    Taiga, Snowy Plains, Desert, Savanna, Jungle, Swamp, Badlands, Cherry Grove, Jagged Peaks, and the rare Mushroom
    Fields. Most reward saplings for the treeless Hole. Then powder snow and a meadow jukebox in the mountains, and an
    armadillo's scute
  - Getting By (24): vanilla milestones, each with where the Hole or the Sorcerers' World supplies it: a bed, stone
    and iron tools, armor, a shield, lava, diamonds, obsidian, enchanting, a bow and a crossbow, ender pearls, fishing,
    planting, breeding, taming, honey and moving bees, a tadpole and a trident. Also the Pipe Wrench
  - Landmarks of the Hole (12): Hungry Bug, the Central Hospital, the Central Department Store, the Neighborhood
    Council, Kasukabe's manor, a Lake of Refuse, the Torture Square, the militia's ruin, a guard post, a militia post, a
    Cross-Eye camp, and the Migimaru-Hole gate. These are lots of the city plan, not structures, so FTB's structure
    task cannot see them; hidden markers stand in
  - Old Ruins (22): vanilla structures, each with where it generates, then what they give. That means a Trial Key and
    a vault, the Breeze, its rods and a wind-charge jump, pottery sherds and a decorated pot, an armor trim, a mansion's
    totem and allay, a monument's sponge, and an ancient city's echo shard. In the Hole: mineshafts and trial chambers
    under most districts, desert pyramids in the Dust Basin, jungle temples, trail ruins and woodland mansions in the
    Dead Taiga, igloos in the Snowfields, witch huts along the Canalside (the `has_structure` tags in
    `datagen/ModDataGen`), ancient cities in its Deep Dark, and ocean monuments in its rare open sea, which uses vanilla
    ocean biomes (`worldgen/city/OceanRegions65`). The Sorcerers' World has all of them. Villages and
    pillager outposts are refused in the Sorcerers' World and in Hole worlds from world detail version 59, so the book
    leaves them out
- **A guide only.** No quest gates a recipe, block, dimension, door, trade or ability. Thirty-nine quests are marked
  optional:
  - "First Technique" (sorcerers) and "Back in One Piece" (limb reattachment);
  - the two Cross-Eyes quests and the whole Masks chapter;
  - the rare Frozen Foundries, the Mushroom Fields, the Deep Dark and sneaking past its sculk;
  - the Splash Harming potion;
  - the woodland mansion, ocean monument and ancient city, and what each gives (totem, allay, sponge, echo shard);
  - the wind-charge jump and the decorated pot;
  - powder snow and the meadow jukebox;
  - the parrot, the sculk catalyst, the zombie villager cure, moving bees and the trident;
  - the Monster Room's name tag;
  - the hunter's, Old Guard and reformist's suits.
- **Source:** `tools/ftbquests/gen-quests.mjs` generates the SNBT into
  `src/main/resources/dorohedoro_compat/ftbquests/quests/`. Edit the script and run `node tools/ftbquests/gen-quests.mjs`;
  never hand-edit the SNBT.
- **Stable IDs:** every object ID starts with `0D0E0B0E`, then two hex digits each for chapter and quest, then the
  kind. Never renumber a quest that has shipped, or players lose progress.
  - Chapter and quest numbers therefore run from 1 to 255. Each quest number is used once in the whole book.
  - A quest has at most 16 tasks and 16 rewards.
  - The generator stops on anything else. Quest 256 had briefly made a 17-digit ID.
- **Real IDs only.** Every task and reward uses an item, entity, advancement, biome or structure that exists in this
  mod or vanilla. `node tools/ftbquests/check-ids.mjs` checks them all offline. It uses this mod's lang and data files
  and the Minecraft 1.21.1 client jar from the NeoForm cache. Run it after every regeneration.
- **Rewards are modest:** food, torches, a few iron or copper ingots, saplings, experience. Nothing makes mining or
  trading pointless, and there are no repeatable loops.

### Credit for things done before opening the book

- **Item tasks** look at the inventory, so a player who already holds the item gets credit.
- **Events only the mod can see** are hidden advancements in `data/dorohedoro/advancement/`, granted from the mod's own
  code at the moment they really happen (`progress/HoleAdvancements`):

  | Advancement | Granted when |
  |---|---|
  | `origin/chosen`, `origin/human`, `origin/sorcerer` | The origin is chosen; also on login for existing characters |
  | `magic/first_technique` | A technique is successfully cast |
  | `medicine/limb_reattached` | A reattachment succeeds (operator and patient) |
  | `doors/artificial_door_opened`, `doors/devil_gate_opened` | A real frame is activated and its far end is built. Holding a core does not count |
  | `doors/traveled_by_door` | The player crosses through any door |
  | `realms/returned_from_hell` | The player walks back through a Devil Gate alive (dying and respawning does not count) |
  | `realms/entered_sorcerers_world`, `realms/entered_hell` | Vanilla `changed_dimension` trigger |
  | `militia/orders_heard` | A militia member reads the orders out to the player (`MilitiaOrders.tell`) |
  | `militia/record_filed` | The player files a Militia Record the world hasn't filed yet |
  | `militia/contributed` | An open order takes something from the player: goods handed over, a Cross-Eyes or monster kill, a recruit |
  | `militia/recruited` | The player recruits a resident (`Militia.recruit`) |
  | `militia/stage_1` to `stage_4` | The world's militia reaches that stage. Every player online gets it, and anyone logging in later gets every stage reached so far |
  | `realms/hydra_forest`, `realms/hell_horns`, `hole/undercity` | Vanilla `location` trigger with the biome |
  | `landmarks/<name>` | The player stands at street level or above on that landmark's lot of the city plan (`worldgen/city/LandmarkVisits`, every two seconds). The names: `hungry_bug`, `hospital`, `department_store`, `neighborhood_council`, `kasukabe_manor`, `lake_of_refuse`, `torture_square`, `militia_ruin`, `guard_post`, `militia_post`, `cross_eyes_camp`, `migimaru_gate`. A lot counts only where the painter really built its landmark, by the same world-version and fit rules the painter uses |

  They have no display, so they never show a toast or an advancement tab. FTB's advancement task re-checks them every
  few seconds.
- **FTB's flexible mode:** the book uses `progression_mode: "flexible"`. A quest whose prerequisites are unfinished still
  records its task progress. The quest completes on its own as soon as the prerequisites do. The test proves this: the
  door is opened and used before the quests leading up to it, and both door quests complete once those are done.
- **Kill tasks** only count kills made while the book is loaded. FTB has no history of past kills. Five quests use
  a kill task: "Pest Control", 5 Sewer Roaches, the optional "The Cross-Eyes", 3 Cross-Eyes members, the optional
  "En's Goons", 5 En Family Goons, "Breeze", one Breeze, and "Silverfish", 3 Silverfish.
- **Biome and structure tasks** count only while the player stands there: FTB checks the biome, or a structure piece,
  at the player's feet every few seconds. Places visited before the book was installed don't count until the player
  goes back. A structure task needs the player inside one of the structure's pieces, not just nearby.
  - FTB 2101.1.27 stores these under `biome` and `structure`. An unreadable structure key silently becomes
    `minecraft:mineshaft`, so the checker matters.
- **Items with data:** a Militia Record carries its number in `custom_data`. Its task sets `match_components: "none"`
  so any of the eight records counts.
- **Potions:** every potion is the same item, `minecraft:potion`, told apart by its `potion_contents` component. A
  potion task carries that component and sets `match_components: "fuzzy"`: the held potion must have the same
  `potion_contents`, and other components are ignored. The checker confirms each potion type exists. A `long_` or
  `strong_` variant must be one of vanilla 1.21.1's own, because variants share their base potion's name. The client
  test gives an Awkward Potion and a Long Potion of Strength. It checks that each completes its own task, and that the
  Long Potion of Strength does not complete the Potion of Strength II task.

### Installing the book

FTB Quests reads quests only from `config/ftbquests/quests/`, never from inside a mod jar. There are two ways in:

1. **Modpack (recommended):** copy `src/main/resources/dorohedoro_compat/ftbquests/quests/` into the pack's
   `overrides/config/ftbquests/quests/`. Players get the book with the pack, on clients and servers alike.
2. **In game:** an operator runs `/dorohedoro quests install`. It only works when FTB Quests is installed
   (`ModList.isLoaded("ftbquests")`). It then reloads the book with `/ftbquests reload`.
   - **No book yet:** the whole Dorohedoro book is written, including its `data.snbt`.
   - **A pack already has a book:** only the Dorohedoro chapter group, its chapters and its translation lines are
     added. The pack's own chapters and settings are untouched. `chapter_groups.snbt` and `lang/en_us.snbt` are backed up
     to `*.before-dorohedoro` first.
   - **Running it again** updates the Dorohedoro chapters in place. IDs never change, so progress is kept.

On a dedicated server, run the command on the server (or put the files in the server's `config/ftbquests/quests/`).
Clients receive the book from the server.

### Teams and rewards

FTB Teams decides who shares progress. Quest progress belongs to the team; `default_reward_team: false` means each
member claims their own rewards once. FTB Quests itself prevents double claims and keeps progress across restarts.
Nothing in this mod changes FTB's team or reward handling.

### PlayerNBT Quests

The addon loads alongside the mod without problems, but the book doesn't use it. The hidden advancements above cover
the same needs more cheaply. A pack author can still use it: character data lives in the player NBT under
`neoforge:attachments` → `dorohedoro:character_profile` (`origin`, `magic`). That key is not one the addon reads cheaply,
so it serializes the whole player on every check; keep `checkInterval` high (200 ticks or more).

### FTB Ultimine

- The ores carry the convention tags `c:ores`, `c:ores/sulfur`, `c:ores/salt`, `c:ores/zinc`, `c:ores/oil_shale`,
  `c:ores_in_ground/stone` and `c:ores_in_ground/deepslate` (blocks and items). Ultimine's default `merge_tags`
  (`c:ores/*`) therefore mines a vein that crosses from stone into deepslate in one go. Every other mod block is mined
  block-for-block like any vanilla block.
- **Ultimine's own rule:** in survival it never breaks a block harder than the first one mined. Deepslate ores are
  harder than stone ores, exactly as with vanilla iron or copper. Starting a mixed vein on a stone ore leaves the
  deepslate part, while starting on a deepslate ore takes the whole vein. This is FTB's design, not a bug in the mod.
- `c:raw_materials/zinc`, `c:ingots/zinc` and `c:ingots/brass` are also tagged, for recipe viewers and other mods.

### FTB Chunks

- Every block the mod places for a player is first offered to claim mods through NeoForge's place event
  (`world/BlockProtection`). That covers Mushroom growth, Protection barriers and the far end of a door. Inside someone
  else's claim nothing is placed.
- Destruction magic uses vanilla explosions, which FTB Chunks already filters (`allow_explosions` is off by default).
- **The far end of a door** is in another dimension. Claim mods judge by the dimension the player stands in, so the
  check uses a NeoForge fake player that carries the player's identity and stands in the target dimension.
  - A door can never open inside another team's claim. The player is told "The far side is protected land."
  - A door into the player's own team's claim still opens, through FTB Chunks' `allow_fake_players_by_id` team setting
    (on by default). A team that turns that setting off can't open doors into its own claimed land.
- **Minimap icons:** FTB Chunks gets icon settings for all 8 mobs
  (`assets/ftblibrary/textures/faces/dorohedoro/*.json`). They use a slice of each mob's existing texture and are off
  by default (`default_enabled: false`), so no new art appears unless a player turns them on in FTB Chunks' entity icon
  settings. This also removes 8 "Missing entity icon settings" errors from the log.

### FTB XMod Compat, Essentials and Filter System

Nothing in the mod needs special handling for these. All three load and run alongside it with no errors.

## Optional compat code

The only code that touches FTB at all is `compat/FtbQuestsInstaller`. It does nothing unless
`ModList.isLoaded("ftbquests")`, and it uses no FTB classes, only files. The mod has no compile or runtime dependency
on any FTB mod, and none is declared in `neoforge.mods.toml`.

## Should this ship as a modpack?

Yes, as an extra, not a replacement. The mod stays standalone on CurseForge. The quest book only reaches players through
a pack's `config` folder (or the install command). The owner's local "Official Dorohedoro Modpack" export is already a
complete pack, so the natural home for the book is that pack's overrides. The owner's CurseForge account has no modpack
project yet; creating one is the owner's decision.
