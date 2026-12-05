package com.dorohedoro.hole.door;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Where everything in a frame gate is, measured from its core.
 *
 * <p>The core sits in the bottom edge of the frame. {@code facing} is the way a traveller walks through (the direction
 * the builder looked when placing the core). {@code k} counts cells along the frame, toward {@code facing.getClockWise()},
 * with the core at k = 0; {@code r} counts rows up, with the core's row at r = 0. The opening spans
 * {@code k = minK .. minK + width - 1} and {@code r = 1 .. height}; the frame is the ring one cell around it.
 *
 * <pre>
 *   Artificial Door (width 2, minK 0)     Devil Gate (width 3, minK -1)
 *      k: -1 0 1 2                           k: -2 -1 0 1 2
 *         F  F F F                               F  F F F F
 *         F  . . F                               F  . . . F
 *         F  . . F                               F  . . . F
 *         F  . . F                               F  . . . F
 *         F  C F F                               F  F C F F
 * </pre>
 *
 * A builder may put the Artificial Door's core under either opening column, so its layout is also tried with
 * minK = -1. The portal is the far face of the opening and faces back toward the traveller, as in a door.
 */
public record GateLayout(BlockPos core, Direction facing, int minK, int width, int height) {
    public static GateLayout of(BlockPos core, Direction facing, DoorType type, int minK) {
        return new GateLayout(core.immutable(), facing, minK, type.gateWidth(), type.gateHeight());
    }

    /** Opening offsets this type's core may sit under, in the order validation tries them. */
    public static int[] candidateMinK(DoorType type) {
        return type.gateWidth() == 3 ? new int[]{-1} : new int[]{0, -1};
    }

    public Direction along() {
        return facing.getClockWise();
    }

    public BlockPos cell(int k, int r) {
        return core.relative(along(), k).above(r);
    }

    public List<BlockPos> opening() {
        List<BlockPos> cells = new ArrayList<>(width * height);
        for (int r = 1; r <= height; r++) {
            for (int k = minK; k < minK + width; k++) {
                cells.add(cell(k, r));
            }
        }
        return cells;
    }

    public List<BlockPos> frame() {
        List<BlockPos> cells = new ArrayList<>();
        for (int r = 0; r <= height + 1; r++) {
            for (int k = minK - 1; k <= minK + width; k++) {
                boolean inside = r >= 1 && r <= height && k >= minK && k < minK + width;
                if (!inside && !(k == 0 && r == 0)) {
                    cells.add(cell(k, r));
                }
            }
        }
        return cells;
    }

    /** True if {@code pos} is part of this gate: frame, opening or core. */
    public boolean contains(BlockPos pos) {
        Direction a = along();
        int dx = pos.getX() - core.getX(), dz = pos.getZ() - core.getZ();
        int k = dx * a.getStepX() + dz * a.getStepZ();
        int depth = dx * facing.getStepX() + dz * facing.getStepZ();
        int r = pos.getY() - core.getY();
        return depth == 0 && r >= 0 && r <= height + 1 && k >= minK - 1 && k <= minK + width;
    }

    /** Centre of the portal: middle of the opening, on its far face. */
    public Vec3 apertureCenter() {
        Vec3 alongStep = Vec3.atLowerCornerOf(along().getNormal());
        Vec3 forward = Vec3.atLowerCornerOf(facing.getNormal());
        return new Vec3(core.getX() + 0.5, core.getY() + 1 + height / 2.0, core.getZ() + 0.5)
                .add(alongStep.scale(minK + (width - 1) / 2.0))
                .add(forward.scale(0.5));
    }

    /** The opening cells as one box. */
    public AABB threshold() {
        BlockPos a = cell(minK, 1), b = cell(minK + width - 1, height);
        return new AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
    }

    /** Everything the gate occupies, for render bounds. */
    public AABB bounds() {
        BlockPos a = cell(minK - 1, 0), b = cell(minK + width, height + 1);
        return new AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
    }
}
