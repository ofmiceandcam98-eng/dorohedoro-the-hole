package com.dorohedoro.hole.magic.canon;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.character.MagicType;
import com.dorohedoro.hole.entity.CastEntity;
import com.dorohedoro.hole.entity.TurkeyDollEntity;
import com.dorohedoro.hole.item.SeveredLimbItem;
import com.dorohedoro.hole.magic.LimbReattachmentService;
import com.dorohedoro.hole.magic.OtherMagicMechanics;
import com.dorohedoro.hole.magic.SmokeEngine;
import com.dorohedoro.hole.magic.SmokeVisuals;
import com.dorohedoro.hole.magic.canon.CanonMagic.Cast;
import com.dorohedoro.hole.magic.canon.CanonStatus.Entry;
import com.dorohedoro.hole.magic.canon.CanonStatus.Kind;
import com.dorohedoro.hole.registry.ModItems;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Magic worked on life, death and time: Living dolls [CANON: Turkey cooks a doll of a person, which finds them],
 * Revival [CANON: Kikurage's white smoke raises the dead if enough body is left, and heals nothing], Revitalization
 * [CANON: Haru ages and un-ages; the Devil Nagaiki's Life], Surgery time [CANON name: Doctor Omori], Exorcism [CANON:
 * the Devil Makipachi], Nikaido's travel back in time (here only the caster goes back, never the world) and Risu's
 * death curse [CANON: his curse wakes when he is killed and hunts the killer; only a Devil's song undoes it].
 */
final class LifeMagic {
    private LifeMagic() {}

    private static final String REVIVED = "dorohedoro:revived";
    private static final String DEATH_CURSE = "dorohedoro:death_curse_until";
    private static final String DEATH_CURSE_OF = "dorohedoro:death_curse_of";
    private static final int MAX_DEATHS = 64;

    private record Death(ServerLevel level, Vec3 pos, long time, CompoundTag body) {}
    private record Moment(ResourceKey<Level> dimension, Vec3 pos, float health, long time) {}

    private static final ArrayDeque<Death> DEATHS = new ArrayDeque<>();
    private static final Map<UUID, ArrayDeque<Moment>> MOMENTS = new HashMap<>();
    private static final Map<UUID, Set<UUID>> WATCH_SAVED = new HashMap<>();
    private static final Set<LivingEntity> CURSED = new HashSet<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, LifeMagic::watch);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LifeMagic::died);
        NeoForge.EVENT_BUS.addListener(LifeMagic::drops);
        NeoForge.EVENT_BUS.addListener(LifeMagic::experience);
        NeoForge.EVENT_BUS.addListener(LifeMagic::remember);
        NeoForge.EVENT_BUS.addListener(LifeMagic::joined);
        NeoForge.EVENT_BUS.addListener(LifeMagic::tick);
    }

    static boolean apply(Cast c) {
        ServerPlayer p = c.p();
        ServerLevel level = c.level();
        LivingEntity t = c.target();
        int d = c.duration();
        switch (c.skill()) {
            // LIVING DOLLS
            case COOKED_DOLL -> {
                if (TurkeyDollEntity.hunting(t)) return c.fail("A doll already hunts it.");
                if (TurkeyDollEntity.cookFor(level, p, t) == null) return false;
            }
            case SEEKER_DOLL -> {
                UUID quarryId = CanonStatus.lastAttacker(p);
                Entity quarry = quarryId == null ? null : level.getEntity(quarryId);
                if (!(quarry instanceof LivingEntity hunted) || !hunted.isAlive() || hunted.distanceToSqr(p) > 128 * 128)
                    return c.fail("No one who hurt you is near enough to find.");
                if (TurkeyDollEntity.hunting(hunted)) return c.fail("A doll already hunts " + hunted.getName().getString() + ".");
                TurkeyDollEntity doll = TurkeyDollEntity.cookFor(level, hunted, hunted);
                if (doll == null) return false;
                Vec3 beside = CanonMagic.standAt(level, hunted.blockPosition().offset(2, 0, 2));
                if (beside != null) doll.moveTo(beside.x, beside.y, beside.z, doll.getYRot(), 0);
                c.say("Your doll found " + hunted.getName().getString() + ", " + Math.round(hunted.distanceTo(p)) + " blocks away.");
            }
            case DOLL_BANQUET -> {
                for (int i = 0; i < 3; i++) {
                    TurkeyDollEntity doll = TurkeyDollEntity.cookFor(level, p, t);
                    if (doll != null) doll.moveTo(doll.getX() + (i - 1) * 1.2, doll.getY(), doll.getZ() + (i - 1) * .6, doll.getYRot(), 0);
                }
            }
            // REVIVAL
            case WHITE_BREATH -> {
                Death body = latest(level, p.position(), 16, 1200);
                if (body == null) return c.fail("No one has died near you to bring back.");
                revive(c, body);
            }
            case DEATHLESS_WATCH -> {
                CanonStatus.add(p, Kind.DEATHLESS_WATCH, 1200);
                WATCH_SAVED.put(p.getUUID(), new HashSet<>());
                c.say("For a minute, no friend of yours near you stays dead.");
            }
            case RAISE_THE_FALLEN -> {
                int n = 0, most = c.focused() ? 12 : 8;
                for (Death body : new ArrayList<>(DEATHS)) {
                    if (n >= most) break;
                    if (body.level() != level || level.getGameTime() - body.time() > 2400 || body.pos().distanceToSqr(p.position()) > 24 * 24) continue;
                    if (revive(c, body)) n++;
                }
                if (n == 0) return c.fail("No one has died near you to bring back.");
                c.say(n + " rise again.");
            }
            // REVITALIZATION
            case AGE_SHIFT -> {
                if (t instanceof AgeableMob ageable && !CanonMagic.boss(t)) {
                    boolean young = ageable.isBaby();
                    ageable.setAge(young ? 0 : -24000);
                    c.say(young ? "It grows up before your eyes." : "It is young again.");
                } else {
                    c.hit(t, 2.0f);
                    c.give(t, MobEffects.WEAKNESS, d, 1);
                    c.give(t, MobEffects.MOVEMENT_SLOWDOWN, d, 1);
                }
                CanonVisuals.age(level, t.position().add(0, t.getBbHeight() * .5, 0));
            }
            case RIPEN -> { if (!MatterMagic.ripen(c)) return c.fail("Nothing near you to ripen."); }
            case LONG_LIFE -> {
                LivingEntity who = c.ally();
                c.give(who, MobEffects.HEALTH_BOOST, d * 4, 1);
                c.give(who, MobEffects.REGENERATION, d, 0);
                for (Animal animal : level.getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(6),
                        a -> a.getAge() == 0 && a.canFallInLove())) animal.setInLove(p);
            }
            // SURGERY TIME
            case HOLD_STILL -> CanonStatus.add(c.ally(), Kind.HELD, c.focused() ? 160 : 100);
            case QUICK_SUTURE -> { if (!suture(c)) return false; }
            case OPERATING_THEATER -> CanonStatus.add(p, Kind.OPERATING_THEATER, c.focused() ? 450 : 300, 0, p.getUUID(), "", 0);
            // EXORCISM
            case EXORCISE -> {
                boolean undead = t.getType().is(EntityTypeTags.UNDEAD);
                c.hit(t, undead ? 6.0f : 3.0f);
                if (undead) t.igniteForTicks(80);
                CanonVisuals.exorcise(level, t.position().add(0, t.getBbHeight() * .5, 0));
            }
            case BANISHING_CIRCLE -> {
                for (LivingEntity e : c.enemies(7)) {
                    if (e.getType().is(EntityTypeTags.UNDEAD)) {
                        if (!c.hit(e, 4.0f)) continue;
                        e.igniteForTicks(60);
                        SmokeEngine.pushAway(p, e, 1.2);
                        c.give(e, MobEffects.WEAKNESS, d, 1);
                        CanonVisuals.exorcise(level, e.position().add(0, e.getBbHeight() * .5, 0));
                    } else c.hit(e, 1.5f);
                }
            }
            case EXORCISM_RITE -> {
                int n = 0;
                for (LivingEntity e : c.enemies(8)) {
                    if (!e.getType().is(EntityTypeTags.UNDEAD) || CanonMagic.boss(e)) continue;
                    if (e instanceof ZombieVillager zv && zv.hasEffect(MobEffects.WEAKNESS)) {
                        if (cure(zv, p)) { n++; continue; }
                    }
                    if (e.getHealth() <= Math.max(10, e.getMaxHealth() * .4f)) {
                        e.invulnerableTime = 0;
                        e.hurt(p.damageSources().indirectMagic(p, p), e.getHealth() + e.getAbsorptionAmount() + 100);
                        CanonVisuals.exorcise(level, e.position().add(0, e.getBbHeight() * .5, 0));
                        n++;
                    }
                }
                if (n == 0) return c.fail("No weakened undead near you.");
            }
            // TIME: Rewind
            case REWIND -> { if (!rewind(c)) return c.fail("Nothing to go back to yet."); }
            default -> { return false; }
        }
        return true;
    }

    // ---- Revival -----------------------------------------------------------------------------------------------------

    @Nullable
    private static Death latest(ServerLevel level, Vec3 near, double radius, long maxAge) {
        Iterator<Death> it = DEATHS.descendingIterator();
        while (it.hasNext()) {
            Death body = it.next();
            if (body.level() == level && level.getGameTime() - body.time() <= maxAge && body.pos().distanceToSqr(near) <= radius * radius)
                return body;
        }
        return null;
    }

    /** Kikurage's white smoke [CANON]: the body gets up at a quarter of its health, with nothing it carried. */
    private static boolean revive(Cast c, Death body) {
        DEATHS.remove(body);
        ServerLevel level = c.level();
        Entity back = EntityType.create(body.body().copy(), level).orElse(null);
        if (!(back instanceof LivingEntity living)) return false;
        living.moveTo(body.pos().x, body.pos().y, body.pos().z, living.getYRot(), 0);
        living.setHealth(Math.max(1, living.getMaxHealth() * .25f));
        living.getPersistentData().putBoolean(REVIVED, true);
        level.addFreshEntity(living);
        SmokeVisuals.whiteBreath(level, c.p().getEyePosition(), living.position().add(0, living.getBbHeight() * .5, 0));
        level.playSound(null, living.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, .6f, 1.4f);
        return true;
    }

    /** What is kept of a body for Revival: the creature, its name, its owner, its trade; nothing it carried. */
    private static CompoundTag body(LivingEntity dead) {
        CompoundTag tag = dead.saveWithoutId(new CompoundTag());
        tag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()).toString());
        for (String key : List.of("UUID", "HandItems", "ArmorItems", "body_armor_item", "Inventory", "Items", "SaddleItem",
                "ArmorItem", "DecorItem", "DeathLootTable", "DeathLootTableSeed", "Passengers", "leash", "Fire", "HurtTime",
                "DeathTime", "HurtByTimestamp", "active_effects", "AngerTime", "AngryAt", "Motion", "FallDistance",
                "Health", "AbsorptionAmount", "NeoForgeData", "Brain"))
            tag.remove(key);
        return tag;
    }

    private static boolean recordable(LivingEntity dead) {
        return !(dead instanceof Player) && !(dead instanceof ArmorStand) && !(dead instanceof CastEntity)
                && !(dead instanceof TurkeyDollEntity) && !CanonMagic.boss(dead) && !CanonSummons.isSummon(dead)
                && !dead.getPersistentData().contains("dorohedoro:critter_of");
    }

    // ---- Surgery time ------------------------------------------------------------------------------------------------

    private static boolean suture(Cast c) {
        ServerPlayer p = c.p();
        ItemStack limb = p.getMainHandItem().getItem() instanceof SeveredLimbItem ? p.getMainHandItem()
                : p.getOffhandItem().getItem() instanceof SeveredLimbItem ? p.getOffhandItem() : ItemStack.EMPTY;
        if (limb.isEmpty()) return c.fail("Hold the severed limb to sew it back.");
        CustomData stored = limb.get(DataComponents.CUSTOM_DATA);
        CompoundTag data = stored == null ? new CompoundTag() : stored.copyTag();
        if (!data.hasUUID("victim_uuid")) return c.fail("This limb belongs to no one living.");
        ServerPlayer patient = c.level().getServer().getPlayerList().getPlayer(data.getUUID("victim_uuid"));
        if (patient == null || patient.level() != c.level() || patient.distanceToSqr(p) > 64)
            return c.fail("Its owner must be near you.");
        if (patient != p && !patient.isShiftKeyDown()) return c.fail("The patient must crouch to consent.");
        if (!LimbReattachmentService.matches(limb, patient)) return c.fail("This limb doesn't match the wound.");
        if (!OtherMagicMechanics.reattachRecoveredLimb(patient, ((SeveredLimbItem) limb.getItem()).limb())) return false;
        limb.shrink(1);
        return true;
    }

    /** Each second of an Operating Theater: friends mend, enemies drag. */
    static void theaterPulse(ServerLevel level, ServerPlayer caster, Entry entry, long now) {
        for (Player friend : SmokeEngine.nearPlayers(caster, 6)) {
            friend.heal(1.0f);
            friend.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 0));
            if (now % 100 == 0 && OtherMagicMechanics.hasActiveDismemberment(friend)) OtherMagicMechanics.healDismemberment(friend);
        }
        for (LivingEntity e : SmokeEngine.nearEnemies(caster, 6)) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
        BlockPos at = caster.blockPosition();
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + now * .05;
            level.sendParticles(CanonVisuals.CLOCK, at.getX() + .5 + Math.cos(a) * 6, at.getY() + .2, at.getZ() + .5 + Math.sin(a) * 6, 1, 0, 0, 0, 0);
        }
    }

    // ---- Exorcism ----------------------------------------------------------------------------------------------------

    /** Starts a weakened zombie villager's cure, as a golden apple would. */
    private static boolean cure(ZombieVillager zombie, ServerPlayer p) {
        try {
            var start = ZombieVillager.class.getDeclaredMethod("startConverting", UUID.class, int.class);
            start.setAccessible(true);
            start.invoke(zombie, p.getUUID(), 3600 + zombie.getRandom().nextInt(2401));
            return true;
        } catch (ReflectiveOperationException | RuntimeException failure) {
            Dorohedoro.LOGGER.warn("Exorcism Rite could not start a zombie villager's cure", failure);
            return false;
        }
    }

    // ---- Rewind ------------------------------------------------------------------------------------------------------

    private static boolean rewind(Cast c) {
        ServerPlayer p = c.p();
        ArrayDeque<Moment> past = MOMENTS.get(p.getUUID());
        if (past == null || past.isEmpty()) return false;
        long now = c.level().getGameTime();
        Moment then = null;
        for (Moment m : past) if (now - m.time() >= 100 && m.dimension() == p.level().dimension()) then = m;
        if (then == null) for (Moment m : past) if (m.dimension() == p.level().dimension()) { then = m; break; }
        if (then == null) return false;
        List<LivingEntity> carried = CanonMagic.holdingOn(p, 1.5);
        CanonVisuals.afterimage(c.level(), p.position(), then.pos());
        p.teleportTo(then.pos().x, then.pos().y, then.pos().z);
        p.setHealth(Math.max(p.getHealth(), then.health()));
        p.fallDistance = 0;
        p.clearFire();
        for (LivingEntity e : carried) { e.teleportTo(then.pos().x, then.pos().y, then.pos().z); e.fallDistance = 0; }
        past.clear();
        return true;
    }

    // ---- Events ------------------------------------------------------------------------------------------------------

    /** Deathless Watch: a friend near the watcher who would die gets up instead, once. */
    private static void watch(LivingDeathEvent event) {
        LivingEntity dying = event.getEntity();
        if (!(dying.level() instanceof ServerLevel level)) return;
        boolean friend = dying instanceof Player || dying instanceof OwnableEntity owned && owned.getOwnerUUID() != null;
        if (!friend) return;
        for (LivingEntity watcher : CanonStatus.carriers(level, dying.position(), 16, Kind.DEATHLESS_WATCH)) {
            if (dying instanceof OwnableEntity owned && !(dying instanceof Player) && !watcher.getUUID().equals(owned.getOwnerUUID())) continue;
            Set<UUID> saved = WATCH_SAVED.computeIfAbsent(watcher.getUUID(), k -> new HashSet<>());
            if (!saved.add(dying.getUUID())) continue;
            event.setCanceled(true);
            dying.setHealth(Math.max(4, dying.getMaxHealth() * .25f));
            dying.clearFire();
            for (MobEffectInstance effect : new ArrayList<>(dying.getActiveEffects()))
                if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) dying.removeEffect(effect.getEffect());
            SmokeVisuals.whiteBreath(level, watcher.getEyePosition(), dying.position().add(0, dying.getBbHeight() * .5, 0));
            if (dying instanceof ServerPlayer sp) sp.displayClientMessage(Component.literal("White smoke pulls you back."), true);
            return;
        }
    }

    private static void died(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) return;
        if (recordable(dead)) {
            if (DEATHS.size() >= MAX_DEATHS) DEATHS.removeFirst();
            try {
                DEATHS.addLast(new Death(level, dead.position(), level.getGameTime(), body(dead)));
            } catch (RuntimeException failure) {
                Dorohedoro.LOGGER.warn("Could not keep the body of {} for Revival", dead.getType(), failure);
            }
        }
        // Risu [CANON]: a Curse sorcerer makes no smoke while alive; killed, his curse wakes and hunts the killer.
        if (dead instanceof ServerPlayer sorcerer && SmokeEngine.innate(sorcerer) == MagicType.CURSE
                && event.getSource().getEntity() instanceof LivingEntity killer && killer != sorcerer && killer.isAlive()) {
            killer.getPersistentData().putLong(DEATH_CURSE, level.getGameTime() + 12000);
            killer.getPersistentData().putString(DEATH_CURSE_OF, sorcerer.getName().getString());
            CURSED.add(killer);
            if (killer instanceof ServerPlayer hunted)
                hunted.sendSystemMessage(Component.literal("Curse wakes in " + sorcerer.getName().getString() + "'s smoke, and it hunts you."));
        }
    }

    /** A revived creature dies with nothing to drop and no experience: Revival makes no loot [directive]. */
    private static void drops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.getPersistentData().getBoolean(REVIVED)) { event.setCanceled(true); return; }
        // Spent smoke leaves residue in its victims [CANON]: now and then, a creature killed by magic leaves some.
        var source = event.getSource();
        if (!(dead instanceof Player) && source.is(Tags.DamageTypes.IS_MAGIC) && source.getEntity() instanceof Player
                && dead.getRandom().nextFloat() < 0.05f && !CanonSummons.isSummon(dead))
            event.getDrops().add(new ItemEntity(dead.level(), dead.getX(), dead.getY() + .5, dead.getZ(), new ItemStack(ModItems.SMOKE_RESIDUE.get())));
    }

    private static void experience(LivingExperienceDropEvent event) {
        if (event.getEntity().getPersistentData().getBoolean(REVIVED)) event.setCanceled(true);
    }

    /** Time sorcerers' recent past, for Rewind: where they stood and how hale they were, every half second. */
    private static void remember(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        if (SmokeEngine.innate(p) != MagicType.TIME) { MOMENTS.remove(p.getUUID()); return; }
        ArrayDeque<Moment> past = MOMENTS.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        past.addLast(new Moment(p.level().dimension(), p.position(), p.getHealth(), p.level().getGameTime()));
        while (past.size() > 14) past.removeFirst();
    }

    private static void joined(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof LivingEntity living
                && living.getPersistentData().contains(DEATH_CURSE)) CURSED.add(living);
    }

    private static void tick(ServerTickEvent.Post event) {
        if (CURSED.isEmpty()) return;
        Iterator<LivingEntity> it = CURSED.iterator();
        while (it.hasNext()) {
            LivingEntity e = it.next();
            if (e.isRemoved() || !e.isAlive()) { it.remove(); continue; }
            if (e.tickCount % 40 != 0 || !(e.level() instanceof ServerLevel level)) continue;
            long until = e.getPersistentData().getLong(DEATH_CURSE);
            if (level.getGameTime() >= until || devilsSong(level, e.blockPosition())) {
                boolean sung = level.getGameTime() < until;
                e.getPersistentData().remove(DEATH_CURSE);
                e.getPersistentData().remove(DEATH_CURSE_OF);
                if (sung && e instanceof ServerPlayer p) p.displayClientMessage(Component.literal("The song unravels the curse."), false);
                it.remove();
                continue;
            }
            // Milk does not end it: the curse comes back every two seconds.
            e.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
            level.sendParticles(CanonVisuals.CURSE, e.getX(), e.getY() + e.getBbHeight() * .5, e.getZ(), 10, .4, .6, .4, 0);
        }
    }

    /** A jukebox playing within six blocks: the closest the Hole has to a Devil's song [INTERPRETATION]. */
    private static boolean devilsSong(ServerLevel level, BlockPos at) {
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-6, -3, -6), at.offset(6, 3, 6)))
            if (level.getBlockEntity(pos) instanceof JukeboxBlockEntity jukebox && jukebox.getSongPlayer().isPlaying()) return true;
        return false;
    }
}
