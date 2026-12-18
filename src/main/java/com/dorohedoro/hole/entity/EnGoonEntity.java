package com.dorohedoro.hole.entity;

import com.dorohedoro.hole.entity.fight.FightAnim;
import com.dorohedoro.hole.entity.fight.FightGoal;
import com.dorohedoro.hole.entity.fight.FightStyle;
import com.dorohedoro.hole.entity.fight.Fighter;
import com.dorohedoro.hole.entity.fight.Gait;
import com.dorohedoro.hole.entity.fight.Move;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A goon of the En Family [CANON: the family's lowest members live in En's Mansion; goons guard and keep the timetable
 * of the En Family Door]. The look is [RECON]: the family's dark suit and tie, and a plain pale cloth mask, as sorcerers
 * go masked; skins in {@code textures/entity/en_goon/<role>_<face>.png}, made by {@code tools/ui/gen-en-goons.mjs}.
 *
 * Guards stand their post (the estate's gates, the door gatehouse, the palace); stewards keep the palace's rooms. Both
 * keep to a few blocks round their post, look at whoever comes near, answer when spoken to (use), and fight back
 * together when one of them is struck. They never spawn naturally: the estate places them, a spawn egg makes more.
 */
public final class EnGoonEntity extends PathfinderMob implements Fighter {
    /** What a goon does. The skin is {@code textures/entity/en_goon/<id>_<face>.png}. */
    public enum Role {
        GUARD("guard"), STEWARD("steward"), DOORMAN("doorman");

        public final String id;

        Role(String id) {
            this.id = id;
        }

        public static Role byId(String id) {
            for (Role r : values()) if (r.id.equals(id)) return r;
            return GUARD;
        }
    }

    public static final int FACES = 3;
    private static final EntityDataAccessor<String> ROLE = SynchedEntityData.defineId(EnGoonEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> FACE = SynchedEntityData.defineId(EnGoonEntity.class, EntityDataSerializers.INT);
    private int lineIndex;

    public EnGoonEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation nav) nav.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 26.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.ARMOR, 2.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    private static final EntityDataAccessor<Integer> FIGHT = SynchedEntityData.defineId(EnGoonEntity.class, EntityDataSerializers.INT);
    private final FightAnim fight = new FightAnim(this, FIGHT, 1.0F);

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (fight != null) fight.synced(key);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        FightAnim.define(builder, FIGHT);
        builder.define(ROLE, Role.GUARD.id);
        builder.define(FACE, 0);
    }

    public Role role() {
        return Role.byId(entityData.get(ROLE));
    }

    public int face() {
        return Math.floorMod(entityData.get(FACE), FACES);
    }

    /** Sets the role and posts the goon where it stands: it keeps within a few blocks of here. */
    public void post(Role role, BlockPos at) {
        entityData.set(ROLE, role.id);
        restrictTo(at, role == Role.STEWARD ? 8 : 4);
        setItemSlot(EquipmentSlot.MAINHAND, role == Role.GUARD ? new ItemStack(Items.IRON_SWORD) : ItemStack.EMPTY);
        setDropChance(EquipmentSlot.MAINHAND, 0.05F);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FightGoal<>(this, 1.15D));
        goalSelector.addGoal(2, new OpenDoorGoal(this, true));
        goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.9D));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.55D) {
            @Override
            public boolean canUse() {
                return role() == Role.STEWARD && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F, 0.9F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        // Strike one goon and the others near fight too.
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(EnGoonEntity.class));
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        entityData.set(FACE, random.nextInt(FACES));
        if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) post(role(), blockPosition());
        setPersistenceRequired();
        return result;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** What they say when spoken to, by role. [RECON] lines in the family's manner. */
    private static final String[][] LINES = {
            {"Keep your hands where I can see them.", "The Boss is busy. He's always busy.", "Business? The bookings office is inside, on the left.",
                    "Make trouble here and you'll leave as a mushroom."},
            {"Mind the carpet.", "Dinner's at the long table. Not for you.", "The film starts when the Boss says it starts.",
                    "Officers' rooms are upstairs. Stay out of them."},
            {"Door's by timetable: morning, noon and dusk.", "No booking, no door.", "It goes to the Hole. Nobody goes for fun.",
                    "If it leaks blood again, don't touch it. Call me."}};

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (getTarget() == player) return InteractionResult.PASS;
        if (!level().isClientSide) {
            String[] lines = LINES[role().ordinal()];
            String line = lines[Math.floorMod(lineIndex++, lines.length)];
            if (role() == Role.DOORMAN && lineIndex % lines.length == 1 && level() instanceof ServerLevel sl)
                line = com.dorohedoro.hole.portal.EnFamilyDoor.status(sl);
            player.displayClientMessage(Component.literal("En Family goon: \"" + line + "\""), false);
            getLookControl().setLookAt(player);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /**
     * Advance the arm's swing, as monsters and players do (a plain {@code PathfinderMob} never does, so its blows land
     * with no stroke drawn).
     */
    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        swing(InteractionHand.MAIN_HAND);
        return super.doHurtTarget(target);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        // Only those who struck first are fought, never a player in creative or spectator mode.
        if (target instanceof Player p && (p.isCreative() || p.isSpectator())) target = null;
        super.setTarget(target);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Role", role().id);
        tag.putInt("Face", face());
        if (hasRestriction()) {
            tag.putLong("Post", getRestrictCenter().asLong());
            tag.putInt("PostRadius", (int) getRestrictRadius());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ROLE, Role.byId(tag.getString("Role")).id);
        entityData.set(FACE, tag.getInt("Face"));
        if (tag.contains("Post")) restrictTo(BlockPos.of(tag.getLong("Post")), tag.getInt("PostRadius"));
    }

    // Fighting (entity.fight) -----------------------------------------------------------------------------------------

    @Override
    public FightAnim fight() {
        return fight;
    }

    @Override
    public FightStyle fightStyle() {
        net.minecraft.world.item.ItemStack held = getMainHandItem();
        if (held.isEmpty()) return FightStyle.FISTS;
        return held.getItem() instanceof net.minecraft.world.item.AxeItem ? FightStyle.AXE : FightStyle.BLADE;
    }

    @Override
    public Gait gait() {
        return Gait.PLAIN;
    }

    @Override
    public void impact(Move move, @Nullable LivingEntity target) {
        FightGoal.strike(this, target, move);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        FightGoal.tickFighter(this);
    }
}
