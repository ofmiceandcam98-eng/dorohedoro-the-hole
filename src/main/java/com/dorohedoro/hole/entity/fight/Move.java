package com.dorohedoro.hole.entity.fight;

/**
 * One move of a fight: a blow, a cast, a flick. Each has a wind-up, the instant it lands ({@link #impact}, in ticks from
 * the start) and a recovery, so a blow is seen coming and lands when the arm arrives, as in a player's fight. The
 * client poses the body from the move and how far into it the fighter is ({@code client/entity/FightPoses}); the server
 * applies the blow or the magic on the impact tick.
 */
public enum Move {
    NONE(1, 0, 0F, 0F, Kind.NONE),
    // Fists.
    JAB(8, 3, 0.8F, 0.2F, Kind.STRIKE),
    CROSS(10, 4, 1.0F, 0.4F, Kind.STRIKE),
    HOOK(12, 5, 1.15F, 0.7F, Kind.STRIKE),
    UPPERCUT(13, 6, 1.25F, 0.9F, Kind.STRIKE),
    /** A knife-hand chop from overhead: Noi's blow that cleaves a man [CANON]. */
    CHOP(16, 8, 1.6F, 1.6F, Kind.STRIKE),
    /** Both fists hammered down from over the head. */
    SLAM(18, 9, 1.6F, 1.4F, Kind.STRIKE),
    // One-handed weapons: hammer, knife, sword, axe.
    SWING(12, 5, 1.0F, 0.4F, Kind.STRIKE),
    BACKHAND(12, 5, 1.0F, 0.5F, Kind.STRIKE),
    OVERHEAD(16, 8, 1.4F, 0.8F, Kind.STRIKE),
    STAB(9, 4, 0.9F, 0.1F, Kind.STRIKE),
    /** Shin's off hand, open, pressed to the target: his smoke cuts where it touches [CANON]. */
    PALM(14, 7, 1.0F, 0.5F, Kind.STRIKE),
    // Ebisu's twin scythes.
    SLASH_R(10, 4, 0.8F, 0.2F, Kind.STRIKE),
    SLASH_L(10, 4, 0.8F, 0.2F, Kind.STRIKE),
    TWIN_CROSS(14, 6, 1.3F, 0.5F, Kind.STRIKE),
    // A Devil's claws.
    CLAW_R(11, 5, 1.0F, 0.5F, Kind.STRIKE),
    CLAW_L(11, 5, 1.0F, 0.5F, Kind.STRIKE),
    // The Militia's spear.
    THRUST(12, 6, 1.0F, 0.3F, Kind.STRIKE),
    LUNGE(16, 8, 1.3F, 0.9F, Kind.STRIKE),
    /** Jonson's beak of human teeth. */
    BITE(14, 7, 1.2F, 0.5F, Kind.STRIKE),
    // Magic. Smoke gathers at the source through the wind-up and leaves it on the impact tick.
    /** Smoke from the fingertips, the arm pointed at the target: most sorcerers' smoke veins end there [CANON]. */
    CAST_HAND(16, 8, 0F, 0F, Kind.CAST),
    /** Smoke breathed out: En's and Noi's smoke veins end at the mouth [CANON]. */
    CAST_MOUTH(18, 9, 0F, 0F, Kind.CAST),
    /** Both hands raised and brought down: GuraGura's gravity. */
    CAST_BOTH(20, 11, 0F, 0F, Kind.CAST),
    /** Chidaruma's flick. */
    FLICK(12, 6, 0F, 0F, Kind.CAST),
    /** Kikurage's collar fires its razor blades. */
    BLADES(12, 3, 0F, 0F, Kind.CAST);

    public enum Kind { NONE, STRIKE, CAST }

    /** Length and the tick it lands, at normal tempo. */
    public final int duration, impact;
    /** The blow's damage as a share of the fighter's attack damage, and the knockback added to theirs. */
    public final float damage, knockback;
    public final Kind kind;

    Move(int duration, int impact, float damage, float knockback, Kind kind) {
        this.duration = duration;
        this.impact = impact;
        this.damage = damage;
        this.knockback = knockback;
        this.kind = kind;
    }

    public boolean cast() {
        return kind == Kind.CAST;
    }

    /** {@link #values()} copies its array on every call, and every fighter looks its move up every tick and frame. */
    private static final Move[] ALL = values();

    public static Move byId(int id) {
        return id >= 0 && id < ALL.length ? ALL[id] : NONE;
    }
}
