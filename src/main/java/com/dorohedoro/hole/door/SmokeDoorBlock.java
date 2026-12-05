package com.dorohedoro.hole.door;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jetbrains.annotations.Nullable;

/**
 * A door of smoke. It forms where Bottled Door Smoke is placed, finds its exit in the other world by itself, opens, and
 * dissolves both ends after {@link DoorService#SMOKE_LIFETIME_TICKS}. It never drops anything.
 */
public class SmokeDoorBlock extends DimensionalDoorBlock {
    public static final EnumProperty<SmokeStyle> STYLE = EnumProperty.create("style", SmokeStyle.class);

    public SmokeDoorBlock(Properties properties) {
        super(DoorType.SMOKE_DOOR, properties);
        registerDefaultState(defaultBlockState().setValue(STYLE, SmokeStyle.CUSTOM));
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public MapCodec<? extends DoorBlock> codec() {
        return (MapCodec) simpleCodec(SmokeDoorBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STYLE);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel server && state.getValue(HALF) == DoubleBlockHalf.LOWER) {
            server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 12, 0.3, 0.6, 0.3, 0.01);
            DoorService.formSmokeDoor(server, pos, placer instanceof ServerPlayer player ? player : null);
        }
    }
}
