package com.dorohedoro.hole.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Meat hung from a hook: a dressed pig carcass two blocks long, a ham, a string of sausages. [CANON] Hungry Bug's
 * kitchen has big pipes under its ceiling with pork bodies and cuts of meat hooked on them. Drawn like cave vines (a
 * cross of two sprites), walked through, and it drops raw pork. The city places it; it has no item.
 */
public final class HungMeatBlock extends Block {
    public static final MapCodec<HungMeatBlock> CODEC = simpleCodec(HungMeatBlock::new);

    public enum Kind implements StringRepresentable {
        CARCASS_TOP("carcass_top"), CARCASS_BOTTOM("carcass_bottom"), HAM("ham"), SAUSAGES("sausages");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<Kind> KIND = EnumProperty.create("kind", Kind.class);

    private static final VoxelShape CARCASS = Block.box(3, 0, 3, 13, 16, 13);
    private static final VoxelShape HAM = Block.box(4, 0, 4, 12, 16, 12);
    private static final VoxelShape SAUSAGES = Block.box(3, 1, 3, 13, 16, 13);

    public HungMeatBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(KIND, Kind.HAM));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KIND);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(KIND)) {
            case CARCASS_TOP, CARCASS_BOTTOM -> CARCASS;
            case HAM -> HAM;
            case SAUSAGES -> SAUSAGES;
        };
    }
}
