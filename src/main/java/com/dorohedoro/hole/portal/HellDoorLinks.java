package com.dorohedoro.hole.portal;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Hell Doors normally lead back to the Hole. A Hell Door someone arrived at from the Sorcerers' World (the Devil
 * Church's own door) leads back there instead. Kept in Hell's saved data, by the door's lower half.
 */
public final class HellDoorLinks extends SavedData {
    private static final String NAME = "dorohedoro_hell_door_links";
    private final Set<Long> toSorcerers = new HashSet<>();

    public static HellDoorLinks get(ServerLevel hell) {
        return hell.getDataStorage().computeIfAbsent(new SavedData.Factory<>(HellDoorLinks::new, HellDoorLinks::load), NAME);
    }

    private static HellDoorLinks load(CompoundTag tag, HolderLookup.Provider registries) {
        HellDoorLinks links = new HellDoorLinks();
        for (long pos : tag.getLongArray("to_sorcerers")) links.toSorcerers.add(pos);
        return links;
    }

    @Override
    public CompoundTag save(CompoundTag out, HolderLookup.Provider registries) {
        out.put("to_sorcerers", new LongArrayTag(toSorcerers.stream().mapToLong(Long::longValue).toArray()));
        return out;
    }

    public boolean leadsToSorcerers(BlockPos lower) {
        return toSorcerers.contains(lower.asLong());
    }

    public void markToSorcerers(BlockPos lower) {
        if (toSorcerers.add(lower.asLong())) setDirty();
    }
}
