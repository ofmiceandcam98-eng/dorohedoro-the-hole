package com.dorohedoro.hole.worldgen.sorcerer;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The top of En's palace, in estate coordinates: the way up past the hall over the atrium, the rooms of the third and
 * fourth tiers, the roof deck under the great spire, and the small houses crowding the terraces.
 * <ul>
 *   <li>[CANON] The palace has "hundreds of buildings over its outside": here, rows of small pale houses on the first
 *       and second tiers' terraces, against the walls of the tier above.</li>
 *   <li>[RECON] The rooms up here: En's private apartments, the officers' lounge, the family's meeting room and the
 *       map room. The way up: the atrium's stairs carry on through the third tier to a stair head-house on its roof,
 *       which opens into the fourth tier; two flights inside that reach the roof deck; a spiral stair in the great spire
 *       climbs to its gallery of arches.</li>
 * </ul>
 */
final class EnPalaceTop {
    private EnPalaceTop() {}

    private static final BlockState BODY = EnMansion.BODY, BAND = EnMansion.BAND, DARK = EnMansion.DARK, WINDOW = EnMansion.WINDOW;

    static void paint(Painter p) {
        doors(p);
        headHouse(p);
        tierFourStairs(p);
        privateApartments(p, 48);
        officersLounge(p, 54);
        meetingRoom(p, 60);
        mapRoom(p, 66);
        terraceHouses(p);
    }

    /** Doors from the third tier's hall out to the second tier's terrace on every side, and from the fourth tier to the third's roof. */
    private static void doors(Painter p) {
        p.air(42, 43, 77, 42, 44, 78);
        p.air(69, 43, 77, 69, 44, 78);
        p.air(55, 43, 64, 56, 44, 64);
        p.air(55, 43, 91, 56, 44, 91);
        p.air(63, 61, 77, 63, 62, 78);
        p.air(55, 61, 70, 56, 62, 70);
        for (int[] d : new int[][]{{42, 77, 1}, {69, 77, 1}, {55, 64, 0}, {55, 91, 0}, {63, 77, 1}, {55, 70, 0}}) {
            int y = d[1] == 77 && d[0] == 63 || d[1] == 70 ? 63 : 45;
            if (d[2] == 1) p.fill(d[0], y, d[1], d[0], y, d[1] + 1, BAND);
            else p.fill(d[0], y, d[1], d[0] + 1, y, d[1], BAND);
        }
    }

    /**
     * Where the atrium's stairs come out on the third tier's roof: a small house over the stairwell with a door straight
     * into the fourth tier.
     */
    private static void headHouse(Painter p) {
        for (int y = 61; y <= 63; y++) for (int x = 43; x <= 47; x++) for (int z = 82; z <= 90; z++)
            if (x == 43 || x == 47 || z == 82 || z == 90) p.set(x, y, z, y == 61 ? BAND : BODY);
        p.fill(43, 64, 82, 47, 64, 90, BAND);
        for (int x = 43; x <= 47; x++) for (int z = 82; z <= 90; z++)
            if (x == 43 || x == 47 || z == 82 || z == 90) p.set(x, 65, z, Blocks.SANDSTONE_WALL);
        p.set(43, 62, 86, WINDOW);
        p.set(43, 62, 87, WINDOW);
        p.air(47, 61, 83, 47, 62, 84);
        p.air(48, 61, 83, 48, 62, 84);
        p.lantern(45, 63, 86, true);
        // A small obelisk on its roof, in place of the terrace spire it replaced.
        p.fill(45, 65, 88, 45, 69, 88, BODY);
        p.set(45, 70, 88, DARK);
        p.set(45, 71, 88, Blocks.LIGHTNING_ROD);
    }

    /** Two flights up the fourth tier's east side: floor 60 to 66 going south, 66 to the roof deck going north. */
    private static void tierFourStairs(Painter p) {
        for (int i = 0; i < 6; i++) for (int x = 61; x <= 62; x++) {
            p.set(x, 61 + i, 72 + i, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
            if (i <= 4) p.set(x, 66, 72 + i, Blocks.AIR);
            p.set(x, 67 + i, 83 - i, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
            if (i <= 4) p.set(x, 72, 83 - i, Blocks.AIR);
        }
        // Rails round the openings: on floor 66 and on the roof deck.
        for (int z = 71; z <= 76; z++) p.set(60, 67, z, Blocks.DARK_OAK_FENCE);
        for (int x = 60; x <= 62; x++) p.set(x, 67, 71, Blocks.DARK_OAK_FENCE);
        for (int z = 79; z <= 84; z++) p.set(60, 73, z, Blocks.DARK_OAK_FENCE);
        for (int x = 60; x <= 62; x++) p.set(x, 73, 84, Blocks.DARK_OAK_FENCE);
        p.lantern(58, 71, 80, true);
    }

    /** [RECON] En's private apartments: a great bed, wardrobes, a desk, mushrooms, his own chest. Floor 48, tier three. */
    private static void privateApartments(Painter p, int f) {
        p.fill(55, f + 1, 72, 65, f + 1, 84, Blocks.RED_CARPET);
        p.fill(58, f + 1, 76, 62, f + 1, 80, Blocks.BLACK_CARPET);
        p.bed(62, f + 1, 87, Direction.NORTH, Blocks.RED_BED);
        p.bed(63, f + 1, 87, Direction.NORTH, Blocks.RED_BED);
        p.set(61, f + 1, 89, Painter.facing(Blocks.CRIMSON_PLANKS, Direction.NORTH));
        p.set(64, f + 1, 89, Blocks.CRIMSON_PLANKS);
        p.set(61, f + 2, 89, Blocks.POTTED_RED_MUSHROOM);
        p.set(64, f + 2, 89, Blocks.POTTED_RED_MUSHROOM);
        for (int z = 66; z <= 74; z += 2) { p.set(68, f + 1, z, Blocks.BARREL); p.set(68, f + 2, z, Blocks.BARREL); }
        p.chest(68, f + 1, 76, Direction.WEST, EnMansion.PRIVATE);
        p.fill(51, f + 1, 82, 53, f + 1, 82, Blocks.DARK_OAK_PLANKS);
        p.set(52, f + 2, 82, Painter.facing(Blocks.LECTERN, Direction.SOUTH));
        p.set(52, f + 1, 83, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
        for (int x = 49; x <= 53; x++) p.set(x, f + 1, 90, Blocks.BOOKSHELF);
        p.sign(50, f + 3, 90, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "PRIVATE.", "The Boss's", "rooms. Knock", "and wait.");
    }

    /** [RECON] The officers' lounge: card tables, a bar of barrels, armchairs. Floor 54, tier three. */
    private static void officersLounge(Painter p, int f) {
        for (int[] t : new int[][]{{52, 70}, {60, 70}, {52, 80}, {60, 80}}) {
            p.set(t[0], f + 1, t[1], Blocks.DARK_OAK_FENCE);
            p.set(t[0], f + 2, t[1], Blocks.DARK_OAK_PRESSURE_PLATE);
            p.set(t[0] - 1, f + 1, t[1], Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
            p.set(t[0] + 1, f + 1, t[1], Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
            p.set(t[0], f + 1, t[1] - 1, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
        }
        for (int z = 66; z <= 89; z++) p.set(68, f + 1, z, z % 3 == 0 ? Blocks.BARREL.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState());
        p.chest(66, f + 1, 89, Direction.NORTH, EnMansion.OFFICERS);
        p.chest(50, f + 1, 89, Direction.NORTH, EnMansion.OFFICERS);
        for (int x = 49; x <= 66; x += 4) p.set(x, f + 1, 90, Blocks.POTTED_BROWN_MUSHROOM);
    }

    /** [RECON] The family's meeting room: one long table, En's chair at the head, banners. Floor 60, tier four. */
    private static void meetingRoom(Painter p, int f) {
        p.fill(52, f + 1, 74, 53, f + 1, 82, Blocks.DARK_OAK_PLANKS);
        p.fill(52, f + 2, 74, 53, f + 2, 82, Blocks.RED_CARPET);
        for (int z = 74; z <= 82; z += 2) {
            p.set(51, f + 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
            p.set(54, f + 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
        }
        p.set(52, f + 1, 84, Painter.stair(Blocks.CRIMSON_STAIRS, Direction.SOUTH, false));
        p.set(53, f + 1, 84, Painter.stair(Blocks.CRIMSON_STAIRS, Direction.SOUTH, false));
        for (int x = 50; x <= 58; x += 4) p.set(x, f + 3, 84, Painter.facing(Blocks.RED_WALL_BANNER, Direction.NORTH));
        p.set(52, f + 3, 78, Blocks.CANDLE);
    }

    /** [RECON] The map room under the roof: a cartography table, maps on the walls (bookshelves), a chest. Floor 66. */
    private static void mapRoom(Painter p, int f) {
        p.set(52, f + 1, 76, Blocks.CARTOGRAPHY_TABLE);
        p.set(53, f + 1, 76, Painter.facing(Blocks.LECTERN, Direction.WEST));
        for (int z = 71; z <= 84; z += 2) p.set(49, f + 1, z, Blocks.BOOKSHELF);
        p.chest(49, f + 1, 72, Direction.EAST, EnMansion.BOOKINGS);
    }

    /**
     * Small pale houses packed on the terraces of the first and second tiers, against the wall of the tier above
     * [CANON: "hundreds of buildings over its outside"]; a walk is left along each parapet, and the doors out of the
     * ballroom and the hall stay clear.
     */
    private static void terraceHouses(Painter p) {
        // Tier one's terraces (deck at y 24).
        for (int z = 58; z <= 92; z += 6) if (z + 3 < 75 || z > 80) { house(p, 33, z, 35, z + 3, 24, Direction.WEST); house(p, 76, z, 78, z + 3, 24, Direction.EAST); }
        for (int x = 43; x <= 68; x += 6) if (x + 3 < 53 || x > 58) house(p, x, 55, x + 3, 57, 24, Direction.NORTH);
        for (int x = 38; x <= 65; x += 6) if (x + 3 < 53 || x > 58) house(p, x, 98, x + 3, 100, 24, Direction.SOUTH);
        // Tier two's terraces (deck at y 42).
        for (int z = 65; z <= 86; z += 6) if (z + 3 < 75 || z > 80) { house(p, 39, z, 41, z + 3, 42, Direction.WEST); house(p, 70, z, 72, z + 3, 42, Direction.EAST); }
        for (int x = 48; x <= 64; x += 5) if (x + 3 < 53 || x > 58) house(p, x, 61, x + 3, 63, 42, Direction.NORTH);
        for (int x = 44; x <= 58; x += 5) if (x + 3 < 53 || x > 58) house(p, x, 92, x + 3, 94, 42, Direction.SOUTH);
    }

    /** One small terrace house from (x0, z0) to (x1, z1) on a deck at {@code deck}: windows towards {@code out}, a dark cap. */
    private static void house(Painter p, int x0, int z0, int x1, int z1, int deck, Direction out) {
        for (int y = deck + 1; y <= deck + 5; y++) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++)
            p.set(x, y, z, y == deck + 5 ? BAND : BODY);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) p.set(x, deck + 6, z, Painter.slab(Blocks.DEEPSLATE_TILE_SLAB, false));
        for (int y : new int[]{deck + 2, deck + 3}) {
            switch (out) {
                case WEST -> { p.set(x0, y, z0 + 1, WINDOW); p.set(x0, y, z1 - 1, WINDOW); }
                case EAST -> { p.set(x1, y, z0 + 1, WINDOW); p.set(x1, y, z1 - 1, WINDOW); }
                case NORTH -> { p.set(x0 + 1, y, z0, WINDOW); p.set(x1 - 1, y, z0, WINDOW); }
                default -> { p.set(x0 + 1, y, z1, WINDOW); p.set(x1 - 1, y, z1, WINDOW); }
            }
        }
        // A duct stub and a chimney pot on some, so the rows don't read as one block.
        if ((x0 + z0) % 3 == 0) { p.set(x0, deck + 7, z0, BAND); p.set(x0, deck + 8, z0, Blocks.FLOWER_POT); }
    }
}
