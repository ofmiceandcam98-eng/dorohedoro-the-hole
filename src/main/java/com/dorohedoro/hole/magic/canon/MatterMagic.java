package com.dorohedoro.hole.magic.canon;

import com.dorohedoro.hole.magic.OtherMagicMechanics;
import com.dorohedoro.hole.magic.SmokeEngine;
import com.dorohedoro.hole.magic.canon.CanonMagic.Cast;
import com.dorohedoro.hole.magic.canon.CanonStatus.Entry;
import com.dorohedoro.hole.magic.canon.CanonStatus.Kind;
import com.dorohedoro.hole.registry.ModItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Magic worked on things, blocks and gear: Dissolving [CANON name], Meat pie [CANON: Fukuyama; what his smoke touches
 * becomes a meat pie of about its size], Explosive [CANON: Baku's fist-sized charges burst on contact or after a
 * moment; the Devil Toga], Rot [CANON: Fuu rotted Fujita's arm with a handshake], Inside-out [CANON: Chaker wears his
 * organs like a coat], Liquid manipulation and Evaporation [CANON: the Devils Beach and Tarara], Transformation [CANON:
 * the Devil Duston turns creatures into critters], Restoration [CANON: the Devil Swamp], Sabotage [CANON: the Devil
 * Fang], Teleportation and clairvoyance [CANON: Asu], Dispelling [CANON: Chota's long ritual with rare ingredients, the
 * only way to undo magic short of the caster's death] and Absorption [CANON: the Devils Hakamori and Gaki].
 *
 * <p>The directive holds here: Restoration makes no ore, Dispelling never destroys a structure or an inventory, and
 * nothing a technique changes in the world drops items it did not have.
 */
final class MatterMagic {
    private MatterMagic() {}

    private static final String JAMMED_ITEM = "dorohedoro:jammed_item";
    private static final String JAMMED_KEEP = "dorohedoro:jammed_keep";
    private static final String CRITTER_OF = "dorohedoro:critter_of";
    private static final String CRITTER_UNTIL = "dorohedoro:critter_until";
    private static final String MARK = "dorohedoro:recall_mark";
    private static final Map<String, Long> JAMMED_SPAWNERS = new HashMap<>();
    private static final Set<Entity> CRITTERS = new HashSet<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(MatterMagic::spawn);
        NeoForge.EVENT_BUS.addListener(MatterMagic::joined);
        NeoForge.EVENT_BUS.addListener(MatterMagic::died);
        NeoForge.EVENT_BUS.addListener(MatterMagic::drops);
        NeoForge.EVENT_BUS.addListener(MatterMagic::experience);
        NeoForge.EVENT_BUS.addListener(MatterMagic::tick);
    }

    static boolean apply(Cast c) {
        ServerPlayer p = c.p();
        ServerLevel level = c.level();
        LivingEntity t = c.target();
        int d = c.duration();
        switch (c.skill()) {
            // DISSOLVING
            case DISSOLVE_ARMOR -> {
                c.hit(t, 2.5f);
                CanonMagic.wearArmor(t, (int) ((20 + c.mastery() / 20) * (c.focused() ? 1.5 : 1)));
                CanonVisuals.melt(level, t.position().add(0, t.getBbHeight() * .5, 0));
            }
            case CORROSION -> {
                c.hit(t, 2.0f);
                CanonStatus.add(t, Kind.CORRODING, d, c.focused() ? 1 : 0, p.getUUID(), "", 0);
            }
            case DISSOLVE_GROUND -> {
                Vec3 aim = SmokeEngine.aimedImpact(p, 14);
                BlockPos center = BlockPos.containing(aim.add(p.getLookAngle().scale(.3)));
                int r = c.focused() ? 2 : 1, dissolved = 0;
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
                    BlockState state = level.getBlockState(pos);
                    if (!state.is(BlockTags.MINEABLE_WITH_SHOVEL) || state.hasBlockEntity() || state.getDestroySpeed(level, pos) > 1.0f
                            || state.getDestroySpeed(level, pos) < 0 || !CanonMagic.mayChange(p, level, pos)) continue;
                    level.removeBlock(pos, false);
                    dissolved++;
                    if (dissolved % 3 == 0) CanonVisuals.melt(level, Vec3.atCenterOf(pos));
                }
                if (dissolved == 0) return c.fail("Nothing soft enough to dissolve there.");
                level.playSound(null, center, SoundEvents.GRAVEL_BREAK, SoundSource.PLAYERS, 1, .6f);
            }
            // MEAT PIE
            case PIE_TOUCH -> pie(c, t, 8 + c.mastery() / 100f, .4f);
            case PIE_SHOT -> pie(c, t, 12 + c.mastery() / 80f, .5f);
            case BAKE -> {
                int n = 0;
                for (LivingEntity e : c.enemies(6)) {
                    if (pie(c, e, 12 + c.mastery() / 80f, .5f)) n++;
                }
                if (n == 0) c.say("Nothing here was weak enough to bake.");
            }
            // EXPLOSIVE
            case SMOKE_CHARGE -> burst(c, aim(c, 16), 2.5, 5.0f, 300, 1.0f);
            case DELAYED_CHARGE -> {
                LivingEntity stuck = SmokeEngine.selectTarget(p, 14);
                Vec3 at = stuck != null ? stuck.position() : SmokeEngine.aimedImpact(p, 14);
                level.sendParticles(CanonVisuals.EMBER, at.x, at.y + .5, at.z, 12, .15, .15, .15, 0);
                CanonSummons.later(level, 60, () -> {
                    Vec3 where = stuck != null && stuck.isAlive() ? stuck.position().add(0, stuck.getBbHeight() * .5, 0) : at;
                    burst(c, where, 3.5, 7.0f, 200, 1.6f);
                });
                c.say(stuck != null ? "The charge sticks to " + stuck.getName().getString() + "." : "The charge sticks where you aimed.");
            }
            case VOLLEY -> {
                for (int i = -1; i <= 1; i++) {
                    Vec3 dir = p.getLookAngle().yRot((float) Math.toRadians(12 * i));
                    Vec3 from = p.getEyePosition(), to = from.add(dir.scale(16));
                    var hit = level.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                            net.minecraft.world.level.ClipContext.Fluid.NONE, p));
                    Vec3 land = hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK ? hit.getLocation() : to;
                    for (LivingEntity e : c.enemies(16))
                        if (BodyMagic.distanceToLine(e.position().add(0, e.getBbHeight() * .5, 0), from, land) < 1.0) { land = e.position(); break; }
                    final Vec3 shot = land;
                    CanonSummons.later(level, 2 + (i + 1) * 3, () -> burst(c, shot, 2.5, 4.5f, 300, 1.0f));
                }
            }
            // ROT
            case ROTTING_GRIP -> {
                c.hit(t, 3.5f);
                c.give(t, MobEffects.HUNGER, d, 1);
                c.give(t, MobEffects.WITHER, 60, 0);
                CanonMagic.wearArmor(t, 15);
                CanonStatus.add(t, Kind.ROTTING, 100, 0, p.getUUID(), "", 0);
            }
            case COMPOST -> { if (!compost(c)) return c.fail("Hold plants or flesh to rot."); }
            case ROT_AWAY -> {
                for (LivingEntity e : c.enemies(5)) {
                    if (!c.hit(e, 4.0f)) continue;
                    c.give(e, MobEffects.WITHER, d / 2, 1);
                    c.give(e, MobEffects.HUNGER, d, 1);
                    CanonMagic.wearArmor(e, 25);
                    CanonVisuals.rot(level, e.position().add(0, e.getBbHeight() * .5, 0));
                }
            }
            // INSIDE-OUT
            case TURN_OUT_POCKETS -> {
                c.hit(t, 2.0f);
                if (!turnOut(c, t)) c.say("It had nothing to turn out.");
            }
            case EVERT -> {
                c.hit(t, 3.0f);
                CanonStatus.add(t, Kind.EVERTED, d);
            }
            case FULL_EVERSION -> {
                c.hit(t, 9.0f);
                CanonStatus.add(t, Kind.EVERTED, d);
                CanonStatus.add(t, Kind.BLEEDING, 100, 0, p.getUUID(), "", 0);
            }
            // LIQUID
            case WATER_LASH -> {
                c.hit(t, t.isSensitiveToWater() ? 6.0f : 3.0f);
                t.clearFire();
                p.clearFire();
                CanonVisuals.splash(level, t.position().add(0, t.getBbHeight() * .5, 0));
                BlockPos at = t.blockPosition();
                for (BlockPos pos : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 2, 2)))
                    if (level.getBlockState(pos).is(BlockTags.FIRE) && CanonMagic.mayChange(p, level, pos)) level.removeBlock(pos, false);
            }
            case PART_THE_WATERS -> { if (!partWaters(c)) return c.fail("No water ahead to part."); }
            case EVAPORATE -> { if (!evaporate(c)) return c.fail("No water or lava near you."); }
            // TRANSFORMATION
            case CRITTER -> { if (!critter(c, t, c.focused() ? 1800 : 1200, false)) return c.fail("It resists the change."); }
            case MASS_PRANK -> {
                int n = 0;
                for (LivingEntity e : c.enemies(6)) if (n < 6 && critter(c, e, 1200, false)) n++;
                if (n == 0) return c.fail("Nothing near you would change.");
            }
            case LASTING_CHANGE -> { if (!critter(c, t, 0, true)) return c.fail("It resists the change."); }
            // RESTORATION
            case MEND_ITEM -> {
                ItemStack held = p.getMainHandItem();
                if (!held.isDamaged()) return c.fail("Hold something worn to restore it.");
                mend(held, .10 + c.mastery() / 5000.0, c.focused());
                CanonVisuals.restore(level, p.position().add(0, 1, 0));
            }
            case RESTORE_RUIN -> { if (!restoreRuin(c)) return c.fail("Nothing ruined near you."); }
            case FULL_RESTORATION -> {
                int n = 0;
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    ItemStack gear = p.getItemBySlot(slot);
                    if (gear.isDamaged()) { mend(gear, .25, c.focused()); n++; }
                }
                if (n == 0) return c.fail("Nothing you wear or hold is worn.");
                CanonVisuals.restore(level, p.position().add(0, 1, 0));
            }
            // SABOTAGE
            case JAM -> jam(c, t, d * 2);
            case WEAR_DOWN -> {
                c.hit(t, 2.0f);
                int wear = 30 + c.mastery() / 20;
                CanonMagic.wearArmor(t, wear);
                ItemStack weapon = t.getMainHandItem();
                if (weapon.isDamageableItem()) weapon.hurtAndBreak(wear, t, EquipmentSlot.MAINHAND);
            }
            case DEFUSE -> { if (!defuse(c)) return c.fail("Nothing near you to defuse."); }
            // TELEPORTATION
            case BLINK -> {
                Vec3 aim = SmokeEngine.aimedImpact(p, c.focused() ? 24 : 16);
                Vec3 to = CanonMagic.standAt(level, BlockPos.containing(aim.subtract(p.getLookAngle().scale(.6))));
                if (to == null) return c.fail("No room to land there.");
                CanonVisuals.afterimage(level, p.position(), to);
                p.teleportTo(to.x, to.y, to.z);
                p.fallDistance = 0;
            }
            case RECALL_MARK -> { if (!recall(c)) return false; }
            case FAR_SIGHT -> farSight(c);
            // DISPELLING
            case UNBINDING_RITE -> {
                LivingEntity subject = t != null ? t : c.hasAlly() ? c.ally() : p;
                if (!p.isCreative()) {
                    int residue = p.getInventory().findSlotMatchingItem(new ItemStack(ModItems.SMOKE_RESIDUE.get()));
                    int shard = p.getInventory().findSlotMatchingItem(new ItemStack(Items.AMETHYST_SHARD));
                    if (residue < 0 || shard < 0) return c.fail("The rite needs smoke residue and an amethyst shard.");
                    p.getInventory().getItem(residue).shrink(1);
                    p.getInventory().getItem(shard).shrink(1);
                }
                CanonStatus.add(p, Kind.RITE, 60, 0, subject.getUUID(),
                        p.getX() + "," + p.getY() + "," + p.getZ(), 0);
                c.say("The rite begins. Hold still.");
            }
            case DISPEL_FIELD -> {
                double r = 8;
                int undone = OtherMagicMechanics.dispelNear(level, p.position(), r);
                for (LivingEntity e : c.enemies(r)) {
                    undone += CanonStatus.removeAll(e, Kind::blessing);
                    for (MobEffectInstance effect : new ArrayList<>(e.getActiveEffects()))
                        if (effect.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) { e.removeEffect(effect.getEffect()); undone++; }
                }
                c.say(undone == 0 ? "No magic here to undo." : "The smoke here comes undone.");
            }
            case COUNTER_SMOKE -> CanonStatus.add(p, Kind.COUNTER_SMOKE, c.focused() ? 600 : 400);
            // ABSORPTION
            case DRAIN_LIFE -> {
                float before = t.getHealth();
                c.hit(t, 3.0f);
                float taken = Math.max(0, before - t.getHealth());
                p.heal(taken * .6f + .5f);
                CanonVisuals.drain(level, t.position().add(0, t.getBbHeight() * .5, 0), p.position().add(0, 1, 0));
            }
            case DRAIN_SMOKE -> {
                int drained = 0;
                if (t instanceof ServerPlayer other && SmokeEngine.innate(other) != null) {
                    int take = Math.min(SmokeEngine.state(other).smoke(), c.focused() ? 30 : 20);
                    SmokeEngine.spend(other, take);
                    drained = take;
                } else if (t instanceof com.dorohedoro.hole.entity.CastEntity) {
                    drained = 12;
                }
                if (drained == 0) {
                    c.hit(t, 1.0f);
                    return c.fail("It has no smoke to drain.");
                }
                SmokeEngine.restore(p, drained);
                CanonVisuals.drain(level, t.position().add(0, t.getBbHeight() * .5, 0), p.position().add(0, 1, 0));
                c.say("Drained " + drained + " smoke.");
            }
            case MAGIC_SPONGE -> CanonStatus.add(p, Kind.MAGIC_SPONGE, d * 2);
            default -> { return false; }
        }
        return true;
    }

    // ---- Meat pie ----------------------------------------------------------------------------------------------------

    /** A weakened creature becomes meat pie of about its size; anything else is only hurt. */
    private static boolean pie(Cast c, LivingEntity t, float healthLimit, float fraction) {
        boolean weak = t.getHealth() <= Math.max(healthLimit, t.getMaxHealth() * fraction);
        if (CanonMagic.keptWhole(t) || !weak) {
            c.hit(t, 3.0f);
            return false;
        }
        ServerLevel level = c.level();
        double volume = t.getBbWidth() * t.getBbWidth() * t.getBbHeight();
        int pies = (int) Math.clamp(Math.round(volume * 1.5), 1, 6);
        Vec3 at = t.position().add(0, t.getBbHeight() * .4, 0);
        for (int i = 0; i < pies; i++) t.spawnAtLocation(new ItemStack(ModItems.MEAT_PIE.get()));
        level.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModItems.MEAT_PIE.get())),
                at.x, at.y, at.z, 24, t.getBbWidth() * .4, t.getBbHeight() * .4, t.getBbWidth() * .4, .08);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 10, .3, .4, .3, .01);
        level.playSound(null, t.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1, .6f);
        t.discard();
        return true;
    }

    // ---- Explosive ---------------------------------------------------------------------------------------------------

    /** Where a thrown charge lands: the creature under the crosshair, or the block. */
    private static Vec3 aim(Cast c, double range) {
        LivingEntity t = SmokeEngine.selectTarget(c.p(), range);
        return t != null ? t.position().add(0, t.getBbHeight() * .5, 0) : SmokeEngine.aimedImpact(c.p(), range);
    }

    /** A charge bursts: creatures close by are hurt and thrown; the ground breaks only at high mastery, if allowed. */
    private static void burst(Cast c, Vec3 at, double radius, float base, int terrainMastery, float terrainPower) {
        ServerLevel level = c.level();
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, .3, .3, .3, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 14, .5, .5, .5, .02);
        level.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, .8f, 1.3f);
        if (OtherMagicMechanics.destructiveBlast(level, c.p(), c.mastery(), c.focused(), at, terrainMastery, terrainPower)) return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(radius),
                e -> e != c.p() && e.isAlive())) {
            double dist = e.position().add(0, e.getBbHeight() * .5, 0).distanceTo(at);
            if (dist > radius) continue;
            float falloff = (float) (1 - dist / (radius + 1));
            if (c.hit(e, base * falloff)) {
                Vec3 push = e.position().subtract(at).normalize().scale(.9 * falloff);
                e.push(push.x, .3, push.z);
            }
        }
    }

    // ---- Rot ---------------------------------------------------------------------------------------------------------

    private static boolean compost(Cast c) {
        ItemStack held = c.p().getMainHandItem();
        if (held.isEmpty()) return false;
        float chance = ComposterBlock.COMPOSTABLES.getFloat(held.getItem());
        boolean flesh = held.is(ItemTags.MEAT) || held.is(ItemTags.FISHES) || held.is(Items.ROTTEN_FLESH);
        if (chance <= 0 && !flesh) return false;
        float per = flesh ? 1 / 3f : chance / 2f;
        int count = held.getCount();
        int meal = (int) Math.floor(count * per);
        if (meal < 1) return false;
        int used = (int) Math.min(count, Math.ceil(meal / per));
        held.shrink(used);
        ItemStack bone = new ItemStack(Items.BONE_MEAL, meal);
        if (!c.p().getInventory().add(bone)) c.p().drop(bone, false);
        CanonVisuals.rot(c.level(), c.p().position().add(0, 1, 0));
        c.say(used + " rotted into " + meal + " bone meal.");
        return true;
    }

    // ---- Inside-out --------------------------------------------------------------------------------------------------

    /** Whatever it held tumbles out. A mob's own gear rots away; what it picked up (a sure drop) falls to the ground. */
    private static boolean turnOut(Cast c, LivingEntity t) {
        if (t instanceof Player victim) {
            ItemStack held = victim.getMainHandItem();
            if (held.isEmpty()) return false;
            victim.drop(held.copyAndClear(), true);
            return true;
        }
        if (!(t instanceof Mob mob) || CanonMagic.boss(t)) return false;
        CompoundTag saved = mob.saveWithoutId(new CompoundTag());
        ListTag hands = saved.getList("HandDropChances", Tag.TAG_FLOAT);
        boolean any = false;
        EquipmentSlot[] slots = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = mob.getItemBySlot(slots[i]);
            if (stack.isEmpty()) continue;
            if (i < hands.size() && hands.getFloat(i) > 1.0f) mob.spawnAtLocation(stack.copy());
            mob.setItemSlot(slots[i], ItemStack.EMPTY);
            any = true;
        }
        if (any) CanonVisuals.melt(c.level(), t.position().add(0, t.getBbHeight() * .5, 0));
        return any;
    }

    // ---- Liquid ------------------------------------------------------------------------------------------------------

    private static boolean partWaters(Cast c) {
        ServerPlayer p = c.p();
        Vec3 flat = p.getLookAngle().multiply(1, 0, 1);
        if (flat.lengthSqr() < .01) return false;
        flat = flat.normalize();
        Vec3 side = new Vec3(-flat.z, 0, flat.x);
        int half = c.focused() ? 2 : 1, parted = 0;
        long until = c.level().getGameTime() + (c.focused() ? 900 : 600);
        for (int step = 1; step <= 12; step++)
            for (int w = -half; w <= half; w++)
                for (int dy = -5; dy <= 2; dy++) {
                    BlockPos pos = BlockPos.containing(p.position().add(flat.scale(step)).add(side.scale(w))).above(dy);
                    if (!c.level().getBlockState(pos).is(Blocks.WATER) || !CanonMagic.mayChange(p, c.level(), pos)) continue;
                    if (CanonSummons.holdDry(c.level(), pos, until)) parted++;
                    if (parted >= 400) break;
                }
        if (parted > 0) c.level().playSound(null, p.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1, .5f);
        return parted > 0;
    }

    private static boolean evaporate(Cast c) {
        ServerPlayer p = c.p();
        ServerLevel level = c.level();
        int r = c.focused() ? 7 : 5, gone = 0;
        BlockPos center = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            if (pos.distSqr(center) > r * r) continue;
            BlockState state = level.getBlockState(pos);
            boolean water = state.is(Blocks.WATER), lava = state.is(Blocks.LAVA);
            boolean soaked = state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED);
            if (!water && !lava && !soaked) continue;
            if (!CanonMagic.mayChange(p, level, pos)) continue;
            BlockPos at = pos.immutable();
            if (soaked) level.setBlock(at, state.setValue(BlockStateProperties.WATERLOGGED, false), 3);
            else level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            if (++gone % 4 == 0) level.sendParticles(lava ? ParticleTypes.LARGE_SMOKE : ParticleTypes.CLOUD, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 2, .3, .3, .3, .01);
            if (gone >= 500) break;
        }
        if (gone > 0) level.playSound(null, center, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1, .8f);
        return gone > 0;
    }

    // ---- Transformation ----------------------------------------------------------------------------------------------

    /**
     * Turns {@code t} into a harmless animal. A temporary critter keeps the creature it was, and turns back when the
     * time is up; killing it kills the creature it was, with that creature's own loot. A lasting change is for good.
     */
    private static boolean critter(Cast c, LivingEntity t, int ticks, boolean lasting) {
        if (t instanceof Player victim) {
            if (lasting) return false;
            CanonStatus.add(victim, Kind.SHAPE, 200, 0, null, "minecraft:rabbit", 0);
            CanonStatus.add(victim, Kind.REDUCED, 200);
            c.give(victim, MobEffects.WEAKNESS, 200, 1);
            return true;
        }
        if (!(t instanceof Mob) || CanonMagic.keptWhole(t) || t.getPersistentData().contains(CRITTER_OF)) return false;
        ServerLevel level = c.level();
        double volume = t.getBbWidth() * t.getBbWidth() * t.getBbHeight();
        EntityType<? extends Mob> kind = volume < .6
                ? (t.getRandom().nextBoolean() ? EntityType.RABBIT : EntityType.CHICKEN)
                : (t.getRandom().nextBoolean() ? EntityType.PIG : EntityType.SHEEP);
        Mob animal = kind.create(level);
        if (animal == null) return false;
        animal.moveTo(t.getX(), t.getY(), t.getZ(), t.getYRot(), 0);
        if (!lasting) {
            CompoundTag was = t.saveWithoutId(new CompoundTag());
            was.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(t.getType()).toString());
            was.remove("UUID");
            animal.getPersistentData().put(CRITTER_OF, was);
            animal.getPersistentData().putLong(CRITTER_UNTIL, level.getGameTime() + ticks);
            animal.setPersistenceRequired();
        }
        level.addFreshEntity(animal);
        CanonVisuals.poof(level, t.position().add(0, t.getBbHeight() * .5, 0));
        level.playSound(null, t.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, .8f, 1.4f);
        t.discard();
        return true;
    }

    /** A critter's time is up (or it was dispelled): the creature it was comes back. */
    static boolean revertCritter(Entity critter, boolean killedBy, @Nullable net.minecraft.world.damagesource.DamageSource source) {
        if (!(critter.level() instanceof ServerLevel level) || !critter.getPersistentData().contains(CRITTER_OF)) return false;
        CompoundTag was = critter.getPersistentData().getCompound(CRITTER_OF);
        critter.getPersistentData().remove(CRITTER_OF);
        Entity back = EntityType.create(was, level).orElse(null);
        if (back == null) return false;
        back.moveTo(critter.getX(), critter.getY(), critter.getZ(), critter.getYRot(), 0);
        level.addFreshEntity(back);
        CanonVisuals.poof(level, critter.position().add(0, .5, 0));
        if (killedBy && back instanceof LivingEntity living && source != null) {
            living.invulnerableTime = 0;
            living.hurt(source, living.getHealth() + living.getAbsorptionAmount() + 100);
        }
        if (!killedBy) critter.discard();
        return true;
    }

    // ---- Restoration -------------------------------------------------------------------------------------------------

    private static void mend(ItemStack stack, double fraction, boolean focused) {
        int amount = (int) Math.ceil(stack.getMaxDamage() * fraction * (focused ? 1.5 : 1));
        stack.setDamageValue(Math.max(0, stack.getDamageValue() - amount));
    }

    private static boolean restoreRuin(Cast c) {
        ServerPlayer p = c.p();
        ServerLevel level = c.level();
        int r = c.focused() ? 8 : 6, n = 0;
        BlockPos center = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            BlockState state = level.getBlockState(pos);
            Block whole = whole(state.getBlock());
            if (whole == null || !CanonMagic.mayChange(p, level, pos)) continue;
            level.setBlock(pos, whole.withPropertiesOf(state), 3);
            if (n % 3 == 0) CanonVisuals.restore(level, Vec3.atCenterOf(pos));
            if (++n >= 64) break;
        }
        return n > 0;
    }

    /** What a ruined block was before. Never anything rarer than itself. */
    @Nullable
    private static Block whole(Block ruined) {
        if (ruined == Blocks.CRACKED_STONE_BRICKS) return Blocks.STONE_BRICKS;
        if (ruined == Blocks.CRACKED_DEEPSLATE_BRICKS) return Blocks.DEEPSLATE_BRICKS;
        if (ruined == Blocks.CRACKED_DEEPSLATE_TILES) return Blocks.DEEPSLATE_TILES;
        if (ruined == Blocks.CRACKED_NETHER_BRICKS) return Blocks.NETHER_BRICKS;
        if (ruined == Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS) return Blocks.POLISHED_BLACKSTONE_BRICKS;
        if (ruined == Blocks.INFESTED_CRACKED_STONE_BRICKS) return Blocks.INFESTED_STONE_BRICKS;
        if (ruined == Blocks.DAMAGED_ANVIL) return Blocks.CHIPPED_ANVIL;
        if (ruined == Blocks.CHIPPED_ANVIL) return Blocks.ANVIL;
        return null;
    }

    // ---- Sabotage ----------------------------------------------------------------------------------------------------

    private static void jam(Cast c, LivingEntity t, int ticks) {
        c.hit(t, 1.0f);
        if (t instanceof Player || !(t instanceof Mob mob)) {
            c.give(t, MobEffects.DIG_SLOWDOWN, ticks / 2, 2);
            c.give(t, MobEffects.WEAKNESS, ticks / 2, 1);
            return;
        }
        ItemStack weapon = mob.getMainHandItem();
        if (!weapon.isEmpty() && !mob.getPersistentData().contains(JAMMED_ITEM)) {
            CompoundTag saved = mob.saveWithoutId(new CompoundTag());
            ListTag hands = saved.getList("HandDropChances", Tag.TAG_FLOAT);
            mob.getPersistentData().put(JAMMED_ITEM, weapon.save(c.level().registryAccess()));
            mob.getPersistentData().putBoolean(JAMMED_KEEP, hands.size() > 0 && hands.getFloat(0) > 1.0f);
            mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
        CanonStatus.add(mob, Kind.JAMMED, ticks);
        CanonVisuals.melt(c.level(), mob.position().add(0, mob.getBbHeight() * .6, 0));
    }

    /** A jam wears off: the stashed weapon goes back in its hand, or to the ground if it was a sure drop and the mob is gone. */
    static void unjam(LivingEntity e) {
        CompoundTag data = e.getPersistentData();
        if (!data.contains(JAMMED_ITEM)) return;
        ItemStack weapon = ItemStack.parseOptional(e.registryAccess(), data.getCompound(JAMMED_ITEM));
        boolean keep = data.getBoolean(JAMMED_KEEP);
        data.remove(JAMMED_ITEM);
        data.remove(JAMMED_KEEP);
        if (weapon.isEmpty()) return;
        if (e.isAlive() && !e.isRemoved() && e.getMainHandItem().isEmpty()) e.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        else if (keep) e.spawnAtLocation(weapon);
    }

    private static boolean defuse(Cast c) {
        ServerLevel level = c.level();
        ServerPlayer p = c.p();
        double r = c.focused() ? 12 : 8;
        int n = 0;
        for (Creeper creeper : level.getEntitiesOfClass(Creeper.class, p.getBoundingBox().inflate(r))) {
            creeper.setSwellDir(-1);
            CanonStatus.add(creeper, Kind.JAMMED, c.duration() * 3);
            CanonStatus.add(creeper, Kind.WANDERING, c.duration());
            n++;
        }
        for (PrimedTnt tnt : level.getEntitiesOfClass(PrimedTnt.class, p.getBoundingBox().inflate(r))) {
            tnt.spawnAtLocation(new ItemStack(Items.TNT));
            level.sendParticles(ParticleTypes.SMOKE, tnt.getX(), tnt.getY(), tnt.getZ(), 8, .2, .2, .2, .01);
            tnt.discard();
            n++;
        }
        long until = level.getGameTime() + 2400;
        BlockPos center = p.blockPosition();
        int br = (int) r;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-br, -br, -br), center.offset(br, br, br))) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof SpawnerBlockEntity || be instanceof TrialSpawnerBlockEntity) {
                JAMMED_SPAWNERS.put(spawnerKey(level, pos), until);
                level.sendParticles(ParticleTypes.SMOKE, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 10, .3, .2, .3, .01);
                n++;
            }
        }
        return n > 0;
    }

    private static String spawnerKey(ServerLevel level, BlockPos pos) {
        return level.dimension().location() + "|" + pos.asLong();
    }

    /** Creepers stay defused while jammed: re-asserted each tick after their own AI runs. */
    static void keepDefused(LivingEntity e) {
        if (e instanceof Creeper creeper && CanonStatus.has(creeper, Kind.JAMMED)) creeper.setSwellDir(-1);
    }

    // ---- Teleportation -----------------------------------------------------------------------------------------------

    private static boolean recall(Cast c) {
        ServerPlayer p = c.p();
        CompoundTag data = p.getPersistentData();
        if (p.isShiftKeyDown() || !data.contains(MARK)) {
            CompoundTag mark = new CompoundTag();
            mark.putString("dim", p.level().dimension().location().toString());
            mark.putDouble("x", p.getX());
            mark.putDouble("y", p.getY());
            mark.putDouble("z", p.getZ());
            data.put(MARK, mark);
            SmokeEngine.restore(p, 20); // Setting a mark costs little; returning costs the rest.
            c.say("Mark set. Cast again to return here.");
            return true;
        }
        CompoundTag mark = data.getCompound(MARK);
        if (!p.level().dimension().location().toString().equals(mark.getString("dim")))
            return c.fail("Your mark is in another world.");
        Vec3 to = new Vec3(mark.getDouble("x"), mark.getDouble("y"), mark.getDouble("z"));
        if (to.distanceToSqr(p.position()) > 1024 * 1024) return c.fail("Your mark is too far away.");
        List<LivingEntity> carried = CanonMagic.holdingOn(p, 1.5);
        CanonVisuals.afterimage(c.level(), p.position(), to);
        p.teleportTo(to.x, to.y, to.z);
        p.fallDistance = 0;
        for (LivingEntity e : carried) { e.teleportTo(to.x, to.y, to.z); e.fallDistance = 0; }
        if (!carried.isEmpty()) c.say("You return, and bring " + carried.size() + " with you.");
        return true;
    }

    private static void farSight(Cast c) {
        ServerPlayer p = c.p();
        double r = c.focused() ? 64 : 48;
        for (LivingEntity e : c.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), e -> e != p && e.isAlive()))
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
        StringBuilder sight = new StringBuilder();
        ServerPlayer nearest = null;
        for (ServerPlayer other : c.level().players())
            if (other != p && (nearest == null || other.distanceToSqr(p) < nearest.distanceToSqr(p))) nearest = other;
        if (nearest != null) sight.append(nearest.getName().getString()).append(": ").append(heading(p.position(), nearest.position()));
        CompoundTag mark = p.getPersistentData().getCompound(MARK);
        if (!mark.isEmpty() && p.level().dimension().location().toString().equals(mark.getString("dim"))) {
            if (!sight.isEmpty()) sight.append("   ");
            sight.append("Mark: ").append(heading(p.position(), new Vec3(mark.getDouble("x"), mark.getDouble("y"), mark.getDouble("z"))));
        }
        c.say(sight.isEmpty() ? "You see far, and no one else." : sight.toString());
    }

    private static String heading(Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        String[] names = {"south", "southwest", "west", "northwest", "north", "northeast", "east", "southeast"};
        double angle = Math.toDegrees(Math.atan2(-d.x, d.z));
        int index = (int) Math.floorMod(Math.round(angle / 45), 8);
        return Math.round(Math.sqrt(d.x * d.x + d.z * d.z)) + " blocks " + names[index];
    }

    // ---- Dispelling --------------------------------------------------------------------------------------------------

    /** The rite is done, if the dispeller held still: the magic on its subject comes undone. */
    static void completeRite(LivingEntity caster, Entry entry) {
        if (!(caster instanceof ServerPlayer p) || !caster.isAlive() || !(caster.level() instanceof ServerLevel level)) return;
        String[] at = entry.data.split(",");
        Vec3 start = new Vec3(Double.parseDouble(at[0]), Double.parseDouble(at[1]), Double.parseDouble(at[2]));
        if (start.distanceToSqr(p.position()) > 4) {
            p.displayClientMessage(Component.literal("You moved, and the rite was broken."), true);
            return;
        }
        Entity subject = entry.source == null ? p : level.getEntity(entry.source);
        if (!(subject instanceof LivingEntity living) || !living.isAlive() || living.distanceToSqr(p) > 16 * 16) {
            p.displayClientMessage(Component.literal("The rite's subject is gone."), true);
            return;
        }
        int undone = dispel(living, living != p);
        CanonVisuals.dispel(level, living.position().add(0, living.getBbHeight() * .5, 0));
        level.playSound(null, living.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1, .8f);
        p.displayClientMessage(Component.literal(undone == 0 ? "The rite found no magic to undo." : "The magic comes undone."), true);
    }

    /**
     * Undoes the magic on a creature: canon statuses, hexes, spores, Black Powder's withdrawal, a critter's shape and
     * harmful effects (every effect, on someone else). Never a missing limb, and never a death curse, which only a
     * Devil's song ends [CANON].
     */
    static int dispel(LivingEntity e, boolean allEffects) {
        int n = CanonStatus.removeAll(e, k -> true);
        if (OtherMagicMechanics.uncurse(e)) n++;
        if (e.getPersistentData().contains("dorohedoro:en_spores")) { e.getPersistentData().remove("dorohedoro:en_spores"); n++; }
        if (SmokeBoost.clearPowder(e)) n++;
        for (MobEffectInstance effect : new ArrayList<>(e.getActiveEffects()))
            if (allEffects || effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) { e.removeEffect(effect.getEffect()); n++; }
        if (e.getPersistentData().contains(CRITTER_OF) && revertCritter(e, false, null)) n++;
        return n;
    }

    // ---- Through walls (Dematerialize) -------------------------------------------------------------------------------

    /** Where an intangible body comes out: past up to three blocks of wall ahead, or down through the floor. */
    @Nullable
    static Vec3 throughWall(Cast c) {
        ServerPlayer p = c.p();
        ServerLevel level = c.level();
        BlockPos feet = p.blockPosition();
        if (p.getXRot() > 50) {
            boolean solid = false;
            for (int depth = 1; depth <= 5; depth++) {
                BlockPos pos = feet.below(depth);
                if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) { solid = true; continue; }
                if (solid && CanonMagic.fits(level, pos.below()) ) return Vec3.atBottomCenterOf(pos.below());
                if (solid && CanonMagic.fits(level, pos)) return Vec3.atBottomCenterOf(pos);
            }
            return null;
        }
        Vec3 flat = p.getLookAngle().multiply(1, 0, 1);
        if (flat.lengthSqr() < .01) return null;
        flat = flat.normalize();
        boolean solid = false;
        for (int step = 1; step <= 5; step++) {
            BlockPos pos = BlockPos.containing(p.position().add(flat.scale(step)));
            boolean blocked = !CanonMagic.fits(level, pos);
            if (blocked) { solid = true; continue; }
            if (solid) return Vec3.atBottomCenterOf(pos);
        }
        return null;
    }

    // ---- Giant growth ------------------------------------------------------------------------------------------------

    static boolean giantGrowth(Cast c) {
        ServerPlayer p = c.p();
        ServerLevel level = c.level();
        int n = 0;
        BlockPos center = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-8, -3, -8), center.offset(8, 3, 8))) {
            BlockState state = level.getBlockState(pos);
            BlockPos at = pos.immutable();
            if (!CanonMagic.mayChange(p, level, at)) continue;
            if (state.getBlock() instanceof SaplingBlock sapling) {
                sapling.advanceTree(level, at, state, level.random);
                BlockState next = level.getBlockState(at);
                if (next.getBlock() instanceof SaplingBlock) sapling.advanceTree(level, at, next, level.random);
            } else if (state.getBlock() instanceof MushroomBlock mushroom) {
                mushroom.growMushroom(level, at, state, level.random);
            } else continue;
            CanonVisuals.grow(level, Vec3.atCenterOf(at));
            if (++n >= 12) break;
        }
        return n > 0;
    }

    /** Ripen: crops, saplings and copper near the caster age a season. */
    static boolean ripen(Cast c) {
        ServerPlayer p = c.p();
        ServerLevel level = c.level();
        int n = 0, rounds = c.focused() ? 3 : 2;
        BlockPos center = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -2, -5), center.offset(5, 2, 5))) {
            BlockState state = level.getBlockState(pos);
            BlockPos at = pos.immutable();
            Block block = state.getBlock();
            boolean crop = block instanceof net.minecraft.world.level.block.CropBlock || block instanceof net.minecraft.world.level.block.StemBlock
                    || block instanceof SaplingBlock || block instanceof net.minecraft.world.level.block.SweetBerryBushBlock
                    || block instanceof net.minecraft.world.level.block.CocoaBlock;
            if (crop && block instanceof net.minecraft.world.level.block.BonemealableBlock grower && CanonMagic.mayChange(p, level, at)) {
                for (int i = 0; i < rounds; i++) {
                    BlockState now = level.getBlockState(at);
                    if (now.getBlock() != block || !grower.isValidBonemealTarget(level, at, now)) break;
                    grower.performBonemeal(level, level.random, at, now);
                }
                if (n % 2 == 0) CanonVisuals.grow(level, Vec3.atCenterOf(at));
                n++;
            } else if (block instanceof WeatheringCopper && CanonMagic.mayChange(p, level, at)) {
                var next = WeatheringCopper.getNext(block);
                if (next.isPresent()) { level.setBlock(at, next.get().withPropertiesOf(state), 3); n++; }
            }
            if (n >= 60) break;
        }
        return n > 0;
    }

    // ---- Events ------------------------------------------------------------------------------------------------------

    private static void spawn(FinalizeSpawnEvent event) {
        if (JAMMED_SPAWNERS.isEmpty() || !(event.getLevel() instanceof ServerLevel)) return;
        BlockEntity spawner = event.getSpawner() == null ? null : event.getSpawner().left().orElse(null);
        if (spawner == null || !(spawner.getLevel() instanceof ServerLevel level)) return;
        Long until = JAMMED_SPAWNERS.get(spawnerKey(level, spawner.getBlockPos()));
        if (until == null) return;
        if (level.getGameTime() < until) event.setSpawnCancelled(true);
        else JAMMED_SPAWNERS.remove(spawnerKey(level, spawner.getBlockPos()));
    }

    private static void joined(EntityJoinLevelEvent event) {
        Entity e = event.getEntity();
        if (event.getLevel().isClientSide()) return;
        if (e.getPersistentData().contains(CRITTER_OF)) CRITTERS.add(e);
        // A jam outlives nothing: after a restart the weapon goes straight back.
        if (e instanceof LivingEntity living && e.getPersistentData().contains(JAMMED_ITEM) && !CanonStatus.has(living, Kind.JAMMED))
            unjam(living);
    }

    private static void died(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.getPersistentData().contains(CRITTER_OF)) {
            markCritterDeath(dead);
            revertCritter(dead, true, event.getSource());
        }
    }

    /** A critter killed leaves the loot of what it was (see {@link #revertCritter}), not its own. */
    private static void drops(LivingDropsEvent event) {
        if (event.getEntity().getPersistentData().getBoolean("dorohedoro:was_critter")) event.setCanceled(true);
    }

    private static void experience(LivingExperienceDropEvent event) {
        if (event.getEntity().getPersistentData().getBoolean("dorohedoro:was_critter")) event.setCanceled(true);
    }

    private static void tick(ServerTickEvent.Post event) {
        if (CRITTERS.isEmpty()) return;
        var it = CRITTERS.iterator();
        List<Entity> due = new ArrayList<>();
        while (it.hasNext()) {
            Entity e = it.next();
            if (e.isRemoved() || !e.getPersistentData().contains(CRITTER_OF)) { it.remove(); continue; }
            if (e.level().getGameTime() >= e.getPersistentData().getLong(CRITTER_UNTIL)) { due.add(e); it.remove(); }
        }
        for (Entity e : due) revertCritter(e, false, null);
    }

    /** Marks a critter's body so its own drops are skipped; called before it dies. */
    static void markCritterDeath(Entity critter) {
        critter.getPersistentData().putBoolean("dorohedoro:was_critter", true);
    }

}
