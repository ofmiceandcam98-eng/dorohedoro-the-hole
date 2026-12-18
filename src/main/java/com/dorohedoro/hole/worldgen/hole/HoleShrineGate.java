package com.dorohedoro.hole.worldgen.hole;

import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.world.HungCorpseBlock;
import com.dorohedoro.hole.worldgen.city.Canvas;
import com.dorohedoro.hole.worldgen.city.CanvasSink;
import com.dorohedoro.hole.worldgen.city.CityPlan;
import com.dorohedoro.hole.worldgen.city.Lot;
import com.dorohedoro.hole.worldgen.hole.HoleKit.B;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import com.dorohedoro.hole.worldgen.sorcerer.TownFrame;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static com.dorohedoro.hole.worldgen.hole.HoleKit.E;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.N;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.S;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.W;

/**
 * The entrance of Migimaru-Hole [CANON: a town on the right side of the Hole, crowded and urban like the rest but with
 * more corpses about; "the entrance of Migimaru-Hole appears to be a huge shrine doorway with corpses hanging over it"].
 * Drawn from the manga's establishing panel (volume 1, chapter 6) and the panels round it:
 * <ul>
 *   <li>[CANON panel] a paved street runs under a row of torii, one behind another: the first huge, its pillars round
 *       logs bound with bands, its top beam a great log with capped ends, a round plaque bearing 右 (migi, "right")
 *       between its beams; the ones behind lean and are broken;</li>
 *   <li>[CANON panel] bodies hang on ropes from the beams;</li>
 *   <li>[CANON panel] a tall hooded statue stands by the road on the right, a pagoda rises behind; shacks and a
 *       drugstore's board (ドラッグストア 薬師如来) line the way; severed heads lie in front of an estate agent's
 *       (不動産) shutter.</li>
 * </ul>
 * The stone lanterns, the pagoda's inside, the tent-rental booth [CANON: Migimaru's camp site lets tents] standing here
 * and the weathering are [RECON]. The torii's faded lacquer is [INTERPRETATION]. The frame is drawn as seen from the
 * street: x = 0 is the viewer's left ({@link Painter#mirrored}); the way runs on through the lot to the alley behind.
 */
public final class HoleShrineGate {
    private HoleShrineGate() {}

    /** The lot the city carves for the gate: the frame is two less each way. */
    public static final int LOT_W = 41, LOT_D = 47;

    public static boolean fits(int w, int d) {
        return w == LOT_W - 2 && d == LOT_D - 2;
    }

    /** The way through: its middle and its paved width. */
    public static final int MID = 19, RX0 = 13, RX1 = 25;
    /** The three torii, front to back: the z of each one's beams. */
    public static final int T1 = 6, T2 = 20, T3 = 33;
    /** The first torii's heights: the tie beam, the plaque's middle, the top beam. */
    public static final int NUKI = 10, DISC = 17, KASAGI = 23;
    /** The pagoda's middle, and the statue's. */
    public static final int PX = 33, PZ = 26, SX = 34, SZ = 12;

    public static void paint(Canvas c, TownFrame frame, Lot lot) {
        Painter p = Painter.mirrored(frame, CityPlan.GROUND_Y, lot.hash(), new CanvasSink(c));
        build(new B(p, palette(), lot.hash()));
    }

    static HoleKit.Palette palette() {
        return new HoleKit.Palette("shrine", Blocks.DARK_OAK_PLANKS.defaultBlockState(), Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.STONE_BRICKS.defaultBlockState(),
                Blocks.DARK_OAK_PLANKS.defaultBlockState(), Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_FENCE,
                Blocks.GLASS_PANE, Blocks.DARK_OAK_DOOR, Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS);
    }

    static void build(B b) {
        ground(b);
        torii1(b);
        torii2(b);
        torii3(b);
        lanterns(b);
        statue(b);
        pagoda(b);
        estateAgent(b);
        tentBooth(b);
        drugstore(b);
        b.p.probe("gate", MID, 0, T1 - 2);
    }

    // ------------------------------------------------------------------------------------------------- the ground

    /** The way paved in worn stone slabs with gaps of dirt and gravel; packed dirt and rubble either side. */
    static void ground(B b) {
        Painter p = b.p;
        p.air(0, 0, 0, b.w - 1, 30, b.d - 1);
        for (int z = 0; z < b.d; z++)
            for (int x = 0; x < b.w; x++) {
                long h = b.h(x, -1, z);
                BlockState s;
                if (x >= RX0 && x <= RX1) {
                    // Slabs laid in two-block courses, the edges broken.
                    long slab = b.h(x >> 1, -2, z >> 1);
                    int k = (int) Math.floorMod(slab, 10);
                    boolean edge = x == RX0 || x == RX1;
                    s = edge && Math.floorMod(h, 3) == 0 ? Blocks.GRAVEL.defaultBlockState()
                            : k < 4 ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                            : k < 7 ? Blocks.STONE_BRICKS.defaultBlockState()
                            : k < 9 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                            : Math.floorMod(h, 2) == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
                } else {
                    int k = (int) Math.floorMod(h >>> 5, 9);
                    s = switch (k) {
                        case 0, 1, 2 -> Blocks.COARSE_DIRT.defaultBlockState();
                        case 3, 4 -> Blocks.PACKED_MUD.defaultBlockState();
                        case 5 -> Blocks.GRAVEL.defaultBlockState();
                        case 6 -> Blocks.DIRT.defaultBlockState();
                        default -> Blocks.ROOTED_DIRT.defaultBlockState();
                    };
                }
                p.set(x, -1, z, s);
            }
        // Stains where the bodies lay, and a bucket left in the road.
        for (int[] c : new int[][]{{16, 15}, {22, 28}, {17, 40}}) {
            p.set(c[0], -1, c[1], Blocks.MUD);
            p.set(c[0] + 1, -1, c[1], Blocks.PACKED_MUD);
        }
        p.set(22, 0, 11, Blocks.CAULDRON);
    }

    // ------------------------------------------------------------------------------------------------- the torii

    /** A torii's wood: old dark timber, the lacquer long gone but for a few red streaks [INTERPRETATION]. */
    static BlockState wood(B b, int x, int y, int z) {
        long h = b.h(x, y / 3, z);
        int k = (int) Math.floorMod(h, 12);
        Block log = k == 0 ? Blocks.STRIPPED_MANGROVE_LOG : k < 3 ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.DARK_OAK_LOG;
        return Painter.axis(log, Direction.Axis.Y);
    }

    /** A round pillar: four wide with its corners off, a block's width of band where {@code bands} say. */
    static void roundPillar(B b, int x0, int z0, int top, int... bands) {
        for (int y = 0; y <= top; y++) {
            boolean band = false;
            for (int k : bands) band |= k == y;
            for (int dz = 0; dz < 4; dz++)
                for (int dx = 0; dx < 4; dx++) {
                    if ((dx == 0 || dx == 3) && (dz == 0 || dz == 3)) continue;
                    b.p.set(x0 + dx, y, z0 + dz, band ? HoleKit.mod(ModBlocks.RUSTED_PLATING) : wood(b, x0 + dx, y, z0 + dz));
                }
        }
        // The foot set in a ring of stone.
        for (int dz = -1; dz <= 4; dz++)
            for (int dx = -1; dx <= 4; dx++) {
                boolean in = dx >= 0 && dx <= 3 && dz >= 0 && dz <= 3 && !((dx == 0 || dx == 3) && (dz == 0 || dz == 3));
                if (!in && (dx == -1 || dx == 4 || dz == -1 || dz == 4) && Math.abs(dx - 1.5) + Math.abs(dz - 1.5) <= 4)
                    b.p.set(x0 + dx, 0, z0 + dz, Painter.slab(Blocks.STONE_BRICK_SLAB, false));
            }
    }

    /** A square pillar three wide, for the lesser torii. */
    static void squarePillar(B b, int x0, int z0, int top, int band) {
        for (int y = 0; y <= top; y++)
            for (int dz = 0; dz < 3; dz++)
                for (int dx = 0; dx < 3; dx++)
                    b.p.set(x0 + dx, y, z0 + dz, y == band ? HoleKit.mod(ModBlocks.RUSTED_PLATING) : wood(b, x0 + dx, y, z0 + dz));
    }

    /** A beam of logs along x. */
    static void beam(B b, int x0, int x1, int y0, int y1, int z0, int z1) {
        b.p.fill(x0, y0, z0, x1, y1, z1, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.X));
    }

    /** The glyph 右 on the plaque, row by row from the top, six wide. */
    static final String[] MIGI = {"...#..", "######", "..#...", ".#.###", ".#.#.#", "#..#.#", "...###"};

    /**
     * The great torii at the street: round pillars banded at foot, knee and head, the tie beam through them, the top
     * beam a double log with its ends turned up, and between the beams the round plaque with 右 on it.
     */
    static void torii1(B b) {
        Painter p = b.p;
        int top = KASAGI - 1;
        roundPillar(b, 9, T1 - 1, top, 1, 8, NUKI + 6, top - 1);
        roundPillar(b, 26, T1 - 1, top, 1, 8, NUKI + 6, top - 1);
        beam(b, 7, 31, NUKI, NUKI + 1, T1, T1 + 1);
        beam(b, 5, 33, KASAGI, KASAGI + 1, T1, T1 + 1);
        beam(b, 5, 6, KASAGI + 2, KASAGI + 2, T1, T1 + 1);
        beam(b, 32, 33, KASAGI + 2, KASAGI + 2, T1, T1 + 1);
        // The plaque: a disc eleven across, a dark rim, a pale face, the glyph in black; plain boards behind.
        for (int dy = -5; dy <= 5; dy++)
            for (int dx = -5; dx <= 5; dx++) {
                int r2 = dx * dx + dy * dy;
                if (r2 > 30) continue;
                int x = MID + dx, y = DISC + dy;
                p.set(x, y, T1, r2 > 20 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.WHITE_TERRACOTTA.defaultBlockState());
                p.set(x, y, T1 + 1, Blocks.DARK_OAK_PLANKS);
            }
        for (int row = 0; row < MIGI.length; row++)
            for (int col = 0; col < 6; col++)
                if (MIGI[row].charAt(col) == '#') p.set(MID - 3 + col, DISC + 3 - row, T1, Blocks.BLACK_TERRACOTTA);
        // The dead: from the top beam's ends on long ropes, from the tie beam over the way.
        hang(b, 6, KASAGI - 1, T1, 10, true);
        hang(b, 32, KASAGI - 1, T1 + 1, 6, false);
        hang(b, 7, KASAGI - 1, T1 + 1, 3, true);
        hang(b, 14, NUKI - 1, T1, 2, true);
        hang(b, 17, NUKI - 1, T1 + 1, 3, false);
        hang(b, 24, NUKI - 1, T1, 1, true);
        // Lamps on the pillars' street faces.
        p.lantern(10, 4, T1 - 2, false);
        p.lantern(28, 4, T1 - 2, false);
        p.set(10, 3, T1 - 2, Painter.stair(Blocks.DARK_OAK_STAIRS, S, true));
        p.set(28, 3, T1 - 2, Painter.stair(Blocks.DARK_OAK_STAIRS, S, true));
    }

    /**
     * The second torii: smaller, its right pillar sunk so the top beam sags, a board on its tie beam with the town's
     * name.
     */
    static void torii2(B b) {
        Painter p = b.p;
        squarePillar(b, 10, T2 - 1, 17, 2);
        squarePillar(b, 26, T2 - 1, 16, 2);
        beam(b, 9, 29, NUKI, NUKI, T2, T2);
        beam(b, 7, 19, 18, 19, T2, T2);
        beam(b, 20, 31, 17, 18, T2, T2);
        p.fill(18, NUKI + 1, T2, 20, NUKI + 4, T2, Blocks.DARK_OAK_PLANKS);
        p.sign(19, NUKI + 3, T2 - 1, Blocks.DARK_OAK_WALL_SIGN, N, "", "右丸", "ホール", "");
        hang(b, 8, 17, T2, 6, true);
        hang(b, 30, 16, T2, 4, false);
        hang(b, 15, NUKI - 1, T2, 1, true);
        hang(b, 23, NUKI - 1, T2, 2, true);
    }

    /** The third torii, broken: the right pillar snapped, half the top beam fallen beside the way. */
    static void torii3(B b) {
        Painter p = b.p;
        squarePillar(b, 10, T3 - 1, 14, 2);
        // The snapped pillar, its top ragged.
        squarePillar(b, 26, T3 - 1, 7, 2);
        p.set(26, 8, T3 - 1, wood(b, 26, 8, T3 - 1));
        p.set(27, 8, T3, wood(b, 27, 8, T3));
        p.set(28, 8, T3 + 1, wood(b, 28, 8, T3 + 1));
        p.set(26, 9, T3, wood(b, 26, 9, T3));
        beam(b, 7, 18, 15, 16, T3, T3);
        p.set(19, 16, T3, Painter.stair(Blocks.DARK_OAK_STAIRS, W, false));
        beam(b, 9, 16, 9, 9, T3, T3);
        p.set(17, 9, T3, Painter.slab(Blocks.DARK_OAK_SLAB, false));
        // What fell: the beam's other half, lying in the dirt by the way.
        beam(b, 29, 36, 0, 0, 39, 39);
        beam(b, 30, 35, 0, 0, 40, 40);
        p.set(31, 1, 39, Painter.slab(Blocks.DARK_OAK_SLAB, false));
        hang(b, 8, 14, T3, 4, true);
        hang(b, 14, 8, T3, 1, false);
    }

    /**
     * A body on a rope from the beam at ({@code x}, {@code from}): the rope {@code rope} links long, then the body,
     * hanged by the neck or strung up by the feet.
     */
    static void hang(B b, int x, int from, int z, int rope, boolean hanged) {
        for (int y = from; y > from - rope; y--) b.p.set(x, y, z, Blocks.CHAIN);
        int top = from - rope;
        b.p.set(x, top, z, body(hanged ? HungCorpseBlock.Kind.HANGED_TOP : HungCorpseBlock.Kind.STRUNG_TOP));
        b.p.set(x, top - 1, z, body(hanged ? HungCorpseBlock.Kind.HANGED_BOTTOM : HungCorpseBlock.Kind.STRUNG_BOTTOM));
    }

    static BlockState body(HungCorpseBlock.Kind kind) {
        return ModBlocks.HUNG_CORPSE.get().defaultBlockState().setValue(HungCorpseBlock.KIND, kind);
    }

    // --------------------------------------------------------------------------------------------- along the way

    /** Stone lanterns in pairs along the way [RECON], one of them toppled. */
    static void lanterns(B b) {
        Painter p = b.p;
        for (int z : new int[]{13, 27, 41})
            for (int x : new int[]{RX0 + 1, RX1 - 1}) {
                boolean broken = z == 27 && x == RX1 - 1;
                p.set(x, 0, z, Blocks.STONE_BRICK_WALL);
                p.set(x, 1, z, Blocks.POLISHED_ANDESITE);
                if (broken) {
                    p.set(x + 1, 0, z + 1, Painter.slab(Blocks.STONE_BRICK_SLAB, false));
                    p.set(x - 1, 0, z - 1, Blocks.POLISHED_ANDESITE);
                    p.set(x, 1, z, Painter.slab(Blocks.POLISHED_ANDESITE_SLAB, false));
                    continue;
                }
                p.lantern(x, 2, z, false);
                p.set(x, 3, z, Painter.slab(Blocks.STONE_BRICK_SLAB, false));
            }
    }

    /**
     * The hooded statue [CANON panel: a tall robed, hooded figure by the road, taller than two men]: a pedestal, the
     * robe's hem spreading over it, the sleeves falling to hands folded at the chest, broad shoulders, and a deep hood
     * whose cowl overhangs a face lost in shadow. The hood is a darker stone than the robe [INTERPRETATION: the manga's
     * panel is inked; the weathering darkens it]. It looks across the way.
     */
    static void statue(B b) {
        Painter p = b.p;
        Block robe = Blocks.POLISHED_ANDESITE, hood = Blocks.POLISHED_DEEPSLATE;
        p.fill(SX - 2, 0, SZ - 2, SX + 2, 1, SZ + 2, Blocks.STONE_BRICKS);
        for (int dz = -2; dz <= 2; dz++)
            for (int dx = -2; dx <= 2; dx++)
                if (Math.floorMod(b.h(SX + dx, 1, SZ + dz), 4) == 0) p.set(SX + dx, 1, SZ + dz, Blocks.MOSSY_STONE_BRICKS);
        p.fill(SX - 2, 2, SZ - 2, SX + 2, 2, SZ + 2, Blocks.POLISHED_ANDESITE);
        // The hem: five across, sloping in to the body.
        for (int dz = -2; dz <= 2; dz++)
            for (int dx = -2; dx <= 2; dx++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                p.set(SX + dx, 3, SZ + dz, robe);
                boolean rim = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                Direction in = Math.abs(dx) == 2 ? (dx < 0 ? E : W) : (dz < 0 ? S : N);
                p.set(SX + dx, 4, SZ + dz, rim ? Painter.stair(Blocks.POLISHED_ANDESITE_STAIRS, in, false) : robe.defaultBlockState());
            }
        // The body, a fold down its front.
        p.fill(SX - 1, 5, SZ - 1, SX + 1, 10, SZ + 1, robe);
        p.fill(SX - 1, 4, SZ, SX - 1, 7, SZ, Blocks.STONE_BRICKS);
        // The sleeves hang at its sides; the forearms fold across the chest.
        for (int dz : new int[]{-2, 2}) {
            Direction in = dz < 0 ? S : N;
            p.set(SX - 1, 7, SZ + dz, Painter.stair(Blocks.POLISHED_ANDESITE_STAIRS, in, true));
            p.fill(SX - 1, 8, SZ + dz, SX, 9, SZ + dz, robe);
            p.set(SX + 1, 9, SZ + dz, robe);
            // The shoulders slope up to the neck.
            p.fill(SX - 1, 10, SZ + dz, SX + 1, 10, SZ + dz, Painter.stair(Blocks.POLISHED_ANDESITE_STAIRS, in, false));
        }
        p.fill(SX - 2, 8, SZ - 1, SX - 2, 8, SZ + 1, Painter.stair(Blocks.POLISHED_ANDESITE_STAIRS, E, true));
        // The hood: deeper than the head, draped down the back, its cowl overhanging the face.
        p.fill(SX - 1, 11, SZ - 1, SX + 1, 14, SZ + 1, hood);
        p.fill(SX + 2, 10, SZ, SX + 2, 12, SZ, hood);
        p.set(SX + 2, 13, SZ, Painter.stair(Blocks.POLISHED_DEEPSLATE_STAIRS, W, false));
        p.fill(SX - 2, 14, SZ - 1, SX - 2, 14, SZ + 1, Painter.stair(Blocks.POLISHED_DEEPSLATE_STAIRS, E, true));
        p.fill(SX - 1, 12, SZ, SX - 1, 13, SZ, Blocks.AIR);
        p.fill(SX, 12, SZ, SX, 13, SZ, Blocks.POLISHED_BLACKSTONE);
        p.set(SX, 15, SZ, hood);
        p.set(SX - 1, 15, SZ, Painter.stair(Blocks.POLISHED_DEEPSLATE_STAIRS, E, false));
        p.set(SX + 1, 15, SZ, Painter.stair(Blocks.POLISHED_DEEPSLATE_STAIRS, W, false));
        p.set(SX, 15, SZ - 1, Painter.stair(Blocks.POLISHED_DEEPSLATE_STAIRS, S, false));
        p.set(SX, 15, SZ + 1, Painter.stair(Blocks.POLISHED_DEEPSLATE_STAIRS, N, false));
        p.set(SX, 16, SZ, Painter.slab(Blocks.POLISHED_DEEPSLATE_SLAB, false));
        // Offerings on the pedestal's corners.
        p.set(SX - 2, 3, SZ - 2, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3));
        p.set(SX - 2, 3, SZ + 2, Blocks.FLOWER_POT);
        p.set(SX + 2, 3, SZ - 2, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 1));
        p.probe("statue", SX - 3, 0, SZ);
    }

    /**
     * The pagoda [CANON panel: five roofs rising behind the gates on the right]: a stone platform, five storeys
     * stepping in, each under a tiled eave, and the spire. The ground storey is a shrine room, its door on the way
     * [RECON], a few eave tiles gone.
     */
    static void pagoda(B b) {
        Painter p = b.p;
        p.fill(PX - 4, 0, PZ - 4, PX + 4, 0, PZ + 4, Blocks.STONE_BRICKS);
        int[] radius = {3, 3, 2, 2, 1};
        int base = 1;
        for (int k = 0; k < radius.length; k++) {
            int r = radius[k];
            // The storey: plank walls, posts at the corners.
            for (int y = base; y <= base + 1; y++)
                for (int dz = -r; dz <= r; dz++)
                    for (int dx = -r; dx <= r; dx++) {
                        boolean wall = Math.abs(dx) == r || Math.abs(dz) == r;
                        boolean corner = Math.abs(dx) == r && Math.abs(dz) == r;
                        p.set(PX + dx, y, PZ + dz, !wall ? (k == 0 ? Blocks.AIR.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState())
                                : corner ? Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Y) : Blocks.DARK_OAK_PLANKS.defaultBlockState());
                    }
            // A slit on each face above the ground storey.
            if (k > 0) {
                p.set(PX - r, base + 1, PZ, Blocks.IRON_BARS);
                p.set(PX + r, base + 1, PZ, Blocks.IRON_BARS);
                p.set(PX, base + 1, PZ - r, Blocks.IRON_BARS);
                p.set(PX, base + 1, PZ + r, Blocks.IRON_BARS);
            }
            // The eave: a ring of tiles sloping out a block past the wall, the roof flat inside it.
            int ey = base + 2, er = r + 1;
            for (int dz = -er; dz <= er; dz++)
                for (int dx = -er; dx <= er; dx++) {
                    boolean ring = Math.abs(dx) == er || Math.abs(dz) == er;
                    if (!ring) {
                        p.set(PX + dx, ey, PZ + dz, Painter.slab(Blocks.DEEPSLATE_TILE_SLAB, false));
                        continue;
                    }
                    if (Math.floorMod(b.h(PX + dx, ey, PZ + dz), 11) == 0) continue;
                    Direction in = Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? W : E) : (dz > 0 ? N : S);
                    p.set(PX + dx, ey, PZ + dz, Painter.stair(Blocks.DEEPSLATE_TILE_STAIRS, in, false));
                }
            base += 3;
        }
        // The spire.
        p.set(PX, base, PZ, Blocks.POLISHED_BLACKSTONE_WALL);
        p.fill(PX, base + 1, PZ, PX, base + 4, PZ, Blocks.CHAIN);
        p.set(PX, base + 5, PZ, Blocks.LIGHTNING_ROD);
        // The shrine room: its door on the way, an altar at the back, candles, a lamp.
        p.door(PX - 3, 1, PZ, Blocks.DARK_OAK_DOOR, W, false);
        p.set(PX - 4, 0, PZ, Painter.stair(Blocks.STONE_BRICK_STAIRS, E, false));
        p.fill(PX + 2, 1, PZ - 1, PX + 2, 1, PZ + 1, Painter.slab(Blocks.DARK_OAK_SLAB, true));
        p.set(PX + 2, 2, PZ, Blocks.DECORATED_POT);
        p.set(PX + 2, 2, PZ - 1, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 4).setValue(BlockStateProperties.LIT, true));
        p.set(PX + 2, 2, PZ + 1, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 4));
        p.lantern(PX, 2, PZ, true);
        p.set(PX - 2, 1, PZ + 2, Blocks.BARREL);
        p.probe("pagoda", PX - 5, 0, PZ);
    }

    // ------------------------------------------------------------------------------------------------- the shacks

    /**
     * The estate agent's [CANON panel: a shuttered front daubed with paint, a tall board reading 不動産, the heads lying
     * in the street in front]: a shack of sheet and planks, its shutter down, the town's slogan pasted up beside it.
     */
    static void estateAgent(B b) {
        Painter p = b.p;
        int x0 = 1, x1 = 7, z0 = 10, z1 = 16;
        p.walls(x0, z0, x1, z1, 0, 3, HoleKit.mod(ModBlocks.RUSTED_INDUSTRIAL_SHEET));
        p.fill(x0 + 1, 0, z0 + 1, x1 - 1, 3, z1 - 1, Blocks.AIR);
        p.fill(x0, 4, z0, x1, 4, z1, Painter.slab(Blocks.DARK_OAK_SLAB, false));
        p.fill(x0 + 1, -1, z0 + 1, x1 - 1, -1, z1 - 1, Blocks.SPRUCE_PLANKS);
        // The shutter, galvanized and sprayed over.
        p.fill(x1, 0, z0 + 2, x1, 2, z1 - 2, HoleKit.mod(ModBlocks.GALVANIZED_PLATING));
        p.set(x1, 1, z0 + 3, Blocks.LIME_CONCRETE);
        p.set(x1, 1, z0 + 4, Blocks.MAGENTA_CONCRETE);
        p.fill(x1, 3, z0 + 2, x1, 3, z1 - 2, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z));
        // The tall board, and the slogan.
        p.fill(x1 + 1, 0, z0, x1 + 1, 4, z0, Blocks.SPRUCE_PLANKS);
        p.sign(x1 + 2, 3, z0, Blocks.SPRUCE_WALL_SIGN, E, "", "不動産", "estate agent", "");
        p.sign(x1 + 1, 2, z1 - 1, Blocks.SPRUCE_WALL_SIGN, E, "住めば都の", "右ホール", "ナイス衝撃", "");
        p.sign(x1 + 1, 1, z1 - 1, Blocks.SPRUCE_WALL_SIGN, E, "", "rooms", "for rent", "");
        // The heads in the street, and what they lay in.
        int[][] heads = {{10, 12, 3}, {11, 14, 11}, {9, 15, 7}};
        for (int[] h : heads) {
            p.set(h[0], -1, h[1], Blocks.MUD);
            p.set(h[0], 0, h[1], (h == heads[1] ? Blocks.SKELETON_SKULL : Blocks.ZOMBIE_HEAD).defaultBlockState()
                    .setValue(BlockStateProperties.ROTATION_16, h[2]));
        }
        p.set(10, -1, 13, Blocks.PACKED_MUD);
        // Inside: a desk, a chair, the keys.
        p.set(x0 + 2, 0, z0 + 2, Painter.slab(Blocks.SPRUCE_SLAB, true));
        p.set(x0 + 2, 0, z0 + 3, Painter.stair(Blocks.SPRUCE_STAIRS, E, false));
        p.door(x0 + 3, 0, z1, Blocks.SPRUCE_DOOR, S, false);
        p.lantern(x0 + 3, 3, z0 + 3, true);
        p.probe("estate", x1 + 2, 0, z0 + 3);
    }

    /**
     * The tent booth [CANON: Migimaru's camp site lets tents, 貸テント, from a booth marked 受付]: a plank booth with a
     * counter onto the way, its banner, a cook-pot over a fire, folded tents and stools.
     */
    static void tentBooth(B b) {
        Painter p = b.p;
        int x0 = 2, x1 = 7, z0 = 21, z1 = 26;
        p.walls(x0, z0, x1, z1, 0, 2, Blocks.SPRUCE_PLANKS.defaultBlockState());
        p.fill(x0 + 1, 0, z0 + 1, x1 - 1, 2, z1 - 1, Blocks.AIR);
        p.fill(x0 - 1, 3, z0 - 1, x1 + 1, 3, z1 + 1, Painter.slab(Blocks.SPRUCE_SLAB, false));
        p.fill(x0, 3, z0, x1, 3, z1, HoleKit.mod(ModBlocks.RUSTED_INDUSTRIAL_SHEET));
        // The counter window onto the way.
        p.fill(x1, 1, z0 + 2, x1, 2, z1 - 2, Blocks.AIR);
        p.fill(x1, 1, z0 + 2, x1, 1, z1 - 2, Painter.slab(Blocks.SPRUCE_SLAB, true));
        p.sign(x1 + 1, 2, z0 + 1, Blocks.SPRUCE_WALL_SIGN, E, "", "受付", "貸テント", "tents to let");
        p.banner(x1 + 1, 2, z1 - 1, Blocks.WHITE_WALL_BANNER, E, "stripe_center", "black", "border", "gray");
        p.door(x0 + 2, 0, z0, Blocks.SPRUCE_DOOR, N, false);
        p.set(x0 + 1, 0, z1 - 1, Blocks.WHITE_WOOL);
        p.set(x0 + 1, 1, z1 - 1, Blocks.LIGHT_GRAY_WOOL);
        p.set(x0 + 2, 0, z1 - 1, Blocks.WHITE_WOOL);
        // The fire outside.
        HoleKit.campfire(b, 5, 0, 30, true);
        p.set(5, 1, 30, Blocks.AIR);
        p.set(4, 0, 30, Blocks.CAULDRON);
        HoleKit.stool(b, 6, 0, 31);
        HoleKit.stool(b, 4, 0, 32);
        p.probe("tents", x1 + 2, 0, z0 + 3);
    }

    /** The drugstore's board on posts at the street [CANON panel: ドラッグストア 薬師如来]. */
    static void drugstore(B b) {
        Painter p = b.p;
        int z = 2;
        p.fill(31, 0, z, 31, 8, z, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Y));
        p.fill(37, 0, z, 37, 8, z, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Y));
        p.fill(32, 5, z, 36, 8, z, Blocks.WHITE_TERRACOTTA);
        p.fill(32, 4, z, 36, 4, z, Painter.slab(Blocks.DARK_OAK_SLAB, true));
        p.fill(31, 9, z, 37, 9, z, Painter.slab(Blocks.DARK_OAK_SLAB, false));
        p.fill(32, 7, z, 36, 7, z, Blocks.RED_TERRACOTTA);
        // One strip of pale boards under the band, so the lettering reads as a line and not as two dark eyes.
        p.sign(33, 6, z - 1, Blocks.BIRCH_WALL_SIGN, N, "", "ドラッグ", "", "");
        p.sign(34, 6, z - 1, Blocks.BIRCH_WALL_SIGN, N, "", "ストア", "drugs", "");
        p.sign(35, 6, z - 1, Blocks.BIRCH_WALL_SIGN, N, "", "薬師如来", "", "");
        p.lantern(34, 3, z, true);
    }
}
