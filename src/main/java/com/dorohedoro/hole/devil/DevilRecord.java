package com.dorohedoro.hole.devil;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Where one player stands with the Devil Exam: the stage, how far each stage has come, and the devil form itself. Saved
 * with the player and kept through death. Every field has a default, so a player from before the exam loads as
 * {@link #NONE}, and a damaged field falls back to its default instead of losing the rest.
 *
 * @param timer what it counts depends on the stage: ticks the armor has been off (ARMOR), ticks until the next portion
 *              (MEAT), ticks of play until Duston will hear the player again (NONE, FAILED), ticks until Chidaruma
 *              forgets a blow (DEVIL)
 * @param carry the bat on the player's back: 0 none, 1 on the way up, 2 fed at the top and on the way down. Kept here
 *              and not on the bat, so the bat leaves the game with its carrier and comes back with them
 * @param cleanTicks ticks of play without magic: the ten days
 * @param cuts the Stores cut from this attempt, one entry for each portion
 */
public record DevilRecord(Stage stage, int timer, int armorTicks, int marchCm, int rounds, int carry, int meat, int cleanTicks,
                          int attempts, boolean suitLent, boolean guise, int offenses, List<Long> cuts) {
    public enum Stage {
        /** Not taking the exam. */
        NONE,
        /** 1: wear the heavy armor. */
        ARMOR,
        /** 2: feed the giant bats and carry them up and down a Devil Church. */
        BATS,
        /** 3: eat Devil meat from the Store. */
        MEAT,
        /** Ready for the ten days; they begin when the candidate says so to Duston. */
        OATH,
        /** 4: ten days without magic. */
        CLEAN,
        /** The ten days are done; Duston has the certificate. */
        PASSED,
        /** A Devil. */
        DEVIL,
        /** Used magic in the ten days. The training stands; the meat and the ten days are to do again. */
        FAILED;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Stage byId(String id) {
            for (Stage s : values()) if (s.id().equals(id)) return s;
            return NONE;
        }
    }

    public static final DevilRecord NONE = new DevilRecord(Stage.NONE, 0, 0, 0, 0, 0, 0, 0, 0, false, false, 0, List.of());

    public static final Codec<DevilRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.xmap(Stage::byId, Stage::id).lenientOptionalFieldOf("stage", Stage.NONE).forGetter(DevilRecord::stage),
            Codec.INT.lenientOptionalFieldOf("timer", 0).forGetter(DevilRecord::timer),
            Codec.INT.lenientOptionalFieldOf("armor_ticks", 0).forGetter(DevilRecord::armorTicks),
            Codec.INT.lenientOptionalFieldOf("march_cm", 0).forGetter(DevilRecord::marchCm),
            Codec.INT.lenientOptionalFieldOf("rounds", 0).forGetter(DevilRecord::rounds),
            Codec.INT.lenientOptionalFieldOf("carry", 0).forGetter(DevilRecord::carry),
            Codec.INT.lenientOptionalFieldOf("meat", 0).forGetter(DevilRecord::meat),
            Codec.INT.lenientOptionalFieldOf("clean_ticks", 0).forGetter(DevilRecord::cleanTicks),
            Codec.INT.lenientOptionalFieldOf("attempts", 0).forGetter(DevilRecord::attempts),
            Codec.BOOL.lenientOptionalFieldOf("suit_lent", false).forGetter(DevilRecord::suitLent),
            Codec.BOOL.lenientOptionalFieldOf("guise", false).forGetter(DevilRecord::guise),
            Codec.INT.lenientOptionalFieldOf("offenses", 0).forGetter(DevilRecord::offenses),
            Codec.LONG.listOf().lenientOptionalFieldOf("cuts", List.of()).forGetter(DevilRecord::cuts)
    ).apply(i, DevilRecord::new));

    public DevilRecord {
        timer = Math.max(0, timer);
        armorTicks = Math.clamp(armorTicks, 0, DevilRules.ARMOR_TICKS);
        marchCm = Math.clamp(marchCm, 0, DevilRules.MARCH_BLOCKS * 100);
        rounds = Math.clamp(rounds, 0, DevilRules.BAT_ROUNDS);
        carry = Math.clamp(carry, 0, 2);
        meat = Math.clamp(meat, 0, DevilRules.MEAT_PORTIONS);
        cleanTicks = Math.clamp(cleanTicks, 0, DevilRules.CLEAN_TICKS);
        attempts = Math.max(0, attempts);
        offenses = Math.max(0, offenses);
        cuts = List.copyOf(cuts);
    }

    /** Nothing to count and nothing to show: most players, all the time. */
    public boolean idle() {
        return stage == Stage.NONE && timer == 0;
    }

    /** A Devil with the form on, not put away under a sorcerer's face. */
    public boolean devilNow() {
        return stage == Stage.DEVIL && !guise;
    }

    /** How far the horns and tail have grown, 0 to {@link DevilRules#GROWTH_STEPS}. */
    public int growth() {
        return switch (stage) {
            case CLEAN -> (int) ((long) cleanTicks * DevilRules.GROWTH_STEPS / DevilRules.CLEAN_TICKS);
            case PASSED -> DevilRules.GROWTH_STEPS;
            case DEVIL -> guise ? 0 : DevilRules.GROWTH_STEPS;
            default -> 0;
        };
    }

    /** What others see of it: the growth, plus 8 for a full Devil. */
    public int look() {
        return growth() + (devilNow() ? 8 : 0);
    }

    /** The day of the ten the candidate is on, 1 to 10. */
    public int day() {
        return Math.min(DevilRules.CLEAN_TICKS / DevilRules.DAY, cleanTicks / DevilRules.DAY + 1);
    }

    public int cutsAt(long store) {
        int n = 0;
        for (long s : cuts) if (s == store) n++;
        return n;
    }

    public DevilRecord to(Stage next, int newTimer) {
        return new DevilRecord(next, newTimer, armorTicks, marchCm, rounds, carry, meat, cleanTicks, attempts, suitLent, guise, offenses, cuts);
    }

    public DevilRecord withTimer(int v) {
        return to(stage, v);
    }

    public DevilRecord withArmor(int worn, int march) {
        return new DevilRecord(stage, timer, worn, march, rounds, carry, meat, cleanTicks, attempts, suitLent, guise, offenses, cuts);
    }

    public DevilRecord withRounds(int v) {
        return new DevilRecord(stage, timer, armorTicks, marchCm, v, carry, meat, cleanTicks, attempts, suitLent, guise, offenses, cuts);
    }

    public DevilRecord withCarry(int v) {
        return new DevilRecord(stage, timer, armorTicks, marchCm, rounds, v, meat, cleanTicks, attempts, suitLent, guise, offenses, cuts);
    }

    public DevilRecord withMeat(int v) {
        return new DevilRecord(stage, timer, armorTicks, marchCm, rounds, carry, v, cleanTicks, attempts, suitLent, guise, offenses, cuts);
    }

    public DevilRecord withClean(int v) {
        return new DevilRecord(stage, timer, armorTicks, marchCm, rounds, carry, meat, v, attempts, suitLent, guise, offenses, cuts);
    }

    public DevilRecord withCut(long store) {
        List<Long> more = new ArrayList<>(cuts);
        more.add(store);
        return new DevilRecord(stage, timer, armorTicks, marchCm, rounds, carry, meat, cleanTicks, attempts, suitLent, guise, offenses, more);
    }

    public DevilRecord withGuise(boolean v) {
        return new DevilRecord(stage, timer, armorTicks, marchCm, rounds, carry, meat, cleanTicks, attempts, suitLent, v, offenses, cuts);
    }

    public DevilRecord withOffenses(int v) {
        return new DevilRecord(stage, timer, armorTicks, marchCm, rounds, carry, meat, cleanTicks, attempts, suitLent, guise, v, cuts);
    }

    public DevilRecord withSuitLent() {
        return new DevilRecord(stage, timer, armorTicks, marchCm, rounds, carry, meat, cleanTicks, attempts, true, guise, offenses, cuts);
    }

    /** A new attempt from {@code first}: the stages before it keep their work, it and later ones start clean. */
    public DevilRecord begin(Stage first) {
        boolean all = first == Stage.ARMOR;
        return new DevilRecord(first, 0, all ? 0 : armorTicks, all ? 0 : marchCm, all ? 0 : rounds, 0, 0, 0, attempts + 1, suitLent, false, 0,
                List.of());
    }

    /** The form is gone, and all the training with it. */
    public DevilRecord stripped() {
        return new DevilRecord(Stage.NONE, DevilRules.STRIPPED_WAIT, 0, 0, 0, 0, 0, 0, attempts, suitLent, false, 0, List.of());
    }
}
