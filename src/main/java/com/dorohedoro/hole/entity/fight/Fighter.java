package com.dorohedoro.hole.entity.fight;

import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;

/** Someone who fights with {@link FightGoal} and is drawn by {@code client/entity/FightPoses}. */
public interface Fighter {
    FightAnim fight();

    FightStyle fightStyle();

    default Gait gait() {
        return Gait.PLAIN;
    }

    /** Whether they circle the target in their guard between combinations (the big Devils just wait). */
    default boolean circles() {
        return true;
    }

    /** A cast to begin now against {@code target}, or null for none. Called when they are free to act. */
    @Nullable
    default Move magic(LivingEntity target, double distance) {
        return null;
    }

    /** The distance a caster keeps from the target (0: they close to arm's reach). */
    default double keepAway() {
        return 0;
    }

    /** Server: the move lands now. Blows go through {@link FightGoal#strike}. */
    void impact(Move move, @Nullable LivingEntity target);
}
