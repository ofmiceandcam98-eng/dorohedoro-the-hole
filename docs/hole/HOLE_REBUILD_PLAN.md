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
   - the Neighborhood Council.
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
