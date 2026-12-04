package com.dorohedoro.hole.worldgen.hole;

import static com.dorohedoro.hole.worldgen.hole.HoleKit.E;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.N;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.S;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.W;

import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.worldgen.city.Canvas;
import com.dorohedoro.hole.worldgen.city.CanvasSink;
import com.dorohedoro.hole.worldgen.city.CityPlan;
import com.dorohedoro.hole.worldgen.city.Lot;
import com.dorohedoro.hole.worldgen.hole.HoleKit.B;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import com.dorohedoro.hole.worldgen.sorcerer.TownFrame;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The ruins of the old militia's headquarters, beside the Torture Square (world detail version 60 on).
 *
 * <p>[CANON] behind it: the Hole's militia was a vigilante force the residents raised against sorcerers; it tortured
 * and killed them in the Torture Square, and it was wiped out and disbanded years before the story. [AU] Its
 * headquarters, and where it stood, are this mod's: the manga shows no such building. [RECON] The design follows the
 * guard posts (HoleGuardPost), grown to a three-storey concrete block, and then burned:
 * <ul>
 *   <li>the yard: the broken wall, the gate between two pikes (one still carries its skull, the other has fallen), the
 *       cold drum fire, a toppled dummy, weeds and rubble;</li>
 *   <li>the building: three storeys of soot-stained concrete, gutted by fire. The front left still stands to the roof;
 *       the upper storey is gone over the rest; the back right corner has fallen in on itself. Every window is empty,
 *       blackened above, a few with their bars still in;</li>
 *   <li>the ground floor: the entrance hall with its founding board and the empty lectern; the records room with its
 *       burnt shelves, filing cabinets and the records chest (the Charter and the Duty Roster); the armoury with its
 *       empty spear racks; the assembly room with its overturned benches and the scorched yellow banner; the cells at
 *       the back;</li>
 *   <li>the first floor: the captain's office (the Last Log), the barracks with its bare bunks and the numbered
 *       lockers of the men the Last Log names, a hole burned through the floor;</li>
 *   <li>the second floor, at the front left: the lookout's fallen searchlight and alarm bell.</li>
 * </ul>
 * The records are {@link com.dorohedoro.hole.militia.MilitiaRecords}; the Charter is the first restoration order.
 *
 * <p>The frame is drawn as seen from the street: x = 0 is the viewer's left ({@link Painter#mirrored}); N faces the
 * street.
 */
public final class HoleMilitiaRuin {
    private HoleMilitiaRuin() {}

    public static final int LOT_W = 25, LOT_D = 25;
    /** The building: x 1..21, z 8..21. Floors at the ground, at {@link #UP1} and {@link #UP2}; the roof slab at {@link #ROOF}. */
    public static final int X0 = 1, X1 = 21, Z0 = 8, Z1 = 21;
    public static final int SLAB1 = 4, UP1 = 5, SLAB2 = 8, UP2 = 9, ROOF = 12;
    /** The doorway's middle x. */
    public static final int DOOR_X = 11;
    /** The left wing's partition, the assembly room's, and the line between the records room and the armoury. */
    static final int WING_X = 7, HALL_X = 15, WING_Z = 14;
    /** The stair up from the hall: steps at x = {@value #STAIR_X}, z 12..15, landing at z 16. */
    static final int STAIR_X = 8;

    public static boolean fits(int w, int d) {
        return w == LOT_W - 2 && d == LOT_D - 2;
    }

    public static void paint(Canvas c, TownFrame frame, Lot lot) {
        Painter p = Painter.mirrored(frame, CityPlan.GROUND_Y, lot.hash(), new CanvasSink(c));
        build(new B(p, palette(), lot.hash()));
    }

    static HoleKit.Palette palette() {
        return new HoleKit.Palette("militia_ruin", HoleKit.mod(ModBlocks.SMOKE_STAINED_CONCRETE), HoleKit.mod(ModBlocks.PATCHWORK_MASONRY),
                HoleKit.mod(ModBlocks.SOOT_BLACKENED_BRICK), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(),
                Blocks.POLISHED_ANDESITE.defaultBlockState(), Blocks.POLISHED_ANDESITE_STAIRS, Blocks.POLISHED_ANDESITE_SLAB,
                Blocks.ANDESITE_WALL, Blocks.IRON_BARS, Blocks.WAXED_WEATHERED_COPPER_DOOR, Blocks.POLISHED_ANDESITE, Blocks.SPRUCE_STAIRS);
    }

    static void build(B b) {
        HoleKit.site(b, ROOF + 4, 0);
        ground(b);
        yardWall(b);
        shell(b);
        floors(b);
        facade(b);
        hall(b);
        records(b);
        armoury(b);
        assembly(b);
        cells(b);
        collapse(b);
        stair(b);
        office(b);
        barracks(b);
        lookout(b);
        yard(b);
        b.p.probe("ruin", DOOR_X, 0, Z0 + 3);
    }

    // ------------------------------------------------------------------------------------------------- the ruin's shape

    /** In the back right corner the building has fallen in: walls stand one to three high. */
    static boolean collapsed(int x, int z) {
        return x >= 13 && z >= 15;
    }

    /** Where the floor above has burned away, its walls stand to the first floor's head, ragged. */
    static boolean upperGone(int x, int z) {
        return x >= 12 || z >= 15;
    }

    /** The top of the wall at a column of the building's outline. */
    static int wallTop(B b, int x, int z) {
        long h = b.h(x, 99, z);
        if (collapsed(x, z)) return (int) Math.floorMod(h >>> 4, 3);
        if (upperGone(x, z)) {
            // A ragged line that rises and falls in runs of three, not a saw: the coarse run sets the height, a
            // block of jitter breaks it, and it climbs toward the standing part.
            int run = (int) Math.floorMod(b.h(Math.floorDiv(x + z, 3), 98, 0), 3);
            return 6 + run + (int) Math.floorMod(h, 2) + (Math.abs(x - 12) <= 1 || Math.abs(z - 15) <= 1 ? 2 : 0);
        }
        // The standing part keeps a straight parapet, broken in a few places.
        return ROOF + (Math.floorMod(h >>> 6, 7) == 0 ? 0 : 1);
    }

    /**
     * A wall block, scorched. The fire went up through the building, so the soot is heaviest at the broken tops and
     * runs down from them one to three blocks (deeper where the upper floor burned out); below it the concrete, with
     * the odd patched course. Read as bands and streaks, not as a scatter.
     */
    static BlockState burnt(B b, int x, int y, int z, int top) {
        int depth = 1 + (int) Math.floorMod(b.h(x, 97, z), 2) + (upperGone(x, z) ? 1 : 0);
        if (y > top - depth) return HoleKit.mod(ModBlocks.SOOT_BLACKENED_BRICK);
        if (Math.floorMod(b.h(x, y, z), 13) == 0) return HoleKit.mod(ModBlocks.PATCHWORK_MASONRY);
        return b.pal.wall();
    }

    // ------------------------------------------------------------------------------------------------- the yard

    static void ground(B b) {
        Painter p = b.p;
        for (int z = 0; z < b.d; z++)
            for (int x = 0; x < b.w; x++) {
                long h = b.h(x, -1, z);
                int k = (int) Math.floorMod(h >>> 3, 12);
                boolean path = Math.abs(x - DOOR_X) <= 1 && z < Z0;
                BlockState s = path ? (k < 7 ? b.pal.wall() : HoleKit.mod(ModBlocks.PATCHWORK_MASONRY))
                        : k < 4 ? Blocks.GRAVEL.defaultBlockState() : k < 7 ? Blocks.COARSE_DIRT.defaultBlockState()
                        : k < 9 ? b.pal.wall() : k < 11 ? Blocks.PACKED_MUD.defaultBlockState() : Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
                p.set(x, -1, z, s);
            }
    }

    /** The yard wall, broken: posts of patched masonry, stretches of concrete fallen to stumps, bars here and there. */
    static void yardWall(B b) {
        Painter p = b.p;
        java.util.function.BiConsumer<Integer, Integer> cell = (x, z) -> {
            long h = b.h(x, 50, z);
            boolean post = (x + z) % 4 == 0;
            int top = post ? 2 : (int) Math.floorMod(h, 4) - 1;
            for (int y = 0; y <= Math.min(top, 1); y++) p.set(x, y, z, post ? HoleKit.mod(ModBlocks.PATCHWORK_MASONRY) : b.wall(x, y, z));
            if (top >= 2) p.set(x, 2, z, post ? HoleKit.mod(ModBlocks.PATCHWORK_MASONRY) : Blocks.IRON_BARS.defaultBlockState());
            else if (top == 1 && Math.floorMod(h >>> 5, 3) == 0) p.set(x, 2, z, Blocks.IRON_BARS.defaultBlockState());
        };
        for (int x = 0; x < b.w; x++) if (Math.abs(x - DOOR_X) > 1) cell.accept(x, 0);
        for (int z = 1; z < Z0; z++) {
            cell.accept(0, z);
            cell.accept(b.w - 1, z);
        }
        // The gate's pikes [CANON: the militia's spears carried sorcerers' heads]: the left still has its skull; the
        // right has snapped, its skull in the weeds.
        p.fill(DOOR_X - 2, 0, 1, DOOR_X - 2, 3, 1, Blocks.DARK_OAK_FENCE);
        p.set(DOOR_X - 2, 4, 1, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 1));
        p.fill(DOOR_X + 2, 0, 1, DOOR_X + 2, 1, 1, Blocks.DARK_OAK_FENCE);
        p.set(DOOR_X + 3, 0, 2, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 5));
        // The old name beside the gate, the paint half gone.
        p.sign(DOOR_X - 3, 1, -1, Blocks.DARK_OAK_WALL_SIGN, N, "自警団", "本部", "militia", "headquarters");
    }

    /** The cold drum fire, a dummy knocked over, weeds, a few mushrooms in the shade of the wall. */
    static void yard(B b) {
        Painter p = b.p;
        HoleKit.campfire(b, 4, 0, 4, false);
        p.set(5, 0, 4, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        // The dummy, toppled: its post a stump, its straw body on its side, the target head beside it.
        p.set(16, 0, 3, Blocks.DARK_OAK_FENCE);
        p.set(17, 0, 3, Blocks.HAY_BLOCK.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        p.set(18, 0, 3, Blocks.TARGET);
        for (int z = 1; z < Z0; z++)
            for (int x = 1; x < b.w - 1; x++) {
                if (Math.abs(x - DOOR_X) <= 1 || !p.get(x, 0, z).isAir()) continue;
                int k = (int) Math.floorMod(b.h(x, 0, z), 17);
                BlockState under = p.get(x, -1, z);
                if (k == 0 && (under.is(Blocks.COARSE_DIRT) || under.is(Blocks.PACKED_MUD))) p.set(x, 0, z, Blocks.DEAD_BUSH);
                else if (k == 1 && (x == 1 || x == b.w - 2)) p.set(x, 0, z, Blocks.BROWN_MUSHROOM);
                else if (k == 2) p.set(x, 0, z, Blocks.COBBLESTONE_SLAB.defaultBlockState());
            }
    }

    // ------------------------------------------------------------------------------------------------- the building

    static void shell(B b) {
        Painter p = b.p;
        for (int z = Z0; z <= Z1; z++)
            for (int x = X0; x <= X1; x++) {
                if (x != X0 && x != X1 && z != Z0 && z != Z1) continue;
                int top = wallTop(b, x, z);
                boolean corner = (x == X0 || x == X1) && (z == Z0 || z == Z1);
                for (int y = 0; y <= top; y++) {
                    BlockState s = y == 0 ? b.pal.plinth() : corner ? HoleKit.mod(ModBlocks.PATCHWORK_MASONRY) : burnt(b, x, y, z, top);
                    p.set(x, y, z, s);
                }
            }
        // The floor bands, where the wall still reaches them.
        for (int z = Z0; z <= Z1; z++)
            for (int x = X0; x <= X1; x++) {
                if (x != X0 && x != X1 && z != Z0 && z != Z1) continue;
                int top = wallTop(b, x, z);
                if (top >= SLAB1) p.set(x, SLAB1, z, b.pal.trim());
                if (top >= SLAB2) p.set(x, SLAB2, z, b.pal.trim());
            }
    }

    static void floors(B b) {
        Painter p = b.p;
        for (int z = Z0 + 1; z < Z1; z++)
            for (int x = X0 + 1; x < X1; x++) {
                long h = b.h(x, -1, z);
                p.set(x, -1, z, Math.floorMod(h, 5) == 0 ? HoleKit.mod(ModBlocks.SMOKE_STAINED_CONCRETE)
                        : Math.floorMod(h, 7) == 0 ? Blocks.GRAVEL.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState());
                // The first floor: gone in the fallen corner, burned through over the assembly room, open at the stair.
                boolean hole = collapsed(x, z) || x >= 15 && x <= 17 && z >= 9 && z <= 11 || x == STAIR_X && z >= 12 && z <= 15;
                if (!hole) p.set(x, SLAB1, z, Math.floorMod(h >>> 7, 6) == 0 ? Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()
                        .setValue(BlockStateProperties.AXIS, Direction.Axis.X) : Blocks.SPRUCE_PLANKS.defaultBlockState());
                // The second floor survives only at the front left, open where the ladder comes up.
                if (x <= 10 && z <= 13 && !(x == 2 && z == 13)) p.set(x, SLAB2, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
                // The roof over the front left corner.
                if (x <= 8 && z <= 11) p.set(x, ROOF, z, b.pal.trim());
            }
        // Charred joists jutting from the walls where the floors fell, and lying across the burned-out storey.
        for (int x : new int[]{12, 15, 18})
            if (wallTop(b, x, Z0) >= SLAB2) p.set(x, SLAB2, Z0 + 1, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        p.fill(13, UP1, 12, 17, UP1, 12, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
    }

    /** Window openings, glass long gone, blackened above; a few keep their bars. The doorway; the name board. */
    static void facade(B b) {
        Painter p = b.p;
        int[] storeys = {1, UP1, UP2};
        for (int s = 0; s < storeys.length; s++) {
            int y = storeys[s];
            for (int x : new int[]{3, 5, 9, 13, 17, 19}) opening(b, x, y, Z0, s == 0 && Math.abs(x - DOOR_X) <= 2);
            for (int z : new int[]{10, 13, 16, 19}) {
                opening(b, X0, y, z, false);
                opening(b, X1, y, z, false);
            }
            for (int x : new int[]{4, 9, 13, 18}) opening(b, x, y, Z1, false);
        }
        // The doorway, its doors gone; a chain where the lamp hung; the name board, one sign fallen.
        p.air(DOOR_X - 1, 0, Z0, DOOR_X + 1, 2, Z0);
        p.fill(DOOR_X - 1, 3, Z0, DOOR_X + 1, 3, Z0, Blocks.POLISHED_ANDESITE.defaultBlockState());
        p.set(DOOR_X, 2, Z0 - 1, Blocks.CHAIN);
        p.sign(DOOR_X - 2, 3, Z0 - 1, Blocks.DARK_OAK_WALL_SIGN, N, "自警団", "", "", "");
        // The militia's yellow banner by the door, scorched from below.
        p.banner(DOOR_X + 3, 2, Z0 - 1, Blocks.YELLOW_WALL_BANNER, N, "gradient_up", "black", "border", "black");
    }

    /** A window two high at (x, y..y+1) in a wall; nothing if the wall has fallen below it. */
    static void opening(B b, int x, int y, int z, boolean skip) {
        int top = wallTop(b, x, z);
        if (skip || top < y + 1) return;
        Painter p = b.p;
        long h = b.h(x, y, z);
        // Too little wall left above for a lintel: the window has broken out to the wall's top.
        if (top <= y + 2) {
            p.air(x, y, z, x, top, z);
            return;
        }
        boolean bars = Math.floorMod(h, 5) == 0;
        p.set(x, y, z, bars ? Blocks.IRON_BARS.defaultBlockState() : Blocks.AIR.defaultBlockState());
        p.set(x, y + 1, z, bars && Math.floorMod(h >>> 3, 2) == 0 ? Blocks.IRON_BARS.defaultBlockState() : Blocks.AIR.defaultBlockState());
        if (wallTop(b, x, z) >= y + 2) p.set(x, y + 2, z, HoleKit.mod(ModBlocks.SOOT_BLACKENED_BRICK));
    }

    /** A partition wall along x at z0..z1, ground storey, a doorway at {@code door}. */
    static void partitionX(B b, int x, int z0, int z1, int y0, int door) {
        for (int z = z0; z <= z1; z++)
            for (int y = y0; y < y0 + 3; y++) b.p.set(x, y, z, z == door && y < y0 + 2 ? Blocks.AIR.defaultBlockState() : burnt(b, x, y, z, y0 + 2));
    }

    static void partitionZ(B b, int z, int x0, int x1, int y0, int door) {
        for (int x = x0; x <= x1; x++)
            for (int y = y0; y < y0 + 3; y++) b.p.set(x, y, z, x == door && y < y0 + 2 ? Blocks.AIR.defaultBlockState() : burnt(b, x, y, z, y0 + 2));
    }

    // ------------------------------------------------------------------------------------------------- the ground floor

    /** The entrance hall: the founding board, the lectern the Charter was read from, empty now. */
    static void hall(B b) {
        Painter p = b.p;
        partitionX(b, WING_X, Z0 + 1, Z1 - 1, 0, -1);
        p.air(WING_X, 0, 11, WING_X, 1, 11);
        p.air(WING_X, 0, 18, WING_X, 1, 18);
        partitionX(b, HALL_X, Z0 + 1, WING_Z, 0, 11);
        p.set(DOOR_X, 0, 14, Blocks.LECTERN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, N));
        // The founding board: the militia's name and its numbers [CANON: numbers on the chest, no names].
        p.sign(HALL_X - 1, 2, 13, Blocks.DARK_OAK_WALL_SIGN, W, "自警団", "設立", "No.1 - No.41", "");
        p.sign(HALL_X - 1, 2, 12, Blocks.DARK_OAK_WALL_SIGN, W, "魔法使いを", "見たら通報", "report", "sorcerers");
        p.set(14, 2, 9, Blocks.COBWEB);
        p.set(9, 3, 9, Blocks.COBWEB);
    }

    /** The records room: burnt shelves, the filing cabinets, the desk and the records chest. */
    static void records(B b) {
        Painter p = b.p;
        partitionZ(b, WING_Z, X0 + 1, WING_X - 1, 0, -1);
        for (int z = 9; z <= 13; z++)
            for (int y = 0; y <= 2; y++) {
                int k = (int) Math.floorMod(b.h(2, y, z), 5);
                p.set(2, y, z, k == 0 ? Blocks.AIR.defaultBlockState() : k == 1 ? Blocks.COBWEB.defaultBlockState()
                        : k == 2 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.BOOKSHELF.defaultBlockState());
            }
        p.barrel(3, 0, 9, S, null);
        p.barrel(4, 0, 9, S, HoleKit.RUIN_FILING);
        p.barrel(5, 0, 9, S, null);
        p.barrel(4, 1, 9, S, null);
        p.set(4, 0, 11, Painter.slab(Blocks.DARK_OAK_SLAB, true));
        p.set(5, 0, 11, Painter.slab(Blocks.DARK_OAK_SLAB, true));
        p.set(4, 1, 11, Blocks.CANDLE.defaultBlockState());
        p.set(5, 0, 12, Painter.stair(Blocks.DARK_OAK_STAIRS, S, false));
        p.chest(6, 0, 13, W, HoleKit.RUIN_RECORDS);
        p.set(3, 0, 13, Blocks.LIGHT_GRAY_CARPET);
    }

    /** The armoury: spear racks with a few spears left, the whetstone, a cracked anvil, the armoury chest. */
    static void armoury(B b) {
        Painter p = b.p;
        for (int z = 15; z <= 19; z++) {
            p.set(2, 0, z, Blocks.DARK_OAK_FENCE);
            p.set(2, 1, z, Blocks.DARK_OAK_FENCE);
            if (z == 16 || z == 18) p.set(2, 2, z, Blocks.LIGHTNING_ROD);
        }
        p.set(4, 0, 20, Blocks.DAMAGED_ANVIL.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, E));
        p.set(3, 0, 20, Blocks.GRINDSTONE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, N)
                .setValue(BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        p.chest(6, 0, 20, W, HoleKit.RUIN_ARMOURY);
        p.set(5, 2, 15, Blocks.COBWEB);
    }

    /** The assembly room: benches overturned, the speaker's stand, the scorched banner on the wall. */
    static void assembly(B b) {
        Painter p = b.p;
        for (int z : new int[]{10, 12}) {
            for (int x = 16; x <= 19; x++) {
                int k = (int) Math.floorMod(b.h(x, 0, z), 4);
                if (k == 0) continue;
                p.set(x, 0, z, Painter.stair(Blocks.SPRUCE_STAIRS, k == 1 ? N : S, k == 1));
            }
        }
        p.set(18, 0, 14, Painter.slab(Blocks.DARK_OAK_SLAB, true));
        p.set(19, 0, 14, Blocks.DARK_OAK_FENCE);
        p.banner(X1 - 1, 2, 11, Blocks.YELLOW_WALL_BANNER, W, "gradient_up", "black", "stripe_bottom", "black");
        p.set(20, 3, 9, Blocks.COBWEB);
    }

    /** The cells at the back of the hall, behind bars; one door hangs open, a section of bars is broken out. */
    static void cells(B b) {
        Painter p = b.p;
        for (int x = 9; x <= 13; x++)
            for (int y = 0; y <= 2; y++) p.set(x, y, 17, x == 12 && y < 2 ? Blocks.AIR.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState());
        p.set(10, 0, 17, Blocks.IRON_DOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, S)
                .setValue(BlockStateProperties.OPEN, true).setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,
                        net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
        p.set(10, 1, 17, Blocks.IRON_DOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, S)
                .setValue(BlockStateProperties.OPEN, true).setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,
                        net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        for (int z = 18; z <= 20; z++) for (int y = 0; y <= 2; y++) p.set(11, y, z, burnt(b, 11, y, z, 2));
        p.fill(9, 2, 19, 9, 3, 19, Blocks.CHAIN);
        p.set(12, 0, 20, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 7));
        p.set(9, 0, 20, Painter.slab(Blocks.POLISHED_ANDESITE_SLAB, false));
    }

    /** The fallen corner: a mound of broken concrete, brick and charred beams, open to the sky. */
    static void collapse(B b) {
        Painter p = b.p;
        for (int z = 15; z <= Z1; z++)
            for (int x = 13; x <= X1; x++) {
                if (x == X1 || z == Z1) continue;
                long h = b.h(x, 7, z);
                int dist = Math.min(X1 - x, Z1 - z);
                int height = Math.max(0, 3 - dist / 2 + (int) Math.floorMod(h, 2) - (x <= 14 || z <= 16 ? 2 : 0));
                for (int y = 0; y < height; y++) {
                    int k = (int) Math.floorMod(b.h(x, y, z), 6);
                    p.set(x, y, z, k == 0 ? Blocks.GRAVEL.defaultBlockState() : k == 1 ? HoleKit.mod(ModBlocks.SOOT_BLACKENED_BRICK)
                            : k == 2 ? Blocks.COBBLESTONE.defaultBlockState() : k == 3 ? HoleKit.mod(ModBlocks.INDUSTRIAL_DEBRIS)
                            : HoleKit.mod(ModBlocks.SMOKE_STAINED_CONCRETE));
                }
                if (height > 0 && Math.floorMod(h >>> 5, 4) == 0) p.set(x, height, z, Painter.slab(Blocks.COBBLESTONE_SLAB, false));
            }
        p.fill(14, 1, 17, 18, 1, 17, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        p.set(16, 2, 19, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        // Rubble spilled out through the broken back wall.
        for (int x = 15; x <= 20; x += 2) if (Math.floorMod(b.h(x, 9, Z1 + 1), 2) == 0) p.set(x, 0, Z1 + 1, Blocks.GRAVEL);
    }

    /** The stair from the hall to the first floor, along the records-room wall. */
    static void stair(B b) {
        Painter p = b.p;
        for (int i = 0; i < SLAB1; i++) {
            p.set(STAIR_X, i, 12 + i, Painter.stair(Blocks.SPRUCE_STAIRS, S, false));
            p.air(STAIR_X, i + 1, 12 + i, STAIR_X, i + 3, 12 + i);
        }
        p.air(STAIR_X, UP1, 16, STAIR_X, UP1 + 1, 16);
    }

    // ------------------------------------------------------------------------------------------------- the first floor

    /** The captain's office over the records room: the desk, the chair, the office chest with the Last Log. */
    static void office(B b) {
        Painter p = b.p;
        partitionX(b, WING_X, Z0 + 1, WING_Z, UP1, 11);
        partitionZ(b, WING_Z, X0 + 1, WING_X - 1, UP1, -1);
        p.fill(3, UP1, 10, 5, UP1, 10, Painter.slab(Blocks.DARK_OAK_SLAB, true));
        p.set(4, UP1, 11, Painter.stair(Blocks.DARK_OAK_STAIRS, S, false));
        p.set(3, UP1 + 1, 10, Blocks.CANDLE.defaultBlockState());
        p.chest(6, UP1, 9, W, HoleKit.RUIN_OFFICE);
        p.banner(3, UP1 + 2, Z0 + 1, Blocks.YELLOW_WALL_BANNER, S, "gradient", "black");
        p.set(2, UP1 + 2, 9, Blocks.COBWEB);
        p.set(6, UP1 + 2, 13, Blocks.COBWEB);
        // The ladder to the lookout.
        p.fill(2, UP1, 13, 2, SLAB2, 13, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, E));
    }

    /**
     * The barracks: bunks burned to their frames, and the lockers of the men the Last Log names [AU], their numbers
     * still on them.
     */
    static void barracks(B b) {
        Painter p = b.p;
        BlockState steel = HoleKit.mod(ModBlocks.GALVANIZED_PLATING);
        int[] numbers = {3, 7, 12, 15, 21};
        for (int i = 0; i < numbers.length; i++) {
            int x = 9 + i;
            if (x >= 12) continue;
            for (int y = UP1; y <= UP1 + 2; y++) p.set(x, y, Z0 + 1, steel);
            for (int y = UP1; y <= UP1 + 1; y++) p.set(x, y, Z0 + 2, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, S, true, y > UP1));
            p.sign(x, UP1 + 2, Z0 + 2, Blocks.SPRUCE_WALL_SIGN, S, "No." + numbers[i], "", "", "");
        }
        // Two lockers stand alone in the burned-out half, their doors torn off.
        for (int i = 3; i < numbers.length; i++) {
            int x = 9 + i;
            for (int y = UP1; y <= UP1 + 1; y++) p.set(x, y, Z0 + 1, steel);
            p.sign(x, UP1 + 1, Z0 + 2, Blocks.SPRUCE_WALL_SIGN, S, "No." + numbers[i], "", "", "");
        }
        // Bunk frames: posts and bare boards, no bedding left.
        for (int[] bunk : new int[][]{{9, 13}, {11, 13}}) {
            int x = bunk[0], z = bunk[1];
            p.set(x, UP1, z, Blocks.DARK_OAK_FENCE);
            p.set(x, UP1, z + 2, Blocks.DARK_OAK_FENCE);
            p.set(x, UP1, z + 1, Painter.slab(Blocks.DARK_OAK_SLAB, false));
            p.set(x, UP1 + 1, z, Painter.slab(Blocks.DARK_OAK_SLAB, true));
        }
        p.set(10, UP1 + 2, 16, Blocks.COBWEB);
    }

    // ------------------------------------------------------------------------------------------------- the lookout

    /** The second floor's last corner: the searchlight thrown down, the alarm bell on the boards. */
    static void lookout(B b) {
        Painter p = b.p;
        p.set(7, UP2, 10, Blocks.REDSTONE_LAMP);
        p.set(8, UP2, 10, Painter.slab(Blocks.POLISHED_ANDESITE_SLAB, false));
        p.set(5, UP2, 12, Blocks.BELL.defaultBlockState().setValue(BlockStateProperties.BELL_ATTACHMENT, BellAttachType.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, E));
        p.set(9, UP2, 9, Blocks.COBWEB);
        p.fill(3, UP2, 9, 4, UP2, 9, Blocks.MUD_BRICK_SLAB);
    }
}
