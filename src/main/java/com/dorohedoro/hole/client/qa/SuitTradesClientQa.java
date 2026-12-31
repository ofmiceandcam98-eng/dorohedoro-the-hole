package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.entity.MilitiaMemberEntity;
import com.dorohedoro.hole.entity.MilitiaTrades;
import com.dorohedoro.hole.faction.FactionStanding;
import com.dorohedoro.hole.registry.ModWearables;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * {@code -Pqa_mode=suittrades}: a hunter, one of the Old Guard and a reformist walk free on a platform. Then a player
 * the militia trusts buys each one's mask and coat through the real trade screen, the way a player would: pick the
 * trade, then shift-click the result. Before, those three suits came only off members a player had killed.
 */
final class SuitTradesClientQa {
    private SuitTradesClientQa() {}

    private static final String[] RANKS = {"hunter", "old_guard", "reformist"};
    /** Ticks given to each rank's purchase. */
    private static final int WINDOW = 160, TRADES = 520;
    private static int bx, by, bz;
    private static final Map<String, Vec3> spawned = new HashMap<>();
    /** Emeralds the player holds (inventory and payment slots) when a rank's trade screen opens. */
    private static int emeraldsBefore;

    static void script(Minecraft mc, int t) {
        var server = mc.getSingleplayerServer();
        if (t == 2) {
            PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        } else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doWeatherCycle false");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "dorohedoro militia spawning false");
            command(mc, "weather clear");
            command(mc, "time set 6000");
            // A spectator camera does not fall, so it can watch the platform from above while they walk.
            command(mc, "gamemode spectator @a");
            command(mc, "clear @a");
            command(mc, "give @a minecraft:emerald 64");
            command(mc, "give @a minecraft:emerald 64");
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            by = (int) Math.floor(ClientQa.home.y) + 30;
            mc.options.hideGui = true;
        } else if (t == 60) {
            // A floor to walk on, open sky above, and the three members free to wander (AI on).
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:polished_andesite", bx - 10, by, bz - 10, bx + 10, by, bz + 10));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", bx - 10, by + 1, bz - 10, bx + 10, by + 5, bz + 10));
            command(mc, "kill @e[type=dorohedoro:militia_member]");
            for (int i = 0; i < RANKS.length; i++) {
                command(mc, String.format(Locale.ROOT,
                        "summon dorohedoro:militia_member %d.5 %d %d.5 {PersistenceRequired:1b,Rank:\"%s\"}",
                        bx - 4 + i * 4, by + 1, bz, RANKS[i]));
            }
            command(mc, String.format(Locale.ROOT, "tp @a %d.5 %d %d.5 180 35", bx, by + 9, bz + 13));
        } else if (t == 80 && server != null) {
            server.execute(() -> {
                for (var m : members(server)) spawned.put(m.rank().id, m.position());
                log("members on the platform: " + spawned.keySet());
            });
        } else if (t == 140 || t == 220 || t == 300 || t == 380) {
            shot(mc, "suittrades-walk-" + ((t - 60) / 80));
            // The walk rule: how far each has walked since spawning, for the log beside the screenshots.
            if (server != null) server.execute(() -> {
                StringBuilder moved = new StringBuilder();
                for (var m : members(server)) {
                    Vec3 from = spawned.get(m.rank().id);
                    moved.append(m.rank().id).append(' ')
                            .append(from == null ? "?" : String.format(Locale.ROOT, "%.1f", from.distanceTo(m.position())))
                            .append(" blocks, ");
                }
                log("walk at " + t + ": " + moved);
            });
        } else if (t == 400 && server != null) {
            command(mc, "gamemode creative @a");
            // Trusted by the militia (standing 60), as a player who has done its orders would be.
            server.execute(() -> {
                var player = server.getPlayerList().getPlayers().get(0);
                player.setData(FactionStanding.STANDING, FactionStanding.NEUTRAL);
                FactionStanding.changeMilitia(player, MilitiaTrades.TRUSTED, "qa");
                log("standing: militia " + FactionStanding.of(player).militia());
            });
            mc.options.hideGui = false;
        } else if (t >= TRADES && t < TRADES + RANKS.length * WINDOW) {
            buy(mc, server, RANKS[(t - TRADES) / WINDOW], (t - TRADES) % WINDOW);
        } else if (t == TRADES + RANKS.length * WINDOW + 20) {
            closeScreen(mc);
            log("suit trades check complete, quitting");
            mc.stop();
        }
    }

    /** One rank's purchase, {@code k} ticks into its window. */
    private static void buy(Minecraft mc, net.minecraft.server.MinecraftServer server, String rank, int k) {
        Item mask = ModWearables.MASKS.get(rank).get(), coat = ModWearables.COATS.get(rank).get();
        if (k == 0 && server != null) {
            server.execute(() -> {
                var player = server.getPlayerList().getPlayers().get(0);
                MilitiaMemberEntity member = members(server).stream().filter(m -> m.rank().id.equals(rank)).findFirst().orElse(null);
                if (member == null) {
                    log("FAIL suit_trade_" + rank + ": no " + rank + " on the platform");
                    return;
                }
                player.teleportTo(server.overworld(), member.getX(), member.getY(), member.getZ() + 2.5, 180F, 15F);
                var result = member.interact(player, InteractionHand.MAIN_HAND);
                log("opened trade with the " + rank + ": " + result + ", menu " + player.containerMenu.getClass().getSimpleName());
            });
        } else if (k == 40) {
            boolean screen = mc.screen instanceof MerchantScreen;
            MerchantOffers offers = mc.player.containerMenu instanceof MerchantMenu menu ? menu.getOffers() : new MerchantOffers();
            int maskAt = index(offers, mask), coatAt = index(offers, coat);
            emeraldsBefore = emeralds(mc);
            log((screen && maskAt >= 0 && coatAt >= 0 ? "PASS" : "FAIL") + " suit_offered_" + rank + ": screen " + screen
                    + ", " + offers.size() + " offers, mask " + cost(offers, maskAt) + ", coat " + cost(offers, coatAt));
        } else if (k == 45) {
            shot(mc, "suittrades-" + rank + "-offers");
        } else if (k == 50 || k == 80) {
            // Pick the trade as the screen's button does: the hint, the payment moved in, and the packet.
            if (!(mc.player.containerMenu instanceof MerchantMenu menu)) return;
            int at = index(menu.getOffers(), k == 50 ? mask : coat);
            if (at < 0) return;
            menu.setSelectionHint(at);
            menu.tryMoveItems(at);
            mc.getConnection().send(new ServerboundSelectTradePacket(at));
        } else if (k == 65 || k == 95) {
            // Shift-click the result slot, as a player takes what they bought.
            if (mc.player.containerMenu instanceof MerchantMenu menu) {
                mc.gameMode.handleInventoryMouseClick(menu.containerId, 2, 0, ClickType.QUICK_MOVE, mc.player);
            }
        } else if (k == 120) {
            int masks = mc.player.getInventory().countItem(mask), coats = mc.player.getInventory().countItem(coat);
            // Shift-clicking a result buys until the stock runs out (two helmets, one suit), as in vanilla. What was
            // spent must match the listed prices: 5 a helmet, 8 a suit.
            int spent = emeraldsBefore - emeralds(mc), priced = 5 * masks + 8 * coats;
            log((masks >= 1 && coats >= 1 && spent == priced ? "PASS" : "FAIL") + " suit_bought_" + rank + ": " + masks
                    + " helmet(s) and " + coats + " suit(s) for " + spent + " emeralds (prices make " + priced + ")");
        } else if (k == 125) {
            shot(mc, "suittrades-" + rank + "-bought");
        } else if (k == 140) {
            closeScreen(mc);
        }
    }

    private static java.util.List<MilitiaMemberEntity> members(net.minecraft.server.MinecraftServer server) {
        return server.overworld().getEntitiesOfClass(MilitiaMemberEntity.class,
                new AABB(bx - 30, by - 10, bz - 30, bx + 31, by + 10, bz + 31));
    }

    /** Emeralds in the inventory and in an open trade's two payment slots. */
    private static int emeralds(Minecraft mc) {
        int count = mc.player.getInventory().countItem(net.minecraft.world.item.Items.EMERALD);
        if (mc.player.containerMenu instanceof MerchantMenu menu) {
            for (int slot = 0; slot < 2; slot++) {
                var stack = menu.getSlot(slot).getItem();
                if (stack.is(net.minecraft.world.item.Items.EMERALD)) count += stack.getCount();
            }
        }
        return count;
    }

    private static int index(MerchantOffers offers, Item item) {
        for (int i = 0; i < offers.size(); i++) if (offers.get(i).getResult().is(item)) return i;
        return -1;
    }

    private static String cost(MerchantOffers offers, int at) {
        return at < 0 ? "not offered" : offers.get(at).getCostA().getCount() + " emeralds";
    }
}
