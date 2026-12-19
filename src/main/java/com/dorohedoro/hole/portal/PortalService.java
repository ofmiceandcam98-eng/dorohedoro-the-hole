package com.dorohedoro.hole.portal;

import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.registry.ModItems;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** Shared, server-only one-to-one travel path. A source frame creates a matching, linked exit in the destination. */
public final class PortalService {
    /** Shared with Smoke Doors, so stepping out of one door never bounces a player straight back. */
    static final Map<UUID, Long> TRAVEL_COOLDOWNS = new HashMap<>();
    static final int COOLDOWN_TICKS = 80;
    private static final int HEIGHT = 5;
    /** How far from the matching spot the far end may stand, and the spacing of the columns tried. */
    private static final int SEARCH_RADIUS = 16;
    private static final int SEARCH_STEP = 4;
    private PortalService() {}

    public record Frame(BlockPos core, Direction.Axis axis, PortalKind kind, boolean generated) {
        public BlockPos at(int column, int height) {
            int delta = column - kind.coreColumn;
            return axis == Direction.Axis.X ? core.offset(delta, height, 0) : core.offset(0, height, delta);
        }
        public BlockPos stand(int sign) {
            return axis == Direction.Axis.X ? core.offset(0, 0, sign) : core.offset(sign, 0, 0);
        }
    }

    /**
     * The activation tool (or ritual tool) on a complete frame: frame gates are no longer portals, so the frame takes a
     * realm door in its opening, the rest of the opening is walled with the frame's own stone, and the door links the
     * first time it is opened, seamlessly, like any realm door.
     */
    public static void activate(ServerLevel source, BlockPos corePos, PortalKind kind, Player actor) {
        if (kind.target(source) == null) { notify(actor, "This door cannot connect from this dimension."); return; }
        if (!(source.getBlockEntity(corePos) instanceof PortalCoreBlockEntity)) return;
        Frame frame = findFrame(source, corePos, kind);
        if (frame == null) { notify(actor, "Frame incomplete: check the 4x5 or 5x5 ring and empty doorway."); return; }
        if (actor instanceof ServerPlayer sp && !permitted(source, frame, sp)) {
            notify(actor, "This frame stands on protected land."); return;
        }
        if (toDoor(source, frame) == null) { notify(actor, "The doorway is blocked."); return; }
        notify(actor, "The frame takes a door. Open it to reach the other side.");
        if (actor instanceof ServerPlayer builder) com.dorohedoro.hole.progress.HoleAdvancements.award(builder, kind == PortalKind.ARTIFICIAL
                ? com.dorohedoro.hole.progress.HoleAdvancements.ARTIFICIAL_DOOR_OPENED : com.dorohedoro.hole.progress.HoleAdvancements.DEVIL_GATE_OPENED);
    }

    /**
     * Turns a frame into a doorway: a realm door of the frame's kind stands in the opening above the core, the rest of
     * the opening is filled with the frame's stone, and any old portal surface goes. The frame itself stays as masonry.
     * A door made in a generated (far-end) frame is an exit door and drops nothing. Returns the door's lower half.
     */
    @javax.annotation.Nullable
    static BlockPos toDoor(ServerLevel level, Frame frame) {
        BlockPos lower = frame.at(frame.kind.coreColumn, 1);
        // The door faces away from the side you can stand on, so you open it from there.
        boolean front = validLanding(level, frame.stand(1)) || !validLanding(level, frame.stand(-1));
        Direction facing = frame.axis == Direction.Axis.X ? (front ? Direction.NORTH : Direction.SOUTH)
                : (front ? Direction.WEST : Direction.EAST);
        BlockState wall = (frame.generated ? frame.kind.generatedFrame() : frame.kind.frame()).defaultBlockState();
        for (int x = 1; x < frame.kind.width - 1; x++) for (int y = 1; y < HEIGHT - 1; y++) {
            BlockPos at = frame.at(x, y);
            BlockState here = level.getBlockState(at);
            if (!here.isAir() && !here.is(ModBlocks.PORTAL_SURFACE.get())) return null;
        }
        for (int x = 1; x < frame.kind.width - 1; x++) for (int y = 1; y < HEIGHT - 1; y++) {
            BlockPos at = frame.at(x, y);
            boolean doorway = x == frame.kind.coreColumn && y < 3;
            level.setBlock(at, doorway ? Blocks.AIR.defaultBlockState() : wall, Block.UPDATE_ALL);
        }
        RealmDoorBlock block = frame.kind == PortalKind.ARTIFICIAL ? RealmDoors.SORCERERS_DOOR.get() : RealmDoors.HELL_DOOR.get();
        BlockState door = block.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DoorBlock.FACING, facing)
                .setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER)
                .setValue(com.dorohedoro.hole.door.DimensionalDoorBlock.EXIT, frame.generated);
        level.setBlock(lower, door, Block.UPDATE_ALL);
        level.setBlock(lower.above(), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        return lower;
    }

    /**
     * A gate saved before frames became doors. Both ends become doors and stay joined to each other. Called by the
     * core's ticker; the core is deactivated afterwards, so this runs once.
     */
    static void convertSaved(ServerLevel level, BlockPos corePos, PortalCoreBlockEntity core) {
        PortalKind kind = kindOf(level.getBlockState(corePos));
        Frame frame = kind == null ? null : findFrame(level, corePos, kind);
        if (frame == null) { core.deactivate(); return; }
        BlockPos here = toDoor(level, frame);
        core.deactivate();
        if (here == null || core.destination() == null || core.destinationCore() == null) return;
        ServerLevel far = level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, core.destination()));
        if (far == null) return;
        far.getChunkAt(core.destinationCore());
        BlockPos there = null;
        if (far.getBlockEntity(core.destinationCore()) instanceof PortalCoreBlockEntity other && other.active()
                && core.id().equals(other.linkedId()) && other.id().equals(core.linkedId())) {
            Frame farFrame = findFrame(far, core.destinationCore(), kind);
            there = farFrame == null ? null : toDoor(far, farFrame);
            other.deactivate();
        }
        var a = there == null ? null : com.dorohedoro.hole.door.DoorService.end(level, here);
        var b = there == null ? null : com.dorohedoro.hole.door.DoorService.end(far, there);
        if (a != null && b != null) com.dorohedoro.hole.door.DoorService.pair(a, b);
        com.dorohedoro.hole.Dorohedoro.LOGGER.info("Old {} gate at {} {} is a door now{}", kind, level.dimension().location(), corePos,
                a != null && b != null ? ", joined to " + far.dimension().location() + " " + there : "");
    }

    @javax.annotation.Nullable
    static PortalKind kindOf(BlockState state) {
        if (state.is(ModBlocks.ARTIFICIAL_DOOR_CORE.get()) || state.is(ModBlocks.GENERATED_ARTIFICIAL_CORE.get())) return PortalKind.ARTIFICIAL;
        if (state.is(ModBlocks.INFERNAL_DOOR_CORE.get()) || state.is(ModBlocks.GENERATED_INFERNAL_CORE.get())) return PortalKind.DEVIL;
        return null;
    }

    /** Strict frame validation, no guesswork about diagonal or mirrored portal geometry. */
    public static Frame findFrame(ServerLevel world, BlockPos core, PortalKind kind) {
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            for (boolean generated : new boolean[]{false, true}) {
            Frame frame = new Frame(core, axis, kind, generated);
            boolean valid = true;
            for (int x = 0; x < kind.width && valid; x++) {
                for (int y = 0; y < HEIGHT; y++) {
                    BlockPos p = frame.at(x, y);
                    BlockState state = world.getBlockState(p);
                    if (x == kind.coreColumn && y == 0) {
                        if (!state.is(generated ? kind.generatedCore() : kind.core())) { valid = false; break; }
                    } else if (y == 0 || y == HEIGHT - 1 || x == 0 || x == kind.width - 1) {
                        if (!state.is(generated ? kind.generatedFrame() : kind.frame())) { valid = false; break; }
                    } else if (!state.isAir() && !state.is(ModBlocks.PORTAL_SURFACE.get())) {
                        valid = false; break;
                    }
                }
            }
            if (valid) return frame;
            }
        }
        return null;
    }

    /** Set when the last site search turned down a clear site only because the builder may not build there. */
    private static final ThreadLocal<Boolean> CLAIM_BLOCKED = ThreadLocal.withInitial(() -> false);

    /**
     * First free height of a column, loading (and if needed generating) its chunk first. {@code Level.getHeight} answers
     * the bottom of the world for a chunk that is not loaded, which made every far-end search in unvisited land fail.
     */
    static int surfaceY(ServerLevel level, Heightmap.Types type, int x, int z) {
        return level.getChunk(x >> 4, z >> 4).getHeight(type, x & 15, z & 15) + 1;
    }

    /** Set when the last search fell back to a platform in open air. */
    private static final ThreadLocal<Boolean> PLATFORM_SITE = ThreadLocal.withInitial(() -> false);

    /**
     * Finds where the far end of a door stands: on the ground as close as possible to the same coordinates, searching in
     * square rings outward (nearest first) to {@link #SEARCH_RADIUS} blocks. Ground under natural leaves, grass, flowers
     * and thin snow counts. If no ground site exists there (open water, a dense forest on a slope, a ravine), the far end
     * gets a small platform in open air above the highest block, so a door always has somewhere to land. Either way the
     * site must be somewhere the builder may build. The search is finite, so at most a few chunks are generated.
     */
    private static BlockPos findSafeSite(ServerLevel level, BlockPos near, Direction.Axis axis, PortalKind kind, ServerPlayer builder) {
        CLAIM_BLOCKED.set(false);
        PLATFORM_SITE.set(false);
        for (int r = 0; r <= SEARCH_RADIUS; r += SEARCH_STEP) {
            for (int dx = -r; dx <= r; dx += SEARCH_STEP) for (int dz = -r; dz <= r; dz += SEARCH_STEP) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                int x = near.getX() + dx, z = near.getZ() + dz;
                int y = surfaceY(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (y < level.getMinBuildHeight() + 4 || y > level.getMaxBuildHeight() - HEIGHT - 3) continue;
                Frame test = new Frame(new BlockPos(x, y, z), axis, kind, true);
                if (!safeSite(level, test)) continue;
                if (permitted(level, test, builder)) return test.core();
                CLAIM_BLOCKED.set(true);
            }
        }
        // No ready-made ground site: like a Nether portal, the far end is made at the same coordinates anyway, at ground
        // level (or just above sea level over water). Natural blocks in its way are cleared and a floor is laid under it.
        int y = Math.max(surfaceY(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near.getX(), near.getZ()), level.getSeaLevel() + 1);
        y = Math.max(level.getMinBuildHeight() + 4, Math.min(y, level.getMaxBuildHeight() - HEIGHT - 3));
        Frame forced = new Frame(new BlockPos(near.getX(), y, near.getZ()), axis, kind, true);
        if (!carvable(level, forced)) return null;
        if (!permitted(level, forced, builder)) { CLAIM_BLOCKED.set(true); return null; }
        PLATFORM_SITE.set(true);
        return forced.core();
    }

    /** Every cell the forced far end needs (frame, opening, both landings) can be cleared: no containers or bedrock. */
    private static boolean carvable(ServerLevel level, Frame frame) {
        for (BlockPos p : forcedCells(frame)) {
            if (!level.isInWorldBounds(p)) return false;
            BlockState state = level.getBlockState(p);
            if (state.hasBlockEntity() || state.getDestroySpeed(level, p) < 0) return false;
        }
        return true;
    }

    private static java.util.List<BlockPos> forcedCells(Frame frame) {
        java.util.List<BlockPos> cells = new java.util.ArrayList<>();
        for (int x = 0; x < frame.kind.width; x++) for (int y = 0; y < HEIGHT; y++) cells.add(frame.at(x, y));
        for (int side : new int[]{-1, 1}) {
            for (int x = 0; x < frame.kind.width; x++) {
                BlockPos feet = frame.at(x, 0).offset(frame.stand(side).subtract(frame.core()));
                cells.add(feet);
                cells.add(feet.above());
            }
        }
        return cells;
    }

    /** Clears the forced far end's cells to air, then lays the floor under it. */
    private static void carve(ServerLevel level, Frame frame) {
        for (BlockPos p : forcedCells(frame)) {
            if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    /**
     * Natural ground cover the far end may clear: air, plants, grass, single snow layers and leaves that grew naturally.
     * Never fluids, never anything with a block entity, never player-placed leaves.
     */
    static boolean clearable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return true;
        if (!level.getFluidState(pos).isEmpty() || state.hasBlockEntity()) return false;
        if (state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) {
            return !state.getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT);
        }
        return state.canBeReplaced();
    }

    /** The frame, its opening and both landing cells (with the cell above each) are empty air. */
    private static boolean openAir(ServerLevel level, Frame frame) {
        for (int x = 0; x < frame.kind.width; x++) for (int y = 0; y < HEIGHT; y++) {
            if (!level.getBlockState(frame.at(x, y)).isAir()) return false;
        }
        for (int side : new int[]{-1, 1}) {
            BlockPos feet = frame.stand(side);
            if (!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()) return false;
        }
        return true;
    }

    /** A floor under the frame and one row on each side, placed only into air. Plain stone, recovered like any stone. */
    private static void buildPlatform(ServerLevel level, Frame frame) {
        BlockState floor = (frame.kind == PortalKind.ARTIFICIAL ? Blocks.STONE_BRICKS : ModBlocks.HELL_ROCK.get()).defaultBlockState();
        for (int x = -1; x <= frame.kind.width; x++) for (int side = -1; side <= 1; side++) {
            BlockPos below = frame.at(x, 0).offset(frame.stand(side).subtract(frame.core())).below();
            if (level.getBlockState(below).isAir()) level.setBlock(below, floor, Block.UPDATE_ALL);
        }
    }

    /**
     * The far end of a door is built for the player who activates it, so it must be somewhere they could build by hand.
     * This is what keeps a door from opening inside someone else's FTB Chunks claim or spawn protection.
     */
    private static boolean permitted(ServerLevel level, Frame frame, ServerPlayer builder) {
        if (builder == null) return true;
        for (int x = 0; x < frame.kind.width; x++) for (int y = 0; y < HEIGHT; y++) {
            if (!com.dorohedoro.hole.world.BlockProtection.mayPlace(builder, level, frame.at(x, y))) return false;
        }
        for (int side : new int[]{-1, 1}) {
            if (!com.dorohedoro.hole.world.BlockProtection.mayPlace(builder, level, frame.stand(side))) return false;
        }
        return true;
    }

    private static boolean safeSite(ServerLevel level, Frame frame) {
        for (int x = 0; x < frame.kind.width; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                if (!clearable(level, frame.at(x, y))) return false;
            }
            BlockPos base = frame.at(x, 0).below();
            if (!level.getBlockState(base).isFaceSturdy(level, base, Direction.UP)) return false;
        }
        // The player must arrive outside the opening, in a collision-free and solid-footed cell.
        return validLanding(level, frame.stand(1)) || validLanding(level, frame.stand(-1));
    }

    /** Feet and head cells the player can stand in (grass and flowers are fine), dry, on solid ground. */
    private static boolean validLanding(ServerLevel level, BlockPos feet) {
        BlockPos below = feet.below();
        return open(level, feet) && open(level, feet.above())
                && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    static boolean open(ServerLevel level, BlockPos pos) {
        return level.getFluidState(pos).isEmpty() && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static void buildFrame(ServerLevel level, Frame frame) {
        for (int x = 0; x < frame.kind.width; x++) for (int y = 0; y < HEIGHT; y++) {
            BlockPos at = frame.at(x, y);
            // Natural cover inside the opening (leaves, tall grass) goes; the surface fills it afterwards.
            if (!level.getBlockState(at).isAir() && clearable(level, at)) level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            if (y == 0 || y == HEIGHT - 1 || x == 0 || x == frame.kind.width - 1) {
                Block b = (x == frame.kind.coreColumn && y == 0)
                        ? (frame.generated ? frame.kind.generatedCore() : frame.kind.core())
                        : (frame.generated ? frame.kind.generatedFrame() : frame.kind.frame());
                level.setBlock(frame.at(x, y), b.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    private static void fillInterior(ServerLevel level, Frame frame) {
        for (int x = 1; x < frame.kind.width - 1; x++) for (int y = 1; y < HEIGHT - 1; y++) {
            BlockState smoke = ModBlocks.PORTAL_SURFACE.get().defaultBlockState().setValue(PortalSurfaceBlock.AXIS, frame.axis);
            level.setBlock(frame.at(x, y), smoke, Block.UPDATE_ALL);
        }
    }

    /** Called by the door surface. Never trusts the client for destination or ownership data. */
    public static void enter(ServerLevel source, BlockPos surface, Direction.Axis axis, ServerPlayer player) {
        long tick = source.getServer().getTickCount();
        if (TRAVEL_COOLDOWNS.getOrDefault(player.getUUID(), 0L) > tick) return;
        if (SmokeDoors.enter(source, surface, player)) return;
        // Only bottom-row cores of an intact frame can authorize a teleport.
        for (int height = 1; height < HEIGHT - 1; height++) for (int offset = -3; offset <= 3; offset++) {
            BlockPos candidate = axis == Direction.Axis.X ? surface.offset(offset, -height, 0) : surface.offset(0, -height, offset);
            BlockEntity be = source.getBlockEntity(candidate);
            if (!(be instanceof PortalCoreBlockEntity core) || !core.active()) continue;
            PortalKind kind = source.getBlockState(candidate).is(ModBlocks.ARTIFICIAL_DOOR_CORE.get()) ? PortalKind.ARTIFICIAL
                    : source.getBlockState(candidate).is(ModBlocks.GENERATED_ARTIFICIAL_CORE.get()) ? PortalKind.ARTIFICIAL
                    : source.getBlockState(candidate).is(ModBlocks.INFERNAL_DOOR_CORE.get()) ? PortalKind.DEVIL
                    : source.getBlockState(candidate).is(ModBlocks.GENERATED_INFERNAL_CORE.get()) ? PortalKind.DEVIL : null;
            if (kind == null) continue;
            Frame frame = findFrame(source, candidate, kind);
            if (frame == null || frame.axis != axis) continue;
            if (core.destination() == null || core.destinationCore() == null) continue;
            ResourceKey<Level> destKey = ResourceKey.create(Registries.DIMENSION, core.destination());
            if (!kind.links(source.dimension(), destKey)) continue;
            ServerLevel destLevel = source.getServer().getLevel(destKey);
            if (destLevel == null) continue;
            // Force destination chunk availability before any entity crosses dimensions.
            destLevel.getChunkAt(core.destinationCore());
            BlockEntity otherBE = destLevel.getBlockEntity(core.destinationCore());
            boolean linked = otherBE instanceof PortalCoreBlockEntity other && other.active() && other.id().equals(core.linkedId())
                    && core.id().equals(other.linkedId()) && source.dimension().location().equals(other.destination())
                    && candidate.equals(other.destinationCore());
            Frame returnFrame = linked ? findFrame(destLevel, core.destinationCore(), kind) : null;
            if (returnFrame == null || returnFrame.axis != frame.axis) {
                // The far end was broken or griefed. A door the player built opens a fresh far end, so nobody is ever
                // cut off by losing the other side; a generated far end only closes.
                if (!frame.generated()) reopen(source, candidate, kind, core, player);
                return;
            }
            BlockPos landing = validLanding(destLevel, returnFrame.stand(1)) ? returnFrame.stand(1)
                    : validLanding(destLevel, returnFrame.stand(-1)) ? returnFrame.stand(-1) : null;
            if (landing == null) { notify(player, "Return doorway obstructed; travel prevented."); return; }
            TRAVEL_COOLDOWNS.put(player.getUUID(), tick + COOLDOWN_TICKS);
            Vec3 spawn = new Vec3(landing.getX() + 0.5D, landing.getY(), landing.getZ() + 0.5D);
            boolean leavingHell = kind == PortalKind.DEVIL && !source.dimension().equals(Level.OVERWORLD);
            player.changeDimension(new DimensionTransition(destLevel, spawn, Vec3.ZERO,
                    facingAway(returnFrame.core(), landing), 0.0F, DimensionTransition.PLAY_PORTAL_SOUND));
            com.dorohedoro.hole.progress.HoleAdvancements.award(player, com.dorohedoro.hole.progress.HoleAdvancements.TRAVELED_BY_DOOR);
            if (leavingHell && player.isAlive()) com.dorohedoro.hole.progress.HoleAdvancements.award(player,
                    com.dorohedoro.hole.progress.HoleAdvancements.RETURNED_FROM_HELL);
            return;
        }
    }

    /**
     * The Door Linking Key joins two doors the player built themselves, one in the Hole and one in the realm, instead of
     * letting activation generate a far end. The first unlinked door it touches is remembered on the key; the second, in
     * the other world and of the same kind, is linked to it. Both frames must be complete, and the second door must be
     * somewhere the player may build. Touching the remembered door again makes the key forget it.
     */
    static void useLinkingKey(ServerLevel level, BlockPos corePos, PortalKind kind, net.minecraft.world.item.ItemStack key,
            ServerPlayer player) {
        var data = key.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        net.minecraft.nbt.CompoundTag tag = data == null ? null : data.copyTag();
        if (tag == null || !tag.contains("DoorDimension")) {
            if (findFrame(level, corePos, kind) == null) { keyMessage(player, "incomplete"); return; }
            net.minecraft.nbt.CompoundTag remembered = new net.minecraft.nbt.CompoundTag();
            remembered.putString("DoorDimension", level.dimension().location().toString());
            remembered.putLong("DoorCore", corePos.asLong());
            remembered.putString("DoorKind", kind.name());
            key.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(remembered));
            keyMessage(player, "remembered");
            return;
        }
        ResourceKey<Level> otherKey = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("DoorDimension")));
        BlockPos otherPos = BlockPos.of(tag.getLong("DoorCore"));
        if (otherKey.equals(level.dimension()) && otherPos.equals(corePos)) {
            key.remove(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
            keyMessage(player, "forgot");
            return;
        }
        if (!otherKey.equals(kind.target(level))) { keyMessage(player, "same_world"); return; }
        if (!kind.name().equals(tag.getString("DoorKind"))) { keyMessage(player, "wrong_kind"); return; }
        ServerLevel other = level.getServer().getLevel(otherKey);
        if (other == null) { keyMessage(player, "gone"); return; }
        other.getChunkAt(otherPos);
        if (!(other.getBlockEntity(otherPos) instanceof PortalCoreBlockEntity otherCore) || !other.getBlockState(otherPos).is(kind.core())) {
            key.remove(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
            keyMessage(player, "gone");
            return;
        }
        if (otherCore.active()) { keyMessage(player, "already_linked"); return; }
        Frame here = findFrame(level, corePos, kind), there = findFrame(other, otherPos, kind);
        if (here == null || there == null || here.generated() || there.generated()) { keyMessage(player, "incomplete"); return; }
        if (!(level.getBlockEntity(corePos) instanceof PortalCoreBlockEntity core)) return;
        core.linkTo(otherCore, other.dimension().location());
        otherCore.linkTo(core, level.dimension().location());
        fillInterior(level, here);
        fillInterior(other, there);
        key.remove(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        keyMessage(player, "linked");
        com.dorohedoro.hole.progress.HoleAdvancements.award(player, com.dorohedoro.hole.progress.HoleAdvancements.DOORS_LINKED);
    }

    private static void keyMessage(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.dorohedoro.door_key." + key), true);
    }

    /** Yaw that faces from a door's core out through the landing cell, so a player steps out looking away from it. */
    static float facingAway(BlockPos core, BlockPos landing) {
        int dx = Integer.signum(landing.getX() - core.getX()), dz = Integer.signum(landing.getZ() - core.getZ());
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    /** Forgets a dead link and opens the door again, building a new far end near the old one. */
    private static void reopen(ServerLevel source, BlockPos corePos, PortalKind kind, PortalCoreBlockEntity core, ServerPlayer player) {
        // Retire whatever is left of the old far end (a generated frame is removed), then open again.
        closeLinkedDoors(source, corePos, core);
        notify(player, "The far side of this door was gone. It reaches for a new one.");
        activate(source, corePos, kind, player);
    }

    /** When a core is broken, retire the paired door and remove its active smoke panels. */
    public static void closeLinkedDoors(ServerLevel source, BlockPos pos, PortalCoreBlockEntity core) {
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            clearSurface(source, pos, axis);
        }
        if (core.active() && core.destination() != null && core.destinationCore() != null) {
            ServerLevel target = source.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, core.destination()));
            if (target != null) {
                target.getChunkAt(core.destinationCore());
                if (target.getBlockEntity(core.destinationCore()) instanceof PortalCoreBlockEntity other
                        && core.id().equals(other.linkedId()) && other.id().equals(core.linkedId())) {
                    other.deactivate();
                    for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
                        clearSurface(target, core.destinationCore(), axis);
                    }
                    if (target.getBlockState(core.destinationCore()).is(ModBlocks.GENERATED_ARTIFICIAL_CORE.get())
                            || target.getBlockState(core.destinationCore()).is(ModBlocks.GENERATED_INFERNAL_CORE.get())) {
                        clearGeneratedReturnFrame(target, core.destinationCore());
                    }
                }
            }
        }
        core.deactivate();
    }

    private static void clearGeneratedReturnFrame(ServerLevel world, BlockPos core) {
        for (PortalKind kind : PortalKind.values()) for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            Frame frame = new Frame(core, axis, kind, true);
            // Source-side frame is never removed and generated frames drop no salvageable materials.
            for (int x = 0; x < kind.width; x++) for (int y = 0; y < HEIGHT; y++) {
                if (y != 0 && y != HEIGHT - 1 && x != 0 && x != kind.width - 1) continue;
                BlockPos at = frame.at(x, y);
                BlockState b = world.getBlockState(at);
                if (b.is(kind.generatedCore()) || b.is(kind.generatedFrame())) {
                    world.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }

    private static void clearSurface(ServerLevel world, BlockPos core, Direction.Axis axis) {
        // We only remove generated surface blocks, never the actual frame or ordinary player blocks.
        for (int offset = -3; offset <= 3; offset++) {
            for (int y = 1; y < HEIGHT - 1; y++) {
                BlockPos p = axis == Direction.Axis.X ? core.offset(offset, y, 0) : core.offset(0, y, offset);
                if (world.getBlockState(p).is(ModBlocks.PORTAL_SURFACE.get())) {
                    world.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }

    static void notify(Player player, String message) {
        com.dorohedoro.hole.Dorohedoro.LOGGER.info("Door message for {}: {}", player.getGameProfile().getName(), message);
        player.displayClientMessage(Component.literal(message), true);
    }
}
