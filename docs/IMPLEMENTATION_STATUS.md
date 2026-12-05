# Implementation status

Status values: `planned`, `implemented`, `build_verified`, `gametest_verified`, `client_verified`, `server_verified`. `server_verified` means a headless QA run measured it on a real dedicated server. `client_verified` means the graphical client test (`tools/door-qa-client.sh`, Mesa software GL in a headless container) measured or photographed it. Only the Nether Door is `client_verified`; the rest of the mod has not been checked in a client.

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
| Sorcerers' World (8 biomes, dry, natural terrain with flat city basins, land at the origin) | `server_verified` | Realm survey 16/16 on seed 12345. Not seen in a client. No cities or custom trees yet |
| Hell (4 biomes, ash wastes, curved horns, caverns, ore in Hell Rock, no water or Nether blocks) | `server_verified` | Same survey. Not seen in a client. No mobs yet, by design |
| Dimensional door backend (Immersive Portals 6.0.7, required dependency) | `server_verified`, `client_verified` | `docs/portals/`. Being generalised for frame gates, async attune and warm portals: **in progress, see `docs/portals/DOOR_TYPES_PLAN.md`** |
| Nether Door (craft, attune with flint and steel, open, walk through, close, lock, break) | `server_verified`, `client_verified` | 72/72 server checks. Client: live Nether in the doorway, walked both ways with no screen and a 0.06-block eye step. Recipe pending owner approval. First open briefly shows a blank doorway. First attune stalls the server about 1 s |
| Door multiplayer (3 real clients), shaders, Create | `planned` | Not run. See `docs/portals/PORTAL_QA_REPORT.md` |
| Smoke Door, Artificial Door, En Family Door, Devil Gate | `planned`, **in progress** | Dimensions now exist. Plan and current state: `docs/portals/DOOR_TYPES_PLAN.md` |
| Sorcerers, smoke, magic, masks | `planned` | `docs/spec/MAGIC_SYSTEM_DIRECTIVE.md` |
| NPCs, factions, trading beyond vanilla villagers | `planned` | |
| FTB Quests | `planned`, on hold | Owner asked not to start |
| Immersion and Compatibility modes, gameplay config | `planned` | Nether and End are untouched vanilla |
