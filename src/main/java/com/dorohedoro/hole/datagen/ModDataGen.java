package com.dorohedoro.hole.datagen;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.worldgen.HoleBiomes;
import com.dorohedoro.hole.worldgen.RealmBiomes;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.BiomeTagsProvider;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import com.dorohedoro.hole.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/** Wires up {@code runData}. Output lands in {@code src/generated/resources}. */
@EventBusSubscriber(modid = Dorohedoro.MOD_ID)
public final class ModDataGen {
    private ModDataGen() {}

    @SubscribeEvent
    public static void gather(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        RegistrySetBuilder registries = new RegistrySetBuilder()
                 .add(Registries.CONFIGURED_FEATURE, ctx -> {
                    RealmBiomeData.configuredFeatures(ctx);
                    HoleMineralFeatures.configuredFeatures(ctx);
                })
                 .add(Registries.PLACED_FEATURE, ctx -> {
                    RealmBiomeData.placedFeatures(ctx);
                    HoleMineralFeatures.placedFeatures(ctx);
                })
                .add(Registries.BIOME, ctx -> {
                    HoleBiomeData.bootstrap(ctx);
                    RealmBiomeData.biomes(ctx);
                });
        DatapackBuiltinEntriesProvider entries =
                new DatapackBuiltinEntriesProvider(output, event.getLookupProvider(), registries, Set.of(Dorohedoro.MOD_ID));
        generator.addProvider(event.includeServer(), entries);
        generator.addProvider(event.includeServer(), ModLoot.provider(output, event.getLookupProvider()));
        generator.addProvider(event.includeServer(), new ModRecipes(output, event.getLookupProvider()));
        HoleBlockTags blockTags = new HoleBlockTags(output, event.getLookupProvider(), event.getExistingFileHelper());
        generator.addProvider(event.includeServer(), blockTags);
        generator.addProvider(event.includeServer(), new HoleItemTags(output, event.getLookupProvider(),
                blockTags.contentsGetter(), event.getExistingFileHelper()));
        generator.addProvider(event.includeClient(), new ModModels.Blocks(output, event.getExistingFileHelper()));
        generator.addProvider(event.includeClient(), new ModModels.Items(output, event.getExistingFileHelper()));
        generator.addProvider(event.includeServer(),
                new HoleBiomeTags(output, entries.getRegistryProvider(), event.getExistingFileHelper()));
    }

    private static final class HoleBlockTags extends BlockTagsProvider {
        HoleBlockTags(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper files) {
            super(output, lookup, Dorohedoro.MOD_ID, files);
        }

        @Override
        protected void addTags(HolderLookup.Provider provider) {
            tag(BlockTags.MINEABLE_WITH_PICKAXE).add(ModBlocks.INDUSTRIAL_DEBRIS.get(), ModBlocks.RUSTED_PLATING.get(), ModBlocks.HELL_ROCK.get(), ModBlocks.SEWER_BRICKWORK.get(),
                    ModBlocks.REINFORCED_DOOR_FRAME.get(), ModBlocks.ETCHED_GATE_STONE.get(),
                    ModBlocks.ARTIFICIAL_DOOR_CORE.get(), ModBlocks.INFERNAL_DOOR_CORE.get(),
                    ModBlocks.GENERATED_DOOR_FRAME.get(), ModBlocks.GENERATED_GATE_STONE.get(),
                    ModBlocks.GENERATED_ARTIFICIAL_CORE.get(), ModBlocks.GENERATED_INFERNAL_CORE.get(),
                    ModBlocks.SULFUR_ORE.get(), ModBlocks.ROCK_SALT_ORE.get(),
                    ModBlocks.LIMESTONE.get(), ModBlocks.CHITIN_PLATING.get(),
                    ModBlocks.ZINC_ORE.get(), ModBlocks.OIL_SHALE_ORE.get(),
                    ModBlocks.DEEPSLATE_SULFUR_ORE.get(), ModBlocks.DEEPSLATE_ROCK_SALT_ORE.get(),
                    ModBlocks.DEEPSLATE_ZINC_ORE.get(), ModBlocks.DEEPSLATE_OIL_SHALE_ORE.get(),
                    ModBlocks.GALVANIZED_PLATING.get(), ModBlocks.CAVERN_LAMP.get(),
                    ModBlocks.SMOKE_STAINED_CONCRETE.get(), ModBlocks.WATER_DAMAGED_PLASTER.get(), ModBlocks.SOOT_BLACKENED_BRICK.get(), ModBlocks.PATCHWORK_MASONRY.get(), ModBlocks.RUSTED_INDUSTRIAL_SHEET.get(), ModBlocks.SEEPAGE_BRICK.get());
            tag(BlockTags.MINEABLE_WITH_SHOVEL).add(ModBlocks.ASH_SOIL.get(), ModBlocks.ASH_SNOW.get(), ModBlocks.ASH_SNOW_BLOCK.get());
            tag(BlockTags.MINEABLE_WITH_PICKAXE).add(ModBlocks.SLUDGE_ICE.get());
            // The Nether Door: hard as obsidian, needs a diamond pickaxe, and outlasts withers and the dragon.
            tag(BlockTags.MINEABLE_WITH_PICKAXE).add(com.dorohedoro.hole.registry.ModDoors.NETHER_DOOR.get());
            tag(BlockTags.NEEDS_DIAMOND_TOOL).add(com.dorohedoro.hole.registry.ModDoors.NETHER_DOOR.get());
            tag(BlockTags.WITHER_IMMUNE).add(com.dorohedoro.hole.registry.ModDoors.NETHER_DOOR.get());
            tag(BlockTags.DRAGON_IMMUNE).add(com.dorohedoro.hole.registry.ModDoors.NETHER_DOOR.get());
            tag(BlockTags.MINEABLE_WITH_PICKAXE).add(ModBlocks.SMOKE_DETECTOR.get());
            tag(BlockTags.MINEABLE_WITH_PICKAXE).add(ModBlocks.SMOKE_REFINERY.get());
            tag(BlockTags.MINEABLE_WITH_AXE).add(ModBlocks.MASK_BENCH.get());
            // Like vanilla ice, snow cannot settle on Sludge-Ice, so the floes stay visible in snowy districts.
            tag(BlockTags.SNOW_LAYER_CANNOT_SURVIVE_ON).add(ModBlocks.SLUDGE_ICE.get());
            // Walking through Ash-Snow layers sounds like walking through snow.
            tag(BlockTags.INSIDE_STEP_SOUND_BLOCKS).add(ModBlocks.ASH_SNOW.get());
            // What the pipe wrench can turn: machines with a facing (or an axis) and no second half to tear apart.
            tag(com.dorohedoro.hole.item.PipeWrenchItem.WRENCHABLE).add(net.minecraft.world.level.block.Blocks.PISTON,
                    net.minecraft.world.level.block.Blocks.STICKY_PISTON, net.minecraft.world.level.block.Blocks.OBSERVER,
                    net.minecraft.world.level.block.Blocks.DISPENSER, net.minecraft.world.level.block.Blocks.DROPPER,
                    net.minecraft.world.level.block.Blocks.HOPPER, net.minecraft.world.level.block.Blocks.REPEATER,
                    net.minecraft.world.level.block.Blocks.COMPARATOR, net.minecraft.world.level.block.Blocks.FURNACE,
                    net.minecraft.world.level.block.Blocks.SMOKER, net.minecraft.world.level.block.Blocks.BLAST_FURNACE,
                    net.minecraft.world.level.block.Blocks.BARREL, net.minecraft.world.level.block.Blocks.LIGHTNING_ROD,
                    net.minecraft.world.level.block.Blocks.END_ROD, net.minecraft.world.level.block.Blocks.CHAIN);

            // Convention ore tags. FTB Ultimine treats everything under c:ores/* as one vein by default, so a vein that
            // crosses from stone into deepslate is mined in one go, and other mods (JEI, EMI, ore finders) see these
            // as ores.
            for (OreTag ore : OreTag.values()) {
                tag(ore.block).add(ore.stone.get(), ore.deepslate.get());
                tag(Tags.Blocks.ORES).addTag(ore.block);
                tag(Tags.Blocks.ORES_IN_GROUND_STONE).add(ore.stone.get());
                tag(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE).add(ore.deepslate.get());
            }
        }
    }

    /** Each mod ore with its block and item convention tags, {@code c:ores/<name>}. */
    enum OreTag {
        SULFUR("sulfur", ModBlocks.SULFUR_ORE, ModBlocks.DEEPSLATE_SULFUR_ORE),
        SALT("salt", ModBlocks.ROCK_SALT_ORE, ModBlocks.DEEPSLATE_ROCK_SALT_ORE),
        ZINC("zinc", ModBlocks.ZINC_ORE, ModBlocks.DEEPSLATE_ZINC_ORE),
        OIL_SHALE("oil_shale", ModBlocks.OIL_SHALE_ORE, ModBlocks.DEEPSLATE_OIL_SHALE_ORE);

        final TagKey<Block> block;
        final TagKey<Item> item;
        final Supplier<? extends Block> stone, deepslate;

        OreTag(String name, Supplier<? extends Block> stone, Supplier<? extends Block> deepslate) {
            this.block = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "ores/" + name));
            this.item = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ores/" + name));
            this.stone = stone;
            this.deepslate = deepslate;
        }
    }

    /** Item twins of the ore tags, plus the metal convention tags other mods look up. */
    static final class HoleItemTags extends ItemTagsProvider {
        HoleItemTags(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
                CompletableFuture<TagsProvider.TagLookup<Block>> blocks, ExistingFileHelper files) {
            super(output, lookup, blocks, Dorohedoro.MOD_ID, files);
        }

        @Override
        protected void addTags(HolderLookup.Provider provider) {
            for (OreTag ore : OreTag.values()) {
                copy(ore.block, ore.item);
                tag(Tags.Items.ORES).addTag(ore.item);
            }
            copy(Tags.Blocks.ORES_IN_GROUND_STONE, Tags.Items.ORES_IN_GROUND_STONE);
            copy(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE, Tags.Items.ORES_IN_GROUND_DEEPSLATE);
            tag(itemTag("raw_materials/zinc")).add(ModItems.RAW_ZINC.get());
            tag(Tags.Items.RAW_MATERIALS).addTag(itemTag("raw_materials/zinc"));
            tag(itemTag("ingots/zinc")).add(ModItems.ZINC_INGOT.get());
            tag(itemTag("ingots/brass")).add(ModItems.BRASS_INGOT.get());
            tag(Tags.Items.INGOTS).addTag(itemTag("ingots/zinc")).addTag(itemTag("ingots/brass"));
            // The scavenged weapons take sword enchantments; the hatchet axe ones (and strips logs).
            tag(ItemTags.SWORDS).add(ModItems.RUSTED_PIPE.get());
            for (var family : java.util.List.of(ModItems.COMBAT_KNIVES, ModItems.PIPE_WRENCHES, ModItems.FRYING_PANS, ModItems.CLAW_HAMMERS, ModItems.TWIN_KNIVES))
                for (var item : family.all()) tag(ItemTags.SWORDS).add(item.get());
            for (var hatchet : ModItems.INDUSTRIAL_HATCHETS.all()) tag(ItemTags.AXES).add(hatchet.get());
            // The respirator and the rain cloak take armour enchantments.
            tag(ItemTags.HEAD_ARMOR).add(com.dorohedoro.hole.registry.ModWearables.RESPIRATOR.get());
            tag(ItemTags.CHEST_ARMOR).add(com.dorohedoro.hole.registry.ModWearables.RAIN_CLOAK.get());
            // The Devil Training Armor, a set of its own.
            tag(ItemTags.HEAD_ARMOR).add(com.dorohedoro.hole.devil.DevilContent.HELMET.get());
            tag(ItemTags.CHEST_ARMOR).add(com.dorohedoro.hole.devil.DevilContent.CHESTPLATE.get());
            tag(ItemTags.LEG_ARMOR).add(com.dorohedoro.hole.devil.DevilContent.LEGGINGS.get());
            tag(ItemTags.FOOT_ARMOR).add(com.dorohedoro.hole.devil.DevilContent.BOOTS.get());
            // The home-made masks: dyed like leather (vanilla's own dye recipe), and enchanted as helmets.
            for (var mask : com.dorohedoro.hole.mask.HomeMadeMasks.MASKS) {
                tag(ItemTags.DYEABLE).add(mask.get());
                tag(ItemTags.HEAD_ARMOR).add(mask.get());
            }
            // What goes into gyoza filling: any raw meat, and a vegetable or a mushroom.
            tag(GYOZA_MEATS).add(Items.PORKCHOP, Items.BEEF, Items.CHICKEN, Items.MUTTON, Items.RABBIT, ModItems.RAW_RAT_MEAT.get());
            tag(GYOZA_VEGETABLES).add(Items.CARROT, Items.POTATO, Items.BEETROOT, Items.BROWN_MUSHROOM, Items.RED_MUSHROOM);
        }

        static final TagKey<Item> GYOZA_MEATS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "gyoza_meats"));
        static final TagKey<Item> GYOZA_VEGETABLES = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "gyoza_vegetables"));

        private static TagKey<Item> itemTag(String path) {
            return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
        }
    }

    /** Hole biomes join the vanilla tags that place strongholds, mineshafts and trial chambers. */
    private static final class HoleBiomeTags extends BiomeTagsProvider {
        HoleBiomeTags(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper files) {
            super(output, lookup, Dorohedoro.MOD_ID, files);
        }

        @Override
        protected void addTags(HolderLookup.Provider provider) {
            tag(BiomeTags.IS_OVERWORLD).add(HoleBiomes.RESIDENTIAL, HoleBiomes.MARKET, HoleBiomes.INDUSTRIAL, HoleBiomes.WATERFRONT,
                    HoleBiomes.DERELICT, HoleBiomes.GRAVEYARD, HoleBiomes.OUTSKIRTS, HoleBiomes.FROSTBITTEN_INDUSTRIAL, HoleBiomes.SNOWFIELDS, HoleBiomes.DEAD_TAIGA,
                    HoleBiomes.DUST_BASIN, HoleBiomes.IRON_BADLANDS, HoleBiomes.MOUNTAIN_RIM, HoleBiomes.UNDERCITY);
            tag(BiomeTags.STRONGHOLD_BIASED_TO).add(HoleBiomes.RESIDENTIAL, HoleBiomes.MARKET, HoleBiomes.INDUSTRIAL, HoleBiomes.WATERFRONT,
                    HoleBiomes.DERELICT, HoleBiomes.GRAVEYARD, HoleBiomes.OUTSKIRTS, HoleBiomes.FROSTBITTEN_INDUSTRIAL, HoleBiomes.SNOWFIELDS, HoleBiomes.DEAD_TAIGA,
                    HoleBiomes.DUST_BASIN, HoleBiomes.IRON_BADLANDS, HoleBiomes.MOUNTAIN_RIM, HoleBiomes.UNDERCITY);
            tag(BiomeTags.HAS_MINESHAFT).add(HoleBiomes.RESIDENTIAL, HoleBiomes.MARKET, HoleBiomes.INDUSTRIAL, HoleBiomes.WATERFRONT,
                    HoleBiomes.DERELICT, HoleBiomes.GRAVEYARD, HoleBiomes.OUTSKIRTS, HoleBiomes.FROSTBITTEN_INDUSTRIAL, HoleBiomes.SNOWFIELDS, HoleBiomes.DEAD_TAIGA,
                    HoleBiomes.DUST_BASIN, HoleBiomes.IRON_BADLANDS, HoleBiomes.MOUNTAIN_RIM, HoleBiomes.UNDERCITY,
                    RealmBiomes.SW_CITY, RealmBiomes.SW_CITY_EDGE, RealmBiomes.SW_FARMLAND,
                    RealmBiomes.SW_WOODLAND, RealmBiomes.SW_HYDRA_FOREST, RealmBiomes.SW_BLIGHT,
                    RealmBiomes.SW_WATERS, RealmBiomes.SW_CAVES, RealmBiomes.SW_FROSTBOUND_HIGHLANDS);
            tag(BiomeTags.HAS_TRIAL_CHAMBERS).add(HoleBiomes.UNDERCITY);
            vanillaSurvivalStructures();
        }

        /**
         * Java 1.21.1 vanilla structures are gated by biome tags. Custom Hole climates
         * otherwise silently exclude many standard exploration/progression locations.
         * Tags append to vanilla data; never replace vanilla structures or the original tags.
         *
         * No artificial ancient city tag: those must remain in vanilla DEEP_DARK so
         * naturally generated sculk shriekers, the Warden and atmosphere stay coherent.
         * No ocean structure tags either, and none are needed: the Hole's rare open sea
         * (worldgen/city/OceanRegions65, from Pass 65) uses vanilla ocean biome IDs, whose own
         * tags already place shipwrecks, ocean ruins and monuments there. The city's canals
         * are not ocean and must not be tagged as such.
         */
        private void vanillaSurvivalStructures() {
            // Dry and snowy settlements; vanilla villager systems remain intact. From world detail version 59 the Hole
            // refuses villages and outposts (SorcererStructureFilterMixin): they were buried under the city's ground.
            tag(hasStructure("village_desert")).add(HoleBiomes.DUST_BASIN);
            tag(hasStructure("village_snowy")).add(HoleBiomes.SNOWFIELDS);
            tag(hasStructure("village_taiga")).add(HoleBiomes.DEAD_TAIGA);
            tag(hasStructure("village_savanna")).add(HoleBiomes.IRON_BADLANDS);
            tag(hasStructure("village_plains")).add(HoleBiomes.OUTSKIRTS, HoleBiomes.RESIDENTIAL);

            // Vanilla temples, archaeology and small ruins survive in suitable Hole climates.
            tag(hasStructure("desert_pyramid")).add(HoleBiomes.DUST_BASIN);
            tag(hasStructure("igloo")).add(HoleBiomes.SNOWFIELDS);
            tag(hasStructure("jungle_temple")).add(HoleBiomes.DEAD_TAIGA);
            tag(hasStructure("swamp_hut")).add(HoleBiomes.WATERFRONT);
            tag(hasStructure("trail_ruins")).add(HoleBiomes.DEAD_TAIGA);

            // Larger exploration sites and raids in the more isolated regions.
            tag(hasStructure("woodland_mansion")).add(HoleBiomes.DEAD_TAIGA);
            tag(hasStructure("pillager_outpost")).add(
                    HoleBiomes.OUTSKIRTS, HoleBiomes.SNOWFIELDS, HoleBiomes.DEAD_TAIGA,
                    HoleBiomes.DUST_BASIN, HoleBiomes.IRON_BADLANDS, HoleBiomes.MOUNTAIN_RIM);
            tag(hasStructure("mineshaft_mesa")).add(HoleBiomes.IRON_BADLANDS);
            tag(hasStructure("ruined_portal_desert")).add(HoleBiomes.DUST_BASIN);
            tag(hasStructure("ruined_portal_mountain")).add(HoleBiomes.MOUNTAIN_RIM);
            tag(hasStructure("ruined_portal_swamp")).add(HoleBiomes.WATERFRONT);
            tag(hasStructure("ruined_portal_jungle")).add(HoleBiomes.DEAD_TAIGA);
            tag(hasStructure("ruined_portal_standard")).add(
                    HoleBiomes.RESIDENTIAL, HoleBiomes.MARKET, HoleBiomes.INDUSTRIAL,
                    HoleBiomes.DERELICT, HoleBiomes.GRAVEYARD, HoleBiomes.OUTSKIRTS,
                    HoleBiomes.FROSTBITTEN_INDUSTRIAL, HoleBiomes.SNOWFIELDS,
                    HoleBiomes.DEAD_TAIGA, HoleBiomes.IRON_BADLANDS);
            tag(hasStructure("trial_chambers")).add(
                    HoleBiomes.RESIDENTIAL, HoleBiomes.MARKET, HoleBiomes.INDUSTRIAL,
                    HoleBiomes.WATERFRONT, HoleBiomes.DERELICT, HoleBiomes.GRAVEYARD,
                    HoleBiomes.OUTSKIRTS, HoleBiomes.FROSTBITTEN_INDUSTRIAL,
                    HoleBiomes.SNOWFIELDS, HoleBiomes.DEAD_TAIGA, HoleBiomes.DUST_BASIN,
                    HoleBiomes.IRON_BADLANDS, HoleBiomes.MOUNTAIN_RIM);
        }

        private static TagKey<Biome> hasStructure(String id) {
            return TagKey.create(Registries.BIOME,
                    ResourceLocation.fromNamespaceAndPath("minecraft", "has_structure/" + id));
        }
    }
}
