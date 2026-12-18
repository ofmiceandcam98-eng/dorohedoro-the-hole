// Generates the optional Dorohedoro FTB Quests book (FTB Quests 2101.1.x SNBT format).
//
//   node tools/ftbquests/gen-quests.mjs
//
// Writes src/main/resources/dorohedoro_compat/ftbquests/quests/: data.snbt, chapter_groups.snbt, chapters/*.snbt and
// lang/en_us.snbt. The mod ships these inside its jar; `/dorohedoro quests install` copies them into
// config/ftbquests/quests when FTB Quests is installed, and a modpack can include the folder directly.
//
// Rules (docs/spec/FTB_QUESTS_DIRECTIVE.md): the book is a guide only. Nothing here gates a recipe, dimension, door or
// ability. Every task uses a real registry ID, and organic play gets credit: item tasks look at the inventory, and
// events only the mod can see (doors, origins, returning from Hell) are hidden advancements in
// data/dorohedoro/advancement/, which FTB re-checks every few seconds.
//
// IDs are stable: 0D0E0B0E + chapter (2 hex) + quest (2 hex) + kind (0 quest, 1 task, 2 reward) + index + 00.
// Never renumber a quest that has shipped; add new ones with new numbers.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const OUT = path.join(ROOT, 'src/main/resources/dorohedoro_compat/ftbquests/quests');

const hex2 = n => n.toString(16).toUpperCase().padStart(2, '0');
const PREFIX = '0D0E0B0E';
const GROUP_ID = PREFIX + '00000001';
const chapterId = c => PREFIX + hex2(c) + '000000';
const questId = (c, q) => PREFIX + hex2(c) + hex2(q) + '0000';
const taskId = (c, q, i) => PREFIX + hex2(c) + hex2(q) + '1' + i.toString(16).toUpperCase() + '00';
const rewardId = (c, q, i) => PREFIX + hex2(c) + hex2(q) + '2' + i.toString(16).toUpperCase() + '00';

// Task and reward shorthands.
const item = (id, count = 1) => ({ type: 'item', id, count });
const adv = (id, title) => ({ type: 'advancement', id, title });
const kill = (id, count) => ({ type: 'kill', id, count });
// FTB re-checks where the player stands every few seconds. A structure task needs the player inside one of the
// structure's pieces, not just near it. If FTB can't read the structure key, the task silently becomes
// minecraft:mineshaft, so every structure ID here is checked against data/dorohedoro/worldgen/structure.
const biome = (id, title) => ({ type: 'biome', id, title });
const structure = (id, title) => ({ type: 'structure', id, title });
const give = (id, count = 1) => ({ type: 'item', id, count });
// A potion of one vanilla type, matched on its potion_contents component (FTB's fuzzy match: the held potion must carry
// the same component value; other components are ignored).
const potion = (id, title) => ({ type: 'item', id: 'minecraft:potion', count: 1, components: { 'minecraft:potion_contents': { potion: id } }, match: 'fuzzy', title });
const xp = amount => ({ type: 'xp', amount });
const levels = amount => ({ type: 'xp_levels', amount });

const CHAPTERS = [
  {
    n: 1, file: 'dorohedoro_welcome', icon: 'dorohedoro:scrap_metal',
    title: 'Welcome to the Hole',
    quests: [
      { q: 1, x: 0, y: 0, shape: 'gear', icon: 'dorohedoro:salted_rat_ration',
        title: 'Born in the Hole', subtitle: 'Human or sorcerer, you start here',
        desc: ['The first time you join, the mod asks who you are: a human, or a sorcerer with one innate smoke magic.',
          '', 'Humans can make everything a sorcerer can travel with, including the Artificial Door. Nothing in this book is locked to one origin.',
          '', 'This book is a guide only. You can ignore it completely.'],
        tasks: [adv('dorohedoro:origin/chosen', 'Choose your origin')], rewards: [give('dorohedoro:cooked_rat_meat', 3)] },
      { q: 2, x: 2, y: 0, deps: [1], icon: 'dorohedoro:industrial_debris',
        title: 'Scrap Is Currency', subtitle: 'Industrial Debris is the Hole\'s first metal',
        desc: ['Heaps of Industrial Debris lie in yards and alleys across the city. Mine them with a pickaxe for Scrap Metal and the odd iron nugget.',
          '', 'Scrap smelts into iron nuggets. Four Scrap in a square make two Rusted Plating, a building block that every Reinforced Door Frame needs.'],
        tasks: [item('dorohedoro:scrap_metal', 8)], rewards: [give('minecraft:torch', 8)] },
      { q: 4, x: 4, y: 1, deps: [2], icon: 'dorohedoro:raw_sulfur',
        title: 'Salt and Sulfur', subtitle: 'Minerals under the streets',
        desc: ['Sulfur Ore and Rock Salt Ore are in the stone below the city, with deepslate versions further down.',
          '', 'Sulfur goes into gunpowder; salt preserves food.'],
        tasks: [item('dorohedoro:raw_sulfur', 4), item('dorohedoro:rock_salt', 4)], rewards: [give('minecraft:bread', 4)] },
      { q: 5, x: 6, y: 1, deps: [4],
        title: 'Salted Rations', subtitle: 'Food that keeps',
        desc: ['Scrap Rats run from you, but their meat cooks like any other. Cooked Rat Meat, Rock Salt and Bread make a Salted Rat Ration, one of the most filling foods in the Hole.'],
        tasks: [item('dorohedoro:salted_rat_ration', 2)], rewards: [give('minecraft:wheat_seeds', 8)] },
      { q: 6, x: 4, y: -1, deps: [2], icon: 'dorohedoro:brass_ingot',
        title: 'Zinc and Brass', subtitle: 'The city\'s working metals',
        desc: ['Smelt Raw Zinc from Zinc Ore into Zinc Ingots. One Zinc Ingot and one Copper Ingot make two Brass Ingots.',
          '', 'Brass goes into Cavern Lamps.'],
        tasks: [item('dorohedoro:zinc_ingot', 2), item('dorohedoro:brass_ingot', 2)], rewards: [give('minecraft:copper_ingot', 4)] },
      { q: 7, x: 8, y: 0, deps: [6, 13],
        title: 'Light in the Smog', subtitle: 'A lamp that never needs fuel',
        desc: ['A Cavern Lamp needs Brass, Glass Panes, an Iron Ingot, Redstone and two Luminous Scales from a Glow Moth.',
          '', 'It gives steady light for streets, sewers and homes.'],
        tasks: [item('dorohedoro:cavern_lamp', 1)], rewards: [xp(60)] },
      { q: 8, x: 2, y: 2, deps: [1], optional: true, icon: 'dorohedoro:healing_smoke_flask',
        title: 'First Technique', subtitle: 'Optional: for sorcerers',
        desc: ['If you are a sorcerer, equip a technique in your character record (press B) and cast it with Z, X or C.',
          '', 'Humans can skip this one. Bottled smoke in Smoke Flasks lets anyone use a sorcerer\'s magic.'],
        tasks: [adv('dorohedoro:magic/first_technique', 'Cast a technique')], rewards: [xp(50)] },
    ],
  },
  {
    n: 2, file: 'dorohedoro_streets', icon: 'dorohedoro:sewer_brickwork',
    title: 'Under the Streets',
    quests: [
      { q: 10, x: 0, y: 0, shape: 'gear', icon: 'dorohedoro:sewer_brickwork',
        title: 'Into the Undercity', subtitle: 'The sewers run under every district',
        desc: ['Storm drains and sewer grates lead down into brick tunnels, and some long branches open into caverns.',
          '', 'Reach the undercity below the streets. Bring torches and food.'],
        tasks: [adv('dorohedoro:hole/undercity', 'Reach the undercity')], rewards: [give('minecraft:torch', 16)] },
      { q: 11, x: 2, y: -1, deps: [10],
        title: 'Pest Control', subtitle: 'Sewer Roaches bite',
        desc: ['Sewer Roaches pounce from the dark, and they alert each other when hurt. Their antennae and chitin are useful.'],
        tasks: [kill('dorohedoro:sewer_roach', 5)], rewards: [give('minecraft:cooked_beef', 3)] },
      { q: 12, x: 4, y: -1, deps: [11],
        title: 'Echoes in the Pipes', subtitle: 'Find your way underground',
        desc: ['A Sewer Echo Probe uses Roach Antennae, Redstone, Copper and Iron to sense the sewer around you.'],
        tasks: [item('dorohedoro:sewer_echo_probe', 1)], rewards: [xp(60)] },
      { q: 13, x: 2, y: 1, deps: [10], icon: 'dorohedoro:luminous_scale',
        title: 'Moth Light', subtitle: 'Shear a Glow Moth',
        desc: ['Glow Moths drift through dark places and light the air around them. Use shears on one for Luminous Scales; it grows them back.'],
        tasks: [item('dorohedoro:luminous_scale', 2)], rewards: [give('minecraft:glass_pane', 8)] },
      { q: 14, x: 4, y: 1, deps: [13],
        title: 'Patch Yourself Up', subtitle: 'Leech mucus heals',
        desc: ['Sewer Leeches live in the water. Their mucus, with Paper and a Honey Bottle, makes a Medical Salve.'],
        tasks: [item('dorohedoro:medical_salve', 1)], rewards: [give('minecraft:honey_bottle', 2)] },
      { q: 15, x: 6, y: 1, deps: [14],
        title: 'Antidote', subtitle: 'Spores, slime and poison',
        desc: ['Spore Crawlers poison what they hit. A Spore Sac, Leech Mucus and a Fungal Membrane make two Antidote Poultices, which cure poison.'],
        tasks: [item('dorohedoro:antidote_poultice', 1)], rewards: [xp(80)] },
      { q: 16, x: 6, y: -1, deps: [12], icon: 'minecraft:brewing_stand',
        title: 'Hole Brewing', subtitle: 'Creature parts in the brewing stand',
        desc: ['Creature parts brew from an Awkward Potion: a Spore Sac makes Poison, a Sludge Gland makes Slowness, a Burrower Claw makes Strength, and more.',
          '', 'Brew any potion to finish this quest.'],
        tasks: [adv('minecraft:nether/brew_potion', 'Brew a potion')], rewards: [give('minecraft:glass_bottle', 6)] },
      { q: 17, x: 8, y: 0, deps: [15, 16], optional: true, icon: 'dorohedoro:surgical_reattachment_kit',
        title: 'Back in One Piece', subtitle: 'Optional: reattach a severed limb',
        desc: ['Dismemberment magic can take a limb. A Surgical Reattachment Kit, or a Healing sorcerer, puts the matching uncooked limb back.',
          '', 'The patient crouches to agree. You can do this for a friend or have one do it for you.'],
        tasks: [adv('dorohedoro:medicine/limb_reattached', 'Reattach a limb')], rewards: [xp(100)] },
    ],
  },
  {
    n: 3, file: 'dorohedoro_doors', icon: 'dorohedoro:artificial_door_core',
    title: 'Doors Between Worlds',
    quests: [
      { q: 20, x: 0, y: 0, shape: 'gear',
        title: 'Smoke-Soaked Filter', subtitle: 'Old smoke in old machines',
        desc: ['Mining Industrial Debris sometimes turns up a Smoke-Soaked Filter. They are also in apartment, factory and laboratory chests.',
          '', 'This is where a human\'s road to the Sorcerers\' World starts.'],
        tasks: [item('dorohedoro:smoke_soaked_filter', 1)], rewards: [xp(30)] },
      { q: 21, x: 2, y: 0, deps: [20],
        title: 'Smoke Residue', subtitle: 'Smelt the filter',
        desc: ['Smelting a Smoke-Soaked Filter leaves Smoke Residue, the magical condensate every door machine needs.'],
        tasks: [item('dorohedoro:smoke_residue', 3)], rewards: [give('minecraft:coal', 4)] },
      { q: 22, x: 4, y: -1, deps: [21],
        title: 'Smoke Condenser', subtitle: 'Iron, copper, redstone and residue',
        desc: ['The Smoke Condenser captures and holds smoke. It is the heart of an Artificial Door Core.'],
        tasks: [item('dorohedoro:smoke_condenser', 1)], rewards: [give('minecraft:iron_ingot', 2)] },
      { q: 23, x: 4, y: 1, deps: [21],
        title: 'Preserved Conduit', subtitle: 'A pipe that keeps smoke stable',
        desc: ['Craft Smoke Conduits from Copper, Glass, Iron and Redstone, then treat one with Smoke Residue and Bone Meal to make a Preserved Smoke Conduit.'],
        tasks: [item('dorohedoro:preserved_smoke_conduit', 1)], rewards: [give('minecraft:bone_meal', 6)] },
      { q: 24, x: 6, y: 0, deps: [22, 23],
        title: 'Artificial Door Core', subtitle: 'A door any human can build',
        desc: ['Bone Blocks, a Smoke Condenser, Iron, a Preserved Smoke Conduit and a Redstone Block make the core.',
          '', 'You also need 13 Reinforced Door Frames: Iron Ingots, Rusted Plating and Stone Bricks make four at a time.'],
        tasks: [item('dorohedoro:artificial_door_core', 1), item('dorohedoro:reinforced_door_frame', 13), item('dorohedoro:door_activation_tool', 1)],
        rewards: [xp(120)] },
      { q: 25, x: 8, y: 0, deps: [24], shape: 'hexagon',
        title: 'Open the Door', subtitle: 'Build it, then wake it',
        desc: ['Build a frame 4 blocks wide and 5 tall with a clear 2x3 opening. The core goes in the bottom row, second from the left.',
          '', 'Right-click the core with the Door Activation Tool. Smoke fills the doorway and a matching door forms in the Sorcerers\' World.',
          '', 'Only a real, working door counts. Holding a core does not.'],
        tasks: [adv('dorohedoro:doors/artificial_door_opened', 'Activate an Artificial Door')], rewards: [levels(3)] },
      { q: 26, x: 10, y: 0, deps: [25], shape: 'hexagon', icon: 'minecraft:dark_oak_sapling',
        title: 'The Sorcerers\' World', subtitle: 'It never rains here',
        desc: ['Step through. The Sorcerers\' World has its own cities, farmland, woods and mountains, and no rain.',
          '', 'Your door\'s far end waits for you; walk back through it to return to the Hole.'],
        tasks: [adv('dorohedoro:realms/entered_sorcerers_world', 'Enter the Sorcerers\' World')], rewards: [give('minecraft:bread', 6)] },
      { q: 27, x: 12, y: 0, deps: [26], icon: 'minecraft:dark_oak_log',
        title: 'Hydra Forest', subtitle: 'Real timber at last',
        desc: ['Unlike the Hole, the Sorcerers\' World has full forests. Find the dense Hydra Forest and bring back wood and saplings for a tree farm at home.'],
        tasks: [adv('dorohedoro:realms/hydra_forest', 'Visit the Hydra Forest')], rewards: [give('minecraft:dark_oak_sapling', 4)] },
    ],
  },
  {
    n: 4, file: 'dorohedoro_hell', icon: 'dorohedoro:infernal_door_core',
    title: 'Hell',
    quests: [
      { q: 30, x: 0, y: 0, shape: 'gear',
        title: 'Devil Sigil', subtitle: 'Expensive, but no devil needed',
        desc: ['A Devil Sigil takes Obsidian, Gold, Smoke Residue, a Bone Block and an Emerald. Rare sigils also turn up in laboratory and crypt loot.',
          '', 'Everything for your first gate can be found before you ever reach Hell.'],
        tasks: [item('dorohedoro:devil_sigil', 2)], rewards: [give('minecraft:gold_ingot', 2)] },
      { q: 31, x: 2, y: 0, deps: [30], icon: 'dorohedoro:etched_gate_stone',
        title: 'Gate Stones and Core', subtitle: 'Fifteen stones, one core',
        desc: ['Etched Gate Stone comes four at a time from Bone Blocks, Stone Bricks and a Redstone Block.',
          '', 'The Infernal Door Core takes two Devil Sigils, Bone Blocks, two Etched Gate Stones and a Preserved Smoke Conduit. Craft a Ritual Tool to wake it.'],
        tasks: [item('dorohedoro:etched_gate_stone', 15), item('dorohedoro:infernal_door_core', 1), item('dorohedoro:ritual_tool', 1)],
        rewards: [xp(150)] },
      { q: 32, x: 4, y: 0, deps: [31], shape: 'hexagon',
        title: 'Open the Devil Gate', subtitle: 'Five by five',
        desc: ['Build a 5x5 ring of Etched Gate Stone with a clear 3x3 middle. The Infernal Door Core sits at the center of the bottom row.',
          '', 'Right-click the core with the Ritual Tool.'],
        tasks: [adv('dorohedoro:doors/devil_gate_opened', 'Activate a Devil Gate')], rewards: [levels(3)] },
      { q: 33, x: 6, y: 0, deps: [32], shape: 'hexagon', icon: 'dorohedoro:hell_rock',
        title: 'Into Hell', subtitle: 'Not the Nether',
        desc: ['Hell is barren: ash wastes, horn-shaped mountains, soul flats and deep caverns. Nothing grows there.',
          '', 'Your gate\'s return end stands where you arrive. Remember where it is.'],
        tasks: [adv('dorohedoro:realms/entered_hell', 'Enter Hell')], rewards: [give('minecraft:cooked_beef', 4)] },
      { q: 34, x: 8, y: -1, deps: [33],
        title: 'Hell Rock', subtitle: 'Building stone from the wastes',
        desc: ['Hell Rock is a dark, hard stone that makes a good building block. Ash Soil covers the wastes.'],
        tasks: [item('dorohedoro:hell_rock', 16)], rewards: [give('minecraft:iron_ingot', 2)] },
      { q: 35, x: 8, y: 1, deps: [33], icon: 'minecraft:bone',
        title: 'The Horns', subtitle: 'Mountains like devil horns',
        desc: ['Find the horn-shaped peaks of Hell.'],
        tasks: [adv('dorohedoro:realms/hell_horns', 'Reach the Horns')], rewards: [xp(100)] },
      { q: 36, x: 10, y: 0, deps: [34, 35], shape: 'hexagon', icon: 'dorohedoro:ritual_tool',
        title: 'Safe Return', subtitle: 'Walk back through your gate alive',
        desc: ['Travel back to the Hole through a Devil Gate. Dying and respawning does not count.'],
        tasks: [adv('dorohedoro:realms/returned_from_hell', 'Return from Hell through a gate')], rewards: [levels(5)] },
    ],
  },
  {
    n: 5, file: 'dorohedoro_hard_living', icon: 'dorohedoro:respirator',
    title: 'Hard Living',
    quests: [
      { q: 40, x: 0, y: 0, shape: 'gear', deps: [2], icon: 'dorohedoro:scrap_wood',
        title: 'Scrap Wood', subtitle: 'The Hole has no forests',
        desc: ['Industrial Debris sometimes gives Scrap Wood along with its metal, and scrap heaps, sewer caches and warehouses hold more.',
          '', 'Four Scrap Wood make two Spruce Planks and one makes two Sticks. It also burns as furnace fuel.'],
        tasks: [item('dorohedoro:scrap_wood', 8)], rewards: [give('minecraft:coal', 2)] },
      { q: 41, x: 2, y: 0, deps: [40], icon: 'dorohedoro:rusted_pipe',
        title: 'Rusted Pipe', subtitle: 'The first weapon most people find',
        desc: ['Two Scrap Metal on a Stick make a Rusted Pipe. It is crude, but it hits harder than a bare fist.'],
        tasks: [item('dorohedoro:rusted_pipe', 1)], rewards: [give('minecraft:bread', 3)] },
      { q: 42, x: 4, y: -1, deps: [41], icon: 'dorohedoro:industrial_hatchet',
        title: 'Industrial Hatchet', subtitle: 'An axe from the scrap pile',
        desc: ['Two Scrap Metal, an Iron Ingot and a Stick make an Industrial Hatchet. It chops wood like an iron axe.'],
        tasks: [item('dorohedoro:industrial_hatchet', 1)], rewards: [xp(40)] },
      { q: 43, x: 4, y: 1, deps: [41], icon: 'dorohedoro:combat_knife',
        title: 'Better Than a Pipe', subtitle: 'Iron in the hand',
        desc: ['An Iron Ingot on a leather-wrapped Stick makes a Combat Knife. Three Iron Ingots around a Stick make a Pipe Wrench, another good choice.'],
        tasks: [item('dorohedoro:combat_knife', 1)], rewards: [give('minecraft:leather', 2)] },
      { q: 44, x: 0, y: -3, icon: 'dorohedoro:gyoza',
        title: 'Gyoza', subtitle: 'The Hole\'s favorite meal',
        desc: ['Two Wheat and a Water Bucket make four Gyoza Wrappers, and you keep the bucket. Raw pork, beef, chicken, mutton, rabbit or rat meat with a carrot, potato, beetroot or mushroom makes four Gyoza Fillings.',
          '', 'Fold a wrapper around a filling for a Raw Gyoza, then cook it in a furnace, smoker or campfire.'],
        tasks: [item('dorohedoro:gyoza', 4)], rewards: [give('minecraft:carrot', 4)] },
      { q: 45, x: 2, y: -3, deps: [44], icon: 'dorohedoro:medical_bandage',
        title: 'Clean Bandages', subtitle: 'Small wounds, small fixes',
        desc: ['White Wool and two String make four Medical Bandages. Hold one to a wound for a moment and it heals two hearts.',
          '', 'They are modest by design. Keep a few on you.'],
        tasks: [item('dorohedoro:medical_bandage', 4)], rewards: [give('minecraft:string', 4)] },
      { q: 46, x: 0, y: 3, icon: 'dorohedoro:ash_snowball',
        title: 'Ash-Snow', subtitle: 'The Hole\'s snow is poison',
        desc: ['Where the Hole is cold, snow falls gray with ash. Ash-Snow and Sludge-Ice poison you through bare feet, and the falling ash does too under open sky.',
          '', 'Dig up Ash-Snow with a shovel for Ash Snowballs. A hit from one is a heavy dose of Hole Toxin, so they make a nasty weapon.',
          '', 'Wear boots. An Antidote Poultice clears the toxin and milk halves it.'],
        tasks: [item('dorohedoro:ash_snowball', 4)], rewards: [give('minecraft:milk_bucket', 1)] },
      { q: 47, x: 2, y: 2, deps: [46], icon: 'dorohedoro:respirator',
        title: 'Respirator', subtitle: 'Breathe through charcoal',
        desc: ['Three Leather, two Glass Panes and a piece of Charcoal make a Respirator.',
          '', 'It stops the toxin in the falling ash, halves what an Ash Snowball does to you and helps you recover faster. It wears out as it filters.'],
        tasks: [item('dorohedoro:respirator', 1)], rewards: [give('minecraft:charcoal', 4)] },
      { q: 48, x: 2, y: 4, deps: [46], icon: 'dorohedoro:rain_cloak',
        title: 'Rain Cloak', subtitle: 'Waxed wool against the weather',
        desc: ['Leather, Wool and a Honeycomb make a Rain Cloak. Its hood keeps the rain and the ash-snow off.',
          '', 'The Hole\'s rain harms sorcerers but not humans, so a sorcerer living here needs one most.'],
        tasks: [item('dorohedoro:rain_cloak', 1)], rewards: [xp(60)] },
    ],
  },
  {
    n: 6, file: 'dorohedoro_militia', icon: 'dorohedoro:militia_spear',
    title: 'The Old Militia',
    quests: [
      { q: 50, x: 0, y: 0, shape: 'gear', icon: 'dorohedoro:militia_record',
        title: 'Papers in the Ruins', subtitle: 'The Hole once had a militia',
        desc: ['The Hole has no police. Years ago its residents raised a militia to fight the sorcerers who came through to practice magic on them. It was wiped out long ago.',
          '', 'Its papers survive in the burned ruin of its headquarters, at its guard posts, in the Torture Square and at the Neighborhood Council. Militia captains also sell a copy of the Charter.',
          '', 'Find any Militia Record. Use it to read it.'],
        tasks: [{ ...item('dorohedoro:militia_record', 1), match: 'none' }], rewards: [give('minecraft:paper', 6)] },
      { q: 51, x: 2, y: -1, deps: [50], icon: 'dorohedoro:militia_spear',
        title: 'Militia Spear', subtitle: 'What the old guard carried',
        desc: ['Spears turn up in the ruined headquarters\' armory. A militia captain who likes you will also sell one.'],
        tasks: [item('dorohedoro:militia_spear', 1)], rewards: [xp(60)] },
      { q: 52, x: 2, y: 1, deps: [50], icon: 'dorohedoro:militia_trousers',
        title: 'Suit Up', subtitle: 'Numbers on the chest',
        desc: ['The militia wore numbered suits and gas-mask helmets. Captains sell Militia Suit Trousers, and a Volunteer\'s Suit Helmet once they like you.',
          '', 'How the militia, the Cross-Eyes and the residents feel about you shows in the Factions tab of your character record (press B).'],
        tasks: [item('dorohedoro:militia_trousers', 1)], rewards: [give('minecraft:iron_ingot', 2)] },
      { q: 53, x: 4, y: 0, deps: [51, 52], optional: true, icon: 'dorohedoro:cross_eyes_jacket',
        title: 'The Cross-Eyes', subtitle: 'Optional: the militia\'s old enemy',
        desc: ['The Cross-Eyes gang runs its business out of hideouts in the city. The militia has no love for them.',
          '', 'Defeat three Cross-Eyes members. They sometimes leave their jacket behind.'],
        tasks: [kill('dorohedoro:cross_eyes', 3)], rewards: [give('minecraft:cooked_beef', 4)] },
      { q: 54, x: 6, y: 0, deps: [53], optional: true, icon: 'dorohedoro:cross_eyes_jacket',
        title: 'Trophy Jacket', subtitle: 'Optional: a Cross-Eyes Jacket',
        desc: ['A Cross-Eyes member killed by a player sometimes drops the gang\'s jacket. Wear it, or keep it as proof.'],
        tasks: [item('dorohedoro:cross_eyes_jacket', 1)], rewards: [xp(100)] },
      // The uniform a captain sells, by standing (entity/MilitiaTrades: liked 20, trusted 60, as the Factions tab labels).
      { q: 140, x: 2, y: 3, deps: [52], icon: 'dorohedoro:militia_volunteer_mask',
        title: 'Volunteer\'s Helmet', subtitle: 'Once the militia likes you',
        desc: ['When the militia counts you as Liked, captains sell the Volunteer\'s Suit Helmet for 3 emeralds.',
          '', 'Trading with the militia and killing Cross-Eyes raise your standing. Attacking the militia lowers it.'],
        tasks: [item('dorohedoro:militia_volunteer_mask', 1)], rewards: [xp(60)] },
      { q: 141, x: 4, y: 3, deps: [140], icon: 'dorohedoro:militia_volunteer_coat',
        title: 'Volunteer\'s Suit', subtitle: 'The rank and file',
        desc: ['Captains sell the Volunteer\'s Suit to those they like, for 5 emeralds.'],
        tasks: [item('dorohedoro:militia_volunteer_coat', 1)], rewards: [xp(80)] },
      { q: 142, x: 6, y: 3, deps: [141], icon: 'dorohedoro:militia_captain_mask',
        title: 'Captain\'s Helmet', subtitle: 'Once the militia trusts you',
        desc: ['When the militia counts you as Trusted, captains sell the Captain\'s Suit Helmet for 8 emeralds.'],
        tasks: [item('dorohedoro:militia_captain_mask', 1)], rewards: [xp(120)] },
      { q: 143, x: 8, y: 3, deps: [142], shape: 'hexagon', icon: 'dorohedoro:militia_captain_coat',
        title: 'Captain\'s Suit', subtitle: 'Dressed to lead',
        desc: ['The Captain\'s Suit costs a trusted friend 12 emeralds. With the helmet and the trousers, you wear the whole uniform of a militia captain.'],
        tasks: [item('dorohedoro:militia_captain_coat', 1)], rewards: [levels(3)] },
    ],
  },
  {
    n: 7, file: 'dorohedoro_landmarks', icon: 'minecraft:filled_map',
    title: 'Towns and Landmarks',
    quests: [
      { q: 60, x: 0, y: -2, shape: 'gear', deps: [26], icon: 'minecraft:bell',
        title: 'A Sorcerers\' Town', subtitle: 'No villages here, only towns',
        desc: ['Sorcerers live in settlements of their own. A city fills a basin, towns sit at its edge, and hamlets lie out in the farmland and woods, hundreds of blocks apart.',
          '', 'The Sorcerers\' World has no ordinary villages or pillager outposts. Walk into any settlement.'],
        tasks: [structure('dorohedoro:sorcerer_settlement', 'Enter a sorcerers\' settlement')], rewards: [give('minecraft:bread', 4)] },
      { q: 61, x: 2, y: -3, deps: [60], icon: 'minecraft:emerald',
        title: 'Townsfolk', subtitle: 'Trade in town',
        desc: ['Townsfolk keep shops and workshops: cartographers, leatherworkers, clerics and more. Trade with one.',
          '', 'Any villager trade counts.'],
        tasks: [adv('minecraft:adventure/trade', 'Trade with a villager')], rewards: [xp(60)] },
      { q: 62, x: 2, y: -1, deps: [60], shape: 'hexagon', icon: 'minecraft:red_mushroom',
        title: 'En\'s Mansion', subtitle: 'The En Family\'s walled city',
        desc: ['En\'s Mansion is big enough to hold a city. Inside its outer wall, rings of streets are lined with houses, shops and storage, and the Blue Night festival ground waits with the Black House.',
          '', 'The walled inner ward holds En\'s palace, its plaza and its park. Find the mansion.'],
        tasks: [structure('dorohedoro:en_mansion', 'Enter En\'s Mansion')], rewards: [xp(150)] },
      { q: 63, x: 0, y: 2, shape: 'gear', deps: [33], icon: 'dorohedoro:ash_soil',
        title: 'Hell Wastes', subtitle: 'Most of Hell looks like this',
        desc: ['Most of Hell is waste: Ash Soil over Hell Rock, with nothing growing. The dead fall out of the haze in a slanting rain.',
          '', 'Walk out into the Hell Wastes.'],
        tasks: [biome('dorohedoro:hell_wastes', 'Visit the Hell Wastes')], rewards: [give('minecraft:cooked_beef', 3)] },
      { q: 64, x: 2, y: 3, deps: [63], icon: 'minecraft:soul_sand',
        title: 'Hell Soul Flats', subtitle: 'Where the dead fall thickest',
        desc: ['The rain of the dead is heaviest on the Soul Flats.'],
        tasks: [biome('dorohedoro:hell_soul_flats', 'Visit the Hell Soul Flats')], rewards: [xp(60)] },
      { q: 65, x: 2, y: 5, deps: [63], icon: 'minecraft:blackstone',
        title: 'Hell Caverns', subtitle: 'Under the wastes',
        desc: ['Deep caverns run under Hell. The rain of the dead never reaches them.'],
        tasks: [biome('dorohedoro:hell_caverns', 'Visit the Hell Caverns')], rewards: [give('minecraft:torch', 12)] },
      { q: 66, x: 4, y: 1, deps: [63], icon: 'minecraft:bone_block',
        title: 'The Store', subtitle: 'An ordinary shop, almost',
        desc: ['A plain little shop sits on a mound among the horns. It is a butchery. Store, whom only Devils can see, cuts up Devils who fell from Chidaruma\'s favor and sells the parts.',
          '', 'Step inside.'],
        tasks: [structure('dorohedoro:hell_store', 'Enter the Store')], rewards: [xp(80)] },
      { q: 67, x: 4, y: 3, deps: [63], icon: 'minecraft:chain',
        title: 'Hell\'s Prison', subtitle: 'Few come back out',
        desc: ['A gigantic steel fortress of riveted drums and pipes, with vapor pouring off it. Sorcerers who offend the Devils are sent here.',
          '', 'Climb the ramp and go in.'],
        tasks: [structure('dorohedoro:hell_prison', 'Enter Hell\'s Prison')], rewards: [xp(80)] },
      { q: 68, x: 6, y: 2, deps: [66, 67], shape: 'hexagon', icon: 'minecraft:jukebox',
        title: 'The Devils\' Hall', subtitle: 'Where Hell parties',
        desc: ['Hell\'s Devils party in their hall. Haru sings, Chidaruma plays the drums, GuraGura and Duston dance, Moroku tends the bar and Beelzebub works at his mask bench.',
          '', 'Drop in. Be a good guest.'],
        tasks: [structure('dorohedoro:hell_party', 'Enter the Devils\' Hall')], rewards: [levels(3)] },
      { q: 69, x: 2, y: 1, deps: [63], icon: 'dorohedoro:blood_bucket',
        title: 'A Lake of Blood', subtitle: 'It flows like water',
        desc: ['Hell has lakes of Blood. An empty bucket fills from them, and a Blood Bucket pours it out again.'],
        tasks: [item('dorohedoro:blood_bucket', 1)], rewards: [give('minecraft:bucket', 1)] },
    ],
  },
  {
    n: 8, file: 'dorohedoro_creature_parts', icon: 'dorohedoro:burrower_claw',
    title: 'Creature Parts',
    quests: [
      { q: 70, x: 0, y: 0, shape: 'gear', icon: 'dorohedoro:rat_fur',
        title: 'Scrap Rats', subtitle: 'Fur and meat',
        desc: ['Scrap Rats scurry through the city and run from you. They drop Scrap Rat Fur and Raw Rat Meat.',
          '', 'Four Scrap Rat Fur make a block of White Wool, for bandages, beds and rain cloaks.'],
        tasks: [item('dorohedoro:rat_fur', 4)], rewards: [give('minecraft:string', 2)] },
      { q: 71, x: 2, y: -3, deps: [70], icon: 'dorohedoro:metallic_carapace',
        title: 'Rust Eaters', subtitle: 'Beetles that feed on scrap',
        desc: ['Rust Eater Beetles feed on scrap. A few wander the industrial streets; more live underground.',
          '', 'In a brewing stand, from an Awkward Potion, a Metallic Carapace brews the Turtle Master and a Corrosive Gland brews Harming.'],
        tasks: [item('dorohedoro:metallic_carapace', 1)], rewards: [xp(50)] },
      { q: 72, x: 2, y: -1, deps: [70], icon: 'dorohedoro:coagulated_tar',
        title: 'Sludge Crawlers', subtitle: 'Tar for torches',
        desc: ['Sludge Crawlers ooze through the sewers, the industrial streets and the waterfront. They drop Sludge Glands and Coagulated Tar.',
          '', 'Tar on a Stick makes four Torches, and tar burns like coal. Smelting Sludge-Ice gives tar too. A Sludge Gland brews Slowness.'],
        tasks: [item('dorohedoro:coagulated_tar', 2)], rewards: [xp(50)] },
      { q: 73, x: 2, y: 1, deps: [70], icon: 'dorohedoro:dense_hide',
        title: 'Cavern Burrowers', subtitle: 'Hide and claws',
        desc: ['Cavern Burrowers dig through the tunnels under the city. They drop Burrower Claws and Dense Hide.',
          '', 'One Dense Hide makes two Leather. A Burrower Claw brews Strength.'],
        tasks: [item('dorohedoro:dense_hide', 1)], rewards: [xp(60)] },
      { q: 74, x: 2, y: 3, deps: [70], icon: 'dorohedoro:fungal_membrane',
        title: 'Spore Crawlers', subtitle: 'Poison and its cure',
        desc: ['Spore Crawlers poison what they hit. They drop Spore Sacs and Fungal Membranes.',
          '', 'A Fungal Membrane brews Slow Falling. With a Spore Sac and Leech Mucus it makes Antidote Poultices.'],
        tasks: [item('dorohedoro:fungal_membrane', 1)], rewards: [xp(60)] },
      { q: 75, x: 0, y: 5, icon: 'dorohedoro:bitumen',
        title: 'Oil Shale', subtitle: 'Black rock that smelts to pitch',
        desc: ['Oil Shale lies in the stone under the city, with a deepslate version further down. Its chunks smelt into Bitumen.'],
        tasks: [item('dorohedoro:bitumen', 2)], rewards: [give('minecraft:coal', 2)] },
      { q: 76, x: 2, y: 5, deps: [75], icon: 'dorohedoro:sewer_sealant',
        title: 'Sewer Sealant', subtitle: 'Bitumen and slime',
        desc: ['Bitumen, Leech Mucus and a Slime Ball make two Sewer Sealant. Bitumen, two Slime Balls and a Clay Ball work too.',
          '', 'Sealant with a Leech Sucker turns back into two Slime Balls.'],
        tasks: [item('dorohedoro:sewer_sealant', 2)], rewards: [give('minecraft:slime_ball', 2)] },
      { q: 77, x: 4, y: 5, deps: [76, 6], icon: 'dorohedoro:galvanized_plating',
        title: 'Galvanized Plating', subtitle: 'Zinc, iron and sealant',
        desc: ['Four Zinc Ingots, four Iron Ingots and a Sewer Sealant make four Galvanized Plating, a sturdy metal building block.'],
        tasks: [item('dorohedoro:galvanized_plating', 4)], rewards: [xp(80)] },
    ],
  },
  {
    // Markers granted by militia/MilitiaOrders and Militia.recruit; the stage markers also on login (FactionEvents).
    n: 9, file: 'dorohedoro_militia_restoration', icon: 'minecraft:bell',
    title: 'Restoring the Militia',
    quests: [
      { q: 80, x: 0, y: 0, shape: 'gear', deps: [50], icon: 'minecraft:bell',
        title: 'Hear the Orders', subtitle: 'The whole world shares them',
        desc: ['The Hole Militia is rebuilding, one stage at a time. Each stage has three orders, shared by the whole world, and everyone\'s deeds count toward them.',
          '', 'Sneak and use an empty hand on a militia member to hear the current orders. The Factions tab of your character record (press B) lists them too.'],
        tasks: [adv('dorohedoro:militia/orders_heard', 'Hear the militia\'s orders')], rewards: [give('minecraft:bread', 3)] },
      { q: 81, x: 2, y: -2, deps: [80], icon: 'dorohedoro:militia_record',
        title: 'File a Record', subtitle: 'The old papers go home',
        desc: ['Sneak and use a Militia Record on a militia member to file it. Each of the eight records can be filed once in a world.',
          '', 'The very first order is the old Charter.'],
        tasks: [adv('dorohedoro:militia/record_filed', 'File a Militia Record')], rewards: [xp(50)] },
      { q: 82, x: 2, y: 0, deps: [80], icon: 'minecraft:iron_ingot',
        title: 'Do Your Part', subtitle: 'Supplies, arms, food and fighting',
        desc: ['Sneak and use goods on a militia member to hand them over: Iron Ingots or Scrap Metal as supplies, a spear, sword or axe as arms, and filling food. Killing Cross-Eyes, and monsters in the Hole, counts too.',
          '', 'Only what an open order still needs is taken. If the militia dislikes you too much, it takes nothing.'],
        tasks: [adv('dorohedoro:militia/contributed', 'Help with an order')], rewards: [xp(60)] },
      { q: 83, x: 2, y: 2, deps: [80, 51], icon: 'dorohedoro:militia_spear',
        title: 'Recruiter', subtitle: 'A spear and a volunteer',
        desc: ['Sneak and use a Militia Spear on an adult villager with no job, or a nitwit. They join the militia as a volunteer, and the spear goes with them.',
          '', 'The militia must think well of you first.'],
        tasks: [adv('dorohedoro:militia/recruited', 'Recruit a resident')], rewards: [xp(80)] },
      { q: 84, x: 4, y: 0, deps: [81, 82, 83], shape: 'hexagon', icon: 'dorohedoro:militia_trousers',
        title: 'Regrouping', subtitle: 'Stage 1 of 4',
        desc: ['The first orders: bring the militia the old Charter, kill 5 Cross-Eyes and recruit 2 residents.',
          '', 'The old militia\'s survivors gather again, and Reformists and the Old Guard join the patrols.'],
        tasks: [adv('dorohedoro:militia/stage_1', 'The militia is regrouping')], rewards: [levels(2)] },
      { q: 85, x: 6, y: 0, deps: [84],
        title: 'Organized', subtitle: 'Stage 2 of 4',
        desc: ['Hand over 32 Iron Ingots or Scrap Metal, kill 20 monsters in the Hole and recruit 4 more residents.',
          '', 'Captains lead the patrols, and the patrols come more often.'],
        tasks: [adv('dorohedoro:militia/stage_2', 'The militia is organized')], rewards: [xp(150)] },
      { q: 86, x: 8, y: 0, deps: [85],
        title: 'Restored', subtitle: 'Stage 3 of 4',
        desc: ['Hand in 5 of the old militia\'s 8 records, hand over 48 food and kill 15 Cross-Eyes.',
          '', 'The militia is what it once was. Larger patrols walk the streets.'],
        tasks: [adv('dorohedoro:militia/stage_3', 'The militia is restored')], rewards: [xp(200)] },
      { q: 87, x: 10, y: 0, deps: [86], shape: 'hexagon', icon: 'dorohedoro:militia_captain_mask',
        title: 'Mobilized', subtitle: 'Stage 4 of 4',
        desc: ['The last orders: recruit 6 residents, hand over 8 weapons and hand in all 8 records.',
          '', 'The militia\'s patrols are everywhere.'],
        tasks: [adv('dorohedoro:militia/stage_4', 'The militia is mobilized')], rewards: [levels(5)] },
    ],
  },
  {
    n: 10, file: 'dorohedoro_sewer_craft', icon: 'dorohedoro:sewer_brickwork',
    title: 'Sewer Craft',
    quests: [
      { q: 90, x: 0, y: -2, shape: 'gear', deps: [11], icon: 'dorohedoro:reinforced_chitin',
        title: 'Roach Chitin', subtitle: 'Armor plates from the sewers',
        desc: ['Sewer Roaches drop Reinforced Roach Chitin along with their antennae.'],
        tasks: [item('dorohedoro:reinforced_chitin', 4)], rewards: [give('minecraft:iron_nugget', 4)] },
      { q: 91, x: 2, y: -2, deps: [90], icon: 'dorohedoro:chitin_plating',
        title: 'Chitin-Reinforced Plating', subtitle: 'Chitin over stone',
        desc: ['Four Reinforced Roach Chitin, four Iron Nuggets and a block of Stone Bricks make four Chitin-Reinforced Plating, a building block.'],
        tasks: [item('dorohedoro:chitin_plating', 4)], rewards: [xp(60)] },
      { q: 92, x: 0, y: 0, shape: 'gear', deps: [13], icon: 'dorohedoro:moth_silk',
        title: 'Moth Silk', subtitle: 'Thread from the dark',
        desc: ['A Glow Moth that dies drops Luminous Scales, and more often than not Moth Silk too. Two Moth Silk spin into two String.',
          '', 'Shearing a moth only takes its scales, and it grows them back.'],
        tasks: [item('dorohedoro:moth_silk', 2)], rewards: [give('minecraft:string', 2)] },
      { q: 93, x: 2, y: 0, deps: [92], icon: 'dorohedoro:glow_tonic',
        title: 'Cavern Glow Tonic', subtitle: 'See in the dark',
        desc: ['Two Luminous Scales, a Honey Bottle and Glow Berries make a Cavern Glow Tonic. Drinking it gives 90 seconds of Night Vision.'],
        tasks: [item('dorohedoro:glow_tonic', 1)], rewards: [give('minecraft:glow_berries', 2)] },
      { q: 94, x: 0, y: 2, shape: 'gear', icon: 'dorohedoro:limestone',
        title: 'Limestone', subtitle: 'Pale pockets in the stone',
        desc: ['Limestone forms pockets in the stone and deepslate under the city.'],
        tasks: [item('dorohedoro:limestone', 4)], rewards: [give('minecraft:coal', 2)] },
      { q: 95, x: 2, y: 2, deps: [94], icon: 'dorohedoro:lime_powder',
        title: 'Lime Powder', subtitle: 'Burnt lime for mortar',
        desc: ['Smelt Limestone into Lime Powder.'],
        tasks: [item('dorohedoro:lime_powder', 2)], rewards: [xp(40)] },
      { q: 96, x: 4, y: 2, deps: [95], icon: 'dorohedoro:sewer_brickwork',
        title: 'Sewer Brickwork', subtitle: 'Build like the city does',
        desc: ['Two Lime Powder, two Stone Bricks and a Gravel make four Sewer Brickwork, the brick the city\'s sewers are built from.'],
        tasks: [item('dorohedoro:sewer_brickwork', 8)], rewards: [xp(60)] },
      { q: 97, x: 0, y: 4, deps: [4], icon: 'minecraft:gunpowder',
        title: 'Industrial Gunpowder', subtitle: 'Sulfur, charcoal and redstone',
        desc: ['Two Raw Sulfur, a piece of Charcoal and Redstone make two Gunpowder, no Creepers needed.',
          '', 'Gunpowder from anywhere counts.'],
        tasks: [item('minecraft:gunpowder', 2)], rewards: [give('minecraft:charcoal', 2)] },
    ],
  },
  {
    // The city's districts are biomes (HoleBiomeSource; District.java, docs/DISTRICT_IDENTITY_PASS18.md). The seven
    // biomes without an English name yet (snowfields, badlands and the like) are left out until they have one.
    n: 11, file: 'dorohedoro_districts', icon: 'minecraft:bricks',
    title: 'Districts of the Hole',
    quests: [
      { q: 100, x: 0, y: 0, shape: 'gear', deps: [1], icon: 'minecraft:red_bed',
        title: 'Hole Tenements', subtitle: 'Where most people live',
        desc: ['Crowded housing blocks around shared courtyards. The city changes every hundred blocks or so; walk a little and the district changes with it.'],
        tasks: [biome('dorohedoro:hole_residential', 'Visit the Hole Tenements')], rewards: [give('minecraft:bread', 3)] },
      { q: 101, x: 2, y: -3, deps: [100], icon: 'minecraft:barrel',
        title: 'Hole Market Quarter', subtitle: 'Bazaar courts',
        desc: ['Dense bazaar courts under awnings, paved with packed mud and brick.'],
        tasks: [biome('dorohedoro:hole_market', 'Visit the Hole Market Quarter')], rewards: [xp(30)] },
      { q: 102, x: 2, y: -1, deps: [100], icon: 'minecraft:blast_furnace',
        title: 'Hole Foundries', subtitle: 'Machine yards and gantries',
        desc: ['Machine yards, gantries and dark service paving. Rust Eater Beetles and Sludge Crawlers come up onto these streets.'],
        tasks: [biome('dorohedoro:hole_industrial', 'Visit the Hole Foundries')], rewards: [xp(30)] },
      { q: 103, x: 2, y: 1, deps: [100], icon: 'minecraft:oak_boat',
        title: 'Hole Canalside', subtitle: 'Docks and depots',
        desc: ['Canal depots with dock timbers, water basins and cargo stores. Sludge Crawlers roam here too.'],
        tasks: [biome('dorohedoro:hole_waterfront', 'Visit the Hole Canalside')], rewards: [give('minecraft:cooked_cod', 3)] },
      { q: 104, x: 2, y: 3, deps: [100], icon: 'minecraft:skeleton_skull',
        title: 'Hole Burial Ground', subtitle: 'Stone and graves',
        desc: ['Burial grounds and stone funerary streets.'],
        tasks: [biome('dorohedoro:hole_graveyard', 'Visit the Hole Burial Ground')], rewards: [xp(30)] },
      { q: 105, x: 4, y: -2, deps: [101, 102], icon: 'minecraft:cracked_stone_bricks',
        title: 'Hole Wastes', subtitle: 'Ruins and broken ground',
        desc: ['Ruined courts and rough, broken ground. Not to be confused with the Hell Wastes.'],
        tasks: [biome('dorohedoro:hole_derelict', 'Visit the Hole Wastes')], rewards: [give('minecraft:torch', 8)] },
      { q: 106, x: 4, y: 2, deps: [103, 104], icon: 'minecraft:hay_block',
        title: 'Hole Outskirts', subtitle: 'Where the city thins out',
        desc: ['At its edges the city thins into scrubland and yards: compounds with small farms, animal pens and salvage.'],
        tasks: [biome('dorohedoro:hole_outskirts', 'Visit the Hole Outskirts')], rewards: [give('minecraft:wheat_seeds', 6)] },
    ],
  },
  {
    // The Hole's broad climate provinces (worldgen/HoleRegions42; docs/PASS42_HOLE_REGIONS_CITY_IDENTITY_HANDOFF.md)
    // and the rare cold industrial district (docs/BIOMES_COLD_AND_DISTRICTS_PASS17.md).
    n: 12, file: 'dorohedoro_frontier', icon: 'minecraft:spruce_log',
    title: 'The Frontier',
    quests: [
      { q: 110, x: 0, y: -3, deps: [100], icon: 'minecraft:snow_block',
        title: 'Hole Snowfields', subtitle: 'Grimy snow and slag',
        desc: ['Gray slag and dirty snow, with thin, abandoned housing and warehouses along exposed streets.',
          '', 'Snow that falls in the Hole carries ash. Wear a helmet or a Respirator under open sky.'],
        tasks: [biome('dorohedoro:hole_snowfields', 'Visit the Hole Snowfields')], rewards: [give('minecraft:leather_boots', 1)] },
      { q: 111, x: 0, y: -1, deps: [100], icon: 'minecraft:spruce_log',
        title: 'Hole Dead Taiga', subtitle: 'Real timber, barely alive',
        desc: ['Sickly podzol and leafless spruce around damaged nurseries and greenhouses. In a city with almost no trees, this is where to cut real logs.'],
        tasks: [biome('dorohedoro:hole_dead_taiga', 'Visit the Hole Dead Taiga')], rewards: [give('minecraft:spruce_sapling', 2)] },
      { q: 112, x: 0, y: 1, deps: [100], icon: 'minecraft:sand',
        title: 'Hole Dust Basin', subtitle: 'Sand and salvage',
        desc: ['Sand-choked, condemned housing among scrap heaps and old depots. Dig the sand for glass, and pick over the salvage.'],
        tasks: [biome('dorohedoro:hole_dust_basin', 'Visit the Hole Dust Basin')], rewards: [xp(40)] },
      { q: 113, x: 0, y: 3, deps: [100], icon: 'minecraft:red_sand',
        title: 'Hole Iron Badlands', subtitle: 'Red dust and heavy industry',
        desc: ['Red dust and rust-colored ground around yards and heavy factories. Red sand and terracotta make good building stock.'],
        tasks: [biome('dorohedoro:hole_iron_badlands', 'Visit the Hole Iron Badlands')], rewards: [xp(40)] },
      { q: 114, x: 2, y: 0, deps: [111, 112], icon: 'minecraft:cobblestone',
        title: 'Hole Mountain Rim', subtitle: 'Stone above the city',
        desc: ['Stone escarpments rise above the streets, with warehouses facing the mines and defended service posts. Good ground for quarrying and for a mine.'],
        tasks: [biome('dorohedoro:hole_mountain_rim', 'Visit the Hole Mountain Rim')], rewards: [give('minecraft:iron_ingot', 2)] },
      { q: 115, x: 2, y: -3, deps: [110], optional: true, icon: 'minecraft:blue_ice',
        title: 'Hole Frozen Foundries', subtitle: 'Optional: rare, and cold',
        desc: ['Now and then a foundry district lies under snow, in cold fog, with gray-green water. Not every stretch of the city has one.'],
        tasks: [biome('dorohedoro:hole_frostbitten_industrial', 'Visit the Hole Frozen Foundries')], rewards: [xp(80)] },
    ],
  },
  {
    // Each creature's main drop (loot_table/entities) and what it is for (ModRecipes, item/HoleBrewing).
    n: 13, file: 'dorohedoro_glands_and_claws', icon: 'dorohedoro:sludge_gland',
    title: 'Glands and Claws',
    quests: [
      { q: 120, x: 0, y: 0, shape: 'gear', deps: [10], icon: 'dorohedoro:leech_mucus',
        title: 'Sewer Leeches', subtitle: 'Mucus for salves',
        desc: ['Sewer Leeches cling to the wet edges of the sewers, and the waterfront has more of them. A bite slows you for a moment.',
          '', 'They drop Leech Mucus and sometimes a Leech Sucker. Two Leech Mucus, Paper and a Honey Bottle make a Medical Salve.'],
        tasks: [item('dorohedoro:leech_mucus', 2)], rewards: [give('minecraft:paper', 3)] },
      { q: 121, x: 2, y: 0, deps: [120], icon: 'dorohedoro:leech_sucker',
        title: 'Leech Suckers', subtitle: 'Slime from the sewers',
        desc: ['Two Leech Suckers and a Leech Mucus make a Slime Ball. A sucker also turns Sewer Sealant back into Slime Balls.'],
        tasks: [item('dorohedoro:leech_sucker', 2)], rewards: [xp(40)] },
      { q: 122, x: 0, y: 2, deps: [72], icon: 'dorohedoro:sludge_gland',
        title: 'Sludge Glands', subtitle: 'More slime',
        desc: ['Every Sludge Crawler drops a Sludge Gland or two. Two glands and a Clay Ball make two Slime Balls.',
          '', 'In a brewing stand, from an Awkward Potion, a gland brews Slowness.'],
        tasks: [item('dorohedoro:sludge_gland', 2)], rewards: [give('minecraft:clay_ball', 4)] },
      { q: 123, x: 2, y: 2, deps: [71], icon: 'dorohedoro:corrosive_gland',
        title: 'Corrosive Glands', subtitle: 'Rust off, iron out',
        desc: ['Every Rust Eater Beetle drops a Corrosive Gland or two. A gland eats the rust off two Scrap Metal and leaves three Iron Nuggets.',
          '', 'It brews Harming.'],
        tasks: [item('dorohedoro:corrosive_gland', 1)], rewards: [xp(50)] },
      { q: 124, x: 4, y: 2, deps: [73], icon: 'dorohedoro:burrower_claw',
        title: 'Burrower Claws', subtitle: 'A cheaper pickaxe',
        desc: ['Every Cavern Burrower drops a claw or two. A Burrower Claw, two Iron Ingots and two Sticks make an Iron Pickaxe: one ingot less than the usual recipe.',
          '', 'It brews Strength.'],
        tasks: [item('dorohedoro:burrower_claw', 1)], rewards: [xp(60)] },
      { q: 125, x: 6, y: 2, deps: [74], icon: 'dorohedoro:spore_sac',
        title: 'Spore Sacs', subtitle: 'Bone meal and poison',
        desc: ['Every Spore Crawler drops a Spore Sac or two. Each sac crafts into two Bone Meal.',
          '', 'It brews Poison, and with Leech Mucus and a Fungal Membrane it makes Antidote Poultices.'],
        tasks: [item('dorohedoro:spore_sac', 2)], rewards: [give('minecraft:wheat_seeds', 4)] },
      { q: 126, x: 4, y: 0, deps: [11], icon: 'dorohedoro:roach_antenna',
        title: 'Roach Antennae', subtitle: 'Feelers for a probe',
        desc: ['Sewer Roaches sometimes drop an antenna. Two antennae, Redstone, a Copper Ingot, Iron Nuggets and a Stick make a Sewer Echo Probe.'],
        tasks: [item('dorohedoro:roach_antenna', 2)], rewards: [give('minecraft:redstone', 3)] },
    ],
  },
  {
    // Brewing mixes in item/HoleBrewing: each part on an Awkward Potion gives one vanilla potion.
    n: 14, file: 'dorohedoro_hole_brews', icon: 'minecraft:brewing_stand',
    title: 'Hole Brews',
    quests: [
      { q: 130, x: 0, y: 0, shape: 'gear', deps: [16],
        title: 'Awkward Potions', subtitle: 'The base for every brew',
        desc: ['Nether Wart in a brewing stand turns Water Bottles into Awkward Potions. Every Hole brew starts from one.',
          '', 'Wart turns up in some laboratory and smoke-parlor chests, and it grows on soul sand. Blaze Powder fuels the stand.'],
        tasks: [potion('minecraft:awkward', 'Awkward Potion')], rewards: [give('minecraft:glass_bottle', 3)] },
      { q: 131, x: 2, y: -3, deps: [130, 124],
        title: 'Strength', subtitle: 'From a Burrower Claw',
        desc: ['Brew a Burrower Claw into an Awkward Potion.'],
        tasks: [potion('minecraft:strength', 'Potion of Strength')], rewards: [xp(60)] },
      { q: 132, x: 2, y: -1, deps: [130, 122],
        title: 'Slowness', subtitle: 'From a Sludge Gland',
        desc: ['Brew a Sludge Gland into an Awkward Potion.'],
        tasks: [potion('minecraft:slowness', 'Potion of Slowness')], rewards: [xp(50)] },
      { q: 133, x: 2, y: 1, deps: [130, 125],
        title: 'Poison', subtitle: 'From a Spore Sac',
        desc: ['Brew a Spore Sac into an Awkward Potion.'],
        tasks: [potion('minecraft:poison', 'Potion of Poison')], rewards: [xp(50)] },
      { q: 134, x: 2, y: 3, deps: [130, 123],
        title: 'Harming', subtitle: 'From a Corrosive Gland',
        desc: ['Brew a Corrosive Gland into an Awkward Potion.'],
        tasks: [potion('minecraft:harming', 'Potion of Harming')], rewards: [xp(60)] },
      { q: 135, x: 4, y: -2, deps: [130, 74],
        title: 'Slow Falling', subtitle: 'From a Fungal Membrane',
        desc: ['Brew a Fungal Membrane into an Awkward Potion.'],
        tasks: [potion('minecraft:slow_falling', 'Potion of Slow Falling')], rewards: [xp(60)] },
      { q: 136, x: 4, y: 0, deps: [130, 71],
        title: 'The Turtle Master', subtitle: 'From a Metallic Carapace',
        desc: ['Brew a Metallic Carapace into an Awkward Potion. It slows you, and it makes you very hard to hurt.'],
        tasks: [potion('minecraft:turtle_master', 'Potion of the Turtle Master')], rewards: [xp(80)] },
      { q: 137, x: 4, y: 2, deps: [134, 97], optional: true, icon: 'minecraft:gunpowder',
        title: 'Splash Harming', subtitle: 'Optional: for throwing',
        desc: ['Brew Gunpowder into a Potion of Harming to make it a splash potion, for throwing at what you would rather not touch.'],
        tasks: [{ ...potion('minecraft:harming', 'Splash Potion of Harming'), id: 'minecraft:splash_potion' }], rewards: [levels(2)] },
    ],
  },
  {
    // ModWearables.CAST_MASKS. En's family wear theirs and always drop them when they fall (entity/CastEntity, head slot
    // drop chance 2.0); the Devils' masks come from the Devils' Hall chests (loot_table/chests/hell_party.json).
    n: 15, file: 'dorohedoro_masks', icon: 'dorohedoro:shin_mask',
    title: 'Masks',
    quests: [
      { q: 150, x: 0, y: 0, shape: 'gear', deps: [62], optional: true, icon: 'dorohedoro:fujita_mask',
        title: 'Fujita\'s Tengu Mask', subtitle: 'Optional: En\'s family',
        desc: ['Everyone in En\'s family wears a mask, and each drops theirs when they fall. They live in En\'s Mansion. Strike one, and the family and En\'s goons nearby join the fight.',
          '', 'Fujita works in a pair with Ebisu.'],
        tasks: [item('dorohedoro:fujita_mask', 1)], rewards: [xp(100)] },
      { q: 159, x: 0, y: -2, deps: [62], optional: true, icon: 'minecraft:iron_sword',
        title: 'En\'s Goons', subtitle: 'Optional: the mansion\'s guards',
        desc: ['Goons in dark suits and cloth masks guard the estate\'s gates and the palace, and keep its rooms. They fight back together when one of them is struck, and they don\'t come back once beaten.'],
        tasks: [kill('dorohedoro:en_goon', 5)], rewards: [xp(80)] },
      { q: 151, x: 2, y: -1, deps: [150], optional: true, icon: 'dorohedoro:ebisu_mask',
        title: 'Ebisu\'s Skull Mask', subtitle: 'Optional: Fujita\'s partner',
        desc: ['Ebisu, Fujita\'s partner, wears a skull mask.'],
        tasks: [item('dorohedoro:ebisu_mask', 1)], rewards: [xp(100)] },
      { q: 152, x: 2, y: 1, deps: [150], optional: true, icon: 'dorohedoro:turkey_mask',
        title: 'Turkey\'s Mask', subtitle: 'Optional: En\'s family',
        desc: ['Turkey is one of En\'s family too, and keeps to the mansion\'s ground floor.'],
        tasks: [item('dorohedoro:turkey_mask', 1)], rewards: [xp(100)] },
      { q: 153, x: 4, y: -1, deps: [151], optional: true, icon: 'dorohedoro:shin_mask',
        title: 'Shin\'s Heart Mask', subtitle: 'Optional: En\'s cleaner',
        desc: ['Shin and Noi are En\'s cleaners, the strongest of his family. They keep high up in the mansion.'],
        tasks: [item('dorohedoro:shin_mask', 1)], rewards: [levels(2)] },
      { q: 154, x: 4, y: 1, deps: [152], optional: true, icon: 'dorohedoro:noi_mask',
        title: 'Noi\'s Mask', subtitle: 'Optional: Shin\'s partner',
        desc: ['Noi is the bigger and the tougher of the two cleaners.'],
        tasks: [item('dorohedoro:noi_mask', 1)], rewards: [levels(2)] },
      { q: 155, x: 6, y: 0, deps: [153, 154], optional: true, shape: 'hexagon', icon: 'dorohedoro:en_mask',
        title: 'En\'s Mask', subtitle: 'Optional: the boss himself',
        desc: ['En runs the family from his mansion.'],
        tasks: [item('dorohedoro:en_mask', 1)], rewards: [levels(4)] },
      { q: 156, x: 0, y: 4, deps: [68], optional: true, icon: 'dorohedoro:beelzebub_mask',
        title: 'Beelzebub\'s Mask', subtitle: 'Optional: a Devil\'s spare',
        desc: ['The Devils don\'t give up their masks, but the Devils\' Hall keeps spares in its chests: Beelzebub\'s, Moroku\'s and Duston\'s.'],
        tasks: [item('dorohedoro:beelzebub_mask', 1)], rewards: [xp(120)] },
      { q: 157, x: 2, y: 4, deps: [68], optional: true, icon: 'dorohedoro:moroku_mask',
        title: 'Moroku\'s Luchador Mask', subtitle: 'Optional: a Devil\'s spare',
        desc: ['A spare of Moroku\'s wrestling mask turns up in the Devils\' Hall chests now and then.'],
        tasks: [item('dorohedoro:moroku_mask', 1)], rewards: [xp(120)] },
      { q: 158, x: 4, y: 4, deps: [68], optional: true, icon: 'dorohedoro:duston_mask',
        title: 'Duston\'s Hood', subtitle: 'Optional: a Devil\'s spare',
        desc: ['A spare of Duston\'s hood turns up in the Devils\' Hall chests now and then.'],
        tasks: [item('dorohedoro:duston_mask', 1)], rewards: [xp(120)] },
    ],
  },
  {
    // The Sorcerers' World generates vanilla overworld biomes (worldgen/SorcererVanillaBiomeSource); the Hole and Hell
    // have none of them, so each of these tasks can only be done there. The Hydra Forest (dark forest) is quest 27.
    n: 16, file: 'dorohedoro_sorcerers_lands', icon: 'minecraft:oak_sapling',
    title: 'Across the Sorcerers\' World',
    quests: [
      { q: 160, x: 0, y: 0, shape: 'gear', deps: [26], icon: 'minecraft:short_grass',
        title: 'Plains', subtitle: 'Open country',
        desc: ['The Sorcerers\' World has every kind of country the Hole lacks: grassland, forest, desert, jungle and mountain, under clean air.',
          '', 'Every sapling you bring home is a tree the Hole doesn\'t have.'],
        tasks: [biome('minecraft:plains', 'Visit the Plains')], rewards: [give('minecraft:oak_sapling', 2)] },
      { q: 161, x: 2, y: -2, deps: [160], icon: 'minecraft:oak_log',
        title: 'Forest', subtitle: 'Oak and birch',
        desc: ['Oak and birch grow together here.'],
        tasks: [biome('minecraft:forest', 'Visit the Forest')], rewards: [give('minecraft:birch_sapling', 2)] },
      { q: 162, x: 4, y: -2, deps: [161], icon: 'minecraft:spruce_log',
        title: 'Taiga', subtitle: 'Spruce and berries',
        desc: ['Spruce woods, with sweet berry bushes on the ground and wolves and foxes among the trees.'],
        tasks: [biome('minecraft:taiga', 'Visit the Taiga')], rewards: [give('minecraft:sweet_berries', 4)] },
      { q: 163, x: 6, y: -2, deps: [162], icon: 'minecraft:snowball',
        title: 'Snowy Plains', subtitle: 'Clean snow',
        desc: ['Snow with no ash in it. Polar bears and rabbits live out here.'],
        tasks: [biome('minecraft:snowy_plains', 'Visit the Snowy Plains')], rewards: [xp(50)] },
      { q: 164, x: 2, y: 2, deps: [160], icon: 'minecraft:cactus',
        title: 'Desert', subtitle: 'Sand and cactus',
        desc: ['Sand, sandstone and cactus. Bring water.'],
        tasks: [biome('minecraft:desert', 'Visit the Desert')], rewards: [give('minecraft:cactus', 2)] },
      { q: 165, x: 4, y: 2, deps: [164], icon: 'minecraft:acacia_log',
        title: 'Savanna', subtitle: 'Acacia country',
        desc: ['Flat-topped acacia trees over dry grass.'],
        tasks: [biome('minecraft:savanna', 'Visit the Savanna')], rewards: [give('minecraft:acacia_sapling', 2)] },
      { q: 166, x: 4, y: 0, deps: [167], icon: 'minecraft:jungle_log',
        title: 'Jungle', subtitle: 'Cocoa and melons',
        desc: ['Tall jungle trees hung with cocoa pods, and wild melons on the ground.'],
        tasks: [biome('minecraft:jungle', 'Visit the Jungle')], rewards: [give('minecraft:jungle_sapling', 2)] },
      { q: 167, x: 2, y: 0, deps: [160], icon: 'minecraft:lily_pad',
        title: 'Swamp', subtitle: 'Slime country',
        desc: ['Shallow water and lily pads. At night, slimes come out here.'],
        tasks: [biome('minecraft:swamp', 'Visit the Swamp')], rewards: [xp(60)] },
      { q: 168, x: 4, y: 4, deps: [164], icon: 'minecraft:terracotta',
        title: 'Badlands', subtitle: 'Colored clay and gold',
        desc: ['Bands of colored terracotta, and more gold ore near the surface than anywhere else.'],
        tasks: [biome('minecraft:badlands', 'Visit the Badlands')], rewards: [xp(60)] },
      { q: 169, x: 4, y: -4, deps: [161], icon: 'minecraft:cherry_log',
        title: 'Cherry Grove', subtitle: 'Pink blossom',
        desc: ['Cherry trees in bloom on the high meadows.'],
        tasks: [biome('minecraft:cherry_grove', 'Visit the Cherry Grove')], rewards: [give('minecraft:cherry_sapling', 2)] },
      { q: 170, x: 8, y: -2, deps: [163], icon: 'minecraft:emerald_ore',
        title: 'Jagged Peaks', subtitle: 'The high mountains',
        desc: ['Snow-capped stone peaks. Emerald ore hides in mountain stone.'],
        tasks: [biome('minecraft:jagged_peaks', 'Visit the Jagged Peaks')], rewards: [xp(80)] },
      { q: 171, x: 6, y: 0, deps: [166], optional: true, icon: 'minecraft:red_mushroom_block',
        title: 'Mushroom Fields', subtitle: 'Optional: an island far out at sea',
        desc: ['Rare islands of mycelium and giant mushrooms, where mooshrooms graze and no monsters spawn.'],
        tasks: [biome('minecraft:mushroom_fields', 'Visit the Mushroom Fields')], rewards: [levels(2)] },
    ],
  },
  {
    // Vanilla milestones, with where the Hole supplies them: the Hole's biomes carry vanilla's default ores, extra
    // emeralds and lava springs (datagen/HoleBiomeData); the militia's shields and armor are in entity/MilitiaTrades.
    n: 17, file: 'dorohedoro_getting_by', icon: 'minecraft:iron_pickaxe',
    title: 'Getting By',
    quests: [
      { q: 180, x: 0, y: 0, shape: 'gear', deps: [1], icon: 'minecraft:white_bed',
        title: 'A Bed of Your Own', subtitle: 'Nights are dangerous',
        desc: ['The streets are dark at night, and monsters come out. A bed lets you sleep through the night and sets where you wake up.',
          '', 'Four Scrap Rat Fur make a White Wool. Three wool and three planks make a bed.'],
        tasks: [adv('minecraft:adventure/sleep_in_bed', 'Sleep in a bed')], rewards: [give('minecraft:bread', 3)] },
      { q: 181, x: 2, y: 0, deps: [2], icon: 'minecraft:iron_ingot',
        title: 'Iron', subtitle: 'From ore or from scrap',
        desc: ['Iron Ore lies in the stone under the city, as it does anywhere. Smelted Scrap Metal gives iron nuggets, and nine nuggets make an ingot.'],
        tasks: [adv('minecraft:story/smelt_iron', 'Smelt an iron ingot')], rewards: [xp(40)] },
      { q: 182, x: 4, y: -2, deps: [181], icon: 'minecraft:iron_pickaxe',
        title: 'An Iron Pickaxe', subtitle: 'For the deeper ores',
        desc: ['An iron pickaxe mines diamonds and gold. A Burrower Claw stands in for one of its three ingots.'],
        tasks: [adv('minecraft:story/iron_tools', 'Make an iron pickaxe')], rewards: [give('minecraft:torch', 8)] },
      { q: 183, x: 4, y: 0, deps: [181], icon: 'minecraft:iron_chestplate',
        title: 'Armor', subtitle: 'Iron on your back',
        desc: ['Make or buy any piece of iron armor. Militia members of the Old Guard sell iron helmets and chestplates to people they trust.'],
        tasks: [adv('minecraft:story/obtain_armor', 'Get a piece of iron armor')], rewards: [xp(60)] },
      { q: 184, x: 6, y: 0, deps: [183], icon: 'minecraft:shield',
        title: 'Shield', subtitle: 'Block an arrow',
        desc: ['Block an arrow or another projectile with a shield. Militia captains and the Old Guard sell shields for 4 emeralds.'],
        tasks: [adv('minecraft:story/deflect_arrow', 'Block a projectile with a shield')], rewards: [xp(60)] },
      { q: 185, x: 4, y: 2, deps: [181], icon: 'minecraft:lava_bucket',
        title: 'Lava', subtitle: 'Fuel and danger',
        desc: ['Lava springs leak from the stone under the city. Fill an iron bucket with it: a bucket of lava smelts a hundred items in a furnace.'],
        tasks: [adv('minecraft:story/lava_bucket', 'Fill a bucket with lava')], rewards: [xp(50)] },
      { q: 186, x: 6, y: -2, deps: [182], icon: 'minecraft:diamond',
        title: 'Diamonds', subtitle: 'Deep under the city',
        desc: ['Diamonds lie deep in the deepslate under the Hole, as they do elsewhere.'],
        tasks: [adv('minecraft:story/mine_diamond', 'Mine a diamond')], rewards: [xp(80)] },
      { q: 187, x: 6, y: 2, deps: [185], icon: 'minecraft:obsidian',
        title: 'Obsidian', subtitle: 'Water on lava',
        desc: ['Pour water over still lava to make obsidian, and mine it with a diamond pickaxe.'],
        tasks: [adv('minecraft:story/form_obsidian', 'Make obsidian')], rewards: [xp(50)] },
      { q: 188, x: 8, y: 0, deps: [186, 187], shape: 'hexagon', icon: 'minecraft:enchanting_table',
        title: 'Enchanting', subtitle: 'Diamonds, obsidian and a book',
        desc: ['Two diamonds, four obsidian and a book make an Enchanting Table. Enchant any item at it.'],
        tasks: [adv('minecraft:story/enchant_item', 'Enchant an item')], rewards: [levels(3)] },
      { q: 189, x: 8, y: -2, deps: [186], icon: 'minecraft:diamond_chestplate',
        title: 'Diamond Armor', subtitle: 'The best a Hole dweller can wear',
        desc: ['Make any piece of diamond armor.'],
        tasks: [adv('minecraft:story/shiny_gear', 'Get a piece of diamond armor')], rewards: [xp(100)] },
      { q: 190, x: 2, y: 3, deps: [180], icon: 'minecraft:wheat_seeds',
        title: 'Planting', subtitle: 'Food that grows',
        desc: ['The Outskirts have small farms. Plant any seed: wheat makes bread and gyoza wrappers, and carrots and potatoes go into gyoza filling.'],
        tasks: [adv('minecraft:husbandry/plant_seed', 'Plant a seed')], rewards: [give('minecraft:potato', 3)] },
      { q: 191, x: 2, y: -3, deps: [180], icon: 'minecraft:iron_sword',
        title: 'First Kill', subtitle: 'Monsters in the streets',
        desc: ['Kill any monster. To reach its second stage, the militia needs 20 monsters killed in the Hole.'],
        tasks: [adv('minecraft:adventure/kill_a_mob', 'Kill a monster')], rewards: [give('minecraft:cooked_beef', 2)] },
      { q: 192, x: 0, y: -2, deps: [1], icon: 'minecraft:stone_pickaxe',
        title: 'Stone Tools', subtitle: 'Better than wood',
        desc: ['Dig down through the paving to the stone under the city and make a stone pickaxe: iron ore needs one. Zinc, sulfur and salt come out with any pickaxe.'],
        tasks: [adv('minecraft:story/upgrade_tools', 'Make a stone pickaxe')], rewards: [give('minecraft:torch', 4)] },
      { q: 193, x: 4, y: -4, deps: [191], icon: 'minecraft:bow',
        title: 'Take Aim', subtitle: 'A bow from the hunters',
        desc: ['Shoot an arrow. Militia hunters sell a bow for 2 emeralds and sixteen arrows for 1.'],
        tasks: [adv('minecraft:adventure/shoot_arrow', 'Shoot an arrow')], rewards: [give('minecraft:arrow', 8)] },
      { q: 194, x: 6, y: -4, deps: [193], icon: 'minecraft:crossbow',
        title: 'Crossbow', subtitle: 'For friends of the hunters',
        desc: ['Fire a crossbow. Militia hunters who like you sell one for 3 emeralds.'],
        tasks: [adv('minecraft:adventure/ol_betsy', 'Shoot a crossbow')], rewards: [xp(60)] },
      { q: 195, x: 0, y: 3, deps: [180], icon: 'minecraft:fishing_rod',
        title: 'Fishing', subtitle: 'Food from the canals',
        desc: ['Three sticks and two string make a fishing rod. Cast it into any water, the canals of Canalside included, and catch a fish.'],
        tasks: [adv('minecraft:husbandry/fishy_business', 'Catch a fish')], rewards: [give('minecraft:string', 2)] },
      { q: 196, x: 4, y: 4, deps: [190], icon: 'minecraft:wheat',
        title: 'Livestock', subtitle: 'The Outskirts\' pens',
        desc: ['Cows, sheep, pigs, chickens and rabbits live in the Outskirts. Feed two of a kind to breed them: wheat for cows and sheep, carrots for pigs, seeds for chickens.'],
        tasks: [adv('minecraft:husbandry/breed_an_animal', 'Breed two animals')], rewards: [give('minecraft:wheat', 6)] },
      { q: 197, x: 6, y: -1, deps: [182], icon: 'dorohedoro:pipe_wrench',
        title: 'Pipe Wrench', subtitle: 'A plumber\'s weapon',
        desc: ['Three Iron Ingots and a Stick make a Pipe Wrench. It hits as hard as an iron sword, but swings slower.'],
        tasks: [item('dorohedoro:pipe_wrench', 1)], rewards: [xp(50)] },
    ],
  },
  {
    // Lots of the city plan, not registered structures: worldgen/city/LandmarkVisits grants these hidden markers while a
    // player stands on the lot at street level, where the painter really built the landmark. Canon notes: the doc comments
    // of worldgen/hole/HoleHungryBug, HoleHospital, HoleDepartmentStore, HoleCouncil, HoleManor, HoleTortureSquare,
    // HoleShrineGate, HoleMilitiaRuin and HoleGuardPost; worldgen/city/CrossEyeCamp56 and MilitiaPost57.
    n: 18, file: 'dorohedoro_hole_landmarks', icon: 'minecraft:target',
    title: 'Landmarks of the Hole',
    quests: [
      { q: 200, x: 0, y: 0, shape: 'gear', deps: [1], icon: 'minecraft:target',
        title: 'Hungry Bug', subtitle: 'Nikaido\'s gyoza restaurant',
        desc: ['A narrow, dirty building with meat hung in the window and HUNGRY BUG on the sign over the door. Nikaido cooks gyoza here, and Caiman eats them at the counter.',
          '', 'It stands on the north side of the plaza at the very middle of the city, around 0, 0.'],
        tasks: [adv('dorohedoro:landmarks/hungry_bug', 'Stand at Hungry Bug')], rewards: [give('dorohedoro:gyoza', 3)] },
      { q: 201, x: 2, y: -3, deps: [200], icon: 'minecraft:red_bed',
        title: 'Central Hospital', subtitle: 'The Magic Victim Ward',
        desc: ['Five stories of patched concrete with a huge 病 painted on its end walls. Dr. Vaux runs its Magic Victim Ward, for people hurt or changed by magic.',
          '', 'The city keeps one landmark in every stretch of about a thousand blocks: a hospital, a department store, a manor, a Torture Square or a Lake of Refuse. Expect to travel.'],
        tasks: [adv('dorohedoro:landmarks/hospital', 'Stand at the Central Hospital')], rewards: [give('dorohedoro:medical_bandage', 2)] },
      { q: 202, x: 2, y: -1, deps: [200], icon: 'minecraft:emerald',
        title: 'Central Department Store', subtitle: 'The city\'s new building',
        desc: ['A tall block that glows amber at night, with broad steps under a deep canopy. The city put it up a few years ago, on land reclaimed from the Lake of Refuse.'],
        tasks: [adv('dorohedoro:landmarks/department_store', 'Stand at the Central Department Store')], rewards: [xp(60)] },
      { q: 203, x: 4, y: -1, deps: [202], icon: 'minecraft:paper',
        title: 'Neighborhood Council', subtitle: 'The record of the dead',
        desc: ['The Council keeps the record of the dead who come back as zombies. It runs the funerals and the numbered plates the dead are buried with. It stands next door to a department store.'],
        tasks: [adv('dorohedoro:landmarks/neighborhood_council', 'Stand at the Neighborhood Council')], rewards: [give('minecraft:paper', 4)] },
      { q: 204, x: 2, y: 1, deps: [200], icon: 'minecraft:bamboo',
        title: 'Kasukabe\'s Manor', subtitle: 'An old traditional house',
        desc: ['Kasukabe\'s old traditional house: wooden walls and posts, sliding doors, and a front door left unlocked. A laboratory is inside.'],
        tasks: [adv('dorohedoro:landmarks/kasukabe_manor', 'Stand at Kasukabe\'s manor')], rewards: [give('minecraft:glass_bottle', 3)] },
      { q: 205, x: 2, y: 3, deps: [200], icon: 'minecraft:mud',
        title: 'Lake of Refuse', subtitle: 'Dark water and junk',
        desc: ['A bowl of dark water ringed by refuse.'],
        tasks: [adv('dorohedoro:landmarks/lake_of_refuse', 'Stand at a Lake of Refuse')], rewards: [xp(50)] },
      { q: 206, x: 4, y: 3, deps: [200], icon: 'minecraft:bone_block',
        title: 'Torture Square', subtitle: 'Now a baseball field',
        desc: ['The old militia tortured and killed sorcerers here, in public. Since the militia was wiped out it has been a baseball field.'],
        tasks: [adv('dorohedoro:landmarks/torture_square', 'Stand in the Torture Square')], rewards: [xp(60)] },
      { q: 207, x: 6, y: 3, deps: [206, 50], icon: 'dorohedoro:militia_record',
        title: 'The Militia\'s Ruin', subtitle: 'Its burned headquarters',
        desc: ['Beside a Torture Square stand the burned ruins of the old militia\'s headquarters. Militia Records survive among them.'],
        tasks: [adv('dorohedoro:landmarks/militia_ruin', 'Stand in the militia\'s ruin')], rewards: [xp(80)] },
      { q: 208, x: 4, y: 5, deps: [200, 50], icon: 'dorohedoro:militia_spear',
        title: 'Guard Post', subtitle: 'One of the old militia\'s posts',
        desc: ['A walled yard with spears and skulls still at its gate, a sentry box and a two-story post. The neighbors have kept it since the militia fell.'],
        tasks: [adv('dorohedoro:landmarks/guard_post', 'Stand in a guard post')], rewards: [xp(50)] },
      { q: 209, x: 6, y: 5, deps: [208, 52], icon: 'minecraft:yellow_banner',
        title: 'Militia Post', subtitle: 'The rebuilt militia\'s garrison',
        desc: ['A walled yard under yellow banners, with a barracks and a quartermaster\'s stall. The rebuilt militia keeps a garrison here.'],
        tasks: [adv('dorohedoro:landmarks/militia_post', 'Stand in a militia post')], rewards: [xp(60)] },
      { q: 210, x: 4, y: -3, deps: [200], icon: 'minecraft:campfire',
        title: 'Cross-Eye Camp', subtitle: 'The gang\'s red cross',
        desc: ['A walled camp of rusted sheet with the gang\'s red cross painted by its gate, a fire in the middle and lean-tos along the back wall. The gang turns up the first time someone comes near.'],
        tasks: [adv('dorohedoro:landmarks/cross_eyes_camp', 'Stand in a Cross-Eye camp')], rewards: [xp(60)] },
      { q: 211, x: 6, y: 0, deps: [201, 202, 204], shape: 'hexagon', icon: 'minecraft:chain',
        title: 'Migimaru-Hole', subtitle: 'A gate hung with corpses',
        desc: ['On the city\'s east side, the way into Migimaru-Hole runs under a row of huge shrine gates with corpses hanging over them. It is rarer than the other landmarks.'],
        tasks: [adv('dorohedoro:landmarks/migimaru_gate', 'Stand under the Migimaru-Hole gate')], rewards: [levels(3)] },
    ],
  },
];

// ---- SNBT writer (FTB style: tabs, no commas between entries, typed numbers) ----
function snbt(value, indent = 0) {
  const pad = '\t'.repeat(indent);
  if (Array.isArray(value)) {
    if (value.length === 0) return '[ ]';
    if (value.every(v => typeof v === 'string')) {
      if (value.length === 1) return `[${snbt(value[0])}]`;
      return '[\n' + value.map(v => pad + '\t' + snbt(v)).join('\n') + '\n' + pad + ']';
    }
    return '[\n' + value.map(v => pad + '\t' + snbt(v, indent + 1)).join('\n') + '\n' + pad + ']';
  }
  if (value && typeof value === 'object' && value.__raw) return value.__raw;
  if (value && typeof value === 'object') {
    const keys = Object.keys(value).sort();
    return '{\n' + keys.map(k => `${pad}\t${/^[a-z_][a-z0-9_.]*$/i.test(k) ? k : JSON.stringify(k)}: ${snbt(value[k], indent + 1)}`).join('\n') + '\n' + pad + '}';
  }
  if (typeof value === 'string') return JSON.stringify(value);
  if (typeof value === 'boolean') return String(value);
  throw new Error('unsupported ' + value);
}
const D = n => ({ __raw: `${Number(n).toFixed(1)}d` });
const L = n => ({ __raw: `${n}L` });
const I = n => ({ __raw: `${n}` });
const stack = (id, count, components) => (components ? { components, count: I(count), id } : { count: I(count), id });

const lang = {};
const questIndex = new Map();
for (const ch of CHAPTERS) for (const q of ch.quests) questIndex.set(q.q, ch.n);

function buildTask(ch, q, t, i) {
  const id = taskId(ch.n, q.q, i);
  if (t.title) lang[`task.${id}.title`] = t.title;
  switch (t.type) {
    case 'item': {
      const out = t.count > 1 ? { id, type: 'item', item: stack(t.id, 1, t.components), count: L(t.count) } : { id, type: 'item', item: stack(t.id, 1, t.components) };
      // FTB 2101.1.x: none | fuzzy | strict. Set for items that carry data components (a Militia Record's number).
      if (t.match) out.match_components = t.match;
      return out;
    }
    case 'advancement': return { id, type: 'advancement', advancement: t.id, criterion: '' };
    case 'kill': return { id, type: 'kill', entity: t.id, value: L(t.count) };
    case 'biome': return { id, type: 'biome', biome: t.id };
    case 'structure': return { id, type: 'structure', structure: t.id };
    default: throw new Error(t.type);
  }
}
function buildReward(ch, q, r, i) {
  const id = rewardId(ch.n, q.q, i);
  switch (r.type) {
    case 'item': return { id, type: 'item', item: stack(r.id, r.count) };
    case 'xp': return { id, type: 'xp', xp: I(r.amount) };
    case 'xp_levels': return { id, type: 'xp_levels', xp_levels: I(r.amount) };
    default: throw new Error(r.type);
  }
}

fs.rmSync(OUT, { recursive: true, force: true });
fs.mkdirSync(path.join(OUT, 'chapters'), { recursive: true });
fs.mkdirSync(path.join(OUT, 'lang'), { recursive: true });

lang[`chapter_group.${GROUP_ID}.title`] = 'Dorohedoro: The Hole';
let total = 0;
CHAPTERS.forEach((ch, order) => {
  const cid = chapterId(ch.n);
  lang[`chapter.${cid}.title`] = ch.title;
  const quests = ch.quests.map(q => {
    total++;
    const id = questId(ch.n, q.q);
    lang[`quest.${id}.title`] = q.title;
    if (q.subtitle) lang[`quest.${id}.quest_subtitle`] = q.subtitle;
    lang[`quest.${id}.quest_desc`] = q.desc;
    const out = { id, x: D(q.x), y: D(q.y), tasks: q.tasks.map((t, i) => buildTask(ch, q, t, i)) };
    if (q.rewards?.length) out.rewards = q.rewards.map((r, i) => buildReward(ch, q, r, i));
    if (q.deps?.length) out.dependencies = q.deps.map(d => {
      if (!questIndex.has(d)) throw new Error('missing dependency ' + d);
      return questId(questIndex.get(d), d);
    });
    if (q.shape) out.shape = q.shape;
    if (q.optional) out.optional = true;
    if (q.icon) out.icon = { id: q.icon };
    return out;
  });
  const chapter = {
    default_hide_dependency_lines: false, default_quest_shape: '', filename: ch.file, group: GROUP_ID,
    icon: { id: ch.icon }, id: cid, order_index: I(order), quest_links: [], quests,
  };
  fs.writeFileSync(path.join(OUT, 'chapters', ch.file + '.snbt'), snbt(chapter) + '\n');
});

fs.writeFileSync(path.join(OUT, 'chapter_groups.snbt'), snbt({ chapter_groups: [{ id: GROUP_ID }] }) + '\n');
// Book settings for a standalone book (a modpack, or a world with no quest book yet). Merging into an existing book
// never touches that book's own data.snbt.
fs.writeFileSync(path.join(OUT, 'data.snbt'), snbt({
  default_autoclaim_rewards: 'disabled', default_consume_items: false, default_quest_disable_jei: false,
  default_quest_shape: 'circle', default_reward_team: false, detection_delay: I(20), disable_gui: false,
  drop_book_on_death: false, drop_loot_crates: false, emergency_items_cooldown: I(300), fallback_locale: 'en_us',
  grid_scale: D(0.5), hide_excluded_quests: false, icon: { id: 'dorohedoro:artificial_door_core' }, lock_message: '',
  pause_game: false, progression_mode: 'flexible', show_lock_icons: false, verify_on_load: false, version: I(13),
}) + '\n');
// FTB does not care about key order; sorting keeps diffs readable.
const langOut = '{\n' + Object.keys(lang).sort().map(k => `\t${k}: ${Array.isArray(lang[k]) ? snbt(lang[k], 1) : snbt(lang[k])}`).join('\n') + '\n}\n';
fs.writeFileSync(path.join(OUT, 'lang', 'en_us.snbt'), langOut);
// The install command reads this list to know which files are ours.
fs.writeFileSync(path.join(OUT, 'manifest.txt'), ['chapter_groups.snbt', ...CHAPTERS.map(c => 'chapters/' + c.file + '.snbt'), 'lang/en_us.snbt', 'data.snbt'].join('\n') + '\n');
console.log(`wrote ${CHAPTERS.length} chapters, ${total} quests, ${Object.keys(lang).length} lang entries to ${OUT}`);
