package com.dorohedoro.hole.client;

import com.dorohedoro.hole.item.FryingPanItem;
import com.dorohedoro.hole.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * A frying pan shakes slightly in the hand while something fries in it: a short push and pull, as a cook keeps the food
 * moving, with a little tilt. In the first person the pan moves and the hand stays where it holds any item; in the third
 * the arm is held out over the heat and moves with it. Movement only.
 */
public final class PanShake {
    private PanShake() {}

    /** The third-person pose, added to vanilla's arm poses by {@code META-INF/enumextensions.json}. */
    public static final EnumProxy<HumanoidModel.ArmPose> ARM_POSE =
            new EnumProxy<>(HumanoidModel.ArmPose.class, false, (IArmPoseTransformer) PanShake::poseArm);

    /** One push and pull takes this many ticks. */
    private static final float PERIOD = 6.0F;
    /** Ticks over which the shake grows at the start and dies away at the end, so the pan never jumps. */
    private static final float EASE = 5.0F;

    public static void register(IEventBus modBus) {
        modBus.addListener(PanShake::extensions);
    }

    private static void extensions(RegisterClientExtensionsEvent event) {
        List<Item> pans = new ArrayList<>();
        ModItems.FRYING_PANS.all().forEach(pan -> pans.add(pan.get()));
        event.registerItem(new IClientItemExtensions() {
            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                                   float partialTick, float equip, float swing) {
                InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                if (!frying(player, hand, stack)) return false;
                float used = usedTicks(player, partialTick);
                int side = arm == HumanoidArm.RIGHT ? 1 : -1;
                float strength = strength(used), push = push(used), tilt = tilt(used);
                // Where vanilla holds any item (ItemInHandRenderer.applyItemArmTransform), then the shake.
                pose.translate(side * 0.56F, -0.52F + equip * -0.6F, -0.72F);
                pose.translate(side * tilt * strength * 0.004F, Math.abs(push) * strength * 0.008F, push * strength * 0.022F);
                pose.mulPose(Axis.XP.rotationDegrees(push * strength * 1.6F));
                pose.mulPose(Axis.ZP.rotationDegrees(side * tilt * strength * 1.2F));
                return true;
            }

            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return frying(entity, hand, stack) ? ARM_POSE.getValue() : null;
            }
        }, pans.toArray(Item[]::new));
    }

    /** The arm held out over the heat, shaking from the shoulder. */
    private static void poseArm(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float used = usedTicks(entity, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true));
        part.xRot = part.xRot * 0.5F - Mth.PI / 5.0F + push(used) * strength(used) * 0.045F;
        part.yRot = side * tilt(used) * strength(used) * 0.02F;
    }

    /** True while the pan in this hand has something frying in it (it can only be used with food to fry, over heat). */
    private static boolean frying(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return stack.getItem() instanceof FryingPanItem && entity.isUsingItem() && entity.getUsedItemHand() == hand
                && entity.getUseItemRemainingTicks() > 0;
    }

    /** How long the pan in use has been frying, in ticks. */
    private static float usedTicks(LivingEntity entity, float partialTick) {
        return FryingPanItem.USE_TICKS - entity.getUseItemRemainingTicks() + partialTick;
    }

    private static float strength(float used) {
        return Mth.clamp(Math.min(used, FryingPanItem.USE_TICKS - used) / EASE, 0.0F, 1.0F);
    }

    private static float push(float used) {
        return Mth.sin(used * Mth.TWO_PI / PERIOD);
    }

    /** The sideways tilt runs a little slower than the push, so no two shakes are quite the same. */
    private static float tilt(float used) {
        return Mth.sin(used * Mth.TWO_PI / (PERIOD * 1.45F));
    }
}
