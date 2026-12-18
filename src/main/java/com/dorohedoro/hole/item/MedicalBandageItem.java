package com.dorohedoro.hole.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * A strip of clean cloth wound tight [AU]: held to a wound for a second and a half, it heals two hearts. Modest by
 * design (the directive: "heal modestly, not as Noi"), with a short wait before the next.
 */
public final class MedicalBandageItem extends Item {
    public static final float HEAL = 4.0F;
    public static final int USE_TICKS = 30, COOLDOWN = 40;

    public MedicalBandageItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.getHealth() >= player.getMaxHealth()) return InteractionResultHolder.fail(player.getItemInHand(hand));
        player.startUsingItem(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WOOL_HIT, SoundSource.PLAYERS, 0.8F, 1.2F);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            entity.heal(HEAL);
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1.0F, 1.0F);
            if (entity instanceof ServerPlayer player) {
                player.getCooldowns().addCooldown(this, COOLDOWN);
                if (!player.getAbilities().instabuild) stack.shrink(1);
            }
        }
        return stack;
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return USE_TICKS; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }
}
