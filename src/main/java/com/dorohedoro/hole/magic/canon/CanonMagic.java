package com.dorohedoro.hole.magic.canon;

import com.dorohedoro.hole.entity.CastEntity;
import com.dorohedoro.hole.magic.SmokeEngine;
import com.dorohedoro.hole.magic.SmokeSkill;
import com.dorohedoro.hole.magic.SmokeVisuals.CastPattern;
import com.dorohedoro.hole.world.BlockProtection;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * The canon magic types added on 2026-12-19 ({@code docs/MAGIC_CANON_COVERAGE.md}), cast through the same engine as
 * the original eight: {@link SmokeEngine} checks smoke, cooldown and target, then hands each technique here.
 *
 * <p>The families are split by what they work on: {@link BodyMagic} (the caster's or a creature's body),
 * {@link MindMagic} (what creatures see, know and want), {@link MatterMagic} (things, blocks and gear) and
 * {@link LifeMagic} (life, death and time). Each technique returns false when it found nothing to work on, so the
 * caster keeps the smoke.
 */
public final class CanonMagic {
    private CanonMagic() {}

    /** One cast: who, what, at whom, and how strong (duration and multiplier come from the engine). */
    record Cast(ServerPlayer p, ServerLevel level, SmokeSkill skill, @Nullable LivingEntity target, LivingEntity ally,
                boolean focused, int rank, int mastery, int duration, double mult) {
        /** True when the caster aimed at another player to help. */
        boolean hasAlly() { return ally != p; }
        boolean hit(LivingEntity e, float base) { return SmokeEngine.impact(p, e, base, mult); }
        void give(LivingEntity e, Holder<MobEffect> effect, int ticks, int amp) { e.addEffect(new MobEffectInstance(effect, ticks, amp)); }
        List<LivingEntity> enemies(double radius) { return SmokeEngine.nearEnemies(p, radius); }
        List<Player> friends(double radius) { return SmokeEngine.nearPlayers(p, radius); }
        void say(String text) { p.displayClientMessage(Component.literal(text), true); }
        /** A miss: the caster is told why, and keeps the smoke. */
        boolean fail(String text) { say(text); return false; }
    }

    public static void register() {
        CanonStatus.register();
        CanonSummons.register();
        LifeMagic.register();
        MatterMagic.register();
        SmokeBoost.register();
    }

    public static boolean apply(ServerPlayer p, SmokeSkill skill, @Nullable LivingEntity target, LivingEntity ally,
                                boolean focused, int rank, int mastery, int duration, double multiplier) {
        if (!(p.level() instanceof ServerLevel level)) return false;
        Cast c = new Cast(p, level, skill, target, ally, focused, rank, mastery, duration, multiplier);
        return switch (skill.magic()) {
            case BUG, METAMORPHOSIS, STRENGTH, ELONGATION, FLIGHT, CARPET, REDUCTION, ENLARGEMENT, HEAVY_BALL, SPEED,
                 GRAVITY -> BodyMagic.apply(c);
            case FACE_TRANSFORMATION, POWER_CONTROL, INVISIBILITY, TRANQUILIZER, ERASURE, CLONE, TELEPATHY,
                 PRECOGNITION, BEAUTY -> MindMagic.apply(c);
            case DISSOLVING, MEAT_PIE, EXPLOSIVE, ROT, INSIDE_OUT, LIQUID, TRANSFORMATION, RESTORATION, SABOTAGE,
                 TELEPORTATION, DISPELLING, ABSORPTION -> MatterMagic.apply(c);
            case LIVING_DOLL, REVIVAL, REVITALIZATION, SURGERY_TIME, EXORCISM, TIME -> LifeMagic.apply(c);
            default -> false;
        };
    }

    /** Techniques that need a creature under the crosshair before any smoke is spent. */
    public static boolean needsTarget(SmokeSkill skill) {
        return switch (skill) {
            case INSECT_GRAFT, SWARM, BORROWED_SHAPE, PERFECT_COPY, RESHAPE_FACE, COOKED_DOLL, DOLL_BANQUET,
                 SUPERHUMAN_THROW, SMOKE_CLAMP, DISSOLVE_ARMOR, CORROSION, AGE_SHIFT, PIE_TOUCH, PIE_SHOT,
                 SLEEPING_DRAFT, DEEP_SLEEP, ELIMINATION, ROTTING_GRIP, HEAVY_BALL_THROW, REDUCE, TURN_OUT_POCKETS,
                 EVERT, FULL_EVERSION, LIFT, GRAVITY_SLAM, WATER_LASH, CRITTER, LASTING_CHANGE, WHISPER, COMMAND,
                 EXORCISE, AFTERIMAGE, DRAIN_LIFE, DRAIN_SMOKE, JAM, WEAR_DOWN, CHARM, ENTHRALL -> true;
            default -> false;
        };
    }

    /** Techniques worked by touch, which only reach a creature within arm's length. */
    public static boolean requiresMelee(SmokeSkill skill) {
        return switch (skill) {
            case PIE_TOUCH, ROTTING_GRIP, SUPERHUMAN_THROW, TURN_OUT_POCKETS -> true;
            default -> false;
        };
    }

    /** Whose smoke lands on the target (the rest land on the caster, or on the aided ally). */
    public static boolean isHostile(SmokeSkill skill) {
        if (skill.magic().original()) return false;
        return needsTarget(skill) || switch (skill) {
            case STRETCH_GRAB, FLASH_STEP, HIDE_ANOTHER, UNBINDING_RITE -> true;
            default -> false;
        };
    }

    /** Techniques that help the player under the crosshair, or the caster when there is none. */
    public static boolean isAid(SmokeSkill skill) {
        return switch (skill) {
            case STRENGTHENING, LONG_LIFE, HOLD_STILL, ENLARGE_ALLY -> true;
            default -> false;
        };
    }

    /** The cast's silhouette, as for the original 64 techniques. */
    public static CastPattern pattern(SmokeSkill skill) {
        return switch (skill) {
            case PIE_TOUCH, ROTTING_GRIP, SUPERHUMAN_THROW, TURN_OUT_POCKETS, STRETCH_GRAB, QUICK_SUTURE, MEND_ITEM,
                 COMPOST, JAM -> CastPattern.TOUCH;
            case STRANGERS_FACE, SUPPRESSION_FIELD, RAISE_THE_FALLEN, DEATHLESS_WATCH, RIPEN, DISPEL_FIELD,
                 OPERATING_THEATER, BAKE, CALMING_HAZE, ERASE_SHOT, CRUSHING_WEIGHT, WEIGHTLESS, EVAPORATE,
                 MASS_PRANK, HEAR_INTENT, BANISHING_CIRCLE, EXORCISM_RITE, CAPTIVATE, ROT_AWAY, FAR_SIGHT,
                 DEFUSE -> CastPattern.AREA;
            case SEEKER_DOLL, BROKEN_CLONE, CLONE_CROWD, SMOKE_CARPET, CARPET_RIDE, TAXI, PART_THE_WATERS,
                 GIANT_GROWTH, RESTORE_RUIN, RECALL_MARK, WHITE_BREATH, UNBINDING_RITE -> CastPattern.CONSTRUCT;
            case SMOKE_CHARGE, DELAYED_CHARGE, VOLLEY, DISSOLVE_GROUND -> CastPattern.RUPTURE;
            case COUNTER_SMOKE, MAGIC_SPONGE, DEMATERIALIZE, HOLD_STILL, ANCHOR, FORESIGHT, DANGER_SENSE,
                 READ_THE_FUTURE -> CastPattern.SHELL;
            default -> needsTarget(skill) || skill == SmokeSkill.STRETCH_LASH || skill == SmokeSkill.HIDE_ANOTHER
                    ? CastPattern.BOLT : CastPattern.BODY;
        };
    }

    // ---- Shared rules ------------------------------------------------------------------------------------------------

    static boolean boss(LivingEntity e) { return e.getType().is(Tags.EntityTypes.BOSSES); }

    /** The story's own cast is never turned into pie, critters or nothing. */
    static boolean story(LivingEntity e) { return e instanceof CastEntity; }

    /**
     * Creatures a transforming technique (pie, critter, erasure) won't take: bosses, the cast, players, villagers,
     * anyone's pet and anything with a name.
     */
    static boolean keptWhole(LivingEntity e) {
        return boss(e) || story(e) || e instanceof Player || e instanceof AbstractVillager || e.hasCustomName()
                || (e instanceof OwnableEntity owned && owned.getOwnerUUID() != null);
    }

    /** A mob drops whoever it was after, and its grudge. */
    static void forget(Mob mob) {
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        mob.getBrain().eraseMemory(MemoryModuleType.ANGRY_AT);
        mob.getNavigation().stop();
        if (mob instanceof NeutralMob neutral) neutral.stopBeingAngry();
    }

    /** Every mob within {@code radius} that is after {@code who} forgets it. Returns how many. */
    static int forgetAround(ServerLevel level, LivingEntity who, double radius) {
        int n = 0;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(radius), m -> after(m, who))) {
            forget(mob);
            n++;
        }
        return n;
    }

    static boolean after(Mob mob, LivingEntity who) {
        return mob.getTarget() == who || mob.getLastHurtByMob() == who
                || mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, net.minecraft.world.entity.ai.memory.MemoryStatus.REGISTERED)
                        && mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == who;
    }

    /** Point a mob at a new target, brain and all. */
    static void aim(Mob mob, LivingEntity at) {
        mob.setTarget(at);
        if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, net.minecraft.world.entity.ai.memory.MemoryStatus.REGISTERED))
            mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, at);
        if (mob instanceof NeutralMob neutral) {
            neutral.setPersistentAngerTarget(at.getUUID());
            neutral.startPersistentAngerTimer();
        }
    }

    /** Wears down every piece of armor {@code e} has on. */
    static void wearArmor(LivingEntity e, int amount) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack armor = e.getItemBySlot(slot);
            if (!armor.isEmpty() && armor.isDamageableItem()) armor.hurtAndBreak(amount, e, slot);
        }
    }

    /** The world asks, as for a block placed by hand: claims, spawn protection, adventure mode. */
    static boolean mayChange(ServerPlayer p, ServerLevel level, BlockPos pos) {
        return level.hasChunkAt(pos) && BlockProtection.mayPlace(p, level, pos);
    }

    /** A place a body fits: two clear blocks, not in lava. */
    static boolean fits(ServerLevel level, BlockPos feet) {
        BlockState at = level.getBlockState(feet), above = level.getBlockState(feet.above());
        return at.getCollisionShape(level, feet).isEmpty() && above.getCollisionShape(level, feet.above()).isEmpty()
                && !at.getFluidState().is(net.minecraft.tags.FluidTags.LAVA) && level.getWorldBorder().isWithinBounds(feet);
    }

    /** The nearest place a body fits, within three blocks up or down of {@code near}, standing on something. */
    @Nullable
    static Vec3 standAt(ServerLevel level, BlockPos near) {
        for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3}) {
            BlockPos feet = near.above(dy);
            if (fits(level, feet) && !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty())
                return Vec3.atBottomCenterOf(feet);
        }
        return null;
    }

    /** Players and pets within {@code radius} of the caster who come along when the caster is moved by magic. */
    static List<LivingEntity> holdingOn(ServerPlayer p, double radius) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(p.blockPosition()).inflate(radius),
                e -> e != p && e.isAlive() && (e instanceof Player
                        || (e instanceof OwnableEntity owned && p.getUUID().equals(owned.getOwnerUUID()))));
    }

    /**
     * En's smoke [CANON]: what a Mushroom sorcerer's spores kill becomes mushrooms. The cast's own death listener in
     * {@code CastMagic} reads this mark; a player's spores set it too.
     */
    public static void markSpores(ServerPlayer p, @Nullable LivingEntity target, SmokeSkill skill) {
        long until = p.level().getGameTime() + 200;
        if (target != null) target.getPersistentData().putLong("dorohedoro:en_spores", until);
        double radius = switch (skill) {
            case SPORE_CLOUD -> 5;
            case FUNGAL_BLOOM -> 6;
            case SPORE_DOMINION -> 8;
            default -> 0;
        };
        if (radius > 0) for (LivingEntity e : SmokeEngine.nearEnemies(p, radius)) e.getPersistentData().putLong("dorohedoro:en_spores", until);
    }
}
