package com.dorohedoro.hole.entity;

import com.dorohedoro.hole.entity.fight.FightAnim;
import com.dorohedoro.hole.entity.fight.FightGoal;
import com.dorohedoro.hole.entity.fight.FightStyle;
import com.dorohedoro.hole.entity.fight.Fighter;
import com.dorohedoro.hole.entity.fight.Gait;
import com.dorohedoro.hole.entity.fight.Move;
import com.dorohedoro.hole.registry.ModEntities;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * One of Turkey's living dolls [CANON]: cooked from ingredients into the likeness of a person, it goes after the real
 * one wherever they are, and nobody can call it off; with its quarry gone it attacks whatever is near (the doll of Risu
 * went berserk). It is drawn as its quarry, cooked brown ({@code client/entity/TurkeyDollRenderer}): a player's own
 * skin, or the creature it was made from. A doll keeps a minute, then falls apart.
 */
public final class TurkeyDollEntity extends PathfinderMob implements Fighter {
    private static final EntityDataAccessor<Optional<UUID>> PLAYER = SynchedEntityData.defineId(TurkeyDollEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<String> LIKENESS = SynchedEntityData.defineId(TurkeyDollEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> FIGHT = SynchedEntityData.defineId(TurkeyDollEntity.class, EntityDataSerializers.INT);
    private static final int LIFETIME = 1200;

    private final FightAnim fight = new FightAnim(this, FIGHT, 1.0F);
    @Nullable private UUID quarry;
    private int life = LIFETIME;

    public TurkeyDollEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    /** Turkey cooks a doll of {@code target}, beside her. */
    static void cook(ServerLevel sl, CastEntity turkey, LivingEntity target) {
        cookFor(sl, turkey, target);
    }

    /**
     * Cooks a doll of {@code target} beside {@code maker}: Turkey, or a player with Living Doll magic. Like Turkey's,
     * a player's doll can't be called off, and with its quarry gone it goes for whatever is nearest, maker included.
     */
    @Nullable
    public static TurkeyDollEntity cookFor(ServerLevel sl, LivingEntity maker, LivingEntity target) {
        TurkeyDollEntity doll = ModEntities.TURKEY_DOLL.get().create(sl);
        if (doll == null) return null;
        Vec3 toward = target.position().subtract(maker.position()).multiply(1, 0, 1);
        Vec3 at = maker.position().add(toward.lengthSqr() > 0.01 ? toward.normalize().scale(1.5) : Vec3.ZERO);
        doll.moveTo(at.x, maker.getY(), at.z, maker.getYRot(), 0);
        doll.quarry = target.getUUID();
        if (target instanceof Player p) doll.entityData.set(PLAYER, Optional.of(p.getUUID()));
        else doll.entityData.set(LIKENESS, BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString());
        doll.setCustomName(Component.literal("Doll of " + target.getName().getString()));
        doll.setTarget(target);
        sl.addFreshEntity(doll);
        sl.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EAT, SoundSource.HOSTILE, 1.0F, 0.6F);
        crumbs(sl, doll, 12);
        return doll;
    }

    /** Whether a doll is already after {@code target}. */
    public static boolean hunting(LivingEntity target) {
        return !target.level().getEntitiesOfClass(TurkeyDollEntity.class, target.getBoundingBox().inflate(64),
                d -> target.getUUID().equals(d.quarry)).isEmpty();
    }

    /** The player this doll is a likeness of, if it is one of a player. */
    public Optional<UUID> likenessOfPlayer() {
        return entityData.get(PLAYER);
    }

    /** The creature it is a likeness of, if not a player. */
    @Nullable
    public EntityType<?> likenessOfCreature() {
        String id = entityData.get(LIKENESS);
        if (id.isEmpty()) return null;
        ResourceLocation key = ResourceLocation.tryParse(id);
        return key == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PLAYER, Optional.empty());
        builder.define(LIKENESS, "");
        FightAnim.define(builder, FIGHT);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        // Called while the entity is still being constructed, before the field is set.
        if (fight != null) fight.synced(key);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FightGoal<>(this, 1.2D));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        FightGoal.tickFighter(this);
        if (!(level() instanceof ServerLevel sl)) return;
        if (--life <= 0) {
            crumbs(sl, this, 20);
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.HONEY_BLOCK_BREAK, SoundSource.HOSTILE, 1.0F, 0.7F);
            discard();
            return;
        }
        if (tickCount % 10 != 0) return;
        Entity real = quarry == null ? null : sl.getEntity(quarry);
        if (real instanceof LivingEntity live && live.isAlive() && !(live instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            setTarget(live);
            return;
        }
        // [CANON] Nobody controls them: with its quarry gone, it goes for whatever is nearest.
        quarry = null;
        LivingEntity t = getTarget();
        if (t != null && t.isAlive()) return;
        LivingEntity near = null;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(12),
                e -> e != this && e.isAlive() && !(e instanceof TurkeyDollEntity) && !(e instanceof Player p && (p.isCreative() || p.isSpectator()))))
            if (near == null || e.distanceToSqr(this) < near.distanceToSqr(this)) near = e;
        setTarget(near);
    }

    private static void crumbs(ServerLevel sl, Entity at, int n) {
        sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.COOKED_CHICKEN)), at.getX(), at.getY() + 1.0, at.getZ(), n, 0.3, 0.5, 0.3, 0.05);
        sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BREAD)), at.getX(), at.getY() + 1.0, at.getZ(), n / 2, 0.3, 0.5, 0.3, 0.05);
    }

    // Fighting --------------------------------------------------------------------------------------------------------

    @Override
    public FightAnim fight() {
        return fight;
    }

    @Override
    public FightStyle fightStyle() {
        return FightStyle.FISTS;
    }

    @Override
    public Gait gait() {
        return Gait.SKIP;
    }

    @Override
    public void impact(Move move, @Nullable LivingEntity target) {
        // A creature's likeness is drawn by that creature's own renderer, which shows a swing, not our moves.
        swing(InteractionHand.MAIN_HAND);
        FightGoal.strike(this, target, move);
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (quarry != null) tag.putUUID("Quarry", quarry);
        tag.putInt("Life", life);
        entityData.get(PLAYER).ifPresent(u -> tag.putUUID("LikenessPlayer", u));
        tag.putString("Likeness", entityData.get(LIKENESS));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        quarry = tag.hasUUID("Quarry") ? tag.getUUID("Quarry") : null;
        life = tag.contains("Life") ? tag.getInt("Life") : LIFETIME;
        entityData.set(PLAYER, tag.hasUUID("LikenessPlayer") ? Optional.of(tag.getUUID("LikenessPlayer")) : Optional.empty());
        entityData.set(LIKENESS, tag.getString("Likeness"));
    }
}
