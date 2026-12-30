package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.qa.SoakQa;
import com.dorohedoro.hole.worldgen.GenMemo;
import com.dorohedoro.hole.worldgen.HoleChunkGenerator;
import com.dorohedoro.hole.worldgen.city.CityPlan;
import com.dorohedoro.hole.worldgen.city.CityTerrain40;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * {@code -Pqa_mode=explore}: what docs/PERFORMANCE_PHASE8.md owed in a real client. One game session opens several fresh
 * worlds one after another ({@code -Pqa_explore=12345:on,8675309:off:fly,...}: a seed, worldgen's Phase 8 memos on or
 * off, and {@code fly} to skip the photos). The first world warms the game up and is left out of the timing. In each:
 * <ul>
 *   <li>the plan's provinces, districts and cold districts over 8 x 8 km are fingerprinted, and every remembered answer
 *       near spawn and far out is checked against a fresh one ({@link SoakQa.MemoEquivalence}), so a world that got the
 *       last world's city or biomes would show;</li>
 *   <li>a cold district, a coast and an open province are photographed from the same spots for the same seed;</li>
 *   <li>a spectator makes two flights of 200 blocks over new terrain at 10 blocks a second (creative flight) while
 *       every frame is timed and the chunks loaded round the camera are counted. At 30 blocks a second (an elytra with
 *       rockets) the camera outran generation with the memos on and off, and the frames timed an empty sky.</li>
 * </ul>
 * Everything lands in {@code explore-report.json} and the log.
 */
final class ExploreClientQa {
    private ExploreClientQa() {}

    private static final double SPEED = 0.5;
    private static final int START = 8000, HEIGHT = 150, FLIGHT = 400, FLIGHTS = 2, APART = 2000, VIEW = 10, SETTLE_LIMIT = 900;

    private record Run(long seed, boolean memo, boolean photos) {
        String label() { return seed + (memo ? "-on" : "-off"); }
    }

    private record Site(String name, int x, int y, int z) {}

    private enum Phase { TITLE, OPENING, ARRIVE, PHOTO, SETTLE, FLY, LEAVE }

    private static final List<Run> RUNS = new ArrayList<>();
    static {
        for (String s : System.getProperty("dorohedoro.clientqa.explore", "12345:on,12345:off,8675309:on,8675309:off,12345:on").split(",")) {
            String[] p = s.trim().split(":");
            RUNS.add(new Run(Long.parseLong(p[0]), !"off".equals(p[1]), p.length < 3));
        }
    }

    private static Phase phase = Phase.TITLE;
    private static int index = -1, t, site;
    private static volatile List<Site> sites;
    private static volatile JsonObject world;
    private static final JsonArray REPORT = new JsonArray();
    private static final Map<Long, String> PRINTS = new HashMap<>();
    private static int problems;

    // One flight.
    private static final long[] FRAMES = new long[400_000];
    private static int frames;
    private static boolean timing;
    private static long lastFrame;
    private static int samples, chunksIn, chunksWanted, holesAhead;
    private static double serverBehind;
    private static int flight;
    private static long serverNanos;
    private static final java.util.Set<String> PHOTOGRAPHED = new java.util.HashSet<>();

    static {
        NeoForge.EVENT_BUS.addListener(RenderFrameEvent.Pre.class, e -> {
            long now = System.nanoTime();
            if (timing && lastFrame != 0 && frames < FRAMES.length) FRAMES[frames++] = now - lastFrame;
            lastFrame = now;
        });
    }

    private static Run run() { return RUNS.get(index); }
    private static String tag() { return String.format(Locale.ROOT, "explore-%d-%s", index, run().label()); }

    private static int flightZ() { return START + flight * APART; }

    private static void begin(Phase next) {
        phase = next;
        t = 0;
    }

    static void tick(Minecraft mc) {
        t++;
        MinecraftServer server = mc.getSingleplayerServer();
        LocalPlayer player = mc.player;
        switch (phase) {
            case TITLE -> {
                if (!(mc.screen instanceof TitleScreen) || t < 60) return;
                if (++index >= RUNS.size() || problems > 0) {
                    finish(mc);
                    return;
                }
                mc.options.enableVsync().set(false);
                mc.options.framerateLimit().set(260);
                mc.options.renderDistance().set(12);
                mc.options.simulationDistance().set(6);
                sites = null;
                world = null;
                GenMemo.off = !run().memo();
                ClientQa.createWorld(mc, tag(), run().seed());
                begin(Phase.OPENING);
            }
            case OPENING -> {
                if (mc.level != null && player != null) begin(Phase.ARRIVE);
                else if (t > 20 * 600) {
                    log("TIMED OUT opening " + tag());
                    mc.stop();
                }
            }
            case ARRIVE -> {
                if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
                if (t != 40) return;
                closeScreen(mc);
                mc.options.hideGui = true;
                for (String c : new String[]{"gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamerule doMobSpawning false",
                        "weather clear", "time set 6000", "gamemode spectator @a"}) command(mc, c);
                server.execute(() -> check(server));
                site = -1;
                flight = 0;
                begin(Phase.PHOTO);
            }
            case PHOTO -> photo(mc, player);
            case SETTLE -> {
                if (t == 1) place(mc, START, HEIGHT, flightZ(), -90F, 15F);
                double in = loaded(mc, player);
                if (t < 100 || (in < 0.98 && t < SETTLE_LIMIT)) return;
                // Without terrain the frames would time an empty sky.
                boolean there = in >= 0.98 && Math.abs(player.getX() - START) < 2 && Math.abs(player.getZ() - flightZ()) < 2;
                verdict("view_loaded_before_the_flight", there, String.format(Locale.ROOT, "%.0f%% of the view, %d ticks after arriving, at x %.0f", in * 100, t, player.getX()));
                if (!there) {
                    begin(Phase.LEAVE);
                    return;
                }
                world.addProperty("settle_ticks", t);
                serverBehind = 0;
                frames = samples = chunksIn = chunksWanted = holesAhead = 0;
                timing = true;
                begin(Phase.FLY);
            }
            case FLY -> {
                double from = START + (t - 1) * SPEED;
                player.setDeltaMovement(0, 0, 0);
                player.setPos(from + SPEED, HEIGHT, flightZ());
                player.xo = player.xOld = from;
                player.yo = player.yOld = HEIGHT;
                player.zo = player.zOld = flightZ();
                if (t % 5 == 0) count(mc, player);
                var there = server.getPlayerList().getPlayers().get(0);
                serverBehind = Math.max(serverBehind, player.getX() - there.getX());
                if (t < FLIGHT) return;
                timing = false;
                shot(mc, tag() + "-flight-" + flight);
                serverNanos = server.getAverageTickTimeNanos();
                verdict("the_server_followed_the_flight", there.getX() - START > FLIGHT * SPEED / 2, String.format(Locale.ROOT, "at most %.1f blocks behind", serverBehind));
                summarize();
                begin(++flight < FLIGHTS ? Phase.SETTLE : Phase.LEAVE);
            }
            case LEAVE -> {
                if (t != 20) return;
                GenMemo.off = false;
                mc.level.disconnect();
                mc.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
                mc.setScreen(new TitleScreen());
                begin(Phase.TITLE);
            }
        }
    }

    /** By the server's teleport: when the client jumped this far by itself, the server stayed and loaded nothing there. */
    private static void place(Minecraft mc, double x, double y, double z, float yaw, float pitch) {
        command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
    }

    /** On the server thread: is this world's city and climate its own, and where are the places to photograph? */
    private static void check(MinecraftServer server) {
        ServerLevel level = server.overworld();
        CityPlan plan = ((HoleChunkGenerator) level.getChunkSource().getGenerator()).plan(level);
        JsonObject out = new JsonObject();
        long print = 1125899906842597L;
        for (int x = -4096; x < 4096; x += 64)
            for (int z = -4096; z < 4096; z += 64)
                print = print * 31 + plan.regionAt(x, z).ordinal() * 100L + plan.districtAt(x, z).ordinal() * 2L + (plan.isColdDistrict(x, z) ? 1 : 0);
        String mark = Long.toHexString(print);
        out.addProperty("plan_fingerprint", mark);
        // MemoEquivalence turns the memos back on when it is done, so the run's own setting is put back after it.
        JsonObject near = SoakQa.MemoEquivalence.check(level, new ChunkPos(0, 0), 3);
        JsonObject far = SoakQa.MemoEquivalence.check(level, new ChunkPos(500, 500), 3);
        GenMemo.off = !run().memo();
        out.add("memo_equivalence_spawn", near);
        out.add("memo_equivalence_far", far);
        long wrong = near.get("column_mismatches").getAsLong() + near.get("biome_mismatches").getAsLong()
                + far.get("column_mismatches").getAsLong() + far.get("biome_mismatches").getAsLong();
        verdict("remembered_answers_are_this_worlds", wrong == 0, wrong + " mismatches against fresh answers");
        String same = PRINTS.get(run().seed());
        if (same != null) verdict("same_seed_same_plan", same.equals(mark), same + " / " + mark);
        PRINTS.forEach((seed, other) -> {
            if (seed != run().seed()) verdict("other_seed_other_plan", !other.equals(mark), seed + " " + other + " / " + mark);
        });
        PRINTS.putIfAbsent(run().seed(), mark);
        List<Site> found = new ArrayList<>();
        find(found, plan, "snow-district", 64, 6000, plan::isColdDistrict);
        find(found, plan, "coast", 64, 14000, (x, z) -> plan.coastalDistanceAt(x, z) > 0 && plan.oceanDepthAt(x, z + 48) > 0);
        find(found, plan, "province", 128, 9000, (x, z) -> plan.regionAt(x, z).ordinal() != 0 && plan.terrainBlendAt(x, z) > 0.95 && plan.oceanDepthAt(x, z) == 0);
        JsonObject where = new JsonObject();
        for (Site s : found) where.addProperty(s.name(), s.x() + "," + s.y() + "," + s.z() + " " + plan.regionAt(s.x(), s.z()));
        out.add("sites", where);
        world = out;
        sites = found;
        log(tag() + ": " + out);
    }

    /** The nearest place to spawn that passes, looked for ring by ring. */
    private static void find(List<Site> out, CityPlan plan, String name, int step, int limit, BiPredicate<Integer, Integer> test) {
        for (int r = step; r <= limit; r += step)
            for (int a = -r; a <= r; a += step)
                for (int[] p : new int[][]{{a, -r}, {a, r}, {-r, a}, {r, a}})
                    if (test.test(p[0], p[1])) {
                        out.add(new Site(name, p[0], CityPlan.GROUND_Y + CityTerrain40.offset(plan, p[0], p[1]), p[1]));
                        return;
                    }
        log(tag() + ": no " + name + " within " + limit);
    }

    private static void photo(Minecraft mc, LocalPlayer player) {
        if (sites == null) return;
        if (site < 0 || (t > 100 && (loaded(mc, player) >= 0.98 || t > SETTLE_LIMIT))) {
            if (site >= 0) {
                double in = loaded(mc, player);
                shot(mc, tag() + "-" + sites.get(site).name());
                verdict("photo_has_terrain", in >= 0.98, String.format(Locale.ROOT, "%s, %.0f%% of the view after %d ticks", sites.get(site).name(), in * 100, t));
            }
            // A seed is photographed once with the memos on and once with them off.
            if (site < 0 && (!run().photos() || !PHOTOGRAPHED.add(run().label())) || ++site >= sites.size()) {
                begin(Phase.SETTLE);
                return;
            }
            Site s = sites.get(site);
            place(mc, s.x() + 0.5, s.y() + 48, s.z() - 40.5, 0F, 28F);
            t = 0;
        }
    }

    /** The share of the chunks within {@link #VIEW} of the camera that the client has. */
    private static double loaded(Minecraft mc, LocalPlayer player) {
        int in = 0, all = 0;
        for (int dx = -VIEW; dx <= VIEW; dx++)
            for (int dz = -VIEW; dz <= VIEW; dz++) {
                if (dx * dx + dz * dz > VIEW * VIEW) continue;
                all++;
                if (has(mc, player.chunkPosition().x + dx, player.chunkPosition().z + dz)) in++;
            }
        return in / (double) all;
    }

    private static boolean has(Minecraft mc, int x, int z) {
        return mc.level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false) != null;
    }

    /** What the player sees of the loading: chunks missing in view, and how near ahead the first hole is. */
    private static void count(Minecraft mc, LocalPlayer player) {
        samples++;
        int cx = player.chunkPosition().x, cz = player.chunkPosition().z;
        for (int dx = -VIEW; dx <= VIEW; dx++)
            for (int dz = -VIEW; dz <= VIEW; dz++) {
                if (dx * dx + dz * dz > VIEW * VIEW) continue;
                chunksWanted++;
                if (has(mc, cx + dx, cz + dz)) chunksIn++;
            }
        int ahead = 0;
        while (ahead <= VIEW && has(mc, cx + ahead, cz)) ahead++;
        holesAhead += ahead;
    }

    private static void summarize() {
        long[] f = Arrays.copyOf(FRAMES, frames);
        Arrays.sort(f);
        double total = 0;
        int over50 = 0, over100 = 0;
        for (long n : f) {
            total += n / 1e6;
            if (n > 50_000_000L) over50++;
            if (n > 100_000_000L) over100++;
        }
        JsonObject o = new JsonObject();
        o.addProperty("run", index);
        o.addProperty("seed", run().seed());
        o.addProperty("memo", run().memo());
        o.addProperty("flight", flight);
        o.addProperty("warmup", index == 0);
        o.addProperty("frames", frames);
        o.addProperty("seconds", total / 1000);
        o.addProperty("frame_ms_mean", total / Math.max(1, frames));
        for (double q : new double[]{0.5, 0.95, 0.99, 0.999, 1.0})
            o.addProperty("frame_ms_p" + (q * 100), frames == 0 ? 0 : f[Mth.clamp((int) Math.ceil(q * frames) - 1, 0, frames - 1)] / 1e6);
        o.addProperty("frames_over_50ms", over50);
        o.addProperty("frames_over_100ms", over100);
        o.addProperty("chunks_loaded_in_view", chunksIn / (double) Math.max(1, chunksWanted));
        o.addProperty("chunks_clear_ahead", holesAhead / (double) Math.max(1, samples));
        o.addProperty("server_behind_blocks", serverBehind);
        o.addProperty("server_tick_ms", serverNanos / 1e6);
        world.entrySet().forEach(e -> o.add(e.getKey(), e.getValue()));
        REPORT.add(o);
        log(tag() + " flight: " + o);
        write();
    }

    private static void write() {
        try {
            Path file = Minecraft.getInstance().gameDirectory.toPath().resolve("explore-report.json");
            Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(REPORT));
        } catch (java.io.IOException e) {
            log("could not write the report: " + e);
        }
    }

    private static void verdict(String name, boolean ok, String detail) {
        if (!ok) problems++;
        log((ok ? "PASS " : "FAIL ") + name + " " + tag() + ": " + detail);
    }

    private static void finish(Minecraft mc) {
        log("explore check complete: " + index + " worlds in one session, " + REPORT.size() + " flights, " + problems + " problems");
        mc.stop();
    }
}
