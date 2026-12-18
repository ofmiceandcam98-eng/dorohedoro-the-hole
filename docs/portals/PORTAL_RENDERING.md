# Portal rendering

> **Update (2026-12-18).** Frame gates are gone. The Artificial Door and Devil Gate are now the Sorcerers' World Door and the Hell Gate Door, seamless two-block doors on this same backend, and saved gates turn into doors. This branch's own Smoke Door is replaced by the magic system's. Where this page speaks of gates, leaves or the Smoke Door bottle, it describes the earlier build. Current state: `DOOR_TYPES_PLAN.md`.

## Two layers

1. **The door panel.** Our own `DimensionalDoorRenderer` is a block entity renderer.
   - It draws the 3/16-thick panel as two textured boxes (the bottom and top halves).
   - It rotates the panel about the hinge edge by `openness × 90°`.
   - `openness` comes from the synced phase and its start tick, with cosine easing over 14 ticks. It's evaluated every frame with partial ticks, so the swing is smooth at any frame rate.
   - The block model itself only provides the particle texture. The block entity renderer draws everything else, so the panel can animate.
2. **The far world.** Immersive Portals draws the destination through the `DoorPortal` entity's rectangle:
   - It renders the destination level from a camera moved through the portal transform, then clips at the portal plane (`FrontClipping`).
   - It uses the stencil renderer by default.
   - This is a real render of the real destination: its terrain, its entities, its time of day. It is not a texture, a screenshot or a particle effect.

The panel sits in front of the portal plane: the portal is the cell's far face, and the panel swings inside the cell. So as the door opens, the panel really occludes the far world, then uncovers it. No compositing trick is involved.

## Perspective

IP renders the far side from the viewer's actual eye position. Side views show the far world at the matching angle and parallax. The client test takes a view from each side (shots 04 and 05).
- From the hinge side, the open panel's face covers most of the doorway, as a real door would.
- From the other side, the Nether shows through at an angle.

## Evidence

Graphical client test, 1280×720, Mesa llvmpipe (software GL 4.5), render distance 6. Screenshots are in [`docs/evidence/portals/client/`](../evidence/portals/client/):

| Shot | What it shows |
| --- | --- |
| `01_closed` | Closed Nether Door in the Hole. |
| `02a/b/c_opening_t4/t8/t12` | Swing at client-measured openness 0.11 / 0.50 / 0.89. |
| `03_open_live_nether` | Open door: Nether netherrack and a piglin standing in the Nether, seen live through the doorway from the Hole. |
| `04_perspective_right`, `05_perspective_left` | Off-axis views. |
| `06_third_person_halfway` | Third person from behind while the player straddles the doorway. |
| `07_third_person_front_halfway` | Same moment, third-person front camera. The camera itself has passed through the portal: we look from the Nether back through the exit door at the player, who is still in the Hole, with the Hole live behind them. |
| `08_arrived_first_person` | In the Nether. Vanilla's "We Need to Go Deeper" advancement fired, so the dimension change is real. |
| `09_look_back_through_exit` | Looking back from the Nether through the exit door: the Hole, live. |
| `10_returned_to_hole` | Walked back; in the overworld again. |
| `11a/b_closing`, `12_closed_again` | Closing swing and closed door. |

## Fixed: blank fill on first open

**What happened (up to 2026-12-04):** on the first open of a pair, for about 10 ticks of the swing, the uncovered part of the doorway showed a flat pale fill instead of the far side. The portal entity was only created when the door started opening, and the client didn't have the destination chunks yet, so IP drew a placeholder until they arrived.

**Fix (2026-12-05): warm portals.** `DoorService` now creates a linked door's portal when a player comes within 20 blocks, while the door is still shut. The shut leaves hide it, and the door's phase blocks crossing, so nothing changes for the player except that the far side is already loaded when it opens. The portal is removed once the door is shut and nobody is within 36 blocks.

**Evidence:** the client test recorded the Artificial Door's portal present while the gate was shut, and shot `14b_gate_opening_t8` shows the Sorcerers' World through the half-open leaves 8 ticks after use. The Nether Door's opening shots are taken from an angle where the swinging leaf covers the doorway, so they don't show it either way. Cost: see [PORTAL_PERFORMANCE.md](PORTAL_PERFORMANCE.md).

## Partial-body rendering

IP's `CrossPortalEntityRenderer` draws an entity that straddles a portal in both worlds, clipped at the plane. This is on by default (`correctCrossPortalEntityRendering = true`). Shot `07` shows the player rendered through the portal from the far side while still standing in the Hole.

We have **not** taken a dedicated close-up proving the clip line on the body, for example from a side camera at the plane. That's on the QA list.

## Not verified

- Shader packs (Iris/Oculus) and Distant Horizons. See [PORTAL_COMPATIBILITY.md](PORTAL_COMPATIBILITY.md).
- Real GPUs. All graphical evidence so far is software rendering in a headless container.
- Other players seeing someone mid-crossing. The two-player test shows each player arriving and seeing the other in the Nether afterwards (`docs/evidence/portals/mp/`), not the clipped body during the crossing.
