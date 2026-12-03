package com.dorohedoro.hole.door;

import com.dorohedoro.hole.registry.ModDoors;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * State of one physical dimensional door. Lives on the lower half only.
 *
 * <p>The server owns every field. Clients receive the phase and its start time so the panel animation is derived
 * from game time and stays in step for every viewer, on both sides of the link.
 */
public final class DimensionalDoorBlockEntity extends BlockEntity {
    /** Panel swing time in ticks. */
    public static final int SWING_TICKS = 14;

    public enum Phase {
        CLOSED, OPENING, OPEN, CLOSING;

        static Phase byName(String name) {
            for (Phase phase : values()) {
                if (phase.name().equals(name)) {
                    return phase;
                }
            }
            return CLOSED;
        }
    }

    private Phase phase = Phase.CLOSED;
    private long phaseStart;
    private @Nullable UUID linkId;
    private @Nullable UUID owner;
    private boolean locked;
    private @Nullable UUID portalId;
    private long closeRequestedAt = -1;

    public DimensionalDoorBlockEntity(BlockPos pos, BlockState state) {
        super(ModDoors.DOOR_BLOCK_ENTITY.get(), pos, state);
    }

    public DoorType doorType() {
        return getBlockState().getBlock() instanceof DimensionalDoorBlock door ? door.doorType() : DoorType.NETHER_DOOR;
    }

    public Phase phase() {
        return phase;
    }

    public long phaseStart() {
        return phaseStart;
    }

    public @Nullable UUID linkId() {
        return linkId;
    }

    public @Nullable UUID owner() {
        return owner;
    }

    public boolean locked() {
        return locked;
    }

    public @Nullable UUID portalId() {
        return portalId;
    }

    /** True while the doorway can be crossed. */
    public boolean isPassable() {
        return phase == Phase.OPENING || phase == Phase.OPEN;
    }

    public boolean closeRequested() {
        return closeRequestedAt >= 0;
    }

    /** Panel opening in [0, 1] at a moment between ticks. 0 is shut, 1 is fully open. */
    public float openness(float partialTick) {
        if (level == null) {
            return 0;
        }
        float t = Mth.clamp((level.getGameTime() - phaseStart + partialTick) / SWING_TICKS, 0, 1);
        float eased = (1 - Mth.cos(t * Mth.PI)) / 2; // Ease in and out, like a weighted panel.
        return switch (phase) {
            case CLOSED -> 0;
            case OPEN -> 1;
            case OPENING -> eased;
            case CLOSING -> 1 - eased;
        };
    }

    void setLink(@Nullable UUID linkId, @Nullable UUID owner) {
        this.linkId = linkId;
        if (owner != null) {
            this.owner = owner;
        }
        changed();
    }

    void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        changed();
    }

    void setLocked(boolean locked) {
        this.locked = locked;
        changed();
    }

    void setPhase(Phase phase, @Nullable UUID portalId) {
        this.phase = phase;
        this.phaseStart = level == null ? 0 : level.getGameTime();
        this.portalId = portalId;
        if (phase != Phase.OPEN && phase != Phase.OPENING) {
            this.closeRequestedAt = -1;
        }
        changed();
    }

    void requestClose(boolean request) {
        closeRequestedAt = request ? (level == null ? 0 : level.getGameTime()) : -1;
        setChanged();
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DimensionalDoorBlockEntity door) {
        if (level instanceof ServerLevel server) {
            DoorService.tick(server, pos, door);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeSynced(tag);
        if (linkId != null) {
            tag.putUUID("link", linkId);
        }
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        tag.putBoolean("locked", locked);
        if (portalId != null) {
            tag.putUUID("portal", portalId);
        }
        tag.putLong("closeRequestedAt", closeRequestedAt);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        phase = Phase.byName(tag.getString("phase"));
        phaseStart = tag.getLong("phaseStart");
        linkId = tag.hasUUID("link") ? tag.getUUID("link") : null;
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        locked = tag.getBoolean("locked");
        portalId = tag.hasUUID("portal") ? tag.getUUID("portal") : null;
        closeRequestedAt = tag.contains("closeRequestedAt") ? tag.getLong("closeRequestedAt") : -1;
    }

    private void writeSynced(CompoundTag tag) {
        tag.putString("phase", phase.name());
        tag.putLong("phaseStart", phaseStart);
        tag.putBoolean("locked", locked);
        if (linkId != null) {
            tag.putUUID("link", linkId);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        writeSynced(tag);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
