package com.dorohedoro.hole.datagen;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.registry.ModItems;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

final class ModModels {
    private ModModels() {}

    static final class Blocks extends BlockStateProvider {
        Blocks(PackOutput output, ExistingFileHelper files) {
            super(output, Dorohedoro.MOD_ID, files);
        }

        /**
         * Ash-Snow and Sludge-Ice are vanilla snow and ice under a tint (client/HazardColors); their models are hand-written
         * in src/main/resources (they reference vanilla textures and vanilla's snow-layer shapes). A full stack of eight
         * layers shows the Ash-Snow block, exactly as vanilla snow does.
         */
        private void hazards() {
            var ashBlock = models().getExistingFile(modLoc("block/ash_snow_block"));
            simpleBlockWithItem(ModBlocks.ASH_SNOW_BLOCK.get(), ashBlock);
            getVariantBuilder(ModBlocks.ASH_SNOW.get()).forAllStates(state -> {
                int layers = state.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS);
                var model = layers == 8 ? ashBlock : models().getExistingFile(modLoc("block/ash_snow_height" + layers * 2));
                return net.neoforged.neoforge.client.model.generators.ConfiguredModel.builder().modelFile(model).build();
            });
            itemModels().withExistingParent("ash_snow", modLoc("block/ash_snow_height2"));
            simpleBlockWithItem(ModBlocks.SLUDGE_ICE.get(), models().getExistingFile(modLoc("block/sludge_ice")));
        }

        /** Ores are vanilla stone or deepslate with one of our mineral overlays on top, like vanilla ores. */
        private void ores() {
            ore(ModBlocks.SULFUR_ORE.get(), "stone", "sulfur");
            ore(ModBlocks.DEEPSLATE_SULFUR_ORE.get(), "deepslate", "sulfur");
            ore(ModBlocks.ROCK_SALT_ORE.get(), "stone", "rock_salt");
            ore(ModBlocks.DEEPSLATE_ROCK_SALT_ORE.get(), "deepslate", "rock_salt");
            ore(ModBlocks.ZINC_ORE.get(), "stone", "zinc");
            ore(ModBlocks.DEEPSLATE_ZINC_ORE.get(), "deepslate", "zinc");
            ore(ModBlocks.OIL_SHALE_ORE.get(), "stone", "oil_shale");
            ore(ModBlocks.DEEPSLATE_OIL_SHALE_ORE.get(), "deepslate", "oil_shale");
        }

        private void ore(net.minecraft.world.level.block.Block block, String base, String mineral) {
            String name = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath();
            simpleBlockWithItem(block, models().withExistingParent(name, modLoc("block/ore_overlay"))
                    .texture("base", mcLoc("block/" + base))
                    // Deepslate gets its own overlay: a re-arranged grain layout rimmed in deepslate's shade.
                    .texture("overlay", modLoc("block/ore/" + mineral + ("deepslate".equals(base) ? "_deepslate" : "")))
                    .renderType("cutout"));
        }

        @Override
        protected void registerStatesAndModels() {
            simpleBlockWithItem(ModBlocks.INDUSTRIAL_DEBRIS.get(), cubeAll(ModBlocks.INDUSTRIAL_DEBRIS.get()));
            simpleBlockWithItem(ModBlocks.RUSTED_PLATING.get(), cubeAll(ModBlocks.RUSTED_PLATING.get()));
            simpleBlockWithItem(ModBlocks.HELL_ROCK.get(), cubeAll(ModBlocks.HELL_ROCK.get()));
            simpleBlockWithItem(ModBlocks.ASH_SOIL.get(), cubeAll(ModBlocks.ASH_SOIL.get()));
            simpleBlockWithItem(ModBlocks.SEWER_BRICKWORK.get(), cubeAll(ModBlocks.SEWER_BRICKWORK.get()));
            ores();
            // The smoke detector: a lamp under a copper grate, dark until it senses smoke (hand-written models).
            var detectorOff = models().getExistingFile(modLoc("block/smoke_detector"));
            var detectorOn = models().getExistingFile(modLoc("block/smoke_detector_on"));
            getVariantBuilder(ModBlocks.SMOKE_DETECTOR.get()).forAllStates(state -> net.neoforged.neoforge.client.model.generators.ConfiguredModel.builder()
                    .modelFile(state.getValue(com.dorohedoro.hole.machine.SmokeDetectorBlock.POWER) > 0 ? detectorOn : detectorOff).build());
            simpleBlockItem(ModBlocks.SMOKE_DETECTOR.get(), detectorOff);
            // The smoke refinery, like the composter: the vessel, and what is in it at each level (hand-written models).
            var refinery = models().getExistingFile(modLoc("block/smoke_refinery"));
            var refineryParts = getMultipartBuilder(ModBlocks.SMOKE_REFINERY.get()).part().modelFile(refinery).addModel().end();
            for (int level = 1; level <= com.dorohedoro.hole.machine.SmokeRefineryBlock.READY; level++)
                refineryParts.part().modelFile(models().getExistingFile(modLoc("block/smoke_refinery_contents" + level))).addModel()
                        .condition(com.dorohedoro.hole.machine.SmokeRefineryBlock.LEVEL, level).end();
            simpleBlockItem(ModBlocks.SMOKE_REFINERY.get(), refinery);
            // The mask bench, until its art is approved: a crafting table's front and sides (tools on a workbench)
            // under the cartography table's papered top.
            var bench = models().cube("mask_bench", mcLoc("block/oak_planks"), mcLoc("block/cartography_table_top"),
                    mcLoc("block/crafting_table_front"), mcLoc("block/crafting_table_front"), mcLoc("block/crafting_table_side"),
                    mcLoc("block/crafting_table_side")).texture("particle", mcLoc("block/crafting_table_front"));
            simpleBlockWithItem(ModBlocks.MASK_BENCH.get(), bench);
            simpleBlockWithItem(ModBlocks.LIMESTONE.get(), cubeAll(ModBlocks.LIMESTONE.get()));
            simpleBlockWithItem(ModBlocks.CHITIN_PLATING.get(), cubeAll(ModBlocks.CHITIN_PLATING.get()));
            simpleBlockWithItem(ModBlocks.GALVANIZED_PLATING.get(), cubeAll(ModBlocks.GALVANIZED_PLATING.get()));
            simpleBlockWithItem(ModBlocks.SMOKE_STAINED_CONCRETE.get(), cubeAll(ModBlocks.SMOKE_STAINED_CONCRETE.get()));
            simpleBlockWithItem(ModBlocks.WATER_DAMAGED_PLASTER.get(), cubeAll(ModBlocks.WATER_DAMAGED_PLASTER.get()));
            simpleBlockWithItem(ModBlocks.SOOT_BLACKENED_BRICK.get(), cubeAll(ModBlocks.SOOT_BLACKENED_BRICK.get()));
            simpleBlockWithItem(ModBlocks.PATCHWORK_MASONRY.get(), cubeAll(ModBlocks.PATCHWORK_MASONRY.get()));
            simpleBlockWithItem(ModBlocks.RUSTED_INDUSTRIAL_SHEET.get(), cubeAll(ModBlocks.RUSTED_INDUSTRIAL_SHEET.get()));
            simpleBlockWithItem(ModBlocks.SEEPAGE_BRICK.get(), cubeAll(ModBlocks.SEEPAGE_BRICK.get()));
            // The Cavern Lamp has handcrafted multipart hanging/standing models, not a cube.
            // Its blockstates and item model are authored in src/main/resources and must not be autogenerated.
            simpleBlockWithItem(ModBlocks.REINFORCED_DOOR_FRAME.get(), cubeAll(ModBlocks.REINFORCED_DOOR_FRAME.get()));
            simpleBlockWithItem(ModBlocks.ETCHED_GATE_STONE.get(), cubeAll(ModBlocks.ETCHED_GATE_STONE.get()));
            simpleBlockWithItem(ModBlocks.ARTIFICIAL_DOOR_CORE.get(), cubeAll(ModBlocks.ARTIFICIAL_DOOR_CORE.get()));
            simpleBlockWithItem(ModBlocks.INFERNAL_DOOR_CORE.get(), cubeAll(ModBlocks.INFERNAL_DOOR_CORE.get()));
            simpleBlock(ModBlocks.GENERATED_DOOR_FRAME.get(), cubeAll(ModBlocks.GENERATED_DOOR_FRAME.get()));
            simpleBlock(ModBlocks.GENERATED_GATE_STONE.get(), cubeAll(ModBlocks.GENERATED_GATE_STONE.get()));
            simpleBlock(ModBlocks.GENERATED_ARTIFICIAL_CORE.get(), cubeAll(ModBlocks.GENERATED_ARTIFICIAL_CORE.get()));
            simpleBlock(ModBlocks.GENERATED_INFERNAL_CORE.get(), cubeAll(ModBlocks.GENERATED_INFERNAL_CORE.get()));
            hazards();
            // The camp marker is never drawn; an empty model with a dirt particle keeps the model loader quiet.
            simpleBlock(ModBlocks.CAMP_MARKER.get(), models().getBuilder("camp_marker").texture("particle", mcLoc("block/dirt")));
            var surfaceModel = cubeAll(ModBlocks.PORTAL_SURFACE.get());
            getVariantBuilder(ModBlocks.PORTAL_SURFACE.get()).forAllStates(state ->
                    net.neoforged.neoforge.client.model.generators.ConfiguredModel.builder().modelFile(surfaceModel).build());
        }
    }

    static final class Items extends ItemModelProvider {
        Items(PackOutput output, ExistingFileHelper files) {
            super(output, Dorohedoro.MOD_ID, files);
        }

        @Override
        protected void registerModels() {
            basicItem(ModItems.SCRAP_METAL.get());
            basicItem(ModItems.SCRAP_WOOD.get());
            basicItem(ModItems.GYOZA_WRAPPER.get());
            basicItem(ModItems.GYOZA_FILLING.get());
            basicItem(ModItems.RAW_GYOZA.get());
            basicItem(ModItems.GYOZA.get());
            // Until its art is approved, the stew special wears vanilla's mushroom stew.
            withExistingParent("mushroom_stew_special", mcLoc("item/generated")).texture("layer0", mcLoc("item/mushroom_stew"));
            handheldItem(ModItems.RUSTED_PIPE.get());
            // Until the pans' art is approved (tools/art/author_frying_pan.py), each tier holds vanilla's shovel of its
            // tier: the nearest thing vanilla has to a flat pan on a handle.
            for (var grade : com.dorohedoro.hole.registry.TieredItems.Grade.values())
                withExistingParent(ModItems.FRYING_PANS.id(grade), mcLoc("item/handheld"))
                        .texture("layer0", mcLoc("item/" + grade.prefix + "shovel"));
            // The knife, wrench and hatchet: the iron one is drawn; until the other tiers' art is approved they wear
            // the iron sprite.
            // The claw hammer's iron model, and every militia spear's (a 3D spear with poses), are written by hand in
            // src/main/resources.
            for (var family : java.util.List.of(ModItems.COMBAT_KNIVES, ModItems.PIPE_WRENCHES, ModItems.INDUSTRIAL_HATCHETS, ModItems.CLAW_HAMMERS))
                for (var grade : com.dorohedoro.hole.registry.TieredItems.Grade.values()) {
                    if (grade == family.original()) {
                        if (family != ModItems.CLAW_HAMMERS) handheldItem(family.get(grade).get());
                    } else withExistingParent(family.id(grade), mcLoc("item/handheld"))
                            .texture("layer0", modLoc("item/" + family.base()));
                }
            // Twin knives: until their art is approved, every tier wears the iron combat knife's sprite.
            for (var twin : ModItems.TWIN_KNIVES.all())
                withExistingParent(twin.getId().getPath(), mcLoc("item/handheld")).texture("layer0", modLoc("item/combat_knife"));
            basicItem(ModItems.MEDICAL_BANDAGE.get());
            basicItem(ModItems.MILITIA_RECORD.get());
            basicItem(com.dorohedoro.hole.registry.ModWearables.RESPIRATOR.get());
            // The home-made masks wear vanilla's leather cap (dyed underneath, its overlay on top) until their art is approved.
            for (var mask : com.dorohedoro.hole.mask.HomeMadeMasks.MASKS)
                withExistingParent(mask.getId().getPath(), mcLoc("item/generated"))
                        .texture("layer0", mcLoc("item/leather_helmet")).texture("layer1", mcLoc("item/leather_helmet_overlay"));
            basicItem(com.dorohedoro.hole.registry.ModWearables.RAIN_CLOAK.get());
            basicItem(ModItems.RAW_SULFUR.get());
            basicItem(ModItems.ROCK_SALT.get());
            basicItem(ModItems.LIME_POWDER.get());
            basicItem(ModItems.REINFORCED_CHITIN.get());
            basicItem(ModItems.ROACH_ANTENNA.get());
            basicItem(ModItems.RAT_FUR.get());
            basicItem(ModItems.RAW_RAT_MEAT.get());
            basicItem(ModItems.COOKED_RAT_MEAT.get());
            basicItem(ModItems.SALTED_RAT_RATION.get());
            basicItem(ModItems.SEWER_ECHO_PROBE.get());
            basicItem(ModItems.LEECH_MUCUS.get());
            basicItem(ModItems.LEECH_SUCKER.get());
            basicItem(ModItems.MEDICAL_SALVE.get());
            basicItem(ModItems.LUMINOUS_SCALE.get());
            basicItem(ModItems.MOTH_SILK.get());
            basicItem(ModItems.GLOW_TONIC.get());
            basicItem(ModItems.RAW_ZINC.get());
            basicItem(ModItems.ZINC_INGOT.get());
            basicItem(ModItems.BRASS_INGOT.get());
            basicItem(ModItems.OIL_SHALE_CHUNK.get());
            basicItem(ModItems.BITUMEN.get());
            basicItem(ModItems.SEWER_SEALANT.get());
            basicItem(ModItems.SMOKE_RESIDUE.get());
            basicItem(ModItems.SMOKE_SOAKED_FILTER.get());
            basicItem(ModItems.SMOKE_CONDENSER.get());
            basicItem(ModItems.SMOKE_CONDUIT.get());
            basicItem(ModItems.PRESERVED_SMOKE_CONDUIT.get());
            // The reagent jar, refined smoke and the canisters: until their art is approved they wear vanilla's glass
            // bottle, a potion's bottle with its liquid untinted (a pale gray), and each canister the flask of its smoke
            // (its parent is the flask's own model, so a new kind wears whatever its flask does).
            withExistingParent("reagent_jar", mcLoc("item/generated")).texture("layer0", mcLoc("item/glass_bottle"));
            withExistingParent("refined_smoke", mcLoc("item/generated"))
                    .texture("layer0", mcLoc("item/potion_overlay")).texture("layer1", mcLoc("item/potion"));
            withExistingParent("smoke_canister", mcLoc("item/generated")).texture("layer0", modLoc("item/empty_smoke_flask"));
            for (var type : com.dorohedoro.hole.character.MagicType.values())
                getBuilder(type.id() + "_smoke_canister").parent(
                        new net.neoforged.neoforge.client.model.generators.ModelFile.UncheckedModelFile(modLoc("item/" + type.id() + "_smoke_flask")));
            basicItem(ModItems.DOOR_ACTIVATION_TOOL.get());
            basicItem(ModItems.DOOR_LINKING_KEY.get());
            basicItem(ModItems.DEVIL_SIGIL.get());
            basicItem(ModItems.RITUAL_TOOL.get());
            // The ash snowball model is hand-written: the vanilla snowball, tinted ash gray.
            // Preserve native spawn-egg overlay and NeoForge tint behavior; no fixed baked PNG.
            withExistingParent("sewer_roach_spawn_egg", "minecraft:item/template_spawn_egg");
            withExistingParent("cross_eyes_spawn_egg", "minecraft:item/template_spawn_egg");
            withExistingParent("scrap_rat_spawn_egg", "minecraft:item/template_spawn_egg");
            withExistingParent("sewer_leech_spawn_egg", "minecraft:item/template_spawn_egg");
            withExistingParent("glow_moth_spawn_egg", "minecraft:item/template_spawn_egg");
            withExistingParent("sludge_crawler_spawn_egg", "minecraft:item/template_spawn_egg");
            withExistingParent("rust_eater_beetle_spawn_egg", "minecraft:item/template_spawn_egg");
            withExistingParent("cavern_burrower_spawn_egg", "minecraft:item/template_spawn_egg");
            withExistingParent("spore_crawler_spawn_egg", "minecraft:item/template_spawn_egg");

        }
    }
}
