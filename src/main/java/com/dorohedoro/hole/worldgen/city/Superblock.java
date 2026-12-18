package com.dorohedoro.hole.worldgen.city;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;

/** The lots between four arterials. Everything inside {@link #area} that is not a lot is street. */
public record Superblock(int i, int j, Rect area, List<Lot> lots) {
    private static final int STREET_GAP = 5;
    private static final int ALLEY_GAP = 3;
    private static final int PLAZA_RADIUS = 13;

    /** Public to the selector in this package, intentionally does not load superblocks. */
    static Rect areaFor(CityPlan plan, int i, int j) {
        Line west = plan.xLine(i), east = plan.xLine(i + 1);
        Line north = plan.zLine(j), south = plan.zLine(j + 1);
        int verge = plan.settings.worldDetailVersion() >= 8 ? 4 : plan.settings.worldDetailVersion() >= 3 ? 6 : 0;
        return new Rect(west.center() + west.halfWidth() + 1 + verge,
                north.center() + north.halfWidth() + 1 + verge,
                east.center() - east.halfWidth() - 1 - verge,
                south.center() - south.halfWidth() - 1 - verge);
    }

    static Superblock build(CityPlan plan, int i, int j) {
        Rect area = areaFor(plan, i, j);

        long hash = plan.blockHash(i, j);
        RandomSource random = new XoroshiroRandomSource(hash);
        District district = plan.districtAt(area.centerX(), area.centerZ());
        List<Lot> lots = new ArrayList<>();

        if (plan.isRegionalStartingBlock(i, j)) {
            buildRegionalStartingQuarter(plan, area, district, random, lots);
        } else if (i == -1 && j == -1) {
            buildStartingQuarter(plan, area, district, random, lots);
        } else {
            CityPlan.LandmarkSite site = plan.landmarkSite(
                    Math.floorDiv(i, CityPlan.LANDMARK_REGION), Math.floorDiv(j, CityPlan.LANDMARK_REGION));
            if (site.blockI() == i && site.blockJ() == j) {
                if (!(plan.settings.worldDetailVersion() >= 59 && quarter(plan, area, district, random, lots, site.type())))
                    lots.add(new Lot(area, site.type(), district, random.nextLong()));
            } else if (plan.settings.worldDetailVersion() >= 3
                    && (plan.settings.worldDetailVersion() >= 37
                        ? CrookedLanes54.use(hash, UrbanPattern52.at(plan.seed, area.centerX(), area.centerZ()))
                        : IrregularBlocks14.usesOffsetBlocks(hash))
                    && area.width() >= 55 && area.depth() >= 55) {
                // Offset local streets enter the main arterial network at both sides. Their
                // perpendicular 5-block alleys connect the stepped diagonal segments.
                boolean compact = plan.settings.worldDetailVersion() >= 36
                        ? UrbanPattern52.at(plan.seed, area.centerX(), area.centerZ()) == UrbanPattern52.Fabric.DENSE
                        : plan.settings.worldDetailVersion() >= 13 && DenseCity25.isDenseDistrict(district);
                List<Rect> parcels = plan.settings.worldDetailVersion() >= 37
                        ? CrookedLanes54.parcels(area, hash,
                            UrbanPattern52.at(plan.seed, area.centerX(), area.centerZ()))
                        : plan.settings.worldDetailVersion() >= 36
                        ? IrregularBlocks14.parcelsV36(area, hash, compact)
                        : IrregularBlocks14.parcels(area, hash, compact);
                for (Rect parcel : parcels) {
                    split(plan, parcel, district, 1, random, lots);
                }
            } else {
                split(plan, area, district, 0, random, lots);
            }
        }
        // New-world diagonals require a building-free right-of-way. Preserve
        // landmarks and spawn supplies rather than chopping unique structures.
        if (plan.settings.worldDetailVersion() >= 3 && !(i == -1 && j == -1)
                && !plan.isRegionalStartingBlock(i, j)) {
            CityPlan.LandmarkSite protectedSite = plan.landmarkSite(
                    Math.floorDiv(i, CityPlan.LANDMARK_REGION), Math.floorDiv(j, CityPlan.LANDMARK_REGION));
            if (protectedSite.blockI() != i || protectedSite.blockJ() != j) {
                // Preserve neighborhood activity along the new boulevard instead of
                // creating long empty lots: reuse actual survival-accessible open lots.
                // The diagonal carriageway itself is cleared and paved afterward.
                lots.replaceAll(lot -> {
                    if (!DiagonalBoulevards14.intersects(plan.seed, lot.rect())) return lot;
                    LotType edgeUse = switch (district) {
                        case INDUSTRIAL, OUTSKIRTS -> LotType.JUNKYARD;
                        case MARKET -> LotType.MARKET_STALLS;
                        case DERELICT -> LotType.RUBBLE;
                        default -> LotType.VACANT;
                    };
                    return new Lot(lot.rect(), edgeUse, district, lot.hash());
                });
            }
        }
        return new Superblock(i, j, area, List.copyOf(lots));
    }

    /**
     * v59: the Hole Central Hospital, Kasukabe's manor, the Central Department Store, the Torture Square and Migimaru-Hole's gateway [CANON] are each one block among the city's, not a whole
     * superblock. The landmark takes a lot on the superblock's south street, in the middle; alleys part it from the
     * rest, which is split into lots as usual. False (and nothing added) for other landmarks, or when the superblock is
     * too small to hold it.
     */
    private static boolean quarter(CityPlan plan, Rect area, District district, RandomSource random, List<Lot> lots, LotType type) {
        int hw, hd;
        switch (type) {
            case HOSPITAL -> { hw = com.dorohedoro.hole.worldgen.hole.HoleHospital.LOT_W; hd = com.dorohedoro.hole.worldgen.hole.HoleHospital.LOT_D; }
            case RESEARCH_MANOR -> { hw = com.dorohedoro.hole.worldgen.hole.HoleManor.LOT_W; hd = com.dorohedoro.hole.worldgen.hole.HoleManor.LOT_D; }
            case DEPARTMENT_STORE -> { hw = com.dorohedoro.hole.worldgen.hole.HoleDepartmentStore.LOT_W; hd = com.dorohedoro.hole.worldgen.hole.HoleDepartmentStore.LOT_D; }
            case TORTURE_SQUARE -> { hw = com.dorohedoro.hole.worldgen.hole.HoleTortureSquare.LOT_W; hd = com.dorohedoro.hole.worldgen.hole.HoleTortureSquare.LOT_D; }
            case MIGIMARU_GATE -> { hw = com.dorohedoro.hole.worldgen.hole.HoleShrineGate.LOT_W; hd = com.dorohedoro.hole.worldgen.hole.HoleShrineGate.LOT_D; }
            default -> { return false; }
        }
        if (area.width() < hw || area.depth() < hd) return false;
        int x0 = area.centerX() - hw / 2, x1 = x0 + hw - 1, z1 = area.z1(), z0 = z1 - hd + 1;
        lots.add(new Lot(new Rect(x0, z0, x1, z1), type, district, random.nextLong()));
        Rect[] rest = {
                new Rect(area.x0(), area.z0(), x0 - 1 - ALLEY_GAP, area.z1()),
                new Rect(x1 + 1 + ALLEY_GAP, area.z0(), area.x1(), area.z1()),
                new Rect(x0, area.z0(), x1, z0 - 1 - ALLEY_GAP),
        };
        if (type == LotType.DEPARTMENT_STORE) rest = council(rest, district, random, lots);
        // v60: the ruins of the old militia's headquarters beside the square where it carried out its sentences.
        if (type == LotType.TORTURE_SQUARE && plan.settings.worldDetailVersion() >= 60) rest = beside(rest, LotType.MILITIA_RUIN,
                com.dorohedoro.hole.worldgen.hole.HoleMilitiaRuin.LOT_W, com.dorohedoro.hole.worldgen.hole.HoleMilitiaRuin.LOT_D, district, random, lots);
        for (Rect r : rest) {
            if (r.x1() < r.x0() || r.z1() < r.z0()) continue;
            if (r.width() >= 11 && r.depth() >= 11) split(plan, r, district, 1, random, lots);
            else lots.add(new Lot(r, LotType.VACANT, district, random.nextLong()));
        }
        return true;
    }

    /**
     * v59: the Hole Neighborhood Council [CANON] next door to the store [RECON: the Hole gathers near the store on the Day
     * of the Living Dead], on the same street, in the piece beside the store that has room for it (the left first).
     * Returns the pieces left to split; the pieces unchanged when neither side has room.
     */
    private static Rect[] council(Rect[] rest, District district, RandomSource random, List<Lot> lots) {
        return beside(rest, LotType.NEIGHBORHOOD_COUNCIL, com.dorohedoro.hole.worldgen.hole.HoleCouncil.LOT_W,
                com.dorohedoro.hole.worldgen.hole.HoleCouncil.LOT_D, district, random, lots);
    }

    /**
     * A {@code cw} by {@code cd} lot of {@code type} beside a landmark, on the same street, in the piece beside it that
     * has room (the left first). Returns the pieces left to split; the pieces unchanged when neither side has room.
     */
    private static Rect[] beside(Rect[] rest, LotType type, int cw, int cd, District district, RandomSource random, List<Lot> lots) {
        for (int side = 0; side < 2; side++) {
            Rect r = rest[side];
            if (r.x1() < r.x0() || r.width() < cw || r.depth() < cd) continue;
            int x0 = side == 0 ? r.x1() - cw + 1 : r.x0(), x1 = x0 + cw - 1, z0 = r.z1() - cd + 1;
            lots.add(new Lot(new Rect(x0, z0, x1, r.z1()), type, district, random.nextLong()));
            Rect beside = side == 0 ? new Rect(r.x0(), r.z0(), x0 - 1 - ALLEY_GAP, r.z1()) : new Rect(x1 + 1 + ALLEY_GAP, r.z0(), r.x1(), r.z1());
            return new Rect[]{beside, new Rect(x0, r.z0(), x1, z0 - 1 - ALLEY_GAP), rest[1 - side], rest[2]};
        }
        return rest;
    }

    /**
     * The fixed quarter around the origin: an open plaza ringed by the things a new player needs, on every seed.
     * Road gaps of {@value #ALLEY_GAP} around the plaza keep it connected to the rest of the street grid.
     */
    /**
     * A modest neighborhood landing, not a copy of the downtown starter plaza.
     * A genuine open-air landing and a furnished shelter share a navigable four-
     * block service aisle. Surrounding parcels remain real shops/ruins/homes.
     * All rectangles are wholly inside one reserved superblock and its climate.
     */
    private static void buildRegionalStartingQuarter(CityPlan plan, Rect area, District district,
                                                      RandomSource random, List<Lot> lots) {
        int x = area.centerX(), z = area.centerZ();
        Rect landing = new Rect(x - 13, z - 13, x + 13, z + 13);
        Rect shelter = new Rect(x + 18, z - 13, x + 36, z + 13);
        lots.add(new Lot(landing, LotType.PLAZA, district, random.nextLong()));
        lots.add(new Lot(shelter, LotType.STARTER_SHELTER, district, random.nextLong()));
        // Fragments are separated by uninterrupted foot alleys. Individual
        // parcels vary naturally with the climate's existing lot chooser.
        Rect[] rest = {
                new Rect(area.x0(), area.z0(), x - 18, area.z1()),
                new Rect(x + 42, area.z0(), area.x1(), area.z1()),
                new Rect(x - 13, area.z0(), x + 36, z - 18),
                new Rect(x - 13, z + 18, x + 36, area.z1())
        };
        for (Rect r : rest) {
            if (r.isValid() && r.width() >= 11 && r.depth() >= 11)
                split(plan, r, district, 1, random, lots);
        }
    }

    private static void buildStartingQuarter(CityPlan plan, Rect area, District district, RandomSource random, List<Lot> lots) {
        int inner = PLAZA_RADIUS + ALLEY_GAP + 1;
        lots.add(new Lot(new Rect(-PLAZA_RADIUS, -PLAZA_RADIUS, PLAZA_RADIUS, PLAZA_RADIUS), LotType.PLAZA, district, random.nextLong()));

        Rect northStrip = new Rect(area.x0(), area.z0(), area.x1(), -inner);
        Rect southStrip = new Rect(area.x0(), inner, area.x1(), area.z1());
        Rect westStrip = new Rect(area.x0(), -PLAZA_RADIUS, -inner, PLAZA_RADIUS);
        Rect eastStrip = new Rect(inner, -PLAZA_RADIUS, area.x1(), PLAZA_RADIUS);

        place(plan, northStrip, new Rect(-15, -inner - 15, 15, -inner), LotType.HUNGRY_BUG, district, random, lots);
        place(plan, southStrip, new Rect(-15, inner, 15, inner + 15), LotType.NURSERY, district, random, lots);
        place(plan, eastStrip, new Rect(inner, -PLAZA_RADIUS, inner + 14, PLAZA_RADIUS), LotType.STARTER_SHELTER, district, random, lots);
        place(plan, westStrip, new Rect(-inner - 14, -PLAZA_RADIUS, -inner, PLAZA_RADIUS), LotType.MARKET_STALLS, district, random, lots);
    }

    private static void place(CityPlan plan, Rect strip, Rect special, LotType type, District district, RandomSource random, List<Lot> lots) {
        lots.add(new Lot(special, type, district, random.nextLong()));
        Rect[] rest = {
                new Rect(strip.x0(), strip.z0(), special.x0() - ALLEY_GAP - 1, strip.z1()),
                new Rect(special.x1() + ALLEY_GAP + 1, strip.z0(), strip.x1(), strip.z1()),
                new Rect(special.x0(), strip.z0(), special.x1(), special.z0() - ALLEY_GAP - 1),
                new Rect(special.x0(), special.z1() + ALLEY_GAP + 1, special.x1(), strip.z1())
        };
        for (Rect piece : rest) {
            if (piece.isValid() && piece.width() >= 8 && piece.depth() >= 8) {
                split(plan, piece, district, 1, random, lots);
            }
        }
    }

    private static void split(CityPlan plan, Rect rect, District district, int depth, RandomSource random, List<Lot> lots) {
        boolean detailed = plan.settings.worldDetailVersion() > 0;
        // Opt-in v13 only: high-density housing/shopfronts and narrower inner streets.
        // Retain larger working yards and keep graveyard/outskirts less built-up.
        boolean dense = plan.settings.worldDetailVersion() >= 13 && DenseCity25.isDenseDistrict(district);
        UrbanParcels53.Profile morphology = plan.settings.worldDetailVersion() >= 36
                ? UrbanParcels53.profile(
                        UrbanPattern52.at(plan.seed, rect.centerX(), rect.centerZ()), district, depth)
                : null;
        int minLot = morphology != null ? morphology.minLot() : district == District.INDUSTRIAL ? 16 : 11;
        int maxLot = morphology != null ? morphology.maxLot() : dense ? DenseCity25.maxLot(district) : switch (district) {
            case INDUSTRIAL, OUTSKIRTS -> 44;
            case DERELICT, GRAVEYARD -> 34;
            default -> 26;
        };
        if (morphology != null) dense = morphology.dense();
        if (detailed && depth > 0) {
            // Historical RNG draw count remains identical for all pre-v13 worlds.
            int span = dense ? 7 : 13;
            maxLot += random.nextInt(span) - (span - 1) / 2;
            maxLot = Math.max(minLot + 1, maxLot);
        }
        // 3-wide lanes are passable on foot, unlike 1-wide slits. Main tram,
        // canal-rivers and arterial approaches retain their existing right of way.
        int gap = morphology != null ? morphology.streetGap()
                : dense ? DenseCity25.localStreetWidth(depth) : depth == 0 ? STREET_GAP : ALLEY_GAP;
        boolean canCutX = rect.width() >= minLot * 2 + gap;
        boolean canCutZ = rect.depth() >= minLot * 2 + gap;
        boolean smallEnough = rect.width() <= maxLot && rect.depth() <= maxLot;

        float stopChance = morphology != null ? morphology.stopChance()
                : dense ? 0.22F : detailed ? 0.57F : 0.35F;
        if ((!canCutX && !canCutZ) || (smallEnough && random.nextFloat() < stopChance)) {
            lots.add(new Lot(rect, LotChooser.choose(plan, district, rect, random), district, random.nextLong()));
            return;
        }

        boolean cutX = canCutX && (!canCutZ || rect.width() > rect.depth() || (rect.width() == rect.depth() && random.nextBoolean()));
        if (cutX) {
            int cut = rect.x0() + minLot + random.nextInt(rect.width() - minLot * 2 - gap + 1);
            split(plan, new Rect(rect.x0(), rect.z0(), cut - 1, rect.z1()), district, depth + 1, random, lots);
            split(plan, new Rect(cut + gap, rect.z0(), rect.x1(), rect.z1()), district, depth + 1, random, lots);
        } else {
            int cut = rect.z0() + minLot + random.nextInt(rect.depth() - minLot * 2 - gap + 1);
            split(plan, new Rect(rect.x0(), rect.z0(), rect.x1(), cut - 1), district, depth + 1, random, lots);
            split(plan, new Rect(rect.x0(), cut + gap, rect.x1(), rect.z1()), district, depth + 1, random, lots);
        }
    }
}
