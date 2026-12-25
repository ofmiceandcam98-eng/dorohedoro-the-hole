# The doors: design and state

**Status (2026-12-18).** Portals are gone: every way between worlds is a door. Immersive Portals is a required
dependency. There are three seamless doors, plus the Smoke Door, which is a magic ability and works its own way. Rows
count as verified only where `docs/TEST_RESULTS.md` has the run.

The owner, relayed by the roadmap session (2026-12-16): "need to also make a door to the hole, remember no longer are
doing portals, just doors". The owner, in this session: "yes require immersive portals merge what the swarm did and
commit, everything, turn old frames into doors".

## The doors

| Door | Block id | Joins | How it links | Look |
| --- | --- | --- | --- | --- |
| Nether Door | `nether_door` | The Hole and the vanilla Nether, 8:1 | Flint and steel on the door | Obsidian and iron (the branch's own textures) |
| Sorcerers' World Door | `sorcerers_door` | The Hole and the Sorcerers' World, 1:1 | The first time it is opened | The hell-integration branch's textures, unchanged |
| Hell Gate Door | `hell_door` | The Hole and Hell, 1:1. One standing in the Sorcerers' World (the Devil Church's) opens onto Hell, and its Hell end leads back to the Sorcerers' World | The first time it is opened | The hell-integration branch's textures, unchanged |
| Smoke Door | (no block; `portal.SmokeDoors`) | The Hole and the Sorcerers' World | A sorcerer's smoke ability, rank 5 | Unchanged from hell-integration. Not a seamless door |

All three seamless doors share one backend: `door/DoorService` for links and state, `door/DoorPortal` (an Immersive
Portals portal) for the live view and the crossing. Opening a linked door shows the other world through the doorway,
and you walk straight through: no screen, no teleport jump. The far door is the nearest unlinked door of the same kind
within 12 blocks of the same coordinates, or a new one on safe ground. If no safe ground is near, a small landing is
built: on the water's surface, never under it, with a floor 5 blocks deep. The floor is stone bricks in the Hole and the
Sorcerers' World and hell rock in Hell. Only the Nether Door's landing is obsidian. A far door made by linking drops
nothing when broken, so linking never duplicates a door.

### The En Family Door

The En Family Door is the Sorcerers' World Door that En's Mansion generates. It keeps the goons' timetable from
`portal/EnFamilyDoor`: outside its slots (06:00-09:00, 12:00-14:00, 18:00-20:00) it stays shut and says when it opens
next. The door in the Hole that it links to is never refused.

### Old frame gates become doors

The old 4 by 5 Artificial frames and 5 by 5 Devil frames are no longer portals.

- **A gate saved in a world.** The first time its core's chunk ticks, an active gate turns into a doorway at both ends:
  - A realm door of the gate's kind stands in the opening above the core.
  - The rest of the opening is walled with the frame's own stone.
  - The old portal surface goes, and the frame stays as masonry.
  - The two new doors are joined to each other, so the gate still leads where it led.
- **A frame built now.** The activation tool or ritual tool on a complete frame puts a door in it the same way. That
  door links the first time it is opened, like any realm door.
- **The Door Linking Key is removed** (the owner, 2026-12-19). Doors link themselves, so it had no job left. Keys in
  saved worlds or chests are dropped as unknown items when the world loads.

### Worlds from before this change

- **Old En Family Door blocks** (`en_family_door`) load as Sorcerers' World Doors: the id is aliased.
- **Saved links** of the old types load as the new ones: `en_family_door` and `artificial_door` become
  `sorcerers_door`, and `devil_gate` becomes `hell_door`.
- **Blocks and items removed from this branch** are gone from saved worlds. These are the gate leaf, this branch's own
  Smoke Door and bottle, and the ritual dagger. The hell-integration branch never had them.
- **Hell Doors marked** by the old Devil Church rule (`portal/HellDoorLinks`) still lead back to the Sorcerers' World.

## Where things stand

| Step | State | Evidence |
| --- | --- | --- |
| hell-integration (BETA 0.7.1) merged into this branch, Immersive Portals required | `build_verified` | `compileJava` and `runData` succeed; generated data matches hell-integration except the Nether Door's recipe, item model and tags |
| Nether Door | `server_verified`, `client_verified` | 62 server checks; the client walks through to the Nether and back |
| Walking in from behind (both sides) | `server_verified`, `client_verified` | Server: back portals and an entity crossing from behind. Client: walked in from behind the Hole's Sorcerers' World Door, out behind the far door |
| A door set flat against a wall | `server_verified`, `client_verified` | The church tests: an entity and the client player both walk through with a wall right behind the door |
| Sorcerers' World Door from the Hole | `server_verified`, `client_verified` | 15 server checks; two client tests walk through, onto the landing over the sea in shot `16_gate_look_back`, and back through the same door |
| Hell Gate Door from the Hole | `server_verified`, `client_verified` | 15 server checks; the client walks into Hell (`qa-realm-door-hell-side`) |
| Devil Church door (Sorcerers' World to Hell and back) | `server_verified`, `client_verified` | 19 server checks, including turning round from facing its wall and remaking it after one end is broken; the client tour walks into Hell and back |
| Old frame gate turns into joined doors | `server_verified` | 15 server checks: both ends converted, joined, walled, an entity crosses |
| Activated frame takes a door | `server_verified` | 3 server checks |
| En Family Door timetable on the seamless door | `client_verified` | The hell-integration client tour: shut at 10:00 and says when it opens; walked through into the Hole at noon |
| Two players | `server_verified`, `client_verified` for the Nether Door (2026-12-05) | Not rerun after the merge |
| Real GPU, shaders, Create, three or more players | **Not run** | |

### Behavior worth knowing

- **Entities cross only when the far side is loaded.** Immersive Portals holds anything at the portal plane until the
  destination chunk is loaded. A player walking up loads it through the warm portal, so for players this never shows.
- **Warm portals.** A linked door keeps its portal while a player is within 20 blocks, even shut, so opening shows the
  far side at once. The portal is removed once the door is shut and nobody is within 36 blocks.
- **Doors work from both sides** (the owner, 2026-12-19). Walk in from the front and you come out of the front of the far
  door; walk in from behind and you come out behind it. Each door has a second portal in the same plane, facing the
  other way, with the same mapping. It exists only while both doors have room to stand behind them, so nobody arrives
  inside a wall: a door set against a wall works from the front only. Far doors that linking builds get a deck behind
  them, and a spot found for one needs room behind it too.
- **A door can stand flat against a wall.** The portal plane sits 3/16 of a block in from the door's far face, so a body
  walking in overlaps it before touching the wall behind, and Immersive Portals lets it through. With the plane on the
  face itself (before 2026-12-18), a wall right behind the door stopped everyone short of it.
- **A door facing its wall turns round.** When a door links for the first time and its entry side is walled in but its
  other side is open, it turns to face the open side. The Devil Church's Hell Door was generated facing the basement
  wall (fixed in `worldgen/hell/HellChurch`); in older worlds this turns it the right way.
- **The first link can take a few seconds** when the far side is new terrain far from spawn: the door says it is
  reaching for the other side, and opens by itself when the far side is ready. The server keeps ticking meanwhile
  (longest tick gap while linking: 50 to 78 ms).

## Rules the work keeps

- Building an exit fires a cancellable event (`DimensionalDoorEvent`), so protection mods can refuse it.
- Redstone, villagers and mobs cannot open a dimensional door. Only a player's use does.
- Hell must not look like the Nether: no obsidian, crying obsidian or portal blocks near a realm door, checked by the
  server test.
- The Sorcerers' World stays unpolluted.
- Door art: the realm doors keep hell-integration's textures. Any new door art starts from vanilla door textures,
  recolored, and is shown to the owner before use.

## Decisions

The owner, 2026-12-19, answered "Yes to all" to three questions:

1. Doors are enterable from both sides. Done; see above.
2. The Door Linking Key is removed, with its recipe, item model, texture, text and its place in the En Mansion strongroom
   loot. The old doors client test lost its key and frame-rebuild parts; its Smoke Door part stays.
3. The Nether Door recipe is approved: obsidian, an iron door and a block of redstone (OOO / ODO / ORO).
