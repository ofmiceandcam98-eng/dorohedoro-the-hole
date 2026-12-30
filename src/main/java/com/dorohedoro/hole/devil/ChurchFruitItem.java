package com.dorohedoro.hole.devil;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The fruit of the trees on top of a Devil Church [CANON: what the giant bats are fed]. A carried bat gets it first. */
public final class ChurchFruitItem extends Item {
    public ChurchFruitItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        GiantBatEntity bat = GiantBatEntity.carriedBy(player);
        if (bat == null) return super.use(level, player, hand);
        if (player instanceof ServerPlayer carrier) {
            bat.feed(carrier);
            held.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }
}
