package com.dorohedoro.hole.devil;

/**
 * Every number of the Devil Exam and the devil form, in one place. {@code docs/DEVIL_EXAM.md} lists them with the reason
 * for each. A tick is a twentieth of a second; an in-game day is 24,000 ticks, 20 minutes of play.
 */
public final class DevilRules {
    private DevilRules() {}

    public static final int DAY = 24_000;

    // ---- Entry: a high rank and real achievements.
    public static final int ENTRY_RANK = 20;
    /** Mastery needed in any one technique (it rises 5 a cast, to 1,000). */
    public static final int ENTRY_MASTERY = 500;
    public static final int ENTRY_KILLS = 200;

    // ---- Stage 1: the heavy Devil Training Armor.
    public static final int ARMOR_TICKS = 2 * DAY;
    /** Blocks to walk, sprint or climb while wearing the whole suit. */
    public static final int MARCH_BLOCKS = 2_000;
    /** How long the suit may come off (to eat, wash or repair it) before the time already worn slips away. */
    public static final int ARMOR_REST = 2_400;

    // ---- Stage 2: the giant bats.
    public static final int BAT_ROUNDS = 5;
    /** How long one Church Fruit keeps a bat quiet. */
    public static final int BAT_CALM = 3_600;
    /** A bat that has made the climb sleeps this long before it can be carried again. */
    public static final int BAT_SLEEP = 6_000;
    /** What is left of a bat's calm when its carrier comes back to the game with it. */
    public static final int BAT_CALM_ON_RETURN = 1_200;
    /** A hungry bat on a back bites every so often, and tears loose after so long. */
    public static final int BAT_BITE_EVERY = 60, BAT_BREAKS_LOOSE = 400;
    public static final float BAT_BITE = 2.0F;
    public static final int ROOST_BATS = 4;
    /** How often a roost short of bats gets one back. */
    public static final int ROOST_EVERY = 400;
    public static final double CARRY_SLOW = -0.15;

    // ---- Stage 3: Devil meat.
    public static final int MEAT_PORTIONS = 5;
    /** The stomach needs this long before the next portion. */
    public static final int MEAT_WAIT = 2_400;
    /** Portions one candidate can cut from the hooks and slabs of any one Store, each attempt. */
    public static final int CUTS_PER_STORE = 2;

    // ---- Stage 4: ten days without magic.
    public static final int CLEAN_TICKS = 10 * DAY;
    /** Horns and tail grow one step every two days: five steps, the last as the tenth day ends. */
    public static final int GROWTH_STEPS = 5;
    /** Not looking around, clicking or typing for this long stops the exam's clocks until the player stirs. */
    public static final int IDLE_TICKS = 6_000;

    // ---- Failing, and losing the form.
    public static final int RETRY_WAIT = DAY;
    public static final int STRIPPED_WAIT = 3 * DAY;
    /** Blows a Devil may land on Chidaruma before he takes the form back; he forgets one a day. */
    public static final int OFFENSES = 3;

    // ---- The devil form.
    public static final double HEALTH = 10, HEALTH_IN_HOLE = 4;
    public static final double ATTACK = 3, ATTACK_IN_HOLE = 1;
    public static final double KNOCKBACK = 0.5, FOOTING = 0.3, SCALE = 0.1, SAFE_FALL = 3;
    /** Fire and lava do this share of their damage. */
    public static final float FIRE_SHARE = 0.5F;
    /** Extra damage taken per level of Smite on the weapon: what the undead take from it. */
    public static final float SMITE_PER_LEVEL = 2.5F;
    /** Food exhaustion a Devil burns every second just by being one (4 is one point of food). */
    public static final float HUNGER_A_SECOND = 0.1F;
    public static final int GUISE_COOLDOWN = 200;

    // ---- The armor itself, worn by anyone.
    public static final double ARMOR_SLOW = -0.06, ARMOR_SWING = -0.05;
    /** Food exhaustion per piece for every block covered on foot: the whole suit costs 0.06 a block, over half of vanilla's sprint. */
    public static final float ARMOR_TIRE = 0.015F;
}
