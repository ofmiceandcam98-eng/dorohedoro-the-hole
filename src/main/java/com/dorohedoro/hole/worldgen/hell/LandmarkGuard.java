package com.dorohedoro.hole.worldgen.hell;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Keeps Hell's natural features (spires, craters) out of its landmarks. A feature that starts in one chunk can reach
 * into its neighbours after their landmark pieces were already built; so a feature is skipped when any chunk within
 * its reach is part of a landmark (holds a reference to a Hell landmark structure).
 */
final class LandmarkGuard {
    private LandmarkGuard() {}

    static boolean nearLandmark(WorldGenLevel level, BlockPos origin) {
        ChunkPos c = new ChunkPos(origin);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            ChunkAccess chunk = level.getChunk(c.x + dx, c.z + dz, ChunkStatus.STRUCTURE_REFERENCES, false);
            if (chunk == null) continue;
            for (var structure : chunk.getAllReferences().keySet()) {
                if (structure.type() == HellStructures.LANDMARK.get()) return true;
            }
        }
        return false;
    }
}
