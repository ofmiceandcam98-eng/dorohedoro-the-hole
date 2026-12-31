package com.dorohedoro.hole.client.devil;

import com.dorohedoro.hole.devil.DevilContent;
import com.dorohedoro.hole.devil.DevilNetwork;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The Devil Exam on the client: the giant bat, and which players wear horns and a tail. */
public final class DevilClient {
    private DevilClient() {}

    private static final Map<UUID, Integer> LOOKS = new HashMap<>();

    public static void register(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(DevilContent.GIANT_BAT.get(), GiantBatRenderer::new));
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) -> {
            e.registerLayerDefinition(GiantBatModel.LAYER, GiantBatModel::createBodyLayer);
            e.registerLayerDefinition(DevilLookLayer.LAYER, DevilLookLayer::createBodyLayer);
        });
        modBus.addListener((EntityRenderersEvent.AddLayers e) -> {
            for (var skin : e.getSkins()) {
                if (e.getSkin(skin) instanceof PlayerRenderer renderer)
                    renderer.addLayer(new DevilLookLayer(renderer, e.getEntityModels().bakeLayer(DevilLookLayer.LAYER)));
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> LOOKS.clear());
    }

    public static void receive(DevilNetwork.Look look) {
        if (look.look() == 0) LOOKS.remove(look.player());
        else LOOKS.put(look.player(), look.look());
    }

    /** How far this player's horns and tail have grown, 0 to 5. */
    static int growth(UUID player) {
        return LOOKS.getOrDefault(player, 0) & 7;
    }
}
