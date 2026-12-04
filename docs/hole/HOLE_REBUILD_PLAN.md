# The Hole: rebuild to the standard of the Sorcerers' World and Hell

**Asked for (2026-12-02):** "a whole update to the hole that matches the level of quality and detail the sorcerers
world and hell has", and "every single building should match the level of detail and quality, in the hole, that both
worlds have".

**Standard:** `../ARCHITECTURE_QUALITY_DIRECTIVE.md` and `../HAKICRAFT_BENCHMARK.md`, as En's Mansion and Hell's Prison
were held to:
- every building hand-designed;
- reachable, furnished interiors;
- grounded on its site;
- researched against canon;
- proven with real-client screenshots and a walkability search.

## Where the Hole stands

**How it is built today.** The city generator (`worldgen/city`, about 13,000 lines over ~100 pass files) paints every
enclosed lot with one procedural box: `Tower`.

**Lot types.** The box is used for the tenement, apartment, shop, clinic, guard post, warehouse and factory. Later
passes (Housing25, FacadeDetail36, RoomDressing71 and others) layer details onto it.

**What the passes don't fix:**
- Flat walls under grids of windows.
- Every street reads the same.
- Nothing is drawn from the manga.

The shots in `docs/evidence/militia/` show it: concrete boxes behind the post.

**Landmarks** (`worldgen/city/Landmarks`): Hungry Bug, the hospital, the department store, the research manor, the
Lake of Refuse, the starter shelter and plazas. None has had a canon research pass. Hungry Bug is a generic `Tower`.

## Canon (wiki pages read 2026-12-02; the manga is the reference)

**The city.**
- **[CANON]** The Hole is crowded buildings and urban streets, dirty and dangerous, with corpses about.
- **[CANON]** Its districts run together. Migimaru-Hole looks like the rest, with more corpses, and its entrance is a
  huge shrine gateway with corpses hanging over it.
- **[CANON]** Sorcerers come through doors to practise magic on its people. Its rain is harmful to sorcerers.

**Places.**
- **[CANON] Hungry Bug:** Nikaido's gyoza restaurant in an outlying district, near the passage where Caiman was found.
  It is a dirty, small building, partly infested with cockroaches. In the kitchen, big pipes run under the ceiling with
  pork bodies and cuts of meat hooked on them.
- **[CANON] The Hospital:** the Hole Central Hospital's Magic Victim Ward, under Dr. Vaux. It treats people hurt or
  changed by magic.
- **[CANON] Heiwa Clinic:** near the Central Department Store; its rival baseball team is the Sharks.
- **[CANON] Kasukabe's clinic:** a small brick building of three floors among the Hole's typical buildings. It was his
  workplace and home, and was demolished ten years before the story.
- **[CANON] Jonson** (made: `CastEntity.Who.JONSON`, `client/entity/JonsonRenderer`) is Kasukabe's assistant, kept in
  his lab. He goes in Kasukabe's lab when the Hospital is rebuilt; where the lab stands is [RECON]. Until then only his
  spawn egg makes him.
- **[CANON] The Torture Square:** where the Hole Militia once tortured and killed sorcerers. A patched fence of scrap
  wood and metal with spikes and the corpses of executed sorcerers surrounds it. It is now a baseball field, its
  ground irregular, with chasms of water.
- **[CANON] The Hole Neighborhood Council:** keeps the record of the dead returned as zombies; funeral services, and
  the plates that label corpses.
- **[CANON] The Central Department Store:** later holds the Resurrection Room.
- **[CANON] The Kannon of a Thousand Arms Bar:** in Migimaru-Hole.
- **[CANON] The Lake of Refuse.**

## Plan

1. **A bridge.** A `Painter.Sink` over the city's `Canvas`, so Hole buildings are drawn with the same `Painter` and
   `TownFrame` as the Sorcerers' World and Hell: local frame, facing the street, with loot, signs and residents.
2. **A Hole building catalogue** (`worldgen/hole/HoleBuildings`). Each type is hand-designed and parametric over the
   lot's width and depth, with variants by district:
   - tenements: galleries, outside stairs, laundry, pipes;
   - shophouses: shutters, awnings, signs, living above;
   - eateries in the Hungry Bug manner;
   - workshops and garages;
   - warehouses;
   - factories: sawtooth roofs, chimneys, pipes;
   - clinics;
   - a bar;
   - apartment blocks.
3. **The Hole's landmarks rebuilt from canon:**
   - Hungry Bug, with its kitchen pipes hung with meat;
   - the Hospital's Magic Victim Ward;
   - the Central Department Store;
   - the Torture Square as a baseball field;
   - the shrine gateway hung with corpses;
   - the Neighborhood Council, next door to the store.
4. **Switch-over.** The city's `worldDetailVersion` rises to 59, and new worlds paint their lots from the catalogue.
   Old worlds keep their chunks seamless (the existing gating pattern).
5. **A Hole tour,** like the mansion's:
   - a census of every type;
   - a survival-movement search proving every room is reachable;
   - shots of each type and landmark, inside and out;
   - each shot reviewed, and anything ugly fixed.

## Status

- 2026-12-02: research and plan (this file). Nothing built yet.
- 2026-12-02: steps 1, 4 and the tenement from step 2 are built.
  - `CanvasSink` draws a `Painter` into the city canvas. `HoleBuildings` takes TENEMENT lots at world detail version 59;
    every other lot type is still drawn the old way.
  - `HoleTenement`, the gallery tenement:
    - an open gallery on every storey and a barred stair bay;
    - flats 4 to 7 wide, each a different household (or empty);
    - deep flats divided into a kitchen, a sitting room and a bedroom, each with its own light;
    - back balconies with laundry, water tanks, aerials and a drying line on the roof.
  - Two fixes in the shared pieces:
    - stair flights clear three blocks over every step (two left the bottom step headless);
    - from v59 the cold districts' Ash-Snow drift and dusting no longer fall under a roof (they drifted into arcades).
  - The tour (`-Pqa_mode=hole`, `HoleClientQa`) finds the three nearest tenements in different districts. For each it
    takes front, corner, back, roof, gallery, stair, kitchen and bedroom shots. It then paths a zombie from the street
    to the gallery, up the first flight, and from the landing to the roof. All legs pass on all three.
  - Next: the other types (shophouse, eatery, workshop, warehouse, factory, clinic, bar, apartment block), then the
    landmarks. Jonson goes in Kasukabe's lab when the Hospital is rebuilt.
- 2026-12-02: the rest of the step 2 catalogue is built: the shophouse row (with its four trades), the clinic, the
  warehouse, the factory and the apartment block. `HoleBuildings` now takes TENEMENT, SHOP, CLINIC, WAREHOUSE,
  FACTORY and APARTMENT lots; GUARD_POST and the landmarks are still drawn the old way (the guard post since
  2026-12-03 below).
  - `HoleShop`, a row of shophouses sharing party walls, each 7 to 11 wide:
    - its trade below: a general store behind a rolled shutter, a gyoza eatery with a noren, a repair workshop open
      to the street, or a dark bar (at most one to a row);
    - a canopy, a signboard and a blade sign; a storeroom with the stair behind;
    - a family's rooms above;
    - on a lot deeper than 14, a walled back yard behind the building.
  - The clinic [RECON] is a shophouse with:
    - a waiting room and reception behind frosted glass, the dispensary behind;
    - a treatment room (couch, lamp, basin, medicines) and a ward of curtained beds above;
    - a red cross on the front.
  - `HoleWorks`, one two-storey hall:
    - the warehouse has a pitched metal roof with a hoist beam, loading doors (three on a wide front), rows of stacked
      goods, and a gallery with the clerk's office;
    - the factory has a sawtooth roof of north lights behind a named parapet, a smoking brick chimney, furnaces,
      copper boilers, a machine line and a catwalk.
  - `HoleApartment` has flats either side of an inside corridor on every storey, a stairwell behind a strip of front
    windows, a lobby with mailboxes, and roof tanks. The front flats are furnished through a painter turned to face the
    corridor, so the tenement's households work on both sides.
  - Fixes in the shared pieces:
    - the concrete and seepage-brick weathering now uses neutral stone instead of pink and green terracotta (the
      patches looked out of place, indoors most of all);
    - the rusted-metal walls lose their light galvanised streaks.
  - The tour takes `-Pqa_mode=hole:TYPE,...` and has views and walk legs for every type. It looks further afield for
    types rare near spawn (factories), and climbs tall blocks one flight per leg. Evidence is in
    `docs/evidence/hole/<type>/`.
  - Next: the landmarks (Hungry Bug first), then the guard post.
- 2026-12-02: Hungry Bug rebuilt from canon (`HoleHungryBug`; the HUNGRY_BUG lot on the first plaza's north side).
  - Sources looked at: the wiki's Hungry Bug page and its images: the Curse 154 title page (the front), a Chapter 2
    page (the kitchen), the colour frontispiece of Caiman at the counter (the dining room).
  - [CANON] A narrow block four storeys high, pale and cracked, with a passage on its left:
    - across the ground storey a box sign: the target-man emblem, "HUNGRY BUG" over 空腹虫, a めし panel;
    - a sign hung out on a bracket; meat hung in the window at the left; a pale door at the right;
    - rubbish bags at the passage mouth;
    - above: a storey of windows with an air conditioner, a balcony with its shutters down and hoses hung over the
      rail, two windows on top, junk on the roof.
  - [CANON] Inside: a dining counter with steamers and seats; the kitchen behind it with stoves, the pot, the sink and
    a floor hatch on green-and-white tiles; big pipes under the ceiling hung with pork carcasses, hams and sausages.
    The ground storey is five high, so a carcass clears the floor.
  - New block `dorohedoro:hung_meat` (carcass top and bottom, ham, sausages). It uses cross sprites like cave vines,
    authored in `tools/art/author_textures.py`, and is walked through. It drops raw pork and has no item. Its loot table
    is hand-written in `src/main/resources`, because `runData` fails on this branch: `sorcerers_door` has no loot table.
  - [RECON] Nikaido's room on the first storey (her name on the door), a storeroom behind the balcony, a junk room on
    top. [INTERPRETATION] The neighbours, a store and a workshop, stand in for those in Curse 154.
  - `Painter.mirrored`: a painter whose local x runs from the viewer's left. A south-facing frame otherwise puts
    x = 0 at the viewer's right, which drew the first Hungry Bug the wrong way round.
  - Tour: `-Pqa_mode=hole:HUNGRY_BUG`, with shopfront, passage, dining, kitchen and upstairs views. The walk goes from
    the street through the dining room, the kitchen, the stair, Nikaido's room and each storey to the roof. Evidence is
    in `docs/evidence/hole/hungry_bug/`.
  - Next: the Hospital's Magic Victim Ward with Kasukabe's lab and Jonson.
- 2026-12-03: the Hole Central Hospital's Magic Victim Ward (`HoleHospital`), from the wiki and the manga's panels
  (Chapters 2, 4, 9, 18, 19, 99).
  - **Canon check on the lab.** Kasukabe's lab is in his own manor, where the Magic Door is [CANON]; he visits the
    Hospital with Jonson, and Jonson cannot stay there [CANON]. So the lab and Jonson go into Kasukabe's manor (the
    `RESEARCH_MANOR` landmark) as the next step, not into the Hospital.
  - [CANON] The building:
    - a five-storey block of patched concrete under a low gable roof with aerials and wire along the ridge;
    - rows of small windows, some railed, some with air conditioners;
    - a huge 病 painted on both end walls (a pixel glyph, `docs/evidence/hole/hospital/glyph-byou.png`);
    - a small door under a board reading 中央病院 with a red cross.
  - [CANON] Inside:
    - the ward: beds along the back wall under a rack of hanging tubes, machine cabinets along the front with hoses
      across the floor, drains, and a roll shutter at the end;
    - the operating theatre with its laser scalpel over the table;
    - patients' rooms off a corridor on each storey, Nikaido's with her name on the door;
    - in the basement, "Dissection Room B4" behind double doors with a keypad, its formalin jars, and an empty place
      labelled for Kaiman's stolen head;
    - in the back yard, the incinerator between black-and-yellow posts under a 危険 sign, on a plank floor.
  - [CANON] Vaux's office with the card table, the notice of the Worms against the Heiwa Clinic Sharks, and a "magic
    victims only" notice. [RECON] The power room, after Chapter 9's blackout; the lobby, the dispensary, the floor
    plan and all furnishing.
  - City: from v59 the Hospital takes a 43x32 lot on its landmark superblock's south street (`Superblock
    .hospitalQuarter`). The rest of the superblock is split into ordinary lots, so the Hospital stands among the Hole's
    blocks instead of filling 80 blocks square. Older worlds are unchanged.
  - Tour: `-Pqa_mode=hole:HOSPITAL` finds hospitals through the landmark sites round spawn, skipping sites the sea has
    taken (a pre-existing case: the ocean pass paints over landmark lots at the coast). Views: shopfront, lobby, ward,
    theatre, corridor, dissection, incinerator. The walk has 12 legs: street, lobby, ward, yard, basement dissection
    and power rooms, then each storey up to the top, with the theatre and Nikaido's room. All legs pass on three
    hospitals in three districts.
  - Next: Kasukabe's manor with his lab, the Magic Door and Jonson; then the Central Department Store.
  - Correction (2026-12-03, with the manor): the Hospital's nurse was not there. The city's canvas ignores a painter's
    residents, and the populator had no Hospital case. She is now spawned by `HoleResidents` (below), a cleric kept
    in her profession. The tour checks for her at every Hospital.
- 2026-12-03: Kasukabe's manor (`HoleManor`, the `RESEARCH_MANOR` landmark), from the wiki and Chapter 13.
  - [CANON] Kasukabe calls it "this mansion": an old traditional palace, its front door left unlocked. Inside it is dark,
    with board walls, wooden posts, plank floors, sliding doors, and a bulb under an industrial shade. His magic smoke
    turns it into a labyrinth. The kitchen holds the groceries for the New Year feast.
  - [CANON] The lab holds giant test tubes of Magic Users' corpses. Jonson was kept and experimented on there, and was
    first trained with a radio transmitter. Kasukabe's door was made from the flesh and bones of Magic Users: a curtain
    of stitched skins with faces under a bolted beam.
  - Built:
    - [RECON] An earthen compound wall with a tiled cap, and a roofed gate with Kasukabe's name (春日部) on its post.
    - [RECON] A dead front garden: stepping stones, two stone lanterns, a dead pine, a murky pond with a slab bridge.
    - [RECON] The house is two storeys of dark posts and beams over water-stained plaster, with paper windows and a
      veranda under a skirt roof. Above it is a big hip-and-gable roof in deepslate tile, with a radio mast and wire
      on the ridge (a nod to the transmitter).
    - Ground storey: the entrance hall, a reception room with an alcove, Kasukabe's study (desk, ashtray, books,
      specimens), the dining room, and the kitchen (stove, sink, groceries, hung meat).
    - [INTERPRETATION] The labyrinth: the hall that runs the house's width is cut by sliding screens into stretches that
      look alike. Upstairs, four identical tatami rooms open into each other at different places. Kasukabe's room, a
      store room and an archive fill the rest of that storey.
    - [RECON] The lab sits two storeys deep under the house, reached by the stair shaft. It has eight giant tubes
      (copper foot lit from below, glass, a corpse inside, a lamp cap), one smashed. Jonson's broken tank stands at the
      west end with the transmitter beside it. A catwalk runs off the shaft's landing, and an operating table and a
      bench sit by the walls.
    - [INTERPRETATION] Kasukabe's door is a working `SORCERERS_DOOR`, because realm travel always goes through the
      realm doors. Its frame is dark beams, bolted, under a bone lintel with skulls. The skins are banners with our own
      pattern `dorohedoro:flayed_face` (drawn in `tools/art/author_banners.py`), stitched and stained red at the hem.
  - Jonson [CANON] is one creature. He lives only at the manor nearest the world's middle (`HoleManor.home`), and he
    is posted in the lab. Other manors have the house, the lab and the door, but no Jonson.
  - Residents: `HoleResidents`, run from `CityPopulator`, replays a v59 landmark's `residents(Painter)` through a
    sink that only spawns. Each resident is spawned from the chunk it stands in, since a chunk's population step may
    only write into that chunk. The sink drops everything at sea or on the coast.
  - City: from v59 the manor takes a 42x37 lot on its superblock's south street, as the Hospital does. The quarter code
    is now `Superblock.quarter` for both. Older worlds are unchanged.
  - Tour: `-Pqa_mode=hole:RESEARCH_MANOR` always includes Jonson's manor. Views: shopfront (the gate), garden,
    genkan, hall, study, kitchen, maze, lab, door, jonson. The walk has 16 legs: street, garden, entrance hall, the
    hall's far end through the screens, study, kitchen, yard, the stair to the first storey, the maze's far room,
    Kasukabe's room, then down to the shaft's landing, the catwalk, the lab, Jonson's tank and the door. All pass.
    The tour also checks that the door's two halves are a Sorcerers' door, and that exactly one Jonson is in the lab
    at his manor. Evidence: `docs/evidence/hole/manor/`.
  - Known: on the near seed only one manor lies within the regions the tour searches, so the manor was toured in one
    district (outskirts). The Sorcerers' door keeps its own riveted look inside the skins.
  - Next: the Central Department Store.
- 2026-12-03: the Central Department Store (`HoleDepartmentStore`, the `DEPARTMENT_STORE` landmark), from the wiki and
  the panels of the last arc.
  - [CANON] The city government put it up about six years before the story, on the reclaimed Lake of Refuse. Inside it
    is "little more than a simple empty place with tons of improvised stores": whole shops built round the columns, a
    flea market more than a department store. There is a noodle shop (Nikaido hands out her gyoza in front of it, to the
    owner's fury) and a small cinema. The basement is where Yasaka's men took the Boss; she broke through into the
    sludge of the old lake under it, and the power went out.
  - [CANON panel] Outside it is a tall block glowing amber, streaked with grime. A deep canopy covers broad steps up to
    the doors, and the huge board reads 中央デパート. Above the board, on a tower that rises over the roof between two
    broad shoulders, is the store's symbol: the ancient emblem of the Hole, a ring round a ring. Food stalls send up
    smoke in the forecourt.
  - Built:
    - The block: four tall storeys and a basement in terracotta with dark brick bands at every floor, the shoulders, the
      emblem tower, the lit board in pixel glyphs, the canopy, porch and display windows, rows of tall windows.
    - [RECON] Inside, stalls are dealt per lot from three trade pools (food on the ground floor, goods on the second,
      second-hand on the third). Each is a shelf wall at a column with a counter, a coloured band and a sign; one in
      nine is shut. The grand stair runs from the basement to the roof.
    - Ground floor: the market, the noodle shop and its kitchen along the back, a grocer, the information counter.
      Second: goods, a furniture dealer, a tailor, a rest corner with vending machines. Third: the cinema across the
      front ([AU] its posters' films), the projection box and ticket window, records and books, a pawnbroker.
    - [RECON] The top storey is the management's: an office and staff room in the shoulders, the sign room behind the
      emblem, a stockroom. The roof has a crown room, a water tank, a mast with cables, air-conditioners.
    - [CANON]/[RECON] The basement: stores, the power room, and a railed sump open onto the old lake's sludge, with the
      sewer pipes coming in.
    - [RECON] A goods yard at the back with a dock; two yatai (yakitori, okonomiyaki) and lamps in the forecourt.
  - Residents (via `HoleResidents`): stallholders by trade, the noodle cook, the projectionist, a clerk, the two yatai
    cooks: nine in all.
  - City: from v59 the store takes a 49x45 lot on its superblock's south street (`Superblock.quarter`).
  - Tour: `-Pqa_mode=hole:DEPARTMENT_STORE`. Views: shopfront, forecourt, market, noodles, goods, cinema, office, sump,
    rooftop, yard. The walk has 20 legs: street, forecourt, porch, market, noodle shop, grocer, out to the yard, the
    stair, basement, power room, sump, then every storey's landing and a room on it, and the roof. The tour also checks
    that every resident posted is on the lot with their trade. On a fresh world both stores pass all 64 checks (walks,
    views, 9/9 residents each). Evidence: `docs/evidence/hole/store/`.
  - The yatai cooks and the noodle cook are penned in: rails at the stall sides, a grill raised to counter height,
    bowls on the counter, gates at the ends of the noodle counter. Before that, a cook sometimes wandered off the lot.
  - Known: the tour opens its world by a fixed name (`clientqa-<seed>`) and reuses an old save, so chunks already
    generated keep their old blocks. Delete `runs/qaclient/saves/clientqa-8675309` before a run that checks new
    building code.
  - Fixed after: every fresh world logged four villagers suffocating in a wall near 3880, 63, -321. That was a
    vanilla plains village (allowed in the outskirts and residential biomes). The city paints its own ground over all
    land, but the village laid its houses at the natural terrain below it, so they were buried and their villagers
    suffocated. From v59 the Hole refuses villages and pillager outposts (`SorcererStructureFilterMixin`, the same
    filter the Sorcerers' World uses). With it, a fresh world logs no deaths and the store tour still passes 64/64.
  - Next: the Torture Square baseball field.
- 2026-12-03: the Torture Square baseball field (`HoleTortureSquare`, the `TORTURE_SQUARE` landmark), from the wiki's
  Torture Square page and the match in the anime (season 1, episode 7).
  - [CANON] The Militia's public torture ground, where they tortured and killed sorcerers, behind a patched fence of
    scrap wood and metal with spikes and the corpses of executed sorcerers. After Shin wiped the Militia out it became a
    baseball field. The old corpses still hang there as a reminder, and the ground is irregular with chasms of water.
    Dr. Vaux's Worms (Central Hospital) and the Hole clinic's Sharks play their yearly match there, and it never ends.
  - [CANON anime] A wall covered in graffiti behind home plate; dugouts with a concrete front; cables, torn chain-link
    and scrap strung over the field.
  - Built:
    - The fence round the whole square: panels of spruce and dark oak planks, rusted and galvanized plating, oxidized
      copper, between dark oak posts, each panel its own height, mended in patches, with lightning rods, dripstone
      points, iron bars and end rods for spikes. It stands eight high behind the stands.
    - Corpses on the fence (a new block, `hung_corpse`: masked sorcerers in black, some hanged by the neck and some
      strung up by the feet), on the street face for passers-by and inside, every few blocks, from a bracket under the
      rail.
    - The diamond: infield skin and grass, the mound with its rubber, chalk foul lines to the fence, batters' boxes, the
      bases, on-deck circles. Cracks of water two deep with mud under them wander across the outfield and foul ground.
    - The graffiti backstop: a concrete wall three high, sprayed in ragged tags of colour (glazed blocks for the paint's
      sheen, a dark shadow beside some), with chain-link above it torn in one place.
    - [RECON] Bleachers in four rows stepping up to the street fence, a stair at each end.
    - Two dugouts sunk a step below the field behind concrete fronts: the Worms (pink banners) on the third-base side,
      the Sharks (blue) on the first, each with a bench, a cooler, a bat rack and the team's sign.
    - [INTERPRETATION] The old gallows at the back of the outfield, kept, now carry the scoreboard, with three of its
      last victims still hanging from the beam. The board shows the runs in lamps under each team's colour, [AU] 3-2
      where the match stopped, and a "MATCH SUSPENDED" sign on its sill. [RECON] Stakes in foul ground, one with a corpse, one
      with a cage of bones.
    - Two cables slung across the field between masts, with chains, lamps and scraps of chain-link hanging from them.
    - Two gates in the street fence, standing open under log lintels, signed TORTURE SQUARE / BASEBALL 野球場 and WORMS
      vs SHARKS / NO MAGIC ON THE FIELD. The street slopes along a lot this wide, so each gate is graded to the street
      in front of it (`CityTerrain40.offset` at the gate): a cut with steps where the street runs lower, a plank-sided
      ramp where it runs higher, up to four blocks. A kit chest (`chests/square`).
  - City: from v59 the square takes the second hospital's turn in the landmark rotation, on a 55x51 lot on its
    superblock's south street (`Superblock.quarter`). Where the superblock is too small for it, the lot is a communal
    court.
  - Tour: `-Pqa_mode=hole:TORTURE_SQUARE`. Views: shopfront, gate, home, mound, dugout, outfield, fence, overhead. The
    walk goes in at the left gate, through the Worms' dugout, to home plate, up the bleachers, round the bases, to the
    outfield, through the Sharks' dugout, and out at the right gate. The tour also counts the corpses.
    It also counts the water in the chasms; in a cold district the world freezes their surface, so ice counts too.
    On a fresh world the three fields (residential, industrial and a snowed-under one) pass all 57 checks: 12 walk
    legs, 34 corpses and 74-90 cells of water or ice each. Evidence: `docs/evidence/hole/square/`.
  - Datagen fails on a missing loot table for `sorcerers_door` (not from this change), so the `square` chest table is
    written by hand in the generated format, and `hung_corpse`'s loot is in `src/main/resources` like `hung_meat`'s.
  - Next: the shrine gateway hung with corpses, then the Neighborhood Council and the guard post.
- 2026-12-03: the entrance of Migimaru-Hole (`HoleShrineGate`, the `MIGIMARU_GATE` landmark), from the manga's
  establishing panel (volume 1, chapter 6) and the panels round it, and the wiki's Migimaru-Hole page.
  - [CANON] A town on the right side of the Hole, like the rest but with more corpses about; its entrance is a huge
    shrine gateway with corpses hanging over it.
  - [CANON panel] A paved way under a row of torii: the first huge, its pillars round logs bound with bands, a great
    capped top beam, and a round plaque bearing 右 (migi, "right") between the beams; the gates behind lean and are
    broken. Bodies hang from the beams. A tall hooded statue stands by the road on the right with a pagoda behind it;
    a drugstore board (ドラッグストア 薬師如来) and shacks line the way, and severed heads lie in front of an estate
    agent's (不動産) shutter.
  - Built:
    - The great torii: round pillars of dark oak bound with rusted bands on stone-slab feet, the tie beam and the top
      beam with upturned ends, and the plaque, a white disc rimmed in planks with 右 drawn in 21 blocks of black
      terracotta. Six corpses hang from it on chains (the `hung_corpse` block). [INTERPRETATION] Streaks of faded red
      lacquer in the logs.
    - The second torii on square pillars, its top beam sagging, a board signed 右丸 / ホール, four corpses. The third
      snapped: its right pillar broken off, half its top beam left, the rest fallen across the back of the lot, two
      corpses.
    - The way: stone-brick and andesite paving in worn courses with gravel and mud breaking through, dirt and mud to
      either side. [RECON] Stone lanterns in pairs along it, one broken.
    - The statue: a pedestal, a robe whose hem spreads over it, sleeves to hands folded at the chest, sloping shoulders,
      and a deep hood in darker stone, draped down the back, its cowl over a face lost in shadow. Candles and a pot on
      the pedestal. [INTERPRETATION] The darker hood (the panel is inked).
    - The pagoda: five storeys stepping in under tiled eaves, a few tiles gone, on a stone platform, the spire with a
      chain and rod. [RECON] Its ground storey is a shrine room: an altar with an urn, candles and a skull.
    - The estate agent's: a rusted sheet hut with a painted shutter, the 不動産 board and its slogans, and heads on the
      mud in front. [RECON] A desk inside.
    - [CANON: Migimaru's camp site lets tents] [RECON] A booth letting tents (受付 / 貸テント), with a campfire and stools.
    - The drugstore's board on two posts at the front, white with a red band, its lettering on one strip of pale
      boards, a lantern under it.
  - City: from v59 the gateway takes a department store's turn in the landmark rotation in regions east of the
    meridian (`regionX >= 0`, Migimaru being the right side), on a 41x47 lot on its superblock's south street. Where
    the superblock is too small, the lot is a communal court.
  - Tour: `-Pqa_mode=hole:MIGIMARU_GATE`, which searches five regions each way (the gateway is rarer than the other
    landmarks). Views: shopfront, plaque, approach, statue, pagoda, shrine, estate, tents, back. The walk goes under all
    three torii to the back of the lot, then to the pagoda's door and into its shrine room, past the statue, the estate
    agent's and the tent booth. The tour counts the corpses and the plaque's glyph.
    On a fresh world the three gateways (outskirts, residential and industrial) pass all 49 checks: 10 walk legs, 12
    corpses and 21 glyph blocks each. Evidence: `docs/evidence/hole/gate/`. Site 2's first shot (front) caught the
    world before its chunks drew and is left out; its corner shot shows the gate.
  - Seen in passing: in the dust basin a vanilla desert pyramid can stand beside the city's lots (it is tagged for the
    dust basin on purpose); not changed here.
  - Next: the Neighborhood Council, then the guard post.
- 2026-12-03: the Hole Neighborhood Council, ホール自治会 (`HoleCouncil`, the `NEIGHBORHOOD_COUNCIL` lot), from the
  manga's panel of its front (on the wiki's Hole Neighborhood Council page) and the wiki's Zombies page.
  - [CANON] Set up to keep the record of the dead who come back as zombies: it runs the funeral services and the numbered
    plates the dead are buried with, so it can see who comes back and the family can take the body again. Kasukabe goes
    there to look up Ai's plate. On the Day of the Living Dead the Hole kills the risen dead and trades their plates for
    prizes, the grander the more plates (Nikaido wanted a meat mincer); the Hole gathers at its centre, near the Central
    Department Store.
  - [CANON panel] A tiled eave over the ground storey, its edge a row of round end tiles; the white board ホール 自治会
    under it; a glass door with a notice taped on; a long banner at the left, リビングデッドデイ 運営本部 (the Day's
    headquarters), with a string of round things beside it; a brick wall at the right with a board, 来年度 景品
    リクエスト 受付 (next year's prize requests taken); cables overhead.
  - Built:
    - A two-storey townhouse: timber posts, plaster, a brick bay and brick side wall, a low tiled roof on a ridge along
      the street with plaster and brick gables and dark ridge ends. Under the eave: the board (its words on birch signs),
      a copper door with glass panes beside it, the notice, the banner and the request board. [INTERPRETATION] The
      string of round things as paper lanterns for the Day; the notice's words (御用の方は お気軽に どうぞ), unreadable
      in the panel. [RECON] A box for plates by the door, wiring under the roof's eave, a meter and an air conditioner.
    - [RECON] Inside: the front room with a bench and the Day's notices, the counter where plates are traded (plates on
      it, a bell, forms) with the clerk behind it (a cleric), the prizes on a shelf (the mincer [CANON], an anvil, a
      pot, a cauldron, a jukebox). Behind it the records room: steel cabinets of drawers along the wall and back to back,
      48 drawers, labelled by syllable, and the ledger on its stand. The stair up the brick wall.
    - [RECON] Upstairs: the meeting room with low tables and cushions, the Day's debrief on the wall, crates of prize
      stock and a banner; the funeral room behind, with pale coffins stacked, the altar with the urn and candles, and
      the black-and-white funeral curtain (kujira-maku).
  - City: from v59 the council stands next door to each Central Department Store, on the same street, in the piece
    beside the store with room for its 19x23 lot (the left first, `Superblock.council`). Where neither side has room,
    the pieces are split as before. This changes the lots beside v59 stores.
  - Tour: `-Pqa_mode=hole:NEIGHBORHOOD_COUNCIL`, which searches the department stores' superblocks three regions each
    way. Views: shopfront, board, hall, prizes, records, meeting, funeral. The walk goes in at the door, past the
    counter into the records room, up the stair to the meeting room and the funeral room, then down and out the back
    door to the yard. The tour checks the clerk and counts the drawers.
    On a fresh world the three councils (market, derelict, outskirts) pass all 49 checks: 10 walk legs, the clerk and
    48 drawers each. Evidence: `docs/evidence/hole/council/`. Site 2's meeting shot is left out: the clerk had walked
    upstairs and stood in front of the camera.
  - Next: the guard post.
- 2026-12-03: the guard post (`HoleGuardPost`, the `GUARD_POST` lot), and the Militia redrawn from the manga.
  - [CANON] The Hole has no police: its guard was the Militia, raised against the sorcerers, in gas-masked suits with
    numbers on their chests, carrying spears with sorcerers' heads on them; they killed sorcerers in the Torture Square,
    and were wiped out by Shin ten years before the story. [INTERPRETATION] The post is one of their old posts, kept
    since; its name board 自警団 詰所 (the vigilantes' post) is an interpretation. The layout is [RECON].
  - Built, on any GUARD_POST lot at least 13 wide and 15 deep (the building is the same, the yard grows with the lot):
    - The yard: a wall of concrete and patched masonry topped with bars; the gate in the middle of the street side
      between two pikes with skulls on them [CANON imagery]; the name sign and a 魔法使いを見たら通報 (report sorcerers)
      notice on the wall; a sentry box, a floodlight, a drum fire; on a bigger yard, straw dummies with targets for
      heads and barrels, kept clear of the way in.
    - The post, eleven by nine, two storeys and a roof, at the back of the lot: concrete, patched-masonry piers, barred
      slits and windows, a copper door under a lantern and a slab canopy, the name board beside it.
    - Ground storey: the duty desk (the alarm bell, a lamp, the log on its lectern), the wanted notice and the watch
      rota, the spear rack, the kit chest (`guard` loot); the holding cell behind bars with an iron door, its lever on
      the guards' side, a bench, chains, a bucket and a skull. The stair climbs the back wall.
    - Upper storey: numbered lockers [CANON: the numbered suits], bunks, a card table; a ladder to the roof.
    - The roof: a barred parapet, a sandbag nest facing the street, the searchlight, the alarm bell on its post, an aerial.
    - Residents: the Militia who keep it, their captain at the desk and a sentry inside the gate (a new
      `Painter.militia` resident hook, spawned by `HoleResidents`), instead of the old iron golem.
  - The Militia mobs now wear the panel's suits (the wiki's Militia page, "TheMilitia.jpg"): a pale, bulky suit under a
    rounded cowl; a boxy helmet with a box on its crown, dark goggles and a grilled respirator; corrugated hoses from
    under the helmet down the chest; a big black number on chest and back (15, 2 and 8 among them); rubber boots and
    gloves. `MilitiaModel` (humanoid parts, whole-pixel cubes, 128x64) and `tools/art/author_militia.py`.
    [INTERPRETATION] The ranks differ only in small marks, so a squad reads as the panel's uniform mass: the captain's
    crown box and armbands are black, hunters wear leather gloves, the Old Guard's suits are the grimiest, reformists
    wear a green-cross armband. Every armed rank carries the new Militia Spear (an iron sword's bite, slower), a skull
    impaled under its blade [CANON]; it has its own flat icon in the inventory.
  - Fixed on the way: the En Family goons borrowed the Militia's model layer; with the suit model the game's resource
    load failed ("Can't find part ear"). The goons now have their own player-shaped layer.
  - Tour: `-Pqa_mode=hole:GUARD_POST`. Views: shopfront, gate, yard, desk, cell, lockers, lookout. The walk goes in at
    the gate, across the yard, in at the door, past the desk to the stair, up to the bunk room, and down again; the
    tour checks the Militia (two or more, a captain among them) and the three skulls. The first run toured two posts
    (residential 27x19, derelict 20x25) and passed all 31 checks; after the fixes to the dummies, the desk and the yard
    camera, the second found only the residential one in its search and passed all 11. Evidence:
    `docs/evidence/hole/guard/`. `-Pqa_mode=militia` now also takes a close shot and the spear in the player's hand.
- 2026-12-03 (later): the Militia wearables redrawn as the suits, and the spear's animation.
  - At the owner's word ("Yes, redraw them") the wearable Militia gear is the mobs' suit: each rank's helmet (the
    "mask", now "Suit Helmet") and suit (the "coat", now "Suit") render on `MilitiaModel`'s own armour layer
    (`MilitiaWearables`, `createArmorLayer`: the same helmet, cowl, hoses and body, the sleeves standing just off a
    player's wide or slim arms), drawn by `author_militia.py` with the rank's numbers and marks; the trousers are vanilla
    leggings drawn as the suit's pale legs and rubber boots. New icons: the helmet with its goggles and respirator, the
    suit with its number, the trousers with their boots. `gen-militia.mjs` writes the old gear to a preview folder only.
  - The spear's animation ("we are gonna have to make an animation for the spears"):
    - Fixed: the Militia never drew any blow at all. A plain `PathfinderMob` never advances its swing (only monsters
      and players do), so their attacks landed with the arm still; `MilitiaMemberEntity.aiStep` now does.
    - In a fight a member stands bladed: shoulders turned so the off side leads, the spear level at the hip, tip
      forward, the leading hand forward on the shaft; each blow is a stab, both hands driving the shaft forward while
      the shoulders square (`MilitiaModel.setupAnim`). [INTERPRETATION] At rest the spear stays upright, as in the panel.
    - The player's spear is a `MilitiaSpearItem`: it still strikes like a slower sword; held down (use) it is drawn back
      over the shoulder as a trident is (vanilla's spear arm pose and first-person wind-up), and let go after half a
      second it stabs the first living thing along the look within five blocks, for the blow's damage plus two (a
      three-quarter-second cooldown). [AU] The draw-and-stab is ours.
    - The item model follows the pose (`dorohedoro:spear_pose`, `MilitiaSpearPose`): upright at rest, level in a
      member's guard (`militia_spear_lowered`), overhead while drawn (`militia_spear_raised`, sitting as vanilla's drawn
      trident does; its first-person turn was fitted so the tip points just right of the crosshair, the shaft running
      back to the lower right corner).
  - QA: `-Pqa_mode=spear` (new): three members in profile and from the front, at rest, in guard and mid-thrust; the
    player's draw in first and third person; a stab at a husk four and a half blocks off (passed: 20 -> 11.1 health),
    and vanilla's trident drawn the same way for comparison. `-Pqa_mode=wearables`: the five suits and the trousers on
    armour stands, front and back, and the icons. Evidence: `docs/evidence/militia/spear/`,
    `docs/evidence/militia/wearables/`.
  - Seen in a real fight (`-Pqa_mode=brawl`, new: a hunter and a captain, their AI on, in a fenced pen with a husk
    that stands still and has 1000 health; shots are taken when a member is caught mid-stab). The first run showed what
    the posed shots could not: with vanilla's arm's reach they walked right up against the target, and the spears came
    out of its back. Now a member holding the spear strikes from the spear's length (`getAttackBoundingBox` 1.5 each
    side instead of about 0.83; it reaches players the same way) and stops closing once the target is in reach
    (`SpearAttackGoal`), so the tip drives into the target's chest. The run passed: guard seen 407 ticks, mid-stab 100,
    the husk hit (1000 -> 770), and neither member closer than 1.71 blocks while striking. Reformists, unarmed, keep
    vanilla's reach. Evidence: `docs/evidence/militia/brawl/` (`before-reach-fix.png`, `after-reach-fix.png`).
  - The same fix for the En Family goons and the Cast (`EnGoonEntity`, `CastEntity`), also plain `PathfinderMob`s whose
    blows were never drawn: every Cast member's punch, Chidaruma's flick, and Jonson's own reach (`JonsonRenderer`
    drives his arms from the same swing) now play. `-Pqa_mode=swing` (new) makes a goon, Noi, Ebisu, Jonson and a
    Militia member swing and checks each arm is part-way through the blow three ticks on: without the fix the four
    failed at 0, with it all five passed at 0.17. Evidence: `docs/evidence/militia/swing/`.
  - The landmark list is done.
