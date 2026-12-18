package com.dorohedoro.hole.worldgen.hell;

import com.dorohedoro.hole.registry.ModBlocks;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Hell's pitted ground: a bowl crater with a raised rim [CANON: lumpy, cratered ground under the rain of the dead].
 * Its floor is mostly Hell Rock with gravel and loose earth, strewn with the remains of the dead who landed there: bone blocks lying askew.
 * One crater in three grows En's mushrooms on those remains [CANON: as a child left in Hell, En survived by turning
 * dead sorcerers into mushrooms and eating them]: brown and red mushrooms and the odd mushroom stem.
 * Radius 4 to 9, depth 2 to 4. Only on solid ground; it never leaves floating rim blocks.
 */
public final class HellCraterFeature extends Feature<NoneFeatureConfiguration> {
    public HellCraterFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (!level.getBlockState(origin.below()).isSolid() || LandmarkGuard.nearLandmark(level, origin)) return false;
        int radius = 4 + random.nextInt(6);
        int depth = 2 + random.nextInt(3);
        boolean mushrooms = random.nextInt(3) == 0;
        BlockState rock = ModBlocks.HELL_ROCK.get().defaultBlockState();

        for (int dx = -radius - 1; dx <= radius + 1; dx++) for (int dz = -radius - 1; dz <= radius + 1; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz) / radius;
            BlockPos column = origin.offset(dx, 0, dz);
            if (d <= 1.0) {
                // The bowl: deepest in the middle, carved down from the surface.
                int dig = (int) Math.round(depth * (1.0 - d * d));
                for (int y = 0; y <= 3; y++) level.setBlock(column.above(y), Blocks.AIR.defaultBlockState(), 2);
                for (int y = 0; y < dig; y++) level.setBlock(column.below(y), Blocks.AIR.defaultBlockState(), 2);
                BlockPos floor = column.below(dig);
                int f = random.nextInt(10);
                level.setBlock(floor, f < 5 ? rock : f < 8 ? Blocks.GRAVEL.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState(), 2);
                level.setBlock(floor.below(), rock, 2);
                BlockPos on = floor.above();
                int roll = random.nextInt(100);
                if (roll < 3) {
                    // Remains of the dead, lying where they fell.
                    Direction.Axis axis = random.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z;
                    level.setBlock(on, Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), 2);
                    if (mushrooms && random.nextBoolean()) level.setBlock(on.above(), mushroom(random), 2);
                } else if (mushrooms && roll < 18) {
                    level.setBlock(on, mushroom(random), 2);
                } else if (mushrooms && roll < 20) {
                    level.setBlock(on, Blocks.MUSHROOM_STEM.defaultBlockState(), 2);
                    level.setBlock(on.above(), random.nextBoolean() ? Blocks.RED_MUSHROOM_BLOCK.defaultBlockState()
                            : Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState(), 2);
                }
            } else if (d <= 1.0 + 1.5 / radius && random.nextInt(4) != 0) {
                // The rim: thrown-up rock, one block proud, only where it rests on ground.
                if (level.getBlockState(column).isSolid() && level.isEmptyBlock(column.above())) level.setBlock(column.above(), rock, 2);
            }
        }
        return true;
    }

    private static BlockState mushroom(RandomSource random) {
        return random.nextInt(3) == 0 ? Blocks.RED_MUSHROOM.defaultBlockState() : Blocks.BROWN_MUSHROOM.defaultBlockState();
    }
}
