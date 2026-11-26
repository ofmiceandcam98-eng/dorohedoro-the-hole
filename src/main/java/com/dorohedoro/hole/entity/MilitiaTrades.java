package com.dorohedoro.hole.entity;

import com.dorohedoro.hole.faction.FactionStanding;
import com.dorohedoro.hole.registry.ModItems;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;

/**
 * What a militia member trades. The militia buys what a volunteer force runs on (food, iron, leather, scrap) and sells
 * what keeps people alive on the streets. Players the militia like see more; the trusted can buy armour. Stock restocks
 * each day. Every trade raises militia standing (see {@link MilitiaMemberEntity#notifyTrade}).
 */
final class MilitiaTrades {
    private MilitiaTrades() {}

    /** Standing to see the medicine and crossbow, and the iron armour. */
    static final int LIKED = 20, TRUSTED = 60;

    static MerchantOffers forPlayer(MilitiaMemberEntity member, int standing) {
        long day = member.level().getDayTime() / 24000L;
        if (member.baseStock == null || day != member.stockDay) {
            member.stockDay = day;
            member.baseStock = new MerchantOffers();
            member.baseStock.add(buy(Items.BREAD, 6, 12));
            member.baseStock.add(buy(Items.IRON_INGOT, 4, 8));
            member.baseStock.add(buy(Items.LEATHER, 6, 8));
            member.baseStock.add(buy(ModItems.SCRAP_METAL.get(), 10, 8));
            member.baseStock.add(sell(Items.ARROW, 16, 1, 8));
            member.baseStock.add(sell(Items.SHIELD, 1, 4, 3));
            member.trustedStock = new MerchantOffers();
            member.trustedStock.add(sell(ModItems.MEDICAL_SALVE.get(), 1, 2, 6));
            member.trustedStock.add(sell(ModItems.ANTIDOTE_POULTICE.get(), 2, 3, 4));
            member.trustedStock.add(sell(Items.CROSSBOW, 1, 3, 2));
            member.trustedStock.add(sell(Items.IRON_HELMET, 1, 5, 1));
            member.trustedStock.add(sell(Items.IRON_CHESTPLATE, 1, 9, 1));
        }
        MerchantOffers out = new MerchantOffers();
        out.addAll(member.baseStock);
        // Liked: medicine and the crossbow. Trusted: iron armour as well.
        if (standing >= LIKED) out.addAll(member.trustedStock.subList(0, 3));
        if (standing >= TRUSTED) out.addAll(member.trustedStock.subList(3, member.trustedStock.size()));
        return out;
    }

    /** The militia buys {@code count} of an item for one emerald. */
    private static MerchantOffer buy(ItemLike item, int count, int maxUses) {
        return new MerchantOffer(new ItemCost(item, count), new ItemStack(Items.EMERALD), maxUses, 0, 0.05F);
    }

    /** The militia sells {@code count} of an item for {@code emeralds}. */
    private static MerchantOffer sell(ItemLike item, int count, int emeralds, int maxUses) {
        return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), Optional.empty(), new ItemStack(item, count), maxUses, 0, 0.05F);
    }

    static boolean trades(int standing) {
        return standing >= FactionStanding.MILITIA_TRADE;
    }
}
