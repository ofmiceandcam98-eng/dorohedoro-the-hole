package com.dorohedoro.hole.door;

import com.dorohedoro.hole.registry.ModDoors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A two-block dimensional door (Nether Door, Smoke Door, En Family Door). Lives on the lower half only. The panel is
 * drawn by {@code DimensionalDoorRenderer}; {@link DoorGeometry} says where the portal sits.
 */
public final class DimensionalDoorBlockEntity extends DoorAnchorBlockEntity {
    public DimensionalDoorBlockEntity(BlockPos pos, BlockState state) {
        super(ModDoors.DOOR_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public DoorType doorType() {
        return getBlockState().getBlock() instanceof DimensionalDoorBlock door ? door.doorType() : DoorType.NETHER_DOOR;
    }

    @Override
    public Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(DoorBlock.FACING) ? state.getValue(DoorBlock.FACING) : Direction.NORTH;
    }

    public DoorHingeSide hinge() {
        BlockState state = getBlockState();
        return state.hasProperty(DoorBlock.HINGE) ? state.getValue(DoorBlock.HINGE) : DoorHingeSide.LEFT;
    }

    @Override
    public Vec3 apertureCenter() {
        return DoorGeometry.apertureCenter(getBlockPos(), facing(), hinge());
    }

    @Override
    public double apertureWidth() {
        return DoorGeometry.WIDTH;
    }

    @Override
    public double apertureHeight() {
        return DoorGeometry.HEIGHT;
    }

    @Override
    public AABB threshold() {
        return DoorGeometry.threshold(getBlockPos());
    }

    @Override
    void applyOpen(ServerLevel level, boolean open) {
        BlockState state = level.getBlockState(getBlockPos());
        if (state.getBlock() instanceof DimensionalDoorBlock && state.getValue(DoorBlock.OPEN) != open) {
            level.setBlock(getBlockPos(), state.setValue(DoorBlock.OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
        }
    }
}
