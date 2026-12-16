package com.dorohedoro.hole.entity;

import com.dorohedoro.hole.entity.CastEntity.Kind;
import com.dorohedoro.hole.entity.CastEntity.Who;
import com.dorohedoro.hole.entity.fight.Move;
import com.dorohedoro.hole.magic.OtherMagicMechanics;
import com.dorohedoro.hole.magic.SmokeSkill;
import com.dorohedoro.hole.magic.SmokeVisuals;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The cast's magic, as each uses it in the series. Every spell is a cast ({@link Move#CAST_HAND} from the fingertips,
 * {@link Move#CAST_MOUTH} breathed out, {@link Move#CAST_BOTH} both hands): smoke gathers through the wind-up and leaves
 * on the impact tick, drawn with the same smoke as the player's spells ({@link SmokeVisuals}).
 * <ul>
 *   <li><b>En</b> [CANON]: mushroom smoke from the mouth at range; whatever it kills turns into mushrooms. Touch him and
 *       he answers with a cloud of it all round.</li>
 *   <li><b>Shin</b> [CANON]: his palm, in the combination: the smoke cuts where it touches, and the cut stay alive.
 *       His smoke stops arrows and bullets.</li>
 *   <li><b>Noi</b> [CANON]: heals the family with smoke from her mouth; her own wounds close without any.</li>
 *   <li><b>Ebisu</b> [CANON]: reptile smoke; whoever it turns goes berserk and attacks whatever is near.</li>
 *   <li><b>Fujita</b> [CANON]: destruction smoke in weak little shots from his finger.</li>
 *   <li><b>Turkey</b> [CANON]: cooks a living doll of her target, which hunts the real one and cannot be called off.</li>
 *   <li><b>Kikurage</b> [CANON]: white smoke that raises the family's dead; its collar fires razor blades when it is
 *       frightened.</li>
 *   <li><b>Haru</b> [CANON]: aging and age-reverting magic: the young grow up, the grown grow young, people grow old.</li>
 *   <li><b>Duston</b> [CANON: transformation, top level]: turns a creature into another.</li>
 *   <li><b>GuraGura</b> [CANON: gravity]: lifts the target and throws it down.</li>
 *   <li><b>Moroku</b> [CANON: speed of light]: is behind you before you see him go; his blows come twice as fast.</li>
 *   <li><b>Beelzebub</b> [INTERPRETATION: the mask maker, "master of any art"]: a mask of smoke over the eyes.</li>
 *   <li><b>Hell's lesser Devils</b> [INTERPRETATION: a Devil can use any magic]: a shot of destruction smoke.</li>
 * </ul>
 */
public final class CastMagic {
    private CastMagic() {}

    private static final String SPORES = "dorohedoro:en_spores";

    public static void register() {
        NeoForge.EVENT_BUS.addListener(CastMagic::died);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Choosing a cast
    // ---------------------------------------------------------------------------------------------------------------

    /** The cast {@code c} begins now against {@code target}, or null. Called by the fight when they are free to act. */
    @Nullable
    static Move pick(CastEntity c, LivingEntity target, double dist) {
        if (c.castCooldown > 0) return null;
        return switch (c.who) {
            case EN -> dist <= 14 ? Move.CAST_MOUTH : null;
            case FUJITA -> dist <= 16 ? Move.CAST_HAND : null;
            case EBISU, HARU, DUSTON, BEELZEBUB -> dist <= 10 ? Move.CAST_HAND : null;
            case TURKEY -> dist <= 14 && !TurkeyDollEntity.hunting(target) ? Move.CAST_HAND : null;
            case GURAGURA -> dist <= 12 ? Move.CAST_BOTH : null;
            case DEVIL -> dist >= 4 && dist <= 14 ? Move.CAST_HAND : null;
            default -> null;
        };
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Casting
    // ---------------------------------------------------------------------------------------------------------------

    /** Where the smoke leaves: the mouth, or the fingertips of the main hand. */
    static Vec3 source(CastEntity c, Move move) {
        double scale = c.getBbHeight() / 1.8;
        Vec3 look = c.getLookAngle();
        if (move == Move.CAST_MOUTH) return c.getEyePosition().add(look.scale(0.3 * scale)).add(0, -0.2 * scale, 0);
        Vec3 forward = new Vec3(look.x, 0, look.z).normalize();
        Vec3 right = forward.cross(new Vec3(0, 1, 0)).normalize();
        if (move == Move.CAST_BOTH) return c.getEyePosition().add(0, 0.35 * scale, 0).add(forward.scale(0.2 * scale));
        return c.getEyePosition().add(0, -0.3 * scale, 0).add(look.scale(0.75 * scale)).add(right.scale(0.3 * scale));
    }

    /** Through the wind-up: smoke gathers where it will leave. */
    static void windUp(CastEntity c, Move move) {
        if (!(c.level() instanceof ServerLevel sl) || c.tickCount % 2 != 0 || move == Move.FLICK || move == Move.BLADES) return;
        SmokeVisuals.gather(sl, source(c, move), c.who == Who.KIKURAGE);
    }

    /** The cast leaves on its impact tick. */
    static void release(CastEntity c, Move move, @Nullable LivingEntity target) {
        if (!(c.level() instanceof ServerLevel sl)) return;
        switch (c.who) {
            case CHIDARUMA -> c.flick(target);
            case KIKURAGE -> {
                if (move == Move.BLADES) blades(sl, c);
                else if (target != null) kikurageMends(sl, c, target);
            }
            case NOI -> {
                if (target != null) noiHeals(sl, c, target);
            }
            default -> {
                if (target == null || !target.isAlive()) return;
                switch (c.who) {
                    case EN -> en(sl, c, target);
                    case FUJITA -> fujita(sl, c, target);
                    case EBISU -> ebisu(sl, c, target);
                    case TURKEY -> turkey(sl, c, target);
                    case HARU -> haru(sl, c, target);
                    case DUSTON -> duston(sl, c, target);
                    case GURAGURA -> guraGura(sl, c, target);
                    case BEELZEBUB -> beelzebub(sl, c, target);
                    case DEVIL -> devil(sl, c, target);
                    default -> { }
                }
            }
        }
    }

    private static void visual(ServerLevel sl, CastEntity c, SmokeSkill skill, Move move, @Nullable LivingEntity hostile, @Nullable LivingEntity ally) {
        try {
            SmokeVisuals.cast(sl, c, skill, hostile, ally, false, 0, source(c, move));
        } catch (RuntimeException e) {
            com.dorohedoro.hole.Dorohedoro.LOGGER.error("Smoke visuals failed for {}'s cast", c.who.display, e);
        }
    }

    private static void hurt(CastEntity c, LivingEntity target, float amount) {
        target.hurt(c.damageSources().indirectMagic(c, c), amount);
    }

    private static void say(LivingEntity target, String text) {
        if (target instanceof Player p) p.displayClientMessage(Component.literal(text), true);
    }

    /** Whom a caster's area magic spares: the family, its goons and pets, and other Devils for a Devil. */
    static boolean friend(CastEntity c, Entity e) {
        if (e == c) return true;
        if (c.who.kind != Kind.DEVIL) return e instanceof EnGoonEntity || e instanceof CastEntity o && o.who.kind != Kind.DEVIL;
        return e instanceof CastEntity o && o.who.kind == Kind.DEVIL;
    }

    // En --------------------------------------------------------------------------------------------------------------

    private static void en(ServerLevel sl, CastEntity c, LivingEntity target) {
        if (c.berserk > 0) {
            // [CANON: he goes berserk when touched] A cloud of it, all round him.
            visual(sl, c, SmokeSkill.SPORE_CLOUD, Move.CAST_MOUTH, null, null);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, c.getBoundingBox().inflate(5), e -> e.isAlive() && !friend(c, e))) spores(sl, c, e, 5F);
            c.berserk = 0;
            c.castCooldown = 120;
            return;
        }
        visual(sl, c, SmokeSkill.SPORE_PUFF, Move.CAST_MOUTH, target, null);
        spores(sl, c, target, 6F);
        say(target, "Mushrooms push up through your skin.");
        c.castCooldown = 70 + c.getRandom().nextInt(30);
    }

    private static void spores(ServerLevel sl, CastEntity c, LivingEntity t, float damage) {
        t.getPersistentData().putLong(SPORES, sl.getGameTime() + 200);
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
        if (t instanceof Player) t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
        hurt(c, t, damage);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RED_MUSHROOM_BLOCK.defaultBlockState()), t.getX(), t.getY() + t.getBbHeight() * 0.6, t.getZ(),
                24, 0.3, 0.4, 0.3, 0.1);
    }

    /** [CANON] What En's smoke kills turns into mushrooms. */
    private static void died(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel sl) || !dead.getPersistentData().contains(SPORES)) return;
        if (dead.getPersistentData().getLong(SPORES) < sl.getGameTime()) return;
        Vec3 at = dead.position();
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RED_MUSHROOM_BLOCK.defaultBlockState()), at.x, at.y + 0.6, at.z, 60, 0.4, 0.6, 0.4, 0.15);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUSHROOM_STEM.defaultBlockState()), at.x, at.y + 0.6, at.z, 30, 0.4, 0.6, 0.4, 0.15);
        sl.playSound(null, at.x, at.y, at.z, SoundEvents.FUNGUS_PLACE, SoundSource.HOSTILE, 1.0F, 0.7F);
        if (!(dead instanceof Player)) {
            int n = 2 + sl.random.nextInt(3);
            for (int i = 0; i < n; i++) dead.spawnAtLocation(new ItemStack(sl.random.nextBoolean() ? Items.RED_MUSHROOM : Items.BROWN_MUSHROOM));
            BlockPos foot = dead.blockPosition();
            BlockState shroom = (sl.random.nextBoolean() ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM).defaultBlockState();
            if (sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) && sl.isEmptyBlock(foot)
                    && sl.getBlockState(foot.below()).isFaceSturdy(sl, foot.below(), net.minecraft.core.Direction.UP)) sl.setBlock(foot, shroom, 3);
        }
    }

    // Shin ------------------------------------------------------------------------------------------------------------

    /** His palm lands: the smoke cuts. Players lose a limb, now and then; it does not kill them [CANON]. */
    static void shinCuts(ServerLevel sl, CastEntity c, LivingEntity t) {
        visual(sl, c, SmokeSkill.SEVERING_TOUCH, Move.CAST_HAND, t, null);
        if (t instanceof ServerPlayer sp && c.getRandom().nextFloat() < 0.35F) {
            int[] limbs = {OtherMagicMechanics.LEFT_ARM, OtherMagicMechanics.RIGHT_ARM, OtherMagicMechanics.LEFT_LEG, OtherMagicMechanics.RIGHT_LEG};
            int limb = limbs[c.getRandom().nextInt(limbs.length)];
            if ((OtherMagicMechanics.missingLimbs(sp) & limb) == 0) {
                OtherMagicMechanics.removeLimb(sp, limb);
                say(t, "Shin's smoke goes clean through. You're still alive. He meant that.");
            }
        } else if (!(t instanceof Player)) {
            hurt(c, t, c.who.attack * 0.6F);
        }
    }

    /** [CANON] Shin's smoke halts bullets in the air and shatters them. */
    static void stopsShot(ServerLevel sl, CastEntity c, Vec3 at) {
        SmokeVisuals.puff(sl, at, 8);
        sl.playSound(null, at.x, at.y, at.z, SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.8F, 1.3F);
    }

    // Noi and Kikurage ------------------------------------------------------------------------------------------------

    /** An ally of the family's who could use mending, near enough to reach. */
    @Nullable
    static LivingEntity woundedAlly(CastEntity c, double range, float below) {
        List<LivingEntity> hurt = c.level().getEntitiesOfClass(LivingEntity.class, c.getBoundingBox().inflate(range),
                e -> e != c && e.isAlive() && e.getHealth() < e.getMaxHealth() * below && (e instanceof EnGoonEntity
                        || e instanceof CastEntity o && o.who.kind == Kind.FAMILY));
        LivingEntity worst = null;
        for (LivingEntity e : hurt) if (worst == null || e.getHealth() / e.getMaxHealth() < worst.getHealth() / worst.getMaxHealth()) worst = e;
        return worst;
    }

    private static void noiHeals(ServerLevel sl, CastEntity c, LivingEntity ally) {
        visual(sl, c, SmokeSkill.MEND_ALLY, Move.CAST_MOUTH, null, ally);
        ally.heal(10);
        sl.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getEyeY() + 0.3, ally.getZ(), 3, 0.3, 0.2, 0.3, 0);
        c.healCooldown = 100;
    }

    private static void kikurageMends(ServerLevel sl, CastEntity c, LivingEntity ally) {
        SmokeVisuals.whiteBreath(sl, source(c, Move.CAST_MOUTH), ally.position().add(0, ally.getBbHeight() * 0.6, 0));
        ally.heal(6);
        c.healCooldown = 80;
    }

    /** [CANON] The collar fires its razor blades, once, at whatever frightened it. */
    private static void blades(ServerLevel sl, CastEntity c) {
        sl.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.HOSTILE, 1.0F, 1.4F);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI * 2 / 12;
            sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.IRON_NUGGET)), c.getX(), c.getY() + 0.4, c.getZ(), 0,
                    Math.cos(a), 0.1, Math.sin(a), 0.6);
        }
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, c.getBoundingBox().inflate(4), e -> e.isAlive() && !friend(c, e)))
            e.hurt(c.damageSources().mobAttack(c), 5F);
    }

    // The rest of the family ------------------------------------------------------------------------------------------

    /** [CANON] Weak little shots, barely concussive. */
    private static void fujita(ServerLevel sl, CastEntity c, LivingEntity t) {
        visual(sl, c, SmokeSkill.SMOKE_SHOT, Move.CAST_HAND, t, null);
        hurt(c, t, 2F);
        Vec3 push = t.position().subtract(c.position()).multiply(1, 0, 1).normalize().scale(0.25);
        t.push(push.x, 0.05, push.z);
        c.castCooldown = 25 + c.getRandom().nextInt(15);
    }

    /** [CANON] The reptile smoke: the turned go berserk, and lose their minds to it. */
    private static void ebisu(ServerLevel sl, CastEntity c, LivingEntity t) {
        visual(sl, c, SmokeSkill.TAIL_LASH, Move.CAST_HAND, t, null);
        c.castCooldown = 400;
        if (t instanceof Player) {
            t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0));
            t.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 1));
            say(t, "Scales prickle up your arms. For a moment you forget whose arms they are.");
            return;
        }
        if (!(t instanceof Mob mob) || t instanceof CastEntity) return;
        mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 0));
        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 0));
        LivingEntity prey = null;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(10),
                e -> e != mob && e != c && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator()))))
            if (prey == null || e.distanceToSqr(mob) < prey.distanceToSqr(mob)) prey = e;
        if (prey != null) mob.setTarget(prey);
    }

    /** [CANON] A doll of the target, cooked to order. */
    private static void turkey(ServerLevel sl, CastEntity c, LivingEntity t) {
        SmokeVisuals.puff(sl, source(c, Move.CAST_HAND), 6);
        TurkeyDollEntity.cook(sl, c, t);
        say(t, "Turkey holds up something warm and greasy. It has your face.");
        c.castCooldown = 600;
    }

    // Devils ----------------------------------------------------------------------------------------------------------

    /** [CANON] Aging and age-reverting. */
    private static void haru(ServerLevel sl, CastEntity c, LivingEntity t) {
        visual(sl, c, SmokeSkill.DILATED_MOMENT, Move.CAST_HAND, t, null);
        c.castCooldown = 200;
        if (t instanceof AgeableMob young) {
            young.setAge(young.isBaby() ? 0 : -24000);
            return;
        }
        if (t instanceof Zombie z) {
            z.setBaby(!z.isBaby());
            return;
        }
        t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 1));
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 1));
        t.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 400, 1));
        if (!(t instanceof Player)) hurt(c, t, 4F);
        say(t, "Your joints ache. You feel decades older.");
    }

    private static final List<EntityType<? extends Mob>> CRITTERS = List.of(EntityType.CHICKEN, EntityType.RABBIT, EntityType.PIG, EntityType.FROG, EntityType.SHEEP);

    /** [CANON: transformation, top level] Into something else entirely. */
    private static void duston(ServerLevel sl, CastEntity c, LivingEntity t) {
        visual(sl, c, SmokeSkill.CURSE_MARK, Move.CAST_HAND, t, null);
        c.castCooldown = 300;
        // Named creatures (pets, the cast, the bosses) are spared: it is a prank, not a cruelty.
        if (t instanceof Mob mob && !(t instanceof CastEntity) && !(t instanceof EnderDragon) && !(t instanceof WitherBoss) && !mob.hasCustomName()) {
            EntityType<? extends Mob> into = CRITTERS.get(c.getRandom().nextInt(CRITTERS.size()));
            sl.sendParticles(ParticleTypes.POOF, t.getX(), t.getY() + t.getBbHeight() * 0.5, t.getZ(), 20, 0.3, 0.4, 0.3, 0.05);
            Mob made = mob.convertTo(into, false);
            if (made != null) made.setTarget(null);
            return;
        }
        t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
        t.addEffect(new MobEffectInstance(MobEffects.HUNGER, 300, 2));
        say(t, "Your body twists into something else for a moment, nyaa.");
    }

    /** [CANON: gravity] Up, and then down very hard. */
    private static void guraGura(ServerLevel sl, CastEntity c, LivingEntity t) {
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, t.getX(), t.getY() + 0.2, t.getZ(), 30, 0.4, 0.1, 0.4, 0.05);
        SmokeVisuals.puff(sl, t.position(), 6);
        t.setDeltaMovement(t.getDeltaMovement().multiply(0.2, 0, 0.2).add(0, 1.25, 0));
        t.hurtMarked = true;
        c.slamTarget = t;
        c.slamTicks = 12;
        c.castCooldown = 220;
        say(t, "Gravity lets go of you.");
    }

    /** The slam, a moment after the lift. */
    static void slam(ServerLevel sl, CastEntity c, LivingEntity t) {
        if (!t.isAlive() || t.distanceToSqr(c) > 32 * 32) return;
        visual(sl, c, SmokeSkill.CONCUSSIVE_WAVE, Move.CAST_BOTH, t, null);
        t.setDeltaMovement(0, -3.2, 0);
        t.hurtMarked = true;
        say(t, "...and remembers you all at once.");
    }

    private static void beelzebub(ServerLevel sl, CastEntity c, LivingEntity t) {
        visual(sl, c, SmokeSkill.CURSE_MARK, Move.CAST_HAND, t, null);
        t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120, 0));
        if (t instanceof Player) t.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0));
        else t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1));
        say(t, "Smoke folds over your face like a mask, and stitches itself shut.");
        c.castCooldown = 300;
    }

    private static void devil(ServerLevel sl, CastEntity c, LivingEntity t) {
        visual(sl, c, SmokeSkill.SMOKE_SHOT, Move.CAST_HAND, t, null);
        hurt(c, t, 5F);
        Vec3 push = t.position().subtract(c.position()).multiply(1, 0, 1).normalize().scale(0.8);
        t.push(push.x, 0.2, push.z);
        t.hurtMarked = true;
        c.castCooldown = 120 + c.getRandom().nextInt(60);
    }
}
