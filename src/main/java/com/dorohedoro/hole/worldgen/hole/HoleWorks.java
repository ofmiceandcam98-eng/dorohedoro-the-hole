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
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Hole's works: the warehouses and factories of its industrial streets [RECON: the manga shows the Hole's skyline
 * of works, chimneys and pipes; the plans are ours]. Both are one tall hall, two storeys high, with a loading door to
 * the street and a gallery across the back reached by a stair.
 * <ul>
 *   <li>A warehouse has a pitched metal roof with a hoist beam out of its front gable, stacks of goods down the walls
 *   and the clerk's office up on the gallery.</li>
 *   <li>A factory has a sawtooth roof of north lights behind a parapet carrying its name, a chimney at the back, a bank
 *   of furnaces, boilers and a line of machines down the middle, and a catwalk over the back.</li>
 * </ul>
 */
public final class HoleWorks {
    private HoleWorks() {}

    /** The wall plate: the hall's walls run from the floor to here. */
    static final int TOP = 2 * SH - 1;

    public static boolean warehouseFits(int w, int d) {
        return w >= 11 && d >= 12;
    }

    public static boolean factoryFits(int w, int d) {
        return w >= 13 && d >= 13;
    }

    /** How deep the gallery across the back is, and the row of its front edge. */
    public static int galleryFront(int d) {
        return d - 1 - (d >= 16 ? 5 : 4);
    }

    // ------------------------------------------------------------------------------------------------ the hall

    /**
     * The hall's walls to the wall plate: a two-course base of the palette's plinth, the weathered wall over it, a steel
     * column (trim) at the corners and every four blocks down the sides, with a high window between each pair.
     */
    private static void hall(B b) {
        Painter p = b.p;
        int w = b.w, d = b.d;
        for (int y = 0; y <= TOP; y++) {
            for (int x = 0; x < w; x++) {
                course(b, x, y, 0);
                course(b, x, y, d - 1);
            }
            for (int z = 1; z < d - 1; z++) {
                course(b, 0, y, z);
                course(b, w - 1, y, z);
            }
        }
        for (int y = 0; y <= TOP; y++) {
            for (int[] c : new int[][]{{0, 0}, {w - 1, 0}, {0, d - 1}, {w - 1, d - 1}}) p.set(c[0], y, c[1], b.pal.trim());
            for (int z = 4; z < d - 2; z += 4) {
                p.set(0, y, z, b.pal.trim());
                p.set(w - 1, y, z, b.pal.trim());
            }
        }
        // A band at the wall plate all round.
        p.walls(0, 0, w - 1, d - 1, TOP, TOP, b.pal.trim());
        // High windows down both sides, between the columns, over the stacks.
        for (int z = 2; z < d - 2; z += 4) {
            HoleKit.window(b, 0, SH, z, W, HoleKit.Glazing.GLASS);
            HoleKit.window(b, w - 1, SH, z, E, b.r.chance(0.3) ? HoleKit.Glazing.BROKEN : HoleKit.Glazing.GLASS);
        }
        p.fill(1, -1, 1, w - 2, -1, d - 2, Blocks.SMOOTH_STONE);
        // Oil and wear on the floor.
        for (int i = 0; i < w * d / 24; i++)
            p.set(1 + b.r.nextInt(w - 2), -1, 1 + b.r.nextInt(d - 2), b.r.chance(0.5) ? Blocks.POLISHED_ANDESITE : Blocks.POLISHED_DEEPSLATE);
    }

    private static void course(B b, int x, int y, int z) {
        if (y <= 1) b.p.set(x, y, z, b.pal.plinth());
        else b.wallAt(x, y, z);
    }

    /** The centres of the loading doors along the front: one in the middle, and one either side on a wide front. */
    static int[] doorCentres(int w) {
        int mid = (w - 1) / 2;
        return w >= 36 ? new int[]{mid - w / 3, mid, mid + w / 3} : new int[]{mid};
    }

    /**
     * The loading doors across the front, with high windows between them on a long front and a vent in the gable; a
     * door for people at the west end. Returns the middle door's [x0, x1].
     */
    private static int[] loadingDoors(B b, int gableTop) {
        Painter p = b.p;
        int w = b.w, mid = (w - 1) / 2, lw = w >= 15 ? 5 : 3;
        int[] middle = null;
        for (int c : doorCentres(w)) {
            int[] door = loadingDoor(b, c, lw);
            if (c == mid) middle = door;
        }
        if (middle[0] - 1 > 2) p.door(2, 0, 0, Blocks.SPRUCE_DOOR, N, false);
        // High windows along the front, clear of the doors, the person door and the sign over the middle door.
        outer:
        for (int x = 3; x <= w - 4; x += 4) {
            for (int c : doorCentres(w)) if (Math.abs(x - c) <= lw / 2 + 2) continue outer;
            HoleKit.window(b, x, SH, 0, N, HoleKit.Glazing.GLASS);
        }
        // A louvred vent high in the gable.
        if (gableTop - 3 > TOP + 1)
            for (int x = mid - 1; x <= mid + 1; x++) p.set(x, gableTop - 3, 0, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, true, false));
        return middle;
    }

    /**
     * A loading door centred on {@code c}: four high, its shutter rolled up under a steel lintel, steel jambs, bump
     * stops, a concrete apron to the street. Returns the door's [x0, x1].
     */
    private static int[] loadingDoor(B b, int c, int lw) {
        Painter p = b.p;
        int x0 = c - lw / 2, x1 = x0 + lw - 1;
        p.air(x0, 0, 0, x1, 3, 0);
        for (int x = x0; x <= x1; x++) p.set(x, 3, 0, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, false, true));
        for (int y = 0; y <= 4; y++) {
            p.set(x0 - 1, y, 0, b.pal.trim());
            p.set(x1 + 1, y, 0, b.pal.trim());
        }
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            p.set(x, 4, 0, b.pal.trim());
            p.set(x, -1, -1, Blocks.POLISHED_ANDESITE.defaultBlockState());
        }
        // Bump stops either side of the apron.
        p.set(x0 - 1, 0, -1, b.pal.trimWall().defaultBlockState());
        p.set(x1 + 1, 0, -1, b.pal.trimWall().defaultBlockState());
        return new int[]{x0, x1};
    }

    /**
     * The gallery across the back at the first slab line: a plank floor on steel posts, an iron railing along its edge,
     * a stair up the east wall from the hall floor. Returns the gallery's front row.
     */
    private static int gallery(B b, int backDoorX) {
        Painter p = b.p;
        int w = b.w, d = b.d, zm = galleryFront(d), y = SH - 1;
        p.fill(1, y, zm, w - 2, y, d - 2, b.pal.floor());
        for (int x = 1; x <= w - 2; x++) p.set(x, y, zm, Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X));
        for (int x = 3; x <= w - 4; x += 4) p.fill(x, 0, zm, x, y - 1, zm, b.pal.trim());
        for (int x = 1; x <= w - 3; x++) p.set(x, SH, zm, Blocks.IRON_BARS.defaultBlockState());
        HoleKit.flight(b, w - 2, zm - 4, 0, S, b.pal.stairs());
        // A railing up the open side of the stair.
        for (int i = 1; i < SH; i++) p.set(w - 3, i + 1, zm - 4 + i, Blocks.IRON_BARS.defaultBlockState());
        // Lights under the gallery, and a back door out of it to the yard.
        for (int x = 3; x <= w - 4; x += 6) HoleKit.bulb(b, x, y, d - 3, 0);
        p.door(backDoorX, 0, d - 1, Blocks.SPRUCE_DOOR, S, true);
        return zm;
    }

    /** Tie beams across the hall at the wall plate over each pair of columns, a lantern hung under each. */
    private static void trusses(B b, int zm) {
        Painter p = b.p;
        int w = b.w, d = b.d;
        for (int z = 4; z < d - 2; z += 4) {
            for (int x = 1; x <= w - 2; x++) p.set(x, TOP, z, Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X));
            if (z >= zm) continue;
            p.lantern(Math.max(2, w / 4), TOP - 1, z, true);
            p.lantern(Math.min(w - 3, w - 1 - w / 4), TOP - 1, z, true);
        }
    }

    /** A stack of goods: crates, bales and drums one to three high. */
    private static void stack(B b, int x, int z, int max, net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> loot) {
        TownRandom r = b.r;
        BlockState[] goods = {Blocks.BARREL.defaultBlockState(), Blocks.BARREL.defaultBlockState(),
                Blocks.DRIED_KELP_BLOCK.defaultBlockState(), Blocks.HAY_BLOCK.defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.COMPOSTER.defaultBlockState()};
        int h = 1 + r.nextInt(max);
        for (int y = 0; y < h; y++) {
            if (y == 0 && loot != null && r.chance(0.15)) b.p.barrel(x, 0, z, Direction.UP, loot);
            else b.p.set(x, y, z, r.pick(goods));
        }
    }

    /** Whether x lies in line with a loading door, where the way in must stay clear. */
    private static boolean inDoorway(int w, int x) {
        for (int c : doorCentres(w)) if (Math.abs(x - c) <= 2) return true;
        return false;
    }

    // ------------------------------------------------------------------------------------------------ warehouse

    public static void warehouse(B b) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, d = b.d, mid = (w - 1) / 2;
        Block roof = r.chance(0.6) ? Blocks.DEEPSLATE_TILE_SLAB : Blocks.WAXED_WEATHERED_CUT_COPPER_SLAB;
        HoleKit.site(b, TOP + w / 4 + 6, 0);
        hall(b);
        int ridge = gable(b, roof);
        int[] door = loadingDoors(b, ridge);
        int zm = gallery(b, 2);
        trusses(b, zm);
        // Stacks down both walls, clear of the stair and its foot; islands down the middle of a wide hall.
        for (int z = 2; z <= zm - 2; z++) {
            if (r.chance(0.2)) continue;
            stack(b, 1, z, 3, HoleKit.WAREHOUSE);
            if (r.chance(0.7)) stack(b, 2, z, 2, null);
            if (z <= zm - 6) {
                stack(b, w - 2, z, 3, HoleKit.WAREHOUSE);
                if (r.chance(0.7)) stack(b, w - 3, z, 2, null);
            }
        }
        // Rows of stacks down the hall, six apart either side of the middle aisle, with cross aisles every fourth row.
        for (int off = 3; mid + off <= w - 5 || mid - off >= 4; off += 6) {
            if (w < 17) break;
            for (int z = 4; z <= zm - 3; z++) {
                if (z % 4 == 3) continue;
                for (int x : new int[]{mid - off, mid + off}) {
                    if (x < 4 || x > w - 5 || inDoorway(w, x) || inDoorway(w, x + (x < mid ? -1 : 1))) continue;
                    if (r.chance(0.8)) stack(b, x, z, 2, HoleKit.WAREHOUSE);
                    if (off > 3 && r.chance(0.6)) stack(b, x + (x < mid ? -1 : 1), z, 3, null);
                }
            }
        }
        // Goods waiting by the door.
        if (door[1] + 2 <= w - 3) stack(b, door[1] + 2, 1, 2, null);
        // Goods under the gallery along the back wall.
        for (int x = 4; x <= w - 3; x++) if (r.chance(0.6)) stack(b, x, d - 2, 2, HoleKit.WAREHOUSE);
        office(b, zm);
        // Over the gallery: crates along the back.
        for (int x = 7; x <= w - 3; x++) if (r.chance(0.5)) p.set(x, SH, d - 2, Blocks.BARREL.defaultBlockState());
        // The hoist beam out of the front gable, its chain and lamp over the loading door.
        int beam = ridge - 1;
        p.set(mid, beam, 0, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Z));
        p.set(mid, beam, -1, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Z));
        for (int y = 7; y < beam; y++) p.set(mid, y, -1, Blocks.CHAIN.defaultBlockState());
        p.lantern(mid, 6, -1, true);
        p.sign(mid, 5, -1, Blocks.SPRUCE_WALL_SIGN, N, r.pick(HoleKit.NAME_A) + " " + r.pick(FIRMS), "Warehouse " + (1 + r.nextInt(9)), "",
                r.pick(WAREHOUSE_SUBS));
        HoleKit.drainpipe(b, -1, 1, TOP - 1);
        HoleKit.drainpipe(b, w, d - 2, TOP - 1);
        HoleKit.meter(b, door[0] - 2, 2, -1, N);
        p.probe("warehouse", mid, 0, 3);
    }

    static final String[] FIRMS = {"Freight", "Haulage", "Storage", "Goods", "Supply"};
    static final String[] WAREHOUSE_SUBS = {"No entry", "Keep clear", "Loading 24h", "Staff only", "No smoking"};

    /**
     * A pitched roof over the hall, the ridge running front to back at half pitch in slabs, eaves out over the sides,
     * the gables filled to the roof. Returns the ridge's y.
     */
    private static int gable(B b, Block slab) {
        Painter p = b.p;
        int w = b.w, d = b.d, ridge = 0;
        for (int x = -1; x <= w; x++) {
            int k = Math.min(x, w - 1 - x), hh = k + 1;
            int y = TOP + (hh + 1) / 2;
            boolean top = hh % 2 == 0;
            ridge = Math.max(ridge, y);
            for (int z = -1; z <= d; z++) p.set(x, y, z, Painter.slab(slab, top));
            if (x < 0 || x >= w) continue;
            // The gables: wall up under the roof, a full block where the roof is the upper half of its cell.
            for (int z : new int[]{0, d - 1}) {
                for (int yy = TOP + 1; yy < y; yy++) b.wallAt(x, yy, z);
                if (top && k >= 0) b.wallAt(x, y, z);
            }
        }
        // King posts from the tie beams to the ridge.
        int mid = (w - 1) / 2, ry = TOP + (Math.min(mid, w - 1 - mid) + 2) / 2;
        for (int z = 4; z < d - 2; z += 4) for (int y = TOP + 1; y < ry; y++) p.set(mid, y, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
        return ridge;
    }

    /** The clerk's office on the west end of the gallery: plank walls, windows over the hall, a desk and the files. */
    private static void office(B b, int zm) {
        Painter p = b.p;
        int w = b.w, d = b.d, ox = Math.min(6, w / 2 - 1), y = SH;
        for (int yy = y; yy <= y + 2; yy++) {
            for (int x = 1; x <= ox; x++) p.set(x, yy, zm, Blocks.SPRUCE_PLANKS.defaultBlockState());
            for (int z = zm; z <= d - 2; z++) p.set(ox, yy, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        for (int x = 1; x < ox; x++) p.set(x, y + 1, zm, Blocks.GLASS_PANE.defaultBlockState());
        p.fill(1, y + 3, zm, ox, y + 3, d - 2, Blocks.SPRUCE_SLAB);
        p.door(ox, y, zm + 2, Blocks.SPRUCE_DOOR, E, false);
        // The desk under the window, a chair, the files on the back wall.
        p.set(2, y, zm + 1, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
        p.set(3, y, zm + 1, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
        p.set(2, y + 1, zm + 1, Blocks.LANTERN.defaultBlockState());
        p.set(3, y, zm + 2, Painter.stair(Blocks.SPRUCE_STAIRS, S, false));
        for (int x = 1; x <= Math.min(ox - 1, 3); x++) p.set(x, y, d - 2, Painter.facing(Blocks.CHISELED_BOOKSHELF, N));
        p.chest(1, y, d - 3, E, HoleKit.WAREHOUSE);
        p.probe("office", 2, y, zm + 2);
    }

    // ------------------------------------------------------------------------------------------------ factory

    public static void factory(B b) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, d = b.d, mid = (w - 1) / 2;
        int stackTop = TOP + 16;
        HoleKit.site(b, stackTop + 3, 0);
        hall(b);
        sawtooth(b);
        loadingDoors(b, TOP + 4);
        // The chimney stands in the back west corner, so the back door is in the middle.
        int zm = gallery(b, mid);
        trusses(b, zm);
        // The furnace bank down the west wall: blast furnaces under hoppers, a flue pipe over them.
        int fEnd = Math.min(zm - 3, 2 + 6);
        for (int z = 2; z <= fEnd; z++) {
            if (z % 4 == 0) continue;
            p.set(1, 0, z, HoleKit.lit(Blocks.BLAST_FURNACE).setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, E));
            p.set(1, 1, z, Blocks.HOPPER.defaultBlockState());
        }
        HoleKit.pipeZ(b, 2, fEnd, 3, 1);
        for (int z = 2; z <= fEnd; z++) if (z % 4 != 0 && r.chance(0.5)) p.set(2, 0, z, Blocks.COAL_BLOCK.defaultBlockState());
        // Boilers down the east wall: copper drums with a warning lamp, piped to the roof.
        for (int z = 2; z + 1 <= zm - 6; z += 4) {
            p.fill(w - 3, 0, z, w - 2, 2, z + 1, Blocks.WAXED_WEATHERED_COPPER);
            p.set(w - 3, 3, z, Blocks.WAXED_EXPOSED_COPPER_BULB.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.CopperBulbBlock.LIT, true));
            for (int y = 3; y <= TOP - 1; y++) p.set(w - 2, y, z + 1, Blocks.LIGHTNING_ROD.defaultBlockState());
        }
        // The line of machines down the middle.
        BlockState[] line = {Blocks.CRAFTER.defaultBlockState(), Blocks.STONECUTTER.defaultBlockState(),
                Painter.facing(Blocks.DISPENSER, S), Blocks.CRAFTER.defaultBlockState(), HoleShop.grindstone(E),
                Blocks.SMITHING_TABLE.defaultBlockState()};
        int lz0 = 4, lz1 = zm - 3;
        for (int z = lz0, i = 0; z <= lz1; z++, i++) {
            p.set(mid, 0, z, line[i % line.length]);
        }
        HoleKit.pipeZ(b, lz0, lz1, 4, mid);
        // A hook on a chain from the tie beam over the line.
        if (lz1 >= 8) {
            p.set(mid + 1, TOP - 1, 8, Blocks.CHAIN.defaultBlockState());
            p.set(mid + 1, TOP - 2, 8, Blocks.CHAIN.defaultBlockState());
            p.set(mid + 1, TOP - 3, 8, Blocks.HEAVY_CORE.defaultBlockState());
        }
        // Scrap under the gallery; the foreman's chest and the levers of the works on it.
        for (int x = 4; x <= w - 3; x++) if (r.chance(0.5)) p.set(x, 0, d - 2, r.chance(0.5)
                ? ModBlocks.INDUSTRIAL_DEBRIS.get().defaultBlockState() : Blocks.BARREL.defaultBlockState());
        p.barrel(5, 0, d - 2, Direction.UP, HoleKit.FACTORY);
        p.chest(mid, SH, d - 2, N, HoleKit.FACTORY);
        for (int x = mid - 2; x <= mid + 2; x += 2) if (x != mid) p.set(x, SH + 1, d - 2, Painter.facing(Blocks.LEVER, N)
                .setValue(net.minecraft.world.level.block.LeverBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.WALL));
        chimney(b, stackTop);
        // The parapet carries the works' name.
        p.sign(mid, SH + 4, -1, Blocks.DARK_OAK_WALL_SIGN, N, r.pick(HoleKit.NAME_A) + " " + r.pick(WORKS), r.pick(WORKS_SUBS), "", "");
        HoleKit.drainpipe(b, -1, 1, TOP);
        HoleKit.drainpipe(b, w, 1, TOP);
        p.probe("factory", mid - 2, 0, 3);
    }

    static final String[] WORKS = {"Works", "Foundry", "Ironworks", "Mill", "Smelting"};
    static final String[] WORKS_SUBS = {"Est. long ago", "Castings", "Pipe & plate", "Hiring", "Keep out"};

    /** The highest roof y over a row of the sawtooth: north lights every six rows behind the front parapet. */
    static int toothY(int z) {
        int t = (z - 1) % 6;
        return TOP + 1 + t / 2;
    }

    /**
     * A sawtooth roof: from the front back, each tooth rises in slabs over six rows and drops at a glazed face to the
     * next. The side walls are filled up under the teeth; the front rises in a parapet over them.
     */
    private static void sawtooth(B b) {
        Painter p = b.p;
        int w = b.w, d = b.d;
        Block slab = Blocks.DEEPSLATE_TILE_SLAB;
        for (int z = 1; z < d; z++) {
            int t = (z - 1) % 6, y = toothY(z);
            boolean top = t % 2 == 1;
            boolean glazed = t == 0 && z > 1;
            for (int x = 0; x < w; x++) {
                boolean side = x == 0 || x == w - 1 || z == d - 1;
                if (side) {
                    for (int yy = TOP + 1; yy < y; yy++) b.wallAt(x, yy, z);
                    if (glazed) b.wallFill(x, y, z, x, y + 2, z);
                    else if (top) b.wallAt(x, y, z);
                    else p.set(x, y, z, Painter.slab(slab, false));
                    continue;
                }
                p.set(x, y, z, Painter.slab(slab, top));
                if (glazed) {
                    p.set(x, y + 1, z, Blocks.GRAY_STAINED_GLASS_PANE.defaultBlockState());
                    p.set(x, y + 2, z, Blocks.GRAY_STAINED_GLASS_PANE.defaultBlockState());
                }
            }
        }
        // The parapet: the front wall up past the teeth, a coping over it.
        int top = TOP + 4;
        for (int x = 0; x < w; x++) {
            for (int y = TOP + 1; y < top; y++) b.wallAt(x, y, 0);
            p.set(x, top, 0, b.trimSlab(false));
            p.set(x, TOP, -1, b.trimSlab(false));
        }
        for (int y = TOP + 1; y < top; y++) {
            p.set(0, y, 0, b.pal.trim());
            p.set(w - 1, y, 0, b.pal.trim());
        }
    }

    /**
     * A brick chimney in the back west corner, banded in stone, a furnace mouth at its foot, smoke from the top. (In the
     * east corner it would wall off the catwalk from the stair head on a shallow gallery.)
     */
    private static void chimney(B b, int top) {
        Painter p = b.p;
        int w = b.w, d = b.d, x0 = 1, z0 = d - 4;
        for (int y = 0; y <= top; y++) {
            BlockState s = y % 6 == 5 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.BRICKS.defaultBlockState();
            for (int x = x0; x <= x0 + 2; x++) for (int z = z0; z <= z0 + 2; z++) if (x != x0 + 1 || z != z0 + 1) p.set(x, y, z, s);
            p.set(x0 + 1, y, z0 + 1, Blocks.AIR.defaultBlockState());
        }
        // The flue's draught: a smoking fire in the stack's top, a rim of stone brick round it.
        p.set(x0 + 1, top - 1, z0 + 1, Blocks.HAY_BLOCK.defaultBlockState());
        p.set(x0 + 1, top, z0 + 1, Blocks.CAMPFIRE.defaultBlockState()
                .setValue(net.minecraft.world.level.block.CampfireBlock.SIGNAL_FIRE, true));
        for (int x = x0 - 1; x <= x0 + 3; x++) for (int z = z0 - 1; z <= z0 + 3; z++)
            if (x == x0 - 1 || x == x0 + 3 || z == z0 - 1 || z == z0 + 3) if (x >= 0 && x <= w - 1 && z <= d - 1) p.set(x, top - 1, z, b.trimStair(
                    x == x0 - 1 ? W : x == x0 + 3 ? E : z == z0 - 1 ? N : S, true));
        // The furnace mouth at its foot, facing the hall.
        p.set(x0 + 1, 0, z0 - 1, HoleKit.lit(Blocks.FURNACE).setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, N));
    }
}
