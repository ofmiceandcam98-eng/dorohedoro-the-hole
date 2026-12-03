package com.dorohedoro.hole.door;

import com.dorohedoro.hole.Dorohedoro;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Every dimensional door the mod knows about. All of them share one backend: {@link DoorService} for links and state,
 * {@link DoorPortal} for the live view and crossing. A door type only says which two dimensions it joins and how it
 * is activated.
 *
 * <p>Only the Nether Door has a block today. The Sorcerers' World and Hell dimensions do not exist yet (Phase 3), so
 * the other four types are definitions that {@link #isAvailable} reports as unavailable until their dimensions load.
 */
public enum DoorType {
    /** Sorcerer ability. Temporary, costs smoke. Needs sorcerer biology, so it ships with the magic system. */
    SMOKE_DOOR("smoke_door", Level.OVERWORLD, DoorDimensions.SORCERERS_WORLD, true),
    /** Human-built door. Frame multiblock, core, activation tool. */
    ARTIFICIAL_DOOR("artificial_door", Level.OVERWORLD, DoorDimensions.SORCERERS_WORLD, false),
    /** Generated En Family structure in the Sorcerers' World. */
    EN_FAMILY_DOOR("en_family_door", DoorDimensions.SORCERERS_WORLD, Level.OVERWORLD, false),
    /** Ritual gate to Hell. */
    DEVIL_GATE("devil_gate", Level.OVERWORLD, DoorDimensions.HELL, false),
    /** Physical door between the Hole (Overworld) and the vanilla Nether. Uses the vanilla 8:1 coordinate relation. */
    NETHER_DOOR("nether_door", Level.OVERWORLD, Level.NETHER, false);

    private final String id;
    private final ResourceKey<Level> sideA;
    private final ResourceKey<Level> sideB;
    private final boolean temporary;

    DoorType(String id, ResourceKey<Level> sideA, ResourceKey<Level> sideB, boolean temporary) {
        this.id = id;
        this.sideA = sideA;
        this.sideB = sideB;
        this.temporary = temporary;
    }

    public String id() {
        return id;
    }

    public boolean temporary() {
        return temporary;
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

    /** Dimension keys that later phases will register. Declared here so door types can name them now. */
    public static final class DoorDimensions {
        public static final ResourceKey<Level> SORCERERS_WORLD =
                ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "sorcerers_world"));
        public static final ResourceKey<Level> HELL =
                ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "hell"));

        private DoorDimensions() {}
    }
}
