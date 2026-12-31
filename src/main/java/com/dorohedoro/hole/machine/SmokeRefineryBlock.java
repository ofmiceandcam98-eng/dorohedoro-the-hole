package com.dorohedoro.hole.machine;

import com.dorohedoro.hole.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The smoke refinery [AU, from the crafting seed: "smoke refinery", the station for the smoke canister]. Smoke can be
 * bottled and traded [CANON]; the Sorcerers' World's smoke dealers keep a condensing still behind the counter. This is
 * that still: a copper vessel that takes {@link #FULL} smoke residue, one at a time, and over heat (a lit campfire,
 * fire, magma or lava right beneath it) refines them in {@link #REFINE_TICKS} ticks into refined smoke, drawn off with
 * a reagent jar. No screen and no block entity: like the composter, the stage is the block's state, a comparator
 * reads it (0 empty, 1 to 4 residue, 5 refined), and breaking it gives back the residue inside.
 */
public final class SmokeRefineryBlock extends Block {
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 5);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Residue a batch takes. */
    public static final int FULL = 4;
    /** The level once a batch is refined. */
    public static final int READY = 5;
    /** Ticks over heat a batch takes: thirty seconds. */
    public static final int REFINE_TICKS = 600;
    private static final VoxelShape INSIDE = box(2, 4, 2, 14, 16, 14);
    private static final VoxelShape SHAPE = Shapes.join(Shapes.block(),
            Shapes.or(box(0, 0, 4, 16, 3, 12), box(4, 0, 0, 12, 3, 16), box(2, 0, 2, 14, 3, 14), INSIDE), BooleanOp.ONLY_FIRST);

    public SmokeRefineryBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL, LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return INSIDE;
    }

    /** Whether there is heat right beneath it: a lit campfire, fire, a magma block or lava. */
    public static boolean heated(BlockGetter level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return CampfireBlock.isLitCampfire(below) || below.is(BlockTags.FIRE) || below.is(Blocks.MAGMA_BLOCK)
                || below.getFluidState().is(FluidTags.LAVA);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        int stage = state.getValue(LEVEL);
        if (stack.is(ModItems.SMOKE_RESIDUE.get()) && stage < FULL) {
            if (!level.isClientSide) {
                BlockState next = state.setValue(LEVEL, stage + 1);
                level.setBlock(pos, next, Block.UPDATE_ALL);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.COMPOSTER_FILL_SUCCESS, SoundSource.BLOCKS, 1F, 1F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                refresh(level, pos, next);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(ModItems.REAGENT_JAR.get()) && stage == READY) {
            if (!level.isClientSide) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(ModItems.REFINED_SMOKE.get())));
                level.setBlock(pos, state.setValue(LEVEL, 0).setValue(LIT, false), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1F, 1F);
                level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(ModItems.SMOKE_RESIDUE.get()) || stack.is(ModItems.REAGENT_JAR.get())) {
            // Full already, or not refined yet: say where it stands instead.
            if (!level.isClientSide) player.displayClientMessage(status(level, pos, state), true);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // Only with an empty hand, so blocks can still be placed against it.
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide) player.displayClientMessage(status(level, pos, state), true);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Where the batch stands, for the action bar. */
    public static Component status(BlockGetter level, BlockPos pos, BlockState state) {
        int stage = state.getValue(LEVEL);
        String key = "block.dorohedoro.smoke_refinery.";
        if (stage == READY) return Component.translatable(key + "ready");
        if (stage == FULL) return Component.translatable(key + (heated(level, pos) ? "refining" : "cold"));
        if (stage == 0) return Component.translatable(key + "empty", FULL);
        return Component.translatable(key + "filling", stage, FULL);
    }

    /** Lights it when a full batch sits over heat, and starts the batch if it has not started. */
    private static void refresh(Level level, BlockPos pos, BlockState state) {
        boolean lit = state.getValue(LEVEL) == FULL && heated(level, pos);
        if (lit != state.getValue(LIT)) {
            state = state.setValue(LIT, lit);
            level.setBlock(pos, state, Block.UPDATE_ALL);
        }
        if (lit && !level.getBlockTicks().hasScheduledTick(pos, state.getBlock())) {
            level.scheduleTick(pos, state.getBlock(), REFINE_TICKS);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (!level.isClientSide && !oldState.is(this)) refresh(level, pos, state);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos from, boolean moved) {
        if (!level.isClientSide && from.equals(pos.below())) refresh(level, pos, state);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LEVEL) == FULL && heated(level, pos)) {
            level.setBlock(pos, state.setValue(LEVEL, READY).setValue(LIT, false), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1F, 1F);
        } else {
            refresh(level, pos, state);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.3 + random.nextDouble() * 0.4, z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
        if (state.getValue(LIT) && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 0.95, z, 0, 0.03, 0);
        } else if (state.getValue(LEVEL) == READY && random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.WHITE_SMOKE, x, pos.getY() + 0.95, z, 0, 0.02, 0);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            // The residue comes back out, refined or not: only the time over the heat is lost.
            int residue = Math.min(state.getValue(LEVEL), FULL);
            if (residue > 0) Block.popResource(level, pos, new ItemStack(ModItems.SMOKE_RESIDUE.get(), residue));
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(LEVEL);
    }
}
