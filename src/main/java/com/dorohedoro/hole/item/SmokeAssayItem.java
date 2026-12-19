package com.dorohedoro.hole.item;

import com.dorohedoro.hole.magic.canon.CanonMagicItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A device that tells a person's magic type [CANON: Risu learned his from one]. Use it on yourself, on someone else,
 * or with a packet of Black Powder in the other hand to learn whether it is real.
 */
public final class SmokeAssayItem extends Item {
    public SmokeAssayItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player instanceof ServerPlayer p) CanonMagicItems.assay(p, hand, null);
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player instanceof ServerPlayer p) CanonMagicItems.assay(p, hand, target);
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }
}
