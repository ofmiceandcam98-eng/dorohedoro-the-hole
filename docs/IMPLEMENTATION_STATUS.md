# Implementation status

Status values: `planned`, `implemented`, `build_verified`, `gametest_verified`, `client_verified`, `server_verified`. `server_verified` means a headless QA run measured it on a real dedicated server. `client_verified` means the graphical client test (`tools/door-qa-client.sh`, Mesa software GL in a headless container) measured or photographed it. Only the Nether Door and the Artificial Door are `client_verified`; the rest of the mod has not been checked in a client.

| Feature | Status | Notes |
| --- | --- | --- |
| Mod scaffold, `dorohedoro` ID, datagen | `server_verified` | Loads on a dedicated server |
| Overworld replaced through `minecraft:normal` preset | `server_verified` | Create World screen unconfirmed |
| Spawn on the plaza | `server_verified` | |
| Street plan, avenues, tram streets, canals | `server_verified` | Walkability and leak checks. Layout still fairly regular |
| Districts and 8 Hole biomes | `server_verified` | |
| Towers, tenements, apartments, shops, clinics, guard posts | `server_verified` for entry only | Stair flights not individually proven |
| Warehouses, factories | `server_verified` for entry only | |
| Market stalls, greenhouses, pens, nurseries, parks, vacant lots, junkyards, rubble, cemeteries | `implemented` | Appear in lot counts. Not inspected individually |
| Starting quarter with Hungry Bug, shelter, plaza | `implemented` | Layout unseen in a client |
| Hospital, Department Store, Research Manor, Lake of Refuse | `implemented` | Placement exists. Not inspected |
| Sewers, mine galleries, ladder shafts | `implemented` | Not walked |
| Vanilla ores, caves, aquifers underground | `server_verified` | Census only |
| Scrap metal, debris, rusted plating, recipes | `build_verified` | Not crafted in game |
| Chest loot tables | `build_verified` | Not opened in game |
| Villagers, golems, animals, bees, cats in lots | `implemented` | No errors logged. Behaviour unchecked |
| Strongholds, mineshafts, trial chambers | `implemented` | Biome tags only. Not located |
| Headless QA harness | `server_verified` | |
| GameTests | `planned` | None exist |
| Sorcerers' World (8 biomes, dry, natural terrain with flat city basins, land at the origin) | `server_verified` | Realm survey 18/18 on seed 12345. Seen in a client only through the Artificial Door test (grassland, shot `15_gate_arrived`). No cities or custom trees yet |
| Hell (4 biomes, ash wastes, curved horns, caverns, ore in Hell Rock, no water or Nether blocks) | `server_verified` | Same survey. Not seen in a client. No mobs yet, by design |
| En Family gatehouses in the Sorcerers' World (about 1 in 40 land chunks, one guaranteed at chunk 0, 2) | `server_verified` | Realm survey finds the guaranteed one with an ownerless, unlinked door |
| Dimensional door backend (Immersive Portals 6.0.7, required dependency): two-block doors and frame gates, background attune, warm portals, temporary doors | `server_verified`, `client_verified` | 149/149 fresh and 18/18 restart server checks on 2026-12-05. Linking keeps every server tick under 85 ms. `docs/portals/` |
| Nether Door (craft, attune with flint and steel, open, walk through, close, lock, break) | `server_verified`, `client_verified` | Server checks pass, including after a restart. Client: live Nether in the doorway, walked both ways with no screen and a 0.065-block eye step. Recipe pending owner approval. The old 1 s first-attune stall and first-open blank doorway are fixed |
| Artificial Door (4×5 frame, 2×3 opening, Door Activation Tool, Hole ↔ Sorcerers' World 1:1) | `server_verified`, `client_verified` | 33 server checks + 3 after restart. Client: gate open, walked into the Sorcerers' World, looked back through it. Recipes pending owner approval |
| Devil Gate (5×5 frame, 3×3 opening, Ritual Dagger, Devil Sigil kept in the core, Hole ↔ Hell 1:1) | `server_verified` | 29 server checks. Not seen in a client. Recipes and sigil sources pending owner approval |
| Smoke Door (Bottled Door Smoke, six looks, about 90 s, dissolves, drops nothing) | `server_verified` | 10 server checks. No entity crossing test. **Interim**: a bottle item stands in for the sorcerer ability until magic exists |
| En Family Door (generated, ownerless, links on first use, Sorcerers' World ↔ Hole) | `server_verified` | 14 server checks + 1 after restart. No entity crossing test. **Reputation guard not built** (no reputation system yet) |
| Door multiplayer (Nether Door, dedicated server, two real clients) | `server_verified`, `client_verified` | 8/8: one player opens for both, each walks through on their own with no screen, the second closes from the Nether side. Three or more players, real GPU, shaders and Create not run |
| Sorcerers, smoke, magic, masks | `planned` | `docs/spec/MAGIC_SYSTEM_DIRECTIVE.md` |
| NPCs, factions, trading beyond vanilla villagers | `planned` | |
| FTB Quests | `planned`, on hold | Owner asked not to start |
| Immersion and Compatibility modes, gameplay config | `planned` | Nether and End are untouched vanilla |
