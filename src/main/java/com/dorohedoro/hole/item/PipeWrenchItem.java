package com.dorohedoro.hole.item;

import com.dorohedoro.hole.Dorohedoro;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * The pipe wrench's machinery use [AU]: used on a machine (anything in {@code #dorohedoro:wrenchable}: pistons,
 * observers, dispensers, droppers, hoppers, repeaters, comparators, furnaces, barrels, rods and chains) it turns the
 * machine to face the next way (clockwise, then up, then down), or back the other way while sneaking, for one point of
 * wear. Vanilla has no survival tool for this; without one a misplaced piston has to be broken and set down again. The
 * turn goes before the machine's own use, so a wrench at a dispenser turns it rather than opening it. A piston is
 * turned only while drawn in, and nothing is turned where the player may not build.
 */
public final class PipeWrenchItem extends SwordItem {
    public static final TagKey<Block> WRENCHABLE = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "wrenchable"));

    public PipeWrenchItem(Tier tier, Properties props) { super(tier, props); }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(WRENCHABLE)) return InteractionResult.PASS;
        Player player = context.getPlayer();
        // Not where the player may not build (adventure mode, spawn protection): there the block's own use goes ahead.
        if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), stack)) return InteractionResult.PASS;
        BlockState turned = turn(state, player != null && player.isShiftKeyDown());
        if (turned == null) {
            if (player != null && !level.isClientSide) player.displayClientMessage(Component.translatable("item.dorohedoro.pipe_wrench.stuck"), true);
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, Block.updateFromNeighbourShapes(turned, level, pos), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6F, 1.4F);
            if (player != null) stack.hurtAndBreak(1, player, context.getHand() == net.minecraft.world.InteractionHand.OFF_HAND
                    ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * The state turned to its next facing (or axis), or null if it cannot turn: an extended piston, or a block with no
     * way to face. Facings a block cannot take (a hopper never faces up) are skipped.
     */
    public static BlockState turn(BlockState state, boolean back) {
        if (state.hasProperty(BlockStateProperties.EXTENDED) && state.getValue(BlockStateProperties.EXTENDED)) return null;
        for (Property<?> property : new Property<?>[]{BlockStateProperties.FACING, BlockStateProperties.FACING_HOPPER,
                BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.AXIS}) {
            if (state.hasProperty(property)) return cycle(state, property, back);
        }
        return null;
    }

    /** The order the wrench turns facings in: clockwise round the compass (seen from above), then up, then down. */
    private static final java.util.List<Direction> ORDER = java.util.List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH,
            Direction.WEST, Direction.UP, Direction.DOWN);

    private static <T extends Comparable<T>> BlockState cycle(BlockState state, Property<T> property, boolean back) {
        var values = new java.util.ArrayList<>(property.getPossibleValues());
        // Facings go clockwise, as a hand turns a nut; an axis has only three ways to lie and keeps its own order.
        values.sort(java.util.Comparator.comparingInt(v -> v instanceof Direction d ? ORDER.indexOf(d) : 0));
        int i = values.indexOf(state.getValue(property));
        int next = Math.floorMod(i + (back ? -1 : 1), values.size());
        return state.setValue(property, values.get(next));
    }

    /** The way a machine faces (null for an axis block), for checks. */
    public static Direction facing(BlockState state) {
        if (state.hasProperty(BlockStateProperties.FACING)) return state.getValue(BlockStateProperties.FACING);
        if (state.hasProperty(BlockStateProperties.FACING_HOPPER)) return state.getValue(BlockStateProperties.FACING_HOPPER);
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return null;
    }
}
