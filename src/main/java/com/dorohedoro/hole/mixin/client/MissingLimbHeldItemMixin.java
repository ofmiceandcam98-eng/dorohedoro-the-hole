package com.dorohedoro.hole.mixin.client;

import com.dorohedoro.hole.client.magic.SeveredLimbClient;
import com.dorohedoro.hole.magic.OtherMagicMechanics;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player without an arm draws no item floating where that hand would be. */
@Mixin(ItemInHandLayer.class)
public abstract class MissingLimbHeldItemMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void dorohedoro$noItemInSeveredHand(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm,
            PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (!(entity instanceof Player)) return;
        int limb = arm == HumanoidArm.LEFT ? OtherMagicMechanics.LEFT_ARM : OtherMagicMechanics.RIGHT_ARM;
        if ((SeveredLimbClient.missing(entity.getId()) & limb) != 0) ci.cancel();
    }
}
