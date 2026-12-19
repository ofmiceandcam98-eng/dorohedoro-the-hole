# Seamless doors — architecture

> **Update (2026-12-18).** Frame gates are gone. The Artificial Door and Devil Gate are now the Sorcerers' World Door and the Hell Gate Door, seamless two-block doors on this same backend, and saved gates turn into doors. This branch's own Smoke Door is replaced by the magic system's. Where this page speaks of gates, leaves or the Smoke Door bottle, it describes the earlier build. Current state: `DOOR_TYPES_PLAN.md`.

## One backend, five doors

All dimensional doors share one service, one link registry and one portal entity. A door type is a row in an enum: its two dimensions, its shape (`DOOR` or `GATE`), whether it is generated and whether it is temporary.

```
DoorType (enum)              NETHER_DOOR, SMOKE_DOOR, EN_FAMILY_DOOR  (Kind.DOOR, two blocks)
                             ARTIFICIAL_DOOR, DEVIL_GATE              (Kind.GATE, frame + core)
DoorAnchorBlockEntity        shared state: phase, link, owner, lock, portal id, close request, expiry
  ├─ DimensionalDoorBlockEntity   two-block doors (DimensionalDoorBlock, SmokeDoorBlock)
  └─ GateCoreBlockEntity          frame gates (GateCoreBlock, GateFrameBlock, GateLeafBlock)
GateLayout / GateFrames      frame, opening and portal of a gate, measured from its core
DoorService                  attune · open · close · warm portals · expiry · break — all server logic
DoorEvents                   server tick and shutdown hooks (no Immersive Portals types, so datagen loads it)
DoorPlacement, GatePlacement destination search, landing, exit door or exit gate
DoorLinks (SavedData)        pairs of GlobalPos, persisted in the overworld's data folder
DoorGeometry                 aperture rectangle, axes and rotation from facing + hinge
DoorPortal extends Portal    Immersive Portals entity; server veto in canTeleportEntity
DimensionalDoorEvent         cancellable hook (ATTUNE / BUILD_EXIT / OPEN) for claims & permissions
DoorItems, DoorTrades        tools, smoke bottle, sigil; villager and wandering-trader trades
EnGatehouseFeature           worldgen: the En Family gatehouse in the Sorcerers' World
DimensionalDoorRenderer, GateRenderer   client: swinging panel / two outward-swinging leaves
```

| Door | Joins | Status |
| --- | --- | --- |
| Nether Door | Hole ↔ Nether, 8:1 | Server and client tested |
| Artificial Door | Hole ↔ Sorcerers' World, 1:1 | Server and client tested |
| Devil Gate | Hole ↔ Hell, 1:1 | Server tested |
| Smoke Door | Hole ↔ Sorcerers' World, 1:1, about 90 s | Server tested |
| En Family Door | Sorcerers' World ↔ Hole, 1:1 | Server tested |

Per-door detail and evidence: [DOOR_TYPES_PLAN.md](DOOR_TYPES_PLAN.md).

## Life of a door pair

```
place ──► CLOSED, unlinked
          │ attune: flint & steel (Nether) · Door Activation Tool (Artificial) · Ritual Dagger + Devil Sigil (Devil)
          │         itself when placed (Smoke) · itself on first use (En Family)
          ▼
  ATTUNE event (cancellable) ─► chunk ticket around the target ─► "searching" message
          │  each tick: are all needed chunks generated (getChunkNow)? no → wait (gives up after 10 s)
          ▼
  find target ─► reuse orphan │ safe spot │ build landing ─► place exit door or gate ─► DoorLinks.create
          │
          ▼
CLOSED, linked ── player within 20 blocks ──► warm portal pair exists, hidden by the shut door
          │  right-click (OPEN event)
          ▼
OPENING (both ends) ──► OPEN  ── right-click ──► close requested
          │  every 4 ticks: is anything in either doorway? yes → wait
          ▼
       CLOSING ─► CLOSED ─► portals removed once nobody is within 36 blocks
```

- **Crossing is blocked unless both ends are passable**, so a warm portal behind a shut door lets nothing through.
- **Temporary doors (Smoke):** both ends share an expiry. When it passes, the pair closes once the doorway is clear, then both ends dissolve and drop nothing.
- **Break either end:** its portal is removed and the link is deleted. The partner's chunk is loaded, its portal removed, and it is set to CLOSED and unlinked. Breaking any frame block collapses a gate. A Devil Gate's core gives its sigil back.
- **Each `DoorPortal` checks itself every 10 ticks** and discards itself if its anchor is gone or points at a different portal. That guards against stray portals after crashes, `/fill`, or explosions.

## Geometry

Doors follow vanilla's convention:
- `FACING` is the direction the placer looked.
- The closed panel sits on the near face.
- The open panel lies along the hinge side.

The portal is the cell's **far face**:
- **Normal and axes:** normal = −facing, `axisW` = facing.clockwise, `axisH` = up.
- **Size:** 13/16 wide (the 3/16 hinge strip, where the open panel lies, is excluded) × 2 tall.
- **Pairing:** the paired door faces the opposite way, so the transform has no rotation. Walking south into one door, you walk south out of the other. Its hinge is mirrored (`DoorGeometry.partnerHinge`), so both panels swing to the same side from the traveller's view.
- **Occlusion:** the swinging panel is between the viewer and the portal, so the opening reveal is real occlusion, not an effect.

`DoorGeometry.rotationBetween` also handles pairs that aren't opposite (any of the four yaw rotations). This is for future doors placed by hand.

## Server authority

The client never decides anything about doors:
- **Open, close, lock and attune** run in `DoorService` on the server. The block entity syncs only the phase, the lock and the link to clients, for rendering.
- **Crossings** are requested by the IP client and validated by the IP server (`ServerTeleportationManager`). Our `DoorPortal.canTeleportEntity` adds the server-side rule that both doors must be passable and that the portal must be the one the door currently owns. A modified client can't use a closed, broken or stale door.
- **Permissions:** `DimensionalDoorEvent` is posted on the NeoForge event bus before attuning, building an exit, and opening. Claims and permission mods cancel it to refuse.
- **Lock:** only the owner or a permission-level-2 op may lock or unlock.

## Fallback

- The mod declares Immersive Portals as a **required** dependency. Without it, NeoForge refuses to start and names the missing mod, so there is no half-working state.
- In the datagen run (no client, no IP), the door blocks still register, and the portal entity type and renderer are skipped (`ModDoors.backendPresent()`).
- **Server operators:** if IP's rendering conflicts with a shader pack or another mod, IP's own config (`config/immersive_portals.json`) can lower rendering. For example, `compatibilityRenderMode` or reduced portal rendering. The doors still teleport, because the portal entities still exist and are still validated.

## Files

```
src/main/java/com/dorohedoro/hole/
  door/DoorType.java  DoorAnchorBlockEntity.java  DoorGeometry.java  DoorLinks.java  DoorService.java  DoorEvents.java
  door/DoorPlacement.java  GatePlacement.java  GateLayout.java  GateFrames.java
  door/DimensionalDoorBlock.java  DimensionalDoorBlockEntity.java  SmokeDoorBlock.java  SmokeStyle.java
  door/GateCoreBlock.java  GateCoreBlockEntity.java  GateFrameBlock.java  GateLeafBlock.java
  door/DimensionalDoorEvent.java  DoorPortal.java  DoorItems.java  DoorTrades.java
  door/DoorQa.java  GateQa.java (server test)  DoorClientQa.java (client test)
  door/MultiplayerQa.java  MultiplayerClientQa.java (two-player test)
  worldgen/EnGatehouseFeature.java
  registry/ModDoors.java
  client/DimensionalDoorRenderer.java  GateRenderer.java  DoorClient.java
tools/door-qa.sh  tools/door-qa-client.sh  tools/mp-qa.sh  tools/datagen-fml.toml
```
