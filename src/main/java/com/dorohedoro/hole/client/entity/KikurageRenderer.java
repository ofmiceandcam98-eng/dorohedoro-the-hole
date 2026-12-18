package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.entity.CastEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Kikurage [CANON: a small pink chimeric creature with long fluffy ears, cloven hind legs and stumpy forelegs, tiny
 * black horns, a Devil's tail, the long tongue hanging out, and a red stitched mask with holes for the horns]. The UVs
 * match {@code tools/ui/gen-cast.mjs}'s Kikurage sheet.
 */
public final class KikurageRenderer extends MobRenderer<CastEntity, KikurageRenderer.Model> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "kikurage"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "textures/entity/cast/kikurage.png");

    public KikurageRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(LAYER)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(CastEntity entity) {
        return TEXTURE;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        float d = Mth.DEG_TO_RAD;
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -3, -5, 6, 5, 10), PartPose.offset(0, 17, 0));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 16).addBox(-3, -5, -5, 6, 6, 5), PartPose.offset(0, 16, -5));
        head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(22, 16).addBox(-1, 0, -1, 2, 7, 2), PartPose.offsetAndRotation(-2.6F, -4.5F, -2, 0, 0, 38 * d));
        head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(22, 16).mirror().addBox(-1, 0, -1, 2, 7, 2), PartPose.offsetAndRotation(2.6F, -4.5F, -2, 0, 0, -38 * d));
        head.addOrReplaceChild("horn_r", CubeListBuilder.create().texOffs(30, 16).addBox(-0.5F, -2, -0.5F, 1, 2, 1), PartPose.offsetAndRotation(-1.4F, -5, -3.5F, 0, 0, -12 * d));
        head.addOrReplaceChild("horn_l", CubeListBuilder.create().texOffs(30, 16).addBox(-0.5F, -2, -0.5F, 1, 2, 1), PartPose.offsetAndRotation(1.4F, -5, -3.5F, 0, 0, 12 * d));
        head.addOrReplaceChild("tongue", CubeListBuilder.create().texOffs(34, 16).addBox(-0.5F, 0, -0.5F, 1, 3, 1), PartPose.offsetAndRotation(0.8F, -0.5F, -5.2F, -25 * d, 0, 0));
        root.addOrReplaceChild("leg_fr", CubeListBuilder.create().texOffs(40, 16).addBox(-1, 0, -1, 2, 5, 2), PartPose.offset(-2, 19, -3.5F));
        root.addOrReplaceChild("leg_fl", CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1, 0, -1, 2, 5, 2), PartPose.offset(2, 19, -3.5F));
        root.addOrReplaceChild("leg_hr", CubeListBuilder.create().texOffs(48, 16).addBox(-1, 0, -1, 2, 5, 2), PartPose.offset(-2, 19, 3.5F));
        root.addOrReplaceChild("leg_hl", CubeListBuilder.create().texOffs(48, 16).mirror().addBox(-1, 0, -1, 2, 5, 2), PartPose.offset(2, 19, 3.5F));
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 32).addBox(-0.5F, -0.5F, 0, 1, 1, 5), PartPose.offsetAndRotation(0, 15, 5, 40 * d, 0, 0));
        tail.addOrReplaceChild("spade", CubeListBuilder.create().texOffs(12, 32).addBox(-1.5F, -0.5F, 0, 3, 1, 2), PartPose.offset(0, 0, 5));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static final class Model extends HierarchicalModel<CastEntity> {
        private final ModelPart root, head, legFr, legFl, legHr, legHl, tail, earR, earL;

        public Model(ModelPart root) {
            this.root = root;
            head = root.getChild("head");
            legFr = root.getChild("leg_fr");
            legFl = root.getChild("leg_fl");
            legHr = root.getChild("leg_hr");
            legHl = root.getChild("leg_hl");
            tail = root.getChild("tail");
            earR = head.getChild("ear_r");
            earL = head.getChild("ear_l");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(CastEntity e, float limbSwing, float amount, float age, float yaw, float pitch) {
            head.yRot = yaw * Mth.DEG_TO_RAD;
            head.xRot = pitch * Mth.DEG_TO_RAD;
            float s = Mth.cos(limbSwing * 1.1F) * 1.2F * amount;
            legFr.xRot = s;
            legHl.xRot = s;
            legFl.xRot = -s;
            legHr.xRot = -s;
            tail.yRot = Mth.sin(age * 0.4F) * 0.5F;
            // Frightened, its collar fires [CANON]: it shudders.
            if (e.fight().move() == com.dorohedoro.hole.entity.fight.Move.BLADES) head.zRot = Mth.sin(age * 3.1F) * 0.25F;
            else head.zRot = 0F;
            earR.zRot = 38 * Mth.DEG_TO_RAD + Mth.sin(age * 0.1F) * 0.08F + s * 0.2F;
            earL.zRot = -earR.zRot;
        }
    }
}
