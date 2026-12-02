# En's Mansion: research and build plan

**Status:** first build done (2026-12-02), `worldgen/sorcerer/EnMansion.java`. See "Built" below for what it has and
what it still lacks.
**Tags:** [CANON] means a wiki or manga source is cited. [RECON] means a believable extension. [AU] means a deliberate
change, documented.

## Canon (researched 2026-12-02)

Sources:
- Dorohedoro wiki pages "En's Mansion", "Devil Church", "En Family Door" and "Blue Night Festival", read in the browser;
- the "EN'S MANOR..." panel, saved as `reference/en_manor_manga_panel.jpg`.

**What the mansion is:**
- [CANON] The En Family's home, a symbol of their power and their base of operations. Later it becomes the Cross-Eyes'
  headquarters, then is ransacked, and En vows revenge on his return.
- [CANON] It is "absolutely massive", easily able to hold a large city.
- [CANON] A humongous palace with hundreds of buildings over its outside. Inside are hundreds of small houses, cafés,
  parks, storage buildings, and the residence of every family member from top officers to goons.
- [CANON] Entrepreneurs of the Magic User World gather there hoping to sell to the family.

**What the panel shows:**
- A towering mass of stacked rectangular blocks, each studded with rows of small dark windows.
- Tall pointed spires like obelisks rising between them.
- Horizontal pipes and ducts, and smoke drifting out.
- Pale stone, cream-sepia in the colour print.
- It reads as a whole city stacked into one palace, not as a single manor house.

**What happens there:**
- [CANON] The **Blue Night Festival** comes every four years and lasts three days. Carnival game tents, shows and food
  stands are built on the estate. Blue beetles herald it. Partners sign their contracts in the **Black House**, where
  Chidaruma opens their chests.

**What stands on the estate:**
- [CANON] The **Devil Church** is "one of the many buildings inside En's Mansion", a place of Devil worship for the
  people living there. It has a basement under the nave, which Kaiman falls into.
- [CANON] The **En Family Door** is an artificial door to the Hole for family members who can't make their own. It is
  guarded and timetabled by En Family goons, and blood once leaked from it.

## The plan

### Distant view

- A palace-city of stacked pale blocks: several tiers of setback masses, each wall in rows of small windows.
- Obelisk spires between the tiers.
- Ducts running along the faces.
- It must read at render distance as the mansion in the panel.
- A **landmark-scale structure**, roughly 120 × 120 blocks and 80 tall, generated as its own structure: at most one per
  Sorcerers' World region, and never in a town.

### Street level

The estate is a city inside walls:
- a monumental gate on an approach avenue;
- inner lanes with small houses, cafés and storage buildings, made from the existing Sorcerers' World modules
  reskinned in the mansion's pale stone;
- a park with a pond;
- the **Devil Church** in its own yard: the current `HellChurch`, moved from towns into the estate;
- the **En Family Door** in a guarded gatehouse, timetable sign and goon posts included;
- a festival ground ready for the Blue Night (tents and stalls, [RECON] standing set-up).

### Interiors

- **The great hall:** the signature vertical interior. A multi-storey atrium inside the central block, with galleries
  on every floor [RECON].
- **En's reception room:** a throne-like chair and mushroom décor (En's magic).
- **Officers' quarters:** Shin and Noi, Ebisu, Fujita.
- **The film room [CANON]:** En makes a film about his youth in Hell.
- **Kitchens, storage and barracks for the goons.**

### NPCs

- Goons as guards: the existing militia or villager stand-ins, until named NPCs exist.
- Shopkeepers in the cafés.
- Named characters later, under the HakiCraft benchmark.

### Gameplay

- Loot in the officers' rooms.
- The En Family Door as a free door to the Hole: it needs the goons' timetable, so it opens at set times [RECON].
- The church's Hell Door to Hell [AU].
- Festival events, as a later phase.

## Done already (2026-12-02)

The Devil Church now has:
- the canon basement and broken floor;
- several inverted crosses on its steel wall;
- **its own Hell Door** in the basement [AU, the owner's request]. Realm travel uses the realm doors, never the old
  gate frames. Walk through it and you come out of a Hell Door in Hell, and that door leads back to the church
  (`portal/HellDoorLinks`), while every other Hell Door leads back to the Hole;
- a vestry chest of candles, offerings and bones beside it;
- **the En Family Door** behind the church [CANON: the family's own door to the Hole, kept under guard]: a real
  Sorcerers' Door to the Hole in a dark timber frame, with a porch, a guard's stool, a lantern and signs. Where it
  stands and how it looks are [RECON]. It moves into the gatehouse when the estate is built.

## Built (2026-12-02)

`worldgen/sorcerer/EnMansion.java`, generated as the `en_mansion` landmark structure
(`worldgen/structure/en_mansion.json`, `structure_set/en_mansions.json`). At most one per 64-chunk region, never
within 10 chunks of a town, in settlement biomes. The standalone Devil Church no longer generates: it stands inside the
estate.

**References used:**
- the manga panel (`reference/en_manor_manga_panel.jpg`): pale stacked blocks, rows of small dark windows, obelisks,
  ducts, smoke, and the draped figure in front;
- an anime frame (`reference/en_mansion_anime_spires.jpg`, an establishing shot from the 2020 anime). Reviews of
  episode 11 mention "the spires of En's estate". [INTERPRETATION] I read this frame as the estate, but no caption
  names it.

**What it has** (112 × 112, about 104 tall):
- **The wall:** a pale wall with a stone plinth and crenels, corner towers with spires, and a gatehouse with a pointed
  arch, a raised portcullis, obelisks and signs.
- **The grounds** [CANON: houses, cafés, parks, storage]:
  - the avenue, plaza, cross lane, side lanes and back lane, with lamp posts;
  - the park with its pond, benches, trees and three giant mushrooms [RECON: En's magic];
  - the west row: an eatery, townhouses, a mask shop, a smoke parlour and a clinic;
  - the east row: the goons' boarding house, a workshop, a tenement and a townhouse.
  - The rows are the existing Sorcerers' World buildings.
- **The draped figure** [CANON: in the panel, unexplained]: a ribbed tuff cone with a skull face, on the avenue axis.
- **The palace:**
  - four stacked tiers of pale sandstone, banded at every floor, with rows of small black windows, pilasters, ducts
    with collars, chimneys with smoke;
  - obelisk spires on every terrace;
  - two cross-topped obelisks at the door, and a great spire with a gold cross [CANON look; RECON layout].
- **Inside:**
  - a seven-storey atrium with galleries, chandeliers and a giant mushroom in a pool;
  - stairs up its west side, with guard rails, to the hall over it;
  - ground floor: the vestibule, the goons' guardroom, the bookings office, kitchens, the dining hall, En's reception
    room (dais, throne, banners, mushrooms), a strongroom and En's study;
  - upper floors: officers' quarters, the film room ("MY YOUTH IN HELL") [CANON: En's film], a library, the stores,
    the ballroom with doors to the terraces, and guest floors.
- **The Devil Church** with its Hell Door, in the north-east of the grounds.
- **The En Family Door** in its own gatehouse on the east lane: the door on a dais, the guards' desk and ledger, the
  timetable, benches.
- **People:** villagers as stand-ins: goons, a clerk, a cook and a cleric in the palace, plus the row buildings' own.
- **Loot:** the existing town tables.

**Tested** (Hell tour, `HellClientQa.mansion`):
- the build census;
- a survival-movement walk from the gate that reaches 22 places, the guest floors and the hall over the atrium
  included;
- the En Family Door taking a player to the Hole;
- screenshots in `docs/evidence/sorcerers-world/`.

**Still lacking:**
- **Scale:** canon's mansion holds "a city"; this is a walled block of about 12 buildings. A second ring of streets is
  the next step.
- **Fidelity:** the palace is one stacked mass. Canon's is "hundreds of buildings" over its outside.
- **The top:** the upper tiers past the hall over the atrium are reachable only by flying.
- **People:** no named characters or goon NPCs, only villagers.
- **The door's timetable:** the En Family Door has no opening times yet.
- **Loot:** no dedicated loot.
- **The Blue Night festival ground.**

## Open research

These are needed before building:
- more mansion panels and anime frames (anime episodes 5–8 and 11);
- the estate's entrance;
- the courtyards;
- interiors (the Blue Night hall, En's office, the film room);
- the estate's ground plan, if it is ever shown.
