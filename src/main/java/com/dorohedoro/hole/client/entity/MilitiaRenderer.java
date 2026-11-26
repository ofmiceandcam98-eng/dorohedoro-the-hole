package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.entity.MilitiaMemberEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Hole Militia members on the vanilla player model (wide arms), outer layers included, wearing the skin for their
 * rank and face: {@code textures/entity/militia/<rank>_<face>.png}, made by {@code tools/ui/gen-militia.mjs}.
 */
public final class MilitiaRenderer extends HumanoidMobRenderer<MilitiaMemberEntity, PlayerModel<MilitiaMemberEntity>> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "militia"), "main");
    private static final ResourceLocation[][] SKINS = new ResourceLocation[MilitiaMemberEntity.Rank.values().length][MilitiaMemberEntity.FACES];

    static {
        for (MilitiaMemberEntity.Rank rank : MilitiaMemberEntity.Rank.values()) {
            for (int f = 0; f < MilitiaMemberEntity.FACES; f++) {
                SKINS[rank.ordinal()][f] = ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID,
                        "textures/entity/militia/" + rank.id + "_" + f + ".png");
            }
        }
    }

    public MilitiaRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(LAYER), false), 0.5F);
    }

    public static LayerDefinition createBodyLayer() {
        return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64);
    }

    @Override
    public ResourceLocation getTextureLocation(MilitiaMemberEntity entity) {
        return SKINS[entity.rank().ordinal()][entity.face()];
    }
}
