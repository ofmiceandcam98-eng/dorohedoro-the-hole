package com.dorohedoro.hole.portal;

import com.dorohedoro.hole.registry.ModBlocks;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.server.level.ServerLevel;

/** Gameplay-adapted door categories; both share the same persistence and teleport backend. */
public enum PortalKind {
    ARTIFICIAL(4, 1, ResourceLocation.fromNamespaceAndPath("dorohedoro", "sorcerers_world")),
    DEVIL(5, 2, ResourceLocation.fromNamespaceAndPath("dorohedoro", "hell"));

    public final int width;
    public final int coreColumn;
    public final ResourceLocation realm;

    PortalKind(int width, int coreColumn, ResourceLocation realm) {
        this.width = width;
        this.coreColumn = coreColumn;
        this.realm = realm;
    }

    public Block frame() { return this == ARTIFICIAL ? ModBlocks.REINFORCED_DOOR_FRAME.get() : ModBlocks.ETCHED_GATE_STONE.get(); }
    public Block core() { return this == ARTIFICIAL ? ModBlocks.ARTIFICIAL_DOOR_CORE.get() : ModBlocks.INFERNAL_DOOR_CORE.get(); }
    public Block generatedCore() { return this == ARTIFICIAL ? ModBlocks.GENERATED_ARTIFICIAL_CORE.get() : ModBlocks.GENERATED_INFERNAL_CORE.get(); }
    public Block generatedFrame() { return this == ARTIFICIAL ? ModBlocks.GENERATED_DOOR_FRAME.get() : ModBlocks.GENERATED_GATE_STONE.get(); }

    private static final ResourceKey<Level> SORCERERS_WORLD = ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath("dorohedoro", "sorcerers_world"));

    /**
     * Whether a gate of this kind may join {@code from} to {@code to}. A gate joins its realm with the Hole, and a Devil
     * gate may also join the Sorcerers' World with Hell. The old gate frames are no longer built; this rule now serves the
     * realm doors, such as the Devil Church's Hell Door [AU].
     */
    public boolean links(ResourceKey<Level> from, ResourceKey<Level> to) {
        ResourceKey<Level> mine = ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, realm);
        if (from.equals(Level.OVERWORLD)) return to.equals(mine);
        if (from.equals(mine)) return to.equals(Level.OVERWORLD) || (this == DEVIL && to.equals(SORCERERS_WORLD));
        return this == DEVIL && from.equals(SORCERERS_WORLD) && to.equals(mine);
    }

    /** Where a door (or an old gate) of this kind leads from here: its realm and the Hole; a Hell Door in the Sorcerers' World leads to Hell. */
    public ResourceKey<Level> target(ServerLevel source) {
        if (source.dimension().equals(Level.OVERWORLD)) return ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, realm);
        if (this == DEVIL && source.dimension().equals(SORCERERS_WORLD)) return ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, realm);
        if (source.dimension().location().equals(realm)) return Level.OVERWORLD;
        return null;
    }
}
