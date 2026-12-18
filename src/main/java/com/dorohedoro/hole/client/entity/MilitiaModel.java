package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.entity.MilitiaMemberEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import com.dorohedoro.hole.registry.ModItems;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * The Hole Militia in their suits, as the manga draws them [CANON: the Militia panel]: a body a size up from a man's
 * under a rounded cowl, a boxy helmet with a box on its crown and a respirator before the mouth, two hoses from under
 * the helmet down the chest. Humanoid parts, so they walk, swing and hold like any humanoid; whole-pixel cubes on a
 * 128x64 sheet drawn by {@code tools/art/author_militia.py}, whose offsets these must match.
 */
public final class MilitiaModel extends HumanoidModel<MilitiaMemberEntity> {
    public MilitiaModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = suit();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(32, 19)
                .addBox(-4.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 19).mirror()
                .addBox(0.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(48, 19)
                .addBox(-2.0F, 0.0F, -2.5F, 4.0F, 12.0F, 5.0F), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(48, 19).mirror()
                .addBox(-2.0F, 0.0F, -2.5F, 4.0F, 12.0F, 5.0F), PartPose.offset(1.9F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /**
     * The suit worn as armour ({@link MilitiaWearables}): the same helmet, body, cowl and hoses, over a player's head and
     * body; the sleeves stand just off a player's arms (wide or slim) where they hang. The legs are the trousers' (vanilla
     * leggings), so here they are empty.
     */
    public static LayerDefinition createArmorLayer() {
        MeshDefinition mesh = suit();
        PartDefinition root = mesh.getRoot();
        CubeDeformation sleeve = new CubeDeformation(0.4F);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(32, 19)
                .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, sleeve), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 19).mirror()
                .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, sleeve), PartPose.offset(5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** The helmet, its crown box and respirator; the body, its cowl and hoses. The arms and legs are the caller's. */
    private static MeshDefinition suit() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-5.0F, -9.0F, -5.0F, 10.0F, 9.0F, 10.0F), PartPose.ZERO);
        head.addOrReplaceChild("crown_box", CubeListBuilder.create().texOffs(40, 0)
                .addBox(-3.0F, -11.0F, -3.0F, 6.0F, 2.0F, 5.0F), PartPose.ZERO);
        head.addOrReplaceChild("respirator", CubeListBuilder.create().texOffs(40, 7)
                .addBox(-2.0F, -4.0F, -7.0F, 4.0F, 3.0F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 19)
                .addBox(-5.0F, 0.0F, -3.0F, 10.0F, 12.0F, 6.0F), PartPose.ZERO);
        body.addOrReplaceChild("cowl", CubeListBuilder.create().texOffs(64, 0)
                .addBox(-6.0F, -1.0F, -4.0F, 12.0F, 4.0F, 8.0F), PartPose.ZERO);
        body.addOrReplaceChild("right_hose", CubeListBuilder.create().texOffs(66, 19)
                .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offset(-4.0F, 0.0F, -4.5F));
        body.addOrReplaceChild("left_hose", CubeListBuilder.create().texOffs(66, 19).mirror()
                .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offset(4.0F, 0.0F, -4.5F));
        return mesh;
    }

    /** The spear arm's pitch in the guard; the spear's "lowered" item model is tilted by as much to lie level. */
    public static final float GUARD = -0.9F;

    /**
     * In a fight a member stands bladed behind the spear: the shoulders turned so the off side leads, the spear level at
     * the hip and angled across the body, tip forward, the leading hand forward on the shaft. Each blow is a stab: both
     * hands drive the shaft forward and back while the shoulders square into it (vanilla's overhead swing would chop
     * with an upright pole). The angles are fitted so the leading hand lands on the shaft a hand's width ahead.
     */
    @Override
    public void setupAnim(MilitiaMemberEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (!entity.isAggressive() || !entity.getMainHandItem().is(ModItems.MILITIA_SPEAR.get())) return;
        boolean right = entity.getMainArm() == HumanoidArm.RIGHT;
        ModelPart spear = right ? rightArm : leftArm, steady = right ? leftArm : rightArm;
        float thrust = attackTime > 0.0F ? Mth.sin(attackTime * Mth.PI) : 0.0F;
        float side = right ? 1.0F : -1.0F;
        float turn = (0.5F - 0.3F * thrust) * side;
        body.yRot = turn;
        rightArm.x = -Mth.cos(turn) * 5.0F;
        rightArm.z = Mth.sin(turn) * 5.0F - 5.0F * thrust;
        leftArm.x = Mth.cos(turn) * 5.0F;
        leftArm.z = -Mth.sin(turn) * 5.0F - 5.0F * thrust;
        spear.xRot = GUARD;
        spear.yRot = -0.3F * side;
        spear.zRot = 0.0F;
        steady.xRot = -0.93F;
        steady.yRot = 0.69F * side;
        steady.zRot = 0.0F;
    }

    /** The arms stand a pixel further out than a player's (the suit is wider): the held item follows the hand. */
    @Override
    public void translateToHand(HumanoidArm side, PoseStack pose) {
        super.translateToHand(side, pose);
        pose.translate((side == HumanoidArm.RIGHT ? -1.0F : 1.0F) / 16.0F, 0.0F, 0.0F);
    }
}
