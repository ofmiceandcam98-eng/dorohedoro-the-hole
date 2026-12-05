package com.dorohedoro.hole.worldgen;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;

/**
 * The Sorcerers' World for new worlds: vanilla overworld terrain and biomes, by the owner's direction (2026-11-26). It
 * delegates everything to the wrapped vanilla source; the wrapper type exists only so that Sorcerers' World features
 * (settlements) can tell this dimension apart from any vanilla overworld and never generate anywhere else.
 */
public final class SorcererVanillaBiomeSource extends BiomeSource {
    public static final MapCodec<SorcererVanillaBiomeSource> CODEC =
            BiomeSource.CODEC.fieldOf("delegate").xmap(SorcererVanillaBiomeSource::new, s -> s.delegate);

    private final BiomeSource delegate;

    private SorcererVanillaBiomeSource(BiomeSource delegate) {
        this.delegate = delegate;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return delegate.possibleBiomes().stream();
    }

    /**
     * The vanilla biome, never null. Some mods hook vanilla's multi-noise lookup and can answer null for a dimension they
     * did not set up: Alex's Caves 2.0.4 swaps in a cave biome from a table it only fills for the real Overworld, so here
     * it returned null, and the first chunk the Sorcerers' World door generated crashed the server (structure ring
     * placement asks every biome for a tag). On null, ask the vanilla parameter list directly, which no such hook
     * touches.
     */
    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        Holder<Biome> biome = delegate.getNoiseBiome(x, y, z, sampler);
        if (biome != null) return biome;
        if (delegate instanceof MultiNoiseBiomeSource multiNoise) biome = multiNoise.getNoiseBiome(sampler.sample(x, y, z));
        return biome != null ? biome : delegate.possibleBiomes().iterator().next();
    }

    @Override
    public void addDebugInfo(List<String> info, BlockPos pos, Climate.Sampler sampler) {
        delegate.addDebugInfo(info, pos, sampler);
    }
}
