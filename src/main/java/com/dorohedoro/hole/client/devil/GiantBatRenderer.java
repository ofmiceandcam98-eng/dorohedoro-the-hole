package com.dorohedoro.hole.client.devil;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.devil.GiantBatEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public final class GiantBatRenderer extends MobRenderer<GiantBatEntity, GiantBatModel> {
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "textures/entity/giant_bat.png");

    public GiantBatRenderer(EntityRendererProvider.Context context) {
        super(context, new GiantBatModel(context.bakeLayer(GiantBatModel.LAYER)), 0.6F);
    }

    @Override
    public ResourceLocation getTextureLocation(GiantBatEntity bat) {
        return SKIN;
    }

    @Override
    protected void setupRotations(GiantBatEntity bat, PoseStack pose, float age, float bodyYaw, float partialTick, float scale) {
        super.setupRotations(bat, pose, age, bodyYaw, partialTick, scale);
        if (!bat.hanging()) return;
        // Head down, its feet at the beam.
        pose.translate(0, bat.getBbHeight() + 0.06F, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
    }
}
