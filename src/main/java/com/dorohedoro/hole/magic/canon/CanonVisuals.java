package com.dorohedoro.hole.magic.canon;

import com.dorohedoro.hole.magic.SmokeSkill;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The material each canon family leaves where its smoke lands, on top of the black smoke and the kin family's shape
 * that {@code SmokeVisuals} draws for every cast. All vanilla particles, or vanilla dust in muted colors close to the
 * original families' own (no bright beams: sorcerer smoke is black [CANON]).
 */
public final class CanonVisuals {
    private CanonVisuals() {}

    static final ParticleOptions CLOCK = new DustParticleOptions(new Vector3f(.58f, .55f, .46f), .8f);
    static final ParticleOptions WOUND = new DustParticleOptions(new Vector3f(.59f, .27f, .25f), .8f);
    static final ParticleOptions ROT = new DustParticleOptions(new Vector3f(.36f, .40f, .22f), .9f);
    static final ParticleOptions CLAMP = new DustParticleOptions(new Vector3f(.30f, .32f, .38f), .9f);
    static final ParticleOptions EMBER = new DustParticleOptions(new Vector3f(.71f, .34f, .16f), .8f);
    static final ParticleOptions CURSE = new DustParticleOptions(new Vector3f(.38f, .21f, .26f), .9f);
    static final ParticleOptions CHITIN = new DustParticleOptions(new Vector3f(.33f, .30f, .18f), .8f);
    static final ParticleOptions FLESH = new DustParticleOptions(new Vector3f(.74f, .52f, .47f), .8f);
    static final ParticleOptions CRUST = new DustParticleOptions(new Vector3f(.72f, .53f, .29f), .9f);
    static final ParticleOptions CLOTH = new DustParticleOptions(new Vector3f(.62f, .18f, .16f), .9f);

    /** Called from {@code SmokeVisuals.animate} for every phase after contact. */
    public static void accent(ServerLevel world, SmokeSkill skill, Vec3 at, int phase, int strength) {
        if (phase != 2 && phase != 5 && phase != 8) return;
        int n = 3 * strength;
        ParticleOptions material = switch (skill.magic()) {
            case BUG -> CHITIN;
            case METAMORPHOSIS, FACE_TRANSFORMATION, TRANSFORMATION -> ParticleTypes.POOF;
            case LIVING_DOLL, MEAT_PIE -> CRUST;
            case STRENGTH, ELONGATION, INSIDE_OUT -> FLESH;
            case POWER_CONTROL, HEAVY_BALL, GRAVITY -> CLAMP;
            case DISSOLVING, ROT -> ROT;
            case REVIVAL -> ParticleTypes.WHITE_SMOKE;
            case REVITALIZATION, SURGERY_TIME, TELEPORTATION, REDUCTION, SPEED, PRECOGNITION, TELEPATHY -> CLOCK;
            case CARPET -> CLOTH;
            case DISPELLING, EXORCISM -> ParticleTypes.ENCHANT;
            case INVISIBILITY, ERASURE, CLONE -> ParticleTypes.LARGE_SMOKE;
            case EXPLOSIVE -> EMBER;
            case TRANQUILIZER -> ParticleTypes.WHITE_ASH;
            case FLIGHT -> ParticleTypes.CLOUD;
            case ENLARGEMENT -> ParticleTypes.HAPPY_VILLAGER;
            case LIQUID -> ParticleTypes.SPLASH;
            case RESTORATION -> ParticleTypes.WAX_OFF;
            case ABSORPTION -> CURSE;
            case SABOTAGE -> ParticleTypes.CRIT;
            case BEAUTY -> ParticleTypes.HEART;
            default -> null;
        };
        if (material == null) return;
        if (material == ParticleTypes.HEART) n = Math.max(1, n / 3);
        world.sendParticles(material, at.x, at.y, at.z, n, .35, .4, .35, .01);
    }

    static void stretch(ServerLevel level, Vec3 from, Vec3 to) { line(level, FLESH, from, to, 14); }

    static void heavy(ServerLevel level, Vec3 at) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.ANVIL.defaultBlockState()), at.x, at.y, at.z, 14, .4, .2, .4, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 4, .3, .1, .3, 0);
    }

    static void afterimage(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 up = new Vec3(0, 1, 0);
        line(level, ParticleTypes.SMOKE, from.add(up), to.add(up), 16);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, from.x, from.y + 1, from.z, 10, .25, .5, .25, .01);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, to.x, to.y + 1, to.z, 6, .25, .5, .25, .01);
    }

    static void melt(ServerLevel level, Vec3 at) {
        level.sendParticles(ROT, at.x, at.y, at.z, 10, .3, .3, .3, 0);
        level.sendParticles(ParticleTypes.FALLING_HONEY, at.x, at.y, at.z, 4, .3, .3, .3, 0);
    }

    static void rot(ServerLevel level, Vec3 at) {
        level.sendParticles(ROT, at.x, at.y, at.z, 12, .35, .4, .35, 0);
        level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, at.x, at.y, at.z, 4, .3, .3, .3, 0);
    }

    static void splash(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, 30, .4, .4, .4, .2);
        level.sendParticles(ParticleTypes.BUBBLE_POP, at.x, at.y, at.z, 10, .3, .3, .3, .02);
    }

    static void erase(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 20, .4, .6, .4, .02);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 20, .3, .5, .3, .05);
    }

    static void restore(ServerLevel level, Vec3 at) { level.sendParticles(ParticleTypes.WAX_OFF, at.x, at.y, at.z, 8, .35, .35, .35, .5); }

    static void drain(ServerLevel level, Vec3 from, Vec3 to) { line(level, CURSE, from, to, 12); }

    static void poof(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 16, .3, .4, .3, .05);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 8, .3, .4, .3, .01);
    }

    static void grow(ServerLevel level, Vec3 at) { level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y, at.z, 6, .4, .4, .4, 0); }

    static void age(ServerLevel level, Vec3 at) { level.sendParticles(CLOCK, at.x, at.y, at.z, 14, .4, .5, .4, 0); }

    static void exorcise(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 10, .3, .5, .3, .02);
        level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y, at.z, 12, .4, .5, .4, .2);
    }

    static void dispel(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y, at.z, 40, .6, .8, .6, .6);
        level.sendParticles(ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, 12, .4, .6, .4, .01);
    }

    private static void line(ServerLevel level, ParticleOptions particle, Vec3 a, Vec3 b, int samples) {
        for (int i = 0; i <= samples; i++) {
            Vec3 at = a.lerp(b, i / (double) samples);
            level.sendParticles(particle, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
    }
}
