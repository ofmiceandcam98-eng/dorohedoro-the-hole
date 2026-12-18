package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.registry.ModEntities;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-only; do not load model or renderer classes on a dedicated server. */
public final class HoleEntityRenderers {
    private HoleEntityRenderers() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(HoleEntityRenderers::renderers);
        modBus.addListener(HoleEntityRenderers::layers);
        CastMaskModel.register(modBus);
        MilitiaWearables.register(modBus);
        HoleGearModels.register(modBus);
        MilitiaSpearPose.register(modBus);
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SEWER_ROACH.get(), SewerRoachRenderer::new);
        event.registerEntityRenderer(ModEntities.SCRAP_RAT.get(), ScrapRatRenderer::new);
        event.registerEntityRenderer(ModEntities.SEWER_LEECH.get(), SewerLeechRenderer::new);
        event.registerEntityRenderer(ModEntities.GLOW_MOTH.get(), GlowMothRenderer::new);
        event.registerEntityRenderer(ModEntities.SLUDGE_CRAWLER.get(), SludgeCrawlerRenderer::new);
        event.registerEntityRenderer(ModEntities.RUST_EATER_BEETLE.get(), RustEaterBeetleRenderer::new);
        event.registerEntityRenderer(ModEntities.CAVERN_BURROWER.get(), CavernBurrowerRenderer::new);
        event.registerEntityRenderer(ModEntities.SPORE_CRAWLER.get(), SporeCrawlerRenderer::new);
        event.registerEntityRenderer(ModEntities.ASH_SNOWBALL.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.CROSS_EYES.get(), CrossEyesRenderer::new);
        event.registerEntityRenderer(ModEntities.MILITIA.get(), MilitiaRenderer::new);
        event.registerEntityRenderer(ModEntities.EN_GOON.get(), EnGoonRenderer::new);
        event.registerEntityRenderer(ModEntities.TURKEY_DOLL.get(), TurkeyDollRenderer::new);
        ModEntities.CAST.forEach((who, type) -> {
            if (who == com.dorohedoro.hole.entity.CastEntity.Who.KIKURAGE) event.registerEntityRenderer(type.get(), KikurageRenderer::new);
            else if (who == com.dorohedoro.hole.entity.CastEntity.Who.JONSON) event.registerEntityRenderer(type.get(), JonsonRenderer::new);
            else event.registerEntityRenderer(type.get(), ctx -> new CastRenderer(ctx, who));
        });
    }

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SewerRoachModel.LAYER, SewerRoachModel::createBodyLayer);
        event.registerLayerDefinition(ScrapRatModel.LAYER, ScrapRatModel::createBodyLayer);
        event.registerLayerDefinition(SewerLeechModel.LAYER, SewerLeechModel::createBodyLayer);
        event.registerLayerDefinition(GlowMothModel.LAYER, GlowMothModel::createBodyLayer);
        event.registerLayerDefinition(SludgeCrawlerModel.LAYER, SludgeCrawlerModel::createBodyLayer);
        event.registerLayerDefinition(RustEaterBeetleModel.LAYER, RustEaterBeetleModel::createBodyLayer);
        event.registerLayerDefinition(CavernBurrowerModel.LAYER, CavernBurrowerModel::createBodyLayer);
        event.registerLayerDefinition(SporeCrawlerModel.LAYER, SporeCrawlerModel::createBodyLayer);
        event.registerLayerDefinition(CrossEyesRenderer.LAYER, CrossEyesRenderer::createBodyLayer);
        event.registerLayerDefinition(MilitiaRenderer.LAYER, MilitiaRenderer::createBodyLayer);
        // The goons wear player-shaped skins (the militia's old shape, before their suits).
        event.registerLayerDefinition(EnGoonRenderer.LAYER, () -> net.minecraft.client.model.geom.builders.LayerDefinition.create(
                net.minecraft.client.model.PlayerModel.createMesh(net.minecraft.client.model.geom.builders.CubeDeformation.NONE, false), 64, 64));
        event.registerLayerDefinition(CastModel.LAYER, CastModel::createBodyLayer);
        event.registerLayerDefinition(KikurageRenderer.LAYER, KikurageRenderer::createBodyLayer);
        event.registerLayerDefinition(JonsonRenderer.LAYER, JonsonParts::create);
    }
}
