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
        } else if (t == START + STOPS.length * STEP + 10) {
            log("hell tour complete, quitting");
            mc.stop();
        }
    }

    static String fmt(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }
}
