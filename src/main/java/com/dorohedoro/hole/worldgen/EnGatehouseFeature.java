package com.dorohedoro.hole.worldgen;

import com.dorohedoro.hole.door.DimensionalDoorBlock;
import com.dorohedoro.hole.registry.ModDoors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A small En Family gatehouse in the Sorcerers' World: a dark-wood pavilion under a mushroom-cap roof, open at the
 * front, with an En Family Door set in its back wall. The door links to the Hole the first time someone uses it.
 *
 * <p>About one chunk in 40 tries to place one on flat dry land. One is always placed in chunk (0, 2), near the origin,
 * so a gatehouse is always within reach of where one-to-one doors from the Hole's spawn arrive. Original design.
 */
public class EnGatehouseFeature extends Feature<NoneFeatureConfiguration> {
    /** Chunk that always gets a gatehouse. */
    public static final int GUARANTEED_CHUNK_X = 0;
    public static final int GUARANTEED_CHUNK_Z = 2;
    private static final int RARITY = 40;

    public EnGatehouseFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int chunkX = context.origin().getX() >> 4, chunkZ = context.origin().getZ() >> 4;
        boolean guaranteed = chunkX == GUARANTEED_CHUNK_X && chunkZ == GUARANTEED_CHUNK_Z;
        if (!guaranteed && random.nextInt(RARITY) != 0) {
            return false;
        }
        int x = (chunkX << 4) + 5 + (guaranteed ? 3 : random.nextInt(6));
        int z = (chunkZ << 4) + 5 + (guaranteed ? 3 : random.nextInt(6));
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE;
        for (int dx = -3; dx <= 3; dx += 3) {
            for (int dz = -4; dz <= 3; dz += 7) {
                int h = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x + dx, z + dz);
                lowest = Math.min(lowest, h);
                highest = Math.max(highest, h);
            }
        }
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        boolean wet = !level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty();
        if (!guaranteed && (highest - lowest > 3 || wet || y < level.getSeaLevel())) {
            return false;
        }
        build(level, new BlockPos(x, Math.max(y, level.getSeaLevel() + 1), z));
        return true;
    }

    /** {@code base} is the floor-level cell in the middle of the pavilion. The door is in the back (north) wall. */
    private static void build(WorldGenLevel level, BlockPos base) {
        BlockState foundation = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState floor = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState wall = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState stem = Blocks.MUSHROOM_STEM.defaultBlockState();
        BlockState cap = Blocks.RED_MUSHROOM_BLOCK.defaultBlockState().setValue(HugeMushroomBlock.DOWN, false);
        // Foundation down to solid ground, floor, and clear air inside and behind.
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -5; dz <= 3; dz++) {
                for (int dy = -1; dy >= -8; dy--) {
                    BlockPos p = base.offset(dx, dy, dz);
                    if (dy < -1 && level.getBlockState(p).isSolid()) {
                        break;
                    }
                    level.setBlock(p, dy == -1 ? (dz >= -3 ? floor : foundation) : foundation, 2);
                }
                for (int dy = 0; dy <= 6; dy++) {
                    level.setBlock(base.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        // Mushroom-stem corner posts, dark wood walls on three sides, open front.
        for (int dy = 0; dy <= 3; dy++) {
            for (int dx : new int[]{-3, 3}) {
                for (int dz : new int[]{-3, 3}) {
                    level.setBlock(base.offset(dx, dy, dz), stem, 2);
                }
                for (int dz = -2; dz <= 2; dz++) {
                    level.setBlock(base.offset(dx, dy, dz), dy == 1 && Math.abs(dz) == 1 ? Blocks.AIR.defaultBlockState() : wall, 2);
                }
            }
            for (int dx = -2; dx <= 2; dx++) {
                level.setBlock(base.offset(dx, dy, -3), wall, 2);
            }
        }
        // Mushroom-cap roof with a raised middle.
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                level.setBlock(base.offset(dx, 4, dz), cap, 2);
                if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) {
                    level.setBlock(base.offset(dx, 5, dz), cap, 2);
                }
            }
        }
        level.setBlock(base.offset(0, 3, 0), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true), 2);
        level.setBlock(base.offset(-2, 0, 2), Blocks.POTTED_RED_MUSHROOM.defaultBlockState(), 2);
        level.setBlock(base.offset(2, 0, 2), Blocks.POTTED_BROWN_MUSHROOM.defaultBlockState(), 2);
        // The door, in the back wall, facing out of the pavilion (a traveller walks north through it).
        BlockState door = ModDoors.EN_FAMILY_DOOR.get().defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT)
                .setValue(DimensionalDoorBlock.EXIT, true);
        BlockPos lower = base.offset(0, 0, -3);
        level.setBlock(lower, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 2);
        level.setBlock(lower.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
        // Only the lower half has a block entity. Worldgen marks every half of an entity block for one, so unmark it.
        level.getChunk(lower.above()).removeBlockEntity(lower.above());
    }
}
