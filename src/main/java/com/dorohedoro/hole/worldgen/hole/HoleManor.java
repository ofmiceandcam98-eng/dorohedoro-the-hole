package com.dorohedoro.hole.worldgen.hole;

import com.dorohedoro.hole.portal.RealmDoors;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.worldgen.city.Canvas;
import com.dorohedoro.hole.worldgen.city.CanvasSink;
import com.dorohedoro.hole.worldgen.city.CityPlan;
import com.dorohedoro.hole.worldgen.city.Lot;
import com.dorohedoro.hole.worldgen.city.LotType;
import com.dorohedoro.hole.worldgen.city.Rect;
import com.dorohedoro.hole.worldgen.hole.HoleKit.B;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import com.dorohedoro.hole.worldgen.sorcerer.TownFrame;
import com.dorohedoro.hole.worldgen.sorcerer.TownRandom;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.dorohedoro.hole.worldgen.hole.HoleKit.E;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.N;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.S;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.SH;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.W;

/**
 * Kasukabe's manor [CANON, Chapter 13: "an old traditional palace" that Kasukabe calls "this mansion"; its front door is
 * left unlocked]. Drawn from the manga and its wiki:
 * <ul>
 *   <li>the house [CANON]: old and traditional, dark inside, with wooden board walls, wooden posts, plank floors,
 *       sliding doors and a bare bulb under an industrial shade; Kasukabe's magic smoke turns its rooms into a
 *       labyrinth [CANON, Chapter 13], drawn here as runs of identical rooms behind sliding screens [INTERPRETATION];</li>
 *   <li>the kitchen with its groceries [CANON: the New Year feast is cooked here] and the room it is eaten in [RECON];</li>
 *   <li>the laboratory [CANON: "filled with giant test tubes of Magic User corpses"], under the house [RECON], where
 *       Jonson was kept and experimented on [CANON]: his broken tank, and the radio transmitter Kasukabe first trained
 *       him with [CANON];</li>
 *   <li>Kasukabe's door to the Sorcerers' World [CANON: "crafted with the flesh and bones of Magic Users", a curtain of
 *       stitched skins with faces on a bolted beam frame]. It is a working {@link RealmDoors#SORCERERS_DOOR} (realm
 *       travel always goes through the realm doors), hung round with the skins and bones [INTERPRETATION].</li>
 * </ul>
 * The compound wall, gate, garden, floor plan and furnishing are [RECON]. The frame is drawn as seen from the street:
 * x = 0 is the viewer's left ({@link Painter#mirrored}).
 */
public final class HoleManor {
    private HoleManor() {}

    /** The lot the city carves for the manor; the frame is two less each way. */
    public static final int LOT_W = 42, LOT_D = 37;

    public static boolean fits(int w, int d) {
        return w == LOT_W - 2 && d == LOT_D - 2;
    }

    /** The house's walls: x from HX0 to HX1, z from HZ0 (the front) to HZ1. */
    public static final int HX0 = 5, HX1 = 34, HZ0 = 11, HZ1 = 27;
    /** The hall that runs the house's width on both storeys, between its front and back rooms. */
    public static final int HALL0 = 19, HALL1 = 20;
    /** The laboratory: its floor's feet, and its back wall (the stair shaft is behind it). */
    public static final int LAB_Y = -8, LAB_BACK = 24;
    /** The catwalk round the laboratory's back, level with the stair's middle landing. */
    public static final int WALK_Y = -4;
    /** Kasukabe's door in the laboratory's east wall, and Jonson's tank at the west end. */
    public static final int DOOR_X = 33, DOOR_Z = 17, TANK_X = 9, TANK_Z = 17;
    /** The flights: their bottom step's x and their row. */
    public static final int STAIR_X = 18, STAIR_Z = 26;

    static final Block POST = Blocks.DARK_OAK_LOG, BOARD = Blocks.DARK_OAK_PLANKS, INNER = Blocks.SPRUCE_PLANKS,
            FLOOR = Blocks.SPRUCE_PLANKS, SCREEN = Blocks.BAMBOO_DOOR, TILE = Blocks.DEEPSLATE_TILES,
            TILE_STAIRS = Blocks.DEEPSLATE_TILE_STAIRS, TILE_SLAB = Blocks.DEEPSLATE_TILE_SLAB, LAB_WALL = Blocks.STONE_BRICKS,
            LAB_FLOOR = Blocks.POLISHED_ANDESITE, GLASS = Blocks.CYAN_STAINED_GLASS, COPPER = Blocks.WAXED_WEATHERED_CUT_COPPER;

    static BlockState plaster() {
        return ModBlocks.WATER_DAMAGED_PLASTER.get().defaultBlockState();
    }

    // ------------------------------------------------------------------------------------------------- Jonson's home

    private static final Rect NONE = new Rect(0, 0, -1, -1);
    private static final Map<Long, Rect> HOME = new ConcurrentHashMap<>();
    /** How many landmark regions out from the world's middle to look for the manor Jonson lives in. */
    private static final int SEARCH = 6;

    /**
     * Jonson [CANON] is one creature: he lives at one manor only, the one nearest the world's middle. Null if no manor
     * stands within {@value #SEARCH} landmark regions.
     */
    public static Rect home(CityPlan plan) {
        long key = plan.seed ^ ((long) plan.settings.worldDetailVersion() << 52);
        Rect r = HOME.computeIfAbsent(key, k -> findHome(plan));
        return r == NONE ? null : r;
    }

    public static boolean isHome(CityPlan plan, Lot lot) {
        return lot.rect().equals(home(plan));
    }

    private static Rect findHome(CityPlan plan) {
        Rect best = NONE;
        long bestD = Long.MAX_VALUE;
        for (int rx = -SEARCH; rx <= SEARCH; rx++)
            for (int rz = -SEARCH; rz <= SEARCH; rz++) {
                CityPlan.LandmarkSite site = plan.landmarkSite(rx, rz);
                if (site.type() != LotType.RESEARCH_MANOR) continue;
                for (Lot l : plan.superblock(site.blockI(), site.blockJ()).lots()) {
                    Rect r = l.rect();
                    if (l.type() != LotType.RESEARCH_MANOR || !fits(r.width() - 2, r.depth() - 2)) continue;
                    if (plan.oceanDepthAt(r.centerX(), r.centerZ()) > 0 || plan.coastalDistanceAt(r.centerX(), r.centerZ()) > 0) continue;
                    long dd = (long) r.centerX() * r.centerX() + (long) r.centerZ() * r.centerZ();
                    if (dd < bestD) {
                        bestD = dd;
                        best = r;
                    }
                }
            }
        return best;
    }

    /** Who lives here: Jonson, in the laboratory by his broken tank [CANON]. Spawned by {@link HoleResidents}. */
    static void residents(Painter p) {
        p.cast(TANK_X + 3, LAB_Y, TANK_Z, "jonson", 7);
    }

    // ----------------------------------------------------------------------------------------------------- building

    public static void paint(Canvas c, TownFrame frame, Lot lot) {
        Painter p = Painter.mirrored(frame, CityPlan.GROUND_Y, lot.hash(), new CanvasSink(c));
        build(new B(p, HoleKit.mud(), lot.hash()));
    }

    static void build(B b) {
        HoleKit.site(b, 22, 1);
        ground(b);
        compoundWall(b);
        gate(b);
        garden(b);
        lab(b);
        house(b);
        groundStorey(b);
        firstStorey(b);
        for (int k = -2; k <= 0; k++) HoleKit.flight(b, STAIR_X, STAIR_Z, k * SH, E, Blocks.SPRUCE_STAIRS);
        skirt(b);
        roof(b);
        backYard(b);
    }

    /** The compound's ground: dead garden earth, raked gravel, moss in the shade of the wall. */
    static void ground(B b) {
        BlockState[] g = {Blocks.COARSE_DIRT.defaultBlockState(), Blocks.PODZOL.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState(),
                Blocks.ROOTED_DIRT.defaultBlockState(), Blocks.MOSS_BLOCK.defaultBlockState(), Blocks.PACKED_MUD.defaultBlockState()};
        for (int z = 0; z < b.d; z++)
            for (int x = 0; x < b.w; x++) b.p.set(x, -1, z, g[(int) Math.floorMod(b.h(x, -1, z), g.length)]);
    }

    // ------------------------------------------------------------------------------------------- wall, gate, garden

    /**
     * The compound wall [RECON]: an old earthen wall, its plaster water-stained over a stone footing, dark posts, a
     * little tiled roof along the top.
     */
    static void compoundWall(B b) {
        int w = b.w, d = b.d;
        for (int x = 0; x < w; x++) {
            wallCell(b, x, 0, x % 5 == 0);
            wallCell(b, x, d - 1, x % 5 == 0);
        }
        for (int z = 1; z < d - 1; z++) {
            wallCell(b, 0, z, z % 5 == 0);
            wallCell(b, w - 1, z, z % 5 == 0);
        }
        for (int x = -1; x <= w; x++) {
            if (x < 16 || x > 23) b.p.set(x, 2, -1, Painter.stair(TILE_STAIRS, S, true));
            b.p.set(x, 2, d, Painter.stair(TILE_STAIRS, N, true));
        }
        for (int z = 0; z < d; z++) {
            b.p.set(-1, 2, z, Painter.stair(TILE_STAIRS, E, true));
            b.p.set(w, 2, z, Painter.stair(TILE_STAIRS, W, true));
        }
        for (int x = 1; x < w - 1; x++) {
            if (x < 16 || x > 23) b.p.set(x, 2, 1, Painter.stair(TILE_STAIRS, N, true));
            b.p.set(x, 2, d - 2, Painter.stair(TILE_STAIRS, S, true));
        }
        for (int z = 2; z < d - 2; z++) {
            b.p.set(1, 2, z, Painter.stair(TILE_STAIRS, W, true));
            b.p.set(w - 2, 2, z, Painter.stair(TILE_STAIRS, E, true));
        }
    }

    static void wallCell(B b, int x, int z, boolean post) {
        Painter p = b.p;
        p.set(x, 0, z, Blocks.TUFF_BRICKS);
        if (post) {
            p.fill(x, 1, z, x, 2, z, Painter.axis(POST, Direction.Axis.Y));
        } else {
            p.set(x, 1, z, b.h(x, 1, z) % 7 == 0 ? Blocks.MUD_BRICKS.defaultBlockState() : plaster());
            p.set(x, 2, z, b.h(x, 2, z) % 5 == 0 ? Blocks.MUD_BRICKS.defaultBlockState() : plaster());
        }
        p.set(x, 3, z, Painter.slab(TILE_SLAB, false));
    }

    /** The gate [RECON]: a roofed gate of two dark posts and a beam, double doors, Kasukabe's name on a post. */
    static void gate(B b) {
        Painter p = b.p;
        p.air(17, 0, 0, 22, 4, 0);
        for (int x : new int[]{17, 22}) p.fill(x, 0, 0, x, 3, 0, Painter.axis(POST, Direction.Axis.Y));
        for (int x : new int[]{18, 21}) {
            p.set(x, 0, 0, BOARD);
            p.set(x, 1, 0, BOARD);
            p.set(x, 2, 0, BOARD);
        }
        p.door(19, 0, 0, Blocks.DARK_OAK_DOOR, N, false);
        p.door(20, 0, 0, Blocks.DARK_OAK_DOOR, N, true);
        p.set(19, 2, 0, Painter.slab(Blocks.DARK_OAK_SLAB, true));
        p.set(20, 2, 0, Painter.slab(Blocks.DARK_OAK_SLAB, true));
        p.fill(16, 3, 0, 23, 3, 0, Painter.axis(POST, Direction.Axis.X));
        p.fill(15, 4, 0, 24, 4, 0, TILE);
        for (int x = 15; x <= 24; x++) {
            p.set(x, 4, -1, Painter.stair(TILE_STAIRS, S, false));
            p.set(x, 4, 1, Painter.stair(TILE_STAIRS, N, false));
            p.set(x, 5, 0, Painter.slab(TILE_SLAB, false));
        }
        p.set(15, 5, 0, Blocks.DEEPSLATE_TILE_WALL);
        p.set(24, 5, 0, Blocks.DEEPSLATE_TILE_WALL);
        p.lantern(17, 2, -1, true);
        p.set(17, 3, -1, Blocks.CHAIN);
        p.lantern(22, 2, -1, true);
        p.set(22, 3, -1, Blocks.CHAIN);
        p.sign(17, 1, -1, Blocks.DARK_OAK_WALL_SIGN, N, "", "春日部", "KASUKABE", "");
        p.probe("door", 19, 0, -1);
    }

    /**
     * The front garden [RECON], long untended: stepping stones from the gate, two stone lanterns, a dead pine, a murky
     * pond with a stone bridge, dead shrubs along the wall.
     */
    static void garden(B b) {
        Painter p = b.p;
        TownRandom r = b.r;
        // The path: gravel, stepping stones every other row.
        for (int z = 1; z <= 10; z++)
            for (int x = 19; x <= 20; x++) p.set(x, -1, z, (z & 1) == 1 ? Blocks.POLISHED_TUFF : Blocks.GRAVEL);
        for (int z = 2; z <= 8; z++) {
            p.set(18, -1, z, Blocks.GRAVEL);
            p.set(21, -1, z, Blocks.GRAVEL);
        }
        toro(b, 16, 5);
        toro(b, 23, 5);
        deadPine(b, 8, 5);
        // The pond.
        for (int z = 3; z <= 7; z++)
            for (int x = 27; x <= 35; x++) {
                int dz = Math.min(z - 3, 7 - z), dx = Math.min(x - 27, 35 - x);
                if (dz + dx == 0) continue;
                boolean edge = z == 3 || z == 7 || x == 27 || x == 35 || dz + dx == 1;
                p.set(x, -1, z, edge ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.WATER.defaultBlockState());
                p.set(x, -2, z, Blocks.MUD);
            }
        p.set(29, 0, 5, Blocks.LILY_PAD);
        p.set(33, 0, 4, Blocks.LILY_PAD);
        // A flat stone bridge across it.
        for (int z = 3; z <= 7; z++) p.set(31, 0, z, Painter.slab(Blocks.STONE_BRICK_SLAB, false));
        // Dead shrubs and ferns under the walls.
        for (int i = 0; i < 26; i++) {
            int x = 1 + r.nextInt(b.w - 2), z = 1 + r.nextInt(9);
            if (x >= 15 && x <= 24) continue;
            if (x >= 26 && z >= 2 && z <= 8) continue;
            if (!p.get(x, 0, z).isAir()) continue;
            Block plant = r.pick(new Block[]{Blocks.DEAD_BUSH, Blocks.DEAD_BUSH, Blocks.FERN, Blocks.SHORT_GRASS, Blocks.BROWN_MUSHROOM});
            if (plant == Blocks.DEAD_BUSH) p.set(x, -1, z, Blocks.COARSE_DIRT);
            else p.set(x, -1, z, Blocks.PODZOL);
            p.set(x, 0, z, plant);
        }
        // Boulders by the pond.
        p.set(26, 0, 7, Blocks.MOSSY_COBBLESTONE);
        p.set(36, 0, 3, Blocks.MOSSY_COBBLESTONE);
        p.set(36, 1, 3, Painter.slab(Blocks.MOSSY_COBBLESTONE_SLAB, false));
    }

    /** A stone lantern (a tōrō): a post, a lit box, a cap. */
    static void toro(B b, int x, int z) {
        Painter p = b.p;
        p.set(x, 0, z, Blocks.STONE_BRICK_WALL);
        p.set(x, 1, z, Blocks.STONE_BRICK_WALL);
        p.lantern(x, 2, z, false);
        p.set(x, 3, z, Painter.slab(Blocks.STONE_BRICK_SLAB, false));
    }

    /** A dead pine: a crooked trunk, bare branches reaching over the garden. */
    static void deadPine(B b, int x, int z) {
        Painter p = b.p;
        BlockState up = Painter.axis(Blocks.SPRUCE_LOG, Direction.Axis.Y), along = Painter.axis(Blocks.SPRUCE_LOG, Direction.Axis.X),
                across = Painter.axis(Blocks.SPRUCE_LOG, Direction.Axis.Z);
        p.set(x, -1, z, Blocks.ROOTED_DIRT);
        p.fill(x, 0, z, x, 2, z, up);
        p.set(x + 1, 2, z, along);
        p.set(x + 1, 3, z, up);
        p.set(x + 1, 4, z, up);
        p.set(x, 4, z, along);
        p.set(x, 5, z, up);
        p.set(x, 6, z, up);
        p.set(x, 7, z, Blocks.SPRUCE_FENCE);
        // Bare branches.
        p.set(x + 2, 3, z, along);
        p.set(x + 3, 3, z, along);
        p.set(x + 4, 3, z, Blocks.SPRUCE_FENCE);
        p.set(x - 1, 5, z, along);
        p.set(x - 2, 5, z, along);
        p.set(x - 3, 5, z, Blocks.SPRUCE_FENCE);
        p.set(x, 6, z + 1, across);
        p.set(x, 6, z + 2, Blocks.SPRUCE_FENCE);
        p.set(x, 2, z - 1, Blocks.SPRUCE_FENCE);
        // Roots.
        p.set(x - 1, 0, z, Painter.stair(Blocks.SPRUCE_STAIRS, E, false));
        p.set(x, 0, z + 1, Painter.stair(Blocks.SPRUCE_STAIRS, N, false));
    }

    // ------------------------------------------------------------------------------------------------------ house

    /** Every post along the house's walls: x along the front and back, z along the ends. */
    static final int[] POSTS_X = {HX0, 9, 13, 17, 22, 26, 30, HX1};
    static final int[] POSTS_Z = {HZ0, 15, 19, 23, HZ1};

    static boolean isPost(int[] posts, int v) {
        for (int p : posts) if (p == v) return true;
        return false;
    }

    /**
     * The house [CANON: "an old traditional palace"]: two storeys of dark timber framing over plaster [RECON], a board
     * skirt at the foot, a beam at each floor, sliding paper windows.
     */
    static void house(B b) {
        Painter p = b.p;
        p.fill(HX0 + 1, -1, HZ0 + 1, HX1 - 1, -1, HZ1 - 1, FLOOR);
        p.air(HX0 + 1, 0, HZ0 + 1, HX1 - 1, 2 * SH - 2, HZ1 - 1);
        p.fill(HX0 + 1, SH - 1, HZ0 + 1, HX1 - 1, SH - 1, HZ1 - 1, FLOOR);
        p.fill(HX0 + 1, 2 * SH - 1, HZ0 + 1, HX1 - 1, 2 * SH - 1, HZ1 - 1, BOARD);
        for (int x = HX0; x <= HX1; x++) {
            face(b, x, HZ0, isPost(POSTS_X, x), Direction.Axis.X);
            face(b, x, HZ1, isPost(POSTS_X, x), Direction.Axis.X);
        }
        for (int z = HZ0 + 1; z < HZ1; z++) {
            face(b, HX0, z, isPost(POSTS_Z, z), Direction.Axis.Z);
            face(b, HX1, z, isPost(POSTS_Z, z), Direction.Axis.Z);
        }
        // Paper windows [RECON]: a row on each storey, between the posts.
        BlockState paper = Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState();
        for (int x = HX0 + 1; x < HX1; x++) {
            if (isPost(POSTS_X, x)) continue;
            boolean genkan = x >= 18 && x <= 21;
            if (!genkan) {
                p.set(x, 1, HZ0, paper);
                p.set(x, 2, HZ0, paper);
            }
            if ((x - 1) % 4 != 0) p.set(x, SH + 1, HZ0, paper);
            if ((x - 1) % 4 != 0) p.set(x, SH + 1, HZ1, paper);
            if (x >= 7 && x <= 15 && (x & 1) == 1) p.set(x, 1, HZ1, paper);
        }
        for (int z = HZ0 + 1; z < HZ1; z++) {
            if (isPost(POSTS_Z, z) || z == HALL0 || z == HALL1) continue;
            p.set(HX0, SH + 1, z, paper);
            p.set(HX1, SH + 1, z, paper);
            if (z < 18) {
                p.set(HX0, 1, z, paper);
                p.set(HX1, 1, z, paper);
            }
        }
        // The entrance [CANON: the front door, left unlocked]: double doors between the middle posts.
        p.set(18, 1, HZ0, BOARD);
        p.set(21, 1, HZ0, BOARD);
        p.set(18, 2, HZ0, paper);
        p.set(21, 2, HZ0, paper);
        p.door(19, 0, HZ0, Blocks.DARK_OAK_DOOR, N, false);
        p.door(20, 0, HZ0, Blocks.DARK_OAK_DOOR, N, true);
        p.set(19, 2, HZ0, BOARD);
        p.set(20, 2, HZ0, BOARD);
        p.sign(19, 2, HZ0 - 1, Blocks.DARK_OAK_WALL_SIGN, N, "", "春日部", "", "");
        // The veranda along the front, under the skirt roof.
        p.fill(HX0, -1, HZ0 - 1, HX1, -1, HZ0 - 1, FLOOR);
        // The back door, to the yard behind the kitchen.
        p.door(27, 0, HZ1, Blocks.SPRUCE_DOOR, S, false);
    }

    /** One cell of the outer wall, the whole height: posts, the board skirt, beams at the floors, plaster between. */
    static void face(B b, int x, int z, boolean post, Direction.Axis along) {
        Painter p = b.p;
        if (post) {
            p.fill(x, 0, z, x, 2 * SH - 1, z, Painter.axis(POST, Direction.Axis.Y));
            return;
        }
        p.set(x, 0, z, BOARD);
        p.set(x, 1, z, plaster());
        p.set(x, 2, z, plaster());
        p.set(x, SH - 1, z, Painter.axis(POST, along));
        p.set(x, SH, z, BOARD);
        p.set(x, SH + 1, z, plaster());
        p.set(x, SH + 2, z, plaster());
        p.set(x, 2 * SH - 1, z, Painter.axis(POST, along));
        if (b.h(x, 1, z) % 6 == 0) p.set(x, 1, z, Blocks.MUD_BRICKS);
    }

    /** An inner partition three high from {@code y}: boards between posts at its ends. */
    static void partitionZ(B b, int z, int x0, int x1, int y) {
        b.p.fill(x0, y, z, x1, y + 2, z, INNER);
        for (int x : POSTS_X) if (x > x0 && x < x1) b.p.fill(x, y, z, x, y + 2, z, Painter.axis(POST, Direction.Axis.Y));
        b.p.fill(x0, y, z, x0, y + 2, z, Painter.axis(POST, Direction.Axis.Y));
        b.p.fill(x1, y, z, x1, y + 2, z, Painter.axis(POST, Direction.Axis.Y));
    }

    static void partitionX(B b, int x, int z0, int z1, int y) {
        b.p.fill(x, y, z0, x, y + 2, z1, INNER);
    }

    /** A pair of sliding screens across an opening two wide, at x and x + 1 in a wall along x. */
    static void screensX(B b, int x, int y, int z) {
        b.p.door(x, y, z, SCREEN, S, false);
        b.p.door(x + 1, y, z, SCREEN, S, true);
    }

    // ----------------------------------------------------------------------------------------------- ground storey

    static void groundStorey(B b) {
        Painter p = b.p;
        partitionZ(b, 18, HX0 + 1, HX1 - 1, 0);
        partitionZ(b, 21, HX0 + 1, HX1 - 1, 0);
        partitionX(b, 17, HZ0 + 1, 17, 0);
        partitionX(b, 22, HZ0 + 1, 17, 0);
        partitionX(b, 16, 22, HZ1 - 1, 0);
        partitionX(b, 24, 22, HZ1 - 1, 0);
        // The entrance hall opens into the hall.
        p.air(19, 0, 18, 20, 2, 18);
        screensX(b, 13, 0, 18);
        screensX(b, 25, 0, 18);
        screensX(b, 19, 0, 21);
        screensX(b, 10, 0, 21);
        p.door(28, 0, 21, Blocks.SPRUCE_DOOR, S, false);
        genkan(b);
        hall(b, 0);
        reception(b);
        study(b);
        dining(b);
        kitchen(b);
        HoleKit.bulb(b, 20, SH - 1, 24, 0);
        p.probe("stair", 17, 0, 25);
    }

    /** The entrance hall [RECON]: a stone floor, shoe shelves, an umbrella pot. */
    static void genkan(B b) {
        Painter p = b.p;
        p.fill(18, -1, HZ0 + 1, 21, -1, 14, Blocks.POLISHED_TUFF);
        for (int z = 12; z <= 14; z++) {
            p.set(18, 0, z, HoleKit.trapdoor(Blocks.SPRUCE_TRAPDOOR, E, true, false));
            p.set(21, 0, z, HoleKit.trapdoor(Blocks.SPRUCE_TRAPDOOR, W, true, false));
        }
        p.set(21, 0, 17, Blocks.DECORATED_POT);
        p.set(21, 0, 16, Blocks.FLOWER_POT);
        for (int x = 18; x <= 21; x++) p.set(x, 0, 15, Painter.slab(Blocks.SPRUCE_SLAB, false));
        HoleKit.bulb(b, 19, SH - 1, 14, 0);
    }

    /**
     * The hall, the house's width long [CANON: dark, board walls and posts, sliding doors]: sliding screens across it
     * part it into stretches that all look alike [INTERPRETATION: the labyrinth Kasukabe's smoke makes of the house].
     */
    static void hall(B b, int y) {
        Painter p = b.p;
        for (int x : new int[]{11, 28}) {
            p.door(x, y, HALL0, SCREEN, E, false);
            p.door(x, y, HALL1, SCREEN, E, true);
        }
        for (int x : new int[]{8, 15, 24, 31}) HoleKit.bulb(b, x, y + SH - 1, HALL1, 0);
        p.set(HX0 + 1, y, HALL0, Blocks.DECORATED_POT);
        p.set(HX1 - 1, y, HALL1, HoleKit.pot(b.r));
    }

    /**
     * The reception room [RECON]: a low table and cushions under a bare bulb [CANON: the hanging lamp], the alcove with
     * its hanging scroll, a vase and a skull of Kasukabe's collecting.
     */
    static void reception(B b) {
        Painter p = b.p;
        for (int x = 10; x <= 12; x++)
            for (int z = 14; z <= 15; z++) HoleKit.lowTable(b, x, 0, z);
        for (int z = 14; z <= 15; z++) {
            HoleKit.cushion(b, 9, 0, z, Blocks.PURPLE_CARPET);
            HoleKit.cushion(b, 13, 0, z, Blocks.PURPLE_CARPET);
        }
        for (int x = 10; x <= 12; x++) {
            HoleKit.cushion(b, x, 0, 13, Blocks.PURPLE_CARPET);
            HoleKit.cushion(b, x, 0, 16, Blocks.PURPLE_CARPET);
        }
        // The alcove: a raised floor, the scroll, a vase, a skull.
        p.fill(HX0 + 1, 0, 14, HX0 + 1, 0, 16, BOARD);
        p.banner(HX0 + 1, 2, 15, Blocks.WHITE_WALL_BANNER, E, "stripe_center", "black", "stripe_middle", "black", "border", "brown");
        p.set(HX0 + 1, 1, 15, Blocks.POTTED_WITHER_ROSE);
        p.set(HX0 + 1, 1, 14, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 12));
        p.set(HX0 + 1, 1, 16, HoleKit.lit(Blocks.CANDLE));
        p.set(HX0 + 1, 0, 12, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, E));
        p.set(HX0 + 1, 0, 17, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, E));
        p.set(16, 0, 12, HoleKit.pot(b.r));
        HoleKit.bulb(b, 11, SH - 1, 14, 0);
    }

    /**
     * Kasukabe's study [RECON]: the desk under the window with its ashtray [CANON: he smokes], shelves of books and
     * specimens, a rug.
     */
    static void study(B b) {
        Painter p = b.p;
        p.fill(27, 0, 12, 29, 0, 12, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
        p.set(27, 1, 12, Blocks.BREWING_STAND);
        p.set(28, 1, 12, HoleKit.lit(Blocks.CANDLE));
        p.set(29, 1, 12, Blocks.FLOWER_POT);
        p.set(28, 0, 13, Painter.stair(Blocks.SPRUCE_STAIRS, S, false));
        for (int z = 12; z <= 17; z++) {
            boolean chisel = z == 14 || z == 16;
            p.set(HX1 - 1, 0, z, chisel ? Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, W)
                    : Blocks.BOOKSHELF.defaultBlockState());
            p.set(HX1 - 1, 1, z, Blocks.BOOKSHELF);
            if (z != 15) p.set(HX1 - 1, 2, z, Blocks.BOOKSHELF);
        }
        p.barrel(23, 0, 12, Direction.UP, HoleKit.CLINIC);
        p.set(23, 1, 12, Blocks.BREWING_STAND);
        p.set(24, 0, 12, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        p.set(24, 1, 12, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 8));
        p.set(23, 0, 17, Blocks.LECTERN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, E));
        for (int x = 26; x <= 30; x++)
            for (int z = 14; z <= 16; z++) p.set(x, 0, z, Blocks.BROWN_CARPET);
        HoleKit.bulb(b, 28, SH - 1, 15, 0);
    }

    /** The dining room [RECON]: the long low table the New Year feast is laid on [CANON: the feast]. */
    static void dining(B b) {
        Painter p = b.p;
        for (int x = 8; x <= 13; x++) {
            HoleKit.lowTable(b, x, 0, 24);
            HoleKit.cushion(b, x, 0, 23, Blocks.RED_CARPET);
            HoleKit.cushion(b, x, 0, 25, Blocks.RED_CARPET);
        }
        p.set(HX0 + 1, 0, 22, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, E));
        p.set(HX0 + 1, 1, 22, HoleKit.pot(b.r));
        p.set(15, 0, 26, Blocks.CAULDRON);
        HoleKit.bulb(b, 10, SH - 1, 24, 0);
        HoleKit.bulb(b, 13, SH - 1, 24, 0);
    }

    /**
     * The kitchen [CANON: groceries for the New Year feast]: an earth floor, the stove with its flue, the sink, sacks,
     * vegetables, meat hung from the beams [RECON].
     */
    static void kitchen(B b) {
        Painter p = b.p;
        p.fill(25, -1, 22, HX1 - 1, -1, HZ1 - 1, Blocks.PACKED_MUD);
        // The stove: brick, a smoker's mouth, the flue up through the house.
        p.set(30, 0, 26, Blocks.BRICKS);
        p.set(31, 0, 26, HoleKit.lit(Blocks.SMOKER).setValue(BlockStateProperties.HORIZONTAL_FACING, N));
        p.set(32, 0, 26, Blocks.BRICKS);
        p.set(30, 1, 26, Blocks.CAULDRON);
        p.set(32, 1, 26, Blocks.BRICKS);
        p.fill(31, 1, 26, 31, 2 * SH - 2, 26, Blocks.BRICKS);
        // The sink and counter along the east wall.
        p.set(HX1 - 1, 0, 22, Blocks.WATER_CAULDRON);
        p.set(HX1 - 1, 0, 23, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z));
        p.set(HX1 - 1, 1, 23, Blocks.BREWING_STAND);
        p.set(HX1 - 1, 0, 24, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z));
        p.barrel(HX1 - 1, 0, 25, W, HoleKit.SHOP);
        // Groceries [CANON].
        p.set(25, 0, 22, Blocks.HAY_BLOCK);
        p.set(25, 0, 23, Blocks.WHITE_WOOL);
        p.set(25, 1, 22, Blocks.MELON);
        p.set(26, 0, 22, Blocks.PUMPKIN);
        p.set(25, 0, 26, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        p.set(26, 0, 26, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, N));
        p.set(27, 2, 25, ModBlocks.HUNG_MEAT.get().defaultBlockState());
        p.set(31, 2, 23, ModBlocks.HUNG_MEAT.get().defaultBlockState());
        // The table.
        p.set(28, 0, 24, Blocks.SPRUCE_FENCE);
        p.set(28, 1, 24, Blocks.SPRUCE_PRESSURE_PLATE);
        HoleKit.stool(b, 29, 0, 24);
        HoleKit.bulb(b, 29, SH - 1, 23, 0);
    }

    // ------------------------------------------------------------------------------------------------ first storey

    static void firstStorey(B b) {
        Painter p = b.p;
        int y = SH;
        partitionZ(b, 18, HX0 + 1, HX1 - 1, y);
        partitionZ(b, 21, HX0 + 1, HX1 - 1, y);
        partitionX(b, 22, HZ0 + 1, 17, y);
        partitionX(b, 16, 22, HZ1 - 1, y);
        partitionX(b, 24, 22, HZ1 - 1, y);
        hall(b, y);
        p.door(20, y, 21, SCREEN, S, false);
        p.door(12, y, 21, SCREEN, S, false);
        p.door(28, y, 21, SCREEN, S, false);
        maze(b, y);
        bedroom(b, y);
        store(b, y);
        archive(b, y);
        HoleKit.bulb(b, 20, y + SH - 1, 23, 0);
    }

    /**
     * Four rooms in a row, alike in every way, each opening on the next through sliding screens in a different place
     * [INTERPRETATION: the labyrinth Kasukabe's smoke made of the house, Chapter 13]. Tatami floors [RECON].
     */
    static void maze(B b, int y) {
        Painter p = b.p;
        int[] walls = {10, 14, 18};
        for (int x : walls) partitionX(b, x, HZ0 + 1, 17, y);
        for (int x = HX0 + 1; x <= 21; x++) {
            if (x == 10 || x == 14 || x == 18) continue;
            for (int z = HZ0 + 1; z <= 17; z++) p.set(x, y - 1, z, Painter.axis(Blocks.STRIPPED_BAMBOO_BLOCK, Direction.Axis.X));
        }
        p.door(20, y, 18, SCREEN, S, false);
        p.door(18, y, 15, SCREEN, E, false);
        p.door(14, y, 13, SCREEN, E, false);
        p.door(10, y, 16, SCREEN, E, false);
        p.door(12, y, 18, SCREEN, S, true);
        p.door(26, y, 18, SCREEN, S, false);
        int[] mids = {7, 12, 16, 20};
        for (int m : mids) {
            HoleKit.bulb(b, m, y + SH - 1, 14, 0);
            p.set(m, y, 17, Blocks.WHITE_CARPET);
        }
        p.set(HX0 + 1, y, 12, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 10));
        p.probe("maze", 7, y, 14);
    }

    /** Kasukabe's room [RECON]: a bed on the floor, his coat chest, the ashtray by the window. */
    static void bedroom(B b, int y) {
        Painter p = b.p;
        p.bed(31, y, 13, N, Blocks.WHITE_BED);
        p.bed(32, y, 13, N, Blocks.WHITE_BED);
        p.set(30, y, 12, Blocks.FLOWER_POT);
        p.chest(HX1 - 1, y, 16, W, null);
        p.set(HX1 - 1, y, 17, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, W));
        p.set(24, y, 12, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
        p.set(25, y, 12, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
        p.set(24, y + 1, 12, HoleKit.lit(Blocks.CANDLE));
        p.set(25, y + 1, 12, Blocks.BREWING_STAND);
        p.set(24, y, 13, Painter.stair(Blocks.SPRUCE_STAIRS, S, false));
        for (int x = 27; x <= 30; x++) p.set(x, y, 15, Blocks.LIGHT_GRAY_CARPET);
        HoleKit.bulb(b, 28, y + SH - 1, 15, 0);
    }

    /** The store room [RECON]: crates and boxes of Kasukabe's collecting, bones, dust. */
    static void store(B b, int y) {
        Painter p = b.p;
        for (int x = HX0 + 1; x <= 14; x++) {
            p.barrel(x, y, HZ1 - 1, N, (x % 3 == 0) ? HoleKit.CLINIC : null);
            if ((x & 1) == 0) p.set(x, y + 1, HZ1 - 1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, N));
        }
        p.set(HX0 + 1, y, 22, Painter.axis(Blocks.BONE_BLOCK, Direction.Axis.X));
        p.set(HX0 + 1, y + 1, 22, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 12));
        p.set(HX0 + 2, y, 22, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, S));
        p.set(HX0 + 1, y + 2, 25, Blocks.COBWEB);
        p.set(14, y + 2, 22, Blocks.COBWEB);
        HoleKit.bulb(b, 10, y + SH - 1, 24, 0);
    }

    /** The archive [RECON]: shelves of Kasukabe's notes on magic, a reading desk. */
    static void archive(B b, int y) {
        Painter p = b.p;
        for (int x = 25; x <= HX1 - 1; x++) {
            if (x == 27 || x == 31) continue;
            p.fill(x, y, HZ1 - 1, x, y + 2, HZ1 - 1, Blocks.BOOKSHELF);
        }
        for (int z = 22; z <= 24; z++) p.fill(HX1 - 1, y, z, HX1 - 1, y + 1, z, Blocks.BOOKSHELF);
        p.set(29, y, 23, Blocks.LECTERN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, N));
        p.set(26, y, 22, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        p.set(26, y + 1, 22, HoleKit.lit(Blocks.CANDLE));
        HoleKit.bulb(b, 29, y + SH - 1, 24, 0);
    }

    // ------------------------------------------------------------------------------------------------------- roofs

    /**
     * The skirt roof round the ground storey, the veranda's eave in front on posts [RECON]; the house's walls carry the
     * tiled hip-and-gable roof above.
     */
    static void skirt(B b) {
        Painter p = b.p;
        int y = SH - 1;
        for (int x = HX0 - 1; x <= HX1 + 1; x++) {
            p.set(x, y, HZ0 - 1, Painter.stair(TILE_STAIRS, S, false));
            p.set(x, y, HZ1 + 1, Painter.stair(TILE_STAIRS, N, false));
            p.set(x, y - 1, HZ0 - 2, Painter.slab(TILE_SLAB, true));
        }
        for (int z = HZ0; z <= HZ1; z++) {
            p.set(HX0 - 1, y, z, Painter.stair(TILE_STAIRS, E, false));
            p.set(HX1 + 1, y, z, Painter.stair(TILE_STAIRS, W, false));
        }
        for (int x = HX0 - 1; x <= HX1 + 1; x++) if (x < 18 || x > 21) p.set(x, -1, HZ0 - 2, Blocks.GRAVEL);
        for (int x : new int[]{HX0 - 1, 10, 15, 24, 29, HX1 + 1}) {
            p.fill(x, 0, HZ0 - 2, x, 1, HZ0 - 2, Painter.axis(POST, Direction.Axis.Y));
            p.set(x, -1, HZ0 - 2, Blocks.POLISHED_TUFF);
        }
        p.lantern(17, 1, HZ0 - 2, true);
        p.lantern(22, 1, HZ0 - 2, true);
    }

    /**
     * The main roof [RECON: the big tiled roof of an old mansion]: hipped below, gabled above (irimoya), its eaves two
     * out from the walls, dark tile, a radio mast on the ridge [CANON: the transmitter Kasukabe trained Jonson with].
     */
    static void roof(B b) {
        Painter p = b.p;
        int x0 = HX0 - 2, x1 = HX1 + 2, z0 = HZ0 - 2, z1 = HZ1 + 2, y0 = 2 * SH - 1, hip = 4;
        int ridge = y0;
        for (int i = 0; ; i++) {
            int za = z0 + i, zb = z1 - i, y = y0 + i;
            if (za > zb) break;
            boolean gable = i >= hip;
            int xa = gable ? x0 + hip : x0 + i, xb = gable ? x1 - hip : x1 - i;
            if (za == zb) {
                p.fill(xa - 1, y, za, xb + 1, y, za, TILE);
                ridge = y;
                break;
            }
            int ea = gable ? xa - 1 : xa, eb = gable ? xb + 1 : xb;
            for (int x = ea; x <= eb; x++) {
                p.set(x, y, za, Painter.stair(TILE_STAIRS, S, false));
                p.set(x, y, zb, Painter.stair(TILE_STAIRS, N, false));
            }
            if (!gable) {
                for (int z = za + 1; z < zb; z++) {
                    p.set(xa, y, z, Painter.stair(TILE_STAIRS, E, false));
                    p.set(xb, y, z, Painter.stair(TILE_STAIRS, W, false));
                }
            } else {
                // The gable ends, set back one under the verge: plaster in a board frame.
                for (int z = za + 1; z < zb; z++) {
                    BlockState g = z == za + 1 || z == zb - 1 || i == hip ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : plaster();
                    p.set(xa, y, z, g);
                    p.set(xb, y, z, g);
                }
            }
            ridge = y;
        }
        int rz = (z0 + z1) / 2;
        for (int x = x0 + hip - 1; x <= x1 - hip + 1; x++) p.set(x, ridge + 1, rz, Painter.slab(TILE_SLAB, false));
        p.set(x0 + hip - 1, ridge + 1, rz, Blocks.DEEPSLATE_TILE_WALL);
        p.set(x1 - hip + 1, ridge + 1, rz, Blocks.DEEPSLATE_TILE_WALL);
        // Vents in the gables.
        int vy = y0 + hip + 2;
        p.set(x0 + hip, vy, rz, HoleKit.trapdoor(Blocks.SPRUCE_TRAPDOOR, W, true, false));
        p.set(x1 - hip, vy, rz, HoleKit.trapdoor(Blocks.SPRUCE_TRAPDOOR, E, true, false));
        // The mast and its wire.
        int mx = x1 - hip - 4;
        BlockState rod = Blocks.LIGHTNING_ROD.defaultBlockState();
        int ma = x0 + hip + 3;
        for (int m : new int[]{ma, mx}) {
            p.set(m, ridge + 2, rz, Blocks.IRON_BARS);
            p.set(m, ridge + 3, rz, rod);
            p.set(m, ridge + 4, rz, rod);
        }
        p.set(mx, ridge + 5, rz, Blocks.CHAIN);
        HoleKit.cableX(b, ma + 1, mx - 1, ridge + 3, rz);
    }

    // --------------------------------------------------------------------------------------------------- back yard

    /** The yard behind the kitchen [RECON]: a well, the woodpile, the bench where Kasukabe smokes [CANON: he smokes]. */
    static void backYard(B b) {
        Painter p = b.p;
        int d = b.d;
        for (int x = 1; x < b.w - 1; x++)
            for (int z = HZ1 + 1; z < d - 1; z++)
                if (b.h(x, -1, z) % 3 == 0) p.set(x, -1, z, Blocks.GRAVEL);
        // The path from the back door.
        for (int z = HZ1 + 1; z <= HZ1 + 3; z++) p.set(27, -1, z, Blocks.POLISHED_TUFF);
        // The well.
        int wx = 33, wz = 31;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                p.set(wx + dx, 0, wz + dz, Blocks.STONE_BRICKS);
            }
        p.set(wx, -1, wz, Blocks.WATER);
        p.set(wx, -2, wz, Blocks.WATER);
        p.set(wx, 0, wz, Blocks.WATER);
        p.set(wx - 1, 1, wz, Blocks.SPRUCE_FENCE);
        p.set(wx + 1, 1, wz, Blocks.SPRUCE_FENCE);
        p.set(wx - 1, 2, wz, Blocks.SPRUCE_FENCE);
        p.set(wx + 1, 2, wz, Blocks.SPRUCE_FENCE);
        p.fill(wx - 1, 3, wz, wx + 1, 3, wz, Painter.slab(Blocks.SPRUCE_SLAB, false));
        p.set(wx, 2, wz, Blocks.CHAIN);
        p.set(wx - 2, 0, wz, Blocks.CAULDRON);
        // The woodpile against the back wall.
        for (int x = 3; x <= 9; x++) {
            p.set(x, 0, d - 2, Painter.axis(Blocks.SPRUCE_LOG, Direction.Axis.X));
            if (x <= 8) p.set(x, 1, d - 2, Painter.axis(Blocks.SPRUCE_LOG, Direction.Axis.X));
            if (x >= 4 && x <= 7) p.set(x, 2, d - 2, Painter.axis(Blocks.SPRUCE_LOG, Direction.Axis.X));
        }
        p.set(10, 0, d - 2, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y));
        // The bench, its ashtray.
        p.set(23, 0, HZ1 + 2, Painter.stair(Blocks.SPRUCE_STAIRS, N, false));
        p.set(24, 0, HZ1 + 2, Painter.stair(Blocks.SPRUCE_STAIRS, N, false));
        p.set(25, 0, HZ1 + 2, Blocks.FLOWER_POT);
        // Rubbish waiting to go out.
        p.set(14, 0, d - 2, Blocks.COMPOSTER);
        p.set(15, 0, d - 2, Blocks.BROWN_WOOL);
        p.lantern(27, 2, HZ1 + 1, true);
    }

    // ----------------------------------------------------------------------------------------------------- the lab

    /**
     * The laboratory [CANON: giant test tubes of Magic Users' corpses], two storeys deep under the house [RECON]: rows
     * of tubes down a middle aisle, Jonson's broken tank at the west end [CANON: he was kept and experimented on here],
     * Kasukabe's door at the east end [CANON], a catwalk along the back from the stair's landing.
     */
    static void lab(B b) {
        Painter p = b.p;
        int y = LAB_Y;
        // The shell: the lab and the stair shaft behind it, walled in brick.
        p.fill(HX0, y - 1, HZ0, HX1, -2, LAB_BACK, LAB_WALL);
        p.fill(16, y - 1, LAB_BACK, 23, -2, HZ1, LAB_WALL);
        p.air(HX0 + 1, y, HZ0 + 1, HX1 - 1, -2, LAB_BACK - 1);
        p.fill(HX0 + 1, y - 1, HZ0 + 1, HX1 - 1, y - 1, LAB_BACK - 1, LAB_FLOOR);
        TownRandom r = b.r;
        for (int i = 0; i < 40; i++) {
            int x = HX0 + r.nextInt(HX1 - HX0 + 1), yy = y + r.nextInt(7), z = HZ0 + r.nextInt(LAB_BACK - HZ0 + 1);
            if (p.get(x, yy, z).is(LAB_WALL)) p.set(x, yy, z, r.nextInt(3) == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS);
        }
        // The shaft: the flights (laid with the house's), a landing at the catwalk's level.
        p.air(17, y, 25, 22, -2, 26);
        p.fill(17, y - 1, 25, 17, y - 1, 26, LAB_FLOOR);
        p.fill(17, WALK_Y - 1, 25, 22, WALK_Y - 1, 25, FLOOR);
        p.set(17, WALK_Y - 1, 26, FLOOR);
        p.set(22, WALK_Y - 1, 26, FLOOR);
        p.door(17, y, LAB_BACK, Blocks.SPRUCE_DOOR, N, false);
        p.door(20, WALK_Y, LAB_BACK, Blocks.SPRUCE_DOOR, N, false);
        HoleKit.bulb(b, 19, -1, 25, 0);
        HoleKit.bulb(b, 17, WALK_Y - 1, 26, 0);
        // The ceiling's beams.
        for (int x = HX0 + 3; x < HX1; x += 4) p.fill(x, -2, HZ0 + 1, x, -2, LAB_BACK - 1, Painter.axis(POST, Direction.Axis.Z));
        // Drains in the floor.
        for (int x : new int[]{16, 24}) p.set(x, y - 1, DOOR_Z, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, false, true));
        // The tubes: two rows of four down the aisle, one smashed.
        int[] xs = {14, 18, 22, 26};
        for (int i = 0; i < xs.length; i++) {
            tube(b, xs[i], 14, i, i == 2);
            tube(b, xs[i], 20, i + 4, false);
        }
        catwalk(b);
        jonsonsTank(b);
        door(b);
        bench(b);
        for (int x : new int[]{12, 20, 28}) HoleKit.bulb(b, x, -1, DOOR_Z, 1);
        p.probe("lab", 20, y, DOOR_Z);
    }

    /**
     * A giant test tube [CANON]: a copper foot lit from below, glass on four sides with copper ribs at the corners, a
     * corpse inside — pale flesh and a skull [INTERPRETATION] — a copper cap with a lamp, a pipe to the ceiling.
     */
    static void tube(B b, int cx, int cz, int n, boolean smashed) {
        Painter p = b.p;
        int y = LAB_Y;
        p.fill(cx - 1, y, cz - 1, cx + 1, y, cz + 1, COPPER);
        p.set(cx, y, cz, Blocks.SEA_LANTERN);
        p.fill(cx - 1, y + 5, cz - 1, cx + 1, y + 5, cz + 1, COPPER);
        p.set(cx, y + 5, cz, Blocks.WAXED_WEATHERED_COPPER_BULB.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        p.set(cx, y + 6, cz, Blocks.POLISHED_DEEPSLATE_WALL);
        for (int yy = y + 1; yy <= y + 4; yy++) {
            for (int[] c : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) p.set(cx + c[0], yy, cz + c[1], Blocks.CHAIN);
            for (int[] s : new int[][]{{0, -1}, {0, 1}, {-1, 0}, {1, 0}}) {
                boolean broken = smashed && (s[1] == 1 || s[0] == 1) && yy >= y + 2 - (s[0] == 1 ? 1 : 0);
                p.set(cx + s[0], yy, cz + s[1], broken ? Blocks.AIR.defaultBlockState() : GLASS.defaultBlockState());
            }
        }
        if (smashed) {
            // Emptied: glass on the floor, the specimen gone.
            p.set(cx + 2, y, cz + 2, Blocks.CYAN_STAINED_GLASS_PANE);
            p.set(cx + 1, y, cz + 3, Blocks.CYAN_STAINED_GLASS_PANE);
            p.set(cx, y + 1, cz, Blocks.CYAN_STAINED_GLASS_PANE);
            return;
        }
        Block[] heads = {Blocks.SKELETON_SKULL, Blocks.WITHER_SKELETON_SKULL, Blocks.SKELETON_SKULL, Blocks.ZOMBIE_HEAD};
        p.set(cx, y + 1, cz, Blocks.MUSHROOM_STEM);
        p.set(cx, y + 2, cz, Blocks.MUSHROOM_STEM);
        p.set(cx, y + 3, cz, heads[n % heads.length].defaultBlockState()
                .setValue(BlockStateProperties.ROTATION_16, cz < DOOR_Z ? 0 : 8));
        p.set(cx, y + 4, cz, Blocks.CYAN_STAINED_GLASS);
    }

    /** The catwalk along the back wall, level with the stair's landing, railed over the tubes. */
    static void catwalk(B b) {
        Painter p = b.p;
        int y = WALK_Y;
        p.fill(12, y - 1, 22, HX1 - 3, y - 1, LAB_BACK - 1, Painter.slab(Blocks.SPRUCE_SLAB, true));
        for (int x = 12; x <= HX1 - 3; x++) {
            boolean tube = (x >= 13 && x <= 15) || (x >= 17 && x <= 19) || (x >= 21 && x <= 23) || (x >= 25 && x <= 27);
            if (!tube) p.set(x, y, 21, Blocks.IRON_BARS);
        }
        for (int z = 22; z < LAB_BACK; z++) {
            p.set(11, y, z, Blocks.IRON_BARS);
            p.set(HX1 - 2, y, z, Blocks.IRON_BARS);
        }
        for (int x : new int[]{12, 20, HX1 - 3}) p.fill(x, LAB_Y, 22, x, y - 2, 22, Blocks.POLISHED_DEEPSLATE_WALL);
    }

    /**
     * Jonson's tank [CANON: Jonson was kept and experimented on in the lab], five across, smashed open on the aisle's
     * side: hay and rags for a bed, a broken chain, the radio transmitter Kasukabe first trained him with [CANON].
     */
    static void jonsonsTank(B b) {
        Painter p = b.p;
        int y = LAB_Y, cx = TANK_X, cz = TANK_Z;
        p.fill(cx - 2, y, cz - 2, cx + 2, y, cz + 2, COPPER);
        // Inside, a nest a step down: hay and rags, the chain he broke.
        p.fill(cx - 1, y, cz - 1, cx + 1, y, cz + 1, Blocks.AIR);
        p.fill(cx - 1, y - 1, cz - 1, cx + 1, y - 1, cz + 1, Blocks.HAY_BLOCK);
        p.set(cx, y, cz, Blocks.BROWN_CARPET);
        p.set(cx - 1, y, cz, Blocks.BROWN_CARPET);
        p.set(cx, y, cz + 1, Blocks.BROWN_CARPET);
        p.set(cx - 1, y, cz - 1, Blocks.CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        for (int yy = y + 1; yy <= y + 4; yy++) {
            for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) p.set(cx + c[0], yy, cz + c[1], Blocks.CHAIN);
            for (int s = -1; s <= 1; s++) {
                p.set(cx - 2, yy, cz + s, GLASS);
                if (yy >= y + 3 || s == -1) p.set(cx + s, yy, cz - 2, GLASS);
                if (yy >= y + 4 || s == 1) p.set(cx + s, yy, cz + 2, GLASS);
            }
        }
        p.fill(cx - 2, y + 5, cz - 2, cx + 2, y + 5, cz + 2, COPPER);
        p.fill(cx - 1, y + 5, cz - 1, cx + 1, y + 5, cz + 1, Blocks.AIR);
        p.set(cx, y + 5, cz - 2, Blocks.WAXED_WEATHERED_COPPER_BULB.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        // The east side, where he broke out: no glass, no curb, shards on the floor.
        p.fill(cx + 2, y, cz - 1, cx + 2, y, cz + 1, Blocks.AIR);
        p.set(cx + 3, y, cz - 3, Blocks.CYAN_STAINED_GLASS_PANE);
        p.set(cx + 3, y, cz + 3, Blocks.CYAN_STAINED_GLASS_PANE);
        // The transmitter on its table by the tank [CANON: trained by radio].
        p.set(HX0 + 1, y, 12, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z));
        p.set(HX0 + 1, y, 13, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z));
        p.set(HX0 + 1, y + 1, 12, Blocks.NOTE_BLOCK);
        p.set(HX0 + 1, y + 2, 12, Blocks.LIGHTNING_ROD);
        p.set(HX0 + 1, y + 1, 13, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, E));
        p.sign(HX0 + 1, y + 2, 13, Blocks.SPRUCE_WALL_SIGN, E, "TRANSMITTER", "", "J. — come", "");
        p.set(HX0 + 2, y, 13, Painter.stair(Blocks.SPRUCE_STAIRS, E, false));
        // His bowl and his leftovers.
        p.set(cx - 1, y, 21, Blocks.CAULDRON);
        p.set(cx + 1, y, 21, Blocks.BONE_BLOCK);
        p.set(cx + 2, y, 21, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 5));
    }

    /**
     * Kasukabe's door [CANON: made of the flesh and bones of Magic Users, a curtain of stitched skins with faces under a
     * bolted beam]: a working Sorcerers' door in a frame of dark beams, bolted, a bone lintel, the skins hung all round
     * it [INTERPRETATION], their hems soaked red. The faces are a banner pattern of our own ({@code dorohedoro:flayed_face}).
     */
    static void door(B b) {
        Painter p = b.p;
        int y = LAB_Y, x = DOOR_X, z = DOOR_Z;
        BlockState post = Painter.axis(POST, Direction.Axis.Y);
        p.fill(x, y, z - 1, x, y + 3, z - 1, post);
        p.fill(x, y, z + 1, x, y + 3, z + 1, post);
        p.set(x, y + 2, z, Painter.axis(POST, Direction.Axis.Z));
        p.fill(x, y + 3, z - 2, x, y + 3, z + 2, Painter.axis(POST, Direction.Axis.Z));
        p.fill(x, y + 4, z - 1, x, y + 4, z + 1, Painter.axis(Blocks.BONE_BLOCK, Direction.Axis.Z));
        p.set(x, y + 5, z - 1, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 4));
        p.set(x, y + 5, z + 1, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 4));
        p.door(x, y, z, RealmDoors.SORCERERS_DOOR.get(), W, false);
        // The bolts.
        for (int yy : new int[]{y, y + 2})
            for (int zz : new int[]{z - 1, z + 1})
                p.set(x - 1, yy, zz, Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState()
                        .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL).setValue(BlockStateProperties.HORIZONTAL_FACING, W));
        // The skins: faces, stitches, a bloodied hem.
        p.banner(x - 1, y + 3, z, Blocks.PINK_WALL_BANNER, W, "gradient", "white", "dorohedoro:flayed_face", "brown", "curly_border", "brown");
        p.banner(x - 1, y + 3, z - 1, Blocks.WHITE_WALL_BANNER, W, "gradient_up", "pink", "dorohedoro:flayed_face", "gray", "curly_border", "light_gray");
        p.banner(x - 1, y + 3, z + 1, Blocks.LIGHT_GRAY_WALL_BANNER, W, "gradient", "pink", "dorohedoro:flayed_face", "black", "curly_border", "brown");
        p.banner(x, y + 2, z - 2, Blocks.PINK_WALL_BANNER, W, "cross", "brown", "gradient_up", "red");
        p.banner(x, y + 2, z + 2, Blocks.WHITE_WALL_BANNER, W, "gradient_up", "pink", "dorohedoro:flayed_face", "brown", "triangles_bottom", "red");
        p.banner(x, y + 2, z - 3, Blocks.LIGHT_GRAY_WALL_BANNER, W, "gradient", "white", "curly_border", "brown", "gradient_up", "red");
        p.banner(x, y + 2, z + 3, Blocks.PINK_WALL_BANNER, W, "gradient", "white", "dorohedoro:flayed_face", "gray", "curly_border", "brown");
        p.lantern(x - 3, -2, z - 3, true);
        p.lantern(x - 3, -2, z + 3, true);
        p.probe("magic_door", x - 1, y, z);
    }

    /** Kasukabe's work bench under the catwalk [RECON]: the operating table, specimens, a sink. */
    static void bench(B b) {
        Painter p = b.p;
        int y = LAB_Y;
        p.fill(28, y, 22, 30, y, 22, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
        p.set(28, y + 1, 22, Blocks.BREWING_STAND);
        p.set(29, y + 1, 22, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 0));
        p.set(30, y + 1, 22, HoleKit.lit(Blocks.CANDLE));
        p.set(31, y, 23, Blocks.WATER_CAULDRON);
        p.barrel(32, y, 23, W, HoleKit.CLINIC);
        // The operating table, chains for the patient.
        p.fill(29, y, 12, 31, y, 12, Painter.slab(Blocks.SMOOTH_STONE_SLAB, true));
        p.set(28, y, 12, Blocks.CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        p.set(32, y, 12, Blocks.CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        p.set(30, y + 1, 12, Blocks.RED_CARPET);
        p.set(HX1 - 1, y, 12, Blocks.GRINDSTONE.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        HoleKit.bulb(b, 30, -1, 12, 2);
    }
}
