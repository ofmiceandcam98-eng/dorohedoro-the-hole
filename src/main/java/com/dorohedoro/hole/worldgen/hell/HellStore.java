package com.dorohedoro.hole.worldgen.hell;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Store [CANON: a butchery near the gates of Hell, kept by Store, whom only Devils can see and who only ever shouts
 * "NANANANA"; it butchers Devils who fell from Chidaruma's grace and sells the parts]. Drawn from the manga panel the
 * owner supplied ({@code docs/hell/reference/store_manga_panel.webp}): a modest, ordinary-looking one-storey shop on a
 * tufted mound among the horns, under the rain of the dead and black smoke. Its ordinariness is the joke.
 * <ul>
 *   <li>Outside: pale boxy walls, big shop windows, double doors, a lower side wing, a flat roof with a parapet, and on
 *       the roof a sign box with a cross ("+") sign standing on it and a satellite dish. Dark lumps lie on the mound.
 *       </li>
 *   <li>Inside it is a butchery [RECON]: a counter, meat hung in rows, a chilled display, a back room of knives
 *       [CANON: knives grow on Store's back every ten thousand years], and a hidden cellar with the best stock.</li>
 * </ul>
 * Meat is shown with nether wart blocks and bone blocks.
 */
public final class HellStore {
    private HellStore() {}

    public static final int SIZE = 29;
    public static final ResourceKey<LootTable> STOCK = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "chests/hell_store"));

    private static final BlockState WALL = Blocks.CALCITE.defaultBlockState(); // pale, a little weathered; white terracotta reads salmon in Hell light
    private static final BlockState TRIM = Blocks.SMOOTH_STONE.defaultBlockState();
    private static final BlockState MEAT = Blocks.NETHER_WART_BLOCK.defaultBlockState();
    private static final int M = 2; // the mound's height under the shop floor

    public static void paint(Painter p) {
        int n = SIZE - 1;
        p.air(0, 1, 0, n, 24, n);
        mound(p, n);
        int x0 = 8, x1 = 22, z0 = 9, z1 = 18;
        shop(p, x0, x1, z0, z1);
        wing(p, x0 - 5, x0, z0 + 3, z1);
        roof(p, x0, x1, z0, z1);
        interior(p, x0, x1, z0, z1);
        cellar(p, x1 - 3, z1 - 3);
        lumpsAndSmoke(p);
    }

    /** A low grassy mound, highest under the shop, scattered with tufts. */
    private static void mound(Painter p, int n) {
        double cx = n / 2.0, cz = n / 2.0 + 1;
        for (int x = 0; x <= n; x++) for (int z = 0; z <= n; z++) {
            double d = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz)) / (n / 2.0);
            int h = d < 0.55 ? M : d < 0.8 ? 1 : 0;
            p.foundation(x, z, -1, Blocks.DIRT.defaultBlockState());
            p.fill(x, 0, z, x, h - 1, z, Blocks.DIRT);
            p.set(x, h, z, Blocks.GRASS_BLOCK);
            if (d < 1.0 && (x * 31 + z * 17) % 5 == 0) p.set(x, h + 1, z, Blocks.SHORT_GRASS);
        }
    }

    private static void shop(Painter p, int x0, int x1, int z0, int z1) {
        int f = M, top = M + 5;
        p.fill(x0, f, z0, x1, f, z1, TRIM);
        p.walls(x0, z0, x1, z1, f + 1, top, WALL);
        p.fill(x0, top, z0, x1, top, z1, WALL);
        // A plinth line of trim along the bottom, the way small shops are built.
        p.walls(x0, z0, x1, z1, f + 1, f + 1, TRIM);
        int mid = (x0 + x1) / 2;
        // Double doors under a lintel, and big shop windows either side.
        p.door(mid, f + 1, z0, Blocks.BIRCH_DOOR, Direction.NORTH, false);
        p.door(mid + 1, f + 1, z0, Blocks.BIRCH_DOOR, Direction.NORTH, true);
        p.fill(mid - 1, f + 4, z0, mid + 2, f + 4, z0, TRIM);
        for (int wx : new int[]{x0 + 2, mid + 3}) p.fill(wx, f + 2, z0, wx + 3, f + 3, z0, Blocks.GLASS_PANE);
        for (int z = z0 + 2; z <= z1 - 2; z += 4) p.fill(x1, f + 2, z, x1, f + 3, z + 1, Blocks.GLASS_PANE);
        p.sign(mid - 1, f + 3, z0 - 1, Blocks.BIRCH_WALL_SIGN, Direction.NORTH, "OPEN", "", "Devils only", "");
        p.sign(mid + 2, f + 3, z0 - 1, Blocks.BIRCH_WALL_SIGN, Direction.NORTH, "NANANANA", "NANANANA", "NANANANA", "");
    }

    /** The lower side wing, a storeroom with its own small window. */
    private static void wing(Painter p, int x0, int x1, int z0, int z1) {
        int f = M, top = M + 4;
        p.fill(x0, f, z0, x1, f, z1, TRIM);
        p.walls(x0, z0, x1, z1, f + 1, top, WALL);
        p.fill(x0, top, z0, x1, top, z1, TRIM);
        p.fill(x0 + 1, f + 2, z0, x0 + 2, f + 3, z0, Blocks.GLASS_PANE);
        p.air(x1, f + 1, z0 + 2, x1, f + 2, z0 + 2);
        p.barrel(x0 + 1, f + 1, z1 - 1, Direction.UP, STOCK);
        p.barrel(x0 + 2, f + 1, z1 - 1, Direction.UP, null);
        p.fill(x0 + 1, f + 1, z0 + 2, x0 + 1, f + 2, z0 + 2, Blocks.CHAIN);
    }

    /** The flat roof: a parapet, the sign box with its cross, and the satellite dish. */
    private static void roof(Painter p, int x0, int x1, int z0, int z1) {
        int r = M + 6;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            if (edge) p.set(x, r, z, Painter.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        int mid = (x0 + x1) / 2;
        // The sign box: a pale panel on a grey base band, capped, facing the approach (as drawn: light, not a black slab).
        p.fill(mid - 3, r, z0 + 2, mid + 4, r, z0 + 3, Blocks.LIGHT_GRAY_CONCRETE);
        p.fill(mid - 3, r + 1, z0 + 2, mid + 4, r + 2, z0 + 3, Blocks.WHITE_CONCRETE);
        for (int x = mid - 3; x <= mid + 4; x++) for (int z = z0 + 2; z <= z0 + 3; z++)
            p.set(x, r + 3, z, Painter.slab(Blocks.SMOOTH_STONE_SLAB, false));
        // The cross standing on the box: a small plus, about the box's height, on a short post.
        int cx = mid, base = r + 4;
        p.set(cx, r + 3, z0 + 2, Blocks.IRON_BARS);
        p.fill(cx, base, z0 + 2, cx, base + 2, z0 + 2, Blocks.WHITE_CONCRETE);
        p.set(cx - 1, base + 1, z0 + 2, Blocks.WHITE_CONCRETE);
        p.set(cx + 1, base + 1, z0 + 2, Blocks.WHITE_CONCRETE);
        // The satellite dish on its pole, by the roof's west edge.
        p.fill(x0 + 2, r, z0 + 4, x0 + 2, r + 1, z0 + 4, Blocks.IRON_BARS);
        p.set(x0 + 2, r + 2, z0 + 4, Blocks.WHITE_CONCRETE);
        p.set(x0 + 1, r + 2, z0 + 4, Painter.facing(Blocks.IRON_TRAPDOOR, Direction.WEST));
        p.set(x0 + 2, r + 3, z0 + 4, Painter.facing(Blocks.IRON_TRAPDOOR, Direction.NORTH));
        p.set(x0 + 2, r + 2, z0 + 3, Blocks.LIGHTNING_ROD);
    }

    /** Inside: the butchery behind the ordinary front. */
    private static void interior(Painter p, int x0, int x1, int z0, int z1) {
        int f = M + 1, mid = (x0 + x1) / 2;
        // The counter across the shop, a gap to pass, and the chilled display of meat on ice.
        for (int x = x0 + 2; x <= x1 - 2; x++) if (x != mid && x != mid + 1) p.set(x, f, z0 + 4, Painter.slab(Blocks.SMOOTH_STONE_SLAB, true));
        for (int x = x0 + 2; x <= x0 + 5; x++) {
            p.set(x, f, z0 + 2, Blocks.PACKED_ICE);
            p.set(x, f + 1, z0 + 2, (x % 2 == 0) ? MEAT : Painter.axis(Blocks.BONE_BLOCK, Direction.Axis.X));
        }
        // Meat hung in rows from the ceiling behind the counter.
        for (int x = x0 + 2; x <= x1 - 2; x += 2) {
            p.set(x, f + 3, z0 + 6, Blocks.CHAIN);
            p.set(x, f + 2, z0 + 6, (x / 2) % 2 == 0 ? MEAT : Painter.axis(Blocks.BONE_BLOCK, Direction.Axis.Y));
        }
        p.set(x1 - 2, f, z0 + 5, Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Y));
        p.set(x1 - 2, f + 1, z0 + 5, Blocks.IRON_TRAPDOOR);
        // The back room: knives racked on the wall, whetstones, the stock.
        p.fill(x0 + 1, f, z0 + 7, x1 - 1, f + 3, z0 + 7, WALL);
        p.air(mid, f, z0 + 7, mid, f + 1, z0 + 7);
        for (int x = x0 + 2; x <= x1 - 2; x += 2) p.set(x, f + 2, z1 - 1, Painter.facing(Blocks.IRON_TRAPDOOR, Direction.NORTH));
        p.set(x0 + 2, f, z1 - 1, Blocks.GRINDSTONE);
        p.set(x0 + 4, f, z1 - 1, Blocks.SMITHING_TABLE);
        p.chest(x0 + 6, f, z1 - 1, Direction.NORTH, STOCK);
        p.sign(x0 + 3, f + 1, z1 - 1, Blocks.BIRCH_WALL_SIGN, Direction.NORTH, "Knives grow", "back. Every", "ten thousand", "years.");
        p.lantern(mid, f + 3, z0 + 3, true);
        p.lantern(mid, f + 3, z1 - 2, true);
    }

    /** A hidden cellar under a trapdoor in the back room: the best of the stock. */
    private static void cellar(Painter p, int x, int z) {
        int f = M;
        BlockState stone = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        p.fill(x - 3, f - 7, z - 3, x + 2, f - 1, z + 2, stone);
        p.air(x - 2, f - 6, z - 2, x + 1, f - 3, z + 1);
        p.set(x, f, z, Painter.facing(Blocks.SPRUCE_TRAPDOOR, Direction.NORTH));
        for (int y = f - 1; y >= f - 6; y--) p.set(x, y, z, Painter.facing(Blocks.LADDER, Direction.NORTH));
        p.set(x, f - 1, z + 1, stone);
        p.chest(x - 2, f - 6, z - 2, Direction.SOUTH, STOCK);
        p.chest(x - 2, f - 6, z + 1, Direction.NORTH, STOCK);
        p.set(x + 1, f - 6, z - 2, MEAT);
        p.set(x + 1, f - 5, z - 2, Blocks.CANDLE);
    }

    /** Dark lumps on the mound, and two smouldering fires sending up black smoke. */
    private static void lumpsAndSmoke(Painter p) {
        for (int[] l : new int[][]{{4, 6}, {6, 22}, {24, 7}, {25, 20}, {14, 25}, {3, 15}, {20, 4}}) {
            // A low dark heap: a block with a slab beside it.
            p.set(l[0], 1, l[1], (l[0] + l[1]) % 3 == 0 ? Blocks.BLACK_TERRACOTTA.defaultBlockState() : Blocks.COAL_BLOCK.defaultBlockState());
            p.set(l[0] + 1, 1, l[1], Painter.slab(Blocks.BLACKSTONE_SLAB, false));
        }
        for (int[] s : new int[][]{{2, 2}, {26, 25}}) {
            p.set(s[0], 0, s[1], Blocks.HAY_BLOCK);
            p.set(s[0], 1, s[1], Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        }
    }
}
