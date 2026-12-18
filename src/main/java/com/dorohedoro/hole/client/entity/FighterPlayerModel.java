package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.entity.fight.Fighter;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;

/** The vanilla player model, walking and fighting as {@link FightPoses} has it: the En goons, the Cross-Eyes, Turkey's dolls. */
public class FighterPlayerModel<T extends LivingEntity & Fighter> extends PlayerModel<T> {
    public FighterPlayerModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        FightPoses.pose(this, entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
    }
}
