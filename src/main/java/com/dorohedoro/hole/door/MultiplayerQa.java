package com.dorohedoro.hole.door;

import com.dorohedoro.hole.Dorohedoro;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Two-player door test on a dedicated server. Runs only with {@code -Ddorohedoro.mpqa=1}, on a copy of the world
 * {@code tools/door-qa.sh} leaves (an attuned Nether Door near 24, 24). Two real clients join, each running
 * {@link MultiplayerClientQa}; this script moves them and tells them when to walk through chat lines starting
 * {@code [mpqa]}. It checks, on the server: the warm portal with both players near, one player opening the door for
 * both, each crossing on their own, a close from the far side, and which side keeps its portal afterwards. Results
 * go to {@code mpqa/report.json}.
 */
@EventBusSubscriber(modid = Dorohedoro.MOD_ID)
public final class MultiplayerQa {
    private static final String PROPERTY = "dorohedoro.mpqa";
    private static Script script;

    private MultiplayerQa() {}

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (System.getProperty(PROPERTY, "").isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (script == null && server.getPlayerList().getPlayerCount() >= 2) {
            script = new Script(server);
        }
        if (script != null) {
            script.tick();
        }
    }

    private static final class Script {
        private final MinecraftServer server;
        private final ServerLevel hole;
        private final ServerLevel nether;
        private final JsonObject report = new JsonObject();
        private final JsonArray checks = new JsonArray();
        private final Deque<Step> steps = new ArrayDeque<>();
        private int wait;
        private int failures;
        private boolean finished;
        private ServerPlayer p1;
        private ServerPlayer p2;
        private BlockPos doorA;
        private BlockPos doorB;

        private record Step(String name, int delay, Runnable action) {}

        Script(MinecraftServer server) {
            this.server = server;
            this.hole = server.overworld();
            this.nether = server.getLevel(Level.NETHER);
            List<ServerPlayer> players = server.getPlayerList().getPlayers();
            p1 = players.get(0);
            p2 = players.get(1);
            report.addProperty("players", p1.getGameProfile().getName() + ", " + p2.getGameProfile().getName());
            plan();
        }

        private void plan() {
            after("settle", 100, () -> {
                hole.setDayTime(6000);
                hole.getChunk(24 >> 4, 24 >> 4);
                int top = hole.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 24, 24);
                for (int y = top - 8; y <= top + 2 && doorA == null; y++) {
                    if (DoorService.end(hole, new BlockPos(24, y, 24)) != null) {
                        doorA = new BlockPos(24, y, 24);
                    }
                }
                DoorService.End a = doorA == null ? null : DoorService.end(hole, doorA);
                DoorService.End b = a == null ? null : DoorService.partner(a);
                check("the attuned Nether Door is there", a != null && b != null, String.valueOf(doorA));
                if (b == null) {
                    finish();
                    return;
                }
                doorB = b.pos();
                // A floor in front of the door, so both players stand on something whatever the city built there.
                for (int along = 1; along <= 6; along++) {
                    for (int side = -3; side <= 3; side++) {
                        BlockPos base = doorA.relative(a.facing().getOpposite(), along).relative(a.facing().getClockWise(), side);
                        hole.setBlock(base.below(), Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 3);
                        for (int up = 0; up <= 3; up++) {
                            hole.setBlock(base.above(up), Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
                stand(p1, a, 0.0, 3.5);
                stand(p2, a, 2.0, 3.5);
            });
            after("warm portal", 80, () -> {
                DoorService.End a = DoorService.end(hole, doorA);
                check("with players near, the shut door already has its portal (no blank first frame)",
                        a.anchor().phase() == DoorAnchorBlockEntity.Phase.CLOSED && a.anchor().portalId() != null
                                && hole.getEntity(a.anchor().portalId()) instanceof DoorPortal, String.valueOf(a.anchor().portalId()));
                DoorService.use(hole, doorA, p1, false);
            });
            after("open", DoorAnchorBlockEntity.SWING_TICKS + 4, () -> {
                check("player 1 opens the pair for both", phase(hole, doorA) == DoorAnchorBlockEntity.Phase.OPEN
                        && phase(nether, doorB) == DoorAnchorBlockEntity.Phase.OPEN, phase(hole, doorA) + " / " + phase(nether, doorB));
                say(p1, "shot open_seen_by_p1");
                say(p2, "shot open_seen_by_p2");
                say(p1, "walk 40");
            });
            after("p1 crossed", 60, () -> {
                check("player 1 walks through to the Nether", p1.level().dimension() == Level.NETHER, p1.level().dimension().location().toString());
                check("player 2 stays in the Hole meanwhile", p2.level().dimension() == Level.OVERWORLD, "");
                say(p2, "shot p2_watching_p1_beyond");
                DoorService.End a = DoorService.end(hole, doorA);
                stand(p2, a, 0.0, 3.5);
            });
            after("p2 walks", 20, () -> say(p2, "walk 40"));
            after("p2 crossed", 60, () -> {
                check("player 2 walks through too", p2.level().dimension() == Level.NETHER, p2.level().dimension().location().toString());
                say(p1, "shot both_in_nether_p1");
                DoorService.use(nether, doorB, p2, false);
            });
            after("closed", DoorAnchorBlockEntity.SWING_TICKS * 2 + 8, () -> {
                check("player 2 closes the pair from the Nether side", phase(hole, doorA) == DoorAnchorBlockEntity.Phase.CLOSED
                        && phase(nether, doorB) == DoorAnchorBlockEntity.Phase.CLOSED, phase(hole, doorA) + " / " + phase(nether, doorB));
            });
            after("warm after close", 30, () -> {
                DoorService.End a = DoorService.end(hole, doorA);
                DoorService.End b = DoorService.end(nether, doorB);
                boolean bWarm = b.anchor().portalId() != null && nether.getEntity(b.anchor().portalId()) instanceof DoorPortal;
                boolean aGone = a.anchor().portalId() == null;
                check("after closing, the side with players keeps its portal warm and the empty side drops it", bWarm && aGone,
                        "nether warm " + bWarm + ", hole dropped " + aGone);
                say(p1, "done");
                say(p2, "done");
                finish();
            });
        }

        /** Puts a player {@code back} blocks in front of the door, {@code side} blocks to its right, looking into it. */
        private void stand(ServerPlayer player, DoorService.End door, double side, double back) {
            Vec3 c = door.aperture();
            Vec3 f = Vec3.atLowerCornerOf(door.facing().getNormal());
            Vec3 r = Vec3.atLowerCornerOf(door.facing().getClockWise().getNormal());
            Vec3 at = c.subtract(f.scale(back)).add(r.scale(side));
            double y = door.pos().getY();
            double ex = c.x - at.x, ez = c.z - at.z;
            float yaw = (float) Math.toDegrees(Math.atan2(-ex, ez));
            player.teleportTo(door.level(), at.x, y, at.z, yaw, 0);
        }

        private DoorAnchorBlockEntity.Phase phase(ServerLevel level, BlockPos pos) {
            DoorService.End e = DoorService.end(level, pos);
            return e == null ? null : e.anchor().phase();
        }

        private void say(ServerPlayer player, String command) {
            player.sendSystemMessage(Component.literal("[mpqa] " + command));
        }

        void tick() {
            if (finished || steps.isEmpty()) {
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
                check(step.name(), false, e.toString());
                Dorohedoro.LOGGER.error("Multiplayer QA step {} failed", step.name(), e);
                finish();
            }
        }

        private void after(String name, int delay, Runnable action) {
            steps.add(new Step(name, delay, action));
        }

        private void check(String name, boolean passed, String detail) {
            JsonObject c = new JsonObject();
            c.addProperty("name", name);
            c.addProperty("passed", passed);
            c.addProperty("detail", detail);
            checks.add(c);
            if (!passed) {
                failures++;
            }
            Dorohedoro.LOGGER.info("MPQA {} {} {}", passed ? "PASS" : "FAIL", name, detail);
        }

        private void finish() {
            if (finished) {
                return;
            }
            finished = true;
            report.addProperty("failures", failures);
            report.addProperty("checks_total", checks.size());
            report.add("checks", checks);
            try {
                Path dir = server.getServerDirectory().resolve("mpqa");
                Files.createDirectories(dir);
                Files.writeString(dir.resolve("report.json"), new GsonBuilder().setPrettyPrinting().create().toJson(report));
            } catch (Exception e) {
                Dorohedoro.LOGGER.error("Could not write the multiplayer QA report", e);
            }
            // Give the clients a moment to write their own reports and leave, then stop.
            server.execute(() -> new Thread(() -> {
                try {
                    Thread.sleep(8000);
                } catch (InterruptedException ignored) {
                }
                server.halt(false);
            }, "mpqa-stop").start());
        }
    }
}
