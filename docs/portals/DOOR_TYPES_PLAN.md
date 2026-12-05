# The four remaining doors: work in progress

**Status: in progress, started 2026-12-04.** This page says what is being built right now, how, and what is still open. It is a plan, not evidence. Nothing here is verified until it appears in `docs/TEST_RESULTS.md` and `docs/IMPLEMENTATION_STATUS.md`.

Owner's request (2026-12-04): "Make those doors and whatever else we need to get it to work how we want." That means the Smoke Door, Artificial Door, En Family Door and Devil Gate from `docs/spec/SANDBOX_DIRECTIVE.md`, on the seamless backend the Nether Door already uses, plus fixes for the two known door defects and a multiplayer test.

## Where things stand

| Step | State | Notes |
| --- | --- | --- |
| Sorcerers' World and Hell dimensions | Done, `server_verified` | Commit `2e7b829`. Realm survey 16/16 on seed 12345, `docs/evidence/realms/report-12345.json` |
| Shared backend generalised for frame gates | **In progress, partly committed** | First pieces (`DoorAnchorBlockEntity`, `GateLayout`, `GateCoreBlockEntity`, new `DoorType`) are pushed as a work-in-progress commit. **The branch does not compile until the rest lands.** Last commit that builds: `8d0940d` |
| First-attune stall fix (async chunk loading) | Planned, next | Part of the backend change |
| First-open blank flash fix (warm portals) | Planned, next | Part of the backend change |
| Artificial Door, Devil Gate | Planned | Blocks, items, recipes, loot, textures |
| Smoke Door, En Family Door | Planned | Blocks, item, worldgen gatehouse |
| Tests for every door, multiplayer attempt | Planned | Extend `DoorQa`, `DoorClientQa` |
| Docs, handoff, commit and push | Planned | After the tests |

The branch is `claude/seamless-dimensional-doors-wg81cx` on GitHub. Work in progress is pushed as it is written, so the branch may not build between commits. Commits that don't build say so in their message. To build or test, use the last commit marked as building above.

## How the doors will fit together

All five doors share one backend: `DoorLinks` (the saved pair registry), `DoorService` (attune, open, close, cleanup) and `DoorPortal` (the Immersive Portals surface). A door type only says which two dimensions it joins, what shape it is and how it gets linked (`DoorType`).

| Type | Shape | Joins | How it links | Lifetime |
| --- | --- | --- | --- | --- |
| Nether Door (exists) | Two-block door | Hole and Nether, 8:1 | Flint and steel | Until broken |
| Smoke Door | Two-block door, six looks | Hole and Sorcerers' World, 1:1 | Itself, when placed | About 90 s, then dissolves |
| Artificial Door | 4 by 5 frame, 2 by 3 opening, two leaves | Hole and Sorcerers' World, 1:1 | Door Activation Tool on the core | Until broken |
| En Family Door | Two-block door in a generated gatehouse | Sorcerers' World and Hole, 1:1 | Itself, on first use | Until broken |
| Devil Gate | 5 by 5 frame, 3 by 3 opening, two leaves | Hole and Hell, 1:1 | Ritual Dagger on a core holding a Devil Sigil | Until broken |

One-to-one comes from vanilla's `DimensionType.getTeleportationScale`: both new dimension types use coordinate scale 1. Only the Nether keeps 8:1.

### Backend changes

- **`DoorAnchorBlockEntity`** (new, abstract): the shared state every door has (phase, link, owner, lock, portal, close request, expiry) and the geometry questions the service asks: facing, opening centre, size, threshold box, collision. `DimensionalDoorBlockEntity` (two-block doors) and `GateCoreBlockEntity` (frame gates) extend it.
- **`GateLayout`** (new): where the frame, opening and portal of a gate are, measured from its core. The core sits in the bottom edge. The Artificial Door's core may sit under either opening column.
- **Frame gates:** the portal is the far face of the opening, like a door. Two leaves are drawn by the core's renderer and swing outward, toward the traveller, so they never cross the portal. Invisible, unbreakable leaf blocks fill the opening: solid while shut, empty while open. Breaking a frame block collapses the gate and unlinks it. The exit gate is built at the destination with a landing platform, from frame blocks that drop nothing, so linking cannot duplicate materials.
- **Asynchronous attune:** instead of generating the destination chunks on the server thread (the current ~1 s stall), the attune adds a chunk ticket around the target, waits for the chunks on later ticks, then finishes. The player sees a "searching" message. It gives up after 10 s.
- **Warm portals:** a linked door keeps its portal while a player is nearby, even when shut. The shut door hides it, and crossing stays blocked by the door's state, so opening shows the far side at once instead of a blank doorway. The portal is removed once the door is shut and nobody is within about 36 blocks. Cost: the far side's chunks stay loaded for players near a linked door. This is in the performance doc when it lands.
- **Temporary doors:** a door can carry an expiry time. When it passes, the door closes once the doorway is clear, then both ends dissolve and drop nothing.

### New content (gameplay adaptations, awaiting owner approval)

Recipes from the spec are used as given. The rest are proposals:

| Item or block | Source |
| --- | --- |
| Smoke Residue | Not craftable. Lab, clinic and hospital chests, cleric and wandering-trader trades |
| Smoke Condenser | Spec recipe `I R I / C S C / I R I` |
| Smoke Conduit | Proposed `C G C / G S G / C G C` (copper, glass, residue), makes 2 |
| Preserved Smoke Conduit | Proposed shapeless: conduit, honeycomb, residue |
| Reinforced Door Frame | Proposed `I B I / B C B / I B I` (iron, stone bricks, copper), makes 8 |
| Artificial Door Core | Spec recipe `B C B / I M I / B R B` |
| Door Activation Tool, Door Linking Key | Proposed simple shaped recipes |
| Etched Gate Stone | Proposed: polished deepslate, bone, redstone, makes 8 |
| Infernal Door Core | Proposed `E G E / G D G / E R E` (etched gate stone, gold, diamond, redstone block) |
| Ritual Dagger | Proposed: iron, gold, bone |
| Devil Sigil | Not craftable. Crypt, lab and department chests, cleric master trade, wandering-trader rare trade. Never from killing a named Devil. Held in the gate's core, not used up |
| Bottled Door Smoke | Not craftable. Chests and trades. **Interim stand-in** for the sorcerer ability until the magic system (`MAGIC_SYSTEM_DIRECTIVE.md`) exists |

All materials for the first Devil Gate come from the Hole, so Hell is never needed to reach Hell.

The Door Linking Key pairs two existing Artificial Doors you built yourself, one in each dimension, instead of letting the first one build its own exit. Sneak-use with the key locks or unlocks a gate you own.

### Smoke Door looks

Six looks: custom (the default for players), and five owner styles named in the spec. They are simple original pixel motifs on the panel, not character art: a stitched heart, bandage wraps, mushrooms, a skull mark and a cassette shape. Ops can give a styled bottle with `/give @s dorohedoro:door_smoke[dorohedoro:door_style="shin"]`.

### En Family Door

A small generated gatehouse with mushroom ornaments in Sorcerers' World land biomes (about 1 in 40 chunks), plus one guaranteed near the origin. The door links to the Hole on its first use and stays. **Not done:** the spec's reputation guard. There is no reputation system yet; until there is, the door is open to everyone. It is never the only route.

## Rules the work keeps

- Portals respect protection: building an exit fires a cancellable event, and the smoke bottle goes through normal block placement, which protection mods already hook.
- Redstone cannot open any dimensional door or gate. Only a player's use does.
- Magic is never granted automatically.
- Hell must not look like the Nether: the Devil Gate and its landing use deepslate and etched stone, not obsidian, blackstone or purple.
- The Sorcerers' World stays dry.
- Original art only, made by `tools/make-textures.mjs`.

## Open questions for the owner

1. Approve or change the proposed recipes above.
2. Should Smoke Doors stay as a bottle item until magic exists, or wait for the magic system?
3. Should gates be enterable only from the front (as now planned, like a real door) or from both sides? Both sides doubles the portals per gate.
