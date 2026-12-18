package com.dorohedoro.hole.worldgen.hole;

import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.world.HungMeatBlock;
import com.dorohedoro.hole.worldgen.city.Canvas;
import com.dorohedoro.hole.worldgen.city.CanvasSink;
import com.dorohedoro.hole.worldgen.city.CityPlan;
import com.dorohedoro.hole.worldgen.city.Lot;
import com.dorohedoro.hole.worldgen.hole.HoleKit.B;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import com.dorohedoro.hole.worldgen.sorcerer.TownFrame;
import com.dorohedoro.hole.worldgen.sorcerer.TownRandom;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static com.dorohedoro.hole.worldgen.hole.HoleKit.E;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.N;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.S;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.W;

/**
 * The Hole's Central Department Store [CANON: "Central Department Store", the city government's attempt at a new
 * commercial building in the middle of the Hole, put up about six years before the story on the reclaimed land of the Lake
 * of Refuse]. Drawn from the manga's panels of the last arc and the wiki's account of it:
 * <ul>
 *   <li>the outside [CANON panel]: a tall block glowing amber at night under streaks of grime; a deep canopy over broad
 *       steps up to the doors; over it the huge board reading 中央デパート ("Central Department Store"); above the board
 *       the store's symbol, the ancient emblem of the Hole [CANON: Chidaruma's emblem for the Hole], a ring round a
 *       ring, on a tower that rises above the roof between two broad shoulders; a forecourt where people carry their
 *       shopping past food stalls sending up smoke;</li>
 *   <li>the inside [CANON]: "little more than a simple empty place with tons of improvised stores": a flea market more than
 *       a department store, whole shops improvised round the building's columns [CANON: Asu's disappointment]; a noodle
 *       shop [CANON: Nikaido hands out her gyoza in front of it, to its owner's fury]; a small cinema [CANON]; a basement
 *       [CANON: where Yasaka's men took the Boss], over the sludge of the old lake [CANON: the Boss broke through into
 *       it]; the power [CANON: it all went out].</li>
 * </ul>
 * The floor plan, the storeys' trades, the management floor, the yard and the furnishing are [RECON]; the cinema's films
 * are [AU]. The frame is drawn as seen from the street: x = 0 is the viewer's left ({@link Painter#mirrored}).
 */
public final class HoleDepartmentStore {
    private HoleDepartmentStore() {}

    /** The lot the city carves for the store: the frame is two less each way. */
    public static final int LOT_W = 49, LOT_D = 45;

    public static boolean fits(int w, int d) {
        return w == LOT_W - 2 && d == LOT_D - 2;
    }

    /** The ground floor's feet (two steps up from the street) and the storey height (the floors are tall). */
    public static final int F = 2, H = 5, STOREYS = 4;
    /** The basement's feet. */
    public static final int BASE = F - H;
    /** The roof slab; the roof's feet are one over. */
    public static final int ROOF = F + STOREYS * H - 1;
    /** The block's walls. */
    public static final int X0 = 2, X1 = 44, Z0 = 12, Z1 = 36, MID = 23;
    /** The grand stair: three wide, its flights stacked from the basement to the roof, climbing away from the street. */
    public static final int SX0 = 22, SX1 = 24, SZ = 30;
    /** The columns the stalls are built round. */
    public static final int[] COL_X = {8, 16, 30, 38}, COL_Z = {19, 26};
    /** The cinema on the third storey [CANON: a small cinema]: its walls. */
    public static final int CX0 = 10, CX1 = 36, CZ1 = 22;
    /** The board's front and the emblem's middle. */
    static final int BOARD_Z = 10, EMBLEM_Y = 23;

    /** The feet of storey k (0 the ground floor, -1 the basement). */
    public static int floor(int k) {
        return F + k * H;
    }

    static final Block COLUMN = ModBlocks.SMOKE_STAINED_CONCRETE.get();
    static final Block FLOOR = Blocks.POLISHED_ANDESITE;

    /** Amber terracotta [CANON panel: the store glows orange-brown], streaked brown, dark bands at the floors. */
    static HoleKit.Palette palette() {
        return new HoleKit.Palette("store", Blocks.TERRACOTTA.defaultBlockState(), Blocks.ORANGE_TERRACOTTA.defaultBlockState(),
                Blocks.BROWN_TERRACOTTA.defaultBlockState(), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(),
                Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS,
                Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.POLISHED_BLACKSTONE_BRICK_WALL, Blocks.BROWN_STAINED_GLASS_PANE,
                Blocks.SPRUCE_DOOR, FLOOR, Blocks.POLISHED_ANDESITE_STAIRS);
    }

    // -------------------------------------------------------------------------------------------- the 中央デパート board

    /** 中央デパート, seven high, a column apart; '#' is a letter. */
    static final String[][] GLYPHS = {
            {"...#...", "#######", "#..#..#", "#..#..#", "#######", "...#...", "...#..."},
            {"...#...", ".#####.", ".#.#.#.", "#######", "...#...", "..#.#..", "##...##"},
            {"....#.#", "####...", ".......", "#######", "...#...", "..#....", "##....."},
            {"....###", "..#.#.#", "..#.###", ".#...#.", ".#....#", "#.....#", "#......"},
            {".....", ".....", ".....", "#####", ".....", ".....", "....."},
            {".#...", ".#...", ".##..", ".#.#.", ".#..#", ".#...", ".#..."},
    };

    // ------------------------------------------------------------------------------------------------- the trades

    /** What a stall sells: its sign, its colour, its keeper. */
    enum Trade {
        VEG("VEGETABLES", "八百屋", Blocks.LIME_WOOL, VillagerProfession.FARMER),
        FISH("FISH", "魚", Blocks.LIGHT_BLUE_WOOL, VillagerProfession.FISHERMAN),
        MEAT("MEAT", "肉", Blocks.RED_WOOL, VillagerProfession.BUTCHER),
        SWEETS("SWEETS", "菓子", Blocks.PINK_WOOL, VillagerProfession.FARMER),
        RICE("RICE & DRY", "米", Blocks.YELLOW_WOOL, VillagerProfession.FARMER),
        TEA("TEA & HERBS", "茶", Blocks.GREEN_WOOL, VillagerProfession.CLERIC),
        CLOTH("CLOTH", "布", Blocks.PURPLE_WOOL, VillagerProfession.SHEPHERD),
        CLOTHES("CLOTHES", "服", Blocks.BLUE_WOOL, VillagerProfession.LEATHERWORKER),
        BEDDING("FUTONS", "布団", Blocks.WHITE_WOOL, VillagerProfession.SHEPHERD),
        POTS("POTS & PANS", "鍋", Blocks.LIGHT_GRAY_WOOL, VillagerProfession.MASON),
        LAMPS("LAMPS", "灯", Blocks.ORANGE_WOOL, VillagerProfession.LIBRARIAN),
        TOOLS("TOOLS", "工具", Blocks.GRAY_WOOL, VillagerProfession.TOOLSMITH),
        RADIO("RADIOS", "電器", Blocks.CYAN_WOOL, VillagerProfession.LIBRARIAN),
        JUNK("SECONDHAND", "古物", Blocks.BROWN_WOOL, VillagerProfession.ARMORER),
        BOOKS("BOOKS", "本", Blocks.BLACK_WOOL, VillagerProfession.LIBRARIAN);

        final String label, kanji;
        final Block band;
        final VillagerProfession keeper;

        Trade(String label, String kanji, Block band, VillagerProfession keeper) {
            this.label = label;
            this.kanji = kanji;
            this.band = band;
            this.keeper = keeper;
        }
    }

    static final Trade[] FOOD = {Trade.VEG, Trade.FISH, Trade.MEAT, Trade.SWEETS, Trade.RICE, Trade.TEA, Trade.POTS, Trade.VEG};
    static final Trade[] GOODS = {Trade.CLOTH, Trade.CLOTHES, Trade.BEDDING, Trade.POTS, Trade.LAMPS, Trade.TOOLS, Trade.CLOTHES, Trade.CLOTH};
    static final Trade[] SECONDHAND = {Trade.RADIO, Trade.JUNK, Trade.BOOKS, Trade.TOOLS, Trade.LAMPS, Trade.JUNK};

    /** One stall slot: a column, the side it faces (-1 north, +1 south), the storey. */
    record Slot(int cx, int cz, int side, int k) {}

    /**
     * Every stall in the store and its trade, in a fixed order. Drawn first from the painter's random, so the residents'
     * pass (a fresh painter from the same seed) deals the same trades out.
     */
    static java.util.Map<Slot, Trade> trades(TownRandom r) {
        java.util.Map<Slot, Trade> out = new java.util.LinkedHashMap<>();
        for (int k = 0; k <= 2; k++) {
            Trade[] pool = k == 0 ? FOOD : k == 1 ? GOODS : SECONDHAND;
            int turn = r.nextInt(pool.length);
            int i = 0;
            for (int cz : COL_Z)
                for (int cx : COL_X)
                    for (int side : new int[]{-1, 1}) {
                        // The cinema takes the front columns' middle on the third storey; its side bays are store rooms.
                        if (k == 2 && cz == COL_Z[0]) continue;
                        Trade t = pool[(turn + i * 3 + (i / pool.length)) % pool.length];
                        // One stall in nine shut up under a sheet.
                        out.put(new Slot(cx, cz, side, k), r.nextInt(9) == 0 ? null : t);
                        i++;
                    }
        }
        return out;
    }

    // ---------------------------------------------------------------------------------------------------- building

    public static void paint(Canvas c, TownFrame frame, Lot lot) {
        Painter p = Painter.mirrored(frame, CityPlan.GROUND_Y, lot.hash(), new CanvasSink(c));
        build(new B(p, palette(), lot.hash()));
    }

    static void build(B b) {
        java.util.Map<Slot, Trade> trades = trades(b.r);
        HoleKit.site(b, ROOF + 18, 0);
        ground(b);
        basementShell(b);
        shell(b);
        shoulders(b);
        frontispiece(b);
        columns(b);
        front(b);
        board(b);
        emblem(b);
        windows(b);
        basement(b);
        groundFloor(b, trades);
        secondFloor(b, trades);
        thirdFloor(b, trades);
        topFloor(b);
        roof(b);
        for (int k = -1; k < STOREYS; k++) flight(b, floor(k));
        rails(b);
        yard(b);
        forecourt(b);
        outside(b);
    }

    /** The residents: stallholders, the noodle cook, the projectionist, a clerk, the forecourt's cooks. */
    static void residents(Painter p) {
        java.util.Map<Slot, Trade> trades = trades(p.rng);
        // The first stall on each of the three market floors that is open, and the second on the ground floor.
        int[] wanted = {2, 1, 1};
        for (var e : trades.entrySet()) {
            Slot s = e.getKey();
            if (e.getValue() == null || wanted[s.k()] == 0) continue;
            wanted[s.k()]--;
            p.villager(s.cx() + 1, floor(s.k()), s.cz() + s.side(), e.getValue().keeper);
        }
        p.villager(10, F, 34, VillagerProfession.BUTCHER);
        p.villager(MID + 1, floor(2), CZ1 + 1, VillagerProfession.LIBRARIAN);
        p.villager(6, floor(3), 12, VillagerProfession.CARTOGRAPHER);
        p.villager(6, 0, 3, VillagerProfession.BUTCHER);
        p.villager(40, 0, 3, VillagerProfession.FARMER);
    }

    /** The professions of the residents a store posts, in order (for the tour's check). */
    public static java.util.List<VillagerProfession> expectedResidents(TownFrame frame, long seed) {
        java.util.List<VillagerProfession> out = new java.util.ArrayList<>();
        Painter p = Painter.mirrored(frame, CityPlan.GROUND_Y, seed, new Painter.Sink() {
            public boolean inside(net.minecraft.core.BlockPos pos) { return true; }
            public void set(net.minecraft.core.BlockPos pos, BlockState state) {}
            public BlockState get(net.minecraft.core.BlockPos pos) { return Blocks.AIR.defaultBlockState(); }
            public void loot(net.minecraft.core.BlockPos pos, net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> table) {}
            public void sign(net.minecraft.core.BlockPos pos, String[] lines) {}
            public void villager(net.minecraft.core.BlockPos pos, VillagerProfession profession) { out.add(profession); }
        });
        residents(p);
        return out;
    }

    // ---------------------------------------------------------------------------------------------------- the shell

    /** The ground round the block: the forecourt's paving, the side passages, the yard. */
    static void ground(B b) {
        Painter p = b.p;
        BlockState[] paving = {Blocks.POLISHED_ANDESITE.defaultBlockState(), Blocks.STONE_BRICKS.defaultBlockState(),
                Blocks.POLISHED_ANDESITE.defaultBlockState(), Blocks.CRACKED_STONE_BRICKS.defaultBlockState(),
                Blocks.POLISHED_ANDESITE.defaultBlockState(), Blocks.GRAVEL.defaultBlockState()};
        BlockState[] yard = {Blocks.COARSE_DIRT.defaultBlockState(), Blocks.PACKED_MUD.defaultBlockState(),
                Blocks.GRAVEL.defaultBlockState(), Blocks.POLISHED_ANDESITE.defaultBlockState()};
        for (int z = 0; z < b.d; z++)
            for (int x = 0; x < b.w; x++) {
                boolean back = z > Z1;
                BlockState[] g = back ? yard : paving;
                p.set(x, -1, z, g[(int) Math.floorMod(b.h(x, -1, z), g.length)]);
            }
    }

    /** The basement: dug under the whole block, stone-brick walls, a concrete floor. */
    static void basementShell(B b) {
        Painter p = b.p;
        int y = BASE;
        p.fill(X0, y - 1, Z0, X1, 0, Z1, Blocks.STONE_BRICKS);
        p.air(X0 + 1, y, Z0 + 1, X1 - 1, 0, Z1 - 1);
        p.fill(X0 + 1, y - 1, Z0 + 1, X1 - 1, y - 1, Z1 - 1, FLOOR);
    }

    /**
     * The block: walls from the podium to the roof, the floors, a dark band and lip at every floor [CANON panel: the dark
     * lines across the store], pilasters at the corners.
     */
    static void shell(B b) {
        Painter p = b.p;
        for (int y = 0; y < ROOF; y++) {
            for (int x = X0; x <= X1; x++) {
                b.wallAt(x, y, Z0);
                b.wallAt(x, y, Z1);
            }
            for (int z = Z0 + 1; z < Z1; z++) {
                b.wallAt(X0, y, z);
                b.wallAt(X1, y, z);
            }
        }
        // The podium: two courses of dark brick, the ground floor on it.
        p.walls(X0, Z0, X1, Z1, 0, 1, b.pal.plinth());
        for (int k = 0; k <= STOREYS; k++) {
            int y = floor(k) - 1;
            p.fill(X0 + 1, y, Z0 + 1, X1 - 1, y, Z1 - 1, FLOOR);
            if (k == 0) continue;
            p.walls(X0, Z0, X1, Z1, y, y, b.pal.trim());
            if (k == STOREYS) continue;
            for (int x = X0; x <= X1; x++) p.set(x, y, Z1 + 1, b.trimSlab(false));
            for (int z = Z0; z <= Z1; z++) {
                p.set(X0 - 1, y, z, b.trimSlab(false));
                p.set(X1 + 1, y, z, b.trimSlab(false));
            }
        }
        for (int y = 0; y < ROOF; y++) {
            p.set(X0, y, Z0, b.pal.trim());
            p.set(X1, y, Z0, b.pal.trim());
            p.set(X0, y, Z1, b.pal.trim());
            p.set(X1, y, Z1, b.pal.trim());
        }
    }

    /**
     * The top storey's shoulders [CANON panel: the broad boxes either side of the emblem at the top]: rooms run out over
     * the forecourt and a block past each side, held on corbels.
     */
    static void shoulders(B b) {
        Painter p = b.p;
        int y0 = floor(3) - 1;
        for (int[] s : new int[][]{{0, 13}, {33, 46}}) {
            int x0 = s[0], x1 = s[1], z0 = 8, z1 = 16;
            boolean west = x0 == 0;
            for (int y = y0 + 1; y < ROOF; y++)
                for (int x = x0; x <= x1; x++)
                    for (int z = z0; z <= z1; z++) {
                        boolean outer = west ? x == x0 : x == x1, inner = west ? x == x1 : x == x0;
                        boolean back = z == z1 && (x < X0 || x > X1);
                        if (z == z0 || outer || inner || back) b.wallAt(x, y, z);
                        else p.set(x, y, z, Blocks.AIR.defaultBlockState());
                    }
            p.fill(x0 + 1, y0, z0 + 1, x1 - 1, y0, z1, FLOOR);
            p.fill(x0, y0, z0, x1, y0, z0, b.pal.trim());
            p.fill(x0, ROOF, z0, x1, ROOF, z1, b.pal.trim());
            p.fill(x0 + 1, ROOF, z0 + 1, x1 - 1, ROOF, z1, Blocks.SMOOTH_STONE);
            for (int y = y0; y < ROOF; y++) {
                p.set(x0, y, z0, b.pal.trim());
                p.set(x1, y, z0, b.pal.trim());
            }
            // Corbels under the overhang: along the front, and down the side where it passes the block.
            for (int x = x0; x <= x1; x++) p.set(x, y0 - 1, z0, b.trimStair(S, true));
            int side = x0 == 0 ? x0 : x1;
            for (int z = z0 + 1; z <= z1; z++) p.set(side, y0 - 1, z, b.trimStair(x0 == 0 ? E : W, true));
        }
    }

    /**
     * The tower in the middle of the front that carries the emblem [CANON panel]: a face a block proud of the wall from
     * the second storey up, rising ten blocks over the roof as a box three deep.
     */
    static void frontispiece(B b) {
        Painter p = b.p;
        int x0 = 14, x1 = 32, top = ROOF + 10;
        for (int y = floor(1); y <= top; y++)
            for (int x = x0; x <= x1; x++) p.set(x, y, Z0 - 1, face(b, x, y, Z0 - 1, top));
        for (int y = ROOF + 1; y <= top; y++)
            for (int z = Z0; z <= Z0 + 2; z++) {
                p.set(x0, y, z, face(b, x0, y, z, top));
                p.set(x1, y, z, face(b, x1, y, z, top));
                if (z == Z0 + 2) for (int x = x0; x <= x1; x++) p.set(x, y, z, face(b, x, y, z, top));
            }
        p.fill(x0 + 1, ROOF + 1, Z0, x1 - 1, top, Z0 + 1, Blocks.AIR);
        p.fill(x0, top + 1, Z0 - 1, x1, top + 1, Z0 + 2, b.pal.trim());
        for (int x = x0 - 1; x <= x1 + 1; x++) p.set(x, top + 1, Z0 - 2, b.trimStair(S, true));
        for (int y = floor(1); y <= top; y++) {
            p.set(x0, y, Z0 - 1, b.pal.trim());
            p.set(x1, y, Z0 - 1, b.pal.trim());
        }
        // The back of the box over the roof: a dark course round it, and the door the sign men use to reach the lamps.
        int band = ROOF + 5;
        for (int x = x0; x <= x1; x++) p.set(x, band, Z0 + 2, b.pal.trim());
        for (int z = Z0; z <= Z0 + 2; z++) {
            p.set(x0, band, z, b.pal.trim());
            p.set(x1, band, z, b.pal.trim());
        }
        p.door(MID, ROOF + 1, Z0 + 2, Blocks.IRON_DOOR, S, false);
        p.set(MID, ROOF + 3, Z0 + 2, b.pal.trim());
        p.set(MID, ROOF + 4, Z0 + 3, b.trimStair(N, true));
        p.lantern(MID, ROOF + 3, Z0 + 3, true);
        p.sign(MID + 1, ROOF + 2, Z0 + 3, Blocks.SPRUCE_WALL_SIGN, S, "", "SIGN ROOM", "staff only", "");
        // Lamps along the top that light the emblem.
        for (int x = x0 + 2; x <= x1 - 2; x += 4) p.lantern(x, top + 2, Z0, false);
    }

    /**
     * The tower's face: no rain streaks rising from its foot as the walls have ({@link HoleKit.B#wall}), only short ones
     * hanging under the cap, and the odd aged block.
     */
    static BlockState face(B b, int x, int y, int z, int top) {
        long col = b.h(x, 0, z);
        int hang = (int) Math.floorMod(col >>> 8, 3) + 1;
        if (Math.floorMod(col, 4) == 0 && y > top - hang) return b.pal.stain();
        if (Math.floorMod(b.h(x, y, z), 13) == 0) return b.pal.aged();
        return b.pal.wall();
    }

    /** The columns the stalls are built round, floor to ceiling on every storey. */
    static void columns(B b) {
        for (int k = -1; k < STOREYS; k++) {
            int y = floor(k);
            for (int cx : COL_X)
                for (int cz : COL_Z) b.p.fill(cx, y, cz, cx, y + H - 2, cz, COLUMN);
        }
    }

    /**
     * One flight of the grand stair, from the storey at {@code base} to the next: three wide, five steps climbing away from
     * the street, the top step flush with the floor above, three clear over every step.
     */
    static void flight(B b, int base) {
        Painter p = b.p;
        for (int i = 0; i < H; i++) {
            int z = SZ + i;
            for (int x = SX0; x <= SX1; x++) {
                p.set(x, base + i, z, Painter.stair(b.pal.stairs(), S, false));
                p.air(x, base + i + 1, z, x, base + i + 3, z);
            }
        }
    }

    /** Rails along the stair well on every floor it opens into. */
    static void rails(B b) {
        for (int k = 0; k <= STOREYS; k++) {
            int y = floor(k);
            for (int z = SZ + 1; z <= SZ + 4; z++) {
                b.p.set(SX0 - 1, y, z, Blocks.DARK_OAK_FENCE);
                b.p.set(SX1 + 1, y, z, Blocks.DARK_OAK_FENCE);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------- the street front

    /**
     * The entrance [CANON panel]: two broad steps up to a porch under a deep canopy, the doors standing open, display
     * windows either side; vents to the basement low in the podium.
     */
    static void front(B b) {
        Painter p = b.p;
        int sx0 = 13, sx1 = 33;
        // The steps and the porch.
        for (int x = sx0; x <= sx1; x++) {
            p.set(x, 0, 8, Painter.stair(Blocks.POLISHED_ANDESITE_STAIRS, S, false));
            p.set(x, 0, 9, Blocks.POLISHED_ANDESITE);
            p.set(x, 1, 9, Painter.stair(Blocks.POLISHED_ANDESITE_STAIRS, S, false));
            p.fill(x, 0, 10, x, 1, Z0 - 1, Blocks.POLISHED_ANDESITE);
        }
        for (int z = 8; z < Z0; z++) {
            p.fill(sx0 - 1, 0, z, sx0 - 1, 1, z, b.pal.plinth());
            p.fill(sx1 + 1, 0, z, sx1 + 1, 1, z, b.pal.plinth());
        }
        p.set(sx0 - 1, 2, 8, Blocks.LANTERN.defaultBlockState());
        p.set(sx1 + 1, 2, 8, Blocks.LANTERN.defaultBlockState());
        // The canopy: a slab over the porch and steps, its fascia a dark band, lamps under it.
        int cy = floor(1) - 1;
        p.fill(sx0 - 1, cy, 7, sx1 + 1, cy, Z0 - 1, b.pal.trim());
        for (int x = sx0 - 2; x <= sx1 + 2; x++) p.set(x, cy, 6, b.trimStair(S, true));
        for (int z = 7; z < Z0; z++) {
            p.set(sx0 - 2, cy, z, b.trimStair(E, true));
            p.set(sx1 + 2, cy, z, b.trimStair(W, true));
        }
        for (int x = sx0 + 2; x <= sx1 - 2; x += 4) p.lantern(x, cy - 1, 9, true);
        // The doorway: five wide, open; a transom of glass over it.
        p.air(MID - 2, F, Z0, MID + 2, F + 2, Z0);
        for (int x = MID - 2; x <= MID + 2; x++) p.set(x, F + 3, Z0, Blocks.ORANGE_STAINED_GLASS_PANE);
        for (int y = F; y <= F + 3; y++) {
            p.set(MID - 3, y, Z0, b.pal.trim());
            p.set(MID + 3, y, Z0, b.pal.trim());
        }
        // Display windows, mullioned.
        for (int x = X0 + 1; x <= X1 - 1; x++) {
            if (Math.abs(x - MID) <= 3) continue;
            boolean mullion = Math.floorMod(x - MID, 4) == 0;
            for (int y = F; y <= F + 2; y++)
                p.set(x, y, Z0, mullion ? b.pal.trim() : Blocks.BROWN_STAINED_GLASS_PANE.defaultBlockState());
        }
        // Vents to the basement in the podium, beside the porch.
        for (int x = X0 + 2; x <= sx0 - 3; x += 3) p.set(x, 0, Z0, Blocks.IRON_BARS);
        for (int x = sx1 + 3; x <= X1 - 2; x += 3) p.set(x, 0, Z0, Blocks.IRON_BARS);
        // The directory by the door.
        p.sign(MID - 4, F + 1, Z0 - 1, Blocks.SPRUCE_WALL_SIGN, N, "CENTRAL", "DEPARTMENT", "STORE", "中央デパート");
        p.sign(MID + 4, F + 1, Z0 - 1, Blocks.SPRUCE_WALL_SIGN, N, "B1 STORES", "1 FOOD", "2 GOODS", "3 CINEMA");
    }

    /**
     * The board [CANON panel]: 中央デパート in black on a lit amber ground, the width of the store, on brackets out from
     * the second storey and standing on the canopy.
     */
    static void board(B b) {
        Painter p = b.p;
        int z = BOARD_Z, y0 = floor(1), top = y0 + 8;
        int width = 0;
        for (String[] g : GLYPHS) width += g[0].length();
        width += GLYPHS.length - 1;
        int x0 = MID - width / 2;
        p.fill(0, y0, z, b.w - 1, top, z, b.pal.trim());
        p.fill(1, y0 + 1, z, b.w - 2, top - 1, z, Blocks.OCHRE_FROGLIGHT);
        int x = x0;
        for (String[] g : GLYPHS) {
            for (int row = 0; row < g.length; row++)
                for (int col = 0; col < g[row].length(); col++)
                    if (g[row].charAt(col) == '#') p.set(x + col, top - 1 - row, z, Blocks.BLACK_CONCRETE);
            x += g[0].length() + 1;
        }
        // Brackets back to the wall, and the board's top lip.
        for (int bx : new int[]{3, 13, 33, 43})
            for (int y = y0; y <= top; y++) p.set(bx, y, z + 1, b.pal.trim());
        for (int bx = 0; bx < b.w; bx++) p.set(bx, top, z - 1, b.trimSlab(false));
    }

    /** The ancient emblem of the Hole [CANON: the store's symbol], a ring round a ring, black on the tower's face. */
    static void emblem(B b) {
        int r = 7;
        // A plain ground inside the rings, so no weathering reads as part of the sign.
        for (int dy = -r - 1; dy <= r + 1; dy++)
            for (int dx = -r - 1; dx <= r + 1; dx++)
                if (dx * dx + dy * dy <= 64) b.p.set(MID + dx, EMBLEM_Y + dy, Z0 - 1, b.pal.wall());
        for (int dy = -r; dy <= r; dy++)
            for (int dx = -r; dx <= r; dx++) {
                double d = Math.sqrt(dx * dx + dy * dy);
                if (d >= 5.3 && d <= 7.4 || d >= 2.3 && d <= 3.6)
                    b.p.set(MID + dx, EMBLEM_Y + dy, Z0 - 1, Blocks.BLACK_CONCRETE);
            }
    }

    /**
     * Windows: tall narrow lights in pairs down the sides and back [CANON panel: rows of tall lit windows], wide ones in
     * the shoulders' fronts.
     */
    static void windows(B b) {
        Painter p = b.p;
        BlockState amber = Blocks.ORANGE_STAINED_GLASS_PANE.defaultBlockState(), brown = Blocks.BROWN_STAINED_GLASS_PANE.defaultBlockState();
        for (int k = 0; k < STOREYS; k++) {
            int y = floor(k);
            for (int z = Z0 + 2; z <= Z1 - 2; z++) {
                if (Math.floorMod(z - Z0, 3) == 0) continue;
                for (int dy = 1; dy <= 3; dy++) {
                    BlockState g = (b.h(z, y + dy, k) & 3) == 0 ? amber : brown;
                    if (!(k == 3 && z <= 16)) p.set(X0, y + dy, z, g);
                    if (!(k == 3 && z <= 16)) p.set(X1, y + dy, z, g);
                }
            }
            for (int x = X0 + 2; x <= X1 - 2; x++) {
                if (Math.floorMod(x - X0, 3) == 0 || k == 0 && x >= 15 && x <= 31) continue;
                for (int dy = 1; dy <= 3; dy++) p.set(x, y + dy, Z1, (b.h(x, y + dy, 99) & 3) == 0 ? amber : brown);
            }
        }
        // The shoulders: a band of glass across each front and down each side.
        int y = floor(3);
        for (int[] s : new int[][]{{1, 12}, {34, 45}}) {
            for (int x = s[0]; x <= s[1]; x++) {
                if (Math.floorMod(x - s[0], 4) == 3) continue;
                for (int dy = 1; dy <= 2; dy++) p.set(x, y + dy, 8, (b.h(x, dy, 8) & 1) == 0 ? amber : brown);
            }
            int side = s[0] == 1 ? 0 : 46;
            for (int z = 9; z <= 15; z += 2)
                for (int dy = 1; dy <= 2; dy++) p.set(side, y + dy, z, brown);
        }
    }

    // ----------------------------------------------------------------------------------------------------- stalls

    /**
     * A stall improvised at a column [CANON: "entire shops improvised in the columns of the building"]: a shelf wall built
     * out from the column, the keeper's space before it, a counter on the aisle with the goods on it, a band of the
     * trade's colour over the counter with its name, a lamp. A null trade is a stall shut up under a sheet.
     */
    static void stall(B b, Slot s, Trade t) {
        Painter p = b.p;
        TownRandom r = b.r;
        int cx = s.cx(), cz = s.cz(), y = floor(s.k()), side = s.side();
        int keep = cz + side, counter = cz + 2 * side, aisle = cz + 3 * side;
        Direction out = side < 0 ? N : S;
        // The shelf wall, three high (shared with the stall on the column's other face).
        for (int x = cx - 2; x <= cx + 2; x++) {
            if (x == cx) continue;
            p.barrel(x, y, cz, Direction.UP, r.nextInt(5) == 0 ? HoleKit.DEPARTMENT : null);
            p.set(x, y + 1, cz, shelf(t, r, 0));
            p.set(x, y + 2, cz, shelf(t, r, 1));
        }
        // A post at the far end, the near end open for the keeper.
        p.fill(cx + 2, y, keep, cx + 2, y + 2, keep, Blocks.SPRUCE_FENCE);
        if (t == null) {
            // Shut: the counter under a sheet, the band dark.
            for (int x = cx - 2; x <= cx + 2; x++) {
                p.set(x, y, counter, Blocks.SPRUCE_PLANKS);
                p.set(x, y + 1, counter, Blocks.LIGHT_GRAY_CARPET);
                p.set(x, y + 3, counter, Blocks.GRAY_WOOL);
            }
            p.sign(cx, y + 3, aisle, Blocks.SPRUCE_WALL_SIGN, out, "", "closed", "", "");
            return;
        }
        for (int x = cx - 2; x <= cx + 2; x++) {
            p.set(x, y, counter, counter(t, x - cx));
            BlockState top = goods(t, r, x - cx);
            if (top != null) p.set(x, y + 1, counter, top);
            p.set(x, y + 3, counter, t.band);
        }
        p.sign(cx - 1, y + 3, aisle, Blocks.SPRUCE_WALL_SIGN, out, "", t.label, t.kanji, "");
        p.sign(cx + 1, y + 3, aisle, Blocks.SPRUCE_WALL_SIGN, out, "", t.kanji, t.label, "");
        p.lantern(cx, y + 3, keep, true);
        // What hangs over the keeper: meat on hooks, garments on the shelf, lamps from the ceiling.
        switch (t) {
            case MEAT -> {
                for (int x = cx - 1; x <= cx + 1; x += 2) {
                    p.set(x, y + 3, keep, Blocks.CHAIN.defaultBlockState());
                    p.set(x, y + 2, keep, HoleHungryBug.meat(x == cx - 1 ? HungMeatBlock.Kind.HAM : HungMeatBlock.Kind.SAUSAGES));
                }
            }
            case CLOTHES -> {
                String[] dyes = {"red", "blue", "white", "black", "brown", "gray", "green", "yellow"};
                String[] cuts = {"stripe_center", "half_horizontal", "border", "stripe_downright", "triangles_bottom"};
                for (int x = cx - 2; x <= cx + 2; x++) {
                    if (x == cx) continue;
                    p.banner(x, y + 2, keep, wallBanner(r), out, r.pick(cuts), r.pick(dyes));
                }
            }
            case LAMPS -> {
                for (int x = cx - 2; x <= cx + 2; x += 2) {
                    p.set(x, y + 3, aisle, Blocks.CHAIN.defaultBlockState());
                    if (r.nextInt(3) == 0) p.soulLantern(x, y + 2, aisle, true);
                    else p.lantern(x, y + 2, aisle, true);
                }
            }
            default -> {}
        }
    }

    static Block wallBanner(TownRandom r) {
        Block[] c = {Blocks.WHITE_WALL_BANNER, Blocks.LIGHT_GRAY_WALL_BANNER, Blocks.BROWN_WALL_BANNER, Blocks.ORANGE_WALL_BANNER,
                Blocks.CYAN_WALL_BANNER, Blocks.PURPLE_WALL_BANNER};
        return r.pick(c);
    }

    /** A stall's counter: planks or logs; tiled white for the wet trades. */
    static BlockState counter(Trade t, int i) {
        return switch (t) {
            case FISH, MEAT -> Blocks.WHITE_CONCRETE.defaultBlockState();
            case RICE -> (i & 1) == 0 ? Blocks.HAY_BLOCK.defaultBlockState() : Blocks.BARREL.defaultBlockState();
            case TOOLS, JUNK, RADIO -> Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X);
            default -> Blocks.SPRUCE_PLANKS.defaultBlockState();
        };
    }

    /** What stands on a stall's counter at position i (-2..2 along it), or nothing. */
    static BlockState goods(Trade t, TownRandom r, int i) {
        return switch (t) {
            case VEG -> r.pick(new Block[]{Blocks.PUMPKIN, Blocks.MELON, Blocks.POTTED_FERN, Blocks.POTTED_BAMBOO,
                    Blocks.POTTED_BROWN_MUSHROOM, Blocks.POTTED_RED_MUSHROOM}).defaultBlockState();
            case FISH -> i == 0 ? Blocks.PACKED_ICE.defaultBlockState() : (i & 1) == 0 ? Blocks.DRIED_KELP_BLOCK.defaultBlockState()
                    : Blocks.SEA_PICKLE.defaultBlockState().setValue(BlockStateProperties.PICKLES, 1 + r.nextInt(4))
                            .setValue(BlockStateProperties.WATERLOGGED, false);
            case MEAT -> i == 0 ? Blocks.SMOOTH_STONE_SLAB.defaultBlockState() : null;
            case SWEETS -> i == 0 ? Blocks.CANDLE_CAKE.defaultBlockState() : (i & 1) == 0 ? Blocks.CAKE.defaultBlockState()
                    : Blocks.HONEYCOMB_BLOCK.defaultBlockState();
            case RICE -> (i & 1) == 0 ? null : Blocks.COMPOSTER.defaultBlockState();
            case TEA -> (i & 1) == 0 ? Blocks.BREWING_STAND.defaultBlockState() : HoleKit.pot(r);
            case CLOTH -> r.pick(new Block[]{Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.WHITE_WOOL, Blocks.BROWN_WOOL,
                    Blocks.GREEN_WOOL, Blocks.PURPLE_WOOL}).defaultBlockState();
            case CLOTHES -> i == 0 ? Blocks.LIGHT_GRAY_CARPET.defaultBlockState() : null;
            case BEDDING -> r.pick(new Block[]{Blocks.WHITE_WOOL, Blocks.LIGHT_GRAY_WOOL, Blocks.WHITE_CARPET}).defaultBlockState();
            case POTS -> r.pick(new Block[]{Blocks.CAULDRON, Blocks.DECORATED_POT, Blocks.FLOWER_POT, Blocks.CAULDRON}).defaultBlockState();
            case LAMPS -> (i & 1) == 0 ? Blocks.LANTERN.defaultBlockState()
                    : Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 1 + r.nextInt(4));
            case TOOLS -> r.pick(new Block[]{Blocks.GRINDSTONE, Blocks.CHIPPED_ANVIL, Blocks.STONECUTTER, Blocks.SMITHING_TABLE})
                    .defaultBlockState();
            case RADIO -> (i & 1) == 0 ? Blocks.NOTE_BLOCK.defaultBlockState() : Blocks.JUKEBOX.defaultBlockState();
            case JUNK -> r.pick(new Block[]{Blocks.CAULDRON, Blocks.CHAIN, Blocks.DAMAGED_ANVIL, Blocks.FLOWER_POT}).defaultBlockState();
            case BOOKS -> (i & 1) == 0 ? Blocks.CHISELED_BOOKSHELF.defaultBlockState() : Blocks.LECTERN.defaultBlockState();
        };
    }

    /** The shelf wall behind a stall, row 0 (waist) or 1 (head). */
    static BlockState shelf(Trade t, TownRandom r, int row) {
        if (t == null) return Blocks.BARREL.defaultBlockState();
        return switch (t) {
            case VEG, RICE -> row == 0 ? Blocks.HAY_BLOCK.defaultBlockState() : Blocks.COMPOSTER.defaultBlockState();
            case FISH -> row == 0 ? Blocks.BARREL.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
            case MEAT -> Blocks.WHITE_CONCRETE.defaultBlockState();
            case SWEETS, TEA -> row == 0 ? Blocks.BARREL.defaultBlockState() : Blocks.CHISELED_BOOKSHELF.defaultBlockState();
            case CLOTH, BEDDING -> r.pick(new Block[]{Blocks.WHITE_WOOL, Blocks.RED_WOOL, Blocks.LIGHT_GRAY_WOOL, Blocks.BLUE_WOOL,
                    Blocks.BROWN_WOOL}).defaultBlockState();
            case CLOTHES -> Blocks.SPRUCE_PLANKS.defaultBlockState();
            case POTS, LAMPS, JUNK, TOOLS, RADIO -> row == 0 ? Blocks.BARREL.defaultBlockState() : Blocks.BOOKSHELF.defaultBlockState();
            case BOOKS -> Blocks.BOOKSHELF.defaultBlockState();
        };
    }

    /** Ceiling lights over the aisles: bulbs on chains. */
    static void lights(B b, int k) {
        int y = floor(k) + H - 1;
        for (int x : new int[]{5, 11, 20, 26, 35, 41})
            for (int z : new int[]{14, 23, 33}) {
                if (x >= SX0 - 2 && x <= SX1 + 2 && z >= SZ) continue;
                HoleKit.bulb(b, x, y, z, 0);
            }
    }

    // ------------------------------------------------------------------------------------------------------- floors

    /**
     * The ground floor [CANON: the market]: the food stalls round the columns, the noodle shop [CANON] along the back wall
     * to the left, a grocer's to the right; the information counter by the door.
     */
    static void groundFloor(B b, java.util.Map<Slot, Trade> trades) {
        Painter p = b.p;
        stalls(b, trades, 0);
        lights(b, 0);
        noodles(b);
        grocer(b, 28, X1 - 1, F);
        // The information counter.
        for (int x = 14; x <= 18; x++) p.set(x, F, 15, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
        p.set(14, F + 1, 15, Blocks.BELL.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.FLOOR));
        p.set(18, F + 1, 15, HoleKit.pot(b.r));
        p.sign(16, F, 14, Blocks.SPRUCE_WALL_SIGN, N, "", "INFORMATION", "案内", "");
        p.set(16, F, 16, Painter.stair(Blocks.SPRUCE_STAIRS, S, false));
        // A bench for the tired, and the floor's notice.
        for (int x = 28; x <= 31; x++) p.set(x, F, 13, Painter.stair(Blocks.SPRUCE_STAIRS, N, false));
        p.sign(MID, F + 2, Z1 - 1, Blocks.SPRUCE_WALL_SIGN, N, "", "↑ GOODS", "↑ CINEMA", "↓ STORES");
        p.probe("market", MID, F, 22);
    }

    /**
     * The noodle shop [CANON: Nikaido gives her gyoza away in front of it, and its owner is furious]: stools at a long
     * counter under a noren, the kitchen behind with its pots of broth and the stove.
     */
    static void noodles(B b) {
        Painter p = b.p;
        int x0 = X0 + 2, x1 = 18, y = F;
        for (int x = x0; x <= x1; x++) {
            p.set(x, y, 32, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
            if ((x & 1) == 0 && x < x1) HoleKit.stool(b, x, y, 31);
            // The noren: cloth hung from a beam over the counter.
            p.set(x, y + 3, 32, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
            if (x % 3 != 0) p.banner(x, y + 3, 31, Blocks.WHITE_WALL_BANNER, N, "stripe_bottom", "red", "border", "red");
        }
        p.sign(9, y + 3, 31, Blocks.SPRUCE_WALL_SIGN, N, "", "NOODLES", "らーめん", "");
        p.sign(15, y + 3, 31, Blocks.SPRUCE_WALL_SIGN, N, "", "らーめん", "NOODLES", "");
        // Bowls and chopsticks on the counter.
        p.set(5, y + 1, 32, Blocks.FLOWER_POT);
        p.set(8, y + 1, 32, Blocks.FLOWER_POT);
        p.set(13, y + 1, 32, Blocks.FLOWER_POT);
        // The kitchen: pots of broth on the stove, the sink, the chopping block, shelves.
        for (int x = x0; x <= x0 + 5; x++) p.set(x, y, Z1 - 1, Blocks.BRICKS);
        p.set(x0 + 1, y + 1, Z1 - 1, Blocks.WATER_CAULDRON.defaultBlockState());
        p.set(x0 + 2, y + 1, Z1 - 1, HoleKit.lit(Blocks.CAMPFIRE).setValue(BlockStateProperties.SIGNAL_FIRE, false));
        p.set(x0 + 3, y + 1, Z1 - 1, Blocks.WATER_CAULDRON.defaultBlockState());
        p.set(x0 + 4, y + 1, Z1 - 1, HoleKit.lit(Blocks.SMOKER).setValue(BlockStateProperties.HORIZONTAL_FACING, N));
        p.set(x0 + 5, y + 1, Z1 - 1, Blocks.CAULDRON.defaultBlockState());
        p.set(x0 + 7, y, Z1 - 1, Blocks.WATER_CAULDRON.defaultBlockState());
        p.set(x0 + 8, y, Z1 - 1, Painter.slab(Blocks.SPRUCE_SLAB, true));
        p.set(x0 + 9, y, Z1 - 1, Blocks.BARREL.defaultBlockState());
        p.barrel(x0 + 10, y, Z1 - 1, N, HoleKit.DEPARTMENT);
        p.set(x0 + 11, y, Z1 - 1, Blocks.BARREL.defaultBlockState());
        p.set(x0 + 10, y + 1, Z1 - 1, Blocks.FLOWER_POT);
        // The hood and its pipe out through the wall.
        p.fill(x0, y + 3, Z1 - 1, x0 + 5, y + 3, Z1 - 1, Blocks.POLISHED_DEEPSLATE);
        HoleKit.pipeX(b, x0 + 6, x1 - 1, y + 3, Z1 - 1);
        HoleKit.bulb(b, 10, y + H - 1, 34, 0);
        // The ends of the counter: a gate at the wall, a rail and gate at the far end, so the cook keeps to the kitchen.
        p.set(x0 - 1, y, 32, Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, N));
        for (int z = 32; z <= Z1 - 1; z++)
            p.set(x1 + 1, y, z, z == 33 ? Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, E)
                    : Blocks.SPRUCE_FENCE.defaultBlockState());
        p.probe("noodles", 10, y, 30);
    }

    /** A grocer's along the back wall: shelves of stock, the till. */
    static void grocer(B b, int x0, int x1, int y) {
        Painter p = b.p;
        for (int x = x0; x <= x1; x++) {
            p.barrel(x, y, Z1 - 1, N, (x % 4 == 0) ? HoleKit.DEPARTMENT : null);
            p.set(x, y + 1, Z1 - 1, (x & 1) == 0 ? Blocks.BARREL.defaultBlockState() : Blocks.CHISELED_BOOKSHELF.defaultBlockState());
            if (x % 5 == 0) p.set(x, y + 2, Z1 - 1, HoleKit.pot(b.r));
        }
        for (int x = x0 + 2; x <= x1 - 2; x++) {
            if (x % 4 == 1) continue;
            p.set(x, y, 33, Blocks.BARREL.defaultBlockState());
            p.set(x, y + 1, 33, (x & 1) == 0 ? Blocks.PUMPKIN.defaultBlockState() : Blocks.MELON.defaultBlockState());
        }
        p.set(x0, y, 32, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z));
        p.set(x0, y + 1, 32, Blocks.LANTERN.defaultBlockState());
        p.sign(x0 + 3, y + 3, 31, Blocks.SPRUCE_WALL_SIGN, N, "", "GROCER", "食料品", "");
        p.set(x0 + 3, y + 3, 32, Blocks.YELLOW_WOOL);
        p.set(x0 + 2, y + 3, 32, Blocks.YELLOW_WOOL);
        p.set(x0 + 4, y + 3, 32, Blocks.YELLOW_WOOL);
    }

    static void stalls(B b, java.util.Map<Slot, Trade> trades, int k) {
        for (var e : trades.entrySet()) if (e.getKey().k() == k) stall(b, e.getKey(), e.getValue());
    }

    /** The second storey: cloth, clothes, futons, pots, lamps and tools; a furniture dealer and a tailor at the back. */
    static void secondFloor(B b, java.util.Map<Slot, Trade> trades) {
        Painter p = b.p;
        int y = floor(1);
        stalls(b, trades, 1);
        lights(b, 1);
        // The furniture dealer: chairs, tables, a bed, a wardrobe.
        for (int x = X0 + 2; x <= 18; x += 3) {
            p.set(x, y, 34, Painter.stair(Blocks.DARK_OAK_STAIRS, S, false));
            p.set(x + 1, y, 34, Blocks.DARK_OAK_FENCE);
            p.set(x + 1, y + 1, 34, Blocks.DARK_OAK_PRESSURE_PLATE);
        }
        p.bed(6, y, 32, W, Blocks.BROWN_BED);
        p.fill(X0 + 1, y, Z1 - 1, X0 + 1, y + 2, Z1 - 1, Blocks.DARK_OAK_PLANKS);
        p.set(12, y, 32, HoleKit.trapdoor(Blocks.SPRUCE_TRAPDOOR, N, false, false));
        p.set(15, y, 32, Painter.stair(Blocks.SPRUCE_STAIRS, E, false));
        p.sign(9, y + 3, 31, Blocks.SPRUCE_WALL_SIGN, N, "", "FURNITURE", "家具", "");
        p.set(9, y + 3, 32, Blocks.BROWN_WOOL);
        // The tailor: looms, bolts, the mirror.
        for (int x = 29; x <= X1 - 2; x += 3) p.set(x, y, Z1 - 1, Blocks.LOOM.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, N));
        for (int x = 30; x <= X1 - 2; x += 3) {
            p.set(x, y, Z1 - 1, Blocks.WHITE_WOOL);
            p.set(x, y + 1, Z1 - 1, Blocks.BLUE_WOOL);
        }
        p.fill(X1 - 1, y, 31, X1 - 1, y + 2, 31, Blocks.GLASS_PANE);
        p.set(36, y, 32, Painter.stair(Blocks.SPRUCE_STAIRS, S, false));
        p.sign(35, y + 3, 31, Blocks.SPRUCE_WALL_SIGN, N, "", "TAILOR", "仕立て", "");
        p.set(35, y + 3, 32, Blocks.BLUE_WOOL);
        // A rest corner by the front wall: benches and vending machines [RECON].
        for (int x = 4; x <= 7; x++) p.set(x, y, 13, Painter.stair(Blocks.SPRUCE_STAIRS, N, false));
        for (int x = 39; x <= 42; x++) p.set(x, y, 13, Painter.stair(Blocks.SPRUCE_STAIRS, N, false));
        for (int x = 9; x <= 11; x++) vending(b, x, y, 13);
        p.sign(MID, y + 2, Z1 - 1, Blocks.SPRUCE_WALL_SIGN, N, "", "↑ CINEMA", "↓ FOOD", "");
        p.probe("goods", MID, y, 22);
    }

    /** A vending machine against the wall: a lit panel over the slot. */
    static void vending(B b, int x, int y, int z) {
        b.p.set(x, y, z, Blocks.DISPENSER.defaultBlockState().setValue(BlockStateProperties.FACING, S));
        b.p.set(x, y + 1, z, (x & 1) == 0 ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.OCHRE_FROGLIGHT);
        b.p.set(x, y + 2, z, Blocks.WHITE_CONCRETE);
    }

    /**
     * The third storey: the small cinema [CANON] across the front, its projection box and ticket window on the landing;
     * secondhand stalls behind, the record and book dealers and a pawnbroker along the back.
     */
    static void thirdFloor(B b, java.util.Map<Slot, Trade> trades) {
        Painter p = b.p;
        int y = floor(2);
        stalls(b, trades, 2);
        // Lights only behind the cinema.
        for (int x : new int[]{4, 12, 20, 26, 34, 42}) HoleKit.bulb(b, x, y + H - 1, CZ1 + 1, 0);
        for (int x : new int[]{5, 11, 17, 29, 39}) HoleKit.bulb(b, x, y + H - 1, 33, 0);
        cinema(b, y);
        // The side bays beside the cinema: the store's lumber, old furniture and film cans.
        for (int[] bay : new int[][]{{X0 + 1, CX0 - 1}, {CX1 + 1, X1 - 1}}) {
            for (int x = bay[0]; x <= bay[1]; x++) {
                if (x == COL_X[0] || x == COL_X[3]) continue;
                p.set(x, y, Z0 + 1, Blocks.BARREL.defaultBlockState());
                if ((x & 1) == 0) p.set(x, y + 1, Z0 + 1, ModBlocks.INDUSTRIAL_DEBRIS.get());
                if (x % 3 == 0) p.set(x, y, Z0 + 2, Painter.stair(Blocks.DARK_OAK_STAIRS, S, false));
            }
            p.set(bay[0] + 1, y, 17, Blocks.CHISELED_BOOKSHELF);
            p.set(bay[0] + 2, y, 16, Blocks.BARREL);
            HoleKit.bulb(b, (bay[0] + bay[1]) / 2, y + H - 1, 16, 0);
        }
        // The records and books along the back wall, the pawnbroker opposite.
        for (int x = X0 + 1; x <= 18; x++) {
            p.set(x, y, Z1 - 1, (x & 1) == 0 ? Blocks.BOOKSHELF.defaultBlockState() : Blocks.JUKEBOX.defaultBlockState());
            p.set(x, y + 1, Z1 - 1, Blocks.BOOKSHELF);
        }
        p.set(8, y, 33, Blocks.LECTERN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, N));
        p.set(12, y, 33, Blocks.LECTERN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, N));
        p.sign(10, y + 3, 31, Blocks.SPRUCE_WALL_SIGN, N, "", "RECORDS", "BOOKS", "");
        p.set(10, y + 3, 32, Blocks.BLACK_WOOL);
        // The pawnbroker: his goods behind bars, the till.
        for (int x = 29; x <= X1 - 1; x++) {
            p.set(x, y, 33, x == 36 ? Blocks.AIR.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState());
            p.set(x, y + 1, 33, Blocks.IRON_BARS);
            p.set(x, y + 2, 33, Blocks.IRON_BARS);
        }
        p.chest(31, y, Z1 - 1, N, HoleKit.DEPARTMENT);
        p.set(33, y, Z1 - 1, Blocks.CHIPPED_ANVIL);
        p.set(35, y, Z1 - 1, Blocks.JUKEBOX);
        p.set(37, y, Z1 - 1, Blocks.BREWING_STAND);
        p.set(39, y, Z1 - 1, Blocks.DECORATED_POT);
        p.set(41, y, Z1 - 1, Blocks.GRINDSTONE);
        p.set(36, y, 33, Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, N)
                .setValue(BlockStateProperties.OPEN, true));
        p.fill(34, y + 3, 33, 36, y + 3, 33, Blocks.GRAY_WOOL);
        p.sign(35, y + 3, 32, Blocks.SPRUCE_WALL_SIGN, N, "", "PAWNBROKER", "質", "");
        p.sign(MID, y + 2, Z1 - 1, Blocks.SPRUCE_WALL_SIGN, N, "", "↑ OFFICE", "↓ GOODS", "");
    }

    /**
     * The small cinema [CANON]: the screen on the front wall between curtains, rows of seats on a flat floor, aisles by
     * the walls and down the middle, the projection box at the back with its ticket window to the landing.
     */
    static void cinema(B b, int y) {
        Painter p = b.p;
        // Walls: the sides and back, a dark dado.
        for (int yy = y; yy < y + H - 1; yy++) {
            for (int z = Z0 + 1; z <= CZ1; z++) {
                p.set(CX0, yy, z, yy == y ? Blocks.BLACK_TERRACOTTA : COLUMN);
                p.set(CX1, yy, z, yy == y ? Blocks.BLACK_TERRACOTTA : COLUMN);
            }
            for (int x = CX0; x <= CX1; x++) p.set(x, yy, CZ1, yy == y ? Blocks.BLACK_TERRACOTTA : COLUMN);
        }
        p.door(12, y, CZ1, Blocks.DARK_OAK_DOOR, S, false);
        p.door(34, y, CZ1, Blocks.DARK_OAK_DOOR, S, true);
        // The screen and its curtains, the stage before it.
        p.fill(CX0 + 3, y, Z0 + 1, CX1 - 3, y + 3, Z0 + 1, Blocks.WHITE_CONCRETE);
        p.fill(CX0 + 1, y, Z0 + 1, CX0 + 2, y + 3, Z0 + 1, Blocks.RED_WOOL);
        p.fill(CX1 - 2, y, Z0 + 1, CX1 - 1, y + 3, Z0 + 1, Blocks.RED_WOOL);
        for (int x = CX0 + 1; x <= CX1 - 1; x++) p.set(x, y, Z0 + 2, Painter.slab(Blocks.DARK_OAK_SLAB, false));
        // The picture on the screen: the projector's light falls on it, the house dark round it.
        for (int x = CX0 + 4; x <= CX1 - 4; x += 5)
            p.set(x, y + 3, Z0 + 2, Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL, 11));
        // Rows of seats, facing the screen.
        for (int z = 15; z <= 21; z += 2)
            for (int x = CX0 + 4; x <= CX1 - 4; x++) {
                if (x == MID || z == COL_Z[0] && (x == COL_X[1] || x == COL_X[2])) continue;
                p.set(x, y, z, Painter.stair(Blocks.RED_NETHER_BRICK_STAIRS, S, false));
            }
        // Dim lamps along the side aisles.
        for (int z = 15; z <= 21; z += 3) {
            p.lantern(CX0 + 2, y + H - 2, z, true);
            p.lantern(CX1 - 2, y + H - 2, z, true);
        }
        // Posters on the landing side [AU: the films].
        String[][] films = {{"NOW SHOWING", "RAIN OF ASH", "", "2 shows nightly"},
                {"NOW SHOWING", "THE GYOZA", "KID", ""},
                {"COMING SOON", "LIVING DEAD", "DAY", "bring a stick"},
                {"COMING SOON", "SMOKE OVER", "THE HOLE", ""}};
        int[] at = {14, 17, 29, 32};
        for (int i = 0; i < films.length; i++)
            p.sign(at[i], y + 1, CZ1 + 1, Blocks.DARK_OAK_WALL_SIGN, S, films[i]);
        // The projection box: the projector through its port, the ticket window on the landing.
        p.fill(MID - 2, y, CZ1 + 1, MID + 2, y + H - 2, CZ1 + 2, COLUMN);
        p.air(MID - 1, y, CZ1 + 1, MID + 1, y + 2, CZ1 + 1);
        p.set(MID, y + 1, CZ1, Blocks.GLASS_PANE);
        p.set(MID, y, CZ1 + 1, Painter.slab(Blocks.SPRUCE_SLAB, true));
        p.set(MID, y + 1, CZ1 + 1, Blocks.DISPENSER.defaultBlockState().setValue(BlockStateProperties.FACING, N));
        p.set(MID - 1, y + 2, CZ1 + 1, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        p.set(MID + 1, y + 1, CZ1 + 2, Blocks.GLASS_PANE);
        p.set(MID + 1, y, CZ1 + 2, Painter.slab(Blocks.SPRUCE_SLAB, true));
        p.door(MID - 1, y, CZ1 + 2, Blocks.SPRUCE_DOOR, S, false);
        p.sign(MID, y + 2, CZ1 + 3, Blocks.SPRUCE_WALL_SIGN, S, "", "CINEMA", "映画館", "tickets");
        p.probe("cinema", MID, y, 18);
    }

    /**
     * The top storey: the management's office [RECON: the city runs the store] in the west shoulder, the staff room in
     * the east, the sign room behind the emblem, the stockroom behind.
     */
    static void topFloor(B b) {
        Painter p = b.p;
        TownRandom r = b.r;
        int y = floor(3);
        // The partition between the front rooms and the stockroom, a door to each.
        for (int yy = y; yy < y + H - 1; yy++)
            for (int x = X0 + 1; x <= X1 - 1; x++) p.set(x, yy, 17, COLUMN);
        p.door(6, y, 17, Blocks.SPRUCE_DOOR, S, false);
        p.door(MID, y, 17, Blocks.SPRUCE_DOOR, S, false);
        p.door(40, y, 17, Blocks.SPRUCE_DOOR, S, true);
        p.sign(7, y + 2, 18, Blocks.SPRUCE_WALL_SIGN, S, "", "MANAGEMENT", "管理室", "");
        p.sign(41, y + 2, 18, Blocks.SPRUCE_WALL_SIGN, S, "", "STAFF ONLY", "", "");
        p.sign(MID + 1, y + 2, 18, Blocks.SPRUCE_WALL_SIGN, S, "", "SIGN ROOM", "high voltage", "");
        // Doorways from the shoulders into the sign room.
        p.door(13, y, 14, Blocks.SPRUCE_DOOR, E, false);
        p.door(33, y, 14, Blocks.SPRUCE_DOOR, W, false);

        // The office: three desks to the windows, a clerk's chair at each, filing, the safe, the plan of the floors.
        for (int x = 2; x <= 10; x += 4) {
            p.barrel(x, y, 10, Direction.UP, null);
            p.set(x + 1, y, 10, Painter.slab(Blocks.SPRUCE_SLAB, true));
            p.set(x + 1, y + 1, 10, x == 6 ? Blocks.LANTERN.defaultBlockState() : HoleKit.pot(r));
            p.set(x, y, 11, Painter.stair(Blocks.SPRUCE_STAIRS, S, false));
        }
        for (int x = 7; x <= 12; x++) {
            p.set(x, y, 16, Blocks.BARREL);
            p.set(x, y + 1, 16, x == 9 ? Blocks.BOOKSHELF : Blocks.BARREL);
        }
        p.chest(3, y, 16, N, HoleKit.DEPARTMENT);
        p.sign(4, y + 2, 16, Blocks.SPRUCE_WALL_SIGN, N, "CITY OF THE", "HOLE", "store office", "");
        p.sign(10, y + 2, 16, Blocks.SPRUCE_WALL_SIGN, N, "RENT OVERDUE:", "stalls 3, 7,", "12, 19, 22", "");

        // The staff room: lockers, the table, the kettle, a cot.
        for (int x = 35; x <= 38; x++)
            for (int yy = y; yy <= y + 1; yy++) p.set(x, yy, 16, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, true, false));
        HoleKit.lowTable(b, 40, y, 12);
        p.set(39, y, 12, Painter.stair(Blocks.SPRUCE_STAIRS, E, false));
        p.set(41, y, 12, Painter.stair(Blocks.SPRUCE_STAIRS, W, false));
        p.set(45, y, 10, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z));
        p.set(45, y + 1, 10, Blocks.BREWING_STAND);
        p.set(45, y, 11, Blocks.WATER_CAULDRON.defaultBlockState());
        p.bed(43, y, 15, E, Blocks.GRAY_BED);
        p.set(35, y, 10, Blocks.JUKEBOX);

        // The sign room: the backs of the board's and the emblem's lamps, switchgear, cables.
        for (int x = 15; x <= 31; x++) {
            if (x % 3 == 0) p.set(x, y + 1, Z0 + 1, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, S, true, false));
            if (x % 4 == 1) p.set(x, y, Z0 + 1, Blocks.POLISHED_DEEPSLATE);
        }
        HoleKit.cableX(b, 15, 31, y + 3, Z0 + 2);
        for (int x : new int[]{19, 27, 31})
            p.set(x, y + 1, 16, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, N));
        p.probe("office", 6, y, 13);

        // The stockroom: rows of stock between the columns, the hoist hatch.
        for (int cz : COL_Z)
            for (int cx : COL_X)
                for (int x = cx - 2; x <= cx + 2; x++) {
                    if (x == cx) continue;
                    p.barrel(x, y, cz, Direction.UP, r.nextInt(6) == 0 ? HoleKit.DEPARTMENT : null);
                    p.set(x, y + 1, cz, r.pick(new Block[]{Blocks.BARREL, Blocks.HAY_BLOCK, Blocks.WHITE_WOOL, Blocks.BARREL}));
                    if (r.nextInt(2) == 0) p.set(x, y + 2, cz, Blocks.BARREL);
                }
        lights(b, 3);
        p.set(X1 - 3, y - 1, 33, HoleKit.trapdoor(Blocks.SPRUCE_TRAPDOOR, N, false, true));
        p.set(X1 - 3, y + H - 2, 33, Blocks.CHAIN.defaultBlockState());
        p.set(X1 - 3, y + H - 3, 33, Blocks.CHAIN.defaultBlockState());
        p.probe("stock", 30, y, 22);
    }

    /**
     * The basement [CANON]: stores between the columns, the power room [CANON: the store's power all went out], and the
     * sump, where the floor gives onto the sludge of the old lake under the store [CANON: built on the Lake of Refuse;
     * the Boss broke through to it] and the sewer pipes [CANON: the sewer tubes] run in.
     */
    static void basement(B b) {
        Painter p = b.p;
        TownRandom r = b.r;
        int y = BASE;
        // Stores between the columns.
        for (int cz : COL_Z)
            for (int cx : COL_X) {
                if (cx >= 30 && cz == COL_Z[0]) continue;
                for (int x = cx - 2; x <= cx + 2; x++)
                    for (int z = cz - 1; z <= cz + 1; z += 2) {
                        if (r.nextInt(4) == 0) continue;
                        p.barrel(x, y, z, Direction.UP, r.nextInt(8) == 0 ? HoleKit.DEPARTMENT : null);
                        if (r.nextInt(2) == 0) p.set(x, y + 1, z, r.pick(new Block[]{Blocks.BARREL, Blocks.HAY_BLOCK, Blocks.COMPOSTER}));
                    }
            }
        for (int x = 5; x <= X1 - 3; x += 7)
            for (int z : new int[]{15, 23, 33}) if (!(x >= SX0 - 2 && x <= SX1 + 2 && z >= SZ)) HoleKit.bulb(b, x, 1, z, 0);
        // The power room, walled off in the back corner.
        int px0 = 29, pz0 = 30;
        for (int yy = y; yy <= 0; yy++) {
            for (int x = px0; x < X1; x++) p.set(x, yy, pz0, Blocks.STONE_BRICKS);
            for (int z = pz0; z < Z1; z++) p.set(px0, yy, z, Blocks.STONE_BRICKS);
        }
        p.door(px0, y, 33, Blocks.SPRUCE_DOOR, W, false);
        p.sign(px0 - 1, y + 2, 33, Blocks.SPRUCE_WALL_SIGN, W, "", "POWER", "電気室", "keep shut");
        for (int x = px0 + 2; x <= X1 - 2; x += 2) {
            p.set(x, y, Z1 - 1, (x & 2) == 0 ? HoleKit.lit(Blocks.BLAST_FURNACE).setValue(BlockStateProperties.HORIZONTAL_FACING, N)
                    : Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, N));
            p.set(x + 1, y, Z1 - 1, Blocks.POLISHED_DEEPSLATE);
            p.set(x, y + 1, Z1 - 1, Blocks.POLISHED_DEEPSLATE);
        }
        HoleKit.pipeX(b, px0 + 1, X1 - 1, y + 2, Z1 - 1);
        for (int z = pz0 + 1; z <= pz0 + 3; z++)
            p.set(X1 - 1, y + 1, z, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, W));
        p.sign(X1 - 1, y + 2, pz0 + 2, Blocks.SPRUCE_WALL_SIGN, W, "", "MAIN FUSES", "all floors", "");
        HoleKit.bulb(b, 36, 1, 32, 0);
        // The sump: the floor broken open onto black sludge, a rail round it, the sewer pipes running in.
        int sx0 = 31, sx1 = 37, sz0 = 14, sz1 = 21;
        Block sewer = ModBlocks.SEWER_BRICKWORK.get();
        for (int x = sx0; x <= sx1; x++)
            for (int z = sz0; z <= sz1; z++) {
                boolean rim = x == sx0 || x == sx1 || z == sz0 || z == sz1;
                if (rim) {
                    p.fill(x, y - 4, z, x, y - 1, z, sewer);
                    p.set(x, y, z, Blocks.IRON_BARS);
                    continue;
                }
                p.air(x, y - 3, z, x, y - 1, z);
                p.set(x, y - 4, z, sewer);
                p.set(x, y - 3, z, (b.h(x, -7, z) & 3) == 0 ? Blocks.SOUL_SOIL.defaultBlockState() : Blocks.MUD.defaultBlockState());
                if ((b.h(x, -6, z) & 3) == 0) p.set(x, y - 2, z, Blocks.BLACK_CARPET);
            }
        // The sewer pipes: one in from the wall over the pit, one dripping into it.
        HoleKit.pipeZ(b, Z0 + 1, sz0 + 1, y + 2, 34);
        p.set(34, y + 1, sz0 + 1, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
        p.set(34, y, sz0 + 1, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
        HoleKit.pipeX(b, sx1, X1 - 1, y + 1, 18);
        p.sign(COL_X[2] - 1, y + 1, COL_Z[0], Blocks.SPRUCE_WALL_SIGN, W, "DANGER", "危険", "do not go", "down");
        p.probe("sump", 34, y, 17);
    }

    // ---------------------------------------------------------------------------------------------------------- roof

    /**
     * The roof: the deck inside a parapet, the crown over the stair with its machine room, the water tank on it, the
     * mast and its cables [CANON panel: wires everywhere], air-conditioners.
     */
    static void roof(B b) {
        Painter p = b.p;
        int y = ROOF;
        p.fill(X0 + 1, y, Z0 + 1, X1 - 1, y, Z1 - 1, Blocks.SMOOTH_STONE);
        for (int x = X0; x <= X1; x++) p.set(x, y + 1, Z1, b.pal.trimWall().defaultBlockState());
        for (int z = 17; z <= Z1; z++) {
            p.set(X0, y + 1, z, b.pal.trimWall().defaultBlockState());
            p.set(X1, y + 1, z, b.pal.trimWall().defaultBlockState());
        }
        // The shoulders' parapets: the front, the outer side, the back past the block, the inner side to the tower.
        for (int[] s : new int[][]{{0, 13}, {33, 46}}) {
            boolean west = s[0] == 0;
            for (int x = s[0]; x <= s[1]; x++) p.set(x, y + 1, 8, b.pal.trimWall().defaultBlockState());
            for (int z = 8; z <= 16; z++) p.set(west ? 0 : 46, y + 1, z, b.pal.trimWall().defaultBlockState());
            for (int x = west ? 0 : X1 + 1; x <= (west ? X0 - 1 : 46); x++) p.set(x, y + 1, 16, b.pal.trimWall().defaultBlockState());
            for (int z = 8; z <= 10; z++) p.set(west ? 13 : 33, y + 1, z, b.pal.trimWall().defaultBlockState());
        }
        // The crown: a machine room over the stair's head.
        int x0 = 17, x1 = 29, z0 = 27, top = y + H;
        for (int yy = y + 1; yy < top; yy++) {
            for (int x = x0; x <= x1; x++) {
                b.wallAt(x, yy, z0);
                b.wallAt(x, yy, Z1);
            }
            for (int z = z0; z <= Z1; z++) {
                b.wallAt(x0, yy, z);
                b.wallAt(x1, yy, z);
            }
        }
        p.fill(x0, top, z0, x1, top, Z1, b.pal.trim());
        p.fill(x0 + 1, top, z0 + 1, x1 - 1, top, Z1 - 1, Blocks.SMOOTH_STONE);
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            p.set(x, top, z0 - 1, b.trimStair(S, true));
            p.set(x, top, Z1 + 1, b.trimStair(N, true));
        }
        for (int z = z0; z <= Z1; z++) {
            p.set(x0 - 1, top, z, b.trimStair(E, true));
            p.set(x1 + 1, top, z, b.trimStair(W, true));
        }
        p.door(MID, y + 1, z0, Blocks.SPRUCE_DOOR, N, false);
        for (int x : new int[]{x0 + 2, x1 - 2}) HoleKit.window(b, x, y + 1, z0, N, HoleKit.Glazing.BARRED);
        for (int z = z0 + 2; z <= Z1 - 2; z += 3) {
            HoleKit.window(b, x0, y + 1, z, W, HoleKit.Glazing.GLASS);
            HoleKit.window(b, x1, y + 1, z, E, HoleKit.Glazing.GLASS);
        }
        // Inside: the winding gear of an old goods lift, a bulb.
        p.set(x0 + 2, y + 1, Z1 - 2, Blocks.POLISHED_DEEPSLATE);
        p.set(x0 + 2, y + 2, Z1 - 2, Blocks.GRINDSTONE);
        HoleKit.pipeZ(b, z0 + 2, Z1 - 1, y + 3, x1 - 1);
        HoleKit.bulb(b, MID, top, 33, 0);
        // The water tank on the crown, on its legs.
        int tx = 25, tz = 31;
        for (int[] leg : new int[][]{{tx, tz}, {tx + 2, tz}, {tx, tz + 2}, {tx + 2, tz + 2}})
            p.fill(leg[0], top + 1, leg[1], leg[0], top + 2, leg[1], Blocks.IRON_BARS);
        p.fill(tx, top + 3, tz, tx + 2, top + 5, tz + 2, Blocks.WAXED_WEATHERED_COPPER);
        p.fill(tx, top + 6, tz, tx + 2, top + 6, tz + 2, Blocks.WAXED_WEATHERED_CUT_COPPER_SLAB);
        // The mast, guyed, and cables to the tower.
        int mx = 20, mz = 31;
        for (int yy = top + 1; yy <= top + 9; yy++) p.set(mx, yy, mz, Blocks.LIGHTNING_ROD.defaultBlockState());
        p.set(mx, top + 10, mz, Blocks.CHAIN.defaultBlockState());
        HoleKit.cableZ(b, Z0 + 3, mz - 1, top + 6, mx);
        // Air-conditioners and vents on the deck; a bench and pots where the staff smoke.
        for (int x = 5; x <= 11; x += 3) HoleKit.airCon(b, x, y + 1, 30, N);
        for (int x = 35; x <= 41; x += 3) HoleKit.airCon(b, x, y + 1, 30, N);
        for (int x : new int[]{8, 38}) {
            p.set(x, y + 1, 22, Blocks.POLISHED_DEEPSLATE);
            p.set(x, y + 2, 22, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, false, false));
        }
        for (int x = 20; x <= 22; x++) p.set(x, y + 1, 20, Painter.stair(Blocks.SPRUCE_STAIRS, N, false));
        p.set(19, y + 1, 20, HoleKit.pot(b.r));
        p.set(24, y + 1, 20, Blocks.CAULDRON.defaultBlockState());
        p.probe("roof", MID, y + 1, 22);
    }

    // ---------------------------------------------------------------------------------------------- around the block

    /**
     * The yard behind: the loading dock up to the goods door and its shutters, bins, crates, the manhole into the sewer,
     * a wall with a gate to the back alley.
     */
    static void yard(B b) {
        Painter p = b.p;
        int z0 = Z1 + 1, d = b.d;
        // The dock: a platform up to the ground floor, steps down at its end.
        p.fill(15, 0, z0, 30, 1, z0 + 1, b.pal.plinth());
        for (int z = z0; z <= z0 + 1; z++) {
            p.set(31, 0, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
            p.set(31, 1, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, W, false));
            p.set(32, 0, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, W, false));
        }
        for (int x = 15; x <= 30; x++) p.set(x, 1, z0 + 2, b.trimStair(N, true));
        // The goods door and the shutters.
        p.door(28, F, Z1, Blocks.SPRUCE_DOOR, S, false);
        for (int x = 17; x <= 21; x++)
            for (int yy = F; yy <= F + 2; yy++) p.set(x, yy, Z1, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, true, false));
        p.set(25, F + 3, z0, b.trimStair(S, true));
        p.lantern(25, F + 2, z0, true);
        // The wall, the gate.
        for (int z = z0; z < d; z++) {
            b.wallAt(0, 0, z);
            b.wallAt(0, 1, z);
            b.wallAt(b.w - 1, 0, z);
            b.wallAt(b.w - 1, 1, z);
        }
        for (int x = 0; x < b.w; x++) {
            if (x >= 38 && x <= 41) continue;
            b.wallAt(x, 0, d - 1);
            b.wallAt(x, 1, d - 1);
        }
        // Bins, crates, the manhole, a handcart.
        for (int x = 3; x <= 7; x += 2) p.set(x, 0, d - 2, Blocks.COMPOSTER);
        p.set(4, 0, d - 2, Blocks.BLACK_WOOL);
        p.set(9, 0, d - 2, Blocks.BARREL);
        p.set(9, 1, d - 2, Blocks.BARREL);
        p.set(10, 0, d - 2, Blocks.BARREL);
        p.set(35, -1, z0 + 3, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, false, true));
        p.set(12, 0, z0 + 2, Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
        p.set(12, 0, z0 + 3, Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
        p.set(11, 0, z0 + 2, Blocks.SPRUCE_FENCE);
        HoleKit.drainpipe(b, X0 + 1, Z1 + 1, ROOF);
        HoleKit.drainpipe(b, X1 - 1, Z1 + 1, ROOF);
        p.probe("yard", 25, 0, z0 + 3);
    }

    /**
     * The forecourt [CANON panel: shoppers carrying their goods, food stalls sending up smoke before the doors]: two
     * stalls cooking over charcoal under striped awnings, street lamps, crates and a handcart.
     */
    static void forecourt(B b) {
        Painter p = b.p;
        yatai(b, 3, "YAKITORI", "焼き鳥", Blocks.RED_WOOL);
        yatai(b, 38, "OKONOMI", "お好み焼き", Blocks.ORANGE_WOOL);
        for (int x : new int[]{10, 36}) {
            p.fill(x, 0, 7, x, 3, 7, Blocks.DARK_OAK_FENCE);
            p.lantern(x, 4, 7, false);
        }
        p.set(14, 0, 3, Blocks.BARREL);
        p.set(15, 0, 3, Blocks.BARREL);
        p.set(14, 1, 3, Blocks.PUMPKIN);
        p.set(31, 0, 2, Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
        p.set(32, 0, 2, Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
        p.set(30, 0, 2, Blocks.SPRUCE_FENCE);
        p.set(33, 0, 2, Blocks.SPRUCE_FENCE);
        p.probe("forecourt", MID, 0, 4);
    }

    /** A food stall on the forecourt: posts, a striped awning, the counter on the street side, the grill smoking behind. */
    static void yatai(B b, int a, String name, String kanji, Block stripe) {
        Painter p = b.p;
        for (int[] post : new int[][]{{a, 1}, {a + 5, 1}, {a, 4}, {a + 5, 4}}) p.fill(post[0], 0, post[1], post[0], 2, post[1], Blocks.SPRUCE_FENCE);
        // Rails at the sides: the cook keeps to the stall, between the counter and the grill.
        for (int z = 2; z <= 3; z++) {
            p.set(a, 0, z, Blocks.SPRUCE_FENCE);
            p.set(a + 5, 0, z, Blocks.SPRUCE_FENCE);
        }
        for (int x = a - 1; x <= a + 6; x++)
            for (int z = 0; z <= 5; z++) p.set(x, 3, z, (x & 1) == 0 ? stripe : Blocks.WHITE_WOOL);
        for (int x = a + 1; x <= a + 4; x++) p.set(x, 0, 1, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
        // Bowls, a candle and the lamp along the counter: nothing climbs over it under the awning.
        p.set(a + 1, 1, 1, Blocks.FLOWER_POT);
        p.set(a + 2, 1, 1, Blocks.FLOWER_POT);
        p.set(a + 3, 1, 1, Blocks.CANDLE);
        p.set(a + 4, 1, 1, Blocks.LANTERN.defaultBlockState());
        HoleKit.stool(b, a + 1, 0, 0);
        HoleKit.stool(b, a + 3, 0, 0);
        // The grill: charcoal smoking in a brick trough at the back, at the height of the counter.
        p.fill(a + 1, 0, 4, a + 4, 0, 4, Blocks.BRICKS);
        p.set(a + 1, 1, 4, Painter.slab(Blocks.BRICK_SLAB, false));
        p.set(a + 2, 1, 4, HoleKit.lit(Blocks.CAMPFIRE).setValue(BlockStateProperties.SIGNAL_FIRE, false));
        p.set(a + 3, 1, 4, HoleKit.lit(Blocks.CAMPFIRE).setValue(BlockStateProperties.SIGNAL_FIRE, false));
        p.set(a + 4, 1, 4, Blocks.BARREL);
        // Its name, hung under the awning over the counter.
        BlockState sign = Blocks.SPRUCE_HANGING_SIGN.defaultBlockState().setValue(CeilingHangingSignBlock.ROTATION, 0)
                .setValue(CeilingHangingSignBlock.ATTACHED, false);
        p.set(a + 2, 2, 1, sign);
        HoleKit.hangingText(b, a + 2, 2, 1, "", name, kanji, "");
    }

    /** Pipes, drains, air-conditioners and cables on the walls [CANON panel: wires all over]. */
    static void outside(B b) {
        Painter p = b.p;
        HoleKit.drainpipe(b, X0 - 1, 18, ROOF);
        HoleKit.drainpipe(b, X1 + 1, 18, ROOF);
        for (int k = 0; k < STOREYS; k++) {
            int y = floor(k) + 1;
            HoleKit.airCon(b, X0 - 1, y, 21 + 3 * k, W);
            HoleKit.airCon(b, X1 + 1, y, 20 + 4 * k, E);
        }
        HoleKit.cableZ(b, 19, Z1 - 2, ROOF - 1, X0 - 1);
        HoleKit.cableZ(b, 19, Z1 - 2, ROOF - 1, X1 + 1);
        // Sale banners down the sides by the front [RECON: a store's streamers].
        for (int z : new int[]{15, 18}) {
            p.banner(X0 - 1, floor(2) + 1, z, Blocks.RED_WALL_BANNER, W, "stripe_center", "white", "border", "red");
            p.banner(X1 + 1, floor(2) + 1, z, Blocks.RED_WALL_BANNER, E, "stripe_center", "white", "border", "red");
        }
    }
}
