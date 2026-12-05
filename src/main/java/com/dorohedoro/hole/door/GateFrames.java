package com.dorohedoro.hole.door;

import com.dorohedoro.hole.registry.ModDoors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Frame checks and leaf placement for frame gates. Layout comes from {@link GateLayout}. */
final class GateFrames {
    private GateFrames() {}

    static Block frameBlock(DoorType type) {
        return type == DoorType.DEVIL_GATE ? ModDoors.ETCHED_GATE_STONE.get() : ModDoors.REINFORCED_DOOR_FRAME.get();
    }

    static boolean frameValid(Level level, GateLayout layout) {
        DoorType type = level.getBlockEntity(layout.core()) instanceof GateCoreBlockEntity core ? core.doorType() : null;
        if (type == null) {
            return false;
        }
        Block frame = frameBlock(type);
        for (BlockPos pos : layout.frame()) {
            if (!level.getBlockState(pos).is(frame)) {
                return false;
            }
        }
        return true;
    }

    static boolean leavesPresent(Level level, GateLayout layout) {
        for (BlockPos pos : layout.opening()) {
            if (!(level.getBlockState(pos).getBlock() instanceof GateLeafBlock)) {
                return false;
            }
        }
        return true;
    }

    /** The opening is empty (or already holds this gate's leaves), so leaves can form in it. */
    static boolean openingClear(Level level, GateLayout layout) {
        for (BlockPos pos : layout.opening()) {
            BlockState state = level.getBlockState(pos);
            boolean clear = state.getBlock() instanceof GateLeafBlock || (state.canBeReplaced() && state.getFluidState().isEmpty());
            if (!clear) {
                return false;
            }
        }
        return true;
    }

    /** The first layout this core's frame matches with an opening leaves can fill, or null. */
    static @Nullable GateLayout validate(Level level, GateCoreBlockEntity core) {
        for (int minK : GateLayout.candidateMinK(core.doorType())) {
            GateLayout layout = GateLayout.of(core.getBlockPos(), core.facing(), core.doorType(), minK);
            if (frameValid(level, layout) && openingClear(level, layout)) {
                return layout;
            }
        }
        return null;
    }

    static void placeLeaves(ServerLevel level, GateLayout layout, boolean open) {
        BlockState leaf = ModDoors.GATE_LEAF.get().defaultBlockState().setValue(GateLeafBlock.OPEN, open);
        for (BlockPos pos : layout.opening()) {
            level.setBlock(pos, leaf, Block.UPDATE_ALL);
        }
    }

    static void removeLeaves(ServerLevel level, GateLayout layout) {
        for (BlockPos pos : layout.opening()) {
            if (level.getBlockState(pos).getBlock() instanceof GateLeafBlock) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }
}
