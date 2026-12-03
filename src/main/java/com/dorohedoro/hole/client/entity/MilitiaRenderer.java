package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.entity.MilitiaMemberEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Hole Militia members in their suits ({@link MilitiaModel}), wearing the skin for their rank and face, each with its
 * own chest number: {@code textures/entity/militia/<rank>_<face>.png}, drawn by {@code tools/art/author_militia.py}.
 */
public final class MilitiaRenderer extends HumanoidMobRenderer<MilitiaMemberEntity, MilitiaModel> {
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
        super(context, new MilitiaModel(context.bakeLayer(LAYER)), 0.6F);
    }

    public static LayerDefinition createBodyLayer() {
        return MilitiaModel.createBodyLayer();
    }

    @Override
    public ResourceLocation getTextureLocation(MilitiaMemberEntity entity) {
        return SKINS[entity.rank().ordinal()][entity.face()];
    }
}
