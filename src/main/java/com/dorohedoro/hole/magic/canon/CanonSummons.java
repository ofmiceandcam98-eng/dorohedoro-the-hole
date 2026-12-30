package com.dorohedoro.hole.magic.canon;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.magic.canon.CanonMagic.Cast;
import com.dorohedoro.hole.magic.canon.CanonStatus.Kind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Rotations;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * What the canon families bring into the world for a while: Swarm's bees, Broken clones, smoke carpets, charges that
 * burst later and water held apart. All of it is short-lived and owned here: it is removed when its time is up, and
 * anything left over from before a restart is removed as it loads. Parted water is put back on time, and on shutdown.
 */
final class CanonSummons {
    private CanonSummons() {}

    private static final String TAG = "dorohedoro_canon_summon";
    private static final String CLONE_HEAD = "dorohedoro:clone_head";

    private record Later(ServerLevel level, long due, Runnable task) {}
    private record Dry(ServerLevel level, BlockPos pos, BlockState was, long until) {}

    private static final Map<Entity, Long> SUMMONS = new HashMap<>();
    private static final Map<ArmorStand, UUID> CLONES = new HashMap<>();
    private static final Map<UUID, Display.BlockDisplay> CARPETS = new HashMap<>();
    private static final List<Later> LATER = new ArrayList<>();
    private static final Map<BlockPos, Dry> DRY = new HashMap<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(CanonSummons::tick);
        NeoForge.EVENT_BUS.addListener(CanonSummons::joined);
        NeoForge.EVENT_BUS.addListener(CanonSummons::attacked);
        NeoForge.EVENT_BUS.addListener(CanonSummons::shot);
        NeoForge.EVENT_BUS.addListener(CanonSummons::stopping);
    }

    static boolean isSummon(Entity e) { return e.getTags().contains(TAG); }

    /** Brings {@code e} into the world for {@code ticks}. */
    static void summon(ServerLevel level, Entity e, int ticks) {
        e.addTag(TAG);
        SUMMONS.put(e, level.getGameTime() + ticks);
        level.addFreshEntity(e);
    }

    /** Runs {@code task} on the server thread {@code ticks} from now. */
    static void later(ServerLevel level, int ticks, Runnable task) {
        LATER.add(new Later(level, level.getGameTime() + ticks, task));
    }

    // ---- Broken clones -----------------------------------------------------------------------------------------------

    /**
     * Broken copies of the caster [CANON name: Broken clone; how they look is this mod's]: a stand wearing the caster's
     * own head, slumped. Whatever hunted the caster goes after a copy instead; copies take no harm from creatures, and
     * a blow from a player or an arrow pops them.
     */
    static void clones(Cast c, int count) {
        ServerPlayer p = c.p();
        ServerLevel level = c.level();
        int ticks = (c.focused() ? 400 : 300) + Math.min(300, c.mastery() / 2);
        List<ArmorStand> made = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double a = count == 1 ? Math.toRadians(p.getYRot() + 90) : i * Math.PI * 2 / count;
            Vec3 spot = p.position().add(Math.cos(a) * 2.5, 0, Math.sin(a) * 2.5);
            Vec3 stand = CanonMagic.standAt(level, BlockPos.containing(spot));
            if (stand == null) stand = p.position();
            ArmorStand clone = EntityType.ARMOR_STAND.create(level);
            if (clone == null) continue;
            clone.moveTo(stand.x, stand.y, stand.z, p.getYRot() + (float) (level.random.nextGaussian() * 25), 0);
            clone.setShowArms(true);
            clone.setNoBasePlate(true);
            clone.setHeadPose(new Rotations(24, 0, 28));
            clone.setRightArmPose(new Rotations(-18, 0, 16));
            clone.setLeftArmPose(new Rotations(-34, 0, -12));
            ItemStack head = new ItemStack(Items.PLAYER_HEAD);
            head.set(DataComponents.PROFILE, new ResolvableProfile(p.getGameProfile()));
            CompoundTag mark = new CompoundTag();
            mark.putBoolean(CLONE_HEAD, true);
            head.set(DataComponents.CUSTOM_DATA, CustomData.of(mark));
            clone.setItemSlot(EquipmentSlot.HEAD, head);
            CLONES.put(clone, p.getUUID());
            summon(level, clone, ticks);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, stand.x, stand.y + 1, stand.z, 14, .3, .6, .3, .01);
            made.add(clone);
        }
        if (made.isEmpty()) return;
        CanonStatus.add(p, Kind.CLONE_DECOY, ticks);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16), m -> CanonMagic.after(m, p)))
            CanonMagic.aim(mob, made.get(level.random.nextInt(made.size())));
        level.playSound(null, p.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1, 1);
    }

    @Nullable
    static LivingEntity nearestClone(LivingEntity owner, double radius) {
        return CLONES.entrySet().stream()
                .filter(e -> e.getValue().equals(owner.getUUID()) && e.getKey().isAlive() && e.getKey().level() == owner.level()
                        && e.getKey().distanceToSqr(owner) <= radius * radius)
                .map(Map.Entry::getKey).min(Comparator.comparingDouble(s -> s.distanceToSqr(owner))).orElse(null);
    }

    @Nullable
    static LivingEntity farthestClone(LivingEntity owner, double radius) {
        return CLONES.entrySet().stream()
                .filter(e -> e.getValue().equals(owner.getUUID()) && e.getKey().isAlive() && e.getKey().level() == owner.level()
                        && e.getKey().distanceToSqr(owner) <= radius * radius)
                .map(Map.Entry::getKey).max(Comparator.comparingDouble(s -> s.distanceToSqr(owner))).orElse(null);
    }

    private static void pop(Entity clone) {
        if (clone.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, clone.getX(), clone.getY() + 1, clone.getZ(), 16, .3, .6, .3, .02);
            level.playSound(null, clone.blockPosition(), SoundEvents.ARMOR_STAND_BREAK, SoundSource.PLAYERS, .8f, .7f);
        }
        clone.discard();
    }

    // ---- Carpets -----------------------------------------------------------------------------------------------------

    /** A carpet of smoke-borne cloth under {@code rider}: a vanilla red carpet, drawn wide [CANON: the taxi's carpets]. */
    static void carpet(LivingEntity rider) {
        if (!(rider.level() instanceof ServerLevel level) || CARPETS.containsKey(rider.getUUID())) return;
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:block_display");
        tag.put("block_state", NbtUtils.writeBlockState(Blocks.RED_CARPET.defaultBlockState()));
        CompoundTag shape = new CompoundTag();
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        shape.put("translation", floats(-.8f, 0, -1.1f));
        shape.put("scale", floats(1.6f, 1, 2.2f));
        tag.put("transformation", shape);
        tag.putInt("teleport_duration", 2);
        Entity made = EntityType.loadEntityRecursive(tag, level, e -> {
            e.moveTo(rider.getX(), rider.getY() - .06, rider.getZ(), rider.getYRot(), 0);
            return e;
        });
        if (!(made instanceof Display.BlockDisplay display)) return;
        CARPETS.put(rider.getUUID(), display);
        display.addTag(TAG);
        SUMMONS.put(display, Long.MAX_VALUE);
        level.addFreshEntity(display);
    }

    static void moveCarpet(LivingEntity rider) {
        Display.BlockDisplay display = CARPETS.get(rider.getUUID());
        if (display == null || display.isRemoved()) { CARPETS.remove(rider.getUUID()); carpet(rider); return; }
        if (display.level() != rider.level()) { dropCarpet(rider); carpet(rider); return; }
        display.moveTo(rider.getX(), rider.getY() - .06, rider.getZ(), rider.getYRot(), 0);
        if (rider.tickCount % 3 == 0 && rider.level() instanceof ServerLevel level)
            level.sendParticles(ParticleTypes.SMOKE, rider.getX(), rider.getY() - .1, rider.getZ(), 3, .6, .02, .8, .005);
    }

    static void dropCarpet(LivingEntity rider) {
        Display.BlockDisplay display = CARPETS.remove(rider.getUUID());
        if (display != null) {
            SUMMONS.remove(display);
            display.discard();
        }
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values) list.add(FloatTag.valueOf(v));
        return list;
    }

    // ---- Parted water ------------------------------------------------------------------------------------------------

    /** Holds the water at {@code pos} apart until {@code until}; returns false if it was already held. */
    static boolean holdDry(ServerLevel level, BlockPos pos, long until) {
        BlockPos at = pos.immutable();
        if (DRY.containsKey(at)) return false;
        DRY.put(at, new Dry(level, at, level.getBlockState(at), until));
        level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        return true;
    }

    private static void restore(Dry dry) {
        if (dry.level().hasChunkAt(dry.pos()) && dry.level().getBlockState(dry.pos()).isAir())
            dry.level().setBlock(dry.pos(), dry.was(), Block.UPDATE_ALL);
    }

    // ---- Ticking and events ------------------------------------------------------------------------------------------

    private static void tick(ServerTickEvent.Post event) {
        if (!LATER.isEmpty()) {
            List<Later> due = new ArrayList<>();
            LATER.removeIf(task -> {
                if (task.level().getGameTime() >= task.due()) { due.add(task); return true; }
                return false;
            });
            for (Later task : due) {
                try { task.task().run(); } catch (RuntimeException failure) {
                    Dorohedoro.LOGGER.error("A delayed canon technique failed", failure);
                }
            }
        }
        if (!SUMMONS.isEmpty()) {
            Iterator<Map.Entry<Entity, Long>> it = SUMMONS.entrySet().iterator();
            List<Entity> expired = new ArrayList<>();
            while (it.hasNext()) {
                Map.Entry<Entity, Long> entry = it.next();
                Entity e = entry.getKey();
                if (e.isRemoved()) { it.remove(); CLONES.remove(e); continue; }
                if (e.level().getGameTime() >= entry.getValue()) { expired.add(e); it.remove(); }
            }
            for (Entity e : expired) {
                if (e instanceof ArmorStand) { CLONES.remove(e); pop(e); }
                else {
                    if (e.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.SMOKE, e.getX(), e.getY() + .3, e.getZ(), 6, .2, .2, .2, .01);
                    e.discard();
                }
            }
        }
        if (!DRY.isEmpty()) {
            Iterator<Map.Entry<BlockPos, Dry>> it = DRY.entrySet().iterator();
            while (it.hasNext()) {
                Dry dry = it.next().getValue();
                long now = dry.level().getGameTime();
                if (now >= dry.until()) { restore(dry); it.remove(); continue; }
                // Keep the path dry: water that crept back in is pushed out again.
                if (now % 10 == 0 && dry.level().hasChunkAt(dry.pos()) && dry.level().getBlockState(dry.pos()).is(Blocks.WATER))
                    dry.level().setBlock(dry.pos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    /** Leftovers from before a restart (a clone, a carpet, a bee) are removed as they load, and a clone's head never drops. */
    private static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity e = event.getEntity();
        if (isSummon(e) && !SUMMONS.containsKey(e)) { event.setCanceled(true); return; }
        if (e instanceof ItemEntity item) {
            CustomData data = item.getItem().get(DataComponents.CUSTOM_DATA);
            if (data != null && data.copyTag().getBoolean(CLONE_HEAD)) event.setCanceled(true);
        }
    }

    private static void attacked(AttackEntityEvent event) {
        if (event.getTarget() instanceof ArmorStand stand && CLONES.containsKey(stand)) {
            event.setCanceled(true);
            CLONES.remove(stand);
            SUMMONS.remove(stand);
            pop(stand);
        }
    }

    private static void shot(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof ArmorStand stand && CLONES.containsKey(stand)) {
            event.setCanceled(true);
            Projectile projectile = event.getProjectile();
            projectile.discard();
            CLONES.remove(stand);
            SUMMONS.remove(stand);
            pop(stand);
        }
    }

    private static void stopping(ServerStoppingEvent event) {
        for (Dry dry : DRY.values()) restore(dry);
        DRY.clear();
        LATER.clear();
        for (Entity e : SUMMONS.keySet()) e.discard();
        SUMMONS.clear();
        CLONES.clear();
        CARPETS.clear();
    }
}
