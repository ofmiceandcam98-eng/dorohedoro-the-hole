package com.dorohedoro.hole.qa;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.entity.CastEntity;
import com.dorohedoro.hole.entity.CrossEyesEntity;
import com.dorohedoro.hole.militia.MilitiaSpawner;
import com.dorohedoro.hole.militia.MilitiaState;
import com.dorohedoro.hole.registry.ModEntities;
import com.dorohedoro.hole.worldgen.GenMemo;
import com.dorohedoro.hole.worldgen.HellBiomeSource;
import com.dorohedoro.hole.worldgen.HoleBiomeSource;
import com.dorohedoro.hole.worldgen.HoleChunkGenerator;
import com.dorohedoro.hole.worldgen.RealmBiomes;
import com.dorohedoro.hole.worldgen.city.CityPlan;
import com.dorohedoro.hole.worldgen.city.ColdDistricts17;
import com.dorohedoro.hole.worldgen.city.District;
import com.dorohedoro.hole.worldgen.city.HoleRegions42;
import com.dorohedoro.hole.worldgen.sorcerer.SettlementTidy;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Pair;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.UUID;
import java.util.zip.GZIPOutputStream;
import jdk.jfr.Configuration;
import jdk.jfr.Recording;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/**
 * Headless profiling harness for Phase 8 (optimization). Nothing runs unless the server is started with
 * {@code -Ddorohedoro.soak=true} (the {@code runQaSoak} Gradle run), so it has no effect on normal play.
 *
 * <ul>
 *   <li>{@code dorohedoro.soak.mode=gen}: generates the same square of chunks in the Hole, around a Sorcerers' World
 *   settlement and around a Hell landmark, one Java Flight Recorder file per phase, then hashes every block, biome and
 *   block entity of those chunks so two builds can be compared chunk by chunk.</li>
 *   <li>{@code dorohedoro.soak.mode=tick}: pre-generates three sites, puts a mock player at each (a real ServerPlayer on
 *   an in-memory connection, as vanilla's game tests do), stages militia, a Cross-Eyes gang and cast fights near the Hole
 *   player, warms up, then records the steady state.</li>
 * </ul>
 * Results go to {@code soak/} under the server directory. The server stops when it is done.
 */
@EventBusSubscriber(modid = Dorohedoro.MOD_ID)
public final class SoakQa {
    private static final String PROPERTY = "dorohedoro.soak";
    private static final ResourceKey<Structure> SETTLEMENT = key("sorcerer_settlement");
    private static final List<ResourceKey<Structure>> HELL_LANDMARKS = List.of(key("hell_store"), key("hell_party"), key("hell_prison"));

    private static TickRun tickRun;

    private SoakQa() {}

    private static ResourceKey<Structure> key(String path) {
        return ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, path));
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean(PROPERTY)) return;
        MinecraftServer server = event.getServer();
        String mode = System.getProperty(PROPERTY + ".mode", "tick");
        try {
            if ("gen".equals(mode)) {
                new GenRun(server).execute();
                server.halt(false);
            } else {
                tickRun = new TickRun(server);
                tickRun.start();
            }
        } catch (Exception e) {
            Dorohedoro.LOGGER.error("Soak run failed", e);
            server.halt(false);
        }
    }

    @SubscribeEvent
    public static void onTickPre(ServerTickEvent.Pre event) {
        if (tickRun != null) tickRun.pre();
    }

    @SubscribeEvent
    public static void onTickPost(ServerTickEvent.Post event) {
        if (tickRun == null) return;
        try {
            tickRun.post();
        } catch (Exception e) {
            Dorohedoro.LOGGER.error("Soak tick failed", e);
            tickRun = null;
            event.getServer().halt(false);
        }
    }

    /** The mock players must last the whole run: they take damage and fight back in the log, but never die. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (tickRun != null && event.getEntity() instanceof ServerPlayer player && tickRun.players.contains(player)) {
            event.setCanceled(true);
            player.setHealth(player.getMaxHealth());
        }
    }

    private static Path out(MinecraftServer server) throws IOException {
        Path dir = server.getServerDirectory().resolve("soak");
        Files.createDirectories(dir);
        return dir;
    }

    private static int radius(String name, int fallback) {
        return Integer.getInteger(PROPERTY + "." + name, fallback);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Sites

    record Site(String name, ServerLevel level, ChunkPos centre) {}

    private static List<Site> sites(MinecraftServer server, boolean genOffset) {
        List<Site> sites = new ArrayList<>();
        ServerLevel hole = server.overworld();
        ChunkPos spawn = new ChunkPos(hole.getSharedSpawnPos());
        // For generation, an ordinary stretch of city away from the spawn area the server prepares at startup.
        sites.add(new Site("hole", hole, genOffset ? new ChunkPos(spawn.x + 48, spawn.z) : spawn));
        // Beyond 5,200 blocks the Hole can have oceans and coasts, which the near city never asks about.
        if (genOffset) sites.add(new Site("hole_far", hole, new ChunkPos(500, 500)));
        ServerLevel sw = server.getLevel(RealmBiomes.SORCERERS_WORLD);
        if (sw != null) sites.add(new Site("sorcerers_world", sw, locate(sw, List.of(SETTLEMENT))));
        ServerLevel hell = server.getLevel(RealmBiomes.HELL);
        if (hell != null) sites.add(new Site("hell", hell, locate(hell, HELL_LANDMARKS)));
        return sites;
    }

    private static ChunkPos locate(ServerLevel level, List<ResourceKey<Structure>> keys) {
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        List<Holder<Structure>> holders = new ArrayList<>();
        for (ResourceKey<Structure> k : keys) registry.getHolder(k).ifPresent(holders::add);
        if (holders.isEmpty()) return new ChunkPos(0, 0);
        Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, HolderSet.direct(holders), BlockPos.ZERO, 64, false);
        if (found == null) {
            Dorohedoro.LOGGER.warn("Soak: no {} found near the origin of {}", keys, level.dimension().location());
            return new ChunkPos(0, 0);
        }
        Dorohedoro.LOGGER.info("Soak: {} at {} in {}", found.getSecond().unwrapKey().map(ResourceKey::location).orElse(null),
                found.getFirst(), level.dimension().location());
        return new ChunkPos(found.getFirst());
    }

    /** Chunks in rings outward from the centre, the order HoleQa uses, so every run asks for them the same way. */
    private static List<ChunkPos> square(ChunkPos centre, int radius) {
        List<ChunkPos> list = new ArrayList<>();
        for (int ring = 0; ring <= radius; ring++)
            for (int x = -ring; x <= ring; x++)
                for (int z = -ring; z <= ring; z++)
                    if (Math.max(Math.abs(x), Math.abs(z)) == ring) list.add(new ChunkPos(centre.x + x, centre.z + z));
        return list;
    }

    private static Recording record(String name) {
        if (!Boolean.parseBoolean(System.getProperty(PROPERTY + ".jfr", "true"))) return null;
        try {
            Recording r = new Recording(Configuration.getConfiguration(System.getProperty(PROPERTY + ".jfc", "profile")));
            r.setName(name);
            r.setToDisk(true);
            r.start();
            return r;
        } catch (Exception e) {
            Dorohedoro.LOGGER.error("Soak: could not start a flight recording", e);
            return null;
        }
    }

    private static void finish(Recording r, Path file) {
        if (r == null) return;
        try {
            r.stop();
            r.dump(file);
        } catch (IOException e) {
            Dorohedoro.LOGGER.error("Soak: could not write {}", file, e);
        } finally {
            r.close();
        }
    }

    private static void write(Path file, JsonObject report) throws IOException {
        Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(report));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Generation

    /**
     * Phase 8 proof at the level of single answers: every column and biome cell of a site, computed with worldgen's
     * memos (GenMemo) off, then on in vanilla's fill order, then on in a shuffled order. Any difference is counted per
     * function. Only the Hole and Hell remember answers, so other realms are skipped (null).
     */
    public static final class MemoEquivalence {
        private static final int FUNCTIONS = 10;
        private static final String[] NAMES = {"plan.regionAt", "plan.terrainBlendAt", "plan.districtAt",
                "plan.isColdDistrict", "HoleRegions42.at", "HoleRegions42.atAnywhere", "HoleRegions42.terrainBlend",
                "HoleRegions42.terrainBlendAnywhere", "District.at", "ColdDistricts17.isCold"};

        public static JsonObject check(ServerLevel level, ChunkPos centre, int radius) {
            BiomeSource biomes = level.getChunkSource().getGenerator().getBiomeSource();
            if (!(biomes instanceof HoleBiomeSource) && !(biomes instanceof HellBiomeSource)) return null;
            Climate.Sampler climate = level.getChunkSource().randomState().sampler();
            CityPlan plan = level.getChunkSource().getGenerator() instanceof HoleChunkGenerator hole ? hole.plan(level) : null;
            JsonObject out = new JsonObject();
            try {
                if (plan != null) columns(out, plan, climate, centre, radius);
                biomes(out, level, biomes, climate, centre, radius);
            } finally {
                GenMemo.off = false;
            }
            return out;
        }

        private static void columns(JsonObject out, CityPlan plan, Climate.Sampler climate, ChunkPos centre, int radius) {
            int minX = (centre.x - radius) * 16, minZ = (centre.z - radius) * 16, size = (2 * radius + 1) * 16;
            int n = size * size;
            long[] fresh = new long[n * FUNCTIONS];
            long[] got = new long[FUNCTIONS];
            GenMemo.off = true;
            for (int i = 0; i < n; i++) column(plan, climate, minX + i / size, minZ + i % size, fresh, i * FUNCTIONS);
            GenMemo.off = false;
            long[] mismatches = new long[FUNCTIONS];
            int[] order = new int[n];
            for (int i = 0; i < n; i++) order[i] = i;
            for (int pass = 0; pass < 2; pass++) {
                if (pass == 1) shuffle(order);
                for (int i : order) {
                    column(plan, climate, minX + i / size, minZ + i % size, got, 0);
                    for (int f = 0; f < FUNCTIONS; f++) if (got[f] != fresh[i * FUNCTIONS + f]) mismatches[f]++;
                }
            }
            out.addProperty("columns", n);
            JsonObject byFunction = new JsonObject();
            long total = 0;
            for (int f = 0; f < FUNCTIONS; f++) {
                byFunction.addProperty(NAMES[f], mismatches[f]);
                total += mismatches[f];
            }
            out.add("column_mismatches_by_function", byFunction);
            out.addProperty("column_mismatches", total);
        }

        private static void column(CityPlan plan, Climate.Sampler climate, int x, int z, long[] dst, int at) {
            dst[at] = plan.regionAt(x, z).ordinal();
            dst[at + 1] = Double.doubleToRawLongBits(plan.terrainBlendAt(x, z));
            dst[at + 2] = plan.districtAt(x, z).ordinal();
            dst[at + 3] = plan.isColdDistrict(x, z) ? 1 : 0;
            dst[at + 4] = HoleRegions42.at(climate, x, z).ordinal();
            dst[at + 5] = HoleRegions42.atAnywhere(climate, x, z).ordinal();
            dst[at + 6] = Double.doubleToRawLongBits(HoleRegions42.terrainBlend(climate, x, z));
            dst[at + 7] = Double.doubleToRawLongBits(HoleRegions42.terrainBlendAnywhere(climate, x, z));
            dst[at + 8] = District.at(climate, x, z).ordinal();
            dst[at + 9] = ColdDistricts17.isCold(climate, x, z) ? 1 : 0;
        }

        /** Every biome cell of the site's chunks, full height. */
        private static void biomes(JsonObject out, ServerLevel level, BiomeSource biomes, Climate.Sampler climate,
                                   ChunkPos centre, int radius) {
            int chunks = 2 * radius + 1;
            int minQX = QuartPos.fromSection(centre.x - radius), minQZ = QuartPos.fromSection(centre.z - radius);
            int minQY = QuartPos.fromBlock(level.getMinBuildHeight());
            int height = QuartPos.fromBlock(level.getMaxBuildHeight()) - minQY;
            int side = chunks * 4;
            int n = side * side * height;
            // Vanilla's fill order: chunk by chunk, bottom to top, then x, y, z inside each 4x4x4 section.
            int[] order = new int[n];
            int k = 0;
            for (int cx = 0; cx < chunks; cx++)
                for (int cz = 0; cz < chunks; cz++)
                    for (int sy = 0; sy < height; sy += 4)
                        for (int lx = 0; lx < 4; lx++)
                            for (int ly = sy; ly < Math.min(sy + 4, height); ly++)
                                for (int lz = 0; lz < 4; lz++)
                                    order[k++] = ((cx * 4 + lx) * side + (cz * 4 + lz)) * height + ly;
            Object[] fresh = new Object[n];
            GenMemo.off = true;
            for (int i : order) fresh[i] = biome(biomes, climate, i, side, height, minQX, minQY, minQZ);
            GenMemo.off = false;
            long mismatches = 0;
            for (int pass = 0; pass < 2; pass++) {
                if (pass == 1) shuffle(order);
                for (int i : order) if (biome(biomes, climate, i, side, height, minQX, minQY, minQZ) != fresh[i]) mismatches++;
            }
            out.addProperty("biome_cells", n);
            out.addProperty("biome_mismatches", mismatches);
        }

        private static Holder<Biome> biome(BiomeSource biomes, Climate.Sampler climate, int i, int side, int height,
                                           int minQX, int minQY, int minQZ) {
            int qy = i % height;
            int column = i / height;
            return biomes.getNoiseBiome(minQX + column / side, minQY + qy, minQZ + column % side, climate);
        }

        private static void shuffle(int[] order) {
            Random random = new Random(0x8A5EL);
            for (int i = order.length - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                int t = order[i];
                order[i] = order[j];
                order[j] = t;
            }
        }
    }

    private static long processCpuNanos() {
        return ((com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean()).getProcessCpuTime();
    }

    private static final class GenRun {
        private final MinecraftServer server;

        GenRun(MinecraftServer server) {
            this.server = server;
        }

        void execute() throws IOException {
            Path dir = out(server);
            int radius = radius("radius", 10);
            JsonObject report = new JsonObject();
            report.addProperty("seed", server.overworld().getSeed());
            report.addProperty("radius_chunks", radius);
            // Off times the same build as it was before worldgen remembered answers, for a like-for-like comparison.
            boolean memo = Boolean.parseBoolean(System.getProperty("dorohedoro.soak.memo", "true"));
            report.addProperty("memo", memo);
            JsonObject phases = new JsonObject();
            for (Site site : sites(server, true)) {
                List<ChunkPos> positions = square(site.centre(), radius);
                GenMemo.off = !memo;
                Recording r = record("gen-" + site.name());
                long cpuStart = processCpuNanos();
                long start = System.nanoTime();
                List<ChunkAccess> chunks = new ArrayList<>(positions.size());
                for (ChunkPos pos : positions) chunks.add(site.level().getChunk(pos.x, pos.z));
                // In play this runs on the next level tick; it is part of what the player's world becomes.
                if (site.level().dimension().equals(RealmBiomes.SORCERERS_WORLD)) SettlementTidy.flush(site.level());
                double seconds = (System.nanoTime() - start) / 1.0e9;
                double cpuSeconds = (processCpuNanos() - cpuStart) / 1.0e9;
                GenMemo.off = false;
                finish(r, dir.resolve("gen-" + site.name() + ".jfr"));

                JsonObject phase = new JsonObject();
                phase.addProperty("dimension", site.level().dimension().location().toString());
                phase.addProperty("centre", site.centre().x + "," + site.centre().z);
                phase.addProperty("chunks", positions.size());
                phase.addProperty("seconds", seconds);
                phase.addProperty("ms_per_chunk", seconds * 1000.0 / positions.size());
                // CPU time of the whole server process: less swayed than wall time by other programs on the machine.
                phase.addProperty("cpu_seconds", cpuSeconds);
                phase.addProperty("cpu_ms_per_chunk", cpuSeconds * 1000.0 / positions.size());
                Map<String, String> hashes = new TreeMap<>();
                for (int i = 0; i < positions.size(); i++) {
                    ChunkPos pos = positions.get(i);
                    hashes.put(pos.x + "," + pos.z, hash(site.level(), chunks.get(i)));
                    dump(dir, site, pos, chunks.get(i));
                }
                if (Boolean.getBoolean(PROPERTY + ".blocks")) writeBlocks(dir.resolve("blocks-" + site.name() + ".bin.gz"), positions, chunks);
                JsonObject h = new JsonObject();
                hashes.forEach(h::addProperty);
                phase.add("chunk_hashes", h);
                JsonObject equivalence = MemoEquivalence.check(site.level(), site.centre(), radius);
                if (equivalence != null) {
                    phase.add("memo_equivalence", equivalence);
                    Dorohedoro.LOGGER.info("Soak gen {}: memo equivalence {}", site.name(), equivalence);
                }
                phases.add(site.name(), phase);
                Dorohedoro.LOGGER.info("Soak gen {}: {} chunks in {} s ({} ms/chunk)", site.name(), positions.size(),
                        String.format("%.1f", seconds), String.format("%.1f", seconds * 1000.0 / positions.size()));
            }
            report.add("phases", phases);
            write(dir.resolve("gen-report.json"), report);
        }

        /**
         * Every block state, biome and block entity of the chunk, by registry id and saved data, so identity hash codes
         * (which change every launch) never enter it.
         */
        /** Three hashes, "blocks/biomes/block entities", so a difference says what kind it is. */
        private static String hash(ServerLevel level, ChunkAccess chunk) {
            long blocks = 1125899906842597L, biomes = blocks, entities = blocks;
            for (LevelChunkSection section : chunk.getSections()) {
                if (section.hasOnlyAir()) {
                    blocks = blocks * 31 + 7;
                } else {
                    for (int y = 0; y < 16; y++)
                        for (int z = 0; z < 16; z++)
                            for (int x = 0; x < 16; x++)
                                blocks = blocks * 31 + Block.getId(section.getBlockState(x, y, z));
                }
                for (int y = 0; y < 4; y++)
                    for (int z = 0; z < 4; z++)
                        for (int x = 0; x < 4; x++) {
                            Holder<Biome> biome = section.getNoiseBiome(x, y, z);
                            biomes = biomes * 31 + biome.unwrapKey().map(k -> k.location().toString()).orElse("?").hashCode();
                        }
            }
            for (String line : blockEntities(level, chunk)) entities = entities * 31 + line.hashCode();
            return Long.toHexString(blocks) + "/" + Long.toHexString(biomes) + "/" + Long.toHexString(entities);
        }

        private static List<String> blockEntities(ServerLevel level, ChunkAccess chunk) {
            List<BlockPos> positions = new ArrayList<>(chunk.getBlockEntitiesPos());
            positions.sort(BlockPos::compareTo);
            List<String> out = new ArrayList<>();
            for (BlockPos pos : positions) {
                BlockEntity be = chunk.getBlockEntity(pos);
                out.add(pos.toShortString() + " " + (be == null ? "-" : tagMap(be.saveWithFullMetadata(level.registryAccess()))));
            }
            return out;
        }

        /** Every block and block entity of the chunks named by dorohedoro.soak.dump ("hole:x,z;hell:x,z"), for diffing runs. */
        /**
         * Every block of the site's chunks, for a block-by-block comparison of two runs (tools/perf/diff-blocks.mjs):
         * "DHB1", the lowest y, the chunk count, then per chunk its x, z, section count and one palette index per block
         * (y, then z, then x in each section), then the palette's block states as text.
         */
        private static void writeBlocks(Path file, List<ChunkPos> positions, List<ChunkAccess> chunks) throws IOException {
            Map<BlockState, Integer> palette = new IdentityHashMap<>();
            List<BlockState> states = new ArrayList<>();
            try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(
                    new GZIPOutputStream(Files.newOutputStream(file), 1 << 16), 1 << 16))) {
                out.writeBytes("DHB1");
                out.writeInt(chunks.get(0).getMinBuildHeight());
                out.writeInt(chunks.size());
                for (int i = 0; i < chunks.size(); i++) {
                    LevelChunkSection[] sections = chunks.get(i).getSections();
                    out.writeInt(positions.get(i).x);
                    out.writeInt(positions.get(i).z);
                    out.writeInt(sections.length);
                    for (LevelChunkSection section : sections)
                        for (int y = 0; y < 16; y++)
                            for (int z = 0; z < 16; z++)
                                for (int x = 0; x < 16; x++) {
                                    BlockState state = section.getBlockState(x, y, z);
                                    Integer id = palette.get(state);
                                    if (id == null) {
                                        id = states.size();
                                        palette.put(state, id);
                                        states.add(state);
                                    }
                                    out.writeShort(id);
                                }
                }
                out.writeInt(states.size());
                for (BlockState state : states) out.writeUTF(state.toString());
            }
        }

        private static void dump(Path dir, Site site, ChunkPos pos, ChunkAccess chunk) throws IOException {
            String wanted = ";" + System.getProperty(PROPERTY + ".dump", "") + ";";
            if (!wanted.contains(";" + site.name() + ":" + pos.x + "," + pos.z + ";")) return;
            StringBuilder out = new StringBuilder();
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int y = chunk.getMinBuildHeight(); y < chunk.getMaxBuildHeight(); y++)
                for (int z = 0; z < 16; z++)
                    for (int x = 0; x < 16; x++)
                        out.append(x).append(' ').append(y).append(' ').append(z).append(' ')
                                .append(chunk.getBlockState(p.set(pos.getMinBlockX() + x, y, pos.getMinBlockZ() + z))).append('\n');
            for (String line : blockEntities(site.level(), chunk)) out.append("BE ").append(line).append('\n');
            Files.writeString(dir.resolve("dump-" + site.name() + "-" + pos.x + "_" + pos.z + ".txt"), out.toString());
        }

        private static Map<String, String> tagMap(CompoundTag tag) {
            Map<String, String> map = new TreeMap<>();
            for (String k : tag.getAllKeys()) {
                var t = tag.get(k);
                map.put(k, t instanceof CompoundTag c ? tagMap(c).toString() : String.valueOf(t));
            }
            return map;
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Steady-state ticking

    private static final class TickRun {
        private final MinecraftServer server;
        private final int warmup = Integer.getInteger(PROPERTY + ".warmup", 1200);
        private final int measure = Integer.getInteger(PROPERTY + ".measure", 6000);
        private final int restage = Integer.getInteger(PROPERTY + ".restage", 1200);
        final List<ServerPlayer> players = new ArrayList<>();
        private final List<EmbeddedChannel> channels = new ArrayList<>();
        private final List<Site> sites = new ArrayList<>();
        private final List<Entity> staged = new ArrayList<>();
        private final RandomSource random = RandomSource.create(20261218L);
        private final long[] tickNanos;
        private int tick;
        private long tickStart;
        private Recording recording;
        private int stagedTotal;
        private final JsonArray restages = new JsonArray();

        TickRun(MinecraftServer server) {
            this.server = server;
            this.tickNanos = new long[measure];
        }

        void start() {
            int pregen = radius("pregen", server.getPlayerList().getViewDistance() + 1);
            for (Site site : sites(server, false)) {
                long t = System.nanoTime();
                for (ChunkPos pos : square(site.centre(), pregen)) site.level().getChunk(pos.x, pos.z);
                Dorohedoro.LOGGER.info("Soak: pre-generated {} around {} in {} s", site.name(), site.centre(),
                        String.format("%.1f", (System.nanoTime() - t) / 1.0e9));
                sites.add(site);
            }
            for (Site site : sites) players.add(mockPlayer(site));
            // Rain in the Hole: the toxin, the weather hazards and their checks all run.
            server.overworld().setWeatherParameters(0, warmup + measure + 1200, true, false);
        }

        private ServerPlayer mockPlayer(Site site) {
            GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(("soak-" + site.name()).getBytes()), "soak_" + site.name());
            int view = server.getPlayerList().getViewDistance();
            ClientInformation info = new ClientInformation("en_us", view, ChatVisiblity.FULL, true, 127, HumanoidArm.RIGHT, false, true);
            CommonListenerCookie cookie = new CommonListenerCookie(profile, 0, info, false, ConnectionType.NEOFORGE);
            ServerPlayer player = new ServerPlayer(server, site.level(), profile, info);
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            channels.add(new EmbeddedChannel(connection));
            NetworkRegistry.configureMockConnection(connection);
            server.getPlayerList().placeNewPlayer(connection, player, cookie);
            BlockPos feet = standable(site.level(), site.centre().getMiddleBlockX(), site.centre().getMiddleBlockZ());
            player.teleportTo(site.level(), feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 0);
            keepAlive(player);
            Dorohedoro.LOGGER.info("Soak: {} placed at {} in {}", profile.getName(), feet, site.level().dimension().location());
            return player;
        }

        private static BlockPos standable(ServerLevel level, int x, int z) {
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            return new BlockPos(x, Math.max(y, level.getMinBuildHeight() + 1), z);
        }

        private static void keepAlive(ServerPlayer player) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 4, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 400, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 400, 0, false, false));
        }

        void pre() {
            tickStart = System.nanoTime();
        }

        void post() throws IOException {
            for (ServerPlayer player : players) {
                // A real client's connection ticks the player; the mock connection is not in the server's list.
                if (!player.hasDisconnected()) player.doTick();
                // Acknowledge chunk batches as a client would, so chunks and entity tracking keep flowing.
                player.connection.chunkSender.onChunkBatchReceivedByClient(64F);
                if (tick % 200 == 0) keepAlive(player);
                if (player.getHealth() < player.getMaxHealth()) player.setHealth(player.getMaxHealth());
            }
            // Packets to the mock clients go nowhere: drop them so they do not pile up.
            for (EmbeddedChannel channel : channels) {
                channel.outboundMessages().clear();
                channel.inboundMessages().clear();
            }
            int at = tick - warmup;
            if (at >= 0 && at < measure) tickNanos[at] = System.nanoTime() - tickStart;
            if (at >= 0 && at < measure && at % restage == 0) stage();
            if (at == 0) {
                recording = record("tick");
                Dorohedoro.LOGGER.info("Soak: measuring {} ticks", measure);
            }
            if (at == measure) {
                finish(recording, out(server).resolve("tick.jfr"));
                report();
                tickRun = null;
                server.halt(false);
            }
            tick++;
        }

        /** Fresh fighters every {@code restage} ticks, so each run carries the same fighting load. */
        private void stage() {
            int alive = 0;
            for (Entity e : staged) if (e.isAlive()) alive++;
            JsonObject note = new JsonObject();
            note.addProperty("tick", tick);
            note.addProperty("staged_alive_before", alive);
            restages.add(note);
            for (Entity e : staged) if (e.isAlive()) e.discard();
            staged.clear();
            ServerPlayer hole = players.get(0);
            ServerLevel level = hole.serverLevel();
            BlockPos near = hole.blockPosition();
            // Militia patrol against a Cross-Eyes gang: the militia target monsters, the gang the militia.
            MilitiaState state = MilitiaState.loadForQa(new CompoundTag(), null);
            state.setStage(3);
            state.setSupport(50);
            state.setStrength(60);
            state.setExtremism(50);
            List<? extends Entity> patrol = MilitiaSpawner.spawnPatrol(level, near, random, state);
            staged.addAll(patrol);
            BlockPos gangAt = patrol.isEmpty() ? near.offset(20, 0, 0) : patrol.get(0).blockPosition().offset(8, 0, 0);
            for (int i = 0; i < 4; i++) {
                CrossEyesEntity member = ModEntities.CROSS_EYES.get().create(level);
                if (member == null) continue;
                place(level, member, gangAt.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2));
            }
            // Cast pairs set on each other: blows, guards, combos and their magic.
            CastEntity.Who[][] pairs = {
                    {CastEntity.Who.EN, CastEntity.Who.NOI}, {CastEntity.Who.SHIN, CastEntity.Who.FUJITA},
                    {CastEntity.Who.EBISU, CastEntity.Who.TURKEY}};
            int ring = 0;
            for (CastEntity.Who[] pair : pairs) {
                double angle = Math.PI * 2 * ring++ / pairs.length;
                BlockPos at = near.offset((int) Math.round(Math.cos(angle) * 18), 0, (int) Math.round(Math.sin(angle) * 18));
                CastEntity a = ModEntities.CAST.get(pair[0]).get().create(level);
                CastEntity b = ModEntities.CAST.get(pair[1]).get().create(level);
                if (a == null || b == null) continue;
                place(level, a, at);
                place(level, b, at.offset(3, 0, 0));
                a.setTarget(b);
                a.setLastHurtByMob(b);
                b.setTarget(a);
                b.setLastHurtByMob(a);
            }
            stagedTotal += staged.size();
        }

        private void place(ServerLevel level, Mob mob, BlockPos around) {
            BlockPos feet = standable(level, around.getX(), around.getZ());
            mob.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, random.nextFloat() * 360F, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(feet), MobSpawnType.EVENT, null);
            level.addFreshEntity(mob);
            staged.add(mob);
        }

        private void report() throws IOException {
            JsonObject report = new JsonObject();
            report.addProperty("seed", server.overworld().getSeed());
            report.addProperty("warmup_ticks", warmup);
            report.addProperty("measured_ticks", measure);
            report.addProperty("view_distance", server.getPlayerList().getViewDistance());
            report.addProperty("simulation_distance", server.getPlayerList().getSimulationDistance());
            long[] sorted = tickNanos.clone();
            Arrays.sort(sorted);
            double mean = Arrays.stream(tickNanos).average().orElse(0) / 1e6;
            report.addProperty("mspt_mean", mean);
            report.addProperty("mspt_p50", sorted[sorted.length / 2] / 1e6);
            report.addProperty("mspt_p95", sorted[(int) (sorted.length * 0.95)] / 1e6);
            report.addProperty("mspt_p99", sorted[(int) (sorted.length * 0.99)] / 1e6);
            report.addProperty("mspt_max", sorted[sorted.length - 1] / 1e6);
            report.addProperty("staged_entities", stagedTotal);
            report.add("restages", restages);
            JsonObject levels = new JsonObject();
            for (ServerLevel level : server.getAllLevels()) {
                JsonObject l = new JsonObject();
                Map<String, Integer> census = new TreeMap<>();
                int total = 0;
                for (Entity e : level.getAllEntities()) {
                    total++;
                    String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
                    census.merge(id, 1, Integer::sum);
                }
                l.addProperty("entities", total);
                l.addProperty("loaded_chunks", level.getChunkSource().getLoadedChunksCount());
                JsonObject c = new JsonObject();
                census.forEach(c::addProperty);
                l.add("census", c);
                levels.add(level.dimension().location().toString(), l);
            }
            report.add("levels", levels);
            JsonArray who = new JsonArray();
            for (ServerPlayer p : players) {
                JsonObject o = new JsonObject();
                o.addProperty("name", p.getGameProfile().getName());
                o.addProperty("dimension", p.level().dimension().location().toString());
                o.addProperty("pos", p.blockPosition().toShortString());
                o.addProperty("alive", p.isAlive());
                who.add(o);
            }
            report.add("players", who);
            write(out(server).resolve("tick-report.json"), report);
            Dorohedoro.LOGGER.info("Soak: done, mean {} ms per tick over {} ticks", String.format("%.2f", mean), measure);
        }
    }
}
