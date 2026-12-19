package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.mask.HomeMadeMasks;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The home-made masks in the real client ({@code -Pqa_mode=masks}): the blank's and the bench's recipes in a crafting
 * table; the bench opened by a right-click, showing the crafting screen under its own name; a heart mask made there from
 * a dyed blank and a mushroom mask from an undyed one, by clicks in the grid as a player makes them; the heart mask put
 * on by using it and seen from the front; a zombie walking past in the mushroom mask, shot mid-stride (the walk
 * rule: the mask stays on the head through the stride); and a gallery of the three masks on standing zombies beside the
 * bench, face on and from three quarters, for judging their worn art (on heads: an armor stand has only a stick).
 */
final class MasksClientQa {
    private MasksClientQa() {}

    private static final String[] RECIPES = {"mask_blank", "mask_bench"};
    private static final int START = 60, STEP = 50;
    private static final int BENCH = START + RECIPES.length * STEP, WEAR = BENCH + 140, WALK = WEAR + 80, GALLERY = WALK + 110,
            END = GALLERY + 90;
    /** Blue, as vanilla's blue dye gives leather. */
    private static final int BLUE = 0x3C44AA;
    private static int bx, by, bz;

    static void run(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamemode creative @a");
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "time set 6000");
            command(mc, "weather clear");
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            by = (int) Math.floor(ClientQa.home.y) + 30;
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:polished_andesite", bx - 13, by, bz - 4, bx + 13, by, bz + 10));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", bx - 13, by + 1, bz - 4, bx + 13, by + 4, bz + 10));
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %d %.2f 180 30", bx + 0.5, by + 1, bz + 0.5));
            mc.options.hideGui = false;
        } else if (t >= START && t < BENCH && server != null) {
            int i = (t - START) / STEP, phase = (t - START) % STEP;
            String id = RECIPES[i];
            if (phase == 0) server.execute(() -> RecipesClientQa.open(server, id));
            else if (phase == 35) shot(mc, "masks-" + String.format("%02d", i + 1) + "-recipe-" + id);
            else if (phase == 45) server.execute(() -> server.getPlayerList().getPlayers().get(0).closeContainer());
        } else if (t >= BENCH && t < WEAR) bench(mc, server, t - BENCH);
        else if (t >= WEAR && t < WALK) wear(mc, server, t - WEAR);
        else if (t >= WALK && t < GALLERY) walk(mc, server, t - WALK);
        else if (t >= GALLERY && t < END) gallery(mc, server, t - GALLERY);
        else if (t == END) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            log("masks check complete, quitting");
            mc.stop();
        }
    }

    private static BlockPos benchPos() {
        return new BlockPos(bx, by + 1, bz - 2);
    }

    /** Hotbar slot n in the crafting menu. */
    private static int hotbar(int n) {
        return 37 + n;
    }

    private static void click(Minecraft mc, int slot) {
        mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, slot, 0, ClickType.PICKUP, mc.player);
    }

    /** From a hotbar slot into a grid slot, by two clicks. */
    private static void move(Minecraft mc, int from, int to) {
        click(mc, hotbar(from));
        click(mc, to);
    }

    private static void bench(Minecraft mc, MinecraftServer server, int p) {
        if (p == 0) {
            command(mc, "gamemode survival @a");
            command(mc, "clear @a");
            BlockPos at = benchPos();
            command(mc, String.format(Locale.ROOT, "setblock %d %d %d dorohedoro:mask_bench", at.getX(), at.getY(), at.getZ()));
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %d %.2f 180 30", bx + 0.5, by + 1, bz + 0.5));
            // Hotbar: a blue blank, a plain blank, then what the two designs take; slot 8 stays empty for the hand.
            command(mc, "give @a dorohedoro:mask_blank[minecraft:dyed_color={rgb:" + BLUE + "}]");
            command(mc, "give @a dorohedoro:mask_blank");
            for (String item : new String[]{"red_dye", "iron_ingot", "red_mushroom", "brown_mushroom", "white_dye"})
                command(mc, "give @a minecraft:" + item);
        } else if (p == 10 && mc.player != null) {
            mc.player.getInventory().selected = 8;
        } else if (p == 15 && mc.player != null) {
            BlockPos at = benchPos();
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false));
        } else if (p == 25) {
            boolean open = mc.screen instanceof CraftingScreen;
            String title = mc.screen == null ? "none" : mc.screen.getTitle().getString();
            log((open && "Mask Bench".equals(title) ? "PASS" : "FAIL") + " mask_bench_opens: screen " + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName())
                    + " titled \"" + title + "\" (expected the crafting screen titled Mask Bench)");
            if (open) {
                move(mc, 0, 1);
                move(mc, 2, 2);
                move(mc, 3, 3);
            }
        } else if (p == 40) {
            shot(mc, "masks-03-bench-heart-mask");
            ItemStack shown = mc.player.containerMenu.getSlot(0).getItem();
            log((shown.is(HomeMadeMasks.HEART_MASK.get()) ? "PASS" : "FAIL") + " mask_bench_shows_heart_mask: result " + shown);
            click(mc, 0);
            click(mc, hotbar(0));
        } else if (p == 55 && server != null) {
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                ItemStack made = player.getInventory().getItem(0);
                var dye = made.get(DataComponents.DYED_COLOR);
                boolean ok = made.is(HomeMadeMasks.HEART_MASK.get()) && dye != null && dye.rgb() == BLUE
                        && player.getInventory().getItem(2).isEmpty() && player.getInventory().getItem(3).isEmpty();
                log((ok ? "PASS" : "FAIL") + " mask_bench_heart_taken: hotbar 0 " + made + " colored "
                        + (dye == null ? "none" : Integer.toHexString(dye.rgb())) + ", dye and ingot used " + (player.getInventory().getItem(2).isEmpty() && player.getInventory().getItem(3).isEmpty())
                        + " (expected a heart mask, 3c44aa, true)");
            });
        } else if (p == 60 && mc.screen instanceof CraftingScreen) {
            move(mc, 1, 1);
            move(mc, 4, 2);
            move(mc, 5, 3);
            move(mc, 6, 4);
        } else if (p == 75) {
            shot(mc, "masks-04-bench-mushroom-mask");
            ItemStack shown = mc.player.containerMenu.getSlot(0).getItem();
            log((shown.is(HomeMadeMasks.MUSHROOM_MASK.get()) ? "PASS" : "FAIL") + " mask_bench_shows_mushroom_mask: result " + shown);
            click(mc, 0);
            click(mc, hotbar(1));
        } else if (p == 90 && server != null) {
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                ItemStack made = player.getInventory().getItem(1);
                boolean ok = made.is(HomeMadeMasks.MUSHROOM_MASK.get()) && !made.has(DataComponents.DYED_COLOR);
                log((ok ? "PASS" : "FAIL") + " mask_bench_mushroom_taken: hotbar 1 " + made + ", undyed " + !made.has(DataComponents.DYED_COLOR)
                        + " (expected a mushroom mask, undyed as its blank was)");
            });
        } else if (p == 100) {
            closeScreen(mc);
        } else if (p == 110) {
            if (mc.player != null) mc.player.getInventory().selected = 0;
            shot(mc, "masks-05-hotbar");
        }
    }

    private static void wear(Minecraft mc, MinecraftServer server, int p) {
        if (p == 0 && mc.player != null) {
            mc.player.getInventory().selected = 0;
        } else if (p == 5 && mc.player != null) {
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        } else if (p == 15) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.options.hideGui = true;
        } else if (p == 40) {
            shot(mc, "masks-06-heart-mask-worn-front");
            if (server != null) server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
                boolean ok = head.is(HomeMadeMasks.HEART_MASK.get()) && player.getArmorValue() == 1;
                log((ok ? "PASS" : "FAIL") + " heart_mask_worn: head " + head + ", armor " + player.getArmorValue() + " (expected the heart mask, 1)");
            });
        } else if (p == 60) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
    }

    /** The three masks on zombies standing still, a blue blank, a heart and a mushroom, with the bench beside them. */
    private static void gallery(Minecraft mc, MinecraftServer server, int p) {
        String[] worn = {"dorohedoro:mask_blank\",count:1,components:{\"minecraft:dyed_color\":{rgb:" + BLUE + "}}",
                "dorohedoro:heart_mask\",count:1", "dorohedoro:mushroom_mask\",count:1"};
        if (p == 0) {
            for (int i = 0; i < worn.length; i++)
                command(mc, String.format(Locale.ROOT, "summon minecraft:zombie %.1f %d %.1f {Rotation:[0f,0f],NoAI:1b,Silent:1b,"
                        + "PersistenceRequired:1b,IsBaby:0b,ArmorItems:[{},{},{},{id:\"%s}],ArmorDropChances:[0f,0f,0f,0f]}",
                        bx - 2.5 + 1.5 * i, by + 1, bz - 2.5, worn[i]));
            BlockPos at = benchPos();
            command(mc, String.format(Locale.ROOT, "setblock %d %d %d minecraft:air", at.getX(), at.getY(), at.getZ()));
            // The crafting table the recipe shots stood the player at.
            command(mc, String.format(Locale.ROOT, "setblock %d %d %d minecraft:air", bx, by + 1, bz - 1));
            command(mc, String.format(Locale.ROOT, "setblock %d %d %d dorohedoro:mask_bench", bx + 2, by + 1, bz - 3));
            mc.options.hideGui = true;
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 18", bx + 0.2, by + 2.6, bz + 1.6));
        } else if (p == 30) {
            shot(mc, "masks-08-gallery-front");
            if (server != null) server.execute(() -> {
                var stands = server.overworld().getEntitiesOfClass(Zombie.class, walkBox());
                StringBuilder heads = new StringBuilder();
                int masked = 0;
                for (var stand : stands) {
                    ItemStack head = stand.getItemBySlot(EquipmentSlot.HEAD);
                    if (HomeMadeMasks.MASKS.stream().anyMatch(m -> head.is(m.get()))) masked++;
                    heads.append(head).append("; ");
                }
                log((masked == 3 ? "PASS" : "FAIL") + " mask_gallery: " + stands.size() + " zombies, " + masked + " masked: " + heads);
            });
        } else if (p == 40) {
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 215 22", bx - 3.2, by + 2.7, bz + 0.6));
        } else if (p == 70) {
            shot(mc, "masks-09-gallery-three-quarters");
        } else if (p == 85 && server != null) {
            server.execute(() -> server.overworld().getEntitiesOfClass(Zombie.class, walkBox()).forEach(Zombie::discard));
            mc.options.hideGui = false;
        }
    }

    private static AABB walkBox() {
        return new AABB(bx - 14, by - 1, bz - 5, bx + 14, by + 5, bz + 11);
    }

    private static void walk(Minecraft mc, MinecraftServer server, int p) {
        Item mushroom = HomeMadeMasks.MUSHROOM_MASK.get();
        if (p == 0) {
            command(mc, "gamemode spectator @a");
            command(mc, String.format(Locale.ROOT, "summon minecraft:zombie %d.5 %d %d.5 {PersistenceRequired:1b,Silent:1b,Rotation:[-90f,0f],"
                    + "ArmorItems:[{},{},{},{id:\"dorohedoro:mushroom_mask\",count:1}],ArmorDropChances:[0f,0f,0f,0f]}", bx - 10, by + 1, bz));
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 5", bx + 0.5, by + 2.2, bz + 7.5));
        } else if ((p == 5 || p == 25 || p == 45) && server != null) server.execute(() -> {
            for (Zombie zombie : server.overworld().getEntitiesOfClass(Zombie.class, walkBox()))
                zombie.getNavigation().moveTo(bx + 12.5, by + 1, bz + 0.5, 1.0);
        });
        else if (p == 54 || p == 57 || p == 60) shot(mc, "masks-07-zombie-walk-" + p);
        else if (p == 58 && mc.level != null) {
            var zombies = mc.level.getEntitiesOfClass(Zombie.class, walkBox());
            if (zombies.isEmpty()) log("FAIL mask_walk: no zombie to watch");
            else {
                Zombie zombie = zombies.get(0);
                boolean wearing = zombie.getItemBySlot(EquipmentSlot.HEAD).is(mushroom);
                float swing = zombie.walkAnimation.speed();
                boolean ok = wearing && swing > 0.2F;
                log((ok ? "PASS" : "FAIL") + " mask_walk: wearing the mushroom mask " + wearing + ", limb swing "
                        + String.format(Locale.ROOT, "%.2f", swing) + " at x " + String.format(Locale.ROOT, "%.1f", zombie.getX() - bx));
            }
        } else if (p == 100 && server != null) {
            // Taken away rather than killed, so no death puff drifts into the gallery's shots.
            server.execute(() -> server.overworld().getEntitiesOfClass(Zombie.class, walkBox()).forEach(Zombie::discard));
        }
    }
}
