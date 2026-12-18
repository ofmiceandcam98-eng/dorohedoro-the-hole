package com.dorohedoro.hole.registry;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.worldgen.HoleBiomeSource;
import com.dorohedoro.hole.worldgen.HoleChunkGenerator;
import com.dorohedoro.hole.worldgen.SorcererBiomeSource;
import com.dorohedoro.hole.worldgen.HellBiomeSource;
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

    /** Both new realms use vanilla's noise chunk generator with independent terrain settings. */
    public static final Supplier<MapCodec<SorcererBiomeSource>> SORCERER_LANDS =
            BIOME_SOURCES.register("sorcerer_lands", () -> SorcererBiomeSource.CODEC);
    /** New Sorcerers' World: vanilla overworld biomes behind a marker type (see SorcererVanillaBiomeSource). */
    public static final Supplier<MapCodec<com.dorohedoro.hole.worldgen.SorcererVanillaBiomeSource>> SORCERER_VANILLA =
            BIOME_SOURCES.register("sorcerer_vanilla", () -> com.dorohedoro.hole.worldgen.SorcererVanillaBiomeSource.CODEC);
    public static final Supplier<MapCodec<HellBiomeSource>> HELL_REALMS =
            BIOME_SOURCES.register("hell_realms", () -> HellBiomeSource.CODEC);

    private static final DeferredRegister<net.minecraft.world.level.levelgen.feature.Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, Dorohedoro.MOD_ID);
    /** Hell's horn-like mountains. */
    public static final Supplier<com.dorohedoro.hole.worldgen.hell.HornSpireFeature> HORN_SPIRE = FEATURES.register("horn_spire",
            () -> new com.dorohedoro.hole.worldgen.hell.HornSpireFeature(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));

    /** Hell's craters, strewn with the dead and sometimes En's mushrooms. */
    public static final Supplier<com.dorohedoro.hole.worldgen.hell.HellCraterFeature> HELL_CRATER = FEATURES.register("hell_crater",
            () -> new com.dorohedoro.hole.worldgen.hell.HellCraterFeature(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));

    private ModWorldgen() {}

    public static void register(IEventBus modBus) {
        CHUNK_GENERATORS.register(modBus);
        BIOME_SOURCES.register(modBus);
        FEATURES.register(modBus);
        // Sorcerers' World cities, towns and hamlets.
        com.dorohedoro.hole.worldgen.sorcerer.SorcererStructures.register(modBus);
    }
}
