package com.dorohedoro.hole.magic.canon;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.magic.SmokeEngine;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The timed states the canon families put on creatures: a borrowed shape, sleep, a held moment, a charm. They live in
 * memory, keyed by entity, and every attribute change they make is a transient modifier, which Minecraft never saves:
 * a restart or a relog simply ends them. Statuses that must outlast a relog (Black Powder, the death curse) are kept in
 * the entity's persistent data instead, by their own classes.
 */
public final class CanonStatus {
    private CanonStatus() {}

    public enum Kind {
        SHAPE, PERFECT_COPY, BEAST, INSECT_HYBRID, STRENGTHENED, LONG_ARM, FLYING, CARPET, GLIDE,
        SHRUNK, POCKET, REDUCED, ENLARGED, ENLARGED_ALLY, HEAVY, ANCHOR, WEIGHTLESS, LIGHT_SPEED,
        NEW_FACE, CHARMED, ASLEEP, DEEP_SLEEP, WANDERING, ERASED_TRACE, FORESIGHT, DANGER_SENSE, READ_FUTURE,
        CLAMPED, SUPPRESSION_FIELD, SUPPRESSED, CLONE_DECOY,
        CORRODING, BLEEDING, ROTTING, EVERTED, JAMMED, COUNTER_SMOKE, MAGIC_SPONGE, DEMATERIALIZED, HELD,
        DEATHLESS_WATCH, OPERATING_THEATER, RITE;

        /** Statuses that help whoever carries them: Dispel Field strips these from enemies. */
        boolean blessing() {
            return switch (this) {
                case SHAPE, PERFECT_COPY, BEAST, INSECT_HYBRID, STRENGTHENED, LONG_ARM, FLYING, CARPET, GLIDE, ENLARGED,
                     ENLARGED_ALLY, ANCHOR, WEIGHTLESS, LIGHT_SPEED, NEW_FACE, ERASED_TRACE, FORESIGHT, DANGER_SENSE,
                     READ_FUTURE, COUNTER_SMOKE, MAGIC_SPONGE, DEMATERIALIZED, DEATHLESS_WATCH, OPERATING_THEATER -> true;
                default -> false;
            };
        }
    }

    /** One status on one creature. {@code charges} counts down (blows a deep sleeper can take, shots to dodge). */
    public static final class Entry {
        public final long until;
        public final int power;
        @Nullable public final UUID source;
        public final String data;
        public int charges;
        Entry(long until, int power, @Nullable UUID source, String data, int charges) {
            this.until = until; this.power = power; this.source = source; this.data = data; this.charges = charges;
        }
    }

    private static final class Carrier {
        final LivingEntity entity;
        final EnumMap<Kind, Entry> kinds = new EnumMap<>(Kind.class);
        Carrier(LivingEntity entity) { this.entity = entity; }
    }

    private static final Map<UUID, Carrier> ACTIVE = new HashMap<>();
    private static final Map<UUID, UUID> LAST_ATTACKER = new HashMap<>();
    private static final Map<UUID, Long> LAST_ATTACKED_AT = new HashMap<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(CanonStatus::tick);
        NeoForge.EVENT_BUS.addListener(CanonStatus::target);
        NeoForge.EVENT_BUS.addListener(CanonStatus::damage);
        NeoForge.EVENT_BUS.addListener(CanonStatus::effectApplicable);
        NeoForge.EVENT_BUS.addListener(CanonStatus::vibration);
        NeoForge.EVENT_BUS.addListener(CanonStatus::startTracking);
        NeoForge.EVENT_BUS.addListener(CanonStatus::loggedIn);
    }

    // ---- The registry ------------------------------------------------------------------------------------------------

    public static void add(LivingEntity e, Kind kind, int ticks, int power, @Nullable UUID source, String data, int charges) {
        Carrier h = ACTIVE.get(e.getUUID());
        if (h == null || h.entity != e) {
            if (h != null) for (Kind k : new ArrayList<>(h.kinds.keySet())) end(h.entity, k, h.kinds.get(k));
            h = new Carrier(e);
            ACTIVE.put(e.getUUID(), h);
        }
        Entry old = h.kinds.get(kind);
        Entry fresh = new Entry(e.level().getGameTime() + ticks, power, source, data == null ? "" : data, charges);
        h.kinds.put(kind, fresh);
        applyModifiers(e, kind, power);
        begin(e, kind, fresh, old);
    }

    public static void add(LivingEntity e, Kind kind, int ticks) { add(e, kind, ticks, 0, null, "", 0); }

    public static boolean has(LivingEntity e, Kind kind) { return get(e, kind) != null; }

    @Nullable
    public static Entry get(LivingEntity e, Kind kind) {
        Carrier h = ACTIVE.get(e.getUUID());
        if (h == null || h.entity != e) return null;
        Entry entry = h.kinds.get(kind);
        return entry != null && entry.until > e.level().getGameTime() ? entry : null;
    }

    public static void remove(LivingEntity e, Kind kind) {
        Carrier h = ACTIVE.get(e.getUUID());
        if (h == null || h.entity != e) return;
        Entry entry = h.kinds.remove(kind);
        if (entry != null) end(e, kind, entry);
        if (h.kinds.isEmpty()) ACTIVE.remove(e.getUUID());
    }

    /** Ends every status on {@code e} that {@code which} accepts; returns how many. */
    public static int removeAll(LivingEntity e, java.util.function.Predicate<Kind> which) {
        Carrier h = ACTIVE.get(e.getUUID());
        if (h == null || h.entity != e) return 0;
        int n = 0;
        for (Kind k : new ArrayList<>(h.kinds.keySet())) if (which.test(k)) { remove(e, k); n++; }
        return n;
    }

    /** Living creatures within {@code radius} of {@code at} that carry {@code kind}. */
    static List<LivingEntity> carriers(ServerLevel level, Vec3 at, double radius, Kind kind) {
        List<LivingEntity> out = new ArrayList<>();
        for (Carrier h : ACTIVE.values())
            if (h.entity.level() == level && h.entity.isAlive() && h.entity.position().distanceToSqr(at) <= radius * radius
                    && get(h.entity, kind) != null) out.add(h.entity);
        return out;
    }

    /** A sorcerer can't cast while clamped or suppressed [CANON: Power control; the magic-suppressing cage]. */
    public static boolean castingBlocked(ServerPlayer p) {
        return has(p, Kind.CLAMPED) || has(p, Kind.SUPPRESSED) || SmokeBoost.suppressed(p);
    }

    /** Who last hurt {@code player} in the past five minutes, if anyone (a Seeker Doll's quarry). */
    @Nullable
    static UUID lastAttacker(ServerPlayer player) {
        Long at = LAST_ATTACKED_AT.get(player.getUUID());
        if (at == null || player.level().getGameTime() - at > 6000) return null;
        return LAST_ATTACKER.get(player.getUUID());
    }

    // ---- Attribute changes -------------------------------------------------------------------------------------------

    private record Mod(Holder<Attribute> attribute, double amount, Operation op) {}

    private static List<Mod> modifiers(Kind kind) {
        return switch (kind) {
            case BEAST -> List.of(new Mod(Attributes.SCALE, -0.4, Operation.ADD_VALUE),
                    new Mod(Attributes.MOVEMENT_SPEED, 0.35, Operation.ADD_MULTIPLIED_BASE),
                    new Mod(Attributes.JUMP_STRENGTH, 0.15, Operation.ADD_VALUE),
                    new Mod(Attributes.SAFE_FALL_DISTANCE, 3, Operation.ADD_VALUE));
            case STRENGTHENED -> List.of(new Mod(Attributes.KNOCKBACK_RESISTANCE, 0.6, Operation.ADD_VALUE));
            case LONG_ARM -> List.of(new Mod(Attributes.BLOCK_INTERACTION_RANGE, 4, Operation.ADD_VALUE),
                    new Mod(Attributes.ENTITY_INTERACTION_RANGE, 4, Operation.ADD_VALUE));
            case FLYING, CARPET -> List.of(new Mod(NeoForgeMod.CREATIVE_FLIGHT, 1, Operation.ADD_VALUE));
            case SHRUNK -> List.of(new Mod(Attributes.SCALE, -0.5, Operation.ADD_VALUE));
            case POCKET -> List.of(new Mod(Attributes.SCALE, -0.75, Operation.ADD_VALUE),
                    new Mod(Attributes.SAFE_FALL_DISTANCE, 4, Operation.ADD_VALUE));
            case REDUCED -> List.of(new Mod(Attributes.SCALE, -0.5, Operation.ADD_VALUE),
                    new Mod(Attributes.ATTACK_DAMAGE, -0.5, Operation.ADD_MULTIPLIED_TOTAL));
            case ENLARGED -> List.of(new Mod(Attributes.SCALE, 0.5, Operation.ADD_VALUE),
                    new Mod(Attributes.BLOCK_INTERACTION_RANGE, 1, Operation.ADD_VALUE),
                    new Mod(Attributes.ENTITY_INTERACTION_RANGE, 1, Operation.ADD_VALUE),
                    new Mod(Attributes.MAX_HEALTH, 4, Operation.ADD_VALUE));
            case ENLARGED_ALLY -> List.of(new Mod(Attributes.SCALE, 0.5, Operation.ADD_VALUE),
                    new Mod(Attributes.MAX_HEALTH, 8, Operation.ADD_VALUE),
                    new Mod(Attributes.ATTACK_DAMAGE, 2, Operation.ADD_VALUE));
            case HEAVY -> List.of(new Mod(Attributes.GRAVITY, 1.5, Operation.ADD_MULTIPLIED_TOTAL),
                    new Mod(Attributes.JUMP_STRENGTH, -0.9, Operation.ADD_MULTIPLIED_TOTAL));
            case ANCHOR -> List.of(new Mod(Attributes.KNOCKBACK_RESISTANCE, 1, Operation.ADD_VALUE),
                    new Mod(Attributes.GRAVITY, 1.0, Operation.ADD_MULTIPLIED_TOTAL),
                    new Mod(Attributes.WATER_MOVEMENT_EFFICIENCY, 1, Operation.ADD_VALUE));
            case WEIGHTLESS -> List.of(new Mod(Attributes.GRAVITY, -0.7, Operation.ADD_MULTIPLIED_TOTAL),
                    new Mod(Attributes.SAFE_FALL_DISTANCE, 12, Operation.ADD_VALUE),
                    new Mod(Attributes.JUMP_STRENGTH, 0.5, Operation.ADD_MULTIPLIED_BASE));
            case LIGHT_SPEED -> List.of(new Mod(Attributes.MOVEMENT_SPEED, 0.6, Operation.ADD_MULTIPLIED_BASE),
                    new Mod(Attributes.ATTACK_SPEED, 0.6, Operation.ADD_MULTIPLIED_BASE),
                    new Mod(Attributes.STEP_HEIGHT, 0.5, Operation.ADD_VALUE));
            case EVERTED -> List.of(new Mod(Attributes.ARMOR, -1, Operation.ADD_MULTIPLIED_TOTAL),
                    new Mod(Attributes.ARMOR_TOUGHNESS, -1, Operation.ADD_MULTIPLIED_TOTAL));
            case HELD -> List.of(new Mod(Attributes.MOVEMENT_SPEED, -1, Operation.ADD_MULTIPLIED_TOTAL),
                    new Mod(Attributes.JUMP_STRENGTH, -1, Operation.ADD_MULTIPLIED_TOTAL),
                    new Mod(Attributes.GRAVITY, -1, Operation.ADD_MULTIPLIED_TOTAL));
            case ASLEEP, DEEP_SLEEP -> List.of(new Mod(Attributes.MOVEMENT_SPEED, -1, Operation.ADD_MULTIPLIED_TOTAL),
                    new Mod(Attributes.FLYING_SPEED, -1, Operation.ADD_MULTIPLIED_TOTAL));
            default -> List.of();
        };
    }

    private static ResourceLocation modId(Kind kind) {
        return ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "canon_" + kind.name().toLowerCase(java.util.Locale.ROOT));
    }

    private static void applyModifiers(LivingEntity e, Kind kind, int power) {
        for (Mod mod : modifiers(kind)) {
            AttributeInstance instance = e.getAttribute(mod.attribute());
            if (instance != null) instance.addOrUpdateTransientModifier(new AttributeModifier(modId(kind), mod.amount(), mod.op()));
        }
    }

    private static void clearModifiers(LivingEntity e, Kind kind) {
        for (Mod mod : modifiers(kind)) {
            AttributeInstance instance = e.getAttribute(mod.attribute());
            if (instance != null) instance.removeModifier(modId(kind));
        }
        if (e.getHealth() > e.getMaxHealth()) e.setHealth(e.getMaxHealth());
    }

    // ---- Beginning and end -------------------------------------------------------------------------------------------

    private static void begin(LivingEntity e, Kind kind, Entry entry, @Nullable Entry old) {
        switch (kind) {
            case SHAPE -> { if (e instanceof ServerPlayer p) CanonNetwork.shape(p, entry.data); }
            case FLYING, CARPET -> {
                if (e instanceof ServerPlayer p) {
                    p.getAbilities().flying = true;
                    p.onUpdateAbilities();
                }
                if (kind == Kind.CARPET) CanonSummons.carpet(e);
            }
            case GLIDE -> CanonSummons.carpet(e);
            case ASLEEP, DEEP_SLEEP, WANDERING -> { if (e instanceof Mob mob) CanonMagic.forget(mob); }
            default -> { }
        }
    }

    private static void end(LivingEntity e, Kind kind, Entry entry) {
        clearModifiers(e, kind);
        switch (kind) {
            case SHAPE -> { if (e instanceof ServerPlayer p) CanonNetwork.shape(p, ""); }
            case PERFECT_COPY -> remove(e, Kind.SHAPE);
            case BEAST -> remove(e, Kind.SHAPE);
            case FLYING, CARPET -> {
                if (kind == Kind.CARPET) CanonSummons.dropCarpet(e);
                if (e instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator()
                        && !has(p, kind == Kind.FLYING ? Kind.CARPET : Kind.FLYING)) {
                    p.getAbilities().flying = false;
                    p.onUpdateAbilities();
                    // Coming down from a flight is never a death sentence.
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0));
                }
            }
            case GLIDE -> CanonSummons.dropCarpet(e);
            case JAMMED -> MatterMagic.unjam(e);
            case RITE -> MatterMagic.completeRite(e, entry);
            default -> { }
        }
    }

    // ---- Ticking -----------------------------------------------------------------------------------------------------

    private static void tick(ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) return;
        Iterator<Map.Entry<UUID, Carrier>> it = ACTIVE.entrySet().iterator();
        List<Runnable> later = new ArrayList<>();
        while (it.hasNext()) {
            Carrier h = it.next().getValue();
            LivingEntity e = h.entity;
            if (e.isRemoved() || !e.isAlive()) {
                // A death or an unload: the statuses go with it, attributes and all.
                for (Map.Entry<Kind, Entry> k : h.kinds.entrySet()) {
                    Kind kind = k.getKey();
                    Entry entry = k.getValue();
                    later.add(() -> { if (kind != Kind.RITE) end(e, kind, entry); });
                }
                it.remove();
                continue;
            }
            if (!(e.level() instanceof ServerLevel level)) continue;
            long now = level.getGameTime();
            Iterator<Map.Entry<Kind, Entry>> kinds = h.kinds.entrySet().iterator();
            while (kinds.hasNext()) {
                Map.Entry<Kind, Entry> k = kinds.next();
                if (now >= k.getValue().until) {
                    Kind kind = k.getKey();
                    Entry entry = k.getValue();
                    kinds.remove();
                    later.add(() -> end(e, kind, entry));
                } else {
                    Kind kind = k.getKey();
                    Entry entry = k.getValue();
                    later.add(() -> during(level, e, kind, entry, now));
                }
            }
            if (h.kinds.isEmpty()) it.remove();
        }
        // Run after the walk, since an end or a tick may add or remove statuses.
        for (Runnable r : later) {
            try { r.run(); } catch (RuntimeException failure) {
                Dorohedoro.LOGGER.error("Canon magic status tick failed", failure);
            }
        }
    }

    private static void during(ServerLevel level, LivingEntity e, Kind kind, Entry entry, long now) {
        switch (kind) {
            case ASLEEP, DEEP_SLEEP -> {
                if (e instanceof Mob mob) {
                    if (mob.getTarget() != null) mob.setTarget(null);
                    mob.getNavigation().stop();
                    Vec3 v = mob.getDeltaMovement();
                    mob.setDeltaMovement(0, Math.min(v.y, 0), 0);
                }
                if (now % 30 == 0) level.sendParticles(ParticleTypes.WHITE_ASH, e.getX(), e.getY() + e.getBbHeight() + .2, e.getZ(), 4, .2, .1, .2, 0);
            }
            case HELD -> {
                e.setDeltaMovement(Vec3.ZERO);
                e.fallDistance = 0;
                if (e instanceof ServerPlayer p && now % 5 == 0) p.hurtMarked = true;
                if (now % 10 == 0) level.sendParticles(CanonVisuals.CLOCK, e.getX(), e.getY() + e.getBbHeight() * .5, e.getZ(), 6, .4, .6, .4, 0);
            }
            case HEAVY -> {
                if (!e.onGround()) {
                    Vec3 v = e.getDeltaMovement();
                    e.setDeltaMovement(v.x * .6, Math.min(v.y, -.55), v.z * .6);
                    e.hurtMarked = true;
                }
            }
            case CORRODING, BLEEDING, ROTTING -> {
                if (now % 20 == 0) {
                    ServerPlayer caster = entry.source == null ? null : level.getServer().getPlayerList().getPlayer(entry.source);
                    float amount = kind == Kind.BLEEDING ? 1.5f : 1.0f + entry.power * .5f;
                    if (caster != null && caster.level() == level) SmokeEngine.impact(caster, e, amount, 1.0);
                    else e.hurt(level.damageSources().magic(), amount);
                    if (kind != Kind.BLEEDING) CanonMagic.wearArmor(e, kind == Kind.CORRODING ? 4 : 2);
                    level.sendParticles(kind == Kind.BLEEDING ? CanonVisuals.WOUND : CanonVisuals.ROT,
                            e.getX(), e.getY() + e.getBbHeight() * .5, e.getZ(), 6, .25, .4, .25, 0);
                }
            }
            case CARPET, GLIDE -> CanonSummons.moveCarpet(e);
            case JAMMED -> MatterMagic.keepDefused(e);
            case SUPPRESSION_FIELD -> { if (now % 20 == 0 && e instanceof ServerPlayer p) MindMagic.suppressionPulse(level, p, entry); }
            case OPERATING_THEATER -> { if (now % 20 == 0 && e instanceof ServerPlayer p) LifeMagic.theaterPulse(level, p, entry, now); }
            case DEATHLESS_WATCH -> { if (now % 20 == 0) level.sendParticles(ParticleTypes.WHITE_SMOKE, e.getX(), e.getY() + .1, e.getZ(), 8, 1.2, .05, 1.2, .01); }
            case CHARMED -> { if (now % 40 == 0) level.sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + e.getBbHeight() + .3, e.getZ(), 1, .2, .1, .2, 0); }
            case CLAMPED, SUPPRESSED -> { if (now % 20 == 0) level.sendParticles(CanonVisuals.CLAMP, e.getX(), e.getY() + e.getBbHeight() * .6, e.getZ(), 5, .3, .3, .3, 0); }
            case DEMATERIALIZED -> { if (now % 4 == 0) level.sendParticles(ParticleTypes.SMOKE, e.getX(), e.getY() + e.getBbHeight() * .5, e.getZ(), 4, .3, .5, .3, .01); }
            case FLYING -> {
                if (e instanceof ServerPlayer p && now % 4 == 0 && p.getAbilities().flying)
                    level.sendParticles(ParticleTypes.SMOKE, p.getX(), p.getY() + .1, p.getZ(), 2, .2, .05, .2, .005);
            }
            default -> { }
        }
    }

    // ---- Events ------------------------------------------------------------------------------------------------------

    private static void target(LivingChangeTargetEvent event) {
        LivingEntity chooser = event.getEntity();
        LivingEntity next = event.getNewAboutToBeSetTarget();
        if (next == null) return;
        if (has(chooser, Kind.ASLEEP) || has(chooser, Kind.DEEP_SLEEP) || has(chooser, Kind.WANDERING)) { event.setCanceled(true); return; }
        Entry charm = get(chooser, Kind.CHARMED);
        if (charm != null && next.getUUID().equals(charm.source)) { event.setCanceled(true); return; }
        Entry shape = get(next, Kind.SHAPE);
        if (shape != null && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(chooser.getType()).toString().equals(shape.data)) {
            event.setCanceled(true); return;
        }
        if (has(next, Kind.PERFECT_COPY) && chooser instanceof Enemy) { event.setCanceled(true); return; }
        if (has(next, Kind.NEW_FACE) && chooser.distanceTo(next) > 6) { event.setCanceled(true); return; }
        if (has(next, Kind.ERASED_TRACE) && chooser.distanceTo(next) > 8) { event.setCanceled(true); return; }
        if (has(next, Kind.CLONE_DECOY)) {
            LivingEntity decoy = CanonSummons.nearestClone(next, 16);
            if (decoy != null) { event.setNewAboutToBeSetTarget(decoy); return; }
        }
        if (has(next, Kind.DANGER_SENSE)) chooser.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
    }

    private static void damage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        var source = event.getSource();
        Entity attacker = source.getEntity();
        if (victim instanceof ServerPlayer p && attacker instanceof LivingEntity && attacker != p) {
            LAST_ATTACKER.put(p.getUUID(), attacker.getUUID());
            LAST_ATTACKED_AT.put(p.getUUID(), p.level().getGameTime());
        }
        if (attacker instanceof LivingEntity striker) {
            if (has(striker, Kind.JAMMED) && source.getDirectEntity() == striker) { event.setCanceled(true); return; }
            if (has(striker, Kind.PERFECT_COPY)) remove(striker, Kind.PERFECT_COPY);
            if (has(striker, Kind.READ_FUTURE) && source.getDirectEntity() == striker) event.setAmount(event.getAmount() * 1.5f);
        }
        if (has(victim, Kind.HELD) || has(victim, Kind.DEMATERIALIZED)) { event.setCanceled(true); return; }
        boolean magic = source.is(Tags.DamageTypes.IS_MAGIC);
        if (magic && has(victim, Kind.COUNTER_SMOKE)) { event.setCanceled(true); return; }
        if (magic && has(victim, Kind.MAGIC_SPONGE)) {
            float soaked = event.getAmount();
            event.setCanceled(true);
            victim.heal(soaked * .5f);
            if (victim instanceof ServerPlayer p && SmokeEngine.innate(p) != null) SmokeEngine.restore(p, Math.round(soaked * 3));
            return;
        }
        Entry fore = get(victim, Kind.FORESIGHT);
        if (fore != null && attacker != null) {
            event.setCanceled(true);
            remove(victim, Kind.FORESIGHT);
            if (victim instanceof ServerPlayer p) p.displayClientMessage(net.minecraft.network.chat.Component.literal("You saw it coming."), true);
            return;
        }
        Entry sense = get(victim, Kind.DANGER_SENSE);
        if (sense != null && source.is(DamageTypeTags.IS_PROJECTILE) && sense.charges > 0) {
            event.setCanceled(true);
            if (--sense.charges <= 0) remove(victim, Kind.DANGER_SENSE);
            return;
        }
        if (has(victim, Kind.READ_FUTURE) && attacker != null && victim.getRandom().nextBoolean()) { event.setCanceled(true); return; }
        if (has(victim, Kind.ASLEEP)) remove(victim, Kind.ASLEEP);
        Entry deep = get(victim, Kind.DEEP_SLEEP);
        if (deep != null && --deep.charges <= 0) remove(victim, Kind.DEEP_SLEEP);
    }

    private static void effectApplicable(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance() == null) return;
        if (event.getEffectInstance().getEffect().value().getCategory() != MobEffectCategory.HARMFUL) return;
        if (has(event.getEntity(), Kind.COUNTER_SMOKE) || has(event.getEntity(), Kind.HELD))
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    /** Erase Trace: nothing hears you, not sculk, not a warden [INTERPRETATION of Erasal]. */
    private static void vibration(VanillaGameEvent event) {
        if (event.getCause() instanceof LivingEntity cause && has(cause, Kind.ERASED_TRACE)) event.setCanceled(true);
    }

    private static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer shaped && event.getEntity() instanceof ServerPlayer viewer) {
            Entry shape = get(shaped, Kind.SHAPE);
            if (shape != null) CanonNetwork.shapeTo(viewer, shaped, shape.data);
        }
    }

    /** Flight granted by magic is not saved: a player who logs back in mid-air is set down gently. */
    private static void loggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && p.getAbilities().flying && !p.isCreative() && !p.isSpectator() && !p.mayFly()) {
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0));
        }
    }
}
