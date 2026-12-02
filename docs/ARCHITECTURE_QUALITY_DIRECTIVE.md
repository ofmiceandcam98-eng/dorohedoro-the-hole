# Landmark and architecture quality directive

**Status:** mandatory. Issued by the owner on 2026-12-02. This file condenses it; the owner's full text is the authority.

**Benchmarks:** the HakiCraft and Black Clover Minecraft mod showcases (see `docs/HAKICRAFT_BENCHMARK.md`). They show
recognisable large landmarks, detailed buildings, developed surroundings, monumental entrances, and elaborate
interiors such as a multilevel magical library. Match their craftsmanship, not their content. No One Piece or Black
Clover structure is copied.

## 1. Every important structure must have

- A recognisable, intentionally designed silhouette.
- Depth: recesses, extensions, varied roofs and visible structural supports.
- Detailed exterior materials and decoration.
- Doors, windows, corridors and stairs at the right scale.
- Accessible interiors with several working rooms where they fit.
- Furniture and props that match the building's actual purpose.
- Lighting and atmosphere.
- Environmental storytelling.
- Gameplay value: interaction, exploration, loot or NPCs.
- Terrain integration, not a flattened platform.

**Banned:**
- huge empty buildings;
- shells that can't be entered;
- copy-pasted city blocks;
- clutter added only to look complex.

## 2. Fidelity

- Rebuild manga locations from reference art: proportions, architecture, surroundings, layout and interiors.
- Accuracy beats size.
- Parts the manga never shows are extended believably and labelled [RECON] in the code and docs.
- Each landmark is developed at three levels:
  - **Distant:** the silhouette is recognisable.
  - **Street:** details, paths, smaller structures, plants, signs and the entrance.
  - **Interior:** furnished, connected, navigable, vertical, with NPCs and gameplay.

## 3. Priorities

- **The Hole:**
  - Hungry Bug and its neighbourhood;
  - the hospital and medical districts;
  - tenements;
  - plants and warehouses, and abandoned factories;
  - the Lake of Refuse;
  - the sewers;
  - commercial streets, alleys, bridges and rooftops.
- **Sorcerers' World:**
  - En's Mansion and its grounds, with the Devil Church in that setting;
  - a substantial Gothic city: ordinary homes, shops, restaurants, markets and workshops;
  - Hydra Forest settlements;
  - Cross-Eyes hideouts;
  - Mastema, Zagan and Berith where they fit.
- **Hell:**
  - Chidaruma's destinations;
  - Devil social areas;
  - the Store;
  - the Devil Exam;
  - grotesque, surreal, industrial architecture and dark humour.

**Geography:**
- Hell's Prison is *near* Hell, not deep inside it.
- The Black House moves.
- The Devil Church belongs to En's Mansion.
- Any alternate-universe change must be documented as such.

## 4. Settlements are whole places

A settlement needs:
- buildings of varied size, age and condition;
- connected walkable streets and natural elevation;
- courtyards and service areas, shops and homes;
- rooftops, back alleys and infrastructure;
- usable interiors and NPC activity;
- a local identity.

Each realm has its own look:
- **Sorcerers' World:** Gothic and Victorian silhouettes, dark masonry, elaborate roofs, towers, ornate windows, and
  wealth set against poverty.
- **The Hole:** dirty, dense, irregular, patched, piped, decaying and polluted.
- **Hell:** a bizarre Devil society, grotesque buildings, unsettling rituals and dark humour.

## 5. Build systems

- Named landmarks are authored by hand: painters or templates.
- Neighbourhoods use varied authored modules with contextual generation.
- Community schematics are allowed only if:
  - the licence is verified and the creator credited;
  - they are converted to 1.21.1 and adapted to Dorohedoro;
  - their interiors are furnished;
  - they generate naturally in the world.
- All generation must be chunk-safe and save-compatible.

## 6. QA for each major landmark

1. Compare it with the manga references.
2. Take an exterior screenshot.
3. Take street-level screenshots.
4. Document every significant interior.
5. Walk it in survival.
6. Verify the doors, stairs, paths and entrances.
7. Confirm its NPCs, loot or interactions.
8. Test it on several seeds.
9. Check terrain seams, overlaps and chunk borders.
10. Check client performance and multiplayer.

Never call a landmark complete from aerial shots alone. Never call an interior complete if a room can't be reached, is
unfurnished, or doesn't work.

## 7. Art

- Follow the Mojang standard (`docs/art/ART_DIRECTION_MOJANG_STANDARD.md`).
- Builds can be elaborate but must stay coherent voxel work.
- Use Dorohedoro palettes, and custom blocks only where justified.

## 8. Order of work

1. Audit what is built (`docs/LANDMARK_AUDIT.md`).
2. Raise one major landmark to this standard, with an in-game walkthrough. The first is Hell's Prison
   (`docs/hell/PRISON_WALKTHROUGH.md`).
3. Reuse what that teaches before upgrading the rest of the world.

Never sacrifice survival function, performance, vanilla progression or existing features.
