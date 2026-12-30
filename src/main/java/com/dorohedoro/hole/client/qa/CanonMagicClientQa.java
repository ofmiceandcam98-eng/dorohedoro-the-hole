package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterAttachments;
import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.character.CharacterProfile;
import com.dorohedoro.hole.character.MagicType;
import com.dorohedoro.hole.client.magic.CanonShapeClient;
import com.dorohedoro.hole.entity.CastEntity;
import com.dorohedoro.hole.entity.TurkeyDollEntity;
import com.dorohedoro.hole.item.SeveredLimbItem;
import com.dorohedoro.hole.magic.OtherMagicMechanics;
import com.dorohedoro.hole.magic.SmokeAttachments;
import com.dorohedoro.hole.magic.SmokeEngine;
import com.dorohedoro.hole.magic.SmokeNetwork;
import com.dorohedoro.hole.magic.SmokeSkill;
import com.dorohedoro.hole.magic.SmokeState;
import com.dorohedoro.hole.magic.canon.CanonMagicItems;
import com.dorohedoro.hole.magic.canon.CanonStatus;
import com.dorohedoro.hole.magic.canon.CanonStatus.Kind;
import com.dorohedoro.hole.magic.canon.SmokeBoost;
import com.dorohedoro.hole.registry.ModEntities;
import com.dorohedoro.hole.registry.ModItems;
import com.dorohedoro.hole.registry.ModWearables;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Every canon technique in the real client ({@code -Pqa_mode=canonmagic}): for each one the player becomes a sorcerer
 * of that type, the technique is equipped in slot 1 and cast through {@code SmokeEngine.cast}, exactly as the cast key
 * does, at a target set up for it on a grass platform high in the sky. Each step logs PASS or FAIL: the cast must go
 * through (its cooldown starts) and its effect must be there. Then the smoke goods, masks and Risu's death curse.
 * Delete {@code runs/qaclient/saves/clientqa-<seed>} first. Screenshots are {@code qa-canon-*.png}.
 */
final class CanonMagicClientQa {
    private CanonMagicClientQa() {}

    private static final int Y = 200;
    private static final int FIRST = 80;
    /** Ticks from a step's start to its cast. */
    private static final int CAST = 8;

    private static int bx, bz;
    private static final List<Step> STEPS = new ArrayList<>();
    private static int[] starts;
    private static int end;

    // Server-side state of the running step.
    private static LivingEntity target;
    private static Vec3 stand;
    private static boolean castOk;
    private static int smokeBefore;
    private static final Map<String, Object> MEMO = new java.util.HashMap<>();
    private static int passed, failed;

    interface Act { void run(ServerLevel level, ServerPlayer p); }

    static final class Step {
        final String name;
        @org.jetbrains.annotations.Nullable final SmokeSkill skill;
        String target = "minecraft:husk";
        double dist = 4;
        float health = -1;
        float pitch = Float.NaN;
        boolean keep, focused;
        Act setup = (l, p) -> {};
        Act castAction;
        BiPredicate<ServerLevel, ServerPlayer> check = (l, p) -> true;
        String detail = "";
        int wait = 12;
        String shot;
        int shotAt = 10;
        CameraType camera = CameraType.FIRST_PERSON;
        boolean gui;

        Step(String name, SmokeSkill skill) { this.name = name; this.skill = skill; }
        Step at(String id, double d) { target = id; dist = d; return this; }
        Step none() { target = null; return this; }
        Step weak(float h) { health = h; return this; }
        Step look(float p) { pitch = p; return this; }
        Step keep() { keep = true; return this; }
        Step setup(Act a) { setup = a; return this; }
        Step instead(Act a) { castAction = a; return this; }
        Step check(String what, BiPredicate<ServerLevel, ServerPlayer> c) { detail = what; check = c; return this; }
        Step waits(int t) { wait = t; return this; }
        Step shot(String file, int at, CameraType cam) { shot = file; shotAt = at; camera = cam; return this; }
        Step shot(String file) { return shot(file, 10, CameraType.FIRST_PERSON); }
        Step gui() { gui = true; return this; }
        int length() { return CAST + Math.max(wait, shot == null ? 0 : shotAt) + 6; }
    }

    private static Step s(SmokeSkill skill) { Step st = new Step(skill.id(), skill); STEPS.add(st); return st; }
    private static Step extra(String name) { Step st = new Step(name, null); st.target = null; STEPS.add(st); return st; }

    private static void build() {
        if (!STEPS.isEmpty()) return;
        CameraType back = CameraType.THIRD_PERSON_BACK, front = CameraType.THIRD_PERSON_FRONT;
        // ---- Body -----------------------------------------------------------------------------------------------
        s(SmokeSkill.INSECT_GRAFT).check("target slowed", (l, p) -> target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN));
        s(SmokeSkill.SWARM).at("minecraft:husk", 6).check("bees summoned", (l, p) -> count(l, Bee.class) >= 3).shot("canon-swarm", 25, CameraType.FIRST_PERSON);
        s(SmokeSkill.INSECT_HYBRID).none().check("hybrid status", (l, p) -> CanonStatus.has(p, Kind.INSECT_HYBRID));
        s(SmokeSkill.BORROWED_SHAPE).at("minecraft:cow", 4).check("shape of a cow, seen by the client", (l, p) -> CanonStatus.has(p, Kind.SHAPE)
                && "minecraft:cow".equals(CanonStatus.get(p, Kind.SHAPE).data)).waits(16).shot("canon-borrowed-shape", 14, front);
        s(SmokeSkill.BEAST_SHAPE).none().check("beast status", (l, p) -> CanonStatus.has(p, Kind.BEAST)).shot("canon-beast-shape", 14, back);
        s(SmokeSkill.PERFECT_COPY).check("perfect copy", (l, p) -> CanonStatus.has(p, Kind.PERFECT_COPY));
        s(SmokeSkill.MUSCLE_AUGMENTATION).none().check("strength", (l, p) -> p.hasEffect(MobEffects.DAMAGE_BOOST));
        s(SmokeSkill.STRENGTHENING).none().check("strengthened", (l, p) -> CanonStatus.has(p, Kind.STRENGTHENED));
        s(SmokeSkill.SUPERHUMAN_THROW).at("minecraft:husk", 2).check("thrown away", (l, p) -> target.distanceTo(p) > 4);
        s(SmokeSkill.LONG_ARM).none().check("long arm", (l, p) -> p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE) > 3.1);
        s(SmokeSkill.STRETCH_GRAB).at("minecraft:husk", 7).check("pulled in", (l, p) -> target.distanceTo(p) < 6);
        s(SmokeSkill.STRETCH_LASH).at("minecraft:husk", 6).check("hurt", (l, p) -> hurt(target)).shot("canon-stretch-lash", 3, CameraType.FIRST_PERSON);
        s(SmokeSkill.LIFT_OFF).none().check("launched into the air", (l, p) -> p.getY() > Y + 1.5);
        s(SmokeSkill.FREE_FLIGHT).none().check("flying", (l, p) -> CanonStatus.has(p, Kind.FLYING) && p.mayFly() && p.getAbilities().flying);
        s(SmokeSkill.SKYBORNE).none().check("airborne", (l, p) -> p.getY() > Y + 1 || p.mayFly() && p.getAbilities().flying);
        s(SmokeSkill.SMOKE_CARPET).none().check("carpet under", (l, p) -> CanonStatus.has(p, Kind.CARPET) || CanonStatus.has(p, Kind.GLIDE))
                .waits(24).shot("canon-smoke-carpet", 22, back);
        s(SmokeSkill.CARPET_RIDE).none().check("riding", (l, p) -> CanonStatus.has(p, Kind.CARPET) && p.mayFly() && p.getAbilities().flying);
        s(SmokeSkill.TAXI).none();
        s(SmokeSkill.SHRINK).none().check("smaller", (l, p) -> p.getAttributeValue(Attributes.SCALE) < 1);
        s(SmokeSkill.REDUCE).check("target smaller", (l, p) -> target.getAttributeValue(Attributes.SCALE) < 1).shot("canon-reduce", 12, CameraType.FIRST_PERSON);
        s(SmokeSkill.POCKET_SIZE).none().check("pocket size", (l, p) -> p.getAttributeValue(Attributes.SCALE) < .5);
        s(SmokeSkill.ENLARGE).none().check("bigger", (l, p) -> p.getAttributeValue(Attributes.SCALE) > 1).shot("canon-enlarge", 12, front);
        s(SmokeSkill.GIANT_GROWTH).none().setup((l, p) -> {
            for (int i = -1; i <= 1; i++) l.setBlockAndUpdate(new BlockPos(bx + 4 * i, Y, bz + 6), Blocks.OAK_SAPLING.defaultBlockState());
        }).check("saplings grew into trees", (l, p) -> !l.getBlockState(new BlockPos(bx, Y, bz + 6)).is(Blocks.OAK_SAPLING)).look(15)
                .shot("canon-giant-growth", 12, CameraType.FIRST_PERSON);
        s(SmokeSkill.ENLARGE_ALLY).none().check("ally bigger", (l, p) -> p.getAttributeValue(Attributes.SCALE) > 1);
        s(SmokeSkill.HEAVY_BALL_THROW).at("minecraft:husk", 7).check("hurt", (l, p) -> hurt(target));
        s(SmokeSkill.ANCHOR).none().check("anchored", (l, p) -> CanonStatus.has(p, Kind.ANCHOR));
        s(SmokeSkill.CRUSHING_WEIGHT).check("crushed", (l, p) -> hurt(target) || CanonStatus.has(target, Kind.HEAVY));
        s(SmokeSkill.FLASH_STEP).at("minecraft:husk", 7).check("stepped", (l, p) -> p.position().distanceTo(stand) > 3);
        s(SmokeSkill.LIGHT_SPEED).none().check("light speed", (l, p) -> CanonStatus.has(p, Kind.LIGHT_SPEED));
        s(SmokeSkill.AFTERIMAGE).at("minecraft:husk", 6).waits(30);
        s(SmokeSkill.LIFT).check("lifted", (l, p) -> target.getY() > Y + .5 || CanonStatus.has(target, Kind.WEIGHTLESS)).waits(8)
                .shot("canon-lift", 7, CameraType.FIRST_PERSON);
        s(SmokeSkill.GRAVITY_SLAM).at("minecraft:husk", 5).check("slammed", (l, p) -> hurt(target)).waits(40);
        s(SmokeSkill.WEIGHTLESS).none().check("weightless", (l, p) -> CanonStatus.has(p, Kind.WEIGHTLESS));
        // ---- Mind -----------------------------------------------------------------------------------------------
        s(SmokeSkill.NEW_FACE).none().check("new face", (l, p) -> CanonStatus.has(p, Kind.NEW_FACE));
        s(SmokeSkill.STRANGERS_FACE).at("minecraft:villager", 5);
        s(SmokeSkill.RESHAPE_FACE);
        s(SmokeSkill.SMOKE_CLAMP).check("clamped", (l, p) -> CanonStatus.has(target, Kind.CLAMPED));
        s(SmokeSkill.OUTPUT_SURGE).none();
        s(SmokeSkill.SUPPRESSION_FIELD).none().check("field", (l, p) -> CanonStatus.has(p, Kind.SUPPRESSION_FIELD));
        s(SmokeSkill.VANISH).none().check("invisible", (l, p) -> p.isInvisible() || p.hasEffect(MobEffects.INVISIBILITY));
        s(SmokeSkill.HIDE_ANOTHER).check("it forgets you", (l, p) -> CanonStatus.has(target, Kind.CHARMED));
        s(SmokeSkill.DEMATERIALIZE).none().setup((l, p) -> fill(l, bx - 2, Y, bz + 2, bx + 2, Y + 2, bz + 2, Blocks.STONE_BRICKS))
                .check("through the wall", (l, p) -> p.getZ() > bz + 3 || CanonStatus.has(p, Kind.DEMATERIALIZED)).look(0);
        s(SmokeSkill.SLEEPING_DRAFT).check("asleep", (l, p) -> CanonStatus.has(target, Kind.ASLEEP)).shot("canon-sleeping-draft", 12, CameraType.FIRST_PERSON);
        s(SmokeSkill.CALMING_HAZE).at("minecraft:husk", 5).check("calmed to sleep", (l, p) -> CanonStatus.has(target, Kind.ASLEEP));
        s(SmokeSkill.DEEP_SLEEP).check("deep sleep", (l, p) -> CanonStatus.has(target, Kind.DEEP_SLEEP));
        s(SmokeSkill.ERASE_TRACE).none().check("trace erased", (l, p) -> CanonStatus.has(p, Kind.ERASED_TRACE));
        s(SmokeSkill.ERASE_SHOT).none().setup((l, p) -> {
            for (int i = 0; i < 3; i++) {
                var arrow = new net.minecraft.world.entity.projectile.Arrow(EntityType.ARROW, l);
                arrow.moveTo(bx - 1.5 + i * 1.5, Y + 1.5, bz + 4.5, 0, 0);
                l.addFreshEntity(arrow);
            }
        }).check("arrows erased", (l, p) -> count(l, net.minecraft.world.entity.projectile.AbstractArrow.class) == 0);
        s(SmokeSkill.ELIMINATION).weak(4).check("erased", (l, p) -> !target.isAlive()).shot("canon-elimination", 4, CameraType.FIRST_PERSON);
        s(SmokeSkill.BROKEN_CLONE).none().check("a clone", (l, p) -> count(l, ArmorStand.class) == 1);
        s(SmokeSkill.CLONE_CROWD).none().check("three clones", (l, p) -> count(l, ArmorStand.class) == 3).waits(20).shot("canon-clone-crowd", 18, back);
        s(SmokeSkill.CLONE_SWAP).none().keep().check("swapped with a clone", (l, p) -> p.position().distanceTo(stand) > 1.5);
        s(SmokeSkill.HEAR_INTENT);
        s(SmokeSkill.WHISPER);
        s(SmokeSkill.COMMAND).setup((l, p) -> spawn(l, "minecraft:pig", bx + 2.5, bz + 5.5, -1)).check("turned on the pig", (l, p) -> CanonStatus.has(target, Kind.CHARMED) &&
                ((Mob) target).getTarget() instanceof net.minecraft.world.entity.animal.Pig);
        s(SmokeSkill.FORESIGHT).none().check("foresight", (l, p) -> CanonStatus.has(p, Kind.FORESIGHT));
        s(SmokeSkill.DANGER_SENSE).none().check("danger sense", (l, p) -> CanonStatus.has(p, Kind.DANGER_SENSE));
        s(SmokeSkill.READ_THE_FUTURE).none().check("reads the future", (l, p) -> CanonStatus.has(p, Kind.READ_FUTURE));
        s(SmokeSkill.CHARM).check("charmed", (l, p) -> CanonStatus.has(target, Kind.CHARMED)).shot("canon-charm", 12, CameraType.FIRST_PERSON);
        s(SmokeSkill.CAPTIVATE).at("minecraft:husk", 5);
        s(SmokeSkill.ENTHRALL).check("enthralled", (l, p) -> CanonStatus.has(target, Kind.CHARMED) || ((Mob) target).getTarget() != p);
        // ---- Matter ---------------------------------------------------------------------------------------------
        s(SmokeSkill.DISSOLVE_ARMOR).setup((l, p) -> target.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE)))
                .check("armor eaten", (l, p) -> target.getItemBySlot(EquipmentSlot.CHEST).isEmpty() || target.getItemBySlot(EquipmentSlot.CHEST).isDamaged());
        s(SmokeSkill.CORROSION).check("corroding", (l, p) -> CanonStatus.has(target, Kind.CORRODING));
        s(SmokeSkill.DISSOLVE_GROUND).none().look(35).check("ground dissolved", (l, p) -> holes(l) > 0).shot("canon-dissolve-ground", 10, CameraType.FIRST_PERSON);
        s(SmokeSkill.PIE_TOUCH).at("minecraft:husk", 2).weak(5).check("baked into pie", (l, p) -> !target.isAlive() && items(l, ModItems.MEAT_PIE.get()) > 0)
                .shot("canon-pie-touch", 6, CameraType.FIRST_PERSON);
        s(SmokeSkill.PIE_SHOT).at("minecraft:cow", 6).weak(4).check("baked into pie", (l, p) -> !target.isAlive() && items(l, ModItems.MEAT_PIE.get()) > 0);
        s(SmokeSkill.BAKE);
        s(SmokeSkill.SMOKE_CHARGE).at("minecraft:husk", 7).check("blasted", (l, p) -> hurt(target)).shot("canon-smoke-charge", 3, CameraType.FIRST_PERSON);
        s(SmokeSkill.DELAYED_CHARGE).check("bursts later", (l, p) -> hurt(target)).waits(80);
        s(SmokeSkill.VOLLEY).at("minecraft:husk", 7).check("hit", (l, p) -> hurt(target)).waits(30);
        s(SmokeSkill.ROTTING_GRIP).at("minecraft:husk", 2).check("rotting", (l, p) -> CanonStatus.has(target, Kind.ROTTING));
        s(SmokeSkill.COMPOST).none().setup((l, p) -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ROTTEN_FLESH, 8)))
                .check("bone meal", (l, p) -> p.getInventory().countItem(Items.BONE_MEAL) > 0);
        s(SmokeSkill.ROT_AWAY).check("hurt", (l, p) -> hurt(target));
        s(SmokeSkill.TURN_OUT_POCKETS).at("minecraft:husk", 2).setup((l, p) -> target.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD)))
                .check("dropped its sword", (l, p) -> target.getMainHandItem().isEmpty());
        s(SmokeSkill.EVERT).check("everted", (l, p) -> CanonStatus.has(target, Kind.EVERTED));
        s(SmokeSkill.FULL_EVERSION).check("hurt", (l, p) -> hurt(target));
        s(SmokeSkill.WATER_LASH).check("hurt", (l, p) -> hurt(target)).shot("canon-water-lash", 4, CameraType.FIRST_PERSON);
        s(SmokeSkill.PART_THE_WATERS).none().look(20).setup((l, p) -> pool(l)).check("a dry path through the pool", (l, p) ->
                l.getBlockState(new BlockPos(bx, Y - 1, bz + 6)).isAir()).waits(20).shot("canon-part-the-waters", 18, CameraType.FIRST_PERSON);
        s(SmokeSkill.EVAPORATE).none().setup((l, p) -> pool(l)).check("the near end of the pool boiled off", (l, p) -> water(l) <= 100);
        s(SmokeSkill.CRITTER).check("turned into a critter", (l, p) -> !target.isAlive() && critters(l) > 0).shot("canon-critter", 12, CameraType.FIRST_PERSON);
        s(SmokeSkill.MASS_PRANK).at("minecraft:husk", 5).check("pranked", (l, p) -> critters(l) > 0);
        s(SmokeSkill.LASTING_CHANGE).check("changed", (l, p) -> !target.isAlive());
        s(SmokeSkill.MEND_ITEM).none().setup((l, p) -> {
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            sword.setDamageValue(200);
            p.setItemInHand(InteractionHand.MAIN_HAND, sword);
        }).check("sword mended", (l, p) -> p.getMainHandItem().getDamageValue() < 200);
        s(SmokeSkill.RESTORE_RUIN).none().setup((l, p) -> fill(l, bx + 2, Y, bz + 2, bx + 4, Y + 1, bz + 2, Blocks.CRACKED_STONE_BRICKS))
                .check("bricks whole", (l, p) -> l.getBlockState(new BlockPos(bx + 3, Y, bz + 2)).is(Blocks.STONE_BRICKS));
        s(SmokeSkill.FULL_RESTORATION).none().setup((l, p) -> {
            ItemStack chest = new ItemStack(Items.IRON_CHESTPLATE);
            chest.setDamageValue(150);
            p.setItemSlot(EquipmentSlot.CHEST, chest);
        }).check("worn chestplate mended", (l, p) -> p.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() < 150);
        s(SmokeSkill.JAM).setup((l, p) -> target.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD)))
                .check("jammed", (l, p) -> CanonStatus.has(target, Kind.JAMMED));
        s(SmokeSkill.WEAR_DOWN).setup((l, p) -> target.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET)))
                .check("worn down", (l, p) -> target.getItemBySlot(EquipmentSlot.HEAD).isEmpty() || target.getItemBySlot(EquipmentSlot.HEAD).isDamaged());
        s(SmokeSkill.DEFUSE).at("minecraft:creeper", 5).check("creeper defused", (l, p) -> CanonStatus.has(target, Kind.JAMMED));
        s(SmokeSkill.BLINK).none().look(5).check("blinked", (l, p) -> p.position().distanceTo(stand) > 3);
        s(SmokeSkill.RECALL_MARK).none().instead((l, p) -> {
            castNow(p, STEPS.get(current));
            clearCooldowns(p);
            p.connection.teleport(bx + 12.5, Y, bz + 0.5, 0, 0);
            castNow(p, STEPS.get(current));
        }).check("recalled to the mark", (l, p) -> p.position().distanceTo(stand) < 2);
        s(SmokeSkill.FAR_SIGHT).none();
        s(SmokeSkill.UNBINDING_RITE).setup((l, p) -> {
            p.getInventory().add(new ItemStack(ModItems.SMOKE_RESIDUE.get()));
            p.getInventory().add(new ItemStack(Items.AMETHYST_SHARD));
        }).check("rite under way, reagents spent", (l, p) -> CanonStatus.has(p, Kind.RITE) && p.getInventory().countItem(Items.AMETHYST_SHARD) == 0);
        s(SmokeSkill.DISPEL_FIELD).none();
        s(SmokeSkill.COUNTER_SMOKE).none().check("counter-smoke", (l, p) -> CanonStatus.has(p, Kind.COUNTER_SMOKE));
        s(SmokeSkill.DRAIN_LIFE).check("hurt", (l, p) -> hurt(target));
        s(SmokeSkill.DRAIN_SMOKE).at("dorohedoro:fujita", 4).setup((l, p) -> p.setData(SmokeAttachments.STATE, SmokeEngine.state(p).withSmoke(200))).check("drained a cast member's smoke", (l, p) -> SmokeEngine.state(p).smoke() > smokeBefore - 10);
        s(SmokeSkill.MAGIC_SPONGE).none().check("sponge", (l, p) -> CanonStatus.has(p, Kind.MAGIC_SPONGE));
        // ---- Life -----------------------------------------------------------------------------------------------
        s(SmokeSkill.COOKED_DOLL).at("minecraft:husk", 5).check("a doll", (l, p) -> count(l, TurkeyDollEntity.class) == 1).waits(20)
                .shot("canon-cooked-doll", 18, CameraType.FIRST_PERSON);
        s(SmokeSkill.SEEKER_DOLL).none().setup((l, p) -> {
            LivingEntity hurter = spawn(l, "minecraft:husk", bx + 0.5, bz + 9.5, -1);
            p.hurt(p.damageSources().mobAttack(hurter), 2.0f);
        }).check("a doll found whoever hurt you", (l, p) -> count(l, TurkeyDollEntity.class) == 1);
        s(SmokeSkill.DOLL_BANQUET).at("minecraft:husk", 5).check("three dolls", (l, p) -> count(l, TurkeyDollEntity.class) == 3);
        s(SmokeSkill.WHITE_BREATH).none().setup((l, p) -> {
            LivingEntity cow = spawn(l, "minecraft:cow", bx + 0.5, bz + 3.5, -1);
            cow.kill();
        }).check("the cow is back", (l, p) -> l.getEntitiesOfClass(Cow.class, arena(), c -> c.isAlive()
                && c.getPersistentData().getBoolean("dorohedoro:revived")).size() == 1).waits(16).shot("canon-white-breath", 14, CameraType.FIRST_PERSON);
        s(SmokeSkill.DEATHLESS_WATCH).none().instead((l, p) -> {
            castNow(p, STEPS.get(current));
            p.removeAllEffects();
            p.hurt(p.damageSources().generic(), 1000f);
        }).check("survived a deathblow", (l, p) -> p.isAlive() && p.getHealth() > 0);
        s(SmokeSkill.RAISE_THE_FALLEN).none().setup((l, p) -> {
            spawn(l, "minecraft:husk", bx - 1.5, bz + 4.5, -1).kill();
            spawn(l, "minecraft:husk", bx + 2.5, bz + 4.5, -1).kill();
        }).check("two rise", (l, p) -> l.getEntitiesOfClass(Mob.class, arena(), m -> m.isAlive()
                && m.getPersistentData().getBoolean("dorohedoro:revived")).size() >= 2).waits(16).shot("canon-raise-the-fallen", 14, CameraType.FIRST_PERSON);
        s(SmokeSkill.AGE_SHIFT).at("minecraft:cow", 4).check("a calf again", (l, p) -> ((Cow) target).isBaby());
        s(SmokeSkill.RIPEN).none().setup((l, p) -> {
            fill(l, bx - 2, Y - 1, bz + 2, bx + 2, Y - 1, bz + 3, Blocks.FARMLAND);
            fill(l, bx - 2, Y, bz + 2, bx + 2, Y, bz + 3, Blocks.WHEAT);
        }).check("wheat ripened", (l, p) -> l.getBlockState(new BlockPos(bx, Y, bz + 2)).getValue(CropBlock.AGE) > 0).look(30);
        s(SmokeSkill.LONG_LIFE).none().check("health boost", (l, p) -> p.hasEffect(MobEffects.HEALTH_BOOST));
        s(SmokeSkill.HOLD_STILL).none().check("held", (l, p) -> CanonStatus.has(p, Kind.HELD));
        s(SmokeSkill.QUICK_SUTURE).none().setup((l, p) -> {
            OtherMagicMechanics.removeLimb(p, OtherMagicMechanics.LEFT_ARM);
            for (ItemEntity drop : l.getEntitiesOfClass(ItemEntity.class, arena(), e -> e.getItem().getItem() instanceof SeveredLimbItem)) {
                p.setItemInHand(InteractionHand.OFF_HAND, drop.getItem().copy());
                drop.discard();
            }
        }).check("arm sewn back on", (l, p) -> OtherMagicMechanics.missingLimbs(p) == 0);
        s(SmokeSkill.OPERATING_THEATER).none().check("theater", (l, p) -> CanonStatus.has(p, Kind.OPERATING_THEATER)).shot("canon-operating-theater", 30, back).waits(32);
        s(SmokeSkill.EXORCISE).check("burned", (l, p) -> hurt(target)).shot("canon-exorcise", 6, CameraType.FIRST_PERSON);
        s(SmokeSkill.BANISHING_CIRCLE).at("minecraft:husk", 4).check("hurt", (l, p) -> hurt(target));
        s(SmokeSkill.EXORCISM_RITE).weak(6).check("laid to rest", (l, p) -> !target.isAlive());
        // ---- Time: Rewind. Five seconds of being a Time sorcerer, then a walk, then back. -----------------------
        extra("rewind_history").setup((l, p) -> become(p, SmokeSkill.REWIND)).waits(110);
        s(SmokeSkill.REWIND).none().keep().instead((l, p) -> {
            p.connection.teleport(bx + 10.5, Y, bz + 10.5, 0, 0);
            p.hurt(p.damageSources().generic(), 6.0f);
            castNow(p, STEPS.get(current));
        }).check("back where it stood five seconds ago", (l, p) -> p.position().distanceTo(stand) < 2);
        // ---- Smoke goods, masks, the death curse --------------------------------------------------------------
        extra("devil_mask").setup((l, p) -> {
            become(p, SmokeSkill.PIE_SHOT);
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModWearables.CAST_MASKS.get("noi").get()));
        }).check("Devil-made mask: cost x0.85, power x1.15", (l, p) -> Math.abs(SmokeBoost.costFactor(p) - .85) < 1e-6
                && Math.abs(SmokeBoost.powerFactor(p) - 1.15) < 1e-6);
        extra("store_mask").setup((l, p) -> {
            become(p, SmokeSkill.PIE_SHOT);
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModWearables.CAST_MASKS.get("fujita").get()));
        }).check("store mask: cost x0.95", (l, p) -> Math.abs(SmokeBoost.costFactor(p) - .95) < 1e-6);
        extra("black_powder").setup((l, p) -> {
            become(p, SmokeSkill.PIE_SHOT);
            ItemStack powder = new ItemStack(ModItems.BLACK_POWDER.get());
            p.setItemInHand(InteractionHand.MAIN_HAND, powder);
            powder.use(l, p, InteractionHand.MAIN_HAND);
        }).check("on the powder: cost x0.6, regen x3", (l, p) -> SmokeBoost.onPowder(p) && Math.abs(SmokeBoost.costFactor(p) - .6) < 1e-6
                && SmokeBoost.regen(p, 2) == 6);
        extra("coal_dust").setup((l, p) -> {
            become(p, SmokeSkill.PIE_SHOT);
            ItemStack fake = new ItemStack(ModItems.FAKE_BLACK_POWDER.get());
            p.setItemInHand(InteractionHand.MAIN_HAND, fake);
            fake.use(l, p, InteractionHand.MAIN_HAND);
        }).check("coal dust does nothing", (l, p) -> !SmokeBoost.onPowder(p));
        extra("smoke_assay").setup((l, p) -> {
            become(p, SmokeSkill.PIE_SHOT);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SMOKE_ASSAY.get()));
            p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.FAKE_BLACK_POWDER.get()));
            CanonMagicItems.assay(p, InteractionHand.MAIN_HAND, null);
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            CanonMagicItems.assay(p, InteractionHand.MAIN_HAND, null);
        }).gui().shot("canon-smoke-assay", 6, CameraType.FIRST_PERSON);
        extra("smoke_suppressant").setup((l, p) -> {
            become(p, SmokeSkill.PIE_SHOT);
            CanonStatus.add(p, Kind.FLYING, 400);
            ItemStack bottle = new ItemStack(ModItems.SMOKE_SUPPRESSANT.get());
            bottle.finishUsingItem(l, p);
            smokeBefore = SmokeEngine.state(p).smoke();
            SmokeEngine.cast(p, 0, false);
        }).check("magic washed off, casting stopped", (l, p) -> !CanonStatus.has(p, Kind.FLYING) && CanonStatus.castingBlocked(p)
                && SmokeEngine.state(p).smoke() == smokeBefore);
        extra("hud").setup((l, p) -> become(p, SmokeSkill.PIE_SHOT)).gui().shot("canon-hud", 8, CameraType.FIRST_PERSON);
        // Risu [CANON]: a Curse sorcerer's killer is hunted by the curse until a Devil's song (here, a jukebox) ends it.
        extra("death_curse").setup((l, p) -> {
            become(p, SmokeSkill.CURSE_MARK);
            p.removeAllEffects();
            LivingEntity killer = spawn(l, "minecraft:vindicator", bx + 0.5, bz + 3.5, -1);
            ((Mob) killer).setNoAi(true);
            MEMO.put("killer", killer);
            p.hurt(p.damageSources().mobAttack(killer), 1000f);
        }).check("the killer is cursed", (l, p) -> {
            LivingEntity killer = (LivingEntity) MEMO.get("killer");
            return killer.getPersistentData().contains("dorohedoro:death_curse_until") && killer.hasEffect(MobEffects.GLOWING);
        }).waits(70);
        extra("devils_song").setup((l, p) -> {
            LivingEntity killer = (LivingEntity) MEMO.get("killer");
            BlockPos box = killer.blockPosition().east(2);
            l.setBlockAndUpdate(box, Blocks.JUKEBOX.defaultBlockState());
            ItemStack disc = new ItemStack(Items.MUSIC_DISC_CAT);
            p.setItemInHand(InteractionHand.MAIN_HAND, disc);
            l.getBlockState(box).useItemOn(disc, l, p, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(box), Direction.UP, box, false));
        }).keep().check("the song lifts the curse", (l, p) ->
                !((LivingEntity) MEMO.get("killer")).getPersistentData().contains("dorohedoro:death_curse_until")).waits(70);
    }

    private static int current = -1;

    static void script(Minecraft mc, int t) {
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("fate", ""));
        if (t == 40) {
            closeScreen(mc);
            build();
            starts = new int[STEPS.size()];
            int at = FIRST;
            for (int i = 0; i < STEPS.size(); i++) { starts[i] = at; at += STEPS.get(i).length(); }
            end = at + 20;
            bx = (int) Math.floor(ClientQa.home.x) + 48;
            bz = (int) Math.floor(ClientQa.home.z) + 48;
            log("canon magic: " + STEPS.size() + " steps, about " + (end / 20) + " seconds");
            server(mc, (server, p) -> {
                run(p, "gamerule doDaylightCycle false");
                run(p, "gamerule doWeatherCycle false");
                run(p, "gamerule doMobSpawning false");
                run(p, "gamerule doImmediateRespawn true");
                run(p, "weather clear");
                run(p, "time set 6000");
                run(p, "gamemode survival @a");
                run(p, String.format(Locale.ROOT, "forceload add %d %d %d %d", bx - 16, bz - 8, bx + 16, bz + 24));
            });
        }
        if (starts == null) return;
        if (t == end) {
            log("canon magic: " + passed + " passed, " + failed + " failed");
            log("tour complete, quitting");
            mc.stop();
            return;
        }
        for (int i = 0; i < STEPS.size(); i++) {
            int rel = t - starts[i];
            if (rel < 0 || rel >= STEPS.get(i).length()) continue;
            Step st = STEPS.get(i);
            final int index = i;
            if (rel == 0) {
                current = i;
                mc.options.hideGui = !st.gui;
                mc.options.setCameraType(st.camera);
                if (mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)) closeScreen(mc);
                server(mc, (server, p) -> begin(server.overworld(), p, st));
            } else if (rel == 3) {
                server(mc, (server, p) -> aim(p));
            } else if (rel == CAST) {
                server(mc, (server, p) -> {
                    aim(p);
                    current = index;
                    smokeBefore = SmokeEngine.state(p).smoke();
                    if (st.skill == null) { castOk = true; return; }
                    if (st.castAction != null) st.castAction.run(server.overworld(), p);
                    else castNow(p, st);
                });
            } else if (rel == CAST + st.wait) {
                server(mc, (server, p) -> {
                    boolean ok;
                    String why = "";
                    try {
                        ok = castOk && st.check.test(server.overworld(), p);
                    } catch (RuntimeException failure) {
                        ok = false;
                        why = " (" + failure + ")";
                    }
                    if (!castOk) why = " (the cast was refused)" + why;
                    if (ok) passed++; else failed++;
                    log((ok ? "PASS " : "FAIL ") + "canon_" + st.name + ": " + (st.detail.isEmpty() ? "cast went through" : st.detail) + why);
                });
                if (st.skill == SmokeSkill.BORROWED_SHAPE && mc.player != null)
                    log("client draws the player as: '" + CanonShapeClient.shapeOf(mc.player.getId()) + "'");
            }
            if (st.shot != null && rel == CAST + st.shotAt) shot(mc, st.shot);
            if (mc.player != null && mc.player.isDeadOrDying() && rel > CAST) mc.player.respawn();
        }
    }

    // ---- Server-side helpers -----------------------------------------------------------------------------------------

    private static void begin(ServerLevel level, ServerPlayer p, Step st) {
        target = null;
        if (!st.keep) {
            for (Entity e : level.getEntities((Entity) null, arena().inflate(8), e -> !(e instanceof Player))) e.discard();
            fill(level, bx - 12, Y, bz - 6, bx + 12, Y + 14, bz + 20, Blocks.AIR);
            fill(level, bx - 12, Y - 2, bz - 6, bx + 12, Y - 2, bz + 20, Blocks.DIRT);
            fill(level, bx - 12, Y - 1, bz - 6, bx + 12, Y - 1, bz + 20, Blocks.GRASS_BLOCK);
        }
        CanonStatus.removeAll(p, k -> true);
        SmokeBoost.clearPowder(p);
        p.getPersistentData().remove("dorohedoro:smoke_suppressed_until");
        p.getInventory().clearContent();
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 60, 2, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60, 0, false, false));
        if (st.skill != null) become(p, st.skill);
        if (!st.keep) {
            p.setDeltaMovement(Vec3.ZERO);
            p.fallDistance = 0;
            p.connection.teleport(bx + 0.5, Y, bz + 0.5, 0, Float.isNaN(st.pitch) ? 0 : st.pitch);
            stand = new Vec3(bx + 0.5, Y, bz + 0.5);
        }
        if (st.target != null) {
            target = spawn(level, st.target, bx + 0.5, bz + 0.5 + st.dist, st.health);
            if (target instanceof Mob mob && mob instanceof net.minecraft.world.entity.monster.Enemy) mob.setTarget(p);
            if (target instanceof CastEntity) ((Mob) target).setNoAi(true);
        }
        st.setup.run(level, p);
        if (target != null) aim(p);
    }

    /** Makes {@code p} a sorcerer of {@code skill}'s type with it learned, in slot 1, and a full reserve. */
    private static void become(ServerPlayer p, SmokeSkill skill) {
        MagicType type = skill.magic();
        p.setData(CharacterAttachments.PROFILE, new CharacterProfile("sorcerer", type.id(), "", "fate", true, 1));
        PacketDistributor.sendToPlayer(p, new CharacterNetwork.Decision("sorcerer", type.id()));
        SmokeState s = new SmokeState(true, 300, 300, 10, 0, 0, SmokeState.blankSlots(), Map.of(), Map.of(), Map.of())
                .withStudy(skill.id(), 100).withMastery(skill.id(), 200).withSlot(0, skill.id());
        p.setData(SmokeAttachments.STATE, s);
        SmokeNetwork.sync(p);
    }

    private static void castNow(ServerPlayer p, Step st) {
        long now = p.level().getGameTime();
        SmokeEngine.cast(p, 0, st.focused);
        castOk = SmokeEngine.state(p).cooldowns().getOrDefault(st.skill.id(), 0L) > now;
        log("cast " + st.skill.id() + (castOk ? " went through" : " was refused") + ", smoke " + smokeBefore + " -> " + SmokeEngine.state(p).smoke());
    }

    private static void clearCooldowns(ServerPlayer p) {
        SmokeState s = SmokeEngine.state(p);
        p.setData(SmokeAttachments.STATE, new SmokeState(s.initialized(), s.smoke(), s.capacity(), s.rank(), s.experience(), s.preset(),
                s.slots(), s.study(), s.mastery(), Map.of()));
    }

    private static void aim(ServerPlayer p) {
        if (target == null || !target.isAlive()) return;
        Vec3 eye = p.getEyePosition(), at = target.getEyePosition();
        double dx = at.x - eye.x, dy = at.y - eye.y, dz = at.z - eye.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, pitch);
    }

    private static LivingEntity spawn(ServerLevel level, String id, double x, double z, float health) {
        Entity e = EntityType.byString(id).orElseThrow().create(level);
        if (!(e instanceof LivingEntity living)) throw new IllegalStateException(id + " is not alive");
        living.moveTo(x, Y, z, 180, 0);
        if (living instanceof Mob mob) mob.setPersistenceRequired();
        if (health > 0) living.setHealth(health);
        level.addFreshEntity(living);
        return living;
    }

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth() || e.hurtTime > 0;
    }

    private static AABB arena() { return new AABB(bx - 12, Y - 3, bz - 6, bx + 13, Y + 30, bz + 21); }

    private static int count(ServerLevel level, Class<? extends Entity> type) {
        return level.getEntitiesOfClass(type, arena(), Entity::isAlive).size();
    }

    private static int items(ServerLevel level, net.minecraft.world.item.Item item) {
        return level.getEntitiesOfClass(ItemEntity.class, arena(), e -> e.getItem().is(item)).size();
    }

    private static int critters(ServerLevel level) {
        return level.getEntitiesOfClass(LivingEntity.class, arena(), e -> e.isAlive() && e.getPersistentData().contains("dorohedoro:critter_of")).size();
    }

    private static int holes(ServerLevel level) {
        int n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(bx - 12, Y - 1, bz - 6, bx + 12, Y - 1, bz + 20)) if (level.getBlockState(pos).isAir()) n++;
        return n;
    }

    private static void pool(ServerLevel level) {
        fill(level, bx - 3, Y - 2, bz + 3, bx + 3, Y - 1, bz + 10, Blocks.WATER);
    }

    private static int water(ServerLevel level) {
        int n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(bx - 3, Y - 2, bz + 3, bx + 3, Y - 1, bz + 10)) if (level.getBlockState(pos).is(Blocks.WATER)) n++;
        return n;
    }

    private static void fill(ServerLevel level, int x0, int y0, int z0, int x1, int y1, int z1, net.minecraft.world.level.block.Block block) {
        var state = block.defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) level.setBlock(pos, state, 2);
    }

    private static void run(ServerPlayer p, String command) {
        p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    private static void server(Minecraft mc, BiConsumer<MinecraftServer, ServerPlayer> action) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        var id = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) return;
            try {
                action.accept(server, player);
            } catch (RuntimeException failure) {
                log("FAIL canon step threw: " + failure);
                com.dorohedoro.hole.Dorohedoro.LOGGER.error("canon QA step", failure);
            }
        });
    }
}
