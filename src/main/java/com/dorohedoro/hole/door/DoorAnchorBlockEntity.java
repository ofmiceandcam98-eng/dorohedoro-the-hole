package com.dorohedoro.hole.door;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The one piece of state every dimensional door shares, whatever it looks like: a two-block door (Nether, Smoke, En
 * Family) or a frame gate (Artificial Door, Devil Gate). {@link DoorService} only talks to this class, so all five door
 * types run on the same link, open, close, portal and cleanup code.
 *
 * <p>The server owns every field. Clients receive the phase and its start time, so the animation is derived from game
 * time and stays in step for every viewer on both sides of the link.
 *
 * <p>Subclasses say where the opening is. The convention is the door's: {@link #facing()} is the direction a traveller
 * walks to go through, the portal sits on the far face of the opening and faces back toward them, and whatever swings
 * or slides stays on the near side of that plane.
 */
public abstract class DoorAnchorBlockEntity extends BlockEntity {
    /** Swing time in ticks. */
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
    /** The portal facing the back of the door, when both doors of the pair have room behind them. */
    private @Nullable UUID backPortalId;
    private long closeRequestedAt = -1;
    /** Game time a temporary door dissolves at, or -1 for a door that stands until broken. */
    private long expiresAt = -1;

    protected DoorAnchorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // ---------------------------------------------------------------- geometry, per shape

    public abstract DoorType doorType();

    /** Direction a traveller walks to pass through. The portal's normal is the opposite. */
    public abstract Direction facing();

    /** Centre of the portal plane, just inside the far face of the opening (see DoorGeometry.SET_BACK). */
    public abstract Vec3 apertureCenter();

    public abstract double apertureWidth();

    public abstract double apertureHeight();

    /** The cells of the opening. Anything inside is standing in the doorway. */
    public abstract AABB threshold();

    /** Sets collision to match an open or shut door. Visuals follow the phase on the client. */
    abstract void applyOpen(ServerLevel level, boolean open);

    /** True when the anchor's physical structure is complete enough to open. Frames can be broken from under a gate. */
    boolean isIntact(ServerLevel level) {
        return true;
    }

    // ---------------------------------------------------------------- state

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

    public @Nullable UUID backPortalId() {
        return backPortalId;
    }

    /** True if {@code id} is this door's front or back portal. */
    public boolean ownsPortal(UUID id) {
        return id.equals(portalId) || id.equals(backPortalId);
    }

    public long expiresAt() {
        return expiresAt;
    }

    /** True while the doorway can be crossed. */
    public boolean isPassable() {
        return phase == Phase.OPENING || phase == Phase.OPEN;
    }

    public boolean closeRequested() {
        return closeRequestedAt >= 0;
    }

    /** Opening in [0, 1] at a moment between ticks. 0 is shut, 1 is fully open. */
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

    void setExpiresAt(long expiresAt) {
        this.expiresAt = expiresAt;
        changed();
    }

    void setPhase(Phase phase) {
        this.phase = phase;
        this.phaseStart = level == null ? 0 : level.getGameTime();
        if (phase != Phase.OPEN && phase != Phase.OPENING) {
            this.closeRequestedAt = -1;
        }
        changed();
    }

    void setPortalId(@Nullable UUID portalId) {
        this.portalId = portalId;
        setChanged();
    }

    void setBackPortalId(@Nullable UUID backPortalId) {
        this.backPortalId = backPortalId;
        setChanged();
    }

    void requestClose(boolean request) {
        closeRequestedAt = request ? (level == null ? 0 : level.getGameTime()) : -1;
        setChanged();
    }

    protected void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DoorAnchorBlockEntity anchor) {
        if (level instanceof ServerLevel server) {
            DoorService.tick(server, pos, anchor);
        }
    }

    // ---------------------------------------------------------------- persistence and sync

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeSynced(tag);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        if (portalId != null) {
            tag.putUUID("portal", portalId);
        }
        if (backPortalId != null) {
            tag.putUUID("backPortal", backPortalId);
        }
        tag.putLong("closeRequestedAt", closeRequestedAt);
        tag.putLong("expiresAt", expiresAt);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        phase = Phase.byName(tag.getString("phase"));
        phaseStart = tag.getLong("phaseStart");
        linkId = tag.hasUUID("link") ? tag.getUUID("link") : null;
        locked = tag.getBoolean("locked");
        // The update tag carries no owner, portal or timers; keep what the client already has.
        if (tag.contains("closeRequestedAt")) {
            owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
            portalId = tag.hasUUID("portal") ? tag.getUUID("portal") : null;
            backPortalId = tag.hasUUID("backPortal") ? tag.getUUID("backPortal") : null;
            closeRequestedAt = tag.getLong("closeRequestedAt");
            expiresAt = tag.contains("expiresAt") ? tag.getLong("expiresAt") : -1;
        }
        loadShape(tag);
    }

    /** Subclass state that clients also need, such as a gate's validated frame. */
    protected void writeShape(CompoundTag tag) {}

    protected void loadShape(CompoundTag tag) {}

    private void writeSynced(CompoundTag tag) {
        tag.putString("phase", phase.name());
        tag.putLong("phaseStart", phaseStart);
        tag.putBoolean("locked", locked);
        if (linkId != null) {
            tag.putUUID("link", linkId);
        }
        writeShape(tag);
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
