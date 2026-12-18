package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModWearables;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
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
 * The respirator and the rain cloak worn, each its own model on a 64x64 sheet painted by {@code tools/art/author_gear.py}
 * ({@code textures/models/armor/<id>_layer_1.png}).
 *
 * <ul>
 *   <li>The respirator: a strap round the head at the eyes, two brass-rimmed eyepieces, a rubber face plate over nose
 *       and mouth, and a filter canister in front of the mouth.</li>
 *   <li>The rain cloak: a hood up (it turns with the head, standing clear of a helmet), the coat over body and arms, and
 *       its skirt to the knee on the legs, so it parts as the wearer walks. A chest piece normally shows only body and
 *       arms; the cloak shows the head and legs too.</li>
 * </ul>
 */
public final class HoleGearModels {
    private HoleGearModels() {}

    public static final ModelLayerLocation RESPIRATOR =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "respirator"), "main");
    public static final ModelLayerLocation RAIN_CLOAK =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "rain_cloak"), "main");

    private static HumanoidModel<LivingEntity> respirator, cloak;

    public static void register(IEventBus modBus) {
        modBus.addListener(HoleGearModels::layers);
        modBus.addListener(HoleGearModels::extensions);
    }

    private static MeshDefinition empty() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (String part : new String[]{"head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            root.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        }
        return mesh;
    }

    public static LayerDefinition respiratorLayer() {
        MeshDefinition mesh = empty();
        PartDefinition head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -5.0F, -4.0F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.6F)), PartPose.ZERO);
        head.addOrReplaceChild("right_eyepiece", CubeListBuilder.create().texOffs(0, 12)
                .addBox(-3.5F, -5.0F, -5.2F, 2.0F, 2.0F, 1.0F), PartPose.ZERO);
        head.addOrReplaceChild("left_eyepiece", CubeListBuilder.create().texOffs(0, 12).mirror()
                .addBox(1.5F, -5.0F, -5.2F, 2.0F, 2.0F, 1.0F), PartPose.ZERO);
        head.addOrReplaceChild("face_plate", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-3.0F, -3.0F, -5.0F, 6.0F, 3.0F, 1.0F), PartPose.ZERO);
        head.addOrReplaceChild("filter", CubeListBuilder.create().texOffs(0, 22)
                .addBox(-1.5F, -2.5F, -7.0F, 3.0F, 3.0F, 2.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition cloakLayer() {
        MeshDefinition mesh = empty();
        PartDefinition root = mesh.getRoot();
        CubeDeformation coat = new CubeDeformation(0.7F);
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(1.15F)), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16)
                .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, coat), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16)
                .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, coat), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 16).mirror()
                .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, coat), PartPose.offset(5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.75F)), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16).mirror()
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.75F)), PartPose.offset(1.9F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(RESPIRATOR, HoleGearModels::respiratorLayer);
        event.registerLayerDefinition(RAIN_CLOAK, HoleGearModels::cloakLayer);
    }

    private static HumanoidModel<LivingEntity> bake(ModelLayerLocation layer) {
        return new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(layer));
    }

    private static void extensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                if (respirator == null) respirator = bake(RESPIRATOR);
                return respirator;
            }
        }, ModWearables.RESPIRATOR.get());
        event.registerItem(new IClientItemExtensions() {
            @Override
            @SuppressWarnings({"unchecked", "rawtypes"})
            public Model getGenericArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                if (cloak == null) cloak = bake(RAIN_CLOAK);
                ((HumanoidModel) original).copyPropertiesTo(cloak);
                cloak.setAllVisible(true);
                cloak.hat.visible = false;
                return cloak;
            }
        }, ModWearables.RAIN_CLOAK.get());
    }
}
