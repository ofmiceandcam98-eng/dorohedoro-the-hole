package com.dorohedoro.hole.datagen;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModBlocks;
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
        // Nether Door. Gameplay adaptation, pending owner approval: obsidian, an iron door and a block of redstone, the
        // same progression as a vanilla Nether portal. Linking a door also costs one use of flint and steel.
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, com.dorohedoro.hole.registry.ModDoors.NETHER_DOOR_ITEM.get())
                .pattern("OOO").pattern("ODO").pattern("ORO")
                .define('O', Items.OBSIDIAN)
                .define('D', Items.IRON_DOOR)
                .define('R', Items.REDSTONE_BLOCK)
                .unlockedBy("has_obsidian", has(Items.OBSIDIAN))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.IRON_INGOT)
                .requires(ModItems.SCRAP_METAL.get(), 9)
                .unlockedBy("has_scrap", has(ModItems.SCRAP_METAL.get()))
                .save(output, id("iron_ingot_from_scrap"));
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RUSTED_PLATING.get(), 2)
                .pattern("SS").pattern("SS")
                .define('S', ModItems.SCRAP_METAL.get())
                .unlockedBy("has_scrap", has(ModItems.SCRAP_METAL.get()))
                .save(output);
        // Rebuild reclaimed underground masonry: all ingredients are available in the Hole.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SEWER_BRICKWORK.get(), 4)
                .requires(Items.STONE_BRICKS, 4).requires(Items.MUD).requires(Items.CHARCOAL)
                .unlockedBy("has_bricks", has(Items.STONE_BRICKS))
                .save(output, id("sewer_brickwork"));
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModItems.SCRAP_METAL.get()), RecipeCategory.MISC, Items.IRON_NUGGET, 0.1F, 200)
                .unlockedBy("has_scrap", has(ModItems.SCRAP_METAL.get()))
                .save(output, id("iron_nugget_from_smelting_scrap"));
        // Recover old magical smoke from contaminated filters found in the Hole.
        // This consumes a salvaged material: coal alone never manufactures sorcerer smoke.
        // Ash-Snow, like vanilla snow: four balls make a block, three blocks make six layers.
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ASH_SNOW_BLOCK.get())
                .pattern("##").pattern("##").define('#', ModItems.ASH_SNOWBALL.get())
                .unlockedBy("has_ash_snowball", has(ModItems.ASH_SNOWBALL.get())).save(output, id("ash_snow_block"));
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ASH_SNOW.get(), 6)
                .pattern("###").define('#', ModBlocks.ASH_SNOW_BLOCK.get())
                .unlockedBy("has_ash_snow_block", has(ModBlocks.ASH_SNOW_BLOCK.get())).save(output, id("ash_snow"));
        // Sludge-Ice cooks down into the tar it froze from: fuel, and torches.
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModBlocks.SLUDGE_ICE.get()), RecipeCategory.MISC,
                        ModItems.COAGULATED_TAR.get(), 0.1F, 200)
                .unlockedBy("has_sludge_ice", has(ModBlocks.SLUDGE_ICE.get())).save(output, id("coagulated_tar_from_sludge_ice"));
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModItems.SMOKE_SOAKED_FILTER.get()),
                RecipeCategory.MISC, ModItems.SMOKE_RESIDUE.get(), 0.35F, 200)
                .unlockedBy("has_smoke_filter", has(ModItems.SMOKE_SOAKED_FILTER.get()))
                .save(output, id("smoke_residue_from_filter"));
        // Deliberately expensive, noncanonical survival alternative to a rare found Devil Sigil.
        // All materials are available before Hell, without mandatory NPC murder or quests.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.DEVIL_SIGIL.get())
                .pattern("OGO").pattern("SBS").pattern("OEO")
                .define('O', Items.OBSIDIAN).define('G', Items.GOLD_INGOT)
                .define('S', ModItems.SMOKE_RESIDUE.get()).define('B', Items.BONE_BLOCK)
                .define('E', Items.EMERALD)
                .unlockedBy("has_smoke", has(ModItems.SMOKE_RESIDUE.get()))
                .save(output, id("devil_sigil"));
        // Noncanonical but survival-compatible laboratory equipment based on Kasukabe's artificial door.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.SMOKE_CONDENSER.get())
                .pattern("IRI").pattern("CSC").pattern("IRI")
                .define('I', Items.IRON_INGOT).define('R', Items.REDSTONE).define('C', Items.COPPER_INGOT)
                .define('S', ModItems.SMOKE_RESIDUE.get())
                .unlockedBy("has_smoke", has(ModItems.SMOKE_RESIDUE.get())).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.SMOKE_CONDUIT.get(), 2)
                .pattern("CGC").pattern("IRI").pattern("CGC")
                .define('C', Items.COPPER_INGOT).define('G', Items.GLASS).define('I', Items.IRON_INGOT)
                .define('R', Items.REDSTONE).unlockedBy("has_copper", has(Items.COPPER_INGOT)).save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.PRESERVED_SMOKE_CONDUIT.get())
                .requires(ModItems.SMOKE_CONDUIT.get()).requires(ModItems.SMOKE_RESIDUE.get()).requires(Items.BONE_MEAL)
                .unlockedBy("has_conduit", has(ModItems.SMOKE_CONDUIT.get())).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.REINFORCED_DOOR_FRAME.get(), 4)
                .pattern("IRI").pattern("RSR").pattern("IRI")
                .define('I', Items.IRON_INGOT).define('R', ModBlocks.RUSTED_PLATING.get())
                .define('S', Items.STONE_BRICKS).unlockedBy("has_iron", has(Items.IRON_INGOT)).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.ARTIFICIAL_DOOR_CORE.get())
                .pattern("BCB").pattern("IMI").pattern("BRB")
                .define('B', Items.BONE_BLOCK).define('C', ModItems.SMOKE_CONDENSER.get())
                .define('I', Items.IRON_INGOT).define('M', ModItems.PRESERVED_SMOKE_CONDUIT.get())
                .define('R', Items.REDSTONE_BLOCK)
                .unlockedBy("has_condenser", has(ModItems.SMOKE_CONDENSER.get())).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.DOOR_ACTIVATION_TOOL.get())
                .pattern(" RI").pattern(" SR").pattern("S  ")
                .define('I', Items.IRON_INGOT).define('R', Items.REDSTONE).define('S', Items.STICK)
                .unlockedBy("has_redstone", has(Items.REDSTONE)).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ETCHED_GATE_STONE.get(), 4)
                .pattern("BSB").pattern("SRS").pattern("BSB")
                .define('B', Items.BONE_BLOCK).define('S', Items.STONE_BRICKS).define('R', Items.REDSTONE_BLOCK)
                .unlockedBy("has_bone", has(Items.BONE_BLOCK)).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.INFERNAL_DOOR_CORE.get())
                .pattern("BSB").pattern("RCR").pattern("BSB")
                .define('B', Items.BONE_BLOCK).define('S', ModItems.DEVIL_SIGIL.get())
                .define('R', ModBlocks.ETCHED_GATE_STONE.get()).define('C', ModItems.PRESERVED_SMOKE_CONDUIT.get())
                .unlockedBy("has_sigil", has(ModItems.DEVIL_SIGIL.get())).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.RITUAL_TOOL.get())
                .pattern(" RS").pattern(" BR").pattern("B  ")
                .define('R', Items.REDSTONE).define('S', Items.GOLD_INGOT).define('B', Items.BONE)
                .unlockedBy("has_sigil", has(ModItems.DEVIL_SIGIL.get())).save(output);

        // Scrap wood: the Hole's everyday wood. Four boards make two planks (the weathered spruce of the city's shacks),
        // one makes two sticks.
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, Items.SPRUCE_PLANKS, 2)
                .pattern("##").pattern("##").define('#', ModItems.SCRAP_WOOD.get())
                .unlockedBy("has_scrap_wood", has(ModItems.SCRAP_WOOD.get())).save(output, id("spruce_planks_from_scrap_wood"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.STICK, 2)
                .requires(ModItems.SCRAP_WOOD.get())
                .unlockedBy("has_scrap_wood", has(ModItems.SCRAP_WOOD.get())).save(output, id("sticks_from_scrap_wood"));
        // Scavenged weapons: a pipe is two lengths of scrap on a stick; the knife an ingot on a leather-bound stick; the
        // wrench three ingots round its jaw; the hatchet an ingot head backed with scrap.
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.RUSTED_PIPE.get())
                .pattern("M").pattern("M").pattern("S").define('M', ModItems.SCRAP_METAL.get()).define('S', Items.STICK)
                .unlockedBy("has_scrap_metal", has(ModItems.SCRAP_METAL.get())).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.COMBAT_KNIFE.get())
                .pattern("I").pattern("L").pattern("S").define('I', Items.IRON_INGOT).define('L', Items.LEATHER).define('S', Items.STICK)
                .unlockedBy("has_iron", has(Items.IRON_INGOT)).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.PIPE_WRENCH.get())
                .pattern("I I").pattern(" I ").pattern(" S ").define('I', Items.IRON_INGOT).define('S', Items.STICK)
                .unlockedBy("has_iron", has(Items.IRON_INGOT)).save(output);
        // The frying pan in five tiers: four of the tier's material beaten into the pan, a stick for the handle.
        tiered(output, ModItems.FRYING_PANS, RecipeCategory.TOOLS, new String[]{"II ", "IIS"});
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.INDUSTRIAL_HATCHET.get())
                .pattern("MI").pattern("MS").define('M', ModItems.SCRAP_METAL.get()).define('I', Items.IRON_INGOT).define('S', Items.STICK)
                .unlockedBy("has_scrap_metal", has(ModItems.SCRAP_METAL.get())).save(output);
        // Their other tiers. The iron ones above keep their recipes (the quest book quotes them). The wrench's shape
        // already takes vanilla's count of material (three, a pickaxe's); the knife and the hatchet would not, so their
        // other tiers take a sword's two (a blade of two on a leather grip) and an axe's three (a head of three on a
        // stick), and no tier is had for less than vanilla asks for its own sword or axe.
        tiered(output, ModItems.COMBAT_KNIVES, RecipeCategory.COMBAT, new String[]{"I", "I", "L"}, false, b -> b.define('L', Items.LEATHER));
        tiered(output, ModItems.PIPE_WRENCHES, RecipeCategory.COMBAT, new String[]{"I I", " I ", " S "}, false, b -> {});
        tiered(output, ModItems.INDUSTRIAL_HATCHETS, RecipeCategory.TOOLS, new String[]{"II", "IS"}, false, b -> {});
        // Twin knives: two of a tier's combat knives and a leather strap, shapeless; netherite only by smithing.
        for (var grade : com.dorohedoro.hole.registry.TieredItems.Grade.values()) {
            if (grade == com.dorohedoro.hole.registry.TieredItems.Grade.NETHERITE) continue;
            var knife = ModItems.COMBAT_KNIVES.get(grade).get();
            ShapelessRecipeBuilder.shapeless(RecipeCategory.COMBAT, ModItems.TWIN_KNIVES.get(grade).get())
                    .requires(knife, 2).requires(Items.LEATHER)
                    .unlockedBy("has_knife", has(knife)).save(output, id(ModItems.TWIN_KNIVES.id(grade)));
        }
        net.minecraft.data.recipes.SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
                        Ingredient.of(ModItems.TWIN_KNIVES.get(com.dorohedoro.hole.registry.TieredItems.Grade.DIAMOND).get()),
                        Ingredient.of(Items.NETHERITE_INGOT), RecipeCategory.COMBAT,
                        ModItems.TWIN_KNIVES.get(com.dorohedoro.hole.registry.TieredItems.Grade.NETHERITE).get())
                .unlocks("has_netherite_ingot", has(Items.NETHERITE_INGOT))
                .save(output, id(ModItems.TWIN_KNIVES.id(com.dorohedoro.hole.registry.TieredItems.Grade.NETHERITE) + "_smithing"));
        // Devil Training Armor, for a candidate whose lent suit is gone: an iron piece, weighted with netherite scrap under
        // a Devil Sigil.
        for (var piece : com.dorohedoro.hole.devil.DevilContent.SUIT) {
            var iron = switch (piece.get().getType()) {
                case HELMET -> Items.IRON_HELMET;
                case CHESTPLATE -> Items.IRON_CHESTPLATE;
                case LEGGINGS -> Items.IRON_LEGGINGS;
                default -> Items.IRON_BOOTS;
            };
            net.minecraft.data.recipes.SmithingTransformRecipeBuilder.smithing(Ingredient.of(ModItems.DEVIL_SIGIL.get()), Ingredient.of(iron),
                            Ingredient.of(Items.NETHERITE_SCRAP), RecipeCategory.COMBAT, piece.get())
                    .unlocks("has_devil_sigil", has(ModItems.DEVIL_SIGIL.get())).save(output, piece.getId().withSuffix("_smithing"));
        }
        // The claw hammer (Shin's weapon, and anyone's tool): a head of three on a stick, an axe's material, every tier.
        tiered(output, ModItems.CLAW_HAMMERS, RecipeCategory.COMBAT, new String[]{"III", " S "});
        // The militia spear: the iron one stays the militia's own (they carry it and sell it), so it is never crafted;
        // the other tiers are, a sword's two of material along a stick, and netherite by smithing.
        tiered(output, ModItems.MILITIA_SPEARS, RecipeCategory.COMBAT, new String[]{"  I", " I ", "S  "}, false, b -> {});
        // The smoke detector: glass over a redstone lamp in a copper box (the seed's copper, redstone and glass), as
        // vanilla's daylight detector is glass over quartz in wood.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.SMOKE_DETECTOR.get())
                .pattern("GGG").pattern("CRC").pattern("CCC")
                .define('G', Items.GLASS).define('C', Items.COPPER_INGOT).define('R', Items.REDSTONE)
                .unlockedBy("has_copper_ingot", has(Items.COPPER_INGOT)).save(output);
        // The smoke still: a reagent jar (the seed's glass bottle and clay, scrap wood for the cork); the refinery, a
        // copper still over a cauldron around a smoke condenser; and the canister, iron round a flask, sealed with
        // refined smoke (whose jar comes back).
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BREWING, ModItems.REAGENT_JAR.get())
                .requires(Items.GLASS_BOTTLE).requires(Items.CLAY_BALL).requires(ModItems.SCRAP_WOOD.get())
                .unlockedBy("has_smoke_residue", has(ModItems.SMOKE_RESIDUE.get())).save(output, id("reagent_jar"));
        ShapedRecipeBuilder.shaped(RecipeCategory.BREWING, ModBlocks.SMOKE_REFINERY.get())
                .pattern("CGC").pattern("CKC").pattern("IUI")
                .define('C', Items.COPPER_INGOT).define('G', Items.GLASS).define('K', ModItems.SMOKE_CONDENSER.get())
                .define('I', Items.IRON_INGOT).define('U', Items.CAULDRON)
                .unlockedBy("has_smoke_condenser", has(ModItems.SMOKE_CONDENSER.get())).save(output, id("smoke_refinery"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.SMOKE_CANISTER.get())
                .pattern(" I ").pattern("IRI").pattern("IFI")
                .define('I', Items.IRON_INGOT).define('R', ModItems.REFINED_SMOKE.get()).define('F', ModItems.EMPTY_SMOKE_FLASK.get())
                .unlockedBy("has_refined_smoke", has(ModItems.REFINED_SMOKE.get())).save(output, id("smoke_canister"));
        // Home-made masks [CANON: made from scratch by sorcerers who cannot buy one]: a blank of leather and paper with an
        // iron nugget for its clasp; the bench, leather over planks as the loom is string over planks; and at the bench
        // only, the blank made into a heart mask (red dye, an iron ingot to stiffen the shape) or a mushroom mask (both
        // mushrooms, white dye for the spots).
        var blank = com.dorohedoro.hole.mask.HomeMadeMasks.MASK_BLANK.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, blank)
                .pattern("PLP").pattern("LNL").define('P', Items.PAPER).define('L', Items.LEATHER).define('N', Items.IRON_NUGGET)
                .unlockedBy("has_leather", has(Items.LEATHER)).save(output, id("mask_blank"));
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.MASK_BENCH.get())
                .pattern("LL").pattern("##").pattern("##").define('L', Items.LEATHER).define('#', net.minecraft.tags.ItemTags.PLANKS)
                .unlockedBy("has_mask_blank", has(blank)).save(output, id("mask_bench"));
        RecipeOutput bench = maskBench(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.COMBAT, com.dorohedoro.hole.mask.HomeMadeMasks.HEART_MASK.get())
                .requires(blank).requires(Items.RED_DYE).requires(Items.IRON_INGOT)
                .unlockedBy("has_mask_blank", has(blank)).save(bench, id("heart_mask"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.COMBAT, com.dorohedoro.hole.mask.HomeMadeMasks.MUSHROOM_MASK.get())
                .requires(blank).requires(Items.RED_MUSHROOM).requires(Items.BROWN_MUSHROOM).requires(Items.WHITE_DYE)
                .unlockedBy("has_mask_blank", has(blank)).save(bench, id("mushroom_mask"));
        // Gear against the Hole: a respirator of leather, glass eyepieces and a charcoal filter; a rain cloak of wool
        // waxed with honeycomb, leather at the shoulders; bandages of wool and string.
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, com.dorohedoro.hole.registry.ModWearables.RESPIRATOR.get())
                .pattern("LLL").pattern("GCG").define('L', Items.LEATHER).define('G', Items.GLASS_PANE).define('C', Items.CHARCOAL)
                .unlockedBy("has_charcoal", has(Items.CHARCOAL)).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, com.dorohedoro.hole.registry.ModWearables.RAIN_CLOAK.get())
                .pattern("L L").pattern("WHW").pattern("WWW").define('L', Items.LEATHER).define('W', net.minecraft.tags.ItemTags.WOOL)
                .define('H', Items.HONEYCOMB).unlockedBy("has_honeycomb", has(Items.HONEYCOMB)).save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.MEDICAL_BANDAGE.get(), 4)
                .requires(Items.WHITE_WOOL).requires(Items.STRING, 2)
                .unlockedBy("has_string", has(Items.STRING)).save(output, id("medical_bandage"));
        // Gyoza: two wheat and a bucket of water make four wrappers (the bucket comes back); a raw meat and a vegetable
        // or mushroom make four fillings; a wrapper folded round a filling is a raw gyoza, fried in any cooker.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ModItems.GYOZA_WRAPPER.get(), 4)
                .requires(Items.WHEAT, 2).requires(Items.WATER_BUCKET)
                .unlockedBy("has_wheat", has(Items.WHEAT)).save(output, id("gyoza_wrapper"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ModItems.GYOZA_FILLING.get(), 4)
                .requires(Ingredient.of(ModDataGen.HoleItemTags.GYOZA_MEATS)).requires(Ingredient.of(ModDataGen.HoleItemTags.GYOZA_VEGETABLES))
                .unlockedBy("has_wrapper", has(ModItems.GYOZA_WRAPPER.get())).save(output, id("gyoza_filling"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ModItems.RAW_GYOZA.get())
                .requires(ModItems.GYOZA_WRAPPER.get()).requires(ModItems.GYOZA_FILLING.get())
                .unlockedBy("has_filling", has(ModItems.GYOZA_FILLING.get())).save(output, id("raw_gyoza"));
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModItems.RAW_GYOZA.get()), RecipeCategory.FOOD, ModItems.GYOZA.get(), 0.35F, 200)
                .unlockedBy("has_raw_gyoza", has(ModItems.RAW_GYOZA.get())).save(output, id("gyoza"));
        SimpleCookingRecipeBuilder.smoking(Ingredient.of(ModItems.RAW_GYOZA.get()), RecipeCategory.FOOD, ModItems.GYOZA.get(), 0.35F, 100)
                .unlockedBy("has_raw_gyoza", has(ModItems.RAW_GYOZA.get())).save(output, id("gyoza_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(Ingredient.of(ModItems.RAW_GYOZA.get()), RecipeCategory.FOOD, ModItems.GYOZA.get(), 0.35F, 600)
                .unlockedBy("has_raw_gyoza", has(ModItems.RAW_GYOZA.get())).save(output, id("gyoza_from_campfire"));

        // Every mob resource has a real survival use rather than being decorative loot.
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModItems.RAW_RAT_MEAT.get()),
                RecipeCategory.FOOD, ModItems.COOKED_RAT_MEAT.get(), 0.2F, 200)
                .unlockedBy("has_rat_meat", has(ModItems.RAW_RAT_MEAT.get())).save(output, id("cooked_rat_meat"));
        SimpleCookingRecipeBuilder.smoking(Ingredient.of(ModItems.RAW_RAT_MEAT.get()),
                RecipeCategory.FOOD, ModItems.COOKED_RAT_MEAT.get(), 0.2F, 100)
                .unlockedBy("has_rat_meat", has(ModItems.RAW_RAT_MEAT.get())).save(output, id("smoked_rat_meat"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ModItems.SALTED_RAT_RATION.get())
                .requires(ModItems.COOKED_RAT_MEAT.get()).requires(ModItems.ROCK_SALT.get())
                .requires(Items.BREAD).unlockedBy("has_salt", has(ModItems.ROCK_SALT.get()))
                .save(output, id("salted_rat_ration"));
        // The crafting seed's "mushrooms, bowl, spices": vanilla's mushroom stew, salted.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ModItems.MUSHROOM_STEW_SPECIAL.get())
                .requires(Items.MUSHROOM_STEW).requires(ModItems.ROCK_SALT.get())
                .unlockedBy("has_salt", has(ModItems.ROCK_SALT.get())).save(output, id("mushroom_stew_special"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, Items.WHITE_WOOL)
                .requires(ModItems.RAT_FUR.get(), 4).unlockedBy("has_rat_fur", has(ModItems.RAT_FUR.get()))
                .save(output, id("wool_from_rat_fur"));
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHITIN_PLATING.get(), 4)
                .pattern("CIC").pattern("ISI").pattern("CIC")
                .define('C', ModItems.REINFORCED_CHITIN.get()).define('I', Items.IRON_NUGGET)
                .define('S', Items.STONE_BRICKS)
                .unlockedBy("has_chitin", has(ModItems.REINFORCED_CHITIN.get()))
                .save(output, id("chitin_plating"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.SEWER_ECHO_PROBE.get())
                .pattern("ARA").pattern("RCR").pattern("ISI")
                .define('A', ModItems.ROACH_ANTENNA.get()).define('R', Items.REDSTONE)
                .define('C', Items.COPPER_INGOT).define('I', Items.IRON_NUGGET).define('S', Items.STICK)
                .unlockedBy("has_antenna", has(ModItems.ROACH_ANTENNA.get()))
                .save(output, id("sewer_echo_probe"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.GUNPOWDER, 2)
                .requires(ModItems.RAW_SULFUR.get(), 2).requires(Items.CHARCOAL).requires(Items.REDSTONE)
                .unlockedBy("has_sulfur", has(ModItems.RAW_SULFUR.get()))
                .save(output, id("industrial_gunpowder"));
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModBlocks.LIMESTONE.get()),
                RecipeCategory.MISC, ModItems.LIME_POWDER.get(), 0.1F, 200)
                .unlockedBy("has_limestone", has(ModBlocks.LIMESTONE.get())).save(output, id("lime_from_limestone"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SEWER_BRICKWORK.get(), 4)
                .requires(ModItems.LIME_POWDER.get(), 2).requires(Items.STONE_BRICKS, 2)
                .requires(Items.GRAVEL).unlockedBy("has_lime", has(ModItems.LIME_POWDER.get()))
                .save(output, id("sewer_bricks_from_lime"));
        // Original collected limb can be restored by an experienced Healing
        // Sorcerer, or by any player using this single-use surgical kit.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.SURGICAL_REATTACHMENT_KIT.get())
                .pattern("ISI").pattern("SMS").pattern("ISI")
                .define('I', Items.IRON_NUGGET).define('S', Items.STRING)
                .define('M', ModItems.MEDICAL_SALVE.get())
                .unlockedBy("has_medical_salve", has(ModItems.MEDICAL_SALVE.get()))
                .save(output, id("surgical_reattachment_kit"));
        // The sewing route: needle (iron nuggets), thread (string) and paper for dressings. Early game, no leeches.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.SURGICAL_REATTACHMENT_KIT.get())
                .requires(Items.IRON_NUGGET, 2).requires(Items.STRING, 3).requires(Items.PAPER)
                .unlockedBy("has_string", has(Items.STRING))
                .save(output, id("surgical_reattachment_kit_sewing"));
        // Batch 02: each new animal drop and mineral contributes a functioning survival recipe.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.MEDICAL_SALVE.get())
                .requires(ModItems.LEECH_MUCUS.get(), 2).requires(Items.PAPER).requires(Items.HONEY_BOTTLE)
                .unlockedBy("has_leech", has(ModItems.LEECH_MUCUS.get())).save(output, id("medical_salve"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.SLIME_BALL)
                .requires(ModItems.LEECH_SUCKER.get(), 2).requires(ModItems.LEECH_MUCUS.get())
                .unlockedBy("has_sucker", has(ModItems.LEECH_SUCKER.get())).save(output, id("slime_from_leech"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.GLOW_TONIC.get())
                .requires(ModItems.LUMINOUS_SCALE.get(), 2).requires(Items.HONEY_BOTTLE).requires(Items.GLOW_BERRIES)
                .unlockedBy("has_scale", has(ModItems.LUMINOUS_SCALE.get())).save(output, id("glow_tonic"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.STRING, 2)
                .requires(ModItems.MOTH_SILK.get(), 2)
                .unlockedBy("has_silk", has(ModItems.MOTH_SILK.get())).save(output, id("string_from_moth_silk"));
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CAVERN_LAMP.get(), 2)
                .pattern("GBG").pattern("SLS").pattern("GIG")
                .define('G', Items.GLASS_PANE).define('B', ModItems.BRASS_INGOT.get())
                .define('S', ModItems.LUMINOUS_SCALE.get()).define('L', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_scale", has(ModItems.LUMINOUS_SCALE.get())).save(output, id("cavern_lamp"));
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModItems.RAW_ZINC.get()), RecipeCategory.MISC,
                ModItems.ZINC_INGOT.get(), 0.6F, 200)
                .unlockedBy("has_zinc", has(ModItems.RAW_ZINC.get())).save(output, id("zinc_ingot"));
        SimpleCookingRecipeBuilder.blasting(Ingredient.of(ModItems.RAW_ZINC.get()), RecipeCategory.MISC,
                ModItems.ZINC_INGOT.get(), 0.6F, 100)
                .unlockedBy("has_zinc", has(ModItems.RAW_ZINC.get())).save(output, id("blast_zinc_ingot"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.BRASS_INGOT.get(), 2)
                .requires(ModItems.ZINC_INGOT.get()).requires(Items.COPPER_INGOT)
                .unlockedBy("has_zinc", has(ModItems.ZINC_INGOT.get())).save(output, id("brass_ingot"));
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModItems.OIL_SHALE_CHUNK.get()), RecipeCategory.MISC,
                ModItems.BITUMEN.get(), 0.3F, 200)
                .unlockedBy("has_shale", has(ModItems.OIL_SHALE_CHUNK.get())).save(output, id("bitumen_from_shale"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.SEWER_SEALANT.get(), 2)
                .requires(ModItems.BITUMEN.get()).requires(ModItems.LEECH_MUCUS.get()).requires(Items.SLIME_BALL)
                .unlockedBy("has_bitumen", has(ModItems.BITUMEN.get())).save(output, id("sewer_sealant"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.SEWER_SEALANT.get(), 2)
                .requires(ModItems.BITUMEN.get()).requires(Items.SLIME_BALL, 2).requires(Items.CLAY_BALL)
                .unlockedBy("has_bitumen", has(ModItems.BITUMEN.get())).save(output, id("sewer_sealant_from_slime"));
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.GALVANIZED_PLATING.get(), 4)
                .pattern("ZIZ").pattern("IBI").pattern("ZIZ")
                .define('Z', ModItems.ZINC_INGOT.get()).define('I', Items.IRON_INGOT)
                .define('B', ModItems.SEWER_SEALANT.get())
                .unlockedBy("has_zinc", has(ModItems.ZINC_INGOT.get())).save(output, id("galvanized_plating"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.SLIME_BALL, 2)
                .requires(ModItems.SEWER_SEALANT.get()).requires(ModItems.LEECH_SUCKER.get())
                .unlockedBy("has_sealant", has(ModItems.SEWER_SEALANT.get())).save(output, id("slime_from_sealant"));

        // Every creature part has a use. These two consumables existed with no way to make them.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ModItems.ANTIDOTE_POULTICE.get(), 2)
                .requires(ModItems.SPORE_SAC.get()).requires(ModItems.LEECH_MUCUS.get()).requires(ModItems.FUNGAL_MEMBRANE.get())
                .unlockedBy("has_spore_sac", has(ModItems.SPORE_SAC.get())).save(output, id("antidote_poultice"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, ModItems.EMPTY_SMOKE_FLASK.get())
                .requires(Items.GLASS_BOTTLE).requires(Items.IRON_NUGGET)
                .unlockedBy("has_bottle", has(Items.GLASS_BOTTLE)).save(output, id("empty_smoke_flask"));
        // Tar burns like coal (see the furnace_fuels data map) and lights torches like it.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Items.TORCH, 4)
                .pattern("T").pattern("S")
                .define('T', ModItems.COAGULATED_TAR.get()).define('S', Items.STICK)
                .unlockedBy("has_tar", has(ModItems.COAGULATED_TAR.get())).save(output, id("torch_from_tar"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.LEATHER, 2)
                .requires(ModItems.DENSE_HIDE.get())
                .unlockedBy("has_hide", has(ModItems.DENSE_HIDE.get())).save(output, id("leather_from_dense_hide"));
        // Cooked limbs are food, but nothing made them. They cook like vanilla meat.
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModItems.SEVERED_LEFT_ARM.get()), RecipeCategory.FOOD, ModItems.COOKED_LEFT_ARM.get(), 0.35F, 200)
                .unlockedBy("has_left_arm", has(ModItems.SEVERED_LEFT_ARM.get())).save(output, id("cooked_left_arm"));
        SimpleCookingRecipeBuilder.smoking(Ingredient.of(ModItems.SEVERED_LEFT_ARM.get()), RecipeCategory.FOOD, ModItems.COOKED_LEFT_ARM.get(), 0.35F, 100)
                .unlockedBy("has_left_arm", has(ModItems.SEVERED_LEFT_ARM.get())).save(output, id("cooked_left_arm_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(Ingredient.of(ModItems.SEVERED_LEFT_ARM.get()), RecipeCategory.FOOD, ModItems.COOKED_LEFT_ARM.get(), 0.35F, 600)
                .unlockedBy("has_left_arm", has(ModItems.SEVERED_LEFT_ARM.get())).save(output, id("cooked_left_arm_from_campfire"));
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModItems.SEVERED_RIGHT_ARM.get()), RecipeCategory.FOOD, ModItems.COOKED_RIGHT_ARM.get(), 0.35F, 200)
                .unlockedBy("has_right_arm", has(ModItems.SEVERED_RIGHT_ARM.get())).save(output, id("cooked_right_arm"));
        SimpleCookingRecipeBuilder.smoking(Ingredient.of(ModItems.SEVERED_RIGHT_ARM.get()), RecipeCategory.FOOD, ModItems.COOKED_RIGHT_ARM.get(), 0.35F, 100)
                .unlockedBy("has_right_arm", has(ModItems.SEVERED_RIGHT_ARM.get())).save(output, id("cooked_right_arm_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(Ingredient.of(ModItems.SEVERED_RIGHT_ARM.get()), RecipeCategory.FOOD, ModItems.COOKED_RIGHT_ARM.get(), 0.35F, 600)
                .unlockedBy("has_right_arm", has(ModItems.SEVERED_RIGHT_ARM.get())).save(output, id("cooked_right_arm_from_campfire"));
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModItems.SEVERED_LEFT_LEG.get()), RecipeCategory.FOOD, ModItems.COOKED_LEFT_LEG.get(), 0.35F, 200)
                .unlockedBy("has_left_leg", has(ModItems.SEVERED_LEFT_LEG.get())).save(output, id("cooked_left_leg"));
        SimpleCookingRecipeBuilder.smoking(Ingredient.of(ModItems.SEVERED_LEFT_LEG.get()), RecipeCategory.FOOD, ModItems.COOKED_LEFT_LEG.get(), 0.35F, 100)
                .unlockedBy("has_left_leg", has(ModItems.SEVERED_LEFT_LEG.get())).save(output, id("cooked_left_leg_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(Ingredient.of(ModItems.SEVERED_LEFT_LEG.get()), RecipeCategory.FOOD, ModItems.COOKED_LEFT_LEG.get(), 0.35F, 600)
                .unlockedBy("has_left_leg", has(ModItems.SEVERED_LEFT_LEG.get())).save(output, id("cooked_left_leg_from_campfire"));
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModItems.SEVERED_RIGHT_LEG.get()), RecipeCategory.FOOD, ModItems.COOKED_RIGHT_LEG.get(), 0.35F, 200)
                .unlockedBy("has_right_leg", has(ModItems.SEVERED_RIGHT_LEG.get())).save(output, id("cooked_right_leg"));
        SimpleCookingRecipeBuilder.smoking(Ingredient.of(ModItems.SEVERED_RIGHT_LEG.get()), RecipeCategory.FOOD, ModItems.COOKED_RIGHT_LEG.get(), 0.35F, 100)
                .unlockedBy("has_right_leg", has(ModItems.SEVERED_RIGHT_LEG.get())).save(output, id("cooked_right_leg_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(Ingredient.of(ModItems.SEVERED_RIGHT_LEG.get()), RecipeCategory.FOOD, ModItems.COOKED_RIGHT_LEG.get(), 0.35F, 600)
                .unlockedBy("has_right_leg", has(ModItems.SEVERED_RIGHT_LEG.get())).save(output, id("cooked_right_leg_from_campfire"));
    }

    /**
     * A five-tier family by vanilla's progression: the pattern's {@code I} is the tier's material (any planks, which
     * scrap wood makes; the stone tool materials; iron ingots; diamonds) and {@code S} a stick. Netherite is never
     * crafted: as vanilla's, it is the diamond one at a smithing table with an upgrade template and a netherite ingot.
     */
    private static void tiered(RecipeOutput output, com.dorohedoro.hole.registry.TieredItems.Family<?> family, RecipeCategory category, String[] pattern) {
        tiered(output, family, category, pattern, true, builder -> {});
    }

    /**
     * As above; with {@code craftOriginal} false the original tier keeps the recipe it already had (written out by
     * hand, and quoted by the quest book), and {@code keys} defines any keys besides {@code I} and {@code S}.
     */
    private static void tiered(RecipeOutput output, com.dorohedoro.hole.registry.TieredItems.Family<?> family, RecipeCategory category, String[] pattern,
                               boolean craftOriginal, java.util.function.Consumer<ShapedRecipeBuilder> keys) {
        for (var grade : com.dorohedoro.hole.registry.TieredItems.Grade.values()) {
            if (grade == family.original() && !craftOriginal) continue;
            var item = family.get(grade).get();
            if (grade == com.dorohedoro.hole.registry.TieredItems.Grade.NETHERITE) {
                net.minecraft.data.recipes.SmithingTransformRecipeBuilder.smithing(
                                Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
                                Ingredient.of(family.get(com.dorohedoro.hole.registry.TieredItems.Grade.DIAMOND).get()),
                                Ingredient.of(Items.NETHERITE_INGOT), category, item)
                        .unlocks("has_netherite_ingot", has(Items.NETHERITE_INGOT))
                        .save(output, id(family.id(grade) + "_smithing"));
                continue;
            }
            Ingredient material = switch (grade) {
                case WOODEN -> Ingredient.of(net.minecraft.tags.ItemTags.PLANKS);
                case STONE -> Ingredient.of(net.minecraft.tags.ItemTags.STONE_TOOL_MATERIALS);
                case IRON -> Ingredient.of(Items.IRON_INGOT);
                default -> Ingredient.of(Items.DIAMOND);
            };
            var unlock = switch (grade) {
                case WOODEN -> has(net.minecraft.tags.ItemTags.PLANKS);
                case STONE -> has(net.minecraft.tags.ItemTags.STONE_TOOL_MATERIALS);
                case IRON -> has(Items.IRON_INGOT);
                default -> has(Items.DIAMOND);
            };
            var builder = ShapedRecipeBuilder.shaped(category, item);
            for (String row : pattern) builder.pattern(row);
            builder.define('I', material);
            if (String.join("", pattern).indexOf('S') >= 0) builder.define('S', Items.STICK);
            keys.accept(builder);
            builder.unlockedBy("has_material", unlock).save(output, id(family.id(grade)));
        }
    }

    /**
     * Saves shapeless recipes as mask bench recipes instead ({@link com.dorohedoro.hole.mask.MaskBenchRecipe}), with no
     * unlock advancement: the recipe book does not list them.
     */
    private static RecipeOutput maskBench(RecipeOutput output) {
        return new RecipeOutput() {
            @Override
            public net.minecraft.advancements.Advancement.Builder advancement() {
                return output.advancement();
            }

            @Override
            public void accept(ResourceLocation id, net.minecraft.world.item.crafting.Recipe<?> recipe,
                               @org.jetbrains.annotations.Nullable net.minecraft.advancements.AdvancementHolder advancement,
                               net.neoforged.neoforge.common.conditions.ICondition... conditions) {
                var shapeless = (net.minecraft.world.item.crafting.ShapelessRecipe) recipe;
                output.accept(id, new com.dorohedoro.hole.mask.MaskBenchRecipe(shapeless.getGroup(), shapeless.category(),
                        shapeless.getResultItem(null), shapeless.getIngredients()), null, conditions);
            }
        };
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, path);
    }
}
