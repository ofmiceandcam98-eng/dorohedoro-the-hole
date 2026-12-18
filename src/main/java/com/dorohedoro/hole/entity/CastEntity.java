package com.dorohedoro.hole.entity;

import com.dorohedoro.hole.magic.OtherMagicMechanics;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The cast: En's family, the named Devils, Hell's lesser Devils and Kikurage. One class, one entity type per character
 * ({@code dorohedoro:shin}, {@code dorohedoro:chidaruma}...), each drawn on the player model with its own extra parts
 * ({@code client/entity/CastParts}, made with the skins by {@code tools/ui/gen-cast.mjs}).
 * <ul>
 *   <li><b>The family</b> [CANON people]: mortal, tough, and they fight together, with the goons, when one of them is
 *       struck. Each fights with their canon magic: En's mushrooms, Shin's cuts that take limbs and leave you alive,
 *       Noi's healing, Fujita's (weak) destruction, Turkey's dolls; Ebisu just swings.</li>
 *   <li><b>Devils</b> [CANON: completely invulnerable]: nothing but the void or a command hurts them. Struck, they answer
 *       with their canon magic (Haru's aging, GuraGura's gravity, Moroku's speed of light, Duston's transformation,
 *       Beelzebub's masks) and lose interest after a while. Chidaruma does not fight at all: he flicks the pest away.
 *       </li>
 *   <li><b>Kikurage</b> [CANON: En's pet and partner, whose magic raises the dead]: follows En and mends the family's
 *       wounds.</li>
 * </ul>
 * They never spawn naturally: the landmarks place them, spawn eggs make more. What they say is original, written in
 * their canon manner [RECON] (Duston's "nyaa" is canon; Moroku never speaks).
 */
public final class CastEntity extends PathfinderMob {
    public enum Kind { FAMILY, DEVIL, PET }

    /** Every character: id (the entity type's path and skin name), name, kind, size, health, damage, speed, parts. */
    public enum Who {
        EN("en", "En", Kind.FAMILY, 0.92F, 120, 7, 0.28, "spikes", "muzzle", "filters"),
        SHIN("shin", "Shin", Kind.FAMILY, 0.99F, 90, 8, 0.3, "heart", "auricles"),
        NOI("noi", "Noi", Kind.FAMILY, 1.06F, 130, 10, 0.3),
        EBISU("ebisu", "Ebisu", Kind.FAMILY, 0.78F, 24, 2, 0.32, "side_horns", "scythes"),
        FUJITA("fujita", "Fujita", Kind.FAMILY, 0.86F, 30, 3, 0.3, "tengu", "flaps", "backpack"),
        TURKEY("turkey", "Turkey", Kind.FAMILY, 0.85F, 40, 3, 0.26, "turkey"),
        KIKURAGE("kikurage", "Kikurage", Kind.PET, 1.0F, 16, 0, 0.32),
        CHIDARUMA("chidaruma", "Chidaruma", Kind.DEVIL, 1.32F, 500, 0, 0.24, "ram", "tongue", "wings", "tail", "guards"),
        HARU("haru", "Haru", Kind.DEVIL, 1.22F, 300, 9, 0.28, "antlers", "scarf", "robe"),
        DUSTON("duston", "Duston", Kind.DEVIL, 1.3F, 300, 9, 0.26, "cone", "robe"),
        MOROKU("moroku", "Moroku", Kind.DEVIL, 1.26F, 300, 10, 0.3, "horns", "fedora", "scarf", "robe"),
        GURAGURA("guragura", "GuraGura", Kind.DEVIL, 1.28F, 300, 10, 0.3, "snout", "ears", "tail"),
        BEELZEBUB("beelzebub", "Beelzebub", Kind.DEVIL, 1.25F, 300, 8, 0.27, "horns", "tongue", "tail"),
        DEVIL("devil", "Devil", Kind.DEVIL, 1.22F, 200, 9, 0.28, "horns", "tail"),
        /** [CANON] Kasukabe's assistant, a giant sewer cockroach. His own model (life size), not a humanoid's. */
        JONSON("jonson", "Jonson", Kind.PET, 1.0F, 120, 9, 0.3);

        public final String id, display;
        public final Kind kind;
        /** The render scale on the player model; the hitbox follows it. */
        public final float scale;
        public final int health, attack;
        public final double speed;
        public final Set<String> groups;

        Who(String id, String display, Kind kind, float scale, int health, int attack, double speed, String... groups) {
            this.id = id;
            this.display = display;
            this.kind = kind;
            this.scale = scale;
            this.health = health;
            this.attack = attack;
            this.speed = speed;
            this.groups = Set.of(groups);
        }

        public boolean devil() {
            return kind == Kind.DEVIL;
        }

        /** Characters whose eyes shine in the dark (a second, full-bright sheet). */
        public boolean glowingEyes() {
            return this == CHIDARUMA || this == HARU || this == GURAGURA || this == DEVIL;
        }

        public static Who byId(String id) {
            for (Who w : values()) if (w.id.equals(id)) return w;
            return DEVIL;
        }
    }

    /** Hell's lesser Devils come in six looks by trade (skins devil_0..5). */
    public static final int DEVIL_LOOKS = 6;
    /** Their names: the living Devils listed on the cover of chapter 153 [CANON], besides the named cast. */
    private static final String[] DEVIL_NAMES = {"Cheap", "Yamamori", "Top", "Rakka", "Car", "Beach", "Gagamimi", "Naraku", "Makipachi",
            "Rojou", "Kurou", "Swamp", "Gari", "Hakamori", "Gaki", "Meishii", "Tarara", "Enbun", "Toga", "Fang", "Shirai", "Otoire",
            "Nagaiki", "Mayonaka"};

    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(CastEntity.class, EntityDataSerializers.INT);

    public final Who who;
    private int lineIndex;
    private int angerTicks;
    private int magicCooldown;

    public CastEntity(EntityType<? extends PathfinderMob> type, Level level, Who who) {
        super(type, level);
        this.who = who;
        addGoals();
        if (getNavigation() instanceof GroundPathNavigation nav) nav.setCanOpenDoors(who.kind == Kind.FAMILY);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes(Who who) {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, who.health)
                .add(Attributes.MOVEMENT_SPEED, who.speed)
                .add(Attributes.ATTACK_DAMAGE, Math.max(1, who.attack))
                .add(Attributes.ATTACK_KNOCKBACK, who.devil() ? 1.2D : 0.3D)
                .add(Attributes.KNOCKBACK_RESISTANCE, who.devil() ? 1.0D : who == Who.JONSON ? 0.8D : 0.3D)
                // [CANON] Jonson's shell broke Kaiman's knife.
                .add(Attributes.ARMOR, who == Who.JONSON ? 14.0D : who.kind == Kind.FAMILY ? 6.0D : 0.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LOOK, 0);
    }

    /** Which of the lesser Devils' six looks (0 for everyone else). */
    public int look() {
        return Math.floorMod(entityData.get(LOOK), DEVIL_LOOKS);
    }

    /** Posts the character where it stands: it keeps within {@code radius} blocks of here. */
    public void post(BlockPos at, int radius) {
        restrictTo(at, radius);
    }

    /** Mob's constructor calls registerGoals before {@code who} is set, so the goals are added once it is. */
    @Override
    protected void registerGoals() {
    }

    private void addGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        if (who != Who.CHIDARUMA && who != Who.KIKURAGE) goalSelector.addGoal(1, new MeleeAttackGoal(this, who.devil() ? 1.2D : 1.15D, true));
        if (who.kind == Kind.FAMILY) goalSelector.addGoal(2, new OpenDoorGoal(this, true));
        if (who == Who.KIKURAGE) goalSelector.addGoal(3, new FollowEnGoal());
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.9D));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.5D, who == Who.CHIDARUMA ? 0.002F : 0.02F));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F, 0.6F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        // Jonson is docile now [CANON: Kasukabe trained him], but he bites back.
        if (who.kind == Kind.FAMILY || who == Who.JONSON) targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        if (who == Who.DEVIL) {
            entityData.set(LOOK, random.nextInt(DEVIL_LOOKS));
            setCustomName(Component.literal(DEVIL_NAMES[random.nextInt(DEVIL_NAMES.length)]));
        } else {
            setCustomName(Component.literal(who.display));
        }
        if (who == Who.SHIN) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(com.dorohedoro.hole.registry.ModItems.CLAW_HAMMER.get()));
        if (who == Who.EN) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.RED_MUSHROOM));
        if (who == Who.TURKEY) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.COOKED_CHICKEN));
        for (EquipmentSlot slot : EquipmentSlot.values()) setDropChance(slot, 0.0F);
        // Their masks [CANON], worn: the model already shows them, so the helmet slot only carries the item. The family
        // drop theirs when they fall, intact.
        var mask = com.dorohedoro.hole.registry.ModWearables.CAST_MASKS.get(who.id);
        if (mask != null) {
            setItemSlot(EquipmentSlot.HEAD, new ItemStack(mask.get()));
            setDropChance(EquipmentSlot.HEAD, who.kind == Kind.FAMILY ? 2.0F : 0.0F);
        }
        if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) post(blockPosition(), 8);
        setPersistenceRequired();
        return result;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** [CANON] Jonson has wings under his shell: a fall is a short flight for him. */
    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return who != Who.JONSON && super.causeFallDamage(distance, multiplier, source);
    }

    @Override
    public boolean fireImmune() {
        return who.devil() || super.fireImmune();
    }

    @Override
    public boolean isPushable() {
        return !who.devil() && super.isPushable();
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Being struck
    // ---------------------------------------------------------------------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        LivingEntity attacker = source.getEntity() instanceof LivingEntity le && le != this ? le : null;
        if (who.devil() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            // [CANON] Devils are completely invulnerable. The blow lands on nothing, and they take it personally.
            if (attacker != null && !level().isClientSide && !(attacker instanceof Player p && (p.isCreative() || p.isSpectator()))) provoked(attacker);
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && attacker != null && who.kind != Kind.DEVIL && who != Who.JONSON && !level().isClientSide) rally(attacker);
        return hurt;
    }

    private void provoked(LivingEntity attacker) {
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getEyeY() + 0.4, getZ(), 2, 0.3, 0.2, 0.3, 0);
        if (who == Who.CHIDARUMA) {
            flick(attacker);
            return;
        }
        angerTicks = 300;
        setTarget(attacker);
    }

    /** Chidaruma flicks the pest away: high into the air, then gently down (it was a prank, not a fight). */
    private void flick(LivingEntity target) {
        if (magicCooldown > 0) return;
        magicCooldown = 60;
        Vec3 away = target.position().subtract(position()).multiply(1, 0, 1).normalize().scale(2.2);
        target.setDeltaMovement(away.x, 2.4, away.z);
        target.hurtMarked = true;
        target.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 260, 0));
        swing(InteractionHand.MAIN_HAND);
        if (target instanceof Player p) p.displayClientMessage(Component.literal("Chidaruma flicks you away without getting up."), true);
    }

    /** The family and the goons near fight whoever struck one of them. */
    private void rally(LivingEntity attacker) {
        if (attacker instanceof Player p && (p.isCreative() || p.isSpectator())) return;
        for (PathfinderMob m : level().getEntitiesOfClass(PathfinderMob.class, getBoundingBox().inflate(24),
                m -> m != this && (m instanceof EnGoonEntity || m instanceof CastEntity c && c.who.kind == Kind.FAMILY && c.who != Who.EBISU)))
            if (m.getTarget() == null) m.setTarget(attacker);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Fighting with magic
    // ---------------------------------------------------------------------------------------------------------------

    @Override
    public boolean doHurtTarget(Entity target) {
        swing(InteractionHand.MAIN_HAND);
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity le && level() instanceof ServerLevel sl) magic(sl, le);
        return hit;
    }

    private void magic(ServerLevel sl, LivingEntity t) {
        Player p = t instanceof Player pl ? pl : null;
        switch (who) {
            case EN -> {
                // [CANON] En turns people into mushrooms.
                t.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
                t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140, 0));
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RED_MUSHROOM_BLOCK.defaultBlockState()), t.getX(), t.getEyeY(), t.getZ(), 30, 0.3, 0.3, 0.3, 0.1);
                say(p, "Mushrooms push up through your skin.");
            }
            case SHIN -> {
                // [CANON] Shin's magic cuts living things apart and leaves them alive.
                if (t instanceof ServerPlayer sp && random.nextFloat() < 0.15F) {
                    int[] limbs = {OtherMagicMechanics.LEFT_ARM, OtherMagicMechanics.RIGHT_ARM, OtherMagicMechanics.LEFT_LEG, OtherMagicMechanics.RIGHT_LEG};
                    int limb = limbs[random.nextInt(limbs.length)];
                    if ((OtherMagicMechanics.missingLimbs(sp) & limb) == 0) {
                        OtherMagicMechanics.removeLimb(sp, limb);
                        say(p, "Shin's cut goes clean through. You're still alive. He meant that.");
                    }
                }
            }
            case NOI -> t.push(getLookAngle().x * 1.2, 0.35, getLookAngle().z * 1.2);
            case FUJITA -> {
                // [CANON] Destruction magic, and not much of it.
                sl.explode(this, t.getX(), t.getY() + 0.5, t.getZ(), 1.0F, Level.ExplosionInteraction.NONE);
            }
            case TURKEY -> {
                // [CANON] Living dolls of the people she hunts.
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2));
                say(p, "Somewhere, a doll of you is being trussed up.");
            }
            case HARU -> {
                // [CANON] Aging magic.
                t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 1));
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 1));
                t.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 400, 1));
                say(p, "Your joints ache. You feel decades older.");
            }
            case DUSTON -> {
                // [CANON] Transformation magic, top level.
                t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
                t.addEffect(new MobEffectInstance(MobEffects.HUNGER, 300, 2));
                say(p, "Your body twists into something else for a moment, nyaa.");
            }
            case GURAGURA -> {
                // [CANON] Gravity magic: it lets go of you, then remembers.
                t.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 3));
                say(p, "Gravity lets go of you.");
            }
            case BEELZEBUB -> {
                t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120, 0));
                say(p, "Something like a mask closes over your eyes.");
            }
            default -> { }
        }
    }

    private static void say(@Nullable Player p, String text) {
        if (p != null) p.displayClientMessage(Component.literal(text), true);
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
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (magicCooldown > 0) magicCooldown--;
        if (angerTicks > 0 && --angerTicks == 0) setTarget(null);
        LivingEntity target = getTarget();
        if (target != null && !target.isAlive()) setTarget(null);
        // [CANON] Moroku moves at the speed of light: he is behind you before you see him go.
        if (who == Who.MOROKU && target != null && magicCooldown == 0 && distanceTo(target) > 3.5F && level() instanceof ServerLevel sl) {
            Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(1.6));
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(), 12, 0.3, 0.8, 0.3, 0.02);
            if (randomTeleport(behind.x, target.getY(), behind.z, false)) {
                magicCooldown = 80;
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(), 12, 0.3, 0.8, 0.3, 0.02);
            }
        }
        // [CANON] Noi heals: herself in a fight, and the family's and goons' wounds when it is over.
        if ((who == Who.NOI || who == Who.KIKURAGE) && tickCount % 40 == 0 && level() instanceof ServerLevel sl) {
            if (who == Who.NOI && getHealth() < getMaxHealth()) heal(3);
            for (PathfinderMob m : level().getEntitiesOfClass(PathfinderMob.class, getBoundingBox().inflate(10),
                    m -> m != this && m.getHealth() < m.getMaxHealth() && (m instanceof EnGoonEntity || m instanceof CastEntity c && c.who.kind == Kind.FAMILY))) {
                m.heal(4);
                sl.sendParticles(ParticleTypes.HEART, m.getX(), m.getEyeY() + 0.3, m.getZ(), 2, 0.3, 0.2, 0.3, 0);
            }
        }
    }

    /** Kikurage keeps close to En. */
    private final class FollowEnGoal extends Goal {
        @Nullable private CastEntity en;

        FollowEnGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            List<CastEntity> found = level().getEntitiesOfClass(CastEntity.class, getBoundingBox().inflate(16), c -> c.who == Who.EN);
            en = found.isEmpty() ? null : found.get(0);
            return en != null && distanceToSqr(en) > 9;
        }

        @Override
        public boolean canContinueToUse() {
            return en != null && en.isAlive() && distanceToSqr(en) > 4;
        }

        @Override
        public void tick() {
            if (en != null) {
                getLookControl().setLookAt(en);
                getNavigation().moveTo(en, 1.1D);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Talking
    // ---------------------------------------------------------------------------------------------------------------

    /** Original lines in each character's canon manner [RECON]. A line starting with '*' is an action. */
    private static String[] lines(Who who) {
        return switch (who) {
            case EN -> new String[]{"Business, or a favour? Either way it costs you.", "I'm making a film about my youth. You can be an extra. Or fertiliser.",
                    "Kneel when you petition. Then talk.", "Everyone in this city is a customer, a friend, or a mushroom.", "Kikurage, don't lick the guests."};
            case SHIN -> new String[]{"Noi, they're staring again.", "I cut people up. They live through it. Mostly they wish they hadn't.",
                    "Seen a man with a lizard's head? Big guy. Bad manners.", "The hammer's for when the magic's too kind.", "Boss says jump, we jump. Then we eat."};
            case NOI -> new String[]{"Shin! Look, a visitor!", "En's my cousin, so behave yourself.", "I heal people. Sometimes the same one twice in a job.",
                    "Gyoza after work. You coming?", "I nearly became a Devil once. Magic got me thrown out of the training."};
            case EBISU -> new String[]{"Huh? Who are you? Who am I?", "Fujita, there's a person here.", "I'm a cleaner! I clean... things.",
                    "Don't look at my mask. Look at my scythes.", "Kikurage likes me best."};
            case FUJITA -> new String[]{"Matsumura would have known what to say.", "I'm on important En Family business. Probably.", "Don't tell the Boss I was here.",
                    "Ebisu, stop wandering off!", "One day they'll make me a cleaner too."};
            case TURKEY -> new String[]{"Hold still. I'm measuring you for a doll.", "My dolls go looking for people. They always find them.",
                    "Supper's roasting. So am I, in this mask.", "The mittens stay on. Magic's hot work.", "Don't ask what's under the mask."};
            case JONSON -> new String[]{"Shocking!", "*Jonson clicks his human teeth together.", "*Jonson tilts his black head at you.", "Shocking!",
                    "*Jonson scuffs a ripped red sneaker on the ground."};
            case KIKURAGE -> new String[]{"*Kikurage pants, tongue out.", "*Kikurage wags its devil tail.", "*Kikurage sniffs you and loses interest."};
            case CHIDARUMA -> new String[]{"...Hm? Oh. A sorcerer. Or not. Whatever.", "I'm bored. Entertain me or go away.", "I made all of this. Mostly I sleep now.",
                    "The band practises tonight. Haru sings.", "Make a wish? Nah. You'd want something sensible."};
            case HARU -> new String[]{"My husband? Somewhere in the Hole, sulking.", "Mind the antlers.", "We play tonight. Chidaruma's on drums. Don't tell him he's off the beat.",
                    "Being a Devil's warmer than it looks. I keep the coats anyway.", "You've got young bones. Want to keep them?"};
            case DUSTON -> new String[]{"Welcome, welcome, nyaa.", "Noi was my best student, nyaa. Well, almost.", "These robes were white once, nyaa.",
                    "Wish for something stupid, nyaa. Those are the fun ones.", "Mind the stains, nyaa."};
            case MOROKU -> new String[]{"*Moroku says nothing. He tips his fedora.", "*Moroku looks you up and down, then away.", "*Moroku straightens his scarf. Silence."};
            case GURAGURA -> new String[]{"Woof. Kidding. Or am I.", "Shin used to walk me. Good hands, that one.", "Gravity's a joke if you're the one telling it.",
                    "Got anything greasy? Salty?", "Pat me and I'll flatten you."};
            case BEELZEBUB -> new String[]{"...", "A mask suits a sorcerer. I'll make yours. Not today.", "*Beelzebub turns a half-stitched mask over in his hands.",
                    "Quiet. I'm working."};
            case DEVIL -> new String[]{"Move along, sorcerer.", "The dead don't torment themselves.", "The shift's long and the rain's thick. Same as ever.",
                    "Salty, greasy and lots of it: that's a Devil's lunch.", "Wishing for something? Careful what you get."};
        };
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (getTarget() == player) return InteractionResult.PASS;
        if (!level().isClientSide) {
            String[] lines = lines(who);
            String line = lines[Math.floorMod(lineIndex++, lines.length)];
            String name = getCustomName() != null ? getCustomName().getString() : who.display;
            player.displayClientMessage(Component.literal(line.startsWith("*") ? line.substring(1) : name + ": \"" + line + "\""), false);
            getLookControl().setLookAt(player);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target instanceof Player p && (p.isCreative() || p.isSpectator())) target = null;
        if (who == Who.CHIDARUMA || who == Who.KIKURAGE) target = null;
        super.setTarget(target);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Look", look());
        if (hasRestriction()) {
            tag.putLong("Post", getRestrictCenter().asLong());
            tag.putInt("PostRadius", (int) getRestrictRadius());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(LOOK, tag.getInt("Look"));
        if (tag.contains("Post")) restrictTo(BlockPos.of(tag.getLong("Post")), tag.getInt("PostRadius"));
    }
}
