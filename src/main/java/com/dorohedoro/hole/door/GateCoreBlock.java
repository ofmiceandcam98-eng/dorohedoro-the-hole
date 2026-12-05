package com.dorohedoro.hole.door;

import com.dorohedoro.hole.registry.ModDoors;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Artificial Door Core and Infernal Door Core. Placed in the bottom edge of a frame, facing the way a traveller will
 * walk through. The activation tool forms the gate; see {@link DoorService#activateGate}.
 *
 * <p>{@code EXIT} marks a core a link built at the destination. It drops nothing.
 */
public class GateCoreBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final BooleanProperty EXIT = BooleanProperty.create("exit");

    private final DoorType doorType;

    public GateCoreBlock(DoorType doorType, Properties properties) {
        super(properties);
        this.doorType = doorType;
        registerDefaultState(defaultBlockState().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(EXIT, false));
    }

    public DoorType doorType() {
        return doorType;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return (MapCodec) simpleCodec(properties -> new GateCoreBlock(doorType, properties));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, EXIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection()).setValue(EXIT, false);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && placer instanceof Player player && level.getBlockEntity(pos) instanceof GateCoreBlockEntity core) {
            core.setOwner(player.getUUID());
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
            DoorService.use(server, pos, serverPlayer, player.isShiftKeyDown());
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return GateFrameBlock.forwardItem(stack);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof GateCoreBlockEntity core) {
            DoorService.onAnchorRemoved(server, pos, core);
            if (core.formed()) {
                GateFrames.removeLeaves(server, core.layout());
            }
            if (core.hasSigil()) {
                Block.popResource(level, pos, new ItemStack(ModDoors.DEVIL_SIGIL.get()));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GateCoreBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModDoors.GATE_CORE_BLOCK_ENTITY.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<GateCoreBlockEntity>) DoorAnchorBlockEntity::serverTick;
    }
}
