package com.dorohedoro.hole.datagen;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.registry.ModDoors;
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

        @Override
        protected void registerStatesAndModels() {
            simpleBlockWithItem(ModBlocks.INDUSTRIAL_DEBRIS.get(), cubeAll(ModBlocks.INDUSTRIAL_DEBRIS.get()));
            simpleBlockWithItem(ModBlocks.RUSTED_PLATING.get(), cubeAll(ModBlocks.RUSTED_PLATING.get()));
            simpleBlockWithItem(ModBlocks.HELL_ROCK.get(), cubeAll(ModBlocks.HELL_ROCK.get()));
            simpleBlockWithItem(ModBlocks.ASH_SOIL.get(), cubeAll(ModBlocks.ASH_SOIL.get()));
            simpleBlockWithItem(ModDoors.REINFORCED_DOOR_FRAME.get(), cubeAll(ModDoors.REINFORCED_DOOR_FRAME.get()));
            simpleBlockWithItem(ModDoors.ETCHED_GATE_STONE.get(), cubeAll(ModDoors.ETCHED_GATE_STONE.get()));
            core(ModDoors.ARTIFICIAL_DOOR_CORE.get(), "artificial_door_core", "reinforced_door_frame");
            core(ModDoors.INFERNAL_DOOR_CORE.get(), "infernal_door_core", "etched_gate_stone");
        }

        /** A frame block with the core's face looking along the gate. */
        private void core(net.minecraft.world.level.block.Block block, String front, String side) {
            var model = models().orientable(front, modLoc("block/" + side), modLoc("block/" + front), modLoc("block/" + side));
            horizontalBlock(block, model);
            simpleBlockItem(block, model);
        }
    }

    static final class Items extends ItemModelProvider {
        Items(PackOutput output, ExistingFileHelper files) {
            super(output, Dorohedoro.MOD_ID, files);
        }

        @Override
        protected void registerModels() {
            basicItem(ModItems.SCRAP_METAL.get());
            // The door block is drawn by its block entity renderer; its blockstate and particle model are hand-written.
            basicItem(ModDoors.NETHER_DOOR_ITEM.get());
            basicItem(ModDoors.EN_FAMILY_DOOR_ITEM.get());
            basicItem(ModDoors.DOOR_SMOKE.get());
            for (var item : java.util.List.of(ModDoors.SMOKE_RESIDUE, ModDoors.SMOKE_CONDENSER, ModDoors.SMOKE_CONDUIT, ModDoors.PRESERVED_SMOKE_CONDUIT,
                    ModDoors.DEVIL_SIGIL)) {
                basicItem(item.get());
            }
            for (var tool : java.util.List.of(ModDoors.DOOR_ACTIVATION_TOOL, ModDoors.DOOR_LINKING_KEY, ModDoors.RITUAL_DAGGER)) {
                handheldItem(tool.get());
            }
        }
    }
}
