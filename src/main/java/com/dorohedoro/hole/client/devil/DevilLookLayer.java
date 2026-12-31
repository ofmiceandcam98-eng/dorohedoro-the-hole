package com.dorohedoro.hole.client.devil;

import com.dorohedoro.hole.Dorohedoro;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * A candidate's horns and tail, longer with every step of the ten days, and a Devil's at full length. They sit on the
 * player's own head and body and move with them.
 *
 * <p>The texture is the goat's horn redrawn in dark horn, in the same place on the sheet; one strip covers both.
 */
public final class DevilLookLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "devil_look"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "textures/entity/devil_look.png");
    /** The horn on the sheet: two wide, two deep, seven tall. Its corners are clear above V + 2, so thin parts start there. */
    private static final int U = 12, V = 55;
    /** By growth step: how long each horn's root and its upswept tip are, and how many joints the tail has. */
    private static final int[] ROOT = {0, 1, 2, 3, 4, 4}, TIP = {0, 0, 0, 1, 2, 4}, JOINTS = {0, 1, 2, 3, 4, 5};
    private static final int TAIL = 5;

    private final ModelPart[] horns = new ModelPart[ROOT.length];
    private final ModelPart head, body;
    private final ModelPart[] tail = new ModelPart[TAIL];

    public DevilLookLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, ModelPart root) {
        super(parent);
        head = root.getChild("head");
        body = root.getChild("body");
        for (int i = 1; i < horns.length; i++) horns[i] = head.getChild("step_" + i);
        ModelPart joint = body;
        for (int i = 0; i < TAIL; i++) tail[i] = joint = joint.getChild("tail_" + i);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 1; i < ROOT.length; i++) {
            PartDefinition step = head.addOrReplaceChild("step_" + i, CubeListBuilder.create(), PartPose.ZERO);
            for (int side : new int[]{-1, 1}) {
                String name = side < 0 ? "right" : "left";
                // Out from the brow, then up.
                PartDefinition horn = step.addOrReplaceChild(name, CubeListBuilder.create().texOffs(U, V).addBox(-1, -ROOT[i], -1, 2, ROOT[i], 2),
                        PartPose.offsetAndRotation(side * 2.8F, -7.4F, -1.5F, -0.15F, 0, side * 0.6F));
                if (TIP[i] > 0) horn.addOrReplaceChild(name + "_tip", CubeListBuilder.create().texOffs(U, V + 2).addBox(-0.5F, -TIP[i], -0.5F, 1, TIP[i], 1),
                        PartPose.offsetAndRotation(0, -ROOT[i] + 0.3F, 0, -0.1F, 0, side * -0.65F));
            }
        }
        PartDefinition joint = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < TAIL; i++) {
            boolean last = i == TAIL - 1;
            CubeListBuilder cube = CubeListBuilder.create();
            if (i < 2) cube.texOffs(U, V).addBox(-1, 0, -1, 2, 5, 2);
            else if (!last) cube.texOffs(U, V + 2).addBox(-0.5F, 0, -0.5F, 1, 5, 1);
            // The spade at the end.
            else cube.texOffs(U, V + 2).addBox(-1.5F, 0, -0.5F, 3, 3, 1).texOffs(U, V + 2).addBox(-0.5F, 3, -0.5F, 1, 1, 1);
            joint = joint.addOrReplaceChild("tail_" + i, cube, i == 0 ? PartPose.offset(0, 10.5F, 2) : PartPose.offset(0, 4.7F, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float age, float yaw, float pitch) {
        int growth = DevilClient.growth(player.getUUID());
        if (growth <= 0 || player.isInvisible()) return;
        growth = Math.min(growth, ROOT.length - 1);
        VertexConsumer sink = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
        head.copyFrom(getParentModel().head);
        for (int i = 1; i < horns.length; i++) horns[i].visible = i == growth;
        head.render(pose, sink, light, overlay);

        body.copyFrom(getParentModel().body);
        float run = Mth.clamp(limbSwingAmount, 0, 1);
        for (int i = 0; i < TAIL; i++) {
            tail[i].visible = i < JOINTS[growth];
            // Out from the body at the root, curling up toward the end, streaming out behind at a run; a slow sway along it.
            tail[i].xRot = i == 0 ? 0.65F + run * 0.45F + (player.isCrouching() ? 0.35F : 0) : i < 3 ? 0.12F - run * 0.1F : 0.75F;
            tail[i].zRot = Mth.sin(age * 0.08F - i * 0.7F) * (0.05F + 0.04F * i) + Mth.cos(limbSwing * 0.6662F - i * 0.5F) * 0.12F * run;
        }
        body.render(pose, sink, light, overlay);
    }
}
