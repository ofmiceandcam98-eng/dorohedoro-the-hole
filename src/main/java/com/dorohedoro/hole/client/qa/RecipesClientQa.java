package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Screenshots of the realm doors' crafting chain ({@code -Pqa_mode=recipes}): each recipe laid out in a real crafting
 * table, with its result showing, so players and the owner can see exactly how to make the doors.
 */
final class RecipesClientQa {
    private RecipesClientQa() {}

    private static final String[] RECIPES = {
            "sorcerers_door", "reinforced_door_frame", "rusted_plating", "artificial_door_core", "smoke_condenser",
            "smoke_conduit", "preserved_smoke_conduit",
            "hell_door", "etched_gate_stone", "infernal_door_core"};
    private static final int START = 60, STEP = 50;

    static void script(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamemode creative @a");
            command(mc, "time set 6000");
            mc.options.hideGui = false;
        } else if (t >= START && t < START + RECIPES.length * STEP && server != null) {
            int i = (t - START) / STEP, phase = (t - START) % STEP;
            String id = RECIPES[i];
            if (phase == 0) server.execute(() -> open(server, id));
            else if (phase == 35) shot(mc, "recipe-" + String.format("%02d", i + 1) + "-" + id);
            else if (phase == 45) server.execute(() -> server.getPlayerList().getPlayers().get(0).closeContainer());
        } else if (t == START + RECIPES.length * STEP + 10) {
            log("recipe screenshots complete, quitting");
            mc.stop();
        }
    }

    /**
     * Phase 5 ({@code -Pqa_mode=food}): scrap wood, the gyoza chain and the mushroom stew special. The crafting recipes
     * are laid out in a table and shot; then the cooking recipes, scrap wood as fuel, the loot that carries them, a
     * gyoza eaten, and a stew special eaten (the bowl back, eight seconds of Regeneration) are checked.
     */
    private static final String[] FOOD = {"spruce_planks_from_scrap_wood", "sticks_from_scrap_wood", "gyoza_wrapper", "gyoza_filling", "raw_gyoza",
            "mushroom_stew_special"};

    static void food(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamemode creative @a");
            command(mc, "time set 6000");
            mc.options.hideGui = false;
        } else if (t >= START && t < START + FOOD.length * STEP && server != null) {
            int i = (t - START) / STEP, phase = (t - START) % STEP;
            String id = FOOD[i];
            if (phase == 0) server.execute(() -> open(server, id));
            else if (phase == 35) shot(mc, "food-" + String.format("%02d", i + 1) + "-" + id);
            else if (phase == 45) server.execute(() -> server.getPlayerList().getPlayers().get(0).closeContainer());
        } else if (t == START + FOOD.length * STEP + 5 && server != null) {
            server.execute(() -> checks(server));
        } else if (t == START + FOOD.length * STEP + 10) {
            // The five new items in the hotbar.
            command(mc, "clear @a");
            for (String id : new String[]{"scrap_wood", "gyoza_wrapper", "gyoza_filling", "raw_gyoza", "gyoza"}) command(mc, "give @a dorohedoro:" + id + " 8");
            command(mc, "give @a dorohedoro:mushroom_stew_special 1");
            command(mc, "gamemode survival @a");
        } else if (t == START + FOOD.length * STEP + 40) {
            shot(mc, "food-hotbar");
            if (server != null) server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                player.getFoodData().setFoodLevel(6);
                player.getFoodData().setSaturation(0);
                player.getInventory().selected = 4;
            });
        } else if (t == START + FOOD.length * STEP + 45) {
            mc.options.keyUse.setDown(true);
        } else if (t == START + FOOD.length * STEP + 75) {
            mc.options.keyUse.setDown(false);
            if (server != null) server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                int food = player.getFoodData().getFoodLevel();
                log((food > 6 ? "PASS" : "FAIL") + " gyoza_eaten: hunger 6 -> " + food + ", saturation " + player.getFoodData().getSaturationLevel());
            });
        } else if (t == START + FOOD.length * STEP + 80 && server != null) {
            // The stew special, in the sixth slot: eaten hungry, it hands the bowl back and regenerates. The slot is
            // chosen on the client, as a player's scroll is (the server follows it), not set on the server alone.
            if (mc.player != null) mc.player.getInventory().selected = 5;
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                player.stopUsingItem();
                player.getFoodData().setFoodLevel(6);
                player.getFoodData().setSaturation(0);
                player.removeEffect(net.minecraft.world.effect.MobEffects.REGENERATION);
            });
        } else if (t == START + FOOD.length * STEP + 90) {
            mc.options.keyUse.setDown(true);
        } else if (t == START + FOOD.length * STEP + 135) {
            mc.options.keyUse.setDown(false);
            shot(mc, "food-stew-special-eaten");
            if (server != null) server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                int food = player.getFoodData().getFoodLevel();
                var regen = player.getEffect(net.minecraft.world.effect.MobEffects.REGENERATION);
                boolean bowl = player.getMainHandItem().is(net.minecraft.world.item.Items.BOWL);
                boolean ok = food == 14 && regen != null && regen.getAmplifier() == 0 && bowl;
                log((ok ? "PASS" : "FAIL") + " stew_special_eaten: hunger 6 -> " + food + ", Regeneration "
                        + (regen == null ? "none" : (regen.getAmplifier() + 1) + " for " + regen.getDuration() + " ticks")
                        + ", hand " + player.getMainHandItem() + " (expected 14, Regeneration 1, a bowl)");
            });
        } else if (t == START + FOOD.length * STEP + 150) {
            log("food check complete, quitting");
            mc.stop();
        }
    }

    /**
     * Phase 5's scavenged weapons ({@code -Pqa_mode=tools}): each recipe in a table; then each weapon held, in first
     * person and from the front, and swung at a still iron golem (no armour, so the health it loses is the hit) on a
     * platform in the sky; the expected hits are 5, 4, 6 and 7. Then enchantability and the hatchet's chopping.
     */
    private static final String[] TOOLS = {"rusted_pipe", "combat_knife", "pipe_wrench", "industrial_hatchet"};
    private static final float[] TOOL_HITS = {5F, 4F, 6F, 7F};
    private static int bx, by, bz;
    private static float golemBefore;

    static void tools(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        int end = START + TOOLS.length * STEP, fight = end + 60, round = 80;
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamemode creative @a");
            command(mc, "time set 6000");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "weather clear");
            mc.options.hideGui = false;
        } else if (t >= START && t < end && server != null) {
            int i = (t - START) / STEP, phase = (t - START) % STEP;
            String id = TOOLS[i];
            if (phase == 0) server.execute(() -> open(server, id));
            else if (phase == 35) shot(mc, "tools-" + String.format("%02d", i + 1) + "-" + id);
            else if (phase == 45) server.execute(() -> server.getPlayerList().getPlayers().get(0).closeContainer());
        } else if (t == end + 5 && server != null) {
            server.execute(() -> toolChecks(server));
        } else if (t == end + 10) {
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            by = (int) Math.floor(ClientQa.home.y) + 30;
            command(mc, String.format(java.util.Locale.ROOT, "fill %d %d %d %d %d %d minecraft:spruce_planks", bx - 4, by, bz - 4, bx + 6, by, bz + 4));
            command(mc, "clear @a");
            for (String id : TOOLS) command(mc, "give @a dorohedoro:" + id);
            command(mc, "gamemode survival @a");
            command(mc, String.format(java.util.Locale.ROOT, "tp @a %.2f %d %.2f -90 0", bx + 0.5, by + 1, bz + 0.5));
            command(mc, String.format(java.util.Locale.ROOT,
                    "summon minecraft:iron_golem %.2f %d %.2f {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"qa_target\"],Rotation:[90f,0f]}",
                    bx + 2.8, by + 1, bz + 0.5));
        } else if (t >= fight && t < fight + TOOLS.length * round && server != null) {
            int i = (t - fight) / round, phase = (t - fight) % round;
            if (phase == 0) {
                // Posed facing away from the golem, so the front camera has the player against open sky.
                mc.player.getInventory().selected = i;
                command(mc, String.format(java.util.Locale.ROOT, "tp @a %.2f %d %.2f 90 0", bx + 0.5, by + 1, bz + 0.5));
            } else if (phase == 15) {
                mc.gui.getChat().clearMessages(false);
            } else if (phase == 20) {
                shot(mc, "tools-held-" + TOOLS[i]);
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            } else if (phase == 30) {
                shot(mc, "tools-front-" + TOOLS[i]);
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                command(mc, String.format(java.util.Locale.ROOT, "tp @a %.2f %d %.2f -90 0", bx + 0.5, by + 1, bz + 0.5));
            } else if (phase == 40) {
                mc.gui.getChat().clearMessages(false);
            } else if (phase == 45) {
                var golem = golem(server);
                if (golem != null) {
                    golem.setHealth(golem.getMaxHealth());
                    golemBefore = golem.getHealth();
                }
                var target = mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(5),
                        e -> e instanceof net.minecraft.world.entity.animal.IronGolem).stream().findFirst().orElse(null);
                if (target == null) log("FAIL tools_hit_" + TOOLS[i] + ": no golem in reach");
                else {
                    mc.gameMode.attack(mc.player, target);
                    mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                }
            } else if (phase == 47) {
                shot(mc, "tools-swing-" + TOOLS[i]);
            } else if (phase == 60) {
                int n = i;
                server.execute(() -> {
                    var golem = golem(server);
                    float lost = golem == null ? 0F : golemBefore - golem.getHealth();
                    boolean ok = Math.abs(lost - TOOL_HITS[n]) < 0.01F;
                    log((ok ? "PASS" : "FAIL") + " tools_hit_" + TOOLS[n] + ": the golem lost " + lost + ", expected " + TOOL_HITS[n]);
                });
            }
        } else if (t == fight + TOOLS.length * round + 10) {
            log("tools check complete, quitting");
            mc.stop();
        }
    }

    /**
     * The frying pan ({@code -Pqa_mode=pan}): its recipe in a real table; then, in survival, the use key held for 2.5
     * seconds at a lit campfire with six raw gyoza in the pack (four fry, two stay raw, the pan wears one point), and
     * again at a burning furnace (the last two fry, and the furnace's screen does not open); then its hit.
     */
    private static final String[] PAN_TIERS = {"wooden_frying_pan", "stone_frying_pan", "frying_pan", "diamond_frying_pan"};

    static void pan(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        int tiersEnd = START + PAN_TIERS.length * STEP;
        if (t >= START && t < tiersEnd) {
            // The four crafted tiers, each laid out in a real table.
            int i = (t - START) / STEP, phase = (t - START) % STEP;
            if (server == null) return;
            if (phase == 0) server.execute(() -> open(server, PAN_TIERS[i]));
            else if (phase == 35) shot(mc, "pan-01-recipe-" + PAN_TIERS[i]);
            else if (phase == 45) server.execute(() -> server.getPlayerList().getPlayers().get(0).closeContainer());
            return;
        }
        if (t >= tiersEnd && t < tiersEnd + 60) {
            // Netherite: the diamond pan upgraded at a real smithing table, as vanilla's tools are.
            if (t == tiersEnd + 5 && server != null) server.execute(() -> smithing(server, com.dorohedoro.hole.registry.ModItems.FRYING_PANS));
            else if (t == tiersEnd + 40) shot(mc, "pan-01-smithing-netherite_frying_pan");
            else if (t == tiersEnd + 50 && server != null) server.execute(() -> {
                server.getPlayerList().getPlayers().get(0).closeContainer();
                tierChecks(com.dorohedoro.hole.registry.ModItems.FRYING_PANS, 3F, 1.1);
            });
            return;
        }
        if (t >= tiersEnd + 60) t = t - (tiersEnd + 60) + 115;
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamemode creative @a");
            command(mc, "time set 6000");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "weather clear");
            mc.options.hideGui = false;
        } else if (t == 115) {
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            by = (int) Math.floor(ClientQa.home.y) + 30;
            command(mc, String.format(java.util.Locale.ROOT, "fill %d %d %d %d %d %d minecraft:spruce_planks", bx - 4, by, bz - 4, bx + 4, by, bz + 4));
            command(mc, String.format(java.util.Locale.ROOT, "setblock %d %d %d minecraft:campfire", bx, by + 1, bz + 1));
            command(mc, "clear @a");
            command(mc, "give @a dorohedoro:frying_pan");
            command(mc, "give @a dorohedoro:raw_gyoza 6");
            command(mc, "gamemode survival @a");
            command(mc, String.format(java.util.Locale.ROOT, "tp @a %.2f %d %.2f 0 60", bx + 0.5, by + 1, bz + 0.5));
        } else if (t == 135) {
            mc.player.getInventory().selected = 0;
            mc.gui.getChat().clearMessages(false);
        } else if (t == 140) {
            shot(mc, "pan-02-at-the-campfire");
            mc.options.keyUse.setDown(true);
        } else if (t >= 156 && t <= 162 && t % 3 == 0 || t == 165) {
            // Its shake: a push and pull takes six ticks, so frames three ticks apart catch both ends.
            shot(mc, "pan-03-frying-" + t);
        }
        else if (t == 190) mc.options.keyUse.setDown(false);
        else if (t == 195 && server != null) server.execute(() -> panCheck(server, "pan_fries_at_campfire", 4, 2, 1));
        else if (t == 200) shot(mc, "pan-04-fried");
        else if (t == 210) {
            command(mc, String.format(java.util.Locale.ROOT, "setblock %d %d %d minecraft:furnace[facing=north]", bx, by + 1, bz + 1));
            command(mc, String.format(java.util.Locale.ROOT, "item replace block %d %d %d container.0 with minecraft:cobblestone 64", bx, by + 1, bz + 1));
            command(mc, String.format(java.util.Locale.ROOT, "item replace block %d %d %d container.1 with minecraft:coal 4", bx, by + 1, bz + 1));
        } else if (t == 225) {
            log("INFO pan_furnace_aim: client sees " + (mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
                    ? mc.level.getBlockState(hit.getBlockPos()) + " at " + hit.getBlockPos() : String.valueOf(mc.hitResult)));
            if (server != null) server.execute(() -> log("INFO pan_furnace_state: server has "
                    + server.overworld().getBlockState(new net.minecraft.core.BlockPos(bx, by + 1, bz + 1))));
            mc.options.keyUse.setDown(true);
        } else if (t == 245) {
            log("INFO pan_furnace_using: " + mc.player.isUsingItem() + ", ticks left " + mc.player.getUseItemRemainingTicks());
            shot(mc, "pan-04b-at-the-furnace");
            // The arm in the third person, from the player's right: the front camera would sit in the platform, since a
            // cook looks down at the heat, and looking up stops the frying.
            var side = new net.minecraft.world.entity.decoration.ArmorStand(mc.level, bx - 1.7, by + 0.9, bz + 1.0);
            side.moveTo(bx - 1.7, by + 0.9, bz + 1.0, -102.8F, 12.0F);
            side.setYHeadRot(-102.8F);
            side.yHeadRotO = -102.8F;
            mc.setCameraEntity(side);
        } else if (t == 250 || t == 253 || t == 256) {
            shot(mc, "pan-04c-third-person-" + t);
            if (t == 256) mc.setCameraEntity(mc.player);
        } else if (t == 275) {
            mc.options.keyUse.setDown(false);
            boolean noScreen = mc.screen == null;
            log((noScreen ? "PASS" : "FAIL") + " pan_furnace_screen_stays_shut: " + (noScreen ? "no screen" : mc.screen.getClass().getSimpleName()));
        } else if (t == 280 && server != null) server.execute(() -> panCheck(server, "pan_fries_at_furnace", 6, 0, 2));
        else if (t == 285 && server != null) server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            double hit = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            double speed = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
            boolean ok = Math.abs(hit - 5.0) < 0.01 && Math.abs(speed - 1.1) < 0.01;
            log((ok ? "PASS" : "FAIL") + " pan_hit: " + hit + " at " + speed + " a second, expected 5.0 at 1.1");
            var sharpness = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                    .getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS);
            boolean sharp = sharpness.value().canEnchant(new ItemStack(com.dorohedoro.hole.registry.ModItems.FRYING_PAN.get()));
            log((sharp ? "PASS" : "FAIL") + " pan_takes_sharpness: " + sharp);
        });
        else if (t == 290) {
            command(mc, String.format(java.util.Locale.ROOT, "tp @a %.2f %d %.2f 180 0", bx + 0.5, by + 1, bz + 0.5));
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        } else if (t == 300) {
            mc.gui.getChat().clearMessages(false);
            shot(mc, "pan-05-held");
            mc.options.keyUp.setDown(true);
        } else if (t == 311 || t == 314) {
            // Walking north with the pan in hand, the front camera on: the arms and legs must still swing.
            shot(mc, "pan-06-walking-" + t);
        } else if (t == 316) {
            mc.options.keyUp.setDown(false);
            log("INFO pan_walk: limb swing " + mc.player.walkAnimation.speed() + " while walking with the pan");
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        } else if (t == 330) {
            log("pan check complete, quitting");
            mc.stop();
        }
    }

    /** Upgrade a family's diamond item at a real smithing table, as vanilla's tools are: template, item, ingot. */
    private static void smithing(MinecraftServer server, com.dorohedoro.hole.registry.TieredItems.Family<?> family) {
        String check = "smithing_" + family.id(com.dorohedoro.hole.registry.TieredItems.Grade.NETHERITE);
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        net.minecraft.core.BlockPos table = player.blockPosition().relative(player.getDirection());
        player.serverLevel().setBlock(table, net.minecraft.world.level.block.Blocks.SMITHING_TABLE.defaultBlockState(), 3);
        player.openMenu(new SimpleMenuProvider((windowId, inventory, p) ->
                new net.minecraft.world.inventory.SmithingMenu(windowId, inventory, ContainerLevelAccess.create(p.level(), table)),
                Component.translatable("container.upgrade")));
        if (!(player.containerMenu instanceof net.minecraft.world.inventory.SmithingMenu menu)) {
            log("FAIL " + check + ": no smithing screen");
            return;
        }
        menu.getSlot(0).set(new ItemStack(net.minecraft.world.item.Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
        menu.getSlot(1).set(new ItemStack(family.get(com.dorohedoro.hole.registry.TieredItems.Grade.DIAMOND).get()));
        menu.getSlot(2).set(new ItemStack(net.minecraft.world.item.Items.NETHERITE_INGOT));
        menu.broadcastChanges();
        ItemStack result = menu.getSlot(3).getItem();
        boolean ok = result.is(family.get(com.dorohedoro.hole.registry.TieredItems.Grade.NETHERITE).get());
        log((ok ? "PASS" : "FAIL") + " " + check + ": makes " + result);
    }

    /**
     * Every tier's hit, speed, uses and (for netherite) fire resistance: the hit climbs one a tier from {@code firstHit}
     * as vanilla's swords' does, the speed never changes, the uses are the tier's own.
     */
    private static void tierChecks(com.dorohedoro.hole.registry.TieredItems.Family<?> family, float firstHit, double expectedSpeed) {
        var grades = com.dorohedoro.hole.registry.TieredItems.Grade.values();
        for (int n = 0; n < grades.length; n++) {
            var grade = grades[n];
            ItemStack stack = new ItemStack(family.get(grade).get());
            var mods = stack.getOrDefault(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
                    net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
            double hit = 1, speed = 4;
            for (var e : mods.modifiers()) {
                if (e.attribute().is(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)) hit += e.modifier().amount();
                if (e.attribute().is(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED)) speed += e.modifier().amount();
            }
            int uses = grade.tier.getUses();
            boolean fire = stack.has(net.minecraft.core.component.DataComponents.FIRE_RESISTANT);
            boolean ok = Math.abs(hit - (firstHit + n)) < 0.01 && Math.abs(speed - expectedSpeed) < 0.01 && stack.getMaxDamage() == uses
                    && fire == (grade == com.dorohedoro.hole.registry.TieredItems.Grade.NETHERITE);
            log((ok ? "PASS" : "FAIL") + " tier_" + family.id(grade) + ": hit " + hit + " at "
                    + String.format(java.util.Locale.ROOT, "%.1f", speed) + ", " + stack.getMaxDamage() + " uses, fire-resistant " + fire
                    + " (expected " + (firstHit + n) + " at " + expectedSpeed + ", " + uses + ") named " + stack.getHoverName().getString());
        }
    }

    /**
     * The combat knife, pipe wrench and industrial hatchet in five tiers ({@code -Pqa_mode=tiers}): for each, the four
     * crafted tiers laid out in a real table (the iron one is the recipe it always had) and the netherite one upgraded
     * at a real smithing table; then every tier's numbers, and that each hatchet chops at its tier's speed.
     */
    /** A five-tier family for {@code -Pqa_mode=tiers}: its wooden hit, its speed, and the tiers made at a crafting table. */
    private record TierFamily(com.dorohedoro.hole.registry.TieredItems.Family<?> items, float firstHit, double speed,
                              com.dorohedoro.hole.registry.TieredItems.Grade... crafted) {}

    private static final com.dorohedoro.hole.registry.TieredItems.Grade WOODEN = com.dorohedoro.hole.registry.TieredItems.Grade.WOODEN,
            STONE = com.dorohedoro.hole.registry.TieredItems.Grade.STONE, IRON = com.dorohedoro.hole.registry.TieredItems.Grade.IRON,
            DIAMOND = com.dorohedoro.hole.registry.TieredItems.Grade.DIAMOND, NETHERITE = com.dorohedoro.hole.registry.TieredItems.Grade.NETHERITE;
    private static final java.util.List<TierFamily> TIER_FAMILIES = java.util.List.of(
            new TierFamily(com.dorohedoro.hole.registry.ModItems.COMBAT_KNIVES, 2F, 2.4, WOODEN, STONE, IRON, DIAMOND),
            new TierFamily(com.dorohedoro.hole.registry.ModItems.PIPE_WRENCHES, 4F, 1.0, WOODEN, STONE, IRON, DIAMOND),
            new TierFamily(com.dorohedoro.hole.registry.ModItems.INDUSTRIAL_HATCHETS, 5F, 1.2, WOODEN, STONE, IRON, DIAMOND),
            new TierFamily(com.dorohedoro.hole.registry.ModItems.CLAW_HAMMERS, 5F, 1.1, WOODEN, STONE, IRON, DIAMOND),
            new TierFamily(com.dorohedoro.hole.registry.ModItems.TWIN_KNIVES, 2F, 1.8, WOODEN, STONE, IRON, DIAMOND),
            // The iron spear is the militia's own and never crafted.
            new TierFamily(com.dorohedoro.hole.registry.ModItems.MILITIA_SPEARS, 5F, 1.2, WOODEN, STONE, DIAMOND));

    /** Every crafted tier laid out in a real table, then netherite at a smithing table, family by family. */
    private static java.util.List<String[]> tierSteps() {
        java.util.List<String[]> steps = new java.util.ArrayList<>();
        for (int f = 0; f < TIER_FAMILIES.size(); f++) {
            var family = TIER_FAMILIES.get(f);
            for (var grade : family.crafted()) steps.add(new String[]{String.valueOf(f), family.items().id(grade)});
            steps.add(new String[]{String.valueOf(f), null});
        }
        return steps;
    }

    static void tiers(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        var steps = tierSteps();
        int end = START + steps.size() * STEP;
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamemode creative @a");
            command(mc, "time set 6000");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "weather clear");
            mc.options.hideGui = false;
        } else if (t >= START && t < end && server != null) {
            int i = (t - START) / STEP, phase = (t - START) % STEP;
            var family = TIER_FAMILIES.get(Integer.parseInt(steps.get(i)[0]));
            String id = steps.get(i)[1] != null ? steps.get(i)[1] : family.items().id(NETHERITE);
            if (phase == 0) server.execute(() -> {
                if (steps.get(i)[1] != null) open(server, id);
                else smithing(server, family.items());
            });
            else if (phase == 35) shot(mc, "tiers-" + String.format("%02d", i + 1) + "-" + id);
            else if (phase == 45) server.execute(() -> server.getPlayerList().getPlayers().get(0).closeContainer());
        } else if (t == end + 5 && server != null) server.execute(() -> {
            for (var family : TIER_FAMILIES) tierChecks(family.items(), family.firstHit(), family.speed());
            // The militia's iron spear has no crafting recipe.
            var spear = server.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("dorohedoro", "militia_spear"));
            log((spear.isEmpty() ? "PASS" : "FAIL") + " iron_spear_not_crafted: " + (spear.isEmpty() ? "no recipe" : spear.get().id()));
            for (var grade : com.dorohedoro.hole.registry.TieredItems.Grade.values()) {
                var hatchet = new ItemStack(com.dorohedoro.hole.registry.ModItems.INDUSTRIAL_HATCHETS.get(grade).get());
                float chop = hatchet.getDestroySpeed(net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState());
                boolean ok = Math.abs(chop - grade.tier.getSpeed()) < 0.01 && hatchet.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.AXE_STRIP);
                log((ok ? "PASS" : "FAIL") + " chops_" + com.dorohedoro.hole.registry.ModItems.INDUSTRIAL_HATCHETS.id(grade)
                        + ": oak log speed " + chop + " (the tier's " + grade.tier.getSpeed() + "), strips logs");
            }
        });
        else if (t == end + 20) {
            log("tiers check complete, quitting");
            mc.stop();
        }
    }

    // ---- -Pqa_mode=kit: the crafting seed's held items in the real client. ----
    private static final int WALK = 60, WALK_STEP = 100;
    private static final int WRENCH = WALK + 5 * WALK_STEP, TWINS = WRENCH + 80, DETECTOR = TWINS + 100;
    private static float twinBefore;

    /**
     * A militia member walks past the camera in profile with each tier of spear in turn (the walk rule: legs swing
     * opposite each other and the arms, nothing slides or clips), shot mid-stride; then the pipe wrench turns a
     * dispenser in the real client without opening it, and back again sneaking; then the twin knives hit an iron
     * golem with the off hand empty (a hit of 4 lands 5.6) and with a shield in it (4), and their tooltip says so; then the
 * smoke detector lights a lamp while an En goon stands six blocks off, and goes quiet once it is gone.
     */
    static void kit(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "time set 6000");
            command(mc, "weather clear");
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            by = (int) Math.floor(ClientQa.home.y) + 30;
            command(mc, String.format(java.util.Locale.ROOT, "fill %d %d %d %d %d %d minecraft:polished_andesite", bx - 13, by, bz - 4, bx + 13, by, bz + 10));
            command(mc, String.format(java.util.Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", bx - 13, by + 1, bz - 4, bx + 13, by + 4, bz + 10));
        } else if (t >= WALK && t < WRENCH) {
            int i = (t - WALK) / WALK_STEP, phase = (t - WALK) % WALK_STEP;
            var grade = com.dorohedoro.hole.registry.TieredItems.Grade.values()[i];
            String id = com.dorohedoro.hole.registry.ModItems.MILITIA_SPEARS.id(grade);
            if (phase == 0) {
                mc.options.hideGui = true;
                command(mc, "gamemode spectator @a");
                command(mc, "kill @e[type=dorohedoro:militia_member]");
                command(mc, String.format(java.util.Locale.ROOT,
                        "summon dorohedoro:militia_member %d.5 %d %d.5 {PersistenceRequired:1b,Silent:1b,Rotation:[-90f,0f],Rank:\"volunteer\",Face:1}",
                        bx - 10, by + 1, bz));
                command(mc, String.format(java.util.Locale.ROOT, "tp @a %.2f %.2f %.2f 180 5", bx + 0.5, by + 2.2, bz + 7.5));
            } else if ((phase == 5 || phase == 20 || phase == 35) && server != null) server.execute(() -> {
                for (var m : server.overworld().getEntitiesOfClass(com.dorohedoro.hole.entity.MilitiaMemberEntity.class, walkBox())) {
                    if (phase == 5) {
                        m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                                new ItemStack(com.dorohedoro.hole.registry.ModItems.MILITIA_SPEARS.get(grade).get()));
                        m.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0F);
                    }
                    m.getNavigation().moveTo(bx + 12.5, by + 1, bz + 0.5, 1.0);
                }
            });
            else if (phase == 44 || phase == 47 || phase == 50) shot(mc, "kit-walk-" + id + "-" + phase);
            else if (phase == 48 && mc.level != null) {
                var members = mc.level.getEntitiesOfClass(com.dorohedoro.hole.entity.MilitiaMemberEntity.class, walkBox());
                if (members.isEmpty()) log("FAIL spear_walk_" + id + ": no member to watch");
                else {
                    var m = members.get(0);
                    boolean holding = m.getMainHandItem().is(com.dorohedoro.hole.registry.ModItems.MILITIA_SPEARS.get(grade).get());
                    float swing = m.walkAnimation.speed();
                    boolean ok = holding && swing > 0.2F;
                    log((ok ? "PASS" : "FAIL") + " spear_walk_" + id + ": holding " + holding + ", limb swing "
                            + String.format(java.util.Locale.ROOT, "%.2f", swing) + " at x " + String.format(java.util.Locale.ROOT, "%.1f", m.getX() - bx));
                }
            }
        } else if (t == WRENCH) {
            mc.options.hideGui = false;
            command(mc, "kill @e[type=dorohedoro:militia_member]");
            command(mc, "gamemode survival @a");
            command(mc, "clear @a");
            command(mc, "give @a dorohedoro:pipe_wrench");
            command(mc, String.format(java.util.Locale.ROOT, "setblock %d %d %d minecraft:dispenser[facing=north]", bx, by + 1, bz - 1));
            // From the south-east corner, so the dispenser's mouth shows on the east face once it is turned there.
            command(mc, String.format(java.util.Locale.ROOT, "tp @a %.2f %d %.2f 135 33", bx + 1.7, by + 1, bz + 0.7));
        } else if (t == WRENCH + 15) {
            mc.player.getInventory().selected = 0;
            mc.gui.getChat().clearMessages(false);
            shot(mc, "kit-wrench-01-before");
        } else if (t == WRENCH + 20) mc.options.keyUse.setDown(true);
        else if (t == WRENCH + 22) mc.options.keyUse.setDown(false);
        else if (t == WRENCH + 30) {
            boolean shut = mc.screen == null;
            log((shut ? "PASS" : "FAIL") + " wrench_dispenser_stays_shut: " + (shut ? "no screen" : mc.screen.getClass().getSimpleName()));
            if (server != null) server.execute(() -> wrenchCheck(server, "wrench_turns_dispenser", false, 1));
            shot(mc, "kit-wrench-02-turned");
        } else if (t == WRENCH + 35) mc.options.keyShift.setDown(true);
        else if (t == WRENCH + 40) mc.options.keyUse.setDown(true);
        else if (t == WRENCH + 42) mc.options.keyUse.setDown(false);
        else if (t == WRENCH + 50) {
            mc.options.keyShift.setDown(false);
            if (server != null) server.execute(() -> wrenchCheck(server, "wrench_turns_back_sneaking", true, 2));
            shot(mc, "kit-wrench-03-back");
        } else if (t == TWINS) {
            command(mc, String.format(java.util.Locale.ROOT, "setblock %d %d %d minecraft:air", bx, by + 1, bz - 1));
            command(mc, "clear @a");
            command(mc, "give @a dorohedoro:twin_knives");
            command(mc, "kill @e[type=minecraft:iron_golem,tag=qa_target]");
            command(mc, String.format(java.util.Locale.ROOT,
                    "summon minecraft:iron_golem %d.5 %d %d.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:[\"qa_target\"],Rotation:[0f,0f]}",
                    bx, by + 1, bz - 2));
            command(mc, String.format(java.util.Locale.ROOT, "tp @a %.2f %d %.2f 180 20", bx + 0.5, by + 1, bz + 0.5));
        } else if (t == TWINS + 10) {
            mc.player.getInventory().selected = 0;
            mc.gui.getChat().clearMessages(false);
            var lines = mc.player.getMainHandItem().getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player,
                    net.minecraft.world.item.TooltipFlag.Default.NORMAL);
            boolean tip = lines.stream().anyMatch(l -> l.getString().equals("Off hand empty: the second knife strikes too"));
            log((tip ? "PASS" : "FAIL") + " twin_knives_tooltip: " + lines.stream().map(Component::getString).toList());
        } else if (t == TWINS + 35 || t == TWINS + 75) {
            if (server != null) server.execute(() -> {
                var golem = golem(server);
                if (golem != null) {
                    golem.setHealth(golem.getMaxHealth());
                    twinBefore = golem.getHealth();
                }
            });
        } else if (t == TWINS + 40 || t == TWINS + 80) {
            var target = mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(5),
                    e -> e instanceof net.minecraft.world.entity.animal.IronGolem).stream().findFirst().orElse(null);
            if (target == null) log("FAIL twin_knives_hit: no golem in reach");
            else {
                mc.gameMode.attack(mc.player, target);
                mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            }
        } else if (t == TWINS + 43) {
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        } else if (t == TWINS + 41) shot(mc, "kit-twins-01-strike-first");
        else if (t == TWINS + 46) shot(mc, "kit-twins-02-held-third");
        else if (t == TWINS + 50) {
            if (server != null) server.execute(() -> twinCheck(server, "twin_knives_second_knife_lands", 5.6F));
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            command(mc, "item replace entity @a weapon.offhand with minecraft:shield");
        } else if (t == TWINS + 90) {
            if (server != null) server.execute(() -> twinCheck(server, "twin_knives_one_knife_with_shield", 4F));
        } else if (t == DETECTOR) {
            // The smoke detector beside a redstone lamp; an En goon (a sorcerer) brought within six blocks, then taken away.
            command(mc, "clear @a");
            command(mc, "kill @e[type=minecraft:iron_golem,tag=qa_target]");
            command(mc, String.format(java.util.Locale.ROOT, "setblock %d %d %d dorohedoro:smoke_detector", bx, by + 1, bz - 2));
            command(mc, String.format(java.util.Locale.ROOT, "setblock %d %d %d minecraft:redstone_lamp", bx + 1, by + 1, bz - 2));
            command(mc, String.format(java.util.Locale.ROOT, "tp @a %.2f %d %.2f 200 35", bx - 0.5, by + 1, bz + 1.0));
        } else if (t == DETECTOR + 30) {
            mc.gui.getChat().clearMessages(false);
            shot(mc, "kit-detector-01-quiet");
            detectorLog(mc, "detector_quiet_alone", false);
            command(mc, String.format(java.util.Locale.ROOT,
                    "summon dorohedoro:en_goon %d.5 %d %d.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Rotation:[0f,0f]}", bx, by + 1, bz - 8));
        } else if (t == DETECTOR + 75) {
            shot(mc, "kit-detector-02-sensing");
            detectorLog(mc, "detector_senses_en_goon", true);
            command(mc, "kill @e[type=dorohedoro:en_goon]");
        } else if (t == DETECTOR + 120) {
            shot(mc, "kit-detector-03-quiet-again");
            detectorLog(mc, "detector_quiet_again", false);
            var lines = new ItemStack(com.dorohedoro.hole.registry.ModBlocks.SMOKE_DETECTOR.get()).getTooltipLines(
                    net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player, net.minecraft.world.item.TooltipFlag.Default.NORMAL);
            boolean tip = lines.stream().anyMatch(l -> l.getString().equals("Gives a redstone signal near anyone carrying smoke"));
            log((tip ? "PASS" : "FAIL") + " detector_tooltip: " + lines.stream().map(Component::getString).toList());
        } else if (t == DETECTOR + 130) {
            log("kit check complete, quitting");
            mc.stop();
        }
    }

    // ---- -Pqa_mode=still: the smoke refinery, the reagent jar and the smoke canister in the real client. ----
    private static final String[] STILL_RECIPES = {"reagent_jar", "smoke_refinery", "smoke_canister"};
    private static final int STILL = 60, STILL_FILL = STILL + STILL_RECIPES.length * STEP,
            STILL_READY = STILL_FILL + 60 + com.dorohedoro.hole.machine.SmokeRefineryBlock.REFINE_TICKS + 15,
            STILL_CANISTER = STILL_READY + 40;

    /**
     * The smoke still in the real client: its three recipes laid out in a crafting table; then, in survival, four smoke
     * residue put by hand into a refinery over a lit campfire, which lights and smokes; thirty seconds later it is
     * refined (white smoke), and a reagent jar draws it off as refined smoke. Then a healing sorcerer sneaks and fills
     * an empty canister four times (100 smoke), its bar and tooltip show four charges, and a charge released heals them.
     */
    static void still(Minecraft mc, int t) {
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
            command(mc, String.format(java.util.Locale.ROOT, "fill %d %d %d %d %d %d minecraft:polished_andesite", bx - 6, by, bz - 6, bx + 6, by, bz + 6));
            command(mc, String.format(java.util.Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", bx - 6, by + 1, bz - 6, bx + 6, by + 5, bz + 6));
            command(mc, String.format(java.util.Locale.ROOT, "tp @a %.2f %d %.2f 180 10", bx + 0.5, by + 1, bz + 0.5));
            mc.options.hideGui = false;
        } else if (t >= STILL && t < STILL_FILL && server != null) {
            int i = (t - STILL) / STEP, phase = (t - STILL) % STEP;
            String id = STILL_RECIPES[i];
            if (phase == 0) server.execute(() -> open(server, id));
            else if (phase == 35) shot(mc, "still-0" + (i + 1) + "-recipe-" + id);
            else if (phase == 45) server.execute(() -> server.getPlayerList().getPlayers().get(0).closeContainer());
        } else if (t == STILL_FILL) {
            // A refinery on a lit campfire; the player on a step south of it, looking down into it.
            command(mc, String.format(java.util.Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", bx - 6, by + 1, bz - 6, bx + 6, by + 5, bz + 6));
            command(mc, String.format(java.util.Locale.ROOT, "setblock %d %d %d minecraft:campfire", bx, by + 1, bz - 2));
            command(mc, String.format(java.util.Locale.ROOT, "setblock %d %d %d dorohedoro:smoke_refinery", bx, by + 2, bz - 2));
            command(mc, String.format(java.util.Locale.ROOT, "setblock %d %d %d minecraft:polished_andesite", bx, by + 1, bz));
            command(mc, "gamemode survival @a");
            command(mc, "clear @a");
            command(mc, "give @a dorohedoro:smoke_residue 4");
            command(mc, "give @a dorohedoro:reagent_jar");
            command(mc, String.format(java.util.Locale.ROOT, "tp @a %.2f %d %.2f 180 33", bx + 0.5, by + 2, bz + 0.5));
        } else if (t == STILL_FILL + 15) {
            mc.player.getInventory().selected = 0;
            mc.gui.getChat().clearMessages(false);
        } else if (t >= STILL_FILL + 20 && t < STILL_FILL + 44 && (t - STILL_FILL - 20) % 6 == 0) mc.options.keyUse.setDown(true);
        else if (t >= STILL_FILL + 22 && t < STILL_FILL + 46 && (t - STILL_FILL - 22) % 6 == 0) mc.options.keyUse.setDown(false);
        else if (t == STILL_FILL + 60) {
            var state = refineryState(mc);
            boolean ok = state != null && state.getValue(com.dorohedoro.hole.machine.SmokeRefineryBlock.LEVEL) == 4
                    && state.getValue(com.dorohedoro.hole.machine.SmokeRefineryBlock.LIT) && mc.player.getInventory().getItem(0).isEmpty();
            log((ok ? "PASS" : "FAIL") + " still_refinery_filled_by_hand: " + state + ", residue left " + mc.player.getInventory().getItem(0));
            shot(mc, "still-04-refinery-refining");
        } else if (t == STILL_READY) {
            var state = refineryState(mc);
            boolean ok = state != null && state.getValue(com.dorohedoro.hole.machine.SmokeRefineryBlock.LEVEL) == 5;
            log((ok ? "PASS" : "FAIL") + " still_refined_in_thirty_seconds: " + state);
            shot(mc, "still-05-refined");
            mc.player.getInventory().selected = 1;
        } else if (t == STILL_READY + 5) mc.options.keyUse.setDown(true);
        else if (t == STILL_READY + 7) mc.options.keyUse.setDown(false);
        else if (t == STILL_READY + 20) {
            var state = refineryState(mc);
            ItemStack drawn = mc.player.getInventory().getItem(1);
            boolean ok = drawn.is(com.dorohedoro.hole.registry.ModItems.REFINED_SMOKE.get()) && state != null
                    && state.getValue(com.dorohedoro.hole.machine.SmokeRefineryBlock.LEVEL) == 0;
            log((ok ? "PASS" : "FAIL") + " still_jar_draws_it_off: hand " + drawn + ", refinery " + state);
            shot(mc, "still-06-drawn-off");
        } else if (t == STILL_CANISTER && server != null) {
            command(mc, "clear @a");
            command(mc, "give @a dorohedoro:smoke_canister");
            command(mc, String.format(java.util.Locale.ROOT, "tp @a %.2f %d %.2f 180 -30", bx + 0.5, by + 2, bz + 0.5));
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                player.setData(com.dorohedoro.hole.character.CharacterAttachments.PROFILE,
                        new com.dorohedoro.hole.character.CharacterProfile("sorcerer", "healing", "", "quiz", true, 1));
                player.setData(com.dorohedoro.hole.magic.SmokeAttachments.STATE,
                        com.dorohedoro.hole.magic.SmokeState.initial(com.dorohedoro.hole.magic.SmokeSkill.MEND_FLESH));
            });
        } else if (t == STILL_CANISTER + 10) {
            mc.player.getInventory().selected = 0;
            mc.options.keyShift.setDown(true);
        } else if (t >= STILL_CANISTER + 15 && t < STILL_CANISTER + 39 && (t - STILL_CANISTER - 15) % 6 == 0) mc.options.keyUse.setDown(true);
        else if (t >= STILL_CANISTER + 17 && t < STILL_CANISTER + 41 && (t - STILL_CANISTER - 17) % 6 == 0) mc.options.keyUse.setDown(false);
        else if (t == STILL_CANISTER + 45) {
            mc.options.keyShift.setDown(false);
            if (server != null) server.execute(() -> canisterLog(server, "still_canister_filled_four_times", 4, 20));
            var lines = mc.player.getMainHandItem().getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player,
                    net.minecraft.world.item.TooltipFlag.Default.NORMAL);
            boolean tip = lines.stream().anyMatch(l -> l.getString().equals("Charges: 4 of 4"));
            log((tip ? "PASS" : "FAIL") + " still_canister_tooltip: " + lines.stream().map(Component::getString).toList());
            shot(mc, "still-07-canister-filled");
        } else if (t == STILL_CANISTER + 50 && server != null) {
            server.execute(() -> server.getPlayerList().getPlayers().get(0).setHealth(8F));
        } else if (t == STILL_CANISTER + 55) mc.options.keyUse.setDown(true);
        else if (t == STILL_CANISTER + 57) mc.options.keyUse.setDown(false);
        else if (t == STILL_CANISTER + 59) shot(mc, "still-08-canister-released");
        else if (t == STILL_CANISTER + 70) {
            if (server != null) server.execute(() -> {
                canisterLog(server, "still_canister_released_a_charge", 3, -1);
                float health = server.getPlayerList().getPlayers().get(0).getHealth();
                log((health > 8F ? "PASS" : "FAIL") + " still_canister_heals: health 8 to " + health);
            });
        } else if (t == STILL_CANISTER + 80) {
            log("still check complete, quitting");
            mc.stop();
        }
    }

    private static net.minecraft.world.level.block.state.BlockState refineryState(Minecraft mc) {
        var state = mc.level.getBlockState(new net.minecraft.core.BlockPos(bx, by + 2, bz - 2));
        return state.is(com.dorohedoro.hole.registry.ModBlocks.SMOKE_REFINERY.get()) ? state : null;
    }

    /** The canister in hand on the server, and the most smoke the player may have left (-1: any); a player regains some as they go. */
    private static void canisterLog(MinecraftServer server, String check, int charges, int smoke) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        ItemStack held = player.getMainHandItem();
        int left = com.dorohedoro.hole.item.SmokeCanisterItem.charges(held);
        int has = com.dorohedoro.hole.magic.SmokeEngine.state(player).smoke();
        boolean ok = held.is(com.dorohedoro.hole.registry.ModItems.smokeCanister(com.dorohedoro.hole.character.MagicType.HEALING)) && left == charges && (smoke < 0 || has <= smoke);
        log((ok ? "PASS" : "FAIL") + " " + check + ": " + held + " with " + left + " charges, smoke " + has
                + " (expected a healing canister, " + charges + (smoke < 0 ? ")" : ", smoke at most " + smoke + ")"));
    }

    /** The detector's state and the lamp beside it, as this client sees them: sensing means a signal and a lit lamp. */
    private static void detectorLog(Minecraft mc, String check, boolean sensing) {
        var detector = mc.level.getBlockState(new net.minecraft.core.BlockPos(bx, by + 1, bz - 2));
        var lamp = mc.level.getBlockState(new net.minecraft.core.BlockPos(bx + 1, by + 1, bz - 2));
        int power = detector.hasProperty(com.dorohedoro.hole.machine.SmokeDetectorBlock.POWER) ? detector.getValue(com.dorohedoro.hole.machine.SmokeDetectorBlock.POWER) : -1;
        boolean lit = lamp.hasProperty(net.minecraft.world.level.block.RedstoneLampBlock.LIT) && lamp.getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT);
        boolean ok = sensing ? power > 0 && lit : power == 0;
        log((ok ? "PASS" : "FAIL") + " " + check + ": signal " + power + ", lamp lit " + lit);
    }

    private static net.minecraft.world.phys.AABB walkBox() {
        return new net.minecraft.world.phys.AABB(bx - 14, by - 1, bz - 5, bx + 14, by + 5, bz + 11);
    }

    private static void wrenchCheck(MinecraftServer server, String check, boolean north, int wear) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        var state = server.overworld().getBlockState(new net.minecraft.core.BlockPos(bx, by + 1, bz - 1));
        var facing = state.hasProperty(net.minecraft.world.level.block.DispenserBlock.FACING) ? state.getValue(net.minecraft.world.level.block.DispenserBlock.FACING) : null;
        int damage = player.getMainHandItem().getDamageValue();
        boolean ok = facing != null && (facing == net.minecraft.core.Direction.NORTH) == north && damage == wear;
        log((ok ? "PASS" : "FAIL") + " " + check + ": facing " + facing + ", wrench wear " + damage + " (expected " + wear + ")");
    }

    private static void twinCheck(MinecraftServer server, String check, float expected) {
        var golem = golem(server);
        float lost = golem == null ? 0F : twinBefore - golem.getHealth();
        boolean ok = Math.abs(lost - expected) < 0.05F;
        log((ok ? "PASS" : "FAIL") + " " + check + ": the golem lost " + String.format(java.util.Locale.ROOT, "%.2f", lost) + " (expected " + expected + ")");
    }

    private static void panCheck(MinecraftServer server, String check, int gyoza, int raw, int wear) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        var inv = player.getInventory();
        int cooked = inv.countItem(com.dorohedoro.hole.registry.ModItems.GYOZA.get());
        int left = inv.countItem(com.dorohedoro.hole.registry.ModItems.RAW_GYOZA.get());
        int damage = inv.getItem(0).is(com.dorohedoro.hole.registry.ModItems.FRYING_PAN.get()) ? inv.getItem(0).getDamageValue() : -1;
        boolean ok = cooked == gyoza && left == raw && damage == wear;
        log((ok ? "PASS" : "FAIL") + " " + check + ": " + cooked + " gyoza, " + left + " raw, pan wear " + damage
                + " (expected " + gyoza + ", " + raw + ", " + wear + ")");
    }

    private static net.minecraft.world.entity.animal.IronGolem golem(MinecraftServer server) {
        for (var e : server.overworld().getEntities(net.minecraft.world.entity.EntityType.IRON_GOLEM, e -> e.getTags().contains("qa_target")))
            return e;
        return null;
    }

    /** The weapons' enchantments, and that the hatchet chops and strips like an axe. */
    private static void toolChecks(MinecraftServer server) {
        var enchantments = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var sharpness = enchantments.getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS);
        var efficiency = enchantments.getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY);
        for (String id : TOOLS) {
            var stack = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("dorohedoro", id)));
            boolean sharp = sharpness.value().canEnchant(stack);
            log((sharp ? "PASS" : "FAIL") + " tools_takes_sharpness_" + id + ": " + sharp);
        }
        var pipe = new ItemStack(com.dorohedoro.hole.registry.ModItems.RUSTED_PIPE.get());
        boolean mends = pipe.getItem().isValidRepairItem(pipe, new ItemStack(com.dorohedoro.hole.registry.ModItems.SCRAP_METAL.get()))
                && !pipe.getItem().isValidRepairItem(pipe, new ItemStack(net.minecraft.world.item.Items.COBBLESTONE));
        log((mends ? "PASS" : "FAIL") + " tools_pipe_mends_with_scrap: " + mends);
        var knife = new ItemStack(com.dorohedoro.hole.registry.ModItems.COMBAT_KNIFE.get());
        boolean iron = knife.getItem().isValidRepairItem(knife, new ItemStack(net.minecraft.world.item.Items.IRON_INGOT));
        log((iron ? "PASS" : "FAIL") + " tools_knife_mends_with_iron: " + iron);
        var hatchet = new ItemStack(com.dorohedoro.hole.registry.ModItems.INDUSTRIAL_HATCHET.get());
        float chop = hatchet.getDestroySpeed(net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState());
        log((chop >= 6F ? "PASS" : "FAIL") + " tools_hatchet_chops: oak log speed " + chop);
        boolean strips = hatchet.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.AXE_STRIP);
        log((strips ? "PASS" : "FAIL") + " tools_hatchet_strips: " + strips);
        boolean eff = efficiency.value().canEnchant(hatchet);
        log((eff ? "PASS" : "FAIL") + " tools_hatchet_takes_efficiency: " + eff);
    }

    /** Cooking, fuel and loot: everything about the chain that a crafting table does not show. */
    private static void checks(MinecraftServer server) {
        var level = server.overworld();
        var raw = new ItemStack(com.dorohedoro.hole.registry.ModItems.RAW_GYOZA.get());
        var input = new net.minecraft.world.item.crafting.SingleRecipeInput(raw);
        for (var type : java.util.List.of(net.minecraft.world.item.crafting.RecipeType.SMELTING, net.minecraft.world.item.crafting.RecipeType.SMOKING,
                net.minecraft.world.item.crafting.RecipeType.CAMPFIRE_COOKING)) {
            var made = server.getRecipeManager().getRecipeFor(type, input, level).map(h -> h.value().assemble(input, level.registryAccess()));
            boolean ok = made.isPresent() && made.get().is(com.dorohedoro.hole.registry.ModItems.GYOZA.get());
            log((ok ? "PASS" : "FAIL") + " gyoza_cooks_by_" + net.minecraft.core.registries.BuiltInRegistries.RECIPE_TYPE.getKey(type).getPath()
                    + ": " + made.map(ItemStack::toString).orElse("nothing"));
        }
        int burn = new ItemStack(com.dorohedoro.hole.registry.ModItems.SCRAP_WOOD.get()).getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING);
        log((burn > 0 ? "PASS" : "FAIL") + " scrap_wood_burns: " + burn + " ticks");
        log(rolls(server, "blocks/industrial_debris", com.dorohedoro.hole.registry.ModItems.SCRAP_WOOD.get(), "scrap_wood_from_debris"));
        log(rolls(server, "chests/hungry_bug", com.dorohedoro.hole.registry.ModItems.GYOZA.get(), "gyoza_at_the_hungry_bug"));
        log(rolls(server, "chests/scrap", com.dorohedoro.hole.registry.ModItems.SCRAP_WOOD.get(), "scrap_wood_in_scrap_heaps"));
    }

    /** Roll a loot table a hundred times: PASS if the item turns up at all. */
    private static String rolls(MinecraftServer server, String table, net.minecraft.world.item.Item item, String check) {
        var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath("dorohedoro", table));
        var loot = server.reloadableRegistries().getLootTable(key);
        var level = server.overworld();
        var player = server.getPlayerList().getPlayers().get(0);
        int found = 0;
        for (int i = 0; i < 100; i++) {
            var params = table.startsWith("blocks/")
                    ? new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, player.position())
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_STATE,
                                    com.dorohedoro.hole.registry.ModBlocks.INDUSTRIAL_DEBRIS.get().defaultBlockState())
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, ItemStack.EMPTY)
                            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.BLOCK)
                    : new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, player.position())
                            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            for (ItemStack stack : loot.getRandomItems(params)) if (stack.is(item)) found += stack.getCount();
        }
        return (found > 0 ? "PASS" : "FAIL") + " " + check + ": " + found + " in 100 rolls of " + table;
    }

    static void open(MinecraftServer server, String id) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        var holder = server.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("dorohedoro", id));
        if (holder.isEmpty()) {
            log("FAIL recipe_missing: " + id);
            return;
        }
        var recipe = holder.get().value();
        // A crafting screen only stays open beside a real crafting table.
        net.minecraft.core.BlockPos table = player.blockPosition().relative(player.getDirection());
        player.serverLevel().setBlock(table, net.minecraft.world.level.block.Blocks.CRAFTING_TABLE.defaultBlockState(), 3);
        player.openMenu(new SimpleMenuProvider((windowId, inventory, p) ->
                new CraftingMenu(windowId, inventory, ContainerLevelAccess.create(p.level(), table)),
                Component.translatable("container.crafting")));
        if (!(player.containerMenu instanceof CraftingMenu menu)) return;
        var ingredients = recipe.getIngredients();
        int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        for (int n = 0; n < ingredients.size(); n++) {
            Ingredient ing = ingredients.get(n);
            ItemStack[] items = ing.getItems();
            if (items.length == 0) continue;
            int row = n / width, col = n % width;
            menu.getSlot(1 + row * 3 + col).set(items[0].copyWithCount(1));
        }
        menu.broadcastChanges();
        ItemStack result = menu.getSlot(0).getItem();
        log((result.isEmpty() ? "FAIL" : "PASS") + " recipe_" + id + ": makes " + result.getCount() + " " + result.getItem());
    }
}
