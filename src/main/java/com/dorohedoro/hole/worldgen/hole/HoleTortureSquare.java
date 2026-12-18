package com.dorohedoro.hole.worldgen.hole;

import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.world.HungCorpseBlock;
import com.dorohedoro.hole.worldgen.city.Canvas;
import com.dorohedoro.hole.worldgen.city.CanvasSink;
import com.dorohedoro.hole.worldgen.city.CityPlan;
import com.dorohedoro.hole.worldgen.city.CityTerrain40;
import com.dorohedoro.hole.worldgen.city.Lot;
import com.dorohedoro.hole.worldgen.hole.HoleKit.B;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import com.dorohedoro.hole.worldgen.sorcerer.TownFrame;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;

import static com.dorohedoro.hole.worldgen.hole.HoleKit.E;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.N;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.S;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.W;

/**
 * The Torture Square [CANON: the Hole Militia's public torture ground, where they tortured and killed Magic Users]. Since
 * Shin wiped the Militia out it has been a baseball field [CANON], where Dr. Vaux's Worms and the Hole clinic's Sharks
 * play their yearly grudge match [CANON], never finished. Drawn from the wiki's account and the anime's match (season 1,
 * episode 7):
 * <ul>
 *   <li>[CANON] a patched-up fence of scrap wood and metal, with spikes and the corpses of executed sorcerers, round the
 *       whole square; the old corpses still hang there as a reminder;</li>
 *   <li>[CANON] the field is irregular, with chasms of water all over it;</li>
 *   <li>[CANON anime] a graffiti-covered wall behind home plate; dugouts with a concrete front; cables, torn chain-link
 *       and scrap strung over the field.</li>
 * </ul>
 * The diamond's size, the bleachers, the scoreboard on the old gallows, the stakes and the lamps are [RECON]. The frame is
 * drawn as seen from the street: x = 0 is the viewer's left ({@link Painter#mirrored}); home plate is near the street.
 */
public final class HoleTortureSquare {
    private HoleTortureSquare() {}

    /** The lot the city carves for the square: the frame is two less each way. */
    public static final int LOT_W = 55, LOT_D = 51;

    public static boolean fits(int w, int d) {
        return w == LOT_W - 2 && d == LOT_D - 2;
    }

    /** The fence's line: a block in from the frame's edge, so corpses can hang on its outer face too. */
    public static final int FX0 = 1, FX1 = 51, FZ0 = 1, FZ1 = 47, MID = 26;
    /** Home plate and the bases, a 45-degree diamond with the mound at its middle; base to base about thirteen. */
    public static final int HOME_Z = 11, R = 9, MOUND_Z = HOME_Z + R;
    /** The backstop behind home plate, and the bleachers stepping up from it to the street fence. */
    public static final int BACKSTOP_Z = 6, BX0 = 16, BX1 = 36;
    /** The dugouts: Worms on the third-base side (the viewer's left), Sharks on the first-base side. */
    public static final int DZ0 = 8, DZ1 = 11, LD0 = 5, LD1 = 13, RD0 = 39, RD1 = 47;
    /** The gates in the street fence. */
    public static final int LG = 7, RG = 44;
    /** The scoreboard on the old gallows at the back of the outfield. */
    public static final int SB0 = 20, SB1 = 32;

    public static void paint(Canvas c, CityPlan plan, TownFrame frame, Lot lot) {
        Painter p = Painter.mirrored(frame, CityPlan.GROUND_Y, lot.hash(), new CanvasSink(c));
        // The street slopes along a lot this wide: how far it stands above (or below) the lot's grade at each gate.
        int[] rise = new int[2];
        if (plan.settings.terrainRelief()) {
            int grade = CityTerrain40.frontageOffset(plan, lot.rect());
            for (int i = 0; i < 2; i++) {
                int g = i == 0 ? LG : RG;
                int x = frame.worldX(frame.w() - 1 - g, 0), x2 = frame.worldX(frame.w() - 2 - g, 0);
                int street = Math.max(CityTerrain40.offset(plan, x, lot.rect().z1() + 1), CityTerrain40.offset(plan, x2, lot.rect().z1() + 1));
                rise[i] = Math.max(-4, Math.min(4, street - grade));
            }
        }
        build(new B(p, palette(), lot.hash()), rise);
    }

    static HoleKit.Palette palette() {
        return new HoleKit.Palette("square", Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState(),
                Blocks.DARK_OAK_PLANKS.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState(),
                Blocks.DARK_OAK_PLANKS.defaultBlockState(), Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_FENCE,
                Blocks.GLASS_PANE, Blocks.SPRUCE_DOOR, Blocks.COARSE_DIRT, Blocks.SPRUCE_STAIRS);
    }

    static void build(B b, int[] rise) {
        ground(b);
        diamond(b);
        chasms(b);
        bumps(b);
        fence(b);
        gates(b, rise);
        backstop(b);
        bleachers(b);
        dugout(b, LD0, LD1, true);
        dugout(b, RD0, RD1, false);
        gallows(b);
        stakes(b);
        overhead(b);
        litter(b);
        corpses(b);
        b.p.probe("home", MID, 0, HOME_Z + 2);
    }

    // ------------------------------------------------------------------------------------------------- the ground

    /** Manhattan distance from the mound: the diamond's own measure. */
    static int fromMound(int x, int z) {
        return Math.abs(x - MID) + Math.abs(z - MOUND_Z);
    }

    /** Fair territory: between the foul lines, ahead of home plate. */
    static boolean fair(int x, int z) {
        return z - HOME_Z >= Math.abs(x - MID);
    }

    /**
     * The ground: worn grass and dirt in patches over the outfield, bare dirt in foul ground and round the gates, all
     * of it on a bed of dirt deep enough to hold the water in the chasms.
     */
    static void ground(B b) {
        Painter p = b.p;
        p.air(0, 0, 0, b.w - 1, 16, b.d - 1);
        p.fill(0, -4, 0, b.w - 1, -2, b.d - 1, Blocks.DIRT);
        BlockState[] grass = {Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.GRASS_BLOCK.defaultBlockState(),
                Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState(), Blocks.DIRT.defaultBlockState(),
                Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.ROOTED_DIRT.defaultBlockState()};
        BlockState[] bare = {Blocks.COARSE_DIRT.defaultBlockState(), Blocks.DIRT.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState(),
                Blocks.PACKED_MUD.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState()};
        for (int z = 0; z < b.d; z++)
            for (int x = 0; x < b.w; x++) {
                // Grass in clumps (a coarse hash over 2x2 cells), so the wear reads as patches and not as noise.
                long clump = b.h(x >> 1, -9, z >> 1);
                boolean field = fair(x, z) && z > HOME_Z + 2 || Math.floorMod(clump, 3) == 0;
                boolean edge = x <= FX0 + 1 || x >= FX1 - 1 || z <= FZ0 + 1 || z >= FZ1 - 1;
                BlockState[] g = field && !edge ? grass : bare;
                int pick = (int) Math.floorMod(field ? clump ^ b.h(x, -1, z) >>> 3 : b.h(x, -1, z), g.length);
                p.set(x, -1, z, g[pick]);
            }
    }

    /**
     * The diamond: the infield's skin of dirt, grass inside the base paths, the mound, chalk foul lines out to the fence,
     * the bases and home plate, the batters' boxes and the on-deck circles.
     */
    static void diamond(B b) {
        Painter p = b.p;
        for (int z = HOME_Z - 3; z <= MOUND_Z + R + 3; z++)
            for (int x = MID - R - 3; x <= MID + R + 3; x++) {
                int m = fromMound(x, z);
                if (m > R + 2) continue;
                boolean infieldGrass = m <= R - 3;
                p.set(x, -1, z, infieldGrass ? Blocks.GRASS_BLOCK.defaultBlockState()
                        : Math.floorMod(b.h(x, -1, z), 7) == 0 ? Blocks.PACKED_MUD.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState());
            }
        // The arc of dirt round home plate.
        for (int z = HOME_Z - 3; z <= HOME_Z + 3; z++)
            for (int x = MID - 3; x <= MID + 3; x++)
                if ((x - MID) * (x - MID) + (z - HOME_Z) * (z - HOME_Z) <= 10) p.set(x, -1, z, Blocks.COARSE_DIRT);
        // The mound: a ring of packed dirt, the rubber at its crown.
        for (int dz = -1; dz <= 1; dz++)
            for (int dx = -1; dx <= 1; dx++) p.set(MID + dx, -1, MOUND_Z + dz, Blocks.PACKED_MUD);
        p.set(MID, -1, MOUND_Z, Blocks.CALCITE);
        p.set(MID, 0, MOUND_Z, Blocks.WHITE_CARPET);
        // The foul lines in chalk, from home plate to the fence.
        for (int k = 1; ; k++) {
            int z = HOME_Z + k;
            if (z >= FZ1 || MID - k <= FX0 || MID + k >= FX1) break;
            p.set(MID - k, -1, z, Blocks.CALCITE);
            p.set(MID + k, -1, z, Blocks.CALCITE);
        }
        // The batters' boxes either side of the plate, chalked.
        for (int z = HOME_Z - 1; z <= HOME_Z + 1; z++) {
            p.set(MID - 2, -1, z, Blocks.CALCITE);
            p.set(MID + 2, -1, z, Blocks.CALCITE);
        }
        // Home plate and the bags.
        p.set(MID, 0, HOME_Z, Blocks.WHITE_CARPET);
        p.set(MID + R, 0, MOUND_Z, Blocks.WHITE_CARPET);
        p.set(MID, 0, MOUND_Z + R, Blocks.WHITE_CARPET);
        p.set(MID - R, 0, MOUND_Z, Blocks.WHITE_CARPET);
        // The on-deck circles, in front of each dugout.
        for (int[] c : new int[][]{{MID - 8, HOME_Z + 1}, {MID + 8, HOME_Z + 1}})
            for (int dz = -1; dz <= 1; dz++)
                for (int dx = -1; dx <= 1; dx++)
                    if (dx != 0 || dz != 0) p.set(c[0] + dx, -1, c[1] + dz, Blocks.PACKED_MUD);
    }

    /**
     * The chasms of water [CANON: "chasms of water all over it"]: cracks a block or two wide that wander across the
     * outfield and foul ground, a drop of a block to the water, two deep, mud under it. None reaches the infield's skin.
     */
    static void chasms(B b) {
        Painter p = b.p;
        int[][] starts = {{8, 24}, {44, 26}, {14, 38}, {36, 40}, {24, 44}, {3, 40}, {48, 18}};
        for (int[] s : starts) {
            double x = s[0] + b.r.nextInt(3) - 1, z = s[1] + b.r.nextInt(3) - 1;
            double angle = b.r.nextDouble() * Math.PI * 2;
            int length = 6 + b.r.nextInt(9);
            for (int i = 0; i < length; i++) {
                int cx = (int) Math.round(x), cz = (int) Math.round(z);
                crack(b, cx, cz);
                if (b.r.nextInt(3) == 0) crack(b, cx + (b.r.nextInt(2) == 0 ? 1 : 0), cz + (b.r.nextInt(2) == 0 ? 1 : -1));
                angle += (b.r.nextDouble() - 0.5) * 0.9;
                x += Math.cos(angle);
                z += Math.sin(angle);
            }
        }
        // Pools where the cracks gather, under the fence's corners.
        for (int[] c : new int[][]{{4, 44}, {48, 44}})
            for (int dz = -1; dz <= 1; dz++)
                for (int dx = -1; dx <= 1; dx++)
                    if (Math.abs(dx) + Math.abs(dz) < 2) crack(b, c[0] + dx, c[1] + dz);
        p.probe("chasms", 8, 0, 24);
    }

    /** One cell of a chasm, unless it falls on the infield, the fence, the gallows or a walkway. */
    static void crack(B b, int x, int z) {
        if (x <= FX0 || x >= FX1 || z <= DZ1 + 1 || z >= FZ1) return;
        if (fromMound(x, z) <= R + 4) return;
        if (x >= SB0 - 1 && x <= SB1 + 1 && z >= FZ1 - 3) return;
        Painter p = b.p;
        p.air(x, -1, z, x, -1, z);
        p.set(x, -2, z, Blocks.WATER);
        p.set(x, -3, z, Blocks.WATER);
        p.set(x, -4, z, Blocks.MUD);
    }

    /** The irregular ground [CANON]: low humps of dirt and a few things half buried in the outfield. */
    static void bumps(B b) {
        Painter p = b.p;
        for (int i = 0; i < 14; i++) {
            int x = FX0 + 3 + b.r.nextInt(FX1 - FX0 - 5), z = MOUND_Z + R + 3 + b.r.nextInt(FZ1 - (MOUND_Z + R + 3) - 3);
            if (fromMound(x, z) <= R + 4 || x >= SB0 - 1 && x <= SB1 + 1 && z >= FZ1 - 3) continue;
            BlockState under = p.get(x, -1, z);
            if (under.isAir() || !under.getFluidState().isEmpty()) continue;
            BlockState top = switch (b.r.nextInt(5)) {
                case 0 -> Painter.slab(Blocks.MUD_BRICK_SLAB, false);
                case 1 -> Blocks.COARSE_DIRT.defaultBlockState();
                case 2 -> Blocks.ROOTED_DIRT.defaultBlockState();
                case 3 -> HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, false, false);
                default -> Blocks.DEAD_BUSH.defaultBlockState();
            };
            if (top.is(Blocks.DEAD_BUSH)) p.set(x, -1, z, Blocks.COARSE_DIRT);
            p.set(x, 0, z, top);
        }
    }

    // -------------------------------------------------------------------------------------------------- the fence

    /**
     * The fence [CANON: "a patched-up fence constructed of scraps of wood and metal, featuring spikes"]: panels three or
     * four wide of planks, rusted sheet, galvanized sheet, iron bars and old doors, each its own height, between posts of
     * dark timber, with spikes along the top. Higher behind the bleachers.
     */
    static void fence(B b) {
        Painter p = b.p;
        int panel = 0;
        // Walk the ring: the street side, the right side, the back, the left side.
        java.util.List<int[]> ring = new java.util.ArrayList<>();
        for (int x = FX0; x <= FX1; x++) ring.add(new int[]{x, FZ0});
        for (int z = FZ0 + 1; z <= FZ1; z++) ring.add(new int[]{FX1, z});
        for (int x = FX1 - 1; x >= FX0; x--) ring.add(new int[]{x, FZ1});
        for (int z = FZ1 - 1; z > FZ0; z--) ring.add(new int[]{FX0, z});
        int left = 0;
        BlockState face = null;
        int height = 0;
        for (int[] c : ring) {
            int x = c[0], z = c[1];
            boolean corner = (x == FX0 || x == FX1) && (z == FZ0 || z == FZ1);
            if (left == 0 || corner) {
                // A post, and a new panel after it.
                height = 4 + b.r.nextInt(2);
                if (z == FZ0 && x >= BX0 - 1 && x <= BX1 + 1) height = 8;
                p.fill(x, 0, z, x, height, z, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Y));
                spike(b, x, height + 1, z);
                left = 3 + b.r.nextInt(2);
                face = panel(b, panel++);
                continue;
            }
            left--;
            for (int y = 0; y < height; y++) {
                BlockState s = face;
                // Patches: a stretch of one panel mended with another stuff.
                if (Math.floorMod(b.h(x, y, z), 9) == 0) s = panel(b, panel + 3);
                p.set(x, y, z, s);
            }
            // A rail along the top, and spikes on it.
            p.set(x, height, z, Blocks.DARK_OAK_FENCE);
            if (Math.floorMod(b.h(x, 99, z), 3) != 0) spike(b, x, height + 1, z);
        }
        p.probe("fence", FX0, 0, MOUND_Z);
    }

    /** The stuff of one panel of the fence. */
    static BlockState panel(B b, int n) {
        long h = b.h(n, 7, 7);
        return switch ((int) Math.floorMod(h, 9)) {
            case 0, 1 -> Blocks.SPRUCE_PLANKS.defaultBlockState();
            case 2 -> HoleKit.mod(ModBlocks.RUSTED_PLATING);
            case 3 -> HoleKit.mod(ModBlocks.RUSTED_INDUSTRIAL_SHEET);
            case 4 -> HoleKit.mod(ModBlocks.GALVANIZED_PLATING);
            case 5 -> Blocks.DARK_OAK_PLANKS.defaultBlockState();
            case 6 -> Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState();
            case 7 -> Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState();
            default -> Blocks.WAXED_WEATHERED_COPPER.defaultBlockState();
        };
    }

    /** A spike on top of the fence: an iron point, a copper rod or a stone tooth. */
    static void spike(B b, int x, int y, int z) {
        BlockState s = switch ((int) Math.floorMod(b.h(x, y, z), 4)) {
            case 0 -> Blocks.LIGHTNING_ROD.defaultBlockState();
            case 1 -> Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.UP)
                    .setValue(BlockStateProperties.DRIPSTONE_THICKNESS, DripstoneThickness.TIP);
            case 2 -> Blocks.IRON_BARS.defaultBlockState();
            default -> Blocks.END_ROD.defaultBlockState();
        };
        b.p.set(x, y, z, s);
    }

    /**
     * The gates in the street fence: two leaves standing open, a lintel over them, the square's name on it. Where the
     * street runs above or below the lot's grade at a gate, the way in steps up or down to it: a cut with steps, or a
     * timber-sided ramp.
     */
    static void gates(B b, int[] rise) {
        Painter p = b.p;
        for (int i = 0; i < 2; i++) {
            int g = i == 0 ? LG : RG, n = rise[i], steps = Math.abs(n), sign = Integer.signum(n);
            // The approach: z = 0 and the lot's edge before it at the street's level, a block nearer the lot's grade
            // each row in.
            if (steps > 0)
                for (int x = g; x <= g + 1; x++) {
                    p.fill(x, Math.min(n, 0) - 2, FZ0 - 2, x, n - 1, FZ0 - 2, Blocks.DIRT);
                    p.set(x, n - 1, FZ0 - 2, Blocks.PACKED_MUD);
                    p.air(x, n, FZ0 - 2, x, Math.max(n, 0) + 2, FZ0 - 2);
                }
            for (int j = 0; j < steps; j++) {
                int z = FZ0 - 1 + j, s = n - sign * j;
                for (int x = g; x <= g + 1; x++) {
                    p.fill(x, Math.min(s, 0) - 2, z, x, s - 1, z, Blocks.DIRT);
                    p.set(x, s - 1, z, j == 0 ? Blocks.PACKED_MUD.defaultBlockState()
                            : Painter.stair(Blocks.SPRUCE_STAIRS, n > 0 ? N : S, false));
                    p.air(x, s, z, x, Math.max(s, 0) + 2, z);
                }
                // A raised ramp inside the fence is sided in planks.
                if (n > 0 && z > FZ0)
                    for (int x : new int[]{g - 1, g + 2}) p.fill(x, 0, z, x, s - 1, z, Blocks.SPRUCE_PLANKS);
            }
            int at = steps > 1 ? n - sign : 0, lintel = Math.max(3, at + 3);
            p.air(g, at, FZ0, g + 1, at + 2, FZ0);
            for (int x = g; x <= g + 1; x++)
                p.set(x, at, FZ0, Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, S)
                        .setValue(BlockStateProperties.OPEN, true));
            p.fill(g - 1, lintel, FZ0, g + 2, lintel, FZ0, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.X));
            for (int x : new int[]{g - 1, g + 2}) {
                p.fill(x, Math.min(at, 0), FZ0, x, lintel + 1, FZ0, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Y));
                p.lantern(x, lintel + 2, FZ0, false);
            }
            if (lintel > 3) p.air(g, 4, FZ0, g + 1, lintel - 1, FZ0);
            if (i == 0) {
                p.sign(g, lintel, FZ0 - 1, Blocks.DARK_OAK_WALL_SIGN, N, "", "TORTURE", "SQUARE", "");
                p.sign(g + 1, lintel, FZ0 - 1, Blocks.DARK_OAK_WALL_SIGN, N, "", "BASEBALL", "野球場", "");
                p.sign(g, lintel, FZ0 + 1, Blocks.DARK_OAK_WALL_SIGN, S, "", "EXIT", "", "");
            } else {
                p.sign(g, lintel, FZ0 - 1, Blocks.DARK_OAK_WALL_SIGN, N, "", "WORMS", "vs", "SHARKS");
                p.sign(g + 1, lintel, FZ0 - 1, Blocks.DARK_OAK_WALL_SIGN, N, "", "NO MAGIC", "ON THE", "FIELD");
                p.sign(g + 1, lintel, FZ0 + 1, Blocks.DARK_OAK_WALL_SIGN, S, "", "EXIT", "", "");
            }
        }
        p.probe("gate", LG, 0, FZ0 + 1);
    }

    // ---------------------------------------------------------------------------------------------- behind the plate

    /**
     * The backstop [CANON anime: the wall behind the batter is covered in graffiti]: a wall of concrete three high,
     * sprayed over in tags, each its own colour, ragged at the edges and dripping, the glazed blocks the spray's sheen,
     * a dark shadow on one side; chain-link on posts above it.
     */
    static void backstop(B b) {
        Painter p = b.p;
        int z = BACKSTOP_Z;
        p.fill(BX0, 0, z, BX1, 2, z, Blocks.GRAY_CONCRETE);
        // Old paint rolled over in a lighter grey.
        for (int x = BX0; x <= BX1; x++)
            for (int y = 0; y <= 2; y++)
                if (Math.floorMod(b.h(x, y, z), 7) == 0) p.set(x, y, z, Blocks.LIGHT_GRAY_CONCRETE);
        Block[][] paint = {
                {Blocks.PINK_CONCRETE, Blocks.PINK_GLAZED_TERRACOTTA}, {Blocks.LIME_CONCRETE, Blocks.LIME_GLAZED_TERRACOTTA},
                {Blocks.CYAN_CONCRETE, Blocks.CYAN_GLAZED_TERRACOTTA}, {Blocks.YELLOW_CONCRETE, Blocks.YELLOW_GLAZED_TERRACOTTA},
                {Blocks.ORANGE_CONCRETE, Blocks.ORANGE_GLAZED_TERRACOTTA}, {Blocks.MAGENTA_CONCRETE, Blocks.MAGENTA_GLAZED_TERRACOTTA},
                {Blocks.LIGHT_BLUE_CONCRETE, Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA}, {Blocks.WHITE_CONCRETE, Blocks.WHITE_GLAZED_TERRACOTTA}};
        Direction[] turns = {N, E, S, W};
        int x = BX0 + b.r.nextInt(2), last = -1;
        while (x <= BX1 - 1) {
            int len = 2 + b.r.nextInt(4), c;
            do c = b.r.nextInt(paint.length); while (c == last);
            last = c;
            boolean hang = b.r.nextInt(3) == 0;
            for (int xx = x; xx <= Math.min(BX1, x + len - 1); xx++) {
                // A ragged stroke: each column its own height, standing on the ground or hanging from the top.
                int h = 1 + b.r.nextInt(3), y0 = hang ? 3 - h : 0;
                for (int y = y0; y < y0 + h; y++)
                    p.set(xx, y, z, b.r.nextInt(5) == 0
                            ? paint[c][1].defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, turns[b.r.nextInt(4)])
                            : paint[c][0].defaultBlockState());
            }
            // The shadow on its right.
            int sx = x + len;
            if (sx <= BX1 && b.r.nextInt(2) == 0) p.set(sx, b.r.nextInt(3), z, Blocks.BLACK_CONCRETE);
            x += len + 1 + b.r.nextInt(3);
        }
        // Chain-link on posts, four high, over the wall.
        for (int xx = BX0; xx <= BX1; xx++) {
            boolean post = (xx - BX0) % 5 == 0 || xx == BX1;
            for (int y = 3; y <= 6; y++) p.set(xx, y, z, post ? Blocks.DARK_OAK_FENCE.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState());
            p.set(xx, 7, z, post ? Blocks.DARK_OAK_FENCE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        // A tear in the netting.
        p.air(BX0 + 7, 5, z, BX0 + 8, 6, z);
        p.set(BX0 + 9, 6, z, Blocks.AIR);
    }

    /**
     * The bleachers [RECON]: four rows of seats stepping up from the backstop to the high street fence, on timber
     * frames, a stair up each end.
     */
    static void bleachers(B b) {
        Painter p = b.p;
        for (int z = FZ0 + 1; z <= BACKSTOP_Z - 1; z++) {
            int y = BACKSTOP_Z + 1 - z;
            for (int x = BX0; x <= BX1; x++) {
                p.set(x, y, z, Painter.stair(Blocks.SPRUCE_STAIRS, N, false));
                for (int yy = 0; yy < y; yy++) {
                    boolean frame = (x - BX0) % 5 == 0 || x == BX1;
                    p.set(x, yy, z, frame || yy == y - 1 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.DARK_OAK_FENCE.defaultBlockState());
                }
            }
        }
        // A stair up each end, climbing with the rows.
        for (int xs : new int[]{BX0 - 1, BX1 + 1})
            for (int z = FZ0 + 1; z <= BACKSTOP_Z + 1; z++) {
                int y = BACKSTOP_Z + 1 - z;
                p.set(xs, y, z, Painter.stair(Blocks.SPRUCE_STAIRS, N, false));
                if (y > 0) p.fill(xs, 0, z, xs, y - 1, z, Blocks.SPRUCE_PLANKS);
            }
        // A few cushions and a forgotten thermos.
        p.set(BX0 + 4, 3, 4, Blocks.RED_CARPET);
        p.set(BX0 + 12, 4, 3, Blocks.BLUE_CARPET);
        p.set(BX1 - 3, 2, 5, Blocks.DECORATED_POT);
    }

    /**
     * A dugout [CANON anime: a bench behind a concrete front]: sunk a step below the field, a concrete front a block
     * above it, a back wall and sides of concrete, a plank roof, the bench along the back, the bat rack and the water
     * cooler. The team's sign and colours [CANON: Dr. Vaux's Worms, the clinic's Sharks].
     */
    static void dugout(B b, int x0, int x1, boolean worms) {
        Painter p = b.p;
        p.fill(x0, -2, DZ0, x1, -2, DZ1, Blocks.GRAY_CONCRETE);
        p.fill(x0, -1, DZ0, x1, 2, DZ0, Blocks.LIGHT_GRAY_CONCRETE);
        p.fill(x0, -1, DZ0, x0, 2, DZ1, Blocks.LIGHT_GRAY_CONCRETE);
        p.fill(x1, -1, DZ0, x1, 2, DZ1, Blocks.LIGHT_GRAY_CONCRETE);
        p.fill(x0 + 1, -1, DZ1, x1 - 1, 0, DZ1, Blocks.LIGHT_GRAY_CONCRETE);
        p.fill(x0 + 1, -1, DZ0 + 1, x1 - 1, 2, DZ1 - 1, Blocks.AIR);
        p.fill(x0 + 1, 1, DZ1, x1 - 1, 2, DZ1, Blocks.AIR);
        // Posts at the front's ends, holding the roof.
        p.fill(x0, 1, DZ1, x0, 2, DZ1, Blocks.DARK_OAK_FENCE);
        p.fill(x1, 1, DZ1, x1, 2, DZ1, Blocks.DARK_OAK_FENCE);
        p.fill(x0 - 1, 3, DZ0, x1 + 1, 3, DZ1 + 1, Blocks.DARK_OAK_SLAB);
        // The way in, at the end nearer home plate: down a step from the field.
        int door = worms ? x1 : x0;
        p.air(door, -1, DZ0 + 2, door, 1, DZ0 + 2);
        // The bench, the rack, the cooler.
        for (int x = x0 + 1; x <= x1 - 1; x++) p.set(x, -1, DZ0 + 1, Painter.stair(Blocks.SPRUCE_STAIRS, N, false));
        int far = worms ? x0 + 1 : x1 - 1;
        p.set(far, -1, DZ0 + 2, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        int rack = worms ? x0 + 3 : x1 - 3;
        p.set(rack, -1, DZ1 - 1, Blocks.SPRUCE_FENCE);
        p.set(rack, 0, DZ1 - 1, Blocks.LIGHTNING_ROD.defaultBlockState());
        // The sign and the colours over the bench.
        int mid = (x0 + x1) / 2;
        p.sign(mid, 1, DZ0 + 1, Blocks.SPRUCE_WALL_SIGN, S, "", worms ? "WORMS" : "SHARKS", worms ? "ワームズ" : "シャークス",
                worms ? "Central Hospital" : "Hole Clinic");
        Block banner = worms ? Blocks.PINK_WALL_BANNER : Blocks.BLUE_WALL_BANNER;
        String[] pattern = worms ? new String[]{"wavy", "red", "border", "black"} : new String[]{"triangles_bottom", "white", "border", "black"};
        p.banner(mid - 2, 2, DZ0 + 1, banner, S, pattern);
        p.banner(mid + 2, 2, DZ0 + 1, banner, S, pattern);
        p.lantern(mid, 2, DZ1 - 1, true);
        p.probe(worms ? "worms" : "sharks", mid, -1, DZ0 + 2);
    }

    // ---------------------------------------------------------------------------------------------- the outfield

    /** The scoreboard's lamps, three wide and five high, row by row from the top. */
    static final String[][] DIGITS = {
            {"###", "#.#", "#.#", "#.#", "###"}, {".#.", "##.", ".#.", ".#.", "###"}, {"###", "..#", "###", "#..", "###"},
            {"###", "..#", "###", "..#", "###"}, {"#.#", "#.#", "###", "..#", "..#"}, {"###", "#..", "###", "..#", "###"},
            {"###", "#..", "###", "#.#", "###"}, {"###", "..#", ".#.", ".#.", ".#."}, {"###", "#.#", "###", "#.#", "###"},
            {"###", "#.#", "###", "..#", "###"}};

    /**
     * The old gallows at the back of the outfield [INTERPRETATION: the torture ground's scaffold, kept], now carrying the
     * scoreboard [RECON]; its last victims still hang from the beam [CANON: the old corpses still hang as a reminder].
     * The board shows the runs in lamps under each team's colour, where the match stopped [AU: the score].
     */
    static void gallows(B b) {
        Painter p = b.p;
        int z = FZ1 - 1, top = 14;
        for (int x : new int[]{SB0, SB1}) p.fill(x, 0, z, x, top, z, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Y));
        p.fill(SB0, top, z, SB1, top, z, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.X));
        for (int x = SB0 - 1; x <= SB1 + 1; x += SB1 - SB0 + 2) p.set(x, top, z, Painter.stair(Blocks.DARK_OAK_STAIRS, x < MID ? W : E, true));
        // The board: black, on a sill, capped.
        p.fill(SB0 + 1, 1, z, SB1 - 1, 1, z, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.X));
        p.fill(SB0 + 1, 2, z, SB1 - 1, 9, z, Blocks.BLACK_CONCRETE);
        p.fill(SB0 + 1, 10, z, SB1 - 1, 10, z, Painter.slab(Blocks.DARK_OAK_SLAB, false));
        // The teams' colours over their runs, the runs in lamps, a dash between.
        int wx = MID - 4, sx = MID + 2;
        p.fill(wx, 8, z, wx + 2, 8, z, Blocks.PINK_CONCRETE);
        p.fill(sx, 8, z, sx + 2, 8, z, Blocks.LIGHT_BLUE_CONCRETE);
        digit(p, 3, wx, 7, z);
        digit(p, 2, sx, 7, z);
        p.set(MID, 5, z, Blocks.WHITE_CONCRETE);
        p.sign(wx + 1, 8, z - 1, Blocks.DARK_OAK_WALL_SIGN, N, "", "WORMS", "ワームズ", "");
        p.sign(sx + 1, 8, z - 1, Blocks.DARK_OAK_WALL_SIGN, N, "", "SHARKS", "シャークス", "");
        p.sign(MID, 1, z - 1, Blocks.DARK_OAK_WALL_SIGN, N, "MATCH", "SUSPENDED", "see you", "next year");
        // The ones still hanging from the beam, lamps between them.
        for (int x : new int[]{SB0 + 2, MID, SB1 - 2}) {
            p.set(x, top - 1, z, Blocks.CHAIN);
            corpse(b, x, top - 2, z, x == MID);
        }
        p.lantern(MID - 2, top - 1, z, true);
        p.lantern(MID + 2, top - 1, z, true);
        p.probe("scoreboard", MID, 0, z - 2);
    }

    /** A digit in lamps, its top left at ({@code x}, {@code top}). */
    static void digit(Painter p, int n, int x, int top, int z) {
        String[] rows = DIGITS[n];
        for (int r = 0; r < rows.length; r++)
            for (int c = 0; c < 3; c++)
                if (rows[r].charAt(c) == '#') p.set(x + c, top - r, z, Blocks.GLOWSTONE);
    }

    /** Stakes [RECON]: posts with chains along the side fences in foul ground, a corpse on one, a cage by another. */
    static void stakes(B b) {
        Painter p = b.p;
        int[][] at = {{FX0 + 3, 30}, {FX1 - 3, 34}, {FX0 + 4, 16}};
        for (int i = 0; i < at.length; i++) {
            int x = at[i][0], z = at[i][1];
            p.fill(x, 0, z, x, 4, z, Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Y));
            p.set(x, 5, z, Blocks.DARK_OAK_FENCE);
            p.set(x, -1, z, Blocks.COARSE_DIRT);
            if (i == 0) {
                p.set(x + 1, 5, z, Blocks.DARK_OAK_FENCE);
                corpse(b, x + 1, 4, z, true);
            }
            if (i == 1) {
                for (int y = 0; y <= 2; y++)
                    for (int[] c : new int[][]{{-1, 0}, {-1, 1}, {0, 1}})
                        p.set(x + c[0], y, z + c[1], Blocks.IRON_BARS);
                p.set(x - 1, 3, z, Blocks.IRON_TRAPDOOR);
                p.set(x - 1, 0, z - 1, Blocks.BONE_BLOCK);
                p.set(x - 2, 0, z + 1, Blocks.SKELETON_SKULL);
            }
            if (i == 2) p.set(x + 1, 0, z, Blocks.CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        }
    }

    /**
     * Overhead [CANON anime: cables, torn chain-link and scrap hang over the field]: two cables slung across between
     * masts on the side fences, chain-link scraps and lamps hanging from them.
     */
    static void overhead(B b) {
        Painter p = b.p;
        int top = 13;
        for (int z : new int[]{24, 38}) {
            for (int x : new int[]{FX0, FX1}) p.fill(x, 0, z, x, top, z, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Y));
            HoleKit.cableX(b, FX0 + 1, FX1 - 1, top, z);
            for (int x = FX0 + 3; x <= FX1 - 4; x += 3) {
                long h = b.h(x, top, z);
                int drop = 1 + (int) Math.floorMod(h, 3);
                switch ((int) Math.floorMod(h >>> 4, 5)) {
                    case 0 -> {
                        for (int y = top - 1; y > top - 1 - drop; y--) p.set(x, y, z, Blocks.CHAIN);
                        p.lantern(x, top - 1 - drop, z, true);
                    }
                    case 1, 2 -> {
                        // A torn sheet of chain-link caught on the cable, hanging ragged.
                        int w = 2 + (int) Math.floorMod(h >>> 8, 2);
                        for (int dx = 0; dx < w; dx++) {
                            int len = 1 + (int) Math.floorMod(b.h(x + dx, 5, z), 3);
                            for (int y = top - 1; y >= top - len; y--) p.set(x + dx, y, z, Blocks.IRON_BARS);
                        }
                    }
                    case 3 -> {
                        // A plate of scrap hung on a chain.
                        for (int y = top - 1; y > top - 1 - drop; y--) p.set(x, y, z, Blocks.CHAIN);
                        p.set(x, top - 1 - drop, z, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, S, true, false));
                    }
                    default -> p.set(x, top - 1, z, Blocks.CHAIN);
                }
            }
        }
        // Down the side fences, cables to the backstop's posts.
        HoleKit.cableZ(b, BACKSTOP_Z + 1, 23, top, FX0);
        HoleKit.cableZ(b, BACKSTOP_Z + 1, 23, top, FX1);
    }

    /** Litter of the last match: crates, a broken bat, the ball bucket, cans; a water butt by each gate. */
    static void litter(B b) {
        Painter p = b.p;
        p.set(LG + 3, 0, FZ0 + 2, Blocks.BARREL);
        p.set(LG + 4, 0, FZ0 + 2, Blocks.BARREL);
        p.set(LG + 3, 1, FZ0 + 2, Blocks.COMPOSTER);
        p.set(RG - 2, 0, FZ0 + 2, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 2));
        p.set(RG - 3, 0, FZ0 + 2, Blocks.BARREL);
        p.set(MID + 5, 0, HOME_Z - 2, Blocks.CAULDRON);
        p.set(MID - 6, 0, DZ1 + 2, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        p.set(FX1 - 4, 0, FZ1 - 3, Blocks.CHEST);
        p.chest(FX0 + 4, 0, FZ1 - 3, S, HoleKit.SQUARE);
    }

    // ------------------------------------------------------------------------------------------------ the corpses

    /**
     * The corpses [CANON: the old corpses of Magic Users still hang as a reminder]: on the fence's inner and outer faces
     * by turns, every few blocks, each hung from a bracket on the fence's rail. Some hanged, some strung up by the feet.
     */
    static void corpses(B b) {
        Painter p = b.p;
        int n = 0;
        // The street side, outside (the passers-by see them) and inside.
        for (int x = FX0 + 3; x <= FX1 - 3; x += 4) {
            if (x >= LG - 2 && x <= LG + 3 || x >= RG - 2 && x <= RG + 3) continue;
            boolean behindStands = x >= BX0 - 1 && x <= BX1 + 1;
            hang(b, x, FZ0, -1, n++, behindStands ? 7 : 4);
            if (!behindStands && x % 8 == 4) hang(b, x, FZ0, +1, n++, 4);
        }
        // The sides, inside.
        for (int z = DZ1 + 3; z <= FZ1 - 3; z += 5) {
            if (z == 24 || z == 38) continue;
            hang(b, FX0, z, 0, n++, 4);
            hang(b, FX1, z, 0, n++, 4);
        }
        // The back, inside, either side of the gallows.
        for (int x = FX0 + 4; x <= FX1 - 4; x += 5) {
            if (x >= SB0 - 1 && x <= SB1 + 1) continue;
            hang(b, x, FZ1, 0, n++, 4);
        }
    }

    /**
     * A corpse on the fence at ({@code fx}, {@code fz}): hung a block off the fence's face, from a bracket under its rail.
     * {@code side} -1 hangs it on the street side, +1 or 0 on the square's side.
     */
    static void hang(B b, int fx, int fz, int side, int n, int railY) {
        Painter p = b.p;
        int x = fx, z = fz;
        if (fz == FZ0) z = fz + (side < 0 ? -1 : 1);
        else if (fz == FZ1) z = fz - 1;
        else if (fx == FX0) x = fx + 1;
        else x = fx - 1;
        int top = Math.min(railY, 4) - 1;
        Direction out = fz == FZ0 ? (side < 0 ? N : S) : fz == FZ1 ? N : fx == FX0 ? E : W;
        p.set(x, top + 1, z, b.trimStair(out.getOpposite(), true));
        corpse(b, x, top, z, Math.floorMod(b.h(n, 3, 3), 3) != 0);
    }

    /** A corpse, its top half at {@code top}. */
    static void corpse(B b, int x, int top, int z, boolean hanged) {
        b.p.set(x, top, z, body(hanged ? HungCorpseBlock.Kind.HANGED_TOP : HungCorpseBlock.Kind.STRUNG_TOP));
        b.p.set(x, top - 1, z, body(hanged ? HungCorpseBlock.Kind.HANGED_BOTTOM : HungCorpseBlock.Kind.STRUNG_BOTTOM));
    }

    static BlockState body(HungCorpseBlock.Kind kind) {
        return ModBlocks.HUNG_CORPSE.get().defaultBlockState().setValue(HungCorpseBlock.KIND, kind);
    }
}
