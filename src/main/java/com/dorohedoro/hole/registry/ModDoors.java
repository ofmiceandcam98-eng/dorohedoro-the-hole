package com.dorohedoro.hole.registry;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.door.DimensionalDoorBlock;
import com.dorohedoro.hole.door.DimensionalDoorBlockEntity;
import com.dorohedoro.hole.door.DoorPortal;
import com.dorohedoro.hole.door.DoorType;
import com.dorohedoro.hole.portal.RealmDoors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import qouteall.imm_ptl.core.portal.Portal;

/**
 * Seamless dimensional doors: the Nether Door, the block entity every seamless door shares (the Nether Door and the
 * realm doors in {@link RealmDoors}) and the portal entity type.
 */
public final class ModDoors {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Dorohedoro.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Dorohedoro.MOD_ID);

    // ---------------------------------------------------------------- two-block doors

    /** Obsidian-and-iron door between the Hole and the Nether. Hard as obsidian, immovable by pistons. */
    public static final DeferredBlock<DimensionalDoorBlock> NETHER_DOOR = ModBlocks.BLOCKS.register("nether_door",
            () -> new DimensionalDoorBlock(DoorType.NETHER_DOOR, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(25.0F, 1200.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.NETHERITE_BLOCK)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> 3)));

    public static final DeferredItem<Item> NETHER_DOOR_ITEM = ModItems.ITEMS.register("nether_door",
            () -> new DoubleHighBlockItem(NETHER_DOOR.get(), new Item.Properties().stacksTo(16).fireResistant()));

    // ---------------------------------------------------------------- block entities and entities

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DimensionalDoorBlockEntity>> DOOR_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("dimensional_door", () -> BlockEntityType.Builder.of(DimensionalDoorBlockEntity::new,
                    NETHER_DOOR.get(), RealmDoors.SORCERERS_DOOR.get(), RealmDoors.HELL_DOOR.get()).build(null));

    public static final DeferredHolder<EntityType<?>, EntityType<DoorPortal>> DOOR_PORTAL =
            ENTITIES.register("door_portal", () -> Portal.createPortalEntityType(DoorPortal::new));

    private ModDoors() {}

    /** Immersive Portals is a required dependency. It is only absent from the datagen run, which needs no portal entity. */
    public static boolean backendPresent() {
        return ModList.get().isLoaded("immersive_portals_core");
    }

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
        // Worlds from before the realm doors: the old En Family Door is a Sorcerers' Door now.
        ResourceLocation oldEnDoor = ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "en_family_door");
        ResourceLocation sorcerersDoor = ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "sorcerers_door");
        ModBlocks.BLOCKS.addAlias(oldEnDoor, sorcerersDoor);
        ModItems.ITEMS.addAlias(oldEnDoor, sorcerersDoor);
        if (backendPresent()) {
            ENTITIES.register(modBus);
        } else {
            Dorohedoro.LOGGER.warn("Immersive Portals is not loaded; dimensional door portals are disabled in this run");
        }
    }
}
