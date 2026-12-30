package com.dorohedoro.hole.item;

import com.dorohedoro.hole.character.MagicType;
import com.dorohedoro.hole.magic.SmokeEngine;
import com.dorohedoro.hole.magic.SmokeSkill;
import com.dorohedoro.hole.registry.ModComponents;
import com.dorohedoro.hole.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The smoke canister [AU, from the crafting seed: "smoke flask, iron, rare reagent; advanced store/trade magic"].
 * Smoke can be bottled and traded [CANON]. A flask holds one charge; a canister, sealed with refined smoke, holds
 * {@link #CHARGES}. A sorcerer sneaks and uses it to fill it with their own smoke, {@link #FILL} a charge as a flask
 * takes (through {@link SmokeEngine#captureSmoke}, so only their own kind, and never more than they have). Anyone uses
 * it to release a charge, the same sample a flask of that smoke releases ({@link SmokeEngine#releaseBottledSmoke}), and
 * can release the next as soon as a sorcerer could cast it again (the sample's own cooldown) rather than a flask's five
 * seconds. Emptied, it stays a canister to fill again. The empty one ({@code smoke_canister}) has no kind; once filled
 * it becomes that smoke's canister, like the flasks.
 */
public final class SmokeCanisterItem extends Item {
    public static final int CHARGES = 4;
    /** Smoke a charge takes, as a flask's. */
    public static final int FILL = 25;
    private static final String KEY = "item.dorohedoro.smoke_canister.";
    private final @Nullable MagicType type;

    public SmokeCanisterItem(@Nullable MagicType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    /** The smoke inside, or null for an empty canister. */
    public @Nullable MagicType type() {
        return type;
    }

    /** A kind added without its own lang line still reads "<Kind> Smoke Canister" rather than its key. */
    @Override
    public Component getName(ItemStack stack) {
        if (type == null) return super.getName(stack);
        return Component.translatableWithFallback(getDescriptionId(stack), type.display() + " Smoke Canister");
    }

    /** Charges left: none in an empty canister, a full four in a filled one that does not say. */
    public static int charges(ItemStack stack) {
        if (!(stack.getItem() instanceof SmokeCanisterItem canister) || canister.type == null) return 0;
        return stack.getOrDefault(ModComponents.SMOKE_CHARGES.get(), CHARGES);
    }

    /** A canister of this smoke with this many charges. */
    public static ItemStack filled(MagicType type, int charges) {
        ItemStack stack = new ItemStack(ModItems.smokeCanister(type));
        stack.set(ModComponents.SMOKE_CHARGES.get(), charges);
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) return fill(level, player, hand, held);
        if (type == null) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable(KEY + "empty_hint"), true);
            return InteractionResultHolder.fail(held);
        }
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(held);
        if (!(level instanceof ServerLevel)) return InteractionResultHolder.sidedSuccess(held, true);
        if (!(player instanceof ServerPlayer server) || !SmokeEngine.releaseBottledSmoke(server, type)) {
            return InteractionResultHolder.fail(held);
        }
        SmokeSkill sample = SmokeSkill.starter(type);
        player.getCooldowns().addCooldown(this, sample == null ? 40 : Math.max(20, sample.cooldownTicks()));
        int left = charges(held) - 1;
        if (left <= 0) player.setItemInHand(hand, new ItemStack(ModItems.SMOKE_CANISTER.get()));
        else held.set(ModComponents.SMOKE_CHARGES.get(), left);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), false);
    }

    /** A sorcerer tops it up with a charge of their own smoke. */
    private InteractionResultHolder<ItemStack> fill(Level level, Player player, InteractionHand hand, ItemStack held) {
        if (!(level instanceof ServerLevel)) return InteractionResultHolder.sidedSuccess(held, true);
        if (!(player instanceof ServerPlayer server)) return InteractionResultHolder.fail(held);
        MagicType own = SmokeEngine.innate(server);
        Component refusal = null;
        if (own == null) refusal = Component.translatable(KEY + "human");
        else if (type != null && own != type) refusal = Component.translatable(KEY + "other_kind", type.display().toLowerCase(java.util.Locale.ROOT));
        else if (charges(held) >= CHARGES) refusal = Component.translatable(KEY + "full");
        else if (SmokeEngine.state(server).smoke() < FILL) refusal = Component.translatable(KEY + "need_smoke", FILL);
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return InteractionResultHolder.fail(held);
        }
        MagicType captured = SmokeEngine.captureSmoke(server);
        if (captured == null) return InteractionResultHolder.fail(held);
        if (type == null) player.setItemInHand(hand, filled(captured, 1));
        else held.set(ModComponents.SMOKE_CHARGES.get(), charges(held) + 1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL_DRAGONBREATH,
                SoundSource.PLAYERS, 1F, 1F);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), false);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return type != null;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13F * charges(stack) / CHARGES);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xB4C3C8;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (type == null) return;
        lines.add(Component.translatable(KEY + "charges", charges(stack), CHARGES).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(KEY + "release").withStyle(ChatFormatting.GRAY));
    }
}
