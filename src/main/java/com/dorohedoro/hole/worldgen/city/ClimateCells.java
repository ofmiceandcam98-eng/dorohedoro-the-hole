package com.dorohedoro.hole.worldgen.city;

import com.dorohedoro.hole.worldgen.GenMemo;
import net.minecraft.world.level.biome.Climate;

/**
 * Remembers answers that depend only on the world's climate sampler and a coarse cell: a 128-block district cell or a
 * 512-block province cell. Each answer takes two to four vanilla noise samples, and the city plan asks for the same
 * few cells again for every block column it paints, so remembering them removes most of that sampling. A remembered
 * answer is the one the computation gives, so generation does not change (Phase 8, docs/PERFORMANCE_PHASE8.md).
 *
 * <p>Only the world's own sampler, the one its {@link CityPlan} is built from, is remembered. Vanilla also hands biome
 * sources a sampler made for one chunk, whose caches belong to that chunk's noise state; keeping those would keep
 * every chunk's noise state alive, so any sampler but the shared one is computed directly, as before.
 *
 * <p>The table has a fixed size and holds immutable entries: no locks, no boxing, bounded memory. A slot holds one
 * cell; a cell that hashes to a taken slot replaces it, so a collision only costs a recomputation. Worldgen workers
 * share the table: two may compute the same missing cell at once, and they get the same answer. An entry's final
 * fields make it safe to read from another thread without synchronization. The sampler is part of the key, compared
 * by identity, so a world never reads another world's answers.
 */
final class ClimateCells<V> {
    @FunctionalInterface
    interface Compute<V> {
        V at(Climate.Sampler climate, int cellX, int cellZ);
    }

    private record Entry<V>(Climate.Sampler climate, int cellX, int cellZ, V value) {}

    /** The sampler of the world being generated. Entries left from an earlier world are never matched again. */
    private static volatile Climate.Sampler shared;

    private final Entry<V>[] table;
    private final int mask;
    private final Compute<V> compute;

    @SuppressWarnings("unchecked")
    ClimateCells(int bits, Compute<V> compute) {
        this.table = (Entry<V>[]) new Entry[1 << bits];
        this.mask = (1 << bits) - 1;
        this.compute = compute;
    }

    /** Marks a world's own sampler as the one whose answers are kept. */
    static void share(Climate.Sampler climate) {
        shared = climate;
    }

    V get(Climate.Sampler climate, int cellX, int cellZ) {
        if (climate != shared || GenMemo.off) return compute.at(climate, cellX, cellZ);
        int slot = slot(cellX, cellZ);
        Entry<V> entry = table[slot];
        if (entry != null && entry.climate == climate && entry.cellX == cellX && entry.cellZ == cellZ) {
            return entry.value;
        }
        V value = compute.at(climate, cellX, cellZ);
        table[slot] = new Entry<>(climate, cellX, cellZ, value);
        return value;
    }

    private int slot(int cellX, int cellZ) {
        int h = cellX * 0x9E3779B1 + cellZ * 0x85EBCA77;
        h ^= h >>> 16;
        return h & mask;
    }
}
