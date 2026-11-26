package com.dorohedoro.hole.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A member of the rebuilt Hole Militia: an ordinary Hole resident in improvised, scavenged gear (an original design;
 * the look is in {@code tools/ui/gen-militia.mjs}). The historical militia is gone at the start of every world, as in
 * the manga, so nothing spawns these naturally yet; the restoration questline will. Until then they exist through the
 * spawn egg and commands, for building and testing.
 *
 * Behaviour: they patrol, open doors, defend themselves and each other, and fight monsters near them. Only the Old Guard
 * attacks Cross-Eyes on sight; the rest leave sorcerers alone unless attacked. Players are never targets unless they
 * strike first.
 */
public final class MilitiaMemberEntity extends PathfinderMob {
    /** Ranks and wings of the movement. The skin is {@code textures/entity/militia/<id>_<face>.png}. */
    public enum Rank {
        VOLUNTEER("volunteer"), HUNTER("hunter"), OLD_GUARD("old_guard"), REFORMIST("reformist"), CAPTAIN("captain");

        public final String id;

        Rank(String id) {
            this.id = id;
        }

        public static Rank byId(String id) {
            for (Rank r : values()) if (r.id.equals(id)) return r;
            return VOLUNTEER;
        }
    }

    public static final int FACES = 3;

    private static final EntityDataAccessor<Integer> RANK = SynchedEntityData.defineId(MilitiaMemberEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FACE = SynchedEntityData.defineId(MilitiaMemberEntity.class, EntityDataSerializers.INT);

    public MilitiaMemberEntity(EntityType<? extends MilitiaMemberEntity> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation nav) nav.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.ARMOR, 2.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RANK, 0);
        builder.define(FACE, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1D, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                target -> !(target instanceof CrossEyesEntity) || rank() == Rank.OLD_GUARD));
    }

    public Rank rank() {
        int i = entityData.get(RANK);
        return Rank.values()[Math.floorMod(i, Rank.values().length)];
    }

    public int face() {
        return Math.floorMod(entityData.get(FACE), FACES);
    }

    public void setRank(Rank rank) {
        entityData.set(RANK, rank.ordinal());
        equip();
    }

    /** Each rank carries what it would: volunteers a work axe, hunters and captains swords, the Old Guard an axe. */
    private void equip() {
        ItemStack weapon = switch (rank()) {
            case VOLUNTEER -> new ItemStack(Items.STONE_AXE);
            case HUNTER, CAPTAIN -> new ItemStack(Items.IRON_SWORD);
            case OLD_GUARD -> new ItemStack(Items.IRON_AXE);
            case REFORMIST -> ItemStack.EMPTY;
        };
        setItemSlot(EquipmentSlot.MAINHAND, weapon);
        setDropChance(EquipmentSlot.MAINHAND, 0.05F);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        entityData.set(FACE, getRandom().nextInt(FACES));
        if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) {
            // A random member, weighted towards the rank and file.
            int roll = getRandom().nextInt(10);
            setRank(roll < 4 ? Rank.VOLUNTEER : roll < 6 ? Rank.HUNTER : roll < 7 ? Rank.OLD_GUARD : roll < 9 ? Rank.REFORMIST : Rank.CAPTAIN);
        } else {
            equip();
        }
        return result;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Rank", rank().id);
        tag.putInt("Face", face());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Rank")) entityData.set(RANK, Rank.byId(tag.getString("Rank")).ordinal());
        if (tag.contains("Face")) entityData.set(FACE, Math.floorMod(tag.getInt("Face"), FACES));
        if (getMainHandItem().isEmpty() && rank() != Rank.REFORMIST) equip();
    }

    /** Militia members are people with names and homes to come: never despawned like monsters. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
