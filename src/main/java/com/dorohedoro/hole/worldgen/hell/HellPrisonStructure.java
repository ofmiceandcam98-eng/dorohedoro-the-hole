package com.dorohedoro.hole.worldgen.hell;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import com.dorohedoro.hole.worldgen.sorcerer.TownFrame;
import com.dorohedoro.hole.worldgen.sorcerer.WorldSink;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Hell's Prison as a structure: one per region of Hell (see {@code structure_set/hell_prisons.json}), only in Hell's
 * wastes and soul flats (biome tag {@code has_structure/hell_prison}). The site is levelled at the average ground
 * height of its corners and centre; every column is founded down to rock, and spires and craters inside it are cleared.
 */
public final class HellPrisonStructure extends Structure {
    public static final MapCodec<HellPrisonStructure> CODEC = simpleCodec(HellPrisonStructure::new);
    public static final ResourceKey<Structure> KEY = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "hell_prison"));

    public HellPrisonStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public StructureType<?> type() {
        return HellStructures.PRISON.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        int x0 = chunk.getMinBlockX(), z0 = chunk.getMinBlockZ(), n = HellPrison.SIZE - 1;
        int sum = 0, count = 0, min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int[] at : new int[][]{{0, 0}, {n, 0}, {0, n}, {n, n}, {n / 2, n / 2}}) {
            int h = context.chunkGenerator().getFirstOccupiedHeight(x0 + at[0], z0 + at[1], Heightmap.Types.WORLD_SURFACE_WG,
                    context.heightAccessor(), context.randomState());
            sum += h;
            count++;
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        if (max - min > 24) return Optional.empty();
        int floorY = sum / count;
        long seed = context.seed() ^ chunk.toLong() * 0x9E3779B97F4A7C15L;
        BlockPos origin = new BlockPos(x0, floorY, z0);
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new Piece(x0, z0, floorY, seed))));
    }

    /** The whole compound as one piece; it paints only the part inside each chunk as that chunk generates. */
    public static final class Piece extends StructurePiece {
        private final int x0, z0, floorY;
        private final long seed;

        public Piece(int x0, int z0, int floorY, long seed) {
            super(HellStructures.PRISON_PIECE.get(), 0, new BoundingBox(x0 - 2, floorY - 22, z0 - 2,
                    x0 + HellPrison.SIZE + 1, floorY + 34, z0 + HellPrison.SIZE + 1));
            this.x0 = x0;
            this.z0 = z0;
            this.floorY = floorY;
            this.seed = seed;
            setOrientation(null);
        }

        public Piece(CompoundTag tag) {
            super(HellStructures.PRISON_PIECE.get(), tag);
            this.x0 = tag.getInt("X0");
            this.z0 = tag.getInt("Z0");
            this.floorY = tag.getInt("FloorY");
            this.seed = tag.getLong("Seed");
            setOrientation(null);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putInt("X0", x0);
            tag.putInt("Z0", z0);
            tag.putInt("FloorY", floorY);
            tag.putLong("Seed", seed);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                                RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
            Painter p = new Painter(new TownFrame(x0, z0, HellPrison.SIZE, HellPrison.SIZE, 0), floorY, seed,
                    new WorldSink(level, chunkBox, random));
            HellPrison.paint(p);
        }
    }
}
