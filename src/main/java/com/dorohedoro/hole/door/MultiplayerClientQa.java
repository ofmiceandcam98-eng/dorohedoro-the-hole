package com.dorohedoro.hole.door;

import com.dorohedoro.hole.Dorohedoro;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Client half of {@link MultiplayerQa}. Runs only with {@code -Ddorohedoro.mpqa.client=<name>}. Obeys the server's
 * {@code [mpqa]} chat lines (walk, shot, done), and records every change of dimension and any screen that opens while
 * walking (a loading screen there would mean the crossing was not seamless). Writes {@code mpqa-client/report.json}
 * in its game directory, then quits.
 */
@EventBusSubscriber(modid = Dorohedoro.MOD_ID, value = Dist.CLIENT)
public final class MultiplayerClientQa {
    private static final String PROPERTY = "dorohedoro.mpqa.client";
    private static final JsonArray events = new JsonArray();
    private static final Set<String> screensWhileWalking = new LinkedHashSet<>();
    private static int ticks;
    private static int walkTicks;
    private static ResourceLocation lastDim;
    private static boolean done;

    private MultiplayerClientQa() {}

    private static boolean active() {
        return !System.getProperty(PROPERTY, "").isEmpty();
    }

    @SubscribeEvent
    public static void onChat(ClientChatReceivedEvent event) {
        if (!active()) {
            return;
        }
        String text = event.getMessage().getString();
        if (!text.startsWith("[mpqa] ")) {
            return;
        }
        String[] cmd = text.substring(7).trim().split(" ");
        Minecraft mc = Minecraft.getInstance();
        switch (cmd[0]) {
            case "walk" -> walkTicks = Integer.parseInt(cmd[1]);
            case "shot" -> {
                Screenshot.grab(mc.gameDirectory, "mpqa_" + cmd[1] + ".png", mc.getMainRenderTarget(), m -> {});
                note("screenshot", cmd[1]);
            }
            case "done" -> finish(mc);
            default -> note("unknown", text);
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!active() || done) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        if (mc.screen instanceof com.dorohedoro.hole.client.character.CharacterCreationScreen) {
            // A new character picks an origin first; the test plays a human, as the mod's own client tests do.
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.dorohedoro.hole.character.CharacterNetwork.Submit("human", ""));
            mc.setScreen(null);
            note("origin", "chose human");
        }
        ticks++;
        if (!(player.input instanceof DoorClientQa.ScriptedInput)) {
            player.input = new DoorClientQa.ScriptedInput();
        }
        DoorClientQa.ScriptedInput input = (DoorClientQa.ScriptedInput) player.input;
        input.walk = walkTicks > 0;
        if (walkTicks > 0) {
            walkTicks--;
            if (mc.screen != null) {
                screensWhileWalking.add(mc.screen.getClass().getName());
            }
        }
        ResourceLocation dim = player.level().dimension().location();
        if (!dim.equals(lastDim)) {
            note("dimension", dim + " at " + player.blockPosition().toShortString() + (walkTicks > 0 ? " while walking" : ""));
            lastDim = dim;
        }
        if (ticks > 20 * 300) {
            note("timeout", "no done message");
            finish(mc);
        }
    }

    private static void note(String kind, String detail) {
        JsonObject e = new JsonObject();
        e.addProperty("tick", ticks);
        e.addProperty("kind", kind);
        e.addProperty("detail", detail);
        events.add(e);
        Dorohedoro.LOGGER.info("MPQA-CLIENT {} {} {}", System.getProperty(PROPERTY), kind, detail);
    }

    private static void finish(Minecraft mc) {
        if (done) {
            return;
        }
        done = true;
        JsonObject report = new JsonObject();
        report.addProperty("name", System.getProperty(PROPERTY));
        JsonArray screens = new JsonArray();
        screensWhileWalking.forEach(screens::add);
        report.add("screens_shown_while_walking", screens);
        report.add("events", events);
        report.addProperty("renderer", com.mojang.blaze3d.platform.GlUtil.getRenderer());
        try {
            Path dir = mc.gameDirectory.toPath().resolve("mpqa-client");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("report.json"), new GsonBuilder().setPrettyPrinting().create().toJson(report));
        } catch (Exception e) {
            Dorohedoro.LOGGER.error("Could not write the multiplayer client report", e);
        }
        mc.stop();
    }
}
