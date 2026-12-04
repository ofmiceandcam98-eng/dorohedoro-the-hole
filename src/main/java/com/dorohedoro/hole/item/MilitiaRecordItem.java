package com.dorohedoro.hole.item;

import com.dorohedoro.hole.militia.MilitiaRecords;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** One of the old militia's records ({@link MilitiaRecords}): named for its title, read like a book when used. */
public final class MilitiaRecordItem extends Item {
    public MilitiaRecordItem(Properties props) { super(props); }

    @Override
    public Component getName(ItemStack stack) {
        int n = MilitiaRecords.number(stack);
        return n == 0 ? super.getName(stack) : Component.translatable("item.dorohedoro.militia_record.titled", MilitiaRecords.title(n));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int n = MilitiaRecords.number(stack);
        if (n == 0) return;
        tooltip.add(Component.translatable("item.dorohedoro.militia_record.number", n, MilitiaRecords.COUNT).withStyle(ChatFormatting.GRAY));
        tooltip.add(MilitiaRecords.author(n).copy().withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("item.dorohedoro.militia_record.hint").withStyle(ChatFormatting.DARK_AQUA));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int n = MilitiaRecords.number(stack);
        if (n == 0) return InteractionResultHolder.pass(stack);
        if (level.isClientSide) com.dorohedoro.hole.client.MilitiaRecordReader.open(n);
        player.playSound(SoundEvents.BOOK_PAGE_TURN, 1.0F, 1.0F);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
