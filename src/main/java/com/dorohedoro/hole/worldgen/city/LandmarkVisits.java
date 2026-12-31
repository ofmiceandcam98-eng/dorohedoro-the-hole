package com.dorohedoro.hole.worldgen.city;

import com.dorohedoro.hole.progress.HoleAdvancements;
import com.dorohedoro.hole.worldgen.HoleChunkGenerator;
import com.dorohedoro.hole.worldgen.hole.HoleCouncil;
import com.dorohedoro.hole.worldgen.hole.HoleGuardPost;
import com.dorohedoro.hole.worldgen.hole.HoleMilitiaRuin;
import com.dorohedoro.hole.worldgen.hole.HoleShrineGate;
import com.dorohedoro.hole.worldgen.hole.HoleTortureSquare;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Hidden markers for standing on one of the Hole's landmarks, for the optional quest book's "Landmarks of the Hole"
 * chapter (advancement/landmarks/*.json: impossible criteria, no display, granted only here).
 *
 * <p>The Hole's landmarks are lots of the city plan, not registered structures, so FTB's structure task cannot see
 * them. Every two seconds this asks the plan which lot is under each player in the Hole and marks the landmark ones.
 * The plan is deterministic and cached by the generator, so the lookup is cheap. A lot counts only where the city
 * painter really built its landmark:
 * <ul>
 *   <li>the Torture Square, the Migimaru-Hole gate, the Neighborhood Council, the militia's ruined headquarters and a
 *       guard post exist from world detail version 59 and only on a lot they fit (LotPainter, HoleBuildings); otherwise
 *       the lot is a communal court or an ordinary building;</li>
 *   <li>a Cross-Eye camp and a militia post take a vacant or rubble lot from versions 56 and 57 (CrossEyeCamp56,
 *       MilitiaPost57), and the camp takes precedence;</li>
 *   <li>Hungry Bug, the hospital, the department store, Kasukabe's manor and the Lake of Refuse are built on their lot in
 *       every version.</li>
 * </ul>
 * Only standing at street level or above counts, so walking the sewers under a landmark does not.
 */
public final class LandmarkVisits {
    private LandmarkVisits() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(LandmarkVisits::tick);
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 40 != 13 || player.isSpectator()) return;
        if (!(player.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (!(level.getChunkSource().getGenerator() instanceof HoleChunkGenerator generator)) return;
        if (player.getBlockY() < CityPlan.GROUND_Y - 1) return;
        String marker = markerAt(generator.plan(level), player.getBlockX(), player.getBlockZ());
        if (marker != null) HoleAdvancements.award(player, "landmarks/" + marker);
    }

    /** The landmark marker for the lot at this column, or null where there is none. */
    static String markerAt(CityPlan plan, int x, int z) {
        for (Lot lot : plan.lotsIn(new ChunkPos(x >> 4, z >> 4))) {
            if (!lot.rect().contains(x, z)) continue;
            // The sea takes some lots at the city's edge, and nothing is built on them.
            if (plan.oceanDepthAt(lot.rect().centerX(), lot.rect().centerZ()) > 0) return null;
            return marker(plan, lot);
        }
        return null;
    }

    private static String marker(CityPlan plan, Lot lot) {
        int version = plan.settings.worldDetailVersion();
        int w = lot.rect().width() - 2, d = lot.rect().depth() - 2;
        boolean built59 = version >= 59;
        return switch (lot.type()) {
            case HUNGRY_BUG -> "hungry_bug";
            case HOSPITAL -> "hospital";
            case DEPARTMENT_STORE -> "department_store";
            case RESEARCH_MANOR -> "kasukabe_manor";
            case LAKE_OF_REFUSE -> "lake_of_refuse";
            case TORTURE_SQUARE -> built59 && HoleTortureSquare.fits(w, d) ? "torture_square" : null;
            case MIGIMARU_GATE -> built59 && HoleShrineGate.fits(w, d) ? "migimaru_gate" : null;
            case NEIGHBORHOOD_COUNCIL -> built59 && HoleCouncil.fits(w, d) ? "neighborhood_council" : null;
            case MILITIA_RUIN -> built59 && HoleMilitiaRuin.fits(w, d) ? "militia_ruin" : null;
            case GUARD_POST -> built59 && HoleGuardPost.fits(w, d) ? "guard_post" : null;
            case VACANT, RUBBLE -> version >= 56 && CrossEyeCamp56.eligible(plan, lot) ? "cross_eyes_camp"
                    : version >= 57 && MilitiaPost57.eligible(plan, lot) ? "militia_post" : null;
            default -> null;
        };
    }
}
