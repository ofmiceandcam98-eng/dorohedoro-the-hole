package com.dorohedoro.hole.worldgen.sorcerer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The city inside En's Mansion's outer wall, round the walled inner ward (city coordinates, {@link EnMansion#CITY}
 * square; the inner ward starts {@link EnMansion#RING} in).
 * <ul>
 *   <li>[CANON] The mansion is "absolutely massive", easily holding a large city: hundreds of small houses, cafés,
 *       parks and storage buildings, and the residences of every family member down to the goons. Entrepreneurs of the
 *       Magic User World gather there to sell to the family.</li>
 *   <li>[CANON] The Blue Night Festival comes every four years for three days: carnival game tents, shows and food
 *       stands go up on the estate; partners sign their contracts in the Black House.</li>
 *   <li>[RECON] The plan: an outer wall with towers and one great gate; a ring street and an inner boulevard, both
 *       lined with the Sorcerers' World's own houses, shops, eateries and workshops; the festival ground on the far
 *       side, standing ready between festivals, with the Black House on it.</li>
 * </ul>
 * Depth {@code d} below is the distance from the city's nearest edge: the wall at 0-1, an alley at 2-3, the outer row
 * of buildings at 4-16, the ring street at 17-25, the inner row at 26-38, the boulevard at 39-47, the inner ward's wall.
 * Along each side, positions are measured from the city's centre line {@code C}.
 */
final class EnCity {
    private EnCity() {}

    static final int N = EnMansion.CITY - 1, C = EnMansion.CITY / 2;
    private static final int GATE0 = C - 12, GATE1 = C + 11, FAIR0 = C - 50, FAIR1 = C + 49;
    private static final BlockState BODY = EnMansion.BODY, BAND = EnMansion.BAND, PLINTH = EnMansion.PLINTH, PAVE = EnMansion.PAVE;
    private static final BlockState WINDOW = EnMansion.WINDOW;

    /** The town buildings of the rows, in the order they come up (hashed per slot). */
    private static final String[] MIX = {"townhouse", "eatery", "tenement", "crooked_house", "mask_shop", "townhouse", "boarding_house",
            "smoke_parlor", "repair_workshop", "townhouse", "clinic", "courtyard", "tenement", "market_stalls", "crooked_house",
            "mushroom_villa", "townhouse", "herb_garden", "repair_workshop", "sorcerer_manor"};

    static void paint(Painter c) {
        int[] r = range(c);
        c.air(0, 1, 0, N, EnMansion.HEIGHT, N);
        for (int x = r[0]; x <= r[1]; x++) for (int z = r[2]; z <= r[3]; z++) {
            if (inner(x, z)) continue;
            c.set(x, 0, z, ground(x, z));
            c.foundation(x, z, -1, Blocks.STONE.defaultBlockState());
        }
        avenue(c);
        rows(c);
        blueNight(c);
        wall(c);
        gate(c);
        lamps(c);
        c.goon(C - 6, 1, 10, "guard");
        c.goon(C + 5, 1, 10, "guard");
    }

    /** The columns of the city inside the box being painted: x0, x1, z0, z1 (city coordinates). */
    private static int[] range(Painter c) {
        var b = c.sink().bounds();
        if (b == null) return new int[]{0, N, 0, N};
        return new int[]{Math.max(0, b.minX() - c.frame.minX()), Math.min(N, b.maxX() - c.frame.minX()),
                Math.max(0, b.minZ() - c.frame.minZ()), Math.min(N, b.maxZ() - c.frame.minZ())};
    }

    private static boolean inner(int x, int z) {
        int R = EnMansion.RING, S = EnMansion.SIZE;
        return x >= R && x < R + S && z >= R && z < R + S;
    }

    static int depth(int x, int z) {
        return Math.min(Math.min(x, z), Math.min(N - x, N - z));
    }

    private static int hash(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        return (h ^ h >>> 15) & 0x7fffffff;
    }

    /** The paving: the ring street and the boulevard kerbed in stone brick, the rest polished andesite with a brick fleck. */
    private static BlockState ground(int x, int z) {
        int d = depth(x, z), along = x + z;
        if (d >= 17 && d <= 25) {
            if (d == 17 || d == 25) return PLINTH;
            if (d == 21 && along % 6 == 0) return Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
            return Blocks.SMOOTH_STONE.defaultBlockState();
        }
        if (d >= 39) {
            if (d == 39 || d == 47) return PLINTH;
            if (d == 43 && along % 3 == 0) return Blocks.POLISHED_DIORITE.defaultBlockState();
            return PAVE;
        }
        return (x + 2 * z) % 9 == 0 ? PLINTH : PAVE;
    }

    /** The approach from the great gate to the inner ward's gate, across both rings. */
    private static void avenue(Painter c) {
        c.fill(C - 4, 0, 0, C + 3, 0, 47, Blocks.SMOOTH_STONE);
        for (int z = 0; z <= 47; z++) { c.set(C - 5, 0, z, PLINTH); c.set(C + 4, 0, z, PLINTH); }
        for (int z = 2; z <= 46; z += 3) c.set(C - 1, 0, z, Blocks.CHISELED_STONE_BRICKS);
    }

    // ------------------------------------------------------------ the rows

    /**
     * Both rows on all four sides. Each side's outer row backs onto the wall and faces the ring street; its inner row
     * backs onto the boulevard and faces the ring street too. Lanes cut through the inner rows twice a side; the avenue
     * and the festival ground are left open.
     */
    private static void rows(Painter c) {
        int[] inwards = {2, 3, 0, 1}, outwards = {0, 1, 2, 3};
        for (int side = 0; side < 4; side++) for (int outer = 0; outer <= 1; outer++) {
            boolean o = outer == 1, ns = side % 2 == 0;
            int from = o ? (ns ? 4 : 26) : (ns ? 26 : 39), to = N - from;
            int u = from, slot = 0;
            while (u <= to) {
                String id = MIX[hash(side * 31 + outer, slot) % MIX.length];
                var spec = TownCatalog.spec(id);
                int end = u + spec.w() - 1;
                if (end > to) break;
                int skip = blocked(side, o, u, end);
                if (skip >= 0) { u = skip + 1; slot++; continue; }
                int dFront = o ? 16 : 26, dBack = o ? 16 - spec.d() + 1 : 26 + spec.d() - 1;
                int a = Math.min(dFront, dBack), b = Math.max(dFront, dBack);
                int minX, minZ;
                switch (side) {
                    case 0 -> { minX = u; minZ = a; }
                    case 1 -> { minX = N - b; minZ = u; }
                    case 2 -> { minX = u; minZ = N - b; }
                    default -> { minX = a; minZ = u; }
                }
                int facing = o ? inwards[side] : outwards[side];
                int sx = (facing & 1) == 0 ? spec.w() : spec.d(), sz = (facing & 1) == 0 ? spec.d() : spec.w();
                if (c.touches(minX, minZ, minX + sx - 1, minZ + sz - 1, 3)) {
                    Painter b2 = EnMansion.sub(c, minX, minZ, spec.w(), spec.d(), facing, side * 1000L + u * 7L + outer);
                    SorcererBuildings.paint(id, new Painter(b2.frame, b2.floorY, side * 7919L + u * 104729L + outer, new Thin(c.sink())));
                }
                u = end + 2 + hash(u, side) % 2;
                slot++;
            }
        }
    }

    /** The end of whatever the span [u0, u1] along a side's row runs into (the avenue, the fair, a lane), or -1. */
    private static int blocked(int side, boolean outer, int u0, int u1) {
        int[][] zones = side == 0 ? new int[][]{{GATE0, GATE1}} : side == 2 ? new int[][]{{FAIR0, FAIR1}} : new int[0][];
        for (int[] zn : zones) if (u1 >= zn[0] && u0 <= zn[1]) return zn[1];
        if (!outer) for (int[] lane : new int[][]{{60, 64}, {N - 64, N - 60}}) if (u1 >= lane[0] && u0 <= lane[1]) return lane[1];
        return -1;
    }

    /** The town buildings' own residents, thinned to one in three: the city is dense, and the rows are long. */
    private record Thin(Painter.Sink s) implements Painter.Sink {
        @Override public boolean inside(BlockPos pos) { return s.inside(pos); }
        @Override public void set(BlockPos pos, BlockState state) { s.set(pos, state); }
        @Override public BlockState get(BlockPos pos) { return s.get(pos); }
        @Override public void loot(BlockPos pos, ResourceKey<LootTable> table) { s.loot(pos, table); }
        @Override public void sign(BlockPos pos, String[] lines) { s.sign(pos, lines); }
        @Override public net.minecraft.world.level.levelgen.structure.BoundingBox bounds() { return s.bounds(); }
        @Override public void villager(BlockPos pos, VillagerProfession profession) {
            if (Math.floorMod(pos.getX() * 31 + pos.getZ() * 17, 3) == 0) s.villager(pos, profession);
        }
    }

    // ------------------------------------------------------------ the wall and the great gate

    /** The outer wall: two thick, twelve high, on a stone plinth, crenellated, with towers and spires. */
    private static void wall(Painter c) {
        for (int i = 0; i <= N; i++) for (int t = 0; t <= 1; t++) {
            for (int[] p : new int[][]{{i, t}, {i, N - t}, {t, i}, {N - t, i}}) {
                if (p[1] <= 1 && p[0] >= C - 4 && p[0] <= C + 3) continue;
                for (int y = 1; y <= 12; y++) c.set(p[0], y, p[1], y <= 2 ? PLINTH : y == 12 ? BAND : BODY);
                if (t == 0 && i % 2 == 0) c.set(p[0], 13, p[1], Blocks.SANDSTONE_WALL);
            }
        }
        int[] at = {0, 66, N - 72, N - 6};
        for (int side = 0; side < 4; side++) for (int a : at) {
            if (side == 0 && a >= GATE0 - 6 && a <= GATE1) continue;
            int x0 = side == 0 || side == 2 ? a : side == 1 ? N - 6 : 0;
            int z0 = side == 1 || side == 3 ? a : side == 2 ? N - 6 : 0;
            for (int x = x0; x <= x0 + 6; x++) for (int z = z0; z <= z0 + 6; z++) for (int y = 1; y <= 18; y++)
                c.set(x, y, z, y <= 2 ? PLINTH : y % 6 == 0 ? BAND : BODY);
            EnMansion.facadeWindows(c, x0, x0 + 6, z0, z0 + 6, 4, 17);
            EnMansion.spire(c, x0 + 2, z0 + 2, 3, 19, 10, false);
        }
    }

    /** The great gate in the north wall, on the avenue: a pointed arch eight wide, a raised portcullis, obelisks, signs. */
    private static void gate(Painter c) {
        int x0 = C - 10, x1 = C + 9, z0 = 0, z1 = 7;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = 1; y <= 20; y++)
            c.set(x, y, z, y <= 2 ? PLINTH : y % 6 == 0 ? BAND : BODY);
        EnMansion.facadeWindows(c, x0, x1, z0, z1, 13, 19);
        for (int z = z0; z <= z1; z++) {
            c.air(C - 4, 1, z, C + 3, 10, z);
            c.air(C - 3, 11, z, C + 2, 11, z);
            c.air(C - 2, 12, z, C + 1, 12, z);
            c.air(C - 1, 13, z, C, 13, z);
        }
        for (int x = C - 3; x <= C + 2; x++) c.set(x, 11, 3, Blocks.IRON_BARS);
        for (int x = C - 2; x <= C + 1; x++) c.set(x, 12, 3, Blocks.IRON_BARS);
        c.set(C - 1, 13, 3, Blocks.IRON_BARS);
        c.set(C, 13, 3, Blocks.IRON_BARS);
        for (int z = z0; z <= z1; z += z1) { c.set(C - 5, 10, z, Blocks.CHISELED_SANDSTONE); c.set(C + 4, 10, z, Blocks.CHISELED_SANDSTONE); }
        EnMansion.spire(c, x0 + 1, 1, 3, 21, 18, false);
        EnMansion.spire(c, x1 - 3, 1, 3, 21, 18, false);
        c.sign(C - 6, 4, -1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "EN'S MANSION", "The En Family", "welcomes its", "partners.");
        c.sign(C + 5, 4, -1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "Traders: the", "bookings office", "is in the", "palace.");
        for (int x : new int[]{C - 5, C + 4}) { c.set(x, 3, -1, Blocks.SANDSTONE_WALL); c.lantern(x, 4, -1, false); }
        c.lantern(C - 3, 10, 4, true);
        c.lantern(C + 2, 10, 4, true);
    }

    /** Lamp posts down the middle of the ring street and along the boulevard. */
    private static void lamps(Painter c) {
        for (int u = 12; u <= N - 12; u += 16) for (int[] p : new int[][]{{u, 21}, {u, N - 21}, {21, u}, {N - 21, u}}) {
            if (p[0] >= C - 5 && p[0] <= C + 4 && p[1] < 48) continue;
            EnMansion.lampPost(c, p[0], p[1]);
        }
        for (int u = 44; u <= N - 44; u += 12) for (int[] p : new int[][]{{u, 43}, {u, N - 43}, {43, u}, {N - 43, u}}) {
            if (p[0] >= C - 5 && p[0] <= C + 4 && p[1] < 48) continue;
            EnMansion.lampPost(c, p[0], p[1]);
        }
    }

    // ------------------------------------------------------------ the Blue Night festival ground

    /**
     * The festival ground on the south side [CANON: carnival game tents, shows and food stands; the Black House; RECON:
     * this standing set-up between festivals]. Blue and white tents for the games, a stage for the shows, food stands,
     * soul lanterns for the blue night, and the Black House where partners sign their contracts.
     */
    private static void blueNight(Painter c) {
        int zIn0 = N - 38, zIn1 = N - 26, zOut0 = N - 16, zOut1 = N - 4;
        for (int x = FAIR0; x <= FAIR1; x++) for (int z = zIn0; z <= N - 4; z++) {
            int d = depth(x, z);
            if (d >= 17 && d <= 25) continue;
            c.set(x, 0, z, (x + z) % 6 == 0 ? Blocks.CYAN_TERRACOTTA.defaultBlockState() : (x * 3 + z) % 11 == 0 ? PLINTH : PAVE);
        }
        // The stage, facing the street, its benches before it.
        stage(c, C - 8, C + 7, zIn0 + 1, zIn0 + 7);
        // Game tents either side.
        int t = 0;
        for (int x : new int[]{C - 47, C - 38, C - 29, C - 20, C + 13, C + 22, C + 31, C + 40}) tent(c, x, zIn0 + 2, t++ % 4);
        // Soul-lantern posts before the tents: the blue night.
        for (int x = FAIR0 + 3; x <= FAIR1 - 3; x += 6) if (x < C - 9 || x > C + 8) soulPost(c, x, zIn1 - 1);
        // The far side of the street: the food stands and the Black House.
        String[][] food = {{"SKEWERS", "Hot, on the", "stick."}, {"MUSHROOM", "STEW", "House recipe."}, {"ROAST", "ROACH", "Crunchy."},
                {"SWEET", "BUNS", "Fresh."}, {"COLD", "DRINKS", "Ice extra."}};
        int k = 0;
        for (int x : new int[]{C - 46, C - 39, C - 32, C - 25, C - 18, C + 13, C + 20, C + 27, C + 34, C + 41}) stand(c, x, zOut0 + 2, food[k++ % food.length]);
        for (int x : new int[]{C - 42, C - 28, C + 17, C + 31, C + 45}) picnic(c, x, zOut1 - 3);
        blackHouse(c, C - 10, C + 9, zOut0 + 1, zOut1 + 1);
        for (int x : new int[]{FAIR0 + 1, FAIR1 - 1}) {
            c.fill(x, 1, zIn1 + 1, x, 3, zIn1 + 1, BODY);
            c.set(x, 4, zIn1 + 1, BAND);
            c.sign(x, 2, zIn1 + 2, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, "BLUE NIGHT", "FESTIVAL", "Every four years,", "three nights.");
        }
        c.goon(C - 1, 2, zIn0 + 4, "guard");
        c.goon(C - 3, 1, zOut0, "guard");
    }

    private static void soulPost(Painter c, int x, int z) {
        c.set(x, 1, z, Blocks.POLISHED_BASALT);
        c.fill(x, 2, z, x, 3, z, Blocks.DARK_OAK_FENCE);
        c.soulLantern(x, 4, z, false);
    }

    /** The stage: a plank platform, a curtained back wall under a beam with blue banners, steps, rows of benches. */
    private static void stage(Painter c, int x0, int x1, int z0, int z1) {
        c.fill(x0, 1, z0, x1, 1, z1, Blocks.DARK_OAK_PLANKS);
        for (int x = x0; x <= x1; x++) {
            boolean post = x == x0 || x == x1 || x == (x0 + x1) / 2;
            for (int y = 2; y <= 7; y++) c.set(x, y, z0 - 1, post ? Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Y) : Blocks.RED_WOOL.defaultBlockState());
            c.set(x, 8, z0 - 1, Blocks.DARK_OAK_PLANKS);
            if (!post && x % 3 == 0) c.set(x, 7, z0, Painter.facing(Blocks.BLUE_WALL_BANNER, Direction.SOUTH));
        }
        for (int x : new int[]{x0, x1}) { c.fill(x, 2, z1, x, 6, z1, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Y)); c.soulLantern(x, 7, z1, false); }
        for (int x = (x0 + x1) / 2 - 2; x <= (x0 + x1) / 2 + 3; x++) c.set(x, 1, z1 + 1, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
        for (int z = z1 + 3; z <= z1 + 5; z += 2) for (int x = x0 + 1; x <= x1 - 1; x++)
            if (x < (x0 + x1) / 2 - 1 || x > (x0 + x1) / 2 + 2) c.set(x, 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
        c.sign((x0 + x1) / 2, 4, z0, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, "TONIGHT", "THE BLUE NIGHT", "SHOW", "Seats free.");
        c.lantern((x0 + x1) / 2 - 3, 8, z0, true);
        c.lantern((x0 + x1) / 2 + 4, 8, z0, true);
    }

    /** A game tent, seven square, striped blue and white, open on the street side, its game inside by {@code kind}. */
    private static void tent(Painter c, int x0, int z0, int kind) {
        int x1 = x0 + 6, z1 = z0 + 6;
        BlockState blue = Blocks.BLUE_WOOL.defaultBlockState(), white = Blocks.WHITE_WOOL.defaultBlockState();
        for (int y = 1; y <= 3; y++) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean wall = x == x0 || x == x1 || z == z0;
            boolean front = z == z1 && (x == x0 || x == x1);
            if (wall || front) c.set(x, y, z, (x + z) % 2 == 0 ? blue : white);
        }
        for (int s = 0; s <= 3; s++) for (int x = x0 + s; x <= x1 - s; x++) for (int z = z0; z <= z1; z++)
            c.set(x, 4 + s, z, x % 2 == 0 ? blue : white);
        c.fill(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1, Blocks.DARK_OAK_PLANKS);
        c.lantern(x0 + 3, 6, z0 + 3, true);
        String[] name;
        switch (kind) {
            case 0 -> {
                name = new String[]{"TARGETS", "Three throws,", "one prize."};
                for (int x = x0 + 2; x <= x1 - 2; x++) { c.set(x, 2, z0 + 1, Blocks.TARGET); c.set(x, 1, z0 + 1, Blocks.HAY_BLOCK); }
                for (int x = x0 + 1; x <= x1 - 1; x++) if (x != x0 + 3) c.set(x, 1, z1 - 1, Painter.slab(Blocks.DARK_OAK_SLAB, true));
            }
            case 1 -> {
                name = new String[]{"FORTUNES", "Your future,", "in smoke."};
                c.fill(x0 + 1, 1, z0 + 1, x1 - 1, 1, z1 - 1, Blocks.PURPLE_CARPET);
                c.set(x0 + 3, 1, z0 + 3, Blocks.DARK_OAK_FENCE);
                c.set(x0 + 3, 2, z0 + 3, Blocks.DARK_OAK_PRESSURE_PLATE);
                c.set(x0 + 3, 1, z0 + 2, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
                c.set(x0 + 3, 1, z0 + 4, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
                c.set(x0 + 1, 1, z0 + 1, Blocks.AMETHYST_BLOCK);
                c.set(x0 + 1, 2, z0 + 1, Blocks.AMETHYST_CLUSTER);
                c.set(x1 - 1, 1, z0 + 1, Blocks.CANDLE);
            }
            case 2 -> {
                name = new String[]{"RING TOSS", "Ring a post,", "win a mask."};
                for (int x = x0 + 2; x <= x1 - 2; x++) { c.set(x, 1, z0 + 2, Blocks.DARK_OAK_FENCE); c.set(x, 2, z0 + 2, Blocks.DARK_OAK_FENCE); }
                for (int x = x0 + 1; x <= x1 - 1; x++) if (x != x0 + 3) c.set(x, 1, z1 - 1, Painter.slab(Blocks.DARK_OAK_SLAB, true));
            }
            default -> {
                name = new String[]{"PRIZES", "Winners only.", ""};
                for (int x = x0 + 1; x <= x1 - 1; x += 2) { c.set(x, 1, z0 + 1, Blocks.BARREL); c.set(x, 2, z0 + 1, Blocks.DECORATED_POT); }
                c.chest(x0 + 3, 1, z0 + 2, Direction.SOUTH, EnMansion.FESTIVAL);
            }
        }
        c.sign(x0 + 3, 4, z1 + 1, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, name[0], name[1], name[2], "");
    }

    /** A food stand five wide facing the street: posts, a striped awning, a counter, a smoker and barrels behind. */
    private static void stand(Painter c, int x0, int z0, String[] name) {
        int x1 = x0 + 4, z1 = z0 + 3;
        for (int[] p : new int[][]{{x0, z0}, {x1, z0}, {x0, z1}, {x1, z1}}) c.fill(p[0], 1, p[1], p[0], 3, p[1], Blocks.DARK_OAK_FENCE);
        for (int x = x0; x <= x1; x++) for (int z = z0 - 1; z <= z1; z++)
            c.set(x, 4, z, x % 2 == 0 ? Blocks.BLUE_WOOL : Blocks.WHITE_WOOL);
        for (int x = x0 + 1; x <= x1 - 1; x++) c.set(x, 1, z0, Painter.slab(Blocks.DARK_OAK_SLAB, true));
        c.set(x0 + 1, 1, z1, Blocks.BARREL);
        c.set(x0 + 2, 1, z1, Painter.facing(Blocks.SMOKER, Direction.NORTH));
        c.set(x0 + 3, 1, z1, Blocks.BARREL);
        c.sign(x0 + 2, 4, z0 - 2, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, name[0], name[1], name[2], "");
    }

    /** A table and two benches, for the food stands. */
    private static void picnic(Painter c, int x, int z) {
        c.set(x, 1, z, Blocks.DARK_OAK_FENCE);
        c.set(x, 2, z, Blocks.DARK_OAK_PRESSURE_PLATE);
        c.set(x + 1, 1, z, Blocks.DARK_OAK_FENCE);
        c.set(x + 1, 2, z, Blocks.DARK_OAK_PRESSURE_PLATE);
        for (int dx = 0; dx <= 1; dx++) {
            c.set(x + dx, 1, z - 1, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
            c.set(x + dx, 1, z + 1, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
        }
    }

    /**
     * The Black House [CANON: where partners sign their contracts at the Blue Night, and Chidaruma opens their chests].
     * Black stone, iron windows, a door on the street; inside a long table for the signing, and the partners' chests on
     * a dais at the back.
     */
    private static void blackHouse(Painter c, int x0, int x1, int z0, int z1) {
        BlockState wall = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), band = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
        c.air(x0, 1, z0, x1, 14, z1);
        for (int y = 1; y <= 10; y++) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            if (edge) c.set(x, y, z, y <= 1 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : y == 10 || y == 5 ? band : wall);
        }
        c.fill(x0, 11, z0, x1, 11, z1, Blocks.POLISHED_BLACKSTONE);
        int mx = (x0 + x1) / 2, half = (z1 - z0) / 2;
        for (int s = 0; s <= half; s++) {
            int y = 12 + s;
            for (int x = x0 - 1; x <= x1 + 1; x++) {
                if (z0 + s == z1 - s) c.set(x, y, z0 + s, EnMansion.DARK);
                else {
                    c.set(x, y, z0 - 1 + s, Painter.stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.SOUTH, false));
                    c.set(x, y, z1 + 1 - s, Painter.stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.NORTH, false));
                }
            }
            // The gable ends, in the wall's own stone, with a slit window high up.
            for (int z = z0 + s; z <= z1 - s; z++) for (int x : new int[]{x0, x1}) c.set(x, y, z, s == 2 && z == z0 + half ? Blocks.IRON_BARS.defaultBlockState() : wall);
        }
        for (int x = x0 - 1; x <= x1 + 1; x += 4) c.set(x, 13 + half, z0 + half, Blocks.DEEPSLATE_TILE_WALL);
        c.set(mx, 13 + half, z0 + half, Blocks.LIGHTNING_ROD);
        for (int y : new int[]{3, 4, 7, 8}) for (int x = x0 + 2; x <= x1 - 2; x += 3) if (x < mx - 1 || x > mx + 2) {
            c.set(x, y, z0, Blocks.IRON_BARS);
            c.set(x, y, z1, Blocks.IRON_BARS);
        }
        for (int y : new int[]{3, 4, 7, 8}) for (int z = z0 + 3; z <= z1 - 3; z += 3) { c.set(x0, y, z, Blocks.IRON_BARS); c.set(x1, y, z, Blocks.IRON_BARS); }
        c.fill(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, Blocks.POLISHED_BLACKSTONE);
        c.door(mx, 1, z0, Blocks.DARK_OAK_DOOR, Direction.NORTH, false);
        c.door(mx + 1, 1, z0, Blocks.DARK_OAK_DOOR, Direction.NORTH, true);
        c.sign(mx - 1, 3, z0 - 1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "THE BLACK", "HOUSE", "Contracts", "signed here.");
        c.sign(mx + 2, 3, z0 - 1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "Partners only.", "Chests are", "opened at the", "Blue Night.");
        // The signing table.
        int tz0 = z0 + 3, tz1 = z1 - 5;
        c.fill(mx, 1, tz0, mx + 1, 1, tz1, Blocks.DARK_OAK_PLANKS);
        c.fill(mx, 2, tz0, mx + 1, 2, tz1, Blocks.BLACK_CARPET);
        for (int z = tz0; z <= tz1; z += 2) {
            c.set(mx - 1, 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
            c.set(mx + 2, 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
        }
        c.set(mx, 3, tz0 + 1, Blocks.CANDLE);
        c.set(mx + 1, 3, tz1 - 1, Blocks.CANDLE);
        // The dais and the partners' chests.
        c.fill(x0 + 3, 1, z1 - 3, x1 - 3, 1, z1 - 1, Blocks.POLISHED_BLACKSTONE_BRICKS);
        c.fill(mx, 1, z1 - 4, mx + 1, 1, z1 - 4, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.SOUTH, false));
        for (int x : new int[]{x0 + 5, mx, mx + 1, x1 - 5}) if (x != mx + 1) c.chest(x, 2, z1 - 1, Direction.NORTH, EnMansion.BLACK_HOUSE);
        c.set(mx + 1, 2, z1 - 2, Painter.facing(Blocks.LECTERN, Direction.NORTH));
        for (int x = x0 + 2; x <= x1 - 2; x += 4) c.set(x, 6, z1 - 1, Painter.facing(Blocks.BLACK_WALL_BANNER, Direction.NORTH));
        for (int x = x0 + 4; x <= x1 - 4; x += 5) for (int z = z0 + 3; z <= z1 - 3; z += 5) c.soulLantern(x, 9, z, true);
    }
}
