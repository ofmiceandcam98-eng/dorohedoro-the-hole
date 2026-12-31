package com.dorohedoro.hole.devil;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * The giant bat of the Devil Exam [CANON: giant, violent bats that candidates keep, feed with church fruit, and carry up
 * and down Devil Churches]. It hangs from a beam in the roost. Hungry, it goes for whoever comes near, Devils excepted.
 * Fed, it is quiet for a few minutes, and a candidate in the training suit can take it on their back.
 *
 * <p>While it is carried it rides the player like any passenger, so it moves with them exactly; {@link DevilExam} keeps
 * the state of the climb with the player, not here.
 */
public final class GiantBatEntity extends PathfinderMob implements FlyingAnimal {
    static final float TALL = 1.6F;
    /** How near a hungry bat lets a stranger come. */
    private static final double TEMPER = 8;
    private static final int DROP_AFTER_SNEAKING = 30;

    private static final EntityDataAccessor<Byte> POSE = SynchedEntityData.defineId(GiantBatEntity.class, EntityDataSerializers.BYTE);
    private static final byte FLYING = 0, HANGING = 1, ASLEEP = 2;

    /** Ticks of quiet left from the last fruit, and ticks of sleep left after a climb. */
    private int calm, sleep;
    /** How long it has gone hungry on someone's back; how long that someone has been sneaking. */
    private int hungry, sneaking;
    /** The beam it hangs from; null for one that has no home (a spawn egg's). */
    @Nullable private BlockPos perch;
    private int lost;

    public GiantBatEntity(EntityType<? extends GiantBatEntity> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
        setPathfindingMalus(PathType.WATER, -1);
        setPathfindingMalus(PathType.LAVA, -1);
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.ATTACK_KNOCKBACK, 0.5)
                .add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FLYING_SPEED, 0.16).add(Attributes.FOLLOW_RANGE, 24)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POSE, FLYING);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(false);
        return nav;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(2, new HomeGoal());
        goalSelector.addGoal(3, new WaterAvoidingRandomFlyingGoal(this, 0.8) {
            @Override public boolean canUse() { return !resting() && perch == null && super.canUse(); }
        });
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8) {
            @Override public boolean canUse() { return !resting() && super.canUse(); }
        });
        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override public boolean canUse() { return !isPassenger() && super.canUse(); }
        });
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, GiantBatEntity::smellsLikePrey) {
            @Override public boolean canUse() { return calm == 0 && sleep == 0 && super.canUse(); }
            @Override protected double getFollowDistance() { return resting() ? TEMPER : super.getFollowDistance(); }
        });
    }

    /** Devils are left alone; so is everyone the game does not let a mob hurt. */
    private static boolean smellsLikePrey(LivingEntity e) {
        return !(e instanceof ServerPlayer p) || !DevilExam.of(p).devilNow();
    }

    // ------------------------------------------------------------ state

    public boolean hanging() {
        return entityData.get(POSE) != FLYING && !isPassenger();
    }

    public boolean asleep() {
        return entityData.get(POSE) == ASLEEP && !isPassenger();
    }

    private boolean resting() {
        return entityData.get(POSE) != FLYING;
    }

    public boolean calm() {
        return calm > 0;
    }

    @Nullable
    public BlockPos perch() {
        return perch;
    }

    @Override
    public boolean isFlying() {
        return !resting() && !isPassenger();
    }

    /** The bat on this player's back, if there is one. */
    @Nullable
    public static GiantBatEntity carriedBy(Entity carrier) {
        for (Entity e : carrier.getPassengers()) if (e instanceof GiantBatEntity bat) return bat;
        return null;
    }

    /** A new bat hanging from this beam. */
    @Nullable
    static GiantBatEntity hangFrom(ServerLevel level, BlockPos beam) {
        GiantBatEntity bat = DevilContent.GIANT_BAT.get().create(level);
        if (bat == null) return null;
        bat.home(beam);
        bat.finalizeSpawn(level, level.getCurrentDifficultyAt(beam), MobSpawnType.STRUCTURE, null);
        level.addFreshEntity(bat);
        return bat;
    }

    /** Gives it a beam and hangs it there. */
    public void home(BlockPos beam) {
        perch = beam.immutable();
        hang();
    }

    private void hang() {
        if (perch == null) return;
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        setTarget(null);
        Vec3 at = hook();
        moveTo(at.x, at.y, at.z, (perch.getX() * 73 + perch.getZ() * 37) % 360, 0);
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
        entityData.set(POSE, sleep > 0 ? ASLEEP : HANGING);
        lost = 0;
    }

    /** Where its feet-end is when it hangs from its beam. */
    private Vec3 hook() {
        return new Vec3(perch.getX() + 0.5, perch.getY() - TALL, perch.getZ() + 0.5);
    }

    private boolean beamGone() {
        return perch == null || level().isLoaded(perch) && level().getBlockState(perch).isAir();
    }

    // ------------------------------------------------------------ keeping it

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean fruit = held.is(DevilContent.CHURCH_FRUIT.get());
        if (!fruit && (!held.isEmpty() || hand != InteractionHand.MAIN_HAND)) return super.mobInteract(player, hand);
        if (player instanceof ServerPlayer keeper) {
            if (fruit) {
                if (asleep()) DevilExam.note(keeper, "bat.asleep");
                else {
                    feed(keeper);
                    held.consume(1, player);
                }
            } else {
                DevilExam.lift(keeper, this);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** One Church Fruit: it settles, whatever it was doing. */
    void feed(ServerPlayer keeper) {
        calm = DevilRules.BAT_CALM;
        hungry = 0;
        setTarget(null);
        setLastHurtByMob(null);
        setAggressive(false);
        getNavigation().stop();
        heal(6);
        level().playSound(null, this, SoundEvents.GENERIC_EAT, getSoundSource(), 1.0F, 0.7F);
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.HEART, getX(), getY() + TALL, getZ(), 3, 0.4, 0.3, 0.4, 0);
        DevilExam.batFed(keeper, this);
    }

    int sleepLeft() {
        return sleep;
    }

    void calmFor(int ticks) {
        calm = ticks;
    }

    /** Onto the player's back. */
    boolean climbOn(ServerPlayer carrier) {
        entityData.set(POSE, FLYING);
        getNavigation().stop();
        hungry = sneaking = 0;
        if (!startRiding(carrier, true)) return false;
        tellCarrier(carrier);
        return true;
    }

    /** Off it again. Asleep if it has earned it, and back on a beam of {@code site} if it is home. */
    void climbOff(@Nullable ExamSite site, boolean earnedSleep) {
        Entity carrier = getVehicle();
        stopRiding();
        if (carrier instanceof ServerPlayer p) tellCarrier(p);
        if (earnedSleep) sleep = DevilRules.BAT_SLEEP;
        if (site == null) return;
        if (perch == null || !site.perches().contains(perch)) {
            List<GiantBatEntity> others = level().getEntitiesOfClass(GiantBatEntity.class, site.box(), b -> b != this);
            perch = site.perches().stream().filter(b -> others.stream().noneMatch(o -> b.equals(o.perch))).findFirst().orElse(site.perches().getFirst());
        }
        if (earnedSleep) hang();
    }

    /** The server tells everyone but the vehicle itself about passengers, so the carrier needs telling. */
    private static void tellCarrier(ServerPlayer carrier) {
        if (carrier.connection != null) carrier.connection.send(new ClientboundSetPassengersPacket(carrier));
    }

    // ------------------------------------------------------------ ticking

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (calm > 0) calm--;
        if (sleep > 0 && --sleep == 0 && resting()) entityData.set(POSE, HANGING);
        if (getVehicle() instanceof ServerPlayer carrier) carried(carrier);
        else if (isPassenger()) stopRiding();
    }

    private void carried(ServerPlayer carrier) {
        if (calm == 0) {
            hungry++;
            if (hungry % DevilRules.BAT_BITE_EVERY == 1) {
                carrier.hurt(damageSources().mobAttack(this), DevilRules.BAT_BITE);
                playSound(SoundEvents.PHANTOM_BITE, 0.8F, 0.8F);
                if (hungry == 1) DevilExam.note(carrier, "bat.hungry");
            }
            if (hungry >= DevilRules.BAT_BREAKS_LOOSE) {
                climbOff(null, false);
                DevilExam.lostBat(carrier, "bat.broke_loose");
                if (canAttack(carrier)) setTarget(carrier);
                return;
            }
        }
        sneaking = carrier.isShiftKeyDown() ? sneaking + 1 : 0;
        if (sneaking >= DROP_AFTER_SNEAKING) {
            climbOff(null, false);
            DevilExam.lostBat(carrier, "bat.let_go");
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!resting()) return;
        if (getTarget() != null || beamGone()) {
            sleep = 0;
            entityData.set(POSE, FLYING);
            if (getTarget() != null) playSound(SoundEvents.PHANTOM_SWOOP, 1.0F, 0.7F);
            return;
        }
        // Hold still, whatever pushed it.
        setDeltaMovement(Vec3.ZERO);
        Vec3 at = hook();
        if (position().distanceToSqr(at) > 0.0001) setPos(at.x, at.y, at.z);
    }

    @Override
    public void rideTick() {
        super.rideTick();
        if (!(getVehicle() instanceof LivingEntity carrier)) return;
        // Flat against the back, facing the way the carrier faces.
        float yaw = carrier.yBodyRot, rad = yaw * DEG;
        double s = carrier.getScale();
        setPos(carrier.getX() + Math.sin(rad) * 0.42 * s, carrier.getY() + (carrier.isCrouching() ? 0.05 : 0.2) * s, carrier.getZ() - Math.cos(rad) * 0.42 * s);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        setXRot(0);
    }

    private static final float DEG = (float) (Math.PI / 180);

    /** No will of its own on someone's back. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isPassenger();
    }

    /** On a back it must not catch its carrier's clicks or choke in the wall behind them. */
    @Override
    public boolean isPickable() {
        return !isPassenger() && super.isPickable();
    }

    @Override
    public boolean isInWall() {
        return !isPassenger() && !resting() && super.isInWall();
    }

    @Override
    public boolean isPushable() {
        return !isPassenger() && !resting() && super.isPushable();
    }

    @Override
    public void travel(Vec3 input) {
        if (!isControlledByLocalInstance()) {
            calculateEntityAnimation(false);
            return;
        }
        if (isInWater() || isInLava()) {
            moveRelative(0.02F, input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(isInWater() ? 0.8 : 0.5));
        } else {
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.91));
        }
        calculateEntityAnimation(false);
    }

    /** Back to its beam when nothing else wants it; if the way is shut, the roost will have another. */
    private final class HomeGoal extends Goal {
        private int repath;

        HomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !resting() && getTarget() == null && !isPassenger() && !beamGone();
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void tick() {
            Vec3 at = hook();
            double d = position().distanceTo(at);
            if (d < 0.8) {
                hang();
                return;
            }
            if (d < 3) getMoveControl().setWantedPosition(at.x, at.y, at.z, 0.8);
            else if (--repath <= 0) {
                repath = 20;
                getNavigation().moveTo(at.x, at.y - 0.4, at.z, 1.0);
            }
            if (++lost > 1200 && level().getNearestPlayer(GiantBatEntity.this, 24) == null) discard();
        }
    }

    // ------------------------------------------------------------ the rest

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && source.getEntity() instanceof LivingEntity) calm = 0;
        return hurt;
    }

    @Override protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}
    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean requiresCustomPersistence() { return true; }
    @Override public boolean canBeLeashed() { return false; }
    @Override public int getAmbientSoundInterval() { return 160; }
    @Override protected SoundEvent getAmbientSound() { return asleep() ? null : SoundEvents.BAT_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.BAT_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.BAT_DEATH; }
    /** A bat's squeak from a chest this size comes out as a croak. */
    @Override public float getVoicePitch() { return super.getVoicePitch() * 0.45F; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Calm", calm);
        tag.putInt("Sleep", sleep);
        tag.putByte("Resting", entityData.get(POSE));
        if (perch != null) tag.put("Perch", NbtUtils.writeBlockPos(perch));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        calm = Math.max(0, tag.getInt("Calm"));
        sleep = Math.max(0, tag.getInt("Sleep"));
        perch = NbtUtils.readBlockPos(tag, "Perch").orElse(null);
        entityData.set(POSE, perch == null ? FLYING : tag.getByte("Resting"));
    }
}
