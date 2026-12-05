package com.dorohedoro.hole.door;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Reinforced Door Frame and Etched Gate Stone: ordinary building blocks that a gate core recognises as its frame.
 * {@code GENERATED} marks frames a link built at the destination; they drop nothing, so linking never makes materials.
 * Breaking any frame block of a formed gate collapses it.
 */
public class GateFrameBlock extends Block {
    public static final BooleanProperty GENERATED = BooleanProperty.create("generated");

    public GateFrameBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(GENERATED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GENERATED);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return forwardUse(level, pos, player);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return forwardItem(stack);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) {
            GateCoreBlockEntity core = GateCoreBlockEntity.findFor(level, pos);
            if (core != null) {
                DoorService.checkGate(server, core);
            }
        }
    }

    /** Empty-hand use of a frame or leaf acts on the formed gate it belongs to. */
    static InteractionResult forwardUse(Level level, BlockPos pos, Player player) {
        GateCoreBlockEntity core = GateCoreBlockEntity.findFor(level, pos);
        if (core == null || !core.formed()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
            DoorService.use(server, core.getBlockPos(), serverPlayer, player.isShiftKeyDown());
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Door items act through their own {@code useOn}, so the block must not open the gate first. */
    static ItemInteractionResult forwardItem(ItemStack stack) {
        return stack.getItem() instanceof DoorItems.GateItem ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
