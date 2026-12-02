package com.dorohedoro.hole.worldgen.hell;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A Devil Church [CANON: "a patched-up eclectic building with a mostly black colour-scheme and a steel wall at the
 * front, which features many inverted crosses"; Devil Exam trainees "carry the bats up and down Devil Churches and feed
 * them the fruit of the trees at its top", so Devil Churches are tall and plural]. Canon's best-known one stands in En's
 * mansion; Hell's are our reconstruction [RECON]:
 * <ul>
 *   <li>a nave patched from every black stone there is, behind a steel façade of inverted crosses;</li>
 *   <li>tall windows of red and black glass; pews facing a raised altar with a gold inverted cross [CANON: Chidaruma
 *       loves shiny things]; soul-lantern chandeliers and candles;</li>
 *   <li>a bell tower at the back, climbed by ladder, to a roof garden where a gnarled tree bears glowing fruit beside
 *       a bat roost.</li>
 * </ul>
 */
public final class HellChurch {
    private HellChurch() {}

    public static final int SIZE = 31;
    public static final ResourceKey<LootTable> OFFERINGS = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "chests/hell_church"));

    private static final BlockState[] PATCHES = {
            Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(),
            Blocks.DEEPSLATE_BRICKS.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(),
            Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.BLACKSTONE.defaultBlockState(),
            Blocks.MUD_BRICKS.defaultBlockState()};

    private static BlockState patch(int x, int y, int z) {
        // Patches in blocks of two or three, the way a building is mended piece by piece.
        int cell = Math.floorMod((x / 2) * 73 + (y / 3) * 31 + (z / 2) * 17, 23);
        return PATCHES[cell % PATCHES.length];
    }

    public static void paint(Painter p) {
        int n = SIZE - 1;
        p.air(0, 1, 0, n, 34, n);
        for (int x = 0; x <= n; x++) for (int z = 0; z <= n; z++) {
            p.set(x, 0, z, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
            p.foundation(x, z, -1, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        }
        int x0 = 6, x1 = 24, z0 = 6, z1 = 26;
        nave(p, x0, x1, z0, z1);
        facade(p, x0, x1, z0);
        interior(p, x0, x1, z0, z1);
        tower(p, 12, 26);
    }

    private static void nave(Painter p, int x0, int x1, int z0, int z1) {
        for (int y = 1; y <= 13; y++) {
            for (int x = x0; x <= x1; x++) {
                p.set(x, y, z0, patch(x, y, z0));
                p.set(x, y, z1, patch(x, y, z1));
            }
            for (int z = z0; z <= z1; z++) {
                p.set(x0, y, z, patch(x0, y, z));
                p.set(x1, y, z, patch(x1, y, z));
            }
        }
        // Buttresses down both sides, and tall windows of red and black glass between them.
        for (int z = z0 + 2; z < z1; z += 4) {
            for (int side : new int[]{x0 - 1, x1 + 1}) p.fill(side, 1, z, side, 10, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
            for (int wz = z + 1; wz <= z + 2 && wz < z1; wz++) {
                for (int y = 4; y <= 10; y++) {
                    BlockState glass = (y + wz) % 3 == 0 ? Blocks.BLACK_STAINED_GLASS_PANE.defaultBlockState()
                            : Blocks.RED_STAINED_GLASS_PANE.defaultBlockState();
                    p.set(x0, y, wz, glass);
                    p.set(x1, y, wz, glass);
                }
            }
        }
        p.fill(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, Blocks.POLISHED_DEEPSLATE);
        // A steep roof of blackstone stairs to a ridge, gable ends filled with patchwork.
        int mid = (x0 + x1) / 2;
        for (int k = 0; k <= mid - x0 + 1; k++) {
            int y = 14 + k, xa = x0 - 1 + k, xb = x1 + 1 - k;
            if (xa > xb) break;
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                p.set(xa, y, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.EAST, false));
                p.set(xb, y, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.WEST, false));
            }
            for (int x = xa + 1; x < xb; x++) {
                p.set(x, y, z0, patch(x, y, z0));
                p.set(x, y, z1, patch(x, y, z1));
            }
            if (xa == xb || xa + 1 == xb) {
                for (int z = z0 - 1; z <= z1 + 1; z++) p.set(xa, y + 1, z, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
            }
        }
    }

    /** The steel front wall, covered in inverted crosses, with the great door in the middle. */
    private static void facade(Painter p, int x0, int x1, int z0) {
        int mid = (x0 + x1) / 2;
        BlockState steel = ModBlocks.GALVANIZED_PLATING.get().defaultBlockState();
        p.fill(x0, 1, z0, x1, 16, z0, steel);
        for (int k = 0; k <= 6; k++) p.fill(x0 + k, 17 + k, z0, x1 - k, 17 + k, z0, steel);
        // Inverted crosses: a long upright with its short bar near the bottom.
        for (int[] c : new int[][]{{x0 + 2, 11}, {x0 + 5, 14}, {mid, 19}, {x1 - 5, 14}, {x1 - 2, 11}}) {
            int cx = c[0], top = c[1];
            p.fill(cx, top - 6, z0, cx, top, z0, Blocks.POLISHED_BLACKSTONE);
            p.set(cx - 1, top - 5, z0, Blocks.POLISHED_BLACKSTONE);
            p.set(cx + 1, top - 5, z0, Blocks.POLISHED_BLACKSTONE);
        }
        // The great door: three wide, four high, dark doors under a gold-trimmed lintel.
        p.air(mid - 1, 1, z0, mid + 1, 4, z0);
        p.door(mid - 1, 1, z0, Blocks.DARK_OAK_DOOR, Direction.NORTH, false);
        p.door(mid + 1, 1, z0, Blocks.DARK_OAK_DOOR, Direction.NORTH, true);
        p.fill(mid - 2, 5, z0, mid + 2, 5, z0, Blocks.GOLD_BLOCK);
        p.soulLantern(mid - 3, 3, z0 - 1, false);
        p.soulLantern(mid + 3, 3, z0 - 1, false);
        p.set(mid - 3, 2, z0 - 1, Blocks.POLISHED_BLACKSTONE_WALL);
        p.set(mid + 3, 2, z0 - 1, Blocks.POLISHED_BLACKSTONE_WALL);
        p.sign(mid, 7, z0 - 1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "DEVIL CHURCH", "All welcome.", "Some leave.", "");
    }

    private static void interior(Painter p, int x0, int x1, int z0, int z1) {
        int mid = (x0 + x1) / 2;
        // Pews either side of the aisle, facing the altar.
        for (int z = z0 + 3; z <= z1 - 7; z += 2) {
            for (int x = x0 + 2; x <= mid - 2; x++) p.set(x, 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
            for (int x = mid + 2; x <= x1 - 2; x++) p.set(x, 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
        }
        for (int z = z0 + 1; z <= z1 - 5; z++) for (int x = mid - 1; x <= mid + 1; x++) p.set(x, 1, z, Blocks.RED_CARPET);
        // The altar: a raised dais, the gold inverted cross behind it, candles, and the offerings chest.
        int az = z1 - 4;
        p.fill(x0 + 3, 1, az, x1 - 3, 1, z1 - 1, Blocks.POLISHED_BLACKSTONE_BRICKS);
        p.fill(mid - 2, 2, az + 1, mid + 2, 2, az + 1, Painter.slab(Blocks.POLISHED_BLACKSTONE_SLAB, true));
        p.fill(mid, 3, z1 - 1, mid, 10, z1 - 1, Blocks.GOLD_BLOCK);
        p.set(mid - 1, 5, z1 - 1, Blocks.GOLD_BLOCK);
        p.set(mid + 1, 5, z1 - 1, Blocks.GOLD_BLOCK);
        for (int x : new int[]{mid - 2, mid + 2}) p.set(x, 3, az + 1, Blocks.CANDLE);
        p.chest(mid, 2, z1 - 2, Direction.NORTH, OFFERINGS);
        // Chandeliers of chain and soul lanterns.
        for (int z = z0 + 4; z <= z1 - 6; z += 6) {
            p.fill(mid, 10, z, mid, 13, z, Blocks.CHAIN);
            p.soulLantern(mid, 9, z, true);
            p.soulLantern(mid - 1, 10, z, true);
            p.soulLantern(mid + 1, 10, z, true);
        }
        p.fill(x0 + 1, 14, z0 + 1, x1 - 1, 14, z1 - 1, Blocks.AIR);
    }

    /** The bell tower at the back: a ladder to the roof garden, its tree of glowing fruit, the bats' roost. */
    private static void tower(Painter p, int tx, int tz) {
        int top = 32;
        p.walls(tx, tz, tx + 6, tz + 4, 1, top, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        p.fill(tx + 1, 1, tz + 1, tx + 5, top - 1, tz + 3, Blocks.AIR);
        p.air(tx + 3, 1, tz, tx + 3, 3, tz);
        for (int y = 1; y < top; y++) p.set(tx + 1, y, tz + 2, Painter.facing(Blocks.LADDER, Direction.EAST));
        for (int y = 6; y < top; y += 6) {
            p.set(tx, y, tz + 2, Blocks.IRON_BARS);
            p.set(tx + 6, y, tz + 2, Blocks.IRON_BARS);
        }
        // The roof garden: soil, a gnarled dark tree with glowing fruit, a parapet, and the bats' roost.
        p.fill(tx, top, tz, tx + 6, top, tz + 4, Blocks.POLISHED_BLACKSTONE_BRICKS);
        p.fill(tx + 2, top + 1, tz + 1, tx + 5, top + 1, tz + 3, Blocks.ROOTED_DIRT);
        p.set(tx + 1, top, tz + 2, Painter.facing(Blocks.LADDER, Direction.EAST));
        for (int x = tx; x <= tx + 6; x++) for (int z = tz; z <= tz + 4; z++) {
            boolean edge = x == tx || x == tx + 6 || z == tz || z == tz + 4;
            if (edge && (x + z) % 2 == 0) p.set(x, top + 1, z, Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
        }
        int trx = tx + 4, trz = tz + 2;
        BlockState leaves = Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        p.fill(trx, top + 2, trz, trx, top + 5, trz, Blocks.DARK_OAK_LOG);
        p.set(trx - 1, top + 4, trz, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.X));
        for (int dx = -2; dx <= 2; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = 5; dy <= 6; dy++) {
            if (Math.abs(dx) == 2 && Math.abs(dz) == 1) continue;
            p.set(trx + dx, top + dy, trz + dz, leaves);
        }
        for (int[] f : new int[][]{{-2, 4, 0}, {1, 4, 1}, {2, 5, -1}, {0, 7, 0}}) p.set(trx + f[0], top + f[1], trz + f[2], Blocks.SHROOMLIGHT);
        // The roost: chains and cobwebs under a beam, where the giant bats hang.
        p.fill(tx + 1, top + 3, tz + 1, tx + 1, top + 4, tz + 1, Blocks.CHAIN);
        p.set(tx + 1, top + 5, tz + 1, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Z));
        p.set(tx + 1, top + 2, tz + 3, Blocks.COBWEB);
        p.sign(tx + 3, 2, tz - 1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "BAT ROOST", "Feed them the", "fruit. Do not", "get eaten.");
    }
}
