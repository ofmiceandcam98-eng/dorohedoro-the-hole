package com.dorohedoro.hole.worldgen.hole;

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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;

import static com.dorohedoro.hole.worldgen.hole.HoleKit.E;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.N;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.S;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.SH;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.W;

/**
 * The Hole Central Hospital's Magic Victim Ward [CANON: "Hole Central Hospital Magic Victim Ward", run by Dr. Vaux; the
 * city built the ward for people hurt or changed by magic after Shin wiped out the militia (Chapter 18)]. Drawn from the
 * manga's panels (Chapters 2, 4, 9, 18, 19):
 * <ul>
 *   <li>the building [CANON]: a five-storey block of patched concrete under a low gable roof cluttered with aerials and
 *       wire, rows of small windows with railings and air-conditioning units, a huge 病 ("sick") painted on its end
 *       walls, and a small door under a board reading 中央病院 (Central Hospital) with a cross;</li>
 *   <li>the ward [CANON]: a long concrete hall, plain beds along one wall under racks of hanging tubes, big machine
 *       cabinets along the other with hoses across the floor, a roll shutter at the end;</li>
 *   <li>the operating theatre [CANON: Shin cut his arms with its laser scalpel; Vaux and Kasukabe operated on Nikaido
 *       there]; patients' rooms off corridors [CANON: Nikaido's room, Chapter 19];</li>
 *   <li>the dissection room [CANON: "Hole Main Hospital Dissection Room B4", double doors with windows and a keypad] in
 *       the basement, its formalin jars [CANON: Kaiman kept his severed head in formalin here, until it was stolen];</li>
 *   <li>the incinerator [CANON, Chapter 4: Vaux sends Kaiman to throw a bag in; a machine between black-and-yellow
 *       striped posts under a 危険 ("danger") sign, on a plank floor under the night sky] in the back yard;</li>
 *   <li>Vaux's office with its card table [CANON: he plays cards with Kaiman, and loses]; the notice of the baseball
 *       match against the Heiwa Clinic Sharks [CANON: the hospital's team is the Worms]; the power room [RECON, after the
 *       blackout of Chapter 9].</li>
 * </ul>
 * Room sizes, the floor plan and the furnishing are [RECON]. The frame is drawn as seen from the street: x = 0 is the
 * viewer's left ({@link Painter#mirrored}).
 */
public final class HoleHospital {
    private HoleHospital() {}

    /** The block's depth; the rest of the lot is the back yard. */
    public static final int BD = 15;
    /** The stair's row: flights climb east along it, stacked from the basement to the top storey. */
    public static final int SZ = BD - 2;
    /** The ward's east wall on the ground storey. */
    public static final int WL = 13;
    /** The basement's walls and the first-storey operating theatre's room count. */
    static final int BASE_Y = -SH;

    /** The lot the city carves for the hospital: the frame is two less each way. */
    public static final int LOT_W = 43, LOT_D = 32;

    public static boolean fits(int w, int d) {
        return w >= 41 && w <= 47 && d >= 28 && d <= 40;
    }

    /** [CANON] five storeys; four where the world is set lower. */
    public static int storeys(int maxFloors) {
        return Math.max(4, Math.min(5, maxFloors));
    }

    public static int mid(int w) {
        return w / 2;
    }

    /** The x of the bottom step of every flight. */
    public static int stairX(int w) {
        return w / 2 - 1;
    }

    /** The office's west wall on the ground storey. */
    public static int wr(int w) {
        return w - 14;
    }

    /** The incinerator's middle. */
    public static int incineratorX(int w) {
        return w - 9;
    }

    /** The dissection room's east wall in the basement. */
    public static int dissectionWall(int w) {
        return stairX(w) - 2;
    }

    /** The front rooms of an upper storey, [x0, x1] each, partition walls between. */
    public static List<int[]> frontRooms(int w) {
        return rooms(1, w - 2);
    }

    /** Inner walls: grubby white over an old hospital's green dado [RECON]. */
    static final Block INNER = Blocks.CALCITE, DADO = Blocks.GREEN_TERRACOTTA;
    static final Block FLOOR = Blocks.POLISHED_ANDESITE;

    // -------------------------------------------------------------------------------------------------------- the 病

    /** 病 ("sick"), brushed big on the end walls [CANON]; '#' is paint. Thirteen across, fourteen down. */
    static final String[] GLYPH = {
            "......##.....",
            ".......##....",
            "..###########",
            "..#..........",
            "#.#.#######..",
            ".##....#.....",
            "..#.#######..",
            "#.#.#..#..#..",
            ".##.#.#.#.#..",
            "..#.#.#.#.#..",
            "..#.##...##..",
            ".#..#.....#..",
            ".#..#.....#..",
            "#...#....##..",
    };

    // ----------------------------------------------------------------------------------------------------- building

    public static void paint(Canvas c, TownFrame frame, Lot lot, int maxFloors) {
        Painter p = Painter.mirrored(frame, CityPlan.GROUND_Y, lot.hash(), new CanvasSink(c));
        build(new B(p, HoleKit.concrete(), lot.hash()), storeys(maxFloors));
    }

    static void build(B b, int storeys) {
        Painter p = b.p;
        int w = b.w, roofY = storeys * SH;
        HoleKit.site(b, roofY + 8, 0);
        yardGround(b);
        basementShell(b);
        HoleKit.shell(b, 0, 0, w - 1, BD - 1, storeys);
        for (int k = 0; k < storeys; k++) p.fill(1, k * SH - 1, 1, w - 2, k * SH - 1, BD - 2, FLOOR);
        bands(b, storeys);
        patches(b, storeys);
        ground(b);
        for (int k = 1; k < storeys; k++) storey(b, k, storeys);
        basement(b);
        for (int k = -1; k <= storeys - 2; k++) HoleKit.flight(b, stairX(w), SZ, k * SH, E, b.pal.stairs());
        front(b, storeys);
        glyphs(b, storeys);
        roof(b, roofY);
        yard(b);
    }

    /** A projecting lip at every slab line, front and back (the yard starts behind the block, not at the lot's end). */
    static void bands(B b, int storeys) {
        for (int k = 1; k < storeys; k++) {
            int y = k * SH - 1;
            for (int x = 0; x < b.w; x++) {
                b.p.set(x, y, -1, b.trimSlab(false));
                b.p.set(x, y, BD, b.trimSlab(false));
            }
        }
    }

    /** [CANON] the walls are patched all over: panels of other concrete set in where the old came away. */
    static void patches(B b, int storeys) {
        TownRandom r = b.r;
        int top = storeys * SH - 2, w = b.w;
        for (int i = 0; i < w * storeys / 5; i++) {
            int face = r.nextInt(4), along = face < 2 ? w : BD;
            int a = 1 + r.nextInt(along - 4), y = r.nextInt(top), len = 2 + r.nextInt(2), h = 1 + r.nextInt(2);
            BlockState patch = r.nextInt(3) == 0 ? b.pal.stain() : b.pal.aged();
            for (int s = 0; s < len; s++)
                for (int t = 0; t < h; t++) {
                    if (y + t > top) continue;
                    switch (face) {
                        case 0 -> b.p.set(a + s, y + t, 0, patch);
                        case 1 -> b.p.set(a + s, y + t, BD - 1, patch);
                        case 2 -> b.p.set(0, y + t, Math.min(BD - 2, a + s), patch);
                        default -> b.p.set(w - 1, y + t, Math.min(BD - 2, a + s), patch);
                    }
                }
        }
    }

    /** An inner wall along x (at z) or along z (at x), three high from {@code base}: a grey dado under white. */
    static void wallZ(B b, int z, int x0, int x1, int base) {
        b.p.fill(x0, base, z, x1, base, z, DADO);
        b.p.fill(x0, base + 1, z, x1, base + 2, z, INNER);
    }

    static void wallX(B b, int x, int z0, int z1, int base) {
        b.p.fill(x, base, z0, x, base, z1, DADO);
        b.p.fill(x, base + 1, z0, x, base + 2, z1, INNER);
    }

    // ------------------------------------------------------------------------------------------------- ground storey

    static void ground(B b) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, mid = mid(w), wr = wr(w), sx = stairX(w);
        wallX(b, WL, 1, BD - 2, 0);
        wallX(b, wr, 1, BD - 2, 0);
        p.door(WL, 0, 7, Blocks.BIRCH_DOOR, E, false);
        p.door(wr, 0, 3, Blocks.BIRCH_DOOR, W, false);
        p.door(wr, 0, 11, Blocks.BIRCH_DOOR, W, false);
        p.sign(WL + 1, 2, 7, Blocks.BIRCH_WALL_SIGN, E, "", "MAGIC VICTIM", "WARD", "");
        p.sign(wr - 1, 2, 3, Blocks.BIRCH_WALL_SIGN, W, "", "Dr. VAUX", "", "");
        p.sign(wr - 1, 2, 11, Blocks.BIRCH_WALL_SIGN, W, "", "STAFF", "ONLY", "");

        // The lobby: benches down the west wall, the gurney the doctor rushes patients in on [CANON, Episode 1], the
        // reception counter by the stair, a nurse behind it.
        for (int z = 2; z <= 5; z++) p.set(WL + 1, 0, z, Painter.stair(Blocks.BIRCH_STAIRS, W, false));
        for (int z = 9; z <= 11; z++) p.set(WL + 1, 0, z, Painter.stair(Blocks.BIRCH_STAIRS, W, false));
        p.set(WL + 1, 0, 1, HoleKit.pot(r));
        // A row of seats facing the door, plants, the visiting notice [RECON].
        for (int x = WL + 3; x <= WL + 6; x++) p.set(x, 0, 6, Painter.stair(Blocks.BIRCH_STAIRS, S, false));
        p.set(WL + 2, 0, 6, Blocks.POTTED_FERN.defaultBlockState());
        p.set(WL + 1, 0, BD - 2, Blocks.POTTED_FERN.defaultBlockState());
        p.set(WL + 2, 0, BD - 2, Blocks.CAULDRON.defaultBlockState());
        p.sign(WL + 3, 1, 1, Blocks.BIRCH_WALL_SIGN, S, "VISITING", "HOURS", "", "none");
        p.sign(mid + 3, 1, 1, Blocks.BIRCH_WALL_SIGN, S, "NO SMOKING", "", "(the doctors", "smoke outside)");
        p.set(wr - 1, 0, 1, Blocks.POTTED_FERN.defaultBlockState());
        p.bed(WL + 4, 0, 3, E, Blocks.WHITE_BED);
        for (int z = 8; z <= 11; z++) p.set(wr - 2, 0, z, Painter.axis(Blocks.STRIPPED_BIRCH_LOG, Direction.Axis.Z));
        p.set(wr - 2, 1, 9, Blocks.BELL.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.FLOOR));
        p.set(wr - 2, 1, 11, Blocks.BREWING_STAND.defaultBlockState());
        p.set(wr - 1, 0, 8, Painter.stair(Blocks.BIRCH_STAIRS, E, false));
        HoleKit.bulb(b, mid, SH - 1, 3, 0);
        HoleKit.bulb(b, mid, SH - 1, 8, 0);
        HoleKit.bulb(b, WL + 3, SH - 1, 11, 0);
        p.probe("lobby", mid, 0, 5);

        ward(b);
        office(b);
        // Back doors to the yard: from the lobby, and from the dispensary.
        p.door(sx - 3, 0, BD - 1, Blocks.SPRUCE_DOOR, S, false);
        p.door(w - 3, 0, BD - 1, Blocks.SPRUCE_DOOR, S, false);
    }

    /** Who lives here: the nurse behind the reception counter [RECON]. Spawned by {@link HoleResidents}. */
    static void residents(Painter p) {
        p.villager(wr(p.w()) - 1, 0, 10, VillagerProfession.CLERIC);
    }

    /**
     * The Magic Victim Ward [CANON panel, Chapter 2]: plain beds against the back wall under a rack of hanging tubes,
     * the machine cabinets along the front with their hoses across the floor, drains in the concrete, a roll shutter
     * at the end.
     */
    static void ward(B b) {
        Painter p = b.p;
        BlockState rod = Blocks.LIGHTNING_ROD.defaultBlockState();
        HoleKit.pipeX(b, 1, WL - 1, 2, BD - 2);
        int[] beds = {2, 5, 8, 11};
        for (int x : beds) {
            p.bed(x, 0, BD - 3, S, Blocks.LIGHT_GRAY_BED);
            p.set(x + 1, 1, BD - 2, Blocks.CHAIN.defaultBlockState());
            p.set(x - 1, 0, BD - 4, rod);
            p.set(x - 1, 1, BD - 4, rod);
        }
        // Three cabinets, each a hose to a bed (or two).
        int[][] machines = {{2, 2}, {6, 5}, {10, 11}};
        for (int[] m : machines) {
            int x = m[0];
            p.fill(x, 0, 2, x + 1, 0, 3, Blocks.POLISHED_ANDESITE);
            p.set(x, 1, 2, Blocks.POLISHED_ANDESITE);
            p.set(x + 1, 1, 2, Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, S));
            p.set(x, 1, 3, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, S, false, false));
            p.set(x + 1, 1, 3, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, S, false, false));
            int bed = m[1];
            hose(b, x, bed);
        }
        hose(b, 7, 8);
        p.set(5, 0, 6, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, false, false));
        p.set(9, 0, 7, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, false, false));
        // The roll shutter in the end wall.
        for (int z = 6; z <= 8; z++)
            for (int y = 0; y <= 2; y++) p.set(0, y, z, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, E, true, false));
        for (int x = 3; x <= WL - 2; x += 4) HoleKit.bulb(b, x, SH - 1, 7, 0);
        p.probe("ward", 6, 0, 7);
    }

    /** A hose across the floor from a cabinet at x to the bed at {@code bed}: out, along, and in to the bed's foot. */
    static void hose(B b, int x, int bed) {
        BlockState hose = Blocks.GRAY_CARPET.defaultBlockState();
        for (int z = 4; z <= 8; z++) b.p.set(x, 0, z, hose);
        for (int i = Math.min(x, bed); i <= Math.max(x, bed); i++) b.p.set(i, 0, 8, hose);
        for (int z = 8; z <= BD - 4; z++) if (b.p.get(bed, 0, z).isAir()) b.p.set(bed, 0, z, hose);
    }

    /** Dr. Vaux's office [CANON: Vaux], his card table [CANON: cards with Kaiman] and coffee; the dispensary behind. */
    static void office(B b) {
        Painter p = b.p;
        int w = b.w, wr = wr(w), x0 = wr + 1, x1 = w - 2;
        wallZ(b, 7, x0, x1, 0);
        p.door(x0 + 2, 0, 7, Blocks.BIRCH_DOOR, S, false);
        // The desk under the window, his chair, the skull on its stand [RECON].
        p.barrel(x1 - 3, 0, 1, Direction.UP, HoleKit.CLINIC);
        p.set(x1 - 2, 0, 1, Blocks.SPRUCE_PLANKS);
        p.set(x1 - 3, 1, 1, Blocks.LANTERN.defaultBlockState());
        p.set(x1 - 2, 1, 1, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        p.set(x1 - 2, 0, 2, Painter.stair(Blocks.SPRUCE_STAIRS, S, false));
        p.set(x1, 0, 1, Blocks.DARK_OAK_FENCE);
        p.set(x1, 1, 1, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 4));
        // The card table, a chair either side.
        p.set(x0 + 4, 0, 4, Blocks.DARK_OAK_FENCE);
        p.set(x0 + 4, 1, 4, Blocks.SPRUCE_PRESSURE_PLATE);
        p.set(x0 + 3, 0, 4, Painter.stair(Blocks.SPRUCE_STAIRS, W, false));
        p.set(x0 + 5, 0, 4, Painter.stair(Blocks.SPRUCE_STAIRS, E, false));
        // The coffee and the bookcase along the east wall.
        p.set(x1, 0, 4, Painter.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z));
        p.set(x1, 1, 4, Blocks.BREWING_STAND.defaultBlockState());
        p.set(x1, 0, 5, Blocks.WATER_CAULDRON.defaultBlockState());
        p.set(x1, 0, 6, Blocks.BOOKSHELF);
        p.set(x1, 1, 6, Blocks.BOOKSHELF);
        HoleKit.bulb(b, x0 + 4, SH - 1, 3, 0);
        p.probe("office", x0 + 4, 0, 3);
        // The dispensary: shelves of stock along the back wall, sheets, a basin.
        for (int x = x0 + 1; x <= x1 - 3; x++) {
            p.barrel(x, 0, BD - 2, N, (x & 1) == 0 ? HoleKit.CLINIC : null);
            if ((x & 1) == 1) p.set(x, 1, BD - 2, Blocks.BREWING_STAND.defaultBlockState());
            else p.set(x, 1, BD - 2, Blocks.WHITE_STAINED_GLASS);
        }
        p.set(x1, 0, 9, Blocks.WHITE_WOOL);
        p.set(x1, 1, 9, Blocks.WHITE_WOOL);
        p.set(x1, 0, 10, Blocks.WHITE_WOOL);
        p.set(x1, 0, 11, Blocks.WATER_CAULDRON.defaultBlockState());
        HoleKit.bulb(b, x0 + 4, SH - 1, 10, 0);
    }

    // ------------------------------------------------------------------------------------------------- upper storeys

    /** Rooms of about five across over [a, z], with a wall between each: [x0, x1] each. */
    static List<int[]> rooms(int a, int z) {
        int total = z - a + 1, n = Math.max(1, (total + 1) / 6), inner = total - (n - 1);
        List<int[]> out = new ArrayList<>();
        int x = a;
        for (int i = 0; i < n; i++) {
            int width = inner / n + (i < inner % n ? 1 : 0);
            out.add(new int[]{x, x + width - 1});
            x += width + 1;
        }
        return out;
    }

    /** An upper storey: the corridor through the middle, rooms in front and behind, the stair hall at the back. */
    static void storey(B b, int k, int storeys) {
        Painter p = b.p;
        int w = b.w, base = k * SH, sx = stairX(w), mid = mid(w);
        wallZ(b, 6, 1, w - 2, base);
        wallZ(b, 9, 1, sx - 2, base);
        wallZ(b, 9, sx + 5, w - 2, base);
        wallX(b, sx - 2, 10, BD - 2, base);
        wallX(b, sx + 5, 10, BD - 2, base);
        for (int x = 4; x <= w - 4; x += 6) HoleKit.bulb(b, x, base + SH - 1, 7, 0);
        HoleKit.bulb(b, sx + 1, base + SH - 1, 11, 0);
        // A wheelchair-less hospital: a spare gurney at the corridor's end.
        p.bed(w - 3, base, 8, E, Blocks.WHITE_BED);

        List<int[]> front = frontRooms(w);
        for (int i = 0; i < front.size(); i++) {
            int[] u = front.get(i);
            if (k == 1 && i == 0 && front.size() > 2) {
                int[] next = front.get(1);
                theatre(b, base, u[0], next[1]);
                i++;
                continue;
            }
            if (i > 0) wallX(b, u[0] - 1, 1, 5, base);
            room(b, k, storeys, u[0], u[1], true, i);
        }
        if (k == 1 && front.size() > 2) wallX(b, front.get(2)[0] - 1, 1, 5, base);
        List<int[]> back = new ArrayList<>(rooms(1, sx - 3));
        back.addAll(rooms(sx + 6, w - 2));
        for (int i = 0; i < back.size(); i++) {
            int[] u = back.get(i);
            if (u[0] > 1 && u[0] != sx + 6) wallX(b, u[0] - 1, 10, BD - 2, base);
            room(b, k, storeys, u[0], u[1], false, i + 100);
        }
        // Front windows: one or two a room, none behind the board and the cross on the first storey.
        for (int[] u : front) {
            int span = u[1] - u[0] + 1;
            int[] xs = span >= 7 ? new int[]{u[0] + 1, u[1] - 1} : new int[]{(u[0] + u[1]) / 2};
            for (int x : xs) {
                if (k == 1 && x >= mid - 5 && x <= mid + 8) continue;
                frontWindow(b, x, base);
            }
        }
        for (int[] u : back) HoleKit.window(b, (u[0] + u[1]) / 2, base, BD - 1, S, HoleKit.glazing(b, false));
        if (k == 1) p.probe("corridor", 3, base, 7);
    }

    /** A front window with its sill; some with a railing over the sill or an air-conditioner beside [CANON panels]. */
    static void frontWindow(B b, int x, int base) {
        TownRandom r = b.r;
        HoleKit.window(b, x, base, 0, N, HoleKit.glazing(b, false));
        int roll = r.nextInt(10);
        if (roll < 3) b.p.set(x, base + 1, -1, Blocks.IRON_BARS.defaultBlockState());
        else if (roll < 5) HoleKit.airCon(b, x + 1, base + 1, -1, N);
    }

    /**
     * A patients' room. Front rooms put the bed's head to the street wall, back rooms to the yard wall. Kinds: a single
     * room, a double with a curtain, Nikaido's room [CANON, Chapter 19], a store, the linen room under the roof.
     */
    static void room(B b, int k, int storeys, int x0, int x1, boolean front, int index) {
        Painter p = b.p;
        TownRandom r = b.r;
        int base = k * SH, wallZ = front ? 6 : 9, corridor = front ? 7 : 8;
        int outer = front ? 1 : BD - 2, inner = front ? 2 : BD - 3, step = front ? 1 : -1;
        Direction head = front ? N : S, toCorridor = front ? S : N;
        int doorX = x0 + 1;
        p.door(doorX, base, wallZ, Blocks.BIRCH_DOOR, toCorridor, false);
        boolean nikaido = k == 2 && front && index == 2;
        boolean store = !front && (k == storeys - 1 || r.nextInt(5) == 0);
        if (nikaido) {
            p.sign(doorX + 1, base + 1, corridor, Blocks.BIRCH_WALL_SIGN, toCorridor, "", "NIKAIDO", "二階堂", "");
        }
        HoleKit.bulb(b, (x0 + x1) / 2, base + SH - 1, front ? 3 : 11, 0);
        if (store) {
            // Linen and stock: stacked sheets, a basin, boxes, a chest.
            for (int x = x0; x <= x1; x++) {
                if (x == doorX) continue;
                Block block = (x & 1) == 0 ? Blocks.WHITE_WOOL : Blocks.BARREL;
                p.set(x, base, outer, block);
                if (r.nextInt(2) == 0) p.set(x, base + 1, outer, (x & 1) == 0 ? Blocks.WHITE_WOOL : Blocks.LIGHT_GRAY_WOOL);
            }
            p.chest(x1, base, inner + step, front ? W : W, HoleKit.CLINIC);
            p.set(x0, base, inner + step, Blocks.CAULDRON.defaultBlockState());
            return;
        }
        int width = x1 - x0 + 1;
        Block bed = nikaido ? Blocks.WHITE_BED : r.nextInt(4) == 0 ? Blocks.LIGHT_GRAY_BED : Blocks.WHITE_BED;
        BlockState rod = Blocks.LIGHTNING_ROD.defaultBlockState();
        if (width >= 7 && !nikaido) {
            // A double: a curtain between the beds.
            p.bed(x0 + 1, base, inner, head, bed);
            p.bed(x1 - 1, base, inner, head, bed);
            int c = (x0 + x1) / 2;
            p.set(c, base, outer, Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState());
            p.set(c, base + 1, outer, Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState());
            p.set(c, base, inner, Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState());
            p.set(c, base + 1, inner, Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState());
            p.set(x0, base, outer, rod);
            p.set(x0, base + 1, outer, rod);
            p.barrel(x1, base, outer, Direction.UP, r.nextInt(4) == 0 ? HoleKit.CLINIC : null);
            return;
        }
        p.bed(x1 - 1, base, inner, head, bed);
        p.barrel(x1, base, outer, Direction.UP, r.nextInt(4) == 0 ? HoleKit.CLINIC : null);
        p.set(x1, base + 1, outer, nikaido ? Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true) : HoleKit.pot(r));
        // The drip stand by the bed's head, the visitor's chair.
        p.set(x1 - 2, base, outer, rod);
        p.set(x1 - 2, base + 1, outer, rod);
        p.set(x0, base, inner + step, Painter.stair(Blocks.BIRCH_STAIRS, W, false));
        if (nikaido) {
            p.set(x0, base, outer, Blocks.RED_CARPET);
            p.probe("nikaido", x0 + 1, base, inner + step);
        }
    }

    /**
     * The operating theatre [CANON]: the table under its lamp, the laser scalpel on its arm over the table [CANON: the
     * "laser bistoury" Shin used on his own arms], instrument stands, the scrub basins.
     */
    static void theatre(B b, int base, int x0, int x1) {
        Painter p = b.p;
        int cx = (x0 + x1) / 2;
        p.bed(cx, base, 3, W, Blocks.WHITE_BED);
        p.set(cx, base + 2, 3, Blocks.PEARLESCENT_FROGLIGHT);
        p.set(cx - 1, base + 2, 3, Blocks.PEARLESCENT_FROGLIGHT);
        HoleKit.pipeX(b, cx + 2, x1, base + 2, 2);
        p.set(cx + 1, base + 2, 2, Blocks.END_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
        p.set(cx + 1, base, 4, Blocks.BREWING_STAND.defaultBlockState());
        p.set(cx - 2, base, 4, Blocks.BREWING_STAND.defaultBlockState());
        p.set(x0, base, 4, Blocks.WATER_CAULDRON.defaultBlockState());
        p.set(x0, base, 5, Blocks.WATER_CAULDRON.defaultBlockState());
        p.barrel(x1, base, 1, Direction.UP, HoleKit.CLINIC);
        p.set(x1, base, 5, Blocks.LIGHTNING_ROD.defaultBlockState());
        p.set(x1 - 1, base, 5, Blocks.LIGHTNING_ROD.defaultBlockState());
        p.set(x0, base, 1, Blocks.CAULDRON.defaultBlockState());
        p.door(x0 + 1, base, 6, Blocks.BIRCH_DOOR, S, false);
        p.door(x1 - 1, base, 6, Blocks.BIRCH_DOOR, S, true);
        p.sign(x0 + 2, base + 2, 7, Blocks.BIRCH_WALL_SIGN, S, "", "OPERATING", "THEATRE", "");
        HoleKit.bulb(b, x0 + 2, base + SH - 1, 2, 0);
        HoleKit.bulb(b, x1 - 2, base + SH - 1, 2, 0);
        p.probe("theatre", cx, base, 4);
    }

    // ------------------------------------------------------------------------------------------------------ basement

    /** The basement's walls and floor, sunk under the middle of the block. */
    static void basementShell(B b) {
        Painter p = b.p;
        int bx0 = 7, bx1 = b.w - 8, y = BASE_Y;
        p.fill(bx0, y - 1, 0, bx1, -2, BD - 1, Blocks.STONE_BRICKS);
        p.air(bx0 + 1, y, 1, bx1 - 1, -2, BD - 2);
        p.fill(bx0 + 1, y - 1, 1, bx1 - 1, y - 1, BD - 2, FLOOR);
    }

    /**
     * The basement: the dissection room [CANON: "Dissection Room B4"], its double doors with their keypad; the store
     * by the stair; the power room [RECON, Chapter 9's blackout].
     */
    static void basement(B b) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, y = BASE_Y, sx = stairX(w), dx = dissectionWall(w), gx = sx + 6, bx0 = 7, bx1 = w - 8;
        wallX(b, dx, 1, BD - 2, y);
        wallX(b, gx, 1, BD - 2, y);
        p.door(dx, y, 7, Blocks.BIRCH_DOOR, E, false);
        p.door(dx, y, 8, Blocks.BIRCH_DOOR, E, true);
        p.sign(dx + 1, y + 2, 7, Blocks.BIRCH_WALL_SIGN, E, "DISSECTION", "ROOM", "B4", "");
        p.set(dx + 1, y + 1, 6, Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL).setValue(BlockStateProperties.HORIZONTAL_FACING, E));
        p.door(gx, y, 7, Blocks.SPRUCE_DOOR, W, false);
        p.sign(gx - 1, y + 2, 7, Blocks.BIRCH_WALL_SIGN, W, "", "POWER", "keep shut", "");

        // The dissection room.
        int x0 = bx0 + 1, x1 = dx - 1;
        BlockState table = Painter.slab(Blocks.SMOOTH_STONE_SLAB, true);
        for (int z : new int[]{4, 10}) {
            p.set(x0 + 3, y, z, table);
            p.set(x0 + 4, y, z, table);
            HoleKit.bulb(b, x0 + 3, -1, z, 0);
        }
        p.set(x0 + 3, y + 1, 4, Blocks.WHITE_CARPET);
        p.set(x0 + 4, y + 1, 4, Blocks.WHITE_CARPET);
        p.set(x0 + 4, y, 7, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, false, false));
        p.set(x0 + 6, y, 4, Blocks.GRINDSTONE);
        p.set(x0 + 6, y, 5, Blocks.BREWING_STAND.defaultBlockState());
        p.set(x1, y, 2, Blocks.WATER_CAULDRON.defaultBlockState());
        p.set(x1, y, 3, Blocks.CAULDRON.defaultBlockState());
        // The jars down the west wall [CANON: formalin]; one place empty, with its label [CANON: Kaiman's head, stolen].
        Block[] jars = {Blocks.YELLOW_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.LIME_STAINED_GLASS, Blocks.GLASS};
        for (int z = 2; z <= BD - 4; z++) {
            p.set(x0, y, z, Blocks.SPRUCE_PLANKS);
            if (z == 6) {
                p.sign(x0 + 1, y + 1, z, Blocks.BIRCH_WALL_SIGN, E, "KAIMAN", "(head)", "", "- missing -");
                continue;
            }
            p.set(x0, y + 1, z, jars[r.nextInt(jars.length)]);
            if (r.nextInt(3) > 0) p.set(x0, y + 2, z, jars[r.nextInt(jars.length)]);
        }
        // The cold drawers along the back wall.
        for (int x = x0 + 1; x <= x1 - 1; x++) {
            for (int yy = y; yy <= y + 2; yy++) {
                p.set(x, yy, BD - 2, Blocks.POLISHED_ANDESITE);
                p.set(x, yy, BD - 3, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, true, false));
            }
        }
        HoleKit.bulb(b, x0 + 4, -1, 7, 0);
        p.probe("dissection", x0 + 4, y, 7);

        // The store by the stair: old beds, boxes of stock.
        p.bed(dx + 2, y, 2, E, Blocks.LIGHT_GRAY_BED);
        p.barrel(gx - 1, y, 1, Direction.UP, HoleKit.CLINIC);
        p.barrel(gx - 2, y, 1, Direction.UP, null);
        p.set(gx - 1, y + 1, 1, Blocks.BARREL);
        p.set(dx + 1, y, 1, Blocks.WHITE_WOOL);
        HoleKit.bulb(b, sx + 1, -1, 4, 0);
        HoleKit.bulb(b, sx + 1, -1, 10, 0);

        // The power room: the generator, its pipes, the fuse levers.
        int g0 = gx + 1, g1 = bx1 - 1;
        for (int x = g0 + 2; x <= g1 - 1; x++) {
            p.set(x, y, BD - 4, (x & 1) == 0 ? HoleKit.lit(Blocks.BLAST_FURNACE).setValue(BlockStateProperties.HORIZONTAL_FACING, N)
                    : Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, N));
            p.fill(x, y, BD - 3, x, y + 1, BD - 2, Blocks.POLISHED_DEEPSLATE);
            p.set(x, y + 1, BD - 4, Blocks.POLISHED_DEEPSLATE);
        }
        HoleKit.pipeX(b, g0, g1, y + 2, 1);
        HoleKit.pipeZ(b, 1, BD - 4, y + 2, g1);
        for (int z = 3; z <= 5; z++)
            p.set(g1, y + 1, z, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, W));
        p.sign(g1, y + 1, 6, Blocks.BIRCH_WALL_SIGN, W, "", "FUSES", "do not touch", "");
        p.set(g0, y, 1, Blocks.CAULDRON.defaultBlockState());
        p.set(g0, y, 2, Blocks.BARREL);
        HoleKit.bulb(b, g0 + 2, -1, 6, 0);
        p.probe("power", g0 + 2, y, 6);
    }

    // -------------------------------------------------------------------------------------------------- the outside

    /** The street front: the board over the door, the cross, the notices, lamps, drainpipes, the ground windows. */
    static void front(B b, int storeys) {
        Painter p = b.p;
        int w = b.w, mid = mid(w), top = storeys * SH - 1;
        for (int x = -1; x <= w; x++) p.set(x, -1, -1, Blocks.POLISHED_ANDESITE);
        p.door(mid, 0, 0, Blocks.BIRCH_DOOR, N, false);
        for (int x : new int[]{mid - 1, mid + 1}) {
            p.set(x, 1, 0, Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState());
            p.set(x, 2, 0, Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState());
        }
        // The board [CANON: 中央病院 with a cross], the names in English under the characters.
        p.fill(mid - 4, SH, 0, mid + 3, SH + 1, 0, Blocks.WHITE_CONCRETE);
        p.set(mid - 4, SH, 0, Blocks.POLISHED_BLACKSTONE);
        p.set(mid - 4, SH + 1, 0, Blocks.POLISHED_BLACKSTONE);
        p.set(mid + 3, SH, 0, Blocks.POLISHED_BLACKSTONE);
        p.set(mid + 3, SH + 1, 0, Blocks.POLISHED_BLACKSTONE);
        String[] chars = {"中", "央", "病", "院"};
        for (int i = 0; i < 4; i++) p.sign(mid - 2 + i, SH + 1, -1, Blocks.BIRCH_WALL_SIGN, N, "", chars[i], "", "");
        p.sign(mid - 2, SH, -1, Blocks.BIRCH_WALL_SIGN, N, "", "HOLE", "CENTRAL", "");
        p.sign(mid - 1, SH, -1, Blocks.BIRCH_WALL_SIGN, N, "", "HOSPITAL", "", "");
        p.sign(mid + 1, SH, -1, Blocks.BIRCH_WALL_SIGN, N, "", "MAGIC", "VICTIM WARD", "");
        // The cross.
        for (int dx = 0; dx <= 2; dx++)
            for (int dy = 0; dy <= 2; dy++)
                p.set(mid + 5 + dx, SH + dy, 0, dx == 1 || dy == 1 ? Blocks.RED_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState());
        // Notices by the door: the match [CANON: the Worms against the Heiwa Clinic Sharks], and who the ward is for
        // [CANON, Chapter 99: anyone else goes to a human hospital].
        p.sign(mid - 3, 1, -1, Blocks.SPRUCE_WALL_SIGN, N, "BASEBALL", "THE WORMS", "vs HEIWA", "CLINIC SHARKS");
        p.sign(mid + 3, 1, -1, Blocks.SPRUCE_WALL_SIGN, N, "MAGIC VICTIMS", "ONLY", "others to a", "human hospital");
        p.lantern(mid - 2, 2, -1, true);
        p.lantern(mid + 2, 2, -1, true);
        HoleKit.drainpipe(b, 1, -1, top);
        HoleKit.drainpipe(b, w - 2, -1, top);
        HoleKit.drainpipe(b, 1, BD, top);
        HoleKit.meter(b, mid - 5, 1, -1, N);
        // Ground windows: the ward's tall row, the office's, the back.
        for (int x = 3; x <= WL - 2; x += 3) HoleKit.window(b, x, 0, 0, N, HoleKit.Glazing.GLASS);
        for (int x = wr(w) + 3; x <= w - 3; x += 3) HoleKit.window(b, x, 0, 0, N, HoleKit.glazing(b, true));
        for (int x = 3; x <= WL - 2; x += 3) HoleKit.window(b, x, 0, BD - 1, S, HoleKit.Glazing.BARRED);
        HoleKit.window(b, w - 6, 0, BD - 1, S, HoleKit.Glazing.BARRED);
        // End windows only where the 病 clears them (it comes down to the ground storey on a four-storey block).
        if (storeys >= 5) for (int z : new int[]{3, 11}) {
            HoleKit.window(b, 0, 0, z, W, HoleKit.Glazing.BARRED);
            HoleKit.window(b, w - 1, 0, z, E, HoleKit.Glazing.GLASS);
        }
        // Cables off the front to the street poles [CANON panels].
        HoleKit.cableX(b, 2, 9, top, -1);
        HoleKit.cableX(b, w - 10, w - 3, top, -1);
    }

    /**
     * 病 painted on both end walls [CANON]. Seen from outside an end wall, its left is the block's front on the east
     * end and its back on the west (the frame is mirrored, so local +x reads left to right from the street).
     */
    static void glyphs(B b, int storeys) {
        int topY = storeys * SH - 2, w = b.w;
        for (int row = 0; row < GLYPH.length; row++) {
            int y = topY - row;
            if (y < 1) break;
            for (int col = 0; col < GLYPH[row].length(); col++) {
                if (GLYPH[row].charAt(col) != '#') continue;
                BlockState paint = (b.h(col, row, 7) & 7) == 0 ? Blocks.BLACK_TERRACOTTA.defaultBlockState() : Blocks.BLACK_CONCRETE.defaultBlockState();
                b.p.set(w - 1, y, 1 + col, paint);
                b.p.set(0, y, BD - 2 - col, paint);
            }
        }
    }

    /**
     * The low gable [CANON]: deepslate-tile slabs, half a block up for each block in, eaves out over the walls; the
     * gable ends walled; aerials and wire along the ridge.
     */
    static void roof(B b, int roofY) {
        Painter p = b.p;
        int w = b.w;
        Block slab = Blocks.DEEPSLATE_TILE_SLAB;
        int ridge = 0;
        for (int i = 0; ; i++) {
            int zn = -1 + i, zs = BD - i, y = roofY + i / 2;
            boolean top = (i & 1) == 1;
            if (zn > zs) break;
            for (int x = -1; x <= w; x++) {
                p.set(x, y, zn, Painter.slab(slab, top));
                p.set(x, y, zs, Painter.slab(slab, top));
            }
            // The gable ends, walled up to the slope.
            if (zn >= 0) {
                for (int x : new int[]{0, w - 1}) {
                    for (int yy = roofY; yy < y + (top ? 1 : 0); yy++) {
                        b.wallAt(x, yy, zn);
                        b.wallAt(x, yy, zs);
                    }
                }
            }
            ridge = y;
        }
        int rz = (BD - 1) / 2;
        BlockState rod = Blocks.LIGHTNING_ROD.defaultBlockState();
        int[] masts = {6, w / 2 + 3, w - 6};
        for (int x : masts) {
            p.set(x, ridge + 1, rz, rod);
            p.set(x, ridge + 2, rz, rod);
            p.set(x, ridge + 3, rz, Blocks.CHAIN.defaultBlockState());
        }
        HoleKit.cableX(b, masts[0] + 1, masts[1] - 1, ridge + 2, rz);
    }

    /** The yard's ground: mud, gravel and broken concrete. */
    static void yardGround(B b) {
        BlockState[] g = {Blocks.COARSE_DIRT.defaultBlockState(), Blocks.PACKED_MUD.defaultBlockState(),
                Blocks.GRAVEL.defaultBlockState(), Blocks.POLISHED_ANDESITE.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState()};
        for (int z = BD; z < b.d; z++)
            for (int x = 0; x < b.w; x++) b.p.set(x, -1, z, g[(int) Math.floorMod(b.h(x, -1, z), g.length)]);
    }

    /**
     * The back yard, walled, its gate to the side alley: the incinerator [CANON] on its plank floor, bags waiting for
     * it, gas bottles, a water tank, the bench where the doctors smoke [CANON: Vaux and Kasukabe both smoke].
     */
    static void yard(B b) {
        Painter p = b.p;
        int w = b.w, d = b.d, ix = incineratorX(w);
        for (int z = BD; z < d; z++) {
            b.wallAt(0, 0, z);
            b.wallAt(0, 1, z);
            b.wallAt(w - 1, 0, z);
            b.wallAt(w - 1, 1, z);
        }
        for (int x = 0; x < w; x++) {
            b.wallAt(x, 0, d - 1);
            b.wallAt(x, 1, d - 1);
        }
        p.air(0, 0, BD + 5, 0, 2, BD + 6);

        // The incinerator: the plank floor, the striped posts and beam with the danger sign, the machine, its stack.
        p.fill(ix - 5, -1, BD + 4, ix + 5, -1, d - 2, Blocks.SPRUCE_PLANKS);
        int fz = d - 5;
        for (int y = 0; y <= 4; y++) {
            Block stripe = (y & 1) == 0 ? Blocks.BLACK_CONCRETE : Blocks.YELLOW_CONCRETE;
            p.set(ix - 3, y, fz, stripe);
            p.set(ix + 3, y, fz, stripe);
        }
        for (int x = ix - 3; x <= ix + 3; x++) p.set(x, 5, fz, (x & 1) == 0 ? Blocks.BLACK_CONCRETE : Blocks.YELLOW_CONCRETE);
        p.sign(ix, 5, fz - 1, Blocks.BIRCH_WALL_SIGN, N, "", "危険", "DANGER", "");
        p.fill(ix - 2, 0, fz, ix + 2, 3, d - 2, Blocks.POLISHED_DEEPSLATE);
        p.set(ix, 1, fz, HoleKit.lit(Blocks.BLAST_FURNACE).setValue(BlockStateProperties.HORIZONTAL_FACING, N));
        p.set(ix - 1, 1, fz, Blocks.IRON_BARS.defaultBlockState());
        p.set(ix + 1, 1, fz, Blocks.IRON_BARS.defaultBlockState());
        p.set(ix, 3, fz, HoleKit.trapdoor(Blocks.IRON_TRAPDOOR, N, true, false));
        BlockState up = Blocks.LIGHTNING_ROD.defaultBlockState();
        for (int y = 0; y <= 3; y++) p.set(ix - 2, y, fz - 1, up);
        HoleKit.pipeX(b, ix - 2, ix + 2, 4, fz + 1);
        for (int y = 4; y <= 11; y++) p.set(ix + 1, y, d - 2, Blocks.BRICKS);
        HoleKit.smoke(b, ix + 1, 12, d - 2);
        // Bags for it.
        p.set(ix - 5, 0, fz - 3, Blocks.BLACK_WOOL);
        p.set(ix - 5, 0, fz - 2, Blocks.BLACK_WOOL);
        p.set(ix - 5, 1, fz - 2, Blocks.BLACK_CARPET);
        p.set(ix - 4, 0, fz - 3, Blocks.GRAY_WOOL);
        p.lantern(ix - 1, 4, fz, true);
        p.lantern(ix + 1, 4, fz, true);

        // Gas bottles against the back wall of the block, the water tank on its legs, bins.
        for (int[] g : new int[][]{{3, BD + 1}, {4, BD + 1}, {3, BD + 2}}) {
            p.set(g[0], 0, g[1], up);
            p.set(g[0], 1, g[1], up);
        }
        int tx = 4, tz = d - 5;
        for (int[] leg : new int[][]{{tx, tz}, {tx + 1, tz}, {tx, tz + 1}, {tx + 1, tz + 1}}) {
            p.set(leg[0], 0, leg[1], Blocks.IRON_BARS.defaultBlockState());
            p.set(leg[0], 1, leg[1], Blocks.IRON_BARS.defaultBlockState());
        }
        p.fill(tx, 2, tz, tx + 1, 3, tz + 1, Blocks.WAXED_WEATHERED_COPPER);
        HoleKit.pipeZ(b, BD + 1, tz - 1, 2, tx);
        int door = stairX(w) - 3;
        p.set(door + 2, 0, BD + 1, Blocks.COMPOSTER);
        p.set(door + 3, 0, BD + 1, Blocks.COMPOSTER);
        p.set(w - 5, 0, BD + 1, Blocks.CAULDRON.defaultBlockState());
        // The smokers' bench.
        p.set(door - 3, 0, BD + 1, Painter.stair(Blocks.SPRUCE_STAIRS, N, false));
        p.set(door - 2, 0, BD + 1, Painter.stair(Blocks.SPRUCE_STAIRS, N, false));
        p.set(door - 4, 0, BD + 1, Blocks.FLOWER_POT);
        p.lantern(door + 1, 2, BD, true);
        p.probe("yard", ix, 0, BD + 4);
    }
}
