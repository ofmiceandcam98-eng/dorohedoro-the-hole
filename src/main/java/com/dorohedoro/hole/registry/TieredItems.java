package com.dorohedoro.hole.registry;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * One weapon or tool in vanilla's five tiers (wooden, stone, iron, diamond, netherite), registered from one definition.
 * The factory is given the tier and fresh properties and sets the attributes the way vanilla's own swords and axes do
 * ({@code SwordItem.createAttributes(tier, base, speed)}), so damage climbs with the tier's bonus exactly as theirs does.
 * Netherite is fire-resistant, as vanilla's is. The tier the item was first made in keeps its original ID, so worlds
 * made before the tiers keep their items; the others take vanilla's prefix ({@code wooden_}, {@code diamond_}, ...).
 */
public final class TieredItems {
    private TieredItems() {}

    public enum Grade {
        WOODEN(Tiers.WOOD, "wooden_", "Wooden"),
        STONE(Tiers.STONE, "stone_", "Stone"),
        IRON(Tiers.IRON, "iron_", "Iron"),
        DIAMOND(Tiers.DIAMOND, "diamond_", "Diamond"),
        NETHERITE(Tiers.NETHERITE, "netherite_", "Netherite");

        public final Tier tier;
        public final String prefix, label;

        Grade(Tier tier, String prefix, String label) {
            this.tier = tier;
            this.prefix = prefix;
            this.label = label;
        }
    }

    /** The five items of one family. {@code original} is the tier that keeps the bare ID. */
    public record Family<T extends Item>(String base, Grade original, Map<Grade, DeferredItem<T>> items) {
        public DeferredItem<T> get(Grade grade) { return items.get(grade); }
        public String id(Grade grade) { return grade == original ? base : grade.prefix + base; }
        public Iterable<DeferredItem<T>> all() { return items.values(); }
    }

    public static <T extends Item> Family<T> register(DeferredRegister.Items register, String base, Grade original,
                                                      BiFunction<Tier, Item.Properties, T> factory) {
        Map<Grade, DeferredItem<T>> items = new EnumMap<>(Grade.class);
        for (Grade grade : Grade.values()) {
            String id = grade == original ? base : grade.prefix + base;
            items.put(grade, register.register(id, () -> {
                Item.Properties props = new Item.Properties();
                if (grade == Grade.NETHERITE) props.fireResistant();
                return factory.apply(grade.tier, props);
            }));
        }
        return new Family<>(base, original, items);
    }
}
