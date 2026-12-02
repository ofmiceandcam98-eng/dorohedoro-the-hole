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
        } else if (t >= CHURCH && t < CHURCH + 420 && server != null) {
            church(mc, server, t - CHURCH);
        } else if (t >= BLOOD && t < BLOOD + 200 && server != null) {
            blood(mc, server, t - BLOOD);
        } else if (t == BLOOD + 210) {
            log("hell tour complete, quitting");
            mc.stop();
        }
    }

    private static final int PRISON = START + STOPS.length * STEP + 10;
    private static final int STORE = PRISON + 810;
    private static final int CHURCH = STORE + 310;
    private static final int BLOOD = CHURCH + 430;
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

    /** A Devil Church: find the nearest, check its crosses, altar and garden, photograph the front, nave and roof. */
    private static void church(Minecraft mc, MinecraftServer server, int phase) {
        if (phase == 0) server.execute(() -> {
            ServerLevel hell = server.getLevel(RealmBiomes.SORCERERS_WORLD);
            var registry = hell.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = registry.getHolderOrThrow(com.dorohedoro.hole.worldgen.hell.HellLandmarkStructure.CHURCH_KEY);
            var near = hell.getChunkSource().getGenerator().findNearestMapStructure(hell, net.minecraft.core.HolderSet.direct(holder),
                    new BlockPos(0, 80, 0), 100, false);
            if (near == null) { log("FAIL hell_church_found: none within 1600 blocks"); churchFound = false; return; }
            BlockPos at = near.getFirst();
            var start = hell.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(at), holder.value(), hell.getChunk(at));
            if (start == null || !start.isValid()) { log("FAIL hell_church_found: no start at " + at.toShortString()); churchFound = false; return; }
            var box = start.getBoundingBox();
            cx = box.minX() + 2;
            cz = box.minZ() + 2;
            cy = box.minY() + 22;
            for (int dx = -1; dx <= 3; dx++) for (int dz = -1; dz <= 3; dz++) hell.getChunk((cx >> 4) + dx, (cz >> 4) + dz);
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
            server.getPlayerList().getPlayers().get(0).teleportTo(hell, cx + 15.5, cy + 12, cz - 26.5, 0F, -4F);
        });
        if (!churchFound) return;
        if (phase == 100) shot(mc, "hell-church-front");
        else if (phase == 110) swTp(server, cx + 21.5, cy + 2, cz + 13.5, 0F, 4F);
        else if (phase == 180) shot(mc, "hell-church-nave");
        else if (phase == 190) swTp(server, cx + 34.5, cy + 22, cz - 12.5, 40F, 22F);
        else if (phase == 260) shot(mc, "hell-church-corner");
        else if (phase == 270) server.execute(() -> {
            // The basement [CANON] and its Devil gate to Hell [AU]: built, lit with the Ritual Tool, linked to Hell.
            ServerLevel sw = server.getLevel(RealmBiomes.SORCERERS_WORLD);
            BlockPos core = new BlockPos(cx + 8, cy - 5, cz + 21);
            boolean stair = sw.getBlockState(new BlockPos(cx + 4, cy - 1, cz + 13)).getBlock() instanceof net.minecraft.world.level.block.StairBlock;
            boolean hole = sw.getBlockState(new BlockPos(cx + 10, cy, cz + 16)).isAir();
            boolean vestry = sw.getBlockEntity(new BlockPos(cx + 4, cy - 5, cz + 21)) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c
                    && c.getLootTable() != null && c.getLootTable().location().getPath().equals("chests/hell_church_vestry");
            boolean frame = com.dorohedoro.hole.portal.PortalService.findFrame(sw, core, com.dorohedoro.hole.portal.PortalKind.DEVIL) != null;
            log((stair && hole && vestry && frame ? "PASS" : "FAIL") + " hell_church_basement: stair " + stair + ", broken floor " + hole
                    + ", vestry chest " + vestry + ", gate frame " + frame);
            var player = server.getPlayerList().getPlayers().get(0);
            // As a survival player would: spectators may not build, so the land check would refuse them.
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.dorohedoro.hole.portal.PortalService.activate(sw, core, com.dorohedoro.hole.portal.PortalKind.DEVIL, player);
            boolean linked = sw.getBlockEntity(core) instanceof com.dorohedoro.hole.portal.PortalCoreBlockEntity be && be.active()
                    && be.destination() != null && be.destination().equals(RealmBiomes.HELL.location());
            log((linked ? "PASS" : "FAIL") + " hell_church_gate_links_to_hell: " + (sw.getBlockEntity(core) instanceof com.dorohedoro.hole.portal.PortalCoreBlockEntity be2
                    ? "active " + be2.active() + ", destination " + be2.destination() : "no core"));
            player.teleportTo(sw, cx + 8.5, cy - 5, cz + 16.5, 0F, 4F);
        });
        else if (phase == 330) shot(mc, "hell-church-basement-gate");
        else if (phase == 340) server.execute(() -> {
            ServerLevel sw = server.getLevel(RealmBiomes.SORCERERS_WORLD);
            var player = server.getPlayerList().getPlayers().get(0);
            com.dorohedoro.hole.portal.PortalService.enter(sw, new BlockPos(cx + 8, cy - 4, cz + 21), net.minecraft.core.Direction.Axis.X, player);
        });
        else if (phase == 380) server.execute(() -> {
            var player = server.getPlayerList().getPlayers().get(0);
            boolean inHell = player.level().dimension().equals(RealmBiomes.HELL);
            player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            log((inHell ? "PASS" : "FAIL") + " hell_church_gate_travels: player now in " + player.level().dimension().location()
                    + " at " + player.blockPosition().toShortString());
        });
        else if (phase == 400) shot(mc, "hell-church-gate-far-side");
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
