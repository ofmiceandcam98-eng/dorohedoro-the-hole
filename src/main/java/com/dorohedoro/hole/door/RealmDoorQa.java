package com.dorohedoro.hole.door;

import com.dorohedoro.hole.portal.HellDoorLinks;
import com.dorohedoro.hole.portal.PortalCoreBlockEntity;
import com.dorohedoro.hole.portal.PortalKind;
import com.dorohedoro.hole.portal.PortalService;
import com.dorohedoro.hole.portal.PortalSurfaceBlock;
import com.dorohedoro.hole.portal.RealmDoors;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.worldgen.RealmBiomes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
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
 * The part of {@link DoorQa} that covers the realm doors, run on the same dedicated server after the Nether Door: the
 * Sorcerers' World Door and the Hell Gate Door from the Hole, the Devil Church's Hell Door from the Sorcerers' World,
 * an old frame gate saved in a world turning into a pair of joined doors, and a frame activated today taking a door.
 * Each door is opened the way a player opens it, links on first use, shows a portal on both sides, and a real item
 * entity is pushed through.
 */
final class RealmDoorQa {
    private RealmDoorQa() {}

    private static final int[][] SITES = {{64, 24}, {-60, 40}, {20, -60}, {-60, -60}};
    private static final int[] SW_SITE = {200, 120};

    /** Force-loads every test site and waits until each is entity-ticking, so block entities and portals tick. */
    static void start(DoorQa.Script s) {
        ServerLevel hole = s.server.overworld();
        ServerLevel sw = s.server.getLevel(RealmBiomes.SORCERERS_WORLD);
        ServerLevel hell = s.server.getLevel(RealmBiomes.HELL);
        s.check("Sorcerers' World and Hell are loaded", sw != null && hell != null, "");
        if (sw == null || hell == null) {
            save(s);
            return;
        }
        List<Site> sites = new java.util.ArrayList<>();
        for (int[] xz : SITES) {
            sites.add(new Site(hole, xz[0], xz[1]));
            sites.add(new Site(sw, xz[0], xz[1]));
        }
        sites.add(new Site(sw, SW_SITE[0], SW_SITE[1]));
        sites.add(new Site(hell, SW_SITE[0], SW_SITE[1]));
        sites.add(new Site(hell, SITES[1][0], SITES[1][1]));
        for (Site site : sites) {
            site.level.setChunkForced(site.x >> 4, site.z >> 4, true);
        }
        s.waitFor("realm test sites load", 1200, () -> sites.stream().allMatch(Site::ready), ok -> {
            s.check("realm door test sites load with their entities", ok, "");
            sorcerers(s);
        });
    }

    private record Site(ServerLevel level, int x, int z) {
        boolean ready() {
            BlockPos p = new BlockPos(x, 64, z);
            return level.areEntitiesLoaded(ChunkPos.asLong(p)) && level.isPositionEntityTicking(p);
        }
    }

    // ------------------------------------------------------------ doors from the Hole

    static void sorcerers(DoorQa.Script s) {
        ServerLevel hole = s.server.overworld();
        BlockPos lower = door(hole, SITES[0][0], SITES[0][1], RealmDoors.SORCERERS_DOOR.get(), Direction.SOUTH, false);
        firstUse(s, "sorcerers", hole, lower, RealmBiomes.SORCERERS_WORLD, () -> hellFromHole(s));
    }

    static void hellFromHole(DoorQa.Script s) {
        ServerLevel hole = s.server.overworld();
        BlockPos lower = door(hole, SITES[1][0], SITES[1][1], RealmDoors.HELL_DOOR.get(), Direction.EAST, false);
        firstUse(s, "hell", hole, lower, RealmBiomes.HELL, () -> devilChurch(s));
    }

    /** A Hell Door in the Sorcerers' World opens onto Hell; its Hell end leads back, even after the first end is remade. */
    static void devilChurch(DoorQa.Script s) {
        ServerLevel sw = s.server.getLevel(RealmBiomes.SORCERERS_WORLD);
        // As worlds made before 2026-12-18 have it: facing NORTH, its entry side (south) walled in, the room to the north.
        BlockPos lower = door(sw, SW_SITE[0], SW_SITE[1], RealmDoors.HELL_DOOR.get(), Direction.NORTH, true);
        sw.setBlock(lower.south(), Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 3);
        sw.setBlock(lower.south().above(), Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 3);
        sw.setBlock(lower.north(), Blocks.AIR.defaultBlockState(), 3);
        sw.setBlock(lower.north().above(), Blocks.AIR.defaultBlockState(), 3);
        firstUse(s, "church", sw, lower, RealmBiomes.HELL, () -> {
            s.check("church: a door facing its wall turns to face the room when it links",
                    sw.getBlockState(lower).getValue(DoorBlock.FACING) == Direction.SOUTH
                            && sw.getBlockState(lower.above()).getValue(DoorBlock.FACING) == Direction.SOUTH,
                    String.valueOf(sw.getBlockState(lower).getValue(DoorBlock.FACING)));
            DoorService.End a = DoorService.end(sw, lower);
            DoorService.End b = a == null ? null : DoorService.partner(a);
            if (b == null) {
                s.fail("church: Hell end exists", "");
                oldGate(s);
                return;
            }
            s.check("church: its Hell end is marked to lead back to the Sorcerers' World",
                    HellDoorLinks.get(b.level()).leadsToSorcerers(b.pos()), b.pos().toShortString());
            // Break the Sorcerers' World end: the Hell end is left unlinked. Opening it again reaches the Sorcerers' World.
            sw.destroyBlock(lower, false);
            DoorService.End hellEnd = fresh(b);
            s.check("church: breaking one end unlinks the other", hellEnd.anchor().linkId() == null, String.valueOf(hellEnd.anchor().linkId()));
            DoorService.use(hellEnd.level(), hellEnd.pos(), s.stranger, false);
            s.waitFor("church: Hell end relinks", 300, () -> fresh(hellEnd).anchor().linkId() != null, ok -> {
                DoorService.End back = ok ? DoorService.partner(fresh(hellEnd)) : null;
                s.check("church: the Hell end opens onto the Sorcerers' World again", back != null
                        && back.level().dimension().equals(RealmBiomes.SORCERERS_WORLD), back == null ? "none" : back.level().dimension().location().toString());
                DoorService.use(hellEnd.level(), hellEnd.pos(), s.stranger, false);
                s.after("church: closes", DoorAnchorBlockEntity.SWING_TICKS * 2 + 6, () -> oldGate(s));
            });
        });
    }

    /** Opens an unlinked door for the first time, then checks the link, the portals, a crossing and closing. */
    private static void firstUse(DoorQa.Script s, String label, ServerLevel level, BlockPos lower, ResourceKey<Level> expected, Runnable then) {
        DimensionalDoorBlockEntity door = level.getBlockEntity(lower) instanceof DimensionalDoorBlockEntity d ? d : null;
        s.check(label + ": the realm door has a seamless door block entity", door != null, level.getBlockState(lower).toString());
        if (door == null) {
            then.run();
            return;
        }
        s.markTicks();
        DoorService.use(level, lower, s.stranger, false);
        s.waitFor(label + ": first open links and opens", 300, door::isPassable, ok -> {
            s.check(label + ": first open links and opens", ok, String.valueOf(door.phase()));
            s.check(label + ": linking does not stall the server (longest tick gap under 250 ms)", s.worstTickMs() < 250, s.worstTickMs() + " ms");
            DoorService.End a = DoorService.end(level, lower);
            DoorService.End b = a == null ? null : DoorService.partner(a);
            s.check(label + ": the far door is in " + expected.location().getPath(), b != null && b.level().dimension().equals(expected),
                    b == null ? "none" : b.level().dimension().location().toString());
            if (a == null || b == null) {
                then.run();
                return;
            }
            s.check(label + ": one-to-one", horizontal(a.pos(), b.pos()) <= DoorPlacement.SEARCH_RADIUS + 1, a.pos().toShortString() + " -> " + b.pos().toShortString());
            s.check(label + ": the far door is the same kind of door", b.level().getBlockState(b.pos()).is(level.getBlockState(lower).getBlock()), "");
            ItemStack pick = new ItemStack(Items.NETHERITE_PICKAXE);
            s.check(label + ": the far door drops nothing (no duplicate door)", Block.getDrops(b.level().getBlockState(b.pos()), b.level(), b.pos(),
                    b.anchor(), s.owner, pick).isEmpty(), "");
            BlockPos arrival = b.pos().relative(b.facing().getOpposite());
            boolean dry = b.level().getFluidState(arrival).isEmpty() && b.level().getFluidState(arrival.above()).isEmpty()
                    && b.level().getFluidState(arrival.relative(b.facing().getOpposite())).isEmpty();
            s.check(label + ": you step out onto dry, solid ground", dry && b.level().getBlockState(arrival.below())
                    .isFaceSturdy(b.level(), arrival.below(), Direction.UP), b.level().getBlockState(arrival.below()).toString());
            boolean portalLook = false;
            for (BlockPos p : BlockPos.betweenClosed(b.pos().offset(-5, -2, -5), b.pos().offset(5, 4, 5))) {
                BlockState st = b.level().getBlockState(p);
                portalLook |= st.is(Blocks.OBSIDIAN) || st.is(Blocks.CRYING_OBSIDIAN) || st.is(Blocks.NETHER_PORTAL);
            }
            s.check(label + ": nothing around the far door looks like a Nether portal", !portalLook, "");
            portals(s, label, a, b);
            cross(s, label, a, b, then);
        });
    }

    // ------------------------------------------------------------ old frame gates

    /**
     * A gate saved before frames became doors: an Artificial frame in the Hole, active and linked to a generated frame in
     * the Sorcerers' World with the old portal surface in both openings. The cores' ticker turns both into doors, joined.
     */
    static void oldGate(DoorQa.Script s) {
        ServerLevel hole = s.server.overworld();
        ServerLevel sw = s.server.getLevel(RealmBiomes.SORCERERS_WORLD);
        PortalService.Frame near = frame(hole, SITES[2][0], SITES[2][1], PortalKind.ARTIFICIAL, false, true);
        PortalService.Frame far = frame(sw, SITES[2][0], SITES[2][1], PortalKind.ARTIFICIAL, true, true);
        PortalCoreBlockEntity nearCore = (PortalCoreBlockEntity) hole.getBlockEntity(near.core());
        PortalCoreBlockEntity farCore = (PortalCoreBlockEntity) sw.getBlockEntity(far.core());
        nearCore.linkTo(farCore, sw.dimension().location());
        farCore.linkTo(nearCore, hole.dimension().location());
        s.check("old gate: fixture is an active, linked frame gate", nearCore.active() && farCore.active()
                && hole.getBlockState(near.at(1, 1)).is(ModBlocks.PORTAL_SURFACE.get()), "");
        BlockPos nearDoor = near.at(PortalKind.ARTIFICIAL.coreColumn, 1);
        BlockPos farDoor = far.at(PortalKind.ARTIFICIAL.coreColumn, 1);
        s.waitFor("old gate converts", 100, () -> !nearCore.active(), ok -> {
            s.check("old gate: the core converts it on its own", ok, "");
            s.check("old gate: a Sorcerers' Door stands in the Hole frame", hole.getBlockState(nearDoor).is(RealmDoors.SORCERERS_DOOR.get())
                    && hole.getBlockState(nearDoor.above()).is(RealmDoors.SORCERERS_DOOR.get()), hole.getBlockState(nearDoor).toString());
            s.check("old gate: a Sorcerers' Door stands in the far frame", sw.getBlockState(farDoor).is(RealmDoors.SORCERERS_DOOR.get()), sw.getBlockState(farDoor).toString());
            s.check("old gate: no portal surface is left", noSurface(hole, near) && noSurface(sw, far), "");
            s.check("old gate: the rest of the opening is walled with frame stone",
                    hole.getBlockState(near.at(2, 1)).is(ModBlocks.REINFORCED_DOOR_FRAME.get())
                            && hole.getBlockState(near.at(1, 3)).is(ModBlocks.REINFORCED_DOOR_FRAME.get())
                            && sw.getBlockState(far.at(2, 2)).is(ModBlocks.GENERATED_DOOR_FRAME.get()), "");
            DoorService.End a = DoorService.end(hole, nearDoor);
            DoorService.End b = a == null ? null : DoorService.partner(a);
            s.check("old gate: the two doors are joined to each other", b != null && b.level() == sw && b.pos().equals(farDoor),
                    b == null ? "none" : b.pos().toShortString());
            s.check("old gate: the far door drops nothing, the near one drops a door", sw.getBlockState(farDoor).getValue(DimensionalDoorBlock.EXIT)
                    && !hole.getBlockState(nearDoor).getValue(DimensionalDoorBlock.EXIT), "");
            if (a == null || b == null) {
                activateFrame(s);
                return;
            }
            DoorService.use(hole, nearDoor, s.stranger, false);
            s.check("old gate: it opens", a.anchor().isPassable(), String.valueOf(a.anchor().phase()));
            portals(s, "old gate", a, b);
            cross(s, "old gate", a, b, () -> activateFrame(s));
        });
    }

    /** A complete Devil frame built today, with the ritual tool: it takes a Hell Door, unlinked until opened. */
    static void activateFrame(DoorQa.Script s) {
        ServerLevel hole = s.server.overworld();
        PortalService.Frame frame = frame(hole, SITES[3][0], SITES[3][1], PortalKind.DEVIL, false, false);
        PortalService.activate(hole, frame.core(), PortalKind.DEVIL, s.owner);
        BlockPos door = frame.at(PortalKind.DEVIL.coreColumn, 1);
        s.check("activated frame: takes a Hell Door in the middle of the opening", hole.getBlockState(door).is(RealmDoors.HELL_DOOR.get()),
                hole.getBlockState(door).toString());
        s.check("activated frame: no portal surface is made", noSurface(hole, frame), "");
        s.check("activated frame: the door is unlinked until opened", DoorService.end(hole, door) != null
                && DoorService.end(hole, door).anchor().linkId() == null, "");
        s.report.addProperty("realm_sorcerers_door", door(hole, SITES[0][0], SITES[0][1]).toShortString());
        save(s);
    }

    // ------------------------------------------------------------ restart

    /** After a restart: the Sorcerers' Door and the converted old gate are still linked. */
    static void restart(DoorQa.Script s) {
        ServerLevel hole = s.server.overworld();
        BlockPos sorcerers = door(hole, SITES[0][0], SITES[0][1]);
        DoorService.End a = sorcerers == null ? null : DoorService.end(hole, sorcerers);
        s.check("sorcerers: still linked after restart", a != null && DoorService.partner(a) != null, String.valueOf(sorcerers));
        BlockPos old = door(hole, SITES[2][0], SITES[2][1]);
        DoorService.End o = old == null ? null : DoorService.end(hole, old);
        DoorService.End ob = o == null ? null : DoorService.partner(o);
        s.check("old gate: its doors are still joined after restart", ob != null && ob.level().dimension().equals(RealmBiomes.SORCERERS_WORLD),
                String.valueOf(old));
        s.finish();
    }

    private static void save(DoorQa.Script s) {
        s.server.saveEverything(true, true, true);
        s.finish();
    }

    // ------------------------------------------------------------ shared

    private static void portals(DoorQa.Script s, String label, DoorService.End a, DoorService.End b) {
        DoorPortal pa = portal(a), pb = portal(fresh(b));
        int expected = DoorService.roomBehind(a) && DoorService.roomBehind(fresh(b)) ? 2 : 1;
        s.check(label + ": " + (expected == 2 ? "a front and a back portal" : "one portal (no room behind a door)") + " on each side",
                pa != null && pb != null && count(a) == expected && count(fresh(b)) == expected, count(a) + " / " + count(fresh(b)));
        if (pa == null || pb == null) {
            return;
        }
        Vec3 ca = a.aperture(), cb = fresh(b).aperture();
        s.check(label + ": portals map doorway to doorway and back", pa.transformPoint(ca).distanceTo(cb) < 1e-6
                && pb.transformPoint(cb).distanceTo(ca) < 1e-6, "");
        Vec3 walk = pa.transformLocalVec(Vec3.atLowerCornerOf(a.facing().getNormal()));
        s.check(label + ": walking in continues out of the far door", walk.distanceTo(Vec3.atLowerCornerOf(fresh(b).facing().getOpposite().getNormal())) < 1e-6,
                walk.toString());
    }

    /** Pushes an item entity through the open door, then closes it and checks both ends shut and the link stays. */
    private static void cross(DoorQa.Script s, String label, DoorService.End a, DoorService.End b, Runnable then) {
        ServerLevel from = a.level();
        // Stand in for a player looking through, which keeps the far chunk loaded for Immersive Portals.
        b.level().setChunkForced(b.pos().getX() >> 4, b.pos().getZ() >> 4, true);
        s.waitFor(label + ": far side loads", 200, () -> b.level().areEntitiesLoaded(ChunkPos.asLong(b.pos())), farLoaded -> {
            Direction f = a.facing();
            Vec3 start = Vec3.atBottomCenterOf(a.pos()).add(Vec3.atLowerCornerOf(f.getOpposite().getNormal()).scale(1.5));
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
                s.check(label + ": an entity walking in arrives at the far door", arrived.size() == 1 && left.isEmpty(),
                        arrived.size() + " arrived / " + left.size() + " left" + (left.isEmpty() ? "" : " at " + left.get(0).position()));
                arrived.forEach(ItemEntity::discard);
                left.forEach(ItemEntity::discard);
                if (DoorService.roomBehind(a) && DoorService.roomBehind(fresh(b))) {
                    crossFromBehind(s, label, a, fresh(b), () -> close(s, label, a, b, then));
                } else {
                    close(s, label, a, b, then);
                }
            });
        });
    }

    /** Pushes an item into the open door from behind; it should come out behind the far door. */
    private static void crossFromBehind(DoorQa.Script s, String label, DoorService.End a, DoorService.End b, Runnable then) {
        ServerLevel from = a.level();
        Direction f = a.facing();
        Vec3 start = Vec3.atBottomCenterOf(a.pos()).add(Vec3.atLowerCornerOf(f.getNormal()).scale(1.5));
        ItemEntity item = new ItemEntity(from, start.x, start.y + 0.1, start.z, new ItemStack(Items.MAGMA_CREAM));
        item.setNeverPickUp();
        item.setUnlimitedLifetime();
        from.addFreshEntity(item);
        for (int i = 0; i < 40; i++) {
            s.after(label + ": push from behind", 1, () -> {
                if (item.isAlive() && item.level() == from) {
                    item.setDeltaMovement(-f.getStepX() * 0.15, item.getDeltaMovement().y, -f.getStepZ() * 0.15);
                }
            });
        }
        s.after(label + ": crossing from behind result", 10, () -> {
            List<ItemEntity> arrived = b.level().getEntitiesOfClass(ItemEntity.class, new AABB(b.pos()).inflate(6), e -> e.getItem().is(Items.MAGMA_CREAM));
            List<ItemEntity> left = from.getEntitiesOfClass(ItemEntity.class, new AABB(a.pos()).inflate(6), e -> e.getItem().is(Items.MAGMA_CREAM));
            Vec3 bf = Vec3.atLowerCornerOf(b.facing().getNormal());
            boolean behind = arrived.size() == 1 && arrived.get(0).position().subtract(Vec3.atCenterOf(b.pos())).dot(bf) > 0;
            s.check(label + ": an entity walking in from behind comes out behind the far door", behind && left.isEmpty(),
                    arrived.size() + " arrived" + (arrived.isEmpty() ? "" : " at " + arrived.get(0).position()) + " / " + left.size() + " left"
                            + (left.isEmpty() ? "" : " at " + left.get(0).position()));
            arrived.forEach(ItemEntity::discard);
            left.forEach(ItemEntity::discard);
            then.run();
        });
    }

    /** Closes the pair from the near side and checks both ends shut and stay linked. */
    private static void close(DoorQa.Script s, String label, DoorService.End a, DoorService.End b, Runnable then) {
        DoorService.use(a.level(), a.pos(), s.stranger, false);
        s.after(label + ": closes", DoorAnchorBlockEntity.SWING_TICKS * 2 + 6, () -> {
            DoorAnchorBlockEntity farNow = fresh(b).anchor();
            s.check(label + ": both ends shut", a.anchor().phase() == DoorAnchorBlockEntity.Phase.CLOSED
                    && farNow.phase() == DoorAnchorBlockEntity.Phase.CLOSED, a.anchor().phase() + " / " + farNow.phase());
            s.check(label + ": stays linked for the next trip", a.anchor().linkId() != null && a.anchor().linkId().equals(farNow.linkId()), "");
            then.run();
        });
    }

    private static DoorPortal portal(DoorService.End end) {
        return end.anchor().portalId() != null && end.level().getEntity(end.anchor().portalId()) instanceof DoorPortal p ? p : null;
    }

    private static int count(DoorService.End end) {
        return end.level().getEntitiesOfClass(DoorPortal.class, end.anchor().threshold().inflate(3)).size();
    }

    /** The same end, looked up again: a far chunk can reload between steps and replace its block entity. */
    private static DoorService.End fresh(DoorService.End end) {
        end.level().getChunk(end.pos());
        DoorService.End again = DoorService.end(end.level(), end.pos());
        return again == null ? end : again;
    }

    private static double horizontal(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static boolean noSurface(ServerLevel level, PortalService.Frame frame) {
        for (int x = 0; x < frame.kind().width; x++) {
            for (int y = 0; y < 5; y++) {
                if (level.getBlockState(frame.at(x, y)).getBlock() instanceof PortalSurfaceBlock) {
                    return false;
                }
            }
        }
        return true;
    }

    /** A cleared stone pad at the surface near (x, z). Returns the cell above its centre. */
    private static BlockPos pad(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        y = Math.min(Math.max(y, level.getSeaLevel() + 1), level.getMaxBuildHeight() - 12);
        BlockPos centre = new BlockPos(x, y, z);
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-4, -1, -4), centre.offset(4, 7, 4))) {
            level.setBlock(p, p.getY() == centre.getY() - 1 ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
        }
        return centre;
    }

    /** Places a realm door on a pad as worldgen does (no owner). Returns its lower half. */
    private static BlockPos door(ServerLevel level, int x, int z, Block block, Direction facing, boolean unused) {
        BlockPos lower = pad(level, x, z);
        BlockState state = block.defaultBlockState().setValue(DoorBlock.FACING, facing).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        level.setBlock(lower, state, 3);
        level.setBlock(lower.above(), state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
        return lower;
    }

    /** Finds the seamless door a test left near (x, z), or null. */
    private static BlockPos door(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        for (BlockPos p : BlockPos.betweenClosed(x - 3, level.getMinBuildHeight(), z - 3, x + 3, level.getMaxBuildHeight() - 1, z + 3)) {
            if (level.getBlockEntity(p) instanceof DimensionalDoorBlockEntity) {
                return p.immutable();
            }
        }
        return null;
    }

    /** Builds a frame gate on a pad along X, as the old gates were built, optionally with the old portal surface. */
    private static PortalService.Frame frame(ServerLevel level, int x, int z, PortalKind kind, boolean generated, boolean surface) {
        BlockPos core = pad(level, x, z);
        PortalService.Frame frame = new PortalService.Frame(core, Direction.Axis.X, kind, generated);
        for (int c = 0; c < kind.width; c++) {
            for (int y = 0; y < 5; y++) {
                boolean edge = y == 0 || y == 4 || c == 0 || c == kind.width - 1;
                BlockState state = c == kind.coreColumn && y == 0 ? (generated ? kind.generatedCore() : kind.core()).defaultBlockState()
                        : edge ? (generated ? kind.generatedFrame() : kind.frame()).defaultBlockState()
                        : surface ? ModBlocks.PORTAL_SURFACE.get().defaultBlockState().setValue(PortalSurfaceBlock.AXIS, Direction.Axis.X)
                        : Blocks.AIR.defaultBlockState();
                level.setBlock(frame.at(c, y), state, 3);
            }
        }
        return frame;
    }
}
