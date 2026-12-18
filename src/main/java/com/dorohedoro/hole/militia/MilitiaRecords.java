package com.dorohedoro.hole.militia;

import com.dorohedoro.hole.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * The old militia's eight records: papers left in the ruins of its headquarters, its posts, the Torture Square and the
 * Neighborhood Council. Each is a {@code militia_record} item with its number in {@code custom_data}
 * ({@code {"militia_record": n}}); using one reads it, and handing it to the rebuilt militia files it
 * ({@link MilitiaOrders}).
 *
 * <p>[CANON] behind them: the Hole has no police; its residents raised a militia against the sorcerers who come
 * through to practise magic on them; the militia wore suits with numbers on the chest and gas masks, carried spears with
 * sorcerers' heads on them, tortured and killed suspected sorcerers, their families with them, in the Torture Square;
 * and it was wiped out and disbanded years before the story. [AU] The documents themselves, their wording, their
 * numbers and dates, are this mod's: the manga shows none of them. The last one leaves the militia's end unexplained
 * [INTERPRETATION], as the manga tells it from the other side.
 *
 * <ol>
 *   <li>The Charter (the ruined headquarters' records room)</li>
 *   <li>The Duty Roster (records room)</li>
 *   <li>The Armoury Ledger (the armoury)</li>
 *   <li>A Patrol Report (the filing cabinets, or a guard post)</li>
 *   <li>Orders for the Square (the Torture Square's chest)</li>
 *   <li>The Families (the filing cabinets, or a guard post)</li>
 *   <li>The Residents' Petition (the Neighborhood Council's records room)</li>
 *   <li>The Last Log (the captain's office)</li>
 * </ol>
 * Guard posts also hold a stray record now and then (any of the eight, so a world made before the ruin existed can still
 * find them all), and militia captains sell a copy of the Charter.
 */
public final class MilitiaRecords {
    private MilitiaRecords() {}

    public static final int COUNT = 8;
    public static final int CHARTER = 1;
    /** Pages in each record, by number. Text is {@code record.dorohedoro.militia.<n>.page.<p>}. */
    private static final int[] PAGES = {3, 2, 2, 2, 2, 2, 2, 3};
    public static final String TAG = "militia_record";

    public static ItemStack stack(int n) {
        ItemStack stack = new ItemStack(ModItems.MILITIA_RECORD.get());
        CompoundTag tag = new CompoundTag();
        tag.putInt(TAG, n);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    /** The record's number, or 0 if the stack is not a record (or a blank one). */
    public static int number(ItemStack stack) {
        if (!stack.is(ModItems.MILITIA_RECORD.get())) return 0;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return 0;
        int n = data.copyTag().getInt(TAG);
        return n >= 1 && n <= COUNT ? n : 0;
    }

    public static Component title(int n) {
        return Component.translatable("record.dorohedoro.militia." + n + ".title");
    }

    public static Component author(int n) {
        return Component.translatable("record.dorohedoro.militia." + n + ".author");
    }

    public static List<Component> pages(int n) {
        List<Component> out = new ArrayList<>();
        for (int p = 1; p <= PAGES[n - 1]; p++) out.add(Component.translatable("record.dorohedoro.militia." + n + ".page." + p));
        return out;
    }
}
