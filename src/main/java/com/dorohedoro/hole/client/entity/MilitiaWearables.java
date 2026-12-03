package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModWearables;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * The Militia's masks and coats worn: the suit itself ({@link MilitiaModel#createArmorLayer}), the mask its helmet with
 * the crown box and respirator, the coat its body, cowl, hoses and sleeves, painted with the rank's suit
 * ({@code textures/models/armor/militia_<rank>_layer_1.png}, 128x64, by {@code tools/art/author_militia.py}). The armour
 * layer shows the head for the helmet slot and the body and arms for the chest, so a mask and a coat worn together make
 * the suit the members wear. The trousers stay on vanilla's leggings.
 */
public final class MilitiaWearables {
    private MilitiaWearables() {}

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "militia_suit_armor"), "main");

    private static HumanoidModel<LivingEntity> baked;

    public static void register(IEventBus modBus) {
        modBus.addListener(MilitiaWearables::layers);
        modBus.addListener(MilitiaWearables::extensions);
    }

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYER, MilitiaModel::createArmorLayer);
    }

    private static HumanoidModel<LivingEntity> model() {
        if (baked == null) baked = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(LAYER));
        return baked;
    }

    private static void extensions(RegisterClientExtensionsEvent event) {
        IClientItemExtensions suit = new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                return model();
            }
        };
        for (String rank : ModWearables.RANKS) {
            event.registerItem(suit, ModWearables.MASKS.get(rank).get(), ModWearables.COATS.get(rank).get());
        }
    }
}
