# Landmark audit against the architecture directive

**Date:** 2026-12-02. **Branch:** `hell-integration`. **Standard:** `docs/ARCHITECTURE_QUALITY_DIRECTIVE.md`.

**Grades:**
- **Meets:** passes every point of the directive, with in-game proof.
- **Partial:** recognisable and usable, but gaps are listed.
- **Fails:** a shell, an empty hall, not canon, or not reachable.
- **Unchecked:** not re-examined against this directive yet, so no grade is claimed.

## Hell and Devil places

### Hell's Prison: Partial, now being raised (see `docs/hell/PRISON_WALKTHROUGH.md`)

Code: `worldgen/hell/HellPrison.java`.

**What it has:**
- Rebuilt from the manga panel: drums, ramp, tower with the gallows frame, pipes, and top works.
- Interiors: four drum rooms, an entry hall, three cell galleries and a control room. Loot and signs are in place.

**Gaps found:**
- The tower read as an office block: white bands every floor, and a thin frame lost among them.
- A square blackstone pad sat under everything, so it didn't meet the ground.
- The drums opened only at their feet, below the deck, with no path to them from the ramp.
- The galleries had no stair, only one ladder, and no proof every room could be reached.
- No NPCs.

**Placement:** canon puts the prison *near* Hell. **[INTERPRETATION]** The mod's Hell dimension holds Hell and its
outer lands. The prison generates only in the outer biomes (the Wastes and the Soul Flats), never in the Horns, the
Devils' heartland.

### The Store: Partial

Code: `worldgen/hell/HellStore.java`.

**What it has:**
- Matches the panel: a pale one-storey shop on a mound, with a sign box, a cross and a dish.
- Inside: a shop floor, a back room and a cellar.

**Fixed today:**
- The walls read salmon under Hell's light; they are now calcite.
- The sign box was a black slab; it is now pale.

**Gaps:**
- No shopkeeper NPC (the Store is a named Devil in canon).
- The surroundings are thin.

### Devil Church: Partial, now inside En's Mansion

Code: `worldgen/hell/HellChurch.java`.

**What it has:**
- The exterior matches the wiki image: the timbered house, tower, dark block and steel wall.
- Inside: the nave, an altar and quarters.

**Gaps:**
- It used to generate on its own in Sorcerers' World towns. Since 2026-12-02 it stands inside En's Mansion [CANON]
  and no longer generates alone.
- Its Hell Door is in the basement, and the En Family Door (to the Hole) stands behind it, both real realm doors
  (2026-12-02). Both still have to move with the church into the En estate.

### The Devils' Hall: Built [RECON]

Code: `worldgen/hell/HellPartyHall.java`.

It is the Devils' social place: their parties and dancing are [CANON], the building is [RECON].

**What it has:**
- A reception, a stage, a bar, a dance floor, a dining room, a lounge, a kitchen with fryers (Devils like salty,
  greasy food [CANON]), and Beelzebub's mask workshop.
- The six named Devils and six lesser ones at their places.
- Party chests that can hold Moroku's, Beelzebub's and Duston's masks.

**Tested:** the Hell tour's census (fryers, masks, chests) and the Devils at home. Screenshots are in
`docs/evidence/hell/cast/`.

**Gaps:**
- The forecourt's edge meets Hell's natural overhangs.

### The Devil Exam grounds: Built [RECON]

Code: `worldgen/hell/HellExamGrounds.java`. The training is [CANON], the plan of the place is [RECON]. See
`docs/DEVIL_EXAM.md`.

**What it has:**
- A yard with a track, weights and the rules on a notice board; a dormitory of ten beds; graves without names.
- The giant bats' roost, open to the air, with beams low enough to reach.
- A Devil Church as canon describes it: patched and mostly black, a steel wall in front with inverted crosses, and a
  40-block climb to a terrace where the fruit trees grow.
- The floor is level with the ground outside the gate, and the land round the walls is shaped to meet it.

### Not built yet

- The Black House (moving).
- Chidaruma's places.

## Sorcerers' World

### Settlement buildings: Partial

Code: `worldgen/sorcerer/SorcererBuildings.java`. There are 15 original types plus the converted Victorian Exchange.

**What it has:**
- Every type has a furnished, usable interior, with villagers.

**Gaps against the directive:**
- The palette leans light. The directive wants dark masonry, elaborate roofs, towers and ornate windows.
- There is no wealth contrast between districts.
- Canon places: En's Mansion is built (a walled city, see below); Mastema, Zagan and Berith are still missing.

### Not built yet

- ~~En's Mansion and its grounds~~: first build done 2026-12-02 (see `docs/sorcerers-world/EN_MANSION_PLAN.md`,
  "Built"). Since the second pass the same day it is a 208-block walled city with two rings of streets, the Blue Night
  ground and the Black House, terrace houses on the palace, the whole palace reachable on foot, the En Family's goons,
  the door's timetable and its own loot. Still lacking: named characters and the festival event itself.
- Hydra Forest settlements.
- Cross-Eyes hideouts in this realm.

## The Hole

### Hungry Bug: Unchecked, likely Fails on fidelity

Code: `worldgen/city/Landmarks.hungryBug`.

**What it has:**
- A generic two-storey `Tower` with a dining room, a kitchen counter, a yellow sign band and a green awning.

**Gaps:**
- It isn't drawn from canon references.
- It needs a research pass, as the Prison had.

### Hospital, tenements, warehouses, factories, the Lake of Refuse, sewers: Unchecked

**What they have:**
- They come from the city generator (`worldgen/city/*`).
- Earlier passes give them interiors (`docs/PASS15`, `PASS35`, `PASS39`, `PASS55`–`PASS70`).

**Not done:**
- None has been compared with canon references or graded against this directive yet.

## Order of work

1. **Hell's Prison:** first to reach the standard, with a walkthrough. This is in progress.
2. **En's Mansion and grounds, with the Devil Church and its Hell door:** research the references first.
3. **Hungry Bug:** a research rebuild.
4. **The Store:** surroundings, and the Store himself as an NPC.
5. The rest, grade by grade.
