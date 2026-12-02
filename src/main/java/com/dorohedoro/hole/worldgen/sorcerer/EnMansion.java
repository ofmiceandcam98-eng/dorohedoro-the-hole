package com.dorohedoro.hole.worldgen.sorcerer;

import com.dorohedoro.hole.portal.RealmDoors;
import com.dorohedoro.hole.worldgen.hell.HellChurch;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * En's Mansion, the En Family's estate in the Sorcerers' World. Plan and sources: {@code docs/sorcerers-world/EN_MANSION_PLAN.md}.
 * <ul>
 *   <li>[CANON] A palace big enough to hold a city: inside its walls are houses, cafés, parks, storage buildings and
 *       the residences of the whole family, officers to goons. The Devil Church and the En Family Door stand there.</li>
 *   <li>[CANON, manga panel {@code reference/en_manor_manga_panel.jpg}] Pale, cream-sepia blocks stacked in tiers, every
 *       face studded with rows of small dark windows, obelisk spires between them, ducts along the faces and smoke
 *       drifting out. A great draped, ribbed figure stands before the walls.</li>
 *   <li>[CANON, anime frame {@code reference/en_mansion_anime_spires.jpg}, the "spires of En's estate"] A crown of
 *       tall dark spires with gold crosses over the whole mass.</li>
 *   <li>[RECON] The layout: the wall, gate, avenue, plaza, lanes and the rooms inside. En's mushroom motif in the park,
 *       the atrium and his reception room (En's magic turns people into mushrooms).</li>
 * </ul>
 * Two frames. The city ({@link #CITY} square) is the whole landmark: an outer wall, two rings of streets lined with
 * houses, shops and storage, and the Blue Night festival ground with the Black House ({@link EnCity}). The estate
 * ({@link #SIZE} square, {@link #RING} in from the city's edge) is the walled inner ward: the palace, its plaza and park,
 * the Devil Church and the En Family Door. Estate coordinates: the gate in the north wall (low z), the palace at the
 * back. y 0 is the paving.
 */
public final class EnMansion {
    private EnMansion() {}

    /** The walled inner ward round the palace. */
    public static final int SIZE = 112;
    /** The city's ring round the inner ward, on every side, and the whole landmark's square. */
    public static final int RING = 48, CITY = SIZE + 2 * RING;
    /** How far the city's origin lies west and north of the structure's start chunk: the start sits near its centre. */
    public static final int ORIGIN_OFFSET = 96;
    /** The tallest block (the gold cross on the great spire) above the paving. */
    public static final int HEIGHT = 104;
    /** Where the Devil Church stands inside the estate (its own 31 square frame's corner). */
    public static final int CHURCH_X = 78, CHURCH_Z = 6;
    /** The En Family Door's lower half, in estate coordinates; it faces west onto the east lane. */
    public static final int EN_DOOR_X = 94, EN_DOOR_Y = 1, EN_DOOR_Z = 86;

    // The palace's tiers: x0, x1, z0, z1, first wall row, roof deck. Every floor line is a multiple of 6.
    static final int[][] TIERS = {{30, 81, 52, 103, 1, 24}, {36, 75, 58, 97, 25, 42}, {42, 69, 64, 91, 43, 60}, {48, 63, 70, 85, 61, 72}};
    // The atrium: open from the paving to the floor of the third tier.
    static final int AX0 = 44, AX1 = 67, AZ0 = 64, AZ1 = 91, ATOP = 41;

    static final BlockState BODY = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
    static final BlockState BAND = Blocks.CUT_SANDSTONE.defaultBlockState();
    static final BlockState PLINTH = Blocks.STONE_BRICKS.defaultBlockState();
    static final BlockState DARK = Blocks.DEEPSLATE_TILES.defaultBlockState();
    static final BlockState WINDOW = Blocks.BLACK_STAINED_GLASS_PANE.defaultBlockState();
    static final BlockState FLOOR = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    static final BlockState PAVE = Blocks.POLISHED_ANDESITE.defaultBlockState();

    // The mansion's own loot, under data/dorohedoro/loot_table/chests/en_mansion/.
    static net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> loot(String name) {
        return net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.dorohedoro.hole.Dorohedoro.MOD_ID, "chests/en_mansion/" + name));
    }
    static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> STRONGROOM = loot("strongroom"),
            OFFICERS = loot("officers"), PRIVATE = loot("private"), BOOKINGS = loot("bookings"), KITCHEN = loot("kitchen"),
            GOONS = loot("goons"), BLACK_HOUSE = loot("black_house"), FESTIVAL = loot("festival");

    /** The En Family Door's lower half in the world, for the city whose origin is (x0, z0) at paving height floorY. */
    public static net.minecraft.core.BlockPos enDoor(int x0, int floorY, int z0) {
        return new net.minecraft.core.BlockPos(x0 + RING + EN_DOOR_X, floorY + EN_DOOR_Y, z0 + RING + EN_DOOR_Z);
    }

    /** The whole landmark: the city ring first, then the estate inside it. {@code c} is in city coordinates. */
    public static void paint(Painter c) {
        EnCity.paint(c);
        if (c.touches(RING - 2, RING - 2, RING + SIZE + 1, RING + SIZE + 1, 4)) paintEstate(sub(c, RING, RING, SIZE, SIZE, 0, 0));
    }

    /** The walled inner ward. {@code p} is in estate coordinates. */
    static void paintEstate(Painter p) {
        int n = SIZE - 1;
        p.air(0, 1, 0, n, HEIGHT, n);
        for (int x = 0; x <= n; x++) for (int z = 0; z <= n; z++) {
            p.set(x, 0, z, (x + 2 * z) % 9 == 0 ? Blocks.STONE_BRICKS.defaultBlockState() : PAVE);
            p.foundation(x, z, -1, Blocks.STONE.defaultBlockState());
        }
        lanes(p);
        park(p, 3, 26, 6, 34);
        wall(p);
        gate(p);
        statue(p, 55, 42);
        palace(p);
        HellChurch.paint(sub(p, CHURCH_X, CHURCH_Z, HellChurch.SIZE, HellChurch.SIZE, 0, 1));
        westRow(p);
        eastRow(p);
        enFamilyDoor(p, 88, 100, 80, 92);
        lamps(p);
        goons(p);
    }

    /**
     * The family's goons at their posts [CANON: goons live and serve in the mansion and keep the En Family Door]: the
     * gate, the palace door, the vestibule and guardroom, En's reception room, the bookings office, the kitchens, the
     * officers' floor, the film room, and the door's gatehouse.
     */
    private static void goons(Painter p) {
        p.goon(51, 1, 7, "guard");
        p.goon(60, 1, 7, "guard");
        p.goon(51, 1, 50, "guard");
        p.goon(60, 1, 50, "guard");
        p.goon(58, 1, 60, "guard");
        p.goon(40, 1, 59, "guard");
        p.goon(52, 2, 100, "guard");
        p.goon(59, 2, 100, "guard");
        p.goon(70, 1, 60, "steward");
        p.goon(36, 1, 77, "steward");
        p.goon(36, 7, 70, "steward");
        p.goon(71, 13, 84, "steward");
        p.goon(91, 1, 84, "doorman");
        p.goon(92, 1, 89, "guard");
        // The family at home [CANON people, RECON places]: En by his throne with Kikurage, Turkey in her kitchen, Ebisu
        // and Fujita in the dining hall, Shin and Noi in the officers' lounge on the third tier.
        p.cast(56, 2, 100, "en", 2);
        p.cast(54, 2, 100, "kikurage", 3);
        p.cast(40, 1, 76, "turkey", 4);
        p.cast(70, 1, 80, "ebisu", 2);
        p.cast(79, 1, 83, "fujita", 2);
        p.cast(56, 55, 74, "shin", 4);
        p.cast(57, 55, 77, "noi", 4);
    }

    /** The estate's own trees and giant mushrooms, in city coordinates: the park. The tree tidy-up leaves these alone. */
    public static boolean ownGreenery(int x, int z) {
        x -= RING;
        z -= RING;
        return x >= 2 && x <= 27 && z >= 5 && z <= 35;
    }

    /** A painter for a building inside the estate: (x, z) is its footprint's north-west corner. */
    static Painter sub(Painter p, int x, int z, int w, int d, int facing, long salt) {
        var at = p.pos(x, 0, z);
        long seed = (long) at.getX() * 341873128712L ^ (long) at.getZ() * 132897987541L ^ salt;
        return new Painter(new TownFrame(at.getX(), at.getZ(), w, d, facing), p.floorY, seed, p.sink());
    }

    // ------------------------------------------------------------ grounds

    /** The avenue from the gate to the palace, the cross lane, the side lanes and the back lane, with kerbs. */
    private static void lanes(Painter p) {
        BlockState lane = Blocks.SMOOTH_STONE.defaultBlockState(), kerb = Blocks.STONE_BRICKS.defaultBlockState();
        p.fill(52, 0, 2, 59, 0, 51, lane);
        for (int z = 2; z <= 51; z++) { p.set(51, 0, z, kerb); p.set(60, 0, z, kerb); }
        for (int z = 4; z <= 50; z += 3) p.set(55, 0, z, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        p.fill(2, 0, 37, 109, 0, 39, lane);
        p.fill(22, 0, 37, 25, 0, 109, lane);
        p.fill(84, 0, 37, 87, 0, 109, lane);
        p.fill(22, 0, 105, 87, 0, 108, lane);
        // The plaza before the palace.
        p.fill(36, 0, 40, 75, 0, 51, PAVE);
        for (int x = 36; x <= 75; x++) for (int z = 40; z <= 51; z++)
            if ((x + z) % 2 == 0 && Math.abs(x - 55.5) + Math.abs(z - 45.5) < 9) p.set(x, 0, z, Blocks.POLISHED_DIORITE.defaultBlockState());
    }

    /**
     * The park with its pond [CANON: the estate has parks]: grass, a pond with lily pads, benches, trees, and three
     * giant mushrooms [RECON: En's magic].
     */
    private static void park(Painter p, int x0, int x1, int z0, int z1) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) p.set(x, 0, z, Blocks.GRASS_BLOCK);
        int px0 = 9, px1 = 19, pz0 = 16, pz1 = 25;
        for (int x = px0; x <= px1; x++) for (int z = pz0; z <= pz1; z++) {
            double dx = (x - (px0 + px1) / 2.0) / ((px1 - px0) / 2.0), dz = (z - (pz0 + pz1) / 2.0) / ((pz1 - pz0) / 2.0);
            double r = dx * dx + dz * dz;
            if (r > 1.05) continue;
            if (r > 0.75) { p.set(x, 0, z, Blocks.MOSSY_STONE_BRICKS); continue; }
            p.set(x, -2, z, Blocks.CLAY);
            p.set(x, -1, z, Blocks.WATER);
            p.set(x, 0, z, Blocks.WATER);
            if ((x * 7 + z * 3) % 11 == 0) p.set(x, 1, z, Blocks.LILY_PAD);
        }
        // A gravel walk round the pond, benches facing it.
        for (int x = px0 - 2; x <= px1 + 2; x++) { p.set(x, 0, pz0 - 2, Blocks.GRAVEL); p.set(x, 0, pz1 + 2, Blocks.GRAVEL); }
        for (int z = pz0 - 2; z <= pz1 + 2; z++) { p.set(px0 - 2, 0, z, Blocks.GRAVEL); p.set(px1 + 2, 0, z, Blocks.GRAVEL); }
        for (int x = px0 - 2; x <= x1; x++) p.set(x, 0, 30, Blocks.GRAVEL);
        for (int z = 30; z <= 36; z++) p.set(x1 - 3, 0, z, Blocks.GRAVEL);
        for (int x : new int[]{11, 16}) {
            p.set(x, 1, pz0 - 3, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
            p.set(x + 1, 1, pz0 - 3, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
            p.set(x, 1, pz1 + 3, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
            p.set(x + 1, 1, pz1 + 3, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
        }
        tree(p, 5, 9);
        tree(p, 23, 11);
        tree(p, 5, 31);
        tree(p, 24, 26);
        mushroom(p, 23, 19, 7, Blocks.RED_MUSHROOM_BLOCK);
        mushroom(p, 6, 21, 5, Blocks.BROWN_MUSHROOM_BLOCK);
        mushroom(p, 14, 32, 4, Blocks.RED_MUSHROOM_BLOCK);
    }

    static void tree(Painter p, int x, int z) {
        p.fill(x, 1, z, x, 4, z, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Y));
        BlockState leaves = Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int y = 4; y <= 6; y++) {
            int r = Math.abs(dx) + Math.abs(dz) + (y == 6 ? 2 : 0);
            if (r <= 3 && !(dx == 0 && dz == 0 && y == 4)) p.set(x + dx, y, z + dz, leaves);
        }
    }

    /** A giant mushroom: a stem and a domed cap. */
    static void mushroom(Painter p, int x, int z, int h, Block cap) {
        p.fill(x, 1, z, x, h, z, Blocks.MUSHROOM_STEM);
        int r = h >= 6 ? 3 : 2;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            int d = Math.max(Math.abs(dx), Math.abs(dz));
            if (d == r && Math.abs(dx) == Math.abs(dz)) continue;
            p.set(x + dx, d == r ? h : h + 1, z + dz, cap);
        }
    }

    /** The estate wall: a stone plinth, pale masonry with a cut coping and crenels, corner towers with spires. */
    private static void wall(Painter p) {
        int n = SIZE - 1;
        for (int i = 0; i <= n; i++) for (int t = 0; t <= 1; t++) {
            for (int[] c : new int[][]{{i, t}, {i, n - t}, {t, i}, {n - t, i}}) {
                for (int y = 1; y <= 9; y++) p.set(c[0], y, c[1], y <= 2 ? PLINTH : y == 9 ? BAND : BODY);
                if (t == 0 && i % 2 == 0) p.set(c[0], 10, c[1], Blocks.SANDSTONE_WALL);
            }
        }
        for (int[] c : new int[][]{{0, 0}, {n - 6, 0}, {0, n - 6}, {n - 6, n - 6}}) {
            for (int x = c[0]; x <= c[0] + 6; x++) for (int z = c[1]; z <= c[1] + 6; z++) for (int y = 1; y <= 15; y++) {
                p.set(x, y, z, y <= 2 ? PLINTH : y % 6 == 0 ? BAND : BODY);
            }
            facadeWindows(p, c[0], c[0] + 6, c[1], c[1] + 6, 4, 14);
            spire(p, c[0] + 2, c[1] + 2, 3, 16, 10, false);
        }
    }

    /** The gatehouse over the avenue: a tall pointed arch, a portcullis edge, flanking obelisks, signs. */
    private static void gate(Painter p) {
        int x0 = 46, x1 = 65, z0 = 0, z1 = 5;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = 1; y <= 16; y++)
            p.set(x, y, z, y <= 2 ? PLINTH : y % 6 == 0 ? BAND : BODY);
        facadeWindows(p, x0, x1, z0, z1, 9, 15);
        // The arch: six wide, pointed, through the whole depth.
        for (int z = z0; z <= z1; z++) {
            p.air(52, 1, z, 59, 8, z);
            p.air(53, 9, z, 58, 9, z);
            p.air(54, 10, z, 57, 10, z);
            p.air(55, 11, z, 56, 11, z);
        }
        for (int x = 52; x <= 59; x++) p.set(x, 0, 0, Blocks.SMOOTH_STONE);
        p.fill(52, 0, 1, 59, 0, 5, Blocks.SMOOTH_STONE);
        // The raised portcullis: its teeth show under the arch's crown.
        for (int x = 54; x <= 57; x++) p.set(x, 10, 2, Blocks.IRON_BARS);
        for (int x = 53; x <= 58; x++) p.set(x, 9, 2, Blocks.IRON_BARS);
        p.set(55, 11, 2, Blocks.IRON_BARS);
        p.set(56, 11, 2, Blocks.IRON_BARS);
        for (int z = z0; z <= z1; z += z1) {
            p.set(51, 8, z, Blocks.CHISELED_SANDSTONE);
            p.set(60, 8, z, Blocks.CHISELED_SANDSTONE);
        }
        spire(p, 47, 1, 3, 17, 16, false);
        spire(p, 62, 1, 3, 17, 16, false);
        p.sign(50, 3, -1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "EN FAMILY", "ESTATE", "Business by", "appointment.");
        p.sign(61, 3, -1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "Cleaners and", "partners only", "past the", "plaza.");
        p.lantern(51, 4, -1, false);
        p.set(51, 3, -1, Blocks.SANDSTONE_WALL);
        p.lantern(60, 4, -1, false);
        p.set(60, 3, -1, Blocks.SANDSTONE_WALL);
    }

    /**
     * The great draped figure before the walls [CANON: it stands in the "EN'S MANOR" panel; what it is, is never
     * said]. A ribbed cone of tuff on a round plinth, a pale skull face near the top under its hood.
     */
    private static void statue(Painter p, int cx, int cz) {
        for (int x = cx - 5; x <= cx + 5; x++) for (int z = cz - 5; z <= cz + 5; z++) {
            double d = Math.hypot(x - cx, z - cz);
            if (d <= 5.2) p.set(x, 1, z, d > 4.2 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
        }
        for (int y = 2; y <= 17; y++) {
            double r = 4.2 * (1 - (y - 2) / 17.0);
            for (int x = cx - 5; x <= cx + 5; x++) for (int z = cz - 5; z <= cz + 5; z++) {
                double d = Math.hypot(x - cx, z - cz);
                if (d > r + 0.3) continue;
                boolean rib = Math.floorMod((int) Math.round(Math.atan2(z - cz, x - cx) * 6 / Math.PI), 2) == 0;
                p.set(x, y, z, y % 3 == 0 ? Blocks.TUFF_BRICKS : rib ? Blocks.POLISHED_TUFF : Blocks.TUFF);
            }
        }
        p.set(cx, 18, cz, Blocks.POLISHED_TUFF);
        p.set(cx, 14, cz - 2, Blocks.BONE_BLOCK);
        p.set(cx, 13, cz - 2, Blocks.SKELETON_SKULL.defaultBlockState());
        p.set(cx, 15, cz - 2, Blocks.TUFF_BRICKS);
    }

    private static void lamps(Painter p) {
        for (int z = 8; z <= 48; z += 8) for (int x : new int[]{50, 61}) lampPost(p, x, z);
        for (int z = 44; z <= 104; z += 10) { lampPost(p, 26, z); lampPost(p, 83, z); }
        for (int x = 30; x <= 80; x += 10) lampPost(p, x, 104);
        for (int x = 8; x <= 104; x += 12) if (x < 44 || x > 67) lampPost(p, x, 36);
    }

    static void lampPost(Painter p, int x, int z) {
        p.set(x, 1, z, Blocks.POLISHED_ANDESITE);
        p.fill(x, 2, z, x, 3, z, Blocks.DARK_OAK_FENCE);
        p.lantern(x, 4, z, false);
    }

    // ------------------------------------------------------------ the palace

    private static void palace(Painter p) {
        for (int i = 0; i < TIERS.length; i++) tier(p, TIERS[i], i);
        // The atrium: open through both lower tiers.
        p.air(AX0, 1, AZ0, AX1, ATOP, AZ1);
        p.fill(AX0, 0, AZ0, AX1, 0, AZ1, Blocks.POLISHED_DIORITE);
        for (int x = AX0; x <= AX1; x++) for (int z = AZ0; z <= AZ1; z++)
            if ((x + z) % 4 == 0) p.set(x, 0, z, Blocks.POLISHED_BLACKSTONE);
        ground(p);
        upperFloors(p);
        stairs(p);
        galleries(p);
        atriumCentre(p);
        // The front: the main door and its two obelisks.
        for (int x = 53; x <= 58; x++) for (int y = 1; y <= 8; y++) p.set(x, y, 52, Blocks.AIR);
        p.air(54, 9, 52, 57, 9, 52);
        p.air(55, 10, 52, 56, 10, 52);
        p.fill(52, 1, 51, 52, 9, 51, BAND);
        p.fill(59, 1, 51, 59, 9, 51, BAND);
        p.fill(52, 10, 51, 59, 11, 51, BAND);
        p.set(55, 12, 51, Blocks.CHISELED_SANDSTONE);
        p.set(56, 12, 51, Blocks.CHISELED_SANDSTONE);
        spire(p, 46, 48, 3, 1, 38, true);
        spire(p, 63, 48, 3, 1, 38, true);
        // Spires on the terraces and the great spire on top.
        int[][] t1 = {{31, 53}, {78, 53}, {31, 100}, {78, 100}};
        for (int[] s : t1) spire(p, s[0], s[1], 3, 25, 26, false);
        int[][] t2 = {{37, 59}, {72, 59}, {37, 94}, {72, 94}};
        for (int[] s : t2) spire(p, s[0], s[1], 3, 43, 22, false);
        int[][] t3 = {{43, 65}, {66, 65}, {66, 88}};
        for (int[] s : t3) spire(p, s[0], s[1], 3, 61, 17, false);
        greatSpire(p, 53, 75, 73);
        chimneys(p);
        EnPalaceTop.paint(p);
    }

    /** One tier: pale walls with bands at every floor, rows of small dark windows, pilasters, ducts; floors inside. */
    private static void tier(Painter p, int[] t, int index) {
        int x0 = t[0], x1 = t[1], z0 = t[2], z1 = t[3], y0 = t[4], top = t[5];
        for (int y = y0; y <= top; y++) {
            for (int x = x0; x <= x1; x++) { p.set(x, y, z0, facade(x - x0, y, x1 - x0, index)); p.set(x, y, z1, facade(x - x0, y, x1 - x0, index)); }
            for (int z = z0 + 1; z < z1; z++) { p.set(x0, y, z, facade(z - z0, y, z1 - z0, index)); p.set(x1, y, z, facade(z - z0, y, z1 - z0, index)); }
        }
        p.air(x0 + 1, y0, z0 + 1, x1 - 1, top - 1, z1 - 1);
        // Floors inside on every floor line, and the deck on top.
        for (int y = y0 - 1; y < top; y++) if (y % 6 == 0 && y > 0) p.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, FLOOR);
        p.fill(x0, top, z0, x1, top, z1, BODY);
        // A continuous parapet, so no one steps off a terrace through a gap.
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++)
            if (x == x0 || x == x1 || z == z0 || z == z1) p.set(x, top + 1, z, (x + z) % 4 == 0 ? Blocks.CHISELED_SANDSTONE : Blocks.SANDSTONE_WALL);
        // Ducts along the sides and back, a storey below the deck, with collars [CANON: ducts in the panel].
        int dy = top - 2;
        for (int x = x0 + 1; x < x1; x++) p.set(x, dy, z1 + 1, x % 7 == 0 ? Painter.axis(Blocks.BIRCH_LOG, Direction.Axis.X)
                : Painter.axis(Blocks.STRIPPED_BIRCH_LOG, Direction.Axis.X));
        for (int z = z0 + 1; z < z1; z++) {
            BlockState duct = z % 7 == 0 ? Painter.axis(Blocks.BIRCH_LOG, Direction.Axis.Z) : Painter.axis(Blocks.STRIPPED_BIRCH_LOG, Direction.Axis.Z);
            p.set(x0 - 1, dy, z, duct);
            p.set(x1 + 1, dy, z, duct);
        }
    }

    /** The wall block at {@code along} of a face {@code len} long, at height y. */
    private static BlockState facade(int along, int y, int len, int tier) {
        if (y <= 2 && tier == 0) return PLINTH;
        if (y % 6 == 0) return BAND;
        if (along == 0 || along == len) return BAND;
        if (along % 9 == 0) return BAND;
        int r = Math.floorMod(y, 6);
        if ((r == 2 || r == 3) && along % 3 == 1 && along > 1 && along < len - 1) return WINDOW;
        return BODY;
    }

    /** Windows on a plain block (the wall towers and the gatehouse): two-high, every third column. */
    static void facadeWindows(Painter p, int x0, int x1, int z0, int z1, int y0, int y1) {
        for (int y = y0; y <= y1; y++) {
            int r = Math.floorMod(y, 6);
            if (r != 2 && r != 3) continue;
            for (int x = x0 + 2; x <= x1 - 2; x += 3) { p.set(x, y, z0, WINDOW); p.set(x, y, z1, WINDOW); }
            for (int z = z0 + 2; z <= z1 - 2; z += 3) { p.set(x0, y, z, WINDOW); p.set(x1, y, z, WINDOW); }
        }
    }

    /**
     * An obelisk spire [CANON: the manga's obelisks; the anime's dark spires]: a pale shaft with bands and slit windows,
     * a dark pointed cap, a needle and a copper finial, or a gold cross when {@code cross}.
     */
    static void spire(Painter p, int x0, int z0, int w, int y0, int h, boolean cross) {
        int top = y0 + h - 1;
        for (int y = y0; y <= top; y++) for (int i = 0; i < w; i++) for (int j = 0; j < w; j++) {
            boolean slit = (i == w / 2 && (j == 0 || j == w - 1) || j == w / 2 && (i == 0 || i == w - 1)) && Math.floorMod(y - y0, 6) == 3;
            p.set(x0 + i, y, z0 + j, slit ? WINDOW : Math.floorMod(y - y0, 5) == 4 ? BAND : BODY);
        }
        int y = top + 1;
        for (int s = w, k = 0; s >= 1; s -= 2, k++, y++) p.fill(x0 + k, y, z0 + k, x0 + k + s - 1, y, z0 + k + s - 1, DARK);
        int cx = x0 + w / 2, cz = z0 + w / 2;
        p.fill(cx, y, cz, cx, y + 2, cz, Blocks.DEEPSLATE_TILE_WALL);
        if (cross) cross(p, cx, y + 3, cz);
        else p.set(cx, y + 3, cz, Blocks.LIGHTNING_ROD);
    }

    private static void cross(Painter p, int x, int y, int z) {
        p.fill(x, y, z, x, y + 3, z, Blocks.GOLD_BLOCK);
        p.set(x - 1, y + 2, z, Blocks.GOLD_BLOCK);
        p.set(x + 1, y + 2, z, Blocks.GOLD_BLOCK);
    }

    /** The great spire on the top tier: a five-wide shaft with a gallery of arches, a tall dark cap, the gold cross. */
    private static void greatSpire(Painter p, int x0, int z0, int y0) {
        int top = y0 + 19;
        for (int y = y0; y <= top; y++) for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) {
            boolean edge = i == 0 || i == 4 || j == 0 || j == 4;
            boolean opening = edge && (i == 2 || j == 2) && y >= top - 4 && y <= top - 2;
            BlockState core = y == top - 5 || y == top ? BAND : Blocks.AIR.defaultBlockState();
            p.set(x0 + i, y, z0 + j, opening ? Blocks.AIR.defaultBlockState() : edge ? (y % 5 == 0 ? BAND : BODY) : core);
        }
        // Inside: a spiral stair round a post from the roof to the gallery (shroomlights in the post), the gallery's
        // openings railed, a door on the west face.
        int cx = x0 + 2, cz = z0 + 2, rise = top - 5 - y0;
        int[][] ring = {{-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}};
        for (int y = y0; y < top - 5; y++) p.set(cx, y, cz, (y - y0) % 4 == 3 ? Blocks.SHROOMLIGHT.defaultBlockState() : FLOOR);
        for (int k = 0; k < rise; k++) p.set(cx + ring[k % 8][0], y0 + k, cz + ring[k % 8][1], FLOOR);
        for (int k = rise - 3; k < rise; k++) p.set(cx + ring[k % 8][0], top - 5, cz + ring[k % 8][1], Blocks.AIR);
        p.air(x0, y0, cz, x0, y0 + 1, cz);
        for (int[] o : new int[][]{{2, 0}, {2, 4}, {0, 2}, {4, 2}}) p.set(x0 + o[0], top - 4, z0 + o[1], Blocks.DARK_OAK_FENCE);
        for (int[] c : new int[][]{{0, 0}, {4, 0}, {0, 4}, {4, 4}}) p.fill(x0 + c[0], top + 1, z0 + c[1], x0 + c[0], top + 3, z0 + c[1], DARK);
        int y = top + 1;
        p.fill(x0, y, z0, x0 + 4, y, z0 + 4, DARK);
        p.fill(x0 + 1, y + 1, z0 + 1, x0 + 3, y + 2, z0 + 3, DARK);
        p.fill(x0 + 2, y + 3, z0 + 2, x0 + 2, y + 4, z0 + 2, DARK);
        p.fill(x0 + 2, y + 5, z0 + 2, x0 + 2, y + 6, z0 + 2, Blocks.DEEPSLATE_TILE_WALL);
        cross(p, x0 + 2, y + 7, z0 + 2);
        p.lantern(x0 + 2, top - 4, z0 + 2, false);
    }

    /** Chimney stacks on the decks with smoke drifting out [CANON: smoke in the panel]. */
    private static void chimneys(Painter p) {
        int[][] stacks = {{40, 25, 55}, {70, 25, 100}, {33, 25, 76}, {46, 43, 61}, {63, 43, 94}, {44, 61, 78}};
        for (int[] s : stacks) {
            p.fill(s[0], s[1], s[2], s[0] + 1, s[1] + 3, s[2] + 1, BAND);
            p.set(s[0], s[1] + 3, s[2], Blocks.HAY_BLOCK);
            p.set(s[0], s[1] + 4, s[2], Blocks.CAMPFIRE);
            p.set(s[0] + 1, s[1] + 4, s[2] + 1, Blocks.CUT_SANDSTONE_SLAB);
        }
    }

    // ------------------------------------------------------------ the palace inside

    /** The ground floor: vestibule, guardroom, bookings office, kitchens, dining hall, En's reception room, study. */
    private static void ground(Painter p) {
        int y = 1, h = 5;
        BlockState wall = BODY;
        // Partitions.
        p.fill(49, y, 53, 49, h, 63, wall);
        p.fill(62, y, 53, 62, h, 63, wall);
        p.fill(31, y, 63, 48, h, 63, wall);
        p.fill(63, y, 63, 80, h, 63, wall);
        p.fill(43, y, 64, 43, h, 91, wall);
        p.fill(68, y, 64, 68, h, 91, wall);
        p.fill(31, y, 92, 80, h, 92, wall);
        p.fill(43, y, 93, 43, h, 102, wall);
        p.fill(68, y, 93, 68, h, 102, wall);
        // Doorways.
        doorway(p, 49, 58, true);
        doorway(p, 62, 58, true);
        doorway(p, 38, 63, false);
        doorway(p, 73, 63, false);
        doorway(p, 43, 70, true);
        doorway(p, 43, 85, true);
        doorway(p, 68, 70, true);
        doorway(p, 68, 85, true);
        doorway(p, 37, 92, false);
        doorway(p, 74, 92, false);
        p.air(54, y, 92, 57, 4, 92);
        p.set(54, 4, 92, BAND);
        p.set(57, 4, 92, BAND);
        doorway(p, 43, 97, true);
        doorway(p, 68, 97, true);
        p.fill(31, 0, 53, 80, 0, 63, Blocks.POLISHED_DIORITE);
        p.fill(31, 0, 64, 42, 0, 102, Blocks.POLISHED_ANDESITE);
        p.fill(69, 0, 64, 80, 0, 102, Blocks.POLISHED_ANDESITE);
        p.fill(44, 0, 93, 67, 0, 102, Blocks.RED_NETHER_BRICKS);

        // Vestibule: a red runner from the door to the atrium, benches, the house rule on the wall.
        p.fill(54, 1, 53, 57, 1, 63, Blocks.RED_CARPET);
        for (int z = 55; z <= 61; z += 3) {
            p.set(51, 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
            p.set(60, 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
        }
        p.sign(53, 3, 53, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, "THE EN FAMILY", "Mind your", "manners.", "Or else: mushrooms.");

        // Guardroom (the goons): bunks, a table of cards, weapon racks [CANON: the family's goons live here].
        for (int x = 32; x <= 46; x += 3) p.bed(x, 1, 54, Direction.NORTH, Blocks.WHITE_BED);
        p.set(36, 1, 59, Blocks.DARK_OAK_FENCE);
        p.set(36, 2, 59, Blocks.DARK_OAK_PRESSURE_PLATE);
        p.set(35, 1, 59, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
        p.set(37, 1, 59, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
        p.chest(31, 1, 61, Direction.EAST, GOONS);
        p.set(31, 1, 60, Blocks.BARREL);
        p.set(46, 1, 61, Painter.facing(Blocks.SMITHING_TABLE, Direction.NORTH));

        // Bookings office: a counter, lecterns, ledgers [CANON: entrepreneurs come to sell to the family].
        for (int x = 64; x <= 78; x++) p.set(x, 1, 58, x == 71 ? Blocks.AIR.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState());
        p.set(66, 2, 58, Painter.facing(Blocks.LECTERN, Direction.NORTH));
        p.set(75, 2, 58, Blocks.CANDLE);
        for (int x = 64; x <= 79; x += 3) p.set(x, 1, 61, Blocks.BOOKSHELF);
        p.chest(79, 1, 54, Direction.WEST, BOOKINGS);

        // Kitchens.
        for (int z = 65; z <= 90; z += 2) p.set(31, 1, z, z % 4 == 1 ? Painter.facing(Blocks.SMOKER, Direction.EAST) : Painter.facing(Blocks.FURNACE, Direction.EAST));
        p.fill(35, 1, 68, 35, 1, 86, Blocks.SMOOTH_STONE_SLAB);
        p.fill(38, 1, 68, 38, 1, 86, Blocks.SMOOTH_STONE_SLAB);
        for (int z = 68; z <= 86; z += 6) { p.set(35, 2, z, Blocks.CAULDRON); p.set(38, 2, z + 2, Blocks.CANDLE); }
        p.barrel(42, 1, 66, Direction.WEST, KITCHEN);
        p.barrel(42, 1, 89, Direction.WEST, TownLoot.PANTRY);
        p.chest(32, 1, 91, Direction.NORTH, KITCHEN);

        // Dining hall: one long table, chairs both sides, candles.
        p.fill(74, 1, 67, 75, 1, 88, Blocks.DARK_OAK_PLANKS);
        p.fill(74, 2, 67, 75, 2, 88, Blocks.WHITE_CARPET);
        for (int z = 68; z <= 87; z += 2) {
            p.set(72, 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
            p.set(77, 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
            if (z % 6 == 2) p.set(74, 3, z, Blocks.CANDLE);
        }
        p.set(74, 1, 89, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
        p.set(75, 1, 89, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));

        // En's reception room: a raised dais and a throne-like chair, red and gold, mushrooms everywhere [CANON: En's
        // throne-like chair and mushroom décor].
        p.fill(52, 1, 99, 59, 1, 102, Blocks.POLISHED_BLACKSTONE_BRICKS);
        p.fill(54, 1, 97, 57, 1, 98, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.SOUTH, false));
        p.set(55, 2, 101, Painter.stair(Blocks.CRIMSON_STAIRS, Direction.NORTH, false));
        p.set(56, 2, 101, Painter.stair(Blocks.CRIMSON_STAIRS, Direction.NORTH, false));
        p.fill(55, 2, 102, 56, 4, 102, Blocks.CRIMSON_PLANKS);
        p.set(55, 5, 102, Blocks.GOLD_BLOCK);
        p.set(56, 5, 102, Blocks.GOLD_BLOCK);
        p.set(54, 2, 101, Painter.stair(Blocks.CRIMSON_STAIRS, Direction.EAST, false));
        p.set(57, 2, 101, Painter.stair(Blocks.CRIMSON_STAIRS, Direction.WEST, false));
        p.fill(54, 1, 93, 57, 1, 96, Blocks.RED_CARPET);
        for (int x = 45; x <= 66; x += 3) {
            p.set(x, 1, 102, Blocks.POTTED_RED_MUSHROOM);
            p.set(x, 4, 102, Painter.facing(Blocks.RED_WALL_BANNER, Direction.NORTH));
        }
        for (int[] m : new int[][]{{46, 95}, {65, 95}, {46, 100}, {65, 100}}) {
            p.fill(m[0], 1, m[1], m[0], 3, m[1], Blocks.MUSHROOM_STEM);
            p.set(m[0], 4, m[1], Blocks.RED_MUSHROOM_BLOCK);
        }
        p.sign(58, 3, 102, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "Petitions to", "the Boss.", "Kneel, then", "speak.");

        // The back corners: a strongroom and En's private study.
        for (int x = 31; x <= 42; x += 2) p.barrel(x, 1, 102, Direction.NORTH, x % 4 == 1 ? STRONGROOM : TownLoot.WORKSHOP);
        p.chest(42, 1, 94, Direction.WEST, STRONGROOM);
        for (int x = 69; x <= 80; x++) p.set(x, 1, 102, Blocks.BOOKSHELF);
        for (int x = 69; x <= 80; x++) p.set(x, 2, 102, Blocks.BOOKSHELF);
        p.set(74, 1, 97, Painter.facing(Blocks.LECTERN, Direction.SOUTH));
        p.set(75, 1, 97, Blocks.DARK_OAK_PLANKS);
        p.set(75, 2, 97, Blocks.POTTED_BROWN_MUSHROOM);
        p.chest(80, 1, 94, Direction.WEST, PRIVATE);

        lights(p, 31, 80, 53, 102, 5);
    }

    private static void doorway(Painter p, int x, int z, boolean alongZ) {
        doorway(p, x, 0, z, alongZ);
    }

    /** A two-wide, three-high opening in a partition standing on the floor at y {@code f}. */
    private static void doorway(Painter p, int x, int f, int z, boolean alongZ) {
        if (alongZ) p.air(x, f + 1, z, x, f + 3, z + 1);
        else p.air(x, f + 1, z, x + 1, f + 3, z);
    }

    /** The storeys above: officers' quarters, the film room and library, the stores, the ballroom, guest rooms. */
    private static void upperFloors(Painter p) {
        // Storey 1 (floor y 6): the officers' quarters [CANON: the top officers live in the mansion].
        int f = 6;
        for (int z = 55; z <= 100; z += 5) {
            p.bed(32, f + 1, z, Direction.WEST, Blocks.RED_BED);
            p.chest(31, f + 1, z + 2, Direction.EAST, z % 10 == 5 ? OFFICERS : TownLoot.HOUSE);
            p.bed(79, f + 1, z, Direction.EAST, Blocks.BLUE_BED);
            p.chest(80, f + 1, z + 2, Direction.WEST, z % 10 == 0 ? OFFICERS : TownLoot.HOUSE);
        }
        for (int x = 34; x <= 77; x += 6) { p.set(x, f + 1, 54, Blocks.BOOKSHELF); p.set(x, f + 1, 101, Blocks.BOOKSHELF); }

        // Storey 2 (floor y 12): the film room on the east side [CANON: En makes a film about his youth in Hell], and the
        // library on the west.
        f = 12;
        p.fill(69, f + 1, 64, 69, f + 5, 91, BODY);
        doorway(p, 69, f, 77, true);
        p.fill(70, f + 1, 64, 80, f + 5, 64, BODY);
        p.fill(70, f + 1, 91, 80, f + 5, 91, BODY);
        p.fill(80, f + 2, 70, 80, f + 5, 85, Blocks.WHITE_WOOL);
        for (int x = 72; x <= 78; x += 2) for (int z = 67; z <= 88; z++)
            if (z != 77 && z != 78) p.set(x, f + 1, z, Painter.stair(Blocks.CRIMSON_STAIRS, Direction.WEST, false));
        p.set(70, f + 3, 72, Painter.facing(Blocks.DISPENSER, Direction.EAST));
        p.fill(70, f + 1, 72, 70, f + 2, 72, Blocks.DARK_OAK_FENCE);
        p.sign(70, f + 3, 76, Blocks.DARK_OAK_WALL_SIGN, Direction.EAST, "TONIGHT:", "MY YOUTH", "IN HELL", "dir. En");
        for (int z = 64; z <= 91; z++) for (int y = f + 1; y <= f + 4; y++) if (z % 4 != 0) p.set(31, y, z, Blocks.BOOKSHELF);
        for (int z = 66; z <= 89; z += 6) { p.set(36, f + 1, z, Blocks.DARK_OAK_PLANKS); p.set(36, f + 2, z, Blocks.CANDLE); p.set(37, f + 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.WEST, false)); }
        p.chest(32, f + 1, 90, Direction.EAST, TownLoot.STUDY);

        // Storey 3 (floor y 18): the family's stores [CANON: storage buildings and rooms].
        f = 18;
        for (int x = 32; x <= 79; x += 4) for (int z : new int[]{54, 101}) {
            p.barrel(x, f + 1, z, z == 54 ? Direction.SOUTH : Direction.NORTH, x % 8 == 0 ? TownLoot.WORKSHOP : TownLoot.PANTRY);
            p.set(x, f + 2, z, Blocks.BARREL);
        }

        // Tier 2, floor y 24: the ballroom [CANON: the family's festivities], doors out to the terraces.
        f = 24;
        for (int[] d : new int[][]{{55, 58}, {56, 58}, {55, 97}, {56, 97}, {36, 77}, {36, 78}, {75, 77}, {75, 78}}) p.air(d[0], f + 1, d[1], d[0], f + 2, d[1]);
        for (int x = 38; x <= 73; x++) for (int z : new int[]{60, 95}) if (x % 3 == 0) p.set(x, f + 1, z, Blocks.POTTED_RED_MUSHROOM);
        // Floors y 30 and 36: guest rooms.
        for (f = 30; f <= 36; f += 6) for (int z = 61; z <= 94; z += 6) {
            p.bed(38, f + 1, z, Direction.WEST, Blocks.WHITE_BED);
            p.bed(73, f + 1, z, Direction.EAST, Blocks.WHITE_BED);
            p.set(37, f + 1, z + 2, Blocks.BARREL);
            p.set(74, f + 1, z + 2, Blocks.BARREL);
        }
        // Tier 3 (floors y 42 and 48): an empty hall of pillars over the atrium, still lit.
        for (int x = 48; x <= 66; x += 6) for (int z = 67; z <= 85; z += 6) p.fill(x, 43, z, x, 47, z, BAND);

        for (int fl = 6; fl <= 36; fl += 6) {
            int[] t = fl < 24 ? TIERS[0] : TIERS[1];
            lights(p, t[0] + 1, t[1] - 1, t[2] + 1, t[3] - 1, fl + 5);
        }
        lights(p, TIERS[2][0] + 1, TIERS[2][1] - 1, TIERS[2][2] + 1, TIERS[2][3] - 1, 47);
        lights(p, TIERS[2][0] + 1, TIERS[2][1] - 1, TIERS[2][2] + 1, TIERS[2][3] - 1, 53);
        lights(p, TIERS[2][0] + 1, TIERS[2][1] - 1, TIERS[2][2] + 1, TIERS[2][3] - 1, 59);
        lights(p, TIERS[3][0] + 1, TIERS[3][1] - 1, TIERS[3][2] + 1, TIERS[3][3] - 1, 65);
        lights(p, TIERS[3][0] + 1, TIERS[3][1] - 1, TIERS[3][2] + 1, TIERS[3][3] - 1, 71);
    }

    /** Hanging lanterns under a ceiling, every six blocks, wherever there is a ceiling above to hang from. */
    private static void lights(Painter p, int x0, int x1, int z0, int z1, int y) {
        for (int x = x0 + 2; x <= x1; x += 6) for (int z = z0 + 2; z <= z1; z += 6) {
            boolean atrium = x >= AX0 && x <= AX1 && z >= AZ0 && z <= AZ1 && y <= ATOP;
            if (atrium) continue;
            p.lantern(x, y, z, true);
        }
    }

    /**
     * The atrium's stairs: a flight per storey up its west side, from the paving to the hall over the atrium. Even
     * storeys climb south, odd ones north, so the flights never stack in each other's headroom.
     */
    private static void stairs(Painter p) {
        for (int k = 0; k * 6 <= 54; k++) {
            int f = k * 6;
            boolean south = k % 2 == 0;
            int zs = south ? 66 : 89;
            for (int i = 0; i < 6; i++) {
                int z = south ? zs + i : zs - i;
                for (int x = AX0; x <= AX0 + 1; x++) {
                    p.set(x, f + 1 + i, z, Painter.stair(Blocks.DARK_OAK_STAIRS, south ? Direction.SOUTH : Direction.NORTH, false));
                    if (i <= 4) p.air(x, f + 6, z, x, f + 6, z);
                }
            }
            // A rail on the atrium side of every step, and rails closing the void past the top and before the foot.
            for (int i = 0; i < 6; i++) if (f + 2 + i <= 60) p.set(AX0 + 2, f + 2 + i, south ? zs + i : zs - i, Blocks.DARK_OAK_FENCE);
            int past = south ? zs + 6 : zs - 6, before = south ? zs - 1 : zs + 1;
            for (int x = AX0; x <= AX0 + 2; x++) {
                if (f + 7 <= 60) p.set(x, f + 7, past, Blocks.DARK_OAK_FENCE);
                if (f > 0) p.set(x, f + 1, before, Blocks.DARK_OAK_FENCE);
            }
        }
    }

    /** Galleries round the atrium on every storey: the floor's edge, a dark oak railing with gaps at the flights. */
    private static void galleries(Painter p) {
        for (int f = 6; f <= 36; f += 6) {
            for (int x = AX0 - 1; x <= AX1 + 1; x++) for (int z = AZ0 - 1; z <= AZ1 + 1; z++) {
                boolean ring = x == AX0 - 1 || x == AX1 + 1 || z == AZ0 - 1 || z == AZ1 + 1;
                if (!ring) continue;
                int m = f / 6;
                boolean gap = x == AX0 - 1 && (m % 2 == 0 ? z == 66 || z == 84 : z == 71 || z == 89);
                p.set(x, f, z, FLOOR);
                p.set(x, f + 1, z, gap ? Blocks.AIR.defaultBlockState() : Blocks.DARK_OAK_FENCE.defaultBlockState());
            }
        }
    }

    /** The atrium's centrepiece: a giant mushroom in a pool, chandeliers hanging from the ceiling. */
    private static void atriumCentre(Painter p) {
        int cx = 56, cz = 78;
        for (int x = cx - 4; x <= cx + 4; x++) for (int z = cz - 4; z <= cz + 4; z++) {
            int d = Math.max(Math.abs(x - cx), Math.abs(z - cz));
            if (d == 4) p.set(x, 1, z, Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
            else if (d < 4) { p.set(x, -1, z, Blocks.POLISHED_BLACKSTONE_BRICKS); p.set(x, 0, z, Blocks.WATER); }
        }
        p.fill(cx, 0, cz, cx, 10, cz, Blocks.MUSHROOM_STEM);
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            int d = Math.max(Math.abs(dx), Math.abs(dz));
            if (d == 4 && Math.abs(dx) == Math.abs(dz)) continue;
            p.set(cx + dx, d == 4 ? 10 : d == 3 ? 11 : 12, cz + dz, Blocks.RED_MUSHROOM_BLOCK);
        }
        for (int[] c : new int[][]{{50, 70}, {62, 70}, {50, 86}, {62, 86}, {56, 78}}) {
            int low = c[0] == 56 ? 24 : 28;
            p.fill(c[0], low + 1, c[1], c[0], ATOP, c[1], Blocks.CHAIN);
            p.lantern(c[0], low, c[1], true);
            for (Direction d : Direction.Plane.HORIZONTAL) p.lantern(c[0] + d.getStepX(), low + 1, c[1] + d.getStepZ(), false);
            p.set(c[0], low + 1, c[1], Blocks.CHAIN);
        }
    }

    // ------------------------------------------------------------ lanes and the En Family Door

    /** The west row: cafés, houses and shops facing east onto the west lane [CANON: houses, cafés]. */
    private static void westRow(Painter p) {
        String[] row = {"eatery", "townhouse", "mask_shop", "smoke_parlor", "townhouse", "clinic"};
        int z = 41;
        for (String id : row) {
            var spec = TownCatalog.spec(id);
            if (z + spec.w() - 1 > 104) break;
            SorcererBuildings.paint(id, sub(p, 22 - spec.d(), z, spec.w(), spec.d(), 1, z));
            z += spec.w() + 2;
        }
    }

    /** The east row: the goons' boarding house, a workshop and a tenement, facing west onto the east lane. */
    private static void eastRow(Painter p) {
        String[] row = {"boarding_house", "repair_workshop"};
        int z = 41;
        for (String id : row) {
            var spec = TownCatalog.spec(id);
            SorcererBuildings.paint(id, sub(p, 88, z, spec.w(), spec.d(), 3, z * 7L));
            z += spec.w() + 2;
        }
        var ten = TownCatalog.spec("tenement");
        SorcererBuildings.paint("tenement", sub(p, 88, 67, ten.w(), ten.d(), 3, 67 * 7L));
        var spec = TownCatalog.spec("townhouse");
        SorcererBuildings.paint("townhouse", sub(p, 88, 96, spec.w(), spec.d(), 3, 96 * 7L));
    }

    /**
     * The En Family Door [CANON: the family's own artificial door to the Hole, for members who can't make their own,
     * guarded and timetabled by goons]. A small pale gatehouse on the east lane: an arched entrance, the door on a dais,
     * the guards' desk with the booking ledger, the timetable board, benches for those waiting [RECON].
     */
    private static void enFamilyDoor(Painter p, int x0, int x1, int z0, int z1) {
        p.air(x0, 1, z0, x1, 12, z1);
        for (int y = 1; y <= 9; y++) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            if (edge) p.set(x, y, z, y <= 2 ? PLINTH : y == 6 || y == 9 ? BAND : BODY);
        }
        p.fill(x0, 10, z0, x1, 10, z1, BAND);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++)
            if ((x == x0 || x == x1 || z == z0 || z == z1) && (x + z) % 2 == 0) p.set(x, 11, z, Blocks.SANDSTONE_WALL);
        facadeWindows(p, x0, x1, z0, z1, 7, 8);
        p.fill(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, Blocks.POLISHED_DIORITE);
        // The entrance arch on the lane (west).
        p.air(x0, 1, EN_DOOR_Z - 1, x0, 4, EN_DOOR_Z + 1);
        p.set(x0, 4, EN_DOOR_Z - 1, BAND);
        p.set(x0, 4, EN_DOOR_Z + 1, BAND);
        p.sign(x0 - 1, 6, EN_DOOR_Z, Blocks.DARK_OAK_WALL_SIGN, Direction.WEST, "EN FAMILY", "DOOR", "To the Hole.", "Family only.");
        // The door on its dais, in a dark frame.
        int dx = EN_DOOR_X, dz = EN_DOOR_Z;
        p.fill(dx - 1, 0, dz - 2, dx + 1, 0, dz + 2, Blocks.POLISHED_BLACKSTONE_BRICKS);
        p.fill(dx, 1, dz - 1, dx, 3, dz - 1, Blocks.POLISHED_BLACKSTONE_BRICKS);
        p.fill(dx, 1, dz + 1, dx, 3, dz + 1, Blocks.POLISHED_BLACKSTONE_BRICKS);
        p.set(dx, 3, dz, Blocks.CHISELED_POLISHED_BLACKSTONE);
        p.set(dx, 4, dz, Blocks.RED_MUSHROOM_BLOCK);
        p.door(dx, 1, dz, RealmDoors.SORCERERS_DOOR.get(), Direction.WEST, false);
        p.lantern(dx, 4, dz - 1, false);
        p.lantern(dx, 4, dz + 1, false);
        // The guards' desk and the booking ledger; the timetable board.
        p.fill(x0 + 2, 1, z0 + 2, x0 + 4, 1, z0 + 2, Blocks.DARK_OAK_PLANKS);
        p.set(x0 + 3, 2, z0 + 2, Painter.facing(Blocks.LECTERN, Direction.NORTH));
        p.set(x0 + 3, 1, z0 + 3, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
        p.sign(x0 + 3, 3, z0 + 1, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, "TIMETABLE", "Morning 06-09", "Noon 12-14", "Dusk 18-20");
        p.sign(x0 + 5, 3, z0 + 1, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, "Outside the", "slots the door", "stays shut.", "Ask the doorman.");
        for (int x = x0 + 2; x <= x0 + 5; x++) p.set(x, 1, z1 - 2, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
        p.barrel(x1 - 1, 1, z0 + 1, Direction.WEST, GOONS);
        p.set(x1 - 1, 1, z1 - 1, Blocks.BARREL);
        p.lantern(x0 + 3, 9, z0 + 6, true);
        p.lantern(x1 - 3, 9, z1 - 3, true);
    }
}
