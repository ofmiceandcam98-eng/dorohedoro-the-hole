package com.dorohedoro.hole.datagen;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.door.DimensionalDoorBlock;
import com.dorohedoro.hole.door.GateCoreBlock;
import com.dorohedoro.hole.door.GateFrameBlock;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.registry.ModDoors;
import com.dorohedoro.hole.registry.ModItems;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

/** Block drops and chest tables. Chests are how items with no other Hole source stay obtainable. */
final class ModLoot {
    private ModLoot() {}

    static LootTableProvider provider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        return new LootTableProvider(output, Set.of(), List.of(
                new LootTableProvider.SubProviderEntry(BlockDrops::new, LootContextParamSets.BLOCK),
                new LootTableProvider.SubProviderEntry(provider -> new Chests(), LootContextParamSets.CHEST)
        ), lookup);
    }

    private static LootPoolSingletonContainer.Builder<?> item(ItemLike item, int min, int max) {
        return LootItem.lootTableItem(item).apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max)));
    }

    private static LootPoolSingletonContainer.Builder<?> entry(ItemLike item, int weight, int min, int max) {
        return item(item, min, max).setWeight(weight);
    }

    private static final class BlockDrops extends BlockLootSubProvider {
        BlockDrops(HolderLookup.Provider lookup) {
            super(Set.of(), FeatureFlags.REGISTRY.allFlags(), lookup);
        }

        @Override
        protected void generate() {
            dropSelf(ModBlocks.RUSTED_PLATING.get());
            dropSelf(ModBlocks.HELL_ROCK.get());
            dropSelf(ModBlocks.ASH_SOIL.get());
            // A crafted Nether Door drops from its lower half. Exit doors made by pairing drop nothing, so linking never duplicates one.
            add(ModDoors.NETHER_DOOR.get(), LootTable.lootTable().withPool(LootPool.lootPool()
                    .add(LootItem.lootTableItem(ModDoors.NETHER_DOOR_ITEM.get()))
                    .when(ExplosionCondition.survivesExplosion())
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(ModDoors.NETHER_DOOR.get())
                            .setProperties(StatePropertiesPredicate.Builder.properties()
                                    .hasProperty(DoorBlock.HALF, DoubleBlockHalf.LOWER)
                                    .hasProperty(DimensionalDoorBlock.EXIT, false)))));
            // The En Family's own doors are generated as exits and drop nothing; a placed one drops itself.
            add(ModDoors.EN_FAMILY_DOOR.get(), LootTable.lootTable().withPool(LootPool.lootPool()
                    .add(LootItem.lootTableItem(ModDoors.EN_FAMILY_DOOR_ITEM.get()))
                    .when(ExplosionCondition.survivesExplosion())
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(ModDoors.EN_FAMILY_DOOR.get())
                            .setProperties(StatePropertiesPredicate.Builder.properties()
                                    .hasProperty(DoorBlock.HALF, DoubleBlockHalf.LOWER)
                                    .hasProperty(DimensionalDoorBlock.EXIT, false)))));
            // Frames and cores a link built at the destination drop nothing, so linking never makes materials.
            add(ModDoors.REINFORCED_DOOR_FRAME.get(), dropUnless(ModDoors.REINFORCED_DOOR_FRAME.get(), GateFrameBlock.GENERATED));
            add(ModDoors.ETCHED_GATE_STONE.get(), dropUnless(ModDoors.ETCHED_GATE_STONE.get(), GateFrameBlock.GENERATED));
            add(ModDoors.ARTIFICIAL_DOOR_CORE.get(), dropUnless(ModDoors.ARTIFICIAL_DOOR_CORE.get(), GateCoreBlock.EXIT));
            add(ModDoors.INFERNAL_DOOR_CORE.get(), dropUnless(ModDoors.INFERNAL_DOOR_CORE.get(), GateCoreBlock.EXIT));
            add(ModBlocks.INDUSTRIAL_DEBRIS.get(), LootTable.lootTable()
                    .withPool(LootPool.lootPool().add(item(ModItems.SCRAP_METAL.get(), 1, 3)))
                    .withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(0.25F)).add(item(Items.IRON_NUGGET, 1, 2))));
        }

        /** Drops itself unless {@code flag} is set (a block a door link built). */
        private LootTable.Builder dropUnless(Block block, net.minecraft.world.level.block.state.properties.BooleanProperty flag) {
            return LootTable.lootTable().withPool(applyExplosionCondition(block, LootPool.lootPool()
                    .add(LootItem.lootTableItem(block))
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                            .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(flag, false)))));
        }

        @Override
        protected Iterable<Block> getKnownBlocks() {
            return ModBlocks.BLOCKS.getEntries().stream().map(holder -> (Block) holder.get()).toList();
        }
    }

    private static final class Chests implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> out) {
            table(out, "starter_cache", 4, 6,
                    entry(Items.BREAD, 10, 2, 4), entry(Items.COOKED_COD, 6, 1, 3), entry(Items.APPLE, 6, 1, 3),
                    entry(Items.OAK_LOG, 10, 3, 6), entry(Items.OAK_SAPLING, 6, 1, 2), entry(Items.WHEAT_SEEDS, 6, 2, 4),
                    entry(Items.CARROT, 4, 1, 3), entry(Items.POTATO, 4, 1, 3), entry(Items.COAL, 8, 2, 5),
                    entry(Items.TORCH, 8, 4, 8), entry(Items.STONE_PICKAXE, 6, 1, 1), entry(Items.STONE_AXE, 4, 1, 1),
                    entry(Items.LEATHER, 4, 1, 3), entry(Items.WATER_BUCKET, 2, 1, 1));
            table(out, "apartment", 1, 4,
                    entry(Items.BREAD, 10, 1, 3), entry(Items.PAPER, 8, 1, 4), entry(Items.BOOK, 4, 1, 2), entry(Items.STRING, 8, 1, 3),
                    entry(Items.STICK, 10, 2, 5), entry(Items.COAL, 6, 1, 3), entry(Items.BONE_MEAL, 4, 1, 3), entry(Items.LEATHER_BOOTS, 2, 1, 1),
                    entry(Items.CANDLE, 4, 1, 2), entry(Items.GLASS_BOTTLE, 4, 1, 2), entry(Items.BOWL, 4, 1, 2), entry(Items.IRON_NUGGET, 4, 1, 4));
            table(out, "shop", 2, 5,
                    entry(Items.EMERALD, 4, 1, 2), entry(Items.PAPER, 8, 2, 5), entry(Items.INK_SAC, 4, 1, 2), entry(Items.WHITE_WOOL, 6, 1, 3),
                    entry(Items.LEATHER, 6, 1, 3), entry(Items.IRON_INGOT, 3, 1, 2), entry(Items.COPPER_INGOT, 5, 1, 3), entry(Items.GLASS_BOTTLE, 6, 1, 3),
                    entry(Items.NAME_TAG, 1, 1, 1), entry(Items.LEAD, 2, 1, 1), entry(Items.BUCKET, 2, 1, 1), entry(Items.SHEARS, 2, 1, 1));
            table(out, "market", 3, 6,
                    entry(Items.WHEAT, 8, 2, 5), entry(Items.CARROT, 8, 2, 4), entry(Items.POTATO, 8, 2, 4), entry(Items.BEETROOT, 6, 2, 4),
                    entry(Items.BEEF, 5, 1, 3), entry(Items.PORKCHOP, 5, 1, 3), entry(Items.CHICKEN, 5, 1, 3), entry(Items.COD, 5, 1, 3),
                    entry(Items.EGG, 5, 1, 3), entry(Items.MILK_BUCKET, 2, 1, 1), entry(Items.SUGAR_CANE, 5, 1, 3), entry(Items.HONEY_BOTTLE, 2, 1, 1),
                    entry(Items.PUMPKIN_SEEDS, 3, 1, 2), entry(Items.MELON_SEEDS, 3, 1, 2), entry(Items.BROWN_MUSHROOM, 4, 1, 2), entry(Items.RED_MUSHROOM, 4, 1, 2),
                    entry(Items.SWEET_BERRIES, 3, 1, 3), entry(Items.COCOA_BEANS, 2, 1, 2), entry(Items.BAMBOO, 2, 1, 2), entry(Items.CACTUS, 2, 1, 1));
            table(out, "clinic", 2, 4,
                    entry(ModDoors.SMOKE_RESIDUE.get(), 4, 1, 2), entry(Items.GLASS_BOTTLE, 8, 1, 3), entry(Items.PAPER, 6, 1, 3), entry(Items.SUGAR, 5, 1, 3), entry(Items.GLISTERING_MELON_SLICE, 2, 1, 1),
                    entry(Items.GOLDEN_APPLE, 1, 1, 1), entry(Items.SPIDER_EYE, 4, 1, 2), entry(Items.WHITE_WOOL, 5, 1, 2), entry(Items.HONEY_BOTTLE, 3, 1, 1));
            table(out, "guard", 2, 4,
                    entry(Items.ARROW, 8, 3, 8), entry(Items.IRON_SWORD, 2, 1, 1), entry(Items.SHIELD, 3, 1, 1), entry(Items.BOW, 3, 1, 1),
                    entry(Items.IRON_INGOT, 6, 1, 3), entry(Items.COOKED_BEEF, 8, 1, 3), entry(Items.GUNPOWDER, 3, 1, 2), entry(Items.SADDLE, 1, 1, 1));
            table(out, "warehouse", 3, 6,
                    entry(Items.OAK_PLANKS, 10, 4, 8), entry(Items.OAK_LOG, 8, 2, 6), entry(Items.SPRUCE_LOG, 6, 2, 6), entry(Items.SAND, 6, 3, 8),
                    entry(Items.GRAVEL, 6, 3, 8), entry(Items.CLAY_BALL, 5, 3, 8), entry(Items.GLASS, 5, 2, 6), entry(Items.RAIL, 5, 3, 8),
                    entry(Items.MINECART, 2, 1, 1), entry(Items.HOPPER, 2, 1, 1), entry(Items.REDSTONE, 4, 2, 6), entry(Items.PAPER, 4, 2, 6));
            table(out, "factory", 3, 5,
                    entry(ModItems.SCRAP_METAL.get(), 12, 2, 6), entry(Items.COAL, 10, 3, 8), entry(Items.IRON_NUGGET, 8, 2, 6), entry(Items.IRON_INGOT, 4, 1, 3),
                    entry(Items.COPPER_INGOT, 6, 1, 4), entry(Items.REDSTONE, 5, 2, 5), entry(Items.PISTON, 2, 1, 1), entry(Items.BUCKET, 3, 1, 1));
            table(out, "scrap", 2, 4,
                    entry(ModItems.SCRAP_METAL.get(), 12, 2, 5), entry(Items.IRON_NUGGET, 8, 1, 4), entry(Items.STRING, 6, 1, 3), entry(Items.ROTTEN_FLESH, 5, 1, 3),
                    entry(Items.BONE, 5, 1, 3), entry(Items.FLINT, 6, 1, 3), entry(Items.LEATHER, 3, 1, 2), entry(Items.NAME_TAG, 1, 1, 1));
            table(out, "nursery", 3, 5,
                    entry(Items.OAK_SAPLING, 6, 1, 3), entry(Items.BIRCH_SAPLING, 5, 1, 3), entry(Items.SPRUCE_SAPLING, 5, 1, 3), entry(Items.JUNGLE_SAPLING, 3, 1, 2),
                    entry(Items.ACACIA_SAPLING, 3, 1, 2), entry(Items.DARK_OAK_SAPLING, 3, 1, 4), entry(Items.WHEAT_SEEDS, 8, 2, 5), entry(Items.BEETROOT_SEEDS, 6, 2, 4),
                    entry(Items.BONE_MEAL, 6, 2, 5), entry(Items.DIRT, 6, 3, 8), entry(Items.APPLE, 4, 1, 2), entry(Items.HONEYCOMB, 2, 1, 2));
            table(out, "hungry_bug", 4, 7,
                    entry(Items.BREAD, 10, 2, 4), entry(Items.COOKED_PORKCHOP, 8, 1, 3), entry(Items.COOKED_CHICKEN, 8, 1, 3), entry(Items.COOKED_BEEF, 6, 1, 3),
                    entry(Items.BAKED_POTATO, 8, 2, 4), entry(Items.WHEAT, 8, 2, 5), entry(Items.CARROT, 6, 2, 4), entry(Items.EGG, 4, 1, 3));
            table(out, "crypt", 2, 4,
                    entry(ModDoors.DEVIL_SIGIL.get(), 1, 1, 1), entry(Items.BONE, 10, 2, 5), entry(Items.ROTTEN_FLESH, 8, 2, 4), entry(Items.GOLD_NUGGET, 6, 1, 5), entry(Items.CANDLE, 5, 1, 2),
                    entry(Items.GOLD_INGOT, 2, 1, 1), entry(Items.MUSIC_DISC_13, 1, 1, 1), entry(Items.EMERALD, 2, 1, 1));
            table(out, "hospital", 3, 6,
                    entry(ModDoors.SMOKE_RESIDUE.get(), 5, 1, 3), entry(ModDoors.DOOR_SMOKE.get(), 1, 1, 1), entry(Items.GLASS_BOTTLE, 8, 2, 4), entry(Items.GOLDEN_APPLE, 3, 1, 1), entry(Items.GLISTERING_MELON_SLICE, 4, 1, 2), entry(Items.GOLDEN_CARROT, 4, 1, 2),
                    entry(Items.PAPER, 6, 2, 5), entry(Items.BREWING_STAND, 2, 1, 1), entry(Items.TOTEM_OF_UNDYING, 1, 1, 1));
            table(out, "department", 3, 6,
                    entry(ModDoors.DEVIL_SIGIL.get(), 1, 1, 1), entry(Items.LEATHER_CHESTPLATE, 5, 1, 1), entry(Items.IRON_HELMET, 2, 1, 1), entry(Items.CLOCK, 3, 1, 1), entry(Items.COMPASS, 3, 1, 1),
                    entry(Items.MAP, 3, 1, 1), entry(Items.SPYGLASS, 2, 1, 1), entry(Items.DIAMOND, 1, 1, 1), entry(Items.EMERALD, 4, 1, 3),
                    entry(Items.BOOK, 5, 1, 3), entry(Items.WHITE_BANNER, 3, 1, 1), entry(Items.TOTEM_OF_UNDYING, 1, 1, 1), entry(Items.MUSIC_DISC_CAT, 1, 1, 1));
            table(out, "lab", 3, 5,
                    entry(ModDoors.SMOKE_RESIDUE.get(), 10, 1, 4), entry(ModDoors.DOOR_SMOKE.get(), 2, 1, 1), entry(ModDoors.DEVIL_SIGIL.get(), 1, 1, 1),
                    entry(Items.GLASS_BOTTLE, 8, 1, 3), entry(Items.BLAZE_POWDER, 2, 1, 1), entry(Items.NETHER_WART, 3, 1, 2), entry(Items.SPIDER_EYE, 5, 1, 2),
                    entry(Items.FERMENTED_SPIDER_EYE, 3, 1, 1), entry(Items.ENDER_PEARL, 1, 1, 1), entry(Items.GHAST_TEAR, 1, 1, 1), entry(Items.BOOK, 5, 1, 3));
        }

        @SafeVarargs
        private static void table(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> out, String name, int minRolls, int maxRolls,
                                  LootPoolSingletonContainer.Builder<?>... entries) {
            LootPool.Builder pool = LootPool.lootPool().setRolls(UniformGenerator.between(minRolls, maxRolls));
            for (LootPoolSingletonContainer.Builder<?> entry : entries) {
                pool.add(entry);
            }
            out.accept(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "chests/" + name)),
                    LootTable.lootTable().withPool(pool));
        }
    }
}
