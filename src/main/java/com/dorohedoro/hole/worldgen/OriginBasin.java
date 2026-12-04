package com.dorohedoro.hole.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Density function {@code dorohedoro:origin_basin}: {@code value} at the world origin, holding flat out to
 * {@code plateau} blocks and falling to zero at {@code radius}. The Sorcerers' World adds it to its city basin noise so
 * the land around 0,0, where doors from the Hole's spawn arrive one-to-one, is always a city basin and never open sea.
 */
public record OriginBasin(double value, double plateau, double radius) implements DensityFunction.SimpleFunction {
    public static final MapCodec<OriginBasin> DATA_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.DOUBLE.fieldOf("value").forGetter(OriginBasin::value),
            Codec.DOUBLE.fieldOf("plateau").forGetter(OriginBasin::plateau),
            Codec.DOUBLE.fieldOf("radius").forGetter(OriginBasin::radius)
    ).apply(instance, OriginBasin::new));
    public static final KeyDispatchDataCodec<OriginBasin> CODEC = KeyDispatchDataCodec.of(DATA_CODEC);

    @Override
    public double compute(FunctionContext context) {
        double distance = Math.sqrt((double) context.blockX() * context.blockX() + (double) context.blockZ() * context.blockZ());
        double t = Mth.clamp((radius - distance) / Math.max(1.0, radius - plateau), 0.0, 1.0);
        return value * t * t * (3 - 2 * t);
    }

    @Override
    public double minValue() {
        return Math.min(0.0, value);
    }

    @Override
    public double maxValue() {
        return Math.max(0.0, value);
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
