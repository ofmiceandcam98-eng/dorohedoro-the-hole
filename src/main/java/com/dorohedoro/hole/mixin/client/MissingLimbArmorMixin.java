package com.dorohedoro.hole.mixin.client;

import com.dorohedoro.hole.client.magic.SeveredLimbClient;
import com.dorohedoro.hole.magic.OtherMagicMechanics;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Armor is drawn with its own model, so hiding a severed limb on the player model alone left leggings, boots or a
 * chestplate sleeve standing in for the lost limb: in multiplayer a one-legged player still showed two legs. After
 * vanilla picks which armor parts to show, this hides those belonging to the missing limbs.
 */
@Mixin(HumanoidArmorLayer.class)
public abstract class MissingLimbArmorMixin {
    @Inject(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;"
            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/HumanoidArmorLayer;"
                    + "setPartVisibility(Lnet/minecraft/client/model/HumanoidModel;Lnet/minecraft/world/entity/EquipmentSlot;)V",
                    shift = At.Shift.AFTER))
    private void dorohedoro$hideSeveredArmor(PoseStack pose, MultiBufferSource buffers, LivingEntity entity, EquipmentSlot slot,
            int light, HumanoidModel<?> model, float a, float b, float c, float d, float e, float f, CallbackInfo ci) {
        if (!(entity instanceof Player)) return;
        int mask = SeveredLimbClient.missing(entity.getId());
        if (mask == 0) return;
        if ((mask & OtherMagicMechanics.LEFT_ARM) != 0) model.leftArm.visible = false;
        if ((mask & OtherMagicMechanics.RIGHT_ARM) != 0) model.rightArm.visible = false;
        if ((mask & OtherMagicMechanics.LEFT_LEG) != 0) model.leftLeg.visible = false;
        if ((mask & OtherMagicMechanics.RIGHT_LEG) != 0) model.rightLeg.visible = false;
    }
}
