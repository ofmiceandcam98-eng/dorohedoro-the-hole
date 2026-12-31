package com.dorohedoro.hole.worldgen.hell;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.devil.ChurchFruitBlock;
import com.dorohedoro.hole.devil.DevilContent;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Devil Exam grounds. [CANON: candidates train in groups of about ten under a Devil tutor; most fail or die; they
 * carry giant, violent bats up and down Devil Churches and feed them the fruit of the trees at the top. A Devil Church
 * is a patched-up, eclectic building, mostly black, with a steel wall in front that carries many inverted crosses.]
 * The manga shows no plan of a training ground, so the layout is [RECON]:
 * <ul>
 *   <li>a walled yard with a notice board of the rules, a running track and weights;</li>
 *   <li>a dormitory with ten beds, and the graves of candidates who did not finish;</li>
 *   <li>a Devil Church: the steel front, the nave, a hall of ten desks above it, and a stair of four long flights up a
 *       forty-block tower to a roof terrace where the fruit trees grow;</li>
 *   <li>the bats' roost against its side, open to the air, with low beams they hang from.</li>
 * </ul>
 * Coordinates are local (see {@link Painter}); {@code devil.ExamSite} reads the same ones back to tell the roost and
 * the terrace from the rest.
 */
public final class HellExamGrounds {
    private HellExamGrounds() {}

    public static final int SIZE = 56;
    public static final int HEIGHT = 60;
    /** The middle of the gate, in the north wall. */
    public static final int GATE = 27;
    /** The terrace floor, and with it the height of the climb. */
    public static final int TERRACE = 40;
    public static final ResourceKey<LootTable> DORMITORY = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "chests/hell_exam"));

    /** The church's body, its tower, and the roost against its west side. */
    public static final int BX0 = 28, BX1 = 51, BZ0 = 22, BZ1 = 47, EAVE = 20;
    public static final int TX0 = 32, TX1 = 47, TZ0 = 28, TZ1 = 47;
    public static final int RX0 = 10, RX1 = 27, RZ0 = 26, RZ1 = 47, ROOST_ROOF = 10;
    /** The beams the bats hang from: low enough to reach one from the ground. */
    public static final int BEAM = 6;
    /** Where a bat hangs: the beam block over it. */
    public static final List<BlockPos> PERCHES = List.of(new BlockPos(15, BEAM, 30), new BlockPos(22, BEAM, 34),
            new BlockPos(15, BEAM, 38), new BlockPos(22, BEAM, 42));
    /** The trunks of the fruit trees, on the terrace. */
    private static final int[][] TREES = {{35, 31}, {44, 31}, {35, 37}, {44, 37}};
    /** Where fruit hangs, four to a tree. */
    public static final List<BlockPos> FRUITS = fruits();

    private static final BlockState ROCK = Blocks.BLACKSTONE.defaultBlockState();
    private static final BlockState DARK = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState TILES = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState GLASS = Blocks.RED_STAINED_GLASS_PANE.defaultBlockState();
    private static final BlockState CROSS = Blocks.BLACK_CONCRETE.defaultBlockState();
    /** Pale, so black writing shows in Hell's light. */
    private static final Block NOTICE = Blocks.BIRCH_WALL_SIGN;
    private static final Block WALLING = Blocks.POLISHED_BLACKSTONE_BRICK_WALL;

    private static List<BlockPos> fruits() {
        java.util.ArrayList<BlockPos> list = new java.util.ArrayList<>();
        for (int[] t : TREES) for (int dx : new int[]{-1, 1}) for (int dz : new int[]{-1, 1})
            list.add(new BlockPos(t[0] + dx, TERRACE + 4, t[1] + dz));
        return List.copyOf(list);
    }

    public static void paint(Painter p) {
        int n = SIZE - 1;
        p.air(0, 1, 0, n, HEIGHT - 2, n);
        ground(p, n);
        yard(p, n);
        dormitory(p);
        graves(p);
        roost(p);
        body(p);
        tower(p);
        stairs(p);
        steelFront(p);
        nave(p);
        examHall(p);
        terrace(p);
        for (BlockPos b : PERCHES) {
            BlockPos at = p.pos(b.getX(), b.getY(), b.getZ());
            if (p.sink().inside(at)) p.sink().bat(at);
        }
        p.cast(18, 1, 12, "devil", 12);
        p.cast(39, 1, 33, "devil", 8);
    }

    private static void ground(Painter p, int n) {
        for (int x = 0; x <= n; x++) for (int z = 0; z <= n; z++) {
            p.foundation(x, z, -1, ROCK);
            int h = (x * 13 + z * 7) % 11;
            p.set(x, 0, z, h == 0 || h == 4 ? Blocks.BASALT : h == 7 ? Blocks.GRAVEL : Blocks.BLACKSTONE);
        }
    }

    // ------------------------------------------------------------ the yard

    private static void yard(Painter p, int n) {
        // The yard wall, with taller posts, and the gate.
        for (int x = 0; x <= n; x++) {
            boolean gate = x >= 25 && x <= 30;
            if (gate) continue;
            p.fill(x, 1, 0, x, 2, 0, x % 6 == 0 ? DARK : ROCK);
            p.set(x, 3, 0, x % 6 == 0 ? WALLING.defaultBlockState() : Painter.slab(Blocks.BLACKSTONE_SLAB, false));
        }
        for (int z = 1; z <= 19; z++) for (int x : new int[]{0, n}) {
            p.fill(x, 1, z, x, 2, z, z % 6 == 0 ? DARK : ROCK);
            p.set(x, 3, z, z % 6 == 0 ? WALLING.defaultBlockState() : Painter.slab(Blocks.BLACKSTONE_SLAB, false));
        }
        for (int x : new int[]{24, 31}) {
            p.fill(x, 1, 0, x, 6, 0, DARK);
            p.set(x, 7, 0, Blocks.CHISELED_POLISHED_BLACKSTONE);
            p.fill(x, 8, 0, x, 9, 0, Blocks.IRON_BARS);
        }
        p.fill(25, 6, 0, 30, 6, 0, Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X));
        p.fill(26, 5, 0, 29, 5, 0, ModBlocks.GALVANIZED_PLATING.get().defaultBlockState());
        // Read from outside, facing south: the first sign is the one further east.
        p.sign(28, 5, -1, NOTICE, Direction.NORTH, "DEVIL EXAM", "GROUNDS", "", "");
        p.sign(27, 5, -1, NOTICE, Direction.NORTH, "Candidates in.", "Devils out.", "Bodies: ask", "at the back.");
        for (int x : new int[]{25, 30}) p.soulLantern(x, 5, 0, true);

        // The path from outside the gate to the church, and the track round the weights.
        for (int z = -2; z < 0; z++) for (int x = 26; x <= 29; x++) p.foundation(x, z, 0, ROCK);
        for (int z = -2; z <= 20; z++) for (int x = 26; x <= 29; x++) p.set(x, 0, z, Blocks.POLISHED_BLACKSTONE);
        for (int z = 18; z <= 20; z++) for (int x = 26; x <= 43; x++) p.set(x, 0, z, Blocks.POLISHED_BLACKSTONE);
        for (int x = 2; x <= 24; x++) for (int z = 2; z <= 22; z++) {
            int edge = Math.min(Math.min(x - 2, 24 - x), Math.min(z - 2, 22 - z));
            if (edge <= 2) p.set(x, 0, z, Blocks.SOUL_SOIL);
            else if (edge == 3) p.set(x, 0, z, Blocks.POLISHED_BLACKSTONE);
            else p.set(x, 0, z, (x + z) % 5 == 0 ? Blocks.COARSE_DIRT : Blocks.GRAVEL);
        }
        // Weights: loaded bars on stands, stones to lift, a frame to climb, and sacks to hit.
        for (int z : new int[]{8, 11}) {
            p.set(9, 1, z, Blocks.POLISHED_BLACKSTONE_WALL);
            p.set(12, 1, z, Blocks.POLISHED_BLACKSTONE_WALL);
            p.fill(8, 2, z, 13, 2, z, Painter.axis(Blocks.CHAIN, Direction.Axis.X));
            p.set(8, 2, z, Blocks.POLISHED_BLACKSTONE);
            p.set(13, 2, z, Blocks.POLISHED_BLACKSTONE);
        }
        p.set(8, 1, 15, Blocks.POLISHED_BASALT);
        p.set(10, 1, 15, Blocks.POLISHED_BLACKSTONE);
        p.fill(12, 1, 15, 12, 2, 15, Blocks.POLISHED_BLACKSTONE);
        p.set(14, 1, 15, Painter.facing(Blocks.DAMAGED_ANVIL, Direction.WEST));
        for (int x : new int[]{16, 20}) p.fill(x, 1, 8, x, 5, 8, Blocks.DARK_OAK_FENCE);
        p.fill(16, 6, 8, 20, 6, 8, Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X));
        for (int x : new int[]{17, 19}) {
            p.fill(x, 4, 8, x, 5, 8, Blocks.CHAIN);
            p.fill(x, 2, 8, x, 3, 8, Blocks.BROWN_WOOL);
        }
        for (int z = 12; z <= 16; z++) for (int x : new int[]{17, 20}) p.fill(x, 1, z, x, z % 2 == 0 ? 4 : 1, z, Blocks.IRON_BARS);
        for (int x = 17; x <= 20; x++) for (int z = 12; z <= 16; z++) p.set(x, 5, z, z % 2 == 0 ? Painter.axis(Blocks.CHAIN, Direction.Axis.X) : Blocks.AIR.defaultBlockState());

        // The notice board, facing whoever comes through the gate: they look south, so it reads from east to west.
        int bz = 6;
        p.fill(32, 1, bz, 32, 3, bz, Blocks.DARK_OAK_LOG);
        p.fill(36, 1, bz, 36, 3, bz, Blocks.DARK_OAK_LOG);
        p.fill(33, 2, bz, 35, 3, bz, Blocks.DARK_OAK_PLANKS);
        for (int x = 32; x <= 36; x++) p.set(x, 4, bz, Painter.slab(Blocks.DARK_OAK_SLAB, false));
        String[][] rules = {{"DEVIL EXAM", "Tutor: Duston", "(at the", "Devils' Hall)"}, {"1. THE SUIT", "Wear all of it.", "Eat in it.", "March in it."},
                {"2. THE BATS", "Fruit first.", "Then up, then", "down. 5 times."}, {"3. THE MEAT", "The Store has", "it. 5 portions.", "Keep it down."},
                {"4. TEN DAYS", "No magic.", "Not once.", "We can tell."}};
        for (int i = 0; i < rules.length; i++) p.sign(36 - i, 3, bz - 1, NOTICE, Direction.NORTH, rules[i]);
    }

    /** Ten beds in two rows, and hardly a sign that anyone finished. */
    private static void dormitory(Painter p) {
        int x0 = 38, x1 = 53, z0 = 3, z1 = 16, top = 5;
        p.fill(x0, 0, z0, x1, 0, z1, Blocks.DARK_OAK_PLANKS);
        for (int y = 1; y <= top; y++) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (x != x0 && x != x1 && z != z0 && z != z1) continue;
            boolean post = (x == x0 || x == x1) && (z == z0 || z == z1) || y == top;
            p.set(x, y, z, post ? Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState() : patched(x, y, z));
        }
        // A low hipped roof of tiles.
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            int west = x - x0 + 1, east = x1 + 1 - x, north = z - z0 + 1, south = z1 + 1 - z;
            int k = Math.min(Math.min(west, east), Math.min(north, south));
            if (k > 0) p.fill(x, top + 1, z, x, top + Math.min(k, 4), z, TILES);
            if (k < 4) p.set(x, top + 1 + k, z, Painter.stair(Blocks.DEEPSLATE_TILE_STAIRS,
                    k == north ? Direction.SOUTH : k == south ? Direction.NORTH : k == west ? Direction.EAST : Direction.WEST, false));
            else p.set(x, top + 5, z, Painter.slab(Blocks.DEEPSLATE_TILE_SLAB, false));
        }
        p.air(x0, 1, 9, x0, 3, 10);
        for (int z : new int[]{6, 13}) p.fill(x0, 2, z, x0, 3, z, Blocks.IRON_BARS);
        for (int x = x0 + 3; x < x1; x += 3) for (int z : new int[]{z0, z1}) p.fill(x, 3, z, x, 3, z, Blocks.IRON_BARS);
        for (int i = 0; i < 5; i++) {
            int x = x0 + 2 + i * 3;
            p.bed(x, 1, z0 + 2, Direction.NORTH, i == 1 || i == 4 ? Blocks.GRAY_BED : Blocks.BLACK_BED);
            p.bed(x, 1, z1 - 2, Direction.SOUTH, i == 2 ? Blocks.GRAY_BED : Blocks.BLACK_BED);
        }
        p.chest(x1 - 1, 1, 8, Direction.WEST, DORMITORY);
        p.barrel(x1 - 1, 1, 9, Direction.UP, DORMITORY);
        p.set(x1 - 1, 1, 11, Blocks.CAULDRON);
        // A long table down the middle, set for ten.
        for (int x = x0 + 4; x <= x1 - 4; x++) {
            p.set(x, 1, 9, Blocks.DARK_OAK_FENCE);
            p.set(x, 2, 9, Blocks.DARK_OAK_PRESSURE_PLATE);
        }
        p.lantern(x0 + 4, top, 9, true);
        p.lantern(x1 - 4, top, 9, true);
    }

    /** The candidates who did not finish. No names: nobody asked. */
    private static void graves(Painter p) {
        String[][] stones = {{"Candidate", "Day 9", "\"Just one", "spell\""}, {"Candidate", "Fed the bat", "", ""}, {"Candidate", "Took the suit", "off. In lava.", ""},
                {"Candidate", "Met the bat", "before the", "fruit"}, {"Candidate", "Slipped at", "the top", ""}, {"(reserved)", "", "", ""}};
        int i = 0;
        for (int z = 27; z <= 47; z += 4) {
            p.fill(3, 0, z, 5, 0, z, Blocks.SOUL_SOIL);
            p.set(2, 1, z, Blocks.POLISHED_DEEPSLATE);
            p.set(2, 2, z, Painter.slab(Blocks.POLISHED_DEEPSLATE_SLAB, false));
            p.sign(3, 1, z, NOTICE, Direction.EAST, stones[i % stones.length]);
            if (i % 2 == 0) p.set(5, 1, z, Blocks.CANDLE);
            i++;
        }
        for (int z = 25; z <= 50; z++) if (z % 5 != 0) p.set(8, 1, z, Blocks.IRON_BARS);
    }

    // ------------------------------------------------------------ the roost

    /** A high open shed against the church: pillars, a tiled roof, and low beams for the bats. */
    private static void roost(Painter p) {
        for (int x = RX0; x <= RX1; x++) for (int z = RZ0; z <= RZ1; z++) {
            int h = (x * 7 + z * 11) % 13;
            p.set(x, 0, z, h < 3 ? Blocks.CALCITE : h < 6 ? Blocks.MUD : h < 9 ? Blocks.SOUL_SOIL : Blocks.PACKED_MUD);
        }
        for (int x = RX0; x <= RX1; x++) for (int z = RZ0; z <= RZ1; z++) {
            boolean west = x == RX0, north = z == RZ0, south = z == RZ1;
            if (!west && !north && !south) continue;
            boolean pillar = west ? (z - RZ0) % 7 == 0 : (x - RX0) % 6 == 0;
            if (south && !west) for (int y = 1; y < ROOST_ROOF; y++) p.set(x, y, z, patched(x, y, z));
            if (pillar) p.fill(x, 1, z, x, ROOST_ROOF - 1, z, DARK);
            p.set(x, ROOST_ROOF - 1, z, DARK);
        }
        for (int x = RX0 - 1; x <= RX1; x++) for (int z = RZ0 - 1; z <= RZ1 + 1; z++) {
            boolean eave = x == RX0 - 1 || z == RZ0 - 1 || z == RZ1 + 1;
            p.set(x, ROOST_ROOF, z, eave ? Painter.slab(Blocks.DEEPSLATE_TILE_SLAB, true) : TILES);
            // The roof climbs toward the church in two steps.
            if (x >= RX0 + 6 && z >= RZ0 && z <= RZ1) p.set(x, ROOST_ROOF + 1, z, x == RX0 + 6 ? Painter.stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.EAST, false) : TILES);
            if (x >= RX0 + 12 && z >= RZ0 && z <= RZ1) p.set(x, ROOST_ROOF + 2, z, x == RX0 + 12 ? Painter.stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.EAST, false) : TILES);
        }
        for (int x : new int[]{15, 22}) {
            for (int z = RZ0 + 1; z < RZ1; z++) p.set(x, BEAM, z, Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Z));
            for (int z : new int[]{RZ0 + 2, 36, RZ1 - 2}) p.fill(x, BEAM + 1, z, x, ROOST_ROOF - 1, z, Blocks.CHAIN);
        }
        // What they leave under them.
        for (int[] b : new int[][]{{13, 32}, {17, 37}, {20, 31}, {24, 40}, {12, 43}}) {
            p.set(b[0], 1, b[1], (b[0] + b[1]) % 2 == 0 ? Painter.axis(Blocks.BONE_BLOCK, Direction.Axis.X) : Painter.slab(Blocks.BLACKSTONE_SLAB, false));
        }
        p.sign(RX0 + 6, 3, RZ0 - 1, NOTICE, Direction.NORTH, "THE ROOST", "Hungry bats", "bite. Fruit is", "at the top.");
        p.soulLantern(RX0 + 12, ROOST_ROOF - 2, RZ0 + 1, true);
        p.set(RX0 + 12, ROOST_ROOF - 1, RZ0 + 1, DARK);
        p.soulLantern(19, ROOST_ROOF - 1, 38, true);
    }

    // ------------------------------------------------------------ the church

    /** Black walls patched with whatever was to hand. */
    private static BlockState patched(int x, int y, int z) {
        int h = Math.floorMod(((x + z) / 3) * 31 + (y / 3) * 17 + (x / 3) * 7, 23);
        return switch (h) {
            case 0, 9, 14 -> TILES;
            case 3, 18 -> ROCK;
            case 6 -> ModBlocks.RUSTED_INDUSTRIAL_SHEET.get().defaultBlockState();
            case 12 -> Blocks.DARK_OAK_PLANKS.defaultBlockState();
            case 20 -> ModBlocks.GALVANIZED_PLATING.get().defaultBlockState();
            default -> DARK;
        };
    }

    private static void patchedWalls(Painter p, int x0, int z0, int x1, int z1, int y0, int y1) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) for (int z : new int[]{z0, z1}) p.set(x, y, z, patched(x, y, z));
            for (int z = z0 + 1; z < z1; z++) for (int x : new int[]{x0, x1}) p.set(x, y, z, patched(x, y, z));
        }
    }

    /** The wide lower church, its roof climbing in tiles to the foot of the tower. */
    private static void body(Painter p) {
        p.fill(BX0, 0, BZ0, BX1, 0, BZ1, TILES);
        patchedWalls(p, BX0, BZ0, BX1, BZ1, 1, EAVE);
        for (int x = BX0; x <= BX1; x++) for (int z = BZ0; z <= BZ1; z++) {
            if (x >= TX0 && x <= TX1 && z >= TZ0) continue;
            int west = x - BX0, east = BX1 - x, north = z - BZ0;
            int k = Math.min(Math.min(west, east), north);
            p.fill(x, EAVE, z, x, EAVE + k, z, TILES);
            p.set(x, EAVE + 1 + k, z, Painter.stair(Blocks.DEEPSLATE_TILE_STAIRS,
                    k == north ? Direction.SOUTH : k == west ? Direction.EAST : Direction.WEST, false));
        }
        // Buttresses down the east side, tall windows between them; two windows over the roost's roof on the west.
        for (int z = BZ0 + 1; z <= BZ1; z += 6) {
            p.fill(BX1 + 1, 1, z, BX1 + 1, 14, z, DARK);
            p.set(BX1 + 1, 15, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.WEST, false));
            p.fill(BX1 + 2, 1, z, BX1 + 2, 6, z, DARK);
            p.set(BX1 + 2, 7, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.WEST, false));
        }
        for (int z = BZ0 + 3; z <= 38; z += 6) {
            p.fill(BX1, 5, z, BX1, 14, z + 1, GLASS);
            p.fill(BX0, 14, z, BX0, 17, z + 1, GLASS);
        }
        // The side door from the roost.
        p.air(BX0, 1, 32, BX0, 4, 34);
        for (int z : new int[]{31, 35}) p.fill(BX0, 1, z, BX0, 4, z, DARK);
        p.fill(BX0, 5, 31, BX0, 5, 35, Blocks.CHISELED_POLISHED_BLACKSTONE);
    }

    /** The tower over the back of it, forty blocks to the terrace. */
    private static void tower(Painter p) {
        patchedWalls(p, TX0, TZ0, TX1, TZ1, EAVE, TERRACE);
        // Below the roof only the stairwell is walled off; the rest is the nave.
        for (int y = 1; y <= EAVE; y++) {
            for (int x = BX0 + 1; x < BX1; x++) p.set(x, y, 40, DARK);
            for (int z = 41; z < BZ1; z++) for (int x : new int[]{BX0 + 1, BX0 + 2, BX0 + 3, TX0, TX1, BX1 - 3, BX1 - 2, BX1 - 1}) p.set(x, y, z, DARK);
        }
        for (int y = EAVE; y <= TERRACE; y++) for (int x = TX0 + 1; x < TX1; x++) p.set(x, y, 40, DARK);
        // Corner posts standing proud, a belt at each landing, tall windows on the free sides.
        for (int x : new int[]{TX0, TX1}) for (int z : new int[]{TZ0, TZ1}) p.fill(x, EAVE, z, x, TERRACE, z, Blocks.STRIPPED_DARK_OAK_WOOD);
        for (int x = TX0; x <= TX1; x++) for (int z = TZ0; z <= TZ1; z++) {
            if (x != TX0 && x != TX1 && z != TZ0 && z != TZ1) continue;
            p.set(x, 30, z, Blocks.CHISELED_POLISHED_BLACKSTONE);
        }
        for (int z : new int[]{31, 34, 37}) for (int x : new int[]{TX0, TX1}) p.fill(x, 24 + (z == 34 ? 2 : 0), z, x, 28 + (z == 34 ? 1 : 0), z, GLASS);
        for (int x : new int[]{36, 39, 40, 43}) {
            p.fill(x, 31, TZ0, x, 36, TZ0, GLASS);
            for (int y = 5; y <= 35; y += 10) p.fill(x, y, TZ1, x, y + 2, TZ1, GLASS);
        }
        // The cornice under the terrace, and the parapet round it.
        for (int x = TX0 - 1; x <= TX1 + 1; x++) for (int z = TZ0 - 1; z <= TZ1 + 1; z++) {
            boolean out = x < TX0 || x > TX1 || z < TZ0 || z > TZ1;
            if (!out) continue;
            Direction in = z < TZ0 ? Direction.SOUTH : z > TZ1 ? Direction.NORTH : x < TX0 ? Direction.EAST : Direction.WEST;
            p.set(x, TERRACE - 1, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, in, true));
            p.set(x, TERRACE, z, DARK);
            boolean corner = (x < TX0 || x > TX1) && (z < TZ0 || z > TZ1);
            p.set(x, TERRACE + 1, z, corner || (x + z) % 4 == 0 ? DARK : WALLING.defaultBlockState());
            if (corner) {
                p.fill(x, TERRACE + 2, z, x, TERRACE + 4, z, WALLING);
                p.set(x, TERRACE + 5, z, Blocks.LIGHTNING_ROD);
            }
        }
    }

    /**
     * The climb: four flights of ten steps, two and two side by side, a landing at each end. Three blocks wide and open
     * above, so a player with a giant bat on their back goes up without touching anything.
     */
    private static void stairs(Painter p) {
        p.air(TX0 + 1, 1, 41, TX1 - 1, TERRACE, 46);
        for (int f = 0; f < 4; f++) {
            boolean east = f % 2 == 0;
            int base = f * 10, z0 = east ? 44 : 41;
            Direction up = east ? Direction.EAST : Direction.WEST;
            for (int k = 0; k < 10; k++) {
                int x = east ? 35 + k : 44 - k;
                for (int z = z0; z <= z0 + 2; z++) {
                    p.set(x, base + k + 1, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, up, false));
                    if (base + k > 0) p.set(x, base + k, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, up.getOpposite(), true));
                }
            }
            int lx = east ? 45 : 33, ly = base + 10;
            if (ly < TERRACE) {
                p.fill(lx, ly, 41, lx + 1, ly, 46, DARK);
                p.soulLantern(east ? 46 : 33, ly + 1, east ? 41 : 46, false);
            }
        }
        p.soulLantern(33, 1, 46, false);
        // Doorways from the nave and from the hall above it.
        p.air(33, 1, 40, 34, 3, 40);
        p.air(33, EAVE + 1, 40, 34, EAVE + 3, 40);
    }

    /** The steel wall [CANON]: riveted plates taller than the church behind, and many inverted crosses. */
    private static void steelFront(Painter p) {
        int z = BZ0 - 1;
        BlockState plate = ModBlocks.GALVANIZED_PLATING.get().defaultBlockState(), rust = ModBlocks.RUSTED_INDUSTRIAL_SHEET.get().defaultBlockState();
        for (int x = BX0 - 1; x <= BX1 + 1; x++) {
            int top = 31 - (int) (Math.abs(x - 39.5) * 0.75);
            for (int y = 1; y <= top; y++) {
                boolean seam = (x - BX0) % 6 == 5 || y % 7 == 0;
                p.set(x, y, z, seam ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : Math.floorMod(x * 5 + (y / 2) * 3, 17) == 0 ? rust : plate);
            }
            p.set(x, top + 1, z, Painter.slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        }
        // The door: a pointed arch four wide.
        p.air(38, 1, z, 41, 4, z);
        p.air(39, 5, z, 40, 5, z);
        p.air(38, 1, BZ0, 41, 5, BZ0);
        for (int x : new int[]{37, 42}) p.fill(x, 1, z, x, 5, z, DARK);
        p.set(38, 5, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.WEST, true));
        p.set(41, 5, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.EAST, true));
        p.fill(38, 6, z, 41, 6, z, DARK);
        p.fill(39, 7, z, 40, 7, z, Blocks.CHISELED_POLISHED_BLACKSTONE);
        invertedCross(p, 39, 11, z, 15, 2);
        invertedCross(p, 32, 9, z, 8, 0);
        invertedCross(p, 47, 9, z, 8, 0);
        invertedCross(p, 29, 4, z, 6, 0);
        invertedCross(p, 50, 4, z, 6, 0);
        invertedCross(p, 34, 19, z, 6, 0);
        invertedCross(p, 45, 19, z, 6, 0);
        for (int x : new int[]{36, 43}) {
            p.set(x, 1, z - 1, WALLING);
            p.set(x, 2, z - 1, WALLING);
            p.soulLantern(x, 3, z - 1, false);
        }
    }

    /** An inverted cross, its crossbar near the foot; {@code thick} 2 makes it two wide with longer arms. */
    private static void invertedCross(Painter p, int x, int y, int z, int len, int thick) {
        int w = thick == 2 ? 1 : 0, arm = thick == 2 ? 3 : 1, bar = y + len / 4;
        p.fill(x, y, z, x + w, y + len - 1, z, CROSS);
        p.fill(x - arm, bar, z, x + w + arm, bar + w, z, CROSS);
    }

    private static void nave(Painter p) {
        p.fill(38, 1, BZ0 + 1, 41, 1, 35, Blocks.RED_CARPET);
        for (int z = BZ0 + 4; z <= 34; z += 2) {
            if (z == 32 || z == 34) continue; // the way in from the roost
            for (int x = 31; x <= 36; x++) p.set(x, 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
            for (int x = 43; x <= 48; x++) p.set(x, 1, z, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
        }
        p.fill(37, 1, 37, 42, 1, 39, DARK);
        p.fill(37, 1, 36, 42, 1, 36, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.SOUTH, false));
        // [CANON: Chidaruma loves shiny things.]
        p.fill(39, 3, 39, 39, 7, 39, Blocks.GOLD_BLOCK);
        p.set(38, 4, 39, Blocks.GOLD_BLOCK);
        p.set(40, 4, 39, Blocks.GOLD_BLOCK);
        p.set(39, 2, 39, Blocks.CHISELED_POLISHED_BLACKSTONE);
        for (int x : new int[]{37, 41, 42}) p.set(x, 2, 38, Blocks.CANDLE);
        p.sign(35, 3, 39, NOTICE, Direction.NORTH, "UP", "Forty blocks.", "Mind the bat.", "");
        for (int z : new int[]{26, 32}) for (int x : new int[]{35, 44}) {
            p.fill(x, 13, z, x, EAVE - 1, z, Blocks.CHAIN);
            p.soulLantern(x, 12, z, true);
        }
        // The ceiling over the nave where the tower stands on it, carried on dark beams.
        p.fill(TX0, EAVE, TZ0, TX1, EAVE, 39, Blocks.DARK_OAK_PLANKS);
        for (int x = TX0 + 3; x < TX1; x += 4) p.fill(x, EAVE - 1, BZ0 + 1, x, EAVE - 1, 39, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Z));
    }

    /** Above the nave, a tall hall with ten desks: the written part, if there ever was one. */
    private static void examHall(Painter p) {
        int f = EAVE + 1;
        for (int row = 0; row < 2; row++) for (int i = 0; i < 5; i++) {
            int x = 35 + i * 2 + (i > 2 ? 1 : 0), z = 33 + row * 3;
            p.set(x, f, z, Painter.slab(Blocks.DARK_OAK_SLAB, true));
            p.set(x, f, z + 1, Painter.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
        }
        p.set(39, f, 30, Painter.facing(Blocks.LECTERN, Direction.SOUTH));
        p.fill(37, f + 1, 29, 42, f + 3, 29, Blocks.BLACK_CONCRETE);
        p.sign(38, f + 2, 30, NOTICE, Direction.SOUTH, "QUESTION 1", "Did you use", "magic?", "");
        p.sign(41, f + 2, 30, NOTICE, Direction.SOUTH, "ANSWER", "No.", "(There is no", "question 2.)");
        for (int x : new int[]{36, 43}) {
            p.fill(x, 28, 34, x, TERRACE - 1, 34, Blocks.CHAIN);
            p.soulLantern(x, 27, 34, true);
        }
    }

    // ------------------------------------------------------------ the terrace

    private static void terrace(Painter p) {
        for (int x = TX0; x <= TX1; x++) for (int z = TZ0; z <= TZ1; z++) {
            boolean well = x >= 35 && x <= 44 && z >= 41 && z <= 43;
            if (well) continue;
            p.set(x, TERRACE, z, (x + z) % 6 == 0 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        // The stair comes up through the floor; a rail keeps the bats' carriers out of it.
        p.fill(35, TERRACE + 1, 40, 45, TERRACE + 1, 40, Blocks.IRON_BARS);
        p.fill(35, TERRACE + 1, 44, 45, TERRACE + 1, 44, Blocks.IRON_BARS);
        p.fill(45, TERRACE + 1, 40, 45, TERRACE + 1, 44, Blocks.IRON_BARS);
        for (int[] t : TREES) tree(p, t[0], t[1]);
        // The church's own cross, on the back of the terrace, the right way up for nobody.
        BlockState plate = ModBlocks.GALVANIZED_PLATING.get().defaultBlockState();
        p.fill(39, TERRACE + 1, 46, 40, TERRACE + 14, 46, plate);
        p.fill(36, TERRACE + 4, 46, 43, TERRACE + 5, 46, plate);
        for (int[] l : new int[][]{{33, 29}, {46, 29}, {33, 39}, {46, 39}}) p.soulLantern(l[0], TERRACE + 1, l[1], false);
        p.sign(39, TERRACE + 2, 45, NOTICE, Direction.NORTH, "Pick what is", "ripe. Leave the", "stalk: it grows", "back.");
    }

    /** A squat dark tree in a stone bed, its fruit hanging where a hand can reach it. */
    private static void tree(Painter p, int cx, int cz) {
        int f = TERRACE + 1;
        for (int x = cx - 1; x <= cx + 1; x++) for (int z = cz - 1; z <= cz + 1; z++) {
            p.set(x, TERRACE, z, Blocks.SOUL_SOIL);
            if (x == cx || z == cz) if (x != cx || z != cz) p.set(x, f, z, Painter.slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        }
        p.fill(cx, f, cz, cx, f + 5, cz, Blocks.DARK_OAK_WOOD);
        BlockState leaves = Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int dy = 4; dy <= 6; dy++) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            int d = Math.abs(dx) + Math.abs(dz);
            int reach = dy == 4 ? 3 : dy == 5 ? 3 : 1;
            if (d > reach || (dx == 0 && dz == 0 && dy < 6)) continue;
            p.set(cx + dx, f + dy, cz + dz, leaves);
        }
        for (int dx : new int[]{-1, 1}) for (int dz : new int[]{-1, 1}) {
            int age = Math.floorMod(cx * 3 + cz * 5 + dx + dz * 2, 3);
            p.set(cx + dx, f + 3, cz + dz, DevilContent.CHURCH_FRUIT_BLOCK.get().defaultBlockState().setValue(ChurchFruitBlock.AGE, age));
        }
    }
}
