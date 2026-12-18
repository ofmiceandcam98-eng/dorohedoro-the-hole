package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterAttachments;
import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.character.CharacterProfile;
import com.dorohedoro.hole.hazard.ToxinExposure;
import com.dorohedoro.hole.registry.ModItems;
import com.dorohedoro.hole.registry.ModWearables;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Phase 5's gear against the Hole ({@code -Pqa_mode=gear}): the respirator, the rain cloak and the medical bandage.
 * Each recipe in a table; the two wearables on armour stands (alone, together, the cloak's hood over an iron helmet, and
 * mid-stride so the skirt parts) and on the player, front and back; then, on a platform under the open sky in the Hole
 * with the weather turned foul and the player made a sorcerer (so the rain is toxic to them), the exposure gained in ten
 * seconds bare, in the respirator and in the cloak; the respirator's wear and its faster recovery; an ash snowball with
 * and without it; and a bandage's heal.
 */
final class GearClientQa {
    private GearClientQa() {}

    private static final String[] RECIPES = {"respirator", "rain_cloak", "medical_bandage"};
    private static final int START = 60, STEP = 50, SHOW = START + RECIPES.length * STEP + 10, TEST = SHOW + 200;
    private static int bx, by, bz;
    private static int stage;

    static void script(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamemode creative @a");
            command(mc, "time set 6000");
            command(mc, "weather clear");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "gamerule doWeatherCycle false");
            mc.options.hideGui = false;
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            by = (int) Math.floor(ClientQa.home.y) + 30;
        } else if (t >= START && t < START + RECIPES.length * STEP && server != null) {
            int i = (t - START) / STEP, phase = (t - START) % STEP;
            if (phase == 0) server.execute(() -> RecipesClientQa.open(server, RECIPES[i]));
            else if (phase == 35) shot(mc, "gear-" + String.format("%02d", i + 1) + "-" + RECIPES[i]);
            else if (phase == 45) server.execute(() -> server.getPlayerList().getPlayers().get(0).closeContainer());
        } else if (t == SHOW) {
            mc.options.hideGui = true;
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:spruce_planks", bx - 8, by, bz - 11, bx + 8, by, bz + 11));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", bx - 8, by + 1, bz - 11, bx + 8, by + 6, bz + 11));
            String[] gear = {
                    "{},{},{},{id:\"dorohedoro:respirator\",count:1}",
                    "{},{},{id:\"dorohedoro:rain_cloak\",count:1},{}",
                    "{},{},{id:\"dorohedoro:rain_cloak\",count:1},{id:\"dorohedoro:respirator\",count:1}",
                    "{},{},{id:\"dorohedoro:rain_cloak\",count:1},{id:\"minecraft:iron_helmet\",count:1}",
                    "{},{},{id:\"dorohedoro:rain_cloak\",count:1},{id:\"dorohedoro:respirator\",count:1}"};
            for (int i = 0; i < gear.length; i++) {
                String pose = i == 4 ? ",Pose:{LeftLeg:[-30f,0f,0f],RightLeg:[30f,0f,0f],LeftArm:[30f,0f,0f],RightArm:[-30f,0f,0f]}" : "";
                command(mc, String.format(Locale.ROOT,
                        "summon minecraft:armor_stand %.1f %d %.1f {NoGravity:1b,ShowArms:1b,NoBasePlate:1b,Rotation:[0f,0f],Tags:[\"qa_gear\"],ArmorItems:[%s]%s}",
                        bx - 6.0 + i * 3, by + 1, bz + 0.5, gear[i], pose));
            }
        } else if (t == SHOW + 10) {
            command(mc, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f 180 8", bx + 0.5, by + 1.0, bz + 9.5));
        } else if (t == SHOW + 40) {
            shot(mc, "gear-stands-front");
            command(mc, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f 0 8", bx + 0.5, by + 1.0, bz - 8.5));
        } else if (t == SHOW + 70) {
            shot(mc, "gear-stands-back");
            // Close on the pair worn together, and on the hood over a helmet.
            command(mc, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f 160 15", bx + 0.2, by + 2.4, bz + 3.4));
        } else if (t == SHOW + 100) {
            shot(mc, "gear-stands-close");
            command(mc, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f 210 25", bx + 2.6, by + 2.6, bz + 2.6));
        } else if (t == SHOW + 125) {
            shot(mc, "gear-stands-close-side");
            command(mc, "kill @e[tag=qa_gear]");
            if (server != null) server.execute(() -> {
                ServerPlayer p = player(server);
                p.getInventory().clearContent();
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModWearables.RESPIRATOR.get()));
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModWearables.RAIN_CLOAK.get()));
            });
            command(mc, String.format(Locale.ROOT, "tp @a %.1f %d %.1f 0 0", bx + 0.5, by + 1, bz + 0.5));
        } else if (t == SHOW + 135) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        } else if (t == SHOW + 155) {
            shot(mc, "gear-worn-front");
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (t == SHOW + 175) {
            shot(mc, "gear-worn-back");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        } else if (t >= TEST && server != null) {
            test(mc, server, t - TEST);
        }
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    /** Ten seconds per trial; each step runs on the server thread. */
    private static void test(Minecraft mc, MinecraftServer server, int t) {
        if (t == 0) {
            command(mc, "gamemode survival @a");
            command(mc, "weather rain");
            server.execute(() -> {
                ServerPlayer p = player(server);
                p.setData(CharacterAttachments.PROFILE, new CharacterProfile("sorcerer", "mushroom", "", "qa", true, 1));
                p.getFoodData().setFoodLevel(10);
                BlockPos head = BlockPos.containing(p.getEyePosition());
                var biome = p.serverLevel().getBiome(head);
                log("INFO gear_weather: " + biome.unwrapKey().map(k -> k.location().toString()).orElse("?") + ", "
                        + biome.value().getPrecipitationAt(head) + ", open sky " + p.serverLevel().canSeeSky(head));
            });
        }
        if (t == 20) trial(server, null, null);
        if (t == 220) server.execute(() -> {
            int e = ToxinExposure.get(player(server));
            check("gear_bare_weather_builds_exposure", e >= 15, e + " in 10 seconds bare in the Hole's weather");
        });
        if (t == 225) trial(server, ModWearables.RESPIRATOR.get(), null);
        if (t == 425) server.execute(() -> {
            ServerPlayer p = player(server);
            int e = ToxinExposure.get(p);
            int wear = p.getItemBySlot(EquipmentSlot.HEAD).getDamageValue();
            check("gear_respirator_filters_weather", e == 0, e + " in 10 seconds in the respirator");
            check("gear_respirator_wears_as_it_filters", wear >= 1 && wear <= 3, wear + " points worn in 10 seconds of filtering");
        });
        if (t == 430) trial(server, null, ModWearables.RAIN_CLOAK.get());
        if (t == 630) server.execute(() -> {
            int e = ToxinExposure.get(player(server));
            check("gear_rain_cloak_keeps_weather_off", e == 0, e + " in 10 seconds in the rain cloak, no helmet");
        });
        if (t == 635) {
            command(mc, "weather clear");
            server.execute(() -> {
                ServerPlayer p = player(server);
                equip(p, ModWearables.RESPIRATOR.get(), null);
                ToxinExposure.clear(p);
                ToxinExposure.add(p, 300, "generic");
            });
        }
        if (t == 835) server.execute(() -> {
            int e = ToxinExposure.get(player(server));
            check("gear_respirator_speeds_recovery", e >= 200 && e <= 220, "300 fell to " + e + " in 10 seconds (bare it falls to 240)");
        });
        if (t == 840) snowball(mc, server, true);
        if (t == 870) server.execute(() -> {
            int e = ToxinExposure.get(player(server));
            check("gear_respirator_halves_ash_snowball", e >= 40 && e <= 60, e + " after a hit in the respirator (120 bare)");
        });
        if (t == 875) snowball(mc, server, false);
        if (t == 905) server.execute(() -> {
            int e = ToxinExposure.get(player(server));
            check("gear_ash_snowball_bare", e >= 100 && e <= 120, e + " after a hit bare");
        });
        if (t == 910) server.execute(() -> {
            ServerPlayer p = player(server);
            equip(p, null, null);
            p.setHealth(10.0F);
            p.getInventory().selected = 0;
            p.getInventory().setItem(0, new ItemStack(ModItems.MEDICAL_BANDAGE.get(), 4));
        });
        if (t == 920) mc.options.keyUse.setDown(true);
        if (t == 960) mc.options.keyUse.setDown(false);
        if (t == 965) server.execute(() -> {
            ServerPlayer p = player(server);
            float hp = p.getHealth();
            int left = p.getInventory().getItem(0).getCount();
            check("gear_bandage_heals_two_hearts", hp >= 13.9F && hp <= 14.6F, "health 10 -> " + hp);
            check("gear_bandage_used_up", left == 3, left + " bandages left of 4");
            check("gear_bandage_cooldown", p.getCooldowns().isOnCooldown(ModItems.MEDICAL_BANDAGE.get()), "on cooldown after use");
            var enchantments = server.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
            var protection = enchantments.getHolderOrThrow(Enchantments.PROTECTION).value();
            check("gear_takes_protection", protection.canEnchant(new ItemStack(ModWearables.RESPIRATOR.get()))
                    && protection.canEnchant(new ItemStack(ModWearables.RAIN_CLOAK.get())), "respirator and cloak");
            var respirator = new ItemStack(ModWearables.RESPIRATOR.get());
            check("gear_respirator_mends_with_charcoal", respirator.getItem().isValidRepairItem(respirator, new ItemStack(Items.CHARCOAL)), "charcoal");
        });
        // The rain: the snowfields test spot snows, so find the nearest Hole district where it rains, and stand the
        // sorcerer on a platform in it: bare, in an iron helmet, in the respirator, in the cloak.
        if (t == 975) server.execute(() -> rainSpot(server));
        if (t == 1000) command(mc, "weather rain");
        Object[][] rain = {{null, null, 30, 50, "bare"}, {Items.IRON_HELMET, null, 15, 25, "in an iron helmet"},
                {ModWearables.RESPIRATOR.get(), null, 0, 0, "in the respirator"}, {null, ModWearables.RAIN_CLOAK.get(), 0, 0, "in the rain cloak"}};
        for (int i = 0; i < rain.length; i++) {
            Object[] r = rain[i];
            int at = 1010 + i * 210;
            if (t == at) trial(server, (net.minecraft.world.item.Item) r[0], (net.minecraft.world.item.Item) r[1]);
            if (t == at + 200) server.execute(() -> {
                int e = ToxinExposure.get(player(server));
                check("gear_sorcerer_rain_" + ((String) r[4]).replace(' ', '_'), e >= (int) r[2] && e <= (int) r[3],
                        e + " in 10 seconds of rain " + r[4] + " (expected " + r[2] + " to " + r[3] + ")");
            });
        }
        if (t == 1010 + rain.length * 210 + 5) {
            log("gear check complete, quitting");
            mc.stop();
        }
    }

    /** The nearest Hole district where it rains rather than snows at this height; a platform there, the player on it. */
    private static void rainSpot(MinecraftServer server) {
        ServerPlayer p = player(server);
        var level = p.serverLevel();
        // Sampled at platform height, ring by ring outward, from the biome source (no chunks generated).
        var source = level.getChunkSource().getGenerator().getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        BlockPos at = null;
        net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome = null;
        search:
        for (int ring = 1; ring <= 60; ring++) {
            for (int dx = -ring; dx <= ring; dx++) for (int dz = -ring; dz <= ring; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                int x = p.getBlockX() + dx * 64, z = p.getBlockZ() + dz * 64;
                var b = source.getNoiseBiome(net.minecraft.core.QuartPos.fromBlock(x), net.minecraft.core.QuartPos.fromBlock(110),
                        net.minecraft.core.QuartPos.fromBlock(z), sampler);
                boolean hole = b.unwrapKey().map(k -> k.location().getNamespace().equals("dorohedoro") && k.location().getPath().startsWith("hole_")).orElse(false);
                if (hole && b.value().getPrecipitationAt(new BlockPos(x, 110, z)) == net.minecraft.world.level.biome.Biome.Precipitation.RAIN) {
                    at = new BlockPos(x, 110, z);
                    biome = b;
                    break search;
                }
            }
        }
        if (at == null) {
            log("FAIL gear_rain_spot: no Hole district where it rains within 3840 blocks");
            return;
        }
        var found = com.mojang.datafixers.util.Pair.of(at, biome);

        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) + 20;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
            level.setBlock(new BlockPos(at.getX() + dx, y, at.getZ() + dz), net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS.defaultBlockState(), 3);
        p.teleportTo(level, at.getX() + 0.5, y + 1, at.getZ() + 0.5, 0F, 0F);
        BlockPos head = BlockPos.containing(at.getX() + 0.5, y + 2.6, at.getZ() + 0.5);
        log("INFO gear_rain_spot: " + found.getSecond().unwrapKey().map(k -> k.location().toString()).orElse("?") + " at "
                + head.toShortString() + ", " + level.getBiome(head).value().getPrecipitationAt(head));
    }

    private static void trial(MinecraftServer server, net.minecraft.world.item.Item head, net.minecraft.world.item.Item chest) {
        server.execute(() -> {
            ServerPlayer p = player(server);
            equip(p, head, chest);
            ToxinExposure.clear(p);
        });
    }

    private static void equip(ServerPlayer p, net.minecraft.world.item.Item head, net.minecraft.world.item.Item chest) {
        p.setItemSlot(EquipmentSlot.HEAD, head == null ? ItemStack.EMPTY : new ItemStack(head));
        p.setItemSlot(EquipmentSlot.CHEST, chest == null ? ItemStack.EMPTY : new ItemStack(chest));
    }

    /** Drop an ash snowball onto the player's head, in the respirator or not. */
    private static void snowball(Minecraft mc, MinecraftServer server, boolean respirator) {
        server.execute(() -> {
            ServerPlayer p = player(server);
            equip(p, respirator ? ModWearables.RESPIRATOR.get() : null, null);
            ToxinExposure.clear(p);
        });
        command(mc, String.format(Locale.ROOT, "summon dorohedoro:ash_snowball %.1f %d %.1f {Motion:[0.0d,-0.8d,0.0d]}", bx + 0.5, by + 5, bz + 0.5));
    }

    private static void check(String name, boolean passed, String detail) {
        log((passed ? "PASS " : "FAIL ") + name + ": " + detail);
    }
}
