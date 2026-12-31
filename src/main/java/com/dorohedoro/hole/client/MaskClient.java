package com.dorohedoro.hole.client;

import com.dorohedoro.hole.mask.HomeMadeMasks;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * The home-made masks' dye in the hand and the inventory, as vanilla tints leather armor: the base sprite (tint 0) takes
 * the dye, undyed it is leather's own brown; the design overlay keeps its colors. Worn, the armor layer does the same.
 */
public final class MaskClient {
    private MaskClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(MaskClient::items);
    }

    private static void items(RegisterColorHandlersEvent.Item event) {
        for (var mask : HomeMadeMasks.MASKS)
            event.register((stack, tint) -> tint > 0 ? -1 : 0xFF000000 | DyedItemColor.getOrDefault(stack, DyedItemColor.LEATHER_COLOR), mask.get());
    }
}
