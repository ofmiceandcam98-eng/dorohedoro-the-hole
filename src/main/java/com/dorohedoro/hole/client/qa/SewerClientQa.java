package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.worldgen.HoleChunkGenerator;
import com.dorohedoro.hole.worldgen.city.CityPlan;
import com.dorohedoro.hole.worldgen.city.CityTerrain40;
import com.dorohedoro.hole.worldgen.city.Line;
import com.dorohedoro.hole.worldgen.city.SewerCaveBranches;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Real-client walk through the Phase 2.5 sewer–cave hybrid ({@code -Pqa_mode=sewers}). From the plan of the world it
 * finds the nearest street access shaft and the nearest cave-leading sewer branch to spawn, then photographs, as a
 * spectator: the shaft from the street, the street-level sewer, a sewer junction, the start of the branch off the deep
 * gallery, its lined, ruined and rock stages, the cavern mouth and the cavern floor. Afterwards the server counts the
 * vanilla ores below Y=24 around the cavern, so the hybrid is shown not to have eaten ordinary mining.
 */
final class SewerClientQa {
    private SewerClientQa() {}

    private static final int STREET_Y = CityPlan.STREET_Y;
    /** Upper sewer walkway floor; the camera's feet stand one above it. */
    private static final int SEWER_FLOOR = 49;
    /** Ticks for chunks to load after a long teleport, and after a short one. */
    private static final int FAR = 300, NEAR = 120;

    private record View(String name, double x, double y, double z, float yaw, float pitch, int settle, boolean dark) {}

    private static final List<View> VIEWS = new ArrayList<>();
    private static volatile boolean found;
    private static int shotAt = -1, index;
    private static int branchX, branchZ, branchDir, mouthZ;
    /** Survey sites below Y=24: cavern centers {x, z, distance} nearest spawn, and block middles away from any cavern. */
    private static final List<int[]> CAVERNS = new ArrayList<>(), CONTROLS = new ArrayList<>();

    static void script(Minecraft mc, int t) {
        var server = mc.getSingleplayerServer();
        // A busy machine can take the window's focus away; the pause menu must never sit over a photograph.
        if (t > 40 && mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "time set 6000");
            command(mc, "gamemode spectator @a");
            mc.options.hideGui = true;
            if (server != null) server.execute(() -> find(server.overworld()));
        } else if (t > 40 && found && shotAt == -1) {
            if (VIEWS.isEmpty()) {
                log("FAIL sewer_sites_found: nothing to photograph");
                mc.stop();
                return;
            }
            go(mc, VIEWS.get(0));
            shotAt = t + VIEWS.get(0).settle();
        } else if (shotAt > 0 && t == shotAt) {
            View v = VIEWS.get(index);
            if (server != null) {
                BlockPos feet = BlockPos.containing(v.x(), v.y(), v.z());
                server.execute(() -> log(String.format(Locale.ROOT, "view %s at %s: feet %s, below %s", v.name(), feet.toShortString(),
                        id(server.overworld().getBlockState(feet).getBlock()), id(server.overworld().getBlockState(feet.below()).getBlock()))));
            }
            shot(mc, v.name());
            index++;
            if (index < VIEWS.size()) {
                go(mc, VIEWS.get(index));
                shotAt = t + 10 + VIEWS.get(index).settle();
            } else {
                shotAt = -2;
            }
        } else if (shotAt == -2) {
            if (walk(mc, server)) {
                shotAt = 0;
                if (server != null) server.execute(() -> ores(server.overworld()));
            }
        } else if (shotAt == 0 && ores != null) {
            log("sewer check complete, quitting");
            mc.stop();
        }
    }

    /** The sewer's own animals, each walked past a low side camera on a daylit platform, then photographed at rest. */
    private static final String[] WALKERS = {"sewer_roach", "scrap_rat"};
    private static final int STEER = 60, ARRIVE = 300, REST = 350;
    private static int walker, walkT, frames, lastFrame;

    /** One tick of the walk check; true once every animal has been photographed. */
    private static boolean walk(Minecraft mc, net.minecraft.client.server.IntegratedServer server) {
        if (server == null || walker >= WALKERS.length) return true;
        String type = WALKERS[walker];
        int px = (int) Math.floor(ClientQa.home.x), py = 200, pz = (int) Math.floor(ClientQa.home.z);
        double startX = px - 9 + 0.5, endX = px + 10 + 0.5, laneZ = pz + 0.5;
        walkT++;
        if (walkT == 1) {
            command(mc, "effect clear @a minecraft:night_vision");
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", px - 12, py, pz - 3, px + 12, py + 3, pz + 4));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:smooth_stone", px - 12, py - 1, pz - 3, px + 12, py - 1, pz + 4));
            command(mc, String.format(Locale.ROOT, "summon dorohedoro:%s %.2f %d %.2f {PersistenceRequired:1b,Silent:1b}", type, startX, py, laneZ));
            // Side-on and low: the camera's eye is half a block over the platform, two blocks from the animal's lane.
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 8", px + 0.5, py - 1.15, pz + 2.5));
            frames = 0;
            lastFrame = 0;
        } else if (walkT >= STEER && walkT < ARRIVE && walkT % 10 == 0) {
            server.execute(() -> {
                for (var m : animals(server.overworld(), type, px, py, pz)) m.getNavigation().moveTo(endX, py, laneZ, 1.0);
            });
        }
        var near = animals(mc.level, type, px, py, pz);
        var e = near.isEmpty() ? null : near.get(0);
        if (walkT > STEER && walkT < ARRIVE && e != null && frames < 6 && walkT - lastFrame >= 2 && Math.abs(e.getX() - (px + 0.5)) < 1.4) {
            String name = String.format(Locale.ROOT, "sewer-13-%s-walk-%d", type, frames + 1);
            log(String.format(Locale.ROOT, "%s at x %.2f: ground speed %.3f blocks/tick, limb swing speed %.3f, phase %.2f, on ground %s",
                    name, e.getX(), Math.hypot(e.getX() - e.xo, e.getZ() - e.zo), e.walkAnimation.speed(), e.walkAnimation.position(), e.onGround()));
            shot(mc, name);
            frames++;
            lastFrame = walkT;
        }
        if (walkT > STEER + 20 && walkT < ARRIVE && e != null && Math.abs(e.getX() - (px + 0.5)) < 6) traceFeet(mc, e);
        if (walkT == ARRIVE) {
            if (e != null) summariseFeet(e, py);
            if (frames == 0) log("FAIL " + type + "_walked_past_camera: it never crossed the camera's view" + (e == null ? " (not found)" : " (at x " + String.format(Locale.ROOT, "%.1f", e.getX()) + ")"));
            server.execute(() -> {
                for (var m : animals(server.overworld(), type, px, py, pz)) m.getNavigation().stop();
            });
            if (e != null) command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 8", e.getX(), py - 1.15, pz + 2.5));
        } else if (walkT == REST) {
            if (e != null) log(String.format(Locale.ROOT, "%s at rest: ground speed %.3f, limb swing speed %.3f", type,
                    Math.hypot(e.getX() - e.xo, e.getZ() - e.zo), e.walkAnimation.speed()));
            if (e != null) particlesNear(mc, e);
            shot(mc, "sewer-14-" + type + "-standing");
        } else if (walkT == REST + 5) {
            command(mc, "kill @e[type=dorohedoro:" + type + "]");
            // The kill drops the animal's loot on the platform: the next walker's shots showed the roach's Reinforced
            // Chitin floating beside the rat's head.
            command(mc, "kill @e[type=minecraft:item]");
            walker++;
            walkT = 0;
        }
        return false;
    }

    private static final List<double[][]> FEET = new ArrayList<>();

    /**
     * Poses the animal's own model the way its renderer does (LivingEntityRenderer: entity position, 180 - body yaw,
     * scale -1 -1 1, down 1.501) at four points inside the tick, and records where the bottom face of each leg's lowest
     * cube lands in the world: x along the walk, then height. QA only.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void traceFeet(Minecraft mc, net.minecraft.world.entity.Mob e) {
        try {
            var renderer = mc.getEntityRenderDispatcher().getRenderer(e);
            if (!(renderer instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer lr)) return;
            if (!(lr.getModel() instanceof net.minecraft.client.model.HierarchicalModel hm)) return;
            var cubesField = net.neoforged.fml.util.ObfuscationReflectionHelper.findField(net.minecraft.client.model.geom.ModelPart.class, "cubes");
            List<String> legs = legNames(hm.root());
            for (int q = 0; q < 4; q++) {
                float partial = q / 4.0F;
                hm.setupAnim(e, e.walkAnimation.position(partial), e.walkAnimation.speed(partial), e.tickCount + partial, 0, 0);
                double ex = net.minecraft.util.Mth.lerp(partial, e.xo, e.getX()), ey = net.minecraft.util.Mth.lerp(partial, e.yo, e.getY());
                double ez = net.minecraft.util.Mth.lerp(partial, e.zo, e.getZ());
                float yaw = net.minecraft.util.Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
                double[][] row = new double[legs.size() + 1][];
                row[0] = new double[]{ex, ey};
                for (int i = 0; i < legs.size(); i++) {
                    var leg = hm.root().getChild(legs.get(i));
                    var ps = new com.mojang.blaze3d.vertex.PoseStack();
                    ps.translate(ex, ey, ez);
                    ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - yaw));
                    ps.scale(-1.0F, -1.0F, 1.0F);
                    ps.translate(0.0F, -1.501F, 0.0F);
                    hm.root().translateAndRotate(ps);
                    leg.translateAndRotate(ps);
                    float bx = 0, by = -1e9F, bz = 0;
                    for (Object cube : (List<?>) cubesField.get(leg)) {
                        var c = (net.minecraft.client.model.geom.ModelPart.Cube) cube;
                        if (c.maxY > by) { by = c.maxY; bx = (c.minX + c.maxX) / 2; bz = (c.minZ + c.maxZ) / 2; }
                    }
                    var v = ps.last().pose().transformPosition(new org.joml.Vector3f(bx / 16.0F, by / 16.0F, bz / 16.0F));
                    row[i + 1] = new double[]{v.x(), v.y()};
                }
                FEET.add(row);
            }
        } catch (Exception ex) {
            log("foot trace failed: " + ex);
        }
    }

    private static List<String> legNames(net.minecraft.client.model.geom.ModelPart root) {
        List<String> names = new ArrayList<>();
        for (String n : new String[]{"leg_l_0", "leg_l_1", "leg_l_2", "leg_r_0", "leg_r_1", "leg_r_2", "paw_l_0", "paw_l_1", "paw_r_0", "paw_r_1"}) {
            if (root.hasChild(n)) names.add(n);
        }
        return names;
    }

    /**
     * Per leg, in model pixels (1/16 block) against the platform top: the lowest and highest the sole got, and how far
     * it slid along the walk while planted (within 0.4 px of its lowest), per step, beside the body's travel per step.
     */
    private static void summariseFeet(net.minecraft.world.entity.Mob e, int groundY) {
        if (FEET.isEmpty()) return;
        List<String> legs = legNames(((net.minecraft.client.model.HierarchicalModel<?>) ((net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?>)
                Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e)).getModel()).root());
        String type = e.getType().toShortString();
        double travel = (FEET.get(FEET.size() - 1)[0][0] - FEET.get(0)[0][0]) * 16;
        for (int i = 0; i < legs.size(); i++) {
            double low = 1e9, high = -1e9;
            for (double[][] row : FEET) { low = Math.min(low, row[i + 1][1]); high = Math.max(high, row[i + 1][1]); }
            double slid = 0;
            int steps = 0;
            boolean down = false;
            for (int k = 1; k < FEET.size(); k++) {
                boolean a = FEET.get(k - 1)[i + 1][1] <= low + 0.4 / 16, b = FEET.get(k)[i + 1][1] <= low + 0.4 / 16;
                if (b && !down) steps++;
                down = b;
                if (a && b) slid += Math.abs(FEET.get(k)[i + 1][0] - FEET.get(k - 1)[i + 1][0]) * 16;
            }
            log(String.format(Locale.ROOT, "feet %s %s: sole %.2f to %.2f px above the platform; planted %d times, sliding %.2f px per step (body moved %.2f px per step)",
                    type, legs.get(i), (low - groundY) * 16, (high - groundY) * 16, steps, steps == 0 ? 0 : slid / steps, steps == 0 ? 0 : travel / steps));
        }
        FEET.clear();
    }

    /**
     * Names every particle within 3 blocks of the animal or the camera, with its tint, so a sprite seen in a standing
     * shot can be identified (an effect particle carries its effect's colour). QA only: any failure is logged, not thrown.
     */
    @SuppressWarnings("unchecked")
    private static void particlesNear(Minecraft mc, net.minecraft.world.entity.Entity animal) {
        try {
            var engine = net.minecraft.client.particle.ParticleEngine.class;
            var queues = net.neoforged.fml.util.ObfuscationReflectionHelper.findField(engine, "particles");
            Class<?> particle = net.minecraft.client.particle.Particle.class;
            var fx = net.neoforged.fml.util.ObfuscationReflectionHelper.findField(particle, "x");
            var fy = net.neoforged.fml.util.ObfuscationReflectionHelper.findField(particle, "y");
            var fz = net.neoforged.fml.util.ObfuscationReflectionHelper.findField(particle, "z");
            var fr = net.neoforged.fml.util.ObfuscationReflectionHelper.findField(particle, "rCol");
            var fg = net.neoforged.fml.util.ObfuscationReflectionHelper.findField(particle, "gCol");
            var fb = net.neoforged.fml.util.ObfuscationReflectionHelper.findField(particle, "bCol");
            var camera = mc.gameRenderer.getMainCamera().getPosition();
            int seen = 0;
            for (var queue : ((Map<?, ? extends java.util.Collection<?>>) queues.get(mc.particleEngine)).values()) {
                for (Object p : queue) {
                    double x = fx.getDouble(p), y = fy.getDouble(p), z = fz.getDouble(p);
                    double toAnimal = animal.position().add(0, animal.getBbHeight() / 2, 0).distanceTo(new net.minecraft.world.phys.Vec3(x, y, z));
                    double toCamera = camera.distanceTo(new net.minecraft.world.phys.Vec3(x, y, z));
                    if (toAnimal > 3 && toCamera > 3) continue;
                    seen++;
                    log(String.format(Locale.ROOT, "particle %s at %.2f %.2f %.2f (%.2f from the %s, %.2f from the camera), tint %.2f %.2f %.2f",
                            p.getClass().getSimpleName(), x, y, z, toAnimal, animal.getType().toShortString(), toCamera,
                            fr.getFloat(p), fg.getFloat(p), fb.getFloat(p)));
                }
            }
            var effects = mc.player == null ? "no player" : mc.player.getActiveEffects().toString();
            log(String.format(Locale.ROOT, "%d particle(s) near the %s; camera player effects: %s", seen, animal.getType().toShortString(), effects));
        } catch (Exception ex) {
            log("particle census failed: " + ex);
        }
    }

    private static List<net.minecraft.world.entity.Mob> animals(net.minecraft.world.level.Level level, String type, int px, int py, int pz) {
        if (level == null) return List.of();
        var box = new net.minecraft.world.phys.AABB(px - 14, py - 2, pz - 5, px + 14, py + 4, pz + 6);
        return level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box,
                m -> BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath().equals(type));
    }

    private static void go(Minecraft mc, View v) {
        command(mc, v.dark() ? "effect clear @a minecraft:night_vision" : "effect give @a minecraft:night_vision infinite 0 true");
        command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.1f %.1f", v.x(), v.y(), v.z(), v.yaw(), v.pitch()));
    }

    private static int relief(CityPlan plan, int x, int z) {
        return plan.settings.terrainRelief() ? CityTerrain40.offset(plan, x, z) : 0;
    }

    private static void find(ServerLevel level) {
        if (!(level.getChunkSource().getGenerator() instanceof HoleChunkGenerator generator)) {
            log("FAIL hole_generator: not a Hole world");
            found = true;
            return;
        }
        CityPlan plan = generator.plan(level);
        int hx = (int) Math.floor(ClientQa.home.x), hz = (int) Math.floor(ClientQa.home.z);
        int frequency = plan.settings.sewerCaveFrequency();
        log("settings: sewer_cave_frequency " + frequency + ", sewer_cavern_version " + plan.settings.sewerCavernVersion()
                + ", world_detail_version " + plan.settings.worldDetailVersion() + ", relief " + plan.settings.terrainRelief());
        int i0 = plan.xIndex(hx), j0 = plan.zIndex(hz);
        Line shaftX = null, shaftZ = null, caveX = null, caveZ = null;
        double shaftD = Double.MAX_VALUE, caveD = Double.MAX_VALUE;
        int caves = 0, crossings = 0;
        List<int[]> caverns = new ArrayList<>();
        for (int i = i0 - 8; i <= i0 + 8; i++) {
            for (int j = j0 - 8; j <= j0 + 8; j++) {
                Line xl = plan.xLine(i), zl = plan.zLine(j);
                if (xl.kind() == Line.Kind.CANAL || zl.kind() == Line.Kind.CANAL) continue;
                crossings++;
                double d = Math.hypot(xl.center() - hx, zl.center() - hz);
                if (plan.hasShaft(i, j) && d < shaftD) {
                    shaftD = d;
                    shaftX = xl;
                    shaftZ = zl;
                }
                if (SewerCaveBranches.branchKind(plan.seed, i, j, frequency) == 0) {
                    caves++;
                    int way = SewerCaveBranches.branchDirection(plan.seed, xl.index(), zl.index());
                    caverns.add(new int[]{xl.center() + 12, zl.center() + way * 59, (int) d});
                    if (d < caveD) {
                        caveD = d;
                        caveX = xl;
                        caveZ = zl;
                    }
                }
            }
        }
        log(String.format(Locale.ROOT, "cave-leading branches at %d of %d non-canal crossings near spawn (%.1f%%)", caves, crossings, 100.0 * caves / Math.max(1, crossings)));
        // For the cave survey: the four caverns nearest spawn, and the two block middles nearest spawn with no cavern
        // within 64 blocks (ordinary ground under the city, to compare against).
        caverns.sort(java.util.Comparator.comparingInt(c -> c[2]));
        CAVERNS.clear();
        CAVERNS.addAll(caverns.subList(0, Math.min(4, caverns.size())));
        List<int[]> blocks = new ArrayList<>();
        for (int i = i0 - 3; i <= i0 + 3; i++) {
            for (int j = j0 - 3; j <= j0 + 3; j++) {
                int mx = (plan.xLine(i).center() + plan.xLine(i + 1).center()) / 2, mz = (plan.zLine(j).center() + plan.zLine(j + 1).center()) / 2;
                if (caverns.stream().anyMatch(c -> Math.hypot(c[0] - mx, c[1] - mz) < 64)) continue;
                blocks.add(new int[]{mx, mz, (int) Math.hypot(mx - hx, mz - hz)});
            }
        }
        blocks.sort(java.util.Comparator.comparingInt(c -> c[2]));
        CONTROLS.clear();
        CONTROLS.addAll(blocks.subList(0, Math.min(2, blocks.size())));
        if (shaftX == null || caveX == null) {
            log("FAIL sewer_sites_found: shaft " + shaftX + ", cave branch " + caveX);
            found = true;
            return;
        }
        int sx = shaftX.center(), sz = shaftZ.center();
        int sr = relief(plan, sx, sz);
        log("access shaft at crossing " + sx + "," + sz + " (relief " + sr + ")");
        // The street over the shaft, looking down it; then inside the street sewer, walking toward the crossing.
        VIEWS.add(new View("sewer-01-shaft-kiosk", sx + 0.5, STREET_Y + 1 + sr, sz + 9.5, 180, 12, FAR, false));
        VIEWS.add(new View("sewer-01b-down-the-shaft", sx + 0.5, STREET_Y - 3 + sr, sz + 0.5, 180, 89, NEAR, false));
        int ar = relief(plan, sx, sz + 14);
        VIEWS.add(new View("sewer-02-street-sewer", sx + 0.5, SEWER_FLOOR + 1 + ar, sz + 14.5, 180, 5, NEAR, false));
        VIEWS.add(new View("sewer-02b-street-sewer-unlit", sx + 0.5, SEWER_FLOOR + 1 + ar, sz + 14.5, 180, 5, 20, true));
        VIEWS.add(new View("sewer-03-sewer-junction", sx + 0.5, SEWER_FLOOR + 1 + relief(plan, sx, sz + 5), sz + 5.5, 160, 10, 40, false));

        int cx = caveX.center(), cz = caveZ.center();
        int dir = SewerCaveBranches.branchDirection(plan.seed, caveX.index(), caveZ.index());
        int bx = cx + 12;
        branchX = bx;
        branchZ = cz;
        branchDir = dir;
        mouthZ = cz + dir * 59;
        float yaw = dir > 0 ? 0 : 180;
        log("cave branch at crossing " + cx + "," + cz + " (index " + caveX.index() + "," + caveZ.index() + "), branch x " + bx + ", heading " + (dir > 0 ? "south" : "north") + ", cavern centre " + bx + "," + mouthZ);
        // Along the branch: lined sewer, ruined masonry, mined rock, then the graded descent and the cavern.
        int[] steps = {1, 10, 25, 38};
        String[] names = {"sewer-04-branch-start", "sewer-05-branch-lined", "sewer-06-branch-ruined", "sewer-07-branch-rock"};
        for (int k = 0; k < steps.length; k++) {
            int step = steps[k], z = cz + dir * step;
            int floor = -36 - Math.min(3, Math.max(0, (step - 15) / 8)) + relief(plan, bx, z);
            VIEWS.add(new View(names[k], bx + 0.5, floor + 1, z + 0.5, yaw, 8, k == 0 ? FAR : NEAR, false));
        }
        // The cavern's shape depends on the world's sewer_cavern_version, so stand the camera on the floor that was
        // actually generated rather than on a formula: the first walkable spot going down from the cavern roof.
        // Start above the floor where the mined passage begins (step 31) and come down to the first standable floor;
        // the cavern's pond counts as floor, so the scan never drops through it into a separate pocket below.
        int roof = -38 + relief(plan, bx, cz + dir * 31) + 6;
        int stepMouth = 50, zMouth = cz + dir * stepMouth;
        int mouthFeet = feet(level, bx, zMouth, roof);
        VIEWS.add(new View("sewer-08-cavern-mouth", bx + 0.5, mouthFeet, zMouth + 0.5, yaw, 15, NEAR, false));
        int centreFeet = feet(level, bx + 4, mouthZ, roof);
        log("cavern floor: feet y " + mouthFeet + " at the mouth, " + centreFeet + " at the centre");
        VIEWS.add(new View("sewer-09-cavern-floor", bx + 4.5, centreFeet, mouthZ + 0.5, yaw + 30, 5, NEAR, false));
        VIEWS.add(new View("sewer-09b-cavern-floor-unlit", bx + 4.5, centreFeet, mouthZ + 0.5, yaw + 30, 5, 20, true));
        VIEWS.add(new View("sewer-10-cavern-overview", bx + 0.5, centreFeet + 7, mouthZ - dir * 10 + 0.5, yaw, 30, 40, false));
        VIEWS.add(new View("sewer-11-cavern-back", bx + 4.5, centreFeet, mouthZ + 0.5, yaw + 180, 5, 40, false));
        reeds(level, plan, hx, hz);
        found = true;
    }

    /** The v61 reed beds: sugar cane on the wet banks of the river channel nearest spawn, photographed from the bank. */
    private static void reeds(ServerLevel level, CityPlan plan, int hx, int hz) {
        int i0 = plan.xIndex(hx), j0 = plan.zIndex(hz);
        for (int d = 0; d <= 7; d++) {
            Line[] lines = {plan.xLine(i0 + d), plan.xLine(i0 - d), plan.zLine(j0 + d), plan.zLine(j0 - d)};
            for (int k = 0; k < lines.length; k++) {
                Line line = lines[k];
                if (line.kind() != Line.Kind.CANAL) continue;
                // An x line has a fixed x and runs along z.
                boolean alongZ = k < 2;
                for (int a = -48; a <= 48; a++) {
                    for (int across = -line.halfWidth(); across <= line.halfWidth(); across++) {
                        int x = alongZ ? line.center() + across : hx + a, z = alongZ ? hz + a : line.center() + across;
                        level.getChunk(x >> 4, z >> 4);
                        for (int y = 58; y <= 80; y++) {
                            if (!level.getBlockState(new BlockPos(x, y, z)).is(Blocks.SUGAR_CANE)) continue;
                            log("reed bed: sugar cane at " + x + "," + y + "," + z + " on " + id(level.getBlockState(new BlockPos(x, y - 1, z)).getBlock())
                                    + ", canal " + (alongZ ? "x=" : "z=") + line.center());
                            // Stand back along the canal, a little above the bank, looking at the cane.
                            double cx = alongZ ? x + 0.5 : x - 6.5, cz = alongZ ? z - 6.5 : z + 0.5;
                            float yaw = alongZ ? 0 : -90;
                            // The bank steps up in places; a camera placed inside it photographs the bank from within.
                            BlockPos feet = BlockPos.containing(cx, y + 1.5, cz);
                            int lift = 0;
                            while (lift < 6 && !(open(level, feet.above(lift)) && open(level, feet.above(lift + 1)))) lift++;
                            if (lift > 0) log("reed bed camera raised " + lift + " block(s) out of the bank");
                            VIEWS.add(new View("sewer-12-reed-bed", cx, y + 1.5 + lift, cz, yaw, 20, FAR, false));
                            return;
                        }
                    }
                }
            }
        }
        log("FAIL reed_bed_found: no sugar cane on the canal banks within 7 arterials of spawn");
    }

    /** Feet height of the first spot, going down from {@code top}, with solid ground and two blocks of air above it. */
    private static int feet(ServerLevel level, int x, int z, int top) {
        level.getChunk(x >> 4, z >> 4);
        for (int y = top; y > level.getMinBuildHeight() + 2; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()
                    && (level.getBlockState(p.below()).isSolid()
                        || level.getFluidState(p.below()).is(net.minecraft.tags.FluidTags.WATER))) return y;
        }
        return top;
    }

    private static volatile Map<String, Integer> ores;

    /** Vanilla ores below Y=24 in the 11x11 chunks around the cavern: the hybrid must leave ordinary mining intact. */
    private static void ores(ServerLevel level) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        String[] names = {"coal", "iron", "copper", "gold", "redstone", "lapis", "diamond", "emerald"};
        Block[][] blocks = {{Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE}, {Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE},
                {Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE}, {Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE},
                {Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE}, {Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE},
                {Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE}, {Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE}};
        for (String n : names) counts.put(n, 0);
        int air = 0, brick = 0, columns = 0;
        int ccx = branchX >> 4, ccz = mouthZ >> 4;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                LevelChunk chunk = level.getChunk(ccx + dx, ccz + dz);
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        columns++;
                        for (int y = level.getMinBuildHeight() + 1; y < 24; y++) {
                            var state = chunk.getBlockState(new BlockPos(x, y, z));
                            if (state.isAir()) air++;
                            else if (state.is(ModBlocks.SEWER_BRICKWORK.get())) brick++;
                            for (int k = 0; k < names.length; k++) {
                                if (state.is(blocks[k][0]) || state.is(blocks[k][1])) counts.merge(names[k], 1, Integer::sum);
                            }
                        }
                    }
                }
            }
        }
        log("ores below Y=24 in 11x11 chunks round the cavern: " + counts + "; open air blocks " + air + ", sewer brick " + brick + ", columns " + columns);
        boolean all = true;
        for (int k = 0; k < 7; k++) all &= counts.get(names[k]) > 0;
        log((all ? "PASS" : "FAIL") + " vanilla_ores_below_24: coal, iron, copper, gold, redstone, lapis and diamond all present (emerald is biome-bound and reported only)");
        // Natural caves are judged against the noise router, not a fixed count: its cheese caves come and go by region
        // (on seed 8675309, from 1.6 to 20 open blocks per column between sites 200 blocks apart), so a fixed floor
        // passed or failed on where the photographed cavern happened to be. What the Hole must not do is fill in the
        // caves the noise makes. Its galleries, sewers and aquifer barriers take 1 to 3 per column; 4 is the limit.
        double[] here = cavesAt(level, "cavern " + branchX + "," + mouthZ + " (the one photographed)", branchX, mouthZ, 5);
        log((here[1] >= here[0] - 4.0 ? "PASS" : "FAIL") + String.format(Locale.ROOT, " natural_caves_below_24: %.1f open blocks per column"
                + " under Y=24 (air, water, lava) in the 11x11 chunks round the cavern, where the noise alone leaves %.1f; the"
                + " Hole may fill at most 4", here[1], here[0]));
        for (int[] c : CAVERNS) {
            if (c[0] != branchX || c[1] != mouthZ) cavesAt(level, "cavern " + c[0] + "," + c[1] + ", " + c[2] + " from spawn", c[0], c[1], 2);
        }
        for (int[] c : CONTROLS) cavesAt(level, "city block " + c[0] + "," + c[1] + " (no cavern within 64), " + c[2] + " from spawn", c[0], c[1], 2);
        ores = counts;
    }

    /**
     * What fills the ground under Y=24 around one site, per column, in (2r+1)x(2r+1) chunks: air, water and lava (a
     * cave flooded by an aquifer is still a cave), with the air split into three depth bands; the commonest solid blocks;
     * the biomes; the cavern's center column; and what the noise router alone would leave open there. Returns {noise
     * open, generated open} per column.
     */
    private static double[] cavesAt(ServerLevel level, String name, int x, int z, int r) {
        long air = 0, water = 0, lava = 0, deep = 0, middle = 0, shallow = 0, columns = 0;
        Map<Block, Long> solid = new java.util.HashMap<>();
        int ccx = x >> 4, ccz = z >> 4;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                LevelChunk chunk = level.getChunk(ccx + dx, ccz + dz);
                for (int bx = 0; bx < 16; bx++) {
                    for (int bz = 0; bz < 16; bz++) {
                        columns++;
                        for (int y = level.getMinBuildHeight() + 1; y < 24; y++) {
                            var state = chunk.getBlockState(new BlockPos(bx, y, bz));
                            if (state.isAir()) {
                                air++;
                                if (y < -32) deep++;
                                else if (y < 0) middle++;
                                else shallow++;
                            } else if (state.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) {
                                water++;
                            } else if (state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)) {
                                lava++;
                            } else {
                                solid.merge(state.getBlock(), 1L, Long::sum);
                            }
                        }
                    }
                }
            }
        }
        double n = Math.max(1, columns);
        log(String.format(Locale.ROOT, "caves under Y=24 at %s, %dx%d chunks: air %.1f, water %.1f, lava %.1f per column"
                        + " (air below -32 %.1f, -32 to 0 %.1f, 0 to 24 %.1f)",
                name, 2 * r + 1, 2 * r + 1, air / n, water / n, lava / n, deep / n, middle / n, shallow / n));
        StringBuilder fill = new StringBuilder();
        solid.entrySet().stream().sorted(Map.Entry.<Block, Long>comparingByValue().reversed()).limit(6).forEach(e ->
                fill.append(fill.length() == 0 ? "" : ", ").append(id(e.getKey()).replace("minecraft:", ""))
                        .append(String.format(Locale.ROOT, " %.1f", e.getValue() / n)));
        // The cavern and galleries are painted at fixed depths plus the city's terrain relief at that column.
        int lift = level.getChunkSource().getGenerator() instanceof HoleChunkGenerator g ? CityTerrain40.offset(g.plan(level), x, z) : 0;
        StringBuilder core = new StringBuilder();
        for (int y = -46; y <= -26; y++) core.append(level.getBlockState(new BlockPos(x, y + lift, z)).isAir() ? 'o' : '#');
        log("  solid per column: " + fill + "; biome at Y=-40 " + biome(level, x, -40, z) + ", at Y=0 " + biome(level, x, 0, z)
                + ", surface " + biome(level, x, 80, z) + "; relief " + lift + ", column " + x + "," + z + " from Y=" + (-46 + lift)
                + " to " + (-26 + lift) + " (o air, # solid): " + core);
        // What the noise router alone would leave open (density below zero), before the city is painted and before
        // aquifers decide air or fluid: sampled every 4 blocks across and 2 up. Close to the census above means the
        // ground is as the noise made it; far above it means something filled the caves in.
        var density = level.getChunkSource().randomState().router().finalDensity();
        long[] open = new long[3], samples = new long[3];
        for (int sx = (ccx - r) * 16; sx < (ccx + r + 1) * 16; sx += 4) {
            for (int sz = (ccz - r) * 16; sz < (ccz + r + 1) * 16; sz += 4) {
                for (int y = level.getMinBuildHeight() + 1; y < 24; y += 2) {
                    int band = y < -32 ? 0 : y < 0 ? 1 : 2;
                    samples[band]++;
                    if (density.compute(new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(sx, y, sz)) < 0) open[band]++;
                }
            }
        }
        int[] bandHeight = {-32 - (level.getMinBuildHeight() + 1), 32, 24};
        double[] noise = new double[3];
        for (int b = 0; b < 3; b++) noise[b] = samples[b] == 0 ? 0 : open[b] / (double) samples[b] * bandHeight[b];
        log(String.format(Locale.ROOT, "  noise alone leaves open %.1f per column (below -32 %.1f, -32 to 0 %.1f, 0 to 24 %.1f);"
                        + " generated open (air, water, lava) %.1f", noise[0] + noise[1] + noise[2], noise[0], noise[1], noise[2],
                (air + water + lava) / n));
        return new double[]{noise[0] + noise[1] + noise[2], (air + water + lava) / n};
    }

    private static String biome(ServerLevel level, int x, int y, int z) {
        return level.getBiome(new BlockPos(x, y, z)).unwrapKey().map(k -> k.location().getPath()).orElse("?");
    }

    private static String id(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    /** A block a camera can stand in: nothing to collide with and no fluid in front of the lens. */
    private static boolean open(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty();
    }
}
