package com.dorohedoro.hole.worldgen.city;

import static com.dorohedoro.hole.worldgen.city.CityPlan.GROUND_Y;
import static com.dorohedoro.hole.worldgen.city.CityPlan.STREET_Y;

import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.world.CampMarkerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * v57: a Hole Militia post on a vacant or rubble lot, where the rebuilt militia keeps a garrison. An original layout in
 * the Hole's own materials, the same way every time, scaled to the lot:
 * <ul>
 *   <li>a three-high wall of patchwork masonry posts and galvanised plating, topped with iron bars and lit by lanterns,
 *       with a three-wide gate in the middle of the south side (where every lot meets its street), under two yellow
 *       banners: the militia's colour;</li>
 *   <li>a barracks against the north-west wall: four bunks, a footlocker and a hanging lantern;</li>
 *   <li>a quartermaster's stall against the north-east wall: a counter under a slab roof, with supply barrels and work
 *       tables behind it;</li>
 *   <li>a watchtower by the gate with a ladder, a railed platform and a lantern;</li>
 *   <li>a flagpole and two straw training dummies in the yard;</li>
 *   <li>a hidden marker under the yard (a {@code camp_marker} with {@code militia=true}) that brings the garrison, led by
 *       a captain, the first time a player comes near.</li>
 * </ul>
 * One in {@value #RARITY} qualifying lots, in the districts where people live and work, at least {@value #MIN_SPAWN_DISTANCE}
 * blocks from the players' starting point. Never on a lot that is already a Cross-Eye camp.
 */
public final class MilitiaPost57 {
    private static final int RARITY = 10;
    private static final int MIN_SPAWN_DISTANCE = 96;
    private static final int MIN_SIZE = 17;
    private static final long SALT = 0x3111714L;

    private MilitiaPost57() {}

    static boolean eligible(Canvas c, CityPlan plan, Lot lot) {
        return c.hasMilitiaPosts57() && eligible(plan, lot);
    }

    /** Whether a lot is a militia post, given a v57 or later world. Pure plan math. */
    static boolean eligible(CityPlan plan, Lot lot) {
        if (lot.type() != LotType.VACANT && lot.type() != LotType.RUBBLE) return false;
        if (plan.settings.worldDetailVersion() >= 56 && CrossEyeCamp56.eligible(plan, lot)) return false;
        Rect r = lot.rect();
        if (r.width() < MIN_SIZE + 2 || r.depth() < MIN_SIZE + 4) return false;
        // Vacant lots are often the ones a diagonal boulevard runs through, and the boulevard is paved after the lots.
        if (plan.settings.worldDetailVersion() >= 14 && DiagonalBoulevards14.intersects(plan.seed, r)) return false;
        District d = lot.district();
        if (d != District.RESIDENTIAL && d != District.MARKET && d != District.INDUSTRIAL && d != District.WATERFRONT
                && d != District.OUTSKIRTS) return false;
        if (CityHash.range(CityHash.of(lot.hash(), SALT), RARITY) != 0) return false;
        BlockPos spawn = plan.spawnPoint();
        long dx = r.centerX() - spawn.getX(), dz = r.centerZ() - spawn.getZ();
        return dx * dx + dz * dz >= (long) MIN_SPAWN_DISTANCE * MIN_SPAWN_DISTANCE;
    }

    /** The yard centre of the nearest post within a square radius, or null. For tests; walks every chunk's lots. */
    public static BlockPos findNearest(CityPlan plan, int x, int z, int radius) {
        Rect lot = findNearestLot(plan, x, z, radius);
        return lot == null ? null : yardCentre(lot);
    }

    /** The nearest post's lot within a square radius, or null. */
    public static Rect findNearestLot(CityPlan plan, int x, int z, int radius) {
        if (plan.settings.worldDetailVersion() < 57) return null;
        Rect best = null;
        long bestD = Long.MAX_VALUE;
        java.util.Set<Rect> seen = new java.util.HashSet<>();
        for (int cx = (x - radius) >> 4; cx <= (x + radius) >> 4; cx++) for (int cz = (z - radius) >> 4; cz <= (z + radius) >> 4; cz++) {
            for (Lot lot : plan.lotsIn(new net.minecraft.world.level.ChunkPos(cx, cz))) {
                if (!seen.add(lot.rect()) || !eligible(plan, lot)) continue;
                long dx = lot.rect().centerX() - x, dz = lot.rect().centerZ() - z, d = dx * dx + dz * dz;
                if (d < bestD) {
                    bestD = d;
                    best = lot.rect();
                }
            }
        }
        return best;
    }

    /** Where the garrison stands: the open middle of the yard, at foot level. */
    public static BlockPos yardCentre(Rect r) {
        int x0 = r.x0() + 1, x1 = r.x1() - 1, z0 = r.z0() + 1, z1 = r.z1() - 1;
        return new BlockPos((x0 + x1) >> 1, GROUND_Y, ((z0 + z1) >> 1) + 3);
    }

    static void paint(Canvas c, Lot lot) {
        Rect r = lot.rect();
        int x0 = r.x0() + 1, x1 = r.x1() - 1, z0 = r.z0() + 1, z1 = r.z1() - 1;
        int cx = (x0 + x1) >> 1;
        BlockPos yard = yardCentre(r);

        // A swept yard of gravel and old paving, cleared of anything the lot painter would have grown.
        c.fill(new Rect(x0, z0, x1, z1), STREET_Y, STREET_Y,
                Mix.of(Blocks.GRAVEL, 5, Blocks.COBBLESTONE, 3, Blocks.STONE_BRICKS, 2, Blocks.PACKED_MUD, 2));
        c.fill(new Rect(x0, z0, x1, z1), GROUND_Y, GROUND_Y + 18, Blocks.AIR);

        // The wall: masonry posts every fourth block with a lantern on top, plating between, iron bars along the top.
        for (int x = x0; x <= x1; x++) {
            wall(c, x, z0, x - x0, x == x0 || x == x1);
            if (Math.abs(x - cx) > 1) wall(c, x, z1, x - x0, x == x0 || x == x1);
        }
        for (int z = z0 + 1; z < z1; z++) {
            wall(c, x0, z, z - z0, false);
            wall(c, x1, z, z - z0, false);
        }
        // Gateposts, a block taller, with the militia's yellow banners facing the street.
        for (int side : new int[]{-2, 2}) {
            c.fill(cx + side, GROUND_Y, z1, cx + side, GROUND_Y + 3, z1, ModBlocks.PATCHWORK_MASONRY.get());
            c.set(cx + side, GROUND_Y + 4, z1, Blocks.LANTERN);
            c.set(cx + side, GROUND_Y + 2, z1 + 1, Blocks.YELLOW_WALL_BANNER.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.WallBannerBlock.FACING, Direction.SOUTH));
        }
        c.sign(cx + 3, GROUND_Y + 1, z1 + 1, Direction.SOUTH, Blocks.SPRUCE_WALL_SIGN,
                "HOLE MILITIA", "Headquarters", "Volunteers", "welcome");

        headquarters(c, cx, z0 + 1);
        tower(c, x0 + 1, z1 - 4);
        tower(c, x1 - 3, z1 - 4);

        // Sandbag barricades either side of the gate, and two straw dummies to practise on.
        BlockState sandbag = Blocks.MUD_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int dx = 3; dx <= 4; dx++) {
            c.set(cx - dx, GROUND_Y, z1 - 2, Blocks.MUD_BRICKS);
            c.set(cx + dx, GROUND_Y, z1 - 2, Blocks.MUD_BRICKS);
            c.set(cx - dx, GROUND_Y + 1, z1 - 2, sandbag);
            c.set(cx + dx, GROUND_Y + 1, z1 - 2, sandbag);
        }
        dummy(c, x0 + 2, z0 + 11);
        dummy(c, x0 + 4, z0 + 11);

        // The garrison arrives when a player comes near: the marker sits under the yard, two blocks below their feet.
        c.set(yard.getX(), STREET_Y - 1, yard.getZ(), ModBlocks.CAMP_MARKER.get().defaultBlockState().setValue(CampMarkerBlock.MILITIA, true));
    }

    /**
     * The headquarters: fifteen by nine, three floors and a roof, against the north wall. Ground floor: a hall with the
     * quartermaster's counter, an armoury to the west and a mess to the east. First floor: barracks. Second floor: the
     * command room and the captain's quarters. Roof: parapet, flagpole and a radio mast.
     */
    private static void headquarters(Canvas c, int cx, int hz0) {
        int hx0 = cx - 7, hx1 = cx + 7, hz1 = hz0 + 8;
        int f1 = GROUND_Y + 4, f2 = GROUND_Y + 8, roof = GROUND_Y + 12;
        Rect shell = new Rect(hx0, hz0, hx1, hz1);
        Rect inside = new Rect(hx0 + 1, hz0 + 1, hx1 - 1, hz1 - 1);
        c.walls(shell, GROUND_Y, roof - 1, Mix.of(Blocks.STONE_BRICKS, 6, Blocks.CRACKED_STONE_BRICKS, 2, Blocks.MOSSY_STONE_BRICKS, 1));
        // Masonry pilasters at the corners and either side of the middle bay, front and back, full height.
        for (int x : new int[]{hx0, cx - 3, cx + 3, hx1}) {
            c.fill(x, GROUND_Y, hz0, x, roof, hz0, ModBlocks.PATCHWORK_MASONRY.get());
            c.fill(x, GROUND_Y, hz1, x, roof, hz1, ModBlocks.PATCHWORK_MASONRY.get());
        }
        // Floors, string courses and roof.
        c.fill(inside, STREET_Y, STREET_Y, Blocks.POLISHED_ANDESITE);
        c.fill(inside, f1, f1, Blocks.SPRUCE_PLANKS);
        c.fill(inside, f2, f2, Blocks.SPRUCE_PLANKS);
        c.fill(shell, roof, roof, Blocks.STONE_BRICKS);
        for (int x = hx0 + 1; x < hx1; x++) {
            if (x == cx - 3 || x == cx + 3) continue;
            c.set(x, f1, hz1, Blocks.SMOOTH_STONE);
            c.set(x, f2, hz1, Blocks.SMOOTH_STONE);
        }
        // Parapet with crenels.
        for (int x = hx0; x <= hx1; x++) for (int z = hz0; z <= hz1; z++) {
            boolean edge = x == hx0 || x == hx1 || z == hz0 || z == hz1;
            if (edge && Math.floorMod(x + z, 2) == 0) c.set(x, roof + 1, z, Blocks.STONE_BRICKS);
        }
        // Windows: barred on the ground floor, glass above; front and back.
        for (int x : new int[]{cx - 5, cx + 5}) {
            for (int y = GROUND_Y + 1; y <= GROUND_Y + 2; y++) c.pane(x, y, hz1, Direction.Axis.X, Blocks.IRON_BARS);
        }
        for (int base : new int[]{f1 + 1, f2 + 1}) {
            for (int x : new int[]{cx - 5, cx - 1, cx + 1, cx + 5}) {
                for (int y = base; y <= base + 1; y++) {
                    c.pane(x, y, hz1, Direction.Axis.X, Blocks.GLASS_PANE);
                    c.pane(x, y, hz0, Direction.Axis.X, Blocks.GLASS_PANE);
                }
            }
        }
        // Entrance: door, a slab canopy on posts, hanging lanterns, the sign, and banners on the upper floors.
        c.door(cx, GROUND_Y, hz1, Direction.SOUTH, Blocks.SPRUCE_DOOR);
        BlockState slab = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int x = cx - 2; x <= cx + 2; x++) c.set(x, GROUND_Y + 3, hz1 + 1, slab);
        c.fill(cx - 2, GROUND_Y, hz1 + 1, cx - 2, GROUND_Y + 2, hz1 + 1, Blocks.SPRUCE_FENCE);
        c.fill(cx + 2, GROUND_Y, hz1 + 1, cx + 2, GROUND_Y + 2, hz1 + 1, Blocks.SPRUCE_FENCE);
        BlockState hanging = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        c.set(cx - 1, GROUND_Y + 2, hz1 + 1, hanging);
        c.set(cx + 1, GROUND_Y + 2, hz1 + 1, hanging);
        c.sign(cx, GROUND_Y + 2, hz1 + 1, Direction.SOUTH, Blocks.SPRUCE_WALL_SIGN, "HOLE MILITIA", "HEADQUARTERS");
        for (int x : new int[]{cx - 4, cx + 4}) for (int y : new int[]{f1 + 2, f2 + 2}) {
            c.set(x, y, hz1 + 1, Blocks.YELLOW_WALL_BANNER.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.WallBannerBlock.FACING, Direction.SOUTH));
        }

        // Ground floor: partitions with doorways at the front, the hall between them.
        for (int x : new int[]{cx - 3, cx + 3}) {
            c.fill(x, GROUND_Y, hz0 + 1, x, f1 - 1, hz1 - 1, Blocks.STONE_BRICKS);
            c.fill(x, GROUND_Y, hz1 - 1, x, GROUND_Y + 1, hz1 - 1, Blocks.AIR);
        }
        // Hall: the quartermaster's counter, supplies behind it, and the stair up (east side).
        BlockState counter = Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (int x = cx - 2; x <= cx; x++) c.set(x, GROUND_Y, hz0 + 3, counter);
        c.barrel(cx - 2, GROUND_Y, hz0 + 1, "militia_post");
        c.barrel(cx - 1, GROUND_Y, hz0 + 1, "militia_post");
        c.set(cx, GROUND_Y, hz0 + 1, Blocks.FLETCHING_TABLE);
        c.set(cx, GROUND_Y + 3, hz0 + 5, hanging);
        for (int k = 0; k <= 4; k++) {
            int z = hz0 + 6 - k;
            c.stair(cx + 2, GROUND_Y + k, z, Direction.NORTH, Blocks.STONE_BRICK_STAIRS);
            if (k >= 1 && k <= 3) c.set(cx + 2, f1, z, Blocks.AIR);
        }
        // Armoury (west).
        c.chest(cx - 6, GROUND_Y, hz0 + 1, Direction.SOUTH, "militia_post");
        c.barrel(cx - 5, GROUND_Y, hz0 + 1, "militia_post");
        c.set(cx - 4, GROUND_Y, hz0 + 1, Blocks.SMITHING_TABLE);
        c.set(cx - 6, GROUND_Y, hz0 + 4, Blocks.GRINDSTONE);
        c.set(cx - 6, GROUND_Y, hz0 + 6, Blocks.ANVIL);
        c.set(cx - 5, GROUND_Y + 3, hz0 + 4, hanging);
        // Mess (east): tables and stores.
        for (int z : new int[]{hz0 + 3, hz0 + 5}) {
            c.set(cx + 5, GROUND_Y, z, Blocks.SPRUCE_FENCE);
            c.set(cx + 5, GROUND_Y + 1, z, Blocks.SPRUCE_PRESSURE_PLATE);
        }
        c.set(cx + 6, GROUND_Y, hz0 + 1, Blocks.SMOKER);
        c.barrel(cx + 5, GROUND_Y, hz0 + 1, "militia_post");
        c.set(cx + 5, GROUND_Y + 3, hz0 + 4, hanging);

        // First floor: barracks, six bunks and two lockers; the stair to the second floor on the west side of the hall.
        for (int x : new int[]{cx - 6, cx - 4, cx - 1, cx + 1, cx + 4, cx + 6}) {
            c.bed(x, f1 + 1, hz0 + 2, Direction.NORTH, Math.floorMod(x, 2) == 0 ? Blocks.YELLOW_BED : Blocks.BROWN_BED);
        }
        c.barrel(cx - 6, f1 + 1, hz0 + 6, "militia_post");
        c.barrel(cx + 6, f1 + 1, hz0 + 6, "militia_post");
        c.set(cx - 4, f2 - 1, hz0 + 4, hanging);
        c.set(cx + 4, f2 - 1, hz0 + 4, hanging);
        for (int k = 0; k <= 3; k++) {
            int z = hz0 + 5 - k;
            c.stair(cx - 2, f1 + 1 + k, z, Direction.NORTH, Blocks.STONE_BRICK_STAIRS);
            if (k <= 2) c.set(cx - 2, f2, z, Blocks.AIR);
        }

        // Second floor: command room in the middle, the captain's quarters to the west.
        c.set(cx, f2 + 1, hz0 + 1, Blocks.LECTERN);
        c.set(cx + 4, f2 + 1, hz0 + 1, Blocks.CARTOGRAPHY_TABLE);
        BlockState table = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (int x = cx - 1; x <= cx + 1; x++) c.set(x, f2 + 1, hz0 + 4, table);
        for (int x : new int[]{cx - 1, cx + 1}) {
            c.set(x, f2 + 2, hz0 + 1, Blocks.YELLOW_WALL_BANNER.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.WallBannerBlock.FACING, Direction.SOUTH));
        }
        c.bed(cx - 6, f2 + 1, hz0 + 2, Direction.NORTH, Blocks.RED_BED);
        c.chest(cx - 5, f2 + 1, hz0 + 1, Direction.SOUTH, "militia_post");
        c.set(cx - 4, f2 + 1, hz0 + 1, Blocks.BOOKSHELF);
        c.set(cx - 4, roof - 1, hz0 + 4, hanging);
        c.set(cx + 4, roof - 1, hz0 + 4, hanging);

        // Roof: flagpole and a radio mast.
        c.fill(cx, roof + 1, hz0 + 1, cx, roof + 4, hz0 + 1, Blocks.SPRUCE_FENCE);
        c.set(cx, roof + 5, hz0 + 1, Blocks.YELLOW_BANNER.defaultBlockState().setValue(BannerBlock.ROTATION, 8));
        c.fill(hx1 - 1, roof + 1, hz0 + 1, hx1 - 1, roof + 4, hz0 + 1, Blocks.IRON_BARS);
        c.set(hx1 - 1, roof + 5, hz0 + 1, Blocks.LIGHTNING_ROD);
        c.set(hx0 + 1, roof + 1, hz0 + 1, Blocks.LANTERN);
        c.set(hx1 - 1, roof + 1, hz1 - 1, Blocks.LANTERN);
    }

    private static void wall(Canvas c, int x, int z, int along, boolean corner) {
        boolean post = corner || Math.floorMod(along, 4) == 0;
        BlockState block = post ? ModBlocks.PATCHWORK_MASONRY.get().defaultBlockState() : ModBlocks.GALVANIZED_PLATING.get().defaultBlockState();
        c.fill(x, GROUND_Y, z, x, GROUND_Y + 2, z, block);
        c.set(x, GROUND_Y + 3, z, post ? Blocks.LANTERN.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState());
    }

    /** Nine by six, stone brick on a masonry plinth, flat slab roof; door and windows face the yard. */
    private static void barracks(Canvas c, int bx0, int bz0) {
        int bx1 = bx0 + 8, bz1 = bz0 + 5;
        Rect shell = new Rect(bx0, bz0, bx1, bz1);
        c.walls(shell, GROUND_Y, GROUND_Y + 3, Mix.of(Blocks.STONE_BRICKS, 6, Blocks.CRACKED_STONE_BRICKS, 2, ModBlocks.PATCHWORK_MASONRY.get(), 2));
        c.fill(shell, GROUND_Y + 4, GROUND_Y + 4, Blocks.STONE_BRICK_SLAB);
        c.fill(new Rect(bx0 + 1, bz0 + 1, bx1 - 1, bz1 - 1), STREET_Y, STREET_Y, Blocks.SPRUCE_PLANKS);
        c.door(bx0 + 4, GROUND_Y, bz1, Direction.SOUTH, Blocks.SPRUCE_DOOR);
        c.paneRun(bx0 + 1, GROUND_Y + 1, bz1, bx0 + 2, GROUND_Y + 2, bz1, Blocks.GLASS_PANE);
        c.paneRun(bx0 + 6, GROUND_Y + 1, bz1, bx0 + 7, GROUND_Y + 2, bz1, Blocks.GLASS_PANE);
        // Four bunks along the back wall, heads to the wall, with a footlocker between the middle two.
        c.bed(bx0 + 1, GROUND_Y, bz0 + 2, Direction.NORTH, Blocks.BROWN_BED);
        c.bed(bx0 + 3, GROUND_Y, bz0 + 2, Direction.NORTH, Blocks.YELLOW_BED);
        c.bed(bx0 + 5, GROUND_Y, bz0 + 2, Direction.NORTH, Blocks.BROWN_BED);
        c.bed(bx0 + 7, GROUND_Y, bz0 + 2, Direction.NORTH, Blocks.YELLOW_BED);
        c.chest(bx0 + 4, GROUND_Y, bz0 + 1, Direction.SOUTH, "militia_post");
        c.set(bx0 + 1, GROUND_Y, bz1 - 1, Blocks.CRAFTING_TABLE);
        c.set(bx0 + 4, GROUND_Y + 3, bz0 + 3, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** The quartermaster's counter under a slab roof, supplies and work tables behind it. */
    private static void stall(Canvas c, int sx0, int sz0, int sx1) {
        BlockState counter = Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        BlockState roof = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int x = sx0; x <= sx1; x++) for (int z = sz0; z <= sz0 + 3; z++) c.set(x, GROUND_Y + 3, z, roof);
        c.fill(sx0, GROUND_Y, sz0 + 3, sx0, GROUND_Y + 2, sz0 + 3, Blocks.SPRUCE_FENCE);
        for (int x = sx0 + 1; x <= sx1 - 1; x++) c.set(x, GROUND_Y, sz0 + 3, counter);
        c.barrel(sx0 + 1, GROUND_Y, sz0, "militia_post");
        c.barrel(sx0 + 2, GROUND_Y, sz0, "militia_post");
        c.set(sx0 + 3, GROUND_Y, sz0, Blocks.FLETCHING_TABLE);
        c.set(sx0 + 4, GROUND_Y, sz0, Blocks.SMITHING_TABLE);
        c.set(sx0 + 2, GROUND_Y + 2, sz0 + 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Three by three of logs rising six blocks, a ladder up the middle, and a railed platform with a lantern. */
    private static void tower(Canvas c, int tx, int tz) {
        int top = GROUND_Y + 6;
        for (int dx = 0; dx <= 2; dx += 2) for (int dz = 0; dz <= 2; dz += 2) {
            c.fill(tx + dx, GROUND_Y, tz + dz, tx + dx, top - 1, tz + dz, Blocks.STRIPPED_SPRUCE_LOG);
        }
        // The back of the ladder shaft, on the gate side.
        c.fill(tx + 1, GROUND_Y, tz + 2, tx + 1, top - 1, tz + 2, Blocks.SPRUCE_PLANKS);
        c.ladder(tx + 1, GROUND_Y, top, tz + 1, Direction.NORTH);
        for (int x = tx - 1; x <= tx + 3; x++) for (int z = tz - 1; z <= tz + 3; z++) {
            if (x == tx + 1 && z == tz + 1) continue;
            c.set(x, top, z, Blocks.SPRUCE_PLANKS);
            boolean edge = x == tx - 1 || x == tx + 3 || z == tz - 1 || z == tz + 3;
            if (edge) c.set(x, top + 1, z, Blocks.SPRUCE_FENCE);
        }
        c.set(tx - 1, top + 2, tz - 1, Blocks.LANTERN);
        c.set(tx + 3, top + 2, tz + 3, Blocks.LANTERN);
    }

    /** A fence post with a hay-bale body and a carved pumpkin head, facing the barracks. */
    private static void dummy(Canvas c, int x, int z) {
        c.set(x, GROUND_Y, z, Blocks.SPRUCE_FENCE);
        c.set(x, GROUND_Y + 1, z, Blocks.HAY_BLOCK);
        c.set(x, GROUND_Y + 2, z, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.NORTH));
    }
}
