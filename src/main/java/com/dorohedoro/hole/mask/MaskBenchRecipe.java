package com.dorohedoro.hole.mask;

import com.dorohedoro.hole.registry.ModBlocks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/**
 * A shapeless recipe made only at a mask bench: its own type, so a crafting table never sees it. The mask keeps the dye
 * and the wear of the dyeable mask it was made from.
 *
 * <p>It is "special" to the recipe book, as vanilla's dyeing and banner copying are: the bench shows the crafting
 * table's screen, whose book knows nothing of bench recipes, so they are neither listed nor unlocked there; the bench's
 * tooltip names what it makes instead.
 */
public class MaskBenchRecipe extends ShapelessRecipe {
    public MaskBenchRecipe(String group, CraftingBookCategory category, ItemStack result, NonNullList<Ingredient> ingredients) {
        super(group, category, result, ingredients);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack made = super.assemble(input, registries);
        for (int n = 0; n < input.size(); n++) {
            ItemStack from = input.getItem(n);
            if (!from.is(ItemTags.DYEABLE) || !made.is(ItemTags.DYEABLE)) continue;
            var dye = from.get(DataComponents.DYED_COLOR);
            if (dye != null) made.set(DataComponents.DYED_COLOR, dye);
            if (from.isDamageableItem() && made.isDamageableItem()) made.setDamageValue(Math.min(from.getDamageValue(), made.getMaxDamage() - 1));
            break;
        }
        return made;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(ModBlocks.MASK_BENCH.get());
    }

    @Override
    public RecipeType<?> getType() {
        return HomeMadeMasks.MASK_BENCH_TYPE.get();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return HomeMadeMasks.MASK_BENCH_SERIALIZER.get();
    }

    /** Written as vanilla's shapeless recipes are: group, category, result and one to nine ingredients. */
    public static class Serializer implements RecipeSerializer<MaskBenchRecipe> {
        private static final MapCodec<MaskBenchRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.optionalFieldOf("group", "").forGetter(ShapelessRecipe::getGroup),
                CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(ShapelessRecipe::category),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.getResultItem(null)),
                Ingredient.CODEC_NONEMPTY.listOf().fieldOf("ingredients").flatXmap(list -> {
                    Ingredient[] ingredients = list.stream().filter(ingredient -> !ingredient.isEmpty()).toArray(Ingredient[]::new);
                    if (ingredients.length == 0) return DataResult.error(() -> "No ingredients for a mask bench recipe");
                    if (ingredients.length > 9) return DataResult.error(() -> "Too many ingredients for a mask bench recipe");
                    return DataResult.success(NonNullList.of(Ingredient.EMPTY, ingredients));
                }, DataResult::success).forGetter(ShapelessRecipe::getIngredients)
        ).apply(instance, MaskBenchRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, MaskBenchRecipe> STREAM_CODEC = StreamCodec.of(Serializer::write, Serializer::read);

        @Override
        public MapCodec<MaskBenchRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MaskBenchRecipe> streamCodec() {
            return STREAM_CODEC;
        }

        private static void write(RegistryFriendlyByteBuf buf, MaskBenchRecipe recipe) {
            buf.writeUtf(recipe.getGroup());
            buf.writeEnum(recipe.category());
            buf.writeVarInt(recipe.getIngredients().size());
            for (Ingredient ingredient : recipe.getIngredients()) Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ingredient);
            ItemStack.STREAM_CODEC.encode(buf, recipe.getResultItem(null));
        }

        private static MaskBenchRecipe read(RegistryFriendlyByteBuf buf) {
            String group = buf.readUtf();
            CraftingBookCategory category = buf.readEnum(CraftingBookCategory.class);
            NonNullList<Ingredient> ingredients = NonNullList.withSize(buf.readVarInt(), Ingredient.EMPTY);
            ingredients.replaceAll(ignored -> Ingredient.CONTENTS_STREAM_CODEC.decode(buf));
            ItemStack result = ItemStack.STREAM_CODEC.decode(buf);
            return new MaskBenchRecipe(group, category, result, ingredients);
        }
    }
}
