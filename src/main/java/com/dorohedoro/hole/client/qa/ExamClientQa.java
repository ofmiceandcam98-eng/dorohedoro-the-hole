package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.devil.ChurchFruitBlock;
import com.dorohedoro.hole.devil.DevilContent;
import com.dorohedoro.hole.devil.GiantBatEntity;
import com.dorohedoro.hole.worldgen.RealmBiomes;
import com.dorohedoro.hole.worldgen.hell.HellExamGrounds;
import com.dorohedoro.hole.worldgen.hell.HellLandmarkStructure;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Real-client photographs of the Devil Exam ({@code -Pqa_mode=exam}): a natural exam grounds from outside and in every
 * room, the roost and its bats, the fruit, the training suit standing and walking, a bat on a back, each step of the
 * horns and tail, and the items. The bat's flight has the walk check ({@code -Pqa_mode=walk -Pqa_walk=giant_bat}).
 * Delete runs/qaclient/saves first.
 */
final class ExamClientQa {
    private ExamClientQa() {}

    /** One picture: set the scene (server, then client), give it time to load, and take it. */
    private record Frame(String name, int hold, Consumer<ServerPlayer> scene, Consumer<Minecraft> view) {}

    private static final List<Frame> FRAMES = new ArrayList<>();
    private static BlockPos at;
    private static volatile boolean ready;
    private static int index = -1, since;

    static void script(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            mc.options.hideGui = true;
            command(mc, "gamemode spectator @a");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "gamerule keepInventory true");
        } else if (t == 60) server.execute(() -> {
            try {
                find(server);
            } catch (Exception e) {
                log("FAIL exam_grounds_found: " + e);
            }
            ready = true;
        });
        if (t < 80 || !ready) return;
        if (at == null) {
            log("exam tour stopped: no grounds");
            mc.stop();
            ready = false;
            return;
        }
        if (index < 0) {
            frames();
            next(mc, server);
        } else if (++since == FRAMES.get(index).hold) {
            shot(mc, "exam-" + String.format(Locale.ROOT, "%02d", index) + "-" + FRAMES.get(index).name);
        } else if (since == FRAMES.get(index).hold + 6) next(mc, server);
    }

    private static void next(Minecraft mc, MinecraftServer server) {
        since = 0;
        mc.options.keyUp.setDown(false);
        if (++index >= FRAMES.size()) {
            log("exam tour complete, quitting");
            ready = false;
            mc.stop();
            return;
        }
        Frame f = FRAMES.get(index);
        server.execute(() -> f.scene.accept(server.getPlayerList().getPlayers().getFirst()));
        f.view.accept(mc);
    }

    private static void find(MinecraftServer server) {
        ServerLevel hell = server.getLevel(RealmBiomes.HELL);
        var holder = hell.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(HellLandmarkStructure.EXAM_KEY);
        var near = hell.getChunkSource().getGenerator().findNearestMapStructure(hell, HolderSet.direct(holder), new BlockPos(0, 80, 0), 100, false);
        if (near == null) {
            log("FAIL exam_grounds_found: none");
            return;
        }
        ChunkPos chunk = new ChunkPos(near.getFirst());
        var piece = (HellLandmarkStructure.Piece) hell.getChunk(chunk.x, chunk.z).getStartForStructure(holder.value()).getPieces().getFirst();
        for (int x = piece.x0() - 48 >> 4; x <= piece.x0() + 104 >> 4; x++) for (int z = piece.z0() - 64 >> 4; z <= piece.z0() + 104 >> 4; z++) hell.getChunk(x, z);
        at = new BlockPos(piece.x0(), piece.floorY(), piece.z0());
        log("PASS exam_grounds_found: " + at.toShortString());
    }

    // ---------------------------------------------------------------- the pictures

    private static void frames() {
        view("front", 200, 27.5, 14, -34, 0, 8);
        view("front-corner", 160, -24, 30, -24, -45, 18);
        view("back-corner", 160, 82, 44, 84, 135, 20);
        view("above", 120, 28, 86, -6, 0, 60);
        view("gate", 80, 27.5, 1, -7, 0, -6);
        view("yard", 80, 23, 5, 1.5, 25, 22);
        view("notices", 60, 34.5, 1.2, 2.2, 0, 0);
        view("gate-out", 60, 27.5, 1.2, 11, 180, 0);
        view("steel-front", 80, 23.5, 4, 5.5, -43, -20);
        view("dormitory", 80, 40, 1.5, 9, -90, 8);
        view("graves", 80, 10, 3, 26, 40, 25);
        view("graves-edge", 80, -10, 9, 20, -42, 22);
        view("nave", 80, 39.5, 1.5, 24, 0, 4);
        view("nave-ceiling", 60, 33, 9, 36, -155, 8);
        view("stairs", 60, 34, 11, 45, -90, -10);
        view("exam-hall", 80, 39.5, 23, 38, 180, 15);
        view("terrace", 80, 39.5, 43, 28.5, 0, 12);
        view("terrace-tree", 60, 37.2, 41, 33.2, 128, -18);
        view("fruit", 40, 37.4, 42.2, 33.4, 140, -20);
        view("terrace-view", 80, 47, 47, 47, 140, 30);
        view("roost", 80, 11.5, 1.5, 27, -40, -8);
        view("roost-bat", 60, 17.6, 3.2, 32.4, 132, -12);
        frame("roost-bat-asleep", 60, p -> bats(p, "Sleep"), 18.4, 3.4, 36.8, 50, -14, CameraType.FIRST_PERSON, 50);

        // The suit, worn by the player, in the yard's light.
        frame("suit-front", 80, p -> suit(p, true), 27.5, 1, 14, 180, 5, CameraType.THIRD_PERSON_FRONT, 70);
        look("suit-back", 40, p -> {}, CameraType.THIRD_PERSON_BACK, 70, false);
        frame("suit-walk-a", 14, p -> {}, 27.5, 1, 18, 180, 5, CameraType.THIRD_PERSON_BACK, 70, true);
        frame("suit-walk-b", 18, p -> {}, 27.5, 1, 18, 180, 5, CameraType.THIRD_PERSON_FRONT, 70, true);
        frame("suit-walk-c", 22, p -> {}, 27.5, 1, 18, 180, 5, CameraType.THIRD_PERSON_FRONT, 70, true);
        look("suit-first-person", 40, p -> {}, CameraType.FIRST_PERSON, 70, false);

        // The bat on a back, standing and walking.
        frame("carry-back", 50, ExamClientQa::carry, 27.5, 1, 14, 180, 5, CameraType.THIRD_PERSON_BACK, 70);
        look("carry-front", 40, p -> {}, CameraType.THIRD_PERSON_FRONT, 70, false);
        frame("carry-walk", 16, p -> {}, 27.5, 1, 18, 180, 5, CameraType.THIRD_PERSON_BACK, 70, true);

        // Horns and tail, a step at a time.
        for (int step = 1; step <= 5; step++) {
            int days = step * 2;
            boolean last = step == 5;
            frame("growth-" + step + "-front", 50, p -> {
                drop(p);
                suit(p, false);
                run(p, "devilexam stage @p clean");
                if (last) run(p, "devilexam stage @p devil");
                else run(p, "devilexam days @p " + days);
            }, 27.5, 1, 14, 180, 0, CameraType.THIRD_PERSON_FRONT, 40);
            look("growth-" + step + "-back", 30, p -> {}, CameraType.THIRD_PERSON_BACK, 40, false);
        }
        frame("devil-walk", 16, p -> {}, 27.5, 1, 18, 180, 5, CameraType.THIRD_PERSON_BACK, 60, true);
        look("devil-suit-front", 40, p -> suit(p, true), CameraType.THIRD_PERSON_FRONT, 50, false);

        // The items in the hotbar and the hand.
        frame("items", 60, p -> {
            suit(p, false);
            var inv = p.getInventory();
            inv.clearContent();
            int i = 0;
            for (var piece : DevilContent.SUIT) inv.setItem(i++, new ItemStack(piece.get()));
            inv.setItem(i++, new ItemStack(DevilContent.CHURCH_FRUIT.get(), 5));
            inv.setItem(i++, new ItemStack(DevilContent.DEVIL_MEAT.get(), 5));
            inv.setItem(i++, new ItemStack(DevilContent.CERTIFICATE.get()));
            inv.setItem(i, new ItemStack(DevilContent.GIANT_BAT_SPAWN_EGG.get()));
        }, 27.5, 1, 14, 180, 5, CameraType.FIRST_PERSON, 70);
        Frame items = FRAMES.removeLast();
        FRAMES.add(new Frame(items.name, items.hold, items.scene, mc -> {
            items.view.accept(mc);
            mc.options.hideGui = false;
            mc.player.getInventory().selected = 4;
        }));
    }

    /** A spectator's picture from this place in the grounds. */
    private static void view(String name, int hold, double x, double y, double z, float yaw, float pitch) {
        FRAMES.add(new Frame(name, hold, p -> {
            p.setGameMode(GameType.SPECTATOR);
            go(p, x, y, z, yaw, pitch);
        }, mc -> camera(mc, CameraType.FIRST_PERSON, 70)));
    }

    /** A picture of the player's own body here. */
    private static void frame(String name, int hold, Consumer<ServerPlayer> scene, double x, double y, double z, float yaw, float pitch, CameraType type, int fov) {
        frame(name, hold, scene, x, y, z, yaw, pitch, type, fov, false);
    }

    private static void frame(String name, int hold, Consumer<ServerPlayer> scene, double x, double y, double z, float yaw, float pitch, CameraType type, int fov, boolean walk) {
        FRAMES.add(new Frame(name, hold, p -> {
            boolean bat = GiantBatEntity.carriedBy(p) != null;
            p.setGameMode(name.startsWith("roost") ? GameType.SPECTATOR : GameType.CREATIVE);
            if (!bat) go(p, x, y, z, yaw, pitch);
            scene.accept(p);
        }, mc -> {
            camera(mc, type, fov);
            mc.options.keyUp.setDown(walk);
        }));
    }

    /** The same body from another side, without moving it. */
    private static void look(String name, int hold, Consumer<ServerPlayer> scene, CameraType type, int fov, boolean walk) {
        FRAMES.add(new Frame(name, hold, scene, mc -> {
            camera(mc, type, fov);
            mc.options.keyUp.setDown(walk);
        }));
    }

    private static void camera(Minecraft mc, CameraType type, int fov) {
        mc.options.setCameraType(type);
        mc.options.fov().set(fov);
    }

    private static void go(ServerPlayer p, double x, double y, double z, float yaw, float pitch) {
        p.teleportTo(p.server.getLevel(RealmBiomes.HELL), at.getX() + x, at.getY() + y, at.getZ() + z, yaw, pitch);
    }

    private static void run(ServerPlayer p, String command) {
        p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack(), command.replace("@p", p.getScoreboardName()));
    }

    private static void suit(ServerPlayer p, boolean on) {
        for (var piece : DevilContent.SUIT) p.setItemSlot(piece.get().getEquipmentSlot(), on ? new ItemStack(piece.get()) : ItemStack.EMPTY);
    }

    private static List<GiantBatEntity> bats(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(GiantBatEntity.class, new AABB(Vec(at), Vec(at.offset(HellExamGrounds.SIZE, HellExamGrounds.HEIGHT, HellExamGrounds.SIZE))));
    }

    private static net.minecraft.world.phys.Vec3 Vec(BlockPos b) {
        return net.minecraft.world.phys.Vec3.atLowerCornerOf(b);
    }

    /** Puts a value into every bat's saved state: how long it sleeps, say. */
    private static void bats(ServerPlayer p, String key) {
        List<GiantBatEntity> bats = bats(p);
        log((bats.size() == HellExamGrounds.PERCHES.size() ? "PASS" : "FAIL") + " exam_bats: " + bats.size() + " in the roost");
        for (GiantBatEntity b : bats) {
            var tag = b.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            tag.putInt(key, 6000);
            b.load(tag);
        }
        int ripe = 0;
        for (BlockPos f : HellExamGrounds.FRUITS) {
            var s = p.serverLevel().getBlockState(at.offset(f));
            if (s.is(DevilContent.CHURCH_FRUIT_BLOCK.get()) && s.getValue(ChurchFruitBlock.AGE) == ChurchFruitBlock.RIPE) ripe++;
        }
        log("exam fruit: " + ripe + " ripe");
    }

    /** A new bat straight onto this player's back. */
    private static void carry(ServerPlayer p) {
        GiantBatEntity bat = DevilContent.GIANT_BAT.get().create(p.serverLevel());
        bat.moveTo(p.position());
        p.serverLevel().addFreshEntity(bat);
        bat.startRiding(p, true);
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetPassengersPacket(p));
    }

    private static void drop(ServerPlayer p) {
        GiantBatEntity bat = GiantBatEntity.carriedBy(p);
        if (bat != null) bat.discard();
    }
}
