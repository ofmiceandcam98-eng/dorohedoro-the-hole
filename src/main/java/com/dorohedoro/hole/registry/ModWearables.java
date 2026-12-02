package com.dorohedoro.hole.registry;

import com.dorohedoro.hole.Dorohedoro;
import java.util.EnumMap;
import java.util.LinkedHashMap;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Faction clothing that members drop: each militia rank's mask or headgear and coat, the militia's trousers, and the
 * Cross-Eyes' jacket. Each looks exactly like the gear on the mob that drops it; the textures come from the same
 * drawing code as the skins ({@code tools/ui/gen-militia.mjs}). Leather-tier protection, repaired with leather.
 */
public final class ModWearables {
    private ModWearables() {}

    private static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, Dorohedoro.MOD_ID);

    /** The militia's ranks, in the order of {@code MilitiaMemberEntity.Rank}. */
    public static final List<String> RANKS = List.of("volunteer", "hunter", "old_guard", "reformist", "captain");

    private static final Map<String, DeferredHolder<ArmorMaterial, ArmorMaterial>> LOOKS = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<ArmorItem>> MASKS = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<ArmorItem>> COATS = new LinkedHashMap<>();
    public static final DeferredItem<ArmorItem> MILITIA_TROUSERS;
    public static final DeferredItem<ArmorItem> CROSS_EYES_JACKET;

    /**
     * The masks of En's family and the named Devils [CANON looks], by character id: worn as helmets, each its own 3D
     * model (client: {@code CastMaskModel}); the family drop theirs when they fall.
     */
    public static final List<String> CAST_MASK_IDS = List.of("en", "shin", "noi", "ebisu", "fujita", "turkey", "moroku", "beelzebub", "duston");
    public static final Map<String, DeferredItem<ArmorItem>> CAST_MASKS = new LinkedHashMap<>();

    static {
        for (String id : CAST_MASK_IDS) CAST_MASKS.put(id, item(id + "_mask", material(id + "_mask"), ArmorItem.Type.HELMET));
        for (String rank : RANKS) {
            String id = "militia_" + rank;
            LOOKS.put(rank, material(id));
            MASKS.put(rank, item(id + "_mask", LOOKS.get(rank), ArmorItem.Type.HELMET));
            COATS.put(rank, item(id + "_coat", LOOKS.get(rank), ArmorItem.Type.CHESTPLATE));
        }
        MILITIA_TROUSERS = item("militia_trousers", material("militia_trousers"), ArmorItem.Type.LEGGINGS);
        CROSS_EYES_JACKET = item("cross_eyes_jacket", material("cross_eyes"), ArmorItem.Type.CHESTPLATE);
    }

    public static void register(IEventBus modBus) {
        MATERIALS.register(modBus);
    }

    private static DeferredHolder<ArmorMaterial, ArmorMaterial> material(String id) {
        return MATERIALS.register(id, () -> {
            Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
            defense.put(ArmorItem.Type.HELMET, 1);
            defense.put(ArmorItem.Type.CHESTPLATE, 3);
            defense.put(ArmorItem.Type.LEGGINGS, 2);
            defense.put(ArmorItem.Type.BOOTS, 1);
            defense.put(ArmorItem.Type.BODY, 3);
            return new ArmorMaterial(defense, 12, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.LEATHER),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, id))), 0.0F, 0.0F);
        });
    }

    private static DeferredItem<ArmorItem> item(String id, Holder<ArmorMaterial> material, ArmorItem.Type type) {
        return ModItems.ITEMS.register(id, () -> new ArmorItem(material, type, new Item.Properties().durability(type.getDurability(10))));
    }

    /** Loads this class so its items join {@link ModItems#ITEMS} before that register is attached. */
    public static void init() {}
}
