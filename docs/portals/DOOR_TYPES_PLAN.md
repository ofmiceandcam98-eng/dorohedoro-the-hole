# The five doors: design and state

**Status (2026-12-05): built, and tested on a dedicated server, in one graphical client, and with two real clients on a dedicated server.** This page was the plan; the table below now says what each step reached and where the evidence is. Rows count as verified only where `docs/TEST_RESULTS.md` has the run.

Owner's request (2026-12-04): "Make those doors and whatever else we need to get it to work how we want." That means the Smoke Door, Artificial Door, En Family Door and Devil Gate from `docs/spec/SANDBOX_DIRECTIVE.md`, on the seamless backend the Nether Door already uses, plus fixes for the two known door defects and a multiplayer test. On 2026-12-05 the owner asked to "finish the door system".

## Where things stand

| Step | State | Evidence |
| --- | --- | --- |
| Sorcerers' World and Hell dimensions | `server_verified` | Realm survey 18/18 on seed 12345, `docs/evidence/realms/report-12345.json` |
| Shared backend for doors and frame gates | `server_verified` | `tools/door-qa.sh 12345`: 149/149 fresh, 18/18 after restart |
| First-attune stall fix (chunk ticket, finish on a later tick) | `server_verified` | Longest server tick gap while linking: 83 ms (Nether Door), 55 ms (Artificial Door), 71 ms (Devil Gate). Before the fix: about 1 s |
| First-open blank flash fix (warm portals) | `client_verified` for the Artificial Door | Shot `14b_gate_opening_t8` in `docs/evidence/portals/client/` shows the Sorcerers' World through the half-open leaves 8 ticks after use; before the fix the doorway stayed blank for about 10 ticks. The client also recorded the portal present while the gate was shut. The Nether Door shots are taken from an angle where the swinging leaf hides the opening, so they neither show nor rule out a flash |
| Artificial Door | `server_verified`, `client_verified` | 33 server checks, 3 restart checks, and the client walk in shots `13`–`16` (opened, walked into the Sorcerers' World, looked back) |
| Devil Gate | `server_verified` | 29 server checks. Not looked at in a client |
| Smoke Door | `server_verified` | 10 server checks: links, opens, shares its look and expiry, dissolves, drops nothing. No entity crossing test for it yet |
| En Family Door | `server_verified` | 14 server checks, 1 restart check, and the realm survey finding the guaranteed gatehouse. No entity crossing test for it yet. Reputation guard **not built** |
| Two-player test (dedicated server, two real clients), Nether Door | `server_verified`, `client_verified` | 8/8 server checks; both players crossed with no screen, closed from the far side. `docs/evidence/portals/mp/` |
| Real GPU, shaders, Create, three or more players | **Not run** | |

The branch is `claude/seamless-dimensional-doors-wg81cx` on GitHub. Its head builds.

### Known behaviour worth knowing

- **Entities cross only when the far side is loaded.** Immersive Portals holds anything at the portal plane until the destination chunk is loaded. For a player that is never visible, because a warm portal loads the far side as they walk up. For a dropped item thrown into a door nobody is standing near, it waits at the doorway.
- **Warm portals keep the far side loaded** near linked doors, even shut ones: the portal is made when a player comes within 20 blocks and removed once the door is shut and nobody is within 36. That is what removes the blank flash. The cost is in `PORTAL_PERFORMANCE.md`.
- **The experimental-settings prompt.** Vanilla shows "Worlds using Experimental Settings are not supported" the first time a world with the mod's data-driven dimensions is opened. It is a one-time click per world. It is not suppressed.
- **Gates are entered from the front only**, like a door. Walking into the back of a shut or open gate does nothing (open question 3).

## How the doors fit together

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
- **Asynchronous attune:** instead of generating the destination chunks on the server thread (which stalled the server about 1 s), the attune adds a chunk ticket around the target, waits for the chunks on later ticks, then finishes. The player sees a "searching" message. It gives up after 10 s.
- **Warm portals:** a linked door keeps its portal while a player is nearby, even when shut. The shut door hides it, and crossing stays blocked by the door's state, so opening shows the far side at once instead of a blank doorway. It is made when a player comes within 20 blocks and removed once the door is shut and nobody is within 36. Cost: the far side's chunks stay loaded for players near a linked door (see `PORTAL_PERFORMANCE.md`).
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
