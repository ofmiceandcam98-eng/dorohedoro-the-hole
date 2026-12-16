package com.dorohedoro.hole.entity;

import com.dorohedoro.hole.entity.fight.FightAnim;
import com.dorohedoro.hole.entity.fight.FightGoal;
import com.dorohedoro.hole.entity.fight.FightStyle;
import com.dorohedoro.hole.entity.fight.Fighter;
import com.dorohedoro.hole.entity.fight.Gait;
import com.dorohedoro.hole.entity.fight.Move;
import com.dorohedoro.hole.faction.FactionStanding;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/**
 * A member of the rebuilt Hole Militia, in the suit the manga draws them in [CANON: the Militia panel]: a pale
 * protective suit, a boxy helmet with goggles and a respirator, hoses down the chest, a number on it, the spear with a
 * head on it ({@link com.dorohedoro.hole.client.entity.MilitiaModel}, drawn by {@code tools/art/author_militia.py}).
 * The historical militia is gone at the start of every world, as in
 * the manga: at stage 0 only a few scattered residents in old gear walk the Hole's streets in ones and twos, and patrols
 * grow with the militia's restoration ({@link com.dorohedoro.hole.militia.MilitiaSpawner}). Spawn eggs and commands
 * also make them.
 *
 * Behaviour: they patrol, open doors, defend themselves and each other, and fight monsters near them, the Cross-Eyes
 * included: the militia and the gang attack each other on sight. Players are targets only if they strike
 * first, or if the militia count them as enemies ({@link FactionStanding#MILITIA_HOSTILE}) or the residents hate them.
 * Anyone else may trade with them ({@link MilitiaTrades}); trading raises militia standing.
 *
 * Patrols: members of one squad share a squad number. The leader walks from one point to the next and the others keep
 * up; if the leader falls, another member takes over. Patrol members leave when no player is near, like other
 * wandering mobs; members made by egg or command, and garrisons at militia posts, stay.
 */
public final class MilitiaMemberEntity extends PathfinderMob implements Merchant, Fighter {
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

    private int squad;
    private boolean leader;
    private boolean patrol;
    @Nullable
    private BlockPos patrolTarget;

    public static final int HOME_RADIUS = 14;

    @Nullable
    private Player tradingPlayer;
    @Nullable
    private MerchantOffers offers;
    private long lastStandingHit;

    public MilitiaMemberEntity(EntityType<? extends MilitiaMemberEntity> type, Level level) {
        super(type, level);
        xpReward = 5;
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

    private static final EntityDataAccessor<Integer> FIGHT = SynchedEntityData.defineId(MilitiaMemberEntity.class, EntityDataSerializers.INT);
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
        builder.define(RANK, 0);
        builder.define(FACE, 0);
    }

    /**
     * Advance the arm's swing, as monsters and players do (a plain {@code PathfinderMob} never does, so its blows land
     * with no stroke drawn): the swing is the spear's thrust in {@code MilitiaModel}.
     */
    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    /** How far past a man's reach the spear strikes, each side of the body (vanilla's arm: about 0.83). */
    private static final double SPEAR_REACH = 1.5;

    private boolean holdingSpear() {
        return getMainHandItem().is(com.dorohedoro.hole.registry.ModItems.MILITIA_SPEAR.get());
    }

    /** With the spear a member strikes from the length of it, not from arm's reach. */
    @Override
    protected net.minecraft.world.phys.AABB getAttackBoundingBox() {
        return holdingSpear() ? getBoundingBox().inflate(SPEAR_REACH, 0.0, SPEAR_REACH) : super.getAttackBoundingBox();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        // A spearman stops closing once the target is within the spear's reach and fights from there.
        goalSelector.addGoal(2, new FightGoal<>(this, 1.1D));
        goalSelector.addGoal(4, new PatrolGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                target -> true)); // every monster, Cross-Eyes included: the two sides fight on sight
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> target instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator() && hostileTo(p)));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.8D));
    }

    /** Players the militia attack on sight: their enemies, and anyone the Hole's residents hate. */
    public static boolean hostileTo(ServerPlayer player) {
        FactionStanding s = FactionStanding.of(player);
        return s.militia() <= FactionStanding.MILITIA_HOSTILE || s.residents() <= FactionStanding.RESIDENTS_REFUSE;
    }

    /** Keeps a garrison member at its base. Saved as {@code Home}. */
    public void setHome(BlockPos center) {
        restrictTo(center, HOME_RADIUS);
    }

    // ---- Standing, trade and loot

    /** A hit from a player lowers their militia standing, once every two seconds at most. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof ServerPlayer player && level().getGameTime() - lastStandingHit > 40) {
            lastStandingHit = level().getGameTime();
            FactionStanding.changeMilitia(player, -5, "attacked");
        }
        return hurt;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer) || !isAlive()) return InteractionResult.PASS;
        if (FactionStanding.of(serverPlayer).militia() < FactionStanding.MILITIA_TRADE || getTarget() == player) {
            serverPlayer.displayClientMessage(Component.translatable("message.dorohedoro.militia.no_deal"), true);
            return InteractionResult.CONSUME;
        }
        // Sneaking: hand something over for the restoration orders, or hear the orders (com.dorohedoro.hole.militia.MilitiaOrders).
        if (serverPlayer.isShiftKeyDown() && getTarget() == null
                && com.dorohedoro.hole.militia.MilitiaOrders.handOver(serverPlayer, this, player.getItemInHand(hand))) {
            return InteractionResult.CONSUME;
        }
        if (tradingPlayer == null && getTarget() == null) {
            offers = MilitiaTrades.forPlayer(this, FactionStanding.of(serverPlayer).militia());
            setTradingPlayer(player);
            openTradingScreen(player, getDisplayName(), 1);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void setTradingPlayer(@Nullable Player player) { tradingPlayer = player; }
    @Override @Nullable public Player getTradingPlayer() { return tradingPlayer; }

    @Override
    public MerchantOffers getOffers() {
        if (offers == null) offers = new MerchantOffers();
        return offers;
    }

    /** Today's stock, kept across trades so uses add up. Rebuilt by {@link MilitiaTrades} each new day. */
    long stockDay = -1;
    MerchantOffers baseStock, likedStock, trustedStock;

    @Override public void overrideOffers(MerchantOffers newOffers) { offers = newOffers; }

    /** Each trade raises militia standing a little (capped per day), and so lowers Cross-Eyes standing. */
    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        ambientSoundTime = -getAmbientSoundInterval();
        if (tradingPlayer instanceof ServerPlayer trader && FactionStanding.countMilitiaTrade(trader)) {
            FactionStanding.gainMilitia(trader, 2, "traded");
        }
    }

    @Override public void notifyTradeUpdated(ItemStack stack) { }
    @Override public int getVillagerXp() { return 0; }
    @Override public void overrideXp(int xp) { }
    @Override public boolean showProgressBar() { return false; }
    @Override public SoundEvent getNotifyTradeSound() { return SoundEvents.VILLAGER_YES; }
    @Override public boolean isClientSide() { return level().isClientSide; }

    @Override
    public void die(DamageSource source) {
        if (tradingPlayer != null) tradingPlayer.closeContainer();
        super.die(source);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        FightGoal.tickFighter(this);
        if (tradingPlayer != null) {
            getNavigation().stop();
            getLookControl().setLookAt(tradingPlayer);
        }
    }

    /**
     * On top of the loot table ({@code entities/militia_member}: food and scrap, player kills only), each rank drops
     * what it carried: volunteers torches, hunters arrows and leather, the Old Guard chain, reformists a salve,
     * captains emeralds.
     */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (!(source.getEntity() instanceof Player)) return;
        var r = getRandom();
        switch (rank()) {
            case VOLUNTEER -> spawnAtLocation(new ItemStack(Items.TORCH, 2 + r.nextInt(3)));
            case HUNTER -> {
                spawnAtLocation(new ItemStack(Items.ARROW, 3 + r.nextInt(4)));
                spawnAtLocation(new ItemStack(Items.LEATHER, 1));
            }
            case OLD_GUARD -> spawnAtLocation(new ItemStack(Items.CHAIN, 1 + r.nextInt(2)));
            case REFORMIST -> spawnAtLocation(new ItemStack(com.dorohedoro.hole.registry.ModItems.MEDICAL_SALVE.get(), 1));
            case CAPTAIN -> spawnAtLocation(new ItemStack(Items.EMERALD, 2 + r.nextInt(3)));
        }
        // What they wore: the rank's mask or headgear, its coat, the militia trousers.
        String id = rank().id;
        if (r.nextFloat() < 0.15F) spawnAtLocation(new ItemStack(com.dorohedoro.hole.registry.ModWearables.MASKS.get(id).get()));
        if (r.nextFloat() < 0.10F) spawnAtLocation(new ItemStack(com.dorohedoro.hole.registry.ModWearables.COATS.get(id).get()));
        if (r.nextFloat() < 0.08F) spawnAtLocation(new ItemStack(com.dorohedoro.hole.registry.ModWearables.MILITIA_TROUSERS.get()));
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

    /** Makes this member part of a naturally spawned patrol: {@code squad} is shared, one member leads. */
    public void joinPatrol(int squad, boolean leader) {
        this.squad = squad;
        this.leader = leader;
        this.patrol = true;
    }

    public int squad() {
        return squad;
    }

    public boolean isLeader() {
        return leader;
    }

    public boolean isPatrol() {
        return patrol;
    }

    /** The Militia's spear, a head impaled on it [CANON: the Militia panel]; the reformists go unarmed. */
    private void equip() {
        ItemStack weapon = rank() == Rank.REFORMIST ? ItemStack.EMPTY
                : new ItemStack(com.dorohedoro.hole.registry.ModItems.MILITIA_SPEAR.get());
        setItemSlot(EquipmentSlot.MAINHAND, weapon);
        setDropChance(EquipmentSlot.MAINHAND, 0.25F);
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
        if (squad != 0) {
            tag.putInt("Squad", squad);
            tag.putBoolean("Leader", leader);
        }
        if (patrol) tag.putBoolean("Patrol", true);
        if (patrolTarget != null) tag.putLong("PatrolTarget", patrolTarget.asLong());
        if (hasRestriction()) tag.putLong("Home", getRestrictCenter().asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Rank")) entityData.set(RANK, Rank.byId(tag.getString("Rank")).ordinal());
        if (tag.contains("Face")) entityData.set(FACE, Math.floorMod(tag.getInt("Face"), FACES));
        squad = tag.getInt("Squad");
        leader = tag.getBoolean("Leader");
        patrol = tag.getBoolean("Patrol");
        patrolTarget = tag.contains("PatrolTarget") ? BlockPos.of(tag.getLong("PatrolTarget")) : null;
        if (tag.contains("Home")) setHome(BlockPos.of(tag.getLong("Home")));
        if (getMainHandItem().isEmpty() && rank() != Rank.REFORMIST) equip();
    }

    /** Patrols move on when no one is near; members placed by egg or command stay. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return patrol;
    }

    /** The leader walks the beat; the others keep within a few blocks of the leader. */
    private final class PatrolGoal extends Goal {
        private int cooldown;

        PatrolGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return squad != 0 && getTarget() == null && !isPassenger();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (--cooldown > 0) return;
            cooldown = 20;
            List<MilitiaMemberEntity> squadmates = level().getEntitiesOfClass(MilitiaMemberEntity.class,
                    getBoundingBox().inflate(48), m -> m != MilitiaMemberEntity.this && m.squad == squad && m.isAlive());
            if (leader) {
                // Two leaders after a hand-over: the older entity keeps the squad.
                for (MilitiaMemberEntity m : squadmates) {
                    if (m.leader && m.getId() < getId()) {
                        leader = false;
                        return;
                    }
                }
                lead(squadmates);
            } else {
                MilitiaMemberEntity head = null;
                for (MilitiaMemberEntity m : squadmates) if (m.leader) head = m;
                if (head == null) {
                    leader = true;
                    return;
                }
                if (distanceToSqr(head) > 25) getNavigation().moveTo(head, 0.75D);
            }
        }

        private void lead(List<MilitiaMemberEntity> squadmates) {
            // Wait for stragglers.
            for (MilitiaMemberEntity m : squadmates) {
                if (distanceToSqr(m) > 14 * 14) {
                    getNavigation().stop();
                    return;
                }
            }
            if (patrolTarget == null || blockPosition().distSqr(patrolTarget) < 6 * 6 || getNavigation().isDone()) {
                patrolTarget = nextPoint();
            }
            if (patrolTarget != null) {
                getNavigation().moveTo(patrolTarget.getX() + 0.5, patrolTarget.getY(), patrolTarget.getZ() + 0.5, 0.6D);
            }
        }

        @Nullable
        private BlockPos nextPoint() {
            for (int tries = 0; tries < 6; tries++) {
                double angle = getRandom().nextDouble() * Math.PI * 2;
                int dist = 20 + getRandom().nextInt(24);
                int x = (int) Math.floor(getX() + Math.cos(angle) * dist);
                int z = (int) Math.floor(getZ() + Math.sin(angle) * dist);
                if (!level().hasChunkAt(new BlockPos(x, 0, z))) continue;
                int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (Math.abs(y - getBlockY()) > 12) continue;
                BlockPos point = new BlockPos(x, y, z);
                if (!level().getFluidState(point.below()).isEmpty()) continue;
                return point;
            }
            return null;
        }
    }

    // Fighting (entity.fight) -----------------------------------------------------------------------------------------

    @Override
    public FightAnim fight() {
        return fight;
    }

    @Override
    public FightStyle fightStyle() {
        return holdingSpear() ? FightStyle.SPEAR : FightStyle.FISTS;
    }

    @Override
    public Gait gait() {
        return Gait.SUIT;
    }

    @Override
    public void impact(Move move, @Nullable net.minecraft.world.entity.LivingEntity target) {
        FightGoal.strike(this, target, move);
    }
}
