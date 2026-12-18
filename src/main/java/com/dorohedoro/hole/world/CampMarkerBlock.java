package com.dorohedoro.hole.world;

import com.dorohedoro.hole.entity.CrossEyesEntity;
import com.dorohedoro.hole.registry.ModBlockEntities;
import com.dorohedoro.hole.registry.ModEntities;
import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Hidden under every Cross-Eye camp and militia post the city generates. The city writes blocks only, so the occupants
 * arrive the first time a player comes within 32 blocks: three or four members appear in the yard, tied to it, and the
 * marker turns back into the floor block it hides under. It has no item and is never seen.
 *
 * {@link #MILITIA} false (the default, and every marker from before it existed): a Cross-Eye gang. True: a militia
 * garrison, led by a captain, ranks otherwise as the world's militia stage allows.
 */
public final class CampMarkerBlock extends BaseEntityBlock {
    public static final MapCodec<CampMarkerBlock> CODEC = simpleCodec(CampMarkerBlock::new);
    private static final int WAKE_RADIUS = 32;

    public static final net.minecraft.world.level.block.state.properties.BooleanProperty MILITIA =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("militia");
    /** A headquarters (militia or Cross-Eyes): six to eight occupants instead of three or four. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty HQ =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("hq");

    public CampMarkerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MILITIA, false).setValue(HQ, false));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MILITIA, HQ);
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Nullable @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Nullable @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.CAMP_MARKER.get(), CampMarkerBlock::tick);
    }

    private static void tick(Level level, BlockPos pos, BlockState state, Entity marker) {
        if (!(level instanceof ServerLevel server) || server.getGameTime() % 40 != (pos.asLong() & 31)) return;
        Player near = server.getNearestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, WAKE_RADIUS,
                p -> !p.isSpectator());
        if (near == null) return;
        // The marker sits one block under the camp floor; the gang stands on that floor.
        BlockPos center = pos.above(2);
        // Militia headquarters hold 6 to 8; Cross-Eye camps 3 or 4.
        boolean militia = state.getValue(MILITIA);
        boolean big = militia || state.getValue(HQ);
        int count = big ? 6 + server.getRandom().nextInt(3) : 3 + server.getRandom().nextInt(2);
        int spawned = 0;
        for (int i = 0; i < (big ? 40 : 12) && spawned < count; i++) {
            int spread = big ? 6 : 4;
            BlockPos at = center.offset(server.getRandom().nextInt(spread * 2 + 1) - spread, 0, server.getRandom().nextInt(spread * 2 + 1) - spread);
            // Stand on a solid floor with two clear blocks above, never inside a wall or the fire.
            BlockPos feet = findFeet(server, at);
            if (feet == null) continue;
            float yaw = server.getRandom().nextFloat() * 360F;
            if (state.getValue(MILITIA)) {
                com.dorohedoro.hole.entity.MilitiaMemberEntity member = ModEntities.MILITIA.get().create(server);
                if (member == null) continue;
                member.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, yaw, 0);
                member.finalizeSpawn(server, server.getCurrentDifficultyAt(feet), MobSpawnType.STRUCTURE, null);
                member.setRank(spawned == 0 ? com.dorohedoro.hole.entity.MilitiaMemberEntity.Rank.CAPTAIN
                        : com.dorohedoro.hole.militia.MilitiaSpawner.garrisonRank(server.getServer(), server.getRandom()));
                member.setHome(center);
                server.addFreshEntityWithPassengers(member);
            } else {
                CrossEyesEntity member = ModEntities.CROSS_EYES.get().create(server);
                if (member == null) continue;
                member.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, yaw, 0);
                member.finalizeSpawn(server, server.getCurrentDifficultyAt(feet), MobSpawnType.STRUCTURE, null);
                member.setCampHome(center);
                server.addFreshEntityWithPassengers(member);
            }
            spawned++;
        }
        server.setBlock(pos, marker.floor, Block.UPDATE_ALL);
    }

    @Nullable
    private static BlockPos findFeet(ServerLevel level, BlockPos near) {
        for (int dy = 2; dy >= -2; dy--) {
            BlockPos feet = near.above(dy);
            if (level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)
                    && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                    && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                    && level.getFluidState(feet).isEmpty()) {
                return feet;
            }
        }
        return null;
    }

    /** Remembers the floor block it replaced, so the camp floor is whole again once the gang is out. */
    public static final class Entity extends BlockEntity {
        private BlockState floor = Blocks.DIRT.defaultBlockState();

        public Entity(BlockPos pos, BlockState state) {
            super(ModBlockEntities.CAMP_MARKER.get(), pos, state);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            if (tag.contains("Floor")) {
                floor = net.minecraft.nbt.NbtUtils.readBlockState(registries.lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK), tag.getCompound("Floor"));
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.put("Floor", net.minecraft.nbt.NbtUtils.writeBlockState(floor));
        }
    }
}
