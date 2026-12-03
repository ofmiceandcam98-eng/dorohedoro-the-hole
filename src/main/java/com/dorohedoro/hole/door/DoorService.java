package com.dorohedoro.hole.door;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModDoors;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.q_misc_util.my_util.DQuaternion;

/**
 * Server-side authority for dimensional doors: attuning (pairing), opening, safe closing and cleanup.
 *
 * <p>A pair is always opened and closed together. Opening spawns one {@link DoorPortal} per side; closing waits until
 * nobody stands in either doorway, shuts both panels, then removes both portals when the swing ends.
 */
public final class DoorService {
    private DoorService() {}

    /** A door end resolved to a loaded block entity. */
    record End(ServerLevel level, BlockPos pos, DimensionalDoorBlockEntity door, BlockState state) {
        Direction facing() {
            return state.getValue(DoorBlock.FACING);
        }

        DoorHingeSide hinge() {
            return state.getValue(DoorBlock.HINGE);
        }

        GlobalPos global() {
            return DoorLinks.at(level, pos);
        }

        Vec3 aperture() {
            return DoorGeometry.apertureCenter(pos, facing(), hinge());
        }
    }

    // ---------------------------------------------------------------- player actions

    /** Empty-hand use. Sneaking owners toggle the lock; everyone else opens or closes. */
    static void use(ServerLevel level, BlockPos pos, ServerPlayer player, boolean sneaking) {
        End self = end(level, pos);
        if (self == null) {
            return;
        }
        DimensionalDoorBlockEntity door = self.door();
        if (sneaking && mayManage(player, door)) {
            door.setLocked(!door.locked());
            player.displayClientMessage(Component.translatable(door.locked() ? "dorohedoro.door.locked" : "dorohedoro.door.unlocked"), true);
            return;
        }
        switch (door.phase()) {
            case OPENING, OPEN -> requestClose(self, player);
            case CLOSING -> player.displayClientMessage(Component.translatable("dorohedoro.door.busy"), true);
            case CLOSED -> open(self, player);
        }
    }

    /** Flint and steel on an unlinked door pairs it with the other dimension. Returns true if it was used up. */
    static boolean attune(ServerLevel level, BlockPos pos, ServerPlayer player) {
        End self = end(level, pos);
        if (self == null) {
            return false;
        }
        DoorLinks links = DoorLinks.get(level.getServer());
        if (links.get(self.door().linkId()) != null) {
            player.displayClientMessage(Component.translatable("dorohedoro.door.already_attuned"), true);
            return false;
        }
        if (self.door().locked() && !mayManage(player, self.door())) {
            player.displayClientMessage(Component.translatable("dorohedoro.door.locked_by_owner"), true);
            return false;
        }
        DoorType type = self.door().doorType();
        ResourceKey<Level> destinationKey = type.otherSide(level.dimension());
        if (destinationKey == null) {
            player.displayClientMessage(Component.translatable("dorohedoro.door.wrong_dimension." + type.id()), true);
            return false;
        }
        ServerLevel destination = level.getServer().getLevel(destinationKey);
        if (destination == null) {
            player.displayClientMessage(Component.translatable("dorohedoro.door.no_destination"), true);
            return false;
        }

        long started = System.nanoTime();
        BlockPos target = scaledTarget(self, destination);
        Direction exitFacing = self.facing().getOpposite();
        DoorPlacement.Exit exit = DoorPlacement.findUnlinkedDoor(destination, target, type, links);
        if (exit == null) {
            exit = DoorPlacement.findSafeSpot(destination, target, exitFacing);
        }
        if (exit == null) {
            exit = DoorPlacement.buildPlatform(destination, target, exitFacing, player, type);
        }
        if (exit == null) {
            player.displayClientMessage(Component.translatable("dorohedoro.door.no_safe_exit"), true);
            return false;
        }
        GlobalPos exitPos = GlobalPos.of(destinationKey, exit.lower());
        if (NeoForge.EVENT_BUS.post(new DimensionalDoorEvent(DimensionalDoorEvent.Action.ATTUNE, player, level, pos, type, exitPos)).isCanceled()) {
            player.displayClientMessage(Component.translatable("dorohedoro.door.refused"), true);
            return false;
        }

        DoorHingeSide exitHinge = DoorGeometry.partnerHinge(self.facing(), self.hinge(), exit.facing());
        if (exit.existing()) {
            setHinge(destination, exit.lower(), exitHinge);
        } else {
            DoorPlacement.placeExitDoor(destination, exit, (DimensionalDoorBlock) self.state().getBlock(), exitHinge);
        }
        End other = end(destination, exit.lower());
        if (other == null) {
            Dorohedoro.LOGGER.error("Exit door missing right after placement at {} in {}", exit.lower(), destinationKey.location());
            player.displayClientMessage(Component.translatable("dorohedoro.door.no_safe_exit"), true);
            return false;
        }

        UUID owner = self.door().owner() != null ? self.door().owner() : player.getUUID();
        DoorLinks.Link link = links.create(type, owner, self.global(), other.global(), level.getGameTime());
        self.door().setLink(link.id(), owner);
        other.door().setLink(link.id(), owner);
        long micros = (System.nanoTime() - started) / 1000;
        Dorohedoro.LOGGER.info("Attuned {} {} at {} {} to {} {} ({}) in {} ms", type.id(), link.id(), level.dimension().location(), pos,
                destinationKey.location(), exit.lower(), exit.existing() ? "existing door" : "new exit", micros / 1000.0);
        level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.8F, 0.7F);
        player.displayClientMessage(Component.translatable("dorohedoro.door.attuned"), true);
        return true;
    }

    private static void open(End self, @Nullable ServerPlayer player) {
        DimensionalDoorBlockEntity door = self.door();
        if (door.locked() && (player == null || !mayManage(player, door))) {
            message(player, "dorohedoro.door.locked_by_owner");
            self.level().playSound(null, self.pos(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6F, 0.6F);
            return;
        }
        End other = partner(self);
        if (other == null) {
            message(player, door.linkId() == null ? "dorohedoro.door.not_attuned" : "dorohedoro.door.link_broken");
            return;
        }
        if (other.door().phase() != DimensionalDoorBlockEntity.Phase.CLOSED) {
            message(player, "dorohedoro.door.busy");
            return;
        }
        if (NeoForge.EVENT_BUS.post(new DimensionalDoorEvent(DimensionalDoorEvent.Action.OPEN, player, self.level(), self.pos(),
                door.doorType(), other.global())).isCanceled()) {
            message(player, "dorohedoro.door.refused");
            return;
        }
        openPair(self, other);
    }

    private static void requestClose(End self, ServerPlayer player) {
        self.door().requestClose(true);
        End other = partner(self);
        if (occupied(self) || (other != null && occupied(other))) {
            player.displayClientMessage(Component.translatable("dorohedoro.door.waiting_for_clear"), true);
        }
    }

    // ---------------------------------------------------------------- pair state changes

    /** Spawns both portals and starts both panels swinging. */
    static void openPair(End a, End b) {
        // Keep the partner's hinge consistent with this door so both open panels sit on the same side of the crossing.
        DoorHingeSide expected = DoorGeometry.partnerHinge(a.facing(), a.hinge(), b.facing());
        if (b.hinge() != expected) {
            setHinge(b.level(), b.pos(), expected);
            b = end(b.level(), b.pos());
            if (b == null) {
                return;
            }
        }
        DQuaternion rotation = DoorGeometry.rotationBetween(a.facing(), b.facing());
        boolean identity = rotation.rotate(new Vec3(1, 0, 0)).distanceToSqr(new Vec3(1, 0, 0)) < 1.0E-9;
        DoorPortal portalA = makePortal(a, b, identity ? null : rotation);
        DoorPortal portalB = makePortal(b, a, identity ? null : rotation.getConjugated());
        a.level().addFreshEntity(portalA);
        b.level().addFreshEntity(portalB);
        a.door().setPhase(DimensionalDoorBlockEntity.Phase.OPENING, portalA.getUUID());
        b.door().setPhase(DimensionalDoorBlockEntity.Phase.OPENING, portalB.getUUID());
        setOpenState(a, true);
        setOpenState(b, true);
        a.level().playSound(null, a.pos(), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.8F);
        b.level().playSound(null, b.pos(), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    private static DoorPortal makePortal(End self, End other, @Nullable DQuaternion rotation) {
        DoorPortal portal = ModDoors.DOOR_PORTAL.get().create(self.level());
        if (portal == null) {
            throw new IllegalStateException("Door portal entity type failed to create an entity");
        }
        portal.setOriginPos(self.aperture());
        portal.setOrientationAndSize(DoorGeometry.axisW(self.facing()), DoorGeometry.axisH(), DoorGeometry.WIDTH, DoorGeometry.HEIGHT);
        portal.setDestinationDimension(other.level().dimension());
        portal.setDestination(other.aperture());
        portal.setRotation(rotation);
        portal.setInteractable(false);
        portal.setAnchor(self.pos());
        return portal;
    }

    private static void beginClose(End end) {
        end.door().setPhase(DimensionalDoorBlockEntity.Phase.CLOSING, end.door().portalId());
        setOpenState(end, false);
        end.level().playSound(null, end.pos(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    private static void finishClose(ServerLevel level, DimensionalDoorBlockEntity door) {
        removePortal(level, door.portalId());
        door.setPhase(DimensionalDoorBlockEntity.Phase.CLOSED, null);
    }

    /** Ticked by the lower half's block entity on the server. */
    static void tick(ServerLevel level, BlockPos pos, DimensionalDoorBlockEntity door) {
        long elapsed = level.getGameTime() - door.phaseStart();
        switch (door.phase()) {
            // Each end also settles its partner, whose chunk may not be ticking if nobody stands near it.
            // Both ends started their swing on the same tick and all dimensions share one game clock.
            case OPENING -> {
                if (elapsed >= DimensionalDoorBlockEntity.SWING_TICKS) {
                    door.setPhase(DimensionalDoorBlockEntity.Phase.OPEN, door.portalId());
                    End other = partnerOf(level, pos);
                    if (other != null && other.door().phase() == DimensionalDoorBlockEntity.Phase.OPENING) {
                        other.door().setPhase(DimensionalDoorBlockEntity.Phase.OPEN, other.door().portalId());
                    }
                }
            }
            case CLOSING -> {
                if (elapsed >= DimensionalDoorBlockEntity.SWING_TICKS) {
                    End other = partnerOf(level, pos);
                    finishClose(level, door);
                    if (other != null && other.door().phase() == DimensionalDoorBlockEntity.Phase.CLOSING) {
                        finishClose(other.level(), other.door());
                    }
                }
            }
            case CLOSED -> {}
            case OPEN -> {}
        }
        if (door.isPassable() && door.closeRequested() && level.getGameTime() % 4 == 0) {
            End self = end(level, pos);
            if (self == null) {
                return;
            }
            End other = partner(self);
            if (occupied(self) || (other != null && occupied(other))) {
                return; // Never shut a door on someone standing in it. Try again shortly.
            }
            beginClose(self);
            if (other != null && other.door().isPassable()) {
                beginClose(other);
            }
        }
    }

    private static @Nullable End partnerOf(ServerLevel level, BlockPos pos) {
        End self = end(level, pos);
        return self == null ? null : partner(self);
    }

    /** Called when the lower half is replaced. Shuts and unlinks the partner so nothing is left open or dangling. */
    static void onDoorRemoved(ServerLevel level, BlockPos pos, DimensionalDoorBlockEntity door) {
        removePortal(level, door.portalId());
        DoorLinks links = DoorLinks.get(level.getServer());
        DoorLinks.Link link = links.get(door.linkId());
        if (link == null) {
            return;
        }
        links.remove(link.id());
        GlobalPos otherPos = link.other(DoorLinks.at(level, pos));
        if (otherPos == null) {
            return;
        }
        ServerLevel otherLevel = level.getServer().getLevel(otherPos.dimension());
        if (otherLevel == null) {
            return;
        }
        otherLevel.getChunk(otherPos.pos());
        End other = end(otherLevel, otherPos.pos());
        if (other == null || !link.id().equals(other.door().linkId())) {
            return;
        }
        removePortal(otherLevel, other.door().portalId());
        other.door().setPhase(DimensionalDoorBlockEntity.Phase.CLOSED, null);
        other.door().setLink(null, null);
        setOpenState(other, false);
    }

    // ---------------------------------------------------------------- helpers

    static @Nullable End end(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DimensionalDoorBlock) || !(level.getBlockEntity(pos) instanceof DimensionalDoorBlockEntity door)) {
            return null;
        }
        return new End(level, pos.immutable(), door, state);
    }

    /** Resolves the other end of a door's link, loading its chunk. Drops the link if the other door is gone. */
    static @Nullable End partner(End self) {
        MinecraftServer server = self.level().getServer();
        DoorLinks links = DoorLinks.get(server);
        DoorLinks.Link link = links.get(self.door().linkId());
        if (link == null) {
            return null;
        }
        GlobalPos otherPos = link.other(self.global());
        ServerLevel otherLevel = otherPos == null ? null : server.getLevel(otherPos.dimension());
        if (otherLevel == null) {
            return null;
        }
        otherLevel.getChunk(otherPos.pos());
        End other = end(otherLevel, otherPos.pos());
        if (other == null || !link.id().equals(other.door().linkId())) {
            Dorohedoro.LOGGER.warn("Door link {} lost its far end at {}; unlinking", link.id(), otherPos);
            links.remove(link.id());
            self.door().setLink(null, null);
            return null;
        }
        return other;
    }

    /** True if anything solid to the game stands in the door's own two cells. */
    static boolean occupied(End end) {
        AABB box = DoorGeometry.threshold(end.pos()).inflate(0.05);
        return !end.level().getEntities((Entity) null, box,
                e -> !(e instanceof Portal) && e.isAlive() && EntitySelector.NO_SPECTATORS.test(e)).isEmpty();
    }

    private static BlockPos scaledTarget(End self, ServerLevel destination) {
        double scale = DimensionType.getTeleportationScale(self.level().dimensionType(), destination.dimensionType());
        BlockPos clamped = destination.getWorldBorder().clampToBounds(self.pos().getX() * scale, self.pos().getY(), self.pos().getZ() * scale);
        return clamped;
    }

    private static void setOpenState(End end, boolean open) {
        BlockState state = end.level().getBlockState(end.pos());
        if (state.getBlock() instanceof DimensionalDoorBlock && state.getValue(DoorBlock.OPEN) != open) {
            end.level().setBlock(end.pos(), state.setValue(DoorBlock.OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
        }
    }

    private static void setHinge(ServerLevel level, BlockPos lower, DoorHingeSide hinge) {
        BlockState state = level.getBlockState(lower);
        if (state.getBlock() instanceof DimensionalDoorBlock && state.getValue(DoorBlock.HINGE) != hinge) {
            level.setBlock(lower, state.setValue(DoorBlock.HINGE, hinge), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
        }
    }

    private static void removePortal(ServerLevel level, @Nullable UUID portalId) {
        if (portalId != null && level.getEntity(portalId) instanceof DoorPortal portal) {
            portal.discard();
        }
    }

    static boolean mayManage(ServerPlayer player, DimensionalDoorBlockEntity door) {
        return door.owner() == null || door.owner().equals(player.getUUID()) || player.hasPermissions(2);
    }

    private static void message(@Nullable ServerPlayer player, String key) {
        if (player != null) {
            player.displayClientMessage(Component.translatable(key), true);
        }
    }
}
