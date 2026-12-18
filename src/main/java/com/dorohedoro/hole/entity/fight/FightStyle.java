package com.dorohedoro.hole.entity.fight;

import static com.dorohedoro.hole.entity.fight.Move.*;

/**
 * How someone fights hand to hand: the guard they hold and the combination they throw, one move after another, the last
 * the heaviest. Between combinations they circle in their guard.
 */
public enum FightStyle {
    /** A plain brawler: jab, cross, hook. */
    FISTS(Guard.FISTS, JAB, CROSS, HOOK),
    /** Noi [CANON: superhuman strength; she pulverizes, and has stopped dodging]: jab, cross, then the chop. */
    NOI(Guard.FISTS, JAB, CROSS, CHOP),
    /** A Devil's or a giant's fists, all weight: hook, uppercut, both fists down. */
    BRAWLER(Guard.FISTS, HOOK, UPPERCUT, SLAM),
    /** Shin [CANON: an expert with his claw hammer, his magic in his hands]: two swings, the overhead, then his palm. */
    SHIN(Guard.WEAPON, SWING, BACKHAND, OVERHEAD, PALM),
    /** A knife: stab, slash, stab. Turkey's and Haru's kitchen knives. */
    KNIFE(Guard.WEAPON, STAB, SWING, STAB),
    /** A sword or a club: forehand, backhand, overhead. */
    BLADE(Guard.WEAPON, SWING, BACKHAND, OVERHEAD),
    /** An axe: overhead, swing, overhead. */
    AXE(Guard.WEAPON, OVERHEAD, SWING, OVERHEAD),
    /** Ebisu's twin short scythes [CANON]: right, left, both across. */
    SCYTHES(Guard.TWIN, SLASH_R, SLASH_L, TWIN_CROSS),
    /** A Devil's claws: right, left, both down. */
    CLAWS(Guard.CLAWS, CLAW_R, CLAW_L, SLAM),
    /** The Militia's spear: stab, stab, lunge. */
    SPEAR(Guard.SPEAR, THRUST, THRUST, LUNGE),
    /** Jonson: bite, bite, and the lunge with his wings open. */
    BITE(Guard.NONE, Move.BITE, Move.BITE, LUNGE),
    /** Never fights hand to hand. */
    NONE(Guard.NONE);

    public enum Guard { NONE, FISTS, WEAPON, TWIN, CLAWS, SPEAR }

    public final Guard guard;
    public final Move[] combo;

    FightStyle(Guard guard, Move... combo) {
        this.guard = guard;
        this.combo = combo;
    }
}
