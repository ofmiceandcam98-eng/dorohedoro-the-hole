package com.dorohedoro.hole.entity.fight;

/**
 * How someone walks, on top of Minecraft's own leg and arm swing: how far the shoulders turn against the hips
 * ({@code sway}), how much they drop at each stride ({@code bob}), the side-to-side rock ({@code roll}), how far the arms
 * swing ({@code arms}, 1 is vanilla's) and how far forward they lean ({@code lean}, radians; negative stands tall).
 */
public record Gait(float sway, float bob, float roll, float arms, float lean) {
    public static final Gait PLAIN = new Gait(1.0F, 1.0F, 0.0F, 1.0F, 0.0F);
    /** A Devil's walk, two and a half metres of it: slow shoulders, heavy steps, arms that hang. */
    public static final Gait DEVIL = new Gait(1.5F, 1.5F, 0.05F, 0.6F, 0.08F);
    /** En: unhurried, upright, the boss. */
    public static final Gait BOSS = new Gait(0.7F, 0.5F, 0.0F, 0.5F, -0.04F);
    /** Shin: loose and long, a slouch. */
    public static final Gait LOOSE = new Gait(1.1F, 0.9F, 0.0F, 0.8F, 0.06F);
    /** Noi: a big, confident stride. */
    public static final Gait STRIDE = new Gait(1.3F, 1.1F, 0.0F, 1.15F, 0.0F);
    /** Ebisu: a bounce in every step. */
    public static final Gait SKIP = new Gait(0.8F, 2.2F, 0.0F, 1.25F, 0.0F);
    /** Fujita: hunched and quick, under the backpack. */
    public static final Gait HUNCHED = new Gait(0.8F, 1.0F, 0.0F, 0.75F, 0.16F);
    /** Turkey: a waddle. */
    public static final Gait WADDLE = new Gait(0.6F, 0.8F, 0.09F, 0.6F, 0.05F);
    /** A Militia member in the suit: heavy, a little stiff. */
    public static final Gait SUIT = new Gait(1.2F, 1.2F, 0.03F, 0.85F, 0.05F);
}
