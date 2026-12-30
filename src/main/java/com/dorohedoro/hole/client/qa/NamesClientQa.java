package com.dorohedoro.hole.client.qa;

import com.dorohedoro.hole.Dorohedoro;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Checks, in the real client with its loaded language, that everything this mod registers has a name. A block, item,
 * entity or fluid without one shows its raw translation key ("block.dorohedoro.x") in the inventory, in JEI, or in a
 * block or entity tooltip. Runs once on joining the world, in every client test mode.
 */
final class NamesClientQa {
    private NamesClientQa() {}

    static void check() {
        int total = 0;
        List<String> missing = new ArrayList<>();
        total += scan(BuiltInRegistries.BLOCK, b -> b.getDescriptionId(), missing);
        total += scan(BuiltInRegistries.ITEM, i -> i.getDescriptionId(), missing);
        total += scan(BuiltInRegistries.ENTITY_TYPE, e -> e.getDescriptionId(), missing);
        total += scan(NeoForgeRegistries.FLUID_TYPES, f -> f.getDescriptionId(), missing);
        // A control: a key that exists nowhere must read as missing, or the check above proves nothing.
        String control = "block." + Dorohedoro.MOD_ID + ".clientqa_no_such_block";
        ClientQa.log((I18n.exists(control) ? "FAIL" : "PASS") + " names_control: a made-up key reads as missing");
        ClientQa.log((missing.isEmpty() ? "PASS" : "FAIL") + " names: " + total + " blocks, items, entities and fluid types"
                + (missing.isEmpty() ? " all have a name" : "; " + missing.size() + " without one: " + String.join(", ", missing)));
    }

    private static <T> int scan(Registry<T> registry, Function<T, String> key, List<String> missing) {
        int count = 0;
        for (ResourceLocation id : registry.keySet()) {
            if (!Dorohedoro.MOD_ID.equals(id.getNamespace())) {
                continue;
            }
            count++;
            String descriptionId = key.apply(registry.get(id));
            if (!I18n.exists(descriptionId)) {
                missing.add(descriptionId);
            }
        }
        return count;
    }
}
