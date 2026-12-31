package com.dorohedoro.hole.entity;

import com.dorohedoro.hole.faction.FactionStanding;
import com.dorohedoro.hole.registry.ModItems;
import com.dorohedoro.hole.registry.ModWearables;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;

/**
 * What a militia member trades depends on their rank, so it is worth finding different ones:
 * <ul>
 *   <li>volunteers keep the force fed: they buy grain and food, and sell bread, torches and rations;</li>
 *   <li>hunters deal in the hunt: hides and string in, arrows and bows out, a crossbow for friends;</li>
 *   <li>the Old Guard keep the armoury: iron and scrap in, swords, axes and shields out, iron armour for the trusted;</li>
 *   <li>reformists run the clinic: Hole remedies' ingredients in, salves and poultices out;</li>
 *   <li>captains equip the militia: iron in, shields out, spears for friends who recruit, and the volunteer's and
 *       captain's clothing.</li>
 * </ul>
 * Hunters, the Old Guard and reformists also sell their own rank's suit, as the captain sells the volunteer's and
 * their own: the mask or headgear to friends, the coat to the trusted. Before, those three suits came only off a
 * member a player had killed ({@link MilitiaMemberEntity#dropCustomDeathLoot}), which a friend of the militia should
 * not need to do.
 * Players they like (standing {@value #LIKED}) see more; the trusted ({@value #TRUSTED}) see everything. Stock restocks
 * each day. Every trade raises militia standing (see {@link MilitiaMemberEntity#notifyTrade}).
 */
public final class MilitiaTrades {
    private MilitiaTrades() {}

    public static final int LIKED = 20, TRUSTED = 60;

    /** What {@code member} offers a player with that militia standing today. Public for the server QA. */
    public static MerchantOffers forPlayer(MilitiaMemberEntity member, int standing) {
        long day = member.level().getDayTime() / 24000L;
        if (member.baseStock == null || day != member.stockDay) {
            member.stockDay = day;
            member.baseStock = new MerchantOffers();
            member.likedStock = new MerchantOffers();
            member.trustedStock = new MerchantOffers();
            stock(member);
        }
        MerchantOffers out = new MerchantOffers();
        out.addAll(member.baseStock);
        if (standing >= LIKED) out.addAll(member.likedStock);
        if (standing >= TRUSTED) out.addAll(member.trustedStock);
        return out;
    }

    private static void stock(MilitiaMemberEntity m) {
        MerchantOffers base = m.baseStock, liked = m.likedStock, trusted = m.trustedStock;
        switch (m.rank()) {
            case VOLUNTEER -> {
                base.add(buy(Items.WHEAT, 20, 12));
                base.add(buy(Items.POTATO, 24, 12));
                base.add(sell(Items.BREAD, 6, 1, 12));
                base.add(sell(Items.TORCH, 16, 1, 8));
                liked.add(sell(ModItems.SALTED_RAT_RATION.get(), 4, 2, 8));
                trusted.add(sell(Items.COOKED_BEEF, 8, 3, 6));
            }
            case HUNTER -> {
                base.add(buy(Items.LEATHER, 6, 10));
                base.add(buy(Items.STRING, 12, 10));
                base.add(sell(Items.ARROW, 16, 1, 10));
                base.add(sell(Items.BOW, 1, 2, 3));
                liked.add(sell(Items.CROSSBOW, 1, 3, 2));
                trusted.add(sell(Items.SPECTRAL_ARROW, 8, 3, 4));
                ownSuit(m, liked, trusted);
            }
            case OLD_GUARD -> {
                base.add(buy(Items.IRON_INGOT, 4, 10));
                base.add(buy(ModItems.SCRAP_METAL.get(), 10, 10));
                base.add(sell(Items.IRON_AXE, 1, 3, 3));
                base.add(sell(Items.SHIELD, 1, 4, 3));
                liked.add(sell(Items.IRON_SWORD, 1, 4, 3));
                trusted.add(sell(Items.IRON_HELMET, 1, 5, 1));
                trusted.add(sell(Items.IRON_CHESTPLATE, 1, 9, 1));
                ownSuit(m, liked, trusted);
            }
            case REFORMIST -> {
                base.add(buy(ModItems.LEECH_MUCUS.get(), 6, 10));
                base.add(buy(ModItems.SPORE_SAC.get(), 4, 10));
                base.add(sell(ModItems.MEDICAL_SALVE.get(), 1, 2, 6));
                liked.add(sell(ModItems.ANTIDOTE_POULTICE.get(), 2, 3, 4));
                trusted.add(sell(Items.GOLDEN_CARROT, 4, 3, 4));
                ownSuit(m, liked, trusted);
            }
            case CAPTAIN -> {
                base.add(buy(Items.IRON_INGOT, 4, 8));
                base.add(sell(Items.SHIELD, 1, 4, 3));
                base.add(sell(ModWearables.MILITIA_TROUSERS.get(), 1, 4, 2));
                // A copy of the Charter, which the militia hands its recruits: the first order needs it, and a world
                // made before the ruined headquarters existed has no other copy (MilitiaOrders, MilitiaRecords).
                base.add(sell(com.dorohedoro.hole.militia.MilitiaRecords.stack(com.dorohedoro.hole.militia.MilitiaRecords.CHARTER), 3, 1));
                liked.add(sell(ModWearables.MASKS.get("volunteer").get(), 1, 3, 2));
                // Spears for the residents a friend of the militia recruits (MilitiaOrders).
                liked.add(sell(ModItems.MILITIA_SPEAR.get(), 1, 5, 2));
                liked.add(sell(ModWearables.COATS.get("volunteer").get(), 1, 5, 2));
                trusted.add(sell(ModWearables.MASKS.get("captain").get(), 1, 8, 1));
                trusted.add(sell(ModWearables.COATS.get("captain").get(), 1, 12, 1));
            }
        }
    }

    /**
     * A rank's own suit: the mask or headgear for five emeralds to friends, the coat for eight to the trusted. Priced
     * between the volunteer's (three and five) and the captain's (eight and twelve).
     */
    private static void ownSuit(MilitiaMemberEntity m, MerchantOffers liked, MerchantOffers trusted) {
        liked.add(sell(ModWearables.MASKS.get(m.rank().id).get(), 1, 5, 2));
        trusted.add(sell(ModWearables.COATS.get(m.rank().id).get(), 1, 8, 1));
    }

    /** The militia buys {@code count} of an item for one emerald. */
    private static MerchantOffer buy(ItemLike item, int count, int maxUses) {
        return new MerchantOffer(new ItemCost(item, count), new ItemStack(Items.EMERALD), maxUses, 0, 0.05F);
    }

    /** The militia sells a particular stack (one carrying data, such as a record) for {@code emeralds}. */
    private static MerchantOffer sell(ItemStack stack, int emeralds, int maxUses) {
        return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), Optional.empty(), stack, maxUses, 0, 0.05F);
    }

    /** The militia sells {@code count} of an item for {@code emeralds}. */
    private static MerchantOffer sell(ItemLike item, int count, int emeralds, int maxUses) {
        return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), Optional.empty(), new ItemStack(item, count), maxUses, 0, 0.05F);
    }

    static boolean trades(int standing) {
        return standing >= FactionStanding.MILITIA_TRADE;
    }
}
