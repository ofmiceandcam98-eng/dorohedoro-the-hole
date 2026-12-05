package com.dorohedoro.hole.door;

import com.dorohedoro.hole.registry.ModDoors;
import com.dorohedoro.hole.worldgen.RealmBiomes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The part of {@link DoorQa} that covers the four newer doors, run on the same dedicated server after the Nether Door.
 * Each test builds its fixture the way a player would (frame blocks, core, tool), links it, opens it, sends a real item
 * entity through, and checks the rules: one-to-one exits, exits built from blocks that drop nothing, collapse when the
 * frame breaks, the sigil rule, temporary doors dissolving, and the En Family door linking itself.
 */
final class GateQa {
    private GateQa() {}

    // ------------------------------------------------------------ Artificial Door

    /**
     * Force-loads every test site first and waits until each chunk is fully loaded, entities included. A chunk that is
     * only force-loaded this tick neither ticks its block entities nor shows entities added to it until then.
     */
    static void artificial(DoorQa.Script s) {
        ServerLevel hole = s.server.overworld();
        ServerLevel sw = s.server.getLevel(RealmBiomes.SORCERERS_WORLD);
        List<GlobalPos> sites = new java.util.ArrayList<>(List.of(GlobalPos.of(Level.OVERWORLD, new BlockPos(64, 0, 24)),
                GlobalPos.of(Level.OVERWORLD, new BlockPos(-60, 0, 40)), GlobalPos.of(Level.OVERWORLD, new BlockPos(20, 0, -60))));
        if (sw != null) {
            sites.add(GlobalPos.of(RealmBiomes.SORCERERS_WORLD, new BlockPos(200, 0, 120)));
        }
        for (GlobalPos site : sites) {
            ServerLevel level = s.server.getLevel(site.dimension());
            level.setChunkForced(site.pos().getX() >> 4, site.pos().getZ() >> 4, true);
        }
        long start = hole.getGameTime();
        java.util.function.Predicate<GlobalPos> ready = site -> {
            ServerLevel level = s.server.getLevel(site.dimension());
            return level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(site.pos())) && level.isPositionEntityTicking(site.pos());
        };
        s.waitFor("test sites load", 1200, () -> sites.stream().allMatch(ready), ok -> {
            s.report.addProperty("gate_sites_load_ticks", hole.getGameTime() - start);
            s.check("gate test sites load with their entities", ok, sites.stream().filter(ready.negate()).toList().toString());
            artificialBody(s);
        });
    }

    private static void artificialBody(DoorQa.Script s) {
        ServerLevel hole = s.server.overworld();
        ServerLevel sw = s.server.getLevel(RealmBiomes.SORCERERS_WORLD);
        s.check("Sorcerers' World is loaded", sw != null, "");
        if (sw == null) {
            devil(s);
            return;
        }
        BlockPos core = site(hole, 64, 24, DoorType.ARTIFICIAL_DOOR, Direction.SOUTH, 0, false);
        GateCoreBlockEntity gate = core(hole, core);
        s.check("artificial: core placed with its frame", gate != null && !gate.formed(), String.valueOf(core));
        if (gate == null) {
            devil(s);
            return;
        }
        gate.setOwner(s.owner.getUUID());

        // A gap in the frame is refused.
        BlockPos gap = gate.layout().cell(2, 2);
        hole.setBlock(gap, Blocks.AIR.defaultBlockState(), 3);
        DoorService.activateGate(hole, gate, s.owner);
        s.check("artificial: a frame with a gap does not form", !gate.formed() && gate.linkId() == null, "");
        hole.setBlock(gap, ModDoors.REINFORCED_DOOR_FRAME.get().defaultBlockState(), 3);
        s.check("artificial: the Ritual Dagger is not its tool",
                ModDoors.RITUAL_DAGGER.get() instanceof DoorItems.GateTool && core(hole, core).doorType() != DoorType.DEVIL_GATE, "");

        s.markTicks();
        long t0 = System.nanoTime();
        DoorService.activateGate(hole, gate, s.owner);
        s.check("artificial: activation forms leaves in the opening", gate.formed() && GateFrames.leavesPresent(hole, gate.layout()), "");
        s.waitFor("artificial link", 300, () -> gate.linkId() != null, ok -> {
            s.report.addProperty("artificial_attune_ms_wall", (System.nanoTime() - t0) / 1.0e6);
            s.report.addProperty("artificial_attune_worst_tick_ms", s.worstTickMs());
            s.check("artificial: linking does not stall the server (longest tick gap under 250 ms)", s.worstTickMs() < 250, s.worstTickMs() + " ms");
            s.check("artificial: links to the Sorcerers' World", ok, "");
            DoorService.End a = DoorService.end(hole, core);
            DoorService.End b = a == null ? null : DoorService.partner(a);
            if (b == null) {
                s.fail("artificial: exit gate exists", "no partner");
                devil(s);
                return;
            }
            checkExitGate(s, "artificial", a, b, RealmBiomes.SORCERERS_WORLD, Blocks.STONE_BRICKS);
            gateCycle(s, "artificial", a, b, () -> {
                // Breaking a frame block collapses the gate; the far gate stays, shut and unlinked, ready to be reused.
                BlockPos frame = gate.layout().cell(-1, 2);
                hole.destroyBlock(frame, false);
                s.check("artificial: breaking the frame collapses the gate", !gate.formed() && gate.linkId() == null
                        && !GateFrames.leavesPresent(hole, gate.layout()), "");
                GateCoreBlockEntity far = (GateCoreBlockEntity) fresh(b).anchor();
                s.check("artificial: the far gate is shut and unlinked", far.linkId() == null && far.formed()
                        && far.phase() == DoorAnchorBlockEntity.Phase.CLOSED, far.linkId() + " " + far.phase());
                hole.setBlock(frame, ModDoors.REINFORCED_DOOR_FRAME.get().defaultBlockState(), 3);
                DoorService.activateGate(hole, gate, s.owner);
                s.waitFor("artificial relink", 200, () -> gate.linkId() != null, relinked -> {
                    DoorService.End a2 = DoorService.end(hole, core);
                    DoorService.End b2 = a2 == null ? null : DoorService.partner(a2);
                    s.check("artificial: re-activating reuses the orphaned exit gate", relinked && b2 != null && b2.pos().equals(b.pos()),
                            b2 == null ? "none" : b2.pos() + " vs " + b.pos());
                    drops(s, "artificial", b.level(), b.pos().relative(((GateCoreBlockEntity) b.anchor()).layout().along(), -1), hole, frame,
                            ModDoors.REINFORCED_DOOR_FRAME.get().asItem());
                    s.report.addProperty("artificial_core", core.toShortString());
                    devil(s);
                });
            });
        });
    }

    // ------------------------------------------------------------ Devil Gate

    static void devil(DoorQa.Script s) {
        ServerLevel hole = s.server.overworld();
        ServerLevel hell = s.server.getLevel(RealmBiomes.HELL);
        s.check("Hell is loaded", hell != null, "");
        if (hell == null) {
            smoke(s);
            return;
        }
        BlockPos core = site(hole, -60, 40, DoorType.DEVIL_GATE, Direction.EAST, -1, false);
        GateCoreBlockEntity gate = core(hole, core);
        if (gate == null) {
            s.fail("devil: core placed", String.valueOf(core));
            smoke(s);
            return;
        }
        gate.setOwner(s.owner.getUUID());
        DoorService.activateGate(hole, gate, s.owner);
        s.check("devil: no gate forms without a Devil Sigil", !gate.formed() && gate.linkId() == null, "");
        gate.setSigil(true);
        s.markTicks();
        DoorService.activateGate(hole, gate, s.owner);
        s.check("devil: with a sigil the 3 by 3 opening fills with leaves", gate.formed() && gate.layout().opening().size() == 9
                && GateFrames.leavesPresent(hole, gate.layout()), "");
        s.waitFor("devil link", 300, () -> gate.linkId() != null, ok -> {
            s.report.addProperty("devil_attune_worst_tick_ms", s.worstTickMs());
            s.check("devil: linking does not stall the server (longest tick gap under 250 ms)", s.worstTickMs() < 250, s.worstTickMs() + " ms");
            s.check("devil: links to Hell", ok, "");
            DoorService.End a = DoorService.end(hole, core);
            DoorService.End b = a == null ? null : DoorService.partner(a);
            if (b == null) {
                s.fail("devil: exit gate exists", "no partner");
                smoke(s);
                return;
            }
            checkExitGate(s, "devil", a, b, RealmBiomes.HELL, Blocks.POLISHED_DEEPSLATE);
            s.check("devil: the sigil stays in the core after use", gate.hasSigil(), "");
            gateCycle(s, "devil", a, b, () -> {
                hole.destroyBlock(core, false);
                List<ItemEntity> sigils = hole.getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(2), e -> e.getItem().is(ModDoors.DEVIL_SIGIL.get()));
                s.check("devil: breaking the core gives the sigil back", sigils.size() == 1, String.valueOf(sigils.size()));
                sigils.forEach(ItemEntity::discard);
                DoorService.End farDevil = fresh(b);
                s.check("devil: breaking the core removes its leaves and link", !GateFrames.leavesPresent(hole, GateLayout.of(core, Direction.EAST, DoorType.DEVIL_GATE, -1))
                        && farDevil != null && farDevil.anchor().linkId() == null, farDevil == null ? "far gate missing" : String.valueOf(farDevil.anchor().linkId()));
                smoke(s);
            });
        });
    }

    // ------------------------------------------------------------ Smoke Door

    static void smoke(DoorQa.Script s) {
        ServerLevel hole = s.server.overworld();
        BlockPos lower = pad(hole, 20, -60);
        BlockState state = ModDoors.SMOKE_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST)
                .setValue(DoorBlock.HINGE, DoorHingeSide.LEFT).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)
                .setValue(SmokeDoorBlock.STYLE, SmokeStyle.NOI);
        hole.setBlock(lower, state, 3);
        hole.setBlock(lower.above(), state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
        DoorService.formSmokeDoor(hole, lower, s.owner);
        DimensionalDoorBlockEntity door = hole.getBlockEntity(lower) instanceof DimensionalDoorBlockEntity d ? d : null;
        s.check("smoke: the door has a lifetime once formed", door != null && door.expiresAt() > hole.getGameTime(), "");
        if (door == null) {
            en(s);
            return;
        }
        s.waitFor("smoke link and open", 300, () -> door.isPassable(), ok -> {
            s.check("smoke: links and opens by itself", ok, String.valueOf(door.phase()));
            DoorService.End a = DoorService.end(hole, lower);
            DoorService.End b = a == null ? null : DoorService.partner(a);
            if (b == null) {
                s.fail("smoke: exit door exists", "");
                en(s);
                return;
            }
            BlockState exit = b.level().getBlockState(b.pos());
            s.check("smoke: exit is in the Sorcerers' World", b.level().dimension().equals(RealmBiomes.SORCERERS_WORLD), "");
            s.check("smoke: exit is one-to-one with the source", horizontal(b.pos(), lower) <= DoorPlacement.SEARCH_RADIUS + 1,
                    lower.toShortString() + " -> " + b.pos().toShortString());
            s.check("smoke: exit has the same look", exit.getBlock() == ModDoors.SMOKE_DOOR.get() && exit.getValue(SmokeDoorBlock.STYLE) == SmokeStyle.NOI,
                    exit.toString());
            s.check("smoke: both ends share the expiry", b.anchor().expiresAt() == door.expiresAt(), "");
            s.check("smoke: the door drops nothing", Block.getDrops(hole.getBlockState(lower), hole, lower, door, s.owner, new ItemStack(Items.DIAMOND_PICKAXE)).isEmpty(), "");
            BlockPos far = b.pos();
            ServerLevel farLevel = b.level();
            // Shorten the lifetime so the test does not wait 90 seconds.
            long soon = hole.getGameTime() + 20;
            door.setExpiresAt(soon);
            b.anchor().setExpiresAt(soon);
            s.waitFor("smoke dissolves", 20 + DoorAnchorBlockEntity.SWING_TICKS * 2 + 40,
                    () -> !(hole.getBlockState(lower).getBlock() instanceof SmokeDoorBlock) && !(farLevel.getBlockState(far).getBlock() instanceof SmokeDoorBlock), ok2 -> {
                s.check("smoke: both ends dissolve when time is up", ok2, hole.getBlockState(lower) + " / " + farLevel.getBlockState(far));
                List<ItemEntity> litter = hole.getEntitiesOfClass(ItemEntity.class, new AABB(lower).inflate(3));
                s.check("smoke: nothing is dropped", litter.isEmpty(), litter.toString());
                s.check("smoke: no portals remain", hole.getEntitiesOfClass(DoorPortal.class, new AABB(lower).inflate(3)).isEmpty()
                        && farLevel.getEntitiesOfClass(DoorPortal.class, new AABB(far).inflate(3)).isEmpty(), "");
                en(s);
            });
        });
    }

    // ------------------------------------------------------------ En Family Door

    static void en(DoorQa.Script s) {
        ServerLevel sw = s.server.getLevel(RealmBiomes.SORCERERS_WORLD);
        if (sw == null) {
            save(s);
            return;
        }
        BlockPos lower = pad(sw, 200, 120);
        BlockState state = ModDoors.EN_FAMILY_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH)
                .setValue(DoorBlock.HINGE, DoorHingeSide.RIGHT).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER).setValue(DimensionalDoorBlock.EXIT, true);
        sw.setBlock(lower, state, 3);
        sw.setBlock(lower.above(), state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
        DimensionalDoorBlockEntity door = sw.getBlockEntity(lower) instanceof DimensionalDoorBlockEntity d ? d : null;
        s.check("en: a generated En Family Door has no owner", door != null && door.owner() == null, "");
        if (door == null) {
            save(s);
            return;
        }
        DoorService.use(sw, lower, s.stranger, true);
        s.check("en: nobody can lock an ownerless door", !door.locked(), "");
        DoorService.use(sw, lower, s.stranger, false);
        s.waitFor("en link and open", 300, door::isPassable, ok -> {
            s.check("en: first use links to the Hole and opens", ok, String.valueOf(door.phase()));
            DoorService.End a = DoorService.end(sw, lower);
            DoorService.End b = a == null ? null : DoorService.partner(a);
            s.check("en: the exit is in the Hole, one-to-one", b != null && b.level().dimension().equals(Level.OVERWORLD)
                    && horizontal(b.pos(), lower) <= DoorPlacement.SEARCH_RADIUS + 1, b == null ? "none" : b.pos().toShortString());
            if (a != null && b != null) {
                portalPair(s, "en", a, b);
            }
            s.check("en: a generated door drops nothing", Block.getDrops(sw.getBlockState(lower), sw, lower, door, s.owner,
                    new ItemStack(Items.NETHERITE_PICKAXE)).isEmpty(), "");
            DoorService.use(sw, lower, s.stranger, false);
            s.after("en closes", DoorAnchorBlockEntity.SWING_TICKS * 2 + 6, () -> {
                Object now = sw.getBlockEntity(lower);
                s.check("en: closes", door.phase() == DoorAnchorBlockEntity.Phase.CLOSED, door.phase() + " same object " + (now == door)
                        + " now " + (now instanceof DoorAnchorBlockEntity d ? d.phase() + " link " + d.linkId() : String.valueOf(now)) + " " + sw.getBlockState(lower));
                s.check("en: stays linked for repeat trips", door.linkId() != null, "");
                save(s);
            });
        });
    }

    // ------------------------------------------------------------ restart

    /** After a restart: the Artificial Door and the En Family Door that the fresh run left linked are still linked. */
    static void restart(DoorQa.Script s) {
        ServerLevel hole = s.server.overworld();
        GateCoreBlockEntity gate = null;
        hole.getChunk(64 >> 4, 24 >> 4);
        int top = hole.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 64, 24);
        for (int y = top - 12; y <= top + 2 && gate == null; y++) {
            gate = core(hole, new BlockPos(64, y, 24));
        }
        s.check("artificial: core still present after restart", gate != null, "");
        if (gate != null) {
            DoorService.End a = DoorService.end(hole, gate.getBlockPos());
            DoorService.End b = a == null ? null : DoorService.partner(a);
            s.check("artificial: still formed and linked after restart", gate.formed() && gate.isIntact(hole) && b != null
                    && b.level().dimension().equals(RealmBiomes.SORCERERS_WORLD) && ((GateCoreBlockEntity) b.anchor()).formed(), "");
            s.check("artificial: shut after restart", gate.phase() == DoorAnchorBlockEntity.Phase.CLOSED
                    && GateFrames.leavesPresent(hole, gate.layout()), String.valueOf(gate.phase()));
        }
        ServerLevel sw = s.server.getLevel(RealmBiomes.SORCERERS_WORLD);
        DimensionalDoorBlockEntity en = null;
        if (sw != null) {
            sw.getChunk(200 >> 4, 120 >> 4);
            int swTop = sw.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 200, 120);
            for (int y = swTop - 12; y <= swTop + 2 && en == null; y++) {
                if (sw.getBlockEntity(new BlockPos(200, y, 120)) instanceof DimensionalDoorBlockEntity d && d.doorType() == DoorType.EN_FAMILY_DOOR) {
                    en = d;
                }
            }
        }
        DoorService.End enEnd = en == null ? null : DoorService.end(sw, en.getBlockPos());
        s.check("en: still linked after restart", enEnd != null && en.linkId() != null && DoorService.partner(enEnd) != null, "");
        s.finish();
    }

    private static void save(DoorQa.Script s) {
        s.server.saveEverything(true, true, true);
        s.finish();
    }

    // ------------------------------------------------------------ shared

    /** Open, check the portals, send an item through, close. */
    private static void gateCycle(DoorQa.Script s, String label, DoorService.End a, DoorService.End b, Runnable then) {
        ServerLevel from = a.level();
        GateCoreBlockEntity gate = (GateCoreBlockEntity) a.anchor();
        DoorService.use(from, a.pos(), s.stranger, false);
        s.check(label + ": opens", gate.isPassable(), String.valueOf(gate.phase()));
        s.check(label + ": leaves stop colliding once open", gate.layout().opening().stream()
                .allMatch(p -> from.getBlockState(p).getValue(GateLeafBlock.OPEN)), "");
        portalPair(s, label, a, b);
        // Stand in for a player at the gate. Immersive Portals holds an entity at the portal until the far side's chunk is
        // loaded, and a player looking through loads it. The Nether door test force-loads its far door the same way.
        b.level().setChunkForced(b.pos().getX() >> 4, b.pos().getZ() >> 4, true);
        s.waitFor(label + ": far side loads", 200, () -> b.level().areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(b.pos())), farLoaded -> {
            s.check(label + ": far side loads for the crossing", farLoaded, "");
            Direction f = gate.facing();
            Vec3 start = Vec3.atBottomCenterOf(gate.layout().cell(gate.layout().minK(), 1)).add(Vec3.atLowerCornerOf(f.getOpposite().getNormal()).scale(1.5));
            ItemEntity item = new ItemEntity(from, start.x, start.y + 0.1, start.z, new ItemStack(Items.SLIME_BALL));
            item.setNeverPickUp();
            item.setUnlimitedLifetime();
            from.addFreshEntity(item);
            for (int i = 0; i < 40; i++) {
                s.after(label + ": push", 1, () -> {
                    if (item.isAlive() && item.level() == from) {
                        item.setDeltaMovement(f.getStepX() * 0.15, item.getDeltaMovement().y, f.getStepZ() * 0.15);
                    }
                });
            }
            s.after(label + ": crossing result", 10, () -> {
                List<ItemEntity> arrived = b.level().getEntitiesOfClass(ItemEntity.class, new AABB(b.pos()).inflate(6), e -> e.getItem().is(Items.SLIME_BALL));
                List<ItemEntity> left = from.getEntitiesOfClass(ItemEntity.class, new AABB(a.pos()).inflate(6), e -> e.getItem().is(Items.SLIME_BALL));
                s.check(label + ": an entity walking in arrives at the far gate", arrived.size() == 1 && left.isEmpty(),
                        arrived.size() + " arrived / " + left.size() + " left" + (left.isEmpty() ? "" : " at " + left.get(0).position()
                                + " motion " + left.get(0).getDeltaMovement()) + " start " + start + " aperture " + a.aperture()
                                + " phase " + gate.phase() + " portals " + count(a) + " open " + gate.layout().opening().stream()
                                .map(p -> from.getBlockState(p).getValue(GateLeafBlock.OPEN)).toList()
                                + " far " + fresh(b).anchor().phase() + " " + ((GateCoreBlockEntity) fresh(b).anchor()).layout().opening().stream()
                                .map(p -> b.level().getBlockState(p).toString().replace("dorohedoro:", "")).toList()
                                + " farFront " + b.level().getBlockState(b.pos().relative(b.facing().getOpposite()).above()));
                if (!arrived.isEmpty()) {
                    Vec3 arrive = Vec3.atLowerCornerOf(b.facing().getOpposite().getNormal());
                    Vec3 rel = arrived.get(0).position().subtract(b.aperture());
                    s.check(label + ": it arrives on the far gate's landing side", rel.dot(arrive) > 0, rel.toString());
                    arrived.forEach(ItemEntity::discard);
                }
                left.forEach(ItemEntity::discard);
                DoorService.use(from, a.pos(), s.stranger, false);
                // Queued here, not with the item step: steps run in the order they are added.
                s.after(label + ": closes", DoorAnchorBlockEntity.SWING_TICKS * 2 + 6, () -> closed(s, label, a, b, then));
            });
        });
    }

    private static void closed(DoorQa.Script s, String label, DoorService.End a, DoorService.End b, Runnable then) {
        ServerLevel from = a.level();
        GateCoreBlockEntity gate = (GateCoreBlockEntity) a.anchor();
        DoorAnchorBlockEntity farNow = fresh(b).anchor();
        s.check(label + ": both ends shut", gate.phase() == DoorAnchorBlockEntity.Phase.CLOSED
                && farNow.phase() == DoorAnchorBlockEntity.Phase.CLOSED, gate.phase() + " / " + farNow.phase());
        s.check(label + ": leaves collide again", gate.layout().opening().stream().noneMatch(p -> from.getBlockState(p).getValue(GateLeafBlock.OPEN)), "");
        s.check(label + ": no players near, so no portals left", count(a) == 0 && count(b) == 0, count(a) + " / " + count(b));
        then.run();
    }

    private static void checkExitGate(DoorQa.Script s, String label, DoorService.End a, DoorService.End b, ResourceKey<Level> dim, Block landing) {
        GateCoreBlockEntity far = (GateCoreBlockEntity) b.anchor();
        s.check(label + ": exit is in " + dim.location().getPath(), b.level().dimension().equals(dim), b.level().dimension().location().toString());
        s.check(label + ": exit is one-to-one with the source", horizontal(b.pos(), a.pos()) <= GatePlacement.SEARCH_RADIUS + 1,
                a.pos().toShortString() + " -> " + b.pos().toShortString());
        s.check(label + ": exit gate is formed, with frame and leaves", far.formed() && far.isIntact(b.level()), "");
        s.check(label + ": exit faces back toward the traveller", far.facing() == a.facing().getOpposite(), far.facing().toString());
        s.check(label + ": exit core and frame are marked generated", b.level().getBlockState(b.pos()).getValue(GateCoreBlock.EXIT)
                && far.layout().frame().stream().allMatch(p -> b.level().getBlockState(p).getValue(GateFrameBlock.GENERATED)), "");
        BlockPos landingPos = b.pos().relative(far.facing().getOpposite(), 2).below();
        BlockState ground = b.level().getBlockState(landingPos);
        s.check(label + ": landing is solid " + landing.getDescriptionId(), ground.is(landing), ground.toString());
        boolean nether = false;
        for (BlockPos p : BlockPos.betweenClosed(b.pos().offset(-5, -1, -5), b.pos().offset(5, 6, 5))) {
            BlockState st = b.level().getBlockState(p);
            nether |= st.is(Blocks.OBSIDIAN) || st.is(Blocks.NETHER_PORTAL) || st.is(Blocks.CRYING_OBSIDIAN);
        }
        s.check(label + ": nothing that looks like a Nether portal", !nether, "");
    }

    private static void portalPair(DoorQa.Script s, String label, DoorService.End a, DoorService.End b) {
        DoorPortal pa = a.anchor().portalId() == null ? null : a.level().getEntity(a.anchor().portalId()) instanceof DoorPortal p ? p : null;
        DoorPortal pb = b.anchor().portalId() == null ? null : b.level().getEntity(b.anchor().portalId()) instanceof DoorPortal p ? p : null;
        s.check(label + ": one portal on each side", pa != null && pb != null && count(a) == 1 && count(b) == 1, count(a) + " / " + count(b)
                + " ids " + a.anchor().portalId() + " / " + b.anchor().portalId() + " found " + (pa == null ? "-" : pa.position() + " " + pa.getBoundingBox())
                + " / " + (pb == null ? "-" : pb.position()) + " near a " + a.level().getEntitiesOfClass(DoorPortal.class, new AABB(a.pos()).inflate(16)).stream()
                .map(p -> p.position() + " " + p.getBoundingBox()).toList() + " threshold " + a.anchor().threshold()
                + " entityTicking " + a.level().isPositionEntityTicking(a.pos()) + " blockTicking " + a.level().shouldTickBlocksAt(a.pos())
                + " entitiesLoaded " + a.level().areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(a.pos()))
                + " forced " + a.level().getForcedChunks().contains(net.minecraft.world.level.ChunkPos.asLong(a.pos())));
        if (pa == null || pb == null) {
            return;
        }
        Vec3 ca = a.aperture(), cb = b.aperture();
        s.check(label + ": portal sits in the opening's far face", pa.getOriginPos().distanceTo(ca) < 1e-6, pa.getOriginPos() + " vs " + ca);
        s.check(label + ": portal size matches the opening", Math.abs(pa.getWidth() - a.anchor().apertureWidth()) < 1e-9
                && Math.abs(pa.getHeight() - a.anchor().apertureHeight()) < 1e-9, pa.getWidth() + " x " + pa.getHeight());
        s.check(label + ": portals map opening to opening and back", pa.transformPoint(ca).distanceTo(cb) < 1e-6
                && pb.transformPoint(cb).distanceTo(ca) < 1e-6, "");
        Vec3 walk = pa.transformLocalVec(Vec3.atLowerCornerOf(a.facing().getNormal()));
        s.check(label + ": walking in continues out of the exit", walk.distanceTo(Vec3.atLowerCornerOf(b.facing().getOpposite().getNormal())) < 1e-6, walk.toString());
        s.check(label + ": no block interaction through the portal", !pa.isInteractable() && !pb.isInteractable(), "");
        s.check(label + ": open door lets entities through", pa.canTeleportEntity(s.stranger), "");
    }

    private static void drops(DoorQa.Script s, String label, ServerLevel exitLevel, BlockPos exitFrame, ServerLevel srcLevel, BlockPos srcFrame,
                              net.minecraft.world.item.Item frameItem) {
        ItemStack pick = new ItemStack(Items.NETHERITE_PICKAXE);
        List<ItemStack> exitDrops = Block.getDrops(exitLevel.getBlockState(exitFrame), exitLevel, exitFrame, null, s.owner, pick);
        List<ItemStack> srcDrops = Block.getDrops(srcLevel.getBlockState(srcFrame), srcLevel, srcFrame, null, s.owner, pick);
        s.check(label + ": generated exit frame drops nothing", exitDrops.isEmpty(), exitLevel.getBlockState(exitFrame) + " " + exitDrops);
        s.check(label + ": a frame the player built drops itself", srcDrops.size() == 1 && srcDrops.get(0).is(frameItem), srcDrops.toString());
    }

    /**
     * The same end, looked up again. A far end's chunk can unload and reload between steps, which replaces its block
     * entity, so a test must not keep the old object.
     */
    private static DoorService.End fresh(DoorService.End end) {
        end.level().getChunk(end.pos());
        DoorService.End again = DoorService.end(end.level(), end.pos());
        return again == null ? end : again;
    }

    private static int count(DoorService.End end) {
        return end.level().getEntitiesOfClass(DoorPortal.class, end.anchor().threshold().inflate(3)).size();
    }

    private static double horizontal(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static GateCoreBlockEntity core(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof GateCoreBlockEntity c ? c : null;
    }

    /** A cleared stone pad at the surface near (x, z), force-loaded. Returns the cell above its centre. */
    private static BlockPos pad(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4); // The heightmap of an unloaded chunk reads as the bottom of the world.
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos centre = new BlockPos(x, y, z);
        level.setChunkForced(x >> 4, z >> 4, true);
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-4, -1, -4), centre.offset(4, 7, 4))) {
            level.setBlock(p, p.getY() == centre.getY() - 1 ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
        }
        return centre;
    }

    /** Builds a gate frame and core on a pad, as a player would, without forming it. Returns the core position. */
    private static BlockPos site(ServerLevel level, int x, int z, DoorType type, Direction facing, int minK, boolean unused) {
        BlockPos core = pad(level, x, z);
        GateLayout layout = GateLayout.of(core, facing, type, minK);
        BlockState frame = GateFrames.frameBlock(type).defaultBlockState();
        for (BlockPos p : layout.frame()) {
            level.setBlock(p, frame, 3);
        }
        Block coreBlock = type == DoorType.DEVIL_GATE ? ModDoors.INFERNAL_DOOR_CORE.get() : ModDoors.ARTIFICIAL_DOOR_CORE.get();
        level.setBlock(core, coreBlock.defaultBlockState().setValue(GateCoreBlock.FACING, facing), 3);
        // The frame's bottom row is a one-block sill. Raise the approach to it, as a builder would.
        for (int k = minK - 1; k <= minK + layout.width(); k++) {
            for (int d = 1; d <= 3; d++) {
                level.setBlock(layout.cell(k, 0).relative(facing.getOpposite(), d), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
            }
        }
        return core;
    }
}
