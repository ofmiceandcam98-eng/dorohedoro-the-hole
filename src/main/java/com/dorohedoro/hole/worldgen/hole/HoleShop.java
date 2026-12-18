package com.dorohedoro.hole.worldgen.hole;

import static com.dorohedoro.hole.worldgen.hole.HoleKit.E;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.N;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.S;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.SH;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.W;

import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.worldgen.city.District;
import com.dorohedoro.hole.worldgen.hole.HoleKit.B;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import com.dorohedoro.hole.worldgen.sorcerer.TownRandom;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A row of shophouses: the Hole's streets are lined with them. A wide lot is split into shops 7 to 11 blocks wide that
 * share party walls. Each has its trade on the ground storey and a family living over it:
 * <ul>
 *   <li>a general store behind a rolled-up shutter;</li>
 *   <li>a gyoza eatery with a noren over its door [CANON: gyoza is the Hole's food];</li>
 *   <li>a repair workshop open to the street;</li>
 *   <li>a dark little bar.</li>
 * </ul>
 * Every shop has a canopy, a signboard and a blade sign over the street. Behind the shop a storeroom holds the stair,
 * which climbs to the rooms above and on to the roof.
 *
 * <p>Local rows: z = 0 the shopfront, the shop from z = 1, the storeroom wall at z = d - 5, the landing at z = d - 3,
 * the stair at z = d - 2 climbing east from {@code x0 + 2}, the back wall at z = d - 1.
 */
public final class HoleShop {
    private HoleShop() {}

    public enum Trade { STORE, EATERY, WORKSHOP, BAR, CLINIC }

    public static boolean fits(int w, int d) {
        return w >= 8 && d >= 9;
    }

    /** How deep the building is on a lot d deep: past 14 the rest of the lot is its back yard. */
    public static int depth(int d) {
        return Math.min(d, 14);
    }

    /**
     * The back yard behind a shophouse on a deep lot, rows {@code from} .. d - 1 of the lot: packed earth behind a
     * two-high yard wall, crates and drums along it, a water butt, a washing line, a lamp on a post. The rows next to
     * the building stay clear for its back doors.
     */
    public static void yard(B b, int from) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, d = b.d;
        if (d - from < 3) return;
        p.air(0, 0, from, w - 1, 12, d - 1);
        p.fill(0, -2, from, w - 1, -2, d - 1, b.pal.plinth());
        for (int x = 0; x < w; x++)
            for (int z = from; z < d; z++) {
                int roll = r.nextInt(10);
                p.set(x, -1, z, roll < 6 ? Blocks.PACKED_MUD : roll < 8 ? Blocks.COARSE_DIRT : Blocks.POLISHED_ANDESITE);
            }
        // The yard wall: two courses, a coping on top.
        for (int z = from; z < d; z++) for (int x : new int[]{0, w - 1}) yardWall(b, x, z);
        for (int x = 1; x < w - 1; x++) yardWall(b, x, d - 1);
        // Along the walls: crates and drums, a pile of scrap, a water butt.
        for (int z = from + 2; z <= d - 2; z++) {
            if (r.chance(0.45)) p.set(1, 0, z, r.chance(0.6) ? Blocks.BARREL.defaultBlockState() : Blocks.COMPOSTER.defaultBlockState());
            if (r.chance(0.35) && (z - from) % 2 == 1) p.set(w - 2, 0, z, r.chance(0.5) ? Blocks.BARREL.defaultBlockState()
                    : com.dorohedoro.hole.registry.ModBlocks.INDUSTRIAL_DEBRIS.get().defaultBlockState());
        }
        if (d - 2 >= from + 2) {
            p.set(w / 2, 0, d - 2, Blocks.WATER_CAULDRON.defaultBlockState());
            p.barrel(w / 2 + 1 < w - 1 ? w / 2 + 1 : w / 2 - 1, 0, d - 2, Direction.UP, HoleKit.SHOP);
        }
        // Washing pegged along the top of the side wall, and a lamp on a post in the corner.
        Block[] cloth = {Blocks.WHITE_WALL_BANNER, Blocks.LIGHT_GRAY_WALL_BANNER, Blocks.LIGHT_BLUE_WALL_BANNER, Blocks.GRAY_WALL_BANNER};
        for (int z = from + 2; z <= d - 3; z += 2)
            if (r.chance(0.5)) p.set(w - 2, 1, z, r.pick(cloth).defaultBlockState()
                    .setValue(net.minecraft.world.level.block.WallBannerBlock.FACING, W));
        p.fill(1, 0, d - 2, 1, 1, d - 2, Blocks.SPRUCE_FENCE);
        p.lantern(1, 2, d - 2, false);
    }

    private static void yardWall(B b, int x, int z) {
        b.wallAt(x, 0, z);
        b.wallAt(x, 1, z);
        b.p.set(x, 2, z, b.trimSlab(false));
    }

    /** The shops along the front: [x0, x1] of each, its walls included (neighbours share the wall between them). */
    public static List<int[]> units(int w) {
        int span = w - 1;
        int n = Math.max(1, Math.round(span / 8.5F));
        while (n > 1 && span / n < 7) n--;
        List<int[]> out = new ArrayList<>();
        int x = 0;
        for (int i = 0; i < n; i++) {
            int x1 = i == n - 1 ? w - 1 : x + span / n;
            out.add(new int[]{x, x1});
            x = x1;
        }
        return out;
    }

    public static void paint(B b, int storeys, District district) {
        build(b, storeys, district, false, null);
    }

    /** A shophouse that follows the given trade in every unit (a landmark's neighbours, where the trade is chosen). */
    public static void paint(B b, int storeys, Trade trade) {
        build(b, storeys, District.RESIDENTIAL, false, trade);
    }

    /**
     * A back-street clinic [RECON: the Hole has its Hospital; a neighbourhood doctor is ours]: one shophouse with a
     * waiting room and its reception behind frosted glass on the ground storey, the dispensary behind, a treatment
     * room over it and a small ward on top; a red cross on the front.
     */
    public static void clinic(B b, int storeys) {
        build(b, storeys, District.RESIDENTIAL, true, null);
    }

    public static boolean clinicFits(int w, int d) {
        return w >= 8 && w <= 14 && d >= 11;
    }

    private static void build(B b, int storeys, District district, boolean clinic, Trade forced) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, d = b.d;
        int roofY = storeys * SH - 1;
        HoleKit.site(b, roofY + 8, 0);
        HoleKit.shell(b, 0, 0, w - 1, d - 1, storeys);
        HoleKit.bands(b, 0, w - 1, storeys, true, true);
        List<int[]> units = clinic ? List.of(new int[]{0, w - 1}) : units(w);
        // Party walls, full height.
        for (int i = 1; i < units.size(); i++) {
            int x = units.get(i)[0];
            b.wallFill(x, 0, 1, x, roofY, d - 2);
            for (int y = 0; y <= roofY; y++) p.set(x, y, 0, b.pal.trim());
        }
        int ry = HoleKit.roof(b, roofY, true);
        boolean barYet = false;
        for (int i = 0; i < units.size(); i++) {
            int[] u = units.get(i);
            Trade t = clinic ? Trade.CLINIC : forced != null ? forced : trade(r, district, d, barYet);
            barYet |= t == Trade.BAR;
            shop(b, t, u[0], u[1]);
            for (int k = 1; k < storeys; k++) {
                if (clinic) clinicRooms(b, k, u[0], u[1]);
                else rooms(b, k, u[0], u[1]);
            }
            // The stair from every storey, the last one up through the roof.
            for (int k = 0; k < storeys; k++) HoleKit.flight(b, u[0] + 2, d - 2, k * SH, E, b.pal.stairs());
            p.set(u[0] + 1, ry, d - 2, Blocks.IRON_BARS.defaultBlockState());
            for (int x = u[0] + 2; x <= u[0] + 4; x++) p.set(x, ry, d - 3, Blocks.IRON_BARS.defaultBlockState());
            roofTop(b, ry, u[0], u[1]);
        }
        exterior(b, storeys, roofY, clinic ? List.of() : units);
    }

    /** Which trade a shop follows: by district, and at most one bar to a row. */
    static Trade trade(TownRandom r, District district, int d, boolean barYet) {
        int roll = r.nextInt(100);
        Trade t = switch (district) {
            case INDUSTRIAL -> roll < 45 ? Trade.WORKSHOP : roll < 70 ? Trade.STORE : roll < 88 ? Trade.EATERY : Trade.BAR;
            case MARKET -> roll < 45 ? Trade.STORE : roll < 80 ? Trade.EATERY : roll < 92 ? Trade.WORKSHOP : Trade.BAR;
            case DERELICT, OUTSKIRTS -> roll < 35 ? Trade.WORKSHOP : roll < 60 ? Trade.BAR : roll < 85 ? Trade.STORE : Trade.EATERY;
            default -> roll < 35 ? Trade.STORE : roll < 65 ? Trade.EATERY : roll < 85 ? Trade.WORKSHOP : Trade.BAR;
        };
        if (t == Trade.BAR && barYet) t = Trade.STORE;
        // An eatery needs room for its kitchen, counter and tables.
        if (t == Trade.EATERY && d < 11) t = Trade.STORE;
        return t;
    }

    // ------------------------------------------------------------------------------------------------ the shop

    private static void shop(B b, Trade t, int x0, int x1) {
        Painter p = b.p;
        TownRandom r = b.r;
        int d = b.d, back = d - 5;
        int ix0 = x0 + 1, ix1 = x1 - 1, mid = (ix0 + ix1) / 2;
        // The storeroom behind its wall: a door at the west end, crates, the stair, a back door to the yard.
        b.wallFill(ix0, 0, back, ix1, 2, back);
        p.air(ix0, 0, back, ix0, 1, back);
        p.door(ix0, 0, back, b.pal.door(), S, false);
        p.door(ix1, 0, d - 1, b.pal.door(), S, true);
        for (int x = ix0 + 2; x <= ix1 - 1; x++) {
            if (r.chance(0.7)) p.barrel(x, 0, back + 1, Direction.UP, crateLoot(t));
            if (r.chance(0.35)) p.set(x, 1, back + 1, Blocks.BARREL.defaultBlockState());
        }
        // Crates past the stair's head, clear of the back door.
        for (int x = ix0 + 6; x < ix1; x++) p.set(x, 0, d - 2, Blocks.BARREL.defaultBlockState());
        HoleKit.bulb(b, ix1 - 1, SH - 1, back + 2, 0);
        // The shop's floor and its light.
        Block floor = switch (t) {
            case STORE -> b.pal.floor();
            case EATERY -> Blocks.POLISHED_ANDESITE;
            case WORKSHOP -> Blocks.SMOOTH_STONE;
            case BAR -> Blocks.DARK_OAK_PLANKS;
            case CLINIC -> Blocks.POLISHED_DIORITE;
        };
        p.fill(ix0, -1, 1, ix1, -1, back - 1, floor);
        p.fill(x0 + 1, -1, -1, x1 - 1, -1, -1, Blocks.POLISHED_ANDESITE);
        switch (t) {
            case STORE -> store(b, x0, x1, back);
            case EATERY -> eatery(b, x0, x1, back);
            case WORKSHOP -> workshop(b, x0, x1, back);
            case BAR -> bar(b, x0, x1, back);
            case CLINIC -> surgery(b, x0, x1, back);
        }
        p.probe("shop", mid, 0, (1 + back) / 2);
    }

    private static net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> crateLoot(Trade t) {
        return switch (t) {
            case EATERY -> HoleKit.HUNGRY_BUG;
            case WORKSHOP -> HoleKit.SCRAP;
            case CLINIC -> HoleKit.CLINIC;
            default -> HoleKit.SHOP;
        };
    }

    /** A canopy of closed trapdoors over the front at the first slab line, its colour the shop's. */
    private static void canopy(B b, int x0, int x1, Block trapdoor) {
        for (int x = x0 + 1; x <= x1 - 1; x++) b.p.set(x, SH - 1, -1, HoleKit.trapdoor(trapdoor, S, false, true));
    }

    /** The signboard over the canopy: the shop's name on wall signs across the front. */
    private static void signboard(B b, int x0, int x1, Block sign, String name, String trade, String sub) {
        int mid = (x0 + x1) / 2;
        b.p.sign(mid, SH, -1, sign, N, name, trade, "", sub);
        // A blade sign out over the street at the shop's east edge, read from along the street.
        HoleKit.blade(b, x1 - 1, SH + 1, -1, "", trade, "");
    }

    /**
     * A general store: a rolled-up shutter over an open front, sacks and crates either side of the way in, shelves of
     * goods down both walls, a counter at the back with the till.
     */
    private static void store(B b, int x0, int x1, int back) {
        Painter p = b.p;
        TownRandom r = b.r;
        int ix0 = x0 + 1, ix1 = x1 - 1;
        p.air(ix0, 0, 0, ix1, 2, 0);
        for (int x = ix0; x <= ix1; x++) p.set(x, 2, 0, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, false, true));
        // Sacks and crates out front, inside the line of the wall.
        p.set(ix0, 0, 0, Blocks.BARREL.defaultBlockState());
        p.set(ix0, 1, 0, Blocks.COMPOSTER.defaultBlockState());
        p.set(ix1, 0, 0, Blocks.HAY_BLOCK.defaultBlockState());
        // Shelves: goods on barrels down both walls.
        BlockState[] goods = {Blocks.COMPOSTER.defaultBlockState(), Blocks.DECORATED_POT.defaultBlockState(),
                Blocks.CAULDRON.defaultBlockState(), Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState(), HoleKit.pot(r),
                Blocks.FLOWER_POT.defaultBlockState(), Blocks.LANTERN.defaultBlockState(), Blocks.CANDLE.defaultBlockState()};
        for (int z = 2; z <= back - 3; z++) {
            for (int x : new int[]{ix0, ix1}) {
                if (x == ix0 && z > back - 4) continue;
                if (z == 2 && x == ix0) p.barrel(x, 0, z, Direction.UP, HoleKit.SHOP);
                else p.set(x, 0, z, Blocks.BARREL.defaultBlockState());
                p.set(x, 1, z, r.pick(goods));
            }
        }
        // The counter across the back, open at the west end for the way through to the storeroom.
        int cz = back - 2;
        for (int x = ix0 + 1; x <= ix1; x++) p.set(x, 0, cz, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
        p.set(ix1 - 1, 1, cz, Blocks.DECORATED_POT.defaultBlockState());
        p.set(ix0 + 2, 1, cz, Blocks.LANTERN.defaultBlockState());
        HoleKit.bulb(b, (ix0 + ix1) / 2, SH - 1, (1 + cz) / 2, 0);
        canopy(b, x0, x1, r.pick(new Block[]{Blocks.SPRUCE_TRAPDOOR, Blocks.MANGROVE_TRAPDOOR, Blocks.DARK_OAK_TRAPDOOR}));
        signboard(b, x0, x1, Blocks.SPRUCE_WALL_SIGN, r.pick(HoleKit.NAME_A), r.pick(STORE_NAMES), r.pick(STORE_SUBS));
    }

    static final String[] STORE_NAMES = {"Provisions", "Sundries", "Dry Goods", "Store", "Grocer"};
    static final String[] STORE_SUBS = {"Tins Rice Oil", "Open late", "Cheap prices", "Mushrooms daily", "No credit"};

    /**
     * A gyoza eatery: a noren over the door between two windows; tables in front, a counter with stools, and behind
     * it the kitchen along the storeroom wall, stoves and pots under a pipe.
     */
    private static void eatery(B b, int x0, int x1, int back) {
        Painter p = b.p;
        TownRandom r = b.r;
        int ix0 = x0 + 1, ix1 = x1 - 1, doorX = (ix0 + ix1) / 2;
        p.door(doorX, 0, 0, Blocks.SPRUCE_DOOR, N, false);
        for (int x = ix0; x <= ix1; x++) {
            if (Math.abs(x - doorX) <= 1) continue;
            p.set(x, 1, 0, b.pal.pane().defaultBlockState());
        }
        // The noren: cloth hung across the doorway from the lintel.
        Block cloth = r.pick(new Block[]{Blocks.BLUE_WALL_BANNER, Blocks.WHITE_WALL_BANNER, Blocks.RED_WALL_BANNER});
        for (int x = doorX - 1; x <= doorX + 1; x++) p.set(x, 2, -1, cloth.defaultBlockState().setValue(WallBannerBlock.FACING, N));
        // Kitchen: stoves and a cauldron of broth against the storeroom wall, a pipe over them.
        int kz = back - 1;
        Block[] stove = {Blocks.SMOKER, Blocks.FURNACE, Blocks.SMOKER};
        for (int x = ix0 + 1; x <= ix1; x++) {
            int i = x - ix0 - 1;
            if (i == 1) p.set(x, 0, kz, Blocks.WATER_CAULDRON.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
            else if (i == 3) p.barrel(x, 0, kz, Direction.UP, HoleKit.HUNGRY_BUG);
            else p.set(x, 0, kz, HoleKit.lit(stove[i % stove.length]).setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, N));
        }
        HoleKit.pipeX(b, ix0 + 1, ix1, 2, kz);
        // The counter in front of the kitchen, stools before it.
        int cz = back - 3;
        for (int x = ix0 + 1; x <= ix1; x++) {
            p.set(x, 0, cz, Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X));
            if ((x - ix0) % 2 == 0) HoleKit.stool(b, x, 0, cz - 1);
        }
        p.set(ix1, 1, cz, Blocks.DECORATED_POT.defaultBlockState());
        // Two tables by the windows.
        for (int x : new int[]{ix0 + 1, ix1 - 1}) {
            if (Math.abs(x - doorX) <= 1) continue;
            p.set(x, 0, 2, Blocks.DARK_OAK_FENCE.defaultBlockState());
            p.set(x, 1, 2, Blocks.DARK_OAK_PRESSURE_PLATE.defaultBlockState());
            p.set(x, 0, 3, Painter.stair(Blocks.SPRUCE_STAIRS, S, false));
        }
        HoleKit.bulb(b, doorX, SH - 1, 2, 0);
        HoleKit.bulb(b, doorX, SH - 1, cz - 1, 0);
        canopy(b, x0, x1, Blocks.SPRUCE_TRAPDOOR);
        signboard(b, x0, x1, Blocks.DARK_OAK_WALL_SIGN, r.pick(HoleKit.NAME_A), r.pick(EATERY_NAMES), r.pick(EATERY_SUBS));
    }

    static final String[] EATERY_NAMES = {"Gyoza", "Dumplings", "Noodles", "Gyoza House", "Kitchen"};
    static final String[] EATERY_SUBS = {"Gyoza Rice Beer", "Fried, steamed", "Open noon-late", "Big plates", "Eat in"};

    /** A repair workshop open to the street: benches, an anvil, a grindstone, chains, scrap and oil on the floor. */
    private static void workshop(B b, int x0, int x1, int back) {
        Painter p = b.p;
        TownRandom r = b.r;
        int ix0 = x0 + 1, ix1 = x1 - 1;
        p.air(ix0, 0, 0, ix1, 2, 0);
        // The bench down the west wall.
        BlockState[] bench = {Blocks.CRAFTING_TABLE.defaultBlockState(), Painter.facing(Blocks.ANVIL, N),
                Blocks.SMITHING_TABLE.defaultBlockState(), grindstone(E)};
        for (int z = 2, i = 0; z <= back - 3 && i < bench.length; z++, i++) p.set(ix0, 0, z, bench[i]);
        if (back - 3 < 3) p.set(ix0 + 1, 0, 1, grindstone(N));
        // Scrap down the east wall, barrels of parts.
        for (int z = 2; z <= back - 2; z++) {
            if ((z & 1) == 0) p.barrel(ix1, 0, z, Direction.UP, HoleKit.SCRAP);
            else p.set(ix1, 0, z, ModBlocks.INDUSTRIAL_DEBRIS.get().defaultBlockState());
            if (r.chance(0.4)) p.set(ix1, 1, z, ModBlocks.INDUSTRIAL_DEBRIS.get().defaultBlockState());
        }
        // Chains from the ceiling, a hoist over the middle; oil on the floor.
        int mid = (ix0 + ix1) / 2;
        p.set(mid, 2, 3, Blocks.CHAIN.defaultBlockState());
        p.set(mid, 1, 3, Blocks.HEAVY_CORE.defaultBlockState());
        for (int i = 0; i < 3; i++) p.set(mid - 1 + r.nextInt(3), 0, 1 + r.nextInt(Math.max(1, back - 3)), Blocks.BLACK_CARPET.defaultBlockState());
        p.set(mid, 0, 3, Blocks.AIR.defaultBlockState());
        HoleKit.bulb(b, mid, SH - 1, back - 2, 0);
        p.lantern(ix0, 1, 2, false);
        canopy(b, x0, x1, Blocks.IRON_TRAPDOOR);
        signboard(b, x0, x1, Blocks.SPRUCE_WALL_SIGN, r.pick(HoleKit.NAME_A), r.pick(WORKSHOP_NAMES), r.pick(WORKSHOP_SUBS));
    }

    static BlockState grindstone(Direction facing) {
        return Painter.facing(Blocks.GRINDSTONE, facing).setValue(net.minecraft.world.level.block.GrindstoneBlock.FACE,
                net.minecraft.world.level.block.state.properties.AttachFace.FLOOR);
    }

    static final String[] WORKSHOP_NAMES = {"Repairs", "Welding", "Parts", "Fix-It", "Metalworks"};
    static final String[] WORKSHOP_SUBS = {"Anything mended", "Scrap bought", "Pipes & locks", "Welding done", "Cash only"};

    /**
     * A bar: a dark front with a door and two barred slits; the bar down the east wall with stools, bottles behind it,
     * tables in the dark on the west.
     */
    private static void bar(B b, int x0, int x1, int back) {
        Painter p = b.p;
        TownRandom r = b.r;
        int ix0 = x0 + 1, ix1 = x1 - 1, doorX = ix0 + 1;
        p.door(doorX, 0, 0, Blocks.DARK_OAK_DOOR, N, true);
        p.set(ix1 - 1, 1, 0, Blocks.IRON_BARS.defaultBlockState());
        if (ix1 - 3 > doorX) p.set(ix1 - 3, 1, 0, Blocks.IRON_BARS.defaultBlockState());
        p.lantern(doorX + 1, 2, -1, true);
        // The bar: a counter down the east side, bottles on shelves behind it.
        int cx = ix1 - 1;
        for (int z = 2; z <= back - 2; z++) {
            p.set(cx, 0, z, Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Z));
            HoleKit.stool(b, cx - 1, 0, z);
            p.set(ix1, 0, z, (z & 1) == 0 ? Blocks.BARREL.defaultBlockState() : Blocks.BREWING_STAND.defaultBlockState());
            p.set(ix1, 1, z, (z & 1) == 0 ? Blocks.BREWING_STAND.defaultBlockState() : Blocks.DECORATED_POT.defaultBlockState());
        }
        p.barrel(ix1, 0, back - 1, Direction.UP, HoleKit.SHOP);
        // Stools on the counter would block the way along it: thin them to every other cell.
        for (int z = 3; z <= back - 2; z += 2) p.air(cx - 1, 0, z, cx - 1, 1, z);
        // Tables in the dark.
        for (int z = 2; z <= back - 3; z += 3) {
            p.set(ix0, 0, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
            p.set(ix0, 1, z, Blocks.DARK_OAK_PRESSURE_PLATE.defaultBlockState());
            p.set(ix0, 0, z + 1, Painter.stair(Blocks.DARK_OAK_STAIRS, S, false));
        }
        p.set(ix0, 0, 1, Blocks.JUKEBOX);
        HoleKit.bulb(b, cx - 1, SH - 1, (2 + back) / 2, 0);
        canopy(b, x0, x1, Blocks.DARK_OAK_TRAPDOOR);
        signboard(b, x0, x1, Blocks.DARK_OAK_WALL_SIGN, "The " + r.pick(HoleKit.NAME_A), r.pick(BAR_NAMES), r.pick(BAR_SUBS));
    }

    static final String[] BAR_NAMES = {"Bar", "Tavern", "Saloon", "Lounge", "Drinks"};
    static final String[] BAR_SUBS = {"No sorcerers", "Members only", "Open after dark", "Strong drink", "No fighting"};

    /**
     * The clinic's ground storey: a door between frosted windows, benches down both walls of the waiting room, the
     * reception counter across the back with its bell; the dispensary is the storeroom behind.
     */
    private static void surgery(B b, int x0, int x1, int back) {
        Painter p = b.p;
        TownRandom r = b.r;
        int ix0 = x0 + 1, ix1 = x1 - 1, doorX = (ix0 + ix1) / 2;
        p.door(doorX, 0, 0, Blocks.BIRCH_DOOR, N, false);
        for (int x = ix0; x <= ix1; x++) {
            if (x == doorX) continue;
            p.set(x, 1, 0, Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState());
        }
        // Benches down both walls, their backs to the wall.
        for (int z = 2; z <= back - 4; z++) {
            p.set(ix0, 0, z, Painter.stair(Blocks.BIRCH_STAIRS, W, false));
            p.set(ix1, 0, z, Painter.stair(Blocks.BIRCH_STAIRS, E, false));
        }
        p.set(ix0, 0, 1, HoleKit.pot(r));
        p.set(ix1, 0, 1, Blocks.POTTED_FERN.defaultBlockState());
        // The reception counter, open at the west end for the way through to the dispensary.
        int cz = back - 2;
        for (int x = ix0 + 1; x <= ix1; x++) p.set(x, 0, cz, Painter.axis(Blocks.STRIPPED_BIRCH_LOG, Direction.Axis.X));
        p.set(ix1 - 1, 1, cz, Blocks.BELL.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.FLOOR));
        p.set(ix1, 1, cz, Blocks.BREWING_STAND.defaultBlockState());
        p.set(ix0 + 2, 1, cz, Blocks.LANTERN.defaultBlockState());
        HoleKit.bulb(b, doorX, SH - 1, (1 + cz) / 2, 0);
        // The name over the door, a blade sign over the street.
        canopy(b, x0, x1, Blocks.SPRUCE_TRAPDOOR);
        p.sign(doorX, 2, -1, Blocks.BIRCH_WALL_SIGN, N, "", "CLINIC", "Dr. " + r.pick(HoleTenement.SURNAMES), "");
        HoleKit.blade(b, x1 - 1, SH + 1, -1, "", "Clinic", "");
    }

    /** The clinic's upper storeys: the treatment room over the waiting room, the ward over that. */
    private static void clinicRooms(B b, int k, int x0, int x1) {
        Painter p = b.p;
        TownRandom r = b.r;
        int base = k * SH, d = b.d, ceiling = base + SH - 1;
        int ix0 = x0 + 1, ix1 = x1 - 1, mid = (ix0 + ix1) / 2, zb = d - 4;
        // Front windows clear of the cross; the cross itself on the first storey, red on white tile.
        int left = Math.abs(ix0 + 1 - mid) >= 2 ? ix0 + 1 : ix0, right = Math.abs(ix1 - 1 - mid) >= 2 ? ix1 - 1 : ix1;
        HoleKit.window(b, left, base, 0, N, HoleKit.Glazing.GLASS);
        HoleKit.window(b, right, base, 0, N, HoleKit.Glazing.GLASS);
        HoleKit.plainWindow(b, ix1, base, d - 1, HoleKit.Glazing.GLASS);
        if (k == 1) {
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = 0; dy <= 2; dy++)
                    p.set(mid + dx, base + dy, -1, dx == 0 || dy == 1 ? Blocks.RED_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState());
            // The couch under its lamp, a screen beside it.
            p.bed(ix0, base, 2, N, Blocks.WHITE_BED);
            p.set(ix0, base + 2, 1, Blocks.END_ROD.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.DOWN));
            p.set(ix0, base, 3, Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState());
            p.set(ix0, base + 1, 3, Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState());
            // The basin and the medicines down the east wall; the doctor's lectern and stool.
            p.set(ix1, base, 1, Blocks.WATER_CAULDRON.defaultBlockState());
            p.barrel(ix1, base, 2, Direction.UP, HoleKit.CLINIC);
            p.set(ix1, base + 1, 2, Blocks.BREWING_STAND.defaultBlockState());
            if (zb >= 5) {
                p.set(ix1, base, 4, Painter.facing(Blocks.LECTERN, W));
                p.set(ix1 - 1, base, 4, Painter.stair(Blocks.BIRCH_STAIRS, W, false));
            }
            p.set(ix0, base, zb, HoleKit.pot(r));
            HoleKit.bulb(b, mid, ceiling, 2, 0);
            HoleKit.bulb(b, mid, ceiling, zb - 1, 0);
            p.probe("treatment", mid, base, 2);
        } else {
            // The ward: beds along the front, curtains between them, a chest of dressings.
            for (int x = ix0; x <= ix1; x += 2) {
                p.bed(x, base, 2, N, Blocks.WHITE_BED);
                if (x + 1 < ix1) {
                    p.set(x + 1, base, 1, Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState());
                    p.set(x + 1, base + 1, 1, Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState());
                }
            }
            p.chest(ix1, base, zb, W, HoleKit.CLINIC);
            p.set(ix0, base, zb, Blocks.CANDLE.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
            HoleKit.bulb(b, mid, ceiling, 3, 0);
            HoleKit.bulb(b, mid, ceiling, zb - 1, 0);
            p.probe("ward", mid, base, 3);
        }
    }

    // ------------------------------------------------------------------------------------------------ above the shop

    /** One storey of the family's rooms: a kitchen corner, a bed, a low table, a chest, front windows. */
    private static void rooms(B b, int k, int x0, int x1) {
        Painter p = b.p;
        TownRandom r = b.r;
        int base = k * SH, d = b.d, ceiling = base + SH - 1;
        int ix0 = x0 + 1, ix1 = x1 - 1, mid = (ix0 + ix1) / 2, zb = d - 4;
        // Front windows, sills over the street.
        HoleKit.window(b, ix0 + 1, base, 0, N, HoleKit.glazing(b, false));
        HoleKit.window(b, ix1 - 1, base, 0, N, HoleKit.glazing(b, false));
        if (ix1 - ix0 >= 8) {
            HoleKit.window(b, ix0 + 3, base, 0, N, HoleKit.glazing(b, false));
            HoleKit.window(b, ix1 - 3, base, 0, N, HoleKit.glazing(b, false));
        }
        HoleKit.plainWindow(b, ix1, base, d - 1, HoleKit.Glazing.GLASS);
        // The kitchen corner.
        p.set(ix0, base, 1, Painter.facing(Blocks.SMOKER, S));
        p.set(ix0, base, 2, Blocks.WATER_CAULDRON.defaultBlockState());
        p.barrel(ix0, base, 3, Direction.UP, HoleKit.APARTMENT);
        // The bed against the front, a chest at its foot.
        p.bed(ix1, base, 2, N, HoleKit.bed(r));
        p.chest(ix1, base, 3, W, HoleKit.APARTMENT);
        // The low table and cushions, a plant; a rug.
        Block rug = HoleKit.carpet(r);
        int tz = Math.max(2, (1 + zb) / 2);
        for (int x = mid - 1; x <= mid + 1; x++) for (int z = tz - 1; z <= tz + 1; z++)
            if (x > ix0 && x < ix1 && z >= 1 && z <= zb) p.set(x, base, z, rug.defaultBlockState());
        HoleKit.lowTable(b, mid, base, tz);
        p.set(ix0, base, zb, HoleKit.pot(r));
        if (r.chance(0.5)) p.set(ix1, base, zb, Blocks.NOTE_BLOCK.defaultBlockState());
        HoleKit.bulb(b, mid, ceiling, tz, 0);
        p.probe("room", mid, base, tz);
    }

    private static void roofTop(B b, int ry, int x0, int x1) {
        Painter p = b.p;
        TownRandom r = b.r;
        int d = b.d;
        if (x1 - x0 >= 7 && r.chance(0.6)) {
            // A water tank on legs at the front corner.
            int tx = x1 - 3, tz = 1;
            for (int[] leg : new int[][]{{0, 0}, {1, 0}, {0, 1}, {1, 1}}) p.set(tx + leg[0], ry, tz + leg[1], Blocks.IRON_BARS.defaultBlockState());
            p.fill(tx, ry + 1, tz, tx + 1, ry + 2, tz + 1, Blocks.WAXED_WEATHERED_COPPER);
        } else {
            p.fill(x1 - 2, ry, 2, x1 - 2, ry + 2, 2, Blocks.LIGHTNING_ROD);
        }
        if (r.chance(0.5)) {
            // A drying line between two posts.
            int lz = Math.max(2, d / 2 - 1);
            p.fill(x0 + 1, ry, lz, x0 + 1, ry + 1, lz, Blocks.SPRUCE_FENCE);
            p.fill(x1 - 1, ry, lz, x1 - 1, ry + 1, lz, Blocks.SPRUCE_FENCE);
            for (int x = x0 + 2; x < x1 - 1; x++) p.set(x, ry + 1, lz, Blocks.CHAIN.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.ChainBlock.AXIS, Direction.Axis.X));
        }
        p.set(x0 + 1, ry, 1, HoleKit.pot(r));
    }

    private static void exterior(B b, int storeys, int roofY, List<int[]> units) {
        int w = b.w, d = b.d;
        HoleKit.drainpipe(b, -1, d - 2, roofY);
        HoleKit.drainpipe(b, w, 1, roofY);
        // An air-conditioner here and there over the street, between the windows and clear of the signboard.
        for (int[] u : units) {
            for (int k = 1; k < storeys; k++)
                if (b.r.chance(0.45)) HoleKit.airCon(b, u[1] - 3, k * SH, -1, N);
        }
    }
}
