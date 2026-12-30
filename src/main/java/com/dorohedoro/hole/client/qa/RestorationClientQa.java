package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.client.magic.SmokeLedgerScreen;
import com.dorohedoro.hole.entity.MilitiaMemberEntity;
import com.dorohedoro.hole.faction.FactionStanding;
import com.dorohedoro.hole.militia.MilitiaOrders;
import com.dorohedoro.hole.militia.MilitiaRecords;
import com.dorohedoro.hole.militia.MilitiaState;
import com.dorohedoro.hole.registry.ModEntities;
import com.dorohedoro.hole.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Real-client check of the militia's restoration ({@code -Pqa_mode=restoration}): a survival player on a platform in
 * the Hole carries the militia from stage 0 to 4 through the orders, with the client's own sneak key and
 * entity interactions: reads the orders out, hands in the Charter, kills Cross-Eyes and monsters (as the player), is
 * refused by a resident while the militia hardly knows them and by one with a trade, recruits residents with the
 * spear, hands over iron, food, weapons and every record (a copy twice), and reads two records in the book reader.
 * Each step is logged PASS or FAIL against the world's {@link MilitiaState}; the Factions tab, the chat and the reader
 * are photographed.
 */
final class RestorationClientQa {
    private RestorationClientQa() {}

    private static final int START = 60, GAP = 10;
    private static int bx, by, bz;
    private static int captain;
    private static final List<Integer> residents = new ArrayList<>();
    private static final List<Consumer<Minecraft>> STEPS = new ArrayList<>();

    static void script(Minecraft mc, int t) {
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            by = (int) Math.floor(ClientQa.home.y) + 30;
            command(mc, "gamemode survival @a");
            command(mc, "time set 6000");
            command(mc, "weather clear");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "dorohedoro militia spawning false");
            command(mc, "dorohedoro militia stage 0");
            command(mc, "effect give @a minecraft:resistance infinite 4 true");
            command(mc, "effect give @a minecraft:saturation infinite 1 true");
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:spruce_planks", bx - 7, by, bz - 7, bx + 7, by, bz + 7));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", bx - 7, by + 1, bz - 7, bx + 7, by + 5, bz + 7));
            command(mc, String.format(Locale.ROOT, "tp @a %.1f %d %.1f 0 15", bx + 0.5, by + 1, bz + 0.5));
            mc.options.hideGui = false;
            build();
        } else if (t >= START && (t - START) % GAP == 0) {
            int i = (t - START) / GAP;
            if (i < STEPS.size()) STEPS.get(i).accept(mc);
            else if (i == STEPS.size()) {
                log("restoration check complete, quitting");
                mc.stop();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------- the steps

    private static void step(Consumer<Minecraft> s) {
        STEPS.add(s);
    }

    private static void server(Consumer<ServerPlayer> s) {
        step(mc -> {
            MinecraftServer server = mc.getSingleplayerServer();
            if (server != null) server.execute(() -> s.accept(server.getPlayerList().getPlayers().get(0)));
        });
    }

    private static void build() {
        STEPS.clear();
        // Stage 0: a captain to report to; the player known to the militia.
        server(p -> {
            standing(p, 30);
            captain = spawnMember(p.serverLevel(), bx + 0.5, bz + 2.5).getId();
            p.getInventory().clearContent();
            p.getInventory().setItem(1, MilitiaRecords.stack(1));
        });
        step(mc -> mc.options.keyShift.setDown(true));
        step(mc -> {
            select(mc, 0);
            interact(mc, captain);
        });
        step(mc -> shot(mc, "restoration-01-orders-chat"));
        step(mc -> {
            select(mc, 1);
            interact(mc, captain);
        });
        server(p -> {
            MilitiaState s = state(p);
            check("charter_filed", s.hasRecord(1) && MilitiaOrders.progress(s, 0) == 1 && p.getInventory().getItem(1).isEmpty(),
                    "record 1 " + s.hasRecord(1) + ", order " + MilitiaOrders.progress(s, 0) + ", slot " + p.getInventory().getItem(1));
            kill(p, 5, true);
        });
        server(p -> {
            MilitiaState s = state(p);
            check("cross_eyes_counted", MilitiaOrders.progress(s, 1) == 5 && s.strength() == 15 && s.extremism() == 10,
                    "order " + MilitiaOrders.progress(s, 1) + "/5, strength " + s.strength() + " (want 15), extremism " + s.extremism() + " (want 10)");
            // A resident with no trade, while the militia hardly knows the player.
            standing(p, 10);
            residents.clear();
            residents.add(spawnResident(p.serverLevel(), bx + 2.5, bz + 1.5, VillagerProfession.NONE).getId());
            residents.add(spawnResident(p.serverLevel(), bx - 1.5, bz + 1.5, VillagerProfession.FARMER).getId());
            p.getInventory().setItem(2, new ItemStack(ModItems.MILITIA_SPEAR.get()));
            p.getInventory().setItem(3, new ItemStack(ModItems.MILITIA_SPEAR.get()));
        });
        step(mc -> {
            select(mc, 2);
            interact(mc, residents.get(0));
        });
        server(p -> {
            check("recruit_refused_stranger", alive(p, residents.get(0)) && !p.getInventory().getItem(2).isEmpty(), "villager still there: " + alive(p, residents.get(0)));
            standing(p, 30);
        });
        step(mc -> interact(mc, residents.get(1)));
        server(p -> check("recruit_refused_employed", alive(p, residents.get(1)) && !p.getInventory().getItem(2).isEmpty(),
                "farmer still there: " + alive(p, residents.get(1))));
        step(mc -> interact(mc, residents.get(0)));
        server(p -> {
            var recruits = p.serverLevel().getEntitiesOfClass(MilitiaMemberEntity.class, p.getBoundingBox().inflate(6),
                    m -> m.getId() != captain);
            MilitiaMemberEntity r = recruits.isEmpty() ? null : recruits.get(0);
            boolean ok = !alive(p, residents.get(0)) && r != null && r.rank() == MilitiaMemberEntity.Rank.VOLUNTEER && r.isPersistenceRequired()
                    && r.hasRestriction() && p.getInventory().getItem(2).isEmpty() && MilitiaOrders.progress(state(p), 2) == 1;
            check("recruit_converted", ok, "villager gone " + !alive(p, residents.get(0)) + ", recruit " + (r == null ? "none" : r.rank().id
                    + " at " + r.blockPosition().toShortString() + " persistent " + r.isPersistenceRequired() + " home " + r.hasRestriction())
                    + ", spear used " + p.getInventory().getItem(2).isEmpty() + ", order " + MilitiaOrders.progress(state(p), 2) + "/2");
            residents.set(0, spawnResident(p.serverLevel(), bx + 2.5, bz + 1.5, VillagerProfession.NITWIT).getId());
        });
        step(mc -> {
            mc.options.keyShift.setDown(false);
            shot(mc, "restoration-02-recruit");
            mc.options.keyShift.setDown(true);
        });
        step(mc -> {
            select(mc, 3);
            interact(mc, residents.get(0));
        });
        server(p -> {
            MilitiaState s = state(p);
            // 10 + 5 (Cross-Eyes) + 6 (recruits) + 5 (the stage) strength; 10 + 2 (Charter) + 2 (recruits) + 5 support.
            check("stage_1_reached", s.stage() == 1 && s.strength() == 26 && s.support() == 19,
                    s.describe() + " (want stage 1, strength 26, support 19)");
        });
        step(mc -> shot(mc, "restoration-03-stage-up-chat"));
        step(mc -> check("client_synced_stage_1", FactionStanding.clientMilitiaStage == 1 && FactionStanding.clientMilitiaRecords == 1,
                "client stage " + FactionStanding.clientMilitiaStage + ", records " + FactionStanding.clientMilitiaRecords));
        // Stage 1: iron, monsters, four recruits.
        server(p -> p.getInventory().setItem(4, new ItemStack(Items.IRON_INGOT, 40)));
        step(mc -> {
            select(mc, 4);
            interact(mc, captain);
        });
        server(p -> {
            check("supplies_taken", MilitiaOrders.progress(state(p), 0) == 32 && p.getInventory().getItem(4).getCount() == 8,
                    "order " + MilitiaOrders.progress(state(p), 0) + "/32, iron left " + p.getInventory().getItem(4).getCount() + " (want 8)");
            kill(p, 20, false);
        });
        server(p -> {
            check("monsters_counted", MilitiaOrders.progress(state(p), 1) == 20, "order " + MilitiaOrders.progress(state(p), 1) + "/20");
            residents.clear();
            for (int k = 0; k < 4; k++) {
                residents.add(spawnResident(p.serverLevel(), bx - 1.5 + k, bz - 1.5, VillagerProfession.NONE).getId());
                p.getInventory().setItem(5 + k, new ItemStack(ModItems.MILITIA_SPEAR.get()));
            }
        });
        step(mc -> {
            mc.options.keyShift.setDown(false);
            mc.setScreen(SmokeLedgerScreen.onTab("FACTIONS"));
        });
        step(mc -> shot(mc, "restoration-04-factions-stage1"));
        step(mc -> {
            closeScreen(mc);
            mc.options.keyShift.setDown(true);
        });
        for (int k = 0; k < 4; k++) {
            int slot = 5 + k, index = k;
            step(mc -> {
                select(mc, slot);
                interact(mc, residents.get(index));
            });
        }
        server(p -> check("stage_2_reached", state(p).stage() == 2, state(p).describe()));
        // Stage 2: the records (a copy handed in twice), food, Cross-Eyes.
        server(p -> {
            p.getInventory().clearContent();
            for (int n = 2; n <= 5; n++) p.getInventory().setItem(n - 2, MilitiaRecords.stack(n));
            p.getInventory().setItem(4, MilitiaRecords.stack(2));
            p.getInventory().setItem(5, new ItemStack(Items.BREAD, 64));
        });
        for (int k = 0; k <= 4; k++) {
            int slot = k;
            step(mc -> {
                select(mc, slot);
                interact(mc, captain);
            });
        }
        server(p -> {
            MilitiaState s = state(p);
            check("records_filed", s.recordCount() == 5 && MilitiaOrders.progress(s, 0) == 5, "records " + s.recordCount() + " (want 5)");
            check("record_copy_refused", MilitiaRecords.number(p.getInventory().getItem(4)) == 2, "slot 4 still holds " + p.getInventory().getItem(4));
        });
        step(mc -> {
            select(mc, 5);
            interact(mc, captain);
        });
        server(p -> {
            check("food_taken", MilitiaOrders.progress(state(p), 1) == 48 && p.getInventory().getItem(5).getCount() == 16,
                    "order " + MilitiaOrders.progress(state(p), 1) + "/48, bread left " + p.getInventory().getItem(5).getCount() + " (want 16)");
            kill(p, 15, true);
        });
        server(p -> check("stage_3_reached", state(p).stage() == 3, state(p).describe()));
        step(mc -> {
            mc.options.keyShift.setDown(false);
            mc.setScreen(SmokeLedgerScreen.onTab("FACTIONS"));
        });
        step(mc -> shot(mc, "restoration-05-factions-stage3"));
        step(mc -> {
            check("client_synced_stage_3", FactionStanding.clientMilitiaStage == 3 && FactionStanding.clientMilitiaOrders[2] == 5,
                    "client stage " + FactionStanding.clientMilitiaStage + ", records order " + FactionStanding.clientMilitiaOrders[2] + "/8");
            closeScreen(mc);
            mc.options.keyShift.setDown(true);
        });
        // Stage 3: eight weapons, six recruits, the last three records.
        server(p -> {
            p.getInventory().clearContent();
            for (int k = 0; k < 8; k++) p.getInventory().setItem(k, new ItemStack(k % 2 == 0 ? Items.IRON_SWORD : ModItems.PIPE_WRENCH.get()));
        });
        for (int k = 0; k < 8; k++) {
            int slot = k;
            step(mc -> {
                select(mc, slot);
                interact(mc, captain);
            });
        }
        server(p -> {
            check("arms_taken", MilitiaOrders.progress(state(p), 1) == 8 && p.getInventory().getItem(7).isEmpty(),
                    "order " + MilitiaOrders.progress(state(p), 1) + "/8");
            residents.clear();
            p.getInventory().clearContent();
            for (int k = 0; k < 6; k++) {
                residents.add(spawnResident(p.serverLevel(), bx - 1.5 + k * 0.7, bz - 1.5, VillagerProfession.NONE).getId());
                p.getInventory().setItem(k, new ItemStack(ModItems.MILITIA_SPEAR.get()));
            }
            for (int n = 6; n <= 8; n++) p.getInventory().setItem(n, MilitiaRecords.stack(n));
        });
        for (int k = 0; k < 6; k++) {
            int index = k;
            step(mc -> {
                select(mc, index);
                interact(mc, residents.get(index));
            });
        }
        for (int k = 6; k <= 8; k++) {
            int slot = k;
            step(mc -> {
                select(mc, slot);
                interact(mc, captain);
            });
        }
        server(p -> {
            MilitiaState s = state(p);
            check("stage_4_reached", s.stage() == 4 && s.recordCount() == 8 && MilitiaOrders.forStage(4).isEmpty(), s.describe());
            // The world's record survives a save: written and read back.
            MilitiaState back = MilitiaState.loadForQa(s.save(new net.minecraft.nbt.CompoundTag(), p.registryAccess()), p.registryAccess());
            check("state_saved", back.stage() == 4 && back.recordCount() == 8 && back.strength() == s.strength(), back.describe());
            // The quest book's markers (HoleAdvancements): this player heard the orders, filed, contributed, recruited and
            // saw all four stages, so every one must be earned.
            List<String> missing = new ArrayList<>();
            for (String m : List.of("orders_heard", "record_filed", "contributed", "recruited", "stage_1", "stage_2", "stage_3", "stage_4")) {
                var marker = p.server.getAdvancements().get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("dorohedoro", "militia/" + m));
                if (marker == null || !p.getAdvancements().getOrStartProgress(marker).isDone()) missing.add(m);
            }
            check("quest_markers_earned", missing.isEmpty(), missing.isEmpty() ? "all 8 militia markers" : "missing " + missing);
        });
        step(mc -> {
            select(mc, 0);
            interact(mc, captain);
        });
        step(mc -> shot(mc, "restoration-06-mobilised-chat"));
        // Reading: the Charter and the Last Log in the book reader.
        server(p -> {
            p.getInventory().clearContent();
            p.getInventory().setItem(0, MilitiaRecords.stack(1));
            p.getInventory().setItem(1, MilitiaRecords.stack(8));
        });
        step(mc -> {
            mc.options.keyShift.setDown(false);
            select(mc, 0);
        });
        step(mc -> shot(mc, "restoration-07-record-held"));
        step(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
        step(mc -> {
            check("record_reader_opens", mc.screen instanceof BookViewScreen, "screen " + mc.screen);
            shot(mc, "restoration-08-record-charter");
        });
        step(mc -> {
            closeScreen(mc);
            select(mc, 1);
        });
        step(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
        step(mc -> {
            if (mc.screen != null) mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN, 0, 0);
        });
        step(mc -> shot(mc, "restoration-09-record-lastlog-2"));
        step(mc -> {
            if (mc.screen != null) mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN, 0, 0);
        });
        step(mc -> shot(mc, "restoration-10-record-lastlog-3"));
        step(mc -> closeScreen(mc));
        // Buying a copy of the Charter from the captain, through the real trade screen: a world made before the ruined
        // headquarters existed has no other copy, and the first order needs one.
        server(p -> {
            p.getInventory().clearContent();
            p.getInventory().setItem(0, new ItemStack(Items.EMERALD, 3));
        });
        step(mc -> {
            select(mc, 2);
            interact(mc, captain);
        });
        step(mc -> {
            charterOffer = -1;
            if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.MerchantScreen ms) {
                var offers = ms.getMenu().getOffers();
                for (int k = 0; k < offers.size(); k++)
                    if (MilitiaRecords.number(offers.get(k).getResult()) == MilitiaRecords.CHARTER) charterOffer = k;
                if (charterOffer >= 0) {
                    ms.getMenu().setSelectionHint(charterOffer);
                    ms.getMenu().tryMoveItems(charterOffer);
                    mc.getConnection().send(new net.minecraft.network.protocol.game.ServerboundSelectTradePacket(charterOffer));
                }
            }
            log("restoration: trade screen " + mc.screen + ", Charter offer " + charterOffer);
        });
        step(mc -> shot(mc, "restoration-11-charter-for-sale"));
        step(mc -> {
            if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.MerchantScreen ms)
                mc.gameMode.handleInventoryMouseClick(ms.getMenu().containerId, 2, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, mc.player);
        });
        step(mc -> closeScreen(mc));
        server(p -> {
            int charters = 0, emeralds = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack st = p.getInventory().getItem(i);
                if (MilitiaRecords.number(st) == MilitiaRecords.CHARTER) charters += st.getCount();
                if (st.is(Items.EMERALD)) emeralds += st.getCount();
            }
            check("charter_bought", charterOffer >= 0 && charters == 1 && emeralds == 0,
                    "offer " + charterOffer + ", Charters held " + charters + ", emeralds left " + emeralds + " (want 1 and 0)");
        });
    }

    private static int charterOffer = -1;

    // ------------------------------------------------------------------------------------------------- helpers

    private static MilitiaState state(ServerPlayer p) {
        return MilitiaState.get(p.server);
    }

    private static void check(String name, boolean ok, String detail) {
        log((ok ? "PASS" : "FAIL") + " restoration_" + name + ": " + detail);
    }

    private static void standing(ServerPlayer p, int militia) {
        FactionStanding.changeMilitia(p, militia - FactionStanding.of(p).militia(), "test");
    }

    private static void select(Minecraft mc, int slot) {
        if (mc.player != null) mc.player.getInventory().selected = slot;
    }

    private static void interact(Minecraft mc, int id) {
        Entity e = mc.level == null ? null : mc.level.getEntity(id);
        if (e == null || mc.player == null || mc.gameMode == null) {
            log("FAIL restoration_interact: no entity " + id + " on the client");
            return;
        }
        mc.gameMode.interact(mc.player, e, InteractionHand.MAIN_HAND);
    }

    private static boolean alive(ServerPlayer p, int id) {
        Entity e = p.serverLevel().getEntity(id);
        return e != null && e.isAlive();
    }

    private static MilitiaMemberEntity spawnMember(ServerLevel level, double x, double z) {
        MilitiaMemberEntity m = ModEntities.MILITIA.get().create(level);
        m.moveTo(x, by + 1, z, 180F, 0F);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.COMMAND, null);
        m.setRank(MilitiaMemberEntity.Rank.CAPTAIN);
        m.setNoAi(true);
        m.setPersistenceRequired();
        level.addFreshEntity(m);
        return m;
    }

    private static Villager spawnResident(ServerLevel level, double x, double z, VillagerProfession profession) {
        Villager v = EntityType.VILLAGER.create(level);
        v.moveTo(x, by + 1, z, 180F, 0F);
        v.setVillagerData(v.getVillagerData().setProfession(profession));
        v.setNoAi(true);
        level.addFreshEntity(v);
        return v;
    }

    /** {@code n} Cross-Eyes (or zombies) struck down by the player, as the death event sees a player's kill. */
    private static void kill(ServerPlayer p, int n, boolean crossEyes) {
        ServerLevel level = p.serverLevel();
        for (int k = 0; k < n; k++) {
            var mob = crossEyes ? ModEntities.CROSS_EYES.get().create(level) : EntityType.ZOMBIE.create(level);
            mob.moveTo(bx + 5.5, by + 1, bz + 5.5, 0F, 0F);
            mob.setNoAi(true);
            level.addFreshEntity(mob);
            mob.hurt(p.damageSources().playerAttack(p), 1000F);
        }
        log("restoration: " + n + (crossEyes ? " Cross-Eyes" : " zombies") + " killed by the player; " + state(p).describe());
    }
}
