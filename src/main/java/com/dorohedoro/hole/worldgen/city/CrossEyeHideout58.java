package com.dorohedoro.hole.worldgen.city;

import static com.dorohedoro.hole.worldgen.city.CityPlan.GROUND_Y;
import static com.dorohedoro.hole.worldgen.city.CityPlan.STREET_Y;

import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.world.CampMarkerBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * v58: the Cross-Eyes' headquarters, replacing the open camp on the same lots in new worlds. A half-ruined warehouse the
 * gang has taken over, in the Hole's own rusted sheet and patchwork masonry:
 * <ul>
 *   <li>a front yard behind a rusted fence and a gate, with the gang's red crosses either side and a second fire;</li>
 *   <li>a tall hall with red crosses painted on the facade, a three-wide doorway, barred windows and a roof that has
 *       fallen in over one corner (the rubble is still on the floor) and is open over the fire pit;</li>
 *   <li>inside: a fire pit with log seats, bedrolls along the wall, a loot store, and a tribute room in the corner
 *       where the gang does its business;</li>
 *   <li>a mezzanine with more bedrolls and stores, and a ladder up to a railed lookout on the roof under the gang's red
 *       banner;</li>
 *   <li>a hidden marker ({@code camp_marker} with {@code hq=true}) that brings six to eight members when a player comes
 *       near.</li>
 * </ul>
 * Placement is the camp's ({@link CrossEyeCamp56#eligible}): the same rare lots, which in v58 also avoid diagonal
 * boulevards.
 */
final class CrossEyeHideout58 {
    private CrossEyeHideout58() {}

    static void paint(Canvas c, Lot lot) {
        Rect r = lot.rect();
        int x0 = r.x0() + 1, x1 = r.x1() - 1, z0 = r.z0() + 1, z1 = r.z1() - 1;
        int cx = (x0 + x1) >> 1;
        c.fill(new Rect(x0, z0, x1, z1), STREET_Y, STREET_Y, Mix.of(Blocks.COARSE_DIRT, 5, Blocks.GRAVEL, 3, Blocks.PACKED_MUD, 2, Blocks.COBBLESTONE, 2));
        c.fill(new Rect(x0, z0, x1, z1), GROUND_Y, GROUND_Y + 12, Blocks.AIR);

        // Front yard: a rusted fence with a gate, the gang's crosses either side, a fire and some barrels.
        for (int x = x0; x <= x1; x++) {
            if (Math.abs(x - cx) <= 1) continue;
            c.fill(x, GROUND_Y, z1, x, GROUND_Y + 1, z1, Math.floorMod(x, 4) == 0
                    ? ModBlocks.PATCHWORK_MASONRY.get() : ModBlocks.RUSTED_INDUSTRIAL_SHEET.get());
        }
        for (int z = z1 - 3; z < z1; z++) {
            c.fill(x0, GROUND_Y, z, x0, GROUND_Y + 1, z, ModBlocks.RUSTED_INDUSTRIAL_SHEET.get());
            c.fill(x1, GROUND_Y, z, x1, GROUND_Y + 1, z, ModBlocks.RUSTED_INDUSTRIAL_SHEET.get());
        }
        for (int side : new int[]{-1, 1}) cross(c, cx + side * 3, GROUND_Y, z1);
        c.set(x1 - 2, GROUND_Y, z1 - 2, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        c.barrel(x0 + 1, GROUND_Y, z1 - 1, "cross_eyes_camp");
        c.set(x0 + 2, GROUND_Y, z1 - 1, Blocks.BARREL);

        // The warehouse.
        int bx0 = x0, bx1 = x1, bz0 = z0, bz1 = z1 - 4;
        int roof = GROUND_Y + 7, mezz = GROUND_Y + 3;
        int fireZ = bz1 - 3;
        for (int x = bx0; x <= bx1; x++) for (int z = bz0; z <= bz1; z++) {
            boolean edge = x == bx0 || x == bx1 || z == bz0 || z == bz1;
            if (!edge) continue;
            boolean post = (x == bx0 || x == bx1) && (z == bz0 || z == bz1) || Math.floorMod(x + z, 4) == 0;
            for (int y = GROUND_Y; y < roof; y++) {
                // Holes high in the walls where the sheeting has rusted through.
                if (!post && y >= GROUND_Y + 4 && Math.floorMod(c.hash(x, y, z), 11) == 0) continue;
                c.set(x, y, z, post ? ModBlocks.PATCHWORK_MASONRY.get() : ModBlocks.RUSTED_INDUSTRIAL_SHEET.get());
            }
        }
        // Facade: doorway, barred windows, two big painted crosses.
        c.fill(cx - 1, GROUND_Y, bz1, cx + 1, GROUND_Y + 2, bz1, Blocks.AIR);
        for (int x : new int[]{bx0 + 2, bx1 - 2}) {
            c.pane(x, GROUND_Y + 1, bz1, Direction.Axis.X, Blocks.IRON_BARS);
            c.pane(x, GROUND_Y + 1, bz0, Direction.Axis.X, Blocks.IRON_BARS);
        }
        for (int side : new int[]{-1, 1}) cross(c, cx + side * 4, GROUND_Y + 3, bz1);
        // Roof: rusted sheeting, fallen in over the south-west corner and open over the fire.
        for (int x = bx0; x <= bx1; x++) for (int z = bz0; z <= bz1; z++) {
            boolean collapsed = x <= bx0 + 3 && z >= bz1 - 3;
            boolean smokeHole = Math.abs(x - cx) <= 1 && Math.abs(z - fireZ) <= 1;
            if (collapsed || smokeHole) continue;
            c.set(x, roof, z, ModBlocks.RUSTED_INDUSTRIAL_SHEET.get());
        }
        for (int x = bx0 + 1; x <= bx0 + 3; x++) for (int z = bz1 - 3; z <= bz1 - 1; z++) {
            int h = Math.floorMod(c.hash(x, 0, z), 3);
            if (h > 0) c.fill(x, GROUND_Y, z, x, GROUND_Y + h - 1, z, Mix.of(Blocks.COBBLESTONE, 3, Blocks.GRAVEL, 2, ModBlocks.RUSTED_INDUSTRIAL_SHEET.get(), 1));
        }

        // Fire pit with log seats.
        c.set(cx, GROUND_Y, fireZ, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        BlockState logX = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState logZ = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        c.set(cx, GROUND_Y, fireZ - 2, logX);
        c.set(cx - 2, GROUND_Y, fireZ, logZ);
        c.set(cx + 2, GROUND_Y, fireZ, logZ);

        // Mezzanine along the north wall, its edge railed, with the loot store under it.
        BlockState plank = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        for (int x = bx0 + 1; x <= bx1 - 1; x++) {
            for (int z = bz0 + 1; z <= bz0 + 3; z++) c.set(x, mezz, z, plank);
            if (x != bx0 + 1) c.set(x, mezz + 1, bz0 + 4, Blocks.DARK_OAK_FENCE);
        }
        c.ladder(bx0 + 1, GROUND_Y, mezz + 1, bz0 + 4, Direction.EAST);
        c.barrel(bx0 + 2, GROUND_Y, bz0 + 1, "cross_eyes_camp");
        c.barrel(bx0 + 3, GROUND_Y, bz0 + 1, "cross_eyes_camp");
        c.chest(bx0 + 4, GROUND_Y, bz0 + 1, Direction.SOUTH, "cross_eyes_camp");
        BlockState hanging = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        c.set(bx0 + 3, mezz - 1, bz0 + 2, hanging);
        c.set(cx, mezz - 1, bz0 + 2, hanging);

        // Tribute room in the north-east corner, under the mezzanine: where the gang trades and counts what it is paid.
        int tx0 = bx1 - 5;
        c.fill(tx0, GROUND_Y, bz0 + 1, tx0, mezz - 1, bz0 + 4, ModBlocks.RUSTED_INDUSTRIAL_SHEET.get());
        c.fill(tx0, GROUND_Y, bz0 + 4, bx1 - 1, mezz - 1, bz0 + 4, ModBlocks.RUSTED_INDUSTRIAL_SHEET.get());
        c.fill(bx1 - 3, GROUND_Y, bz0 + 4, bx1 - 3, GROUND_Y + 1, bz0 + 4, Blocks.AIR);
        c.fill(new Rect(tx0 + 1, bz0 + 1, bx1 - 1, bz0 + 3), GROUND_Y, GROUND_Y, Blocks.RED_CARPET);
        c.set(bx1 - 3, GROUND_Y, bz0 + 2, Blocks.DARK_OAK_FENCE);
        c.set(bx1 - 3, GROUND_Y + 1, bz0 + 2, Blocks.DARK_OAK_PRESSURE_PLATE);
        c.chest(bx1 - 1, GROUND_Y, bz0 + 1, Direction.WEST, "cross_eyes_camp");
        c.barrel(tx0 + 1, GROUND_Y, bz0 + 1, "cross_eyes_camp");
        c.set(bx1 - 2, mezz - 1, bz0 + 2, hanging);

        // Bedrolls along the west wall below, and on the mezzanine above.
        for (int z = bz0 + 6; z <= bz1 - 5; z += 2) bedroll(c, bx0 + 1, GROUND_Y, z);
        for (int x = bx0 + 3; x <= tx0 - 1; x += 2) bedroll(c, x, mezz + 1, bz0 + 1);
        c.barrel(tx0 + 2, mezz + 1, bz0 + 1, "cross_eyes_camp");
        c.set(bx0 + 2, mezz + 1, bz0 + 3, Blocks.LANTERN);
        c.set(bx1 - 2, GROUND_Y, bz1 - 1, Blocks.LANTERN);

        // Ladder from the mezzanine to a railed lookout on the roof, under the gang's banner.
        c.ladder(bx1 - 1, mezz + 1, roof, bz0 + 1, Direction.WEST);
        for (int x = bx1 - 4; x <= bx1; x++) for (int z = bz0; z <= bz0 + 3; z++) {
            boolean rail = x == bx1 - 4 || x == bx1 || z == bz0 || z == bz0 + 3;
            if (rail) c.set(x, roof + 1, z, Blocks.DARK_OAK_FENCE);
        }
        c.set(bx1 - 2, roof + 1, bz0 + 2, Blocks.BARREL);
        c.set(bx1 - 3, roof + 1, bz0 + 1, Blocks.LANTERN);
        c.fill(bx1 - 4, roof + 2, bz0 + 3, bx1 - 4, roof + 4, bz0 + 3, Blocks.DARK_OAK_FENCE);
        c.set(bx1 - 4, roof + 5, bz0 + 3, Blocks.RED_BANNER.defaultBlockState().setValue(BannerBlock.ROTATION, 8));

        // The gang arrives when a player comes near: the marker sits under the hall floor, south of the fire.
        c.set(cx, STREET_Y - 1, fireZ + 2, ModBlocks.CAMP_MARKER.get().defaultBlockState().setValue(CampMarkerBlock.HQ, true));
    }

    /** The gang's mark: a red plus-shaped cross, three high, on a rusted-sheet panel, at a wall's outer face. */
    private static void cross(Canvas c, int px, int y, int z) {
        c.fill(px - 1, y, z, px + 1, y + 2, z, ModBlocks.RUSTED_INDUSTRIAL_SHEET.get());
        c.fill(px, y, z, px, y + 2, z, Blocks.RED_CONCRETE);
        c.set(px - 1, y + 1, z, Blocks.RED_CONCRETE);
        c.set(px + 1, y + 1, z, Blocks.RED_CONCRETE);
    }

    /** A two-block bedroll: red at the head, black at the foot. */
    private static void bedroll(Canvas c, int x, int y, int z) {
        c.set(x, y, z, Blocks.RED_CARPET);
        c.set(x + 1, y, z, Blocks.BLACK_CARPET);
    }
}
