package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Client look-check for the Hole Militia ({@code -Pqa_mode=militia}): one member of each rank (volunteer, hunter, Old
 * Guard, reformist, captain) stands in a row on a platform above spawn, photographed from the front, the back and
 * above, then a second row with the other faces. Delete {@code runs/qaclient/saves/clientqa-<seed>} first.
 */
final class MilitiaClientQa {
    private MilitiaClientQa() {}

    private static final String[] RANKS = {"volunteer", "hunter", "old_guard", "reformist", "captain"};
    private static int bx, bz, my;

    static void script(Minecraft mc, int t) {
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doWeatherCycle false");
            command(mc, "weather clear");
            command(mc, "time set 6000");
            command(mc, "gamemode spectator @a");
            mc.options.hideGui = true;
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            my = (int) Math.floor(ClientQa.home.y) + 30;
        } else if (t == 60 || t == 260) {
            int face = t == 60 ? 0 : 1;
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:polished_andesite", bx - 6, my, bz - 3, bx + 6, my, bz + 3));
            command(mc, String.format(Locale.ROOT, "kill @e[type=dorohedoro:militia_member]"));
            for (int i = 0; i < RANKS.length; i++) {
                command(mc, String.format(Locale.ROOT,
                        "summon dorohedoro:militia_member %d.5 %d %d.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Rotation:[0f,0f],Rank:\"%s\",Face:%d}",
                        bx - 4 + i * 2, my + 1, bz, RANKS[i], (face + i) % 3));
            }
            command(mc, camera(0));
        } else if (t == 120 || t == 320) {
            shot(mc, "militia-" + (t == 120 ? "a" : "b") + "-front");
            command(mc, camera(1));
        } else if (t == 180 || t == 380) {
            shot(mc, "militia-" + (t == 180 ? "a" : "b") + "-back");
            command(mc, camera(2));
        } else if (t == 240 || t == 440) {
            shot(mc, "militia-" + (t == 240 ? "a" : "b") + "-above");
            // Close on the last two: the suit's parts and the spear in the hand.
            if (t == 440) command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 146 12", bx + 5.5, my + 1.4, bz + 3.0));
        } else if (t == 480) {
            shot(mc, "militia-close");
            // The spear in the player's own hand and in the hotbar.
            mc.options.hideGui = false;
            command(mc, "gamemode creative @a");
            command(mc, "clear @a");
            command(mc, "give @a dorohedoro:militia_spear");
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 0 10", bx + 0.5, my + 1.0, bz - 4.5));
        } else if (t == 540) {
            shot(mc, "militia-spear-held");
        } else if (t == 560) {
            ClientQa.log("militia look-check complete, quitting");
            mc.stop();
        }
    }

    // ---- -Pqa_mode=patrol: a natural patrol, called by the spawner's own code, must walk its beat together. ----

    private static net.minecraft.world.phys.Vec3 start;
    private static int squadSize;

    static void patrol(Minecraft mc, int t) {
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doWeatherCycle false");
            command(mc, "weather clear");
            command(mc, "time set 6000");
            command(mc, "dorohedoro militia stage 3");
            command(mc, "dorohedoro militia spawning false");
            command(mc, "gamemode spectator @a");
            mc.options.hideGui = true;
        } else if (t == 80) {
            command(mc, "execute as @p at @s run dorohedoro militia patrol");
        } else if (t == 120 || t == 720) {
            var server = mc.getSingleplayerServer();
            if (server == null) return;
            boolean first = t == 120;
            server.execute(() -> {
                var members = server.overworld().getEntitiesOfClass(com.dorohedoro.hole.entity.MilitiaMemberEntity.class,
                        new net.minecraft.world.phys.AABB(server.overworld().getSharedSpawnPos()).inflate(200));
                if (members.isEmpty()) {
                    log("FAIL patrol_spawned: no militia found");
                    return;
                }
                net.minecraft.world.phys.Vec3 centre = net.minecraft.world.phys.Vec3.ZERO;
                double spread = 0;
                int leaders = 0;
                for (var m : members) {
                    centre = centre.add(m.position().scale(1.0 / members.size()));
                    if (m.isLeader()) leaders++;
                }
                for (var m : members) spread = Math.max(spread, m.position().distanceTo(centre));
                StringBuilder ranks = new StringBuilder();
                for (var m : members) ranks.append(m.rank().id).append(m.isLeader() ? "*" : "").append(' ');
                if (first) {
                    start = centre;
                    squadSize = members.size();
                    log((leaders == 1 ? "PASS" : "FAIL") + " patrol_spawned: " + members.size() + " members (" + ranks.toString().trim()
                            + "), " + leaders + " leader, around " + net.minecraft.core.BlockPos.containing(centre).toShortString());
                } else {
                    double moved = centre.distanceTo(start);
                    log((moved >= 4 ? "PASS" : "FAIL") + " patrol_walks_its_beat: centre moved " + String.format(Locale.ROOT, "%.1f", moved)
                            + " blocks in 30 seconds");
                    log((spread <= 14 ? "PASS" : "FAIL") + " patrol_keeps_together: widest member " + String.format(Locale.ROOT, "%.1f", spread)
                            + " blocks from the centre");
                    log((members.size() == squadSize ? "PASS" : "FAIL") + " patrol_stays: " + members.size() + " of " + squadSize + " still present");
                }
                // Watch from above and behind.
                String tp = String.format(Locale.ROOT, "tp @p %.1f %.1f %.1f 0 55", centre.x, centre.y + 9, centre.z - 6);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), tp);
            });
        } else if (t == 160) {
            shot(mc, "patrol-start");
        } else if (t == 760) {
            shot(mc, "patrol-30s");
        } else if (t == 800) {
            log("patrol check complete, quitting");
            mc.stop();
        }
    }

    // ---- -Pqa_mode=militiapost: the nearest generated militia post, empty, then garrisoned, then trading. ----

    private static com.dorohedoro.hole.worldgen.city.Rect post;
    private static int feetY;

    static void militiaPost(Minecraft mc, int t) {
        var server = mc.getSingleplayerServer();
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doWeatherCycle false");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "weather clear");
            command(mc, "time set 6000");
            command(mc, "dorohedoro militia spawning false");
            command(mc, "gamemode creative @a");
            mc.options.hideGui = true;
        } else if (t == 60 && server != null) {
            server.execute(() -> {
                var level = server.overworld();
                var player = server.getPlayerList().getPlayers().get(0);
                if (!(level.getChunkSource().getGenerator() instanceof com.dorohedoro.hole.worldgen.HoleChunkGenerator generator)) return;
                var spawn = level.getSharedSpawnPos();
                post = com.dorohedoro.hole.worldgen.city.MilitiaPost57.findNearestLot(generator.plan(level), spawn.getX(), spawn.getZ(), 1500);
                if (post == null) {
                    log("FAIL post_found: none within 1500");
                    return;
                }
                var yard = com.dorohedoro.hole.worldgen.city.MilitiaPost57.yardCentre(post);
                for (int cx = post.x0() >> 4; cx <= post.x1() >> 4; cx++) for (int cz = post.z0() >> 4; cz <= post.z1() >> 4; cz++) level.getChunk(cx, cz);
                for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
                    if (level.getBlockState(new net.minecraft.core.BlockPos(yard.getX(), y, yard.getZ())).is(com.dorohedoro.hole.registry.ModBlocks.CAMP_MARKER.get())) feetY = y + 2;
                }
                // What is there, for the log: everything above the yard floor, by block.
                java.util.Map<String, Integer> census = new java.util.TreeMap<>();
                for (var p : net.minecraft.core.BlockPos.betweenClosed(post.x0(), feetY - 1, post.z0(), post.x1(), feetY + 9, post.z1())) {
                    var state = level.getBlockState(p);
                    if (!state.isAir()) census.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), 1, Integer::sum);
                }
                log("post lot " + post + " feet y " + feetY + " census " + census);
                log("PASS post_found: " + yard.toShortString() + ", " + (int) Math.sqrt(yard.distSqr(spawn)) + " blocks from spawn");
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.teleportTo(level, yard.getX() + 0.5, feetY + 40, yard.getZ() + 0.5, 0F, 90F);
            });
        } else if (t == 140) shot(mc, "militia-post-above");
        else if (t == 150 && post != null) {
            int cx = ((post.x0() + 1) + (post.x1() - 1)) >> 1;
            command(mc, String.format(Locale.ROOT, "tp @p %d.5 %d %d.5 180 12", cx, feetY + 1, post.z1() + 8));
        } else if (t == 270 && server != null && post != null) {
            server.execute(() -> {
                var members = server.overworld().getEntitiesOfClass(com.dorohedoro.hole.entity.MilitiaMemberEntity.class,
                        new net.minecraft.world.phys.AABB(post.x0(), feetY - 3, post.z0(), post.x1() + 1, feetY + 6, post.z1() + 1));
                long captains = members.stream().filter(m -> m.rank() == com.dorohedoro.hole.entity.MilitiaMemberEntity.Rank.CAPTAIN).count();
                long homed = members.stream().filter(net.minecraft.world.entity.PathfinderMob::hasRestriction).count();
                StringBuilder ranks = new StringBuilder();
                for (var m : members) ranks.append(m.rank().id).append(' ');
                log((members.size() >= 6 && captains >= 1 && homed == members.size() ? "PASS" : "FAIL") + " post_garrison_arrives: "
                        + members.size() + " members (" + ranks.toString().trim() + "), " + homed + " tied to the post");
            });
        } else if (t == 280) shot(mc, "militia-post-gate");
        else if (t == 290 && post != null) {
            command(mc, String.format(Locale.ROOT, "tp @p %d.5 %d %d.5 180 -8", hqX(), feetY + 1, post.z0() + 17));
        } else if (t == 330) shot(mc, "militia-hq-front");
        else if (t == 340 && post != null) {
            command(mc, String.format(Locale.ROOT, "tp @p %d.5 %d %d.5 180 15", hqX(), feetY, post.z0() + 9));
        } else if (t == 380) shot(mc, "militia-hq-hall");
        else if (t == 390 && post != null) {
            command(mc, String.format(Locale.ROOT, "tp @p %d.5 %d %d.5 180 15", hqX() - 5, feetY + 5, post.z0() + 8));
        } else if (t == 430) shot(mc, "militia-hq-barracks");
        else if (t == 440 && post != null) {
            command(mc, String.format(Locale.ROOT, "tp @p %d.5 %d %d.5 160 15", hqX() + 3, feetY + 9, post.z0() + 8));
        } else if (t == 480) shot(mc, "militia-hq-command");
        else if (t == 490 && post != null) {
            command(mc, String.format(Locale.ROOT, "tp @p %d.5 %d %d.5 200 25", post.x0() + 2, feetY + 7, post.z1() - 3));
        } else if (t == 530) shot(mc, "militia-post-tower");
        else if (t == 540 && server != null && post != null) {
            mc.options.hideGui = false;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayers().get(0);
                var members = server.overworld().getEntitiesOfClass(com.dorohedoro.hole.entity.MilitiaMemberEntity.class,
                        new net.minecraft.world.phys.AABB(post.x0(), feetY - 3, post.z0(), post.x1() + 1, feetY + 6, post.z1() + 1));
                if (members.isEmpty()) return;
                var member = members.get(0);
                player.teleportTo(server.overworld(), member.getX(), member.getY(), member.getZ() + 2, 180F, 10F);
                member.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
                log((player.containerMenu instanceof net.minecraft.world.inventory.MerchantMenu ? "PASS" : "FAIL")
                        + " post_militia_trade_at_neutral: menu " + player.containerMenu.getClass().getSimpleName());
            });
        } else if (t == 580) shot(mc, "militia-post-trading");
        else if (t == 600) {
            closeScreen(mc);
            log("militia post check complete, quitting");
            mc.stop();
        }
    }

    // ---- -Pqa_mode=wearables: every faction outfit on an armour stand, front and back, then the icons in the hotbar. ----

    static void wearables(Minecraft mc, int t) {
        var server = mc.getSingleplayerServer();
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "weather clear");
            command(mc, "time set 6000");
            command(mc, "gamemode spectator @a");
            mc.options.hideGui = true;
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            my = (int) Math.floor(ClientQa.home.y) + 30;
        } else if (t == 60 && server != null) {
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:polished_andesite", bx - 7, my, bz - 3, bx + 7, my, bz + 3));
            server.execute(() -> {
                var level = server.overworld();
                for (int i = 0; i <= RANKS.length; i++) {
                    var stand = new net.minecraft.world.entity.decoration.ArmorStand(level, bx - 5 + i * 2 + 0.5, my + 1, bz + 0.5);
                    stand.setYRot(0F);
                    stand.setNoGravity(true);
                    if (i < RANKS.length) {
                        stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(com.dorohedoro.hole.registry.ModWearables.MASKS.get(RANKS[i]).get()));
                        stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(com.dorohedoro.hole.registry.ModWearables.COATS.get(RANKS[i]).get()));
                        stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new net.minecraft.world.item.ItemStack(com.dorohedoro.hole.registry.ModWearables.MILITIA_TROUSERS.get()));
                    } else {
                        stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(com.dorohedoro.hole.registry.ModWearables.CROSS_EYES_JACKET.get()));
                    }
                    level.addFreshEntity(stand);
                }
            });
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 6", bx + 0.5, my + 1.9, bz + 8.5));
        } else if (t == 120) {
            shot(mc, "wearables-front");
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 0 6", bx + 0.5, my + 1.9, bz - 7.5));
        } else if (t == 180) {
            shot(mc, "wearables-back");
            mc.options.hideGui = false;
            command(mc, "gamemode creative @a");
            if (server != null) server.execute(() -> {
                var player = server.getPlayerList().getPlayers().get(0);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                java.util.List<net.minecraft.world.item.Item> items = new java.util.ArrayList<>();
                for (String r : RANKS) items.add(com.dorohedoro.hole.registry.ModWearables.MASKS.get(r).get());
                items.add(com.dorohedoro.hole.registry.ModWearables.MILITIA_TROUSERS.get());
                items.add(com.dorohedoro.hole.registry.ModWearables.CROSS_EYES_JACKET.get());
                items.add(net.minecraft.world.item.Items.LEATHER_HELMET);
                items.add(net.minecraft.world.item.Items.LEATHER_CHESTPLATE);
                for (int i = 0; i < 9; i++) player.getInventory().setItem(i, new net.minecraft.world.item.ItemStack(items.get(i)));
            });
        } else if (t == 230) {
            shot(mc, "wearables-icons-1");
            if (server != null) server.execute(() -> {
                var player = server.getPlayerList().getPlayers().get(0);
                for (int i = 0; i < 9; i++) player.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
                int i = 0;
                for (String r : RANKS) player.getInventory().setItem(i++, new net.minecraft.world.item.ItemStack(com.dorohedoro.hole.registry.ModWearables.COATS.get(r).get()));
                player.getInventory().setItem(i++, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_LEGGINGS));
                player.getInventory().setItem(i, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE));
            });
        } else if (t == 280) {
            shot(mc, "wearables-icons-2");
        } else if (t == 300) {
            log("wearables look-check complete, quitting");
            mc.stop();
        }
    }

    // ---- -Pqa_mode=spear: the spear's poses. Three members side by side (at rest, in guard, mid-thrust) in profile and
    // from the front; then the player draws the spear back (first and third person) and lets go to stab a husk 4 blocks
    // off, which must be hurt.

    private static float huskHealth;

    static void spear(Minecraft mc, int t) {
        var server = mc.getSingleplayerServer();
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doWeatherCycle false");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "weather clear");
            command(mc, "time set 6000");
            command(mc, "gamemode spectator @a");
            mc.options.hideGui = true;
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            my = (int) Math.floor(ClientQa.home.y) + 30;
        } else if (t == 60 && server != null) {
            // In profile: in a row along x, facing east, five apart so the spears clear each other.
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:polished_andesite", bx - 9, my, bz - 10, bx + 9, my, bz + 4));
            line(mc, server, 5, -90);
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 5", bx + 0.5, my + 1.9, bz + 9.5));
        } else if (t == 70 || t == 143) {
            guard(server);
        } else if (t == 120) {
            shot(mc, "spear-profile-guard");
        } else if (t == 130 || t == 200) {
            thrust(mc);
        } else if (t == 133) {
            shot(mc, "spear-profile-thrust");
            // From the front: three apart along x, facing south.
            line(mc, server, 3, 0);
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 155 10", bx + 3.5, my + 2.4, bz + 6.5));
        } else if (t == 190) {
            shot(mc, "spear-front-guard");
        } else if (t == 203) {
            shot(mc, "spear-front-thrust");
            // The player's turn: a husk (it does not burn) behind them, so the draw is shot facing open ground first.
            mc.options.hideGui = false;
            command(mc, "kill @e[type=dorohedoro:militia_member]");
            command(mc, "gamemode creative @a");
            command(mc, "clear @a");
            command(mc, "give @a dorohedoro:militia_spear");
            command(mc, String.format(Locale.ROOT, "summon minecraft:husk %d.5 %d %d.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Rotation:[0f,0f]}", bx, my + 1, bz - 9));
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 0 0", bx + 0.5, my + 1.0, bz - 4.5));
        } else if (t == 230) {
            mc.gui.getChat().clearMessages(false);
        } else if (t == 250) {
            mc.options.keyUse.setDown(true);
        } else if (t == 275) {
            shot(mc, "spear-draw-first");
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        } else if (t == 290) {
            shot(mc, "spear-draw-third");
        } else if (t == 295) {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            boolean drawing = mc.player != null && mc.player.isUsingItem();
            log((drawing ? "PASS" : "FAIL") + " spear_draws_while_held: using " + drawing);
            mc.options.keyUse.setDown(false);
        } else if (t == 300 && server != null) {
            // Turn on the husk (four and a half blocks off), draw, let go.
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 0", bx + 0.5, my + 1.0, bz - 4.5));
            server.execute(() -> {
                var husks = server.overworld().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, box());
                huskHealth = husks.isEmpty() ? -1 : husks.get(0).getHealth();
            });
        } else if (t == 325) {
            mc.options.keyUse.setDown(true);
        } else if (t == 345) {
            mc.options.keyUse.setDown(false);
        } else if (t == 370 && server != null) {
            server.execute(() -> {
                var husks = server.overworld().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, box());
                float now = husks.isEmpty() ? -1 : husks.get(0).getHealth();
                log((huskHealth > 0 && now < huskHealth ? "PASS" : "FAIL") + " spear_stab_reaches_four_blocks: husk " + huskHealth + " -> " + now);
            });
        } else if (t == 375) {
            // Vanilla's trident drawn the same way, for comparison: the spear's raised pose must sit as the trident does.
            command(mc, "clear @a");
            command(mc, "give @a minecraft:trident");
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 0 0", bx + 0.5, my + 1.0, bz - 4.5));
        } else if (t == 395) {
            mc.gui.getChat().clearMessages(false);
            mc.options.keyUse.setDown(true);
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        } else if (t == 415) {
            shot(mc, "spear-trident-third");
        } else if (t == 425) {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.options.keyUse.setDown(false);
        } else if (t == 440) {
            log("spear look-check complete, quitting");
            mc.stop();
        }
    }

    /** Three members in a row along x, {@code gap} apart, facing {@code yaw}: at rest, in guard, in guard (to thrust). */
    private static void line(Minecraft mc, net.minecraft.server.MinecraftServer server, int gap, int yaw) {
        command(mc, "kill @e[type=dorohedoro:militia_member]");
        String[] ranks = {"volunteer", "captain", "hunter"};
        for (int i = 0; i < 3; i++) {
            command(mc, String.format(Locale.ROOT,
                    "summon dorohedoro:militia_member %d.5 %d %d.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Rotation:[%df,0f],Rank:\"%s\",Face:%d}",
                    bx + (i - 1) * gap, my + 1, bz, yaw, ranks[i], i));
        }
    }

    /** Put the middle and eastern members into their guard (once the summons have landed). */
    private static void guard(net.minecraft.server.MinecraftServer server) {
        if (server != null) server.execute(() -> {
            for (var m : members(server)) if (m.getX() > bx - 0.5) m.setAggressive(true);
        });
    }

    /** Start the third member's blow on this client, so the frame a few ticks on is mid-thrust. */
    private static void thrust(Minecraft mc) {
        if (mc.level == null) return;
        for (var m : mc.level.getEntitiesOfClass(com.dorohedoro.hole.entity.MilitiaMemberEntity.class, box())) {
            if (m.getX() > bx + 1.5) m.fight().start(com.dorohedoro.hole.entity.fight.Move.THRUST, null);
        }
    }

    private static java.util.List<com.dorohedoro.hole.entity.MilitiaMemberEntity> members(net.minecraft.server.MinecraftServer server) {
        return server.overworld().getEntitiesOfClass(com.dorohedoro.hole.entity.MilitiaMemberEntity.class, box());
    }

    private static net.minecraft.world.phys.AABB box() {
        return new net.minecraft.world.phys.AABB(bx - 8, my - 2, bz - 12, bx + 8, my + 6, bz + 6);
    }

    // ---- -Pqa_mode=swing: mobs that are not monsters must still draw their blows (an En goon, three of the Cast, a
    // Militia member): each is made to begin the first blow of its combination on this client (entity.fight), and a few
    // ticks on it must be part-way through.

    private static final String[] SWINGERS = {"en_goon", "noi", "ebisu", "jonson", "militia_member"};

    static void swing(Minecraft mc, int t) {
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "weather clear");
            command(mc, "time set 6000");
            command(mc, "gamemode spectator @a");
            mc.options.hideGui = true;
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            my = (int) Math.floor(ClientQa.home.y) + 30;
        } else if (t == 60) {
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:polished_andesite", bx - 8, my, bz - 4, bx + 8, my, bz + 4));
            for (int i = 0; i < SWINGERS.length; i++) {
                command(mc, String.format(Locale.ROOT,
                        "summon dorohedoro:%s %d.5 %d %d.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Rotation:[0f,0f]}",
                        SWINGERS[i], bx - 6 + i * 3, my + 1, bz));
            }
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 8", bx + 0.5, my + 2.2, bz + 9.5));
        } else if (t == 120) {
            shot(mc, "swing-rest");
        } else if (t == 130 && mc.level != null) {
            for (var e : mc.level.getEntitiesOfClass(net.minecraft.world.entity.PathfinderMob.class, box())) {
                if (e instanceof com.dorohedoro.hole.entity.fight.Fighter f && f.fightStyle().combo.length > 0)
                    f.fight().start(f.fightStyle().combo[0], null);
            }
        } else if (t == 133 && mc.level != null) {
            shot(mc, "swing-mid");
            var seen = new java.util.TreeMap<String, Float>();
            for (var e : mc.level.getEntitiesOfClass(net.minecraft.world.entity.PathfinderMob.class, box())) {
                if (e instanceof com.dorohedoro.hole.entity.fight.Fighter f)
                    seen.put(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(), f.fight().progress(0.0F));
            }
            for (String id : SWINGERS) {
                Float anim = seen.get(id);
                log((anim != null && anim > 0.0F ? "PASS" : "FAIL") + " swing_drawn_" + id + ": arm "
                        + (anim == null ? "missing" : String.format(Locale.ROOT, "%.2f", anim)) + " of the way through the blow");
            }
        } else if (t == 150) {
            log("swing look-check complete, quitting");
            mc.stop();
        }
    }

    // ---- -Pqa_mode=brawl: two Militia members, their AI on, fight a husk that stands still and will not die (1000
    // health). Shot whenever a member is caught mid-stab (at most four, spaced), and once in guard between blows.

    private static int stabs, guards, brawlShots, lastShot;
    private static boolean guardShot;
    private static double closest = Double.MAX_VALUE;

    static void brawl(Minecraft mc, int t) {
        brawl(mc, t, false);
    }

    /**
     * The brawl filmed ({@code -Pqa_mode=brawlfilm}): the camera nearer, and from five seconds in, a frame every other
     * tick for five seconds ({@code qa-film-NNN.png}), for an animated picture of the stab. No checks.
     */
    static void brawl(Minecraft mc, int t, boolean film) {
        if (film && t > 60 && t < 600) {
            if (t == 61) command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 14", bx + 0.5, my + 2.6, bz + 5.2));
            if (t >= 200 && t < 300 && t % 2 == 0) shot(mc, String.format(Locale.ROOT, "film-%03d", (t - 200) / 2));
            if (t == 320) {
                log("brawl film complete, quitting");
                mc.stop();
            }
            if (t != 70) return;
        }
        var server = mc.getSingleplayerServer();
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "weather clear");
            command(mc, "time set 6000");
            command(mc, "gamemode spectator @a");
            mc.options.hideGui = true;
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            my = (int) Math.floor(ClientQa.home.y) + 30;
        } else if (t == 60) {
            // A fenced floor, so nobody wanders off it.
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:polished_andesite", bx - 8, my, bz - 4, bx + 8, my, bz + 4));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:iron_bars", bx - 8, my + 1, bz - 4, bx + 8, my + 1, bz - 4));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:iron_bars", bx - 8, my + 1, bz - 4, bx - 8, my + 1, bz + 4));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:iron_bars", bx + 8, my + 1, bz - 4, bx + 8, my + 1, bz + 4));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:iron_bars", bx - 8, my + 1, bz + 4, bx + 8, my + 1, bz + 4));
            command(mc, String.format(Locale.ROOT, "summon minecraft:husk %d.5 %d %d.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Rotation:[0f,0f]}", bx, my + 1, bz));
            command(mc, String.format(Locale.ROOT, "summon dorohedoro:militia_member %d.5 %d %d.5 {PersistenceRequired:1b,Silent:1b,Rank:\"hunter\",Face:1,Rotation:[-90f,0f]}", bx - 5, my + 1, bz));
            command(mc, String.format(Locale.ROOT, "summon dorohedoro:militia_member %d.5 %d %d.5 {PersistenceRequired:1b,Silent:1b,Rank:\"captain\",Face:2,Rotation:[90f,0f]}", bx + 5, my + 1, bz));
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 12", bx + 0.5, my + 2.8, bz + 8.5));
        } else if (t == 70 && server != null) {
            server.execute(() -> {
                for (var h : server.overworld().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, box())) {
                    h.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
                    h.setHealth(1000);
                }
            });
        } else if (t > 90 && t < 600 && mc.level != null) {
            boolean stabbing = false, guarding = false;
            for (var m : mc.level.getEntitiesOfClass(com.dorohedoro.hole.entity.MilitiaMemberEntity.class, box())) {
                if (!m.isAggressive()) continue;
                var move = m.fight().move();
                float anim = m.fight().progress(0.0F);
                if (move.kind == com.dorohedoro.hole.entity.fight.Move.Kind.STRIKE && anim > 0.25F && anim < 0.75F) stabbing = true;
                else if (move == com.dorohedoro.hole.entity.fight.Move.NONE) guarding = true;
            }
            for (var m : mc.level.getEntitiesOfClass(com.dorohedoro.hole.entity.MilitiaMemberEntity.class, box())) {
                if (!m.isAggressive() || !m.fight().busy()) continue;
                for (var h : mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, box())) {
                    closest = Math.min(closest, Math.sqrt(m.distanceToSqr(h.getX(), m.getY(), h.getZ())));
                }
            }
            if (stabbing) stabs++;
            if (guarding) guards++;
            if (stabbing && brawlShots < 4 && t - lastShot >= 25) {
                shot(mc, "brawl-stab-" + (++brawlShots));
                lastShot = t;
            } else if (guarding && !stabbing && !guardShot && t > 150) {
                shot(mc, "brawl-guard");
                guardShot = true;
            }
        } else if (t == 600 && server != null) {
            server.execute(() -> {
                var husks = server.overworld().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, box());
                float health = husks.isEmpty() ? -1 : husks.get(0).getHealth();
                log((health >= 0 && health < 1000 ? "PASS" : "FAIL") + " brawl_militia_hit_the_husk: husk at " + health + " of 1000");
            });
            log((guards > 0 ? "PASS" : "FAIL") + " brawl_guard_seen: " + guards + " ticks in guard");
            log((stabs > 0 ? "PASS" : "FAIL") + " brawl_stab_seen: " + stabs + " ticks mid-stab, " + brawlShots + " shots");
            // Spearmen strike from the spear's length: neither stands closer than 1.6 blocks (centre to centre) while
            // fighting. Vanilla's arm's reach would put them at about 1.2.
            log((closest >= 1.6 ? "PASS" : "FAIL") + " brawl_spear_length_kept: closest " + String.format(Locale.ROOT, "%.2f", closest)
                    + " blocks from the husk while striking");
        } else if (t == 620) {
            log("brawl look-check complete, quitting");
            mc.stop();
        }
    }

    // ---- -Pqa_mode=feud: a militia volunteer and a Cross-Eye on one platform must go for each other unprovoked. ----

    private static boolean militiaTargeted, gangTargeted;

    static void feud(Minecraft mc, int t) {
        var server = mc.getSingleplayerServer();
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doMobSpawning false");
            command(mc, "time set 6000");
            command(mc, "gamemode spectator @a");
            mc.options.hideGui = true;
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            my = (int) Math.floor(ClientQa.home.y) + 30;
        } else if (t == 60) {
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:polished_andesite", bx - 8, my, bz - 4, bx + 8, my, bz + 4));
            command(mc, String.format(Locale.ROOT, "summon dorohedoro:militia_member %d.5 %d %d.5 {PersistenceRequired:1b,Rank:\"volunteer\",Face:0}", bx - 4, my + 1, bz));
            command(mc, String.format(Locale.ROOT, "summon dorohedoro:cross_eyes %d.5 %d %d.5 {PersistenceRequired:1b}", bx + 4, my + 1, bz));
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 30", bx + 0.5, my + 5.0, bz + 9.5));
        } else if (t > 60 && t < 360 && t % 10 == 0 && server != null) {
            server.execute(() -> {
                var box = new net.minecraft.world.phys.AABB(bx - 10, my - 2, bz - 6, bx + 10, my + 6, bz + 6);
                for (var m : server.overworld().getEntitiesOfClass(com.dorohedoro.hole.entity.MilitiaMemberEntity.class, box)) {
                    if (m.getTarget() instanceof com.dorohedoro.hole.entity.CrossEyesEntity) militiaTargeted = true;
                }
                for (var c : server.overworld().getEntitiesOfClass(com.dorohedoro.hole.entity.CrossEyesEntity.class, box)) {
                    if (c.getTarget() instanceof com.dorohedoro.hole.entity.MilitiaMemberEntity) gangTargeted = true;
                }
            });
        } else if (t == 120) shot(mc, "feud");
        else if (t == 370) {
            log((militiaTargeted ? "PASS" : "FAIL") + " militia_attack_cross_eyes_on_sight: " + militiaTargeted);
            log((gangTargeted ? "PASS" : "FAIL") + " cross_eyes_attack_militia_on_sight: " + gangTargeted);
            mc.stop();
        }
    }

    /** The headquarters' centre column: the middle of the walled yard. */
    private static int hqX() {
        return ((post.x0() + 1) + (post.x1() - 1)) >> 1;
    }

    private static String camera(int a) {
        double x = bx + 0.5, y = my + 1, z = bz + 0.5;
        return switch (a) {
            case 0 -> String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 8", x, y + 0.6, z + 6.5);
            case 1 -> String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 0 8", x, y + 0.6, z - 6.5);
            default -> String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 50", x, y + 5.0, z + 4.5);
        };
    }
}
