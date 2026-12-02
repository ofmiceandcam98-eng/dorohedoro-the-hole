package com.dorohedoro.hole.worldgen.hell;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Devil Church [CANON: one of the buildings in En's mansion in the Sorcerers' World; "a patched-up eclectic building
 * with a mostly black colour-scheme and a steel wall at the front, which features many inverted crosses"]. Drawn from the
 * wiki's image ({@code docs/hell/reference/devil_church_manga_panel.jpg}). It generates in the Sorcerers' World only.
 * Three mismatched buildings patched together on rubble:
 * <ul>
 *   <li>left, a two-storey half-timbered house: black walls framed in pale timber, a railed balcony, a steep gable
 *       roof with a small cross;</li>
 *   <li>centre, a tall narrow tower with a timbered lantern cabin and a scaled cone roof topped by a cross;</li>
 *   <li>right, a taller dark block with paired arched windows, a steep roof, pinnacles and a ringed-cross finial;</li>
 *   <li>in front of it, the steel wall: riveted plates, a tall pointed-arch double door, an inverted cross, X-board
 *       patches.</li>
 * </ul>
 * Inside [RECON]: the nave with pews and an altar (a gold inverted cross; Chidaruma loves shiny things), the house as
 * living quarters, and the tower climbed by ladder to the lantern cabin, where the bats roost.
 */
public final class HellChurch {
    private HellChurch() {}

    public static final int SIZE = 31;
    public static final ResourceKey<LootTable> OFFERINGS = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "chests/hell_church"));
    /** The vestry chest beside the basement's Hell Door: candles, offerings and bones. */
    public static final ResourceKey<LootTable> VESTRY = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "chests/hell_church_vestry"));

    private static final BlockState BLACK = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState DARK = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState TIMBER = Blocks.STRIPPED_BIRCH_LOG.defaultBlockState();
    private static final BlockState ROOF = Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState();

    public static void paint(Painter p) {
        int n = SIZE - 1;
        p.air(0, 1, 0, n, 44, n);
        for (int x = 0; x <= n; x++) for (int z = 0; z <= n; z++) {
            p.set(x, 0, z, (x * 5 + z * 3) % 7 == 0 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.GRAVEL.defaultBlockState());
            p.foundation(x, z, -1, Blocks.STONE.defaultBlockState());
        }
        // Seen from the front (looking south), low x is on the right: the block and its steel wall on the right, the
        // tower in the middle, the timbered house on the left, as in the panel.
        block(p, 3, 14, 11, 23);
        basement(p, 3, 14, 11, 23);
        steelWall(p, 2, 14, 9);
        tower(p, 15, 19, 10);
        house(p, 20, 28, 9, 21);
        rubble(p);
        enFamilyDoor(p, 18, 24, 24, 29);
    }

    /**
     * The En Family Door, the Sorcerers' Door to the Hole [CANON: En's family keeps its own door to the Hole at the
     * mansion, kept under guard by his men, who book its use]. Here it stands behind the church [RECON: where in the
     * grounds it stands, its porch, the guard's post and the board are not shown]. A dark timber frame with a slab
     * porch, a lantern post, the guard's stool and two signs. It is a real Sorcerers' Door: walk through it and you
     * come out of a matching door in the Hole.
     */
    private static void enFamilyDoor(Painter p, int x0, int x1, int z0, int z1) {
        int dx = (x0 + x1) / 2, dz = (z0 + z1) / 2;
        p.air(x0, 1, z0, x1, 6, z1);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++)
            p.set(x, 0, z, (x + z) % 3 == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
        // The frame: dark oak posts either side, a beam over the door, a slab porch roof over both faces.
        p.fill(dx - 1, 1, dz, dx - 1, 3, dz, Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Y));
        p.fill(dx + 1, 1, dz, dx + 1, 3, dz, Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Y));
        p.set(dx, 3, dz, Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X));
        p.fill(dx - 2, 4, dz - 1, dx + 2, 4, dz + 1, Painter.slab(Blocks.DARK_OAK_SLAB, false));
        p.set(dx - 2, 4, dz, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.X));
        p.set(dx + 2, 4, dz, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.X));
        p.set(dx, 4, dz, Blocks.RED_MUSHROOM_BLOCK);
        p.door(dx, 1, dz, com.dorohedoro.hole.portal.RealmDoors.SORCERERS_DOOR.get(), Direction.NORTH, false);
        // The signs on the posts, facing the church.
        p.sign(dx - 1, 2, dz - 1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "EN FAMILY", "DOOR", "To the Hole.", "Family only.");
        p.sign(dx + 1, 2, dz - 1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "Use of the door", "is booked.", "Ask the man", "on duty.");
        // The guard's post: a stool, a lantern on a fence, a barrel.
        p.set(x1, 1, z0 + 1, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
        p.set(x1, 1, z0, Blocks.BARREL);
        p.set(x0, 1, z0 + 1, Blocks.DARK_OAK_FENCE);
        p.lantern(x0, 2, z0 + 1, false);
        p.set(x0, 1, z1 - 1, Blocks.POTTED_RED_MUSHROOM);
    }

    /** The half-timbered house: x0..x1 by z0..z1, two storeys, gable to the front, a balcony on the upper floor. */
    private static void house(Painter p, int x0, int x1, int z0, int z1) {
        for (int y = 1; y <= 9; y++) {
            for (int x = x0; x <= x1; x++) for (int z : new int[]{z0, z1}) p.set(x, y, z, timbered(x - x0, y, x1 - x0));
            for (int z = z0; z <= z1; z++) for (int x : new int[]{x0, x1}) p.set(x, y, z, timbered(z - z0, y, z1 - z0));
        }
        p.fill(x0 + 1, 5, z0 + 1, x1 - 1, 5, z1 - 1, Blocks.DARK_OAK_PLANKS);
        p.fill(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, Blocks.DARK_OAK_PLANKS);
        // Windows on both floors, the door, the balcony across the upper front.
        for (int x : new int[]{x0 + 2, x1 - 2}) {
            p.fill(x, 2, z0, x, 3, z0, Blocks.GLASS_PANE);
            p.fill(x, 7, z0, x, 8, z0, Blocks.GLASS_PANE);
        }
        p.door((x0 + x1) / 2, 1, z0, Blocks.DARK_OAK_DOOR, Direction.NORTH, false);
        p.door((x0 + x1) / 2, 6, z0, Blocks.DARK_OAK_DOOR, Direction.NORTH, false);
        for (int x = x0; x <= x1; x++) {
            p.set(x, 5, z0 - 1, Painter.slab(Blocks.DARK_OAK_SLAB, true));
            p.set(x, 6, z0 - 2, Blocks.DARK_OAK_FENCE);
        }
        for (int x = x0; x <= x1; x++) p.set(x, 5, z0 - 2, Painter.slab(Blocks.DARK_OAK_SLAB, true));
        // The steep gable roof, ridge running back from the front, the gable end timbered, a small cross on the apex.
        int mid = (x0 + x1) / 2;
        for (int k = 0; k <= mid - x0 + 1; k++) {
            int y = 10 + k, xa = x0 - 1 + k, xb = x1 + 1 - k;
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                p.set(xa, y, z, Painter.stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.EAST, false));
                if (xb > xa) p.set(xb, y, z, Painter.stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.WEST, false));
            }
            for (int x = xa + 1; x < xb; x++) {
                p.set(x, y, z0, (x + y) % 3 == 0 ? TIMBER : BLACK);
                p.set(x, y, z1, BLACK);
            }
        }
        p.fill(mid, 16, z0, mid, 18, z0, Blocks.DARK_OAK_FENCE);
        p.set(mid - 1, 17, z0, Blocks.DARK_OAK_FENCE);
        p.set(mid + 1, 17, z0, Blocks.DARK_OAK_FENCE);
        // Living quarters inside: beds upstairs, a table and stove below.
        p.bed(x0 + 2, 6, z1 - 2, Direction.SOUTH, Blocks.BLACK_BED);
        p.bed(x1 - 2, 6, z1 - 2, Direction.SOUTH, Blocks.BLACK_BED);
        p.set(mid, 1, z1 - 2, Blocks.FURNACE);
        p.set(x0 + 2, 1, z0 + 3, Blocks.DARK_OAK_FENCE);
        p.set(x0 + 2, 2, z0 + 3, Blocks.DARK_OAK_PRESSURE_PLATE);
        p.lantern(mid, 4, z0 + 5, true);
        for (int y = 1; y <= 5; y++) p.set(x1 - 1, y, z0 + 5, Painter.facing(Blocks.LADDER, Direction.WEST));
    }

    /** Pale timber framing on black: posts at the corners and every few blocks, a rail at each floor, a brace. */
    private static BlockState timbered(int u, int y, int len) {
        if (u == 0 || u == len || u % 4 == 0 || y == 5 || y == 9 || y == 1) return TIMBER;
        if ((u % 4 == 1 && (y == 2 || y == 6)) || (u % 4 == 3 && (y == 4 || y == 8))) return TIMBER;
        return BLACK;
    }

    /** The tall narrow tower: five square, a timbered lantern cabin near the top, a scaled cone roof and a cross. */
    private static void tower(Painter p, int x0, int x1, int z0) {
        int z1 = z0 + 4, cabin = 22, top = 27;
        p.walls(x0, z0, x1, z1, 1, cabin - 1, DARK);
        p.fill(x0 + 1, 1, z0 + 1, x1 - 1, top + 3, z1 - 1, Blocks.AIR);
        for (int y = 6; y < cabin; y += 5) p.set((x0 + x1) / 2, y, z0, Blocks.GLASS_PANE);
        // X-board patches on its lower walls.
        xBoards(p, x0, 2, z0 - 1, true);
        // The lantern cabin: timber posts and X braces with open bays.
        for (int y = cabin; y <= top - 1; y++) {
            for (int x = x0; x <= x1; x++) for (int z : new int[]{z0, z1}) {
                boolean post = x == x0 || x == x1;
                boolean brace = (y - cabin) == Math.abs(x - (x0 + x1) / 2) - 0;
                p.set(x, y, z, post || y == cabin || brace ? TIMBER : Blocks.AIR.defaultBlockState());
            }
            for (int z = z0; z <= z1; z++) for (int x : new int[]{x0, x1}) p.set(x, y, z, z == z0 || z == z1 || y == cabin ? TIMBER : Blocks.AIR.defaultBlockState());
        }
        p.fill(x0, cabin - 1, z0, x1, cabin - 1, z1, Blocks.DARK_OAK_PLANKS);
        // The scaled cone roof: shrinking rings of tile stairs to a point, then the cross.
        for (int k = 0; k <= 2; k++) {
            int y = top + k;
            for (int x = x0 - 1 + k; x <= x1 + 1 - k; x++) for (int z = z0 - 1 + k; z <= z1 + 1 - k; z++) {
                boolean edge = x == x0 - 1 + k || x == x1 + 1 - k || z == z0 - 1 + k || z == z1 + 1 - k;
                if (edge) p.set(x, y, z, Blocks.DEEPSLATE_TILES);
            }
        }
        int cx = (x0 + x1) / 2, cz = z0 + 2;
        p.set(cx, top + 3, cz, Blocks.DEEPSLATE_TILES);
        p.fill(cx, top + 4, cz, cx, top + 6, cz, Blocks.IRON_BARS);
        p.set(cx - 1, top + 5, cz, Blocks.IRON_BARS);
        p.set(cx + 1, top + 5, cz, Blocks.IRON_BARS);
        // The bats' roost in the cabin, reached by ladder up the tower.
        for (int y = 1; y < cabin; y++) p.set(x0 + 1, y, z1 - 1, Painter.facing(Blocks.LADDER, Direction.NORTH));
        p.set(x0 + 1, cabin - 1, z1 - 1, Painter.facing(Blocks.LADDER, Direction.NORTH));
        p.set(cx, cabin + 3, cz, Blocks.CHAIN);
        p.set(x1 - 1, cabin, z0 + 1, Blocks.COBWEB);
        p.air(x0 + 2, 1, z1, x0 + 2, 2, z1);
    }

    /** The tall dark block: paired arched windows, a steep roof with pinnacles, the ringed cross on top; the nave inside. */
    private static void block(Painter p, int x0, int x1, int z0, int z1) {
        int eave = 20;
        p.walls(x0, z0, x1, z1, 1, eave, DARK);
        p.fill(x0 + 1, 1, z0 + 1, x1 - 1, eave, z1 - 1, Blocks.AIR);
        p.fill(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, Blocks.POLISHED_DEEPSLATE);
        for (int y = 9; y <= 17; y += 4) for (int x : new int[]{x0 + 3, x0 + 4, x1 - 4, x1 - 3}) {
            p.fill(x, y, z0, x, y + 1, z0, Blocks.GLASS_PANE);
            p.set(x, y + 2, z0, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, x % 2 == 0 ? Direction.EAST : Direction.WEST, true));
        }
        for (int z = z0 + 3; z < z1; z += 4) for (int x : new int[]{x0, x1}) p.fill(x, 9, z, x, 14, z, Blocks.GLASS_PANE);
        // Steep roof (ridge along z), pinnacles at the front corners, the ringed cross on the ridge's front.
        int mid = (x0 + x1) / 2;
        for (int k = 0; k <= mid - x0 + 1; k++) {
            int y = eave + 1 + k, xa = x0 - 1 + k, xb = x1 + 1 - k;
            if (xa > xb) break;
            for (int z = z0; z <= z1 + 1; z++) {
                p.set(xa, y, z, Painter.stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.EAST, false));
                if (xb > xa) p.set(xb, y, z, Painter.stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.WEST, false));
            }
            for (int x = xa + 1; x < xb; x++) {
                p.set(x, y, z0, DARK);
                p.set(x, y, z1, DARK);
            }
        }
        for (int x : new int[]{x0, x1}) {
            p.fill(x, eave + 1, z0, x, eave + 4, z0, Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
            p.set(x, eave + 5, z0, Blocks.LIGHTNING_ROD);
        }
        int ry = eave + 2 + (mid - x0);
        p.fill(mid, ry, z0, mid, ry + 4, z0, Blocks.IRON_BARS);
        p.set(mid - 1, ry + 3, z0, Blocks.IRON_BARS);
        p.set(mid + 1, ry + 3, z0, Blocks.IRON_BARS);
        // The nave: pews, the altar with its gold inverted cross, candles, chandeliers, the offerings.
        for (int z = z0 + 3; z <= z1 - 5; z += 2) {
            for (int x = x0 + 2; x <= mid - 2; x++) p.set(x, 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
            for (int x = mid + 2; x <= x1 - 2; x++) p.set(x, 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
        }
        for (int z = z0 + 1; z <= z1 - 4; z++) for (int x = mid - 1; x <= mid + 1; x++) p.set(x, 1, z, Blocks.RED_CARPET);
        p.fill(x0 + 3, 1, z1 - 3, x1 - 3, 1, z1 - 1, DARK);
        p.fill(mid, 2, z1 - 1, mid, 9, z1 - 1, Blocks.GOLD_BLOCK);
        p.set(mid - 1, 4, z1 - 1, Blocks.GOLD_BLOCK);
        p.set(mid + 1, 4, z1 - 1, Blocks.GOLD_BLOCK);
        p.set(mid - 2, 2, z1 - 2, Blocks.CANDLE);
        p.set(mid + 2, 2, z1 - 2, Blocks.CANDLE);
        p.chest(mid, 2, z1 - 2, Direction.NORTH, OFFERINGS);
        for (int z = z0 + 4; z <= z1 - 4; z += 5) {
            p.fill(mid, 14, z, mid, eave, z, Blocks.CHAIN);
            p.soulLantern(mid, 13, z, true);
        }
    }

    /** The steel wall in front of the block: riveted plates, the pointed-arch door, an inverted cross, X-boards. */
    private static void steelWall(Painter p, int x0, int x1, int z) {
        BlockState plate = ModBlocks.GALVANIZED_PLATING.get().defaultBlockState();
        for (int y = 1; y <= 13; y++) for (int x = x0; x <= x1; x++) {
            p.set(x, y, z, y % 4 == 0 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : (x + y) % 9 == 0 ? ModBlocks.RUSTED_INDUSTRIAL_SHEET.get().defaultBlockState() : plate);
        }
        for (int x = x0 + 1; x < x1; x++) p.set(x, 0, z + 1, Blocks.POLISHED_DEEPSLATE);
        int mid = (x0 + x1) / 2;
        // The pointed arch: a doorway two wide, the arch closing over it in steps.
        p.air(mid - 1, 1, z, mid + 1, 6, z);
        p.door(mid - 1, 1, z, Blocks.SPRUCE_DOOR, Direction.NORTH, false);
        p.door(mid + 1, 1, z, Blocks.SPRUCE_DOOR, Direction.NORTH, true);
        p.fill(mid, 1, z, mid, 2, z, Blocks.SPRUCE_PLANKS);
        p.fill(mid - 1, 3, z, mid + 1, 5, z, Blocks.SPRUCE_PLANKS);
        p.set(mid - 1, 5, z, Painter.stair(Blocks.SPRUCE_STAIRS, Direction.EAST, true));
        p.set(mid + 1, 5, z, Painter.stair(Blocks.SPRUCE_STAIRS, Direction.WEST, true));
        p.set(mid, 6, z, Blocks.SPRUCE_PLANKS);
        for (int y = 1; y <= 6; y++) {
            p.set(mid - 2, y, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
            p.set(mid + 2, y, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        p.set(mid - 1, 7, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.EAST, true));
        p.set(mid + 1, 7, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.WEST, true));
        p.set(mid, 8, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
        // The inverted crosses [CANON: "many inverted crosses"]: a great one high on the right, one over the arch,
        // one on the left, painted black on the plates; and X-board patches low down.
        BlockState paint = Blocks.BLACK_CONCRETE.defaultBlockState();
        invertedCross(p, x0 + 2, 7, z, 6, paint);
        invertedCross(p, mid, 9, z, 4, paint);
        invertedCross(p, x1 - 2, 8, z, 4, paint);
        xBoards(p, x1 - 3, 2, z - 1, false);
        xBoards(p, x0 + 1, 2, z - 1, false);
        p.lantern(mid - 3, 3, z - 1, false);
        p.set(mid - 3, 2, z - 1, Blocks.POLISHED_BLACKSTONE_WALL);
    }

    /** An inverted cross: the upright from y up {@code len} blocks, the crossbar one block above its foot. */
    private static void invertedCross(Painter p, int x, int y, int z, int len, BlockState b) {
        p.fill(x, y, z, x, y + len - 1, z, b);
        p.set(x - 1, y + 1, z, b);
        p.set(x + 1, y + 1, z, b);
    }

    /**
     * The basement under the nave [CANON: Kaiman, kicked through the church floor by Nikaido, crawls around its
     * basement]. The broken floor is still open over a heap of rubble. A stair goes down beside the pews. At the back
     * stands the church's Hell Door [AU, the owner's request: canon shows no door here, and Devils such as Asu simply
     * appear]. It is a real Hell Door in a blackstone frame: walk through it to Hell, and the door you come out of
     * there leads back here.
     */
    private static void basement(Painter p, int x0, int x1, int z0, int z1) {
        int fl = -6, top = -1;
        BlockState wall = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        p.fill(x0, fl, z0, x1, top, z1, wall);
        p.fill(x0 + 1, fl, z0 + 1, x1 - 1, fl, z1 - 1, Blocks.COBBLED_DEEPSLATE);
        p.air(x0 + 1, fl + 1, z0 + 1, x1 - 1, top, z1 - 1);
        for (int x = x0 + 3; x <= x1 - 3; x += 3) p.fill(x, fl + 1, z0 + 1, x, top, z0 + 1, Blocks.DEEPSLATE_TILE_WALL);
        // The stair down along the west wall, beside the pews.
        int sx = x0 + 1;
        for (int i = 1; i <= 5; i++) {
            p.set(sx, -i, z0 + 1 + i, Painter.stair(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.NORTH, false));
            p.air(sx, -i + 1, z0 + 1 + i, sx, -i + 3, z0 + 1 + i);
        }
        // The broken floor: a hole kicked through the nave, cracked tiles round it, the rubble below.
        int hx = x1 - 4, hz = z0 + 5;
        p.air(hx, 0, hz, hx + 1, 1, hz + 1);
        for (int x = hx - 1; x <= hx + 2; x++) for (int z = hz - 1; z <= hz + 2; z++) {
            boolean rim = x == hx - 1 || x == hx + 2 || z == hz - 1 || z == hz + 2;
            if (rim) p.set(x, 0, z, Blocks.CRACKED_DEEPSLATE_TILES);
        }
        p.fill(hx, fl + 1, hz, hx + 1, fl + 1, hz + 1, Blocks.COBBLED_DEEPSLATE);
        p.set(hx, fl + 2, hz, Painter.slab(Blocks.COBBLED_DEEPSLATE_SLAB, false));
        p.set(hx + 2, fl + 1, hz + 1, Painter.slab(Blocks.DEEPSLATE_TILE_SLAB, false));
        p.set(hx - 1, fl + 1, hz + 2, Painter.slab(Blocks.DARK_OAK_SLAB, false));
        // The Hell Door against the back wall: a blackstone frame, a chiselled keystone, soul fire to either side.
        int dx = (x0 + x1) / 2, dz = z1 - 1, gx = dx - 2, gz = dz;
        p.fill(dx - 1, fl + 1, dz, dx - 1, fl + 3, dz, Blocks.POLISHED_BLACKSTONE_BRICKS);
        p.fill(dx + 1, fl + 1, dz, dx + 1, fl + 3, dz, Blocks.POLISHED_BLACKSTONE_BRICKS);
        p.set(dx, fl + 3, dz, Blocks.CHISELED_POLISHED_BLACKSTONE);
        p.set(dx - 1, fl + 4, dz, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.EAST, false));
        p.set(dx + 1, fl + 4, dz, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.WEST, false));
        p.set(dx, fl + 4, dz, Blocks.POLISHED_BLACKSTONE_BRICKS);
        p.door(dx, fl + 1, dz, com.dorohedoro.hole.portal.RealmDoors.HELL_DOOR.get(), Direction.NORTH, false);
        p.air(dx - 1, fl + 1, dz - 1, dx + 1, fl + 3, dz - 1);
        p.fill(dx - 2, fl + 4, dz, dx - 2, top, dz, Blocks.CHAIN);
        p.fill(dx + 2, fl + 4, dz, dx + 2, top, dz, Blocks.CHAIN);
        p.soulLantern(dx - 2, fl + 3, dz, true);
        p.soulLantern(dx + 2, fl + 3, dz, true);
        p.sign(dx, fl + 4, dz - 1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "HELL", "Shut the door", "behind you.", "");
        p.chest(gx - 1, fl + 1, gz, Direction.NORTH, VESTRY);
        p.set(dx + 3, fl + 1, gz, Blocks.SKELETON_SKULL);
        p.set(gx - 1, fl + 1, gz - 1, Blocks.CANDLE);
        // The vestry: a lectern, a barrel of robes, bones, a chain, the rule of the house.
        p.set(x0 + 3, fl + 1, z0 + 2, Blocks.LECTERN);
        p.set(x0 + 4, fl + 1, z0 + 2, Blocks.BARREL);
        p.set(x1 - 2, fl + 1, z0 + 3, Painter.axis(Blocks.BONE_BLOCK, Direction.Axis.Z));
        p.fill(x1 - 1, fl + 1, z0 + 6, x1 - 1, fl + 3, z0 + 6, Blocks.CHAIN);
        p.sign(x0 + 5, fl + 2, z0 + 2, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, "VESTRY", "Offerings to", "Chidaruma only.", "Shiny ones.");
        for (int z = z0 + 4; z <= z1 - 4; z += 5) p.soulLantern((x0 + x1) / 2, top, z, true);
        p.lantern(gx - 1, fl + 1, gz - 2, false);
    }

    /** Boards nailed across in an X: a 3 by 3 patch of planks, pale against the wall. */
    private static void xBoards(Painter p, int x, int y, int z, boolean unused) {
        for (int k = 0; k < 3; k++) {
            p.set(x + k, y + k, z, Blocks.STRIPPED_SPRUCE_LOG);
            p.set(x + 2 - k, y + k, z, Blocks.STRIPPED_SPRUCE_LOG);
        }
    }

    /** Rubble and loose rock around the base, as in the panel. */
    private static void rubble(Painter p) {
        for (int[] r : new int[][]{{1, 3}, {5, 1}, {12, 4}, {20, 2}, {27, 5}, {29, 15}, {1, 24}, {14, 27}, {24, 28}, {8, 6}}) {
            p.set(r[0], 1, r[1], (r[0] + r[1]) % 2 == 0 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.ANDESITE.defaultBlockState());
            if ((r[0] * r[1]) % 3 == 0) p.set(r[0], 2, r[1], Painter.slab(Blocks.COBBLESTONE_SLAB, false));
        }
    }
}
