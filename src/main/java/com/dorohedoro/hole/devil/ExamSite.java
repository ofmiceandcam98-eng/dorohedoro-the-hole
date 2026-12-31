package com.dorohedoro.hole.devil;

import com.dorohedoro.hole.worldgen.RealmBiomes;
import com.dorohedoro.hole.worldgen.hell.HellExamGrounds;
import com.dorohedoro.hole.worldgen.hell.HellLandmarkStructure;
import com.mojang.datafixers.util.Pair;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;

/** One exam grounds in the world, found from any position inside it: where its roost, its terrace and its fruit are. */
public record ExamSite(BlockPos origin) {
    @Nullable
    public static ExamSite at(ServerLevel level, BlockPos pos) {
        HellLandmarkStructure.Piece piece = landmark(level, pos, HellLandmarkStructure.EXAM_KEY);
        return piece == null ? null : new ExamSite(new BlockPos(piece.x0(), piece.floorY(), piece.z0()));
    }

    /** The landmark of this kind standing at {@code pos}, if there is one. */
    @Nullable
    static HellLandmarkStructure.Piece landmark(ServerLevel level, BlockPos pos, ResourceKey<Structure> kind) {
        if (level.dimension() != RealmBiomes.HELL) return null;
        var start = level.structureManager().getStructureWithPieceAt(pos, (Holder<Structure> s) -> s.is(kind));
        if (!start.isValid()) return null;
        return start.getPieces().getFirst() instanceof HellLandmarkStructure.Piece piece ? piece : null;
    }

    /** The nearest landmark of this kind, looked for the way a locator does: nothing is generated to find it. */
    @Nullable
    static BlockPos nearest(ServerLevel level, BlockPos from, ResourceKey<Structure> kind) {
        if (level.dimension() != RealmBiomes.HELL) return null;
        Holder<Structure> holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(kind).orElse(null);
        if (holder == null) return null;
        Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, HolderSet.direct(holder), from, 4, false);
        return found == null ? null : found.getFirst();
    }

    private boolean in(BlockPos pos, int x0, int x1, int y0, int y1, int z0, int z1) {
        int x = pos.getX() - origin.getX(), y = pos.getY() - origin.getY(), z = pos.getZ() - origin.getZ();
        return x >= x0 && x <= x1 && y >= y0 && y <= y1 && z >= z0 && z <= z1;
    }

    /** On the roost's floor, or a step outside it. */
    public boolean atRoost(BlockPos pos) {
        return in(pos, HellExamGrounds.RX0 - 1, HellExamGrounds.RX1, -1, HellExamGrounds.ROOST_ROOF, HellExamGrounds.RZ0 - 1, HellExamGrounds.RZ1 + 1);
    }

    /** Up on the terrace, under the trees. */
    public boolean atTop(BlockPos pos) {
        return in(pos, HellExamGrounds.TX0 - 1, HellExamGrounds.TX1 + 1, HellExamGrounds.TERRACE, HellExamGrounds.HEIGHT,
                HellExamGrounds.TZ0 - 1, HellExamGrounds.TZ1 + 1);
    }

    /** The beam blocks the bats hang from. */
    public List<BlockPos> perches() {
        return HellExamGrounds.PERCHES.stream().map(origin::offset).toList();
    }

    public AABB box() {
        return new AABB(origin.getX(), origin.getY() - 4, origin.getZ(), origin.getX() + HellExamGrounds.SIZE,
                origin.getY() + HellExamGrounds.HEIGHT + 8, origin.getZ() + HellExamGrounds.SIZE);
    }

    /**
     * Keeps the grounds fit for an exam while a candidate is there, whatever others did to them: a bat for an empty
     * perch, and a new stalk where a fruit was torn off its leaf.
     */
    void upkeep(ServerLevel level) {
        List<GiantBatEntity> bats = level.getEntitiesOfClass(GiantBatEntity.class, box().inflate(24));
        if (bats.size() < DevilRules.ROOST_BATS) {
            for (BlockPos perch : perches()) {
                if (!level.isLoaded(perch) || level.getBlockState(perch).isAir() || bats.stream().anyMatch(b -> perch.equals(b.perch()))) continue;
                GiantBatEntity.hangFrom(level, perch);
                break;
            }
        }
        for (BlockPos f : HellExamGrounds.FRUITS) {
            BlockPos at = origin.offset(f);
            if (!level.isLoaded(at) || !level.isEmptyBlock(at)) continue;
            var stalk = DevilContent.CHURCH_FRUIT_BLOCK.get().defaultBlockState();
            if (stalk.canSurvive(level, at)) level.setBlock(at, stalk, Block.UPDATE_ALL);
        }
    }
}
