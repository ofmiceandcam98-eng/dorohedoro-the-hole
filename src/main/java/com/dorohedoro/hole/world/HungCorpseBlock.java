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
 * A sorcerer's corpse hung up as a warning, two blocks long: hanged by the neck, or strung up by the ankles. [CANON] The
 * Torture Square's fence is hung with the corpses of the sorcerers the Hole Militia executed, and they still hang there
 * now the square is a baseball field; Migimaru-Hole's shrine gateway has corpses hanging over it. Drawn like the hung
 * meat (a cross of two sprites), walked through; it comes down as bones and rotten flesh. The city places it; no item.
 */
public final class HungCorpseBlock extends Block {
    public static final MapCodec<HungCorpseBlock> CODEC = simpleCodec(HungCorpseBlock::new);

    public enum Kind implements StringRepresentable {
        HANGED_TOP("hanged_top"), HANGED_BOTTOM("hanged_bottom"), STRUNG_TOP("strung_top"), STRUNG_BOTTOM("strung_bottom");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public boolean top() {
            return this == HANGED_TOP || this == STRUNG_TOP;
        }
    }

    public static final EnumProperty<Kind> KIND = EnumProperty.create("kind", Kind.class);

    private static final VoxelShape BODY = Block.box(3, 0, 3, 13, 16, 13);

    public HungCorpseBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(KIND, Kind.HANGED_TOP));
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
        return BODY;
    }
}
