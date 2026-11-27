package com.dorohedoro.hole.portal;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The two craftable realm doors, their items, and the points of interest the far side finds them by. */
public final class RealmDoors {
    private RealmDoors() {}

    private static final DeferredRegister<PoiType> POI = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, Dorohedoro.MOD_ID);

    public static final DeferredBlock<RealmDoorBlock> SORCERERS_DOOR = ModBlocks.BLOCKS.register("sorcerers_door",
            () -> new RealmDoorBlock(PortalKind.ARTIFICIAL, props(MapColor.COLOR_GRAY, SoundType.METAL)));
    public static final DeferredBlock<RealmDoorBlock> HELL_DOOR = ModBlocks.BLOCKS.register("hell_door",
            () -> new RealmDoorBlock(PortalKind.DEVIL, props(MapColor.NETHER, SoundType.NETHER_BRICKS)));

    static {
        ModItems.ITEMS.register("sorcerers_door", () -> new DoubleHighBlockItem(SORCERERS_DOOR.get(), new Item.Properties()));
        ModItems.ITEMS.register("hell_door", () -> new DoubleHighBlockItem(HELL_DOOR.get(), new Item.Properties()));
        POI.register("sorcerers_door", () -> new PoiType(SORCERERS_DOOR.get().lowerStates(), 0, 1));
        POI.register("hell_door", () -> new PoiType(HELL_DOOR.get().lowerStates(), 0, 1));
    }

    private static BlockBehaviour.Properties props(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(3.0F, 6.0F).sound(sound).noOcclusion()
                .pushReaction(PushReaction.DESTROY);
    }

    public static void register(IEventBus modBus) {
        POI.register(modBus);
    }
}
