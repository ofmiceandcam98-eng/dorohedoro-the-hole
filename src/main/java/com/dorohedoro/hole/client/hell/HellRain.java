package com.dorohedoro.hole.client.hell;

import com.dorohedoro.hole.worldgen.RealmBiomes;
import com.dorohedoro.hole.worldgen.hell.HellParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The rain of the dead [CANON]: tiny dead sorcerers falling without end on Hell's open ground, at a slant, out of the
 * haze. Client-side only. Spawned above the player wherever the sky is open; densest on the Soul Flats, lighter in the
 * Wastes and among the Horns, none in the caverns.
 */
public final class HellRain {
    private HellRain() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(HellRain::providers);
        NeoForge.EVENT_BUS.addListener(HellRain::tick);
    }

    private static void providers(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(HellParticles.FALLING_DEAD.get(), Provider::new);
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || !level.dimension().equals(RealmBiomes.HELL)) return;
        var biome = level.getBiome(mc.player.blockPosition());
        int count = biome.is(RealmBiomes.HELL_SOUL_FLATS) ? 32 : biome.is(RealmBiomes.HELL_WASTES) ? 24
                : biome.is(RealmBiomes.HELL_HORNS) ? 18 : 0;
        RandomSource r = level.random;
        for (int i = 0; i < count; i++) {
            double x = mc.player.getX() + (r.nextDouble() - 0.5) * 72;
            double z = mc.player.getZ() + (r.nextDouble() - 0.5) * 72;
            double y = mc.player.getY() + 14 + r.nextDouble() * 22;
            if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)) > y) continue;
            level.addParticle(HellParticles.FALLING_DEAD.get(), x, y, z, 0.11, -0.5, 0.05);
        }
    }

    /** A little figure, tumbling down at a constant slant until it hits the ground. */
    private static final class FallingDead extends TextureSheetParticle {
        private FallingDead(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
            super(level, x, y, z);
            pickSprite(sprites);
            xd = dx * (0.8 + random.nextDouble() * 0.4);
            yd = dy * (0.8 + random.nextDouble() * 0.4);
            zd = dz * (0.8 + random.nextDouble() * 0.4);
            gravity = 0.0F;
            friction = 1.0F;
            quadSize = 0.12F + random.nextFloat() * 0.08F;
            lifetime = 160;
            hasPhysics = true;
            roll = random.nextFloat() * (float) Math.PI * 2;
        }

        @Override
        public void tick() {
            oRoll = roll;
            roll += 0.12F;
            super.tick();
            if (onGround) remove();
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }
    }

    private record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new FallingDead(level, x, y, z, dx, dy, dz, sprites);
        }
    }
}
