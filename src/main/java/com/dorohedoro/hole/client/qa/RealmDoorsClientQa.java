package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.portal.RealmDoors;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Real-client check of the craftable realm doors ({@code -Pqa_mode=realmdoors}): both doors stand in the Hole and link
 * to the other world; opening the Sorcerers' World door and walking through it must arrive at the same coordinates beside
 * the far door, walking back must arrive at the original door (not a new one), and the Hell Gate Door must reach Hell.
 * The doors are seamless: the player really walks (forward key held) through the open doorway. Delete
 * runs/qaclient/saves first.
 */
final class RealmDoorsClientQa {
    private RealmDoorsClientQa() {}

    private static int bx, bz, my;

    static void script(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        walkTick(mc, server, t);
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "weather clear");
            command(mc, "time set 6000");
            command(mc, "gamemode creative @a");
            mc.options.hideGui = true;
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            my = (int) Math.floor(ClientQa.home.y) + 20;
        } else if (t == 60 && server != null) {
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:polished_andesite", bx - 3, my, bz - 4, bx + 7, my, bz + 6));
            server.execute(() -> {
                ServerLevel hole = server.overworld();
                door(hole, new BlockPos(bx, my + 1, bz), RealmDoors.SORCERERS_DOOR.get(), false);
                door(hole, new BlockPos(bx + 4, my + 1, bz), RealmDoors.HELL_DOOR.get(), false);
                // Link both now, so the walks below find them linked; linking may wait for the far chunks.
                com.dorohedoro.hole.door.DoorService.attune(hole, new BlockPos(bx, my + 1, bz), null, false);
                com.dorohedoro.hole.door.DoorService.attune(hole, new BlockPos(bx + 4, my + 1, bz), null, false);
                ServerPlayer p = player(server);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                p.getInventory().setItem(0, new ItemStack(RealmDoors.SORCERERS_DOOR.get()));
                p.getInventory().setItem(1, new ItemStack(RealmDoors.HELL_DOOR.get()));
                var recipes = server.getRecipeManager();
                boolean sw = recipes.byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("dorohedoro", "sorcerers_door")).isPresent();
                boolean hell = recipes.byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("dorohedoro", "hell_door")).isPresent();
                log((sw && hell ? "PASS" : "FAIL") + " realm_door_recipes_loaded: sorcerers_door " + sw + ", hell_door " + hell);
            });
            command(mc, String.format(Locale.ROOT, "tp @a %.1f %d %.1f 180 10", bx + 2.5, my + 2, bz + 5.5));
        } else if (t == 110) shot(mc, "realm-doors-front");
        else if (t == 115) mc.options.hideGui = false;
        else if (t == 130) shot(mc, "realm-doors-icons");
        else if (t == 140 && server != null) {
            mc.options.hideGui = true;
            server.execute(() -> walkInto(server, server.overworld(), new BlockPos(bx, my + 1, bz)));
        } else if (t == 600 && server != null) {
            server.execute(() -> {
                ServerPlayer p = player(server);
                boolean there = p.level().dimension().location().getPath().equals("sorcerers_world");
                BlockPos far = nearDoor((ServerLevel) p.level(), p.blockPosition(), RealmDoors.SORCERERS_DOOR.get());
                log((there ? "PASS" : "FAIL") + " sorcerers_door_travels: player in " + p.level().dimension().location() + " at " + p.blockPosition().toShortString());
                log((far != null && Math.abs(far.getX() - bx) <= 16 && Math.abs(far.getZ() - bz) <= 16 ? "PASS" : "FAIL")
                        + " far_door_made_at_same_coordinates: " + (far == null ? "none" : far.toShortString()) + " for a door at " + bx + ", " + bz);
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot() + 180F, 15F);
            });
        } else if (t == 640) shot(mc, "realm-door-far-side");
        else if (t == 650 && server != null) {
            server.execute(() -> {
                ServerPlayer p = player(server);
                BlockPos far = nearDoor((ServerLevel) p.level(), p.blockPosition(), RealmDoors.SORCERERS_DOOR.get());
                if (far != null) walkInto(server, (ServerLevel) p.level(), far);
            });
        } else if (t == 850 && server != null) {
            server.execute(() -> {
                ServerPlayer p = player(server);
                boolean home = p.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD);
                boolean same = home && Math.abs(p.getBlockX() - bx) <= 2 && Math.abs(p.getBlockZ() - bz) <= 2;
                log((same ? "PASS" : "FAIL") + " returns_through_the_same_door: player in " + p.level().dimension().location()
                        + " at " + p.blockPosition().toShortString() + ", original door at " + bx + ", " + (my + 1) + ", " + bz);
            });
        } else if (t == 860 && server != null) {
            server.execute(() -> walkInto(server, server.overworld(), new BlockPos(bx + 4, my + 1, bz)));
        } else if (t == 1100 && server != null) {
            server.execute(() -> {
                ServerPlayer p = player(server);
                boolean hell = p.level().dimension().location().getPath().equals("hell");
                BlockPos far = nearDoor((ServerLevel) p.level(), p.blockPosition(), RealmDoors.HELL_DOOR.get());
                log((hell && far != null ? "PASS" : "FAIL") + " hell_door_travels: player in " + p.level().dimension().location()
                        + " at " + p.blockPosition().toShortString() + ", far door " + (far == null ? "none" : far.toShortString()));
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot() + 180F, 15F);
            });
        } else if (t == 1140) shot(mc, "realm-door-hell-side");
        else if (t == 1160 && server != null) {
            // Doors are walked through from both sides: back in the Hole, walk into the Sorcerers' World Door from behind.
            server.execute(() -> walkInto(server, server.overworld(), new BlockPos(bx, my + 1, bz), true));
        } else if (t == 1400 && server != null) {
            server.execute(() -> {
                ServerPlayer p = player(server);
                boolean there = p.level().dimension().location().getPath().equals("sorcerers_world");
                BlockPos far = there ? nearDoor((ServerLevel) p.level(), p.blockPosition(), RealmDoors.SORCERERS_DOOR.get()) : null;
                boolean behind = false;
                if (far != null) {
                    Direction ff = p.level().getBlockState(far).getValue(DoorBlock.FACING);
                    behind = p.position().subtract(net.minecraft.world.phys.Vec3.atCenterOf(far)).dot(net.minecraft.world.phys.Vec3.atLowerCornerOf(ff.getNormal())) > 0;
                }
                log((there && behind ? "PASS" : "FAIL") + " walks_in_from_behind: player in " + p.level().dimension().location()
                        + " at " + p.blockPosition().toShortString() + ", far door " + (far == null ? "none" : far.toShortString()) + ", came out behind it " + behind);
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot() + 180F, 15F);
            });
        } else if (t == 1440) shot(mc, "realm-door-from-behind");
        else if (t == 1460) {
            log("realm doors check complete, quitting");
            mc.stop();
        }
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void door(ServerLevel level, BlockPos lower, Block block, boolean open) {
        var state = block.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH).setValue(DoorBlock.OPEN, open)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        level.setBlock(lower, state, Block.UPDATE_ALL);
        level.setBlock(lower.above(), state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    /**
     * Opens the door the way a hand does (it links first if it has not yet), then stands the player two blocks in front
     * of it on the side it opens from, on foot, facing through the doorway. {@link #walk} then walks them through.
     */
    private static void walkInto(MinecraftServer server, ServerLevel level, BlockPos lower) {
        walkInto(server, level, lower, false);
    }

    /** As above; {@code fromBehind} stands the player behind the door instead, facing through it the other way. */
    private static void walkInto(MinecraftServer server, ServerLevel level, BlockPos lower, boolean fromBehind) {
        var state = level.getBlockState(lower);
        if (!(state.getBlock() instanceof DoorBlock)) {
            log("FAIL no door at " + lower.toShortString());
            return;
        }
        ServerPlayer p = player(server);
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
        Direction facing = state.getValue(DoorBlock.FACING);
        Direction walk = fromBehind ? facing.getOpposite() : facing;
        BlockPos stand = lower.relative(walk.getOpposite(), 2);
        p.teleportTo(level, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, walk.toYRot(), 0F);
        openDoor(level, lower, p);
        walkDoor = lower;
        walkStart = -1;
        walkFrom = null;
    }

    /** Opens the door unless it is open or still reaching for its far side (it may still be linking). */
    private static void openDoor(ServerLevel level, BlockPos lower, ServerPlayer p) {
        com.dorohedoro.hole.door.DoorService.End end = com.dorohedoro.hole.door.DoorService.end(level, lower);
        if (end != null && !end.anchor().isPassable() && !com.dorohedoro.hole.door.DoorService.isPending(level, lower)) {
            com.dorohedoro.hole.door.DoorService.use(level, lower, p, false);
        }
    }

    private static BlockPos walkDoor;
    private static int walkStart, walkLeft, afterCross;
    private static net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> walkFrom;
    private static final int WALK_MAX = 80;

    /**
     * Once the client sees the door open, holds the forward key for a moment so the player really walks through the
     * doorway. Until then it asks the door to open again every second: linking to new terrain can take a while.
     */
    private static void walkTick(Minecraft mc, MinecraftServer server, int t) {
        if (walkDoor == null || mc.level == null || server == null) return;
        if (walkStart < 0) walkStart = t;
        // Once walking, keep going as a player would: until the world changes (Immersive Portals holds you at the
        // doorway until the far side has reached the client, which can take a moment on a door's first trip), at most
        // WALK_MAX ticks, then a few steps more to clear the far doorway.
        if (walkFrom != null) {
            if (afterCross < 0 && !mc.level.dimension().equals(walkFrom)) afterCross = 8;
            boolean go = afterCross < 0 ? walkLeft-- > 0 : afterCross-- > 0;
            mc.options.keyUp.setDown(go);
            if (!go) {
                walkDoor = null;
                walkFrom = null;
            }
            return;
        }
        // Before walking: not while a screen is up (a dimension change shows one) or before the player stands at the door: input is ignored then.
        if (mc.screen != null || mc.player == null || mc.player.blockPosition().distSqr(walkDoor) > 16) {
            return;
        }
        var st = mc.level.getBlockState(walkDoor);
        if (st.hasProperty(DoorBlock.OPEN) && st.getValue(DoorBlock.OPEN)) {
            walkFrom = mc.level.dimension();
            afterCross = -1;
            walkLeft = WALK_MAX;
            mc.options.keyUp.setDown(true);
            return;
        }
        if (t - walkStart > 220) {
            log("FAIL door_opened_for_walk: the door at " + walkDoor.toShortString() + " never opened");
            walkDoor = null;
            return;
        }
        if ((t - walkStart) % 20 == 19) {
            BlockPos door = walkDoor;
            server.execute(() -> {
                ServerPlayer p = player(server);
                openDoor((ServerLevel) p.level(), door, p);
            });
        }
    }

    @Nullable
    private static BlockPos nearDoor(ServerLevel level, BlockPos near, Block block) {
        for (BlockPos p : BlockPos.betweenClosed(near.offset(-4, -3, -4), near.offset(4, 3, 4))) {
            var s = level.getBlockState(p);
            if (s.getBlock() == block && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) return p.immutable();
        }
        return null;
    }

}
