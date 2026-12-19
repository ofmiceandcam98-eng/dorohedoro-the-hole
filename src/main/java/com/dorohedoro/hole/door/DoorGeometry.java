package com.dorohedoro.hole.door;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import qouteall.q_misc_util.my_util.DQuaternion;

/**
 * Where the portal sits in a door, in the vanilla door convention.
 *
 * <p>A door with {@code FACING = F} was placed by a player looking toward F. The closed panel lies on the near face
 * (the face toward the player) and swings into the block, ending along the hinge face. The portal plane is the far
 * face (set back from it by {@link #SET_BACK}), so the swinging panel always stays in front of the live view and hides
 * whatever part of the opening it covers.
 * The aperture excludes the strip the open panel occupies, so the panel never overlaps the portal.
 *
 * <pre>
 *   F = SOUTH, hinge LEFT (east)       z=0  near face, closed panel
 *        x=0 ................ x=1       |
 *        |  aperture 13/16  |##|        |  ## open panel on the hinge face
 *        +------------------+--+       z=1  far face = portal plane, normal points north (toward the player)
 * </pre>
 */
public final class DoorGeometry {
    /** Panel thickness, same as vanilla doors (3 pixels). */
    public static final double PANEL = 3.0 / 16.0;
    public static final double HEIGHT = 2.0;
    public static final double WIDTH = 1.0 - PANEL;
    /**
     * How far the portal plane sits in from the far face. A door set flush against a wall has that wall right behind
     * the far face; Immersive Portals ignores blocks behind a portal only for a body whose box already overlaps the
     * plane, so with the plane on the face itself the body met the wall first and could not get through. Set back by
     * a panel's thickness, the body overlaps the plane before it reaches the wall. The open panel lies along the
     * hinge face, outside the aperture, so the two never meet.
     */
    public static final double SET_BACK = PANEL;

    private DoorGeometry() {}

    /** Horizontal direction of the hinge face, matching vanilla door shapes. */
    public static Direction hingeDirection(Direction facing, DoorHingeSide hinge) {
        return hinge == DoorHingeSide.LEFT ? facing.getCounterClockWise() : facing.getClockWise();
    }

    public static DoorHingeSide hingeFor(Direction facing, Direction hingeDirection) {
        return facing.getCounterClockWise() == hingeDirection ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT;
    }

    /** Center of the portal opening for a door whose lower half is at {@code lower}. */
    public static Vec3 apertureCenter(BlockPos lower, Direction facing, DoorHingeSide hinge) {
        Vec3 f = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 h = Vec3.atLowerCornerOf(hingeDirection(facing, hinge).getNormal());
        return new Vec3(lower.getX() + 0.5, lower.getY() + HEIGHT / 2.0, lower.getZ() + 0.5)
                .add(f.scale(0.5 - SET_BACK))
                .add(h.scale(-PANEL / 2.0));
    }

    /** Width axis of the portal. Chosen so that {@code axisW x up} is {@code -facing}: the portal faces the player. */
    public static Vec3 axisW(Direction facing) {
        return Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
    }

    public static Vec3 axisH() {
        return new Vec3(0, 1, 0);
    }

    /**
     * Rotation that carries a traveller through door {@code a} so they leave door {@code b} walking away from it:
     * door a's content direction (+facingA) maps to b's arrival direction (-facingB). Identity when b faces opposite a.
     */
    public static DQuaternion rotationBetween(Direction facingA, Direction facingB) {
        Vec3 from = Vec3.atLowerCornerOf(facingA.getNormal());
        Vec3 to = Vec3.atLowerCornerOf(facingB.getOpposite().getNormal());
        for (int degrees = 0; degrees < 360; degrees += 90) {
            DQuaternion q = DQuaternion.rotationByDegrees(new Vec3(0, 1, 0), degrees);
            if (q.rotate(from).distanceToSqr(to) < 1.0E-6) {
                return q;
            }
        }
        throw new IllegalStateException("No yaw rotation maps " + facingA + " to " + facingB.getOpposite());
    }

    /** Hinge side a partner door needs so the open panels line up on both sides of the crossing. */
    public static DoorHingeSide partnerHinge(Direction facingA, DoorHingeSide hingeA, Direction facingB) {
        DQuaternion q = rotationBetween(facingA, facingB);
        Vec3 h = q.rotate(Vec3.atLowerCornerOf(hingeDirection(facingA, hingeA).getNormal()));
        Direction mapped = Direction.getNearest(h.x, h.y, h.z);
        return hingeFor(facingB, mapped);
    }

    /** The door's own two cells. Anything inside this box is standing in the doorway. */
    public static AABB threshold(BlockPos lower) {
        return new AABB(lower.getX(), lower.getY(), lower.getZ(), lower.getX() + 1, lower.getY() + HEIGHT, lower.getZ() + 1);
    }
}
