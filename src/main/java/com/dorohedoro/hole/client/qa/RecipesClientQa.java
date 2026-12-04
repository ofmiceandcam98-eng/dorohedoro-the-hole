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
     * Phase 5 ({@code -Pqa_mode=food}): scrap wood and the gyoza chain. The crafting recipes are laid out in a table and
     * shot; then the cooking recipes, scrap wood as fuel, the loot that carries them, and a gyoza eaten are checked.
     */
    private static final String[] FOOD = {"spruce_planks_from_scrap_wood", "sticks_from_scrap_wood", "gyoza_wrapper", "gyoza_filling", "raw_gyoza"};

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
        } else if (t == START + FOOD.length * STEP + 90) {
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

    private static void open(MinecraftServer server, String id) {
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
