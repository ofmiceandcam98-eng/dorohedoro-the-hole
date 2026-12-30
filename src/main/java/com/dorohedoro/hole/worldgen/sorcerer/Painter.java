package com.dorohedoro.hole.worldgen.sorcerer;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Writes a building in its local frame (see {@link TownFrame}): x along the facade, y = 0 at the ground floor's feet,
 * z from the front wall (0) to the back. Directions are local too: NORTH is out of the front door, SOUTH is the back
 * wall, EAST is +x. Every block state is turned into the world frame on the way out.
 *
 * Painting is a pure function of the plot seed, so a building split across chunks comes out identical from every
 * side; the {@link Sink} decides which writes land (the current chunk) and which are dropped.
 */
public final class Painter {
    public interface Sink {
        boolean inside(BlockPos pos);

        void set(BlockPos pos, BlockState state);

        BlockState get(BlockPos pos);

        void loot(BlockPos pos, ResourceKey<LootTable> table);

        void sign(BlockPos pos, String[] lines);

        void villager(BlockPos pos, VillagerProfession profession);

        /** QA marker: a room's floor centre, the door, the walk end. Ignored by real painting. */
        default void probe(String kind, BlockPos pos) {}

        /** An En Family goon posted here ({@code role}: guard, steward or doorman). Ignored outside real painting. */
        default void goon(BlockPos pos, String role) {}

        /** A Militia member posted here, keeping to it; the captain if {@code captain}. Ignored outside real painting. */
        default void militia(BlockPos pos, boolean captain) {}

        /** One of the cast ({@code who}: an id of {@code CastEntity.Who}) posted here, keeping within {@code radius}. */
        default void cast(BlockPos pos, String who, int radius) {}

        /** A giant bat hanging from the beam at {@code beam} (the Devil Exam's roost). Ignored outside real painting. */
        default void bat(BlockPos beam) {}

        /** A block entity's data for the block already set at {@code pos} ({@code tag} holds its id, not its position). */
        default void blockEntity(BlockPos pos, net.minecraft.nbt.CompoundTag tag) {}

        /** The world box this sink writes into, if it has one: fills and painters outside it are skipped whole. */
        default net.minecraft.world.level.levelgen.structure.BoundingBox bounds() { return null; }
    }

    public final TownFrame frame;
    public final int floorY;
    public final TownRandom rng;
    private final Sink sink;
    private final Rotation rotation;
    /** True: local x runs the other way along the front, and every state is mirrored to match (see {@link #mirrored}). */
    private final boolean mirror;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    public Painter(TownFrame frame, int floorY, long seed, Sink sink) {
        this(frame, floorY, seed, sink, false);
    }

    /**
     * A painter whose local x is mirrored: x = 0 is at the other end of the front. A design drawn as seen from the street
     * (x = 0 at the viewer's left) comes out that way round in a south-facing frame, where unmirrored x = 0 is at the
     * viewer's right.
     */
    public static Painter mirrored(TownFrame frame, int floorY, long seed, Sink sink) {
        return new Painter(frame, floorY, seed, sink, true);
    }

    private Painter(TownFrame frame, int floorY, long seed, Sink sink, boolean mirror) {
        this.mirror = mirror;
        this.frame = frame;
        this.floorY = floorY;
        this.rng = new TownRandom(seed);
        this.sink = sink;
        this.rotation = switch (frame.facing()) {
            case 1 -> Rotation.CLOCKWISE_90;
            case 2 -> Rotation.CLOCKWISE_180;
            case 3 -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** The unmirrored local x of a design x. */
    private int mx(int x) {
        return mirror ? frame.w() - 1 - x : x;
    }

    public int w() {
        return frame.w();
    }

    public int d() {
        return frame.d();
    }

    public BlockPos pos(int x, int y, int z) {
        return new BlockPos(frame.worldX(mx(x), z), floorY + y, frame.worldZ(mx(x), z));
    }

    public Sink sink() {
        return sink;
    }

    // ------------------------------------------------------------ primitives

    public void set(int x, int y, int z, BlockState state) {
        cursor.set(frame.worldX(mx(x), z), floorY + y, frame.worldZ(mx(x), z));
        if (!sink.inside(cursor)) return;
        if (mirror) state = state.mirror(net.minecraft.world.level.block.Mirror.FRONT_BACK);
        sink.set(cursor.immutable(), state.rotate(rotation));
    }

    public void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    public BlockState get(int x, int y, int z) {
        BlockPos p = pos(x, y, z);
        return sink.inside(p) ? sink.get(p) : Blocks.AIR.defaultBlockState();
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        int ax = Math.min(x0, x1), bx = Math.max(x0, x1), ay = Math.min(y0, y1), by = Math.max(y0, y1), az = Math.min(z0, z1), bz = Math.max(z0, z1);
        var clip = sink.bounds();
        if (clip != null) {
            // Skip fills wholly outside the chunk being painted; in the unrotated frame, clamp to it.
            int wx0 = frame.worldX(mx(ax), az), wx1 = frame.worldX(mx(bx), bz), wz0 = frame.worldZ(mx(ax), az), wz1 = frame.worldZ(mx(bx), bz);
            if (Math.max(wx0, wx1) < clip.minX() || Math.min(wx0, wx1) > clip.maxX() || Math.max(wz0, wz1) < clip.minZ()
                    || Math.min(wz0, wz1) > clip.maxZ() || floorY + by < clip.minY() || floorY + ay > clip.maxY()) return;
            if (frame.facing() == 0 && !mirror) {
                ax = Math.max(ax, clip.minX() - frame.minX());
                bx = Math.min(bx, clip.maxX() - frame.minX());
                az = Math.max(az, clip.minZ() - frame.minZ());
                bz = Math.min(bz, clip.maxZ() - frame.minZ());
                ay = Math.max(ay, clip.minY() - floorY);
                by = Math.min(by, clip.maxY() - floorY);
            }
        }
        for (int y = ay; y <= by; y++)
            for (int z = az; z <= bz; z++)
                for (int x = ax; x <= bx; x++) set(x, y, z, state);
    }

    /** True if the local rectangle (any rotation), widened by {@code margin}, reaches into the box being painted. */
    public boolean touches(int x0, int z0, int x1, int z1, int margin) {
        var clip = sink.bounds();
        if (clip == null) return true;
        int wx0 = frame.worldX(mx(x0), z0), wx1 = frame.worldX(mx(x1), z1), wz0 = frame.worldZ(mx(x0), z0), wz1 = frame.worldZ(mx(x1), z1);
        return Math.max(wx0, wx1) + margin >= clip.minX() && Math.min(wx0, wx1) - margin <= clip.maxX()
                && Math.max(wz0, wz1) + margin >= clip.minZ() && Math.min(wz0, wz1) - margin <= clip.maxZ();
    }

    /** Posts an En Family goon at a local cell. */
    public void goon(int x, int y, int z, String role) {
        BlockPos p = pos(x, y, z);
        if (sink.inside(p)) sink.goon(p, role);
    }

    /** Posts one of the cast (En's family, a Devil, Kikurage) at a local cell. */
    public void cast(int x, int y, int z, String who, int radius) {
        BlockPos p = pos(x, y, z);
        if (sink.inside(p)) sink.cast(p, who, radius);
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        fill(x0, y0, z0, x1, y1, z1, block.defaultBlockState());
    }

    public void air(int x0, int y0, int z0, int x1, int y1, int z1) {
        fill(x0, y0, z0, x1, y1, z1, Blocks.AIR);
    }

    /** Perimeter walls of a rectangle, from y0 to y1. */
    public void walls(int x0, int z0, int x1, int z1, int y0, int y1, BlockState state) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                set(x, y, z0, state);
                set(x, y, z1, state);
            }
            for (int z = z0 + 1; z < z1; z++) {
                set(x0, y, z, state);
                set(x1, y, z, state);
            }
        }
    }

    /**
     * Fills from just under the floor down to natural ground, so no corner floats over a slope and no floor opens onto
     * a cave. Stops at the first solid block or after 20 blocks.
     */
    public void foundation(int x, int z, int topY, BlockState state) {
        for (int y = topY, depth = 0; depth < 20; y--, depth++) {
            BlockPos p = pos(x, y, z);
            if (!sink.inside(p)) return;
            BlockState here = sink.get(p);
            if (depth > 0 && solidGround(here)) return;
            set(x, y, z, state);
        }
    }

    /**
     * Settlements generate after vanilla trees, so a tree that rooted where a house or path now stands leaves a trunk
     * or a crown hanging above it. This removes logs, leaves and vines (nothing else) in a column.
     */
    public void clearTrees(int x, int z, int fromY, int toY) {
        for (int y = fromY; y <= toY; y++) {
            BlockPos p = pos(x, y, z);
            if (!sink.inside(p)) return;
            if (isTree(sink.get(p))) set(x, y, z, Blocks.AIR);
        }
    }

    public static boolean isTree(BlockState state) {
        return state.is(net.minecraft.tags.BlockTags.LOGS) || state.is(net.minecraft.tags.BlockTags.LEAVES)
                || state.is(Blocks.VINE) || state.is(Blocks.BEE_NEST);
    }

    /** Natural or placed ground that can carry a wall: not air, not fluid, not plants or snow. */
    public static boolean solidGround(BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty() && !state.canBeReplaced()
                && !state.is(net.minecraft.tags.BlockTags.LEAVES) && !state.is(net.minecraft.tags.BlockTags.LOGS);
    }

    // ------------------------------------------------------------ shaped blocks

    public static BlockState stair(Block block, Direction facing, boolean top) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing)
                .setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    public static BlockState slab(Block block, boolean top) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    public static BlockState facing(Block block, Direction facing) {
        BlockState s = block.defaultBlockState();
        if (s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return s.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        if (s.hasProperty(BlockStateProperties.FACING)) return s.setValue(BlockStateProperties.FACING, facing);
        return s;
    }

    public static BlockState axis(Block block, Direction.Axis axis) {
        BlockState s = block.defaultBlockState();
        return s.hasProperty(BlockStateProperties.AXIS) ? s.setValue(BlockStateProperties.AXIS, axis) : s;
    }

    public void door(int x, int y, int z, Block door, Direction facing, boolean rightHinge) {
        BlockState base = door.defaultBlockState().setValue(DoorBlock.FACING, facing)
                .setValue(DoorBlock.HINGE, rightHinge ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT);
        set(x, y, z, base.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(x, y + 1, z, base.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** A bed whose head is one step from (x, z) in {@code head}. */
    public void bed(int x, int y, int z, Direction head, Block bed) {
        BlockState foot = bed.defaultBlockState().setValue(BedBlock.FACING, head).setValue(BedBlock.PART, BedPart.FOOT);
        set(x, y, z, foot);
        set(x + head.getStepX(), y, z + head.getStepZ(), foot.setValue(BedBlock.PART, BedPart.HEAD));
    }

    public void chest(int x, int y, int z, Direction facing, ResourceKey<LootTable> table) {
        set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
        BlockPos p = pos(x, y, z);
        if (sink.inside(p) && table != null) sink.loot(p, table);
    }

    public void barrel(int x, int y, int z, Direction facing, ResourceKey<LootTable> table) {
        set(x, y, z, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, facing));
        BlockPos p = pos(x, y, z);
        if (sink.inside(p) && table != null) sink.loot(p, table);
    }

    public void lantern(int x, int y, int z, boolean hanging) {
        set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, hanging));
    }

    public void soulLantern(int x, int y, int z, boolean hanging) {
        set(x, y, z, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, hanging));
    }

    /** A wall sign on the block at (x, y, z), its face looking {@code facing}. */
    public void sign(int x, int y, int z, Block wallSign, Direction facing, String... lines) {
        set(x, y, z, wallSign.defaultBlockState().setValue(WallSignBlock.FACING, facing));
        BlockPos p = pos(x, y, z);
        if (sink.inside(p)) sink.sign(p, lines);
    }

    /**
     * A wall banner hung on the block behind it, its face looking {@code facing}; {@code layers} are pairs of a pattern
     * (a banner pattern's id, as "curly_border" for vanilla's or "dorohedoro:flayed_face") and a dye colour (as "brown"), bottom layer first.
     */
    public void banner(int x, int y, int z, Block wallBanner, Direction facing, String... layers) {
        set(x, y, z, wallBanner.defaultBlockState().setValue(net.minecraft.world.level.block.WallBannerBlock.FACING, facing));
        BlockPos p = pos(x, y, z);
        if (layers.length < 2 || !sink.inside(p)) return;
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("id", "minecraft:banner");
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (int i = 0; i + 1 < layers.length; i += 2) {
            net.minecraft.nbt.CompoundTag layer = new net.minecraft.nbt.CompoundTag();
            layer.putString("pattern", layers[i].indexOf(':') < 0 ? "minecraft:" + layers[i] : layers[i]);
            layer.putString("color", layers[i + 1]);
            list.add(layer);
        }
        tag.put("patterns", list);
        sink.blockEntity(p, tag);
    }

    public void villager(int x, int y, int z, VillagerProfession profession) {
        BlockPos p = pos(x, y, z);
        if (sink.inside(p)) sink.villager(p, profession);
    }

    public void militia(int x, int y, int z, boolean captain) {
        BlockPos p = pos(x, y, z);
        if (sink.inside(p)) sink.militia(p, captain);
    }

    public void probe(String kind, int x, int y, int z) {
        sink.probe(kind, pos(x, y, z));
    }

    /** Places a converted community template, its local frame matching this painter's (see {@link TemplateLibrary}). */
    public void template(String id) {
        template(id, java.util.Map.of());
    }

    /**
     * Places a template with some blocks swapped for others (a palette variant). Shape, facing and connections carry
     * over, since only blocks that share their properties are swapped.
     */
    public void template(String id, java.util.Map<Block, Block> swap) {
        for (TemplateLibrary.Block b : TemplateLibrary.get(id).blocks()) {
            BlockState state = b.state();
            Block to = swap.get(state.getBlock());
            if (to != null) state = to.withPropertiesOf(state);
            set(b.x(), b.y(), b.z(), state);
        }
    }

    /** Runs {@code body} once per storey with the storey's base y. */
    public void storeys(int count, int height, Consumer<Integer> body) {
        for (int i = 0; i < count; i++) body.accept(i * height);
    }
}
