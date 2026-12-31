package com.dorohedoro.hole.item;

import com.dorohedoro.hole.magic.canon.SmokeBoost;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Black Powder [CANON]: drawn from Devil Tumors by the Cross-Eyes' Boss and sold in the Hole. It is never crafted: the
 * Cross-Eyes sell it and now and then carry it. Coal dust is sold as the real thing [CANON]; the fake looks and is
 * named the same, and only a Smoke Assay tells them apart.
 */
public final class BlackPowderItem extends Item {
    private final boolean real;

    public BlackPowderItem(boolean real, Properties properties) {
        super(properties);
        this.real = real;
    }

    public boolean real() { return real; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(held);
        if (!(player instanceof ServerPlayer server)) return InteractionResultHolder.sidedSuccess(held, true);
        level.playSound(null, player.blockPosition(), SoundEvents.SAND_BREAK, SoundSource.PLAYERS, .8f, .7f);
        if (real) {
            SmokeBoost.takePowder(server);
        } else {
            server.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
            server.displayClientMessage(Component.literal("It tastes like coal dust."), true);
        }
        player.getCooldowns().addCooldown(this, 100);
        if (!player.isCreative()) held.shrink(1);
        return InteractionResultHolder.sidedSuccess(held, false);
    }
}
