package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.entity.CastEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * One character of the cast on {@link CastModel}, scaled to their canon height, wearing
 * {@code textures/entity/cast/<id>.png} (Hell's lesser Devils: {@code devil_<look>.png}); characters whose eyes shine in
 * the dark get their eyes drawn again full bright from {@code <skin>_eyes.png}.
 */
public final class CastRenderer extends HumanoidMobRenderer<CastEntity, CastModel> {
    private final CastEntity.Who who;

    public CastRenderer(EntityRendererProvider.Context context, CastEntity.Who who) {
        super(context, new CastModel(context.bakeLayer(CastModel.LAYER)), 0.5F * who.scale);
        this.who = who;
        if (who.glowingEyes()) addLayer(new Eyes(this));
    }

    static String skin(CastEntity e) {
        return e.who == CastEntity.Who.DEVIL ? "devil_" + e.look() : e.who.id;
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "textures/entity/cast/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(CastEntity entity) {
        return tex(skin(entity));
    }

    @Override
    protected void scale(CastEntity entity, PoseStack pose, float partialTick) {
        pose.scale(who.scale, who.scale, who.scale);
    }

    private static final class Eyes extends RenderLayer<CastEntity, CastModel> {
        Eyes(RenderLayerParent<CastEntity, CastModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, CastEntity e, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(tex(skin(e) + "_eyes"))), 0xF00000, OverlayTexture.NO_OVERLAY);
        }
    }
}
