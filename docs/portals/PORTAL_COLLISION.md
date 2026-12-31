# Portal collision

## What happens in the doorway

Immersive Portals' cross-portal collision (`collision/CollisionHelper.java`, `IPGlobal.crossPortalCollision = true` by default) is what lets an entity stand half in each world:
- While an entity's box straddles a portal plane, its movement is collided against **both** worlds.
- **Near-world collision:** the near world's shapes are clipped to the near side of the plane. The door frame doesn't stop you, and blocks behind the doorway in the Hole don't exist for you.
- **Far-world collision:** the far world's shapes, moved through the portal transform, apply on the far side. You stand on the Nether floor as you step out.

## What our door adds

- The **open door panel** lies along the hinge strip, outside the 13/16-wide aperture. It never overlaps the portal rectangle, so the panel's collision box (vanilla open-door shape) can't trap anyone in the doorway.
- The **door cell itself** is the passage. Vanilla `DoorBlock` collision is empty along the passage when open, which is what we keep.
- The **arrival cell** in front of the exit door must be clear at placement time (`DoorPlacement.isSafe`). You never step out into a wall, fluid or fire.
- **Exits have floors.** A sturdy floor under the exit door and arrival cell is required (not magma, not another door). If none exists, a platform is built with an obsidian floor.
- **Closing never cuts anyone.** The close waits while any entity's box touches either doorway.

## Tested

| Check | Result | Where |
| --- | --- | --- |
| Item entity pushed through at 0.15 blocks/tick crosses and arrives once (no duplicate, no loss) | pass | dedicated-server test |
| Close is deferred while an armor stand stands in the doorway, completes after it's removed | pass | dedicated-server test |
| A real player walks through at sneaking speed with vanilla movement physics | see [PORTAL_QA_REPORT.md](PORTAL_QA_REPORT.md) | client test |

## Not tested

- Mobs path-finding through a door. IP lets entities cross, but vanilla pathfinding doesn't plan routes through portals.
- Minecarts and boats through a door. The door is a 1-wide, 2-tall passage on the floor of the cell, so rails could pass; that's untested.
- Projectiles. IP teleports them, but we haven't tested it.
