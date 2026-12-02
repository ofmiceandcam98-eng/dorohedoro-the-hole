package com.dorohedoro.hole.worldgen.hole;

import static com.dorohedoro.hole.worldgen.hole.HoleKit.E;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.N;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.S;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.SH;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.W;

import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.world.HungMeatBlock;
import com.dorohedoro.hole.worldgen.city.Canvas;
import com.dorohedoro.hole.worldgen.city.CanvasSink;
import com.dorohedoro.hole.worldgen.city.CityPlan;
import com.dorohedoro.hole.worldgen.city.Lot;
import com.dorohedoro.hole.worldgen.hole.HoleKit.B;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import com.dorohedoro.hole.worldgen.sorcerer.TownFrame;
import com.dorohedoro.hole.worldgen.sorcerer.TownRandom;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Hungry Bug, Nikaido's gyoza restaurant [CANON]: a dirty, small building in an outlying district, near the passage
 * where Caiman was found, partly infested with cockroaches; in its kitchen big pipes run under the ceiling with pork
 * bodies and cuts of meat hooked on them (wiki, "Hungry Bug"; the kitchen in the Chapter 2 pages).
 *
 * <p>The front follows the Curse 154 title page [CANON]: a narrow block four storeys high, pale and cracked, wired and
 * piped all over; across the ground storey a box sign with the restaurant's target-man emblem at its left, "HUNGRY BUG"
 * over 空腹虫 in the middle and a めし ("meals") panel at its right; a sign on a bracket hung out beside it; meat hung in
 * the window at the left, a pale door at the right; bags of rubbish at the mouth of the passage on its left. Above, a
 * storey of windows with an air conditioner, a balcony with its shutters down and hoses hanging over the rail, a top
 * storey of two windows, and junk on the roof. The dining counter, the steamer on it, the stove and the green-and-white
 * tiled kitchen floor follow the colour frontispiece where Caiman eats at the counter and Nikaido cooks [CANON].
 *
 * <p>[RECON] The target-man emblem is a target block; the steamers are bamboo mosaic slabs; Nikaido's room on the
 * first storey, the storeroom behind the balcony and the junk room on top are ours (the story never shows them).
 * [INTERPRETATION] The plain neighbours, a store and a workshop, stand in for the buildings either side in Curse 154.
 *
 * <p>The lot (the plaza's north side, facing south onto it) holds three buildings: a shophouse at each end and Hungry
 * Bug between them, a two-wide passage on its left. Everything here is drawn as seen from the street, x = 0 at the
 * viewer's left: the painters are {@link Painter#mirrored mirrored} (an unmirrored south-facing frame has x = 0 at the
 * viewer's right). Hungry Bug stands one row back from its neighbours' fronts, so
 * its sign box stands proud of its wall in line with them. Its ground storey is {@link #G} high so that a carcass hangs
 * clear of the floor under the kitchen pipes.
 */
public final class HoleHungryBug {
    private HoleHungryBug() {}

    /** The ground storey's height, its slab included: feet at 0, the first storey's slab at G - 1. */
    public static final int G = SH + 1;
    /** The neighbours' width and the passage's. */
    static final int SHOP_W = 8, PASSAGE = 2;
    /** Hungry Bug's own frame: x from {@link #X0} in the lot, its front one row back (lot z = 1). */
    public static final int X0 = SHOP_W + PASSAGE;

    public static boolean fits(int w, int d) {
        return w - 2 * SHOP_W - PASSAGE >= 9 && d >= 13;
    }

    /** Hungry Bug's width on a lot {@code w} wide. */
    public static int width(int w) {
        return w - 2 * SHOP_W - PASSAGE;
    }

    /** The y of storey {@code k}'s floor (feet). */
    public static int base(int k) {
        return k == 0 ? 0 : G + (k - 1) * SH;
    }

    /** Paints the lot: {@code frame} is the lot's building frame (facing south, as {@link HoleBuildings} makes it). */
    public static void paint(Canvas c, TownFrame frame, Lot lot, int maxFloors) {
        int lw = frame.w(), ld = frame.d();
        long seed = lot.hash();
        Painter lp = Painter.mirrored(frame, CityPlan.GROUND_Y, seed, new CanvasSink(c));
        HoleKit.Palette pal = HoleKit.plaster();
        B lot0 = new B(lp, pal, seed);
        HoleKit.site(lot0, 30, 0);
        // The neighbours: a store to the west, a workshop to the east.
        int shopStoreys = Math.max(2, Math.min(3, maxFloors));
        HoleShop.paint(new B(sub(c, frame, 0, SHOP_W, 0, ld, seed ^ 0x51L, false), HoleBuildings.residential(lp.rng, lot.district()),
                seed ^ 0x51L), shopStoreys, HoleShop.Trade.STORE);
        HoleShop.paint(new B(sub(c, frame, lw - SHOP_W, SHOP_W, 0, ld, seed ^ 0x52L, false), HoleKit.brick(), seed ^ 0x52L),
                shopStoreys, HoleShop.Trade.WORKSHOP);
        passage(lot0);
        int storeys = Math.max(2, Math.min(4, maxFloors));
        building(new B(sub(c, frame, X0, width(lw), 1, ld - 1, seed ^ 0x6B7L, true), pal, seed ^ 0x6B7L), storeys);
    }

    /**
     * A painter for the rectangle [a, a + w) x [zoff, zoff + d) of the lot as drawn (x from the viewer's left), with the
     * lot's facing; {@code mirror} for one drawn the same way, else the building's own x runs as an unmirrored frame's.
     */
    static Painter sub(Canvas c, TownFrame f, int a, int w, int zoff, int d, long seed, boolean mirror) {
        a = f.w() - a - w;
        TownFrame s = f.facing() == 2
                ? new TownFrame(f.minX() + f.w() - a - w, f.minZ() + f.d() - zoff - d, w, d, 2)
                : new TownFrame(f.minX() + a, f.minZ() + zoff, w, d, f.facing());
        return mirror ? Painter.mirrored(s, CityPlan.GROUND_Y, seed, new CanvasSink(c))
                : new Painter(s, CityPlan.GROUND_Y, seed, new CanvasSink(c));
    }

    /** The passage on Hungry Bug's left: trodden earth, the rubbish bags at its mouth, cables strung across it. */
    private static void passage(B lot) {
        Painter p = lot.p;
        TownRandom r = lot.r;
        int x0 = SHOP_W, x1 = SHOP_W + PASSAGE - 1;
        for (int x = x0; x <= x1; x++)
            for (int z = -1; z < lot.d; z++) {
                int roll = r.nextInt(10);
                p.set(x, -1, z, roll < 5 ? Blocks.PACKED_MUD : roll < 8 ? Blocks.COARSE_DIRT : Blocks.POLISHED_ANDESITE);
            }
        // Bags of rubbish against Hungry Bug's wall at the mouth of the passage.
        p.set(x1, 0, 1, Blocks.LIGHT_GRAY_WOOL);
        p.set(x1, 0, 2, Blocks.GRAY_WOOL);
        p.set(x1, 1, 1, Blocks.LIGHT_GRAY_CARPET);
        p.set(x1, 0, 3, Blocks.COMPOSTER);
        p.set(x1, 0, lot.d - 3, ModBlocks.INDUSTRIAL_DEBRIS.get().defaultBlockState());
        // Cables strung across, wall to wall.
        HoleKit.cableX(lot, x0, x1, 6, 3);
        HoleKit.cableX(lot, x0, x1, 10, 8);
        HoleKit.cableX(lot, x0, x1, 7, 11);
    }

    static BlockState meat(HungMeatBlock.Kind kind) {
        return ModBlocks.HUNG_MEAT.get().defaultBlockState().setValue(HungMeatBlock.KIND, kind);
    }

    /** A dressed carcass hung from a hook at {@code top}, its lower half under it. */
    static void carcass(Painter p, int x, int top, int z) {
        p.set(x, top, z, meat(HungMeatBlock.Kind.CARCASS_TOP));
        p.set(x, top - 1, z, meat(HungMeatBlock.Kind.CARCASS_BOTTOM));
    }

    // -------------------------------------------------------------------------------------------- the building

    private static void building(B b, int storeys) {
        Painter p = b.p;
        int w = b.w, d = b.d;
        int roofY = base(storeys) - 1;
        HoleKit.site(b, roofY + 10, 0);
        shell(b, storeys, roofY);
        int ry = HoleKit.roof(b, roofY, true);
        front(b, storeys);
        dining(b);
        kitchen(b);
        // The stair: five steps up from the back of the ground storey, then a flight a storey, the last through the roof.
        flight(b, 2, d - 2, 0, G);
        for (int k = 1; k < storeys; k++) HoleKit.flight(b, 2, d - 2, base(k), E, b.pal.stairs());
        p.set(1, ry, d - 2, Blocks.IRON_BARS.defaultBlockState());
        for (int x = 2; x <= 4; x++) p.set(x, ry, d - 3, Blocks.IRON_BARS.defaultBlockState());
        for (int k = 1; k < storeys; k++) {
            if (k == 1) nikaido(b, base(k));
            else if (k == 2) storeroom(b, base(k));
            else junk(b, base(k));
        }
        roofTop(b, ry);
        back(b, storeys, roofY);
    }

    /** The walls, the floors and their bands, a plinth, the corners in trim. */
    private static void shell(B b, int storeys, int roofY) {
        Painter p = b.p;
        int w = b.w, d = b.d;
        for (int y = 0; y <= roofY; y++) {
            for (int x = 0; x < w; x++) {
                b.wallAt(x, y, 0);
                b.wallAt(x, y, d - 1);
            }
            for (int z = 1; z < d - 1; z++) {
                b.wallAt(0, y, z);
                b.wallAt(w - 1, y, z);
            }
        }
        p.fill(1, -1, 1, w - 2, -1, d - 2, b.pal.floor());
        for (int k = 1; k < storeys; k++) {
            int y = base(k) - 1;
            p.fill(1, y, 1, w - 2, y, d - 2, b.pal.floor());
            p.walls(0, 0, w - 1, d - 1, y, y, b.pal.trim());
            // A lip along the back at each slab line; along the front over the balcony's shutters.
            for (int x = 0; x < w; x++) {
                p.set(x, y, d, b.trimSlab(false));
                if (k >= 3) p.set(x, y, -1, b.trimSlab(false));
            }
        }
        p.walls(0, 0, w - 1, d - 1, 0, 0, b.pal.plinth());
        for (int y = 0; y <= roofY; y++)
            for (int[] c : new int[][]{{0, 0}, {w - 1, 0}, {0, d - 1}, {w - 1, d - 1}}) p.set(c[0], y, c[1], b.pal.trim());
    }

    /** A flight of {@code n} steps climbing east from (x, base, z), with headroom cut above it. */
    private static void flight(B b, int x, int z, int base, int n) {
        for (int i = 0; i < n; i++) {
            b.p.set(x + i, base + i, z, Painter.stair(b.pal.stairs(), E, false));
            b.p.air(x + i, base + i + 1, z, x + i, base + i + 3, z);
        }
    }

    // ---------------------------------------------------------------------------------------------- the front

    private static void front(B b, int storeys) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, doorX = w - 4;
        // The window at the left, meat hung behind it from a pipe.
        for (int x = 1; x <= 4; x++) {
            p.set(x, 1, 0, Blocks.GLASS_PANE);
            p.set(x, 2, 0, Blocks.GLASS_PANE);
            p.set(x, 0, -1, b.trimStair(S, true));
        }
        HoleKit.pipeX(b, 1, 4, 3, 1);
        HungMeatBlock.Kind[] shown = {HungMeatBlock.Kind.HAM, HungMeatBlock.Kind.SAUSAGES, HungMeatBlock.Kind.HAM,
                HungMeatBlock.Kind.SAUSAGES};
        for (int x = 1; x <= 4; x++) p.set(x, 2, 1, meat(shown[x - 1]));
        // The door at the right, the menu beside it, the meter.
        p.door(doorX, 0, 0, Blocks.BIRCH_DOOR, N, false);
        p.sign(doorX - 2, 1, -1, Blocks.BIRCH_WALL_SIGN, N, "GYOZA", "fried  boiled", "rice  soup", "beer");
        HoleKit.meter(b, doorX + 2, 1, -1, N);
        // The box sign across the ground storey's head: the emblem, the name, the meals panel.
        for (int x = 1; x <= w - 2; x++)
            for (int y = 3; y <= 4; y++) p.set(x, y, 0, Blocks.WHITE_CONCRETE);
        for (int y = 3; y <= 4; y++) {
            p.set(1, y, 0, Blocks.POLISHED_BLACKSTONE);
            p.set(w - 2, y, 0, Blocks.POLISHED_BLACKSTONE);
            p.set(2, y, 0, Blocks.TARGET);
        }
        int mid = w / 2;
        p.sign(mid, 4, -1, Blocks.BIRCH_WALL_SIGN, N, "", "HUNGRY BUG", "", "");
        p.sign(mid - 1, 3, -1, Blocks.BIRCH_WALL_SIGN, N, "", "空", "", "");
        p.sign(mid, 3, -1, Blocks.BIRCH_WALL_SIGN, N, "", "腹", "", "");
        p.sign(mid + 1, 3, -1, Blocks.BIRCH_WALL_SIGN, N, "", "虫", "", "");
        p.sign(w - 3, 4, -1, Blocks.BIRCH_WALL_SIGN, N, "", "め", "", "");
        p.sign(w - 3, 3, -1, Blocks.BIRCH_WALL_SIGN, N, "", "し", "", "");
        p.lantern(mid - 1, 6, -1, false);
        p.lantern(w - 2, 6, -1, false);
        // The sign hung out on its bracket at the passage corner.
        HoleKit.blade(b, 0, 2, -1, "空腹虫", "HUNGRY BUG", "gyoza", "");
        // First storey: a pair of windows and one more, an air conditioner between.
        int b1 = base(1);
        HoleKit.window(b, 2, b1, 0, N, HoleKit.Glazing.GLASS);
        HoleKit.window(b, 3, b1, 0, N, HoleKit.Glazing.GLASS);
        HoleKit.window(b, w - 3, b1, 0, N, HoleKit.Glazing.BARRED);
        HoleKit.airCon(b, 6, b1 + 1, -1, N);
        // A dark cap over the board, unbroken (it takes the place of the windows' sills above it).
        for (int x = 1; x <= w - 2; x++) p.set(x, 5, -1, Painter.slab(Blocks.POLISHED_BLACKSTONE_SLAB, true));
        if (storeys > 2) balcony(b, base(2));
        if (storeys > 3) {
            int b3 = base(3);
            HoleKit.window(b, 2, b3, 0, N, HoleKit.glazing(b, false));
            HoleKit.window(b, w - 3, b3, 0, N, HoleKit.Glazing.GLASS);
            HoleKit.airCon(b, 5, b3 + 1, -1, N);
        }
        // Down the passage side: windows on the upper storeys, a vent from the kitchen.
        for (int k = 1; k < storeys; k++) {
            HoleKit.window(b, 0, base(k), 4, W, HoleKit.glazing(b, false));
            HoleKit.window(b, 0, base(k), 8, W, HoleKit.glazing(b, false));
        }
        p.set(0, 2, 8, Blocks.IRON_BARS);
        HoleKit.pipeZ(b, 1, b.d - 2, base(1) - 2, -1);
        HoleKit.drainpipe(b, w - 1, -1, base(storeys) - 1);
        // The pavement before the door.
        p.fill(0, -1, -1, w - 1, -1, -1, Blocks.POLISHED_ANDESITE);
    }

    /**
     * The balcony storey: its wall set back a row behind roller shutters, a door out between them; a rail along the
     * front with hoses hung over it, a pot at each end.
     */
    private static void balcony(B b, int base) {
        Painter p = b.p;
        int w = b.w;
        p.air(1, base, 0, w - 2, base + 2, 0);
        for (int x = 1; x <= w - 2; x++) {
            for (int y = base; y <= base + 2; y++) b.wallAt(x, y, 1);
            p.set(x, base - 1, -1, b.trimSlab(true));
            p.set(x, base, -1, Blocks.IRON_BARS);
        }
        int mid = w / 2;
        for (int x = 2; x <= w - 3; x++) {
            if (x == mid) continue;
            for (int y = base; y <= base + 1; y++) p.set(x, y, 1, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, true, false));
        }
        p.door(mid, base, 1, b.pal.door(), N, false);
        p.set(1, base, 0, HoleKit.pot(b.r));
        p.set(w - 2, base, 0, HoleKit.pot(b.r));
        // Hoses hung over the rail from the band above.
        for (int x : new int[]{2, 4, w - 4, w - 2})
            for (int y = base + 1; y <= base + 2; y++) p.set(x, y, -1, Blocks.CHAIN.defaultBlockState());
    }

    // ---------------------------------------------------------------------------------------- the ground storey

    /** The dining room: a counter across the room with stools before it, a table by the window, the menu inside. */
    private static void dining(B b) {
        Painter p = b.p;
        int w = b.w, cz = 5;
        p.fill(1, -1, 1, w - 2, -1, cz - 1, Blocks.POLISHED_ANDESITE);
        // The counter, open at the east end into the kitchen; steamers and a pot on it.
        for (int x = 1; x <= w - 4; x++) p.set(x, 0, cz, Blocks.SMOOTH_STONE);
        p.fill(1, -1, cz, w - 2, -1, cz, Blocks.SMOOTH_STONE);
        p.set(3, 1, cz, Painter.slab(Blocks.BAMBOO_MOSAIC_SLAB, false));
        p.set(4, 1, cz, Painter.slab(Blocks.BAMBOO_MOSAIC_SLAB, false));
        p.set(1, 1, cz, Blocks.DECORATED_POT);
        p.set(w - 4, 1, cz, Blocks.LANTERN);
        for (int x = 2; x <= w - 4; x += 2) p.set(x, 0, cz - 1, Painter.slab(Blocks.SPRUCE_SLAB, false));
        // A table under the window with a seat either side.
        p.set(2, 0, 2, Blocks.DARK_OAK_FENCE);
        p.set(2, 1, 2, Blocks.DARK_OAK_PRESSURE_PLATE);
        p.set(1, 0, 2, Painter.stair(Blocks.SPRUCE_STAIRS, W, false));
        p.set(3, 0, 2, Painter.stair(Blocks.SPRUCE_STAIRS, E, false));
        p.sign(1, 2, 3, Blocks.DARK_OAK_WALL_SIGN, E, "MENU", "Gyoza", "Gyoza, big", "Rice  Beer");
        p.set(w - 2, 0, 1, HoleKit.pot(b.r));
        HoleKit.bulb(b, 4, G - 1, 2, 0);
        HoleKit.bulb(b, 4, G - 1, cz - 1, 0);
        p.probe("dining", w - 4, 0, 2);
    }

    /**
     * The kitchen behind the counter: stoves and the boiling pot down the east wall, the sink, a bench and the scraps
     * along the west; two pipes under the ceiling, a third down the middle, and the meat on them [CANON]; a hatch in
     * the floor; green and white tiles.
     */
    private static void kitchen(B b) {
        Painter p = b.p;
        int w = b.w, d = b.d, z0 = 6, z1 = 9, top = G - 3;
        for (int x = 1; x <= w - 2; x++)
            for (int z = z0; z <= d - 2; z++)
                p.set(x, -1, z, (x + z) % 2 == 0 ? Blocks.WHITE_TERRACOTTA : Blocks.GREEN_TERRACOTTA);
        // East wall: smoker, stove, the pot, another smoker.
        int ex = w - 2;
        p.set(ex, 0, z0, HoleKit.lit(Blocks.SMOKER).setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, W));
        p.set(ex, 0, z0 + 1, HoleKit.lit(Blocks.FURNACE).setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, W));
        p.set(ex, 0, z0 + 2, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        p.set(ex, 0, z1, HoleKit.lit(Blocks.SMOKER).setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, W));
        p.set(ex, 1, z0 + 2, Blocks.CAMPFIRE.defaultBlockState()
                .setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false));
        // West wall: the larder barrel, the sink, the bench with a lidded pot, the scraps.
        p.barrel(1, 0, z0, Direction.UP, HoleKit.HUNGRY_BUG);
        p.set(1, 0, z0 + 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2));
        p.set(1, 0, z0 + 2, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z));
        p.set(1, 1, z0 + 2, Blocks.DECORATED_POT);
        p.set(1, 0, z1, Blocks.COMPOSTER);
        // The pipes under the ceiling and the meat hooked on them.
        HoleKit.pipeX(b, 1, w - 2, top + 1, z0 + 1);
        HoleKit.pipeX(b, 1, w - 2, top + 1, z1);
        HoleKit.pipeZ(b, z0, d - 3, top + 1, w / 2);
        p.set(w / 2, top + 1, z0 + 1, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, E));
        carcass(p, 3, top, z0 + 1);
        carcass(p, 6, top, z0 + 1);
        p.set(2, top, z0 + 1, meat(HungMeatBlock.Kind.HAM));
        p.set(4, top, z0 + 1, meat(HungMeatBlock.Kind.SAUSAGES));
        p.set(7, top, z0 + 1, meat(HungMeatBlock.Kind.HAM));
        for (int x = 2; x <= w - 3; x++) {
            if (x == 5) carcass(p, x, top, z1);
            else p.set(x, top, z1, meat(x % 2 == 0 ? HungMeatBlock.Kind.HAM : HungMeatBlock.Kind.SAUSAGES));
        }
        // The hatch in the floor, a bin of empties, light.
        p.set(w - 3, 0, d - 3, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, false, false));
        p.set(1, 0, d - 3, Blocks.CAULDRON);
        p.set(1, 0, d - 2, Blocks.BARREL);
        HoleKit.bulb(b, 4, G - 1, z0 + 2, 0);
        HoleKit.bulb(b, w - 3, G - 1, d - 3, 0);
        // The back door out to the yard behind.
        p.door(w - 2, 0, d - 1, b.pal.door(), S, true);
        p.probe("kitchen", 5, 0, z0 + 2);
    }

    // ---------------------------------------------------------------------------------------- upper storeys

    /**
     * The partition between a storey's room and the stair passage behind it: a wall at z = d - 4, its door at the east
     * end. Returns the room's back row.
     */
    private static int partition(B b, int base) {
        Painter p = b.p;
        int w = b.w, z = b.d - 4;
        b.wallFill(1, base, z, w - 2, base + 2, z);
        p.door(w - 3, base, z, b.pal.door(), S, false);
        HoleKit.bulb(b, w - 3, base + SH - 1, b.d - 3, 0);
        return z - 1;
    }

    /** Nikaido's room over the restaurant [RECON]: a bed, a low table with cushions, a dresser, her name on the door. */
    private static void nikaido(B b, int base) {
        Painter p = b.p;
        int w = b.w, zb = partition(b, base);
        p.sign(w - 4, base + 1, zb + 2, Blocks.BIRCH_WALL_SIGN, S, "", "二階堂", "Nikaido", "");
        p.bed(1, base, 1, N, Blocks.RED_BED);
        p.set(1, base, 3, Blocks.BARREL);
        p.set(1, base + 1, 3, Blocks.LANTERN);
        HoleKit.lowTable(b, 5, base, 4);
        for (int[] c : new int[][]{{4, 4}, {6, 4}, {5, 5}}) HoleKit.cushion(b, c[0], base, c[1], Blocks.RED_CARPET);
        p.set(w - 2, base, 1, Blocks.CHISELED_BOOKSHELF);
        p.set(w - 2, base, 2, HoleKit.pot(b.r));
        p.chest(w - 2, base, zb, W, HoleKit.HUNGRY_BUG);
        // A rug under the table; a wardrobe; a desk with her lamp and recipe books.
        for (int x = 4; x <= 6; x++)
            for (int z = 3; z <= 5; z++) if (p.get(x, base, z).isAir()) p.set(x, base, z, Blocks.BROWN_CARPET);
        p.fill(1, base, 5, 1, base + 1, 6, Blocks.SPRUCE_PLANKS);
        p.set(2, base, 5, HoleKit.trapdoor(Blocks.SPRUCE_TRAPDOOR, E, true, false));
        p.set(2, base + 1, 5, HoleKit.trapdoor(Blocks.SPRUCE_TRAPDOOR, E, true, false));
        p.set(w - 2, base, 4, Blocks.SPRUCE_PLANKS);
        p.set(w - 2, base, 5, Blocks.SPRUCE_PLANKS);
        p.set(w - 2, base + 1, 4, Blocks.LANTERN);
        p.set(w - 2, base + 1, 5, Blocks.BOOKSHELF);
        p.set(w - 3, base, 5, Painter.stair(Blocks.SPRUCE_STAIRS, W, false));
        // [INTERPRETATION] She fights: a sandbag hung from the ceiling in the corner.
        p.set(w - 2, base + 2, zb - 1, Blocks.CHAIN);
        p.set(w - 2, base + 1, zb - 1, Blocks.HAY_BLOCK);
        HoleKit.bulb(b, 5, base + SH - 1, 3, 0);
        p.probe("nikaido", 5, base, 3);
    }

    /** The storeroom behind the balcony: sacks of flour, crates, a line of washing. */
    private static void storeroom(B b, int base) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, zb = partition(b, base);
        for (int z = 3; z <= zb; z++) {
            p.set(1, base, z, r.chance(0.5) ? Blocks.HAY_BLOCK : Blocks.BARREL);
            if (r.chance(0.5)) p.set(1, base + 1, z, Blocks.COMPOSTER);
        }
        p.barrel(w - 2, base, zb, Direction.UP, HoleKit.HUNGRY_BUG);
        p.set(w - 2, base, zb - 1, Blocks.BARREL);
        HoleKit.cableX(b, 2, w - 3, base + 2, 4);
        Block[] cloth = {Blocks.WHITE_CARPET, Blocks.LIGHT_GRAY_CARPET};
        HoleKit.bulb(b, 5, base + SH - 1, 4, 0);
        p.set(w - 2, base, 3, cloth[r.nextInt(2)]);
        p.probe("storeroom", 5, base, 4);
    }

    /** The top storey, given over to junk. */
    private static void junk(B b, int base) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, zb = partition(b, base);
        for (int x = 1; x <= w - 2; x++) {
            if (x >= 4 && x <= 6) continue;
            if (r.chance(0.5)) p.set(x, base, 1, r.chance(0.5) ? Blocks.BARREL.defaultBlockState()
                    : ModBlocks.INDUSTRIAL_DEBRIS.get().defaultBlockState());
        }
        p.set(1, base, zb, Blocks.CAULDRON);
        p.set(w - 2, base, zb, Blocks.COMPOSTER);
        HoleKit.bulb(b, 5, base + SH - 1, 4, 0);
    }

    /** The roof: a water tank on legs, an aerial, pots, junk. */
    private static void roofTop(B b, int ry) {
        Painter p = b.p;
        int w = b.w;
        for (int[] c : new int[][]{{w - 3, 1}, {w - 2, 1}, {w - 3, 2}, {w - 2, 2}}) {
            p.set(c[0], ry, c[1], Blocks.SPRUCE_FENCE);
            p.fill(c[0], ry + 1, c[1], c[0], ry + 2, c[1], Blocks.WAXED_WEATHERED_COPPER);
        }
        BlockState rod = Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, Direction.UP);
        for (int y = ry; y <= ry + 4; y++) p.set(2, y, 2, rod);
        HoleKit.cableX(b, 1, 1, ry + 3, 2);
        HoleKit.cableX(b, 3, 3, ry + 3, 2);
        p.set(1, ry, 5, HoleKit.pot(b.r));
        p.set(1, ry, 6, HoleKit.pot(b.r));
        p.set(w - 2, ry, 6, ModBlocks.INDUSTRIAL_DEBRIS.get().defaultBlockState());
        p.set(w - 2, ry, 7, Blocks.BARREL);
    }

    /** The back: windows, a lip at each storey, a drainpipe. */
    private static void back(B b, int storeys, int roofY) {
        int d = b.d;
        for (int k = 1; k < storeys; k++) {
            HoleKit.window(b, 3, base(k), d - 1, S, HoleKit.glazing(b, false));
            HoleKit.window(b, b.w - 4, base(k), d - 1, S, HoleKit.glazing(b, false));
        }
        HoleKit.drainpipe(b, 1, d, roofY);
    }
}
