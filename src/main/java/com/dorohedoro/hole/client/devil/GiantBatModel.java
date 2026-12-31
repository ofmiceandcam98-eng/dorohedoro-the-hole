package com.dorohedoro.hole.client.devil;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.devil.GiantBatEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The giant bat: the vanilla bat's parts and hinges ({@code BatModel}) at a size of its own, with a snout and a ruff the
 * small one has no room for. The wings hinge at the shoulder and again at the wrist, as vanilla's do.
 */
public final class GiantBatModel extends HierarchicalModel<GiantBatEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "giant_bat"), "main");
    private final ModelPart root, body, head, rightWing, leftWing, rightWingTip, leftWingTip, feet;

    public GiantBatModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        body = root.getChild("body");
        head = root.getChild("head");
        rightWing = body.getChild("right_wing");
        leftWing = body.getChild("left_wing");
        rightWingTip = rightWing.getChild("right_wing_tip");
        leftWingTip = leftWing.getChild("left_wing_tip");
        feet = body.getChild("feet");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, 0, -3, 8, 12, 6)
                .texOffs(0, 38).addBox(-5, -1, -4, 10, 4, 8), PartPose.offset(0, 9, 0));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-4.5F, -7, -3.5F, 9, 7, 7)
                .texOffs(0, 32).addBox(-2.5F, -3.5F, -5.5F, 5, 3, 2), PartPose.offset(0, 9, 0));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(36, 0).addBox(-6, -9, 0, 7, 10, 0), PartPose.offset(-2.5F, -5, 0));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(36, 10).addBox(-1, -9, 0, 7, 10, 0), PartPose.offset(2.5F, -5, 0));
        PartDefinition right = body.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(52, 0).addBox(-6, -3, 0, 6, 18, 0), PartPose.offset(-4, 2, 0));
        right.addOrReplaceChild("right_wing_tip", CubeListBuilder.create().texOffs(64, 0).addBox(-16, -3, 0, 16, 20, 0), PartPose.offset(-6, 0, 0));
        PartDefinition left = body.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(52, 18).addBox(0, -3, 0, 6, 18, 0), PartPose.offset(4, 2, 0));
        left.addOrReplaceChild("left_wing_tip", CubeListBuilder.create().texOffs(64, 20).addBox(0, -3, 0, 16, 20, 0), PartPose.offset(6, 0, 0));
        body.addOrReplaceChild("feet", CubeListBuilder.create().texOffs(16, 32).addBox(-3.5F, 0, 0, 7, 3, 0), PartPose.offset(0, 12, 0));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(GiantBatEntity bat, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (bat.hanging()) folded(1.0F, Mth.sin(age * (bat.asleep() ? 0.04F : 0.09F)) * 0.05F);
        else if (bat.isPassenger()) clinging(age);
        else flying(age, headYaw, headPitch);
    }

    /** Wings wrapped round the body, breathing under them. */
    private void folded(float tight, float breath) {
        rightWing.yRot = -(1.25F * tight + breath);
        leftWing.yRot = -rightWing.yRot;
        rightWingTip.yRot = -1.72F * tight;
        leftWingTip.yRot = -rightWingTip.yRot;
        rightWing.z = leftWing.z = 3;
        rightWing.x += 1;
        leftWing.x -= 1;
        head.xRot = 0.15F + breath;
        feet.xRot = -0.1F;
    }

    /** On a back: the wings round the carrier's shoulders, the chin over one of them. */
    private void clinging(float age) {
        float shift = Mth.sin(age * 0.12F) * 0.04F;
        rightWing.yRot = -(0.95F + shift);
        leftWing.yRot = 0.95F + shift;
        rightWingTip.yRot = -(1.05F - shift);
        leftWingTip.yRot = 1.05F - shift;
        body.xRot = 0.12F;
        head.yRot = 0.35F + Mth.sin(age * 0.05F) * 0.25F;
        head.zRot = 0.1F;
        feet.xRot = -0.5F;
    }

    /** A heavy, slow beat; the body hangs forward from the shoulders and rises a little on each downstroke. */
    private void flying(float age, float headYaw, float headPitch) {
        float beat = age * 0.45F, stroke = Mth.cos(beat);
        body.xRot = 0.75F + stroke * 0.07F;
        float bob = -Mth.sin(beat) * 1.4F;
        body.y += bob;
        head.y += bob;
        head.xRot = headPitch * Mth.DEG_TO_RAD + 0.1F;
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        rightWing.yRot = stroke * 0.75F;
        leftWing.yRot = -rightWing.yRot;
        // The wrist follows the shoulder late, as a real wing's does.
        rightWingTip.yRot = Mth.cos(beat - 0.9F) * 0.6F;
        leftWingTip.yRot = -rightWingTip.yRot;
        feet.xRot = 0.5F + stroke * 0.1F;
    }
}
