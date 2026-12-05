package com.dorohedoro.hole.registry;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.door.DimensionalDoorBlock;
import com.dorohedoro.hole.door.DimensionalDoorBlockEntity;
import com.dorohedoro.hole.door.DoorItems;
import com.dorohedoro.hole.door.DoorPortal;
import com.dorohedoro.hole.door.DoorType;
import com.dorohedoro.hole.door.GateCoreBlock;
import com.dorohedoro.hole.door.GateCoreBlockEntity;
import com.dorohedoro.hole.door.GateFrameBlock;
import com.dorohedoro.hole.door.GateLeafBlock;
import com.dorohedoro.hole.door.SmokeDoorBlock;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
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

/** Dimensional doors and gates: blocks, items, block entities, data components and the portal entity type. */
public final class ModDoors {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Dorohedoro.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Dorohedoro.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Dorohedoro.MOD_ID);

    // ---------------------------------------------------------------- data components

    /** Look of a Bottled Door Smoke and the door it forms. One of {@code SmokeStyle}'s names. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> DOOR_STYLE = COMPONENTS.registerComponentType(
            "door_style", builder -> builder.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** The first gate a Door Linking Key was used on. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> LINKED_GATE = COMPONENTS.registerComponentType(
            "linked_gate", builder -> builder.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));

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

    /** A sorcerer's door of smoke: easy to break, drops nothing, dissolves on its own. */
    public static final DeferredBlock<SmokeDoorBlock> SMOKE_DOOR = ModBlocks.BLOCKS.register("smoke_door",
            () -> new SmokeDoorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(1.0F, 6.0F)
                    .sound(SoundType.WOOL)
                    .noOcclusion()
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> 5)));

    /** The En Family's door, found in their gatehouses in the Sorcerers' World. */
    public static final DeferredBlock<DimensionalDoorBlock> EN_FAMILY_DOOR = ModBlocks.BLOCKS.register("en_family_door",
            () -> new DimensionalDoorBlock(DoorType.EN_FAMILY_DOOR, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(30.0F, 1200.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> 4)));

    public static final DeferredItem<Item> EN_FAMILY_DOOR_ITEM = ModItems.ITEMS.register("en_family_door",
            () -> new DoubleHighBlockItem(EN_FAMILY_DOOR.get(), new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    // ---------------------------------------------------------------- frame gates

    public static final DeferredBlock<GateFrameBlock> REINFORCED_DOOR_FRAME = blockWithItem("reinforced_door_frame",
            () -> new GateFrameBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0F, 9.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));

    public static final DeferredBlock<GateFrameBlock> ETCHED_GATE_STONE = blockWithItem("etched_gate_stone",
            () -> new GateFrameBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(6.0F, 12.0F)
                    .sound(SoundType.DEEPSLATE_TILES).requiresCorrectToolForDrops()));

    public static final DeferredBlock<GateCoreBlock> ARTIFICIAL_DOOR_CORE = blockWithItem("artificial_door_core",
            () -> new GateCoreBlock(DoorType.ARTIFICIAL_DOOR, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(5.0F, 9.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> 6)));

    public static final DeferredBlock<GateCoreBlock> INFERNAL_DOOR_CORE = blockWithItem("infernal_door_core",
            () -> new GateCoreBlock(DoorType.DEVIL_GATE, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .strength(8.0F, 1200.0F).sound(SoundType.DEEPSLATE_TILES).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> 7)));

    /** Invisible collision in a formed gate's opening. No item; placed and removed by the core. */
    public static final DeferredBlock<GateLeafBlock> GATE_LEAF = ModBlocks.BLOCKS.register("gate_leaf",
            () -> new GateLeafBlock(BlockBehaviour.Properties.of().strength(-1.0F, 3_600_000.0F).noLootTable().noOcclusion()
                    .pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, e) -> false)));

    // ---------------------------------------------------------------- items

    /** Not craftable: lab, clinic and hospital chests, cleric and wandering-trader trades. */
    public static final DeferredItem<Item> SMOKE_RESIDUE = ModItems.ITEMS.registerSimpleItem("smoke_residue");
    public static final DeferredItem<Item> SMOKE_CONDENSER = ModItems.ITEMS.registerSimpleItem("smoke_condenser");
    public static final DeferredItem<Item> SMOKE_CONDUIT = ModItems.ITEMS.registerSimpleItem("smoke_conduit");
    public static final DeferredItem<Item> PRESERVED_SMOKE_CONDUIT = ModItems.ITEMS.registerSimpleItem("preserved_smoke_conduit");

    public static final DeferredItem<Item> DOOR_ACTIVATION_TOOL = ModItems.ITEMS.register("door_activation_tool",
            () -> new DoorItems.GateTool(DoorType.ARTIFICIAL_DOOR, new Item.Properties().durability(64)));
    public static final DeferredItem<Item> DOOR_LINKING_KEY = ModItems.ITEMS.register("door_linking_key",
            () -> new DoorItems.LinkingKey(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> RITUAL_DAGGER = ModItems.ITEMS.register("ritual_dagger",
            () -> new DoorItems.GateTool(DoorType.DEVIL_GATE, new Item.Properties().durability(32)));
    /** Not craftable: rare chest loot and trades. Never only from killing a named Devil. */
    public static final DeferredItem<Item> DEVIL_SIGIL = ModItems.ITEMS.register("devil_sigil",
            () -> new DoorItems.DevilSigil(new Item.Properties().stacksTo(16).rarity(Rarity.RARE).fireResistant()));
    /** Interim stand-in for the sorcerer's door ability. Not craftable: chests and trades. */
    public static final DeferredItem<Item> DOOR_SMOKE = ModItems.ITEMS.register("door_smoke",
            () -> new DoorItems.DoorSmoke(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    // ---------------------------------------------------------------- block entities and entities

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DimensionalDoorBlockEntity>> DOOR_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("dimensional_door", () -> BlockEntityType.Builder.of(DimensionalDoorBlockEntity::new,
                    NETHER_DOOR.get(), SMOKE_DOOR.get(), EN_FAMILY_DOOR.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GateCoreBlockEntity>> GATE_CORE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("gate_core", () -> BlockEntityType.Builder.of(GateCoreBlockEntity::new,
                    ARTIFICIAL_DOOR_CORE.get(), INFERNAL_DOOR_CORE.get()).build(null));

    public static final DeferredHolder<EntityType<?>, EntityType<DoorPortal>> DOOR_PORTAL =
            ENTITIES.register("door_portal", () -> Portal.createPortalEntityType(DoorPortal::new));

    private ModDoors() {}

    private static <T extends Block> DeferredBlock<T> blockWithItem(String name, Supplier<T> block) {
        DeferredBlock<T> holder = ModBlocks.BLOCKS.register(name, block);
        ModItems.ITEMS.register(name, () -> new BlockItem(holder.get(), new Item.Properties()));
        return holder;
    }

    /** Immersive Portals is a required dependency. It is only absent from the datagen run, which needs no portal entity. */
    public static boolean backendPresent() {
        return ModList.get().isLoaded("immersive_portals_core");
    }

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
        COMPONENTS.register(modBus);
        if (backendPresent()) {
            ENTITIES.register(modBus);
        } else {
            Dorohedoro.LOGGER.warn("Immersive Portals is not loaded; dimensional door portals are disabled in this run");
        }
    }
}
