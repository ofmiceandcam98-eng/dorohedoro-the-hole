package com.dorohedoro.hole.door;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/**
 * Finds or builds the far end of a frame gate. An unlinked, formed gate of the same type near the target is reused
 * first, so re-linking never scatters new gates. Otherwise a matching frame, core and closed leaves are built on a
 * landing platform at the flattest clear spot near the target. Built frames and cores are marked as generated and drop
 * nothing.
 *
 * <p>The landing is stone bricks for the Artificial Door and polished deepslate for the Devil Gate: nothing about it
 * should look like a Nether portal.
 */
final class GatePlacement {
    static final int SEARCH_RADIUS = 8;

    private GatePlacement() {}

    static @Nullable DoorPlacement.Exit findUnlinkedGate(ServerLevel level, BlockPos target, DoorType type, DoorLinks links, Set<GlobalPos> busy) {
        DoorPlacement.Exit best = null;
        double bestDistance = Double.MAX_VALUE;
        int r = DoorPlacement.SEARCH_RADIUS;
        for (int cx = (target.getX() - r) >> 4; cx <= (target.getX() + r) >> 4; cx++) {
            for (int cz = (target.getZ() - r) >> 4; cz <= (target.getZ() + r) >> 4; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!(be instanceof GateCoreBlockEntity core) || core.doorType() != type || !core.formed()
                            || links.get(core.linkId()) != null || busy.contains(GlobalPos.of(level.dimension(), core.getBlockPos()))
                            || !core.isIntact(level)) {
                        continue;
                    }
                    BlockPos pos = core.getBlockPos();
                    double dx = pos.getX() - target.getX(), dz = pos.getZ() - target.getZ();
                    double distance = dx * dx + dz * dz;
                    if (distance <= r * r && distance < bestDistance) {
                        bestDistance = distance;
                        best = new DoorPlacement.Exit(pos, core.facing(), true);
                    }
                }
            }
        }
        return best;
    }

    /** Builds a fresh exit gate facing {@code facing}. Returns null if every candidate spot holds a block entity. */
    static @Nullable DoorPlacement.Exit buildExitGate(ServerLevel level, BlockPos target, Direction facing, @Nullable ServerPlayer player, DoorType type) {
        DoorPlacement.loadArea(level, target);
        int minK = GateLayout.candidateMinK(type)[0];
        BlockPos best = null;
        long bestScore = Long.MAX_VALUE;
        for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
            for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
                int x = target.getX() + dx, z = target.getZ() + dz;
                int y = Mth.clamp(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z),
                        level.getMinBuildHeight() + 2, DoorPlacement.topY(level) - type.gateHeight());
                BlockPos core = new BlockPos(x, y, z);
                if (!level.getWorldBorder().isWithinBounds(core)) {
                    continue;
                }
                long score = score(level, GateLayout.of(core, facing, type, minK));
                if (score >= 0) {
                    score += (long) dx * dx + (long) dz * dz;
                    if (score < bestScore) {
                        bestScore = score;
                        best = core;
                    }
                }
            }
        }
        if (best == null) {
            return null;
        }
        DimensionalDoorEvent event = new DimensionalDoorEvent(DimensionalDoorEvent.Action.BUILD_EXIT, player, level, best, type,
                GlobalPos.of(level.dimension(), best));
        if (NeoForge.EVENT_BUS.post(event).isCanceled()) {
            return null;
        }
        build(level, GateLayout.of(best, facing, type, minK), type, player);
        return new DoorPlacement.Exit(best, facing, false);
    }

    /**
     * Cost of building here: blocks to cut away plus floor to fill, or -1 if a block entity (a chest, another door)
     * stands in the way. Lower is better.
     */
    private static long score(ServerLevel level, GateLayout layout) {
        long cost = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int k = layout.minK() - 2; k <= layout.minK() + layout.width() + 1; k++) {
            for (int d = -1; d <= 3; d++) {
                for (int r = -1; r <= layout.height() + 2; r++) {
                    set(cursor, layout, k, d, r);
                    BlockState state = level.getBlockState(cursor);
                    if (state.hasBlockEntity()) {
                        return -1;
                    }
                    if (r == -1) {
                        if (!state.isFaceSturdy(level, cursor, Direction.UP)) {
                            cost += 4;
                        }
                    } else if (!state.canBeReplaced() || !state.getFluidState().isEmpty()) {
                        cost += 3;
                    }
                }
            }
        }
        return cost;
    }

    /** Clears the volume, lays the landing, and puts up the frame, core and closed leaves. */
    private static void build(ServerLevel level, GateLayout layout, DoorType type, @Nullable ServerPlayer player) {
        BlockState floor = (type == DoorType.DEVIL_GATE ? Blocks.POLISHED_DEEPSLATE : Blocks.STONE_BRICKS).defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int k = layout.minK() - 2; k <= layout.minK() + layout.width() + 1; k++) {
            for (int d = -2; d <= 4; d++) {
                for (int r = -1; r <= layout.height() + 3; r++) {
                    set(cursor, layout, k, d, r);
                    boolean inside = d >= -1 && d <= 3 && r >= 0 && r <= layout.height() + 2;
                    boolean isFloor = d >= -1 && d <= 3 && r == -1;
                    if (inside) {
                        level.setBlock(cursor, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    } else if (isFloor) {
                        level.setBlock(cursor, floor, Block.UPDATE_ALL);
                    } else if (!level.getFluidState(cursor).isEmpty()) {
                        level.setBlock(cursor, floor, Block.UPDATE_ALL); // Seal any fluid next to the landing.
                    }
                }
            }
        }
        BlockState frame = GateFrames.frameBlock(type).defaultBlockState().setValue(GateFrameBlock.GENERATED, true);
        for (BlockPos pos : layout.frame()) {
            level.setBlock(pos, frame, Block.UPDATE_ALL);
        }
        Block coreBlock = type == DoorType.DEVIL_GATE
                ? com.dorohedoro.hole.registry.ModDoors.INFERNAL_DOOR_CORE.get()
                : com.dorohedoro.hole.registry.ModDoors.ARTIFICIAL_DOOR_CORE.get();
        level.setBlock(layout.core(), coreBlock.defaultBlockState()
                .setValue(GateCoreBlock.FACING, layout.facing()).setValue(GateCoreBlock.EXIT, true), Block.UPDATE_ALL);
        if (level.getBlockEntity(layout.core()) instanceof GateCoreBlockEntity core) {
            core.setFormed(true, layout.minK());
            if (player != null) {
                core.setOwner(player.getUUID());
            }
        }
        GateFrames.placeLeaves(level, layout, false);
    }

    /**
     * Gate-local cell to world position: k along the frame, d toward the gate's front (the side travellers arrive on,
     * opposite {@code facing}), r rows above the core.
     */
    private static void set(BlockPos.MutableBlockPos cursor, GateLayout layout, int k, int d, int r) {
        Direction along = layout.along();
        Direction front = layout.facing().getOpposite();
        BlockPos core = layout.core();
        cursor.set(core.getX() + along.getStepX() * k + front.getStepX() * d, core.getY() + r,
                core.getZ() + along.getStepZ() * k + front.getStepZ() * d);
    }
}
