package com.dorohedoro.hole.worldgen.hell;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Store [CANON: a butchery near the gates of Hell, kept by Store, a creature neither Devil nor sorcerer whom only
 * Devils can see and who only ever shouts "NANANANA". It butchers Devils who have fallen from Chidaruma's grace and
 * sells the parts to Devils, who feed them to Devil Exam candidates]. The building is our reconstruction [RECON]:
 * <ul>
 *   <li>a tall, black, patched shopfront under a steep tiled roof, with a sign that says what it sells, display windows
 *       hung with meat, and a curtain of chains in the doorway;</li>
 *   <li>the shop floor: a long counter, chopping blocks, rows of meat hung from the ceiling, and drains in the floor;</li>
 *   <li>the cold room: packed ice and frost, more meat on chains;</li>
 *   <li>the knife workshop: whetstones, anvils, and blades racked on the wall [CANON: knives grow on Store's back once
 *       every ten thousand years; the Kitchen Knife is the only thing that can kill a Devil];</li>
 *   <li>a hidden cellar under a trapdoor in the workshop, where the best of the stock is kept.</li>
 * </ul>
 * Meat is shown with nether wart blocks (flesh) and bone blocks; no gore beyond that.
 */
public final class HellStore {
    private HellStore() {}

    public static final int SIZE = 29;
    public static final ResourceKey<LootTable> STOCK = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "chests/hell_store"));

    private static final BlockState BRICK = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState WOOD = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState POST = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
    private static final BlockState FLOOR = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
    private static final BlockState MEAT = Blocks.NETHER_WART_BLOCK.defaultBlockState();

    public static void paint(Painter p) {
        int n = SIZE - 1;
        p.air(0, 1, 0, n, 26, n);
        for (int x = 0; x <= n; x++) for (int z = 0; z <= n; z++) {
            p.set(x, 0, z, (x + z * 3) % 7 == 0 ? Blocks.BLACKSTONE.defaultBlockState() : FLOOR);
            p.foundation(x, z, -1, BRICK);
        }
        int x0 = 3, x1 = 25, z0 = 4, z1 = 20;
        shell(p, x0, x1, z0, z1);
        front(p, x0, x1, z0);
        shopFloor(p, x0, x1, z0);
        coldRoom(p, x0 + 1, 12, 12, z1 - 1);
        workshop(p, 14, x1 - 1, 12, z1 - 1);
        cellar(p, 19, 15);
        hookRack(p, 6, 1);
        hookRack(p, 20, 1);
    }

    private static void shell(Painter p, int x0, int x1, int z0, int z1) {
        p.walls(x0, z0, x1, z1, 1, 3, BRICK);
        p.walls(x0, z0, x1, z1, 4, 9, WOOD);
        for (int x = x0; x <= x1; x += 4) {
            p.fill(x, 1, z0, x, 9, z0, POST);
            p.fill(x, 1, z1, x, 9, z1, POST);
        }
        for (int z = z0; z <= z1; z += 4) {
            p.fill(x0, 1, z, x0, 9, z, POST);
            p.fill(x1, 1, z, x1, 9, z, POST);
        }
        // Patched boards where the walls were mended.
        for (int[] s : new int[][]{{x0 + 2, 6, z1}, {x0 + 9, 7, z1}, {x1, 5, z0 + 6}, {x0, 7, z0 + 10}})
            p.set(s[0], s[1], s[2], Blocks.SPRUCE_PLANKS);
        p.fill(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, FLOOR);
        p.fill(x0 + 1, 10, z0 + 1, x1 - 1, 10, z1 - 1, WOOD);
        // A steep roof of deepslate tiles, rising from both long sides to a ridge.
        for (int k = 0; k <= 8; k++) {
            int za = z0 - 1 + k, zb = z1 + 1 - k, y = 10 + k;
            if (za > zb) break;
            for (int x = x0 - 1; x <= x1 + 1; x++) {
                p.set(x, y, za, Painter.stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.SOUTH, false));
                p.set(x, y, zb, Painter.stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.NORTH, false));
                if (za + 1 < zb) p.fill(x, y, za + 1, x, y, zb - 1, Blocks.AIR);
            }
            if (za + 1 <= zb - 1) {
                p.fill(x0 - 1, y, za + 1, x0 - 1, y, zb - 1, WOOD);
                p.fill(x1 + 1, y, za + 1, x1 + 1, y, zb - 1, WOOD);
            }
        }
        // A chimney for the smokehouse, smoking.
        p.fill(x1 - 3, 11, z1 - 3, x1 - 3, 19, z1 - 3, BRICK);
        p.set(x1 - 3, 20, z1 - 3, Blocks.CAMPFIRE);
    }

    private static void front(Painter p, int x0, int x1, int z0) {
        int mid = (x0 + x1) / 2;
        // The doorway, three wide, hung with a curtain of chains.
        p.air(mid - 1, 1, z0, mid + 1, 4, z0);
        for (int x = mid - 1; x <= mid + 1; x++) p.fill(x, 3, z0, x, 4, z0, Blocks.CHAIN);
        // Display windows either side, with meat hanging in them.
        for (int wx : new int[]{mid - 7, mid + 4}) {
            p.fill(wx, 2, z0, wx + 3, 4, z0, Blocks.GLASS_PANE);
            p.set(wx + 1, 4, z0 + 1, Blocks.CHAIN);
            p.set(wx + 1, 3, z0 + 1, MEAT);
            p.set(wx + 2, 4, z0 + 1, Blocks.CHAIN);
            p.set(wx + 2, 3, z0 + 1, Painter.axis(Blocks.BONE_BLOCK, Direction.Axis.Y));
        }
        // The sign over the door, and the shop's one word.
        p.sign(mid, 6, z0 - 1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "THE STORE", "Devil parts", "fresh daily", "");
        p.sign(mid - 3, 2, z0 - 1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "NANANANA", "NANANANA", "NANANANA", "");
        p.sign(mid + 3, 2, z0 - 1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "Devils only.", "Everyone else", "sees a", "shadow.");
        p.lantern(mid - 2, 5, z0 - 1, false);
        p.lantern(mid + 2, 5, z0 - 1, false);
        p.set(mid - 2, 4, z0 - 1, POST);
        p.set(mid + 2, 4, z0 - 1, POST);
    }

    private static void shopFloor(Painter p, int x0, int x1, int z0) {
        // The counter, chopping blocks behind it, meat in rows overhead, drains in the floor.
        for (int x = x0 + 3; x <= x1 - 3; x++) p.set(x, 1, z0 + 4, Painter.slab(Blocks.SMOOTH_STONE_SLAB, true));
        p.air((x0 + x1) / 2, 1, z0 + 4, (x0 + x1) / 2, 1, z0 + 4);
        for (int x : new int[]{x0 + 5, x0 + 11, x1 - 5}) {
            p.set(x, 1, z0 + 5, Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Y));
            p.set(x, 2, z0 + 5, Blocks.IRON_TRAPDOOR);
        }
        for (int x = x0 + 2; x <= x1 - 2; x += 3) {
            for (int z : new int[]{z0 + 1, z0 + 3}) {
                p.fill(x, 8, z, x, 9, z, Blocks.CHAIN);
                p.set(x, 7, z, (x + z) % 2 == 0 ? MEAT : Painter.axis(Blocks.BONE_BLOCK, Direction.Axis.Y));
            }
        }
        for (int x : new int[]{x0 + 4, (x0 + x1) / 2, x1 - 4}) {
            p.set(x, 0, z0 + 2, Painter.facing(Blocks.IRON_TRAPDOOR, Direction.NORTH));
            p.set(x + 1, 0, z0 + 2, Blocks.NETHER_WART_BLOCK);
        }
        p.lantern(x0 + 6, 9, z0 + 4, true);
        p.lantern(x1 - 6, 9, z0 + 4, true);
        p.barrel(x0 + 1, 1, z0 + 5, Direction.UP, STOCK);
        p.barrel(x1 - 1, 1, z0 + 5, Direction.UP, null);
        // A partition between the shop and the back rooms, with doorways.
        p.fill(x0 + 1, 1, 11, x1 - 1, 9, 11, WOOD);
        p.air(8, 1, 11, 8, 2, 11);
        p.air(19, 1, 11, 19, 2, 11);
        p.fill(13, 1, 12, 13, 9, 19, WOOD);
    }

    private static void coldRoom(Painter p, int x0, int x1, int z0, int z1) {
        p.fill(x0, 0, z0, x1, 0, z1, Blocks.PACKED_ICE);
        for (int z = z0; z <= z1; z++) {
            p.set(x0, 1, z, Blocks.PACKED_ICE);
            p.set(x0, 2, z, Blocks.PACKED_ICE);
        }
        for (int x = x0 + 1; x <= x1 - 1; x += 2) {
            for (int z = z0 + 1; z <= z1 - 1; z += 3) {
                p.fill(x, 7, z, x, 9, z, Blocks.CHAIN);
                p.set(x, 6, z, MEAT);
                p.set(x, 5, z, MEAT);
            }
        }
        p.chest(x1, 1, z1, Direction.WEST, STOCK);
        p.set(x0 + 1, 1, z1, Blocks.POWDER_SNOW_CAULDRON);
        p.lantern(x0 + 3, 9, z0 + 3, true);
    }

    private static void workshop(Painter p, int x0, int x1, int z0, int z1) {
        p.set(x0 + 1, 1, z0 + 1, Blocks.GRINDSTONE);
        p.set(x0 + 3, 1, z0 + 1, Blocks.GRINDSTONE);
        p.set(x0 + 5, 1, z0 + 1, Blocks.SMITHING_TABLE);
        p.set(x0 + 7, 1, z0 + 1, Blocks.ANVIL);
        p.set(x1, 1, z0 + 3, Blocks.BLAST_FURNACE);
        // Blades racked along the back wall: steel plates on hooks.
        for (int x = x0 + 1; x <= x1 - 1; x += 2) {
            p.set(x, 4, z1, Painter.facing(Blocks.IRON_TRAPDOOR, Direction.NORTH));
            p.set(x, 3, z1, Painter.facing(Blocks.IRON_TRAPDOOR, Direction.NORTH));
        }
        p.sign(x0 + 5, 3, z1 - 1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "Knives grow", "back. Every", "ten thousand", "years.");
        p.lantern(x0 + 5, 9, z0 + 4, true);
    }

    /** A hidden cellar under a trapdoor in the workshop floor: the best of the stock. */
    private static void cellar(Painter p, int x, int z) {
        p.set(x, 0, z, Painter.facing(Blocks.SPRUCE_TRAPDOOR, Direction.NORTH));
        for (int y = -1; y >= -6; y--) p.set(x, y, z + 1, Painter.facing(Blocks.LADDER, Direction.NORTH));
        p.fill(x - 3, -7, z - 2, x + 3, -7, z + 4, BRICK);
        p.fill(x - 3, -6, z - 2, x + 3, -2, z + 4, BRICK);
        p.air(x - 2, -6, z - 1, x + 2, -3, z + 3);
        p.air(x, -6, z + 1, x, -1, z + 1);
        for (int y = -1; y >= -6; y--) p.set(x, y, z + 2, BRICK);
        for (int y = -1; y >= -6; y--) p.set(x, y, z + 1, Painter.facing(Blocks.LADDER, Direction.NORTH));
        p.chest(x - 2, -6, z - 1, Direction.SOUTH, STOCK);
        p.chest(x + 2, -6, z - 1, Direction.SOUTH, STOCK);
        p.set(x - 2, -6, z + 3, Painter.axis(Blocks.BONE_BLOCK, Direction.Axis.X));
        p.set(x + 2, -6, z + 3, Blocks.CANDLE);
        p.set(x, -6, z - 1, Blocks.CANDLE);
    }

    /** A gallows-like rail of meat hooks outside, chains and carcasses hanging from it. */
    private static void hookRack(Painter p, int x, int z) {
        p.fill(x, 1, z, x, 5, z, POST);
        p.fill(x + 3, 1, z, x + 3, 5, z, POST);
        p.fill(x, 6, z, x + 3, 6, z, Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X));
        p.set(x + 1, 5, z, Blocks.CHAIN);
        p.set(x + 1, 4, z, MEAT);
        p.set(x + 2, 5, z, Blocks.CHAIN);
        p.set(x + 2, 4, z, Painter.axis(Blocks.BONE_BLOCK, Direction.Axis.Y));
    }
}
