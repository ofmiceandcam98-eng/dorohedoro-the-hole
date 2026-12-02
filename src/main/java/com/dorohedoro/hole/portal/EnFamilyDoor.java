package com.dorohedoro.hole.portal;

import com.dorohedoro.hole.worldgen.hell.HellLandmarkStructure;
import com.dorohedoro.hole.worldgen.sorcerer.EnMansion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * The En Family Door's timetable [CANON: the door is guarded and timetabled by the family's goons; RECON: the hours].
 * It opens for departures three times a day, by the world's clock; outside them the door stays shut and says when it
 * opens next. Coming back from the Hole is never refused: that is a different door.
 */
public final class EnFamilyDoor {
    private EnFamilyDoor() {}

    /** The slots, in day ticks (0 is 06:00): 06:00-09:00, 12:00-14:00, 18:00-20:00. */
    static final int[][] SLOTS = {{0, 3000}, {6000, 8000}, {12000, 14000}};
    static final String[] NAMES = {"morning (06:00-09:00)", "noon (12:00-14:00)", "dusk (18:00-20:00)"};

    public static boolean open(ServerLevel level) {
        int t = (int) Math.floorMod(level.getDayTime(), 24000L);
        for (int[] s : SLOTS) if (t >= s[0] && t < s[1]) return true;
        return false;
    }

    /** One line for the goons and the door: open now, or when it next opens. */
    public static String status(ServerLevel level) {
        int t = (int) Math.floorMod(level.getDayTime(), 24000L);
        for (int i = 0; i < SLOTS.length; i++) if (t >= SLOTS[i][0] && t < SLOTS[i][1]) return "The door's open now: the " + NAMES[i] + " slot.";
        for (int i = 0; i < SLOTS.length; i++) if (t < SLOTS[i][0]) return "The door's shut. Next slot: " + NAMES[i] + ".";
        return "The door's shut. Next slot: " + NAMES[0] + ".";
    }

    /** True if the door whose lower half is at {@code lower} is an En Family Door, inside En's Mansion. */
    public static boolean is(ServerLevel level, BlockPos lower) {
        for (StructureStart start : level.structureManager().startsForStructure(new net.minecraft.world.level.ChunkPos(lower),
                s -> s instanceof HellLandmarkStructure)) {
            for (StructurePiece piece : start.getPieces()) {
                if (piece instanceof HellLandmarkStructure.Piece lp && lp.landmark() == HellLandmarkStructure.Landmark.EN_MANSION
                        && EnMansion.enDoor(lp.x0(), lp.floorY(), lp.z0()).equals(lower)) return true;
            }
        }
        return false;
    }
}
