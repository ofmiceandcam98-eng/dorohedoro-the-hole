package com.dorohedoro.hole.devil;

import com.dorohedoro.hole.Dorohedoro;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Heavy Devil Training Armor [CANON: candidates wear it almost constantly]. Every piece slows the wearer's feet and arms;
 * the tiring part (food burned for each block covered) is in {@link DevilExam}, which counts the blocks.
 */
public final class TrainingArmorItem extends ArmorItem {
    public TrainingArmorItem(Holder<ArmorMaterial> material, Type type, Item.Properties properties) {
        super(material, type, properties);
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(type.getSlot());
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "training_weight." + type.getName());
        return super.getDefaultAttributeModifiers()
                .withModifierAdded(Attributes.MOVEMENT_SPEED, new AttributeModifier(id, DevilRules.ARMOR_SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), slot)
                .withModifierAdded(Attributes.ATTACK_SPEED, new AttributeModifier(id, DevilRules.ARMOR_SWING, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), slot);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.dorohedoro.devil_training_armor.hint").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, lines, flag);
    }
}
