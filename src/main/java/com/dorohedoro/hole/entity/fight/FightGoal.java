package com.dorohedoro.hole.entity.fight;

import com.dorohedoro.hole.Dorohedoro;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * A fight as a player fights one, in place of Minecraft's melee goal: close in, throw a combination (each blow wound
 * up, landing when the arm arrives), circle in the guard while the arms recover, and cast when the fighter has magic
 * for the moment. Casters keep their distance and back off when pressed. The blow or the spell lands on the move's
 * impact tick, from the fighter's own tick ({@link #tickFighter}); this goal only decides what to do next.
 */
public class FightGoal<T extends PathfinderMob & Fighter> extends Goal {
    private static final ResourceLocation BLOW = ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "fight_blow");

    protected final T mob;
    private final double speed;
    private int combo, rest, repath, strafeTicks;
    private boolean strafeLeft;

    public FightGoal(T mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity t = mob.getTarget();
        if (t == null || !t.isAlive() || t instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        return mob.fightStyle() != FightStyle.NONE || mob.keepAway() > 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        mob.setAggressive(true);
        combo = 0;
        rest = 6;
        repath = 0;
    }

    @Override
    public void stop() {
        mob.setAggressive(false);
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity t = mob.getTarget();
        if (t == null) return;
        mob.getLookControl().setLookAt(t, 30.0F, 30.0F);
        FightAnim f = mob.fight();
        if (f.busy()) {
            // Feet planted through the blow or the cast.
            mob.getNavigation().stop();
            return;
        }
        if (rest > 0) rest--;
        double dist = mob.distanceTo(t);
        boolean seen = mob.getSensing().hasLineOfSight(t);
        if (rest == 0 && seen) {
            Move cast = mob.magic(t, dist);
            if (cast != null) {
                f.start(cast, t);
                mob.getNavigation().stop();
                rest = 8;
                return;
            }
        }
        double away = mob.keepAway();
        boolean inReach = seen && mob.isWithinMeleeAttackRange(t);
        Move[] moves = mob.fightStyle().combo;
        if (inReach && rest == 0 && moves.length > 0 && (away == 0 || dist < 2.5)) {
            Move m = moves[combo % moves.length];
            combo++;
            f.start(m, t);
            mob.getNavigation().stop();
            whoosh(m);
            // A breath between blows; a real pause after the last of the combination.
            rest = combo % moves.length == 0 ? 18 + mob.getRandom().nextInt(14) : 1;
            return;
        }
        if (away > 0) {
            if (dist < away - 1.5) {
                if (--repath <= 0) {
                    Vec3 to = DefaultRandomPos.getPosAway(mob, 8, 4, t.position());
                    if (to != null) mob.getNavigation().moveTo(to.x, to.y, to.z, speed * 1.1);
                    repath = 10;
                }
            } else if (dist > away + 2 || !seen) {
                chase(t);
            } else {
                circle();
            }
        } else if (inReach) {
            if (mob.circles()) circle();
            else mob.getNavigation().stop();
        } else {
            chase(t);
        }
    }

    private void chase(LivingEntity t) {
        // The last step in: the path counts as done a block short, and a big fighter can stop just outside his reach.
        if (mob.distanceTo(t) < 3.0 && mob.getSensing().hasLineOfSight(t)) {
            mob.getNavigation().stop();
            mob.getMoveControl().setWantedPosition(t.getX(), t.getY(), t.getZ(), speed);
            repath = 0;
            return;
        }
        if (--repath <= 0) {
            mob.getNavigation().moveTo(t, speed);
            repath = 4 + mob.getRandom().nextInt(7);
        }
    }

    /** Side-step around the target in the guard, changing direction now and then. */
    private void circle() {
        mob.getNavigation().stop();
        if (--strafeTicks <= 0) {
            strafeLeft = mob.getRandom().nextBoolean();
            strafeTicks = 15 + mob.getRandom().nextInt(25);
        }
        mob.getMoveControl().strafe(-0.15F, strafeLeft ? 0.45F : -0.45F);
        repath = 0;
    }

    private void whoosh(Move m) {
        mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.HOSTILE,
                0.5F, 0.8F + mob.getRandom().nextFloat() * 0.3F);
    }

    /**
     * Call from the fighter's server tick: lands the move on its impact tick. Blows that come to nothing (the target
     * stepped out of reach) whiff.
     */
    public static <T extends PathfinderMob & Fighter> void tickFighter(T mob) {
        FightAnim f = mob.fight();
        if (f.landsNow()) mob.impact(f.move(), f.target());
    }

    /**
     * A blow lands, through the mob's own {@code doHurtTarget} (so enchantments, weapons and other mods' hooks all
     * apply), its damage and knockback scaled for the move. Returns whether it hit.
     */
    public static boolean strike(PathfinderMob mob, @Nullable LivingEntity target, Move move) {
        if (target == null || !target.isAlive()) return false;
        boolean reach = mob.isWithinMeleeAttackRange(target) || mob.distanceTo(target) < mob.getBbWidth() * 0.5 + target.getBbWidth() * 0.5 + 1.2;
        if (!reach || !mob.getSensing().hasLineOfSight(target)) {
            mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.HOSTILE, 0.5F, 0.9F);
            return false;
        }
        AttributeInstance damage = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        AttributeInstance knock = mob.getAttribute(Attributes.ATTACK_KNOCKBACK);
        if (damage != null) {
            damage.removeModifier(BLOW);
            damage.addTransientModifier(new AttributeModifier(BLOW, move.damage - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (knock != null) {
            knock.removeModifier(BLOW);
            knock.addTransientModifier(new AttributeModifier(BLOW, move.knockback, AttributeModifier.Operation.ADD_VALUE));
        }
        boolean hit;
        try {
            hit = mob.doHurtTarget(target);
        } finally {
            if (damage != null) damage.removeModifier(BLOW);
            if (knock != null) knock.removeModifier(BLOW);
        }
        SoundEvent sound = !hit ? SoundEvents.PLAYER_ATTACK_WEAK : move.damage >= 1.3F ? SoundEvents.PLAYER_ATTACK_KNOCKBACK
                : move.damage >= 1.0F ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_WEAK;
        mob.level().playSound(null, target.getX(), target.getY(), target.getZ(), sound, SoundSource.HOSTILE, 0.8F, 0.9F + mob.getRandom().nextFloat() * 0.2F);
        return hit;
    }
}
