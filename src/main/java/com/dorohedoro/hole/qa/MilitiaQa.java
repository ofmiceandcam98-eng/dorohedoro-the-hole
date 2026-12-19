package com.dorohedoro.hole.qa;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.entity.MilitiaMemberEntity;
import com.dorohedoro.hole.militia.MilitiaSpawner;
import com.dorohedoro.hole.militia.MilitiaState;
import com.dorohedoro.hole.worldgen.RealmBiomes;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

/**
 * Real-server checks for the Hole Militia, run as part of {@link HoleQa}. They cover:
 * <ul>
 *   <li>the saved militia state round-trips and clamps its values;</li>
 *   <li>at every stage, patrols spawn around the Hole's spawn on a street district with a solid floor, at the expected
 *   size, with one leader per squad and only the ranks that stage allows;</li>
 *   <li>patrols never spawn in the Sorcerers' World or Hell.</li>
 * </ul>
 * Every test patrol is removed again. Set {@code DOROHEDORO_QA_MILITIA=false} to skip.
 */
final class MilitiaQa {
    private MilitiaQa() {}

    static JsonObject run(MinecraftServer server, SorcererTownQa.Check check) {
        JsonObject report = new JsonObject();
        if ("false".equalsIgnoreCase(System.getenv("DOROHEDORO_QA_MILITIA"))) {
            report.addProperty("skipped", "DOROHEDORO_QA_MILITIA=false");
            return report;
        }
        try {
            execute(server, check, report);
        } catch (Exception e) {
            Dorohedoro.LOGGER.error("Militia QA failed", e);
            check.check("militia_qa_ran", false, e.toString());
        }
        return report;
    }

    private static void execute(MinecraftServer server, SorcererTownQa.Check check, JsonObject report) throws Exception {
        HolderLookup.Provider registries = server.registryAccess();

        // Saved state.
        MilitiaState fresh = MilitiaState.get(server);
        check.check("militia_state_starts_scattered", fresh.stage() == 0 && fresh.spawning(), fresh.describe());
        MilitiaState set = newState(3, 70, 40, 20);
        set.setSupport(150);
        CompoundTag saved = set.save(new CompoundTag(), registries);
        MilitiaState loaded = load(saved, registries);
        check.check("militia_state_round_trips", loaded.stage() == 3 && loaded.support() == 100 && loaded.strength() == 40
                && loaded.extremism() == 20 && loaded.spawning(), loaded.describe());

        // Patrols at every stage, around the Hole's spawn.
        ServerLevel hole = server.overworld();
        BlockPos centre = hole.getSharedSpawnPos();
        ChunkPos c = new ChunkPos(centre);
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) hole.getChunk(c.x + dx, c.z + dz);
        RandomSource random = RandomSource.create(20261126L);
        JsonArray stages = new JsonArray();
        List<Entity> spawned = new ArrayList<>();
        boolean streets = true, floors = true, ranks = true, leaders = true, sizes = true;
        int totalPatrols = 0;
        StringBuilder bad = new StringBuilder();
        for (int stage = 0; stage <= MilitiaState.MAX_STAGE; stage++) {
            MilitiaState state = newState(stage, 50, 50, 50);
            int patrols = 0, members = 0;
            Map<String, Integer> rankCount = new HashMap<>();
            for (int attempt = 0; attempt < 12; attempt++) {
                List<MilitiaMemberEntity> patrol = MilitiaSpawner.spawnPatrol(hole, centre, random, state);
                if (patrol.isEmpty()) continue;
                patrols++;
                members += patrol.size();
                spawned.addAll(patrol);
                int[] min = {1, 2, 2, 3, 3};
                int[] max = {2, 2, 3, 4, 5};
                if (patrol.size() < min[stage] || patrol.size() > max[stage]) {
                    sizes = false;
                    bad.append(" size ").append(patrol.size()).append("@stage").append(stage);
                }
                int heads = 0;
                for (MilitiaMemberEntity m : patrol) {
                    BlockPos feet = m.blockPosition();
                    if (!MilitiaSpawner.STREETS.contains(hole.getBiome(feet).unwrapKey().orElse(null))) {
                        streets = false;
                        bad.append(" biome@").append(feet.toShortString());
                    }
                    if (!hole.getBlockState(feet.below()).isFaceSturdy(hole, feet.below(), Direction.UP)) {
                        floors = false;
                        bad.append(" floor@").append(feet.toShortString());
                    }
                    if (!MilitiaSpawner.allowed(m.rank(), stage)) {
                        ranks = false;
                        bad.append(" ").append(m.rank().id).append("@stage").append(stage);
                    }
                    if (m.squad() != patrol.get(0).squad() || !m.isPatrol()) leaders = false;
                    if (m.isLeader()) heads++;
                    rankCount.merge(m.rank().id, 1, Integer::sum);
                }
                if (heads != 1) leaders = false;
            }
            totalPatrols += patrols;
            JsonObject s = new JsonObject();
            s.addProperty("stage", stage);
            s.addProperty("patrols", patrols);
            s.addProperty("members", members);
            s.addProperty("chance_per_30s", MilitiaSpawner.chance(state));
            s.addProperty("cap_near_player", MilitiaSpawner.cap(state));
            JsonObject rc = new JsonObject();
            rankCount.forEach(rc::addProperty);
            s.add("ranks", rc);
            stages.add(s);
            check.check("militia_patrols_spawn_stage_" + stage, patrols > 0, patrols + " of 12 attempts placed a patrol");
        }
        report.add("stages", stages);
        report.addProperty("patrols", totalPatrols);
        check.check("militia_patrols_on_hole_streets", streets, streets ? "all members on a Hole surface district" : bad.toString());
        check.check("militia_patrols_on_solid_floor", floors, floors ? "ok" : bad.toString());
        check.check("militia_patrol_sizes", sizes, sizes ? "within the stage's range" : bad.toString());
        check.check("militia_patrol_ranks_match_stage", ranks, ranks ? "ok" : bad.toString());
        check.check("militia_patrol_one_leader_each", leaders, leaders ? "ok" : "a squad without exactly one leader");
        boolean despawn = true;
        for (Entity e : spawned) if (e instanceof MilitiaMemberEntity m && !m.removeWhenFarAway(200)) despawn = false;
        check.check("militia_patrols_leave_when_no_one_is_near", despawn, despawn ? "ok" : "a patrol member never despawns");
        for (Entity e : spawned) e.discard();

        // Never in the other realms.
        MilitiaState mobilised = newState(4, 100, 100, 100);
        int elsewhere = 0;
        for (var key : List.of(RealmBiomes.SORCERERS_WORLD, RealmBiomes.HELL)) {
            ServerLevel realm = server.getLevel(key);
            if (realm == null) continue;
            BlockPos at = realm.getSharedSpawnPos();
            for (int attempt = 0; attempt < 6; attempt++) {
                List<MilitiaMemberEntity> patrol = MilitiaSpawner.spawnPatrol(realm, at, random, mobilised);
                elsewhere += patrol.size();
                patrol.forEach(Entity::discard);
            }
        }
        check.check("militia_patrols_only_in_the_hole", elsewhere == 0, elsewhere + " members spawned in other realms");

        post(hole, check, report);
        standing(hole, check, report);
    }

    /** The nearest generated militia post: found by plan, then its blocks counted in the real world. */
    private static void post(ServerLevel hole, SorcererTownQa.Check check, JsonObject report) {
        if (!(hole.getChunkSource().getGenerator() instanceof com.dorohedoro.hole.worldgen.HoleChunkGenerator generator)) {
            check.check("militia_post_exists", false, "not a Hole generator");
            return;
        }
        BlockPos spawn = hole.getSharedSpawnPos();
        BlockPos yard = com.dorohedoro.hole.worldgen.city.MilitiaPost57.findNearest(generator.plan(hole), spawn.getX(), spawn.getZ(), 1500);
        check.check("militia_post_exists_within_1500", yard != null, yard == null ? "none" : yard.toShortString());
        if (yard == null) return;
        report.addProperty("nearest_post", yard.toShortString());
        report.addProperty("nearest_post_distance", (int) Math.sqrt(yard.distSqr(new BlockPos(spawn.getX(), yard.getY(), spawn.getZ()))));
        ChunkPos pc = new ChunkPos(yard);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) hole.getChunk(pc.x + dx, pc.z + dz);
        // Find the marker under the yard (terrain relief moves the whole lot up or down).
        BlockPos marker = null;
        for (int y = hole.getMinBuildHeight(); y < hole.getMaxBuildHeight() && marker == null; y++) {
            BlockPos at = new BlockPos(yard.getX(), y, yard.getZ());
            if (hole.getBlockState(at).is(com.dorohedoro.hole.registry.ModBlocks.CAMP_MARKER.get())) marker = at;
        }
        check.check("militia_post_has_garrison_marker", marker != null
                        && hole.getBlockState(marker).getValue(com.dorohedoro.hole.world.CampMarkerBlock.MILITIA),
                marker == null ? "no marker under the yard" : "militia marker at " + marker.toShortString());
        int base = marker == null ? yard.getY() - 2 : marker.getY() + 1;
        Map<String, Integer> counts = new HashMap<>();
        for (BlockPos p : BlockPos.betweenClosed(yard.getX() - 26, base, yard.getZ() - 26, yard.getX() + 26, base + 20, yard.getZ() + 26)) {
            var state = hole.getBlockState(p);
            String key = null;
            if (state.getBlock() instanceof net.minecraft.world.level.block.BedBlock) key = "bed_halves";
            else if (state.is(net.minecraft.world.level.block.Blocks.LADDER)) key = "ladders";
            else if (state.is(net.minecraft.world.level.block.Blocks.LANTERN)) key = "lanterns";
            else if (state.is(net.minecraft.world.level.block.Blocks.YELLOW_WALL_BANNER) || state.is(net.minecraft.world.level.block.Blocks.YELLOW_BANNER)) key = "yellow_banners";
            else if (state.is(net.minecraft.world.level.block.Blocks.HAY_BLOCK)) key = "dummies";
            else if (state.is(net.minecraft.world.level.block.Blocks.STONE_BRICK_STAIRS)) key = "hq_stairs";
            else if (state.is(net.minecraft.world.level.block.Blocks.LECTERN)) key = "command_lectern";
            else if ((state.is(net.minecraft.world.level.block.Blocks.CHEST) || state.is(net.minecraft.world.level.block.Blocks.BARREL))
                    && hole.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity box
                    && box.getLootTable() != null && box.getLootTable().location().getPath().equals("chests/militia_post")) key = "supply_containers";
            if (key != null) counts.merge(key, 1, Integer::sum);
        }
        JsonObject blocks = new JsonObject();
        counts.forEach(blocks::addProperty);
        report.add("nearest_post_blocks", blocks);
        boolean whole = counts.getOrDefault("bed_halves", 0) >= 14 && counts.getOrDefault("ladders", 0) >= 12
                && counts.getOrDefault("hq_stairs", 0) >= 9 && counts.getOrDefault("command_lectern", 0) == 1
                && counts.getOrDefault("lanterns", 0) >= 6 && counts.getOrDefault("yellow_banners", 0) >= 3
                && counts.getOrDefault("dummies", 0) >= 2 && counts.getOrDefault("supply_containers", 0) >= 7;
        check.check("militia_post_is_built", whole, blocks.toString());
    }

    /**
     * Standing, trade and loot, with a stand-in player: siding with one faction costs the other, trading raises militia
     * standing up to the daily cap, low standing makes the militia hostile, and a kill drops loot and costs standing.
     */
    private static void standing(ServerLevel hole, SorcererTownQa.Check check, JsonObject report) {
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(hole,
                new com.mojang.authlib.GameProfile(java.util.UUID.fromString("6d696c69-7469-6171-6100-000000000001"), "militia_qa"));
        player.setData(com.dorohedoro.hole.faction.FactionStanding.STANDING, com.dorohedoro.hole.faction.FactionStanding.NEUTRAL);
        BlockPos at = hole.getSharedSpawnPos();
        player.moveTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5);

        com.dorohedoro.hole.faction.FactionStanding.gainCrossEyes(player, 10, "qa");
        var s = com.dorohedoro.hole.faction.FactionStanding.of(player);
        check.check("joining_cross_eyes_costs_militia", s.crossEyes() == 10 && s.militia() == -10,
                "Cross-Eyes " + s.crossEyes() + ", militia " + s.militia());
        com.dorohedoro.hole.faction.FactionStanding.gainMilitia(player, 30, "qa");
        s = com.dorohedoro.hole.faction.FactionStanding.of(player);
        check.check("joining_militia_costs_cross_eyes", s.militia() == 20 && s.crossEyes() == -20,
                "militia " + s.militia() + ", Cross-Eyes " + s.crossEyes());

        // Trading: +2 a trade, five trades a day.
        MilitiaMemberEntity member = com.dorohedoro.hole.registry.ModEntities.MILITIA.get().create(hole);
        member.moveTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 2.5);
        member.setRank(MilitiaMemberEntity.Rank.CAPTAIN);
        member.setNoAi(true);
        hole.addFreshEntity(member);
        int before = s.militia();
        member.setTradingPlayer(player);
        var offers = member.getOffers();
        for (int i = 0; i < 7; i++) member.notifyTrade(offers.isEmpty() ? new net.minecraft.world.item.trading.MerchantOffer(
                new net.minecraft.world.item.trading.ItemCost(net.minecraft.world.item.Items.BREAD, 1),
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD), 99, 0, 0F) : offers.get(0));
        member.setTradingPlayer(null);
        s = com.dorohedoro.hole.faction.FactionStanding.of(player);
        check.check("militia_trade_raises_standing_capped", s.militia() == before + 10,
                "militia " + before + " -> " + s.militia() + " after 7 trades (cap 5 a day at +2)");

        check.check("militia_friendly_at_neutral_or_better", !MilitiaMemberEntity.hostileTo(player), "militia " + s.militia());
        com.dorohedoro.hole.faction.FactionStanding.changeMilitia(player, -80, "qa");
        check.check("militia_hostile_to_enemies", MilitiaMemberEntity.hostileTo(player),
                "militia " + com.dorohedoro.hole.faction.FactionStanding.of(player).militia());
        player.setData(com.dorohedoro.hole.faction.FactionStanding.STANDING, com.dorohedoro.hole.faction.FactionStanding.NEUTRAL);

        // A kill by the player: loot, and standing.
        member.hurt(hole.damageSources().playerAttack(player), 1000F);
        var drops = hole.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, member.getBoundingBox().inflate(3));
        StringBuilder dropped = new StringBuilder();
        boolean emerald = false, food = false;
        for (var item : drops) {
            dropped.append(item.getItem().getCount()).append(' ').append(item.getItem().getItem()).append(", ");
            emerald |= item.getItem().is(net.minecraft.world.item.Items.EMERALD);
            food |= item.getItem().is(net.minecraft.world.item.Items.BREAD);
        }
        check.check("militia_drop_loot_when_a_player_kills_them", food && emerald, dropped.toString());
        s = com.dorohedoro.hole.faction.FactionStanding.of(player);
        check.check("killing_militia_costs_standing", s.militia() < -10 && s.residents() == -10 && s.crossEyes() == 4,
                "militia " + s.militia() + ", residents " + s.residents() + ", Cross-Eyes " + s.crossEyes());
        drops.forEach(Entity::discard);
        suitTrades(hole, check, at);
    }

    /**
     * Every rank's suit can be bought, not only taken off the dead. Hunters, the Old Guard and reformists sell their own
     * suit: the mask or headgear to friends of the militia, the coat to the trusted, nothing of it to a neutral player.
     * The captain sells the volunteer's suit to friends and their own to the trusted.
     */
    private static void suitTrades(ServerLevel hole, SorcererTownQa.Check check, BlockPos at) {
        int neutral = 0, liked = com.dorohedoro.hole.entity.MilitiaTrades.LIKED, trusted = com.dorohedoro.hole.entity.MilitiaTrades.TRUSTED;
        for (MilitiaMemberEntity.Rank rank : MilitiaMemberEntity.Rank.values()) {
            MilitiaMemberEntity member = com.dorohedoro.hole.registry.ModEntities.MILITIA.get().create(hole);
            member.moveTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 4.5);
            member.setRank(rank);
            var mask = com.dorohedoro.hole.registry.ModWearables.MASKS.get(rank.id).get();
            var coat = com.dorohedoro.hole.registry.ModWearables.COATS.get(rank.id).get();
            StringBuilder detail = new StringBuilder();
            boolean ok = true;
            for (int standing : new int[]{neutral, liked, trusted}) {
                var offers = com.dorohedoro.hole.entity.MilitiaTrades.forPlayer(member, standing);
                net.minecraft.world.item.trading.MerchantOffer maskOffer = null, coatOffer = null;
                for (var offer : offers) {
                    if (offer.getResult().is(mask)) maskOffer = offer;
                    if (offer.getResult().is(coat)) coatOffer = offer;
                }
                // The volunteer's suit is the captain's to sell, so a volunteer sells neither piece; the captain keeps
                // both pieces of their own for the trusted.
                boolean sells = rank != MilitiaMemberEntity.Rank.VOLUNTEER;
                int maskFrom = rank == MilitiaMemberEntity.Rank.CAPTAIN ? trusted : liked;
                boolean wantMask = sells && standing >= maskFrom, wantCoat = sells && standing >= trusted;
                ok &= (maskOffer != null) == wantMask && (coatOffer != null) == wantCoat;
                detail.append("at ").append(standing).append(": mask ")
                        .append(maskOffer == null ? "-" : maskOffer.getBaseCostA().getCount() + " emeralds")
                        .append(", coat ").append(coatOffer == null ? "-" : coatOffer.getBaseCostA().getCount() + " emeralds").append("; ");
            }
            check.check("militia_" + rank.id + "_suit_for_sale", ok, detail.toString());
        }
        // The volunteer's suit comes from captains.
        MilitiaMemberEntity captain = com.dorohedoro.hole.registry.ModEntities.MILITIA.get().create(hole);
        captain.setRank(MilitiaMemberEntity.Rank.CAPTAIN);
        var offers = com.dorohedoro.hole.entity.MilitiaTrades.forPlayer(captain, liked);
        boolean volunteerMask = false, volunteerCoat = false;
        for (var offer : offers) {
            volunteerMask |= offer.getResult().is(com.dorohedoro.hole.registry.ModWearables.MASKS.get("volunteer").get());
            volunteerCoat |= offer.getResult().is(com.dorohedoro.hole.registry.ModWearables.COATS.get("volunteer").get());
        }
        check.check("militia_volunteer_suit_from_captains", volunteerMask && volunteerCoat,
                "captain to a friend: volunteer mask " + volunteerMask + ", coat " + volunteerCoat);
    }

    private static MilitiaState newState(int stage, int support, int strength, int extremism) throws Exception {
        MilitiaState s = load(new CompoundTag(), null);
        s.setStage(stage);
        s.setSupport(support);
        s.setStrength(strength);
        s.setExtremism(extremism);
        return s;
    }

    private static MilitiaState load(CompoundTag tag, HolderLookup.Provider registries) {
        return MilitiaState.loadForQa(tag, registries);
    }
}
