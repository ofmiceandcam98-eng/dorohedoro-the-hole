package com.dorohedoro.hole.door;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * Persistent door pairs, saved in the Overworld's data folder as {@code data/dorohedoro_doors.dat}.
 *
 * <p>A link is the authoritative record that two door blocks belong together. Each door's block entity stores the
 * link id; the link stores both anchors. A door whose id is missing here is unlinked. Data version 1.
 */
public final class DoorLinks extends SavedData {
    private static final String NAME = "dorohedoro_doors";
    private static final int DATA_VERSION = 1;

    public record Link(UUID id, DoorType type, @Nullable UUID owner, GlobalPos a, GlobalPos b, long createdGameTime) {
        public @Nullable GlobalPos other(GlobalPos self) {
            if (self.equals(a)) {
                return b;
            }
            if (self.equals(b)) {
                return a;
            }
            return null;
        }
    }

    private final Map<UUID, Link> links = new HashMap<>();

    public static DoorLinks get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(DoorLinks::new, DoorLinks::load), NAME);
    }

    public @Nullable Link get(@Nullable UUID id) {
        return id == null ? null : links.get(id);
    }

    public Link create(DoorType type, @Nullable UUID owner, GlobalPos a, GlobalPos b, long gameTime) {
        Link link = new Link(UUID.randomUUID(), type, owner, a, b, gameTime);
        links.put(link.id(), link);
        setDirty();
        return link;
    }

    public void remove(UUID id) {
        if (links.remove(id) != null) {
            setDirty();
        }
    }

    public int size() {
        return links.size();
    }

    private static DoorLinks load(CompoundTag tag, HolderLookup.Provider registries) {
        DoorLinks data = new DoorLinks();
        ListTag list = tag.getList("links", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            DoorType type = DoorType.byId(entry.getString("type"));
            GlobalPos a = readPos(entry.getCompound("a"));
            GlobalPos b = readPos(entry.getCompound("b"));
            if (type == null || a == null || b == null || !entry.hasUUID("id")) {
                continue; // Unknown or damaged entry. The doors fall back to unlinked, which is safe.
            }
            UUID owner = entry.hasUUID("owner") ? entry.getUUID("owner") : null;
            Link link = new Link(entry.getUUID("id"), type, owner, a, b, entry.getLong("created"));
            data.links.put(link.id(), link);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("version", DATA_VERSION);
        ListTag list = new ListTag();
        for (Link link : links.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", link.id());
            entry.putString("type", link.type().id());
            if (link.owner() != null) {
                entry.putUUID("owner", link.owner());
            }
            entry.put("a", writePos(link.a()));
            entry.put("b", writePos(link.b()));
            entry.putLong("created", link.createdGameTime());
            list.add(entry);
        }
        tag.put("links", list);
        return tag;
    }

    static CompoundTag writePos(GlobalPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dim", pos.dimension().location().toString());
        tag.put("pos", NbtUtils.writeBlockPos(pos.pos()));
        return tag;
    }

    static @Nullable GlobalPos readPos(CompoundTag tag) {
        ResourceLocation dim = ResourceLocation.tryParse(tag.getString("dim"));
        BlockPos pos = NbtUtils.readBlockPos(tag, "pos").orElse(null);
        if (dim == null || pos == null) {
            return null;
        }
        return GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dim), pos);
    }

    static GlobalPos at(Level level, BlockPos pos) {
        return GlobalPos.of(level.dimension(), pos.immutable());
    }
}
