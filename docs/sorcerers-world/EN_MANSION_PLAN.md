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

`worldgen/sorcerer/EnMansion.java` (the inner ward and palace), `EnPalaceTop.java` (the top of the palace) and
`EnCity.java` (the city round it), generated as the `en_mansion` landmark structure
(`worldgen/structure/en_mansion.json`, `structure_set/en_mansions.json`). At most one per 64-chunk region, never
within 16 chunks of a town, in settlement biomes. The standalone Devil Church no longer generates: it stands inside the
estate. The structure's start chunk sits near the city's centre (`Landmark.offset`), so the whole 208-block city stays
within a structure start's 8-chunk reach.

**References used:**
- the manga panel (`reference/en_manor_manga_panel.jpg`): pale stacked blocks, rows of small dark windows, obelisks,
  ducts, smoke, and the draped figure in front;
- an anime frame (`reference/en_mansion_anime_spires.jpg`, an establishing shot from the 2020 anime). Reviews of
  episode 11 mention "the spires of En's estate". [INTERPRETATION] I read this frame as the estate, but no caption
  names it.

**What it has** (a 208 × 208 walled city, about 104 tall at the great spire):
- **The city** [CANON: it holds "a large city": houses, cafés, parks, storage; RECON: the plan]:
  - an outer wall, twelve high and crenellated, with sixteen towers and spires, and a great gate on the north side
    (pointed arch, raised portcullis, obelisks, signs, two guards);
  - a ring street and an inner boulevard, kerbed and lamp-lit, with the avenue running from the great gate to the
    inner ward's gate across both;
  - both rings lined on all four sides with the Sorcerers' World's own buildings (townhouses, tenements, eateries, mask
    shops, smoke parlours, workshops, a clinic, villas, market stalls, gardens), with lanes through the inner rows.
    Their residents are thinned to one building in three.
- **The Blue Night festival ground** on the south side [CANON: every four years, three days; carnival game tents,
  shows and food stands; RECON: this standing set-up between festivals]: eight blue-and-white game tents (targets,
  fortunes, ring toss, prizes), a curtained stage with benches, ten food stands, picnic tables, soul-lantern posts.
- **The Black House** on the festival ground [CANON: where partners sign their contracts, and Chidaruma opens their
  chests]: black stone, a dark spire, the signing table, the partners' chests on a dais.
- **The inner ward**, walled, with its own gate: the avenue, plaza, lanes, the park with its pond and three giant
  mushrooms [RECON: En's magic], the west and east rows, the draped figure [CANON: in the panel, unexplained].
- **The palace:**
  - four stacked tiers of pale sandstone, banded at every floor, with rows of small black windows, pilasters, ducts
    with collars, chimneys with smoke;
  - **small houses packed on the first and second tiers' terraces** [CANON: "hundreds of buildings over its
    outside"], against the wall of the tier above, a walk left along each parapet;
  - obelisk spires on every terrace, two cross-topped obelisks at the door, and the great spire with a gold cross
    [CANON look; RECON layout].
- **Inside:**
  - a seven-storey atrium with galleries, chandeliers and a giant mushroom in a pool;
  - ground floor: the vestibule, the goons' guardroom, the bookings office, kitchens, the dining hall, En's reception
    room (dais, throne, banners, mushrooms), a strongroom and En's study;
  - upper floors: officers' quarters, the film room ("MY YOUTH IN HELL") [CANON: En's film], a library, the stores,
    the ballroom with doors to the terraces, and guest floors;
  - **the top, all on foot** [RECON]: the atrium's stairs carry on through the third tier (En's private apartments,
    the officers' lounge) to a stair head-house on its roof that opens into the fourth tier (the meeting room, the map
    room); two flights there reach the roof deck; a spiral stair inside the great spire climbs to its gallery of arches.
    The third tier's hall has doors out onto the second terrace, and the fourth tier onto the third's roof.
- **The Devil Church** with its Hell Door, in the north-east of the inner ward.
- **The En Family Door** in its own gatehouse on the east lane: the door on a dais, the doorman's desk and ledger,
  the timetable board, benches.
- **The timetable** [CANON: guarded and timetabled by goons; RECON: the hours]: the door opens for departures in three
  slots a day by the world's clock, morning (06:00-09:00), noon (12:00-14:00) and dusk (18:00-20:00). Outside them it
  stays shut and says when it next opens; the doorman says the same. Coming back from the Hole is never refused
  (`portal/EnFamilyDoor`).
- **The En Family's goons** (`entity/EnGoonEntity`, a new NPC): guards with swords at the gates, the palace door,
  the vestibule, the guardroom, the reception room and the festival ground; stewards in the bookings office, the
  kitchens, the officers' floor and the film room; the doorman at the En Family Door. They keep to their posts, look at
  whoever comes near, answer when spoken to, and fight back together if one is struck. They never spawn naturally
  (no mob spam); a spawn egg makes more. Their look is [RECON]: the family's dark suits and ties, a plain pale cloth
  mask, a red mushroom pin; skins from `tools/ui/gen-en-goons.mjs`.
- **Loot** (`loot_table/chests/en_mansion/`): the strongroom, En's private rooms, the officers, the bookings office,
  the kitchens, the goons, the Black House and the festival's prizes, each holding what that room would. Smoke goods
  stay scarce; a Door Linking Key is a rare find in the strongroom.

**Tested** (Hell tour, `HellClientQa.mansion`, on a fresh world):
- the build census of the inner ward and of the city;
- the goons at their posts, by role;
- a survival-movement walk from under the great gate that reaches 36 places: the rings, a lane, the festival ground, a
  game tent, the Black House, every floor of the palace, both terraces, the third tier's roof, the roof deck and the
  great spire's gallery;
- the En Family Door shut at 10:00, and at noon taking a player to the Hole;
- screenshots in `docs/evidence/sorcerers-world/`.

**En's family** (`entity/CastEntity`) live in the palace. En holds court in the reception room, Shin and Noi are in
the lounge, Ebisu and Fujita at dinner, Turkey in the kitchen, and Kikurage follows En and mends the family. Each wears
their canon mask, and drops it as a wearable helmet when they fall. Strike one and the family and the goons turn on you.
The Hell tour checks this (`CastClientQa`): the census, portraits, and the rally. Screenshots are in
`docs/evidence/sorcerers-world/cast/`.

**Still lacking:**
- **Named characters:** Chidaruma at the Black House. (En, Shin, Noi, Ebisu, Fujita, Turkey and Kikurage now live in
  the palace; see below.)
- **The festival itself:** the ground stands ready, but no Blue Night event runs yet (blue beetles, the contract
  ceremony, the three nights).

## Open research

These are needed before building:
- more mansion panels and anime frames (anime episodes 5–8 and 11);
- the estate's entrance;
- the courtyards;
- interiors (the Blue Night hall, En's office, the film room);
- the estate's ground plan, if it is ever shown.
