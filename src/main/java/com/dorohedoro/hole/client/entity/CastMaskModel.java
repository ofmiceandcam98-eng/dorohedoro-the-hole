package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModWearables;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * The cast's masks worn as helmets: each its own 3D model, the same parts the character wears ({@link MaskParts},
 * generated with them by {@code tools/ui/gen-cast.mjs}) on a head cube standing just off the wearer's head, painted on
 * the mask's own 64x64 sheet ({@code textures/models/armor/<id>_mask_layer_1.png}). The armour layer copies the wearer's
 * head pose onto it and shows only the head for the helmet slot, so the mask turns with the head on any humanoid: a
 * player, an armour stand, a zombie.
 */
public final class CastMaskModel {
    private CastMaskModel() {}

    public static final Map<String, ModelLayerLocation> LAYERS = new LinkedHashMap<>();

    static {
        for (String mask : MaskParts.MASKS) {
            LAYERS.put(mask, new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "mask_" + mask), "main"));
        }
    }

    private static final Map<String, HumanoidModel<LivingEntity>> BAKED = new HashMap<>();

    public static void register(IEventBus modBus) {
        modBus.addListener(CastMaskModel::layers);
        modBus.addListener(CastMaskModel::extensions);
    }

    /** One mask: the head cube (UV 0,0) and the mask's parts on it; the hat layer is left out. */
    public static LayerDefinition create(String mask) {
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(MaskParts.GROW), 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        MaskParts.add(root.getChild("head"), mask);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        LAYERS.forEach((mask, layer) -> event.registerLayerDefinition(layer, () -> create(mask)));
    }

    private static HumanoidModel<LivingEntity> model(String mask) {
        return BAKED.computeIfAbsent(mask, m -> new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(LAYERS.get(m))));
    }

    private static void extensions(RegisterClientExtensionsEvent event) {
        for (String mask : MaskParts.MASKS) {
            event.registerItem(new IClientItemExtensions() {
                @Override
                public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                    return model(mask);
                }
            }, ModWearables.CAST_MASKS.get(mask).get());
        }
    }
}
