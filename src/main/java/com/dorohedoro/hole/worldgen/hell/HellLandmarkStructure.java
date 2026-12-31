package com.dorohedoro.hole.worldgen.hell;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import com.dorohedoro.hole.worldgen.sorcerer.TownFrame;
import com.dorohedoro.hole.worldgen.sorcerer.WorldSink;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.function.Consumer;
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
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.neoforged.neoforge.common.world.PieceBeardifierModifier;

/**
 * One of Hell's landmarks as a structure. The {@code landmark} field picks which ({@link Landmark}); placement and
 * biomes are data ({@code worldgen/structure/hell_*.json}, {@code structure_set/hell_*.json} and the biome tags
 * {@code has_structure/hell_*}). The site is levelled at the average ground height of its corners and centre; every
 * column is founded down to rock, and spires and craters inside it are cleared. The exam grounds differ: their gate
 * sets the floor ({@link #gateFloor}), and the land round them is shaped to meet them ({@link Piece#getTerrainAdjustment}).
 */
public final class HellLandmarkStructure extends Structure {
    /** The landmarks, their square size, and their painters. */
    public enum Landmark {
        PRISON("prison", HellPrison.SIZE, HellPrison::paint, false, 34, 24, 0),
        STORE("store", HellStore.SIZE, HellStore::paint, false, 34, 24, 0),
        /** The Devils' Hall, where Hell's Devils party; the named Devils live here. */
        PARTY("party", HellPartyHall.SIZE, HellPartyHall::paint, false, 28, 20, 0),
        /**
         * The Devil Church on its own. It no longer generates alone (no structure set): it stands inside En's Mansion
         * [CANON]. Kept so worlds that already have one still load it.
         */
        CHURCH("church", HellChurch.SIZE, HellChurch::paint, true, 46, 24, 0),
        /**
         * En's Mansion: the walled city of the En Family, its palace in the inner ward, the Devil Church and the En Family
         * Door inside. Its start chunk sits near its centre, so the whole city stays within a start's reach of 8 chunks.
         */
        EN_MANSION("en_mansion", com.dorohedoro.hole.worldgen.sorcerer.EnMansion.CITY,
                com.dorohedoro.hole.worldgen.sorcerer.EnMansion::paint, true, com.dorohedoro.hole.worldgen.sorcerer.EnMansion.HEIGHT + 2, 36,
                com.dorohedoro.hole.worldgen.sorcerer.EnMansion.ORIGIN_OFFSET),
        /** The Devil Exam grounds: the yard, the bats' roost and a tall Devil Church. */
        EXAM("exam", HellExamGrounds.SIZE, HellExamGrounds::paint, false, HellExamGrounds.HEIGHT, 24, 0);

        public final String id;
        public final int size;
        final Consumer<Painter> painter;
        /** True for landmarks of the Sorcerers' World; the rest belong to Hell. */
        public final boolean sorcerersWorld;
        /** How far above the floor the landmark reaches, and the most the ground may rise across its site. */
        public final int height, maxRise;
        /** How far west and north of its start chunk's corner the landmark's own origin lies. */
        public final int offset;

        Landmark(String id, int size, Consumer<Painter> painter, boolean sorcerersWorld, int height, int maxRise, int offset) {
            this.offset = offset;
            this.id = id;
            this.size = size;
            this.painter = painter;
            this.sorcerersWorld = sorcerersWorld;
            this.height = height;
            this.maxRise = maxRise;
        }

        static Landmark byId(String id) {
            for (Landmark l : values()) if (l.id.equals(id)) return l;
            return PRISON;
        }
    }

    public static final MapCodec<HellLandmarkStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i), Codec.STRING.fieldOf("landmark").forGetter(s -> s.landmark.id)
    ).apply(i, (settings, id) -> new HellLandmarkStructure(settings, Landmark.byId(id))));

    public static final ResourceKey<Structure> PRISON_KEY = key("hell_prison");
    public static final ResourceKey<Structure> STORE_KEY = key("hell_store");
    public static final ResourceKey<Structure> PARTY_KEY = key("hell_party");
    public static final ResourceKey<Structure> CHURCH_KEY = key("hell_church");
    public static final ResourceKey<Structure> EN_MANSION_KEY = key("en_mansion");
    public static final ResourceKey<Structure> EXAM_KEY = key("hell_exam");

    private static ResourceKey<Structure> key(String name) {
        return ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, name));
    }

    private final Landmark landmark;

    public HellLandmarkStructure(StructureSettings settings, Landmark landmark) {
        super(settings);
        this.landmark = landmark;
    }

    @Override
    public StructureType<?> type() {
        return HellStructures.LANDMARK.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        // Each landmark generates only in its own world, whatever biomes a tag might list.
        var source = context.biomeSource();
        boolean sorcerers = source instanceof com.dorohedoro.hole.worldgen.SorcererVanillaBiomeSource
                || source instanceof com.dorohedoro.hole.worldgen.SorcererBiomeSource;
        boolean hell = source instanceof com.dorohedoro.hole.worldgen.HellBiomeSource;
        if (landmark.sorcerersWorld ? !sorcerers : !hell) return Optional.empty();
        ChunkPos chunk = context.chunkPos();
        if (crowded(context.seed(), chunk)) return Optional.empty();
        int x0 = chunk.getMinBlockX() - landmark.offset, z0 = chunk.getMinBlockZ() - landmark.offset, n = landmark.size - 1;
        int sum = 0, count = 0, min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int[] at : new int[][]{{0, 0}, {n, 0}, {0, n}, {n, n}, {n / 2, n / 2}}) {
            int h = context.chunkGenerator().getFirstOccupiedHeight(x0 + at[0], z0 + at[1], Heightmap.Types.WORLD_SURFACE_WG,
                    context.heightAccessor(), context.randomState());
            sum += h;
            count++;
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        if (max - min > landmark.maxRise) return Optional.empty();
        int floorY = landmark == Landmark.EXAM ? gateFloor(context, x0 + HellExamGrounds.GATE, z0) : sum / count;
        if (landmark == Landmark.EXAM && (floorY == Integer.MIN_VALUE || min < floorY - 14 || max > floorY + 16)) return Optional.empty();
        long seed = context.seed() ^ chunk.toLong() * 0x9E3779B97F4A7C15L;
        return Optional.of(new GenerationStub(new BlockPos(chunk.getMinBlockX(), floorY, chunk.getMinBlockZ()),
                builder -> builder.addPiece(new Piece(landmark, x0, z0, floorY, seed))));
    }

    /**
     * The floor of a landmark whose gate at {@code x} opens north: level with the ground outside, so nobody has to dig
     * their way in. {@link Integer#MIN_VALUE} where the way up to the gate is too steep to walk.
     */
    private static int gateFloor(GenerationContext context, int x, int z0) {
        int floor = 0;
        for (int out : new int[]{6, 13, 20}) {
            int h = context.chunkGenerator().getFirstOccupiedHeight(x, z0 - out, Heightmap.Types.WORLD_SURFACE_WG,
                    context.heightAccessor(), context.randomState());
            if (out == 6) floor = h;
            else if (Math.abs(h - floor) > 4) return Integer.MIN_VALUE;
        }
        return floor;
    }

    /**
     * Hell's landmarks in order of precedence, with their placements: these mirror {@code structure_set/hell_*.json}.
     * Vanilla allows one exclusion zone per set, so a later landmark (the Store, then the Devils' Hall, then the exam
     * grounds) gives way here to any earlier one whose possible start would bring the two within {@link #CLEARANCE}
     * blocks of each other. A new landmark goes last, so the ones before it stay where every older version put them.
     */
    private static final Landmark[] PRECEDENCE = {Landmark.PRISON, Landmark.STORE, Landmark.PARTY, Landmark.EXAM};
    private static final RandomSpreadStructurePlacement[] PLACEMENTS = {
            spread(40, 18, 66601234), spread(36, 16, 66601777), spread(40, 18, 66609413), spread(44, 20, 66612021)};
    private static final int CLEARANCE = 12;

    private static RandomSpreadStructurePlacement spread(int spacing, int separation, int salt) {
        return new RandomSpreadStructurePlacement(spacing, separation, RandomSpreadType.LINEAR, salt);
    }

    private boolean crowded(long seed, ChunkPos chunk) {
        int rank = java.util.Arrays.asList(PRECEDENCE).indexOf(landmark);
        if (rank <= 0) return false;
        int ax = chunk.getMinBlockX() - landmark.offset, az = chunk.getMinBlockZ() - landmark.offset;
        for (int i = 0; i < rank; i++) {
            Landmark other = PRECEDENCE[i];
            RandomSpreadStructurePlacement placement = PLACEMENTS[i];
            int spacing = placement.spacing();
            int cx = Math.floorDiv(chunk.x, spacing), cz = Math.floorDiv(chunk.z, spacing);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    ChunkPos start = placement.getPotentialStructureChunk(seed, (cx + dx) * spacing, (cz + dz) * spacing);
                    int bx = start.getMinBlockX() - other.offset, bz = start.getMinBlockZ() - other.offset;
                    boolean apartX = ax + landmark.size + CLEARANCE <= bx || bx + other.size + CLEARANCE <= ax;
                    boolean apartZ = az + landmark.size + CLEARANCE <= bz || bz + other.size + CLEARANCE <= az;
                    if (!apartX && !apartZ) return true;
                }
            }
        }
        return false;
    }

    /** The whole landmark as one piece; it paints only the part inside each chunk as that chunk generates. */
    public static final class Piece extends StructurePiece implements PieceBeardifierModifier {
        private final Landmark landmark;
        private final int x0, z0, floorY;
        private final long seed;

        public Piece(Landmark landmark, int x0, int z0, int floorY, long seed) {
            super(HellStructures.LANDMARK_PIECE.get(), 0, new BoundingBox(x0 - 2, floorY - 22, z0 - 2,
                    x0 + landmark.size + 1, floorY + landmark.height, z0 + landmark.size + 1));
            this.landmark = landmark;
            this.x0 = x0;
            this.z0 = z0;
            this.floorY = floorY;
            this.seed = seed;
            setOrientation(null);
        }

        /**
         * Only the exam grounds shape the land round them (the rest say "none" in {@code structure/hell_*.json}, as they
         * always have): level with the floor for a few blocks past the walls and in front of the gate, then blending out.
         */
        @Override
        public TerrainAdjustment getTerrainAdjustment() {
            return landmark == Landmark.EXAM ? TerrainAdjustment.BEARD_BOX : TerrainAdjustment.NONE;
        }

        @Override
        public BoundingBox getBeardifierBox() {
            return new BoundingBox(x0, floorY + 1, z0 - 5, x0 + landmark.size - 1, floorY + landmark.height, z0 + landmark.size - 1);
        }

        @Override
        public int getGroundLevelDelta() {
            return 0;
        }

        public Landmark landmark() { return landmark; }
        public int x0() { return x0; }
        public int z0() { return z0; }
        public int floorY() { return floorY; }

        public Piece(CompoundTag tag) {
            super(HellStructures.LANDMARK_PIECE.get(), tag);
            this.landmark = Landmark.byId(tag.getString("Landmark"));
            this.x0 = tag.getInt("X0");
            this.z0 = tag.getInt("Z0");
            this.floorY = tag.getInt("FloorY");
            this.seed = tag.getLong("Seed");
            setOrientation(null);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putString("Landmark", landmark.id);
            tag.putInt("X0", x0);
            tag.putInt("Z0", z0);
            tag.putInt("FloorY", floorY);
            tag.putLong("Seed", seed);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                                RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
            Painter p = new Painter(new TownFrame(x0, z0, landmark.size, landmark.size, 0), floorY, seed,
                    new WorldSink(level, chunkBox, random));
            landmark.painter.accept(p);
        }
    }
}
