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
 * The Devils' Hall: where Hell's Devils party. [CANON: the Devils throw parties in Hell, the End of the Year party
 * among them, attended by GuraGura, Haru, Duston and Moroku; Haru sings in a band with Devils and Chidaruma; Devils eat
 * salty, greasy food and dance just for the hell of it; Beelzebub makes masks. Hell's coin shows three horn-like
 * mountains.] The building itself is [RECON]: the manga never shows the hall, so it is drawn to be lived in by
 * 2.5-metre Devils, in Hell's own blackstone and crimson.
 * <ul>
 *   <li>Outside: a paved forecourt with lamp posts and two skull plinths, the hall's buttressed walls with tall red
 *       windows, horn spires at the corners, the three horns of Hell's coin in gold over the great door, a parapet, and
 *       a clerestory of red glass over the dance floor.</li>
 *   <li>Inside: Beelzebub's mask workshop, Chidaruma's lounge with its giant sofa, a long table of greasy food with
 *       grills and fryers, a bar, the dance floor, and the stage with the band's drums, speakers and microphone.</li>
 *   <li>The Devils: Haru at the microphone, Chidaruma on drums, GuraGura and Duston dancing, Moroku at the bar,
 *       Beelzebub at his bench, and Hell's lesser Devils at the door, the grill, the bar and the lounge.</li>
 * </ul>
 */
public final class HellPartyHall {
    private HellPartyHall() {}

    public static final int SIZE = 48;
    public static final ResourceKey<LootTable> PARTY = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "chests/hell_party"));

    /** The hall's walls, its interior and its roof. */
    static final int X0 = 4, X1 = 43, Z0 = 10, Z1 = 43, ROOF = 13;
    private static final BlockState WALL = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState PILLAR = Blocks.STRIPPED_CRIMSON_HYPHAE.defaultBlockState();
    private static final BlockState TRIM = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
    private static final BlockState DARK = Blocks.BLACKSTONE.defaultBlockState();
    private static final BlockState GLASS = Blocks.RED_STAINED_GLASS_PANE.defaultBlockState();
    private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();

    public static void paint(Painter p) {
        int n = SIZE - 1;
        p.air(0, 1, 0, n, 26, n);
        p.air(0, 1, 0, n, 30, n);
        ground(p, n);
        forecourt(p);
        hall(p);
        roof(p);
        horns(p);
        workshop(p);
        lounge(p);
        food(p);
        bar(p);
        danceFloor(p);
        stage(p);
        lights(p);
        devils(p);
    }

    private static void ground(Painter p, int n) {
        for (int x = 0; x <= n; x++) for (int z = 0; z <= n; z++) {
            p.foundation(x, z, -1, DARK);
            boolean hall = x >= X0 && x <= X1 && z >= Z0 && z <= Z1;
            boolean court = z <= Z0 - 1 && x >= 8 && x <= n - 8;
            BlockState top = hall ? Blocks.DEEPSLATE_TILES.defaultBlockState()
                    : court ? ((x + z) % 7 == 0 ? Blocks.BASALT.defaultBlockState() : Blocks.POLISHED_BLACKSTONE.defaultBlockState())
                    : ((x * 13 + z * 7) % 5 == 0 ? Blocks.BASALT.defaultBlockState() : DARK);
            p.set(x, 0, z, top);
        }
    }

    /** The forecourt: a nether-brick path to the door, lamp posts, two skull plinths with the hall's signs. */
    private static void forecourt(Painter p) {
        p.fill(21, 0, 0, 26, 0, Z0 - 1, Blocks.NETHER_BRICKS);
        p.fill(20, 0, 0, 20, 0, Z0 - 1, Blocks.CHISELED_NETHER_BRICKS);
        p.fill(27, 0, 0, 27, 0, Z0 - 1, Blocks.CHISELED_NETHER_BRICKS);
        for (int z : new int[]{1, 6}) for (int x : new int[]{18, 29}) {
            p.fill(x, 1, z, x, 3, z, Blocks.NETHER_BRICK_FENCE);
            p.set(x, 4, z, Blocks.NETHER_BRICKS);
            p.lantern(x, 5, z, false);
        }
        for (int x : new int[]{13, 34}) {
            p.fill(x, 1, 4, x, 2, 4, TRIM);
            p.set(x, 3, 4, Painter.facing(Blocks.WITHER_SKELETON_SKULL, Direction.NORTH));
        }
        p.sign(13, 1, 3, Blocks.CRIMSON_WALL_SIGN, Direction.NORTH, "THE DEVILS'", "HALL", "End of the Year", "party: every year");
        p.sign(34, 1, 3, Blocks.CRIMSON_WALL_SIGN, Direction.NORTH, "Devils only.", "Sorcerers:", "you are the", "entertainment.");
    }

    private static boolean pillarAt(int v, int lo, int hi) {
        return v == lo || v == hi || (v - lo) % 6 == 0;
    }

    /** The walls: a plinth, crimson pillars standing out as buttresses, tall red windows, the great door. */
    private static void hall(Painter p) {
        p.walls(X0, Z0, X1, Z1, 1, ROOF - 1, WALL);
        p.walls(X0, Z0, X1, Z1, 1, 1, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        p.walls(X0, Z0, X1, Z1, ROOF - 1, ROOF - 1, TRIM);
        for (int x = X0; x <= X1; x++) for (int z = Z0; z <= Z1; z++) {
            boolean edgeX = z == Z0 || z == Z1, edgeZ = x == X0 || x == X1;
            if (!edgeX && !edgeZ) continue;
            boolean pillar = edgeX ? pillarAt(x, X0, X1) : pillarAt(z, Z0, Z1);
            if (pillar) {
                p.fill(x, 1, z, x, ROOF - 1, z, PILLAR);
                int ox = edgeZ ? (x == X0 ? -1 : 1) : 0, oz = edgeX ? (z == Z0 ? -1 : 1) : 0;
                if (!(edgeX && edgeZ)) {
                    p.fill(x + ox, 1, z + oz, x + ox, ROOF - 2, z + oz, WALL);
                    p.set(x + ox, ROOF - 1, z + oz, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, oz < 0 ? Direction.SOUTH : oz > 0 ? Direction.NORTH : ox < 0 ? Direction.EAST : Direction.WEST, false));
                }
                continue;
            }
            // A window between each pair of pillars: three wide, arched at the top.
            int along = edgeX ? x : z, lo = edgeX ? X0 : Z0;
            int k = Math.floorMod(along - lo, 6);
            boolean doorway = z == Z0 && x >= 20 && x <= 27;
            if (!doorway && k >= 2 && k <= 4) {
                p.fill(x, 4, z, x, 8, z, GLASS);
                if (k == 3) p.set(x, 9, z, GLASS);
                p.set(x, 3, z, TRIM);
            }
        }
        // The great door: six wide, an arch above, framed in chiseled stone.
        p.air(21, 1, Z0, 26, 6, Z0);
        p.air(22, 7, Z0, 25, 7, Z0);
        p.air(23, 8, Z0, 24, 8, Z0);
        for (int y = 1; y <= 6; y++) { p.set(20, y, Z0, TRIM); p.set(27, y, Z0, TRIM); }
        p.set(21, 7, Z0, TRIM); p.set(26, 7, Z0, TRIM); p.set(22, 8, Z0, TRIM); p.set(25, 8, Z0, TRIM);
        p.set(23, 9, Z0, TRIM); p.set(24, 9, Z0, TRIM);
        // Hell's coin over it: three horn-like mountains in gold [CANON].
        p.fill(19, 10, Z0 - 1, 19, 11, Z0 - 1, GOLD);
        p.fill(23, 10, Z0 - 1, 24, 10, Z0 - 1, GOLD);
        p.fill(23, 11, Z0 - 1, 23, 12, Z0 - 1, GOLD);
        p.set(24, 11, Z0 - 1, GOLD);
        p.fill(28, 10, Z0 - 1, 28, 11, Z0 - 1, GOLD);
        // The red carpet from the door to the dance floor.
        p.fill(23, 1, Z0 + 1, 24, 1, 21, Blocks.RED_CARPET);
    }

    /** A flat roof with a crenellated parapet, and a clerestory of red glass over the dance floor. */
    private static void roof(Painter p) {
        p.fill(X0, ROOF, Z0, X1, ROOF, Z1, DARK);
        for (int x = X0; x <= X1; x++) for (int z = Z0; z <= Z1; z++)
            if ((x == X0 || x == X1 || z == Z0 || z == Z1) && (x + z) % 2 == 0) p.set(x, ROOF + 1, z, Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
        int cx0 = 14, cx1 = 33, cz0 = 20, cz1 = 35, top = ROOF + 5;
        p.air(cx0 + 1, ROOF, cz0 + 1, cx1 - 1, ROOF, cz1 - 1);
        for (int y = ROOF; y < top; y++) for (int x = cx0; x <= cx1; x++) for (int z = cz0; z <= cz1; z++) {
            if (x != cx0 && x != cx1 && z != cz0 && z != cz1) continue;
            boolean post = (x - cx0) % 3 == 0 && (z == cz0 || z == cz1) || (z - cz0) % 3 == 0 && (x == cx0 || x == cx1);
            p.set(x, y, z, y == ROOF || post ? WALL : Blocks.RED_STAINED_GLASS.defaultBlockState());
        }
        p.fill(cx0, top, cz0, cx1, top, cz1, WALL);
        p.walls(cx0, cz0, cx1, cz1, top + 1, top + 1, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState());
        for (int[] c : new int[][]{{cx0, cz0}, {cx1, cz0}, {cx0, cz1}, {cx1, cz1}}) p.soulLantern(c[0], top + 2, c[1], false);
        p.fill(23, top + 1, 27, 24, top + 3, 28, Blocks.NETHER_BRICKS);
        p.fill(23, top + 4, 27, 23, top + 6, 27, GOLD);
    }

    /** Horn spires at the hall's four corners, ringed like Hell's horns [CANON look of the horns]. */
    private static void horns(Painter p) {
        for (int[] c : new int[][]{{X0, Z0}, {X1, Z0}, {X0, Z1}, {X1, Z1}}) {
            int x = c[0], z = c[1];
            p.fill(x - 1, 1, z - 1, x + 1, ROOF + 2, z + 1, WALL);
            p.fill(x - 1, ROOF + 3, z - 1, x + 1, ROOF + 3, z + 1, TRIM);
            for (int y = ROOF + 4; y <= ROOF + 10; y++) p.set(x, y, z, (y % 2 == 0) ? Blocks.BASALT.defaultBlockState() : DARK);
            p.set(x, ROOF + 11, z, Blocks.POINTED_DRIPSTONE);
            for (int[] d : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) p.set(x + d[0], ROOF + 4, z + d[1], Painter.stair(Blocks.POLISHED_BLACKSTONE_STAIRS, d[0] < 0 ? Direction.EAST : d[0] > 0 ? Direction.WEST : d[1] < 0 ? Direction.SOUTH : Direction.NORTH, false));
        }
    }

    /** Beelzebub's mask workshop, by the door on the west [CANON: he makes the special masks of sorcerers]. */
    private static void workshop(Painter p) {
        for (int z = 12; z <= 19; z++) {
            p.set(5, 1, z, Blocks.DARK_OAK_PLANKS);
            p.set(5, 3, z, Painter.slab(Blocks.DARK_OAK_SLAB, true));
        }
        BlockState[] masks = {Blocks.SKELETON_SKULL.defaultBlockState(), Blocks.ZOMBIE_HEAD.defaultBlockState(), Blocks.CARVED_PUMPKIN.defaultBlockState(),
                Blocks.WITHER_SKELETON_SKULL.defaultBlockState(), Blocks.PIGLIN_HEAD.defaultBlockState(), Blocks.CREEPER_HEAD.defaultBlockState(),
                Blocks.SKELETON_SKULL.defaultBlockState(), Blocks.ZOMBIE_HEAD.defaultBlockState()};
        for (int z = 12; z <= 19; z++) {
            p.set(5, 2, z, masks[(z - 12) % masks.length]);
            p.set(5, 4, z, masks[(z - 9) % masks.length]);
        }
        p.set(9, 1, 12, Painter.facing(Blocks.LOOM, Direction.SOUTH));
        p.set(10, 1, 12, Blocks.CRAFTING_TABLE);
        p.set(11, 1, 12, Painter.facing(Blocks.SMITHING_TABLE, Direction.SOUTH));
        p.set(9, 1, 18, Blocks.CAULDRON);
        p.set(10, 1, 18, Painter.facing(Blocks.GRINDSTONE, Direction.NORTH));
        p.fill(7, 1, 15, 8, 1, 16, Blocks.DARK_OAK_PLANKS);
        p.set(7, 2, 15, Blocks.CANDLE);
        p.set(8, 2, 16, Blocks.SKELETON_SKULL);
        p.sign(6, 3, 11, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, "BEELZEBUB", "Masks made", "to order.", "Quiet, please.");
    }

    /** Chidaruma's lounge, by the door on the east: a giant sofa, a low table, a television. */
    private static void lounge(Painter p) {
        p.fill(42, 1, 13, 42, 3, 18, Blocks.RED_WOOL);
        p.fill(41, 1, 13, 41, 1, 18, Blocks.RED_WOOL);
        p.fill(41, 1, 12, 42, 2, 12, Blocks.CRIMSON_PLANKS);
        p.fill(41, 1, 19, 42, 2, 19, Blocks.CRIMSON_PLANKS);
        p.fill(37, 1, 14, 38, 1, 17, Painter.slab(Blocks.CRIMSON_SLAB, true));
        p.set(37, 2, 15, Blocks.CAKE);
        p.fill(36, 2, 11, 39, 4, 11, Blocks.BLACK_CONCRETE);
        p.fill(37, 3, 11, 38, 3, 11, Blocks.GRAY_STAINED_GLASS);
        p.fill(35, 1, 11, 40, 1, 11, Blocks.CRIMSON_PLANKS);
        p.set(41, 4, 15, Blocks.SOUL_LANTERN);
        p.sign(40, 3, 19, Blocks.CRIMSON_WALL_SIGN, Direction.NORTH, "CHIDARUMA'S", "SOFA.", "Don't sit.", "Don't wake him.");
    }

    /** The long table of salty, greasy food on the west [CANON], with grills, smokers and fryers along the wall. */
    private static void food(Painter p) {
        p.fill(7, 1, 22, 8, 1, 33, Painter.slab(Blocks.CRIMSON_SLAB, true));
        for (int z = 22; z <= 33; z++) {
            if (z % 4 == 2) p.set(7, 2, z, Blocks.CAKE);
            if (z % 4 == 0) p.set(8, 2, z, Blocks.CANDLE);
            if (z % 2 == 1) p.set(10, 1, z, Painter.stair(Blocks.CRIMSON_STAIRS, Direction.EAST, false));
        }
        for (int z = 22; z <= 33; z++) {
            BlockState s = switch (z % 4) {
                case 0 -> Painter.facing(Blocks.SMOKER, Direction.EAST);
                case 1 -> Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true);
                case 2 -> Blocks.LAVA_CAULDRON.defaultBlockState();
                default -> Blocks.BARREL.defaultBlockState();
            };
            p.set(5, 1, z, s);
        }
        p.barrel(5, 1, 34, Direction.EAST, PARTY);
        p.sign(6, 3, 21, Blocks.CRIMSON_WALL_SIGN, Direction.SOUTH, "SALT.", "GREASE.", "MORE.", "");
    }

    /** The bar on the east: a counter, stools, barrels and bottles behind. */
    private static void bar(Painter p) {
        p.fill(38, 1, 22, 38, 1, 33, Blocks.POLISHED_BLACKSTONE);
        p.fill(38, 2, 22, 38, 2, 33, Painter.slab(Blocks.CRIMSON_SLAB, false));
        for (int z = 23; z <= 33; z += 2) {
            p.set(36, 1, z, Blocks.NETHER_BRICK_FENCE);
            p.set(36, 2, z, Blocks.CRIMSON_PRESSURE_PLATE);
        }
        for (int z = 22; z <= 33; z++) {
            p.set(42, 1, z, z % 3 == 0 ? Blocks.BREWING_STAND.defaultBlockState() : Blocks.BARREL.defaultBlockState());
            p.set(42, 2, z, Blocks.BARREL);
            p.set(42, 3, z, z % 2 == 0 ? Blocks.DECORATED_POT.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        p.chest(41, 1, 33, Direction.WEST, PARTY);
        p.set(38, 3, 25, Blocks.LANTERN);
        p.set(38, 3, 30, Blocks.LANTERN);
    }

    /** The dance floor: a checkerboard of polished blackstone and smooth quartz [CANON: they dance for the hell of it]. */
    private static void danceFloor(Painter p) {
        for (int x = 14; x <= 33; x++) for (int z = 22; z <= 34; z++)
            p.set(x, 0, z, (x / 2 + z / 2) % 2 == 0 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        p.walls(13, 21, 34, 35, 0, 0, Blocks.GILDED_BLACKSTONE.defaultBlockState());
    }

    /** The stage on the south: the band's drums, speakers, a microphone, a red backdrop [CANON: Haru sings]. */
    private static void stage(Painter p) {
        p.fill(10, 1, 36, 37, 1, 42, Blocks.POLISHED_BLACKSTONE);
        p.fill(10, 2, 36, 37, 2, 42, Blocks.DARK_OAK_PLANKS);
        for (int x = 10; x <= 37; x++) p.set(x, 1, 35, Painter.stair(Blocks.POLISHED_BLACKSTONE_STAIRS, Direction.SOUTH, false));
        p.fill(10, 3, 42, 37, 11, 42, Blocks.RED_WOOL);
        p.fill(10, 11, 42, 37, 11, 42, Blocks.YELLOW_WOOL);
        for (int x = 12; x <= 35; x += 4) p.fill(x, 3, 42, x, 10, 42, Blocks.BLACK_WOOL);
        // The drums.
        p.set(26, 3, 40, Blocks.NOTE_BLOCK);
        p.set(28, 3, 40, Blocks.NOTE_BLOCK);
        p.set(27, 3, 39, Blocks.CAULDRON);
        p.set(25, 3, 39, Blocks.LIGHTNING_ROD);
        p.set(29, 3, 39, Blocks.LIGHTNING_ROD);
        // Speakers either side.
        for (int x : new int[]{11, 12, 35, 36}) for (int y = 3; y <= 5; y++) p.set(x, y, 39, y == 4 ? Blocks.NOTE_BLOCK.defaultBlockState() : Blocks.BLACK_WOOL.defaultBlockState());
        // The microphone.
        p.set(23, 3, 37, Blocks.LIGHTNING_ROD);
        for (int x : new int[]{10, 37}) p.soulLantern(x, 3, 36, false);
        p.sign(24, 7, 41, Blocks.CRIMSON_WALL_SIGN, Direction.NORTH, "TONIGHT", "Haru sings.", "Chidaruma", "on drums.");
    }

    /** Hanging lanterns across the hall, and lanterns on chains in the clerestory over the dance floor. */
    private static void lights(Painter p) {
        for (int x = X0 + 4; x <= X1 - 4; x += 6) for (int z = Z0 + 4; z <= Z1 - 4; z += 6) {
            boolean clerestory = x > 14 && x < 33 && z > 20 && z < 35;
            if (!clerestory) {
                p.set(x, ROOF - 1, z, Blocks.CHAIN);
                p.lantern(x, ROOF - 2, z, true);
            }
        }
        for (int[] c : new int[][]{{19, 24}, {28, 24}, {19, 31}, {28, 31}, {23, 27}}) {
            p.fill(c[0], ROOF + 1, c[1], c[0], ROOF + 4, c[1], Blocks.CHAIN);
            p.lantern(c[0], ROOF, c[1], true);
        }
    }

    /** The Devils at their places. */
    private static void devils(Painter p) {
        p.cast(23, 3, 38, "haru", 2);
        p.cast(27, 3, 41, "chidaruma", 1);
        p.cast(19, 1, 28, "guragura", 5);
        p.cast(28, 1, 30, "duston", 5);
        p.cast(35, 1, 26, "moroku", 4);
        p.cast(8, 1, 14, "beelzebub", 3);
        // Hell's lesser Devils: at the door, the grill, the bar, the lounge and on the floor.
        p.cast(19, 1, 8, "devil", 3);
        p.cast(28, 1, 8, "devil", 3);
        p.cast(6, 1, 27, "devil", 3);
        p.cast(40, 1, 27, "devil", 3);
        p.cast(38, 1, 18, "devil", 3);
        p.cast(24, 1, 25, "devil", 5);
    }
}
