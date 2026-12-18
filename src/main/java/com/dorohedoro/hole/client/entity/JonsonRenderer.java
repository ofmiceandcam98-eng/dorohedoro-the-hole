package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.entity.CastEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Jonson [CANON: Professor Kasukabe's assistant, a Hole sewer cockroach grown to 268 cm on the smoke in the waste water;
 * upright on his hind legs, a grey oval shell, two pairs of spiked arms, a glossy black head over a mouth of human teeth,
 * ripped red high-tops]. Life size; the model and its UVs come from {@code tools/ui/gen-cast.mjs} ({@link JonsonParts}).
 */
public final class JonsonRenderer extends MobRenderer<CastEntity, JonsonRenderer.Model> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "jonson"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "textures/entity/cast/jonson.png");

    public JonsonRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(LAYER)), 0.8F);
    }

    @Override
    public ResourceLocation getTextureLocation(CastEntity entity) {
        return TEXTURE;
    }

    public static final class Model extends HierarchicalModel<CastEntity> {
        private final ModelPart root, body, head, legR, legL, armAR, armAL, armBR, armBL, foreAR, foreAL, foreBR, foreBL;
        private final float armARz, armALz, armBRz, armBLz, foreARz, foreALz, foreBRz, foreBLz, armAx, foreAx, headX;

        public Model(ModelPart root) {
            this.root = root;
            body = root.getChild("body");
            head = body.getChild("head");
            legR = root.getChild("leg_r");
            legL = root.getChild("leg_l");
            armAR = body.getChild("arm_a_r");
            armAL = body.getChild("arm_a_l");
            armBR = body.getChild("arm_b_r");
            armBL = body.getChild("arm_b_l");
            foreAR = armAR.getChild("arm_a_r_fore");
            foreAL = armAL.getChild("arm_a_l_fore");
            foreBR = armBR.getChild("arm_b_r_fore");
            foreBL = armBL.getChild("arm_b_l_fore");
            armARz = armAR.zRot;
            armALz = armAL.zRot;
            armBRz = armBR.zRot;
            armBLz = armBL.zRot;
            foreARz = foreAR.zRot;
            foreALz = foreAL.zRot;
            foreBRz = foreBR.zRot;
            foreBLz = foreBL.zRot;
            armAx = armAR.xRot;
            foreAx = foreAR.xRot;
            headX = head.xRot;
        }

        @Override
        public ModelPart root() {
            return root;
        }

        /**
         * His bite ({@code entity.fight}): he rears back through the wind-up, snaps forward as it lands, and settles;
         * negative is reared back, 1 full reach.
         */
        private static float bite(CastEntity e, float age) {
            com.dorohedoro.hole.entity.fight.FightAnim f = e.fight();
            com.dorohedoro.hole.entity.fight.Move m = f.move();
            if (m.kind != com.dorohedoro.hole.entity.fight.Move.Kind.STRIKE) return 0F;
            float p = f.progress(Mth.clamp(age - e.tickCount, 0F, 1F)), i = f.impactShare(m), w = Math.max(0.05F, i - 0.1F);
            if (p < w) return -0.35F * p / w;
            if (p < i) return Mth.lerp((p - w) / (i - w), -0.35F, 0.9F);
            return 0.9F * (1F - (p - i) / (1F - i));
        }

        @Override
        public void setupAnim(CastEntity e, float limbSwing, float amount, float age, float yaw, float pitch) {
            head.yRot = yaw * Mth.DEG_TO_RAD * 0.6F;
            head.xRot = headX + pitch * Mth.DEG_TO_RAD * 0.6F + Math.max(0F, bite(e, age)) * 0.5F;
            // A heavy, bow-legged waddle: the legs swing, the shell rocks from side to side.
            float walk = limbSwing * 0.5F;
            legR.xRot = Mth.cos(walk) * 0.9F * amount;
            legL.xRot = Mth.cos(walk + Mth.PI) * 0.9F * amount;
            body.zRot = Mth.cos(walk) * 0.06F * amount;
            // The arms never quite hold still, as an insect's don't; they reach when he walks or attacks.
            float twitch = Mth.sin(age * 0.18F) * 0.08F;
            float reach = bite(e, age);
            // The top pair strike forward and up when he attacks.
            armAR.zRot = armARz + twitch;
            armAL.zRot = armALz - twitch;
            armAR.xRot = armAL.xRot = armAx - reach + Mth.cos(walk) * 0.1F * amount;
            armBR.zRot = armBRz - twitch * 0.7F + Mth.cos(walk) * 0.15F * amount;
            armBL.zRot = armBLz + twitch * 0.7F + Mth.cos(walk) * 0.15F * amount;
            foreAR.zRot = foreARz + Mth.sin(age * 0.23F + 1F) * 0.1F;
            foreAL.zRot = foreALz - Mth.sin(age * 0.23F + 2F) * 0.1F;
            foreAR.xRot = foreAL.xRot = foreAx - reach * 0.8F;
            foreBR.zRot = foreBRz + Mth.sin(age * 0.2F + 3F) * 0.1F;
            foreBL.zRot = foreBLz - Mth.sin(age * 0.2F + 4F) * 0.1F;
        }
    }
}
