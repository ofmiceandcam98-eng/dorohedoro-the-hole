package com.dorohedoro.hole.fluid;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Blood: a fluid that behaves exactly like water. It flows the same, makes infinite sources the same way, can be swum
 * in and drowned in, and is carried in a Blood Bucket, filled by using an empty bucket on it. Found in Hell's lakes and
 * pools, and in the drains of its prisons and butchers. Drawn with vanilla's water textures, tinted dark red.
 */
public final class ModFluids {
    private ModFluids() {}

    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Dorohedoro.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Dorohedoro.MOD_ID);

    public static final DeferredHolder<FluidType, FluidType> BLOOD_TYPE = TYPES.register("blood", () -> new FluidType(
            FluidType.Properties.create()
                    .descriptionId("block.dorohedoro.blood")
                    .canSwim(true).canDrown(true).supportsBoating(true).canExtinguish(true).canPushEntity(true)
                    .fallDistanceModifier(0.0F)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                    .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH)) {
        /** Like water: two sources side by side over solid ground make a third. */
        @Override
        public boolean canConvertToSource(FluidState state, LevelReader reader, BlockPos pos) {
            return true;
        }
    });

    public static final DeferredHolder<Fluid, FlowingFluid> BLOOD = FLUIDS.register("blood",
            () -> new BaseFlowingFluid.Source(properties()));
    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_BLOOD = FLUIDS.register("flowing_blood",
            () -> new BaseFlowingFluid.Flowing(properties()));

    public static final DeferredBlock<LiquidBlock> BLOOD_BLOCK = ModBlocks.BLOCKS.register("blood",
            () -> new LiquidBlock(BLOOD.get(), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).replaceable()
                    .noCollission().strength(100.0F).pushReaction(PushReaction.DESTROY).noLootTable().liquid()));

    public static final DeferredItem<BucketItem> BLOOD_BUCKET = ModItems.ITEMS.register("blood_bucket",
            () -> new BucketItem(BLOOD.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    /** Water's own numbers: four blocks of spread on level ground, one level lost per block, five-tick flow. */
    private static BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(BLOOD_TYPE, BLOOD, FLOWING_BLOOD)
                .bucket(BLOOD_BUCKET).block(BLOOD_BLOCK)
                .slopeFindDistance(4).levelDecreasePerBlock(1).tickRate(5).explosionResistance(100.0F);
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        FLUIDS.register(modBus);
    }
}
