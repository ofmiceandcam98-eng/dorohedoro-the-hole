package com.dorohedoro.hole.worldgen.hell;

import com.dorohedoro.hole.registry.ModBlocks;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Hell's signature landmark: the horn-like mountains of the manga [CANON], drawn as tall, tapering, leaning cones of
 * Hell Rock ringed every few blocks by a protruding band of blackstone, so each reads as a drill or a ridged horn.
 * <ul>
 *   <li>18 to 62 blocks tall; the base radius grows with height (4 to 7).</li>
 *   <li>It leans one way, more towards the tip, with a slight spiral wobble, like the illustrations.</li>
 *   <li>The foot is sunk into the ground so it never floats; it only stands on solid ground.</li>
 * </ul>
 * Reach stays within 16 blocks of the origin, inside the neighbouring chunks a feature may write to.
 */
public final class HornSpireFeature extends Feature<NoneFeatureConfiguration> {
    public HornSpireFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (!level.getBlockState(origin.below()).isSolid() || LandmarkGuard.nearLandmark(level, origin)) return false;
        BlockState rock = ModBlocks.HELL_ROCK.get().defaultBlockState();
        BlockState band = Blocks.BLACKSTONE.defaultBlockState();
        BlockState bandEdge = Blocks.POLISHED_BLACKSTONE.defaultBlockState();

        int height = 18 + random.nextInt(45);
        float base = Math.min(7.0F, 2.5F + height / 14.0F);
        double angle = random.nextDouble() * Math.PI * 2;
        double leanMax = Math.min(8.0, height * 0.14);
        int phase = random.nextInt(5);
        int bandEvery = 5 + random.nextInt(2);

        // The foot: a sunk plinth so the spire meets uneven ground cleanly.
        for (int dy = -5; dy < 0; dy++) disc(level, origin.offset(0, dy, 0), 0, 0, base + 0.6F, rock, true);

        for (int y = 0; y <= height; y++) {
            float t = (float) y / height;
            float radius = base * (float) Math.pow(1.0F - t, 1.1F) + 0.3F;
            double lean = leanMax * t * t;
            double wobble = Math.sin(y * 0.35 + phase) * 0.7 * (1.0 - t);
            double cx = Math.cos(angle) * lean + Math.cos(angle + Math.PI / 2) * wobble;
            double cz = Math.sin(angle) * lean + Math.sin(angle + Math.PI / 2) * wobble;
            boolean ring = (y + phase) % bandEvery == 0 && t < 0.92F;
            BlockPos layer = origin.above(y);
            if (ring) {
                // The ridge: a band of blackstone standing proud of the rock, its rim polished.
                disc(level, layer, cx, cz, radius + 0.55F, bandEdge, false);
                disc(level, layer, cx, cz, radius, band, false);
            } else {
                disc(level, layer, cx, cz, radius, rock, false);
            }
        }
        return true;
    }

    /** A filled disc at one layer. {@code ground} only fills air and loose blocks (the sunk foot). */
    private static void disc(WorldGenLevel level, BlockPos center, double ox, double oz, float radius, BlockState state, boolean ground) {
        int x0 = Mth.floor(ox - radius), x1 = Mth.ceil(ox + radius), z0 = Mth.floor(oz - radius), z1 = Mth.ceil(oz + radius);
        for (int dx = x0; dx <= x1; dx++) for (int dz = z0; dz <= z1; dz++) {
            double ddx = dx - ox, ddz = dz - oz;
            if (ddx * ddx + ddz * ddz > radius * radius) continue;
            BlockPos p = center.offset(dx, 0, dz);
            if (ground && level.getBlockState(p).isSolid()) continue;
            level.setBlock(p, state, 2);
        }
    }
}
