package com.dorohedoro.hole.militia;

import com.dorohedoro.hole.entity.CrossEyesEntity;
import com.dorohedoro.hole.entity.MilitiaMemberEntity;
import com.dorohedoro.hole.faction.FactionStanding;
import com.dorohedoro.hole.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The militia's restoration orders [AU: the manga's militia is gone and never comes back; rebuilding it is this mod's
 * own story]. Each stage has three orders; when all three are carried out the militia moves to the next stage. The
 * orders are the world's, not one player's: everyone in the world works on the same ones ({@link MilitiaState}).
 *
 * <ul>
 *   <li>Stage 0 to 1, <b>Regrouping</b>: bring the militia the old Charter from the ruined headquarters beside the
 *       Torture Square; kill 5 Cross-Eyes; recruit 2 residents.</li>
 *   <li>Stage 1 to 2, <b>Organised</b>: hand over 32 iron ingots or scrap metal; kill 20 monsters in the Hole; recruit
 *       4 residents.</li>
 *   <li>Stage 2 to 3, <b>Restored</b>: hand in 5 of the old militia's 8 records; hand over 48 food; kill 15
 *       Cross-Eyes.</li>
 *   <li>Stage 3 to 4, <b>Mobilised</b>: recruit 6 residents; hand over 8 weapons (spears, swords or axes); hand in all
 *       8 records.</li>
 * </ul>
 *
 * Each deed also moves the world's measures: fighting the Cross-Eyes adds strength and extremist influence, recruits
 * add strength, supplies and arms add strength, food, records and clearing the streets of monsters add civilian
 * support, and each new stage adds 5 support and 5 strength. A player the militia won't deal with
 * ({@link FactionStanding#MILITIA_TRADE}) does nothing for them.
 *
 * <p>How: kills count on their own. Everything else is handed to any militia member by sneaking and using it on
 * them; sneaking and using an empty hand on one reads out the orders. Residents are recruited by sneaking and using a
 * Militia Spear on an unemployed resident or a nitwit (militia standing {@value #RECRUIT_STANDING} or better).
 */
public final class MilitiaOrders {
    private MilitiaOrders() {}

    public static final int PER_STAGE = 3;
    /** Militia standing a player needs before residents will follow them into the militia. */
    public static final int RECRUIT_STANDING = 20;

    public enum Kind {
        CHARTER, CROSS_EYES, RECRUITS, SUPPLIES, MONSTERS, RECORDS, FOOD, ARMS;

        public String key() {
            return "militia.dorohedoro.order." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record Order(Kind kind, int goal) {}

    private static final Order[][] ORDERS = {
            {new Order(Kind.CHARTER, 1), new Order(Kind.CROSS_EYES, 5), new Order(Kind.RECRUITS, 2)},
            {new Order(Kind.SUPPLIES, 32), new Order(Kind.MONSTERS, 20), new Order(Kind.RECRUITS, 4)},
            {new Order(Kind.RECORDS, 5), new Order(Kind.FOOD, 48), new Order(Kind.CROSS_EYES, 15)},
            {new Order(Kind.RECRUITS, 6), new Order(Kind.ARMS, 8), new Order(Kind.RECORDS, MilitiaRecords.COUNT)},
    };

    /** The orders that lead out of {@code stage}; empty once the militia is mobilised. */
    public static List<Order> forStage(int stage) {
        return stage < 0 || stage >= ORDERS.length ? List.of() : List.of(ORDERS[stage]);
    }

    /** Progress on order {@code i} of the current stage. The Charter and the records count what has been handed in. */
    public static int progress(MilitiaState state, int i) {
        List<Order> orders = forStage(state.stage());
        if (i >= orders.size()) return 0;
        Order o = orders.get(i);
        int p = switch (o.kind) {
            case CHARTER -> state.hasRecord(MilitiaRecords.CHARTER) ? 1 : 0;
            case RECORDS -> state.recordCount();
            default -> state.progress(i);
        };
        return Math.min(p, o.goal);
    }

    public static boolean complete(MilitiaState state, int i) {
        List<Order> orders = forStage(state.stage());
        return i < orders.size() && progress(state, i) >= orders.get(i).goal;
    }

    // ------------------------------------------------------------------------------------------------- deeds

    /** Kills: Cross-Eyes and monsters killed by a player in the Hole (the Overworld). */
    static void death(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player.level().dimension() != Level.OVERWORLD) return;
        if (event.getEntity() instanceof CrossEyesEntity) contribute(player, Kind.CROSS_EYES, 1);
        else if (event.getEntity() instanceof Enemy && !(event.getEntity() instanceof MilitiaMemberEntity)) contribute(player, Kind.MONSTERS, 1);
    }

    /**
     * Adds up to {@code amount} to the current stage's open order of that kind, moves the measures, and advances the
     * stage when every order is done. Returns how much was taken (0 if no such order is open, or the militia won't
     * deal with the player).
     */
    public static int contribute(ServerPlayer player, Kind kind, int amount) {
        if (FactionStanding.of(player).militia() < FactionStanding.MILITIA_TRADE) return 0;
        MinecraftServer server = player.server;
        MilitiaState state = MilitiaState.get(server);
        List<Order> orders = forStage(state.stage());
        for (int i = 0; i < orders.size(); i++) {
            Order o = orders.get(i);
            if (o.kind != kind || complete(state, i)) continue;
            int before = state.progress(i), used = Math.min(amount, o.goal - before), after = before + used;
            state.setProgress(i, after);
            if (used > 0) com.dorohedoro.hole.progress.HoleAdvancements.award(player, com.dorohedoro.hole.progress.HoleAdvancements.MILITIA_CONTRIBUTED);
            measures(state, kind, before, after);
            player.displayClientMessage(Component.translatable("militia.dorohedoro.order.progress",
                    Component.translatable(kind.key()), after, o.goal).withStyle(ChatFormatting.GOLD), true);
            if (after >= o.goal) orderDone(server, o);
            advance(server);
            FactionStanding.syncAll(server);
            return used;
        }
        return 0;
    }

    /** What each kind of deed does to the world's measures, for the units between {@code before} and {@code after}. */
    private static void measures(MilitiaState state, Kind kind, int before, int after) {
        int n = after - before;
        switch (kind) {
            case CROSS_EYES -> {
                state.setStrength(state.strength() + n);
                state.setExtremism(state.extremism() + n);
            }
            case RECRUITS -> {
                state.setStrength(state.strength() + 3 * n);
                state.setSupport(state.support() + n);
            }
            case SUPPLIES -> state.setStrength(state.strength() + after / 4 - before / 4);
            case MONSTERS -> state.setSupport(state.support() + after / 2 - before / 2);
            case FOOD -> state.setSupport(state.support() + after / 6 - before / 6);
            case ARMS -> state.setStrength(state.strength() + n);
            default -> { }
        }
    }

    private static void orderDone(MinecraftServer server, Order o) {
        broadcast(server, Component.translatable("militia.dorohedoro.order.done", Component.translatable(o.kind.key())).withStyle(ChatFormatting.GOLD), false);
    }

    /** Moves to the next stage once all three orders are done: the measures rise and everyone in the Hole hears of it. */
    static void advance(MinecraftServer server) {
        MilitiaState state = MilitiaState.get(server);
        List<Order> orders = forStage(state.stage());
        if (orders.isEmpty()) return;
        for (int i = 0; i < orders.size(); i++) if (!complete(state, i)) return;
        state.setStage(state.stage() + 1);
        state.setSupport(state.support() + 5);
        state.setStrength(state.strength() + 5);
        broadcast(server, Component.translatable("militia.dorohedoro.stage.reached", state.stageName(), state.stage(), MilitiaState.MAX_STAGE)
                .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), true);
        broadcast(server, Component.translatable("militia.dorohedoro.stage.reached." + state.stage()).withStyle(ChatFormatting.GRAY), false);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) com.dorohedoro.hole.progress.HoleAdvancements.awardMilitiaStage(p, state.stage());
        FactionStanding.syncAll(server);
    }

    private static void broadcast(MinecraftServer server, Component message, boolean bell) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level().dimension() != Level.OVERWORLD) continue;
            p.sendSystemMessage(message);
            if (bell) p.level().playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 0.8F, 0.9F);
        }
    }

    // ------------------------------------------------------------------------------------------------- handing over

    /**
     * A player sneaks and uses {@code stack} on a militia member. A record is filed (each one once); supplies, food and
     * weapons go to an open order that wants them; an empty hand hears the orders. Returns true if anything happened.
     */
    public static boolean handOver(ServerPlayer player, MilitiaMemberEntity member, ItemStack stack) {
        MilitiaState state = MilitiaState.get(player.server);
        if (stack.isEmpty()) {
            tell(player);
            return true;
        }
        int record = MilitiaRecords.number(stack);
        if (record > 0) {
            if (state.hasRecord(record)) {
                player.displayClientMessage(Component.translatable("militia.dorohedoro.record.known"), true);
                return true;
            }
            boolean[] was = new boolean[PER_STAGE];
            for (int i = 0; i < PER_STAGE; i++) was[i] = complete(state, i);
            state.addRecord(record);
            state.setSupport(state.support() + 2);
            com.dorohedoro.hole.progress.HoleAdvancements.award(player, com.dorohedoro.hole.progress.HoleAdvancements.MILITIA_RECORD_FILED);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            player.displayClientMessage(Component.translatable("militia.dorohedoro.record.filed",
                    MilitiaRecords.title(record), state.recordCount(), MilitiaRecords.COUNT).withStyle(ChatFormatting.GOLD), true);
            player.level().playSound(null, member.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 1.0F, 1.0F);
            List<Order> orders = forStage(state.stage());
            for (int i = 0; i < orders.size(); i++) if (!was[i] && complete(state, i)) orderDone(player.server, orders.get(i));
            advance(player.server);
            FactionStanding.syncAll(player.server);
            return true;
        }
        Kind kind = wants(stack);
        if (kind == null) return false;
        int used = contribute(player, kind, stack.getCount());
        if (used <= 0) {
            player.displayClientMessage(Component.translatable("militia.dorohedoro.order.not_needed"), true);
            return true;
        }
        if (!player.getAbilities().instabuild) stack.shrink(used);
        player.level().playSound(null, member.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.6F, 0.8F);
        return true;
    }

    /** Which order an item can go to: iron and scrap are supplies, weapons are arms, anything filling is food. */
    public static Kind wants(ItemStack stack) {
        if (stack.is(Items.IRON_INGOT) || stack.is(ModItems.SCRAP_METAL.get())) return Kind.SUPPLIES;
        if (stack.getItem() instanceof com.dorohedoro.hole.item.MilitiaSpearItem || stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES)) return Kind.ARMS;
        var food = stack.get(DataComponents.FOOD);
        if (food != null && food.nutrition() >= 2 && !stack.is(Items.ROTTEN_FLESH) && !stack.is(Items.SPIDER_EYE)
                && !stack.is(Items.POISONOUS_POTATO)) return Kind.FOOD;
        return null;
    }

    /** The current orders, read out in chat. */
    public static void tell(ServerPlayer player) {
        MilitiaState state = MilitiaState.get(player.server);
        com.dorohedoro.hole.progress.HoleAdvancements.award(player, com.dorohedoro.hole.progress.HoleAdvancements.MILITIA_ORDERS_HEARD);
        player.sendSystemMessage(Component.translatable("militia.dorohedoro.orders.header", state.stageName(), state.stage(), MilitiaState.MAX_STAGE)
                .withStyle(ChatFormatting.YELLOW));
        List<Order> orders = forStage(state.stage());
        if (orders.isEmpty()) {
            player.sendSystemMessage(Component.translatable("militia.dorohedoro.orders.none").withStyle(ChatFormatting.GRAY));
            return;
        }
        for (int i = 0; i < orders.size(); i++) {
            boolean done = complete(state, i);
            player.sendSystemMessage(Component.literal(done ? " ✔ " : " • ").append(Component.translatable(orders.get(i).kind.key()))
                    .append(" " + progress(state, i) + "/" + orders.get(i).goal).withStyle(done ? ChatFormatting.GREEN : ChatFormatting.WHITE));
            if (!done) player.sendSystemMessage(Component.translatable(orders.get(i).kind.key() + ".how").withStyle(ChatFormatting.GRAY));
        }
    }
}
