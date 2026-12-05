package com.dorohedoro.hole.door;

import com.dorohedoro.hole.registry.ModDoors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The anchor of a frame gate (Artificial Door, Devil Gate). It lives in the core block in the bottom edge of the frame.
 *
 * <p>A gate is "formed" once its frame was validated and the leaves were put in the opening; only then can it link and
 * open. The validated layout ({@link GateLayout}, including which opening column the core sits under) is saved and
 * synced, so the renderer draws the leaves without re-reading the frame. A Devil Gate's core also holds its Devil Sigil.
 */
public final class GateCoreBlockEntity extends DoorAnchorBlockEntity {
    private boolean formed;
    private int minK;
    private boolean sigil;

    public GateCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModDoors.GATE_CORE_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public DoorType doorType() {
        return getBlockState().getBlock() instanceof GateCoreBlock core ? core.doorType() : DoorType.ARTIFICIAL_DOOR;
    }

    @Override
    public Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(HorizontalDirectionalBlock.FACING) ? state.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
    }

    public GateLayout layout() {
        return GateLayout.of(getBlockPos(), facing(), doorType(), minK);
    }

    public boolean formed() {
        return formed;
    }

    public boolean hasSigil() {
        return sigil;
    }

    void setSigil(boolean sigil) {
        this.sigil = sigil;
        changed();
    }

    void setFormed(boolean formed, int minK) {
        this.formed = formed;
        this.minK = minK;
        changed();
    }

    @Override
    public Vec3 apertureCenter() {
        return layout().apertureCenter();
    }

    @Override
    public double apertureWidth() {
        return doorType().gateWidth();
    }

    @Override
    public double apertureHeight() {
        return doorType().gateHeight();
    }

    @Override
    public AABB threshold() {
        return layout().threshold();
    }

    @Override
    void applyOpen(ServerLevel level, boolean open) {
        for (BlockPos cell : layout().opening()) {
            BlockState state = level.getBlockState(cell);
            if (state.getBlock() instanceof GateLeafBlock && state.getValue(GateLeafBlock.OPEN) != open) {
                level.setBlock(cell, state.setValue(GateLeafBlock.OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
            }
        }
    }

    @Override
    boolean isIntact(ServerLevel level) {
        return formed && GateFrames.frameValid(level, layout()) && GateFrames.leavesPresent(level, layout());
    }

    @Override
    protected void writeShape(CompoundTag tag) {
        tag.putBoolean("formed", formed);
        tag.putInt("minK", minK);
        tag.putBoolean("sigil", sigil);
    }

    @Override
    protected void loadShape(CompoundTag tag) {
        formed = tag.getBoolean("formed");
        minK = tag.getInt("minK");
        sigil = tag.getBoolean("sigil");
    }

    /**
     * The gate core whose frame or opening includes {@code pos}, if any. Frames are at most 5 wide and 5 tall, so the
     * core is within 4 blocks along the frame and 0 to 4 blocks below.
     */
    public static @Nullable GateCoreBlockEntity findFor(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy >= -4; dy--) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (dx != 0 && dz != 0) {
                        continue; // A frame lies in one vertical plane through its core.
                    }
                    cursor.setWithOffset(pos, dx, dy, dz);
                    if (level.getBlockEntity(cursor) instanceof GateCoreBlockEntity core && core.layout().contains(pos)) {
                        return core;
                    }
                }
            }
        }
        return null;
    }
}
