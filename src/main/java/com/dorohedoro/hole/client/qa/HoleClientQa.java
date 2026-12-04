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
import com.dorohedoro.hole.worldgen.hole.HoleApartment;
import com.dorohedoro.hole.worldgen.hole.HoleDepartmentStore;
import com.dorohedoro.hole.worldgen.hole.HoleTortureSquare;
import com.dorohedoro.hole.worldgen.hole.HoleShrineGate;
import com.dorohedoro.hole.worldgen.hole.HoleCouncil;
import com.dorohedoro.hole.worldgen.hole.HoleGuardPost;
import com.dorohedoro.hole.worldgen.hole.HoleHospital;
import com.dorohedoro.hole.worldgen.hole.HoleManor;
import com.dorohedoro.hole.worldgen.hole.HoleHungryBug;
import com.dorohedoro.hole.worldgen.hole.HoleKit;
import com.dorohedoro.hole.worldgen.hole.HoleShop;
import com.dorohedoro.hole.worldgen.hole.HoleTenement;
import com.dorohedoro.hole.worldgen.hole.HoleWorks;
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
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Hole rebuild's tour ({@code -Pqa_mode=hole}, or {@code hole:SHOP} for one type): the nearest of each
 * hand-designed Hole building to spawn, seen from the street, the corner, the back and above and inside; then a
 * walkability check, a zombie's path in legs from the street through the building and onto its roof.
 */
final class HoleClientQa {
    private HoleClientQa() {}

    /** The types built so far, in tour order. */
    private static final LotType[] BUILT = {LotType.TENEMENT, LotType.SHOP, LotType.WAREHOUSE, LotType.FACTORY, LotType.CLINIC,
            LotType.APARTMENT, LotType.HUNGRY_BUG, LotType.HOSPITAL, LotType.RESEARCH_MANOR, LotType.DEPARTMENT_STORE,
            LotType.TORTURE_SQUARE, LotType.MIGIMARU_GATE, LotType.NEIGHBORHOOD_COUNCIL, LotType.GUARD_POST, LotType.MILITIA_RUIN};

    /** One building found: its lot, its frame (as {@code HoleBuildings} builds it) and its ground y. */
    private record Site(Lot lot, TownFrame f, int y) {
        LotType type() {
            return lot.type();
        }
    }

    private static final List<Site> SITES = new ArrayList<>();
    private static final int VIEW = 110;
    private static final int START = 120;
    private static final String[] OUTSIDE = {"front", "corner", "back", "roof"};

    private static String[] views(LotType type) {
        String[] inside = switch (type) {
            case TENEMENT -> new String[]{"gallery", "stair", "kitchen", "bedroom"};
            case SHOP -> new String[]{"shopfront", "shop-1", "shop-2", "shop-3", "storeroom", "upstairs"};
            case WAREHOUSE, FACTORY -> new String[]{"hall", "gallery", "across"};
            case CLINIC -> new String[]{"shopfront", "shop-1", "storeroom", "upstairs"};
            case APARTMENT -> new String[]{"lobby", "corridor", "stairwell", "flat"};
            case HUNGRY_BUG -> new String[]{"shopfront", "passage", "dining", "kitchen", "upstairs"};
            case HOSPITAL -> new String[]{"shopfront", "lobby", "ward", "theatre", "corridor", "dissection", "incinerator"};
            case RESEARCH_MANOR -> new String[]{"shopfront", "garden", "genkan", "hall", "study", "kitchen", "maze", "lab", "door", "jonson"};
            case DEPARTMENT_STORE -> new String[]{"shopfront", "forecourt", "market", "noodles", "goods", "cinema", "office", "sump", "rooftop", "yard"};
            case TORTURE_SQUARE -> new String[]{"shopfront", "gate", "home", "mound", "dugout", "outfield", "fence", "overhead"};
            case MIGIMARU_GATE -> new String[]{"shopfront", "plaque", "approach", "statue", "pagoda", "shrine", "estate", "tents", "back"};
            case NEIGHBORHOOD_COUNCIL -> new String[]{"shopfront", "board", "hall", "prizes", "records", "meeting", "funeral"};
            case GUARD_POST -> new String[]{"shopfront", "gate", "yard", "desk", "cell", "lockers", "lookout"};
            case MILITIA_RUIN -> new String[]{"shopfront", "gate", "hall", "records", "armoury", "assembly", "cells", "office", "barracks", "lookout"};
            default -> new String[0];
        };
        String[] all = new String[OUTSIDE.length + inside.length];
        System.arraycopy(OUTSIDE, 0, all, 0, OUTSIDE.length);
        System.arraycopy(inside, 0, all, OUTSIDE.length, inside.length);
        return all;
    }

    /** The tour's steps: (site, view) for every view of every site, in order. */
    private static final List<int[]> STEPS = new ArrayList<>();
    private static int end = Integer.MAX_VALUE;

    private static List<LotType> types() {
        String mode = ClientQa.MODE;
        int colon = mode.indexOf(':');
        if (colon < 0) return List.of(BUILT);
        List<LotType> out = new ArrayList<>();
        for (String s : mode.substring(colon + 1).split(",")) out.add(LotType.valueOf(s.trim().toUpperCase(Locale.ROOT)));
        return out;
    }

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
        } else if (t >= START && t < end) {
            int k = (t - START) / VIEW, step = (t - START) % VIEW;
            if (k >= STEPS.size()) {
                if (end == Integer.MAX_VALUE) end = t + 40;
                return;
            }
            int s = STEPS.get(k)[0];
            Site site = SITES.get(s);
            String[] views = views(site.type());
            String view = views[STEPS.get(k)[1]];
            // The lot's checks run once, after its last view; the retaken first shot at the end of the tour (see find)
            // is a picture only (the ruin's check unpacks its chests' loot, which a second pass would find gone).
            boolean last = k + 1 < STEPS.size() ? STEPS.get(k + 1)[0] != s : STEPS.size() == 1;
            if (step == 0 && server != null) server.execute(() -> aim(server, site, view));
            else if (step == VIEW - 5 && last && server != null) server.execute(() -> walk(server.overworld(), s, site));
            else if (step == VIEW - 10) shot(mc, "hole-" + site.type().name().toLowerCase(Locale.ROOT) + "-" + (s + 1) + "-" + view);
        } else if (t == end) {
            log("hole tour done");
            mc.stop();
        }
    }

    private static void find(ServerLevel level) {
        SITES.clear();
        STEPS.clear();
        if (!(level.getChunkSource().getGenerator() instanceof HoleChunkGenerator generator)) {
            log("FAIL hole_generator: not a Hole world");
            return;
        }
        CityPlan plan = generator.plan(level);
        int hx = (int) Math.floor(ClientQa.home.x), hz = (int) Math.floor(ClientQa.home.z);
        List<LotType> types = types();
        Map<Rect, Lot> lots = lots(plan, hx, hz, 24);
        // Some types are rare near spawn: look further for those.
        for (LotType type : types)
            if (lots.values().stream().noneMatch(l -> l.type() == type && fits(type, l.rect().width() - 2, l.rect().depth() - 2))) {
                lots = lots(plan, hx, hz, 64);
                break;
            }
        // Hungry Bug stands on the north side of the first plaza, at the world's middle.
        if (types.contains(LotType.HUNGRY_BUG)) lots.putAll(lots(plan, 0, 0, 4));
        // The hospital and the manor are landmarks: one to a landmark region, found from the regions round spawn.
        Rect home = types.contains(LotType.RESEARCH_MANOR) ? HoleManor.home(plan) : null;
        if (home != null) {
            for (Lot l : plan.lotsIn(new ChunkPos(home.centerX() >> 4, home.centerZ() >> 4))) if (l.rect().equals(home)) lots.putIfAbsent(l.rect(), l);
            log("hole: Jonson's manor at " + home.centerX() + ", " + home.centerZ());
        }
        if (types.contains(LotType.HOSPITAL) || types.contains(LotType.RESEARCH_MANOR) || types.contains(LotType.DEPARTMENT_STORE)
                || types.contains(LotType.TORTURE_SQUARE) || types.contains(LotType.MIGIMARU_GATE)
                || types.contains(LotType.NEIGHBORHOOD_COUNCIL) || types.contains(LotType.MILITIA_RUIN)) {
            hospitalStoreys = HoleHospital.storeys(plan.settings.maxFloors());
            int rx = Math.floorDiv(Math.floorDiv(hx, CityPlan.LINE_PITCH), CityPlan.LANDMARK_REGION);
            int rz = Math.floorDiv(Math.floorDiv(hz, CityPlan.LINE_PITCH), CityPlan.LANDMARK_REGION);
            // The gateway stands only on the city's east side, one landmark region in twelve or so: look further.
            int reach = types.contains(LotType.MIGIMARU_GATE) ? 5 : types.contains(LotType.NEIGHBORHOOD_COUNCIL) || types.contains(LotType.MILITIA_RUIN) ? 3 : 2;
            // The council stands next door to a department store, in the store's superblock.
            boolean council = types.contains(LotType.NEIGHBORHOOD_COUNCIL);
            // The militia's ruined headquarters stands beside a Torture Square, in the square's superblock.
            boolean ruin = types.contains(LotType.MILITIA_RUIN);
            for (int i = rx - reach; i <= rx + reach; i++)
                for (int j = rz - reach; j <= rz + reach; j++) {
                    CityPlan.LandmarkSite site = plan.landmarkSite(i, j);
                    if (site.type() != LotType.HOSPITAL && site.type() != LotType.RESEARCH_MANOR && site.type() != LotType.DEPARTMENT_STORE
                            && site.type() != LotType.TORTURE_SQUARE && site.type() != LotType.MIGIMARU_GATE
                            || !types.contains(site.type()) && !(council && site.type() == LotType.DEPARTMENT_STORE)
                            && !(ruin && site.type() == LotType.TORTURE_SQUARE)) continue;
                    // The sea takes some landmark sites at the city's edge: nothing is built there to tour.
                    var a = plan.superblock(site.blockI(), site.blockJ()).area();
                    if (plan.oceanDepthAt(a.centerX(), a.centerZ()) > 0) continue;
                    if (site.type() == LotType.MIGIMARU_GATE) log("hole: gateway site in region " + i + ", " + j + " at " + a.centerX() + ", " + a.centerZ() + ", superblock " + a.width() + "x" + a.depth());
                    for (Lot l : plan.superblock(site.blockI(), site.blockJ()).lots()) lots.putIfAbsent(l.rect(), l);
                }
        }
        int count = types.size() <= 3 ? 3 : 2;
        for (LotType type : types) {
            List<Lot> found = lots.values().stream()
                    .filter(l -> l.type() == type && fits(type, l.rect().width() - 2, l.rect().depth() - 2))
                    .sorted(Comparator.comparing((Lot l) -> !l.rect().equals(home))
                            .thenComparingDouble(l -> Math.hypot(l.rect().centerX() - hx, l.rect().centerZ() - hz)))
                    .toList();
            log("hole: " + found.size() + " " + type + " lots that fit");
            // Prefer different districts, so the palettes vary.
            List<Lot> picked = new ArrayList<>();
            for (Lot l : found) if (picked.size() < count && picked.stream().noneMatch(p -> p.district() == l.district())) picked.add(l);
            for (Lot l : found) if (picked.size() < count && !picked.contains(l)) picked.add(l);
            for (Lot l : picked) {
                Rect r = l.rect();
                TownFrame f = new TownFrame(r.x0() + 1, r.z0() + 1, r.width() - 2, r.depth() - 2, 2);
                int y = CityPlan.GROUND_Y + CityTerrain40.frontageOffset(plan, r);
                int index = SITES.size();
                SITES.add(new Site(l, f, y));
                String[] vs = views(type);
                for (int v = 0; v < vs.length; v++) {
                    boolean outside = v < OUTSIDE.length;
                    if (outside || inside(SITES.get(index), vs[v]) != null) STEPS.add(new int[]{index, v});
                }
                log("hole: " + type + " " + (index + 1) + " " + l.district() + " " + f.w() + "x" + f.d() + " at " + r.centerX() + ", " + y + ", " + r.centerZ());
            }
            log((picked.isEmpty() ? "FAIL" : "PASS") + " hole_found_" + type + ": " + picked.size());
        }
        // The first shot comes straight after the long trip from spawn, before the far chunks have drawn: take it again
        // at the end (same file).
        if (!STEPS.isEmpty()) STEPS.add(STEPS.get(0));
    }

    private static int hospitalStoreys = 5;

    private static Map<Rect, Lot> lots(CityPlan plan, int hx, int hz, int radius) {
        Map<Rect, Lot> lots = new LinkedHashMap<>();
        for (int cx = (hx >> 4) - radius; cx <= (hx >> 4) + radius; cx++)
            for (int cz = (hz >> 4) - radius; cz <= (hz >> 4) + radius; cz++)
                for (Lot lot : plan.lotsIn(new ChunkPos(cx, cz))) lots.putIfAbsent(lot.rect(), lot);
        return lots;
    }

    private static boolean fits(LotType type, int w, int d) {
        return switch (type) {
            case TENEMENT -> HoleTenement.fits(w, d);
            case SHOP -> HoleShop.fits(w, d);
            case WAREHOUSE -> HoleWorks.warehouseFits(w, d);
            case FACTORY -> HoleWorks.factoryFits(w, d);
            case CLINIC -> HoleShop.clinicFits(w, d);
            case APARTMENT -> HoleApartment.fits(w, d);
            case HUNGRY_BUG -> HoleHungryBug.fits(w, d);
            case HOSPITAL -> HoleHospital.fits(w, d);
            case RESEARCH_MANOR -> HoleManor.fits(w, d);
            case DEPARTMENT_STORE -> HoleDepartmentStore.fits(w, d);
            case TORTURE_SQUARE -> HoleTortureSquare.fits(w, d);
            case MIGIMARU_GATE -> HoleShrineGate.fits(w, d);
            case NEIGHBORHOOD_COUNCIL -> HoleCouncil.fits(w, d);
            case GUARD_POST -> HoleGuardPost.fits(w, d);
            case MILITIA_RUIN -> com.dorohedoro.hole.worldgen.hole.HoleMilitiaRuin.fits(w, d);
            default -> false;
        };
    }

    /**
     * Stands the spectator camera for a view of a site, turned to look at a point. The outside views rise until nothing
     * outside the site stands between the camera and the building. Facing south: local +x is world -x, local +z world -z.
     */
    private static void aim(MinecraftServer server, Site s, String view) {
        ServerLevel level = server.overworld();
        TownFrame f = s.f();
        int w = f.w(), d = f.d(), y = s.y();
        double minX = f.minX(), maxX = f.maxX() + 1, minZ = f.minZ(), maxZ = f.maxZ() + 1;
        double midX = (minX + maxX) / 2, midZ = (minZ + maxZ) / 2;
        int roof = roofY(level, s);
        double far = Math.max(w, 14) * 0.95 + 6, mid = y + (roof - y) / 2.0;
        double[] cam, at;
        boolean outside = true;
        switch (view) {
            case "front" -> { cam = new double[]{midX, y + 5, maxZ + far}; at = new double[]{midX, mid, midZ}; }
            case "corner" -> { cam = new double[]{maxX + far * 0.7, y + 8, maxZ + far * 0.7}; at = new double[]{midX, mid, midZ}; }
            case "back" -> { cam = new double[]{midX, y + 6, minZ - far}; at = new double[]{midX, mid, midZ}; }
            case "roof" -> { cam = new double[]{maxX + 6, roof + 14, maxZ + 8}; at = new double[]{midX, roof, midZ}; }
            default -> {
                double[][] pair = inside(s, view);
                if (pair == null) {
                    log("note: no " + view + " in " + s.type() + " " + w + "x" + d);
                    return;
                }
                outside = view.equals("shopfront");
                cam = pair[0];
                at = pair[1];
                cam[1] += y;
                at[1] += y;
            }
        }
        if (outside) {
            // Clear to the middle and to each top corner of the building.
            double[][] marks = view.equals("shopfront") ? new double[][]{at}
                    : new double[][]{at, {minX, roof, minZ}, {maxX, roof, minZ}, {minX, roof, maxZ}, {maxX, roof, maxZ}};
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

    /** The camera and the point it looks at for an inside view, in local coordinates (y from the ground floor). */
    private static double[][] inside(Site s, String view) {
        TownFrame f = s.f();
        int w = f.w(), d = f.d(), SH = HoleKit.SH;
        switch (s.type()) {
            case TENEMENT -> {
                int[] u = HoleTenement.units(w).get(0);
                int back = d - 2, doorX = u[0] + 1;
                int[] parts = HoleTenement.partitions(4, back - 1);
                int frontEnd = parts[0] > 0 ? parts[0] - 1 : parts[1] > 0 ? parts[1] - 1 : back - 1;
                int bedroom = parts[1] > 0 ? parts[1] + 1 : 4;
                return switch (view) {
                    case "gallery" -> new double[][]{local(f, 1.5, SH, 1.5), local(f, w - 2, SH + 1.2, 1.5)};
                    case "stair" -> new double[][]{local(f, w - 9.5, SH, 2.5), local(f, w - 3, SH + 3, 1.5)};
                    case "kitchen" -> new double[][]{local(f, doorX + 0.5, 0, 4.5), local(f, u[1] + 0.5, 0.5, frontEnd + 0.5)};
                    default -> new double[][]{local(f, doorX + 0.5, 0, bedroom + 0.5), local(f, u[1] + 0.5, 0.6, back - 0.5)};
                };
            }
            case APARTMENT -> {
                int cf = HoleApartment.corridorFront(d), cb = cf + 3, lx = HoleApartment.lobbyX(w);
                int[] u = HoleTenement.units(w).get(0);
                return switch (view) {
                    case "lobby" -> new double[][]{local(f, w - 2.5, 0, 1.5), local(f, 8, 1.5, cf - 1)};
                    case "corridor" -> new double[][]{local(f, w - 2.5, SH, cf + 1.5), local(f, 1, SH + 1, cf + 1.5)};
                    case "stairwell" -> new double[][]{local(f, 6.5, SH, 1.5), local(f, 2, SH + 1, cf - 1)};
                    default -> new double[][]{local(f, u[0] + 1.5, SH, cb + 1.5), local(f, u[1] + 0.5, SH + 0.5, d - 2)};
                };
            }
            case SHOP, CLINIC -> {
                d = HoleShop.depth(d);
                List<int[]> units = s.type() == LotType.CLINIC ? List.of(new int[]{0, w - 1}) : HoleShop.units(w);
                int[] u0 = units.get(0);
                int ix0 = u0[0] + 1, ix1 = u0[1] - 1, mid0 = (ix0 + ix1) / 2;
                return switch (view) {
                    // From across the street, the shopfronts, canopies and signs.
                    case "shopfront" -> new double[][]{local(f, w / 2.0, 0.5, -4.5), local(f, w / 2.0, 2.5, 0.5)};
                    case "storeroom" -> new double[][]{local(f, ix0 + 0.5, 0, d - 3.5), local(f, ix1 + 0.5, 0.6, d - 2.5)};
                    case "upstairs" -> new double[][]{local(f, ix0 + 5.5, SH, d - 2.6), local(f, mid0 + 0.5, SH + 0.6, 1.5)};
                    default -> {
                        int n = Integer.parseInt(view.substring(view.indexOf('-') + 1)) - 1;
                        if (n >= units.size()) yield null;
                        int[] u = units.get(n);
                        int m = (u[0] + u[1]) / 2;
                        yield new double[][]{local(f, m + 0.5, 0, 1.2), local(f, m + 0.5, 0.6, d - 6.5)};
                    }
                };
            }
            case HUNGRY_BUG -> {
                // Hungry Bug is drawn from the viewer's left: its cell (x, z) is the lot's (w - 1 - (X + x), z + 1), and a
                // point x along it is the lot's w - (X + x).
                double X = HoleHungryBug.X0, G = HoleHungryBug.G;
                return switch (view) {
                    case "shopfront" -> new double[][]{local(f, w - X - 5.5, 0.5, -5.5), local(f, w - X - 5.5, 3, 1.5)};
                    case "passage" -> new double[][]{local(f, w - X + 1, 0.5, -5.5), local(f, w - X + 1, 2, 9)};
                    case "dining" -> new double[][]{local(f, w - X - 7.5, 0, 2.3), local(f, w - X - 2, 1.2, 6)};
                    case "kitchen" -> new double[][]{local(f, w - X - 8.5, 0, 11.3), local(f, w - X - 3, 1.8, 7.5)};
                    default -> new double[][]{local(f, w - X - 8.5, G, 9.3), local(f, w - X - 1.5, G + 0.5, 2.5)};
                };
            }
            case HOSPITAL -> {
                // Drawn from the viewer's left: a point x along the building is the frame's w - x.
                int mid = HoleHospital.mid(w), wr = HoleHospital.wr(w), dx = HoleHospital.dissectionWall(w);
                int ix = HoleHospital.incineratorX(w), bd = HoleHospital.BD, wl = HoleHospital.WL;
                int[] theatre = HoleHospital.frontRooms(w).get(1);
                double cx = (1 + theatre[1]) / 2 + 0.5;
                double[][] pair = switch (view) {
                    case "shopfront" -> new double[][]{{mid + 0.5, 0.5, -8.5}, {mid + 0.5, 3.5, 0.5}};
                    case "lobby" -> new double[][]{{wl + 1.5, 0.2, 1.3}, {wr - 1, 1.0, 11}};
                    case "ward" -> new double[][]{{wl - 0.7, 1.0, 9.6}, {1, 0.4, 6}};
                    case "theatre" -> new double[][]{{theatre[1] + 0.3, SH + 0.2, 5.3}, {cx, SH + 0.6, 3}};
                    case "corridor" -> new double[][]{{1.5, 2 * SH, 7.5}, {w - 2, 2 * SH + 1, 8}};
                    case "dissection" -> new double[][]{{dx - 0.7, -SH, 12.3}, {9, -SH + 0.6, 4}};
                    default -> new double[][]{{ix + 0.5, 0.3, bd + 2.5}, {ix + 0.5, 2.2, d - 3}};
                };
                return new double[][]{local(f, w - pair[0][0], pair[0][1], pair[0][2]), local(f, w - pair[1][0], pair[1][1], pair[1][2])};
            }
            case RESEARCH_MANOR -> {
                // Drawn from the viewer's left: a point x along the manor is the frame's w - x.
                int ly = HoleManor.LAB_Y, wy = HoleManor.WALK_Y, dz = HoleManor.DOOR_Z;
                double[][] pair = switch (view) {
                    case "shopfront" -> new double[][]{{20, 0.5, -8.5}, {20, 3.0, 0.5}};
                    case "garden" -> new double[][]{{20, 0.3, 1.5}, {20, 5, 14}};
                    case "genkan" -> new double[][]{{21.6, 0.1, 12.4}, {19, 0.8, 21}};
                    case "hall" -> new double[][]{{33.4, 0.1, 19.5}, {6, 1.0, 19.5}};
                    case "study" -> new double[][]{{23.6, 0.1, 17.4}, {31, 0.6, 12.5}};
                    case "kitchen" -> new double[][]{{25.6, 0.1, 22.4}, {32.5, 0.8, 26.5}};
                    case "maze" -> new double[][]{{21.4, SH + 0.1, 16.6}, {14, SH + 0.8, 14.5}};
                    case "lab" -> new double[][]{{30.5, ly + 0.1, dz + 1.5}, {8, ly + 2.2, dz}};
                    case "door" -> new double[][]{{27.5, ly + 0.1, dz + 0.5}, {33.5, ly + 1.4, dz + 0.5}};
                    default -> new double[][]{{15.5, ly + 0.1, dz + 0.5}, {8.5, ly + 1.2, dz + 0.5}};
                };
                return new double[][]{local(f, w - pair[0][0], pair[0][1], pair[0][2]), local(f, w - pair[1][0], pair[1][1], pair[1][2])};
            }
            case DEPARTMENT_STORE -> {
                // Drawn from the viewer's left: a point x along the store is the frame's w - x.
                int F = HoleDepartmentStore.F, B = HoleDepartmentStore.BASE, R = HoleDepartmentStore.ROOF + 1;
                double[][] pair = switch (view) {
                    case "shopfront" -> new double[][]{{23.5, 0.5, -11.5}, {23.5, 9, 10}};
                    case "forecourt" -> new double[][]{{18.5, 0.2, 2.5}, {5.5, 2, 2.5}};
                    case "market" -> new double[][]{{25.5, F + 0.2, 13.4}, {12, F + 1.2, 23}};
                    case "noodles" -> new double[][]{{20.5, F + 0.1, 29.5}, {6, F + 1.3, 32.5}};
                    case "goods" -> new double[][]{{26.5, 7.1, 23.4}, {9, 7.8, 19}};
                    case "cinema" -> new double[][]{{23.5, 12.1, 21.5}, {23.5, 13.4, 13}};
                    case "office" -> new double[][]{{11.5, 17.1, 15.5}, {3, 17.8, 9.5}};
                    case "sump" -> new double[][]{{27.5, B + 0.1, 24.5}, {34, B - 1, 17}};
                    case "yard" -> new double[][]{{42.5, 2.5, 43.5}, {22, 2, 36}};
                    default -> new double[][]{{7.5, R + 0.1, 27.5}, {23, R + 4, 14}};
                };
                return new double[][]{local(f, w - pair[0][0], pair[0][1], pair[0][2]), local(f, w - pair[1][0], pair[1][1], pair[1][2])};
            }
            case TORTURE_SQUARE -> {
                // Drawn from the viewer's left, as the store.
                double[][] pair = switch (view) {
                    case "shopfront" -> new double[][]{{26.5, 0.5, -12.5}, {26, 4, 10}};
                    case "gate" -> new double[][]{{10.5, 0.5, -5.5}, {8, 2, 1}};
                    case "home" -> new double[][]{{26.5, 6.1, 2.5}, {26, 1, 30}};
                    case "mound" -> new double[][]{{26.5, 0.2, 21.5}, {26, 2, 8}};
                    case "dugout" -> new double[][]{{15.5, 0.2, 16.5}, {9, 1.2, 9.5}};
                    case "outfield" -> new double[][]{{26.5, 0.2, 30.5}, {26, 6, 46}};
                    case "fence" -> new double[][]{{46.5, 0.2, 16.5}, {51, 2.5, 34}};
                    default -> new double[][]{{34.5, 0.2, 31.5}, {24, 9, 22}};
                };
                return new double[][]{local(f, w - pair[0][0], pair[0][1], pair[0][2]), local(f, w - pair[1][0], pair[1][1], pair[1][2])};
            }
            case MIGIMARU_GATE -> {
                // Drawn from the viewer's left, as the store.
                int px = HoleShrineGate.PX, pz = HoleShrineGate.PZ, sx = HoleShrineGate.SX, sz = HoleShrineGate.SZ;
                double[][] pair = switch (view) {
                    case "shopfront" -> new double[][]{{19.5, 0.5, -16.5}, {19, 12, 8}};
                    case "plaque" -> new double[][]{{19.5, 3.1, -4.5}, {19, 15, 6}};
                    case "approach" -> new double[][]{{17.5, 0.2, 9.5}, {19, 7, 34}};
                    case "statue" -> new double[][]{{22.5, 0.5, sz + 3.5}, {sx, 9, sz}};
                    case "pagoda" -> new double[][]{{20.5, 0.5, pz + 1.5}, {px, 8, pz}};
                    case "shrine" -> new double[][]{{px - 2.5, 1.1, pz - 1.5}, {px + 2, 2, pz + 1}};
                    case "estate" -> new double[][]{{16.5, 0.5, 10.5}, {6, 2, 13.5}};
                    case "tents" -> new double[][]{{12.5, 0.5, 29.5}, {5, 1.5, 24}};
                    default -> new double[][]{{20.5, 0.5, 43.5}, {19, 10, 6}};
                };
                return new double[][]{local(f, w - pair[0][0], pair[0][1], pair[0][2]), local(f, w - pair[1][0], pair[1][1], pair[1][2])};
            }
            case NEIGHBORHOOD_COUNCIL -> {
                // Drawn from the viewer's left, as the store.
                int up = HoleCouncil.UP;
                double[][] pair = switch (view) {
                    case "shopfront" -> new double[][]{{8.5, 0.5, -9.5}, {8, 3, 2}};
                    case "board" -> new double[][]{{8.5, 0.5, -2.5}, {8, 3.5, 2}};
                    case "hall" -> new double[][]{{11.5, 0, 3.4}, {3, 1.2, 6.5}};
                    case "prizes" -> new double[][]{{9.5, 0, 5.5}, {14, 1.3, 4.5}};
                    case "records" -> new double[][]{{12.5, 0, 10.4}, {3, 1.2, 15}};
                    case "meeting" -> new double[][]{{13.5, up, 9.6}, {4, up + 0.5, 5}};
                    default -> new double[][]{{7.5, up, 12.4}, {6, up + 1, 17}};
                };
                return new double[][]{local(f, w - pair[0][0], pair[0][1], pair[0][2]), local(f, w - pair[1][0], pair[1][1], pair[1][2])};
            }
            case GUARD_POST -> {
                // Drawn from the viewer's left; the yard grows with the lot, the post stands at its back.
                int m = HoleGuardPost.doorX(w), x0 = HoleGuardPost.bx0(w), z0 = HoleGuardPost.bz0(d);
                int up = HoleGuardPost.UP, roof = HoleGuardPost.ROOF;
                double[][] pair = switch (view) {
                    case "shopfront" -> new double[][]{{m + 0.5, 0.5, -7.5}, {m + 0.5, 3, 2}};
                    case "gate" -> new double[][]{{m + 0.5, 0.5, -2.5}, {m + 0.5, 1.5, 3}};
                    case "yard" -> new double[][]{{w - 2.5, 0.5, 1.5}, {m + 0.5, 3, z0}};
                    case "desk" -> new double[][]{{m + 0.5, 0, z0 + 1.4}, {x0 + 1.5, 1.2, z0 + 3}};
                    case "cell" -> new double[][]{{x0 + 3.5, 0, z0 + 3.5}, {x0 + 8.5, 1, z0 + 2.5}};
                    case "lockers" -> new double[][]{{x0 + 6.5, up, z0 + 5.5}, {x0 + 1.5, up + 1, z0 + 2}};
                    default -> new double[][]{{x0 + 5.5, roof + 1, z0 + 6.5}, {x0 + 5, roof + 1.5, 0}};
                };
                return new double[][]{local(f, w - pair[0][0], pair[0][1], pair[0][2]), local(f, w - pair[1][0], pair[1][1], pair[1][2])};
            }
            case MILITIA_RUIN -> {
                // Drawn from the viewer's left, as the store.
                int up1 = com.dorohedoro.hole.worldgen.hole.HoleMilitiaRuin.UP1, up2 = com.dorohedoro.hole.worldgen.hole.HoleMilitiaRuin.UP2;
                double[][] pair = switch (view) {
                    case "shopfront" -> new double[][]{{11.5, 0.5, -9.5}, {11, 4, 8}};
                    case "gate" -> new double[][]{{11.5, 0.5, -2.5}, {11, 2.5, 8}};
                    case "hall" -> new double[][]{{11.5, 0, 9.4}, {11, 1.2, 17}};
                    case "records" -> new double[][]{{6.4, 0, 12.6}, {2, 1.2, 10}};
                    case "armoury" -> new double[][]{{6.4, 0, 15.4}, {2, 1, 19.5}};
                    case "assembly" -> new double[][]{{16.5, 0, 13.6}, {20, 1.6, 10}};
                    case "cells" -> new double[][]{{11.5, 0, 15.2}, {11, 1, 20}};
                    case "office" -> new double[][]{{6.4, up1, 13.4}, {2.5, up1 + 0.8, 9.5}};
                    case "barracks" -> new double[][]{{12.5, up1, 15.5}, {10, up1 + 1, 9}};
                    default -> new double[][]{{9.6, up2, 13.4}, {4, up2 + 0.5, 10}};
                };
                return new double[][]{local(f, w - pair[0][0], pair[0][1], pair[0][2]), local(f, w - pair[1][0], pair[1][1], pair[1][2])};
            }
            case WAREHOUSE, FACTORY -> {
                int zm = HoleWorks.galleryFront(d), mid = (w - 1) / 2;
                return switch (view) {
                    case "hall" -> new double[][]{local(f, mid + 0.5, 0, 1.3), local(f, mid + 0.5, 2, d - 2)};
                    case "gallery" -> new double[][]{local(f, w - 3.5, SH, zm + 1.5), local(f, mid + 0.5, 1, 2)};
                    default -> new double[][]{local(f, 2.5, 2, zm - 2.5), local(f, w - 3, 1.5, 3)};
                };
            }
            default -> {
                return null;
            }
        }
    }

    /** Waypoints a walker must reach in turn, in local coordinates (x, y, z), before the roof. */
    private static int[][] waypoints(Site s) {
        TownFrame f = s.f();
        int w = f.w(), d = f.d(), SH = HoleKit.SH;
        return switch (s.type()) {
            case TENEMENT -> {
                int stairX = w - 6;
                yield new int[][]{{2, 0, -2}, {stairX - 1, 0, 2}, {stairX - 1, SH, 2}};
            }
            case APARTMENT -> {
                int cf = HoleApartment.corridorFront(d), lx = HoleApartment.lobbyX(w);
                yield new int[][]{{lx, 0, -2}, {lx, 0, 2}, {lx, 0, cf + 1}, {1, 0, cf - 1}, {6, SH, cf - 1}, {lx, SH, cf + 1}};
            }
            case SHOP, CLINIC -> {
                d = HoleShop.depth(d);
                int[] u = s.type() == LotType.CLINIC ? new int[]{0, w - 1} : HoleShop.units(w).get(0);
                int ix0 = u[0] + 1, ix1 = u[1] - 1, m = (ix0 + ix1) / 2;
                yield new int[][]{{m, 0, -2}, {m, 0, 1}, {ix0, 0, d - 3}, {ix0 + 5, SH, d - 3}};
            }
            case WAREHOUSE, FACTORY -> {
                int zm = HoleWorks.galleryFront(d), mid = (w - 1) / 2;
                yield new int[][]{{mid, 0, -2}, {mid, 0, 2}, {w - 2, 0, zm - 5}, {w - 3, SH, zm + 1}};
            }
            case HUNGRY_BUG -> {
                // The street, the dining room, the kitchen, the stair, Nikaido's room, the storeys above.
                int X = w - 1 - HoleHungryBug.X0, G = HoleHungryBug.G;
                yield new int[][]{{X - 7, 0, -2}, {X - 7, 0, 2}, {X - 8, 0, 7}, {X - 8, 0, 11}, {X - 8, G, 11},
                        {X - 6, G, 3}, {X - 7, G + SH, 11}, {X - 7, G + 2 * SH, 11}};
            }
            case HOSPITAL -> {
                // Street, lobby, ward, yard, the stair's foot, the dissection room and the power room in the basement,
                // then the first storey's landing and the theatre, Nikaido's room, and each landing above. Mirrored cells.
                int mid = HoleHospital.mid(w), sx = HoleHospital.stairX(w), bd = HoleHospital.BD;
                int[] nikaido = HoleHospital.frontRooms(w).get(2);
                List<int[]> pts = new ArrayList<>(List.of(new int[]{mid, 0, -2}, new int[]{mid, 0, 2}, new int[]{6, 0, 7},
                        new int[]{sx - 3, 0, bd + 2}, new int[]{sx - 1, 0, 12}, new int[]{11, -SH, 7},
                        new int[]{sx + 8, -SH, 5}, new int[]{sx + 4, SH, 12}, new int[]{5, SH, 4},
                        new int[]{sx + 4, 2 * SH, 12}, new int[]{nikaido[0] + 1, 2 * SH, 3}));
                for (int k = 3; k < hospitalStoreys; k++) pts.add(new int[]{sx + 4, k * SH, 12});
                for (int[] p : pts) p[0] = w - 1 - p[0];
                yield pts.toArray(new int[0][]);
            }
            case RESEARCH_MANOR -> {
                // The street, the garden, the entrance hall, the hall's west end through its screens, the study, the
                // kitchen, the yard, the stair's foot, the first storey, the maze's far room, Kasukabe's room, down to
                // the shaft's landing and the catwalk, the lab's aisle, Jonson's tank, and Kasukabe's door. Mirrored cells.
                int ly = HoleManor.LAB_Y, wy = HoleManor.WALK_Y, dz = HoleManor.DOOR_Z;
                int[][] pts = {{19, 0, -2}, {19, 0, 3}, {19, 0, 13}, {7, 0, 19}, {28, 0, 15}, {27, 0, 23}, {30, 0, 30},
                        {17, 0, 25}, {23, SH, 25}, {7, SH, 14}, {28, SH, 15}, {22, 0, 25}, {18, wy, 25}, {14, wy, 22},
                        {20, ly, dz}, {12, ly, dz}, {HoleManor.DOOR_X - 1, ly, dz}};
                for (int[] p : pts) p[0] = w - 1 - p[0];
                yield pts;
            }
            case DEPARTMENT_STORE -> {
                // The street, the forecourt, the porch, the market, the noodle shop, the grocer's, out the goods door to
                // the yard, the stair's foot, down to the basement, the power room, the sump, then each storey's landing
                // with a room on it: the furniture dealer, the cinema, the office, the staff room, the sign room; the
                // crown and the roof. Mirrored cells.
                int F = HoleDepartmentStore.F, B = HoleDepartmentStore.BASE, H = HoleDepartmentStore.H;
                int[][] pts = {{23, 0, -2}, {23, 0, 5}, {23, F, 11}, {23, F, 15}, {10, F, 30}, {35, F, 31}, {34, 0, 40},
                        {23, F, 29}, {23, B, 35}, {36, B, 33}, {28, B, 17}, {23, F + H, 35}, {10, F + H, 30},
                        {23, F + 2 * H, 35}, {23, F + 2 * H, 18}, {23, F + 3 * H, 35}, {6, F + 3 * H, 13}, {39, F + 3 * H, 13},
                        {23, F + 3 * H, 14}, {23, F + 4 * H, 35}, {23, F + 4 * H, 20}};
                for (int[] p : pts) p[0] = w - 1 - p[0];
                yield pts;
            }
            case TORTURE_SQUARE -> {
                // The street, in at the left gate, the Worms' dugout, home plate, up the bleachers, round the bases, the
                // outfield, the Sharks' dugout, and out at the right gate. Mirrored cells.
                int[][] pts = {{8, 0, -2}, {8, 0, 4}, {10, -1, 10}, {26, 0, 13}, {20, 6, 2}, {26, 0, 14}, {34, 0, 20}, {26, 0, 28},
                        {18, 0, 20}, {26, 0, 40}, {42, 0, 10}, {45, 0, 3}, {45, 0, -2}};
                for (int[] p : pts) p[0] = w - 1 - p[0];
                yield pts;
            }
            case MIGIMARU_GATE -> {
                // The street, under the three torii and on to the alley behind; back to the pagoda's shrine room, the
                // statue's foot, the estate agent's, the tent booth. Mirrored cells.
                int px = HoleShrineGate.PX, pz = HoleShrineGate.PZ;
                int[][] pts = {{19, 0, -2}, {19, 0, 3}, {19, 0, 14}, {19, 0, 26}, {19, 0, 38}, {19, 0, 44}, {px - 5, 0, pz},
                        {px - 1, 1, pz + 1}, {30, 0, 12}, {10, 0, 18}, {9, 0, 23}};
                for (int[] p : pts) p[0] = w - 1 - p[0];
                yield pts;
            }
            case NEIGHBORHOOD_COUNCIL -> {
                // The street, in at the door, the counter's passage, the records room, the stair's foot, up to the meeting
                // room, the funeral room, then down and out the back door to the yard. Mirrored cells.
                int up = HoleCouncil.UP;
                int[][] pts = {{7, 0, -2}, {7, 0, 1}, {7, 0, 4}, {11, 0, 8}, {11, 0, 11}, {4, 0, 14}, {13, 0, 17},
                        {13, up, 10}, {5, up, 4}, {7, up, 14}, {8, 0, 20}};
                for (int[] p : pts) p[0] = w - 1 - p[0];
                yield pts;
            }
            case GUARD_POST -> {
                // The street, in at the gate, across the yard, in at the door, past the desk to the stair's foot, up to the
                // bunk room by the lockers, then down and out into the yard. Mirrored cells.
                int m = HoleGuardPost.doorX(w), x0 = HoleGuardPost.bx0(w), z0 = HoleGuardPost.bz0(d), up = HoleGuardPost.UP;
                int[][] pts = {{m, 0, -2}, {m, 0, 1}, {m, 0, z0 - 2}, {m, 0, z0 + 1}, {x0 + 3, 0, z0 + 4}, {x0 + 8, 0, z0 + 6},
                        {x0 + 3, up, z0 + 6}, {x0 + 7, up, z0 + 2}, {m, 0, z0 - 2}};
                for (int[] p : pts) p[0] = w - 1 - p[0];
                yield pts;
            }
            case MILITIA_RUIN -> {
                // The street, in at the broken gate, across the yard, the hall, the records room, back through the hall to
                // the armoury, then up the stair to the barracks and the captain's office, and down and out. Mirrored cells.
                int up1 = com.dorohedoro.hole.worldgen.hole.HoleMilitiaRuin.UP1;
                int[][] pts = {{11, 0, -2}, {11, 0, 1}, {11, 0, 6}, {11, 0, 10}, {4, 0, 12}, {9, 0, 16}, {4, 0, 17},
                        {8, up1, 16}, {10, up1, 12}, {4, up1, 12}, {11, 0, 6}};
                for (int[] p : pts) p[0] = w - 1 - p[0];
                yield pts;
            }
            default -> new int[][]{{w / 2, 0, -2}};
        };
    }

    /** Whether the walk ends on the roof: the pitched and sawtooth roofs of the works are not for walking. */
    private static boolean roofWalk(LotType type) {
        return type == LotType.TENEMENT || type == LotType.SHOP || type == LotType.CLINIC || type == LotType.APARTMENT
                || type == LotType.HUNGRY_BUG;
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
        if (s.type() == LotType.RESEARCH_MANOR) {
            int x = f.worldX(f.w() / 2, 19), z = f.worldZ(f.w() / 2, 19), top = s.y() + 18;
            for (int y = s.y(); y < s.y() + 40; y++)
                if (level.getBlockState(new BlockPos(x, y, z)).is(Blocks.DEEPSLATE_TILES)) top = y;
            return top;
        }
        if (s.type() == LotType.DEPARTMENT_STORE) return s.y() + HoleDepartmentStore.ROOF + HoleDepartmentStore.H;
        if (s.type() == LotType.TORTURE_SQUARE) return s.y() + 8;
        if (s.type() == LotType.MIGIMARU_GATE) return s.y() + HoleShrineGate.KASAGI + 2;
        if (s.type() == LotType.NEIGHBORHOOD_COUNCIL) return s.y() + HoleCouncil.ridge();
        if (s.type() == LotType.GUARD_POST) return s.y() + HoleGuardPost.ROOF + 2;
        if (s.type() == LotType.MILITIA_RUIN) return s.y() + com.dorohedoro.hole.worldgen.hole.HoleMilitiaRuin.ROOF + 2;
        if (s.type() == LotType.HOSPITAL) {
            // The ridge of the gable.
            int x = f.worldX(f.w() / 2, HoleHospital.BD / 2), z = f.worldZ(f.w() / 2, HoleHospital.BD / 2), top = s.y() + 20;
            for (int y = s.y(); y < s.y() + 40; y++)
                if (level.getBlockState(new BlockPos(x, y, z)).is(Blocks.DEEPSLATE_TILE_SLAB)) top = y;
            return top;
        }
        int mx = f.worldX(f.w() / 2, depth(s) / 2), mz = f.worldZ(f.w() / 2, depth(s) / 2), roof = s.y() + 12;
        for (int y = s.y(); y < s.y() + 40; y++)
            if (level.getBlockState(new BlockPos(mx, y, mz)).is(Blocks.SMOOTH_STONE)) roof = y;
        return roof;
    }

    /** How deep the building itself is: a shophouse on a deep lot leaves the rest of the lot as its yard. */
    private static int depth(Site s) {
        return s.type() == LotType.SHOP || s.type() == LotType.CLINIC ? HoleShop.depth(s.f().d()) : s.f().d();
    }

    /** The nearest cell over solid ground with room to stand, within six above or below. */
    private static BlockPos ground(ServerLevel level, BlockPos p) {
        for (int k = 0; k <= 6; k++)
            for (int dy : new int[]{-k, k}) {
                BlockPos c = p.above(dy);
                if (!level.getBlockState(c.below()).getCollisionShape(level, c.below()).isEmpty()
                        && open(level.getBlockState(c)) && open(level.getBlockState(c.above()))) return c;
            }
        return p;
    }

    private static boolean open(BlockState s) {
        return s.isAir() || s.is(Blocks.SNOW) && s.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) <= 2;
    }

    /**
     * A zombie, able to open doors, walks the building in legs: from the street through each waypoint in turn and on
     * to an open cell of the roof. Each leg is its own search, so a long building never runs a search out.
     */
    private static void walk(ServerLevel level, int index, Site s) {
        TownFrame f = s.f();
        String tag = "hole_" + s.type().name().toLowerCase(Locale.ROOT) + "_" + (index + 1);
        int roof = roofY(level, s);
        int mx = f.worldX(f.w() / 2, depth(s) / 2), mz = f.worldZ(f.w() / 2, depth(s) / 2);
        BlockPos goal = null;
        for (int r = 0; r < 8 && goal == null; r++)
            for (int dx = -r; dx <= r && goal == null; dx++)
                for (int dz = -r; dz <= r && goal == null; dz++) {
                    BlockPos c = new BlockPos(mx + dx, roof + 1, mz + dz);
                    if (level.getBlockState(c.below()).is(Blocks.SMOOTH_STONE) && open(level.getBlockState(c)) && open(level.getBlockState(c.above()))) goal = c;
                }
        Zombie z = EntityType.ZOMBIE.create(level);
        if (!roofWalk(s.type())) goal = BlockPos.ZERO;
        if (z == null || goal == null) {
            log("FAIL " + tag + "_walk: " + (goal == null ? "no open roof cell" : "no zombie"));
            return;
        }
        z.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(96);
        level.addFreshEntity(z);
        List<BlockPos> points = new ArrayList<>();
        for (int[] p : waypoints(s)) points.add(new BlockPos(f.worldX(p[0], p[2]), s.y() + p[1], f.worldZ(p[0], p[2])));
        // In a tall block, a leg per flight: one search up five storeys of corridor runs out of nodes.
        if (s.type() == LotType.APARTMENT) {
            int storeys = (roof - s.y() + 1) / HoleKit.SH, cf = HoleApartment.corridorFront(f.d());
            for (int k = 2; k < storeys; k++) points.add(new BlockPos(f.worldX(6, cf - 1), s.y() + k * HoleKit.SH, f.worldZ(6, cf - 1)));
        }
        if (roofWalk(s.type())) points.add(goal);
        // The square's street ends: the street slopes along the lot, so stand them on the street where it is.
        if (s.type() == LotType.TORTURE_SQUARE)
            for (int i : new int[]{0, points.size() - 1}) points.set(i, ground(level, points.get(i)));
        for (int i = 0; i + 1 < points.size(); i++) {
            BlockPos from = points.get(i), to = points.get(i + 1);
            z.moveTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, 0F, 0F);
            z.setOnGround(true);
            // The navigator sizes its search from the follow range when it is made: make one now the range is raised.
            GroundPathNavigation nav = new GroundPathNavigation(z, level);
            nav.setCanOpenDoors(true);
            Path leg = nav.createPath(to, 0);
            boolean good = leg != null && leg.canReach();
            log((good ? "PASS" : "FAIL") + " " + tag + "_leg" + (i + 1) + ": " + from.toShortString() + " to " + to.toShortString()
                    + (leg == null ? ", no path" : ", ends " + (leg.getEndNode() == null ? "?" : leg.getEndNode().asBlockPos().toShortString())));
        }
        z.discard();
        residents(level, s, tag);
    }

    /** The residents a landmark posts: the hospital's nurse; at Jonson's manor, Jonson, and at every manor the door. */
    private static void residents(ServerLevel level, Site s, String tag) {
        TownFrame f = s.f();
        int w = f.w();
        if (s.type() == LotType.HOSPITAL) {
            // She may have wandered: look over the whole lot and round it.
            var box = new net.minecraft.world.phys.AABB(f.minX() - 16, s.y() - 8, f.minZ() - 16, f.maxX() + 17, s.y() + 24, f.maxZ() + 17);
            var vs = level.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, box);
            StringBuilder at = new StringBuilder();
            for (var v : vs) at.append(" ").append(v.blockPosition().toShortString()).append(v.getVillagerData().getProfession());
            boolean cleric = vs.stream().anyMatch(v -> v.getVillagerData().getProfession() == net.minecraft.world.entity.npc.VillagerProfession.CLERIC);
            log((cleric ? "PASS" : "FAIL") + " " + tag + "_nurse: " + vs.size() + " villager(s) on or by the lot:" + at
                    + (vs.isEmpty() ? ", coast " + ((HoleChunkGenerator) level.getChunkSource().getGenerator()).plan(level).coastalDistanceAt(s.lot().rect().centerX(), s.lot().rect().centerZ()) : ""));
        }
        if (s.type() == LotType.DEPARTMENT_STORE) {
            // Stallholders and staff: every one posted should be on or by the lot, with their trade.
            var box = new net.minecraft.world.phys.AABB(f.minX() - 16, s.y() - 8, f.minZ() - 16, f.maxX() + 17, s.y() + 30, f.maxZ() + 17);
            var vs = level.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, box);
            List<net.minecraft.world.entity.npc.VillagerProfession> want = new ArrayList<>(HoleDepartmentStore.expectedResidents(f, s.lot().hash()));
            StringBuilder at = new StringBuilder();
            for (var v : vs) {
                at.append(" ").append(v.blockPosition().toShortString()).append(v.getVillagerData().getProfession());
                want.remove(v.getVillagerData().getProfession());
            }
            log((want.isEmpty() ? "PASS" : "FAIL") + " " + tag + "_residents: " + vs.size() + " villager(s), missing " + want + ":" + at);
        }
        if (s.type() == LotType.MIGIMARU_GATE) {
            // The dead on the torii, and the plaque's glyph.
            int n = 0;
            var corpse = com.dorohedoro.hole.registry.ModBlocks.HUNG_CORPSE.get();
            for (int x = f.minX(); x <= f.maxX(); x++)
                for (int z = f.minZ(); z <= f.maxZ(); z++)
                    for (int y = s.y(); y < s.y() + 26; y++) {
                        BlockState st = level.getBlockState(new BlockPos(x, y, z));
                        if (st.is(corpse) && st.getValue(com.dorohedoro.hole.world.HungCorpseBlock.KIND).top()) n++;
                    }
            log((n == 12 ? "PASS" : "FAIL") + " " + tag + "_corpses: " + n + " of 12");
            int glyph = 0;
            for (int x = f.minX(); x <= f.maxX(); x++)
                for (int z = f.minZ(); z <= f.maxZ(); z++)
                    for (int y = s.y() + 10; y < s.y() + 24; y++)
                        if (level.getBlockState(new BlockPos(x, y, z)).is(Blocks.BLACK_TERRACOTTA)) glyph++;
            log((glyph == 21 ? "PASS" : "FAIL") + " " + tag + "_plaque: " + glyph + " of 21 glyph blocks");
        }
        if (s.type() == LotType.NEIGHBORHOOD_COUNCIL) {
            // The clerk at the counter, and the drawers of the burial records.
            var box = new net.minecraft.world.phys.AABB(f.minX() - 16, s.y() - 8, f.minZ() - 16, f.maxX() + 17, s.y() + 20, f.maxZ() + 17);
            var vs = level.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, box);
            StringBuilder at = new StringBuilder();
            for (var v : vs) at.append(" ").append(v.blockPosition().toShortString()).append(v.getVillagerData().getProfession());
            boolean cleric = vs.stream().anyMatch(v -> v.getVillagerData().getProfession() == net.minecraft.world.entity.npc.VillagerProfession.CLERIC);
            log((cleric ? "PASS" : "FAIL") + " " + tag + "_clerk: " + vs.size() + " villager(s) on or by the lot:" + at);
            int drawers = 0;
            // Inside the walls only (the gas meter outside is a trapdoor too).
            for (int x = f.minX() + 2; x <= f.maxX() - 2; x++)
                for (int z = f.minZ() + 3; z <= f.maxZ() - 3; z++)
                    for (int y = s.y(); y < s.y() + 4; y++)
                        if (level.getBlockState(new BlockPos(x, y, z)).is(Blocks.IRON_TRAPDOOR)) drawers++;
            log((drawers == 48 ? "PASS" : "FAIL") + " " + tag + "_records: " + drawers + " of 48 drawers");
        }
        if (s.type() == LotType.GUARD_POST) {
            // The Militia who keep the post, their captain among them; the skulls on the gate's pikes and in the cell.
            var box = new net.minecraft.world.phys.AABB(f.minX() - 8, s.y() - 4, f.minZ() - 8, f.maxX() + 9, s.y() + 16, f.maxZ() + 9);
            var ms = level.getEntitiesOfClass(com.dorohedoro.hole.entity.MilitiaMemberEntity.class, box);
            StringBuilder at = new StringBuilder();
            for (var m : ms) at.append(" ").append(m.blockPosition().toShortString()).append(m.rank().id);
            boolean captain = ms.stream().anyMatch(m -> m.rank() == com.dorohedoro.hole.entity.MilitiaMemberEntity.Rank.CAPTAIN);
            log((ms.size() >= 2 && captain ? "PASS" : "FAIL") + " " + tag + "_militia: " + ms.size() + " member(s):" + at);
            int skulls = 0;
            for (int x = f.minX(); x <= f.maxX(); x++)
                for (int z = f.minZ(); z <= f.maxZ(); z++)
                    for (int y = s.y(); y < s.y() + 6; y++)
                        if (level.getBlockState(new BlockPos(x, y, z)).is(Blocks.SKELETON_SKULL)) skulls++;
            log((skulls == 3 ? "PASS" : "FAIL") + " " + tag + "_skulls: " + skulls + " of 3");
        }
        if (s.type() == LotType.MILITIA_RUIN) {
            // The four chests of the old militia's papers and stores, and in the records chest the Charter and the Roster.
            int chests = 0;
            java.util.Set<Integer> found = new java.util.TreeSet<>();
            for (int x = f.minX(); x <= f.maxX(); x++)
                for (int z = f.minZ(); z <= f.maxZ(); z++)
                    for (int y = s.y(); y < s.y() + 10; y++) {
                        var be = level.getBlockEntity(new BlockPos(x, y, z));
                        if (!(be instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c) || c.getLootTable() == null
                                || !c.getLootTable().location().getPath().startsWith("chests/militia_ruin")) continue;
                        chests++;
                        c.unpackLootTable(null);
                        for (int i = 0; i < c.getContainerSize(); i++) {
                            int n = com.dorohedoro.hole.militia.MilitiaRecords.number(c.getItem(i));
                            if (n > 0) found.add(n);
                        }
                    }
            log((chests == 4 ? "PASS" : "FAIL") + " " + tag + "_stores: " + chests + " of 4 chests and cabinets");
            boolean records = found.containsAll(List.of(1, 2, 3, 8)) && (found.contains(4) || found.contains(6));
            log((records ? "PASS" : "FAIL") + " " + tag + "_records: records " + found + " (want 1, 2, 3, 8 and 4 or 6)");
            int skulls = 0;
            for (int x = f.minX(); x <= f.maxX(); x++)
                for (int z = f.minZ(); z <= f.maxZ(); z++)
                    for (int y = s.y(); y < s.y() + 6; y++)
                        if (level.getBlockState(new BlockPos(x, y, z)).is(Blocks.SKELETON_SKULL)) skulls++;
            log((skulls == 3 ? "PASS" : "FAIL") + " " + tag + "_skulls: " + skulls + " of 3");
        }
        if (s.type() == LotType.TORTURE_SQUARE) {
            // The corpses on the fence and the gallows: each one's top half.
            int n = 0;
            var corpse = com.dorohedoro.hole.registry.ModBlocks.HUNG_CORPSE.get();
            for (int x = f.minX(); x <= f.maxX(); x++)
                for (int z = f.minZ(); z <= f.maxZ(); z++)
                    for (int y = s.y(); y < s.y() + 14; y++) {
                        BlockState st = level.getBlockState(new BlockPos(x, y, z));
                        if (st.is(corpse) && st.getValue(com.dorohedoro.hole.world.HungCorpseBlock.KIND).top()) n++;
                    }
            log((n >= 25 ? "PASS" : "FAIL") + " " + tag + "_corpses: " + n);
            // The chasms of water in the field (in a cold district the world freezes their surface).
            int wet = 0, ice = 0;
            for (int x = f.minX(); x <= f.maxX(); x++)
                for (int z = f.minZ(); z <= f.maxZ(); z++) {
                    BlockPos c = new BlockPos(x, s.y() - 2, z);
                    if (level.getFluidState(c).is(net.minecraft.tags.FluidTags.WATER)) wet++;
                    else if (level.getBlockState(c).is(Blocks.ICE)) ice++;
                }
            log((wet + ice >= 20 ? "PASS" : "FAIL") + " " + tag + "_chasms: " + wet + " cells of water, " + ice + " frozen");
        }
        if (s.type() != LotType.RESEARCH_MANOR) return;
        int dx = w - 1 - HoleManor.DOOR_X, ly = s.y() + HoleManor.LAB_Y;
        BlockPos door = new BlockPos(f.worldX(dx, HoleManor.DOOR_Z), ly, f.worldZ(dx, HoleManor.DOOR_Z));
        var realm = com.dorohedoro.hole.portal.RealmDoors.SORCERERS_DOOR.get();
        boolean ok = level.getBlockState(door).is(realm) && level.getBlockState(door.above()).is(realm);
        log((ok ? "PASS" : "FAIL") + " " + tag + "_magic_door: " + level.getBlockState(door) + " at " + door.toShortString());
        boolean home = s.lot().rect().equals(HoleManor.home(((HoleChunkGenerator) level.getChunkSource().getGenerator()).plan(level)));
        var box = new net.minecraft.world.phys.AABB(f.minX(), ly - 1, f.minZ(), f.maxX() + 1, s.y(), f.maxZ() + 1);
        long n = level.getEntitiesOfClass(com.dorohedoro.hole.entity.CastEntity.class, box).stream()
                .filter(e -> e.who == com.dorohedoro.hole.entity.CastEntity.Who.JONSON).count();
        log((n == (home ? 1 : 0) ? "PASS" : "FAIL") + " " + tag + "_jonson: " + n + " in the lab, home=" + home);
    }
}
