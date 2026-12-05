package com.dorohedoro.hole.door;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModDoors;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;

/**
 * Renewable sources for door materials that are not craftable, so no door depends on luck with chests and the Devil
 * Sigil never depends on killing a named Devil. Gameplay adaptations, awaiting owner approval.
 */
@EventBusSubscriber(modid = Dorohedoro.MOD_ID)
public final class DoorTrades {
    private DoorTrades() {}

    @SubscribeEvent
    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != VillagerProfession.CLERIC) {
            return;
        }
        // Apprentice: Smoke Residue. Master: the high-cost, renewable Devil Sigil.
        event.getTrades().get(2).add(new BasicItemListing(6, new ItemStack(ModDoors.SMOKE_RESIDUE.get(), 2), 12, 10));
        event.getTrades().get(5).add(new BasicItemListing(new ItemStack(Items.EMERALD, 48), new ItemStack(Items.GOLD_BLOCK),
                new ItemStack(ModDoors.DEVIL_SIGIL.get()), 2, 30, 0.2F));
    }

    @SubscribeEvent
    public static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(4, new ItemStack(ModDoors.SMOKE_RESIDUE.get(), 2), 6, 1));
        event.getRareTrades().add(new BasicItemListing(16, new ItemStack(ModDoors.DOOR_SMOKE.get()), 2, 1));
        event.getRareTrades().add(new BasicItemListing(new ItemStack(Items.EMERALD, 40), new ItemStack(Items.DIAMOND, 2),
                new ItemStack(ModDoors.DEVIL_SIGIL.get()), 1, 1, 0.05F));
    }
}
