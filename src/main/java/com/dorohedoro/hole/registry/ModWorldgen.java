package com.dorohedoro.hole.registry;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.worldgen.HellBiomeSource;
import com.dorohedoro.hole.worldgen.HoleBiomeSource;
import com.dorohedoro.hole.worldgen.OriginBasin;
import com.dorohedoro.hole.worldgen.SorcererBiomeSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import com.dorohedoro.hole.worldgen.HoleChunkGenerator;
import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the generator and biome source codecs that world presets refer to. */
public final class ModWorldgen {
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, Dorohedoro.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, Dorohedoro.MOD_ID);

    public static final Supplier<MapCodec<HoleChunkGenerator>> HOLE_GENERATOR =
            CHUNK_GENERATORS.register("hole", () -> HoleChunkGenerator.CODEC);
    public static final Supplier<MapCodec<HoleBiomeSource>> HOLE_BIOME_SOURCE =
            BIOME_SOURCES.register("hole_districts", () -> HoleBiomeSource.CODEC);

    public static final Supplier<MapCodec<SorcererBiomeSource>> SORCERER_BIOME_SOURCE =
            BIOME_SOURCES.register("sorcerer_lands", () -> SorcererBiomeSource.CODEC);
    public static final Supplier<MapCodec<HellBiomeSource>> HELL_BIOME_SOURCE =
            BIOME_SOURCES.register("hell_realms", () -> HellBiomeSource.CODEC);

    private static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY_FUNCTIONS =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, Dorohedoro.MOD_ID);
    public static final Supplier<MapCodec<OriginBasin>> ORIGIN_BASIN =
            DENSITY_FUNCTIONS.register("origin_basin", () -> OriginBasin.DATA_CODEC);

    private ModWorldgen() {}

    private static final DeferredRegister<net.minecraft.world.level.levelgen.feature.Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, Dorohedoro.MOD_ID);
    public static final Supplier<com.dorohedoro.hole.worldgen.EnGatehouseFeature> EN_GATEHOUSE =
            FEATURES.register("en_gatehouse", com.dorohedoro.hole.worldgen.EnGatehouseFeature::new);

    public static void register(IEventBus modBus) {
        FEATURES.register(modBus);
        CHUNK_GENERATORS.register(modBus);
        BIOME_SOURCES.register(modBus);
        DENSITY_FUNCTIONS.register(modBus);
    }
}
