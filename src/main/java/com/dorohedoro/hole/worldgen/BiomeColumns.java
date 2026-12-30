package com.dorohedoro.hole.worldgen;

import net.minecraft.world.level.biome.Climate;

/**
 * Remembers, per worldgen thread, one answer for each of the 16 biome columns (4x4 quarts) of a chunk. Vanilla fills a
 * chunk's biomes one quart at a time, bottom to top, so a biome source whose answer above some height depends only on
 * the column is asked the same question dozens of times per column. With this it computes it once per column per
 * chunk. The answer is the one the computation gives, so generation does not change (Phase 8,
 * docs/PERFORMANCE_PHASE8.md).
 *
 * <p>One instance belongs to one biome source and one computation. Each thread has its own 16 slots, so nothing is
 * shared; the sampler is part of the key, compared by identity. Vanilla fills biomes with a sampler made for that one
 * chunk, so a thread's slots hold at most its last chunk's sampler, which the next chunk replaces.
 */
final class BiomeColumns<V> {
    @FunctionalInterface
    interface Compute<V> {
        V at(int quartX, int quartZ, Climate.Sampler sampler);
    }

    private static final class Slots {
        final Climate.Sampler[] sampler = new Climate.Sampler[16];
        final int[] x = new int[16];
        final int[] z = new int[16];
        final Object[] value = new Object[16];
    }

    private final ThreadLocal<Slots> slots = ThreadLocal.withInitial(Slots::new);
    private final Compute<V> compute;

    BiomeColumns(Compute<V> compute) {
        this.compute = compute;
    }

    @SuppressWarnings("unchecked")
    V get(int quartX, int quartZ, Climate.Sampler sampler) {
        if (GenMemo.off) return compute.at(quartX, quartZ, sampler);
        Slots s = slots.get();
        int i = (quartX & 3) | ((quartZ & 3) << 2);
        if (s.sampler[i] == sampler && s.x[i] == quartX && s.z[i] == quartZ) return (V) s.value[i];
        V value = compute.at(quartX, quartZ, sampler);
        s.sampler[i] = sampler;
        s.x[i] = quartX;
        s.z[i] = quartZ;
        s.value[i] = value;
        return value;
    }
}
