# Portal crossing

## Mechanism

Crossing is Immersive Portals' own, unchanged:
- **Client:** each frame, the client checks whether the camera moved across a portal's rectangle (`ClientTeleportationManager.tryTeleport`). If it did, it switches the player to the destination world and transformed position in that same frame. There's no screen, fade or respawn.
- **Server:** the client's request is validated by `ServerTeleportationManager.validatePlayerTeleportationAndGetReason`. On top of IP's checks, our `DoorPortal.canTeleportEntity` refuses if:
  - either door is not open (OPENING or OPEN), or
  - the door no longer owns this portal.
- **Non-player entities** are moved by the server when their eye position crosses the plane during their tick.

## Measured (graphical client test, final run)

The player walked through with vanilla movement input at sneaking speed, crossed into the Nether, turned around, and walked back. The eye position is logged every tick relative to the doorway of the side the player is in. Both doorways share axes, so a seamless crossing shows no jump.

| | Before | After | Eye step |
| --- | --- | --- | --- |
| Hole → Nether (tick 741→742) | (0.063, 0.27, 0.047) | (0.061, 0.27, 0.109) | 0.06 blocks |
| Nether → Hole (tick 838→839) | (0.069, 0.27, −0.002) | (0.070, 0.27, −0.067) | 0.065 blocks |

The eye step at each crossing equals one tick of sneak walking. The only larger steps in the whole track (0.35 blocks) are the eye-height change between standing and sneaking.

**No screen** was shown while walking (`screens_shown_while_walking: []`). A loading or "downloading terrain" screen would appear there.

Raw data: [`docs/evidence/portals/client-report.json`](../evidence/portals/client-report.json) (`eye_track`).

## Server side (dedicated-server test)

| Check | Result |
| --- | --- |
| Portal at the door's far face, mapping aperture to aperture | pass |
| Portal normal faces the approaching player; walking in continues out of the exit in the same direction | pass |
| Round trip (A→B→A transform) returns to the start | pass |
| Each side's portal leads to the other's dimension | pass |
| A closing door lets nobody through (`canTeleportEntity` false) | pass |
| Item entity moving at 0.15 blocks/tick crosses into the Nether and arrives on the far side of the exit door, exactly one copy | pass |
| Open pair survives a server restart and still validates | pass |

## Bidirectional

Each open pair has two portals, A→B and B→A, created and removed together. The client test walked both ways.

## Not verified

- **Other players watching a crossing** (needs a dedicated server plus 2–3 real clients).
- **Fast movement**: sprinting, elytra or ender pearls through a door.
- **Riding entities** (boats, minecarts, horses) through a door.
- **Lag:** crossing under high latency, where IP's `lagAttackProof` validation may snap players back.
