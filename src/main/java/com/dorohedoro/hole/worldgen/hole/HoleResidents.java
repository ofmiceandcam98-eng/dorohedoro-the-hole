package com.dorohedoro.hole.worldgen.hole;

import com.dorohedoro.hole.worldgen.city.CityPlan;
import com.dorohedoro.hole.worldgen.city.CityTerrain40;
import com.dorohedoro.hole.worldgen.city.Lot;
import com.dorohedoro.hole.worldgen.city.LotType;
import com.dorohedoro.hole.worldgen.city.Rect;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import com.dorohedoro.hole.worldgen.sorcerer.TownFrame;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.event.EventHooks;

/**
 * The residents of the Hole's hand-designed landmarks (world detail version 59 on). A building names who lives in it
 * through its painter ({@link Painter#villager}, {@link Painter#cast}); the city's canvas ignores those calls, and this
 * pass, run from {@link com.dorohedoro.hole.worldgen.city.CityPopulator}, spawns them. A lot spans several chunks and a
 * chunk's population step may only write into that chunk, so each resident is spawned from the chunk it stands in.
 */
public final class HoleResidents {
    private HoleResidents() {}

    /** True if the lot is one of the landmarks this pass populates (whether or not anyone stands in this chunk). */
    public static boolean populate(WorldGenRegion region, CityPlan plan, Lot lot) {
        if (plan.settings.worldDetailVersion() < 59) return false;
        LotType type = lot.type();
        if (type != LotType.HOSPITAL && type != LotType.RESEARCH_MANOR && type != LotType.DEPARTMENT_STORE
                && type != LotType.NEIGHBORHOOD_COUNCIL && type != LotType.GUARD_POST) return false;
        Rect r = lot.rect();
        int w = r.width() - 2, d = r.depth() - 2;
        boolean fits = switch (type) {
            case HOSPITAL -> HoleHospital.fits(w, d);
            case RESEARCH_MANOR -> HoleManor.fits(w, d);
            case NEIGHBORHOOD_COUNCIL -> HoleCouncil.fits(w, d);
            case GUARD_POST -> HoleGuardPost.fits(w, d);
            default -> HoleDepartmentStore.fits(w, d);
        };
        if (!fits) return false;
        TownFrame frame = new TownFrame(r.x0() + 1, r.z0() + 1, w, d, 2);
        // The same grade the canvas gives the lot (Canvas.beginLot).
        int lift = plan.settings.terrainRelief() ? CityTerrain40.frontageOffset(plan, r) : 0;
        Recorder at = new Recorder(region, plan);
        Painter p = Painter.mirrored(frame, CityPlan.GROUND_Y + lift, lot.hash(), at);
        if (type == LotType.HOSPITAL) HoleHospital.residents(p);
        else if (type == LotType.DEPARTMENT_STORE) HoleDepartmentStore.residents(p);
        else if (type == LotType.NEIGHBORHOOD_COUNCIL) HoleCouncil.residents(p);
        else if (type == LotType.GUARD_POST) HoleGuardPost.residents(p);
        else if (HoleManor.isHome(plan, lot)) HoleManor.residents(p);
        return true;
    }

    /** A painter's sink that draws nothing and spawns the residents standing in the region's chunk. */
    private static final class Recorder implements Painter.Sink {
        private final WorldGenRegion region;
        private final CityPlan plan;
        private final ChunkPos chunk;

        Recorder(WorldGenRegion region, CityPlan plan) {
            this.region = region;
            this.plan = plan;
            this.chunk = region.getCenter();
        }

        @Override
        public boolean inside(BlockPos pos) {
            return pos.getX() >> 4 == chunk.x && pos.getZ() >> 4 == chunk.z
                    && plan.oceanDepthAt(pos.getX(), pos.getZ()) <= 0 && plan.coastalDistanceAt(pos.getX(), pos.getZ()) <= 0;
        }

        @Override
        public void set(BlockPos pos, BlockState state) {}

        @Override
        public BlockState get(BlockPos pos) {
            return region.getBlockState(pos);
        }

        @Override
        public void loot(BlockPos pos, ResourceKey<LootTable> table) {}

        @Override
        public void sign(BlockPos pos, String[] lines) {}

        @Override
        public void villager(BlockPos pos, VillagerProfession profession) {
            if (!clear(pos)) return;
            Villager v = EntityType.VILLAGER.create(region.getLevel());
            if (v == null) return;
            v.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, region.getRandom().nextFloat() * 360F, 0F);
            v.setPersistenceRequired();
            EventHooks.finalizeMobSpawn(v, region, region.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
            // After the spawn has picked the villager's type. A villager who has never traded gives up a profession when
            // they have no work site: a little experience keeps it (the hospital's brewing stands are hers to claim).
            v.setVillagerData(v.getVillagerData().setProfession(profession));
            v.setVillagerXp(1);
            region.addFreshEntityWithPassengers(v);
        }

        @Override
        public void cast(BlockPos pos, String who, int radius) {
            if (!clear(pos)) return;
            var type = com.dorohedoro.hole.registry.ModEntities.CAST.get(com.dorohedoro.hole.entity.CastEntity.Who.byId(who));
            if (type == null) return;
            var e = type.get().create(region.getLevel());
            if (e == null) return;
            e.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, region.getRandom().nextFloat() * 360F, 0F);
            e.finalizeSpawn(region, region.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
            e.post(pos, radius);
            region.addFreshEntityWithPassengers(e);
        }

        @Override
        public void militia(BlockPos pos, boolean captain) {
            if (!clear(pos)) return;
            var m = com.dorohedoro.hole.registry.ModEntities.MILITIA.get().create(region.getLevel());
            if (m == null) return;
            m.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, region.getRandom().nextFloat() * 360F, 0F);
            m.finalizeSpawn(region, region.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
            m.setRank(captain ? com.dorohedoro.hole.entity.MilitiaMemberEntity.Rank.CAPTAIN
                    : com.dorohedoro.hole.militia.MilitiaSpawner.garrisonRank(region.getServer(), region.getRandom()));
            m.setHome(pos);
            m.setPersistenceRequired();
            region.addFreshEntityWithPassengers(m);
        }

        /** Room to stand: the painted building is already in the chunk. */
        private boolean clear(BlockPos pos) {
            return region.getBlockState(pos).getCollisionShape(region, pos).isEmpty()
                    && region.getBlockState(pos.above()).getCollisionShape(region, pos.above()).isEmpty();
        }
    }
}
