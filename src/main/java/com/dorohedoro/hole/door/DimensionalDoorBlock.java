package com.dorohedoro.hole.door;

import com.dorohedoro.hole.registry.ModDoors;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * A physical two-block door that opens onto another dimension.
 *
 * <p>It reuses vanilla door placement, half handling and collision shapes, but nothing opens it except
 * {@link DoorService}: not redstone, not villagers, not zombies. {@code OPEN} only drives collision; the panel
 * itself is drawn by the block entity renderer so it can swing smoothly.
 *
 * <p>{@code EXIT} marks a door the link created at the destination. It drops nothing, so pairing never
 * duplicates the crafted door.
 */
public class DimensionalDoorBlock extends DoorBlock implements EntityBlock {
    public static final BooleanProperty EXIT = BooleanProperty.create("exit");

    private final DoorType doorType;

    public DimensionalDoorBlock(DoorType doorType, Properties properties) {
        this(doorType, BlockSetType.IRON, properties);
    }

    protected DimensionalDoorBlock(DoorType doorType, BlockSetType sounds, Properties properties) {
        super(sounds, properties);
        this.doorType = doorType;
        registerDefaultState(defaultBlockState().setValue(EXIT, false));
    }

    public DoorType doorType() {
        return doorType;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public MapCodec<? extends DoorBlock> codec() {
        return (MapCodec) simpleCodec(properties -> new DimensionalDoorBlock(doorType, properties));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(EXIT);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        // Placement never opens the door, even next to a redstone signal.
        return state == null ? null : state.setValue(OPEN, false).setValue(POWERED, false).setValue(EXIT, false);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && placer instanceof Player player && level.getBlockEntity(pos) instanceof DimensionalDoorBlockEntity door) {
            door.setOwner(player.getUUID());
        }
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
            DoorService.use(server, lower(pos, state), serverPlayer, player.isShiftKeyDown());
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        // Only the Nether Door is attuned by hand. The realm doors link the first time they are opened.
        if (!stack.is(Items.FLINT_AND_STEEL) || doorType.autoAttune()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
            if (DoorService.attune(server, lower(pos, state), serverPlayer, false) != DoorService.AttuneResult.REFUSED) {
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Redstone does not open dimensional doors. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {}

    /** Mobs and vanilla AI cannot open dimensional doors. */
    @Override
    public void setOpen(@Nullable Entity entity, Level level, BlockState state, BlockPos pos, boolean open) {}

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && state.getValue(HALF) == DoubleBlockHalf.LOWER && level instanceof ServerLevel server
                && level.getBlockEntity(pos) instanceof DimensionalDoorBlockEntity door) {
            DoorService.onAnchorRemoved(server, pos, door);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    static BlockPos lower(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new DimensionalDoorBlockEntity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || state.getValue(HALF) != DoubleBlockHalf.LOWER || type != ModDoors.DOOR_BLOCK_ENTITY.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<DimensionalDoorBlockEntity>) DoorAnchorBlockEntity::serverTick;
    }
}
