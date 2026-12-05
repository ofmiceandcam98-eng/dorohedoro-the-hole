package com.dorohedoro.hole.door;

import net.minecraft.util.StringRepresentable;

/**
 * Looks a Smoke Door can take. The spec gives each named sorcerer's door its own look; these are simple original
 * pixel motifs (a stitched heart, bandage wraps, mushrooms, a skull mark, a cassette), not character art.
 * {@code CUSTOM} is the plain look player sorcerers get.
 */
public enum SmokeStyle implements StringRepresentable {
    CUSTOM("custom"), SHIN("shin"), NOI("noi"), EN("en"), EBISU("ebisu"), NIKAIDO("nikaido");

    private final String name;

    SmokeStyle(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public static SmokeStyle byName(String name) {
        for (SmokeStyle style : values()) {
            if (style.name.equals(name)) {
                return style;
            }
        }
        return CUSTOM;
    }
}
