package com.dorohedoro.hole.mask;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModItems;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Home-made masks and the bench they are made at (the crafting seed's mask blank, mushroom mask, heart mask and mask
 * bench).
 *
 * <p>[CANON, the wiki's Masks]: most sorcerers buy their masks in stores; those who cannot afford one make their own,
 * plain and lame-looking (as Shin's first mask was), with no effect on their magic, worn so as not to look like a pariah
 * among other sorcerers; Devils such as Beelzebub make the special ones. These are the home-made kind: worn as
 * helmets with a leather cap's protection, dyed like leather, and nothing for magic. The magic system rewards only
 * masks in {@code #dorohedoro:magic_masks/store} and {@code #dorohedoro:magic_masks/devil}; these stay out of both.
 *
 * <p>The mask blank is the plain mask itself. At a {@link MaskBenchBlock mask bench} it becomes a heart mask (after
 * Shin's, whose mask is a heart [CANON]) or a mushroom mask (after the En Family's mushrooms [CANON]), keeping its dye
 * under the new design as leather armor keeps its color under its overlay [AU].
 *
 * <p>Until their art is approved they wear vanilla's leather cap, sprite and worn layers alike.
 */
public final class HomeMadeMasks {
    private HomeMadeMasks() {}

    private static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, Dorohedoro.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Dorohedoro.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Dorohedoro.MOD_ID);

    /** Recipes made only at a mask bench. */
    public static final DeferredHolder<RecipeType<?>, RecipeType<MaskBenchRecipe>> MASK_BENCH_TYPE = RECIPE_TYPES.register("mask_bench",
            () -> RecipeType.simple(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "mask_bench")));
    public static final DeferredHolder<RecipeSerializer<?>, MaskBenchRecipe.Serializer> MASK_BENCH_SERIALIZER = SERIALIZERS.register("mask_bench",
            MaskBenchRecipe.Serializer::new);

    public static final DeferredItem<ArmorItem> MASK_BLANK = mask("mask_blank");
    public static final DeferredItem<ArmorItem> HEART_MASK = mask("heart_mask");
    public static final DeferredItem<ArmorItem> MUSHROOM_MASK = mask("mushroom_mask");
    public static final List<DeferredItem<ArmorItem>> MASKS = List.of(MASK_BLANK, HEART_MASK, MUSHROOM_MASK);

    public static void register(IEventBus modBus) {
        MATERIALS.register(modBus);
        RECIPE_TYPES.register(modBus);
        SERIALIZERS.register(modBus);
    }

    private static DeferredItem<ArmorItem> mask(String id) {
        Holder<ArmorMaterial> material = MATERIALS.register(id, () -> {
            Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
            for (ArmorItem.Type type : ArmorItem.Type.values()) defense.put(type, type == ArmorItem.Type.HELMET ? 1 : 0);
            // Placeholder looks: vanilla's leather cap, dyed underneath and its overlay on top, until the masks' own
            // worn art is approved (then the asset becomes dorohedoro:<id>).
            ResourceLocation look = ResourceLocation.withDefaultNamespace("leather");
            return new ArmorMaterial(defense, 15, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.LEATHER),
                    List.of(new ArmorMaterial.Layer(look, "", true), new ArmorMaterial.Layer(look, "_overlay", false)), 0.0F, 0.0F);
        });
        return ModItems.ITEMS.register(id, () -> new ArmorItem(material, ArmorItem.Type.HELMET,
                new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(5))));
    }
}
