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
