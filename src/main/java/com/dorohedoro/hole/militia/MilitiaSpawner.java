package com.dorohedoro.hole.militia;

import com.dorohedoro.hole.entity.MilitiaMemberEntity;
import com.dorohedoro.hole.entity.MilitiaMemberEntity.Rank;
import com.dorohedoro.hole.registry.ModEntities;
import com.dorohedoro.hole.worldgen.HoleBiomes;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Natural militia patrols on the Hole's streets (the Overworld's surface districts only, never the Sorcerers' World,
 * Hell or the undercity). Every 30 seconds each player in the Hole may be met by a patrol that appears out of sight,
 * 32 to 56 blocks away. How often, how many and who, all follow {@link MilitiaState}:
 * <ul>
 *   <li>Stage 0 (Scattered): now and then one or two volunteers or hunters, the remnants of the old militia.</li>
 *   <li>From stage 1, reformists (more with Civilian Support) and the Old Guard (more with Extremist Influence).</li>
 *   <li>From stage 2, captains lead some patrols. Each stage adds members and makes patrols more frequent.</li>
 * </ul>
 * Respects {@code doMobSpawning} and {@code /dorohedoro militia spawning false}.
 */
public final class MilitiaSpawner {
    private MilitiaSpawner() {}

    public static final int INTERVAL_TICKS = 600;
    /** Surface districts of the Hole. Not the undercity: patrols walk streets. */
    public static final Set<ResourceKey<Biome>> STREETS = Set.of(HoleBiomes.RESIDENTIAL, HoleBiomes.MARKET,
            HoleBiomes.INDUSTRIAL, HoleBiomes.WATERFRONT, HoleBiomes.DERELICT, HoleBiomes.GRAVEYARD, HoleBiomes.OUTSKIRTS,
            HoleBiomes.FROSTBITTEN_INDUSTRIAL, HoleBiomes.SNOWFIELDS, HoleBiomes.DEAD_TAIGA, HoleBiomes.DUST_BASIN,
            HoleBiomes.IRON_BADLANDS, HoleBiomes.MOUNTAIN_RIM);

    static void register() {
        NeoForge.EVENT_BUS.addListener(MilitiaSpawner::tick);
    }

    private static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getGameTime() % INTERVAL_TICKS != 0) return;
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        MilitiaState state = MilitiaState.get(level.getServer());
        if (!state.spawning()) return;
        RandomSource random = level.getRandom();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            if (random.nextDouble() >= chance(state)) continue;
            int nearby = level.getEntitiesOfClass(MilitiaMemberEntity.class, player.getBoundingBox().inflate(128)).size();
            if (nearby >= cap(state)) continue;
            spawnPatrol(level, player.blockPosition(), random, state);
        }
    }

    /** Chance per player per interval: about one patrol every six minutes at the start, every minute when mobilised. */
    public static double chance(MilitiaState state) {
        return 0.06 + state.stage() * 0.05 + state.support() / 400.0;
    }

    /** Most militia that can be around one player before no more patrols come. */
    public static int cap(MilitiaState state) {
        return 2 + state.stage() * 2;
    }

    /**
     * Places one patrol somewhere 32 to 56 blocks from {@code near}, on a Hole street. Returns the members spawned
     * (empty if no spot was found).
     */
    public static List<MilitiaMemberEntity> spawnPatrol(ServerLevel level, BlockPos near, RandomSource random, MilitiaState state) {
        List<MilitiaMemberEntity> out = new ArrayList<>();
        if (level.dimension() != Level.OVERWORLD) return out;
        BlockPos origin = null;
        for (int tries = 0; tries < 10 && origin == null; tries++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int dist = 32 + random.nextInt(25);
            origin = standable(level, near.getX() + (int) Math.round(Math.cos(angle) * dist),
                    near.getZ() + (int) Math.round(Math.sin(angle) * dist));
            if (origin != null && !level.getEntitiesOfClass(ServerPlayer.class, new AABB(origin).inflate(24)).isEmpty()) origin = null;
        }
        if (origin == null) return out;
        int size = size(state, random);
        int squad = 1 + random.nextInt(Integer.MAX_VALUE - 1);
        for (int i = 0; i < size; i++) {
            BlockPos feet = i == 0 ? origin : standable(level, origin.getX() + random.nextInt(7) - 3, origin.getZ() + random.nextInt(7) - 3);
            if (feet == null || Math.abs(feet.getY() - origin.getY()) > 3) feet = origin;
            MilitiaMemberEntity member = ModEntities.MILITIA.get().create(level);
            if (member == null) continue;
            member.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, random.nextFloat() * 360F, 0);
            member.finalizeSpawn(level, level.getCurrentDifficultyAt(feet), MobSpawnType.EVENT, null);
            member.setRank(i == 0 ? leaderRank(state, random) : memberRank(state, random));
            member.joinPatrol(squad, i == 0);
            level.addFreshEntityWithPassengers(member);
            out.add(member);
        }
        return out;
    }

    /** One or two at stage 0, up to five when mobilised; one more with high Military Strength. */
    static int size(MilitiaState state, RandomSource random) {
        int[] min = {1, 2, 2, 3, 3};
        int[] max = {2, 2, 3, 4, 5};
        int s = state.stage();
        int n = min[s] + random.nextInt(max[s] - min[s] + 1);
        return n + (state.strength() >= 60 ? 1 : 0);
    }

    static Rank leaderRank(MilitiaState state, RandomSource random) {
        if (state.stage() >= 2 && random.nextDouble() < 0.2 * state.stage()) return Rank.CAPTAIN;
        return memberRank(state, random);
    }

    static Rank memberRank(MilitiaState state, RandomSource random) {
        int volunteer = 6, hunter = 4;
        int reformist = state.stage() >= 1 ? state.support() / 10 : 0;
        int oldGuard = state.stage() >= 1 ? state.extremism() / 10 : 0;
        int roll = random.nextInt(volunteer + hunter + reformist + oldGuard);
        if (roll < volunteer) return Rank.VOLUNTEER;
        if ((roll -= volunteer) < hunter) return Rank.HUNTER;
        if ((roll -= hunter) < reformist) return Rank.REFORMIST;
        return Rank.OLD_GUARD;
    }

    /** A garrison member (after the captain) for a militia post, by the world's militia state. */
    public static Rank garrisonRank(net.minecraft.server.MinecraftServer server, RandomSource random) {
        return memberRank(MilitiaState.get(server), random);
    }

    /** Ranks a patrol may contain at a stage (for the QA). */
    public static boolean allowed(Rank rank, int stage) {
        return switch (rank) {
            case VOLUNTEER, HUNTER -> true;
            case REFORMIST, OLD_GUARD -> stage >= 1;
            case CAPTAIN -> stage >= 2;
        };
    }

    /** Street-level feet position at a column: a Hole surface district, solid floor, two clear blocks, no water. */
    @Nullable
    public static BlockPos standable(ServerLevel level, int x, int z) {
        if (!level.hasChunkAt(new BlockPos(x, 0, z))) return null;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos feet = new BlockPos(x, y, z);
        if (y < 55 || y > 188) return null;
        if (!STREETS.contains(level.getBiome(feet).unwrapKey().orElse(null))) return null;
        BlockPos floor = feet.below();
        if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) return null;
        if (!level.getFluidState(feet).isEmpty() || !level.getFluidState(floor).isEmpty()) return null;
        if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) return null;
        if (!level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) return null;
        return feet;
    }
}
