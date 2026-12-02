package com.dorohedoro.hole.item;

import com.dorohedoro.hole.magic.LimbReattachmentService;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Needle, thread and salve: sews a recovered severed limb back on, so nobody depends on finding a Healing sorcerer.
 * Use it (hold use for three seconds) to sew your own limb back on, or right-click a crouching patient to do theirs.
 * Either way it needs the patient's own current severed limb, and the kit is used up.
 */
public final class SurgicalReattachmentKitItem extends Item {
    private static final int SEW_TICKS = 60;

    public SurgicalReattachmentKitItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player)) return InteractionResult.PASS;
        if (user.level().isClientSide) return InteractionResult.SUCCESS;
        if (!(user instanceof ServerPlayer medic) || !(target instanceof ServerPlayer patient)) return InteractionResult.FAIL;
        return LimbReattachmentService.attempt(medic, patient, stack, hand)
            ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) { return SEW_TICKS; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BRUSH; }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) LimbReattachmentService.selfAttempt(player, stack);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Sews a severed limb back on.").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Hold use: sew your own limb on.").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.literal("Use on a crouching player: theirs.").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.literal("Needs the limb itself, in your inventory.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
