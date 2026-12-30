package com.dorohedoro.hole.item;

import com.dorohedoro.hole.magic.canon.CanonMagicItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * A remedy for magic's harm: it washes magic off the one who drinks it (hexes, borrowed shapes, Black Powder and its
 * withdrawal) and stops their own smoke for a minute. Like the magic-suppressing cage Baku kept Noi in [CANON], but
 * in a bottle. Never a death curse, which only a Devil's song ends.
 */
public final class SmokeSuppressantItem extends Item {
    public SmokeSuppressantItem(Properties properties) { super(properties); }

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.DRINK; }

    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return 32; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity drinker) {
        if (drinker instanceof ServerPlayer p) CanonMagicItems.suppress(p);
        if (drinker instanceof Player player && player.isCreative()) return stack;
        stack.shrink(1);
        if (stack.isEmpty()) return new ItemStack(Items.GLASS_BOTTLE);
        if (drinker instanceof Player player && !player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE)))
            player.drop(new ItemStack(Items.GLASS_BOTTLE), false);
        return stack;
    }
}
