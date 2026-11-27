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
 * Real-client check of the craftable realm doors ({@code -Pqa_mode=realmdoors}): both doors stand in the Hole; walking
 * through the Sorcerers' World door must arrive at the same coordinates beside a newly made far door, walking back must
 * arrive at the original door (not a new one), and the Hell Gate Door must reach Hell. Delete runs/qaclient/saves first.
 */
final class RealmDoorsClientQa {
    private RealmDoorsClientQa() {}

    private static int bx, bz, my;

    static void script(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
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
        } else if (t == 220 && server != null) {
            server.execute(() -> {
                ServerPlayer p = player(server);
                boolean there = p.level().dimension().location().getPath().equals("sorcerers_world");
                BlockPos far = nearDoor((ServerLevel) p.level(), p.blockPosition(), RealmDoors.SORCERERS_DOOR.get());
                log((there ? "PASS" : "FAIL") + " sorcerers_door_travels: player in " + p.level().dimension().location() + " at " + p.blockPosition().toShortString());
                log((far != null && Math.abs(far.getX() - bx) <= 16 && Math.abs(far.getZ() - bz) <= 16 ? "PASS" : "FAIL")
                        + " far_door_made_at_same_coordinates: " + (far == null ? "none" : far.toShortString()) + " for a door at " + bx + ", " + bz);
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot() + 180F, 15F);
            });
        } else if (t == 260) shot(mc, "realm-door-far-side");
        else if (t == 270 && server != null) {
            server.execute(() -> {
                ServerPlayer p = player(server);
                BlockPos far = nearDoor((ServerLevel) p.level(), p.blockPosition(), RealmDoors.SORCERERS_DOOR.get());
                if (far != null) walkInto(server, (ServerLevel) p.level(), far);
            });
        } else if (t == 350 && server != null) {
            server.execute(() -> {
                ServerPlayer p = player(server);
                boolean home = p.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD);
                boolean same = home && Math.abs(p.getBlockX() - bx) <= 2 && Math.abs(p.getBlockZ() - bz) <= 2;
                log((same ? "PASS" : "FAIL") + " returns_through_the_same_door: player in " + p.level().dimension().location()
                        + " at " + p.blockPosition().toShortString() + ", original door at " + bx + ", " + (my + 1) + ", " + bz);
            });
        } else if (t == 360 && server != null) {
            server.execute(() -> walkInto(server, server.overworld(), new BlockPos(bx + 4, my + 1, bz)));
        } else if (t == 440 && server != null) {
            server.execute(() -> {
                ServerPlayer p = player(server);
                boolean hell = p.level().dimension().location().getPath().equals("hell");
                BlockPos far = nearDoor((ServerLevel) p.level(), p.blockPosition(), RealmDoors.HELL_DOOR.get());
                log((hell && far != null ? "PASS" : "FAIL") + " hell_door_travels: player in " + p.level().dimension().location()
                        + " at " + p.blockPosition().toShortString() + ", far door " + (far == null ? "none" : far.toShortString()));
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot() + 180F, 15F);
            });
        } else if (t == 480) shot(mc, "realm-door-hell-side");
        else if (t == 500) {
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

    /** Opens the door like a hand would, then puts the player in its doorway, facing through it. */
    private static void walkInto(MinecraftServer server, ServerLevel level, BlockPos lower) {
        var state = level.getBlockState(lower);
        if (!(state.getBlock() instanceof DoorBlock door)) {
            log("FAIL no door at " + lower.toShortString());
            return;
        }
        ServerPlayer p = player(server);
        door.setOpen(p, level, state, lower, true);
        Direction facing = state.getValue(DoorBlock.FACING);
        p.connection.teleport(lower.getX() + 0.5, lower.getY(), lower.getZ() + 0.5, facing.getOpposite().toYRot(), 0F);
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
