package com.dorohedoro.hole.qa;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.worldgen.RealmBiomes;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Headless check of the Sorcerers' World and Hell on a real dedicated server. Runs only with
 * {@code -Ddorohedoro.realmqa=<radius in chunks>}. For each realm it generates two square regions (around the origin and
 * far out), then records biomes, surface heights and a block census of the surface and underground, checks the rules the
 * spec sets (the Sorcerers' World is dry; Hell has no water, no Nether blocks and real ore), writes
 * {@code realmqa/report.json} and stops the server.
 */
@EventBusSubscriber(modid = Dorohedoro.MOD_ID)
public final class RealmQa {
    private static final String PROPERTY = "dorohedoro.realmqa";

    private RealmQa() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        String radius = System.getProperty(PROPERTY, "");
        if (radius.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        JsonObject report = new JsonObject();
        JsonArray checks = new JsonArray();
        int[] failures = {0};
        int r = Integer.parseInt(radius);
        try {
            for (ResourceKey<Level> key : new ResourceKey[]{RealmBiomes.SORCERERS_WORLD, RealmBiomes.HELL}) {
                ServerLevel level = server.getLevel(key);
                check(checks, failures, key.location() + " is loaded", level != null, "");
                if (level == null) {
                    continue;
                }
                JsonObject realm = new JsonObject();
                Survey near = survey(level, 0, 0, r);
                // Nine small sites on a 1,600-block grid, for the overall land and biome mix.
                Survey far = new Survey();
                for (int gx = -1; gx <= 1; gx++) {
                    for (int gz = -1; gz <= 1; gz++) {
                        if (gx != 0 || gz != 0) {
                            far = far.plus(survey(level, gx * 1600 + 37, gz * 1600 - 91, 1));
                        }
                    }
                }
                realm.add("origin", near.json());
                realm.add("far", far.json());
                report.add(key.location().getPath(), realm);
                if (key == RealmBiomes.SORCERERS_WORLD) {
                    sorcerersChecks(checks, failures, near, far);
                    gatehouseChecks(checks, failures, level, r, realm);
                } else {
                    hellChecks(checks, failures, near, far);
                }
            }
        } catch (Exception e) {
            Dorohedoro.LOGGER.error("Realm QA failed", e);
            check(checks, failures, "survey ran without an exception", false, e.toString());
        }
        report.addProperty("failures", failures[0]);
        report.addProperty("checks_total", checks.size());
        report.add("checks", checks);
        try {
            Path dir = server.getServerDirectory().resolve("realmqa");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("report.json"), new GsonBuilder().setPrettyPrinting().create().toJson(report));
        } catch (Exception e) {
            Dorohedoro.LOGGER.error("Could not write realm QA report", e);
        }
        Dorohedoro.LOGGER.info("REALMQA done: {} of {} checks failed", failures[0], checks.size());
        server.halt(false);
    }

    private static void sorcerersChecks(JsonArray checks, int[] failures, Survey near, Survey far) {
        Survey both = near.plus(far);
        check(checks, failures, "Sorcerers' World: no biome has precipitation", both.wetBiomes.isEmpty(), both.wetBiomes.toString());
        check(checks, failures, "Sorcerers' World: at least 3 surface biomes", both.surfaceBiomes.size() >= 3, both.surfaceBiomes.keySet().toString());
        check(checks, failures, "Sorcerers' World: has trees (logs or leaves on top)", both.count(both.surface, "_log") + both.count(both.surface, "leaves") > 0, "");
        check(checks, failures, "Sorcerers' World: has stone and ore underground", both.count(both.underground, "stone") > 0 && both.count(both.underground, "_ore") > 0, "");
        check(checks, failures, "Sorcerers' World: no Hole or Hell blocks", both.count(both.surface, "dorohedoro:hell") == 0, "");
        check(checks, failures, "Sorcerers' World: the origin is land (doors from the Hole's spawn arrive here)", near.landShare() > 0.9,
                String.format("%.2f land, biomes %s", near.landShare(), near.surfaceBiomes.keySet()));
        check(checks, failures, "Sorcerers' World: surface is mostly land between y=50 and y=160",
                both.landShare() > 0.6, String.format("%.2f land, heights %d..%d", both.landShare(), both.minY, both.maxY));
    }

    /** The guaranteed En Family gatehouse near the origin, and how many generated within the surveyed radius. */
    private static void gatehouseChecks(JsonArray checks, int[] failures, ServerLevel level, int r, JsonObject realm) {
        int gx = com.dorohedoro.hole.worldgen.EnGatehouseFeature.GUARANTEED_CHUNK_X;
        int gz = com.dorohedoro.hole.worldgen.EnGatehouseFeature.GUARANTEED_CHUNK_Z;
        java.util.List<String> doors = new java.util.ArrayList<>();
        boolean guaranteed = false;
        boolean ownerless = true;
        for (int cx = -r; cx <= r; cx++) {
            for (int cz = -r; cz <= r; cz++) {
                // Worldgen block entities stay pending until the chunk ticks or the position is asked for, so find the
                // doors by block and ask for each one.
                var chunk = level.getChunk(cx, cz);
                java.util.List<net.minecraft.core.BlockPos> found = new java.util.ArrayList<>();
                for (var p : net.minecraft.core.BlockPos.betweenClosed(chunk.getPos().getMinBlockX(), level.getSeaLevel() - 20, chunk.getPos().getMinBlockZ(),
                        chunk.getPos().getMaxBlockX(), level.getMaxBuildHeight() - 1, chunk.getPos().getMaxBlockZ())) {
                    var st = chunk.getBlockState(p);
                    if (st.is(com.dorohedoro.hole.registry.ModDoors.EN_FAMILY_DOOR.get())
                            && st.getValue(net.minecraft.world.level.block.DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) {
                        found.add(p.immutable());
                    }
                }
                for (var pos : found) {
                    if (level.getBlockEntity(pos) instanceof com.dorohedoro.hole.door.DoorAnchorBlockEntity door) {
                        var be = door;
                        doors.add(be.getBlockPos().toShortString());
                        guaranteed |= cx == gx && cz == gz;
                        ownerless &= door.owner() == null && door.linkId() == null;
                    }
                }
            }
        }
        realm.addProperty("en_gatehouses_within_radius", doors.size());
        int stems = 0, caps = 0, doorBlocks = 0;
        var chunk = level.getChunk(gx, gz);
        for (var p : net.minecraft.core.BlockPos.betweenClosed(chunk.getPos().getMinBlockX(), level.getMinBuildHeight(), chunk.getPos().getMinBlockZ(),
                chunk.getPos().getMaxBlockX(), level.getMaxBuildHeight() - 1, chunk.getPos().getMaxBlockZ())) {
            var st = level.getBlockState(p);
            stems += st.is(net.minecraft.world.level.block.Blocks.MUSHROOM_STEM) ? 1 : 0;
            caps += st.is(net.minecraft.world.level.block.Blocks.RED_MUSHROOM_BLOCK) ? 1 : 0;
            doorBlocks += st.is(com.dorohedoro.hole.registry.ModDoors.EN_FAMILY_DOOR.get()) ? 1 : 0;
        }
        realm.addProperty("guaranteed_chunk_stems_caps_doors", stems + "/" + caps + "/" + doorBlocks);
        check(checks, failures, "Sorcerers' World: the guaranteed En Family gatehouse stands in chunk " + gx + ", " + gz, guaranteed, doors.toString());
        check(checks, failures, "Sorcerers' World: generated En Family Doors are ownerless and unlinked", !doors.isEmpty() && ownerless, "");
    }

    private static void hellChecks(JsonArray checks, int[] failures, Survey near, Survey far) {
        Survey both = near.plus(far);
        check(checks, failures, "Hell: surface is ash soil and hell rock", both.count(both.surface, "dorohedoro:ash_soil") + both.count(both.surface, "dorohedoro:hell_rock") > both.columns * 0.8,
                both.top(both.surface));
        check(checks, failures, "Hell: no water anywhere sampled", both.count(both.surface, "water") == 0 && both.count(both.underground, "water") == 0, "");
        check(checks, failures, "Hell: no Nether blocks (not a Nether reskin)",
                both.count(both.surface, "netherrack") + both.count(both.underground, "netherrack") + both.count(both.surface, "soul_sand") == 0, "");
        check(checks, failures, "Hell: no trees", both.count(both.surface, "_log") + both.count(both.surface, "leaves") == 0, "");
        check(checks, failures, "Hell: has ore in hell rock", both.count(both.underground, "_ore") > 0, both.top(both.underground));
        check(checks, failures, "Hell: open sky (no ceiling): surface below the build top", both.maxY < 300, "max " + both.maxY);
        check(checks, failures, "Hell: at least 2 surface biomes", both.surfaceBiomes.size() >= 2, both.surfaceBiomes.keySet().toString());
    }

    private static void check(JsonArray checks, int[] failures, String name, boolean passed, String detail) {
        JsonObject c = new JsonObject();
        c.addProperty("name", name);
        c.addProperty("passed", passed);
        c.addProperty("detail", detail);
        checks.add(c);
        if (!passed) {
            failures[0]++;
        }
        Dorohedoro.LOGGER.info("REALMQA {} {} {}", passed ? "PASS" : "FAIL", name, detail);
    }

    /** Samples every 4th column of a square of chunks. */
    private static Survey survey(ServerLevel level, int centreX, int centreZ, int radius) {
        Survey s = new Survey();
        long started = System.nanoTime();
        int cx = centreX >> 4, cz = centreZ >> 4;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                ChunkAccess chunk = level.getChunk(cx + dx, cz + dz);
                s.chunks++;
                for (int x = 0; x < 16; x += 4) {
                    for (int z = 0; z < 16; z += 4) {
                        int wx = chunk.getPos().getMinBlockX() + x, wz = chunk.getPos().getMinBlockZ() + z;
                        // The live surface after decoration, so trees and placed features count.
                        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, chunk.getPos().getMinBlockX() + x, chunk.getPos().getMinBlockZ() + z) - 1;
                        BlockPos surfacePos = new BlockPos(wx, top, wz);
                        BlockState surface = level.getBlockState(surfacePos);
                        s.columns++;
                        s.minY = Math.min(s.minY, top);
                        s.maxY = Math.max(s.maxY, top);
                        if (top >= 50 && top <= 160 && !surface.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) {
                            s.land++;
                        }
                        s.add(s.surface, surface);
                        Holder<Biome> biome = level.getBiome(surfacePos.above());
                        String biomeId = biome.unwrapKey().map(k -> k.location().toString()).orElse("?");
                        s.surfaceBiomes.merge(biomeId, 1, Integer::sum);
                        if (biome.value().getPrecipitationAt(surfacePos.above()) != Biome.Precipitation.NONE) {
                            s.wetBiomes.merge(biomeId, 1, Integer::sum);
                        }
                        for (int y = level.getMinBuildHeight() + 6; y < Math.min(top, 60); y += 3) {
                            s.add(s.underground, level.getBlockState(new BlockPos(wx, y, wz)));
                        }
                    }
                }
            }
        }
        s.millisPerChunk = (System.nanoTime() - started) / 1.0e6 / s.chunks;
        return s;
    }

    private static final class Survey {
        int chunks;
        int columns;
        int land;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        double millisPerChunk;
        final Map<String, Integer> surface = new TreeMap<>();
        final Map<String, Integer> underground = new TreeMap<>();
        final Map<String, Integer> surfaceBiomes = new TreeMap<>();
        final Map<String, Integer> wetBiomes = new TreeMap<>();

        void add(Map<String, Integer> census, BlockState state) {
            if (!state.is(Blocks.AIR) && !state.is(Blocks.CAVE_AIR)) {
                census.merge(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(), 1, Integer::sum);
            }
        }

        int count(Map<String, Integer> census, String fragment) {
            return census.entrySet().stream().filter(e -> e.getKey().contains(fragment)).mapToInt(Map.Entry::getValue).sum();
        }

        double landShare() {
            return columns == 0 ? 0 : land / (double) columns;
        }

        String top(Map<String, Integer> census) {
            return census.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(6)
                    .map(e -> e.getKey() + "=" + e.getValue()).toList().toString();
        }

        Survey plus(Survey o) {
            Survey s = new Survey();
            s.chunks = chunks + o.chunks;
            s.millisPerChunk = s.chunks == 0 ? 0 : (millisPerChunk * chunks + o.millisPerChunk * o.chunks) / s.chunks;
            s.columns = columns + o.columns;
            s.land = land + o.land;
            s.minY = Math.min(minY, o.minY);
            s.maxY = Math.max(maxY, o.maxY);
            for (Survey from : new Survey[]{this, o}) {
                from.surface.forEach((k, v) -> s.surface.merge(k, v, Integer::sum));
                from.underground.forEach((k, v) -> s.underground.merge(k, v, Integer::sum));
                from.surfaceBiomes.forEach((k, v) -> s.surfaceBiomes.merge(k, v, Integer::sum));
                from.wetBiomes.forEach((k, v) -> s.wetBiomes.merge(k, v, Integer::sum));
            }
            return s;
        }

        JsonObject json() {
            JsonObject o = new JsonObject();
            o.addProperty("chunks", chunks);
            o.addProperty("ms_per_chunk", Math.round(millisPerChunk * 10) / 10.0);
            o.addProperty("surface_min_y", minY);
            o.addProperty("surface_max_y", maxY);
            o.addProperty("land_share", Math.round(landShare() * 100) / 100.0);
            o.addProperty("surface_blocks", top(surface));
            o.addProperty("underground_blocks", top(underground));
            JsonObject biomes = new JsonObject();
            surfaceBiomes.forEach(biomes::addProperty);
            o.add("surface_biomes", biomes);
            return o;
        }
    }
}
