package com.dorohedoro.hole.mask;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The mask bench (the crafting seed's "mask bench"): a workstation that opens a crafting grid in which only masks are
 * made ({@link MaskBenchMenu}, {@link MaskBenchRecipe}). Made of leather over planks, as the loom is string over planks.
 */
public class MaskBenchBlock extends CraftingTableBlock {
    public static final MapCodec<MaskBenchBlock> CODEC = simpleCodec(MaskBenchBlock::new);
    private static final Component TITLE = Component.translatable("container.dorohedoro.mask_bench");

    public MaskBenchBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<MaskBenchBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        player.openMenu(state.getMenuProvider(level, pos));
        return InteractionResult.CONSUME;
    }

    @Override
    protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inventory, player) -> new MaskBenchMenu(id, inventory, ContainerLevelAccess.create(level, pos)), TITLE);
    }
}
