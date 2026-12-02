package com.dorohedoro.hole.worldgen.hole;

import static com.dorohedoro.hole.worldgen.hole.HoleKit.E;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.N;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.S;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.SH;
import static com.dorohedoro.hole.worldgen.hole.HoleKit.W;

import com.dorohedoro.hole.worldgen.hole.HoleKit.B;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import com.dorohedoro.hole.worldgen.sorcerer.TownRandom;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/**
 * The apartment block [RECON: the Hole's skyline is crowded with blocks of flats; this plan is ours]: taller and plainer
 * than the gallery tenement, its flats either side of an inside corridor on every storey. A stairwell at the west end
 * climbs storey over storey behind a strip of windows on the front, on up to the roof. The ground storey has the
 * lobby, with the mailboxes and a bench, where the front flats would be.
 *
 * <p>Local rows: z = 0 the front wall, the front flats (and the stairwell, and the lobby) to z = cf - 1, the corridor's
 * walls at cf and cb = cf + 3 with the corridor between, the back flats from cb + 1 to the back wall at d - 1. The
 * stairwell is x = 1 .. 6 of the front zone, its flight in the row cf - 1 climbing east from x = 2.
 *
 * <p>The front flats are furnished through a second painter ({@code front}) whose frame faces the other way, so that
 * {@link HoleTenement#home} lays them out from their door on the corridor just as it does the back flats.
 */
public final class HoleApartment {
    private HoleApartment() {}

    public static boolean fits(int w, int d) {
        return w >= 14 && d >= 14;
    }

    /** The front wall of the corridor; the back wall is three rows behind it. */
    public static int corridorFront(int d) {
        return (d - 5) / 2 + 1;
    }

    /** The x of the lobby's front door. */
    public static int lobbyX(int w) {
        return (8 + w - 2) / 2;
    }

    /**
     * Draws the block. {@code front} paints the same footprint's front zone (rows 0 .. cf) turned to face the corridor:
     * its local z = 0 is the corridor's front wall, its local x runs the other way.
     */
    public static void paint(B b, B front, int storeys) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, d = b.d, roofY = storeys * SH - 1;
        int cf = corridorFront(d), cb = cf + 3, lx = lobbyX(w);
        HoleKit.site(b, roofY + 8, 0);
        HoleKit.shell(b, 0, 0, w - 1, d - 1, storeys);
        HoleKit.bands(b, 0, w - 1, storeys, true, true);
        // The corridor's walls, the stairwell's wall, the flats' party walls.
        b.wallFill(1, 0, cf, w - 2, roofY, cf);
        b.wallFill(1, 0, cb, w - 2, roofY, cb);
        b.wallFill(7, 0, 1, 7, roofY, cf - 1);
        List<int[]> backFlats = HoleTenement.units(w);
        List<int[]> frontFlats = frontUnits(w);
        for (int[] u : backFlats) if (u[1] + 1 < w - 1) b.wallFill(u[1] + 1, 0, cb + 1, u[1] + 1, roofY, d - 2);
        for (int[] u : frontFlats) if (u[1] + 1 < w - 1) b.wallFill(u[1] + 1, SH, 1, u[1] + 1, roofY, cf - 1);
        // Trim at every slab line inside the walls, so the floors read through the corridor.
        for (int k = 1; k <= storeys; k++) p.fill(1, k * SH - 1, cf + 1, w - 2, k * SH - 1, cf + 2, b.pal.trim());
        int ry = HoleKit.roof(b, roofY, true);
        int number = 0;
        for (int k = 0; k < storeys; k++) {
            int base = k * SH;
            corridor(b, k);
            stairwell(b, k);
            for (int[] u : backFlats) backFlat(b, k, u[0], u[1], ++number);
            if (k == 0) lobby(b);
            else for (int[] u : frontFlats) frontFlat(b, front, k, u[0], u[1], ++number);
            HoleKit.flight(b, 2, cf - 1, base, E, b.pal.trimStairs());
        }
        // The stairhead on the roof, railed round.
        p.set(1, ry, cf - 1, Blocks.IRON_BARS.defaultBlockState());
        for (int x = 2; x <= 4; x++) p.set(x, ry, cf - 2, Blocks.IRON_BARS.defaultBlockState());
        roofTop(b, ry);
        exterior(b, storeys, roofY, backFlats);
        p.sign(lx + 2, 1, -1, Blocks.SPRUCE_WALL_SIGN, N, "", HoleKit.buildingName(r), "Flats to let", "");
        p.probe("lobby", lx, 0, 2);
    }

    /** Flats along the front zone east of the stairwell: x from 8 to w - 2, party walls between. */
    public static List<int[]> frontUnits(int w) {
        int x0 = 8, inner = w - 2 - x0 + 1;
        int n = Math.max(1, (inner + 7) / 8);
        int width = (inner - (n - 1)) / n;
        List<int[]> out = new ArrayList<>();
        int x = x0;
        for (int i = 0; i < n; i++) {
            int x1 = i == n - 1 ? w - 2 : x + width - 1;
            out.add(new int[]{x, x1});
            x = x1 + 2;
        }
        return out;
    }

    /** One storey of corridor: bulbs down it, a window at each end, the doorway into the stairwell. */
    private static void corridor(B b, int k) {
        Painter p = b.p;
        int w = b.w, d = b.d, base = k * SH, cf = corridorFront(d);
        p.fill(1, base - 1, cf + 1, w - 2, base - 1, cf + 2, k == 0 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : b.pal.trim());
        p.fill(1, base - 1, cf + 1, w - 2, base - 1, cf + 1, Blocks.SMOOTH_STONE.defaultBlockState());
        for (int x = 3; x <= w - 3; x += 5) HoleKit.bulb(b, x, base + SH - 1, cf + 2, 0);
        HoleKit.window(b, 0, base, cf + 1, W, HoleKit.Glazing.GLASS);
        HoleKit.window(b, w - 1, base, cf + 2, E, HoleKit.Glazing.GLASS);
        // Into the stairwell.
        p.air(6, base, cf, 6, base + 1, cf);
        p.air(1, base, cf, 1, base + 1, cf);
    }

    /** One storey of stairwell: the landing along the front behind a strip of windows, a plant, a lamp. */
    private static void stairwell(B b, int k) {
        Painter p = b.p;
        int base = k * SH, cf = corridorFront(b.d);
        p.fill(1, base - 1, 1, 6, base - 1, cf - 2, Blocks.POLISHED_ANDESITE);
        if (k > 0) {
            HoleKit.window(b, 3, base, 0, N, HoleKit.Glazing.GLASS);
            HoleKit.window(b, 4, base, 0, N, HoleKit.Glazing.GLASS);
        }
        HoleKit.bulb(b, 3, base + SH - 1, 2, 0);
        if (cf - 2 >= 2) p.set(6, base, 1, HoleKit.pot(b.r));
        p.probe("stairwell", 3, base, 2);
    }

    /** The ground storey's front: the lobby with its door from the street, mailboxes, a bench and a way through. */
    private static void lobby(B b) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, d = b.d, cf = corridorFront(d), lx = lobbyX(w);
        p.fill(8, -1, 1, w - 2, -1, cf - 1, Blocks.POLISHED_ANDESITE);
        p.door(lx, 0, 0, b.pal.door(), N, false);
        p.set(lx - 1, 1, 0, b.pal.pane().defaultBlockState());
        p.set(lx + 1, 1, 0, b.pal.pane().defaultBlockState());
        if (w - 3 > lx + 2) HoleKit.window(b, w - 3, 0, 0, N, HoleKit.Glazing.BARRED);
        // Mailboxes: iron flaps in two rows on the stairwell's wall.
        for (int z = 1; z <= cf - 2; z++) for (int y = 1; y <= 2; y++) HoleKit.meter(b, 8, y, z, E);
        // A bench on the far wall, a plant, a lamp; the way through into the corridor.
        for (int z = 1; z <= Math.min(cf - 2, 3); z++) p.set(w - 2, 0, z, Painter.stair(Blocks.SPRUCE_STAIRS, E, false));
        p.set(w - 2, 0, cf - 1, HoleKit.pot(r));
        p.air(lx - 1, 0, cf, lx + 1, 2, cf);
        HoleKit.bulb(b, lx, SH - 1, (cf + 1) / 2, 0);
    }

    /** A back flat: door and number on the corridor, windows on the back, a home inside. */
    private static void backFlat(B b, int k, int x0, int x1, int number) {
        Painter p = b.p;
        TownRandom r = b.r;
        int base = k * SH, d = b.d, cb = corridorFront(d) + 3;
        int doorX = x0 + 1;
        p.door(doorX, base, cb, b.pal.door(), N, false);
        p.sign(doorX + 1, base + 1, cb - 1, Blocks.SPRUCE_WALL_SIGN, N, "No. " + (k + 1) + "0" + number % 10, r.pick(HoleTenement.SURNAMES));
        HoleKit.window(b, x0 + 1, base, d - 1, S, HoleKit.glazing(b, k == 0));
        if (x1 - x0 >= 4) HoleKit.window(b, x1 - 1, base, d - 1, S, HoleKit.glazing(b, k == 0));
        HoleTenement.Resident who = r.pick(HoleTenement.Resident.values());
        HoleTenement.home(b, who, base, x0, x1, cb + 1, d - 2, doorX);
    }

    /** A front flat: door and number on the corridor, windows on the street; furnished through the turned painter. */
    private static void frontFlat(B b, B front, int k, int x0, int x1, int number) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, base = k * SH, cf = corridorFront(b.d);
        int doorX = x1 - 1;
        p.door(doorX, base, cf, b.pal.door(), S, false);
        p.sign(doorX - 1, base + 1, cf + 1, Blocks.SPRUCE_WALL_SIGN, S, "No. " + (k + 1) + "0" + number % 10, r.pick(HoleTenement.SURNAMES));
        HoleKit.window(b, x0 + 1, base, 0, N, HoleKit.glazing(b, false));
        if (x1 - x0 >= 4) HoleKit.window(b, x1 - 1, base, 0, N, HoleKit.glazing(b, false));
        // In the turned frame: x mirrored, z counted from the corridor wall.
        HoleTenement.Resident who = r.pick(HoleTenement.Resident.values());
        HoleTenement.home(front, who, base, w - 1 - x1, w - 1 - x0, 1, cf - 1, w - 1 - doorX);
    }

    private static void roofTop(B b, int ry) {
        Painter p = b.p;
        TownRandom r = b.r;
        int w = b.w, d = b.d;
        // Water tanks on legs over the back, an aerial, a drying line, pots.
        for (int tx = w - 4; tx >= 9; tx -= 7) {
            int tz = d - 4;
            for (int[] leg : new int[][]{{0, 0}, {1, 0}, {0, 1}, {1, 1}}) p.set(tx + leg[0], ry, tz + leg[1], Blocks.IRON_BARS.defaultBlockState());
            p.fill(tx, ry + 1, tz, tx + 1, ry + 2, tz + 1, Blocks.WAXED_WEATHERED_COPPER);
            if (r.chance(0.5)) break;
        }
        p.fill(w - 3, ry, 2, w - 3, ry + 3, 2, Blocks.LIGHTNING_ROD);
        int lz = d / 2;
        p.fill(8, ry, lz, 8, ry + 1, lz, Blocks.SPRUCE_FENCE);
        p.fill(w - 4, ry, lz, w - 4, ry + 1, lz, Blocks.SPRUCE_FENCE);
        HoleKit.cableX(b, 9, w - 5, ry + 1, lz);
        for (int x = 2; x <= 5; x++) if (r.chance(0.5)) p.set(x, ry, d - 3, HoleKit.pot(r));
    }

    private static void exterior(B b, int storeys, int roofY, List<int[]> backFlats) {
        int w = b.w, d = b.d;
        HoleKit.drainpipe(b, -1, 1, roofY);
        HoleKit.drainpipe(b, w, d - 2, roofY);
        for (int k = 1; k < storeys; k++)
            for (int[] u : backFlats) if (b.r.chance(0.5)) HoleKit.airCon(b, (u[0] + u[1]) / 2, k * SH, d, S);
    }
}
