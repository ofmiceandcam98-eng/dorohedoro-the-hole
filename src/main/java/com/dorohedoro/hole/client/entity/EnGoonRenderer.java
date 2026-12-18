package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.entity.EnGoonEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * The En Family's goons on the vanilla player model (wide arms), wearing the skin for their role and face:
 * {@code textures/entity/en_goon/<role>_<face>.png}, made by {@code tools/ui/gen-en-goons.mjs}.
 */
public final class EnGoonRenderer extends HumanoidMobRenderer<EnGoonEntity, PlayerModel<EnGoonEntity>> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "en_goon"), "main");
    private static final ResourceLocation[][] SKINS = new ResourceLocation[EnGoonEntity.Role.values().length][EnGoonEntity.FACES];

    static {
        for (EnGoonEntity.Role role : EnGoonEntity.Role.values())
            for (int f = 0; f < EnGoonEntity.FACES; f++)
                SKINS[role.ordinal()][f] = ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID,
                        "textures/entity/en_goon/" + role.id + "_" + f + ".png");
    }

    public EnGoonRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(LAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(EnGoonEntity entity) {
        return SKINS[entity.role().ordinal()][entity.face()];
    }
}
