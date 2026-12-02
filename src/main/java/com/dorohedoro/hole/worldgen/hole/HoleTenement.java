package com.dorohedoro.hole.worldgen.hole;

import static com.dorohedoro.hole.worldgen.hole.HoleKit.E;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.N;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.S;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.SH;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.W;

import com.dorohedoro.hole.registry.ModBlocks;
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
 * The gallery tenement: the Hole's commonest block of flats. An open gallery runs along the street front of every
 * storey behind a concrete balustrade; the flats open off it, each with its door, a barred kitchen window, a number
 * plate and a meter. A straight stair climbs storey over storey at the east end of the gallery behind a barred screen,
 * on up to the roof. Each flat is lived in by someone different (a labourer, a family, a mechanic, a cook, a hoarder,
 * a magic victim) or stands empty, and the upper flats have balconies at the back hung with laundry. The roof carries
 * water tanks, aerials and a drying line.
 *
 * <p>Footprint: w at least 11, d at least 11. Local rows: z = 0 balustrade (an arcade on the ground storey), z = 1
 * stairs and walk, z = 2 walk, z = 3 the flats' front wall, z = 4 .. d - 3 the flats, z = d - 2 the back wall, z = d - 1
 * the balconies, z = d (the lot's margin) their railings.
 */
public final class HoleTenement {
    private HoleTenement() {}

    public static boolean fits(int w, int d) {
        return w >= 11 && d >= 11;
    }

    public static void paint(B b, int storeys) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, d = b.d;
        int roofY = storeys * SH - 1;
        HoleKit.site(b, roofY + 8, 0);
        int back = d - 2;
        int stairX = w - 6;

        // Walls: the end walls run the full depth, the flats' front (z = 3) and back (z = d - 2) walls between them.
        b.wallFill(0, 0, 0, 0, roofY, d - 1);
        b.wallFill(w - 1, 0, 0, w - 1, roofY, d - 1);
        b.wallFill(1, 0, 3, w - 2, roofY, 3);
        b.wallFill(1, 0, back, w - 2, roofY, back);
        p.fill(1, -1, 0, w - 2, -1, d - 1, b.pal.floor());
        p.fill(1, -1, 0, w - 2, -1, 2, Blocks.POLISHED_ANDESITE);
        for (int k = 1; k <= storeys; k++) {
            int y = k * SH - 1;
            // Planks inside the flats only; the walls keep their own face, banded with trim at each floor.
            p.fill(1, y, 4, w - 2, y, back - 1, b.pal.floor());
            p.fill(1, y, 3, w - 2, y, 3, b.pal.trim());
            p.fill(0, y, back, w - 1, y, back, b.pal.trim());
            // The gallery's slab is concrete, edged with trim; the balcony floors too.
            p.fill(1, y, 0, w - 2, y, 2, b.pal.trim());
            if (k < storeys) p.fill(1, y, d - 1, w - 2, y, d - 1, b.pal.trim());
            p.set(0, y, 0, b.pal.trim());
            p.set(w - 1, y, 0, b.pal.trim());
        }
        // Plinth and corner quoins.
        for (int z = 0; z < d; z++) {
            p.set(0, 0, z, b.pal.plinth());
            p.set(w - 1, 0, z, b.pal.plinth());
        }
        for (int y = 0; y <= roofY; y++) {
            p.set(0, y, 0, b.pal.trim());
            p.set(w - 1, y, 0, b.pal.trim());
            p.set(0, y, d - 1, b.pal.trim());
            p.set(w - 1, y, d - 1, b.pal.trim());
        }
        HoleKit.bands(b, 0, w - 1, storeys + 1, true, false);

        // The flats, divided the same way on every storey so the party walls stack.
        List<int[]> units = units(w);
        for (int[] u : units) {
            if (u[1] + 1 < w - 1) p.fill(u[1] + 1, 0, 4, u[1] + 1, roofY, back, b.pal.wall());
            if (u[1] + 1 < w - 1) p.fill(u[1] + 1, SH, d - 1, u[1] + 1, roofY, d - 1, b.pal.wall());
        }

        int number = 0;
        for (int k = 0; k < storeys; k++) {
            int base = k * SH;
            gallery(b, k, storeys, stairX);
            for (int[] u : units) flat(b, k, u[0], u[1], ++number, storeys);
            HoleKit.flight(b, stairX, 1, base, E, b.pal.trimStairs());
            // End-wall windows into the end flats, and a slit onto each end of the gallery.
            // Never where a partition meets the end wall.
            int[] parts = partitions(4, back - 1);
            for (int z = 5; z <= back - 1; z += 4) {
                int wz = z == parts[0] || z == parts[1] ? z + 1 : z;
                if (wz > back - 1) continue;
                HoleKit.window(b, 0, k * SH, wz, W, HoleKit.glazing(b, k == 0));
                HoleKit.window(b, w - 1, k * SH, wz, E, HoleKit.glazing(b, k == 0));
            }
        }
        // Roof; the top flight is cut through it again.
        int ry = HoleKit.roof(b, roofY, true);
        HoleKit.flight(b, stairX, 1, (storeys - 1) * SH, E, b.pal.trimStairs());
        // Rails round the top of the stair.
        p.set(stairX, ry, 1, Blocks.IRON_BARS.defaultBlockState());
        p.set(stairX + 1, ry, 2, Blocks.IRON_BARS.defaultBlockState());
        p.set(stairX + 2, ry, 2, Blocks.IRON_BARS.defaultBlockState());
        roofTop(b, ry, stairX);
        exterior(b, storeys, roofY);
        // The building's name on its end wall, by the gallery.
        p.sign(0, 1, -1, Blocks.SPRUCE_WALL_SIGN, N, "", HoleKit.buildingName(r), "Rooms by the week", "");
        p.probe("door", 2, 0, 1);
    }

    /** Flats along the gallery: [x0, x1] of each interior, 4 to 7 wide, separated by one-block party walls. */
    public static List<int[]> units(int w) {
        int inner = w - 2;
        int n = Math.max(1, (inner + 7) / 8);
        int width = (inner - (n - 1)) / n;
        List<int[]> out = new ArrayList<>();
        int x = 1;
        for (int i = 0; i < n; i++) {
            int x1 = i == n - 1 ? w - 2 : x + width - 1;
            out.add(new int[]{x, x1});
            x = x1 + 2;
        }
        return out;
    }

    /** One storey of gallery: arcade or balustrade at z = 0, lamps, plants and the stair's barred screen. */
    private static void gallery(B b, int k, int storeys, int stairX) {
        Painter p = b.p;
        int base = k * SH, w = b.w;
        for (int x = 1; x <= w - 2; x++) {
            boolean screen = x >= stairX && x <= stairX + 3;
            if (k == 0) {
                boolean column = x % 4 == 0;
                if (column || screen) {
                    if (column) p.fill(x, 0, 0, x, 2, 0, b.pal.trim());
                    else {
                        p.set(x, 0, 0, b.pal.trimWall().defaultBlockState());
                        p.fill(x, 1, 0, x, 2, 0, Blocks.IRON_BARS);
                    }
                }
            } else {
                p.set(x, base, 0, b.pal.trimWall().defaultBlockState());
                if (screen) p.fill(x, base + 1, 0, x, base + 2, 0, Blocks.IRON_BARS);
                else if (b.r.chance(0.12)) p.set(x, base + 1, 0, HoleKit.pot(b.r));
            }
        }
        // Lamps under the slab above, every five blocks.
        for (int x = 3; x <= w - 3; x += 5) if (x < stairX - 1 || x > stairX + 4) p.lantern(x, base + 2, 2, true);
        // Odds and ends along the walk: a bucket, a barrel, a mop and pail.
        int things = 1 + b.r.nextInt(2);
        for (int i = 0; i < things; i++) {
            int x = 2 + b.r.nextInt(Math.max(1, stairX - 4));
            BlockState s = b.r.pick(new BlockState[]{Blocks.CAULDRON.defaultBlockState(), Blocks.BARREL.defaultBlockState(),
                    Blocks.COMPOSTER.defaultBlockState(), Blocks.DECORATED_POT.defaultBlockState()});
            p.set(x, base, 2, s);
        }
    }

    /** A flat: its door and barred window on the gallery, then a home inside, and a balcony on the upper storeys. */
    private static void flat(B b, int k, int x0, int x1, int number, int storeys) {
        Painter p = b.p;
        TownRandom r = b.r;
        int base = k * SH, d = b.d, back = d - 2, z0 = 4, z1 = back - 1;
        int doorX = x0 + 1;
        // Keep the door clear of the walk's clutter: the walk itself is z = 1 .. 2, the door opens from z = 2.
        p.air(doorX, base, 2, doorX, base + 1, 2);
        p.door(doorX, base, 3, b.pal.door(), N, false);
        p.sign(doorX + 1, base + 1, 2, Blocks.SPRUCE_WALL_SIGN, N, "No. " + (k + 1) + "0" + number % 10, r.pick(SURNAMES));
        HoleKit.meter(b, doorX - 1 >= x0 ? doorX - 1 : doorX + 2, base + 2, 2, N);
        if (x1 - x0 >= 4) {
            p.set(doorX + 2, base + 2, 3, Blocks.IRON_BARS.defaultBlockState());
            p.set(doorX + 3, base + 2, 3, Blocks.IRON_BARS.defaultBlockState());
        }
        // Back windows; a balcony door on the upper storeys.
        int mid = (x0 + x1) / 2;
        boolean balcony = k > 0;
        if (balcony) {
            p.door(mid, base, back, b.pal.door(), S, false);
            if (x1 - x0 >= 4) HoleKit.plainWindow(b, x0 + 1, base, back, HoleKit.Glazing.GLASS);
            if (x1 - x0 >= 5) HoleKit.plainWindow(b, x1 - 1, base, back, HoleKit.Glazing.GLASS);
            balcony(b, k, x0, x1);
        } else {
            HoleKit.window(b, mid, base, back, S, HoleKit.glazing(b, true));
            if (x1 - x0 >= 5) HoleKit.window(b, x0 + 1, base, back, S, HoleKit.glazing(b, true));
        }
        // The home.
        Resident who = r.pick(Resident.values());
        if (k == 0 && who == Resident.VACANT && r.chance(0.5)) who = Resident.LABOURER;
        home(b, who, base, x0, x1, z0, z1, doorX);
    }

    /** The z of a flat's partitions, {middle, back}, or -1 for none: the back room 5 deep, the kitchen 5 deep. */
    public static int[] partitions(int z0, int z1) {
        int back = z1 - z0 + 1 >= 10 ? z1 - 5 : -1;
        int middle = back > 0 && back - z0 >= 10 ? z0 + 5 : -1;
        return new int[]{middle, back};
    }

    enum Resident { LABOURER, FAMILY, MECHANIC, COOK, HOARDER, VICTIM, VACANT, LABOURER_2 }

    static final String[] SURNAMES = {"Mori", "Kasai", "Tano", "Hibi", "Ueno", "Sato", "Ogura", "Noda", "Iwa", "Kuro",
            "Tsuge", "Abe", "Ichi", "Mase", "Odo", "Rin", "Saji", "Toba", "Yagi", "Zen"};

    /**
     * The inside of a flat: an entry by the door, a kitchen along the front wall, the living room behind. What fills
     * it depends on who lives there. Every lived-in flat has its own light; an empty flat is dark (probe "abandoned").
     */
    static void home(B b, Resident who, int base, int x0, int x1, int z0, int z1, int doorX) {
        Painter p = b.p;
        TownRandom r = b.r;
        int y = base;
        int ceiling = base + 3;
        // Entry: a step of stone and a shoe shelf.
        p.set(doorX, y - 1, z0, Blocks.SMOOTH_STONE);
        if (doorX + 1 <= x1) p.set(doorX + 1, y, z0, Painter.slab(Blocks.SPRUCE_SLAB, false));
        boolean dark = who == Resident.VACANT;
        if (!dark) {
            // Kitchen along the front wall, east of the entry.
            int kx = doorX + 2;
            Block[] kitchen = {Blocks.SMOKER, Blocks.CAULDRON, Blocks.BARREL, Blocks.FURNACE};
            for (int x = kx, i = 0; x <= Math.min(x1, kx + 2); x++, i++) {
                Block block = kitchen[i % kitchen.length];
                if (block == Blocks.BARREL) p.barrel(x, y, z0, Direction.UP, HoleKit.APARTMENT);
                else if (block == Blocks.CAULDRON) p.set(x, y, z0, Blocks.WATER_CAULDRON.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 1 + r.nextInt(3)));
                else p.set(x, y, z0, Painter.facing(block, S));
            }
        }
        // A deep flat is divided into rooms: the kitchen at the front, the bedroom at the back, a sitting room between
        // when there is depth for one. Each partition has its doorway in line with the front door.
        int[] parts = partitions(z0, z1);
        int middle = parts[0], back = parts[1];
        for (int zp : new int[]{middle, back}) {
            if (zp < 0) continue;
            b.wallFill(x0, y, zp, x1, ceiling - 1, zp);
            p.air(doorX, y, zp, doorX, y + 1, zp);
        }
        int frontEnd = middle > 0 ? middle - 1 : back > 0 ? back - 1 : z1;
        int[][] rooms = back < 0 ? new int[][]{{z0, z1}}
                : middle < 0 ? new int[][]{{z0, back - 1}, {back + 1, z1}}
                : new int[][]{{z0, middle - 1}, {middle + 1, back - 1}, {back + 1, z1}};
        int cx = Math.max(x0, Math.min(x1, (x0 + x1 + 1) / 2));
        for (int[] room : rooms) {
            int mz = (room[0] + room[1] + 1) / 2;
            if (!dark) HoleKit.bulb(b, cx == doorX ? cx + 1 : cx, ceiling, mz, 0);
            p.probe(dark ? "abandoned" : "room", cx, y, mz);
        }
        if (back > 0) {
            if (dark) {
                for (int[] room : rooms) {
                    if (room[1] == z1) continue;
                    p.set(x1, ceiling - 1, room[1], Blocks.COBWEB);
                    if (r.chance(0.6)) p.set(x1, y, room[0] + 1, ModBlocks.INDUSTRIAL_DEBRIS.get().defaultBlockState());
                }
            } else {
                // The kitchen's table, two cushions at it, and a dresser against the partition.
                int tz = Math.min(frontEnd - 1, z0 + 2);
                HoleKit.lowTable(b, x1 - 1, y, tz);
                HoleKit.cushion(b, x1, y, tz, HoleKit.carpet(r));
                if (x1 - 2 > doorX) HoleKit.cushion(b, x1 - 2, y, tz, HoleKit.carpet(r));
                p.barrel(x1, y, frontEnd, Direction.UP, HoleKit.APARTMENT);
                p.set(x1, y + 1, frontEnd, HoleKit.pot(r));
                if (middle > 0 && who != Resident.HOARDER) sittingRoom(b, y, ceiling, x0, x1, middle + 1, back - 1, doorX);
            }
        }
        int bz = z1;
        switch (who) {
            case LABOURER, LABOURER_2 -> {
                p.bed(x1, y, bz - 1, S, HoleKit.bed(r));
                HoleKit.lowTable(b, x0 + 1, y, bz - 1);
                HoleKit.cushion(b, x0 + 1, y, bz - 2, HoleKit.carpet(r));
                p.set(x0, y, bz, Blocks.NOTE_BLOCK);
                p.chest(x0, y, bz - 2 < z0 + 1 ? bz : bz - 2, E, HoleKit.APARTMENT);
            }
            case FAMILY -> {
                p.bed(x1, y, bz - 1, S, HoleKit.bed(r));
                if (x1 - 1 > x0) p.bed(x1 - 1, y, bz - 1, S, HoleKit.bed(r));
                HoleKit.lowTable(b, x0 + 1, y, bz - 1);
                HoleKit.lowTable(b, x0 + 2 <= x1 - 2 ? x0 + 2 : x0 + 1, y, bz - 2);
                HoleKit.cushion(b, x0, y, bz - 1, HoleKit.carpet(r));
                HoleKit.cushion(b, x0 + 1, y, bz, HoleKit.carpet(r));
                p.set(x0, y, bz, HoleKit.pot(r));
                p.chest(x0, y, bz - 2, E, HoleKit.APARTMENT);
            }
            case MECHANIC -> {
                p.bed(x1, y, bz - 1, S, HoleKit.bed(r));
                p.set(x0, y, bz, Blocks.CRAFTING_TABLE);
                p.set(x0, y, bz - 1, Painter.facing(Blocks.ANVIL, N));
                p.set(x0, y, bz - 2, Painter.facing(Blocks.GRINDSTONE, E));
                p.set(x0 + 1, y, bz, Blocks.SMITHING_TABLE);
                p.set(x0 + 1, ceiling - 1, bz - 1, Blocks.CHAIN.defaultBlockState());
                p.barrel(x0 + 1, y, bz - 2 > z0 ? bz - 2 : bz - 1, Direction.UP, HoleKit.SCRAP);
                p.set(x1 - 1, y, z0 + 1, ModBlocks.INDUSTRIAL_DEBRIS.get().defaultBlockState());
            }
            case COOK -> {
                // A gyoza cook: a second stove, a board, a pipe across the ceiling [CANON: gyoza is the Hole's food, Nikaido's
                // Hungry Bug serves it].
                p.bed(x1, y, bz - 1, S, HoleKit.bed(r));
                p.set(x0, y, bz, Painter.facing(Blocks.SMOKER, E));
                p.set(x0, y, bz - 1, Blocks.CRAFTING_TABLE);
                p.barrel(x0, y, bz - 2, Direction.UP, HoleKit.HUNGRY_BUG);
                HoleKit.pipeX(b, x0, x1 - 1, ceiling - 1, z0 + 1);
            }
            case HOARDER -> {
                p.bed(x1, y, bz - 1, S, Blocks.BROWN_BED);
                for (int x = x0; x <= x1 - 2; x++)
                    for (int z = z0 + 1; z <= bz; z++)
                        if (z != back && z != middle && r.chance(0.45)) {
                            p.set(x, y, z, r.chance(0.5) ? Blocks.BARREL.defaultBlockState()
                                    : ModBlocks.INDUSTRIAL_DEBRIS.get().defaultBlockState());
                            if (r.chance(0.3)) p.set(x, y + 1, z, Blocks.COMPOSTER.defaultBlockState());
                        }
                // A path through the heap: from the door to the back wall, and along it to the balcony door.
                int mid = (x0 + x1) / 2;
                p.air(doorX, y, z0, doorX, y + 1, bz);
                p.air(Math.min(doorX, mid), y, bz, Math.max(doorX, mid), y + 1, bz);
                p.chest(x0, y, bz, E, HoleKit.SCRAP);
                p.set(x1 - 1, ceiling - 1, bz, Blocks.COBWEB);
            }
            case VICTIM -> {
                // Someone a sorcerer practised on, nursed at home: a bed, medicine, candles [CANON: sorcerers come to
                // the Hole to practise magic on its people].
                p.bed(x1, y, bz - 1, S, Blocks.WHITE_BED);
                p.set(x1 - 1, y, bz, Blocks.BREWING_STAND);
                p.set(x0, y, bz, Blocks.WATER_CAULDRON.defaultBlockState());
                p.set(x0, y, bz - 1, Blocks.CANDLE.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 3)
                        .setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
                p.chest(x0, y, bz - 2, E, HoleKit.CLINIC);
                HoleKit.cushion(b, x0 + 1, y, bz - 1, Blocks.WHITE_CARPET);
            }
            case VACANT -> {
                p.set(x0, ceiling - 1, z0 + 1, Blocks.COBWEB);
                p.set(x1, ceiling - 1, bz, Blocks.COBWEB);
                p.set(x0 + 1, y, bz, ModBlocks.INDUSTRIAL_DEBRIS.get().defaultBlockState());
                p.set(x1, y, bz - 1, Blocks.COBWEB);
            }
        }
    }

    /** The middle room of a deep flat: a rug, a low table, a radio on a crate, shelves, a plant. */
    private static void sittingRoom(B b, int y, int ceiling, int x0, int x1, int z0, int z1, int doorX) {
        Painter p = b.p;
        TownRandom r = b.r;
        Block rug = HoleKit.carpet(r);
        int tx = Math.max(doorX + 1, x1 - 2), tz = (z0 + z1) / 2;
        for (int x = tx - 1; x <= Math.min(x1, tx + 1); x++)
            for (int z = tz - 1; z <= tz + 1; z++) if (x > doorX && z >= z0 && z <= z1) p.set(x, y, z, rug.defaultBlockState());
        HoleKit.lowTable(b, tx, y, tz);
        p.set(x1, y, z0, Blocks.CHISELED_BOOKSHELF.defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, W));
        p.set(x1, y, z1, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP));
        p.set(x1, y + 1, z1, Blocks.NOTE_BLOCK.defaultBlockState());
        p.set(x0, y, z1, HoleKit.pot(r));
        if (x0 != doorX) p.set(x0, y, z0, Painter.stair(Blocks.SPRUCE_STAIRS, W, false));
    }

    /** A balcony across the flat's back: a concrete railing, laundry hung over it, an air-conditioner, a plant. */
    private static void balcony(B b, int k, int x0, int x1) {
        Painter p = b.p;
        TownRandom r = b.r;
        int base = k * SH, d = b.d;
        for (int x = x0; x <= x1; x++) p.set(x, base, d, b.pal.trimWall().defaultBlockState());
        p.set(x0 - 1, base, d, b.pal.trim());
        p.set(x1 + 1, base, d, b.pal.trim());
        p.fill(x0 - 1, base - 1, d, x1 + 1, base - 1, d, b.pal.trim());
        // Laundry: banners hung over the railing.
        Block[] cloth = {Blocks.WHITE_WALL_BANNER, Blocks.LIGHT_GRAY_WALL_BANNER, Blocks.LIGHT_BLUE_WALL_BANNER,
                Blocks.PINK_WALL_BANNER, Blocks.YELLOW_WALL_BANNER, Blocks.GRAY_WALL_BANNER};
        for (int x = x0; x <= x1; x++) {
            if (r.chance(0.35)) p.set(x, base, d + 1, r.pick(cloth).defaultBlockState().setValue(WallBannerBlock.FACING, S));
        }
        HoleKit.airCon(b, x1, base, d - 1, S);
        if (r.chance(0.6)) p.set(x0, base, d - 1, HoleKit.pot(r));
    }

    private static void roofTop(B b, int ry, int stairX) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, d = b.d;
        // A water tank on legs.
        int tx = 2, tz = d - 5;
        for (int[] leg : new int[][]{{0, 0}, {2, 0}, {0, 2}, {2, 2}}) p.set(tx + leg[0], ry, tz + leg[1], Blocks.IRON_BARS.defaultBlockState());
        p.fill(tx, ry + 1, tz, tx + 2, ry + 2, tz + 2, Blocks.WAXED_WEATHERED_COPPER);
        p.fill(tx, ry + 3, tz, tx + 2, ry + 3, tz + 2, Painter.slab(Blocks.WAXED_WEATHERED_CUT_COPPER_SLAB, false));
        p.set(tx + 1, ry + 3, tz + 1, Blocks.WAXED_WEATHERED_COPPER_GRATE);
        HoleKit.pipeZ(b, tz + 3, d - 2, ry, tx + 1);
        // Aerials.
        int ax = Math.min(w - 3, tx + 5), az = d - 3;
        p.fill(ax, ry, az, ax, ry + 3, az, Blocks.LIGHTNING_ROD);
        HoleKit.cableX(b, ax - 1, ax + 1, ry + 2, az);
        if (r.chance(0.5)) {
            int bx = Math.max(2, w / 2), bz = 3;
            p.fill(bx, ry, bz, bx, ry + 2, bz, Blocks.LIGHTNING_ROD);
        }
        // A drying line: two posts and a sheet.
        if (d >= 12 && w >= 14) {
            int lz = d / 2, lx0 = 3, lx1 = Math.min(stairX - 2, 8);
            if (lx1 > lx0 + 2) {
                p.fill(lx0, ry, lz, lx0, ry + 1, lz, Blocks.SPRUCE_FENCE);
                p.fill(lx1, ry, lz, lx1, ry + 1, lz, Blocks.SPRUCE_FENCE);
                for (int x = lx0 + 1; x < lx1; x++) p.set(x, ry + 1, lz, Blocks.CHAIN.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.ChainBlock.AXIS, Direction.Axis.X));
            }
        }
        // A long roof carries a second tank and a row of vents over the flats.
        if (w >= 22) {
            int t2 = w - 10;
            for (int[] leg : new int[][]{{0, 0}, {2, 0}, {0, 2}, {2, 2}}) p.set(t2 + leg[0], ry, tz + leg[1], Blocks.IRON_BARS.defaultBlockState());
            p.fill(t2, ry + 1, tz, t2 + 2, ry + 2, tz + 2, Blocks.WAXED_WEATHERED_COPPER);
            p.fill(t2, ry + 3, tz, t2 + 2, ry + 3, tz + 2, Painter.slab(Blocks.WAXED_WEATHERED_CUT_COPPER_SLAB, false));
            HoleKit.pipeZ(b, tz + 3, d - 2, ry, t2 + 1);
            for (int x = 6; x < w - 12; x += 7) {
                p.set(x, ry, d - 4, b.pal.trim());
                p.set(x, ry + 1, d - 4, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, false, false));
            }
        }
        // A vent and a chair someone sits on of an evening.
        p.set(w - 3, ry, d - 3, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, false, true));
        p.set(2, ry, 2, Painter.stair(Blocks.SPRUCE_STAIRS, S, false));
        p.set(1, ry, 1, HoleKit.pot(r));
    }

    /** Drainpipes, cables, meters and a few air-conditioners on the outside. */
    private static void exterior(B b, int storeys, int roofY) {
        int w = b.w, d = b.d;
        HoleKit.drainpipe(b, -1, 1, roofY);
        HoleKit.drainpipe(b, w, d - 2, roofY);
        HoleKit.cableX(b, 0, w - 1, 2, -1);
        for (int k = 1; k < storeys; k++) {
            if (b.r.chance(0.6)) HoleKit.airCon(b, -1, k * SH + 1, 6 + b.r.nextInt(Math.max(1, d - 9)), W);
            if (b.r.chance(0.6)) HoleKit.airCon(b, w, k * SH + 1, 6 + b.r.nextInt(Math.max(1, d - 9)), E);
        }
    }
}
