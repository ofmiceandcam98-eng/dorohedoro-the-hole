package com.dorohedoro.hole.door;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModDoors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
 * Server-side authority for every dimensional door and gate: linking, forming, opening, safe closing, warm portals,
 * temporary doors and cleanup. It only talks to {@link DoorAnchorBlockEntity}, so two-block doors and frame gates share
 * all of it.
 *
 * <p><b>Linking</b> is asynchronous. The destination area is requested with a chunk ticket and generated off the server
 * thread; the exit is found or built on a later tick once the chunks are there. Already-loaded areas finish at once.
 *
 * <p><b>Warm portals.</b> A linked anchor keeps its portal while a player is near it, even when shut, so opening shows
 * the far side at once. The shut panel or leaves hide it and crossing stays gated by the phase. The portal is removed
 * once the anchor is shut and nobody is near.
 */
public final class DoorService {
    /** Smoke Door lifetime, about 90 s as the spec suggests. */
    public static final int SMOKE_LIFETIME_TICKS = 90 * 20;
    /** A player this close to a linked anchor gets its portal spawned. */
    static final double WARM_IN = 20;
    /** A shut anchor with nobody this close loses its portal. */
    static final double WARM_OUT = 36;
    /** Give up linking if the destination is not ready after this long. */
    static final int ATTUNE_TIMEOUT_TICKS = 200;
    /** Chunks around the target that must be loaded before the exit search runs. */
    static final int ATTUNE_CHUNK_RADIUS = 2;

    private static final TicketType<ChunkPos> ATTUNE_TICKET =
            TicketType.create("dorohedoro_door_attune", Comparator.comparingLong(ChunkPos::toLong), ATTUNE_TIMEOUT_TICKS + 40);

    public enum AttuneResult { REFUSED, PENDING, DONE }

    private record Pending(GlobalPos source, @Nullable UUID player, ResourceKey<Level> destination, BlockPos target,
                           long deadline, boolean openWhenDone) {}

    private static final Map<GlobalPos, Pending> PENDING = new HashMap<>();

    private DoorService() {}

    /** An anchor resolved to its loaded block entity. */
    public record End(ServerLevel level, BlockPos pos, DoorAnchorBlockEntity anchor) {
        public Direction facing() {
            return anchor.facing();
        }

        public GlobalPos global() {
            return DoorLinks.at(level, pos);
        }

        public Vec3 aperture() {
            return anchor.apertureCenter();
        }

        public DoorType type() {
            return anchor.doorType();
        }
    }

    // ---------------------------------------------------------------- player actions

    /** Empty-hand use. Sneaking owners toggle the lock; everyone else opens or closes. */
    static void use(ServerLevel level, BlockPos pos, ServerPlayer player, boolean sneaking) {
        End self = end(level, pos);
        if (self == null) {
            return;
        }
        DoorAnchorBlockEntity anchor = self.anchor();
        if (sneaking && anchor.owner() != null && mayManage(player, anchor)) {
            anchor.setLocked(!anchor.locked());
            message(player, anchor.locked() ? "dorohedoro.door.locked" : "dorohedoro.door.unlocked");
            return;
        }
        if (anchor instanceof GateCoreBlockEntity core && !core.formed()) {
            message(player, core.doorType() == DoorType.DEVIL_GATE && !core.hasSigil() ? "dorohedoro.gate.needs_sigil" : "dorohedoro.gate.not_formed");
            return;
        }
        if (PENDING.containsKey(self.global())) {
            message(player, "dorohedoro.door.searching");
            return;
        }
        switch (anchor.phase()) {
            case OPENING, OPEN -> requestClose(self, player);
            case CLOSING -> message(player, "dorohedoro.door.busy");
            case CLOSED -> {
                if (anchor.linkId() == null && self.type().autoAttune() && DoorLinks.get(level.getServer()).get(anchor.linkId()) == null) {
                    attune(level, pos, player, true);
                } else {
                    open(self, player);
                }
            }
        }
    }

    /**
     * Pairs an unlinked anchor with the other dimension. Validates at once, then finds or builds the exit when the
     * destination area is loaded (at once if it already is).
     */
    public static AttuneResult attune(ServerLevel level, BlockPos pos, @Nullable ServerPlayer player, boolean openWhenDone) {
        End self = end(level, pos);
        if (self == null) {
            return AttuneResult.REFUSED;
        }
        MinecraftServer server = level.getServer();
        DoorLinks links = DoorLinks.get(server);
        if (links.get(self.anchor().linkId()) != null) {
            message(player, "dorohedoro.door.already_attuned");
            return AttuneResult.REFUSED;
        }
        if (PENDING.containsKey(self.global())) {
            message(player, "dorohedoro.door.searching");
            return AttuneResult.REFUSED;
        }
        if (self.anchor().locked() && (player == null || !mayManage(player, self.anchor()))) {
            message(player, "dorohedoro.door.locked_by_owner");
            return AttuneResult.REFUSED;
        }
        DoorType type = self.type();
        ResourceKey<Level> destinationKey = type.otherSide(level.dimension());
        if (destinationKey == null) {
            message(player, "dorohedoro.door.wrong_dimension." + type.id());
            return AttuneResult.REFUSED;
        }
        ServerLevel destination = server.getLevel(destinationKey);
        if (destination == null) {
            message(player, "dorohedoro.door.no_destination");
            return AttuneResult.REFUSED;
        }
        BlockPos target = scaledTarget(self, destination);
        Pending pending = new Pending(self.global(), player == null ? null : player.getUUID(), destinationKey, target,
                level.getGameTime() + ATTUNE_TIMEOUT_TICKS, openWhenDone);
        if (areaLoaded(destination, target)) {
            return complete(server, pending) ? AttuneResult.DONE : AttuneResult.REFUSED;
        }
        destination.getChunkSource().addRegionTicket(ATTUNE_TICKET, new ChunkPos(target), ATTUNE_CHUNK_RADIUS + 1, new ChunkPos(target));
        PENDING.put(self.global(), pending);
        message(player, "dorohedoro.door.searching");
        return AttuneResult.PENDING;
    }

    /** True while an anchor waits for its destination to load. */
    public static boolean isPending(ServerLevel level, BlockPos pos) {
        return PENDING.containsKey(DoorLinks.at(level, pos));
    }

    private static boolean areaLoaded(ServerLevel level, BlockPos target) {
        int cx = target.getX() >> 4, cz = target.getZ() >> 4;
        for (int dx = -ATTUNE_CHUNK_RADIUS; dx <= ATTUNE_CHUNK_RADIUS; dx++) {
            for (int dz = -ATTUNE_CHUNK_RADIUS; dz <= ATTUNE_CHUNK_RADIUS; dz++) {
                // getChunkNow, not hasChunk: hasChunk is true as soon as a ticket covers the chunk, before it has
                // generated, and finishing then would generate it on the server thread (the stall this avoids).
                if (level.getChunkSource().getChunkNow(cx + dx, cz + dz) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Called by {@link DoorEvents} after every server tick. */
    static void serverTick(MinecraftServer server) {
        if (PENDING.isEmpty()) {
            return;
        }
        List<Pending> ready = new ArrayList<>();
        Iterator<Pending> it = PENDING.values().iterator();
        while (it.hasNext()) {
            Pending p = it.next();
            ServerLevel destination = server.getLevel(p.destination());
            ServerLevel source = server.getLevel(p.source().dimension());
            if (destination == null || source == null) {
                it.remove();
                continue;
            }
            if (areaLoaded(destination, p.target())) {
                it.remove();
                ready.add(p);
            } else if (source.getGameTime() > p.deadline()) {
                it.remove();
                releaseTicket(destination, p.target());
                Dorohedoro.LOGGER.warn("Door at {} gave up waiting for {} {}", p.source(), p.destination().location(), p.target());
                message(playerOf(server, p), "dorohedoro.door.no_safe_exit");
                End self = end(source, p.source().pos());
                if (self != null && self.type().temporary()) {
                    dissolve(self);
                }
            }
        }
        for (Pending p : ready) {
            complete(server, p);
            ServerLevel destination = server.getLevel(p.destination());
            if (destination != null) {
                releaseTicket(destination, p.target());
            }
        }
    }

    static void serverStopping() {
        PENDING.clear();
    }

    private static void releaseTicket(ServerLevel level, BlockPos target) {
        level.getChunkSource().removeRegionTicket(ATTUNE_TICKET, new ChunkPos(target), ATTUNE_CHUNK_RADIUS + 1, new ChunkPos(target));
    }

    private static @Nullable ServerPlayer playerOf(MinecraftServer server, Pending p) {
        return p.player() == null ? null : server.getPlayerList().getPlayer(p.player());
    }

    /** Finds or builds the exit and records the link. Runs on the server thread with the destination area loaded. */
    private static boolean complete(MinecraftServer server, Pending p) {
        long started = System.nanoTime();
        ServerLevel level = server.getLevel(p.source().dimension());
        ServerLevel destination = server.getLevel(p.destination());
        ServerPlayer player = playerOf(server, p);
        if (level == null || destination == null) {
            return false;
        }
        End self = end(level, p.source().pos());
        DoorLinks links = DoorLinks.get(server);
        if (self == null || links.get(self.anchor().linkId()) != null) {
            return false;
        }
        DoorType type = self.type();
        Direction exitFacing = self.facing().getOpposite();
        BlockPos exitPos;
        if (type.kind() == DoorType.Kind.GATE) {
            DoorPlacement.Exit exit = GatePlacement.findUnlinkedGate(destination, p.target(), type, links, PENDING.keySet());
            if (exit == null) {
                exit = GatePlacement.buildExitGate(destination, p.target(), exitFacing, player, type);
            }
            exitPos = exit == null ? null : exit.lower();
        } else {
            DoorPlacement.Exit exit = type.temporary() ? null : DoorPlacement.findUnlinkedDoor(destination, p.target(), type, links, PENDING.keySet());
            if (exit == null) {
                exit = DoorPlacement.findSafeSpot(destination, p.target(), exitFacing);
            }
            if (exit == null) {
                exit = DoorPlacement.buildPlatform(destination, p.target(), exitFacing, player, type);
            }
            if (exit != null && !exit.existing()) {
                if (NeoForge.EVENT_BUS.post(new DimensionalDoorEvent(DimensionalDoorEvent.Action.ATTUNE, player, level, self.pos(), type,
                        GlobalPos.of(p.destination(), exit.lower()))).isCanceled()) {
                    message(player, "dorohedoro.door.refused");
                    failTemporary(self);
                    return false;
                }
                DimensionalDoorBlockEntity door = (DimensionalDoorBlockEntity) self.anchor();
                DoorHingeSide exitHinge = DoorGeometry.partnerHinge(self.facing(), door.hinge(), exit.facing());
                DoorPlacement.placeExitDoor(destination, exit, level.getBlockState(self.pos()), exitHinge);
            }
            exitPos = exit == null ? null : exit.lower();
        }
        End other = exitPos == null ? null : end(destination, exitPos);
        if (other == null) {
            message(player, "dorohedoro.door.no_safe_exit");
            failTemporary(self);
            return false;
        }
        if (type.kind() == DoorType.Kind.GATE && NeoForge.EVENT_BUS.post(new DimensionalDoorEvent(DimensionalDoorEvent.Action.ATTUNE,
                player, level, self.pos(), type, other.global())).isCanceled()) {
            message(player, "dorohedoro.door.refused");
            return false;
        }
        UUID owner = self.anchor().owner() != null ? self.anchor().owner() : p.player();
        link(self, other, owner);
        if (type.temporary()) {
            long expires = self.anchor().expiresAt() > 0 ? self.anchor().expiresAt() : level.getGameTime() + SMOKE_LIFETIME_TICKS;
            self.anchor().setExpiresAt(expires);
            other.anchor().setExpiresAt(expires);
        }
        Dorohedoro.LOGGER.info("Attuned {} at {} {} to {} {} in {} ms", type.id(), level.dimension().location(), self.pos(),
                p.destination().location(), other.pos(), (System.nanoTime() - started) / 1000 / 1000.0);
        level.playSound(null, self.pos(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.8F, 0.7F);
        message(player, "dorohedoro.door.attuned");
        if (p.openWhenDone()) {
            open(self, player);
        }
        return true;
    }

    private static void link(End a, End b, @Nullable UUID owner) {
        DoorLinks.Link link = DoorLinks.get(a.level().getServer()).create(a.type(), owner, a.global(), b.global(), a.level().getGameTime());
        a.anchor().setLink(link.id(), owner);
        b.anchor().setLink(link.id(), owner);
        if (a.anchor() instanceof DimensionalDoorBlockEntity da && b.anchor() instanceof DimensionalDoorBlockEntity) {
            setHinge(b, DoorGeometry.partnerHinge(a.facing(), da.hinge(), b.facing()));
        }
    }

    private static void failTemporary(End self) {
        if (self.type().temporary()) {
            dissolve(self);
        }
    }

    // ---------------------------------------------------------------- doors and gates being made

    /** A Smoke Door was just placed: it belongs to its placer, has a lifetime, and finds its exit at once. */
    static void formSmokeDoor(ServerLevel level, BlockPos pos, @Nullable ServerPlayer player) {
        End self = end(level, pos);
        if (self == null) {
            return;
        }
        if (player != null) {
            self.anchor().setOwner(player.getUUID());
        }
        self.anchor().setExpiresAt(level.getGameTime() + SMOKE_LIFETIME_TICKS);
        if (attune(level, pos, player, true) == AttuneResult.REFUSED && end(level, pos) != null) {
            dissolve(self);
        }
    }

    /**
     * Activation tool or ritual dagger on a gate core: validate the frame, form the leaves in a burst of smoke, then
     * link. A formed but unlinked gate just links again. Returns true if it did anything.
     */
    static boolean activateGate(ServerLevel level, GateCoreBlockEntity core, ServerPlayer player) {
        if (core.locked() && !mayManage(player, core)) {
            message(player, "dorohedoro.door.locked_by_owner");
            return false;
        }
        if (core.doorType() == DoorType.DEVIL_GATE && !core.hasSigil() && !level.getBlockState(core.getBlockPos()).getValue(GateCoreBlock.EXIT)) {
            message(player, "dorohedoro.gate.needs_sigil");
            return false;
        }
        if (core.formed() && DoorLinks.get(level.getServer()).get(core.linkId()) != null) {
            message(player, "dorohedoro.door.already_attuned");
            return false;
        }
        if (!core.formed()) {
            GateLayout layout = GateFrames.validate(level, core);
            if (layout == null) {
                message(player, "dorohedoro.gate.bad_frame." + core.doorType().id());
                return false;
            }
            core.setFormed(true, layout.minK());
            if (core.owner() == null) {
                core.setOwner(player.getUUID());
            }
            GateFrames.placeLeaves(level, layout, false);
            Vec3 c = layout.apertureCenter();
            level.sendParticles(core.doorType() == DoorType.DEVIL_GATE ? ParticleTypes.SOUL : ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    c.x, c.y, c.z, 40, layout.width() / 2.0, 1.2, 0.4, 0.01);
            level.playSound(null, core.getBlockPos(), core.doorType() == DoorType.DEVIL_GATE ? SoundEvents.SCULK_SHRIEKER_SHRIEK : SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.BLOCKS, 1.0F, 0.6F);
        }
        attune(level, core.getBlockPos(), player, false);
        return true;
    }

    /** A frame block near this core changed. A broken frame collapses the gate. */
    static void checkGate(ServerLevel level, GateCoreBlockEntity core) {
        if (core.formed() && !core.isIntact(level)) {
            collapse(level, core);
        }
    }

    /** Leaves vanish, the link is dropped, the far gate is shut. The core and the rest of the frame stay. */
    static void collapse(ServerLevel level, GateCoreBlockEntity core) {
        End self = end(level, core.getBlockPos());
        if (self == null) {
            return;
        }
        Dorohedoro.LOGGER.info("Gate at {} {} collapsed", level.dimension().location(), core.getBlockPos());
        unlink(self);
        GateLayout layout = core.layout();
        GateFrames.removeLeaves(level, layout);
        core.setPhase(DoorAnchorBlockEntity.Phase.CLOSED);
        core.setFormed(false, 0);
        Vec3 c = layout.apertureCenter();
        level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y, c.z, 30, 0.8, 1.2, 0.4, 0.02);
        level.playSound(null, core.getBlockPos(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.5F);
    }

    static boolean canKeyLink(ServerLevel level, GateCoreBlockEntity core, ServerPlayer player) {
        if (!mayManage(player, core)) {
            message(player, "dorohedoro.door.locked_by_owner");
            return false;
        }
        if (core.doorType() != DoorType.ARTIFICIAL_DOOR || !core.formed()) {
            message(player, "dorohedoro.key.needs_formed");
            return false;
        }
        if (DoorLinks.get(level.getServer()).get(core.linkId()) != null || PENDING.containsKey(DoorLinks.at(level, core.getBlockPos()))) {
            message(player, "dorohedoro.door.already_attuned");
            return false;
        }
        return true;
    }

    /** Door Linking Key: pairs two gates the player built, one in each world. */
    static boolean keyLink(ServerLevel level, GlobalPos stored, GateCoreBlockEntity core, ServerPlayer player) {
        if (!canKeyLink(level, core, player)) {
            return false;
        }
        ServerLevel otherLevel = level.getServer().getLevel(stored.dimension());
        if (otherLevel == null || !core.doorType().otherSide(level.dimension()).equals(stored.dimension())) {
            message(player, "dorohedoro.key.same_world");
            return false;
        }
        otherLevel.getChunk(stored.pos());
        End other = end(otherLevel, stored.pos());
        if (!(other != null && other.anchor() instanceof GateCoreBlockEntity otherCore) || !canKeyLink(otherLevel, otherCore, player)) {
            message(player, "dorohedoro.key.lost");
            return true; // Clear the key: what it pointed at is gone or taken.
        }
        End self = end(level, core.getBlockPos());
        if (self == null || NeoForge.EVENT_BUS.post(new DimensionalDoorEvent(DimensionalDoorEvent.Action.ATTUNE, player, level,
                core.getBlockPos(), core.doorType(), other.global())).isCanceled()) {
            message(player, "dorohedoro.door.refused");
            return false;
        }
        link(self, other, core.owner() != null ? core.owner() : player.getUUID());
        level.playSound(null, core.getBlockPos(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.8F, 0.9F);
        message(player, "dorohedoro.door.attuned");
        return true;
    }

    // ---------------------------------------------------------------- opening and closing

    private static void open(End self, @Nullable ServerPlayer player) {
        DoorAnchorBlockEntity anchor = self.anchor();
        if (anchor.locked() && (player == null || !mayManage(player, anchor))) {
            message(player, "dorohedoro.door.locked_by_owner");
            self.level().playSound(null, self.pos(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6F, 0.6F);
            return;
        }
        if (anchor instanceof GateCoreBlockEntity core && !core.isIntact(self.level())) {
            collapse(self.level(), core);
            message(player, "dorohedoro.gate.broken");
            return;
        }
        End other = partner(self);
        if (other == null) {
            message(player, anchor.linkId() == null
                    ? (anchor instanceof GateCoreBlockEntity ? "dorohedoro.gate.not_linked" : "dorohedoro.door.not_attuned")
                    : "dorohedoro.door.link_broken");
            return;
        }
        if (other.anchor() instanceof GateCoreBlockEntity otherCore && !otherCore.isIntact(other.level())) {
            collapse(other.level(), otherCore);
            message(player, "dorohedoro.door.link_broken");
            return;
        }
        if (other.anchor().phase() != DoorAnchorBlockEntity.Phase.CLOSED) {
            message(player, "dorohedoro.door.busy");
            return;
        }
        if (NeoForge.EVENT_BUS.post(new DimensionalDoorEvent(DimensionalDoorEvent.Action.OPEN, player, self.level(), self.pos(),
                self.type(), other.global())).isCanceled()) {
            message(player, "dorohedoro.door.refused");
            return;
        }
        openPair(self, other);
    }

    private static void requestClose(End self, ServerPlayer player) {
        self.anchor().requestClose(true);
        End other = partner(self);
        if (occupied(self) || (other != null && occupied(other))) {
            message(player, "dorohedoro.door.waiting_for_clear");
        }
    }

    /** Makes sure both portals exist and match, then starts both ends swinging. */
    static void openPair(End a, End b) {
        if (a.anchor() instanceof DimensionalDoorBlockEntity da && b.anchor() instanceof DimensionalDoorBlockEntity) {
            // Keep the partner's hinge consistent so both open panels sit on the same side of the crossing.
            setHinge(b, DoorGeometry.partnerHinge(a.facing(), da.hinge(), b.facing()));
        }
        ensurePortal(a, b);
        ensurePortal(b, a);
        a.anchor().setPhase(DoorAnchorBlockEntity.Phase.OPENING);
        b.anchor().setPhase(DoorAnchorBlockEntity.Phase.OPENING);
        a.anchor().applyOpen(a.level(), true);
        b.anchor().applyOpen(b.level(), true);
        boolean gate = a.type().kind() == DoorType.Kind.GATE;
        a.level().playSound(null, a.pos(), gate ? SoundEvents.WOODEN_DOOR_OPEN : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0F, gate ? 0.6F : 0.8F);
        b.level().playSound(null, b.pos(), gate ? SoundEvents.WOODEN_DOOR_OPEN : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0F, gate ? 0.6F : 0.8F);
    }

    /** Spawns {@code self}'s portal toward {@code other}, or keeps the existing one if it still matches. */
    private static void ensurePortal(End self, End other) {
        DQuaternion rotation = DoorGeometry.rotationBetween(self.facing(), other.facing());
        boolean identity = rotation.rotate(new Vec3(1, 0, 0)).distanceToSqr(new Vec3(1, 0, 0)) < 1.0E-9;
        UUID id = self.anchor().portalId();
        if (id != null && self.level().getEntity(id) instanceof DoorPortal existing && !existing.isRemoved()) {
            boolean matches = existing.getOriginPos().distanceToSqr(self.aperture()) < 1.0E-9
                    && existing.getDestPos().distanceToSqr(other.aperture()) < 1.0E-9
                    && existing.getDestDim().equals(other.level().dimension())
                    && existing.getNormal().distanceToSqr(Vec3.atLowerCornerOf(self.facing().getOpposite().getNormal())) < 1.0E-9;
            if (matches) {
                return;
            }
            existing.discard();
        }
        DoorPortal portal = ModDoors.DOOR_PORTAL.get().create(self.level());
        if (portal == null) {
            throw new IllegalStateException("Door portal entity type failed to create an entity");
        }
        portal.setOriginPos(self.aperture());
        portal.setOrientationAndSize(DoorGeometry.axisW(self.facing()), DoorGeometry.axisH(),
                self.anchor().apertureWidth(), self.anchor().apertureHeight());
        portal.setDestinationDimension(other.level().dimension());
        portal.setDestination(other.aperture());
        portal.setRotation(identity ? null : rotation);
        portal.setInteractable(false);
        portal.setAnchor(self.pos());
        if (!self.level().addFreshEntity(portal)) {
            Dorohedoro.LOGGER.warn("Door portal at {} in {} was refused by the level", self.pos(), self.level().dimension().location());
            return;
        }
        self.anchor().setPortalId(portal.getUUID());
    }

    private static void beginClose(End end) {
        end.anchor().setPhase(DoorAnchorBlockEntity.Phase.CLOSING);
        end.anchor().applyOpen(end.level(), false);
        boolean gate = end.type().kind() == DoorType.Kind.GATE;
        end.level().playSound(null, end.pos(), gate ? SoundEvents.WOODEN_DOOR_CLOSE : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.0F, gate ? 0.6F : 0.8F);
    }

    private static void finishClose(ServerLevel level, DoorAnchorBlockEntity anchor) {
        anchor.setPhase(DoorAnchorBlockEntity.Phase.CLOSED);
        if (!playerNear(level, anchor.apertureCenter(), WARM_OUT)) {
            removePortal(level, anchor);
        }
    }

    /** Ticked by every anchor's block entity on the server. */
    static void tick(ServerLevel level, BlockPos pos, DoorAnchorBlockEntity anchor) {
        long now = level.getGameTime();
        long elapsed = now - anchor.phaseStart();
        switch (anchor.phase()) {
            // Each end also settles its partner, whose chunk may not be ticking if nobody stands near it.
            // Both ends started their swing on the same tick and all dimensions share one game clock.
            case OPENING -> {
                if (elapsed >= DoorAnchorBlockEntity.SWING_TICKS) {
                    anchor.setPhase(DoorAnchorBlockEntity.Phase.OPEN);
                    End other = partnerOf(level, pos);
                    if (other != null && other.anchor().phase() == DoorAnchorBlockEntity.Phase.OPENING) {
                        other.anchor().setPhase(DoorAnchorBlockEntity.Phase.OPEN);
                    }
                }
            }
            case CLOSING -> {
                if (elapsed >= DoorAnchorBlockEntity.SWING_TICKS) {
                    End other = partnerOf(level, pos);
                    finishClose(level, anchor);
                    if (other != null && other.anchor().phase() == DoorAnchorBlockEntity.Phase.CLOSING) {
                        finishClose(other.level(), other.anchor());
                    }
                }
            }
            case CLOSED, OPEN -> {}
        }
        int phaseOffset = (int) (pos.asLong() & 15);
        // Temporary doors: ask to close when the time is up, dissolve once shut (or if they never linked).
        if (anchor.expiresAt() > 0 && now >= anchor.expiresAt()) {
            if (anchor.isPassable()) {
                anchor.requestClose(true);
            } else if (anchor.phase() == DoorAnchorBlockEntity.Phase.CLOSED && !PENDING.containsKey(DoorLinks.at(level, pos))) {
                End self = end(level, pos);
                if (self != null) {
                    dissolve(self);
                }
                return;
            }
        }
        if (anchor.isPassable() && anchor.closeRequested() && now % 4 == 0) {
            End self = end(level, pos);
            if (self == null) {
                return;
            }
            End other = partner(self);
            if (occupied(self) || (other != null && occupied(other))) {
                return; // Never shut a door on someone standing in it. Try again shortly.
            }
            beginClose(self);
            if (other != null && other.anchor().isPassable()) {
                beginClose(other);
            }
        }
        if ((now + phaseOffset) % 10 == 0) {
            warm(level, pos, anchor);
        }
        if (anchor instanceof GateCoreBlockEntity core && core.formed() && (now + phaseOffset) % 20 == 5) {
            checkGate(level, core);
        }
    }

    /** Spawns the portal of a linked anchor a player is approaching, and removes it once it is shut and abandoned. */
    private static void warm(ServerLevel level, BlockPos pos, DoorAnchorBlockEntity anchor) {
        if (anchor.linkId() == null) {
            return;
        }
        UUID id = anchor.portalId();
        boolean hasPortal = id != null && level.getEntity(id) instanceof DoorPortal portal && !portal.isRemoved();
        Vec3 at = anchor.apertureCenter();
        if (!hasPortal && playerNear(level, at, WARM_IN)) {
            End self = end(level, pos);
            End other = self == null ? null : partner(self);
            if (self != null && other != null) {
                ensurePortal(self, other);
            }
        } else if (hasPortal && anchor.phase() == DoorAnchorBlockEntity.Phase.CLOSED && !playerNear(level, at, WARM_OUT)) {
            removePortal(level, anchor);
        }
    }

    private static boolean playerNear(ServerLevel level, Vec3 at, double radius) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(at) <= radius * radius) {
                return true;
            }
        }
        return false;
    }

    private static @Nullable End partnerOf(ServerLevel level, BlockPos pos) {
        End self = end(level, pos);
        return self == null ? null : partner(self);
    }

    // ---------------------------------------------------------------- removal

    /** The anchor block is being replaced: drop its link and shut the far end. A temporary partner dissolves too. */
    static void onAnchorRemoved(ServerLevel level, BlockPos pos, DoorAnchorBlockEntity anchor) {
        PENDING.remove(DoorLinks.at(level, pos));
        removePortal(level, anchor);
        End far = unlinkFrom(level, pos, anchor);
        if (far != null && far.type().temporary()) {
            dissolve(far);
        }
    }

    /** Drops {@code self}'s link and resets both ends to shut and unlinked. */
    private static void unlink(End self) {
        removePortal(self.level(), self.anchor());
        unlinkFrom(self.level(), self.pos(), self.anchor());
        self.anchor().setLink(null, null);
        self.anchor().setPhase(DoorAnchorBlockEntity.Phase.CLOSED);
        self.anchor().applyOpen(self.level(), false);
    }

    private static @Nullable End unlinkFrom(ServerLevel level, BlockPos pos, DoorAnchorBlockEntity anchor) {
        DoorLinks links = DoorLinks.get(level.getServer());
        DoorLinks.Link link = links.get(anchor.linkId());
        if (link == null) {
            return null;
        }
        links.remove(link.id());
        GlobalPos otherPos = link.other(DoorLinks.at(level, pos));
        ServerLevel otherLevel = otherPos == null ? null : level.getServer().getLevel(otherPos.dimension());
        if (otherLevel == null) {
            return null;
        }
        otherLevel.getChunk(otherPos.pos());
        End other = end(otherLevel, otherPos.pos());
        if (other == null || !link.id().equals(other.anchor().linkId())) {
            return null;
        }
        removePortal(otherLevel, other.anchor());
        other.anchor().setPhase(DoorAnchorBlockEntity.Phase.CLOSED);
        other.anchor().setLink(null, null);
        other.anchor().applyOpen(otherLevel, false);
        return other;
    }

    /** Removes a temporary door in a puff of smoke. It drops nothing. */
    static void dissolve(End end) {
        ServerLevel level = end.level();
        BlockPos pos = end.pos();
        Vec3 c = end.aperture();
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y, c.z, 24, 0.3, 0.8, 0.3, 0.02);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 0.7F);
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof DimensionalDoorBlock) {
            level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockState(pos).getBlock() instanceof DimensionalDoorBlock) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    // ---------------------------------------------------------------- helpers

    public static @Nullable End end(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof DoorAnchorBlockEntity anchor)) {
            return null;
        }
        return new End(level, pos.immutable(), anchor);
    }

    /** Resolves the other end of a link, loading its chunk. Drops the link if the other anchor is gone. */
    public static @Nullable End partner(End self) {
        MinecraftServer server = self.level().getServer();
        DoorLinks links = DoorLinks.get(server);
        DoorLinks.Link link = links.get(self.anchor().linkId());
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
        if (other == null || !link.id().equals(other.anchor().linkId())) {
            Dorohedoro.LOGGER.warn("Door link {} lost its far end at {}; unlinking", link.id(), otherPos);
            links.remove(link.id());
            removePortal(self.level(), self.anchor());
            self.anchor().setLink(null, null);
            return null;
        }
        return other;
    }

    /** True if anything solid to the game stands in the doorway. */
    static boolean occupied(End end) {
        AABB box = end.anchor().threshold().inflate(0.05);
        return !end.level().getEntities((Entity) null, box,
                e -> !(e instanceof Portal) && e.isAlive() && EntitySelector.NO_SPECTATORS.test(e)).isEmpty();
    }

    private static BlockPos scaledTarget(End self, ServerLevel destination) {
        double scale = DimensionType.getTeleportationScale(self.level().dimensionType(), destination.dimensionType());
        return destination.getWorldBorder().clampToBounds(self.pos().getX() * scale, self.pos().getY(), self.pos().getZ() * scale);
    }

    private static void setHinge(End door, DoorHingeSide hinge) {
        BlockState state = door.level().getBlockState(door.pos());
        if (state.getBlock() instanceof DimensionalDoorBlock && state.getValue(DoorBlock.HINGE) != hinge) {
            door.level().setBlock(door.pos(), state.setValue(DoorBlock.HINGE, hinge), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
        }
    }

    private static void removePortal(ServerLevel level, DoorAnchorBlockEntity anchor) {
        UUID id = anchor.portalId();
        if (id != null && level.getEntity(id) instanceof DoorPortal portal) {
            portal.discard();
        }
        if (id != null) {
            anchor.setPortalId(null);
        }
    }

    public static boolean mayManage(ServerPlayer player, DoorAnchorBlockEntity anchor) {
        return anchor.owner() == null || anchor.owner().equals(player.getUUID()) || player.hasPermissions(2);
    }

    private static void message(@Nullable ServerPlayer player, String key) {
        if (player != null) {
            player.displayClientMessage(Component.translatable(key), true);
        }
    }
}
