package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.entity.CastEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The cast's model: the vanilla player model (wide arms) with every character's extra parts on it
 * ({@link CastParts}, generated), of which each character shows only its own groups. The wings beat slowly and the
 * tails sway. Their walking and fighting are {@link FightPoses}'.
 */
public final class CastModel extends PlayerModel<CastEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "cast"), "main");

    private final Map<String, List<ModelPart>> groups = new HashMap<>();
    private final ModelPart wingR, wingL, tail, robe;
    private final float wingRYaw, wingLYaw, tailPitch;

    public CastModel(ModelPart root) {
        super(root, false);
        for (String[] t : CastParts.TOP) groups.computeIfAbsent(t[0], k -> new ArrayList<>()).add(root.getChild(t[1]).getChild(t[2]));
        ModelPart body = root.getChild("body");
        wingR = body.getChild("x_wing_r");
        wingL = body.getChild("x_wing_l");
        tail = body.getChild("x_tail");
        robe = body.getChild("x_robe");
        wingRYaw = wingR.yRot;
        wingLYaw = wingL.yRot;
        tailPitch = tail.xRot;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        CastParts.add(mesh.getRoot());
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(CastEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        for (Map.Entry<String, List<ModelPart>> e : groups.entrySet()) {
            boolean shown = entity.who.groups.contains(e.getKey());
            for (ModelPart p : e.getValue()) p.visible = shown;
        }
        float beat = Mth.sin(ageInTicks * 0.09F) * 0.18F;
        wingR.yRot = wingRYaw + beat;
        wingL.yRot = wingLYaw - beat;
        tail.yRot = Mth.sin(ageInTicks * 0.11F) * 0.35F;
        tail.xRot = tailPitch + Mth.cos(limbSwing * 0.6F) * 0.15F * limbSwingAmount;
        boolean robed = entity.who.groups.contains("robe");
        // Short steps under a long robe, so the legs stay inside it.
        FightPoses.pose(this, entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, robed ? 0.7F : 1F);
        if (robed) FightPoses.hangFromHips(this, robe);
    }
}
