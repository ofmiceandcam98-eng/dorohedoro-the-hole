package com.dorohedoro.hole.devil;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.devil.DevilRecord.Stage;
import com.dorohedoro.hole.entity.CastEntity;
import com.dorohedoro.hole.progress.HoleAdvancements;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/**
 * The devil form a graduate wears: stronger, tougher and hotter-blooded than a sorcerer, never invulnerable. It costs
 * something all the time (hunger, a bigger target, Smite) and most of it stays behind in the Hole, where it is worth the
 * least. Chidaruma gives it and can take it back [CANON: Devils who fall from Chidaruma's grace lose everything].
 */
public final class DevilForm {
    private DevilForm() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(DevilForm::struck);
        NeoForge.EVENT_BUS.addListener(DevilForm::strikes);
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, name);
    }

    private static final ResourceLocation FORM = id("devil_form"), WEIGHT = id("bat_weight");

    /**
     * Makes the player's body match the record. The modifiers are saved with the player, so a Devil logs in with the
     * health they left with; running this once a second keeps them right through deaths, doors between worlds and
     * whatever a command did.
     */
    static void reconcile(ServerPlayer p, DevilRecord r) {
        boolean on = r.devilNow(), hole = p.level().dimension() == Level.OVERWORLD;
        set(p, Attributes.MAX_HEALTH, FORM, on ? hole ? DevilRules.HEALTH_IN_HOLE : DevilRules.HEALTH : 0, AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.ATTACK_DAMAGE, FORM, on ? hole ? DevilRules.ATTACK_IN_HOLE : DevilRules.ATTACK : 0, AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.ATTACK_KNOCKBACK, FORM, on ? DevilRules.KNOCKBACK : 0, AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.KNOCKBACK_RESISTANCE, FORM, on ? DevilRules.FOOTING : 0, AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.SAFE_FALL_DISTANCE, FORM, on ? DevilRules.SAFE_FALL : 0, AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.SCALE, FORM, on ? DevilRules.SCALE : 0, AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.MOVEMENT_SPEED, WEIGHT, r.carry() > 0 ? DevilRules.CARRY_SLOW : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (on && p.tickCount % 20 == 0 && !p.isCreative()) p.causeFoodExhaustion(DevilRules.HUNGER_A_SECOND);
    }

    private static void set(ServerPlayer p, Holder<Attribute> attribute, ResourceLocation id, double amount, AttributeModifier.Operation how) {
        AttributeInstance on = p.getAttribute(attribute);
        if (on == null) return;
        AttributeModifier now = on.getModifier(id);
        if (amount == 0) {
            if (now != null) on.removeModifier(id);
        } else if (now == null || now.amount() != amount || now.operation() != how) {
            on.addOrReplacePermanentModifier(new AttributeModifier(id, amount, how));
        }
    }

    /** What the form gives and what it costs, before the player says yes to it. */
    static void preview(ServerPlayer p) {
        DevilExam.note(p, "form.gives", (int) (DevilRules.HEALTH / 2), (int) DevilRules.ATTACK);
        DevilExam.note(p, "form.costs");
        DevilExam.note(p, "form.lost");
    }

    /** The certificate, read aloud. True if anything changed. */
    static boolean toggleGuise(ServerPlayer p) {
        DevilRecord r = DevilExam.of(p);
        if (r.stage() != Stage.DEVIL) {
            DevilExam.note(p, "certificate.void");
            return false;
        }
        boolean hide = !r.guise();
        DevilExam.store(p, r.withGuise(hide));
        DevilExam.note(p, hide ? "form.off" : "form.on");
        p.serverLevel().playSound(null, p, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7F, hide ? 1.3F : 0.7F);
        p.serverLevel().sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.8, 0.4, 0.01);
        return true;
    }

    // ------------------------------------------------------------ blows

    private static void struck(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !DevilExam.of(p).devilNow()) return;
        if (e.getSource().is(DamageTypeTags.IS_FIRE)) {
            e.setAmount(e.getAmount() * DevilRules.FIRE_SHARE);
            return;
        }
        // Smite is for what is not quite of this world.
        ItemStack weapon = e.getSource().getWeaponItem();
        if (weapon == null || weapon.isEmpty()) return;
        int smite = EnchantmentHelper.getItemEnchantmentLevel(p.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.SMITE), weapon);
        if (smite > 0) e.setAmount(e.getAmount() + smite * DevilRules.SMITE_PER_LEVEL);
    }

    /** A Devil who raises a hand to Chidaruma: two warnings, then the form is gone. */
    private static void strikes(AttackEntityEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getTarget() instanceof CastEntity c) || c.who != CastEntity.Who.CHIDARUMA) return;
        DevilRecord r = DevilExam.of(p);
        if (r.stage() != Stage.DEVIL || p.isCreative()) return;
        int blows = r.offenses() + 1;
        if (blows >= DevilRules.OFFENSES) {
            strip(p, "strip.struck");
            return;
        }
        DevilExam.store(p, r.withOffenses(blows).withTimer(DevilRules.DAY));
        p.sendSystemMessage(Component.translatable("exam.dorohedoro.says", c.getDisplayName(),
                Component.translatable("exam.dorohedoro.chidaruma.blow." + blows)));
    }

    /** Talking to Chidaruma as a Devil. Sneaking asks to have the form taken away; it takes a second yes. */
    static boolean chidaruma(CastEntity c, ServerPlayer p, boolean asks) {
        DevilRecord r = DevilExam.of(p);
        if (r.stage() != Stage.DEVIL) return false;
        if (!asks) return false;
        boolean sure = DevilExam.confirmed(p);
        p.sendSystemMessage(Component.translatable("exam.dorohedoro.says", c.getDisplayName(),
                Component.translatable(sure ? "exam.dorohedoro.chidaruma.strips" : "exam.dorohedoro.chidaruma.asks")));
        if (sure) strip(p, "strip.asked");
        else DevilExam.note(p, "strip.confirm");
        return true;
    }

    /** The form is gone, horns, tail, strength and all. The way back is the whole exam again. */
    static void strip(ServerPlayer p, String how) {
        DevilRecord next = DevilExam.of(p).stripped();
        DevilExam.store(p, next);
        reconcile(p, next);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        p.sendSystemMessage(Component.translatable("exam.dorohedoro." + how).withStyle(net.minecraft.ChatFormatting.RED));
        DevilExam.note(p, "strip.next", DevilExam.time(DevilRules.STRIPPED_WAIT));
        HoleAdvancements.award(p, "devil/stripped");
        p.serverLevel().playSound(null, p, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 0.5F);
        p.serverLevel().sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 1.2, p.getZ(), 40, 0.4, 0.8, 0.4, 0.03);
    }
}
