package com.dorohedoro.hole.door;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/**
 * Finds or makes the far end of a new door pair.
 *
 * <p>Order of preference, matching how vanilla links Nether portals: an unlinked door of the same type near the
 * target, then a naturally safe spot, then a small cleared platform. All three are deterministic for a given world
 * state, so attuning the same door again lands in the same place instead of scattering new exits.
 */
final class DoorPlacement {
    /** Horizontal search radius around the scaled target, in blocks. */
    static final int SEARCH_RADIUS = 12;
    static final int VERTICAL_RANGE = 48;

    record Exit(BlockPos lower, Direction facing, boolean existing) {}

    private DoorPlacement() {}

    static @Nullable Exit findUnlinkedDoor(ServerLevel level, BlockPos target, DoorType type, DoorLinks links, java.util.Set<GlobalPos> busy) {
        Exit best = null;
        double bestDistance = Double.MAX_VALUE;
        int minChunkX = (target.getX() - SEARCH_RADIUS) >> 4, maxChunkX = (target.getX() + SEARCH_RADIUS) >> 4;
        int minChunkZ = (target.getZ() - SEARCH_RADIUS) >> 4, maxChunkZ = (target.getZ() + SEARCH_RADIUS) >> 4;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!(be instanceof DimensionalDoorBlockEntity door) || door.doorType() != type || links.get(door.linkId()) != null
                            || busy.contains(GlobalPos.of(level.dimension(), door.getBlockPos()))) {
                        continue;
                    }
                    BlockPos pos = door.getBlockPos();
                    double dx = pos.getX() - target.getX(), dz = pos.getZ() - target.getZ();
                    double distance = dx * dx + dz * dz;
                    if (distance <= SEARCH_RADIUS * SEARCH_RADIUS && distance < bestDistance) {
                        bestDistance = distance;
                        best = new Exit(pos, door.getBlockState().getValue(DoorBlock.FACING), true);
                    }
                }
            }
        }
        return best;
    }

    /** Nearest position where a door facing {@code facing} stands on solid ground with clear air on its arrival side. */
    static @Nullable Exit findSafeSpot(ServerLevel level, BlockPos target, Direction facing) {
        loadArea(level, target);
        int top = topY(level);
        int minY = Math.max(level.getMinBuildHeight() + 1, target.getY() - VERTICAL_RANGE);
        int maxY = Math.min(top, target.getY() + VERTICAL_RANGE);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos best = null;
        long bestScore = Long.MAX_VALUE;
        for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
            for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
                for (int y = minY; y <= maxY; y++) {
                    int dy = y - target.getY();
                    long score = (long) dx * dx + (long) dz * dz + 2L * dy * dy;
                    if (score >= bestScore) {
                        continue;
                    }
                    cursor.set(target.getX() + dx, y, target.getZ() + dz);
                    if (isSafe(level, cursor, facing)) {
                        bestScore = score;
                        best = cursor.immutable();
                    }
                }
            }
        }
        return best == null ? null : new Exit(best, facing, false);
    }

    /**
     * Clears a 3 wide, 3 tall landing in front of the exit and lays a floor 5 deep under it, sealing any fluid around the
     * doorway. Over open water it stands on the surface (never below sea level + 1), so you step out onto a small deck,
     * not into the sea. The floor is obsidian for a Nether Door; for a realm door it is the world's own stone, stone bricks
     * in the Hole and the Sorcerers' World, hell rock in Hell, so a realm door never looks like a Nether portal.
     */
    static @Nullable Exit buildPlatform(ServerLevel level, BlockPos target, Direction facing, @Nullable ServerPlayer player, DoorType type) {
        loadArea(level, target);
        int y;
        if (level.dimensionType().hasCeiling()) {
            y = Mth.clamp(target.getY(), level.getMinBuildHeight() + 32, topY(level) - 8);
        } else {
            y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, target.getX(), target.getZ());
            y = Mth.clamp(Math.max(y, level.getSeaLevel() + 1), level.getMinBuildHeight() + 2, topY(level));
        }
        BlockPos lower = new BlockPos(target.getX(), y, target.getZ());
        if (!level.getWorldBorder().isWithinBounds(lower)) {
            return null;
        }
        DimensionalDoorEvent event = new DimensionalDoorEvent(DimensionalDoorEvent.Action.BUILD_EXIT, player, level, lower, type,
                GlobalPos.of(level.dimension(), lower));
        if (NeoForge.EVENT_BUS.post(event).isCanceled()) {
            return null;
        }
        BlockState stone = floorFor(level, type);
        Direction side = facing.getClockWise();
        Direction back = facing.getOpposite(); // Arrival side of the exit door.
        for (int w = -2; w <= 2; w++) {
            for (int d = -3; d <= 5; d++) {
                for (int h = -1; h <= 3; h++) {
                    BlockPos pos = lower.relative(side, w).relative(back, d).above(h);
                    // d < 0 is behind the door: doors are walked through from both sides, so it gets room too.
                    boolean lane = Math.abs(w) <= 1 && d >= -2 && d <= 4;
                    boolean doorway = lane && d <= 1 && h >= 0 && h <= 2;
                    boolean landing = lane && d >= 2 && h >= 0 && h <= 2;
                    boolean floor = Math.abs(w) <= 1 && d >= -3 && d <= 4 && h == -1;
                    BlockState here = level.getBlockState(pos);
                    if (doorway || (landing && (here.canBeReplaced() || !here.getFluidState().isEmpty()))) {
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    } else if (floor) {
                        if (!here.isFaceSturdy(level, pos, Direction.UP) || !here.getFluidState().isEmpty()) {
                            level.setBlockAndUpdate(pos, stone);
                        }
                    } else if (!here.getFluidState().isEmpty() && !landing && d <= 1) {
                        level.setBlockAndUpdate(pos, stone);
                    }
                }
            }
        }
        return new Exit(lower, facing, false);
    }

    private static BlockState floorFor(ServerLevel level, DoorType type) {
        if (type == DoorType.NETHER_DOOR) {
            return Blocks.OBSIDIAN.defaultBlockState();
        }
        if (level.dimension().equals(com.dorohedoro.hole.worldgen.RealmBiomes.HELL)) {
            return com.dorohedoro.hole.registry.ModBlocks.HELL_ROCK.get().defaultBlockState();
        }
        return Blocks.STONE_BRICKS.defaultBlockState();
    }

    static boolean isSafe(ServerLevel level, BlockPos lower, Direction facing) {
        if (!level.getWorldBorder().isWithinBounds(lower)) {
            return false;
        }
        BlockPos arrival = lower.relative(facing.getOpposite()), behind = lower.relative(facing);
        return isOpen(level, lower) && isOpen(level, lower.above()) && isOpen(level, arrival) && isOpen(level, arrival.above())
                && isOpen(level, behind) && isOpen(level, behind.above())
                && isFloor(level, lower.below()) && isFloor(level, arrival.below()) && isFloor(level, behind.below())
                && noLavaAround(level, lower) && noLavaAround(level, arrival) && noLavaAround(level, behind);
    }

    private static boolean isOpen(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.canBeReplaced() && state.getFluidState().isEmpty() && !state.is(Blocks.FIRE) && !state.is(Blocks.SOUL_FIRE);
    }

    private static boolean isFloor(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isFaceSturdy(level, pos, Direction.UP) && !state.is(Blocks.MAGMA_BLOCK) && !(state.getBlock() instanceof DoorBlock);
    }

    private static boolean noLavaAround(ServerLevel level, BlockPos lower) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 2; dy++) {
                    cursor.setWithOffset(lower, dx, dy, dz);
                    if (level.getFluidState(cursor).is(FluidTags.LAVA)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** Highest lower-half y that still leaves room for the door below the build limit or the dimension's ceiling. */
    static int topY(ServerLevel level) {
        int limit = level.dimensionType().hasCeiling()
                ? level.getMinBuildHeight() + level.dimensionType().logicalHeight()
                : level.getMaxBuildHeight();
        return limit - 3;
    }

    /** Generates the chunks the search reads, once, before scanning, instead of one chunk at a time mid-scan. */
    static void loadArea(ServerLevel level, BlockPos target) {
        for (int cx = (target.getX() - SEARCH_RADIUS - 1) >> 4; cx <= (target.getX() + SEARCH_RADIUS + 1) >> 4; cx++) {
            for (int cz = (target.getZ() - SEARCH_RADIUS - 1) >> 4; cz <= (target.getZ() + SEARCH_RADIUS + 1) >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
    }

    /** Places both halves of an exit door, a copy of {@code source} (same block and look). Exit doors drop nothing. */
    static void placeExitDoor(ServerLevel level, Exit exit, BlockState source, DoorHingeSide hinge) {
        BlockState lower = source.getBlock().defaultBlockState()
                .setValue(DoorBlock.FACING, exit.facing())
                .setValue(DoorBlock.HINGE, hinge)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)
                .setValue(DimensionalDoorBlock.EXIT, true);
        level.setBlock(exit.lower(), lower, 3);
        level.setBlock(exit.lower().above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
    }
}
