package com.dorohedoro.hole.client;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModDoors;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import qouteall.imm_ptl.core.render.PortalEntityRenderer;

/** Client-only registration for dimensional doors. */
@EventBusSubscriber(modid = Dorohedoro.MOD_ID, value = Dist.CLIENT)
public final class DoorClient {
    private DoorClient() {}

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModDoors.DOOR_BLOCK_ENTITY.get(), DimensionalDoorRenderer::new);
        event.registerBlockEntityRenderer(ModDoors.GATE_CORE_BLOCK_ENTITY.get(), GateRenderer::new);
        if (!ModDoors.backendPresent()) {
            return;
        }
        // Immersive Portals draws the far side through its own pipeline; this renderer only exists so the entity is valid.
        event.registerEntityRenderer((EntityType) ModDoors.DOOR_PORTAL.get(), (EntityRendererProvider) PortalEntityRenderer::new);
    }
}
