package com.dorohedoro.hole.magic.canon;

import com.dorohedoro.hole.magic.OtherMagicMechanics;
import com.dorohedoro.hole.magic.SmokeEngine;
import com.dorohedoro.hole.magic.canon.CanonMagic.Cast;
import com.dorohedoro.hole.magic.canon.CanonStatus.Kind;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Magic worked on a body: Bug [CANON: the bug boy turned people into insect hybrids], Metamorphosis [CANON: the
 * impostors become anybody or anything; the Devil Naraku's Shapeshifting], Strength [CANON name: muscle augmentation;
 * the Devils' Augmentation, Strengthening and Superhuman strength], Elongation, Flight [CANON: Yakumo; the Devil
 * Rakka], Carpet [CANON: the taxi sorcerer's flying carpets carry passengers], Reduction and Enlargement [CANON: the
 * Devil Yamamori; En's building crew], Heavy ball, Speed of light [CANON: the Devil Moroku appears behind his target]
 * and Gravity [CANON: the Devil GuraGura lifts and slams]. Names marked [CANON] in the coverage doc; how each works in
 * play is this mod's reading.
 */
final class BodyMagic {
    private BodyMagic() {}

    static boolean apply(Cast c) {
        ServerPlayer p = c.p();
        LivingEntity t = c.target();
        int d = c.duration();
        switch (c.skill()) {
            // BUG
            case INSECT_GRAFT -> {
                c.hit(t, 3.0f);
                c.give(t, MobEffects.MOVEMENT_SLOWDOWN, d, 1);
                c.give(t, MobEffects.WEAKNESS, d, 0);
            }
            case SWARM -> {
                int n = c.focused() ? 4 : 3;
                for (int i = 0; i < n; i++) {
                    Bee bee = EntityType.BEE.create(c.level());
                    if (bee == null) continue;
                    double a = i * Math.PI * 2 / n;
                    bee.moveTo(t.getX() + Math.cos(a) * 1.5, t.getY() + t.getBbHeight() + .4, t.getZ() + Math.sin(a) * 1.5, 0, 0);
                    bee.setPersistentAngerTarget(t.getUUID());
                    bee.setRemainingPersistentAngerTime(600);
                    bee.setTarget(t);
                    CanonSummons.summon(c.level(), bee, 600);
                }
                c.hit(t, 1.0f);
            }
            case INSECT_HYBRID -> {
                OtherMagicMechanics.beginClimb(p, c.mastery(), c.focused());
                c.give(p, MobEffects.JUMP, d, 2);
                c.give(p, MobEffects.SLOW_FALLING, d + 60, 0);
                c.give(p, MobEffects.NIGHT_VISION, 400, 0);
                CanonStatus.add(p, Kind.INSECT_HYBRID, d);
            }
            // METAMORPHOSIS
            case BORROWED_SHAPE, PERFECT_COPY -> {
                if (CanonMagic.boss(t)) return c.fail("That shape is too great to borrow.");
                String shape = BuiltInRegistries.ENTITY_TYPE.getKey(t.getType()).toString();
                if (t instanceof Player || CanonMagic.story(t)) shape = "minecraft:zombie";
                int ticks = c.skill() == com.dorohedoro.hole.magic.SmokeSkill.PERFECT_COPY ? 1200 + c.mastery() : d * 2;
                CanonStatus.add(p, Kind.SHAPE, ticks, 0, null, shape, 0);
                if (c.skill() == com.dorohedoro.hole.magic.SmokeSkill.PERFECT_COPY) {
                    CanonStatus.add(p, Kind.PERFECT_COPY, ticks);
                    CanonMagic.forgetAround(c.level(), p, 32);
                } else {
                    for (var mob : c.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(32),
                            m -> m.getType() == t.getType() && CanonMagic.after(m, p))) CanonMagic.forget(mob);
                }
                c.say("You look like " + t.getType().getDescription().getString() + " now.");
            }
            case BEAST_SHAPE -> {
                CanonStatus.add(p, Kind.SHAPE, d * 2, 0, null, "minecraft:fox", 0);
                CanonStatus.add(p, Kind.BEAST, d * 2);
            }
            // STRENGTH
            case MUSCLE_AUGMENTATION -> {
                c.give(p, MobEffects.DAMAGE_BOOST, d, 1);
                c.give(p, MobEffects.DIG_SPEED, d, 1);
            }
            case STRENGTHENING -> {
                LivingEntity who = c.ally();
                c.give(who, MobEffects.DAMAGE_BOOST, d + 60, 1);
                c.give(who, MobEffects.DAMAGE_RESISTANCE, d, 0);
                CanonStatus.add(who, Kind.STRENGTHENED, d);
            }
            case SUPERHUMAN_THROW -> {
                c.hit(t, 4.0f);
                if (!CanonMagic.boss(t)) {
                    Vec3 throwTo = p.getLookAngle().multiply(1, 0, 1).normalize().scale(2.2 * (c.focused() ? 1.3 : 1));
                    t.setDeltaMovement(throwTo.x, .75, throwTo.z);
                    t.hurtMarked = true;
                }
                c.level().playSound(null, t.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1, .7f);
            }
            // ELONGATION
            case LONG_ARM -> CanonStatus.add(p, Kind.LONG_ARM, d * 3);
            case STRETCH_GRAB -> {
                Vec3 eye = p.getEyePosition();
                if (t != null && !CanonMagic.boss(t)) {
                    Vec3 pull = eye.subtract(t.position()).normalize().scale(1.4);
                    t.setDeltaMovement(pull.x, Math.max(.35, pull.y), pull.z);
                    t.hurtMarked = true;
                    CanonVisuals.stretch(c.level(), eye, t.position().add(0, t.getBbHeight() * .5, 0));
                } else {
                    Vec3 end = eye.add(p.getLookAngle().scale(14));
                    ItemEntity item = c.level().getEntitiesOfClass(ItemEntity.class, new AABB(eye, end).inflate(1),
                                    i -> distanceToLine(i.position(), eye, end) < 1.2)
                            .stream().min(Comparator.comparingDouble(i -> i.distanceToSqr(p))).orElse(null);
                    if (item == null) return c.fail("Nothing within reach to grab.");
                    CanonVisuals.stretch(c.level(), eye, item.position());
                    item.teleportTo(p.getX(), p.getY() + .5, p.getZ());
                    item.setPickUpDelay(0);
                }
            }
            case STRETCH_LASH -> {
                Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(10));
                boolean struck = false;
                for (LivingEntity e : c.enemies(11))
                    if (distanceToLine(e.position().add(0, e.getBbHeight() * .5, 0), eye, end) < 1.3) {
                        if (c.hit(e, 5.0f)) SmokeEngine.pushAway(p, e, .9);
                        struck = true;
                    }
                CanonVisuals.stretch(c.level(), eye, end);
                if (!struck) c.say("The lash cracks on nothing.");
            }
            // FLIGHT
            case LIFT_OFF -> {
                p.setDeltaMovement(p.getDeltaMovement().x, 1.1 + (c.focused() ? .35 : 0), p.getDeltaMovement().z);
                p.hurtMarked = true;
                c.give(p, MobEffects.SLOW_FALLING, d, 0);
            }
            case FREE_FLIGHT -> CanonStatus.add(p, Kind.FLYING, c.focused() ? 600 : 400);
            case SKYBORNE -> {
                CanonStatus.add(p, Kind.FLYING, 1200 + Math.min(600, c.mastery()));
                c.give(p, MobEffects.MOVEMENT_SPEED, 1200, 1);
            }
            // CARPET
            case SMOKE_CARPET -> {
                CanonStatus.add(p, Kind.GLIDE, d * 2);
                c.give(p, MobEffects.SLOW_FALLING, d * 2, 0);
                c.give(p, MobEffects.MOVEMENT_SPEED, d * 2, 1);
            }
            case CARPET_RIDE -> CanonStatus.add(p, Kind.CARPET, c.focused() ? 600 : 400);
            case TAXI -> {
                int ticks = 600 + Math.min(600, c.mastery());
                CanonStatus.add(p, Kind.CARPET, ticks);
                Player fare = c.level().getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(8), o -> o != p && o.isAlive())
                        .stream().min(Comparator.comparingDouble(o -> o.distanceToSqr(p))).orElse(null);
                if (fare != null) {
                    CanonStatus.add(fare, Kind.CARPET, ticks);
                    c.say("You carry " + fare.getName().getString() + " on your carpet.");
                }
            }
            // REDUCTION
            case SHRINK -> CanonStatus.add(p, Kind.SHRUNK, d * 3);
            case REDUCE -> {
                if (CanonMagic.boss(t)) return c.fail("It is too great to reduce.");
                CanonStatus.add(t, Kind.REDUCED, d * 2);
                c.hit(t, 1.0f);
            }
            case POCKET_SIZE -> CanonStatus.add(p, Kind.POCKET, d * 3);
            // ENLARGEMENT
            case ENLARGE -> CanonStatus.add(p, Kind.ENLARGED, d * 3);
            case GIANT_GROWTH -> { if (!MatterMagic.giantGrowth(c)) return c.fail("Nothing near you to grow."); }
            case ENLARGE_ALLY -> {
                CanonStatus.add(c.ally(), Kind.ENLARGED_ALLY, d * 3);
                c.ally().heal(8);
            }
            // HEAVY BALL
            case HEAVY_BALL_THROW -> {
                c.hit(t, 3.5f);
                CanonStatus.add(t, Kind.HEAVY, d);
                CanonVisuals.heavy(c.level(), t.position().add(0, t.getBbHeight() + .4, 0));
            }
            case ANCHOR -> {
                CanonStatus.add(p, Kind.ANCHOR, d * 2);
                c.give(p, MobEffects.WATER_BREATHING, d * 2, 0);
            }
            case CRUSHING_WEIGHT -> {
                for (LivingEntity e : c.enemies(6)) {
                    if (!c.hit(e, 5.0f)) continue;
                    c.give(e, MobEffects.MOVEMENT_SLOWDOWN, d, 2);
                    if (!CanonMagic.boss(e)) {
                        CanonStatus.add(e, Kind.HEAVY, d / 2);
                        e.setDeltaMovement(e.getDeltaMovement().x, -2.0, e.getDeltaMovement().z);
                        e.hurtMarked = true;
                    }
                    CanonVisuals.heavy(c.level(), e.position().add(0, e.getBbHeight() + .4, 0));
                }
            }
            // SPEED OF LIGHT
            case FLASH_STEP -> {
                Vec3 to;
                if (t != null) {
                    Vec3 behind = t.position().subtract(t.getLookAngle().multiply(1, 0, 1).normalize().scale(1.6));
                    to = CanonMagic.standAt(c.level(), BlockPos.containing(behind));
                    if (to == null) return c.fail("No room behind it.");
                } else {
                    to = dashTarget(c, 8);
                    if (to == null) return c.fail("No room to dash.");
                }
                CanonVisuals.afterimage(c.level(), p.position(), to);
                p.teleportTo(to.x, to.y, to.z);
                if (t != null) p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, t.getEyePosition());
                p.fallDistance = 0;
            }
            case LIGHT_SPEED -> {
                CanonStatus.add(p, Kind.LIGHT_SPEED, d);
                c.give(p, MobEffects.MOVEMENT_SPEED, d, 2);
                c.give(p, MobEffects.DIG_SPEED, d, 2);
            }
            case AFTERIMAGE -> {
                for (int i = 0; i < 5; i++) {
                    final int strike = i;
                    CanonSummons.later(c.level(), i * 2, () -> {
                        if (!t.isAlive() || !p.isAlive()) return;
                        t.invulnerableTime = 0;
                        c.hit(t, 2.5f);
                        double a = strike * 1.3;
                        CanonVisuals.afterimage(c.level(), t.position().add(Math.cos(a) * 1.4, 0, Math.sin(a) * 1.4), t.position());
                    });
                }
            }
            // GRAVITY
            case LIFT -> {
                c.hit(t, 1.5f);
                if (!CanonMagic.boss(t)) {
                    t.setDeltaMovement(t.getDeltaMovement().x, 1.35 + (c.focused() ? .3 : 0), t.getDeltaMovement().z);
                    t.hurtMarked = true;
                }
            }
            case GRAVITY_SLAM -> {
                if (!CanonMagic.boss(t)) {
                    t.setDeltaMovement(0, 1.2, 0);
                    t.hurtMarked = true;
                }
                CanonSummons.later(c.level(), 12, () -> {
                    if (!t.isAlive()) return;
                    t.setDeltaMovement(0, -3.0, 0);
                    t.hurtMarked = true;
                    c.hit(t, 6.0f);
                    c.give(t, MobEffects.MOVEMENT_SLOWDOWN, 80, 2);
                    CanonVisuals.heavy(c.level(), t.position());
                });
            }
            case WEIGHTLESS -> {
                CanonStatus.add(p, Kind.WEIGHTLESS, c.duration() * 2);
                for (Player friend : c.friends(6)) if (friend != p) CanonStatus.add(friend, Kind.WEIGHTLESS, c.duration() * 2);
            }
            default -> { return false; }
        }
        return true;
    }

    /** Where a dash along the look would stop: up to {@code range} blocks, short of any wall. */
    static Vec3 dashTarget(Cast c, double range) {
        ServerPlayer p = c.p();
        Vec3 flat = p.getLookAngle().multiply(1, 0, 1);
        if (flat.lengthSqr() < .01) return null;
        Vec3 from = p.position().add(0, .6, 0), to = from.add(flat.normalize().scale(range));
        BlockHitResult hit = c.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 stop = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().subtract(flat.normalize().scale(.7)) : to;
        return CanonMagic.standAt(c.level(), BlockPos.containing(stop));
    }

    static double distanceToLine(Vec3 point, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double t = Math.clamp(point.subtract(a).dot(ab) / Math.max(1e-6, ab.lengthSqr()), 0, 1);
        return point.distanceTo(a.add(ab.scale(t)));
    }

    static void puff(Cast c, Vec3 at) {
        c.level().sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 10, .3, .4, .3, .01);
    }
}
