package com.dorohedoro.hole.worldgen;

/**
 * The switch for the Phase 8 equivalence check (docs/PERFORMANCE_PHASE8.md). Worldgen remembers some answers that
 * depend only on the climate and a column or cell; with {@link #off} set, every one of them is computed afresh, so
 * {@code SoakQa} can compare the two answers for every column. Nothing but QA sets it.
 */
public final class GenMemo {
    public static volatile boolean off;

    private GenMemo() {}
}
