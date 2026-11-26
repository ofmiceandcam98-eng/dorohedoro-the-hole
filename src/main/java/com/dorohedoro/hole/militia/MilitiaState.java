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
 *   <li><b>Stage</b> 0 to 4: how far the militia has been rebuilt. It sets who turns up on patrol and how often. The
 *       restoration questline will move it; until then {@code /dorohedoro militia stage <n>} does.</li>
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
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("stage", stage);
        tag.putInt("civilian_support", support);
        tag.putInt("military_strength", strength);
        tag.putInt("extremist_influence", extremism);
        tag.putBoolean("spawning", spawning);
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

    public void setStage(int value) {
        stage = Mth.clamp(value, 0, MAX_STAGE);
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
                + strength + ", extremist influence " + extremism + ", patrols " + (spawning ? "on" : "off");
    }
}
