package com.dorohedoro.hole.magic.canon;

import com.dorohedoro.hole.character.MagicType;
import com.dorohedoro.hole.entity.CastEntity;
import com.dorohedoro.hole.item.BlackPowderItem;
import com.dorohedoro.hole.magic.OtherMagicMechanics;
import com.dorohedoro.hole.magic.SmokeEngine;
import com.dorohedoro.hole.magic.SmokeState;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** What the smoke goods do: the smoke suppressant and the Smoke Assay. */
public final class CanonMagicItems {
    private CanonMagicItems() {}

    /** The suppressant washes magic off its drinker and stops their own smoke for a minute. */
    public static void suppress(ServerPlayer p) {
        CanonStatus.removeAll(p, k -> true);
        OtherMagicMechanics.uncurse(p);
        p.getPersistentData().remove("dorohedoro:en_spores");
        SmokeBoost.clearPowder(p);
        SmokeBoost.suppress(p, 1200);
        p.displayClientMessage(Component.literal(SmokeEngine.innate(p) != null
                ? "Your smoke goes quiet. It will come back in a minute." : "Whatever magic was on you washes away."), true);
    }

    /** Reads a body's smoke: on its user, on someone else, or on Black Powder held in the other hand. */
    public static void assay(ServerPlayer p, InteractionHand hand, @Nullable LivingEntity subject) {
        ItemStack other = p.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        String reading;
        if (subject == null && other.getItem() instanceof BlackPowderItem powder) {
            reading = powder.real() ? "Real Black Powder: Devil Tumor, ground fine." : "Coal dust. Not Black Powder.";
        } else {
            LivingEntity body = subject == null ? p : subject;
            reading = read(body);
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, .6f, 1.4f);
        p.displayClientMessage(Component.literal(reading), false);
    }

    private static String read(LivingEntity body) {
        String name = body.getName().getString();
        if (body instanceof ServerPlayer player) {
            MagicType type = SmokeEngine.innate(player);
            if (type == null) return name + ": no smoke. A human.";
            SmokeState s = SmokeEngine.state(player);
            return name + ": " + type.display() + " magic, smoke " + s.smoke() + "/" + s.capacity() + ", rank " + s.rank()
                    + (SmokeBoost.onPowder(player) ? ". Black Powder in the blood." : ".");
        }
        if (body instanceof CastEntity cast) {
            return switch (cast.who.kind) {
                case DEVIL -> name + ": a Devil's smoke, too much to measure.";
                case FAMILY -> name + ": a sorcerer's smoke, strong.";
                default -> name + ": no smoke of its own.";
            };
        }
        return name + ": no smoke.";
    }
}
