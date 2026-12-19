package com.dorohedoro.hole.magic.canon;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.character.MagicType;
import com.dorohedoro.hole.magic.SmokeEngine;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What changes how strong a sorcerer's smoke is, besides practice: the mask on their face and Black Powder.
 *
 * <p>Masks [CANON]: a home-made mask does nothing, a store-bought one helps a little, and a Devil-made one helps most
 * (Beelzebub made Shin's and Noi's). Which masks count is set by two item tags, {@code dorohedoro:magic_masks/store}
 * and {@code dorohedoro:magic_masks/devil}; a mask crafted at a bench is home-made and in neither.
 *
 * <p>Black Powder [CANON]: drawn from Devil Tumors, it makes a sorcerer's smoke far stronger, is addictive and wrecks
 * the user. Here it lasts three minutes: smoke comes back three times as fast, costs less and hits harder, and every
 * cast costs a little blood. Then comes withdrawal, with no smoke coming back at all for two minutes.
 */
public final class SmokeBoost {
    private SmokeBoost() {}

    public static final TagKey<Item> STORE_MASKS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "magic_masks/store"));
    public static final TagKey<Item> DEVIL_MASKS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "magic_masks/devil"));

    private static final String POWDER = "dorohedoro:black_powder_until";
    private static final String WITHDRAWAL = "dorohedoro:powder_withdrawal_until";
    private static final String SUPPRESSED = "dorohedoro:smoke_suppressed_until";

    static void register() {
        NeoForge.EVENT_BUS.addListener(SmokeBoost::tick);
    }

    private static long now(LivingEntity e) { return e.level().getGameTime(); }

    public static boolean onPowder(LivingEntity e) { return e.getPersistentData().getLong(POWDER) > now(e); }

    public static boolean inWithdrawal(LivingEntity e) { return e.getPersistentData().getLong(WITHDRAWAL) > now(e); }

    /** A smoke suppressant was taken: no casting until it wears off. */
    public static boolean suppressed(LivingEntity e) { return e.getPersistentData().getLong(SUPPRESSED) > now(e); }

    private static int maskTier(ServerPlayer p) {
        ItemStack face = p.getItemBySlot(EquipmentSlot.HEAD);
        if (face.is(DEVIL_MASKS)) return 2;
        if (face.is(STORE_MASKS)) return 1;
        return 0;
    }

    public static double costFactor(ServerPlayer p) {
        double mask = switch (maskTier(p)) { case 2 -> .85; case 1 -> .95; default -> 1; };
        return mask * (onPowder(p) ? .6 : 1);
    }

    public static double powerFactor(ServerPlayer p) {
        double mask = switch (maskTier(p)) { case 2 -> 1.15; case 1 -> 1.05; default -> 1; };
        return mask * (onPowder(p) ? 1.5 : 1);
    }

    public static int regen(ServerPlayer p, int base) {
        if (inWithdrawal(p)) return 0;
        return onPowder(p) ? base * 3 : base;
    }

    /** Black Powder wrecks the body that burns it [CANON: Fujita's arm]: each cast on it costs half a heart. */
    public static void afterCast(ServerPlayer p) {
        if (onPowder(p) && p.getHealth() > 2) p.hurt(p.damageSources().magic(), 1.0f);
    }

    /**
     * Takes a dose. A sorcerer already on it overdoses; one in withdrawal is relieved, and hooked again. A person with
     * no smoke of their own gets a burst of a random type's smoke from it, and is sick after [CANON: it lets the
     * smokeless cast].
     */
    public static void takePowder(ServerPlayer p) {
        CompoundTag data = p.getPersistentData();
        if (SmokeEngine.innate(p) == null) {
            List<MagicType> types = new ArrayList<>(List.of(MagicType.values()));
            Collections.shuffle(types, new java.util.Random(p.getRandom().nextLong()));
            boolean cast = false;
            for (int i = 0; i < 6 && !cast; i++) cast = SmokeEngine.releaseBottledSmoke(p, types.get(i));
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
            p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 400, 1));
            p.hurt(p.damageSources().magic(), 2.0f);
            p.displayClientMessage(Component.literal(cast ? "Smoke that isn't yours bursts out of you." : "The powder burns, and nothing comes out."), true);
            return;
        }
        if (onPowder(p)) {
            p.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 240, 0));
            p.hurt(p.damageSources().magic(), 6.0f);
            p.displayClientMessage(Component.literal("Too much. Your smoke veins burn."), true);
            return;
        }
        data.putLong(POWDER, now(p) + 3600);
        data.remove(WITHDRAWAL);
        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
        p.displayClientMessage(Component.literal("Black Powder: your smoke roars."), true);
    }

    /** A smoke suppressant: no casting for a minute. */
    public static void suppress(ServerPlayer p, int ticks) {
        p.getPersistentData().putLong(SUPPRESSED, now(p) + ticks);
    }

    /** Ends Black Powder and its withdrawal (Dispelling, a suppressant). Returns whether there was any. */
    public static boolean clearPowder(LivingEntity e) {
        CompoundTag data = e.getPersistentData();
        boolean had = onPowder(e) || inWithdrawal(e);
        data.remove(POWDER);
        data.remove(WITHDRAWAL);
        return had;
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        CompoundTag data = p.getPersistentData();
        if (data.contains(POWDER) && !onPowder(p)) {
            data.remove(POWDER);
            data.putLong(WITHDRAWAL, now(p) + 2400);
            p.displayClientMessage(Component.literal("The powder wears off. Your smoke won't come back."), false);
        }
        if (inWithdrawal(p)) {
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0));
            p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 40, 0));
        } else if (data.contains(WITHDRAWAL)) {
            data.remove(WITHDRAWAL);
        }
        if (onPowder(p) && p.level() instanceof net.minecraft.server.level.ServerLevel level)
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, p.getX(), p.getY() + 1.6, p.getZ(), 2, .15, .1, .15, .005);
    }
}
