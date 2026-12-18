package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.entity.CastEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * {@code -Pqa_mode=walk}: every character the mod adds walks a fenced runway in the sky, one at a time, so its legs can
 * be checked. It walks east past a side camera (three shots, six ticks apart, so the legs are caught at both ends of a
 * stride and crossing), walks back west toward a front camera (one shot), then stops (one shot 40 ticks later: the legs
 * should be back under it, not frozen mid-stride). The log gives how fast it was moving and its walk-animation speed
 * at each shot, and flags a character that never moved, whose legs never swung, or whose legs kept swinging after it
 * stopped. {@code -Pqa_walk=en,shin} films only those.
 */
final class WalkClientQa {
    private WalkClientQa() {}

    private static final List<String> IDS = new ArrayList<>();
    static {
        String only = System.getProperty("dorohedoro.clientqa.walk", "");
        List<String> all = new ArrayList<>(List.of("sewer_roach", "scrap_rat", "sewer_leech", "glow_moth", "sludge_crawler",
                "rust_eater_beetle", "cavern_burrower", "spore_crawler", "cross_eyes", "militia_member", "en_goon", "turkey_doll"));
        for (CastEntity.Who who : CastEntity.Who.values()) all.add(who.id);
        for (String id : all) if (only.isBlank() || List.of(only.split(",")).contains(id)) IDS.add(id);
    }

    private enum Phase { NEXT, SPAWN, EAST, WEST, STOP, DONE }

    /** The runway: x from START to END around its middle, one block wide of path either side of z. */
    private static final double START = -6.5, END = 6.5;
    private static int cx, cy, cz;
    private static Phase phase = Phase.NEXT;
    private static int index = -1, phaseStart, shotAt, shotsTaken, problems;
    private static volatile int subjectId = -1;
    private static float height = 1.95F, sideSwing;
    private static boolean moved;

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private static double mid() { return cx + 0.5; }
    private static double lane() { return cz + 0.5; }

    /** How far back the camera stands, by the character's height. */
    private static double distance() { return Math.max(1.9, height * 2.3 + 0.6); }

    /** Feet height for a camera whose eye is level with the character's middle. */
    private static double cameraFeet() { return cy + 1 + height * 0.55 - 1.62; }

    static void script(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (t == 2) {
            PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        } else if (t == 40) {
            ClientQa.closeScreen(mc);
            mc.options.hideGui = true;
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "gamerule doWeatherCycle false");
            command(mc, "weather clear");
            command(mc, "time set 6000");
            command(mc, "gamemode spectator @a");
            cx = (int) Math.floor(ClientQa.home.x);
            cz = (int) Math.floor(ClientQa.home.z);
            cy = (int) Math.floor(ClientQa.home.y) + 40;
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 5", mid(), cy + 1.0, lane() + 5));
            log("walk check: " + IDS.size() + " characters: " + String.join(", ", IDS));
        } else if (t == 100) {
            // Floor, then invisible walls and a ceiling, so the walker keeps to its lane and the camera sees through.
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:smooth_stone", cx - 16, cy, cz - 4, cx + 16, cy, cz + 8));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:barrier", cx - 12, cy + 1, cz - 2, cx + 12, cy + 4, cz - 2));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:barrier", cx - 12, cy + 1, cz + 2, cx + 12, cy + 4, cz + 2));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:barrier", cx - 12, cy + 1, cz - 2, cx - 12, cy + 4, cz + 2));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:barrier", cx + 12, cy + 1, cz - 2, cx + 12, cy + 4, cz + 2));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:barrier", cx - 12, cy + 4, cz - 2, cx + 12, cy + 4, cz + 2));
        }
        if (t < 140 || server == null || phase == Phase.DONE) return;

        Entity subject = subjectId < 0 || mc.level == null ? null : mc.level.getEntity(subjectId);
        int k = t - phaseStart;
        String id = index >= 0 && index < IDS.size() ? IDS.get(index) : "";
        String tag = String.format(Locale.ROOT, "walk-%02d-%s", index + 1, id);
        switch (phase) {
            case NEXT -> {
                index++;
                if (index >= IDS.size()) {
                    log("walk check complete: " + IDS.size() + " characters, " + problems + " flagged");
                    phase = Phase.DONE;
                    mc.stop();
                    return;
                }
                subjectId = -1;
                moved = false;
                sideSwing = 0F;
                spawn(server, IDS.get(index));
                begin(Phase.SPAWN, t);
            }
            case SPAWN -> {
                if (subject instanceof LivingEntity && k >= 30) {
                    height = subject.getBbHeight();
                    command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 5", mid(), cameraFeet(), lane() + distance()));
                    drive(server, END);
                    shotAt = -1;
                    shotsTaken = 0;
                    begin(Phase.EAST, t);
                } else if (subjectId == -2 || k > 120) {
                    flag(id + ": never appeared");
                    begin(Phase.NEXT, t);
                }
            }
            case EAST -> {
                if (subject == null) { flag(id + ": vanished while walking east"); begin(Phase.NEXT, t); return; }
                if (k % 10 == 0) drive(server, END);
                if (shotAt < 0 && subject.getX() >= mid() - 1.3) shotAt = t;
                if (shotAt >= 0 && shotsTaken < 3 && (t - shotAt) % 6 == 0) {
                    shotsTaken++;
                    report(tag + "-side" + shotsTaken, subject);
                    shot(mc, tag + "-side" + shotsTaken);
                }
                if (subject.getX() >= mid() + END - 1.2 || k > 500) {
                    if (k > 500) flag(id + ": did not reach the east end (x " + fmt(subject.getX() - mid()) + ")");
                    double camX = mid() - 2.0 - distance();
                    command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f -90 5", camX, cameraFeet(), lane()));
                    drive(server, START);
                    shotAt = -1;
                    begin(Phase.WEST, t);
                }
            }
            case WEST -> {
                if (subject == null) { flag(id + ": vanished while walking west"); begin(Phase.NEXT, t); return; }
                if (k % 10 == 0) drive(server, START);
                if (shotAt < 0 && k > 10 && subject.getX() <= mid() - 2.0) {
                    shotAt = t;
                    report(tag + "-front", subject);
                    shot(mc, tag + "-front");
                }
                if (subject.getX() <= mid() + START + 1.2 || k > 500) {
                    if (k > 500) flag(id + ": did not reach the west end (x " + fmt(subject.getX() - mid()) + ")");
                    halt(server);
                    command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 5", subject.getX(), cameraFeet(), lane() + distance()));
                    begin(Phase.STOP, t);
                }
            }
            case STOP -> {
                if (k == 40 && subject instanceof LivingEntity living) {
                    report(tag + "-still", subject);
                    shot(mc, tag + "-still");
                    float swing = living.walkAnimation.speed();
                    if (!moved) flag(id + ": never moved on its own");
                    else if (sideSwing < 0.05F) flag(id + ": moved but its walk animation never ran (legs would slide)");
                    if (swing > 0.05F) flag(id + ": walk animation still running " + fmt(swing) + " after stopping (legs frozen mid-stride)");
                }
                if (k == 50) {
                    discard(server);
                    begin(Phase.NEXT, t);
                }
            }
            case DONE -> {}
        }
    }

    private static void begin(Phase next, int t) {
        phase = next;
        phaseStart = t;
    }

    private static void flag(String problem) {
        problems++;
        log("WALK FLAG " + problem);
    }

    /** Logs how fast the character is moving and how fast its legs swing, as the client sees it. */
    private static void report(String name, Entity e) {
        double speed = new Vec3(e.getX() - e.xo, 0, e.getZ() - e.zo).length();
        float swing = e instanceof LivingEntity l ? l.walkAnimation.speed() : 0F;
        if (speed > 0.02) moved = true;
        if (name.contains("-side")) sideSwing = Math.max(sideSwing, swing);
        log(String.format(Locale.ROOT, "%s: moving %s blocks/tick, walk animation %s, height %s", name, fmt(speed), fmt(swing), fmt(e.getBbHeight())));
    }

    private static void spawn(MinecraftServer server, String id) {
        server.execute(() -> {
            ServerLevel level = server.overworld();
            ResourceLocation key = ResourceLocation.fromNamespaceAndPath("dorohedoro", id);
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(key)) {
                log("no entity type " + key);
                subjectId = -2;
                return;
            }
            Entity e = BuiltInRegistries.ENTITY_TYPE.get(key).create(level);
            if (!(e instanceof Mob m)) {
                log(key + " is not a mob");
                subjectId = -2;
                return;
            }
            m.moveTo(mid() + START, cy + 1, lane(), -90F, 0F);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.COMMAND, null);
            m.setPersistenceRequired();
            m.setSilent(true);
            level.addFreshEntity(m);
            subjectId = m.getId();
        });
    }

    /** Sends the character walking to x (relative to the runway's middle) at its own walking pace. */
    private static void drive(MinecraftServer server, double x) {
        int id = subjectId;
        server.execute(() -> {
            if (server.overworld().getEntity(id) instanceof Mob m) {
                m.setTarget(null);
                m.getNavigation().moveTo(mid() + x, cy + 1, lane(), 1.0D);
            }
        });
    }

    private static void halt(MinecraftServer server) {
        int id = subjectId;
        server.execute(() -> {
            if (server.overworld().getEntity(id) instanceof Mob m) {
                m.getNavigation().stop();
                m.setNoAi(true);
                m.setDeltaMovement(Vec3.ZERO);
            }
        });
    }

    private static void discard(MinecraftServer server) {
        int id = subjectId;
        server.execute(() -> {
            Entity e = server.overworld().getEntity(id);
            if (e != null) e.discard();
        });
    }
}
