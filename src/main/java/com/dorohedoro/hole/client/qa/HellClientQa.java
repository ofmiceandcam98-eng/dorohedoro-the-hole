package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.worldgen.RealmBiomes;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Real-client tour of Hell ({@code -Pqa_mode=hell}). For each surface region it finds the nearest spot, flies there,
 * counts the horn spires' blackstone bands nearby, and photographs it from above and from the ground. Later Hell work
 * adds its landmarks to this tour. Delete runs/qaclient/saves first.
 */
final class HellClientQa {
    private HellClientQa() {}

    private record Stop(String name, ResourceKey<Biome> biome, int minBands) {}

    private static final Stop[] STOPS = {
            new Stop("horns", RealmBiomes.HELL_HORNS, 60),
            new Stop("wastes", RealmBiomes.HELL_WASTES, 0),
            new Stop("soul-flats", RealmBiomes.HELL_SOUL_FLATS, 0)};
    private static final int START = 60, STEP = 220;
    private static BlockPos at;

    static void script(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        walkTick(mc);
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamemode spectator @a");
            mc.options.hideGui = true;
        } else if (t >= START && t < START + STOPS.length * STEP && server != null) {
            int i = (t - START) / STEP, phase = (t - START) % STEP;
            Stop stop = STOPS[i];
            if (phase == 0) server.execute(() -> {
                ServerLevel hell = server.getLevel(RealmBiomes.HELL);
                if (hell == null) { log("FAIL hell_loaded: no Hell"); return; }
                var found = hell.findClosestBiome3d(b -> b.is(stop.biome()), new BlockPos(0, 80, 0), 4000, 32, 64);
                if (found == null) { log("FAIL hell_" + stop.name() + "_found: none within 4000"); at = null; return; }
                BlockPos p = found.getFirst();
                for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) hell.getChunk((p.getX() >> 4) + dx, (p.getZ() >> 4) + dz);
                int y = hell.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ());
                at = new BlockPos(p.getX(), y, p.getZ());
                log("PASS hell_" + stop.name() + "_found: " + at.toShortString());
                var player = server.getPlayerList().getPlayers().get(0);
                player.teleportTo(hell, at.getX() + 0.5, y + 30, at.getZ() + 45.5, 180F, 22F);
            });
            else if (phase == 100) shot(mc, "hell-" + stop.name() + "-above");
            else if (phase == 110 && server != null && at != null) server.execute(() -> {
                ServerLevel hell = server.getLevel(RealmBiomes.HELL);
                int bands = 0;
                for (BlockPos p : BlockPos.betweenClosed(at.offset(-48, -20, -48), at.offset(48, 70, 48))) {
                    var s = hell.getBlockState(p);
                    if (s.is(Blocks.BLACKSTONE) || s.is(Blocks.POLISHED_BLACKSTONE)) bands++;
                }
                log((bands >= stop.minBands() ? "PASS" : "FAIL") + " hell_" + stop.name() + "_horn_spires: " + bands
                        + " spire band blocks within 48 blocks (want " + stop.minBands() + " or more)");
                var player = server.getPlayerList().getPlayers().get(0);
                int gy = hell.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ() + 20);
                player.teleportTo(hell, at.getX() + 0.5, gy + 2, at.getZ() + 20.5, 180F, -18F);
            });
            else if (phase == 200) shot(mc, "hell-" + stop.name() + "-ground");
        } else if (t >= PRISON && t < PRISON + 800 && server != null) {
            prison(mc, server, t - PRISON);
        } else if (t >= STORE && t < STORE + 300 && server != null) {
            store(mc, server, t - STORE);
        } else if (t >= MANSION && t - mansionWait < MANSION + 1100 && server != null) {
            mansion(mc, server, t - MANSION);
        } else if (t - mansionWait >= CHURCH && t - mansionWait < CHURCH + 480 && server != null) {
            // From here on the clock runs late by however long the estate's census stalled the server.
            church(mc, server, t - mansionWait - CHURCH);
        } else if (t - mansionWait >= BLOOD && t - mansionWait < BLOOD + 200 && server != null) {
            blood(mc, server, t - mansionWait - BLOOD);
        } else if (t - mansionWait >= LIMBS && t - mansionWait < LIMBS + 200 && server != null) {
            limbs(mc, server, t - mansionWait - LIMBS);
        } else if (t - mansionWait >= CASTS && t - mansionWait < CASTS + CastClientQa.LENGTH && server != null) {
            CastClientQa.run(mc, server, t - mansionWait - CASTS, mx, my, mz);
        } else if (t - mansionWait == CASTS + CastClientQa.LENGTH + 10) {
            log("hell tour complete, quitting");
            mc.stop();
        }
    }

    private static final int PRISON = START + STOPS.length * STEP + 10;
    private static final int STORE = PRISON + 810;
    private static final int MANSION = STORE + 310;
    private static final int CHURCH = MANSION + 1110;
    private static final int BLOOD = CHURCH + 490;
    private static final int LIMBS = BLOOD + 210;
    private static final int CASTS = LIMBS + 210;

    /**
     * A lost leg, as a friend saw it in multiplayer: the leg drops and stays on the ground (its owner cannot snatch it
     * straight back), the model hides the leg and its leggings and boots too, and a Surgical Reattachment Kit sews it
     * back on without a healer.
     */
    private static void limbs(Minecraft mc, MinecraftServer server, int phase) {
        int leg = com.dorohedoro.hole.magic.OtherMagicMechanics.LEFT_LEG;
        if (phase == 0) server.execute(() -> {
            ServerLevel sw = server.getLevel(RealmBiomes.SORCERERS_WORLD);
            var player = server.getPlayerList().getPlayers().get(0);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getInventory().clearContent();
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_LEGGINGS));
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_BOOTS));
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE));
            player.teleportTo(sw, cx + 15.5, cy + 1, cz + 4.5, 180F, 10F);
        });
        else if (phase == 20) server.execute(() -> {
            var player = server.getPlayerList().getPlayers().get(0);
            com.dorohedoro.hole.magic.OtherMagicMechanics.removeLimb(player, leg);
            log(((com.dorohedoro.hole.magic.OtherMagicMechanics.missingLimbs(player) & leg) != 0 ? "PASS" : "FAIL")
                    + " limb_lost: missing limbs " + com.dorohedoro.hole.magic.OtherMagicMechanics.missingLimbs(player));
        });
        else if (phase == 30) mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        else if (phase == 80) {
            // Well past the item's own pickup delay, standing on top of it: the drop must still be lying there.
            int seen = mc.player == null ? 0 : com.dorohedoro.hole.client.magic.SeveredLimbClient.missing(mc.player.getId());
            log(((seen & leg) != 0 ? "PASS" : "FAIL") + " limb_lost_seen_by_client: client mask " + seen);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayers().get(0);
                var drops = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(4),
                        e -> e.getItem().getItem() instanceof com.dorohedoro.hole.item.SeveredLimbItem);
                boolean inPack = player.getInventory().items.stream().anyMatch(i -> i.getItem() instanceof com.dorohedoro.hole.item.SeveredLimbItem);
                log((!drops.isEmpty() && !inPack ? "PASS" : "FAIL") + " limb_stays_on_ground: " + drops.size() + " limb on the ground, in own inventory " + inPack);
            });
        }
        else if (phase == 90) shot(mc, "limb-lost-third-person");
        else if (phase == 100) server.execute(() -> {
            // Pick the leg up (its owner may, once the delay is over) and sew it back on with the kit.
            var player = server.getPlayerList().getPlayers().get(0);
            var drops = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(4),
                    e -> e.getItem().getItem() instanceof com.dorohedoro.hole.item.SeveredLimbItem);
            var kit = new net.minecraft.world.item.ItemStack(com.dorohedoro.hole.registry.ModItems.SURGICAL_REATTACHMENT_KIT.get());
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, kit);
            if (!drops.isEmpty()) {
                player.getInventory().add(drops.get(0).getItem().copy());
                drops.get(0).discard();
            }
            boolean sewn = com.dorohedoro.hole.magic.LimbReattachmentService.selfAttempt(player, player.getMainHandItem());
            boolean limbUsed = player.getInventory().items.stream().noneMatch(i -> i.getItem() instanceof com.dorohedoro.hole.item.SeveredLimbItem);
            log((sewn && com.dorohedoro.hole.magic.OtherMagicMechanics.missingLimbs(player) == 0 && limbUsed && player.getMainHandItem().isEmpty() ? "PASS" : "FAIL")
                    + " limb_sewn_back: sewn " + sewn + ", missing " + com.dorohedoro.hole.magic.OtherMagicMechanics.missingLimbs(player)
                    + ", limb used " + limbUsed + ", kit used " + player.getMainHandItem().isEmpty());
        });
        else if (phase == 150) shot(mc, "limb-sewn-back-third-person");
        else if (phase == 160) {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            server.execute(() -> server.getPlayerList().getPlayers().get(0).setGameMode(net.minecraft.world.level.GameType.SPECTATOR));
        }
    }
    private static BlockPos lake, poured;

    /** Blood: a lake of it in Hell; an empty bucket fills from it; the Blood Bucket pours it out; it flows like water. */
    private static void blood(Minecraft mc, MinecraftServer server, int phase) {
        if (phase == 0) server.execute(() -> {
            ServerLevel hell = server.getLevel(RealmBiomes.HELL);
            lake = null;
            for (int r = 0; r <= 400 && lake == null; r += 8) {
                for (int dx = -r; dx <= r && lake == null; dx += 4) for (int dz = -r; dz <= r && lake == null; dz += 4) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    hell.getChunk(dx >> 4, dz >> 4);
                    int y = hell.getHeight(Heightmap.Types.WORLD_SURFACE, dx, dz) - 1;
                    BlockPos at = new BlockPos(dx, y, dz);
                    if (hell.getFluidState(at).getType() == com.dorohedoro.hole.fluid.ModFluids.BLOOD.get()) lake = at;
                }
            }
            if (lake == null) { log("FAIL hell_blood_lake_found: none within 400 blocks"); return; }
            log("PASS hell_blood_lake_found: " + lake.toShortString());
            var player = server.getPlayerList().getPlayers().get(0);
            var source = hell.getBlockState(lake);
            var filled = ((net.minecraft.world.level.block.BucketPickup) source.getBlock()).pickupBlock(player, hell, lake, source);
            log((filled.is(com.dorohedoro.hole.fluid.ModFluids.BLOOD_BUCKET.get()) ? "PASS" : "FAIL") + " blood_bucket_fills: got " + filled);
            poured = lake.above(3).north(2);
            for (BlockPos q : BlockPos.betweenClosed(poured.offset(-3, -1, -3), poured.offset(3, -1, 3))) hell.setBlock(q, Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 3);
            for (BlockPos q : BlockPos.betweenClosed(poured.offset(-3, 0, -3), poured.offset(3, 2, 3))) hell.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
            boolean placed = com.dorohedoro.hole.fluid.ModFluids.BLOOD_BUCKET.get().emptyContents(player, hell, poured, null, filled);
            log((placed && hell.getFluidState(poured).isSource() ? "PASS" : "FAIL") + " blood_bucket_pours: source at " + poured.toShortString());
            player.teleportTo(hell, lake.getX() + 0.5, lake.getY() + 6, lake.getZ() + 9.5, 180F, 30F);
        });
        else if (phase == 60 && lake != null) server.execute(() -> {
            ServerLevel hell = server.getLevel(RealmBiomes.HELL);
            int flowing = 0;
            for (BlockPos q : BlockPos.betweenClosed(poured.offset(-4, -4, -4), poured.offset(4, 0, 4))) {
                var f = hell.getFluidState(q);
                if (f.getType() == com.dorohedoro.hole.fluid.ModFluids.FLOWING_BLOOD.get()) flowing++;
            }
            log((flowing >= 3 ? "PASS" : "FAIL") + " blood_flows_like_water: " + flowing + " flowing blood blocks after 3 seconds");
        });
        else if (phase == 120 && lake != null) shot(mc, "hell-blood-lake");
        else if (phase == 140 && lake != null) server.execute(() -> {
            var player = server.getPlayerList().getPlayers().get(0);
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE); // spectators have no hotbar to show the icon in
            player.getInventory().selected = 0;
            player.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(com.dorohedoro.hole.fluid.ModFluids.BLOOD_BUCKET.get()));
            player.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));
        });
        else if (phase == 145) mc.options.hideGui = false;
        else if (phase == 180) shot(mc, "hell-blood-bucket");
    }
    private static int cx, cz, cy;
    private static boolean churchFound;
    private static int mx, my, mz;
    private static boolean mansionFound;
    private static int mansionWait;
    private static volatile boolean mansionDone;

    /**
     * En's Mansion: find the estate, check what it holds, photograph it from afar and inside, walk it from the gate to
     * every room, and walk through the En Family Door to the Hole.
     */
    private static void mansion(Minecraft mc, MinecraftServer server, int phase) {
        // The census below generates a few hundred chunks and stalls the server for many seconds, while this client clock
        // runs on; the later phases (and the later stages, see script) wait for it and run from the tick after it lands.
        if (phase > 0 && !mansionDone) { mansionWait++; return; }
        phase -= mansionWait;
        if (phase == 0) server.execute(() -> {
            ServerLevel sw = server.getLevel(RealmBiomes.SORCERERS_WORLD);
            var registry = sw.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = registry.getHolderOrThrow(com.dorohedoro.hole.worldgen.hell.HellLandmarkStructure.EN_MANSION_KEY);
            var near = sw.getChunkSource().getGenerator().findNearestMapStructure(sw, net.minecraft.core.HolderSet.direct(holder),
                    new BlockPos(0, 80, 0), 100, false);
            if (near == null) { log("FAIL en_mansion_found: none found"); mansionFound = false; mansionDone = true; return; }
            BlockPos at = near.getFirst();
            var start = sw.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(at), holder.value(), sw.getChunk(at));
            if (start == null || !start.isValid()) { log("FAIL en_mansion_found: no start at " + at.toShortString()); mansionFound = false; mansionDone = true; return; }
            var box = start.getBoundingBox();
            int ring = com.dorohedoro.hole.worldgen.sorcerer.EnMansion.RING, city = com.dorohedoro.hole.worldgen.sorcerer.EnMansion.CITY;
            // mx, mz: the inner ward's corner (estate coordinates below); the city starts RING further out.
            mx = box.minX() + 2 + ring;
            mz = box.minZ() + 2 + ring;
            my = box.minY() + 22;
            int cx0 = mx - ring, cz0 = mz - ring;
            // The whole city and the ground north of it, where the distant view is taken from.
            for (int x = (cx0 >> 4) - 1; x <= ((cx0 + city) >> 4) + 1; x++)
                for (int z = (cz0 >> 4) - 5; z <= ((cz0 + city) >> 4) + 1; z++) sw.getChunk(x, z);
            com.dorohedoro.hole.worldgen.sorcerer.SettlementTidy.flush(sw);
            int windows = 0, rods = 0, gold = 0, beds = 0, lanterns = 0, cityDoors = 0, soul = 0, blue = 0, blackChests = 0, roofs = 0;
            for (BlockPos p : BlockPos.betweenClosed(cx0, my - 1, cz0, cx0 + city - 1, my + 104, cz0 + city - 1)) {
                var st = sw.getBlockState(p);
                if (st.isAir()) continue;
                boolean estate = p.getX() >= mx && p.getX() < mx + 112 && p.getZ() >= mz && p.getZ() < mz + 112;
                if (st.is(Blocks.BLACK_STAINED_GLASS_PANE)) { if (estate) windows++; }
                else if (st.is(Blocks.LIGHTNING_ROD)) rods++;
                else if (st.is(Blocks.GOLD_BLOCK)) { if (estate) gold++; }
                else if (st.getBlock() instanceof net.minecraft.world.level.block.BedBlock) { if (estate) beds++; }
                else if (st.is(Blocks.LANTERN)) lanterns++;
                else if (st.is(Blocks.SOUL_LANTERN)) soul++;
                else if (st.is(Blocks.BLUE_WOOL)) blue++;
                else if (st.is(Blocks.DEEPSLATE_TILE_SLAB)) { if (estate) roofs++; }
                else if (!estate && st.getBlock() instanceof net.minecraft.world.level.block.DoorBlock
                        && st.getValue(net.minecraft.world.level.block.DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) cityDoors++;
                else if (st.is(Blocks.CHEST) && sw.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c
                        && c.getLootTable() != null && c.getLootTable().location().getPath().equals("chests/en_mansion/black_house")) blackChests++;
            }
            BlockPos en = new BlockPos(mx + com.dorohedoro.hole.worldgen.sorcerer.EnMansion.EN_DOOR_X, my + 1,
                    mz + com.dorohedoro.hole.worldgen.sorcerer.EnMansion.EN_DOOR_Z);
            boolean enDoor = sw.getBlockState(en).is(com.dorohedoro.hole.portal.RealmDoors.SORCERERS_DOOR.get());
            boolean enDoorKnown = com.dorohedoro.hole.portal.EnFamilyDoor.is(sw, en);
            boolean church = sw.getBlockState(new BlockPos(mx + com.dorohedoro.hole.worldgen.sorcerer.EnMansion.CHURCH_X + 8, my - 5,
                    mz + com.dorohedoro.hole.worldgen.sorcerer.EnMansion.CHURCH_Z + 22)).is(com.dorohedoro.hole.portal.RealmDoors.HELL_DOOR.get());
            boolean spiral = sw.getBlockState(new BlockPos(mx + 55, my + 76, mz + 77)).is(Blocks.SHROOMLIGHT);
            boolean ok = windows >= 1200 && rods >= 30 && gold >= 18 && beds >= 30 && lanterns >= 200 && enDoor && enDoorKnown && church;
            log((ok ? "PASS" : "FAIL") + " en_mansion_built: at " + mx + ", " + my + ", " + mz + "; " + windows + " palace windows, " + rods
                    + " spire finials, " + gold + " gold cross blocks, " + beds + " beds (lower parts and heads), " + lanterns
                    + " lanterns, En Family Door " + enDoor + " (known by the timetable " + enDoorKnown + "), Devil Church with its Hell Door " + church);
            boolean cityOk = cityDoors >= 40 && soul >= 15 && blue >= 300 && blackChests >= 3 && roofs >= 300 && spiral;
            log((cityOk ? "PASS" : "FAIL") + " en_mansion_city: " + cityDoors + " doors in the city ring, " + soul + " soul lanterns, " + blue
                    + " blue wool (tents and stands), " + blackChests + " Black House chests, " + roofs + " terrace-house roof slabs, spire stair " + spiral);
            mansionFound = true;
            mansionDone = true;
        });
        if (!mansionFound) return;
        if (phase == 20) swTp(server, mx + 56, my + 58, mz - 66, 0F, 24F);
        else if (phase == 200) shot(mc, "en-mansion-distant");
        else if (phase == 210) swTp(server, mx + 55.5, my + 3, mz + 9.5, 0F, -6F);
        else if (phase == 270) shot(mc, "en-mansion-avenue");
        else if (phase == 280) swTp(server, mx + 46.5, my + 20, mz + 66.5, -40F, 22F);
        else if (phase == 340) shot(mc, "en-mansion-atrium");
        else if (phase == 350) swTp(server, mx + 55.5, my + 2, mz + 93.5, 0F, 6F);
        else if (phase == 410) shot(mc, "en-mansion-reception");
        else if (phase == 412) server.execute(() -> {
            ServerLevel sw = server.getLevel(RealmBiomes.SORCERERS_WORLD);
            var goons = sw.getEntitiesOfClass(com.dorohedoro.hole.entity.EnGoonEntity.class,
                    new net.minecraft.world.phys.AABB(mx - 4, my - 4, mz - 4, mx + 116, my + 40, mz + 116));
            int guards = 0, stewards = 0, doormen = 0;
            for (var g : goons) switch (g.role()) { case GUARD -> guards++; case STEWARD -> stewards++; default -> doormen++; }
            log((goons.size() >= 12 && stewards >= 3 && doormen >= 1 ? "PASS" : "FAIL") + " en_mansion_goons: " + goons.size()
                    + " goons in the inner ward (" + guards + " guards, " + stewards + " stewards, " + doormen + " doormen)");
        });
        else if (phase == 420) swTp(server, mx + 70.5, my + 14, mz + 77.5, -90F, 4F);
        else if (phase == 480) shot(mc, "en-mansion-film-room");
        else if (phase == 490) swTp(server, mx - 26.5, my + 5, mz + 48.5, 0F, 6F);
        else if (phase == 550) shot(mc, "en-mansion-city-street");
        else if (phase == 560) swTp(server, mx + 22.5, my + 16, mz + 138.5, -111F, 22F);
        else if (phase == 620) shot(mc, "en-mansion-blue-night");
        else if (phase == 630) swTp(server, mx + 52.5, my + 3, mz + 146.5, -15F, 12F);
        else if (phase == 690) shot(mc, "en-mansion-black-house");
        else if (phase == 700) server.execute(() -> {
            mansionWalk(server.getLevel(RealmBiomes.SORCERERS_WORLD));
            server.getPlayerList().getPlayers().get(0).teleportTo(server.getLevel(RealmBiomes.SORCERERS_WORLD), mx + 55.5, my + 91, mz + 72.5, 180F, 30F);
        });
        else if (phase == 760) shot(mc, "en-mansion-from-the-spire");
        else if (phase == 770) swTp(server, mx + 89.5, my + 2, mz + 86.5, -90F, 8F);
        else if (phase == 780) server.execute(() ->
            // Link ahead of the walk: the first link generates the far terrain, which can take a few seconds.
            com.dorohedoro.hole.door.DoorService.attune(server.getLevel(RealmBiomes.SORCERERS_WORLD),
                    new BlockPos(mx + com.dorohedoro.hole.worldgen.sorcerer.EnMansion.EN_DOOR_X, my + 1,
                            mz + com.dorohedoro.hole.worldgen.sorcerer.EnMansion.EN_DOOR_Z), null, false));
        else if (phase == 830) shot(mc, "en-mansion-en-family-door");
        else if (phase == 840) server.execute(() -> {
            // The timetable: at 10:00, between the morning and noon slots, the door stays shut.
            ServerLevel sw = server.getLevel(RealmBiomes.SORCERERS_WORLD);
            server.overworld().setDayTime(4000);
            server.getPlayerList().getPlayers().get(0).setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            walkThrough(sw, new BlockPos(mx + com.dorohedoro.hole.worldgen.sorcerer.EnMansion.EN_DOOR_X,
                    my + 1, mz + com.dorohedoro.hole.worldgen.sorcerer.EnMansion.EN_DOOR_Z), -90F, server);
        });
        else if (phase == 890) server.execute(() -> {
            var player = server.getPlayerList().getPlayers().get(0);
            ServerLevel sw = server.getLevel(RealmBiomes.SORCERERS_WORLD);
            boolean stayed = player.level().dimension().equals(RealmBiomes.SORCERERS_WORLD);
            log((stayed && !com.dorohedoro.hole.portal.EnFamilyDoor.open(sw) ? "PASS" : "FAIL") + " en_family_door_timetable: at 10:00 the player "
                    + (stayed ? "stays" : "was taken through") + "; the door says \"" + com.dorohedoro.hole.portal.EnFamilyDoor.status(sw) + "\"");
        });
        else if (phase == 900) server.execute(() -> {
            // Noon: the slot is open.
            ServerLevel sw = server.getLevel(RealmBiomes.SORCERERS_WORLD);
            server.overworld().setDayTime(6000);
            walkThrough(sw, new BlockPos(mx + com.dorohedoro.hole.worldgen.sorcerer.EnMansion.EN_DOOR_X,
                    my + 1, mz + com.dorohedoro.hole.worldgen.sorcerer.EnMansion.EN_DOOR_Z), -90F, server);
        });
        else if (phase == 950) server.execute(() -> {
            var player = server.getPlayerList().getPlayers().get(0);
            boolean inHole = player.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD);
            BlockPos far = inHole ? nearDoor((ServerLevel) player.level(), player.blockPosition(), com.dorohedoro.hole.portal.RealmDoors.SORCERERS_DOOR.get()) : null;
            log((inHole && far != null ? "PASS" : "FAIL") + " en_family_door_travels: at noon, player now in " + player.level().dimension().location()
                    + " at " + player.blockPosition().toShortString() + ", far door " + (far == null ? "none" : far.toShortString()));
        });
        else if (phase == 990) shot(mc, "en-family-door-far-side");
        else if (phase == 1010) server.execute(() -> server.getPlayerList().getPlayers().get(0).setGameMode(net.minecraft.world.level.GameType.SPECTATOR));
    }

    /**
     * Walkability of the city: the same survival-movement search as the prison's, from under the great gate, to the
     * rings, the festival ground and the Black House, every floor of the palace, the roof and the great spire's gallery.
     */
    private static void mansionWalk(ServerLevel sw) {
        int ring = com.dorohedoro.hole.worldgen.sorcerer.EnMansion.RING, city = com.dorohedoro.hole.worldgen.sorcerer.EnMansion.CITY;
        int lx = mx - ring - 4, ly = my - 8, lz = mz - ring - 4, sx = city + 8, sy = 104, sz = city + 8;
        java.util.BitSet seen = new java.util.BitSet(sx * sy * sz);
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        java.util.function.Function<BlockPos, Integer> idx = q -> {
            int a = q.getX() - lx, b = q.getY() - ly, c = q.getZ() - lz;
            return a < 0 || b < 0 || c < 0 || a >= sx || b >= sy || c >= sz ? -1 : (a * sy + b) * sz + c;
        };
        java.util.function.Consumer<BlockPos> visit = q -> {
            int i = idx.apply(q);
            if (i >= 0 && !seen.get(i)) { seen.set(i); queue.add(q); }
        };
        visit.accept(new BlockPos(mx + 56, my + 1, mz - 44));
        while (!queue.isEmpty()) {
            BlockPos c = queue.poll();
            if (climbable(sw, c) && open(sw, c.above()) && open(sw, c.above(2))) visit.accept(c.above());
            if (open(sw, c.below()) && climbable(sw, c.below())) visit.accept(c.below());
            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos n = c.relative(d);
                if (open(sw, n) && open(sw, n.above())) {
                    BlockPos f = n;
                    for (int drop = 0; drop < 5 && !stand(sw, f) && open(sw, f.below()); drop++) f = f.below();
                    if (stand(sw, f)) visit.accept(f);
                } else if (open(sw, c.above(2)) && open(sw, n.above()) && open(sw, n.above(2)) && stand(sw, n.above())
                        && sw.getBlockState(n).getCollisionShape(sw, n).max(net.minecraft.core.Direction.Axis.Y) <= 1.0) {
                    visit.accept(n.above());
                }
            }
        }
        Object[][] rooms = {
                {"ring street (west)", -27, 1, 56}, {"lane through the inner row", 14, 1, -16}, {"boulevard (south)", 56, 1, 118},
                {"Blue Night stage", 55, 1, 130}, {"a game tent", 12, 1, 127}, {"the Black House", 53, 1, 148},
                {"avenue", 55, 1, 30}, {"plaza", 45, 1, 46}, {"park", 6, 1, 14}, {"vestibule", 52, 1, 57}, {"guardroom", 40, 1, 58},
                {"bookings office", 70, 1, 55}, {"kitchens", 40, 1, 75}, {"dining hall", 70, 1, 76}, {"atrium", 48, 1, 70},
                {"reception room", 50, 1, 96}, {"strongroom", 36, 1, 98}, {"study", 72, 1, 99},
                {"officers' floor", 40, 7, 58}, {"library", 35, 13, 70}, {"film room", 71, 13, 80}, {"stores floor", 40, 19, 58},
                {"ballroom", 40, 25, 62}, {"first terrace", 31, 25, 70}, {"guest floor 1", 45, 31, 62}, {"guest floor 2", 45, 37, 62},
                {"hall over the atrium", 50, 43, 70}, {"second terrace", 38, 43, 70}, {"En's apartments", 51, 49, 75},
                {"officers' lounge", 56, 55, 76}, {"third tier's roof", 55, 61, 67}, {"meeting room", 57, 61, 78},
                {"map room", 55, 67, 80}, {"roof deck", 51, 73, 73}, {"great spire's gallery", 54, 88, 76}, {"En Family Door", 91, 1, 86}};
        StringBuilder missed = new StringBuilder();
        for (Object[] r : rooms) {
            int i = idx.apply(new BlockPos(mx + (int) r[1], my + (int) r[2], mz + (int) r[3]));
            if (i < 0 || !seen.get(i)) missed.append(missed.length() == 0 ? "" : ", ").append(r[0]);
        }
        log((missed.length() == 0 ? "PASS" : "FAIL") + " en_mansion_walkable: " + (missed.length() == 0
                ? "all " + rooms.length + " places reached on foot from the great gate (" + seen.cardinality() + " standing spots)"
                : "not reached: " + missed));
    }

    /** A Devil Church: find the nearest, check its crosses, altar and garden, photograph the front, nave and roof. */
    private static void church(Minecraft mc, MinecraftServer server, int phase) {
        if (phase == 0) server.execute(() -> {
            if (!mansionFound) { log("FAIL hell_church_found: no En's Mansion to look in"); churchFound = false; return; }
            ServerLevel hell = server.getLevel(RealmBiomes.SORCERERS_WORLD);
            cx = mx + com.dorohedoro.hole.worldgen.sorcerer.EnMansion.CHURCH_X;
            cz = mz + com.dorohedoro.hole.worldgen.sorcerer.EnMansion.CHURCH_Z;
            cy = my;
            int gold = 0, fruit = 0, glass = 0, offerings = 0;
            for (BlockPos p : BlockPos.betweenClosed(cx, cy - 2, cz - 1, cx + 30, cy + 42, cz + 30)) {
                var st = hell.getBlockState(p);
                if (st.is(Blocks.GOLD_BLOCK)) gold++;
                else if (st.is(Blocks.SHROOMLIGHT)) fruit++;
                else if (st.is(Blocks.GLASS_PANE)) glass++;
                else if (st.is(Blocks.CHEST) && hell.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c
                        && c.getLootTable() != null && c.getLootTable().location().getPath().equals("chests/hell_church")) offerings++;
            }
            churchFound = true;
            log((gold >= 9 && glass >= 30 && offerings >= 1 ? "PASS" : "FAIL") + " hell_church_built: at " + cx + ", " + cy + ", " + cz
                    + "; " + gold + " gold blocks, " + fruit + " glowing fruit, " + glass + " window panes, " + offerings + " offerings chest");
            server.getPlayerList().getPlayers().get(0).teleportTo(hell, cx - 10.5, cy + 12, cz - 1.5, -57F, 10F);
        });
        if (!churchFound) return;
        if (phase == 100) shot(mc, "hell-church-front");
        else if (phase == 110) swTp(server, cx + 21.5, cy + 2, cz + 13.5, 0F, 4F);
        else if (phase == 180) shot(mc, "hell-church-nave");
        else if (phase == 190) swTp(server, cx + 34.5, cy + 22, cz - 12.5, 40F, 22F);
        else if (phase == 260) shot(mc, "hell-church-corner");
        else if (phase == 270) server.execute(() -> {
            // The basement [CANON] and its Hell Door [AU]: a real Hell Door, walked through as a player would.
            ServerLevel sw = server.getLevel(RealmBiomes.SORCERERS_WORLD);
            BlockPos door = new BlockPos(cx + 8, cy - 5, cz + 22);
            boolean stair = sw.getBlockState(new BlockPos(cx + 4, cy - 1, cz + 13)).getBlock() instanceof net.minecraft.world.level.block.StairBlock;
            boolean hole = sw.getBlockState(new BlockPos(cx + 10, cy, cz + 16)).isAir();
            boolean vestry = sw.getBlockEntity(new BlockPos(cx + 5, cy - 5, cz + 22)) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c
                    && c.getLootTable() != null && c.getLootTable().location().getPath().equals("chests/hell_church_vestry");
            boolean hellDoor = sw.getBlockState(door).is(com.dorohedoro.hole.portal.RealmDoors.HELL_DOOR.get())
                    && sw.getBlockState(door.above()).is(com.dorohedoro.hole.portal.RealmDoors.HELL_DOOR.get());
            boolean noGate = true;
            for (BlockPos p : BlockPos.betweenClosed(cx, cy - 7, cz, cx + 30, cy + 44, cz + 30))
                if (sw.getBlockState(p).is(com.dorohedoro.hole.registry.ModBlocks.ETCHED_GATE_STONE.get())) { noGate = false; break; }
            log((stair && hole && vestry && hellDoor && noGate ? "PASS" : "FAIL") + " hell_church_basement: stair " + stair
                    + ", broken floor " + hole + ", vestry chest " + vestry + ", Hell Door " + hellDoor + ", no gate stone " + noGate);
            var player = server.getPlayerList().getPlayers().get(0);
            // As a survival player would: spectators do not use doors.
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.teleportTo(sw, cx + 8.5, cy - 5, cz + 18.5, 0F, 8F);
        });
        else if (phase == 272) server.execute(() ->
            // Link ahead of the walk, as for the En Family Door.
            com.dorohedoro.hole.door.DoorService.attune(server.getLevel(RealmBiomes.SORCERERS_WORLD), new BlockPos(cx + 8, cy - 5, cz + 22), null, false));
        else if (phase == 330) shot(mc, "hell-church-basement-door");
        else if (phase == 340) server.execute(() ->
            walkThrough(server.getLevel(RealmBiomes.SORCERERS_WORLD), new BlockPos(cx + 8, cy - 5, cz + 22), 0F, server));
        else if (phase == 392) server.execute(() -> {
            var player = server.getPlayerList().getPlayers().get(0);
            boolean inHell = player.level().dimension().equals(RealmBiomes.HELL);
            farDoor = inHell ? nearDoor((ServerLevel) player.level(), player.blockPosition(), com.dorohedoro.hole.portal.RealmDoors.HELL_DOOR.get()) : null;
            boolean linked = farDoor != null && com.dorohedoro.hole.portal.HellDoorLinks.get((ServerLevel) player.level()).leadsToSorcerers(farDoor);
            log((inHell && linked ? "PASS" : "FAIL") + " hell_church_door_travels: player now in " + player.level().dimension().location()
                    + " at " + player.blockPosition().toShortString() + ", far Hell Door " + (farDoor == null ? "none" : farDoor.toShortString())
                    + ", leads back to the Sorcerers' World " + linked);
        });
        else if (phase == 400) shot(mc, "hell-church-door-far-side");
        else if (phase == 420 && farDoor != null) server.execute(() -> walkThrough(server.getLevel(RealmBiomes.HELL), farDoor, 180F, server));
        else if (phase == 460) server.execute(() -> {
            var player = server.getPlayerList().getPlayers().get(0);
            boolean back = player.level().dimension().equals(RealmBiomes.SORCERERS_WORLD)
                    && player.blockPosition().distManhattan(new BlockPos(cx + 8, cy - 5, cz + 22)) <= 4;
            log((back ? "PASS" : "FAIL") + " hell_church_door_returns: player now in " + player.level().dimension().location()
                    + " at " + player.blockPosition().toShortString() + " (church door at " + (cx + 8) + ", " + (cy - 5) + ", " + (cz + 22) + ")");
        });
        else if (phase == 470) server.execute(() -> server.getPlayerList().getPlayers().get(0).setGameMode(net.minecraft.world.level.GameType.SPECTATOR));
    }

    private static BlockPos farDoor;

    /** Opens a realm door and steps the player into it, as walking through does: the door's own entityInside runs. */
    /**
     * Opens the door the way a hand does (a realm door links the first time; the En Family Door may refuse outside its
     * slots), stands the player two blocks in front of it on the side it opens from, facing through, and lets
     * {@link #walkTick} walk them through once the client sees the door open. The doors are seamless: nothing
     * teleports the player; they walk through the doorway. {@code yaw} is unused: the door's facing decides.
     */
    private static void walkThrough(ServerLevel level, BlockPos lower, float yaw, MinecraftServer server) {
        var player = server.getPlayerList().getPlayers().get(0);
        var state = level.getBlockState(lower);
        if (!(state.getBlock() instanceof net.minecraft.world.level.block.DoorBlock)) {
            log("FAIL walk_through_door: no door at " + lower.toShortString() + " in " + level.dimension().location());
            return;
        }
        var facing = state.getValue(net.minecraft.world.level.block.DoorBlock.FACING);
        BlockPos stand = lower.relative(facing.getOpposite(), 2);
        player.teleportTo(level, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, facing.toYRot(), 0F);
        // A pair already open (as the far end is, after crossing) is walked straight into: using it would shut it.
        if (!state.getValue(net.minecraft.world.level.block.DoorBlock.OPEN)) com.dorohedoro.hole.door.DoorService.use(level, lower, player, false);
        walkDoor = lower;
        walkWait = 200;
        walkLeft = WALK;
    }

    private static final int WALK = 20;

    private static BlockPos walkDoor;
    private static int walkWait, walkLeft;

    /** Client side: once the door the player stands at shows open, hold the forward key for a moment. */
    private static void walkTick(Minecraft mc) {
        if (walkDoor == null || mc.level == null) return;
        // Once walking, keep going for the set time even after crossing into the other world.
        if (walkLeft < WALK) {
            boolean go = walkLeft-- > 0;
            mc.options.keyUp.setDown(go);
            if (!go) walkDoor = null;
            return;
        }
        // Before walking: not while a screen is up (a dimension change shows one) or before the player stands at the door: input is ignored then.
        if (mc.screen != null || mc.player == null || mc.player.blockPosition().distSqr(walkDoor) > 16) {
            return;
        }
        var st = mc.level.getBlockState(walkDoor);
        if (st.hasProperty(net.minecraft.world.level.block.DoorBlock.OPEN) && st.getValue(net.minecraft.world.level.block.DoorBlock.OPEN)) {
            walkLeft--;
            mc.options.keyUp.setDown(true);
        } else if (walkWait-- <= 0) walkDoor = null;
    }

    /** The lower half of the nearest door of this block within a few blocks. */
    private static BlockPos nearDoor(ServerLevel level, BlockPos at, net.minecraft.world.level.block.Block block) {
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-4, -3, -4), at.offset(4, 3, 4))) {
            var st = level.getBlockState(p);
            if (st.is(block) && st.getValue(net.minecraft.world.level.block.DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
                    && (best == null || p.distSqr(at) < best.distSqr(at))) best = p.immutable();
        }
        return best;
    }
    private static void swTp(MinecraftServer server, double x, double y, double z, float yaw, float pitch) {
        server.execute(() -> server.getPlayerList().getPlayers().get(0).teleportTo(server.getLevel(RealmBiomes.SORCERERS_WORLD), x, y, z, yaw, pitch));
    }

    private static int sx, sz, sy;
    private static boolean storeFound;

    /** The Store: find the nearest, check its stock and sign, photograph the front, the shop floor and the workshop. */
    private static void store(Minecraft mc, MinecraftServer server, int phase) {
        if (phase == 0) server.execute(() -> {
            ServerLevel hell = server.getLevel(RealmBiomes.HELL);
            var registry = hell.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = registry.getHolderOrThrow(com.dorohedoro.hole.worldgen.hell.HellLandmarkStructure.STORE_KEY);
            var near = hell.getChunkSource().getGenerator().findNearestMapStructure(hell, net.minecraft.core.HolderSet.direct(holder),
                    new BlockPos(0, 80, 0), 100, false);
            if (near == null) { log("FAIL hell_store_found: none within 1600 blocks"); storeFound = false; return; }
            BlockPos at = near.getFirst();
            var start = hell.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(at), holder.value(), hell.getChunk(at));
            if (start == null || !start.isValid()) { log("FAIL hell_store_found: no start at " + at.toShortString()); storeFound = false; return; }
            var box = start.getBoundingBox();
            sx = box.minX() + 2;
            sz = box.minZ() + 2;
            sy = box.minY() + 22;
            for (int dx = -1; dx <= 3; dx++) for (int dz = -1; dz <= 3; dz++) hell.getChunk((sx >> 4) + dx, (sz >> 4) + dz);
            int meat = 0, stock = 0, signs = 0;
            for (BlockPos p : BlockPos.betweenClosed(sx, sy - 8, sz - 1, sx + 28, sy + 20, sz + 28)) {
                var st = hell.getBlockState(p);
                if (st.is(Blocks.NETHER_WART_BLOCK)) meat++;
                else if (st.getBlock() instanceof net.minecraft.world.level.block.WallSignBlock) signs++;
                else if ((st.is(Blocks.CHEST) || st.is(Blocks.BARREL))
                        && hell.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c
                        && c.getLootTable() != null && c.getLootTable().location().getPath().equals("chests/hell_store")) stock++;
            }
            storeFound = true;
            log((meat >= 4 && stock >= 3 && signs >= 3 ? "PASS" : "FAIL") + " hell_store_built: at " + sx + ", " + sy + ", " + sz
                    + "; " + meat + " meat blocks, " + stock + " stock containers, " + signs + " signs");
            server.getPlayerList().getPlayers().get(0).teleportTo(hell, sx + 14.5, sy + 4, sz - 9.5, 0F, 6F);
        });
        if (!storeFound) return;
        if (phase == 100) shot(mc, "hell-store-front");
        else if (phase == 110) tp(server, sx + 15.5, sy + 3, sz + 10.5, 0F, 6F);
        else if (phase == 180) shot(mc, "hell-store-shop-floor");
        else if (phase == 190) tp(server, sx + 15.5, sy + 17, sz + 1.5, 0F, 38F);
        else if (phase == 260) shot(mc, "hell-store-roof");
    }
    private static int px, pz, py;
    private static boolean found;

    /** Hell's Prison: find the nearest, check its parts, and photograph it inside and out. */
    private static void prison(Minecraft mc, MinecraftServer server, int phase) {
        if (phase == 0) server.execute(() -> {
            ServerLevel hell = server.getLevel(RealmBiomes.HELL);
            var registry = hell.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = registry.getHolderOrThrow(com.dorohedoro.hole.worldgen.hell.HellLandmarkStructure.PRISON_KEY);
            var near = hell.getChunkSource().getGenerator().findNearestMapStructure(hell, net.minecraft.core.HolderSet.direct(holder),
                    new BlockPos(0, 80, 0), 100, false);
            if (near == null) { log("FAIL hell_prison_found: none within 1600 blocks"); found = false; return; }
            BlockPos at = near.getFirst();
            var start = hell.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(at), holder.value(), hell.getChunk(at));
            if (start == null || !start.isValid()) { log("FAIL hell_prison_found: no start at " + at.toShortString()); found = false; return; }
            var box = start.getBoundingBox();
            px = box.minX() + 2;
            pz = box.minZ() + 2;
            py = box.minY() + 22;
            for (int dx = -1; dx <= 4; dx++) for (int dz = -1; dz <= 4; dz++) hell.getChunk((px >> 4) + dx, (pz >> 4) + dz);
            found = true;
            log("PASS hell_prison_found: corner " + px + ", " + py + ", " + pz + ", " + (int) Math.sqrt(px * (double) px + pz * (double) pz) + " blocks from 0,0");
            server.getPlayerList().getPlayers().get(0).teleportTo(hell, px + 27.5, py + 18, pz - 34.5, 0F, -6F);
        });
        if (!found) return;
        if (phase == 100) shot(mc, "hell-prison-gate");
        else if (phase == 110) server.execute(() -> {
            ServerLevel hell = server.getLevel(RealmBiomes.HELL);
            int bars = 0, vents = 0, stores = 0, skulls = 0;
            for (BlockPos p : BlockPos.betweenClosed(px, py - 3, pz, px + 54, py + 62, pz + 54)) {
                var s = hell.getBlockState(p);
                if (s.is(Blocks.IRON_BARS)) bars++;
                else if (s.is(Blocks.CAMPFIRE) && s.getValue(net.minecraft.world.level.block.CampfireBlock.SIGNAL_FIRE)) vents++;
                else if (s.is(Blocks.SKELETON_SKULL)) skulls++;
                else if ((s.is(Blocks.CHEST) || s.is(Blocks.BARREL))
                        && hell.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c
                        && c.getLootTable() != null && c.getLootTable().location().getPath().equals("chests/hell_prison")) stores++;
            }
            boolean gateOpen = hell.getBlockState(new BlockPos(px + 27, py + 15, pz + 29)).getBlock() instanceof net.minecraft.world.level.block.DoorBlock;
            log((bars >= 150 && vents >= 6 && stores >= 4 && skulls >= 2 && gateOpen ? "PASS" : "FAIL") + " hell_prison_built: "
                    + bars + " iron bars, " + vents + " smoke vents, " + stores + " store containers, " + skulls + " skulls, entrance door " + gateOpen);
            int prisoners = hell.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class,
                    new net.minecraft.world.phys.AABB(px, py - 2, pz, px + 55, py + 50, pz + 55)).size();
            log((prisoners >= 3 ? "PASS" : "FAIL") + " hell_prison_occupied: " + prisoners + " prisoners in the cells and the pen");
            walkCheck(hell);
            server.getPlayerList().getPlayers().get(0).teleportTo(hell, px + 50.5, py + 30, pz - 10.5, 40F, 12F);
        });
        else if (phase == 190) shot(mc, "hell-prison-approach");
        else if (phase == 200) tp(server, px + 27.5, py + 2.2, pz - 9.5, 0F, -12F);
        else if (phase == 250) shot(mc, "hell-prison-street");
        else if (phase == 260) tp(server, px + 27.5, py + 15, pz + 30.5, 0F, 6F);
        else if (phase == 310) shot(mc, "hell-prison-entry-hall");
        else if (phase == 320) tp(server, px + 23.5, py + 21, pz + 31.5, 0F, 4F);
        else if (phase == 370) shot(mc, "hell-prison-cells");
        else if (phase == 380) tp(server, px + 27.5, py + 22, pz + 40.5, 0F, 22F);
        else if (phase == 430) shot(mc, "hell-prison-stairs");
        else if (phase == 440) tp(server, px + 27.5, py + 15, pz + 37.5, 0F, -85F);
        else if (phase == 490) shot(mc, "hell-prison-shaft");
        else if (phase == 500) tp(server, px + 21.5, py + 39, pz + 30.5, -45F, 12F);
        else if (phase == 550) shot(mc, "hell-prison-control-room");
        else if (phase == 560) tp(server, px + 9.5, py + 2, pz + 30.5, -90F, 10F);
        else if (phase == 610) shot(mc, "hell-prison-drum-stores");
        else if (phase == 620) tp(server, px + 46.5, py + 2, pz + 30.5, 90F, 14F);
        else if (phase == 670) shot(mc, "hell-prison-holding-pen");
        else if (phase == 680) tp(server, px + 27.5, py + 15, pz + 23.5, 0F, -20F);
        else if (phase == 740) shot(mc, "hell-prison-gallows-frame");
    }

    /**
     * Walkability: a breadth-first search over standing positions, from the foot of the ramp, using survival movement
     * (walk, step or jump one block, fall up to four, climb ladders, open doors and trapdoors). Every room must be
     * reached. This is a block-level model of a survival walk, not a recorded one.
     */
    private static void walkCheck(ServerLevel hell) {
        int lx = px - 3, ly = py - 3, lz = pz - 3, sx = 61, sy = 68, sz = 61;
        java.util.BitSet seen = new java.util.BitSet(sx * sy * sz);
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        java.util.function.Function<BlockPos, Integer> idx = q -> {
            int a = q.getX() - lx, b = q.getY() - ly, c = q.getZ() - lz;
            return a < 0 || b < 0 || c < 0 || a >= sx || b >= sy || c >= sz ? -1 : (a * sy + b) * sz + c;
        };
        java.util.function.Consumer<BlockPos> visit = q -> {
            int i = idx.apply(q);
            if (i >= 0 && !seen.get(i)) { seen.set(i); queue.add(q); }
        };
        visit.accept(new BlockPos(px + 27, py + 1, pz));
        while (!queue.isEmpty()) {
            BlockPos c = queue.poll();
            if (climbable(hell, c) && open(hell, c.above()) && open(hell, c.above(2))) visit.accept(c.above());
            if (open(hell, c.below()) && climbable(hell, c.below())) visit.accept(c.below());
            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos n = c.relative(d);
                if (open(hell, n) && open(hell, n.above())) {
                    BlockPos f = n;
                    for (int drop = 0; drop < 5 && !stand(hell, f) && open(hell, f.below()); drop++) f = f.below();
                    if (stand(hell, f)) visit.accept(f);
                } else if (open(hell, c.above(2)) && open(hell, n.above()) && open(hell, n.above(2)) && stand(hell, n.above())
                        && hell.getBlockState(n).getCollisionShape(hell, n).max(net.minecraft.core.Direction.Axis.Y) <= 1.0) {
                    visit.accept(n.above());
                }
            }
        }
        int deck = 14;
        Object[][] rooms = {
                {"entry hall", 27, deck + 1, 31}, {"cell gallery 1", 27, deck + 7, 31}, {"cell gallery 2", 27, deck + 13, 31},
                {"cell gallery 3", 27, deck + 19, 31}, {"control room", 27, deck + 25, 31}, {"stores drum", 13, 1, 30},
                {"holding pen drum", 46, 1, 30}, {"boiler drum", 13, 1, 45}, {"pump drum", 48, 1, 45}};
        StringBuilder missed = new StringBuilder();
        for (Object[] r : rooms) {
            int i = idx.apply(new BlockPos(px + (int) r[1], py + (int) r[2], pz + (int) r[3]));
            if (i < 0 || !seen.get(i)) missed.append(missed.length() == 0 ? "" : ", ").append(r[0]);
        }
        log((missed.length() == 0 ? "PASS" : "FAIL") + " hell_prison_walkable: " + (missed.length() == 0
                ? "all " + rooms.length + " rooms reached on foot from the ramp's foot (" + seen.cardinality() + " standing spots)"
                : "not reached: " + missed));
    }

    private static boolean open(ServerLevel level, BlockPos p) {
        var s = level.getBlockState(p);
        if (s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock || s.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock
                || s.is(Blocks.LADDER)) return true;
        return s.getCollisionShape(level, p).isEmpty() && !s.getFluidState().is(net.minecraft.tags.FluidTags.LAVA);
    }

    private static boolean climbable(ServerLevel level, BlockPos p) {
        var s = level.getBlockState(p);
        return s.is(Blocks.LADDER) || (s.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock && level.getBlockState(p.below()).is(Blocks.LADDER));
    }

    private static boolean stand(ServerLevel level, BlockPos feet) {
        if (climbable(level, feet) || !level.getFluidState(feet).isEmpty()) return true;
        BlockPos b = feet.below();
        var s = level.getBlockState(b);
        if (s.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock) return true;
        return !open(level, b);
    }

    private static void tp(MinecraftServer server, double x, double y, double z, float yaw, float pitch) {
        server.execute(() -> server.getPlayerList().getPlayers().get(0).teleportTo(server.getLevel(RealmBiomes.HELL), x, y, z, yaw, pitch));
    }

    static String fmt(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }
}
