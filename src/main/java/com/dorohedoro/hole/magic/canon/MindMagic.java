package com.dorohedoro.hole.magic.canon;

import com.dorohedoro.hole.magic.SmokeEngine;
import com.dorohedoro.hole.magic.canon.CanonMagic.Cast;
import com.dorohedoro.hole.magic.canon.CanonStatus.Entry;
import com.dorohedoro.hole.magic.canon.CanonStatus.Kind;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/**
 * Magic worked on what creatures see, know and want: Face transformation [CANON: the Acupuncturist], Power control
 * [CANON name; the magic-suppressing cage Baku kept Noi in], Invisibility [CANON: Shou hides people, things and
 * memories, and really makes them intangible], Tranquilizer [RECON: Yaku drugged Shin], Erasure [CANON name: Erasal;
 * the Devil Shirai's Elimination], Broken clone [CANON name], Telepathy [CANON: the Devil Gagamimi], Precognition
 * [CANON: the Devil Rojou] and Beauty [CANON: the Devil Otoire].
 */
final class MindMagic {
    private MindMagic() {}

    static boolean apply(Cast c) {
        ServerPlayer p = c.p();
        ServerLevel level = c.level();
        LivingEntity t = c.target();
        int d = c.duration();
        switch (c.skill()) {
            // FACE TRANSFORMATION
            case NEW_FACE -> {
                int lost = CanonMagic.forgetAround(level, p, 32);
                CanonStatus.add(p, Kind.NEW_FACE, d * 2);
                c.say(lost > 0 ? lost + " hunters no longer know your face." : "Your face is a stranger's.");
            }
            case STRANGERS_FACE -> {
                int forgiven = 0;
                for (Villager v : level.getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(24))) {
                    v.getGossips().remove(p.getUUID(), GossipType.MINOR_NEGATIVE);
                    v.getGossips().remove(p.getUUID(), GossipType.MAJOR_NEGATIVE);
                    forgiven++;
                }
                for (IronGolem golem : level.getEntitiesOfClass(IronGolem.class, p.getBoundingBox().inflate(24), g -> CanonMagic.after(g, p))) {
                    CanonMagic.forget(golem);
                    forgiven++;
                }
                if (forgiven == 0) return c.fail("No one here to fool.");
                c.say("The village sees a stranger's face.");
            }
            case RESHAPE_FACE -> {
                if (t instanceof Player victim) {
                    c.give(victim, MobEffects.CONFUSION, 160, 0);
                    c.give(victim, MobEffects.GLOWING, d, 0);
                    c.hit(victim, 1.5f);
                } else {
                    if (CanonMagic.boss(t)) return c.fail("That face won't change.");
                    int turned = 0;
                    for (Mob kin : level.getEntitiesOfClass(Mob.class, t.getBoundingBox().inflate(16),
                            m -> m != t && m.getType() == t.getType() && m.isAlive())) {
                        CanonMagic.aim(kin, t);
                        turned++;
                    }
                    if (t instanceof Mob mob) CanonMagic.forget(mob);
                    c.give(t, MobEffects.GLOWING, d, 0);
                    c.say(turned > 0 ? "Its own kind no longer knows it." : "Its face is changed, but no kin are near.");
                }
            }
            // POWER CONTROL
            case SMOKE_CLAMP -> {
                c.hit(t, 1.5f);
                if (t instanceof ServerPlayer sorcerer && SmokeEngine.innate(sorcerer) != null) {
                    CanonStatus.add(sorcerer, Kind.CLAMPED, d);
                    sorcerer.displayClientMessage(net.minecraft.network.chat.Component.literal("Someone has clamped your smoke."), true);
                } else {
                    CanonStatus.add(t, Kind.CLAMPED, d);
                    c.give(t, MobEffects.WEAKNESS, d, 1);
                    c.give(t, MobEffects.DIG_SLOWDOWN, d, 1);
                }
            }
            case OUTPUT_SURGE -> {
                if (SmokeEngine.innate(p) == null) return false;
                if (p.getHealth() <= 5) return c.fail("You haven't the blood to force it.");
                p.setHealth(p.getHealth() - 4);
                SmokeEngine.restore(p, 25);
                c.say("Smoke forced out: +25.");
            }
            case SUPPRESSION_FIELD -> CanonStatus.add(p, Kind.SUPPRESSION_FIELD, c.focused() ? 300 : 200, 0, p.getUUID(), "", 0);
            // INVISIBILITY
            case VANISH -> {
                c.give(p, MobEffects.INVISIBILITY, d * 2, 0);
                CanonMagic.forgetAround(level, p, 32);
            }
            case HIDE_ANOTHER -> {
                if (c.hasAlly()) {
                    c.give(c.ally(), MobEffects.INVISIBILITY, d * 2, 0);
                } else if (t instanceof Mob mob) {
                    CanonMagic.forget(mob);
                    CanonStatus.add(mob, Kind.CHARMED, d, 0, p.getUUID(), "", 0);
                    c.say("It no longer remembers you.");
                } else {
                    return c.fail("Look at a friend to hide, or a creature to make forget.");
                }
            }
            case DEMATERIALIZE -> {
                CanonStatus.add(p, Kind.DEMATERIALIZED, c.focused() ? 100 : 60);
                c.give(p, MobEffects.INVISIBILITY, 80, 0);
                Vec3 through = MatterMagic.throughWall(c);
                if (through != null) {
                    CanonVisuals.afterimage(level, p.position(), through);
                    p.teleportTo(through.x, through.y, through.z);
                    p.fallDistance = 0;
                    c.say("You pass through.");
                }
            }
            // TRANQUILIZER
            case SLEEPING_DRAFT -> sleep(c, t, d, false);
            case CALMING_HAZE -> {
                int n = 0;
                for (LivingEntity e : c.enemies(6)) { sleep(c, e, d, false); n++; }
                if (n == 0) return c.fail("Nothing near you to calm.");
            }
            case DEEP_SLEEP -> sleep(c, t, c.focused() ? 800 : 600, true);
            // ERASURE
            case ERASE_TRACE -> {
                CanonMagic.forgetAround(level, p, 32);
                CanonStatus.add(p, Kind.ERASED_TRACE, d * 2);
            }
            case ERASE_SHOT -> {
                double r = c.focused() ? 9 : 6;
                List<Projectile> shots = level.getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(r),
                        s -> s.getOwner() != p && s.isAlive());
                for (Projectile shot : shots) {
                    level.sendParticles(ParticleTypes.SMOKE, shot.getX(), shot.getY(), shot.getZ(), 6, .1, .1, .1, .01);
                    shot.discard();
                }
                CanonStatus.add(p, Kind.DANGER_SENSE, 60, 0, null, "", 20);
                c.say(shots.isEmpty() ? "Nothing flying to erase." : shots.size() + " shots erased.");
            }
            case ELIMINATION -> {
                if (t instanceof Player || CanonMagic.boss(t) || CanonMagic.story(t)) {
                    c.hit(t, 8.0f);
                } else if (t.getHealth() <= Math.max(6, t.getMaxHealth() * .25f)) {
                    t.invulnerableTime = 0;
                    t.hurt(p.damageSources().indirectMagic(p, p), t.getHealth() + t.getAbsorptionAmount() + 100);
                    CanonVisuals.erase(level, t.position().add(0, t.getBbHeight() * .5, 0));
                } else {
                    c.hit(t, 4.0f);
                    c.say("It is still too whole to erase.");
                }
            }
            // BROKEN CLONE
            case BROKEN_CLONE -> CanonSummons.clones(c, 1);
            case CLONE_CROWD -> CanonSummons.clones(c, 3);
            case CLONE_SWAP -> {
                LivingEntity clone = CanonSummons.farthestClone(p, 48);
                if (clone == null) return c.fail("You have no clone to change places with.");
                Vec3 mine = p.position(), theirs = clone.position();
                p.teleportTo(theirs.x, theirs.y, theirs.z);
                clone.teleportTo(mine.x, mine.y, mine.z);
                p.fallDistance = 0;
                CanonVisuals.afterimage(level, mine, theirs);
            }
            // TELEPATHY
            case HEAR_INTENT -> {
                int n = 0;
                for (Mob mob : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(c.focused() ? 48 : 32),
                        m -> m.isAlive() && (m instanceof Enemy || CanonMagic.after(m, p)))) {
                    c.give(mob, MobEffects.GLOWING, d * 2, 0);
                    n++;
                }
                c.say(n == 0 ? "No mind near you means harm." : "You hear " + n + (n == 1 ? " mind" : " minds") + " that mean harm.");
            }
            case WHISPER -> {
                if (t instanceof Mob mob) {
                    CanonMagic.forget(mob);
                    CanonStatus.add(mob, Kind.WANDERING, d);
                } else {
                    c.give(t, MobEffects.CONFUSION, 160, 0);
                    c.give(t, MobEffects.MOVEMENT_SLOWDOWN, 80, 0);
                }
            }
            case COMMAND -> {
                if (!(t instanceof Mob mob) || CanonMagic.boss(t)) return c.fail("That mind won't take orders.");
                LivingEntity other = level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(12),
                                e -> e != mob && e != p && e.isAlive() && !(e instanceof Player)
                                        && !(e instanceof TamableAnimal pet && p.getUUID().equals(pet.getOwnerUUID())))
                        .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(mob))).orElse(null);
                if (other == null) return c.fail("There is nothing near it to set it on.");
                CanonStatus.add(mob, Kind.CHARMED, d * 2, 0, p.getUUID(), "", 0);
                CanonMagic.aim(mob, other);
                if (other instanceof Mob victim) CanonMagic.aim(victim, mob);
                c.say("It turns on " + other.getName().getString() + ".");
            }
            // PRECOGNITION
            case FORESIGHT -> CanonStatus.add(p, Kind.FORESIGHT, d * 3, 0, null, "", 1);
            case DANGER_SENSE -> CanonStatus.add(p, Kind.DANGER_SENSE, 1200, 0, null, "", 3);
            case READ_THE_FUTURE -> CanonStatus.add(p, Kind.READ_FUTURE, d * 2);
            // BEAUTY
            case CHARM -> charm(c, t, d * 3);
            case CAPTIVATE -> {
                int n = 0;
                for (Mob mob : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(8), m -> m.isAlive() && !CanonMagic.boss(m))) {
                    charm(c, mob, d * 2);
                    n++;
                }
                if (n == 0) return c.fail("No one near you to captivate.");
            }
            case ENTHRALL -> {
                if (CanonMagic.boss(t) || t instanceof Player) return c.fail("It won't be enthralled.");
                boolean tamed = false;
                if (t instanceof TamableAnimal pet && !pet.isTame()) { pet.tame(p); tamed = true; }
                else if (t instanceof AbstractHorse horse && !horse.isTamed()) { horse.tameWithName(p); tamed = true; }
                else if (t instanceof Allay allay) { allay.getBrain().setMemory(MemoryModuleType.LIKED_PLAYER, p.getUUID()); tamed = true; }
                charm(c, t, d * 4);
                if (tamed) {
                    level.sendParticles(ParticleTypes.HEART, t.getX(), t.getY() + t.getBbHeight() + .3, t.getZ(), 7, .4, .3, .4, 0);
                    c.say(t.getName().getString() + " is yours.");
                }
            }
            default -> { return false; }
        }
        return true;
    }

    /** Sleep: a mob stops still until hurt (a deep sleep takes three blows); a person turns drowsy. */
    private static void sleep(Cast c, LivingEntity t, int ticks, boolean deep) {
        if (t instanceof Player || CanonMagic.boss(t)) {
            c.give(t, MobEffects.MOVEMENT_SLOWDOWN, ticks / 2, deep ? 3 : 2);
            c.give(t, MobEffects.DIG_SLOWDOWN, ticks / 2, 1);
            c.give(t, MobEffects.BLINDNESS, deep ? 80 : 40, 0);
            return;
        }
        CanonStatus.add(t, deep ? Kind.DEEP_SLEEP : Kind.ASLEEP, ticks, 0, c.p().getUUID(), "", deep ? 3 : 1);
    }

    /** Charm: it won't harm the charmer; an animal of age falls in love. */
    private static void charm(Cast c, LivingEntity t, int ticks) {
        if (t instanceof Player) {
            c.give(t, MobEffects.WEAKNESS, ticks / 3, 1);
            return;
        }
        if (t instanceof Mob mob && CanonMagic.after(mob, c.p())) CanonMagic.forget(mob);
        CanonStatus.add(t, Kind.CHARMED, ticks, 0, c.p().getUUID(), "", 0);
        if (t instanceof Animal animal && animal.getAge() == 0 && animal.canFallInLove()) animal.setInLove(c.p());
    }

    /** Each second of a Suppression Field: no one but the caster near it can cast, and blows are weak. */
    static void suppressionPulse(ServerLevel level, ServerPlayer caster, Entry entry) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(8),
                e -> e != caster && e.isAlive() && (!(e instanceof Player other) || caster.canHarmPlayer(other)))) {
            CanonStatus.add(e, Kind.CLAMPED, 40, 0, caster.getUUID(), "", 0);
            e.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.WEAKNESS, 40, 1));
        }
        BlockPos at = caster.blockPosition();
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            level.sendParticles(CanonVisuals.CLAMP, at.getX() + .5 + Math.cos(a) * 8, at.getY() + .2, at.getZ() + .5 + Math.sin(a) * 8, 1, 0, 0, 0, 0);
        }
    }
}
