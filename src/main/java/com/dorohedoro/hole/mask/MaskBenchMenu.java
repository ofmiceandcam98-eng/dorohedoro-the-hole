package com.dorohedoro.hole.mask;

import com.dorohedoro.hole.registry.ModBlocks;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/**
 * The mask bench's grid: the crafting table's own three by three menu and screen, which only mask bench recipes fill.
 * The server works out the result here; the client shows vanilla's crafting screen under the bench's name. A recipe the
 * recipe book places in the grid is only laid out, never made: the result is still looked up among bench recipes.
 */
public class MaskBenchMenu extends CraftingMenu {
    private final ContainerLevelAccess access;
    private final Player player;
    private boolean placing;

    public MaskBenchMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
        super(containerId, inventory, access);
        this.access = access;
        this.player = inventory.player;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.MASK_BENCH.get());
    }

    @Override
    public void slotsChanged(Container container) {
        if (!placing) access.execute((level, pos) -> refresh(level));
    }

    @Override
    public void beginPlacingRecipe() {
        placing = true;
    }

    @Override
    public void finishPlacingRecipe(RecipeHolder<CraftingRecipe> recipe) {
        placing = false;
        access.execute((level, pos) -> refresh(level));
    }

    /** The bench recipe the grid now holds, made into the result slot and sent to the player. */
    private void refresh(Level level) {
        if (level.isClientSide || !(player instanceof ServerPlayer server)) return;
        CraftingContainer grid = (CraftingContainer) getSlot(1).container;
        ResultContainer result = (ResultContainer) getSlot(0).container;
        CraftingInput input = grid.asCraftInput();
        ItemStack made = ItemStack.EMPTY;
        var match = level.getRecipeManager().getRecipeFor(HomeMadeMasks.MASK_BENCH_TYPE.get(), input, level);
        if (match.isPresent()) {
            ItemStack assembled = match.get().value().assemble(input, level.registryAccess());
            if (assembled.isItemEnabled(level.enabledFeatures())) made = assembled;
        }
        result.setRecipeUsed(match.orElse(null));
        result.setItem(0, made);
        setRemoteSlot(0, made);
        server.connection.send(new ClientboundContainerSetSlotPacket(containerId, incrementStateId(), 0, made));
    }
}
