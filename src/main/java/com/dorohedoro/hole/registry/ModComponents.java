package com.dorohedoro.hole.registry;

import com.dorohedoro.hole.Dorohedoro;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Data the Hole's items carry on the stack. */
public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Dorohedoro.MOD_ID);

    /** Charges of smoke left in a smoke canister ({@link com.dorohedoro.hole.item.SmokeCanisterItem}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SMOKE_CHARGES =
            COMPONENTS.registerComponentType("smoke_charges",
                    builder -> builder.persistent(ExtraCodecs.intRange(0, 64)).networkSynchronized(ByteBufCodecs.VAR_INT));

    private ModComponents() {}

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
    }
}
