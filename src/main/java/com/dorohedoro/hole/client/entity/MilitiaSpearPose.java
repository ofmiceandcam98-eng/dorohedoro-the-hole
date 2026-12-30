package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Which way the Militia spear is held, for its item model's overrides ({@code dorohedoro:spear_pose}): 0 upright, at
 * rest; 0.5 level, tip forward, in a member's fighting guard ({@link MilitiaModel#GUARD}); 1 over the shoulder, tip
 * forward, while a player draws it back to stab (the trident's pose).
 */
public final class MilitiaSpearPose {
    private MilitiaSpearPose() {}

    public static final ResourceLocation POSE = ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "spear_pose");

    public static void register(IEventBus modBus) {
        // Every tier of the spear, so each one's model turns the same way.
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            for (var spear : ModItems.MILITIA_SPEARS.all())
                ItemProperties.register(spear.get(), POSE, (stack, level, entity, seed) -> {
                    if (entity == null) return 0.0F;
                    if (entity.isUsingItem() && entity.getUseItem() == stack) return 1.0F;
                    return entity instanceof Mob mob && mob.isAggressive() ? 0.5F : 0.0F;
                });
        }));
    }
}
