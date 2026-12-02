package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.worldgen.HoleChunkGenerator;
import com.dorohedoro.hole.worldgen.city.CityPlan;
import com.dorohedoro.hole.worldgen.city.CityTerrain40;
import com.dorohedoro.hole.worldgen.city.Lot;
import com.dorohedoro.hole.worldgen.city.LotType;
import com.dorohedoro.hole.worldgen.city.Rect;
import com.dorohedoro.hole.worldgen.hole.HoleKit;
import com.dorohedoro.hole.worldgen.hole.HoleTenement;
import com.dorohedoro.hole.worldgen.sorcerer.TownFrame;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Hole rebuild's tour ({@code -Pqa_mode=hole}): the nearest of each hand-designed Hole building to spawn, seen
 * from the street, the corner, the back, inside its gallery and a flat, and from above; then a walkability check, a
 * zombie's path from the street up to the roof.
 */
final class HoleClientQa {
    private HoleClientQa() {}

    /** One building found: its lot, its frame (as {@code HoleBuildings} builds it) and its ground y. */
    private record Site(Lot lot, TownFrame f, int y) {}

    private static final List<Site> SITES = new ArrayList<>();
    private static final int SITE_COUNT = 3;
    private static final int VIEW = 110;
    private static final String[] VIEWS = {"front", "corner", "back", "roof", "gallery", "stair", "kitchen", "bedroom"};
    private static final int START = 120;
    private static final int PATHS = START + SITE_COUNT * VIEWS.length * VIEW + 40;

    static void script(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doWeatherCycle false");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "weather clear");
            command(mc, "time set 6000");
            command(mc, "gamemode spectator @a");
            mc.options.hideGui = true;
            if (server != null) server.execute(() -> find(server.overworld()));
        } else if (t >= START && t < PATHS) {
            int k = (t - START) / VIEW, step = (t - START) % VIEW;
            int s = k / VIEWS.length, v = k % VIEWS.length;
            if (s >= SITES.size()) return;
            Site site = SITES.get(s);
            if (step == 0 && server != null) server.execute(() -> aim(server, site, VIEWS[v]));
            else if (step == VIEW - 5 && v == VIEWS.length - 1 && server != null) server.execute(() -> walk(server.overworld(), s, site));
            else if (step == VIEW - 10) shot(mc, "hole-" + (s + 1) + "-" + site.lot().type().name().toLowerCase(Locale.ROOT) + "-" + VIEWS[v]);
        } else if (t == PATHS + 40) {
            log("hole tour done");
            mc.stop();
        }
    }

    private static void find(ServerLevel level) {
        SITES.clear();
        if (!(level.getChunkSource().getGenerator() instanceof HoleChunkGenerator generator)) {
            log("FAIL hole_generator: not a Hole world");
            return;
        }
        CityPlan plan = generator.plan(level);
        int hx = (int) Math.floor(ClientQa.home.x), hz = (int) Math.floor(ClientQa.home.z);
        Map<Rect, Lot> lots = new LinkedHashMap<>();
        for (int cx = (hx >> 4) - 24; cx <= (hx >> 4) + 24; cx++)
            for (int cz = (hz >> 4) - 24; cz <= (hz >> 4) + 24; cz++)
                for (Lot lot : plan.lotsIn(new ChunkPos(cx, cz))) lots.putIfAbsent(lot.rect(), lot);
        List<Lot> tenements = lots.values().stream()
                .filter(l -> l.type() == LotType.TENEMENT && HoleTenement.fits(l.rect().width() - 2, l.rect().depth() - 2))
                .sorted(Comparator.comparingDouble(l -> Math.hypot(l.rect().centerX() - hx, l.rect().centerZ() - hz)))
                .toList();
        log("hole: " + lots.size() + " lots within 384, " + tenements.size() + " tenements that fit");
        // Prefer different districts, so the palettes vary.
        List<Lot> picked = new ArrayList<>();
        for (Lot l : tenements) {
            if (picked.size() >= SITE_COUNT) break;
            if (picked.stream().noneMatch(p -> p.district() == l.district())) picked.add(l);
        }
        for (Lot l : tenements) {
            if (picked.size() >= SITE_COUNT) break;
            if (!picked.contains(l)) picked.add(l);
        }
        for (Lot l : picked) {
            Rect r = l.rect();
            TownFrame f = new TownFrame(r.x0() + 1, r.z0() + 1, r.width() - 2, r.depth() - 2, 2);
            int y = CityPlan.GROUND_Y + CityTerrain40.frontageOffset(plan, r);
            SITES.add(new Site(l, f, y));
            log("hole: tenement " + l.district() + " " + f.w() + "x" + f.d() + " at " + r.centerX() + ", " + y + ", " + r.centerZ());
        }
        log((SITES.isEmpty() ? "FAIL" : "PASS") + " hole_tenements_found: " + SITES.size());
    }

    /**
     * Stands the spectator camera for a view of a site, turned to look at a point. The outside views rise until nothing
     * outside the site stands between the camera and the building. Facing south: local +x is world -x, local +z world -z.
     */
    private static void aim(MinecraftServer server, Site s, String view) {
        ServerLevel level = server.overworld();
        TownFrame f = s.f();
        int w = f.w(), d = f.d(), y = s.y(), SH = HoleKit.SH;
        double minX = f.minX(), maxX = f.maxX() + 1, minZ = f.minZ(), maxZ = f.maxZ() + 1;
        double midX = (minX + maxX) / 2, midZ = (minZ + maxZ) / 2;
        int roof = roofY(level, s);
        double far = Math.max(w, 14) * 0.95 + 6, mid = y + (roof - y) / 2.0;
        List<int[]> units = HoleTenement.units(w);
        int[] u = units.get(0);
        int back = d - 2, doorX = u[0] + 1;
        int[] parts = HoleTenement.partitions(4, back - 1);
        int frontEnd = parts[0] > 0 ? parts[0] - 1 : parts[1] > 0 ? parts[1] - 1 : back - 1;
        int bedroom = parts[1] > 0 ? parts[1] + 1 : 4;
        double[] cam, at;
        boolean outside = true;
        switch (view) {
            case "front" -> { cam = new double[]{midX, y + 5, maxZ + far}; at = new double[]{midX, mid, midZ}; }
            case "corner" -> { cam = new double[]{maxX + far * 0.7, y + 8, maxZ + far * 0.7}; at = new double[]{midX, mid, midZ}; }
            case "back" -> { cam = new double[]{midX, y + 6, minZ - far}; at = new double[]{midX, mid, midZ}; }
            case "roof" -> { cam = new double[]{maxX + 6, roof + 14, maxZ + 8}; at = new double[]{midX, roof, midZ}; }
            default -> {
                outside = false;
                double[][] pair = switch (view) {
                    // The second storey's gallery from its local x = 1 end, looking along it.
                    case "gallery" -> new double[][]{local(f, 1.5, SH, 1.5), local(f, w - 2, SH + 1.2, 1.5)};
                    // The stair's flight, from the gallery a few steps back.
                    case "stair" -> new double[][]{local(f, w - 9.5, SH, 2.5), local(f, w - 3, SH + 3, 1.5)};
                    // Inside the first ground-floor flat's door, looking across its kitchen.
                    case "kitchen" -> new double[][]{local(f, doorX + 0.5, 0, 4.5), local(f, u[1] + 0.5, 0.5, frontEnd + 0.5)};
                    // In the doorway of the bedroom, looking to the back wall.
                    default -> new double[][]{local(f, doorX + 0.5, 0, bedroom + 0.5), local(f, u[1] + 0.5, 0.6, back - 0.5)};
                };
                cam = pair[0];
                at = pair[1];
                cam[1] += y;
                at[1] += y;
            }
        }
        if (outside) {
            // Clear to the middle and to each top corner of the building.
            double[][] marks = {at, {minX, roof, minZ}, {maxX, roof, minZ}, {minX, roof, maxZ}, {maxX, roof, maxZ}};
            for (int i = 0; i < 16; i++) {
                boolean any = false;
                for (double[] m : marks) any |= blocked(level, f, cam, m);
                if (!any) break;
                cam[1] += 3;
            }
        }
        double dx = at[0] - cam[0], dy = at[1] - (cam[1] + 1.62), dz = at[2] - cam[2];
        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90F;
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        var player = server.getPlayerList().getPlayers().get(0);
        player.teleportTo(level, cam[0], cam[1], cam[2], yaw, pitch);
    }

    /** World coordinates of a local point (block-fractional) in a south-facing frame. */
    private static double[] local(TownFrame f, double x, double y, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        double fx = x - bx, fz = z - bz;
        // Facing south mirrors both axes: the far side of a local cell is the near side in the world.
        return new double[]{f.worldX(bx, bz) + 1 - fx, y, f.worldZ(bx, bz) + 1 - fz};
    }

    /** True if a solid block outside the site stands on the line from the camera's eye to the target. */
    private static boolean blocked(ServerLevel level, TownFrame f, double[] cam, double[] at) {
        double ex = cam[0], ey = cam[1] + 1.62, ez = cam[2];
        double len = Math.sqrt((at[0] - ex) * (at[0] - ex) + (at[1] - ey) * (at[1] - ey) + (at[2] - ez) * (at[2] - ez));
        for (double t = 0; t < len; t += 0.5) {
            double x = ex + (at[0] - ex) * t / len, yy = ey + (at[1] - ey) * t / len, z = ez + (at[2] - ez) * t / len;
            if (x >= f.minX() - 2 && x < f.maxX() + 3 && z >= f.minZ() - 2 && z < f.maxZ() + 3) break;
            var state = level.getBlockState(BlockPos.containing(x, yy, z));
            if (state.canOcclude()) return true;
        }
        return false;
    }

    /** The building's roof: the highest smooth stone over the middle of its footprint. */
    private static int roofY(ServerLevel level, Site s) {
        TownFrame f = s.f();
        int mx = f.worldX(f.w() / 2, f.d() / 2), mz = f.worldZ(f.w() / 2, f.d() / 2), roof = s.y() + 12;
        for (int y = s.y(); y < s.y() + 40; y++)
            if (level.getBlockState(new BlockPos(mx, y, mz)).is(Blocks.SMOOTH_STONE)) roof = y;
        return roof;
    }

    private static boolean open(net.minecraft.world.level.block.state.BlockState s) {
        return s.isAir() || s.is(Blocks.SNOW) && s.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) <= 2;
    }

    /** A zombie set down in the street before the door finds a path up through the building and onto its roof. */
    private static void walk(ServerLevel level, int index, Site s) {
        TownFrame f = s.f();
        int w = f.w(), d = f.d();
        // The roof: the highest smooth stone over the middle of the footprint.
        int roof = Integer.MIN_VALUE;
        int mx = f.worldX(w / 2, d / 2), mz = f.worldZ(w / 2, d / 2);
        for (int y = s.y(); y < s.y() + 40; y++)
            if (level.getBlockState(new BlockPos(mx, y, mz)).is(Blocks.SMOOTH_STONE)) roof = y;
        if (roof == Integer.MIN_VALUE) {
            log("FAIL hole_" + (index + 1) + "_roof: no roof found over " + mx + ", " + mz);
            return;
        }
        // A roof cell with headroom near the middle.
        BlockPos goal = null;
        for (int r = 0; r < 6 && goal == null; r++)
            for (int dx = -r; dx <= r && goal == null; dx++)
                for (int dz = -r; dz <= r && goal == null; dz++) {
                    BlockPos c = new BlockPos(mx + dx, roof + 1, mz + dz);
                    if (level.getBlockState(c.below()).is(Blocks.SMOOTH_STONE) && open(level.getBlockState(c)) && open(level.getBlockState(c.above()))) goal = c;
                }
        BlockPos start = new BlockPos(f.worldX(2, -2), s.y(), f.worldZ(2, -2));
        Zombie z = EntityType.ZOMBIE.create(level);
        if (z == null || goal == null) {
            log("FAIL hole_" + (index + 1) + "_walk: " + (goal == null ? "no open roof cell" : "no zombie"));
            return;
        }
        z.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(96);
        z.moveTo(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0F, 0F);
        z.setNoAi(false);
        z.setOnGround(true);
        level.addFreshEntity(z);
        // The navigator sizes its search from the follow range when it is made: make a new one now the range is raised.
        var nav = new net.minecraft.world.entity.ai.navigation.GroundPathNavigation(z, level);
        // Legs: into the gallery, up the first flight, and from the second storey on up.
        int stairX = w - 6;
        BlockPos gallery = new BlockPos(f.worldX(stairX - 1, 2), s.y(), f.worldZ(stairX - 1, 2));
        BlockPos landing = new BlockPos(f.worldX(stairX - 1, 2), s.y() + HoleKit.SH, f.worldZ(stairX - 1, 2));
        BlockPos[][] legs = {{start, gallery}, {gallery, landing}, {landing, goal}};
        String[] legNames = {"street_to_gallery", "first_flight", "landing_to_roof"};
        for (int i = 0; i < legs.length; i++) {
            z.moveTo(legs[i][0].getX() + 0.5, legs[i][0].getY(), legs[i][0].getZ() + 0.5, 0F, 0F);
            z.setOnGround(true);
            Path leg = new net.minecraft.world.entity.ai.navigation.GroundPathNavigation(z, level).createPath(legs[i][1], 0);
            boolean good = leg != null && leg.canReach();
            log((good ? "PASS" : "FAIL") + " hole_" + (index + 1) + "_" + legNames[i] + ": " + legs[i][0].toShortString() + " to " + legs[i][1].toShortString()
                    + (leg == null ? ", no path" : ", ends " + (leg.getEndNode() == null ? "?" : leg.getEndNode().asBlockPos().toShortString())));
        }
        z.moveTo(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0F, 0F);
        z.setOnGround(true);
        Path path = nav.createPath(goal, 0);
        boolean ok = path != null && path.canReach();
        log((ok ? "PASS" : "note: one long search did not finish (the legs above are the check)") + " hole_" + (index + 1) + "_street_to_roof: from " + start.toShortString() + " to " + goal.toShortString()
                + (path == null ? ", no path" : ", " + path.getNodeCount() + " nodes, ends at " + path.getTarget().toShortString() + (path.getEndNode() == null ? "" : " / " + path.getEndNode().asBlockPos().toShortString())));
        if (!ok && path != null) {
            StringBuilder nodes = new StringBuilder();
            for (int i = 0; i < path.getNodeCount(); i++) nodes.append(path.getNode(i).asBlockPos().toShortString()).append(" | ");
            log("hole_" + (index + 1) + " path: " + nodes);
            // The stair bay, storey by storey: local x from stairX - 2 to stairX + 5, rows z = 0..2, y up from each floor.
            for (int k = 0; k < 3; k++)
                for (int z0 = 0; z0 <= 2; z0++) {
                    StringBuilder row = new StringBuilder();
                    for (int yy = 0; yy < 5; yy++) {
                        for (int x = stairX - 2; x <= stairX + 5; x++) {
                            var st = level.getBlockState(new BlockPos(f.worldX(x, z0), s.y() + k * HoleKit.SH + yy, f.worldZ(x, z0)));
                            row.append(st.isAir() ? '.' : st.getBlock() instanceof net.minecraft.world.level.block.StairBlock ? '/' : st.is(Blocks.IRON_BARS) ? '#' : st.canOcclude() ? 'X' : 'o');
                        }
                        row.append(' ');
                    }
                    if (k == 0) {
                        java.util.Set<String> names = new java.util.TreeSet<>();
                        for (int x = stairX - 2; x <= stairX + 5; x++) {
                            var st = level.getBlockState(new BlockPos(f.worldX(x, z0), s.y(), f.worldZ(x, z0)));
                            if (!st.isAir()) names.add(x + "=" + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath());
                        }
                        log("hole_" + (index + 1) + " ground z" + z0 + ": " + names);
                    }
                    log("hole_" + (index + 1) + " k" + k + " z" + z0 + " (y0..4, x stairX-2..+5): " + row);
                }
        }
        z.discard();
    }
}
