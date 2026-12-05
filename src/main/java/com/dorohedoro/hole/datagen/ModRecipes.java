package com.dorohedoro.hole.datagen;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.registry.ModDoors;
import com.dorohedoro.hole.registry.ModItems;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** Salvage recipes. They give a scavenger a route to iron without ever finding an ore vein. */
final class ModRecipes extends RecipeProvider {
    ModRecipes(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.IRON_INGOT)
                .requires(ModItems.SCRAP_METAL.get(), 9)
                .unlockedBy("has_scrap", has(ModItems.SCRAP_METAL.get()))
                .save(output, id("iron_ingot_from_scrap"));
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RUSTED_PLATING.get(), 2)
                .pattern("SS").pattern("SS")
                .define('S', ModItems.SCRAP_METAL.get())
                .unlockedBy("has_scrap", has(ModItems.SCRAP_METAL.get()))
                .save(output);
        // Gameplay adaptation, pending owner approval: needs obsidian (diamond pickaxe or casting), iron and redstone,
        // the same progression gate as a vanilla Nether portal. Pairing a door also costs one flint and steel use.
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, ModDoors.NETHER_DOOR_ITEM.get())
                .pattern("OOO").pattern("ODO").pattern("ORO")
                .define('O', Items.OBSIDIAN)
                .define('D', Items.IRON_DOOR)
                .define('R', Items.REDSTONE_BLOCK)
                .unlockedBy("has_obsidian", has(Items.OBSIDIAN))
                .save(output);
        doors(output);
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModItems.SCRAP_METAL.get()), RecipeCategory.MISC, Items.IRON_NUGGET, 0.1F, 200)
                .unlockedBy("has_scrap", has(ModItems.SCRAP_METAL.get()))
                .save(output, id("iron_nugget_from_smelting_scrap"));
    }

    /**
     * Door parts. The Smoke Condenser and Artificial Door Core are the spec's recipes; the rest are gameplay adaptations
     * awaiting owner approval. Smoke Residue, Devil Sigils and Bottled Door Smoke are not craftable (chests and trades).
     * Everything the first Devil Gate needs comes from the Hole.
     */
    private void doors(RecipeOutput output) {
        var residue = ModDoors.SMOKE_RESIDUE.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModDoors.SMOKE_CONDENSER.get())
                .pattern("IRI").pattern("CSC").pattern("IRI")
                .define('I', Items.IRON_INGOT).define('R', Items.REDSTONE).define('C', Items.COPPER_INGOT).define('S', residue)
                .unlockedBy("has_residue", has(residue)).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModDoors.SMOKE_CONDUIT.get(), 2)
                .pattern("CGC").pattern("GSG").pattern("CGC")
                .define('C', Items.COPPER_INGOT).define('G', Items.GLASS).define('S', residue)
                .unlockedBy("has_residue", has(residue)).save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModDoors.PRESERVED_SMOKE_CONDUIT.get())
                .requires(ModDoors.SMOKE_CONDUIT.get()).requires(Items.HONEYCOMB).requires(residue)
                .unlockedBy("has_conduit", has(ModDoors.SMOKE_CONDUIT.get())).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModDoors.REINFORCED_DOOR_FRAME.get(), 8)
                .pattern("IBI").pattern("BCB").pattern("IBI")
                .define('I', Items.IRON_INGOT).define('B', Items.STONE_BRICKS).define('C', Items.COPPER_INGOT)
                .unlockedBy("has_iron", has(Items.IRON_INGOT)).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, ModDoors.ARTIFICIAL_DOOR_CORE.get())
                .pattern("BCB").pattern("IMI").pattern("BRB")
                .define('B', Items.BONE_BLOCK).define('C', ModDoors.SMOKE_CONDENSER.get()).define('I', Items.IRON_INGOT)
                .define('M', ModDoors.PRESERVED_SMOKE_CONDUIT.get()).define('R', Items.REDSTONE_BLOCK)
                .unlockedBy("has_condenser", has(ModDoors.SMOKE_CONDENSER.get())).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModDoors.DOOR_ACTIVATION_TOOL.get())
                .pattern(" CR").pattern(" IC").pattern("I  ")
                .define('C', Items.COPPER_INGOT).define('R', Items.REDSTONE).define('I', Items.IRON_INGOT)
                .unlockedBy("has_frame", has(ModDoors.REINFORCED_DOOR_FRAME.get())).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModDoors.DOOR_LINKING_KEY.get())
                .pattern("GN").pattern(" N").pattern(" S")
                .define('G', Items.GOLD_INGOT).define('N', Items.GOLD_NUGGET).define('S', residue)
                .unlockedBy("has_residue", has(residue)).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModDoors.ETCHED_GATE_STONE.get(), 8)
                .pattern("DDD").pattern("DBD").pattern("DRD")
                .define('D', Items.POLISHED_DEEPSLATE).define('B', Items.BONE).define('R', Items.REDSTONE)
                .unlockedBy("has_deepslate", has(Items.POLISHED_DEEPSLATE)).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, ModDoors.INFERNAL_DOOR_CORE.get())
                .pattern("EGE").pattern("GOG").pattern("ERE")
                .define('E', ModDoors.ETCHED_GATE_STONE.get()).define('G', Items.GOLD_INGOT).define('O', Items.DIAMOND)
                .define('R', Items.REDSTONE_BLOCK)
                .unlockedBy("has_etched", has(ModDoors.ETCHED_GATE_STONE.get())).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModDoors.RITUAL_DAGGER.get())
                .pattern("  I").pattern(" G ").pattern("B  ")
                .define('I', Items.IRON_INGOT).define('G', Items.GOLD_INGOT).define('B', Items.BONE)
                .unlockedBy("has_etched", has(ModDoors.ETCHED_GATE_STONE.get())).save(output);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, path);
    }
}
