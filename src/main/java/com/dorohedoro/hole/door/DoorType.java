package com.dorohedoro.hole.door;

import com.dorohedoro.hole.worldgen.RealmBiomes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Every dimensional door the mod knows about. All of them share one backend: {@link DoorService} for links and state,
 * {@link DoorPortal} for the live view and crossing. A type only says which two dimensions it joins, what shape it is
 * and how it comes to be linked.
 *
 * <p>Coordinates map through vanilla's {@code DimensionType.getTeleportationScale}. The Nether Door therefore keeps the
 * vanilla 8:1 relation, and the Sorcerers' World and Hell, whose dimension types use scale 1, are one-to-one as the
 * sandbox spec requires.
 */
public enum DoorType {
    /** Sorcerer's door of smoke. Temporary: it dissolves after its lifetime. Interim trigger: Bottled Door Smoke. */
    SMOKE_DOOR("smoke_door", Level.OVERWORLD, RealmBiomes.SORCERERS_WORLD, Kind.DOOR, false, true),
    /** Human-built door: a 4 by 5 frame of Reinforced Door Frame with an Artificial Door Core, activated with a tool. */
    ARTIFICIAL_DOOR("artificial_door", Level.OVERWORLD, RealmBiomes.SORCERERS_WORLD, Kind.GATE, false, false),
    /** Generated in En Family gatehouses in the Sorcerers' World. Opens onto the Hole the first time it is used. */
    EN_FAMILY_DOOR("en_family_door", RealmBiomes.SORCERERS_WORLD, Level.OVERWORLD, Kind.DOOR, true, false),
    /** Ritual gate to Hell: a 5 by 5 frame of Etched Gate Stone with an Infernal Door Core holding a Devil Sigil. */
    DEVIL_GATE("devil_gate", Level.OVERWORLD, RealmBiomes.HELL, Kind.GATE, false, false),
    /** Physical door between the Hole (Overworld) and the vanilla Nether. Uses the vanilla 8:1 coordinate relation. */
    NETHER_DOOR("nether_door", Level.OVERWORLD, Level.NETHER, Kind.DOOR, false, false);

    /** A two-block door, or a frame multiblock whose leaves form inside the opening. */
    public enum Kind { DOOR, GATE }

    private final String id;
    private final ResourceKey<Level> sideA;
    private final ResourceKey<Level> sideB;
    private final Kind kind;
    private final boolean autoAttune;
    private final boolean temporary;

    DoorType(String id, ResourceKey<Level> sideA, ResourceKey<Level> sideB, Kind kind, boolean autoAttune, boolean temporary) {
        this.id = id;
        this.sideA = sideA;
        this.sideB = sideB;
        this.kind = kind;
        this.autoAttune = autoAttune;
        this.temporary = temporary;
    }

    public String id() {
        return id;
    }

    public Kind kind() {
        return kind;
    }

    /** Linked on first use with no item, like the En Family's own doors. */
    public boolean autoAttune() {
        return autoAttune;
    }

    /** Dissolves after a lifetime instead of standing until broken. */
    public boolean temporary() {
        return temporary;
    }

    /** Gate opening size in blocks (width, height). Doors use {@link DoorGeometry}. */
    public int gateWidth() {
        return this == DEVIL_GATE ? 3 : 2;
    }

    public int gateHeight() {
        return 3;
    }

    /** @return the dimension on the other side of a door standing in {@code here}, or null if the type cannot stand there. */
    public @Nullable ResourceKey<Level> otherSide(ResourceKey<Level> here) {
        if (here.equals(sideA)) {
            return sideB;
        }
        if (here.equals(sideB)) {
            return sideA;
        }
        return null;
    }

    /** True when both dimensions exist on this server. */
    public boolean isAvailable(net.minecraft.server.MinecraftServer server) {
        return server.getLevel(sideA) != null && server.getLevel(sideB) != null;
    }

    public static @Nullable DoorType byId(String id) {
        for (DoorType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        return null;
    }
}
