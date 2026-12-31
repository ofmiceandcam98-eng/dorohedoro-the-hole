package com.dorohedoro.hole.door;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModDoors;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import com.dorohedoro.hole.worldgen.RealmBiomes;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Headless door test on a real dedicated server. Runs only with {@code -Ddorohedoro.doorqa=fresh} or {@code =restart}.
 *
 * <p>{@code fresh} builds a Nether Door in the Hole, attunes it, and walks through every server-side rule: locking,
 * opening both ends, portal geometry, safe closing with someone in the doorway, real entity crossing, removal,
 * re-pairing without duplicates, loot, and a door started from the Nether side. Linking is asynchronous, so each link is
 * awaited and the server's worst tick time while it ran is recorded. Then {@link RealmDoorQa} tests the realm doors
 * (Sorcerers' Door and Hell Door from the Hole, the Devil Church's door, an old frame gate turning into doors). It leaves
 * one Nether pair open and the realm doors linked, and saves.
 * {@code restart} then reloads that world and checks the open pair survived. Results go to {@code doorqa/report-<phase>.json}.
 *
 * <p>This does not exercise rendering or a real client's movement; those need the graphical client test.
 */
@EventBusSubscriber(modid = Dorohedoro.MOD_ID)
public final class DoorQa {
    private static final String PROPERTY = "dorohedoro.doorqa";
    private static Script script;

    private DoorQa() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        String phase = System.getProperty(PROPERTY, "");
        if (phase.isEmpty() || phase.equals("none")) {
            return;
        }
        script = new Script(event.getServer(), phase);
        try {
            if (phase.equals("restart")) {
                script.restartChecks();
            } else {
                script.fresh();
            }
        } catch (Exception e) {
            script.fail("setup", e.toString());
            Dorohedoro.LOGGER.error("Door QA setup failed", e);
            script.finish();
        }
    }

    @SubscribeEvent
    public static void onTickStart(ServerTickEvent.Pre event) {
        if (script != null) {
            script.tickStarted();
        }
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (script != null) {
            script.tick();
        }
    }

    static final class Script {
        final MinecraftServer server;
        private final String phase;
        private final ServerLevel overworld;
        private final ServerLevel nether;
        final JsonObject report = new JsonObject();
        private final JsonArray checks = new JsonArray();
        private final Deque<Step> steps = new ArrayDeque<>();
        private int failures;
        private int wait;
        private boolean finished;

        final ServerPlayer owner;
        final ServerPlayer stranger;
        private BlockPos doorA;
        private BlockPos doorB;
        private Entity blocker;
        private ItemEntity traveller;

        private record Step(String name, int delay, Runnable action) {}

        Script(MinecraftServer server, String phase) {
            this.server = server;
            this.phase = phase;
            this.overworld = server.overworld();
            this.nether = server.getLevel(Level.NETHER);
            this.owner = FakePlayerFactory.get(overworld, new GameProfile(UUID.fromString("00000000-0000-0000-0000-00000000a001"), "[DoorQaOwner]"));
            this.stranger = FakePlayerFactory.get(overworld, new GameProfile(UUID.fromString("00000000-0000-0000-0000-00000000b002"), "[DoorQaStranger]"));
            report.addProperty("phase", phase);
            report.addProperty("immersive_portals_loaded", ModDoors.backendPresent());
        }

        // ------------------------------------------------------------ fresh world

        void fresh() {
            doorA = buildTestDoor(overworld, new BlockPos(24, 0, 24), Direction.SOUTH, DoorHingeSide.LEFT);
            DoorService.End a = end(overworld, doorA);
            check("door placed in the Hole", a != null, "at " + doorA);

            DoorService.use(overworld, doorA, owner, false);
            check("unattuned door does not open", phaseOf(overworld, doorA) == DimensionalDoorBlockEntity.Phase.CLOSED, "");

            ServerLevel end = server.getLevel(Level.END);
            if (end != null) {
                BlockPos wrong = buildTestDoor(end, new BlockPos(100, 0, 0), Direction.NORTH, DoorHingeSide.LEFT);
                check("attuning in the End is refused", DoorService.attune(end, wrong, owner, false) == DoorService.AttuneResult.REFUSED, "");
            }

            markTicks();
            long t0 = System.nanoTime();
            long tick0 = server.getTickCount();
            DoorService.AttuneResult result = DoorService.attune(overworld, doorA, owner, false);
            report.addProperty("attune_first_result", result.name());
            check("flint-and-steel attune is accepted", result != DoorService.AttuneResult.REFUSED, result.name());
            waitFor("first attune completes", 300, () -> DoorLinks.get(server).get(be(overworld, doorA).linkId()) != null, ok -> {
                double ms = (System.nanoTime() - t0) / 1.0e6;
                report.addProperty("attune_ms_first_wall", ms);
                report.addProperty("attune_ticks_first", server.getTickCount() - tick0);
                double worst = worstTickMs();
                report.addProperty("attune_worst_tick_ms", worst);
                check("first attune links the door", ok, ms + " ms wall, " + (server.getTickCount() - tick0) + " ticks");
                check("first attune does not stall the server (longest tick gap under 250 ms)", worst < 250, worst + " ms");
                netherAfterAttune();
            });
        }

        private void netherAfterAttune() {
            DoorLinks.Link link = DoorLinks.get(server).get(be(overworld, doorA).linkId());
            check("link saved with both anchors", link != null, String.valueOf(link));
            if (link == null) {
                finish();
                return;
            }
            GlobalPos other = link.other(GlobalPos.of(Level.OVERWORLD, doorA));
            doorB = other.pos();
            check("exit is in the Nether", other.dimension().equals(Level.NETHER), other.toString());
            double dx = doorB.getX() - doorA.getX() / 8.0, dz = doorB.getZ() - doorA.getZ() / 8.0;
            check("exit within search radius of the 8:1 target", dx * dx + dz * dz <= 13 * 13,
                    "target " + doorA.getX() / 8.0 + "," + doorA.getZ() / 8.0 + " exit " + doorB);
            BlockState bState = nether.getBlockState(doorB);
            check("exit door faces back toward the traveller", bState.getValue(DoorBlock.FACING) == Direction.NORTH, bState.toString());
            check("exit door hinge mirrors the source", bState.getValue(DoorBlock.HINGE) == DoorHingeSide.RIGHT, bState.toString());
            check("exit door is marked as an exit", bState.getValue(DimensionalDoorBlock.EXIT), "");
            check("exit door stands on a safe spot",
                    nether.getBlockState(doorB.below()).isFaceSturdy(nether, doorB.below(), Direction.UP)
                            && nether.getFluidState(doorB).isEmpty() && nether.getFluidState(doorB.above()).isEmpty(), "");
            nether.setChunkForced(doorB.getX() >> 4, doorB.getZ() >> 4, true);
            check("second attune is refused", DoorService.attune(overworld, doorA, owner, false) == DoorService.AttuneResult.REFUSED, "");

            DoorService.use(overworld, doorA, owner, true);
            check("owner sneak-use locks", be(overworld, doorA).locked(), "");
            DoorService.use(overworld, doorA, stranger, false);
            check("stranger cannot open a locked door", phaseOf(overworld, doorA) == DimensionalDoorBlockEntity.Phase.CLOSED, "");
            DoorService.use(overworld, doorA, stranger, true);
            check("stranger cannot unlock", be(overworld, doorA).locked(), "");
            DoorService.use(overworld, doorA, owner, true);
            check("owner sneak-use unlocks", !be(overworld, doorA).locked(), "");

            DoorService.use(overworld, doorA, stranger, false);
            checkOpenPair("opened by a stranger once unlocked");

            after("panels finish swinging", DimensionalDoorBlockEntity.SWING_TICKS + 2, () -> {
                check("source door is OPEN", phaseOf(overworld, doorA) == DimensionalDoorBlockEntity.Phase.OPEN, "");
                check("exit door is OPEN", phaseOf(nether, doorB) == DimensionalDoorBlockEntity.Phase.OPEN, "");
                blocker = new ArmorStand(EntityType.ARMOR_STAND, overworld);
                blocker.setPos(doorA.getX() + 0.5, doorA.getY(), doorA.getZ() + 0.5);
                overworld.addFreshEntity(blocker);
                DoorService.use(overworld, doorA, owner, false);
            });
            after("close is deferred while someone stands in the doorway", 20, () -> {
                check("door stays open with an entity in the threshold", phaseOf(overworld, doorA) == DimensionalDoorBlockEntity.Phase.OPEN,
                        String.valueOf(phaseOf(overworld, doorA)));
                blocker.discard();
            });
            after("close proceeds once clear", 8, () -> {
                check("both doors closing once the doorway is clear",
                        phaseOf(overworld, doorA) == DimensionalDoorBlockEntity.Phase.CLOSING
                                && phaseOf(nether, doorB) == DimensionalDoorBlockEntity.Phase.CLOSING,
                        phaseOf(overworld, doorA) + " / " + phaseOf(nether, doorB));
                DoorPortal p = portal(overworld, doorA);
                check("a closing door lets nobody through", p != null && !p.canTeleportEntity(stranger), "");
                check("collision is shut while closing", !overworld.getBlockState(doorA).getValue(DoorBlock.OPEN), "");
            });
            after("close finishes", DimensionalDoorBlockEntity.SWING_TICKS + 2, () -> {
                check("both doors CLOSED", phaseOf(overworld, doorA) == DimensionalDoorBlockEntity.Phase.CLOSED
                        && phaseOf(nether, doorB) == DimensionalDoorBlockEntity.Phase.CLOSED, "");
                check("no door portals remain on either side", countPortals(overworld, doorA) == 0 && countPortals(nether, doorB) == 0,
                        countPortals(overworld, doorA) + " / " + countPortals(nether, doorB));
                DoorService.use(overworld, doorA, owner, false);
            });
            // A loose item slid through the doorway under its own physics. Immersive Portals moves non-player entities
            // on the server when their position crosses the portal between two ticks.
            after("item slides through", DimensionalDoorBlockEntity.SWING_TICKS + 2, () -> {
                traveller = new ItemEntity(overworld, doorA.getX() + 0.4, doorA.getY() + 0.1, doorA.getZ() - 1.5, new ItemStack(Items.MAGMA_CREAM));
                traveller.setNeverPickUp();
                traveller.setUnlimitedLifetime();
                overworld.addFreshEntity(traveller);
            });
            for (int i = 0; i < 40; i++) {
                after("push item", 1, () -> {
                    if (traveller != null && traveller.isAlive() && traveller.level() == overworld) {
                        traveller.setDeltaMovement(0, traveller.getDeltaMovement().y, 0.15);
                    }
                });
            }
            after("crossing result", 10, () -> {
                List<ItemEntity> arrived = nether.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(doorB).inflate(5),
                        e -> e.getItem().is(Items.MAGMA_CREAM));
                List<ItemEntity> left = overworld.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(doorA).inflate(5),
                        e -> e.getItem().is(Items.MAGMA_CREAM));
                check("an entity moving through arrives in the Nether", !arrived.isEmpty(),
                        arrived.isEmpty() ? "still in " + (traveller == null ? "?" : traveller.level().dimension().location() + " " + traveller.position())
                                : "arrived at " + arrived.get(0).position());
                if (!arrived.isEmpty()) {
                    ItemEntity e = arrived.get(0);
                    check("it arrives on the far side of the exit door", e.getZ() > doorB.getZ(), e.position() + " exit " + doorB);
                    check("exactly one copy exists after crossing", arrived.size() == 1 && left.isEmpty(), arrived.size() + " / " + left.size());
                    e.discard();
                }
            });
            after("door removal", 1, () -> {
                overworld.setBlock(doorA, Blocks.AIR.defaultBlockState(), 3);
                check("breaking the source drops its link", DoorLinks.get(server).get(link.id()) == null, "");
                check("partner closed and unlinked", be(nether, doorB).linkId() == null
                        && phaseOf(nether, doorB) == DimensionalDoorBlockEntity.Phase.CLOSED, "");
                check("partner portal removed", countPortals(nether, doorB) == 0, "");
                int doorsBefore = countDoors(nether, doorB);
                BlockPos again = buildTestDoor(overworld, doorA, Direction.SOUTH, DoorHingeSide.LEFT);
                long t1 = System.nanoTime();
                boolean reattuned = DoorService.attune(overworld, again, owner, false) == DoorService.AttuneResult.DONE;
                report.addProperty("attune_ms_reuse", (System.nanoTime() - t1) / 1.0e6);
                DoorLinks.Link relink = DoorLinks.get(server).get(be(overworld, again).linkId());
                check("re-attuning reuses the orphaned exit", reattuned && relink != null
                        && relink.other(GlobalPos.of(Level.OVERWORLD, again)).pos().equals(doorB), String.valueOf(relink));
                check("no extra exit doors created", countDoors(nether, doorB) == doorsBefore, doorsBefore + " -> " + countDoors(nether, doorB));
            });
            after("loot", 1, () -> {
                ItemStack pick = new ItemStack(Items.NETHERITE_PICKAXE);
                List<ItemStack> exitDrops = Block.getDrops(nether.getBlockState(doorB), nether, doorB, nether.getBlockEntity(doorB), owner, pick);
                List<ItemStack> doorDrops = Block.getDrops(overworld.getBlockState(doorA), overworld, doorA, overworld.getBlockEntity(doorA), owner, pick);
                check("exit door drops nothing", exitDrops.isEmpty(), exitDrops.toString());
                check("crafted door drops itself", doorDrops.size() == 1 && doorDrops.get(0).is(ModDoors.NETHER_DOOR_ITEM.get()), doorDrops.toString());
            });
            after("nether-side door", 1, () -> {
                BlockPos fromNether = buildTestDoor(nether, new BlockPos(doorB.getX() + 40, doorB.getY(), doorB.getZ() + 40), Direction.EAST, DoorHingeSide.LEFT);
                long t2 = System.nanoTime();
                DoorService.attune(nether, fromNether, owner, false);
                waitFor("nether-side attune", 300, () -> be(nether, fromNether).linkId() != null, ok -> {
                    report.addProperty("attune_ms_from_nether_wall", (System.nanoTime() - t2) / 1.0e6);
                    DoorLinks.Link l = DoorLinks.get(server).get(be(nether, fromNether).linkId());
                    GlobalPos o = l == null ? null : l.other(GlobalPos.of(Level.NETHER, fromNether));
                    check("a door built in the Nether pairs with the Hole", ok && o != null && o.dimension().equals(Level.OVERWORLD), String.valueOf(o));
                    if (o != null) {
                        double ex = o.pos().getX() - fromNether.getX() * 8.0, ez = o.pos().getZ() - fromNether.getZ() * 8.0;
                        check("Hole exit near the 8:1 target", ex * ex + ez * ez <= 13 * 13, "target " + fromNether.getX() * 8 + "," + fromNether.getZ() * 8 + " exit " + o.pos());
                    }
                    netherFinish();
                });
            });
        }

        private void netherFinish() {
            after("leave a pair open for the restart check", 1, () -> {
                DoorService.use(overworld, doorA, owner, false);
                report.addProperty("open_pair_a", doorA.toShortString());
                report.addProperty("open_pair_b", doorB.toShortString());
            });
            after("pair open before the other doors", DimensionalDoorBlockEntity.SWING_TICKS + 2, () -> {
                checkOpenPair("pair open before shutdown");
                RealmDoorQa.start(this);
            });
        }

        // ------------------------------------------------------------ restart

        void restartChecks() {
            DoorLinks links = DoorLinks.get(server);
            report.addProperty("links_after_restart", links.size());
            doorA = new BlockPos(24, 0, 24);
            overworld.getChunk(24 >> 4, 24 >> 4);
            doorA = new BlockPos(24, overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 24, 24), 24);
            // The fresh run placed the door on a pad at the heightmap; search a short column for it.
            for (int y = doorA.getY() - 6; y <= doorA.getY() + 2; y++) {
                if (end(overworld, new BlockPos(24, y, 24)) != null) {
                    doorA = new BlockPos(24, y, 24);
                    break;
                }
            }
            DoorService.End a = end(overworld, doorA);
            check("door still present after restart", a != null, doorA.toString());
            if (a == null) {
                finish();
                return;
            }
            DoorService.End b = DoorService.partner(a);
            check("link survives restart", b != null, "");
            if (b != null) {
                doorB = b.pos();
                nether.setChunkForced(doorB.getX() >> 4, doorB.getZ() >> 4, true);
            }
            after("entities load", 40, () -> {
                checkOpenPair("open pair restored after restart");
                DoorService.use(overworld, doorA, owner, false);
            });
            after("close after restart", 4 + DimensionalDoorBlockEntity.SWING_TICKS * 2 + 4, () -> {
                check("restored pair closes cleanly", phaseOf(overworld, doorA) == DimensionalDoorBlockEntity.Phase.CLOSED
                        && countPortals(overworld, doorA) == 0 && countPortals(nether, doorB) == 0, "");
                RealmDoorQa.restart(this);
            });
        }

        // ------------------------------------------------------------ shared checks

        private void checkOpenPair(String label) {
            DimensionalDoorBlockEntity.Phase pa = phaseOf(overworld, doorA), pb = phaseOf(nether, doorB);
            check(label + ": both ends passable", pa != null && pb != null && be(overworld, doorA).isPassable() && be(nether, doorB).isPassable(),
                    pa + " / " + pb);
            DoorPortal portalA = portal(overworld, doorA);
            DoorPortal portalB = portal(nether, doorB);
            check(label + ": a front and a back portal on each side", portalA != null && portalB != null
                    && countPortals(overworld, doorA) == 2 && countPortals(nether, doorB) == 2, countPortals(overworld, doorA) + " / " + countPortals(nether, doorB));
            if (portalA == null || portalB == null) {
                return;
            }
            BlockState sa = overworld.getBlockState(doorA), sb = nether.getBlockState(doorB);
            Vec3 ca = DoorGeometry.apertureCenter(doorA, sa.getValue(DoorBlock.FACING), sa.getValue(DoorBlock.HINGE));
            Vec3 cb = DoorGeometry.apertureCenter(doorB, sb.getValue(DoorBlock.FACING), sb.getValue(DoorBlock.HINGE));
            check(label + ": portal sits just inside the door's far face", portalA.getOriginPos().distanceTo(ca) < 1e-6, portalA.getOriginPos() + " vs " + ca);
            check(label + ": portal maps aperture to aperture", portalA.transformPoint(ca).distanceTo(cb) < 1e-6
                    && portalB.transformPoint(cb).distanceTo(ca) < 1e-6, portalA.transformPoint(ca) + " vs " + cb);
            Vec3 facingA = Vec3.atLowerCornerOf(sa.getValue(DoorBlock.FACING).getNormal());
            check(label + ": portal faces the approaching player", portalA.getNormal().distanceTo(facingA.scale(-1)) < 1e-6, portalA.getNormal().toString());
            Vec3 walk = portalA.transformLocalVec(facingA);
            Vec3 arrival = Vec3.atLowerCornerOf(sb.getValue(DoorBlock.FACING).getOpposite().getNormal());
            check(label + ": walking in continues out of the exit", walk.distanceTo(arrival) < 1e-6, walk + " vs " + arrival);
            DimensionalDoorBlockEntity da = be(overworld, doorA), db = be(nether, doorB);
            DoorPortal backA = da.backPortalId() != null && overworld.getEntity(da.backPortalId()) instanceof DoorPortal p ? p : null;
            DoorPortal backB = db.backPortalId() != null && nether.getEntity(db.backPortalId()) instanceof DoorPortal p ? p : null;
            check(label + ": both doors can be entered from behind too", backA != null && backB != null, backA + " / " + backB);
            if (backA != null && backB != null) {
                Vec3 facingB = Vec3.atLowerCornerOf(sb.getValue(DoorBlock.FACING).getNormal());
                check(label + ": the back portal faces someone behind the door", backA.getNormal().distanceTo(facingA) < 1e-6, backA.getNormal().toString());
                Vec3 backWalk = backA.transformLocalVec(facingA.scale(-1));
                check(label + ": walking in from behind continues out behind the far door", backWalk.distanceTo(facingB) < 1e-6, backWalk + " vs " + facingB);
                check(label + ": the back portals map aperture to aperture", backA.transformPoint(ca).distanceTo(cb) < 1e-6
                        && backB.transformPoint(cb).distanceTo(ca) < 1e-6, "");
            }
            check(label + ": round trip returns to the start", portalB.transformPoint(portalA.transformPoint(ca.add(0.2, 0.3, 0))).distanceTo(ca.add(0.2, 0.3, 0)) < 1e-6, "");
            check(label + ": portals lead to each other's dimension", portalA.getDestDim().equals(Level.NETHER) && portalB.getDestDim().equals(Level.OVERWORLD), "");
            check(label + ": no cross-door block interaction", !portalA.isInteractable() && !portalB.isInteractable(), "");
            check(label + ": open door lets players through", portalA.canTeleportEntity(stranger), "");
            check(label + ": aperture is 13/16 by 2 blocks", Math.abs(portalA.getWidth() - DoorGeometry.WIDTH) < 1e-9
                    && Math.abs(portalA.getHeight() - 2) < 1e-9, portalA.getWidth() + " x " + portalA.getHeight());
        }

        private BlockPos buildTestDoor(ServerLevel level, BlockPos near, Direction facing, DoorHingeSide hinge) {
            BlockPos lower;
            if (near.getY() == 0) {
                level.getChunk(near.getX() >> 4, near.getZ() >> 4); // An unloaded chunk's heightmap reads as the world's bottom.
                int y = level.dimensionType().hasCeiling() ? 70 : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near.getX(), near.getZ());
                lower = new BlockPos(near.getX(), y, near.getZ());
            } else {
                lower = near;
            }
            level.setChunkForced(lower.getX() >> 4, lower.getZ() >> 4, true);
            // A small stone pad with air around it, so the fixture does not depend on what the city generated here.
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    level.setBlock(lower.offset(dx, -1, dz), Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 3);
                    for (int dy = 0; dy <= 3; dy++) {
                        if (!(dx == 0 && dz == 0 && dy <= 1)) {
                            level.setBlock(lower.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
            }
            BlockState state = ModDoors.NETHER_DOOR.get().defaultBlockState()
                    .setValue(DoorBlock.FACING, facing).setValue(DoorBlock.HINGE, hinge).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
            level.setBlock(lower, state, 3);
            level.setBlock(lower.above(), state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
            be(level, lower).setOwner(owner.getUUID());
            return lower;
        }

        private static DoorService.End end(ServerLevel level, BlockPos pos) {
            return DoorService.end(level, pos);
        }

        private static DimensionalDoorBlockEntity be(ServerLevel level, BlockPos pos) {
            return level.getBlockEntity(pos) instanceof DimensionalDoorBlockEntity d ? d : null;
        }

        private static DimensionalDoorBlockEntity.Phase phaseOf(ServerLevel level, BlockPos pos) {
            DimensionalDoorBlockEntity d = be(level, pos);
            return d == null ? null : d.phase();
        }

        private static DoorPortal portal(ServerLevel level, BlockPos pos) {
            DimensionalDoorBlockEntity d = be(level, pos);
            return d == null || d.portalId() == null ? null : level.getEntity(d.portalId()) instanceof DoorPortal p ? p : null;
        }

        private static int countPortals(ServerLevel level, BlockPos pos) {
            return level.getEntitiesOfClass(DoorPortal.class, new net.minecraft.world.phys.AABB(pos).inflate(3)).size();
        }

        private static int countDoors(ServerLevel level, BlockPos center) {
            int n = 0;
            for (BlockPos p : BlockPos.betweenClosed(center.offset(-16, -16, -16), center.offset(16, 16, 16))) {
                BlockState s = level.getBlockState(p);
                if (s.getBlock() instanceof DimensionalDoorBlock && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
                    n++;
                }
            }
            return n;
        }

        void after(String name, int delay, Runnable action) {
            steps.add(new Step(name, delay, action));
        }

        /** Polls {@code condition} every tick, up to {@code maxTicks}, then runs {@code then} with whether it came true. */
        void waitFor(String name, int maxTicks, BooleanSupplier condition, java.util.function.Consumer<Boolean> then) {
            long start = server.getTickCount();
            steps.add(new Step(name, 1, new Runnable() {
                @Override
                public void run() {
                    boolean ok = condition.getAsBoolean();
                    if (ok || server.getTickCount() - start >= maxTicks) {
                        then.accept(ok);
                    } else {
                        steps.addFirst(new Step(name, 1, this));
                    }
                }
            }));
        }

        private long lastTickStart;
        private long worstGap;

        /**
         * Times the gap between the starts of consecutive ticks. The server's own tick times are recorded before the
         * end-of-tick event, where door links complete, so they would miss a stall there. A gap is at least 50 ms
         * because the server sleeps between ticks; anything well above that is work that held the server thread.
         */
        void tickStarted() {
            long now = System.nanoTime();
            if (lastTickStart != 0) {
                worstGap = Math.max(worstGap, now - lastTickStart);
            }
            lastTickStart = now;
        }

        /** Starts a new measurement window for {@link #worstTickMs()}. */
        void markTicks() {
            worstGap = 0;
        }

        /** Longest gap between tick starts since {@link #markTicks()}, in milliseconds. */
        double worstTickMs() {
            return worstGap / 1.0e6;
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
                fail(step.name(), e.toString());
                Dorohedoro.LOGGER.error("Door QA step {} failed", step.name(), e);
                finish();
            }
        }

        void check(String name, boolean passed, String detail) {
            JsonObject c = new JsonObject();
            c.addProperty("name", name);
            c.addProperty("passed", passed);
            c.addProperty("detail", detail);
            checks.add(c);
            if (!passed) {
                failures++;
            }
            Dorohedoro.LOGGER.info("DOORQA {} {} {}", passed ? "PASS" : "FAIL", name, detail);
        }

        void fail(String name, String detail) {
            check(name, false, detail);
        }

        void finish() {
            if (finished) {
                return;
            }
            finished = true;
            steps.clear();
            report.addProperty("failures", failures);
            report.addProperty("checks_total", checks.size());
            report.add("checks", checks);
            try {
                Path dir = server.getServerDirectory().resolve("doorqa");
                Files.createDirectories(dir);
                Files.writeString(dir.resolve("report-" + phase + ".json"), new GsonBuilder().setPrettyPrinting().create().toJson(report));
            } catch (Exception e) {
                Dorohedoro.LOGGER.error("Could not write door QA report", e);
            }
            server.halt(false);
        }
    }
}
