# Portal networking

## What we send

We add **no packets of our own**. Door state reaches clients through vanilla channels:

| Data | Channel | When |
| --- | --- | --- |
| Door open/closed, hinge, half, `EXIT` | Block state updates (`Block.UPDATE_CLIENTS`) | Each phase change |
| Phase, phase start tick, lock, link id | Block entity update packet (`ClientboundBlockEntityDataPacket` via `getUpdateTag`) | Each phase or lock change, and on chunk send |
| Portal geometry and destination | Immersive Portals' entity spawn and sync for `DoorPortal` | On open; removed on close |

- The client animates the panel from the phase and `phaseStart` alone, using the shared game time. There's no per-tick traffic while a door swings.
- The **link id and owner UUID** are sent so the client could show them in a tooltip later. Positions of the far door are never sent to the client by us. IP sends the portal's destination, which it needs to render.

## What Immersive Portals sends

Read from `aede93a`:
- **Destination chunks.** `ChunkVisibility` decides which chunks of the far dimension a player near a portal can see. IP sends them on its own packet channel and keeps a client world per dimension. Players near an open door receive Nether chunks while standing in the overworld.
- **Entities on the far side** are tracked to players who can see them through a portal. That's why the piglin behind the exit shows up in the client test screenshot.
- **Crossing.** The client sends a teleport request when its camera crosses a portal. The server validates it (`ServerTeleportationManager.validatePlayerTeleportationAndGetReason`). A refused request snaps the player back.
- **Other players crossing.** The server moves the player entity between dimensions and IP keeps it visible on both sides while it straddles (`CrossPortalEntityRenderer`).

## Multiplayer

- **Server-authoritative:** all door actions run on the server thread. Two players clicking the same door in the same tick are served in order. The second sees "busy" if the door is mid-swing.
- **Occupancy check:** the close waits until no non-spectator entity's box touches either doorway (threshold box inflated by 0.05). A player standing in the door on either side blocks closing for everyone.
- **What's verified:** the dedicated-server test runs with fake players, which exercises every server path but not real network clients. The graphical test runs one real client against its integrated server. A test with a dedicated server and **2–3 real clients has not been run** yet; see [PORTAL_QA_REPORT.md](PORTAL_QA_REPORT.md).

## Bandwidth notes

- An open door costs what IP costs: destination chunks inside the loading radius (capped at `indirectLoadingRadiusCap = 8` chunks), plus far-side entity tracking.
- A closed door costs nothing. No portal entity exists, so IP loads nothing for it.
- That's the main reason the doors close: an open door is a live window that keeps far chunks loaded for nearby players.
