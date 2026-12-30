package com.dorohedoro.hole.character;

import java.util.Locale;

/**
 * One innate magic specialty per Sorcerer. IDs must remain stable in save files.
 *
 * <p>The first eight are the original families (eight techniques each). The rest are the canon types added on
 * 2026-12-19 (see {@code docs/MAGIC_CANON_COVERAGE.md}), three techniques each. Each new family names its {@link #kin}:
 * the original family whose smoke meshes and sounds it borrows, so every cast still reads as black sorcerer smoke.
 *
 * <p>Fate weights follow the canon's rarity [CANON, Magic Users]: transformation and destruction are the common types,
 * the rest are rarer, and time, revival, dispelling and teleportation are the rarest. The originals are weighted three
 * times their old values, so the roll keeps their old proportions among themselves.
 */
public enum MagicType {
    MUSHROOM("Mushroom", 9, null),
    REPTILE("Reptile", 9, null),
    DISMEMBERMENT("Dismemberment", 9, null),
    HEALING("Healing", 12, null),
    CURSE("Curse", 6, null),
    PROTECTION("Protection", 12, null),
    TIME("Time", 3, null),
    DESTRUCTION("Destruction", 12, null),

    // Sorcerers' types [CANON names, Types of Magic].
    BUG("Bug", 2, REPTILE),
    METAMORPHOSIS("Metamorphosis", 2, REPTILE),
    FACE_TRANSFORMATION("Face Transformation", 1, CURSE),
    LIVING_DOLL("Living Doll", 1, HEALING),
    STRENGTH("Strength", 2, REPTILE),
    POWER_CONTROL("Power Control", 1, CURSE),
    DISSOLVING("Dissolving", 2, DESTRUCTION),
    REVIVAL("Revival", 1, HEALING),
    REVITALIZATION("Revitalization", 1, TIME),
    CARPET("Carpet", 1, PROTECTION),
    TELEPORTATION("Teleportation", 1, TIME),
    DISPELLING("Dispelling", 1, PROTECTION),
    SURGERY_TIME("Surgery Time", 1, TIME),
    MEAT_PIE("Meat Pie", 2, MUSHROOM),
    INVISIBILITY("Invisibility", 1, CURSE),
    EXPLOSIVE("Explosive", 2, DESTRUCTION),
    TRANQUILIZER("Tranquilizer", 1, MUSHROOM),
    ERASURE("Erasure", 1, DISMEMBERMENT),
    ELONGATION("Elongation", 2, REPTILE),
    FLIGHT("Flight", 1, PROTECTION),
    ROT("Rot", 2, CURSE),
    CLONE("Broken Clone", 2, CURSE),
    HEAVY_BALL("Heavy Ball", 2, DESTRUCTION),
    REDUCTION("Reduction", 2, TIME),
    INSIDE_OUT("Inside-Out", 2, DISMEMBERMENT),
    ENLARGEMENT("Enlargement", 2, MUSHROOM),

    // Devils' powers, chapter 153 cover [CANON names]: each was a sorcerer's type before.
    GRAVITY("Gravity", 1, DESTRUCTION),
    LIQUID("Liquid Manipulation", 1, PROTECTION),
    TRANSFORMATION("Transformation", 2, CURSE),
    TELEPATHY("Telepathy", 1, TIME),
    EXORCISM("Exorcism", 1, HEALING),
    SPEED("Speed of Light", 1, TIME),
    PRECOGNITION("Precognition", 1, TIME),
    RESTORATION("Restoration", 1, HEALING),
    ABSORPTION("Absorption", 1, CURSE),
    SABOTAGE("Sabotage", 1, DISMEMBERMENT),
    BEAUTY("Beauty", 1, HEALING);

    private final String display;
    private final int fateWeight;
    private final MagicType kin;
    MagicType(String display, int fateWeight, MagicType kin) {
        this.display = display;
        this.fateWeight = fateWeight;
        this.kin = kin;
    }
    public String display() { return display; }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    public int fateWeight() { return fateWeight; }
    /** The original family whose meshes and sounds this one wears; an original family is its own kin. */
    public MagicType kin() { return kin == null ? this : kin; }
    /** One of the eight original families, with eight techniques each. */
    public boolean original() { return kin == null; }
    public static MagicType fromId(String id) {
        for (MagicType type : values()) if (type.id().equals(id)) return type;
        return null;
    }
}
