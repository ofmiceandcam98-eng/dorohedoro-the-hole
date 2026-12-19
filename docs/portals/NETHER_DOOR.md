# Nether Door

The first dimensional door, and the reference for the other four. It links the Hole (the overworld) and the Nether.

## Player flow

1. **Craft** (recipe pending owner approval, see below) and place it like a vanilla door. It is a 1×2 iron-door-like block: diamond pickaxe, hardness 25, blast resistance 1200, immune to pistons, the Wither and the Ender Dragon. It gives off a faint ember glow (light 3).
2. **Attune** by using flint and steel on it (costs 1 durability). The server finds or builds the paired door on the other side. The door says "attuned" and plays a sound.
3. **Open** with right-click. Both doors swing open together. The doorway shows the real Nether, live.
4. **Walk through.** There is no loading screen and no teleport. You walk from one world into the other.
5. **Close** with right-click. If anything is standing in either doorway, the close waits ("waiting for the doorway to clear") and happens as soon as it's empty. The portal is never cut while someone is inside it.
6. **Lock**: the owner (or an op) sneak-right-clicks to lock or unlock. A locked door can't be opened or attuned by others.

## Destination rules

- **Scale 8:1**, using vanilla's `DimensionType.getTeleportationScale`. A door at overworld (x, z) targets Nether (x/8, z/8), clamped inside the destination world border. The server test checks that the exit lands near that target.
- **Order of search:**
  1. Reuse an unlinked Nether Door of the same type within 12 blocks horizontally of the target (an orphaned exit from a broken pair). Re-attuning never piles up extra doors.
  2. Otherwise find the nearest safe spot within 12 blocks horizontally and 48 vertically. Distance is weighted dx² + dz² + 2·dy², so the search prefers staying at the same height.
  3. Otherwise build a small platform: clear a 3×2×3 pocket, lay an obsidian floor, and turn nearby fluids to obsidian.
- **A safe spot** means:
  - both door cells and the arrival cell in front are replaceable, with no fluid and no fire;
  - sturdy floors that are not magma or another door;
  - no lava within one block;
  - inside the world border.
- **In the Nether** the platform's Y is kept below the bedrock ceiling. Elsewhere it uses the surface heightmap.
- The exit door faces the opposite way to the entrance, so walking forward through one door walks you forward out of the other. Its hinge is mirrored, so the two panels swing the same way as seen by someone walking through.
- Exit doors (`EXIT=true`) drop nothing when broken, so a pair can't be duplicated. Breaking either door unlinks both, removes both portals and closes the survivor. Using flint and steel on the survivor re-attunes it (re-using the orphan).
- Attuning from the Nether side works too. It targets the overworld at ×8 (tested: a Nether door at (41,65,44) paired with overworld (328,65,352)).
- Attuning in a dimension the door doesn't serve (e.g. the End) is refused with a message.

## Pairing persistence

- Links are saved in `data/dorohedoro_doors.dat` in the overworld (`DoorLinks`, a `SavedData`): id, type, owner, both positions and creation time.
- Each door's block entity stores its link id, owner, lock, phase and current portal id.
- Portals are entities that live only while a pair is open. Each checks its door every 10 ticks and removes itself if the door is gone or shut. The server restart test shows an open pair survives a restart with a working portal.

## Vanilla Nether portals

Unchanged. Immersive Portals' `netherPortalMode` defaults to `adaptive`: obsidian portals still light, link and teleport as vanilla, and IP makes them see-through where it can. Server owners can set it to `vanilla` in `config/immersive_portals.json`. The Nether Door neither uses nor blocks vanilla portals.

## Recipe — pending owner approval

```
O O O     O = obsidian
O D O     D = iron door
O R O     R = block of redstone
```

- **Why this shape:** it needs obsidian, so the player has a diamond pickaxe and lava access, which is the same gate as a vanilla Nether portal (10–14 obsidian plus flint and steel).
- **Why it doesn't trivialize progression:** it costs six obsidian, an iron door and a redstone block, and it only reaches the Nether.
- **Why it's a gameplay adaptation:** it isn't from the source material. The owner should approve or replace it. The recipe is in `ModRecipes` with that comment.

## Messages

See the `dorohedoro.door.*` keys in `en_us.json`:
- not_attuned, already_attuned, attuned, link_broken
- wrong_dimension.nether_door, no_destination, no_safe_exit, refused
- locked, unlocked, locked_by_owner
- busy, waiting_for_clear

## Known limits

- The **first attune into an unvisited area takes about 2 to 3 seconds** of wall time while the Nether chunks generate in the background. The player sees a "searching" message. The server keeps ticking: the longest tick gap measured during it was 83 ms (it used to stall about 1 s). Re-using an exit takes 0.5 ms. See [PORTAL_PERFORMANCE.md](PORTAL_PERFORMANCE.md).
- The safe-spot search is limited to 12 blocks around the target. If nothing is safe it builds a platform, so attuning succeeds unless the event is cancelled or the destination is missing.
