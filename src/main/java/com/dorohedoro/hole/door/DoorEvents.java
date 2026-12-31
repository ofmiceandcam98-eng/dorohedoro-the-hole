package com.dorohedoro.hole.door;

import com.dorohedoro.hole.Dorohedoro;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Game-bus hooks for {@link DoorService}. Kept apart from it on purpose: subscriber classes are loaded at startup, and
 * the datagen run has no Immersive Portals, so a subscriber must not touch portal classes until its event fires.
 */
@EventBusSubscriber(modid = Dorohedoro.MOD_ID)
public final class DoorEvents {
    private DoorEvents() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        DoorService.serverTick(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        DoorService.serverStopping();
    }
}
