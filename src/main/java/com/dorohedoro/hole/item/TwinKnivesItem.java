package com.dorohedoro.hole.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A matched pair of knives, one for each hand [AU; Caiman fights with knives, which is CANON, but these are no one's in
 * particular]. Held with the off hand empty, the second knife lands with the first: each hit does {@link #SECOND}
 * more. With anything in the off hand (a shield, a torch, food) they are one knife. Slower than a lone knife; at their
 * best a little ahead of a sword, for giving up the shield. A gray line under the name says so.
 */
public final class TwinKnivesItem extends SwordItem {
    /** The second knife's share of the first's hit. */
    public static final float SECOND = 0.4F;

    public TwinKnivesItem(Tier tier, Properties props) { super(tier, props); }

    /** True when the attacker holds the pair in the main hand and nothing in the other. */
    public static boolean bothHands(LivingEntity attacker) {
        return attacker.getMainHandItem().getItem() instanceof TwinKnivesItem && attacker.getOffhandItem().isEmpty();
    }

    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        return source.getEntity() instanceof LivingEntity attacker && bothHands(attacker) ? damage * SECOND : 0.0F;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.dorohedoro.twin_knives.tip").withStyle(ChatFormatting.GRAY));
    }
}
