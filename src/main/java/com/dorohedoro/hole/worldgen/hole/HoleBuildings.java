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
            case SHOP -> {
                if (!HoleShop.fits(w, d)) return false;
                HoleKit.Palette pal = residential(rng, lot.district());
                HoleShop.paint(new HoleKit.B(front(c, frame, d, lot), pal, lot.hash()),
                        Math.max(2, Math.min(Math.min(3, maxFloors), 2 + rng.nextInt(2))), lot.district());
                HoleShop.yard(new HoleKit.B(p, pal, lot.hash()), HoleShop.depth(d));
                return true;
            }
            case CLINIC -> {
                if (!HoleShop.clinicFits(w, d)) return false;
                HoleKit.Palette pal = HoleKit.pick(rng, HoleKit.plaster(), HoleKit.concrete());
                HoleShop.clinic(new HoleKit.B(front(c, frame, d, lot), pal, lot.hash()), Math.max(2, Math.min(3, maxFloors)));
                HoleShop.yard(new HoleKit.B(p, pal, lot.hash()), HoleShop.depth(d));
                return true;
            }
            case APARTMENT -> {
                if (!HoleApartment.fits(w, d)) return false;
                HoleKit.Palette pal = residential(rng, lot.district());
                HoleKit.B b = new HoleKit.B(p, pal, lot.hash());
                // The front flats are furnished in a frame turned to face the corridor (see HoleApartment).
                int cf = HoleApartment.corridorFront(d);
                TownFrame turned = new TownFrame(frame.minX(), frame.minZ() + d - 1 - cf, w, cf + 1, 0);
                Painter fp = new Painter(turned, CityPlan.GROUND_Y, lot.hash() ^ 0x5EEDL, new CanvasSink(c));
                int storeys = Math.max(3, Math.min(Math.min(6, maxFloors), 4 + rng.nextInt(3)));
                HoleApartment.paint(b, new HoleKit.B(fp, pal, lot.hash()), storeys);
                return true;
            }
            case WAREHOUSE -> {
                if (!HoleWorks.warehouseFits(w, d)) return false;
                HoleKit.Palette pal = HoleKit.pick(rng, HoleKit.metal(), HoleKit.metal(), HoleKit.brick(), HoleKit.soot());
                HoleWorks.warehouse(new HoleKit.B(p, pal, lot.hash()));
                return true;
            }
            case FACTORY -> {
                if (!HoleWorks.factoryFits(w, d)) return false;
                HoleKit.Palette pal = HoleKit.pick(rng, HoleKit.soot(), HoleKit.soot(), HoleKit.brick(), HoleKit.metal());
                HoleWorks.factory(new HoleKit.B(p, pal, lot.hash()));
                return true;
            }
            case HUNGRY_BUG -> {
                if (!HoleHungryBug.fits(w, d)) return false;
                HoleHungryBug.paint(c, frame, lot, maxFloors);
                return true;
            }
            case HOSPITAL -> {
                if (!HoleHospital.fits(w, d)) return false;
                HoleHospital.paint(c, frame, lot, maxFloors);
                return true;
            }
            case RESEARCH_MANOR -> {
                if (!HoleManor.fits(w, d)) return false;
                HoleManor.paint(c, frame, lot);
                return true;
            }
            case DEPARTMENT_STORE -> {
                if (!HoleDepartmentStore.fits(w, d)) return false;
                HoleDepartmentStore.paint(c, frame, lot);
                return true;
            }
            case TORTURE_SQUARE -> {
                if (!HoleTortureSquare.fits(w, d)) return false;
                HoleTortureSquare.paint(c, plan, frame, lot);
                return true;
            }
            case MIGIMARU_GATE -> {
                if (!HoleShrineGate.fits(w, d)) return false;
                HoleShrineGate.paint(c, frame, lot);
                return true;
            }
            case NEIGHBORHOOD_COUNCIL -> {
                if (!HoleCouncil.fits(w, d)) return false;
                HoleCouncil.paint(c, frame, lot);
                return true;
            }
            case MILITIA_RUIN -> {
                if (!HoleMilitiaRuin.fits(w, d)) return false;
                HoleMilitiaRuin.paint(c, frame, lot);
                return true;
            }
            case GUARD_POST -> {
                if (!HoleGuardPost.fits(w, d)) return false;
                HoleGuardPost.paint(c, frame, lot);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /**
     * The painter for a shophouse on its lot: the full frame, or on a deep lot a frame cut to the building's depth with
     * the same front (the rest of the lot is the yard).
     */
    private static Painter front(Canvas c, TownFrame frame, int d, Lot lot) {
        int bd = HoleShop.depth(d);
        TownFrame f = bd == d ? frame : new TownFrame(frame.minX(), frame.minZ() + (d - bd), frame.w(), bd, frame.facing());
        return new Painter(f, CityPlan.GROUND_Y, lot.hash(), new CanvasSink(c));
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
