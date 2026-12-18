package com.dorohedoro.hole.door;

import com.dorohedoro.hole.Dorohedoro;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * Graphical door test in a real client. Runs only with {@code -Ddorohedoro.doorqa.client=<x,y,z of a Hole door>} in a
 * singleplayer world whose door is already attuned (the server test leaves one). Nothing is faked: the player walks
 * with a movement input, so vanilla physics, Immersive Portals' crossing detection and cross-portal collision all run.
 *
 * <p>It takes screenshots at each stage, samples frame times with the door shut and open, tracks the eye position in
 * door-local coordinates across the crossing to measure any camera jump, records any screen shown mid-crossing (a
 * loading screen would appear there), writes {@code doorqa-client/report.json}, then quits.
 */
@EventBusSubscriber(modid = Dorohedoro.MOD_ID, value = Dist.CLIENT)
public final class DoorClientQa {
    private static final String PROPERTY = "dorohedoro.doorqa.client";
    private static Driver driver;

    private DoorClientQa() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        String spec = System.getProperty(PROPERTY, "");
        if (spec.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        // A world with data-driven dimensions opens behind vanilla's one-time "experimental settings" backup prompt.
        // A player answers it once per world; the test answers "I know what I'm doing!" and says so in the log.
        if (mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen screen) {
            for (var child : screen.children()) {
                if (child instanceof net.minecraft.client.gui.components.Button button
                        && button.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                        && t.getKey().equals("selectWorld.backupJoinSkipButton")) {
                    Dorohedoro.LOGGER.info("DOORQA-CLIENT note answered the experimental-settings prompt with \"I know what I'm doing!\"");
                    button.onPress();
                    return;
                }
            }
        }
        // A new character picks an origin first. The test plays a human, as the mod's own client tests do.
        if (mc.screen instanceof com.dorohedoro.hole.client.character.CharacterCreationScreen) {
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.dorohedoro.hole.character.CharacterNetwork.Submit("human", ""));
            mc.setScreen(null);
            Dorohedoro.LOGGER.info("DOORQA-CLIENT note chose the human origin on the character screen");
            return;
        }
        if (driver == null && mc.player != null && mc.level != null && mc.getSingleplayerServer() != null) {
            String[] p = spec.split(",");
            driver = new Driver(new BlockPos(Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim()), Integer.parseInt(p[2].trim())));
        }
        if (driver != null) {
            driver.tick(mc);
        }
    }

    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Post event) {
        if (driver != null) {
            driver.frame();
        }
    }

    private static final class Driver {
        private final BlockPos doorA;
        private final JsonObject report = new JsonObject();
        private final JsonArray events = new JsonArray();
        private final JsonArray track = new JsonArray();
        private final Deque<Step> steps = new ArrayDeque<>();
        private final Set<String> screensDuringCrossing = new LinkedHashSet<>();
        private int wait;
        private int ticks;
        private boolean done;

        private boolean walking;
        private boolean slow;
        private boolean tracking;
        private String sampleLabel;
        private final List<Long> frameNanos = new ArrayList<>();
        private long lastFrame;
        private Vec3 lastLocal;
        private ResourceLocation lastDim;
        private double maxLocalStep;
        private double maxLocalStepAtCrossing = -1;
        private int crossings;

        private Vec3 apertureA;
        private Vec3 apertureB;
        private BlockPos doorB;

        private record Step(String name, int delay, Runnable action) {}

        Driver(BlockPos doorA) {
            this.doorA = doorA;
            plan();
        }

        private void plan() {
            after("settle", 100, () -> server(level -> {
                level.setDayTime(6000);
                level.setWeatherParameters(12000, 0, false, false);
                DoorService.End a = DoorService.end(level, doorA);
                DoorService.End b = a == null ? null : DoorService.partner(a);
                if (a == null || b == null) {
                    note("setup", "door or partner missing at " + doorA);
                    return;
                }
                apertureA = a.aperture();
                apertureB = b.aperture();
                doorB = b.pos();
                report.addProperty("door_a", doorA.toShortString());
                report.addProperty("door_b", doorB.toShortString());
                // A nether mob idling just past the exit, to show live entities through the doorway.
                ServerLevel nether = b.level();
                Mob piglin = (Mob) EntityType.PIGLIN.create(nether);
                if (piglin != null) {
                    piglin.moveTo(doorB.getX() + 2.5, doorB.getY(), doorB.getZ() + 5.5, 160, 0);
                    piglin.setNoAi(true);
                    piglin.setPersistenceRequired();
                    nether.addFreshEntity(piglin);
                }
                // A viewing floor in front of door A, so side views do not depend on what the city generated there.
                int dz = a.facing().getStepZ(), dx = a.facing().getStepX();
                for (int along = 1; along <= 6; along++) {
                    for (int side = -3; side <= 3; side++) {
                        BlockPos base = doorA.relative(a.facing().getOpposite(), along).relative(a.facing().getClockWise(), side);
                        level.setBlock(base.below(), net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 3);
                        for (int up = 0; up <= 3; up++) {
                            level.setBlock(base.above(up), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
                report.addProperty("door_a_facing", a.facing().getName() + " (" + dx + "," + dz + ")");
                placeLooking(level, doorA.getX() + 0.5, doorA.getZ() - 3.5);
            }));
            after("01 closed door", 40, () -> shot("01_closed"));
            after("sample closed", 1, () -> sample("door_closed"));
            after("open", 200, () -> {
                sample(null);
                server(level -> DoorService.use(level, doorA, serverPlayer(), false));
            });
            after("02a opening", 4, () -> shot("02a_opening_t4"));
            after("02b opening", 4, () -> shot("02b_opening_t8"));
            after("02c opening", 4, () -> shot("02c_opening_t12"));
            after("03 open", 20, () -> {
                shot("03_open_live_nether");
                sample("door_open_view");
            });
            after("stop sampling", 200, () -> {
                sample(null);
                server(level -> placeLooking(level, doorA.getX() + 2.7, doorA.getZ() - 2.5));
            });
            after("04 perspective right", 30, () -> {
                shot("04_perspective_right");
                server(level -> placeLooking(level, doorA.getX() - 1.7, doorA.getZ() - 2.5));
            });
            after("05 perspective left", 30, () -> {
                shot("05_perspective_left");
                server(level -> placeLooking(level, doorA.getX() + 0.6, doorA.getZ() - 2.0));
            });
            after("walk slowly", 30, () -> {
                tracking = true;
                slow = true;
                walking = true;
            });
            // The walk is driven tick by tick in tick(); the next step waits for the body to straddle the plane.
            after("wait for straddle", Integer.MAX_VALUE, () -> {});
        }

        private void afterStraddle() {
            walking = false;
            Minecraft mc = Minecraft.getInstance();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            after("06 third person halfway", 10, () -> shot("06_third_person_halfway"));
            after("07 front view halfway", 1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            after("07 shot", 10, () -> {
                shot("07_third_person_front_halfway");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                walking = true;
            });
            after("cross", 40, () -> {
                walking = false;
                shot("08_arrived_first_person");
                note("dimension_after_walk", dimension().toString());
            });
            after("look back", 2, () -> turn(180));
            after("09 look back", 20, () -> {
                shot("09_look_back_through_exit");
                walking = true;
            });
            after("walk back", 60, () -> {
                walking = false;
                slow = false;
                tracking = false;
                note("dimension_after_return", dimension().toString());
                shot("10_returned_to_hole");
                turn(180);
            });
            after("close", 20, () -> server(level -> {
                placeLooking(level, doorA.getX() + 0.5, doorA.getZ() - 3.0);
                DoorService.use(level, doorA, serverPlayer(), false);
            }));
            after("11a closing", 4, () -> shot("11a_closing_t4"));
            after("11b closing", 4, () -> shot("11b_closing_t8"));
            after("12 closed", 24, () -> shot("12_closed_again"));
            after("gate", 5, this::gatePlan);
        }

        private BlockPos gateCore;

        /**
         * The Sorcerers' World Door the server test leaves linked at (64, 24): walk up to it shut, check its portal is
         * already there (so opening shows the far side at once), open it, film it swinging, walk through and look back.
         */
        private void gatePlan() {
            server(level -> {
                level.getChunk(64 >> 4, 24 >> 4);
                int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 64, 24);
                for (int y = top - 12; y <= top + 2 && gateCore == null; y++) {
                    if (level.getBlockEntity(new BlockPos(64, y, 24)) instanceof DimensionalDoorBlockEntity d && d.doorType() == DoorType.SORCERERS_DOOR) {
                        gateCore = new BlockPos(64, y, 24);
                    }
                }
                if (gateCore == null) {
                    note("gate", "no Sorcerers' Door near 64, 24");
                    return;
                }
                DimensionalDoorBlockEntity core = (DimensionalDoorBlockEntity) level.getBlockEntity(gateCore);
                report.addProperty("gate_core", gateCore.toShortString());
                report.addProperty("gate_linked", core.linkId() != null);
                Vec3 ap = core.apertureCenter();
                net.minecraft.core.Direction back = core.facing().getOpposite();
                double x = ap.x + back.getStepX() * 4.0, z = ap.z + back.getStepZ() * 4.0, y = gateCore.getY();
                double ex = ap.x - x, ez = ap.z - z, ey = ap.y - (y + 1.62);
                float yaw = (float) Math.toDegrees(Math.atan2(-ex, ez));
                float pitch = (float) -Math.toDegrees(Math.atan2(ey, Math.sqrt(ex * ex + ez * ez)));
                serverPlayer().teleportTo(level, x, y, z, yaw, pitch);
            });
            after("gate warm check", 60, () -> server(level -> {
                if (gateCore == null || !(level.getBlockEntity(gateCore) instanceof DimensionalDoorBlockEntity core)) {
                    return;
                }
                boolean warm = core.phase() == DoorAnchorBlockEntity.Phase.CLOSED && core.portalId() != null
                        && level.getEntity(core.portalId()) instanceof DoorPortal;
                report.addProperty("gate_warm_portal_while_shut", warm);
                note("gate_warm", "phase=" + core.phase() + " portal=" + core.portalId() + " warm=" + warm);
            }));
            after("13 gate shut", 5, () -> shot("13_gate_shut"));
            after("gate open", 5, () -> server(level -> {
                if (gateCore != null) {
                    DoorService.use(level, gateCore, serverPlayer(), false);
                }
            }));
            after("14a gate opening", 2, () -> shot("14a_gate_opening_t2"));
            after("14b gate opening", 6, () -> shot("14b_gate_opening_t8"));
            after("14c gate open", 14, () -> shot("14c_gate_open"));
            after("gate walk", 5, () -> walking = true);
            after("gate arrive", 30, () -> {
                walking = false;
                report.addProperty("gate_dimension_after_walk", dimension().toString());
                note("gate_dimension_after_walk", dimension().toString());
                shot("15_gate_arrived");
            });
            after("gate look back", 2, () -> turn(180));
            after("16 gate look back", 20, () -> shot("16_gate_look_back"));
            after("finish", 5, this::finish);
        }

        void tick(Minecraft mc) {
            ticks++;
            LocalPlayer player = mc.player;
            if (player == null || done) {
                return;
            }
            if (!(player.input instanceof ScriptedInput)) {
                player.input = new ScriptedInput();
            }
            ScriptedInput input = (ScriptedInput) player.input;
            input.walk = walking;
            input.slow = slow;
            if (tracking) {
                trackEye(mc);
            }
            if (mc.screen != null && tracking) {
                screensDuringCrossing.add(mc.screen.getClass().getName());
            }
            if (walking && steps.size() == 1 && steps.peek().name().equals("wait for straddle") && apertureA != null) {
                // Stop 0.3 before the plane; the player glides about 0.15 more, leaving the front of the body through while the eye
                // (which decides the crossing) stays on this side.
                double toPlane = apertureA.z - player.getZ();
                if (player.level().dimension() == Level.OVERWORLD && toPlane < 0.3) {
                    steps.poll();
                    afterStraddle();
                    return;
                }
            }
            if (ticks > 20 * 180) {
                note("timeout", "driver ran too long");
                finish();
                return;
            }
            if (steps.isEmpty()) {
                return;
            }
            if (++wait < steps.peek().delay()) {
                return;
            }
            wait = 0;
            Step step = steps.poll();
            try {
                step.action().run();
            } catch (Exception e) {
                Dorohedoro.LOGGER.error("Client door QA step {} failed", step.name(), e);
                note("error", step.name() + ": " + e);
                finish();
            }
        }

        /** Eye position relative to the door the player is on the side of. Both doors share axes, so a seamless crossing is continuous. */
        private void trackEye(Minecraft mc) {
            // The player entity's eye: its position and level change together, unlike the render camera, which lags a frame.
            Vec3 eye = mc.player.getEyePosition();
            ResourceLocation dim = dimension();
            if (apertureA == null || apertureB == null) {
                return;
            }
            Vec3 local = eye.subtract(dim.equals(Level.NETHER.location()) ? apertureB : apertureA);
            if (lastLocal != null) {
                double step = local.distanceTo(lastLocal);
                maxLocalStep = Math.max(maxLocalStep, step);
                if (!dim.equals(lastDim)) {
                    crossings++;
                    maxLocalStepAtCrossing = Math.max(maxLocalStepAtCrossing, step);
                }
            }
            JsonObject t = new JsonObject();
            t.addProperty("tick", ticks);
            t.addProperty("dim", dim.toString());
            t.addProperty("x", round(local.x));
            t.addProperty("y", round(local.y));
            t.addProperty("z", round(local.z));
            track.add(t);
            lastLocal = local;
            lastDim = dim;
        }

        void frame() {
            long now = System.nanoTime();
            if (sampleLabel != null && lastFrame != 0) {
                frameNanos.add(now - lastFrame);
            }
            lastFrame = now;
        }

        private void sample(String label) {
            if (sampleLabel != null && !frameNanos.isEmpty()) {
                List<Long> sorted = new ArrayList<>(frameNanos);
                sorted.sort(null);
                double avgMs = sorted.stream().mapToLong(Long::longValue).average().orElse(0) / 1e6;
                int lowCount = Math.max(1, sorted.size() / 100);
                double worstMs = sorted.subList(sorted.size() - lowCount, sorted.size()).stream().mapToLong(Long::longValue).average().orElse(0) / 1e6;
                JsonObject s = new JsonObject();
                s.addProperty("frames", sorted.size());
                s.addProperty("avg_frame_ms", round(avgMs));
                s.addProperty("avg_fps", round(1000 / avgMs));
                s.addProperty("one_percent_low_fps", round(1000 / worstMs));
                report.add("frames_" + sampleLabel, s);
            }
            frameNanos.clear();
            sampleLabel = label;
        }

        private void shot(String name) {
            Minecraft mc = Minecraft.getInstance();
            Screenshot.grab(mc.gameDirectory, "doorqa_" + name + ".png", mc.getMainRenderTarget(), message -> {});
            String swing = "";
            if (mc.level != null && mc.level.getBlockEntity(doorA) instanceof DimensionalDoorBlockEntity door) {
                swing = " door=" + door.phase() + " openness=" + round(door.openness(0));
            }
            note("screenshot", name + " dim=" + dimension() + " cam=" + mc.options.getCameraType() + swing);
        }

        private void turn(float degrees) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p != null) {
                p.setYRot(p.getYRot() + degrees);
                p.yRotO = p.getYRot();
            }
        }

        private ResourceLocation dimension() {
            LocalPlayer p = Minecraft.getInstance().player;
            return p == null ? ResourceLocation.withDefaultNamespace("none") : p.level().dimension().location();
        }

        private void place(ServerLevel level, double x, double z, float yaw, float pitch) {
            ServerPlayer sp = serverPlayer();
            sp.teleportTo(level, x, doorA.getY(), z, yaw, pitch);
        }

        /** Stand at (x, z) on door A's floor, facing the centre of its doorway at eye height. */
        private void placeLooking(ServerLevel level, double x, double z) {
            Vec3 target = apertureA != null ? apertureA : Vec3.atBottomCenterOf(doorA).add(0, 1, 0);
            double ex = target.x - x, ez = target.z - z, ey = target.y - (doorA.getY() + 1.62);
            float yaw = (float) Math.toDegrees(Math.atan2(-ex, ez));
            float pitch = (float) -Math.toDegrees(Math.atan2(ey, Math.sqrt(ex * ex + ez * ez)));
            place(level, x, z, yaw, pitch);
        }

        private ServerPlayer serverPlayer() {
            Minecraft mc = Minecraft.getInstance();
            return mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
        }

        private void server(java.util.function.Consumer<ServerLevel> action) {
            Minecraft mc = Minecraft.getInstance();
            mc.getSingleplayerServer().executeBlocking(() -> action.accept(mc.getSingleplayerServer().overworld()));
        }

        private void after(String name, int delay, Runnable action) {
            steps.add(new Step(name, delay, action));
        }

        private void note(String kind, String detail) {
            JsonObject e = new JsonObject();
            e.addProperty("tick", ticks);
            e.addProperty("kind", kind);
            e.addProperty("detail", detail);
            events.add(e);
            Dorohedoro.LOGGER.info("DOORQA-CLIENT {} {}", kind, detail);
        }

        private static double round(double v) {
            return Math.round(v * 1000) / 1000.0;
        }

        private void finish() {
            if (done) {
                return;
            }
            done = true;
            walking = false;
            Minecraft mc = Minecraft.getInstance();
            report.addProperty("crossings_observed", crossings);
            report.addProperty("max_eye_step_per_tick", round(maxLocalStep));
            report.addProperty("eye_step_at_crossing", round(maxLocalStepAtCrossing));
            JsonArray screens = new JsonArray();
            screensDuringCrossing.forEach(screens::add);
            report.add("screens_shown_while_walking", screens);
            report.addProperty("renderer", com.mojang.blaze3d.platform.GlUtil.getRenderer());
            report.addProperty("gl_version", com.mojang.blaze3d.platform.GlUtil.getOpenGLVersion());
            report.addProperty("window", mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight());
            report.addProperty("render_distance", mc.options.renderDistance().get());
            report.add("events", events);
            report.add("eye_track", track);
            try {
                Path dir = mc.gameDirectory.toPath().resolve("doorqa-client");
                Files.createDirectories(dir);
                Files.writeString(dir.resolve("report.json"), new GsonBuilder().setPrettyPrinting().create().toJson(report));
            } catch (Exception e) {
                Dorohedoro.LOGGER.error("Could not write client door QA report", e);
            }
            mc.stop();
        }
    }

    /** Movement input the driver controls: forward walking, optionally at sneaking speed. */
    static final class ScriptedInput extends Input {
        boolean walk;
        boolean slow;

        @Override
        public void tick(boolean isSneaking, float sneakingSpeedMultiplier) {
            up = walk;
            down = left = right = jumping = false;
            shiftKeyDown = slow;
            forwardImpulse = walk ? 1.0F : 0.0F;
            leftImpulse = 0;
            if (isSneaking) {
                forwardImpulse *= sneakingSpeedMultiplier;
            }
        }
    }
}
