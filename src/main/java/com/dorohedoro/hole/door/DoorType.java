package com.dorohedoro.hole.door;

import com.dorohedoro.hole.worldgen.RealmBiomes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Every seamless dimensional door the mod knows about. All of them share one backend: {@link DoorService} for links and
 * state, {@link DoorPortal} for the live view and crossing. A type only says which dimensions it joins and how it comes
 * to be linked.
 *
 * <p>Coordinates map through vanilla's {@code DimensionType.getTeleportationScale}. The Nether Door therefore keeps the
 * vanilla 8:1 relation, and the Sorcerers' World and Hell, whose dimension types use scale 1, are one-to-one.
 *
 * <p>The Smoke Door is not here: it is a magic ability ({@code portal.SmokeDoors}) and stays as it is.
 */
public enum DoorType {
    /** Door between the Hole (Overworld) and the vanilla Nether. Attuned with flint and steel. 8:1. */
    NETHER_DOOR("nether_door", Level.OVERWORLD, Level.NETHER, null, false),
    /** {@code sorcerers_door}: the Hole and the Sorcerers' World. Links the first time it is opened. The En Family
     * Door at En's Mansion is one of these and keeps the goons' timetable. */
    SORCERERS_DOOR("sorcerers_door", Level.OVERWORLD, RealmBiomes.SORCERERS_WORLD, null, true),
    /** {@code hell_door}: the Hole and Hell. One built in the Sorcerers' World (the Devil Church's) opens onto Hell, and
     * the door it makes in Hell leads back there. Links the first time it is opened. */
    HELL_DOOR("hell_door", Level.OVERWORLD, RealmBiomes.HELL, RealmBiomes.SORCERERS_WORLD, true);

    private final String id;
    private final ResourceKey<Level> sideA;
    private final ResourceKey<Level> sideB;
    /** A third world this door may also stand in, leading to {@link #sideB}. */
    private final @Nullable ResourceKey<Level> alsoFrom;
    private final boolean autoAttune;

    DoorType(String id, ResourceKey<Level> sideA, ResourceKey<Level> sideB, @Nullable ResourceKey<Level> alsoFrom, boolean autoAttune) {
        this.id = id;
        this.sideA = sideA;
        this.sideB = sideB;
        this.alsoFrom = alsoFrom;
        this.autoAttune = autoAttune;
    }

    public String id() {
        return id;
    }

    /** Linked the first time it is opened, with no item. */
    public boolean autoAttune() {
        return autoAttune;
    }

    /** @return the dimension an unlinked door standing in {@code here} opens onto, or null if the type cannot stand there. */
    public @Nullable ResourceKey<Level> otherSide(ResourceKey<Level> here) {
        if (here.equals(sideA)) {
            return sideB;
        }
        if (here.equals(sideB)) {
            return sideA;
        }
        if (here.equals(alsoFrom)) {
            return sideB;
        }
        return null;
    }

    /** True when both main dimensions exist on this server. */
    public boolean isAvailable(net.minecraft.server.MinecraftServer server) {
        return server.getLevel(sideA) != null && server.getLevel(sideB) != null;
    }

    public static @Nullable DoorType byId(String id) {
        for (DoorType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        // Links saved before the realm doors replaced the old door types.
        return switch (id) {
            case "en_family_door", "artificial_door" -> SORCERERS_DOOR;
            case "devil_gate" -> HELL_DOOR;
            default -> null;
        };
    }
}
