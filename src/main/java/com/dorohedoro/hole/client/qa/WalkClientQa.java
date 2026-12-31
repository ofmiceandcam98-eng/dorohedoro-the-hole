package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.entity.CastEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/**
 * {@code -Pqa_mode=walk}: every character the mod adds walks a fenced runway in the sky, one at a time, so its legs can
 * be checked. It walks east past a side camera (three shots, six ticks apart, so the legs are caught at both ends of a
 * stride and crossing), walks back west toward a front camera (one shot), then stops (one shot 40 ticks later: the legs
 * should be back under it, not frozen mid-stride). The log gives how fast it was moving and its walk-animation speed
 * at each shot, and flags a character that never moved, whose legs never swung, or whose legs kept swinging after it
 * stopped. {@code -Pqa_walk=en,shin} films only those.
 *
 * <p>A character that flies (a bat, a flying mob or a flying animal) flies free inside the same fence, which is five
 * blocks tall. The camera follows it, level with the middle of its model and as far back as the model is big: from the
 * side (three shots two ticks apart, inside one wing beat), then from ahead of it along its line of flight (one shot).
 * Then it is put under the stone perch in the middle of the ceiling (one shot 40 ticks later: a bat should hang there
 * with its wings still). Its wings are judged instead of legs: every model part named "wing" is traced through the
 * model's own animation, four samples a tick, and the log gives each wing's sweep and beats a second in flight, how
 * closely the left wing mirrors the right, and how much it moves at rest. The check flags wings that barely beat in
 * flight, left and right wings out of step, and wings that keep beating at rest.
 */
final class WalkClientQa {
    private WalkClientQa() {}

    private static final List<String> IDS = new ArrayList<>();
    static {
        String only = System.getProperty("dorohedoro.clientqa.walk", "");
        List<String> all = new ArrayList<>(List.of("sewer_roach", "scrap_rat", "sewer_leech", "glow_moth", "sludge_crawler",
                "rust_eater_beetle", "cavern_burrower", "spore_crawler", "cross_eyes", "militia_member", "en_goon", "turkey_doll", "giant_bat"));
        for (CastEntity.Who who : CastEntity.Who.values()) all.add(who.id);
        for (String id : all) if (only.isBlank() || List.of(only.split(",")).contains(id)) IDS.add(id);
    }

    private enum Phase { NEXT, SPAWN, EAST, WEST, STOP, FLY, PERCH, DONE }

    /** The runway: x from START to END around its middle, one block wide of path either side of z. */
    private static final double START = -6.5, END = 6.5;
    /** The fence's ceiling, above the runway floor; the perch is the block of it over the runway's middle. */
    private static final int CEILING = 6;
    private static int cx, cy, cz;
    private static Phase phase = Phase.NEXT;
    private static int index = -1, phaseStart, shotAt, shotsTaken, problems;
    private static volatile int subjectId = -1;
    private static float height = 1.95F, sideSwing;
    private static boolean moved;

    /** Fliers: set on the server thread before subjectId, so the client sees it once the subject appears. */
    private static volatile boolean flier;
    /** Times a bat settled on the invisible ceiling in flight and was woken to keep flying. Written on the server thread. */
    private static volatile int wokeUp;
    /** The model's middle, in blocks above the entity's feet, and its largest extent in blocks. */
    private static double modelMiddle, modelSize;
    private static double topSpeed;
    private static int frontDir, frontSteady;
    /** Per stage ("flight", "rest") and wing path: xRot, yRot, zRot in radians, four samples a tick. */
    private static final Map<String, List<float[]>> WINGS = new LinkedHashMap<>();

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private static double mid() { return cx + 0.5; }
    private static double lane() { return cz + 0.5; }

    /** How far back the camera stands, by the character's height. */
    private static double distance() { return Math.max(1.9, height * 2.3 + 0.6); }

    /** How far back the camera stands from a flier, by the size of its model (its wingspan, usually). */
    private static double flierDistance() { return Math.max(2.2, modelSize * 1.25 + 0.4); }

    /** Feet height for a camera whose eye is level with the character's middle. */
    private static double cameraFeet() { return cy + 1 + height * 0.55 - 1.62; }

    private static boolean flies(Entity e) {
        return e instanceof Bat || e instanceof FlyingMob || e instanceof FlyingAnimal;
    }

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
            int top = cy + CEILING;
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:smooth_stone", cx - 16, cy, cz - 4, cx + 16, cy, cz + 8));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:barrier", cx - 12, cy + 1, cz - 2, cx + 12, top, cz - 2));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:barrier", cx - 12, cy + 1, cz + 2, cx + 12, top, cz + 2));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:barrier", cx - 12, cy + 1, cz - 2, cx - 12, top, cz + 2));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:barrier", cx + 12, cy + 1, cz - 2, cx + 12, top, cz + 2));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:barrier", cx - 12, top, cz - 2, cx + 12, top, cz + 2));
            command(mc, String.format(Locale.ROOT, "setblock %d %d %d minecraft:smooth_stone", cx, top, cz));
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
                flier = false;
                moved = false;
                sideSwing = 0F;
                spawn(server, IDS.get(index));
                begin(Phase.SPAWN, t);
            }
            case SPAWN -> {
                if (subject instanceof LivingEntity && k >= 30 && flier) {
                    height = subject.getBbHeight();
                    measureModel(mc, subject);
                    WINGS.clear();
                    topSpeed = 0;
                    wokeUp = 0;
                    shotAt = -1;
                    shotsTaken = 0;
                    frontDir = 0;
                    frontSteady = 0;
                    log(id + " flies: model " + fmt(modelSize) + " blocks across, its middle " + fmt(modelMiddle)
                            + " above its feet; camera " + fmt(flierDistance()) + " back");
                    begin(Phase.FLY, t);
                } else if (subject instanceof LivingEntity && k >= 30) {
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
                if (subject.getX() <= mid() + START + 2.5 || k > 500) {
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
            case FLY -> fly(mc, server, subject, id, tag, t, k);
            case PERCH -> {
                if (subject == null) { flag(id + ": vanished on the perch"); begin(Phase.NEXT, t); return; }
                // A flier that hangs upside down has its middle somewhere else than in flight.
                if (k == 15) measureModel(mc, subject);
                follow(mc, subject, 0);
                if (k >= 20 && k < 40) traceWings(mc, subject, "rest");
                if (k == 40) {
                    report(tag + "-still", subject);
                    shot(mc, tag + "-still");
                    if (subject instanceof Bat bat && !bat.isResting()) flag(id + ": did not hang from the perch");
                    if (subject instanceof com.dorohedoro.hole.devil.GiantBatEntity bat && !bat.hanging()) flag(id + ": did not hang from the perch");
                    summariseWings(id, "rest");
                }
                if (k == 50) {
                    discard(server);
                    begin(Phase.NEXT, t);
                }
            }
            case DONE -> {}
        }
    }

    /**
     * Free flight. The camera follows from the side until three shots two ticks apart are taken (once it has flown 40
     * ticks and is crossing the runway with room either side), then from ahead along its line of flight until it has
     * held that line for three ticks (one shot). Its wings are traced from tick 40 to 100.
     */
    private static void fly(Minecraft mc, MinecraftServer server, Entity subject, String id, String tag, int t, int k) {
        if (subject == null) { flag(id + ": vanished in flight"); begin(Phase.NEXT, t); return; }
        keepFlying(server, k);
        double vx = subject.getX() - subject.xo;
        topSpeed = Math.max(topSpeed, new Vec3(vx, subject.getY() - subject.yo, subject.getZ() - subject.zo).length());
        if (k >= 40 && k < 100) traceWings(mc, subject, "flight");
        boolean room = Math.abs(subject.getX() - mid()) < END - 2.0;
        if (shotsTaken < 3) {
            follow(mc, subject, 0);
            if (shotAt < 0 && k >= 40 && Math.abs(vx) > 0.04 && room) shotAt = t;
            if (shotAt >= 0 && (t - shotAt) % 2 == 0) {
                shotsTaken++;
                report(tag + "-side" + shotsTaken, subject);
                shot(mc, tag + "-side" + shotsTaken);
            }
            if (k > 400) {
                flag(id + ": no side shots (it never crossed the runway)");
                shotsTaken = 3;
            }
            return;
        }
        if (k < 100) {
            follow(mc, subject, 0);
            return;
        }
        int dir = vx > 0.04 ? 1 : vx < -0.04 ? -1 : frontDir;
        frontSteady = dir != 0 && dir == frontDir ? frontSteady + 1 : 0;
        frontDir = dir;
        follow(mc, subject, dir);
        boolean front = frontSteady >= 3 && room;
        if (front || k > 500) {
            if (front) {
                report(tag + "-front", subject);
                shot(mc, tag + "-front");
            } else {
                flag(id + ": no front shot (it never held a line along the runway)");
            }
            if (topSpeed < 0.05) flag(id + ": never flew (top speed " + fmt(topSpeed) + " blocks/tick)");
            if (wokeUp > 0) log(id + " settled on the invisible ceiling " + wokeUp + " time(s) in flight and was woken");
            summariseWings(id, "flight");
            perch(server);
            begin(Phase.PERCH, t);
        }
    }

    /**
     * Puts the spectator camera beside the flier (dir 0: on the runway's near side, looking across) or ahead of it on
     * its line of flight (dir +1 east, -1 west, looking back), its eye level with the middle of the model. Moved on the
     * client, so it keeps up tick by tick without waiting on a command.
     */
    private static void follow(Minecraft mc, Entity e, int dir) {
        if (mc.player == null) return;
        double d = flierDistance();
        double x = e.getX(), y = e.getY() + modelMiddle, z = e.getZ();
        double camX = dir == 0 ? x : x + dir * d, camZ = dir == 0 ? z + d : z;
        float yaw = dir == 0 ? 180F : dir > 0 ? 90F : -90F;
        mc.player.moveTo(camX, y - mc.player.getEyeHeight(), camZ, yaw, 0F);
        mc.player.setDeltaMovement(Vec3.ZERO);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static HierarchicalModel<?> model(Minecraft mc, Entity e) {
        if (mc.getEntityRenderDispatcher().getRenderer(e) instanceof LivingEntityRenderer lr
                && lr.getModel() instanceof HierarchicalModel hm) return hm;
        return null;
    }

    /**
     * Measures the model as its renderer would draw it at rest (scale -1 -1 1, down 1.501): where its middle sits
     * above the entity's feet and its largest extent. Falls back to the hitbox for a model that is not hierarchical.
     */
    private static void measureModel(Minecraft mc, Entity e) {
        modelMiddle = e.getBbHeight() * 0.55;
        modelSize = Math.max(e.getBbWidth(), e.getBbHeight());
        HierarchicalModel<?> hm = model(mc, e);
        if (hm == null) {
            log(e.getType().toShortString() + ": model is not hierarchical; the camera goes by its hitbox");
            return;
        }
        float[] box = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        PoseStack ps = new PoseStack();
        ps.scale(-1.0F, -1.0F, 1.0F);
        ps.translate(0.0F, -1.501F, 0.0F);
        hm.root().visit(ps, (pose, path, i, c) -> {
            for (int n = 0; n < 8; n++) {
                Vector3f v = pose.pose().transformPosition(new Vector3f(
                        ((n & 1) == 0 ? c.minX : c.maxX) / 16.0F, ((n & 2) == 0 ? c.minY : c.maxY) / 16.0F, ((n & 4) == 0 ? c.minZ : c.maxZ) / 16.0F));
                box[0] = Math.min(box[0], v.x()); box[1] = Math.min(box[1], v.y()); box[2] = Math.min(box[2], v.z());
                box[3] = Math.max(box[3], v.x()); box[4] = Math.max(box[4], v.y()); box[5] = Math.max(box[5], v.z());
            }
        });
        if (box[0] > box[3]) return;
        modelMiddle = (box[1] + box[4]) / 2.0;
        modelSize = Math.max(box[3] - box[0], Math.max(box[4] - box[1], box[5] - box[2]));
    }

    /** Every part whose path has "wing" in it, by path from the root ("left_wing", "body/left_wing"). */
    private static Map<String, ModelPart> wings(ModelPart root) {
        Set<String> paths = new LinkedHashSet<>();
        root.visit(new PoseStack(), (pose, path, i, c) -> {
            String p = path.startsWith("/") ? path.substring(1) : path;
            if (p.contains("wing")) paths.add(p);
        });
        Map<String, ModelPart> out = new LinkedHashMap<>();
        for (String p : paths) {
            ModelPart part = root;
            for (String step : p.split("/")) if (!step.isEmpty()) part = part.getChild(step);
            out.put(p, part);
        }
        return out;
    }

    /** Poses the model through its own animation at four points inside this tick and records every wing's rotation. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void traceWings(Minecraft mc, Entity e, String stage) {
        if (!(e instanceof LivingEntity le)) return;
        try {
            HierarchicalModel hm = model(mc, e);
            if (hm == null) return;
            Map<String, ModelPart> wings = wings(hm.root());
            for (int q = 0; q < 4; q++) {
                float partial = q / 4.0F;
                hm.setupAnim(le, le.walkAnimation.position(partial), le.walkAnimation.speed(partial), le.tickCount + partial, 0, 0);
                for (Map.Entry<String, ModelPart> w : wings.entrySet()) {
                    ModelPart p = w.getValue();
                    WINGS.computeIfAbsent(stage + "|" + w.getKey(), n -> new ArrayList<>()).add(new float[]{p.xRot, p.yRot, p.zRot});
                }
            }
        } catch (Exception ex) {
            log("wing trace failed: " + ex);
        }
    }

    /**
     * Per wing, in degrees: in flight, its sweep on the axis it beats on, beats a second, and how far it strays from
     * mirroring its opposite wing; at rest, the most it moves on any axis. Flags what would look wrong.
     */
    private static void summariseWings(String id, String stage) {
        List<String> keys = WINGS.keySet().stream().filter(n -> n.startsWith(stage + "|")).toList();
        if (keys.isEmpty()) {
            log("wings " + id + " " + stage + ": no model parts named \"wing\" were traced");
            return;
        }
        String[] axes = {"xRot", "yRot", "zRot"};
        for (String key : keys) {
            String wing = key.substring(stage.length() + 1);
            List<float[]> s = WINGS.get(key);
            float[] lo = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE}, hi = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
            for (float[] r : s) for (int a = 0; a < 3; a++) { lo[a] = Math.min(lo[a], r[a]); hi[a] = Math.max(hi[a], r[a]); }
            int axis = 0;
            for (int a = 1; a < 3; a++) if (hi[a] - lo[a] > hi[axis] - lo[axis]) axis = a;
            double sweep = Math.toDegrees(hi[axis] - lo[axis]);
            if (stage.equals("rest")) {
                log(String.format(Locale.ROOT, "wings %s %s at rest: moves %.1f deg at most (%s)", id, wing, sweep, axes[axis]));
                if (sweep > 3.0) flag(id + ": " + wing + " still beating at rest (" + fmt(sweep) + " deg)");
                continue;
            }
            double meanRot = (hi[axis] + lo[axis]) / 2.0;
            int beats = 0;
            for (int n = 1; n < s.size(); n++) if (s.get(n - 1)[axis] < meanRot && s.get(n)[axis] >= meanRot) beats++;
            double seconds = s.size() / 4.0 / 20.0;
            String mirror = "";
            String other = wing.contains("left") ? wing.replace("left", "right") : null;
            List<float[]> o = other == null ? null : WINGS.get(stage + "|" + other);
            if (o != null && o.size() == s.size()) {
                double stray = 0;
                // Left and right turn the same way about x and opposite ways about y and z when they mirror.
                for (int n = 0; n < s.size(); n++) stray = Math.max(stray, Math.abs(axis == 0 ? s.get(n)[axis] - o.get(n)[axis] : s.get(n)[axis] + o.get(n)[axis]));
                mirror = String.format(Locale.ROOT, "; mirrors %s within %.1f deg", other, Math.toDegrees(stray));
                if (Math.toDegrees(stray) > 10.0) flag(id + ": " + wing + " and " + other + " out of step (" + fmt(Math.toDegrees(stray)) + " deg)");
            }
            log(String.format(Locale.ROOT, "wings %s %s in flight: %s %.1f to %.1f deg (%.1f deg sweep), %.1f beats a second%s",
                    id, wing, axes[axis], Math.toDegrees(lo[axis]), Math.toDegrees(hi[axis]), sweep, beats / seconds, mirror));
            if (sweep < 15.0) flag(id + ": " + wing + " barely beats in flight (" + fmt(sweep) + " deg)");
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
        String air = flier ? ", " + fmt(e.getY() - (cy + 1)) + " above the floor" + (e instanceof Bat b && b.isResting() ? ", hanging" : "") : "";
        log(String.format(Locale.ROOT, "%s: moving %s blocks/tick, walk animation %s, height %s%s", name, fmt(speed), fmt(swing), fmt(e.getBbHeight()), air));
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
            boolean air = flies(m);
            m.moveTo(air ? mid() : mid() + START, cy + (air ? 3 : 1), lane(), -90F, 0F);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.COMMAND, null);
            m.setPersistenceRequired();
            m.setSilent(true);
            level.addFreshEntity(m);
            flier = air;
            subjectId = m.getId();
        });
    }

    /**
     * Keeps a flier flying. A bat that has settled on the invisible ceiling is woken (bats rest under any full block);
     * another flier is sent to the far end of the runway at a new height whenever it arrives.
     */
    private static void keepFlying(MinecraftServer server, int k) {
        int id = subjectId;
        server.execute(() -> {
            if (!(server.overworld().getEntity(id) instanceof Mob m)) return;
            if (m instanceof Bat bat) {
                if (bat.isResting()) {
                    bat.setResting(false);
                    wokeUp++;
                }
            } else if (m.getNavigation().isDone()) {
                double x = m.getX() > mid() ? START + 1 : END - 1;
                m.getNavigation().moveTo(mid() + x, cy + 2 + (k / 40) % 3, lane(), 1.0D);
            }
        });
    }

    /** Puts a flier just under the stone perch in the ceiling: a bat hangs from it; anything else is stopped there. */
    private static void perch(MinecraftServer server) {
        int id = subjectId;
        server.execute(() -> {
            if (!(server.overworld().getEntity(id) instanceof Mob m)) return;
            m.getNavigation().stop();
            m.setDeltaMovement(Vec3.ZERO);
            m.moveTo(mid(), cy + CEILING - 0.9, lane(), m.getYRot(), 0F);
            if (m instanceof Bat bat) bat.setResting(true);
            else if (m instanceof com.dorohedoro.hole.devil.GiantBatEntity bat) bat.home(net.minecraft.core.BlockPos.containing(mid(), cy + CEILING, lane()));
            else m.setNoAi(true);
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
