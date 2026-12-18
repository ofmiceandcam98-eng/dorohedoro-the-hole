package com.dorohedoro.hole.militia;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The Hole Militia's standing in one world, saved with the Hole (the Overworld's data folder) as
 * {@code data/dorohedoro_militia.dat}. One record per world, shared by every player.
 * <ul>
 *   <li><b>Stage</b> 0 to 4: how far the militia has been rebuilt. It sets who turns up on patrol and how often.
 *       Players raise it through play by carrying out the militia's restoration orders ({@link MilitiaOrders}): three
 *       per stage, shared by everyone in the world. {@code /dorohedoro militia stage <n>} sets it directly.</li>
 *   <li><b>Orders</b>: progress on the current stage's three orders, and which of the old militia's eight historical
 *       records have been handed in ({@link MilitiaRecords}).</li>
 *   <li><b>Civilian Support</b>, <b>Military Strength</b> and <b>Extremist Influence</b>, each 0 to 100. Support makes
 *       patrols more frequent and brings out reformists, strength makes them larger, and influence brings out the Old
 *       Guard.</li>
 *   <li><b>Spawning</b>: whether patrols appear on their own (on by default).</li>
 * </ul>
 */
public final class MilitiaState extends SavedData {
    private static final String NAME = "dorohedoro_militia";
    public static final int MAX_STAGE = 4;

    /** What each stage is called, in order. */
    public static final String[] STAGE_NAMES = {"Scattered", "Regrouping", "Organised", "Restored", "Mobilised"};

    private int stage;
    private int support = 10;
    private int strength = 10;
    private int extremism = 5;
    private boolean spawning = true;
    /** Progress on the current stage's orders, in {@link MilitiaOrders#forStage} order. */
    private final int[] progress = new int[MilitiaOrders.PER_STAGE];
    /** The records handed in, one bit each: bit {@code n - 1} for record {@code n}. */
    private int records;

    public static MilitiaState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(MilitiaState::new, MilitiaState::load), NAME);
    }

    /** For the QA: a state read from a tag, not attached to any world. */
    public static MilitiaState loadForQa(CompoundTag tag, HolderLookup.Provider registries) {
        return load(tag, registries);
    }

    static MilitiaState load(CompoundTag tag, HolderLookup.Provider registries) {
        MilitiaState s = new MilitiaState();
        s.stage = Mth.clamp(tag.getInt("stage"), 0, MAX_STAGE);
        if (tag.contains("civilian_support")) s.support = Mth.clamp(tag.getInt("civilian_support"), 0, 100);
        if (tag.contains("military_strength")) s.strength = Mth.clamp(tag.getInt("military_strength"), 0, 100);
        if (tag.contains("extremist_influence")) s.extremism = Mth.clamp(tag.getInt("extremist_influence"), 0, 100);
        if (tag.contains("spawning")) s.spawning = tag.getBoolean("spawning");
        int[] saved = tag.getIntArray("orders");
        for (int i = 0; i < Math.min(saved.length, s.progress.length); i++) s.progress[i] = Math.max(0, saved[i]);
        s.records = tag.getInt("records");
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("stage", stage);
        tag.putInt("civilian_support", support);
        tag.putInt("military_strength", strength);
        tag.putInt("extremist_influence", extremism);
        tag.putBoolean("spawning", spawning);
        tag.putIntArray("orders", progress.clone());
        tag.putInt("records", records);
        return tag;
    }

    public int stage() { return stage; }
    public int support() { return support; }
    public int strength() { return strength; }
    public int extremism() { return extremism; }
    public boolean spawning() { return spawning; }

    public String stageName() {
        return STAGE_NAMES[stage];
    }

    /** Sets the stage; the new stage's orders start from nothing. */
    public void setStage(int value) {
        stage = Mth.clamp(value, 0, MAX_STAGE);
        java.util.Arrays.fill(progress, 0);
        setDirty();
    }

    /** Progress on order {@code index} of the current stage. */
    public int progress(int index) {
        return progress[index];
    }

    public void setProgress(int index, int value) {
        progress[index] = Math.max(0, value);
        setDirty();
    }

    public boolean hasRecord(int n) {
        return (records & (1 << (n - 1))) != 0;
    }

    /** How many different records have been handed in. */
    public int recordCount() {
        return Integer.bitCount(records);
    }

    public void addRecord(int n) {
        records |= 1 << (n - 1);
        setDirty();
    }

    public void setSupport(int value) {
        support = Mth.clamp(value, 0, 100);
        setDirty();
    }

    public void setStrength(int value) {
        strength = Mth.clamp(value, 0, 100);
        setDirty();
    }

    public void setExtremism(int value) {
        extremism = Mth.clamp(value, 0, 100);
        setDirty();
    }

    public void setSpawning(boolean value) {
        spawning = value;
        setDirty();
    }

    /** One line for commands and logs. */
    public String describe() {
        return "stage " + stage + " (" + stageName() + "), civilian support " + support + ", military strength "
                + strength + ", extremist influence " + extremism + ", patrols " + (spawning ? "on" : "off") + ", records "
                + recordCount() + " of " + MilitiaRecords.COUNT;
    }
}
