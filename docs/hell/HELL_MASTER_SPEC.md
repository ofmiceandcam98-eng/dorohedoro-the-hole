# Hell dimension master spec (owner's brief, 2026-12-02, condensed)

The owner's full brief was given in chat on 2026-12-02. This is a faithful summary of its requirements, kept in the repo
so work can resume from it. Research findings are in `HELL_CANON_AUDIT.md`. The branch is `hell-integration`, in the
worktree `C:\dev\dorohedoro-hell`.

## Goal
A full Hell dimension that is unmistakably Dorohedoro's Hell, not a Nether reskin: supernatural, grotesque, surreal,
darkly comedic, ritualistic, oppressive and bizarre. A supernatural society ruled by Devils, not a monster biome.
It supports exploration, major landmarks, Devil-related progression, quests, rare important encounters, late or
endgame play, alternate-universe story, and integration with the rest of the mod.

## Rules
- Hell is not the Nether. The vanilla Nether can stay for normal progression; Hell is separate.
- Devils are not ordinary mobs: named or semi-distinct, with hierarchy and identity. No endlessly respawning generic
  Devils.
- Hell feels inhabited, with institutions, landmarks and a power structure.
- Horror and absurdity together: grotesque, funny, mundane and strange.
- Survival must work. Structures are explorable, progression functions, navigation works, loot matters, quests are
  playable and performance is acceptable.
- Art: everything looks like Mojang made it. No AI look, blur, photorealism or amateur textures.
- Never label alternate-universe content as canon. Never claim something is tested when it isn't.
- Don't just plan: build wherever possible.

## Look
- **Materials:** black stone, dark brick, iron and steel, rusted metal, bone details, fleshy materials where fitting,
  ritual masonry, industrial framework, butcher motifs, smoke vents, pipes, cages, chains, heavy doors, shrines,
  altars, warped silhouettes.
- **Atmosphere:** smoke, mist, vapour, oppressive light, unusual ambient sound, emptiness in places, cluttered
  grotesque detail in others, striking landmark silhouettes.
- **Architecture:** prison fortresses, Devil religious buildings, ceremonial halls, butcher industry, warped or
  impossible interiors, eerie shops, monumental structures, bizarre civic spaces, underground and vertical spaces.

## World generation
- **Terrain:** warped landforms, cliffs, jagged plateaus, abyssal drops, craters, winding paths, pits, industrial
  chasms, rock fields, monumental zones and raised landmasses. Hostile but traversable.
- **Biomes** (proposals, not canon), each with its own materials, props, atmosphere, structure pool and encounters:
  - Devil Wastes
  - Iron Prison Fields
  - Butcher District
  - Church Grounds
  - Chidaruma's Domain
  - Black House Influence Zone
  - Exam Grounds
  - Forgotten Devil Quarter
- **Traversal:** routes, paths and structure-linked navigation. Danger and mystery, not annoyance. Expeditions can
  return.

## Required landmarks
Each is a true destination with a full interior, purpose, progression, verticality, storytelling, a coherent palette,
encounters, loot, and generation logic. No empty shells or façades.
1. **Hell's Prison:** a large steel fortress with cells, control and surveillance rooms, heavy doors, discipline
   spaces and industrial oppression.
2. **The Store facility:** butcher-like and ritualised, with a cutting room, storage, processing, blades, a workshop,
   hidden chambers and lore. Not just a bloody dungeon.
3. **Devil Church:** a strong silhouette, altars, ceremonial halls and attendant Devils. Not a copy-pasted Gothic
   church.
4. **Black House:** a warped supernatural building with unusual interior behaviour, non-standard room arrangement,
   room-state changes or spatial tricks. The best believable approximation if true impossible geometry is too costly.
5. **Chidaruma's landmark:** high-tier, otherworldly, narratively significant. Chidaruma is not a casual boss.
6. **Devil Exam locations:** training, transformation and ritual chambers, trial arenas, holding and preparation rooms.
7. **Optional:** a Devil residential or social area, a market, an ancient shrine, a punishment facility, a vault, an
   absurd domestic space or kitchen, ritual gardens.

## People
- **Named Devils, in priority order:** Chidaruma, Store, Asu, Haru, Duston, Moroku, Beelzebub, GuraGura. Each needs
  the right look, unique behaviour, a place and context, personality, and lore.
- **Lesser entities** must fit Dorohedoro, never "Hell Zombie": malformed servants, butcher-made things, cursed
  remains, prison horrors, failed examinees, Black House anomalies, environmental threats.
- **NPC roles:** attendants, prison watchers, ritual servants, odd merchants, exam figures, lore NPCs, wanderers.

## Gameplay
- **Role:** advanced exploration, Devil lore progression, rare loot, mid-to-late quest content, transformation
  progression, and the main alternate-universe story.
- **Access:** a lore-compatible route, implemented. The Hell Gate Door already exists (crafted, Nether-style); add
  story or quest gating only if it fits.
- **Rewards:** meaningful ones: rare materials, unique equipment, Devil items, lore, transformation resources, rare
  masks, smoke items, access, utilities.
- **Danger:** comes from powerful entities, environments, navigation, hazards and rare high-risk zones. Not mob spam.

## FTB Quests
- **Chapters:** First Glimpse of Hell, Devil Society, Hell's Prison, Store, Devil Church, Black House, Devil Exam,
  Chidaruma.
- Every quest has real completion logic, useful rewards, prerequisites and ties to world or NPC state. No
  click-to-complete filler.

## Alternate-universe test
Every original addition must fit Dorohedoro, fit Hell, improve gameplay and be worth its cost.

## Technical
- **Target:** 1.21.1 NeoForge, integrated with the existing mod, FTB Quests, stable saves, acceptable performance.
- **Audit first:** dimension, doors, worldgen, structure placement, entities, NPCs, quests, saved data, networking,
  assets and any Hell placeholders. Don't overwrite working systems.
- **Test:** entry and return, chunk generation, structure placement and frequency, terrain fit, save and load, NPC
  spawning and behaviour, loot, quest progression, multiplayer where possible, performance on several seeds. Label
  anything untested.

## Deliverable documents (in `docs/hell/`)
`HELL_MASTER_PLAN.md`, `HELL_CANON_AUDIT.md`, `HELL_WORLDGEN_SPEC.md`, `HELL_STRUCTURE_CATALOG.md`,
`HELL_NPCS_AND_DEVILS.md`, `HELL_FTB_QUESTS.md`, `HELL_TEST_REPORT.md` and `CLAUDE_HANDOFF.md`, plus code, assets,
test notes and screenshots.

## Development order
1. Audit canon and source. **Done:** see `HELL_CANON_AUDIT.md`.
2. Foundation: entry, base terrain, biome identity (horn spires, the rain of the dead, craters, atmosphere).
3. Landmark MVP: at least one major landmark done properly (Hell's Prison, Devil Church or the Store facility).
4. Population: key Devils and encounter logic.
5. Quests: the first playable Hell FTB chapter.
6. Expansion: the Black House, Exam Grounds, Chidaruma's landmark, more regions.
7. Polish: visuals, balance, variety, navigation, performance.

## Final target
Entering Hell feels like stepping into a supernatural civilisation beyond ordinary reality, and the player thinks
"This is Dorohedoro's Hell", not "this is the Nether with another texture pack".
