package com.dorohedoro.hole.worldgen.hell;

import com.dorohedoro.hole.Dorohedoro;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Hell's particles. */
public final class HellParticles {
    private HellParticles() {}

    private static final DeferredRegister<ParticleType<?>> TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, Dorohedoro.MOD_ID);

    /** One of the dead sorcerers who rain down on Hell without end [CANON]. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FALLING_DEAD =
            TYPES.register("falling_dead", () -> new SimpleParticleType(false));

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }
}
