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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static com.dorohedoro.hole.worldgen.hole.HoleKit.E;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.N;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.S;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.W;

/**
 * A guard post. [CANON: the Hole has no police. Its guard was the Militia, a death squad the people raised against the
 * sorcerers, in gas-masked suits with numbers on their chests, carrying spears with sorcerers' heads on them; they
 * tortured and killed sorcerers in the Torture Square, and were wiped out by Shin ten years before the story and
 * disbanded.] [INTERPRETATION] One of the Militia's old posts, kept by the neighbourhood since: a walled yard with the
 * spears and skulls still at its gate, a sentry box, and a two-storey concrete post. Its layout and furnishing are
 * [RECON]:
 * <ul>
 *   <li>the yard: a wall of concrete and patched masonry topped with bars, the gate in the middle of the street side
 *       between two pikes with skulls on them, a sentry box with a window on the street, a floodlight, a drum fire,
 *       straw dummies with targets for heads, barrels;</li>
 *   <li>the ground storey: the duty desk with the alarm bell and the log, the wanted notices, a rack of spears, the
 *       holding cell behind bars [INTERPRETATION: where sorcerers were held before the square], the kit chest;</li>
 *   <li>the upper storey: numbered lockers [CANON: the Militia's numbered suits], bunks, a card table;</li>
 *   <li>the roof: a lookout behind a barred parapet with a searchlight, the alarm bell on its post and an aerial.</li>
 * </ul>
 * Its name board reads 自警団 詰所 (the vigilantes' post) [INTERPRETATION: the Japanese for the Militia is not confirmed
 * here]. The building is the same on every lot, at the back of it; the yard grows with the lot.
 *
 * <p>The frame is drawn as seen from the street: x = 0 is the viewer's left ({@link Painter#mirrored}).
 */
public final class HoleGuardPost {
    private HoleGuardPost() {}

    /** The building: eleven wide, nine deep, at the back of the lot. */
    public static final int BW = 11, BD = 9;
    /** The upper floor's slab and walking y, the roof's slab. */
    public static final int SLAB = 4, UP = 5, ROOF = 8;

    public static boolean fits(int w, int d) {
        return w >= BW + 2 && d >= BD + 6;
    }

    /** The building's left x and front z on a frame w by d. */
    public static int bx0(int w) {
        return (w - BW) / 2;
    }

    public static int bz0(int d) {
        return d - BD;
    }

    /** The door's x (the gate's middle). */
    public static int doorX(int w) {
        return bx0(w) + 5;
    }

    public static void paint(Canvas c, TownFrame frame, Lot lot) {
        Painter p = Painter.mirrored(frame, CityPlan.GROUND_Y, lot.hash(), new CanvasSink(c));
        build(new B(p, palette(), lot.hash()));
    }

    static HoleKit.Palette palette() {
        return new HoleKit.Palette("guard", HoleKit.mod(ModBlocks.SMOKE_STAINED_CONCRETE), Blocks.POLISHED_ANDESITE.defaultBlockState(),
                HoleKit.mod(ModBlocks.SOOT_BLACKENED_BRICK), Blocks.POLISHED_DEEPSLATE.defaultBlockState(),
                Blocks.POLISHED_ANDESITE.defaultBlockState(), Blocks.POLISHED_ANDESITE_STAIRS, Blocks.POLISHED_ANDESITE_SLAB,
                Blocks.ANDESITE_WALL, Blocks.IRON_BARS, Blocks.WAXED_WEATHERED_COPPER_DOOR, Blocks.POLISHED_ANDESITE, Blocks.SPRUCE_STAIRS);
    }

    static void build(B b) {
        ground(b);
        yardWall(b);
        building(b);
        groundFloor(b);
        stair(b);
        upstairs(b);
        rooftop(b);
        yard(b);
        b.p.probe("post", doorX(b.w), 0, bz0(b.d) + 2);
    }

    /** The residents: the Militia who keep the post, their captain at the duty desk and a sentry inside the gate. */
    static void residents(Painter p) {
        int w = p.w(), d = p.d();
        p.militia(bx0(w) + 3, 0, bz0(d) + 3, true);
        p.militia(doorX(w) - 2, 0, 3, false);
    }

    // ------------------------------------------------------------------------------------------------- the yard

    static void ground(B b) {
        Painter p = b.p;
        HoleKit.site(b, ROOF + 6, 0);
        int dx = doorX(b.w), bz = bz0(b.d);
        for (int z = 0; z < b.d; z++)
            for (int x = 0; x < b.w; x++) {
                long h = b.h(x, -1, z);
                boolean path = Math.abs(x - dx) <= 1 && z < bz;
                int k = (int) Math.floorMod(h >>> 3, 12);
                BlockState s = path ? (k < 8 ? b.pal.wall() : Blocks.POLISHED_ANDESITE.defaultBlockState())
                        : k < 4 ? Blocks.GRAVEL.defaultBlockState() : k < 7 ? Blocks.PACKED_MUD.defaultBlockState()
                        : k < 9 ? b.pal.wall() : k < 11 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
                p.set(x, -1, z, s);
            }
    }

    /** A wall round the yard: concrete, posts of patched masonry, bars along the top; the gate between two pikes. */
    static void yardWall(B b) {
        Painter p = b.p;
        int w = b.w, d = b.d, bz = bz0(d), m = doorX(w);
        BlockState post = HoleKit.mod(ModBlocks.PATCHWORK_MASONRY);
        java.util.function.BiConsumer<Integer, Integer> cell = (x, z) -> {
            boolean isPost = (x + z) % 4 == 0 || (x == 0 || x == w - 1) && (z == 0 || z == d - 1);
            for (int y = 0; y <= 1; y++) p.set(x, y, z, isPost ? post : b.wall(x, y, z));
            p.set(x, 2, z, isPost ? post : Blocks.IRON_BARS.defaultBlockState());
        };
        for (int x = 0; x < w; x++) if (Math.abs(x - m) > 1) cell.accept(x, 0);
        for (int z = 1; z < d; z++) {
            cell.accept(0, z);
            cell.accept(w - 1, z);
        }
        int b0 = bx0(w);
        for (int x = 1; x < w - 1; x++) if (x < b0 || x > b0 + BW - 1) cell.accept(x, d - 1);
        // The pikes at the gate, the skulls on them [CANON: the Militia's spears carried sorcerers' heads].
        for (int x : new int[]{m - 2, m + 2}) {
            p.fill(x, 0, 1, x, 3, 1, Blocks.DARK_OAK_FENCE);
            p.set(x, 4, 1, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, x < m ? 2 : 14));
        }
        // The gate's name on the wall beside it.
        p.sign(m - 3, 1, -1, Blocks.SPRUCE_WALL_SIGN, N, "自警団", "詰所", "watch post", "");
        p.sign(m + 3, 1, -1, Blocks.SPRUCE_WALL_SIGN, N, "魔法使いを", "見たら通報", "report", "sorcerers");
    }

    // ------------------------------------------------------------------------------------------------- the post

    static void building(B b) {
        Painter p = b.p;
        int x0 = bx0(b.w), z0 = bz0(b.d), x1 = x0 + BW - 1, z1 = b.d - 1, m = doorX(b.w);
        for (int y = 0; y <= ROOF; y++)
            for (int z = z0; z <= z1; z++)
                for (int x = x0; x <= x1; x++) {
                    boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                    if (edge) b.wallAt(x, y, z);
                }
        p.fill(x0 + 1, -1, z0 + 1, x1 - 1, -1, z1 - 1, Blocks.POLISHED_ANDESITE);
        p.fill(x0 + 1, SLAB, z0 + 1, x1 - 1, SLAB, z1 - 1, Blocks.SPRUCE_PLANKS);
        p.fill(x0, ROOF, z0, x1, ROOF, z1, b.pal.trim());
        p.walls(x0, z0, x1, z1, 0, 0, b.pal.plinth());
        p.walls(x0, z0, x1, z1, SLAB, SLAB, b.pal.trim());
        // Corner piers of patched masonry.
        for (int y = 0; y <= ROOF; y++)
            for (int[] c : new int[][]{{x0, z0}, {x1, z0}, {x0, z1}, {x1, z1}}) p.set(c[0], y, c[1], HoleKit.mod(ModBlocks.PATCHWORK_MASONRY));
        // The door, a canopy over it, the name board.
        p.door(m, 0, z0, Blocks.WAXED_WEATHERED_COPPER_DOOR, N, false);
        p.fill(m - 1, 3, z0 - 1, m + 1, 3, z0 - 1, Painter.slab(Blocks.POLISHED_ANDESITE_SLAB, true));
        p.lantern(m, 2, z0 - 1, true);
        p.fill(m - 3, 2, z0, m - 2, 2, z0, Blocks.WHITE_TERRACOTTA);
        p.sign(m - 3, 2, z0 - 1, Blocks.SPRUCE_WALL_SIGN, N, "自警団", "", "", "");
        p.sign(m - 2, 2, z0 - 1, Blocks.SPRUCE_WALL_SIGN, N, "詰所", "", "", "");
        // Slits below, barred windows above, all round.
        for (int x : new int[]{x0 + 2, x1 - 2}) {
            p.set(x, 1, z0, Blocks.IRON_BARS);
            p.fill(x, 6, z0, x, 7, z0, Blocks.IRON_BARS);
            p.fill(x, 6, z1, x, 7, z1, Blocks.IRON_BARS);
        }
        p.fill(m, 6, z0, m, 7, z0, Blocks.IRON_BARS);
        for (int z = z0 + 2; z <= z1 - 2; z += 4) {
            p.set(x0, 1, z, Blocks.IRON_BARS);
            p.set(x1, 1, z, Blocks.IRON_BARS);
            p.fill(x0, 6, z, x0, 7, z, Blocks.IRON_BARS);
            p.fill(x1, 6, z, x1, 7, z, Blocks.IRON_BARS);
        }
        if (x1 + 1 < b.w - 1) HoleKit.drainpipe(b, x1 + 1, z1 - 1, ROOF);
        if (x0 - 1 > 0) HoleKit.meter(b, x0 - 1, 1, z0 + 2, W);
    }

    /** Local x and z inside the building: 1..9 across, 1..7 deep. */
    static int bx(B b, int lx) {
        return bx0(b.w) + lx;
    }

    static int bz(B b, int lz) {
        return bz0(b.d) + lz;
    }

    static void groundFloor(B b) {
        Painter p = b.p;
        // The duty desk by the door: the alarm bell, a lamp, the log on its lectern, a stool.
        p.fill(bx(b, 1), 0, bz(b, 2), bx(b, 2), 0, bz(b, 2), Painter.slab(Blocks.DARK_OAK_SLAB, true));
        p.set(bx(b, 1), 1, bz(b, 2), Blocks.BELL.defaultBlockState().setValue(BlockStateProperties.BELL_ATTACHMENT, BellAttachType.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, E));
        p.set(bx(b, 2), 1, bz(b, 2), Blocks.LANTERN);
        p.set(bx(b, 1), 0, bz(b, 3), Blocks.LECTERN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, E)
                .setValue(BlockStateProperties.HAS_BOOK, true));
        HoleKit.stool(b, bx(b, 2), 0, bz(b, 3));
        // Wanted notices on the wall beside the desk [RECON].
        p.sign(bx(b, 1), 2, bz(b, 1), Blocks.SPRUCE_WALL_SIGN, S, "手配", "魔法使い", "仮面の男", "");
        p.sign(bx(b, 1), 2, bz(b, 4), Blocks.SPRUCE_WALL_SIGN, E, "見回り表", "夜番 3名", "", "");
        // The spears on their rack along the alley wall [CANON: the Militia's spears].
        for (int lz = 5; lz <= 6; lz++) {
            p.set(bx(b, 1), 0, bz(b, lz), Blocks.DARK_OAK_FENCE);
            p.set(bx(b, 1), 1, bz(b, lz), Blocks.DARK_OAK_FENCE);
            p.set(bx(b, 1), 2, bz(b, lz), Blocks.LIGHTNING_ROD);
        }
        p.chest(bx(b, 1), 0, bz(b, 7), E, HoleKit.GUARD);
        // The holding cell behind bars in the front right corner: a bench, the chains, a bucket.
        for (int y = 0; y < SLAB; y++) {
            for (int lz = 1; lz <= 4; lz++) p.set(bx(b, 6), y, bz(b, lz), Blocks.IRON_BARS);
            for (int lx = 7; lx <= 9; lx++) p.set(bx(b, lx), y, bz(b, 5), Blocks.IRON_BARS);
        }
        // Its door: iron, opened by the lever on the guards' side.
        p.door(bx(b, 6), 0, bz(b, 3), Blocks.IRON_DOOR, W, false);
        p.set(bx(b, 5), 0, bz(b, 3), Blocks.LEVER.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, W));
        p.set(bx(b, 9), 0, bz(b, 2), Painter.slab(Blocks.POLISHED_ANDESITE_SLAB, false));
        p.set(bx(b, 9), 0, bz(b, 3), Painter.slab(Blocks.POLISHED_ANDESITE_SLAB, false));
        p.fill(bx(b, 8), 2, bz(b, 4), bx(b, 8), 3, bz(b, 4), Blocks.CHAIN);
        p.set(bx(b, 7), 0, bz(b, 1), Blocks.CAULDRON);
        p.set(bx(b, 8), 0, bz(b, 1), Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 6));
        HoleKit.bulb(b, bx(b, 4), SLAB, bz(b, 3), 1);
    }

    /** The stair up the back wall, climbing to the left: five steps to the floor above. */
    static void stair(B b) {
        Painter p = b.p;
        for (int i = 0; i <= SLAB; i++) {
            int x = bx(b, 9 - i);
            p.set(x, i, bz(b, 7), Painter.stair(Blocks.SPRUCE_STAIRS, W, false));
            for (int y = i + 1; y <= i + 3; y++) if (y != SLAB || i != SLAB) p.set(x, y, bz(b, 7), Blocks.AIR);
        }
        // A rail along the stairwell; the ladder's foot beyond it stays open.
        p.fill(bx(b, 6), UP, bz(b, 6), bx(b, 8), UP, bz(b, 6), Blocks.SPRUCE_FENCE);
    }

    static void upstairs(B b) {
        Painter p = b.p;
        // Lockers along the alley wall, numbered [CANON: the Militia wore numbers on their chests].
        BlockState steel = HoleKit.mod(ModBlocks.GALVANIZED_PLATING);
        for (int lz = 1; lz <= 5; lz++) {
            for (int y = UP; y <= UP + 2; y++) p.set(bx(b, 1), y, bz(b, lz), steel);
            for (int y = UP; y <= UP + 1; y++) p.set(bx(b, 2), y, bz(b, lz), HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, E, true, y > UP));
            p.sign(bx(b, 2), UP + 2, bz(b, lz), Blocks.SPRUCE_WALL_SIGN, E, "No." + (lz * 3 + 1), "", "", "");
        }
        // Bunks along the brick side.
        p.bed(bx(b, 9), UP, bz(b, 1), S, Blocks.GRAY_BED);
        p.bed(bx(b, 9), UP, bz(b, 5), N, Blocks.BROWN_BED);
        p.barrel(bx(b, 9), UP, bz(b, 3), Direction.UP, null);
        // The card table.
        p.set(bx(b, 5), UP, bz(b, 3), Blocks.DARK_OAK_FENCE);
        p.set(bx(b, 5), UP + 1, bz(b, 3), Blocks.DARK_OAK_PRESSURE_PLATE);
        HoleKit.stool(b, bx(b, 4), UP, bz(b, 3));
        HoleKit.stool(b, bx(b, 6), UP, bz(b, 3));
        p.set(bx(b, 5), UP, bz(b, 4), Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        HoleKit.bulb(b, bx(b, 5), ROOF, bz(b, 3), 1);
        // The ladder to the roof in the back corner, its hatch open.
        p.fill(bx(b, 9), UP, bz(b, 7) , bx(b, 9), ROOF, bz(b, 7), Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, W));
        p.set(bx(b, 9), ROOF, bz(b, 7), Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, W));
    }

    /** The lookout: a barred parapet, a sandbag nest, the searchlight, the alarm bell on its post, the aerial. */
    static void rooftop(B b) {
        Painter p = b.p;
        int x0 = bx0(b.w), z0 = bz0(b.d), x1 = x0 + BW - 1, z1 = b.d - 1;
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                if (x != x0 && x != x1 && z != z0 && z != z1) continue;
                boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                p.set(x, ROOF + 1, z, corner ? HoleKit.mod(ModBlocks.PATCHWORK_MASONRY) : b.wall(x, ROOF + 1, z));
                p.set(x, ROOF + 2, z, corner ? HoleKit.mod(ModBlocks.PATCHWORK_MASONRY) : Blocks.IRON_BARS.defaultBlockState());
            }
        // The hatch, thrown open beside the ladder's head.
        p.set(bx(b, 8), ROOF + 1, bz(b, 7), HoleKit.trapdoor(Blocks.SPRUCE_TRAPDOOR, W, true, false));
        // The sandbag nest at the front, facing the street.
        Block bag = Blocks.MUD_BRICK_SLAB;
        for (int lx = 3; lx <= 7; lx++) p.set(bx(b, lx), ROOF + 1, bz(b, 1), Painter.slab(bag, false));
        p.set(bx(b, 3), ROOF + 1, bz(b, 2), Painter.slab(bag, false));
        p.set(bx(b, 7), ROOF + 1, bz(b, 2), Painter.slab(bag, false));
        // The searchlight on its stand, the bell on its post, the aerial.
        p.set(bx(b, 1), ROOF + 1, bz(b, 1), Blocks.POLISHED_ANDESITE);
        p.set(bx(b, 1), ROOF + 2, bz(b, 1), HoleKit.lit(Blocks.REDSTONE_LAMP));
        p.set(bx(b, 1), ROOF + 3, bz(b, 1), Painter.slab(Blocks.POLISHED_ANDESITE_SLAB, false));
        p.fill(bx(b, 9), ROOF + 1, bz(b, 1), bx(b, 9), ROOF + 3, bz(b, 1), Blocks.DARK_OAK_FENCE);
        p.set(bx(b, 9), ROOF + 4, bz(b, 1), Painter.slab(Blocks.DARK_OAK_SLAB, false));
        p.set(bx(b, 9), ROOF + 4, bz(b, 2), Painter.slab(Blocks.DARK_OAK_SLAB, false));
        p.set(bx(b, 9), ROOF + 3, bz(b, 2), Blocks.BELL.defaultBlockState().setValue(BlockStateProperties.BELL_ATTACHMENT, BellAttachType.CEILING)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, S));
        p.fill(bx(b, 1), ROOF + 1, bz(b, 7), bx(b, 1), ROOF + 4, bz(b, 7), Blocks.CHAIN);
        p.set(bx(b, 1), ROOF + 5, bz(b, 7), Blocks.LIGHTNING_ROD);
    }

    /** The sentry box, the floodlight, the drum fire; on a bigger yard, straw dummies and barrels about it. */
    static void yard(B b) {
        Painter p = b.p;
        int w = b.w, m = doorX(w), bz = bz0(b.d);
        // The sentry box inside the gate on the right, its window on the street.
        int sx = m + 3;
        if (sx + 2 < w - 1 && bz >= 5) {
            for (int y = 0; y <= 2; y++)
                for (int x = sx; x <= sx + 2; x++)
                    for (int z = 1; z <= 3; z++)
                        if (x == sx || x == sx + 2 || z == 1 || z == 3) p.set(x, y, z, HoleKit.mod(ModBlocks.GALVANIZED_PLATING));
            p.set(sx + 1, 1, 1, Blocks.GLASS_PANE);
            p.set(sx, 1, 2, Blocks.GLASS_PANE);
            p.door(sx + 1, 0, 3, Blocks.SPRUCE_DOOR, S, false);
            p.fill(sx, 3, 1, sx + 2, 3, 4, Painter.slab(Blocks.POLISHED_ANDESITE_SLAB, false));
            HoleKit.stool(b, sx + 1, 0, 2);
            p.lantern(sx + 1, 2, 2, true);
        }
        // The floodlight on its pole at the yard's left front.
        int fx = Math.max(1, m - 5);
        p.fill(fx, 0, 2, fx, 4, 2, Blocks.DARK_OAK_FENCE);
        p.set(fx, 5, 2, HoleKit.lit(Blocks.REDSTONE_LAMP));
        p.set(fx, 6, 2, Painter.slab(Blocks.POLISHED_ANDESITE_SLAB, false));
        // A drum fire and a barrel by it.
        int cz = Math.max(4, bz - 3);
        if (fx + 1 < m - 1) {
            HoleKit.campfire(b, fx, 0, cz, true);
            p.set(fx + 1, 0, cz, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        }
        // The rest of the yard, wherever it is clear of the way to the door.
        for (int z = 2; z < bz - 1; z++)
            for (int x = 2; x < w - 2; x++) {
                // Clear of the way in and of the yard's front right corner, where the sentry stands watch.
                if (Math.abs(x - m) <= 2 || x >= w - 5 && z <= 4 || !p.get(x, 0, z).isAir() || !p.get(x, 0, z - 1).isAir()) continue;
                long h = b.h(x, 0, z);
                int k = (int) Math.floorMod(h, 29);
                if (k == 0) {
                    p.set(x, 0, z, Blocks.DARK_OAK_FENCE);
                    p.set(x, 1, z, Blocks.HAY_BLOCK);
                    p.set(x, 2, z, Blocks.TARGET);
                } else if (k == 2) {
                    p.set(x, 0, z, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
                }
            }
    }
}
