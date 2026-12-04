package com.dorohedoro.hole.worldgen.hole;

import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.worldgen.city.Canvas;
import com.dorohedoro.hole.worldgen.city.CanvasSink;
import com.dorohedoro.hole.worldgen.city.CityPlan;
import com.dorohedoro.hole.worldgen.city.Lot;
import com.dorohedoro.hole.worldgen.hole.HoleKit.B;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import com.dorohedoro.hole.worldgen.sorcerer.TownFrame;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static com.dorohedoro.hole.worldgen.hole.HoleKit.E;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.N;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.S;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.W;

/**
 * The Hole Neighborhood Council, ホール自治会 [CANON: set up to keep the record of the dead who come back as zombies; it
 * runs the funeral services and the numbered plates the dead are buried with, so it can see who comes back and the family
 * can take the body again; Kasukabe goes there to look up Ai's plate]. Drawn from the manga's panel of its front:
 * <ul>
 *   <li>[CANON panel] a tiled eave over the ground storey, its edge a row of round end tiles, under it a white board
 *       ホール 自治会; a glass door with a notice taped on it;</li>
 *   <li>[CANON panel] a long banner at the left, リビングデッドデイ 運営本部 (the Living Dead Day's headquarters), with a
 *       string of round things beside it; at the right a brick wall and a board, 来年度 景品 リクエスト 受付 (requests
 *       for next year's prizes taken here); cables overhead.</li>
 * </ul>
 * [CANON: on the Day of the Living Dead the Hole's people kill the risen dead and trade their plates for prizes, the
 * grander the more plates; Nikaido wanted a meat mincer for her gyoza.] The counter where the plates are traded, the
 * prizes on show, the records room, the meeting room and the funeral room upstairs are [RECON]. The string of round
 * things is drawn as paper lanterns for the Day [INTERPRETATION]. The notice on the door is unreadable in the panel: its
 * words here are [INTERPRETATION]. The council stands next door to the Central Department Store, where the Hole gathers on
 * the Day [CANON: the gathering is at the centre, near the store; the council's place is RECON].
 *
 * <p>The frame is drawn as seen from the street: x = 0 is the viewer's left ({@link Painter#mirrored}).
 */
public final class HoleCouncil {
    private HoleCouncil() {}

    /** The lot the city carves for the council: the frame is two less each way. */
    public static final int LOT_W = 19, LOT_D = 23;

    public static boolean fits(int w, int d) {
        return w == LOT_W - 2 && d == LOT_D - 2;
    }

    /** The walls: left and right, the front and the back. */
    static final int X0 = 1, X1 = 15, Z0 = 2, Z1 = 18;
    /** The upper floor's slab and its walking y; the ceiling under the roof. */
    public static final int SLAB = 5, UP = 6, CEIL = 10;
    /** The front door, the partition's door, the stair's column. */
    public static final int DOOR_X = 7, HALL_DOOR_X = 11, STAIR_X = 14;

    public static void paint(Canvas c, TownFrame frame, Lot lot) {
        Painter p = Painter.mirrored(frame, CityPlan.GROUND_Y, lot.hash(), new CanvasSink(c));
        build(new B(p, palette(), lot.hash()));
    }

    static HoleKit.Palette palette() {
        return new HoleKit.Palette("council", HoleKit.mod(ModBlocks.WATER_DAMAGED_PLASTER), HoleKit.mod(ModBlocks.SMOKE_STAINED_CONCRETE),
                HoleKit.mod(ModBlocks.SMOKE_STAINED_CONCRETE), Blocks.STONE_BRICKS.defaultBlockState(),
                Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Y), Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB,
                Blocks.DARK_OAK_FENCE, Blocks.GLASS_PANE, Blocks.DARK_OAK_DOOR, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS);
    }

    static void build(B b) {
        ground(b);
        walls(b);
        front(b);
        roof(b);
        hall(b);
        records(b);
        stair(b);
        upstairs(b);
        yard(b);
        b.p.probe("hall", DOOR_X, 0, 5);
    }

    /** The residents: the clerk at the counter. */
    static void residents(Painter p) {
        p.villager(6, 0, 8, VillagerProfession.CLERIC);
    }

    // ------------------------------------------------------------------------------------------------- the ground

    static void ground(B b) {
        Painter p = b.p;
        HoleKit.site(b, 18, 0);
        for (int z = 0; z < b.d; z++)
            for (int x = 0; x < b.w; x++) {
                boolean inside = x > X0 && x < X1 && z > Z0 && z < Z1;
                long h = b.h(x, -1, z);
                BlockState s;
                if (inside) s = z <= 6 ? (Math.floorMod(h, 7) == 0 ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState())
                        : Blocks.SPRUCE_PLANKS.defaultBlockState();
                else {
                    int k = (int) Math.floorMod(h >>> 3, 10);
                    s = k < 4 ? Blocks.STONE_BRICKS.defaultBlockState() : k < 6 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                            : k < 8 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : k == 8 ? Blocks.GRAVEL.defaultBlockState()
                            : Blocks.COARSE_DIRT.defaultBlockState();
                }
                p.set(x, -1, z, s);
            }
    }

    // ------------------------------------------------------------------------------------------------- the shell

    /** Brick on the right, as the panel; plaster elsewhere, weathered. */
    static BlockState right(B b, int x, int y, int z) {
        return Math.floorMod(b.h(x, y, z), 11) == 0 ? HoleKit.mod(ModBlocks.SOOT_BLACKENED_BRICK) : Blocks.BRICKS.defaultBlockState();
    }

    static void walls(B b) {
        Painter p = b.p;
        BlockState post = Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Y);
        BlockState band = Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X);
        BlockState bandZ = Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Z);
        for (int y = 0; y < CEIL; y++) {
            for (int z = Z0; z <= Z1; z++) {
                b.wallAt(X0, y, z);
                p.set(X1, y, z, right(b, X1, y, z));
            }
            for (int x = X0 + 1; x < X1; x++) b.wallAt(x, y, Z1);
        }
        // The floor between the storeys and the ceiling, each ringed by a timber band.
        p.fill(X0 + 1, SLAB, Z0 + 1, X1 - 1, SLAB, Z1 - 1, Blocks.SPRUCE_PLANKS);
        p.fill(X0 + 1, CEIL, Z0 + 1, X1 - 1, CEIL, Z1 - 1, Blocks.SPRUCE_PLANKS);
        for (int y : new int[]{SLAB, CEIL}) {
            p.fill(X0, y, Z0, X1, y, Z0, band);
            p.fill(X0, y, Z1, X1, y, Z1, band);
            p.fill(X0, y, Z0 + 1, X0, y, Z1 - 1, bandZ);
            p.fill(X1, y, Z0 + 1, X1, y, Z1 - 1, bandZ);
        }
        for (int y = 0; y < CEIL; y++)
            for (int[] c : new int[][]{{X0, Z0}, {X1, Z0}, {X0, Z1}, {X1, Z1}}) p.set(c[0], y, c[1], post);
        p.walls(X0, Z0, X1, Z1, 0, 0, Blocks.STONE_BRICKS.defaultBlockState());
        p.set(X1, 0, Z0, post);
        p.set(X0, 0, Z0, post);
        // Side windows: the alley side on both storeys, the brick side upstairs and at the front room.
        for (int z : new int[]{6, 17}) p.fill(X0, 1, z, X0, 2, z, Blocks.GLASS_PANE);
        for (int z : new int[]{6, 13}) p.fill(X0, 7, z, X0, 8, z, Blocks.GLASS_PANE);
        p.fill(X1, 1, 6, X1, 2, 6, Blocks.IRON_BARS);
        for (int z : new int[]{6, 15}) p.fill(X1, 7, z, X1, 8, z, Blocks.GLASS_PANE);
        // The back door to the yard.
        p.door(8, 0, Z1, Blocks.DARK_OAK_DOOR, S, false);
        p.set(8, 2, Z1, band);
        HoleKit.drainpipe(b, X1 + 1, Z1 - 1, CEIL);
        HoleKit.airCon(b, X1 + 1, 7, 10, E);
        HoleKit.meter(b, X0 - 1, 1, 4, W);
    }

    // ------------------------------------------------------------------------------------------------- the front

    static void front(B b) {
        Painter p = b.p;
        BlockState post = Painter.axis(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Y);
        // Ground storey: posts at the corners and between the bays; plaster on the left, the door bay, brick on the right.
        for (int y = 0; y < SLAB; y++) {
            for (int x = X0 + 1; x <= 4; x++) b.wallAt(x, y, Z0);
            b.wallAt(6, y, Z0);
            for (int x = 12; x < X1; x++) p.set(x, y, Z0, right(b, x, y, Z0));
            for (int x : new int[]{5, 11}) p.set(x, y, Z0, post);
        }
        p.set(DOOR_X, 2, Z0, b.wall(DOOR_X, 2, Z0));
        p.door(DOOR_X, 0, Z0, Blocks.WAXED_EXPOSED_COPPER_DOOR, N, false);
        p.fill(8, 0, Z0, 10, 2, Z0, Blocks.GLASS_PANE);
        // The board: ホール 自治会, white in a dark frame.
        p.fill(6, 3, Z0, 10, 4, Z0, Blocks.WHITE_CONCRETE);
        p.sign(8, 4, Z0 - 1, Blocks.BIRCH_WALL_SIGN, N, "", "ホール", "", "");
        p.sign(7, 3, Z0 - 1, Blocks.BIRCH_WALL_SIGN, N, "", "自", "", "");
        p.sign(8, 3, Z0 - 1, Blocks.BIRCH_WALL_SIGN, N, "", "治", "", "");
        p.sign(9, 3, Z0 - 1, Blocks.BIRCH_WALL_SIGN, N, "", "会", "", "");
        // The notice taped up by the door.
        p.sign(6, 1, Z0 - 1, Blocks.BIRCH_WALL_SIGN, N, "御用の方は", "お気軽に", "どうぞ", "");
        // The Living Dead Day's banner down the left bay, and the paper lanterns strung beside it.
        p.fill(3, 1, Z0, 3, 3, Z0, Blocks.WHITE_TERRACOTTA);
        p.sign(3, 3, Z0 - 1, Blocks.BIRCH_WALL_SIGN, N, "リビング", "デッド", "デイ", "");
        p.sign(3, 2, Z0 - 1, Blocks.BIRCH_WALL_SIGN, N, "運営", "本部", "", "");
        p.sign(3, 1, Z0 - 1, Blocks.BIRCH_WALL_SIGN, N, "Living Dead", "Day HQ", "", "");
        p.set(2, 4, Z0 - 1, Blocks.CHAIN);
        p.lantern(2, 3, Z0 - 1, true);
        p.set(4, 4, Z0 - 1, Blocks.CHAIN);
        p.lantern(4, 3, Z0 - 1, true);
        // The prize-request board on the brick bay, a barred window over it.
        p.fill(13, 1, Z0, 13, 2, Z0, Blocks.WHITE_TERRACOTTA);
        p.sign(13, 2, Z0 - 1, Blocks.BIRCH_WALL_SIGN, N, "来年度", "景品", "", "");
        p.sign(13, 1, Z0 - 1, Blocks.BIRCH_WALL_SIGN, N, "リクエスト", "受付", "prize requests", "");
        p.set(13, 3, Z0, Blocks.IRON_BARS);
        // The eave: tiles over a beam, its edge a row of round end tiles.
        p.fill(X0 - 1, SLAB, Z0 - 1, X1 + 1, SLAB, Z0 - 1, Blocks.DEEPSLATE_TILES);
        p.fill(X0 - 1, UP, Z0 - 1, X1 + 1, UP, Z0 - 1, Painter.stair(Blocks.DEEPSLATE_TILE_STAIRS, S, false));
        BlockState disc = Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL).setValue(BlockStateProperties.HORIZONTAL_FACING, N);
        for (int x = X0 - 1; x <= X1 + 1; x++) p.set(x, SLAB, Z0 - 2, disc);
        // Upper storey: plaster between posts, three windows.
        for (int y = UP; y < CEIL; y++) {
            for (int x = X0 + 1; x < X1; x++) b.wallAt(x, y, Z0);
            for (int x : new int[]{5, 11}) p.set(x, y, Z0, post);
        }
        for (int[] win : new int[][]{{2, 4}, {7, 9}, {12, 14}}) p.fill(win[0], 7, Z0, win[1], 8, Z0, Blocks.GLASS_PANE);
        // A bulb over the door, wiring along under the roof's eave.
        p.lantern(10, 4, Z0 - 1, true);
        HoleKit.cableX(b, 0, b.w - 1, CEIL - 1, Z0 - 1);
        // A box for the plates by the door [RECON].
        p.barrel(14, 0, Z0 - 1, Direction.UP, null);
        p.sign(14, 1, Z0 - 1, Blocks.SPRUCE_WALL_SIGN, N, "プレート", "回収箱", "plates", "");
    }

    // ------------------------------------------------------------------------------------------------- the roof

    /**
     * A low tiled roof on a ridge along the street, half a block a row (slabs), overhanging a block all round; plaster
     * gables at the sides, a ridge of tiles capped with a rounded wall and dark end blocks.
     */
    static void roof(B b) {
        Painter p = b.p;
        int za = Z0 - 1, zb = Z1 + 1, mid = (za + zb) / 2;
        for (int z = za; z <= zb; z++) {
            int k = Math.min(z - za, zb - z);
            int level = 2 * CEIL + 1 + k;
            int y = level / 2;
            boolean top = level % 2 == 1;
            for (int x = X0 - 1; x <= X1 + 1; x++) {
                boolean gable = x == X0 || x == X1;
                if (gable && z > Z0 && z < Z1) {
                    for (int yy = CEIL + 1; yy < y; yy++) p.set(x, yy, z, x == X1 ? right(b, x, yy, z) : b.wall(x, yy, z));
                    if (top) { p.set(x, y, z, x == X1 ? right(b, x, y, z) : b.wall(x, y, z)); continue; }
                }
                p.set(x, y, z, Painter.slab(Blocks.DEEPSLATE_TILE_SLAB, top));
            }
        }
        int ry = (2 * CEIL + 1 + (mid - za)) / 2;
        p.fill(X0 - 1, ry, mid, X1 + 1, ry, mid, Blocks.DEEPSLATE_TILES);
        p.fill(X0, ry + 1, mid, X1, ry + 1, mid, Blocks.DEEPSLATE_TILE_WALL);
        p.set(X0 - 1, ry + 1, mid, Blocks.CHISELED_POLISHED_BLACKSTONE);
        p.set(X1 + 1, ry + 1, mid, Blocks.CHISELED_POLISHED_BLACKSTONE);
    }

    /** The ridge's height above the ground floor (for the tour). */
    public static int ridge() {
        int za = Z0 - 1, zb = Z1 + 1;
        return (2 * CEIL + 1 + (zb - za) / 2) / 2 + 1;
    }

    // ------------------------------------------------------------------------------------------------- inside

    /** The front room: a bench and the notices by the door, the counter where plates are traded, the prizes on show. */
    static void hall(B b) {
        Painter p = b.p;
        for (int z = 3; z <= 5; z++) p.set(X0 + 1, 0, z, Painter.stair(Blocks.SPRUCE_STAIRS, W, false));
        p.sign(X0 + 1, 2, 4, Blocks.SPRUCE_WALL_SIGN, E, "お知らせ", "リビングデッドデイ", "今年も開催", "");
        p.sign(X0 + 1, 2, 5, Blocks.SPRUCE_WALL_SIGN, E, "埋葬プレートの", "再発行は", "窓口へ", "");
        // The counter, and on it the plates brought in, the bell and a pile of forms.
        p.fill(X0 + 1, 0, 7, 9, 0, 7, Blocks.SPRUCE_PLANKS);
        p.set(10, 0, 7, HoleKit.trapdoor(Blocks.SPRUCE_TRAPDOOR, E, true, false));
        p.set(3, 1, 7, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE);
        p.set(4, 1, 7, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE);
        p.set(6, 1, 7, Blocks.BELL.defaultBlockState().setValue(BlockStateProperties.BELL_ATTACHMENT, BellAttachType.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, N));
        p.set(8, 1, 7, Blocks.WHITE_CARPET);
        p.sign(5, 0, 6, Blocks.SPRUCE_WALL_SIGN, N, "プレート", "交換窓口", "plates traded", "here");
        // The prizes on a shelf along the brick wall [CANON: the meat mincer Nikaido wanted].
        p.fill(X1 - 1, 0, 3, X1 - 1, 0, 6, Blocks.SPRUCE_PLANKS);
        p.set(X1 - 1, 1, 3, Blocks.GRINDSTONE);
        p.set(X1 - 1, 1, 4, Blocks.CHIPPED_ANVIL.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, N));
        p.set(X1 - 1, 1, 5, Blocks.DECORATED_POT);
        p.set(X1 - 1, 1, 6, Blocks.CAULDRON);
        p.set(X1 - 2, 0, 3, Blocks.JUKEBOX);
        p.sign(X1 - 1, 2, 3, Blocks.SPRUCE_WALL_SIGN, W, "特賞", "ミンサー", "", "");
        p.sign(X1 - 1, 2, 5, Blocks.SPRUCE_WALL_SIGN, W, "景品", "交換所", "prizes", "");
        // Behind the counter, the partition to the records with its door.
        for (int y = 0; y < SLAB; y++)
            for (int x = X0 + 1; x < X1; x++) p.set(x, y, 9, Blocks.SPRUCE_PLANKS);
        p.door(HALL_DOOR_X, 0, 9, Blocks.SPRUCE_DOOR, N, false);
        p.set(X0 + 1, 0, 8, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        HoleKit.bulb(b, 7, SLAB, 5, 1);
    }

    /**
     * The records [CANON: the council keeps the record of every plate; Kasukabe looks Ai's up there]: steel cabinets
     * of drawers along the wall and back to back down the room, the ledger on its stand.
     */
    static void records(B b) {
        Painter p = b.p;
        BlockState steel = HoleKit.mod(ModBlocks.GALVANIZED_PLATING);
        // Along the alley wall, drawers facing in.
        for (int z = 11; z <= 16; z++)
            for (int y = 0; y <= 2; y++) {
                p.set(X0 + 1, y, z, steel);
                p.set(X0 + 2, y, z, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, E, true, y > 0));
            }
        // Back to back down the middle.
        for (int z = 11; z <= 15; z++)
            for (int y = 0; y <= 2; y++) {
                p.set(6, y, z, steel);
                p.set(7, y, z, steel);
                p.set(5, y, z, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, W, true, y > 0));
                p.set(8, y, z, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, E, true, y > 0));
            }
        p.sign(6, 2, 10, Blocks.SPRUCE_WALL_SIGN, N, "埋葬記録", "あ～な", "", "");
        p.sign(7, 2, 10, Blocks.SPRUCE_WALL_SIGN, N, "埋葬記録", "は～わ", "", "");
        // The ledger on its stand, a stool, a barrel of papers (the residents' petition against the militia among them).
        p.set(11, 0, 13, Blocks.LECTERN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, E)
                .setValue(BlockStateProperties.HAS_BOOK, true));
        HoleKit.stool(b, 12, 0, 13);
        p.barrel(11, 0, 16, Direction.UP, HoleKit.COUNCIL_RECORDS);
        p.set(11, 1, 16, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE);
        HoleKit.bulb(b, 4, SLAB, 13, 1);
        HoleKit.bulb(b, 10, SLAB, 12, 1);
    }

    /** The stair up the brick wall, climbing to the front: six steps from the records room to the floor above. */
    static void stair(B b) {
        Painter p = b.p;
        for (int i = 0; i <= SLAB; i++) {
            int z = 16 - i;
            p.set(STAIR_X, i, z, Painter.stair(Blocks.SPRUCE_STAIRS, N, false));
            for (int y = i + 1; y <= i + 3; y++) if (y != SLAB || z != 11) p.set(STAIR_X, y, z, Blocks.AIR);
        }
        // The rail round the stairwell upstairs.
        p.fill(STAIR_X - 1, UP, 12, STAIR_X - 1, UP, 15, Blocks.SPRUCE_FENCE);
        p.set(STAIR_X, UP, 15, Blocks.SPRUCE_FENCE);
    }

    /** Upstairs: the meeting room at the front, the funeral room behind [CANON: the council runs the funerals]. */
    static void upstairs(B b) {
        Painter p = b.p;
        // The meeting room: a row of low tables and cushions, the Day's debrief on the wall.
        for (int x = 4; x <= 9; x++) {
            HoleKit.lowTable(b, x, UP, 6);
            HoleKit.cushion(b, x, UP, 5, x % 2 == 0 ? Blocks.RED_CARPET : Blocks.BROWN_CARPET);
            HoleKit.cushion(b, x, UP, 7, x % 2 == 0 ? Blocks.BROWN_CARPET : Blocks.RED_CARPET);
        }
        p.set(X0 + 1, UP + 1, 5, Blocks.WHITE_CONCRETE);
        p.set(X0 + 1, UP + 1, 6, Blocks.WHITE_CONCRETE);
        p.sign(X0 + 2, UP + 1, 5, Blocks.BIRCH_WALL_SIGN, E, "リビングデッドデイ", "反省会", "", "");
        p.sign(X0 + 2, UP + 1, 6, Blocks.BIRCH_WALL_SIGN, E, "プレート回収数", "景品の予算", "", "");
        p.set(10, UP, 4, Blocks.FLOWER_POT);
        HoleKit.bulb(b, 7, CEIL, 6, 1);
        // The Day's stock in the corner: crates of prizes, a spare lantern, the banner rolled out on the wall [RECON].
        for (int[] c : new int[][]{{X1 - 1, 3}, {X1 - 1, 4}, {X1 - 2, 3}})
            p.set(c[0], UP, c[1], Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        p.set(X1 - 1, UP + 1, 3, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        p.lantern(X1 - 1, UP + 1, 4, false);
        p.banner(X1 - 1, UP + 2, 6, Blocks.WHITE_WALL_BANNER, W, "border", "black", "stripe_middle", "red");
        p.set(X1 - 2, UP, 4, Blocks.CHIPPED_ANVIL.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, E));
        // The partition, its door, and the funeral room: coffins stacked, the altar with the urn and candles.
        for (int y = UP; y < CEIL; y++)
            for (int x = X0 + 1; x <= 12; x++) p.set(x, y, 11, Blocks.SPRUCE_PLANKS);
        p.door(7, UP, 11, Blocks.SPRUCE_DOOR, N, false);
        // Plain pale coffins [RECON: the Japanese white-wood kind], each two long, stacked two high along the wall.
        BlockState coffin = Painter.axis(Blocks.STRIPPED_BIRCH_WOOD, Direction.Axis.Z);
        p.fill(X0 + 1, UP, 13, X0 + 1, UP + 1, 14, coffin);
        p.fill(X0 + 2, UP, 13, X0 + 2, UP, 14, coffin);
        p.fill(X0 + 1, UP, 16, X0 + 1, UP, 17, coffin);
        for (int z : new int[]{13, 16}) p.set(X0 + 1, z == 13 ? UP + 2 : UP + 1, z, HoleKit.trapdoor(Blocks.BIRCH_TRAPDOOR, N, false, false));
        p.set(X0 + 2, UP + 1, 13, Blocks.WHITE_CARPET);
        // The black-and-white funeral curtain (kujira-maku) round the altar [RECON].
        for (int x = 6; x <= 12; x++)
            for (int y = UP + 1; y < CEIL; y++) p.set(x, y, Z1, x % 2 == 0 ? Blocks.BLACK_WOOL : Blocks.WHITE_WOOL);
        p.fill(8, UP, 17, 10, UP, 17, Blocks.DARK_OAK_PLANKS);
        p.set(9, UP + 1, 17, Blocks.DECORATED_POT);
        for (int x : new int[]{8, 10})
            p.set(x, UP + 1, 17, HoleKit.lit(Blocks.WHITE_CANDLE).setValue(BlockStateProperties.CANDLES, 2));
        p.sign(9, UP + 2, 17, Blocks.DARK_OAK_WALL_SIGN, N, "葬儀", "ご相談", "承ります", "");
        p.barrel(12, UP, 17, Direction.UP, null);
        p.set(12, UP + 1, 17, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE);
        HoleKit.bulb(b, 9, CEIL, 14, 1);
    }

    /** The yard behind: bins and barrels by the back door. */
    static void yard(B b) {
        Painter p = b.p;
        p.set(3, 0, Z1 + 2, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        p.set(4, 0, Z1 + 2, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        p.set(12, 0, Z1 + 2, Blocks.COMPOSTER);
        p.set(13, 0, Z1 + 1, Blocks.CAULDRON);
    }
}
