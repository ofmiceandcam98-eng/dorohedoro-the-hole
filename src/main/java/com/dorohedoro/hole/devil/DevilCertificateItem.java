package com.dorohedoro.hole.devil;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

/**
 * The certificate a graduate gets [CANON]. Read it aloud (use it) to put the devil form away under a sorcerer's face, or
 * to take it up again. It does nothing for anyone who is not a Devil, and nothing for one whom Chidaruma has stripped.
 */
public final class DevilCertificateItem extends Item {
    public DevilCertificateItem(Properties properties) {
        super(properties);
    }

    static ItemStack madeOutTo(ServerPlayer graduate) {
        ItemStack stack = new ItemStack(DevilContent.CERTIFICATE.get());
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("item.dorohedoro.devil_certificate.to", graduate.getGameProfile().getName())
                        .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false)))));
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(held);
        if (player instanceof ServerPlayer p && DevilForm.toggleGuise(p)) player.getCooldowns().addCooldown(this, DevilRules.GUISE_COOLDOWN);
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.dorohedoro.devil_certificate.hint").withStyle(ChatFormatting.GRAY));
    }
}
