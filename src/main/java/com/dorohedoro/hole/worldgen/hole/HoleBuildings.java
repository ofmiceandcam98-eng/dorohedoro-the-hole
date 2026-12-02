package com.dorohedoro.hole.worldgen.hole;

import com.dorohedoro.hole.worldgen.city.Canvas;
import com.dorohedoro.hole.worldgen.city.CanvasSink;
import com.dorohedoro.hole.worldgen.city.CityPlan;
import com.dorohedoro.hole.worldgen.city.District;
import com.dorohedoro.hole.worldgen.city.Lot;
import com.dorohedoro.hole.worldgen.city.Rect;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import com.dorohedoro.hole.worldgen.sorcerer.TownFrame;
import com.dorohedoro.hole.worldgen.sorcerer.TownRandom;

/**
 * The Hole's hand-designed buildings (world detail version 59 on). A lot's building is drawn by a {@link Painter} over
 * the city's {@link Canvas}, in a frame facing the street on the lot's south side (where the city grades each lot's
 * entrance). The building stands one block in from the lot's edge: that ring holds its sills, bands, railings and pipes.
 *
 * <p>{@link #paint} returns false when it has no design for the lot (the wrong type, or too small), and the city draws
 * the lot the old way.
 */
public final class HoleBuildings {
    private HoleBuildings() {}

    public static boolean paint(Canvas c, CityPlan plan, Lot lot) {
        Rect r = lot.rect();
        int w = r.width() - 2, d = r.depth() - 2;
        TownFrame frame = new TownFrame(r.x0() + 1, r.z0() + 1, w, d, 2);
        Painter p = new Painter(frame, CityPlan.GROUND_Y, lot.hash(), new CanvasSink(c));
        TownRandom rng = p.rng;
        int maxFloors = plan.settings.maxFloors();
        switch (lot.type()) {
            case TENEMENT -> {
                if (!HoleTenement.fits(w, d)) return false;
                HoleKit.B b = new HoleKit.B(p, residential(rng, lot.district()), lot.hash());
                int storeys = Math.max(2, Math.min(Math.min(6, maxFloors), 3 + rng.nextInt(3) + (w >= 20 ? 1 : 0)));
                HoleTenement.paint(b, storeys);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /** A district's housing materials. */
    static HoleKit.Palette residential(TownRandom r, District district) {
        return switch (district) {
            case MARKET -> HoleKit.pick(r, HoleKit.plaster(), HoleKit.brick(), HoleKit.concrete());
            case INDUSTRIAL -> HoleKit.pick(r, HoleKit.soot(), HoleKit.brick(), HoleKit.concrete());
            case WATERFRONT -> HoleKit.pick(r, HoleKit.seep(), HoleKit.concrete(), HoleKit.plaster());
            case DERELICT -> HoleKit.pick(r, HoleKit.mud(), HoleKit.brick(), HoleKit.soot());
            case GRAVEYARD -> HoleKit.pick(r, HoleKit.soot(), HoleKit.concrete());
            case OUTSKIRTS -> HoleKit.pick(r, HoleKit.mud(), HoleKit.brick());
            default -> HoleKit.pick(r, HoleKit.concrete(), HoleKit.plaster(), HoleKit.brick(), HoleKit.concrete());
        };
    }
}
