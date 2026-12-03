# Seamless doors — architecture

## One backend, five doors

All dimensional doors share one block class, one block entity, one service and one portal entity. A door type is a row in an enum: its two dimensions and its name. Nothing else is per-door code.

```
DoorType (enum)              SMOKE_DOOR, ARTIFICIAL_DOOR, EN_FAMILY_DOOR, DEVIL_GATE, NETHER_DOOR
  └─ sideA / sideB dims      e.g. NETHER_DOOR = overworld ↔ minecraft:the_nether
DimensionalDoorBlock         extends vanilla DoorBlock (+ EXIT property), one instance per type
DimensionalDoorBlockEntity   phase (CLOSED/OPENING/OPEN/CLOSING), link id, owner, lock, portal id
DoorService                  attune · open · close · tick · break — all server logic
DoorPlacement                8:1 scaling, safe-spot search, platform, exit door placement
DoorLinks (SavedData)        pairs of GlobalPos, persisted in the overworld's data folder
DoorGeometry                 aperture rectangle, axes and rotation from facing + hinge
DoorPortal extends Portal    Immersive Portals entity; server veto in canTeleportEntity
DimensionalDoorEvent         cancellable hook (ATTUNE / BUILD_EXIT / OPEN) for claims & permissions
DimensionalDoorRenderer      client: draws the swinging panel
DoorClient                   client: renderer registration
```

| Door | Status |
| --- | --- |
| Nether Door | **Implemented and tested** (server, restart, and a graphical client test) |
| Smoke Door, Artificial Door, En Family Door, Devil Gate | **Enum rows exist, no block yet.** The Sorcerers' World and Hell dimensions are Phase 3 and don't exist yet. `DoorType.isAvailable(server)` returns false until both dimensions are registered. Adding each door is: one `DeferredBlock` like `NETHER_DOOR`, a texture pair, a loot table and a recipe. No new logic. |

## Life of a door pair

```
place ──► CLOSED, unlinked
          │ flint & steel (server: DoorService.attune)
          ▼
  find target (8:1 for Nether) ─► reuse orphan │ safe spot │ build platform
  ATTUNE event (cancellable) ─► place exit door (EXIT=true) ─► DoorLinks.create
          │
          ▼
CLOSED, linked ── right-click (OPEN event) ──► OPENING (14 ticks, both doors)
          │  two DoorPortal entities spawned at once, A→B and B→A
          ▼
        OPEN  ── right-click ──► close requested
          │  every 4 ticks: is anything in either doorway? yes → wait
          ▼
       CLOSING (14 ticks) ─► portals removed ─► CLOSED
```

- **Break either door:** its portal is removed and the link is deleted. The partner's chunk is loaded, its portal removed, and it is set to CLOSED and unlinked.
- **Each `DoorPortal` checks itself every 10 ticks** and discards itself if its anchor door is gone, closed, or points at a different portal. That guards against stray portals after crashes, `/fill`, or explosions.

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
  door/DoorType.java  DoorGeometry.java  DoorLinks.java  DoorService.java  DoorPlacement.java
  door/DimensionalDoorBlock.java  DimensionalDoorBlockEntity.java  DimensionalDoorEvent.java  DoorPortal.java
  door/DoorQa.java (server test)  DoorClientQa.java (client test)
  registry/ModDoors.java
  client/DimensionalDoorRenderer.java  client/DoorClient.java
tools/door-qa.sh  tools/door-qa-client.sh  tools/datagen-fml.toml
```
