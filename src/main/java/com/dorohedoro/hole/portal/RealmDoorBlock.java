package com.dorohedoro.hole.portal;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.world.BlockProtection;
import java.util.Comparator;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/**
 * A door to another world, crafted from the same parts as the old frame gates and placed like any door. Opened and
 * walked through, it works like a Nether portal: you arrive at the same coordinates in the other world (the Sorcerers'
 * World or Hell from the Hole, the Hole from either), at the nearest door of the same kind within
 * {@value #SEARCH} blocks. If there is none, one is made there, on the ground: natural blocks in its way are cleared and
 * a stone floor is laid under it if needed. Doors find each other by position, so either side can be broken and remade.
 */
public final class RealmDoorBlock extends DoorBlock {
    /** How far the far side looks for an existing door, and for good ground, as a Nether portal does. */
    static final int SEARCH = 16;

    public static final BlockSetType REALM = BlockSetType.register(new BlockSetType(Dorohedoro.MOD_ID + ":realm_door"));

    private final PortalKind kind;

    public RealmDoorBlock(PortalKind kind, Properties properties) {
        super(REALM, properties);
        this.kind = kind;
    }

    public PortalKind kind() {
        return kind;
    }

    /** The point of interest each kind's lower halves are registered under, so the far side can find them. */
    public static ResourceKey<PoiType> poi(PortalKind kind) {
        return ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE,
                ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, kind == PortalKind.ARTIFICIAL ? "sorcerers_door" : "hell_door"));
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !state.getValue(OPEN) || !(entity instanceof ServerPlayer player)) return;
        if (player.isPassenger() || player.isVehicle() || player.isSpectator()) return;
        BlockPos lower = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        travel((ServerLevel) level, lower, level.getBlockState(lower), player);
    }

    private void travel(ServerLevel source, BlockPos lower, BlockState state, ServerPlayer player) {
        if (state.getBlock() != this) return;
        // The En Family Door keeps the goons' timetable: shut outside its slots.
        if (kind == PortalKind.ARTIFICIAL && source.dimension().equals(com.dorohedoro.hole.worldgen.RealmBiomes.SORCERERS_WORLD)
                && !EnFamilyDoor.open(source) && EnFamilyDoor.is(source, lower)) {
            player.displayClientMessage(Component.literal(EnFamilyDoor.status(source)).withStyle(net.minecraft.ChatFormatting.GOLD), true);
            return;
        }
        long tick = source.getServer().getTickCount();
        if (PortalService.TRAVEL_COOLDOWNS.getOrDefault(player.getUUID(), 0L) > tick) return;
        PortalService.TRAVEL_COOLDOWNS.put(player.getUUID(), tick + PortalService.COOLDOWN_TICKS);
        ResourceKey<Level> targetKey = kind.target(source);
        // A Hell Door reached from the Sorcerers' World (the Devil Church's) leads back there, not to the Hole.
        boolean hell = source.dimension().equals(com.dorohedoro.hole.worldgen.RealmBiomes.HELL);
        if (kind == PortalKind.DEVIL && hell && HellDoorLinks.get(source).leadsToSorcerers(lower))
            targetKey = com.dorohedoro.hole.worldgen.RealmBiomes.SORCERERS_WORLD;
        ServerLevel dest = targetKey == null ? null : source.getServer().getLevel(targetKey);
        if (dest == null) {
            player.displayClientMessage(Component.translatable("message.dorohedoro.realm_door.nowhere"), true);
            return;
        }
        Direction facing = state.getValue(FACING);
        BlockPos far = findDoor(dest, lower);
        if (far == null) far = makeDoor(dest, lower, state, player);
        if (far == null) {
            player.displayClientMessage(Component.translatable("message.dorohedoro.realm_door.blocked"), true);
            return;
        }
        if (kind == PortalKind.DEVIL && source.dimension().equals(com.dorohedoro.hole.worldgen.RealmBiomes.SORCERERS_WORLD))
            HellDoorLinks.get(dest).markToSorcerers(far);
        // Keep walking the way you came: land on the matching side of the far door.
        Direction farFacing = dest.getBlockState(far).getValue(FACING);
        Direction going = player.getDirection().getAxis() == facing.getAxis() ? player.getDirection() : facing;
        if (going.getAxis() != farFacing.getAxis()) going = farFacing;
        if (!standable(dest, far.relative(going)) && standable(dest, far.relative(going.getOpposite()))) going = going.getOpposite();
        BlockPos landing = far.relative(going);
        Vec3 spawn = new Vec3(landing.getX() + 0.5D, landing.getY(), landing.getZ() + 0.5D);
        player.changeDimension(new DimensionTransition(dest, spawn, Vec3.ZERO, going.toYRot(), player.getXRot(),
                DimensionTransition.PLAY_PORTAL_SOUND));
        com.dorohedoro.hole.progress.HoleAdvancements.award(player, com.dorohedoro.hole.progress.HoleAdvancements.TRAVELED_BY_DOOR);
    }

    /** The nearest door of this kind within {@value #SEARCH} blocks of the same coordinates, by its lower half. */
    @Nullable
    private BlockPos findDoor(ServerLevel dest, BlockPos center) {
        PoiManager poi = dest.getPoiManager();
        poi.ensureLoadedAndValid(dest, center, SEARCH);
        ResourceKey<PoiType> key = poi(kind);
        Optional<BlockPos> found = poi.getInSquare(type -> type.is(key), center, SEARCH, PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos)
                .filter(p -> dest.getBlockState(p).getBlock() == this && dest.getBlockState(p).getValue(HALF) == DoubleBlockHalf.LOWER)
                .min(Comparator.comparingDouble(p -> p.distSqr(center)));
        return found.orElse(null);
    }

    /**
     * Makes the far door: first on good ground as close as possible to the same coordinates, else exactly there at ground
     * level (just above sea level over water), clearing natural blocks and laying a floor. Returns its lower half.
     */
    @Nullable
    private BlockPos makeDoor(ServerLevel dest, BlockPos center, BlockState like, ServerPlayer player) {
        Direction facing = like.getValue(FACING);
        // First look for a clearing three wide, so the door stands free; only then settle for any gap it fits in.
        // In Hell's spires the first open spot is often a one-block gully, and you step out facing a rock wall.
        for (boolean roomy : new boolean[]{true, false}) {
            for (int r = 0; r <= SEARCH; r += 2) {
                for (int dx = -r; dx <= r; dx += 2) for (int dz = -r; dz <= r; dz += 2) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int x = center.getX() + dx, z = center.getZ() + dz;
                    BlockPos at = new BlockPos(x, PortalService.surfaceY(dest, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                    if (ground(dest, at, facing) && (!roomy || roomy(dest, at, facing)) && permitted(dest, at, facing, player))
                        return place(dest, at, like);
                }
            }
        }
        int y = Math.max(PortalService.surfaceY(dest, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center.getX(), center.getZ()),
                dest.getSeaLevel() + 1);
        y = Math.max(dest.getMinBuildHeight() + 2, Math.min(y, dest.getMaxBuildHeight() - 4));
        BlockPos at = new BlockPos(center.getX(), y, center.getZ());
        for (BlockPos p : cells(at, facing)) {
            BlockState s = dest.getBlockState(p);
            if (s.hasBlockEntity() || s.getDestroySpeed(dest, p) < 0) return null;
        }
        if (!permitted(dest, at, facing, player)) return null;
        for (BlockPos p : cells(at, facing)) if (!dest.getBlockState(p).isAir()) dest.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        for (BlockPos p : floor(at, facing)) {
            BlockState s = dest.getBlockState(p);
            if (!s.isFaceSturdy(dest, p, Direction.UP) && !s.hasBlockEntity() && s.getDestroySpeed(dest, p) >= 0) {
                dest.setBlock(p, (kind == PortalKind.ARTIFICIAL ? Blocks.STONE_BRICKS : com.dorohedoro.hole.registry.ModBlocks.HELL_ROCK.get())
                        .defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        return place(dest, at, like);
    }

    /** The door's two cells and the two cells on each side of it that someone walks through. */
    private static java.util.List<BlockPos> cells(BlockPos at, Direction facing) {
        java.util.List<BlockPos> list = new java.util.ArrayList<>();
        for (BlockPos p : new BlockPos[]{at, at.relative(facing), at.relative(facing.getOpposite())}) {
            list.add(p);
            list.add(p.above());
        }
        return list;
    }

    private static java.util.List<BlockPos> floor(BlockPos at, Direction facing) {
        return java.util.List.of(at.below(), at.relative(facing).below(), at.relative(facing.getOpposite()).below());
    }

    /** Good ground: every cell clear of anything but natural cover, and solid floor under the door and both sides. */
    private static boolean ground(ServerLevel level, BlockPos at, Direction facing) {
        if (!level.isInWorldBounds(at) || !level.isInWorldBounds(at.above(2))) return false;
        for (BlockPos p : cells(at, facing)) if (!PortalService.clearable(level, p)) return false;
        for (BlockPos p : floor(at, facing)) if (!level.getBlockState(p).isFaceSturdy(level, p, Direction.UP)) return false;
        return true;
    }

    /** Open ground three wide and five deep through the door, two blocks high, on a sturdy floor: room to step out. */
    private static boolean roomy(ServerLevel level, BlockPos at, Direction facing) {
        Direction side = facing.getClockWise();
        for (int w = -1; w <= 1; w++) for (int k = -2; k <= 2; k++) {
            BlockPos p = at.relative(side, w).relative(facing, k);
            if (!PortalService.clearable(level, p) || !PortalService.clearable(level, p.above())) return false;
            if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) return false;
        }
        return true;
    }

    private static boolean permitted(ServerLevel level, BlockPos at, Direction facing, ServerPlayer player) {
        for (BlockPos p : cells(at, facing)) if (!BlockProtection.mayPlace(player, level, p)) return false;
        return true;
    }

    private BlockPos place(ServerLevel level, BlockPos at, BlockState like) {
        for (BlockPos p : cells(at, like.getValue(FACING))) {
            if (!level.getBlockState(p).isAir() && PortalService.clearable(level, p)) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockState lower = defaultBlockState().setValue(FACING, like.getValue(FACING)).setValue(HINGE, like.getValue(HINGE))
                .setValue(OPEN, false).setValue(HALF, DoubleBlockHalf.LOWER);
        level.setBlock(at, lower, Block.UPDATE_ALL);
        level.setBlock(at.above(), lower.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        return at;
    }

    private static boolean standable(ServerLevel level, BlockPos feet) {
        return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP);
    }

    /** Lower-half states, for the point-of-interest registration. */
    public java.util.Set<BlockState> lowerStates() {
        java.util.Set<BlockState> set = new java.util.HashSet<>();
        for (BlockState s : getStateDefinition().getPossibleStates()) if (s.getValue(HALF) == DoubleBlockHalf.LOWER) set.add(s);
        return set;
    }
}
