package com.dorohedoro.hole.entity.fight;

import javax.annotation.Nullable;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * The move a fighter is in, shared with the client through one synchronised integer: the move in the low byte, a count
 * above it so the same move twice still reads as a new one. Both sides time the move from the tick the value changed
 * (each by its own tick count), so the client draws it as the server plays it out.
 */
public final class FightAnim {
    private final Mob mob;
    private final EntityDataAccessor<Integer> key;
    private final float tempo;
    private int startedAt = -1000;
    private boolean landed = true;
    @Nullable private LivingEntity target;

    /** {@code tempo} scales every move's length: below 1 is faster. */
    public FightAnim(Mob mob, EntityDataAccessor<Integer> key, float tempo) {
        this.mob = mob;
        this.key = key;
        this.tempo = tempo;
    }

    public static void define(SynchedEntityData.Builder builder, EntityDataAccessor<Integer> key) {
        builder.define(key, 0);
    }

    /** Server: begin a move against {@code target} (null for one with no target). */
    public void start(Move move, @Nullable LivingEntity target) {
        int count = (mob.getEntityData().get(key) >>> 8) + 1 & 0xFFFFFF;
        this.target = target;
        landed = false;
        mob.getEntityData().set(key, count << 8 | move.ordinal());
        startedAt = mob.tickCount;
    }

    /** Both sides: call from {@code onSyncedDataUpdated}. A value that arrives with the entity is an old move, not a new one. */
    public void synced(EntityDataAccessor<?> changed) {
        if (changed.equals(key)) startedAt = mob.tickCount == 0 ? -1000 : mob.tickCount;
    }

    private Move stored() {
        return Move.byId(mob.getEntityData().get(key) & 0xFF);
    }

    public int duration(Move move) {
        return Math.max(2, Math.round(move.duration * tempo));
    }

    public int impactTick(Move move) {
        return Mth.clamp(Math.round(move.impact * tempo), 1, duration(move) - 1);
    }

    /** The move being played, or {@link Move#NONE} once it is over. */
    public Move move() {
        Move m = stored();
        return mob.tickCount - startedAt < duration(m) ? m : Move.NONE;
    }

    public boolean busy() {
        return move() != Move.NONE;
    }

    /** Ticks into the move. */
    public int age() {
        return mob.tickCount - startedAt;
    }

    /** How far through the move, 0 to 1. */
    public float progress(float partialTick) {
        Move m = move();
        if (m == Move.NONE) return 0F;
        return Mth.clamp((mob.tickCount - startedAt + partialTick) / duration(m), 0F, 1F);
    }

    /** The share of the move at which it lands. */
    public float impactShare(Move move) {
        return (float) impactTick(move) / duration(move);
    }

    /** Server: true once, on the tick the move lands. */
    public boolean landsNow() {
        Move m = move();
        if (m == Move.NONE || landed || age() < impactTick(m)) return false;
        landed = true;
        return true;
    }

    /** The synchronised value: changes with every move begun, even the same move again. */
    public int serial() {
        return mob.getEntityData().get(key);
    }

    @Nullable
    public LivingEntity target() {
        return target;
    }
}
