package com.dorohedoro.hole.door;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.portal.Portal;

/**
 * The Immersive Portals surface inside a linked dimensional door or gate. It exists while the door is open, and also
 * while it is shut but a player is near ("warm"), so opening shows the far side at once. A shut door hides it.
 *
 * <p>The anchor's block entity is the authority. On the server this portal lets an entity through only while its anchor
 * reports itself passable, and it removes itself if the anchor is gone, unlinked, or points at a different portal.
 * Cross-portal block interaction is off, so an open door never lets anyone mine or build on the far side.
 */
public class DoorPortal extends Portal {
    private static final int VALIDATE_INTERVAL = 10;

    private @Nullable BlockPos anchor;

    public DoorPortal(EntityType<?> type, Level level) {
        super(type, level);
    }

    public void setAnchor(BlockPos anchor) {
        this.anchor = anchor.immutable();
    }

    public @Nullable BlockPos anchor() {
        return anchor;
    }

    private @Nullable DoorAnchorBlockEntity door() {
        if (anchor == null || !level().isLoaded(anchor)) {
            return null;
        }
        return level().getBlockEntity(anchor) instanceof DoorAnchorBlockEntity door ? door : null;
    }

    @Override
    public boolean canTeleportEntity(Entity entity) {
        if (!super.canTeleportEntity(entity)) {
            return false;
        }
        if (level().isClientSide()) {
            return true; // The server re-checks every crossing the client reports.
        }
        DoorAnchorBlockEntity door = door();
        return door != null && door.isPassable() && getUUID().equals(door.portalId());
    }

    @Override
    public boolean isInteractable() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && !isRemoved() && tickCount % VALIDATE_INTERVAL == 0) {
            DoorAnchorBlockEntity door = door();
            boolean ours = door != null && getUUID().equals(door.portalId()) && door.linkId() != null;
            if (!ours && (anchor == null || level().isLoaded(anchor))) {
                discard();
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        anchor = NbtUtils.readBlockPos(tag, "doorAnchor").orElse(null);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (anchor != null) {
            tag.put("doorAnchor", NbtUtils.writeBlockPos(anchor));
        }
    }
}
