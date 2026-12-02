package com.dorohedoro.hole.worldgen.hell;

import com.dorohedoro.hole.Dorohedoro;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registry entries for Hell's landmarks. Placement and biomes are data, under {@code worldgen/structure*}. */
public final class HellStructures {
    private HellStructures() {}

    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Dorohedoro.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Dorohedoro.MOD_ID);

    public static final DeferredHolder<StructureType<?>, StructureType<HellLandmarkStructure>> LANDMARK =
            TYPES.register("hell_landmark", () -> () -> HellLandmarkStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> LANDMARK_PIECE =
            PIECES.register("hell_landmark", () -> (StructurePieceType.ContextlessType) HellLandmarkStructure.Piece::new);

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        PIECES.register(modBus);
    }
}
