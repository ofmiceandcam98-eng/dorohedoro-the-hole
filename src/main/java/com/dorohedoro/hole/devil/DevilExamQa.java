package com.dorohedoro.hole.devil;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.character.CharacterAttachments;
import com.dorohedoro.hole.character.CharacterProfile;
import com.dorohedoro.hole.character.MagicType;
import com.dorohedoro.hole.devil.DevilRecord.Stage;
import com.dorohedoro.hole.entity.CastEntity;
import com.dorohedoro.hole.magic.SmokeAttachments;
import com.dorohedoro.hole.magic.SmokeEngine;
import com.dorohedoro.hole.magic.SmokeSkill;
import com.dorohedoro.hole.magic.SmokeState;
import com.dorohedoro.hole.progress.HoleAdvancements;
import com.dorohedoro.hole.registry.ModEntities;
import com.dorohedoro.hole.registry.ModItems;
import com.dorohedoro.hole.worldgen.RealmBiomes;
import com.dorohedoro.hole.worldgen.hell.HellExamGrounds;
import com.dorohedoro.hole.worldgen.hell.HellLandmarkStructure;
import com.dorohedoro.hole.worldgen.hell.HellStore;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/**
 * Headless test of the Devil Exam on a real dedicated server ({@code tools/exam-qa.sh}). Runs only with
 * {@code -Ddorohedoro.examqa=fresh} or {@code =restart}.
 *
 * <p>{@code fresh} finds a naturally generated exam grounds and Store, checks the grounds (the climb can be walked, the
 * bats hang, the fruit is there), then puts simulated players through the whole exam: refusals at the door, each stage,
 * failing by one cast, the ten-day clock against time skips, death, doors between worlds, logging out and idling, the
 * certificate, the devil form, and both ways of losing it. It leaves two players part way and stops the server.
 * {@code restart} loads the same world and checks that they are where they were.
 *
 * <p>The players are real {@code ServerPlayer}s on connections that lead nowhere, so logins, saves, clicks, blows and
 * ticks all go the ordinary way. The long clocks are set close to their ends by hand and left to run out by themselves.
 */
@EventBusSubscriber(modid = Dorohedoro.MOD_ID)
public final class DevilExamQa {
    private DevilExamQa() {}

    private static final String PROPERTY = "dorohedoro.examqa";
    private static Script script;

    @SubscribeEvent
    public static void started(ServerStartedEvent event) {
        String phase = System.getProperty(PROPERTY, "");
        if (phase.isEmpty() || phase.equals("none")) return;
        script = new Script(event.getServer(), phase);
        if (phase.equals("restart")) script.restart();
        else script.fresh();
    }

    @SubscribeEvent
    public static void ticked(ServerTickEvent.Post event) {
        if (script != null) script.tick();
    }

    private record Step(String name, BooleanSupplier done, int timeout) {}

    private static final class Script {
        final MinecraftServer server;
        final String phase;
        final Deque<Step> steps = new ArrayDeque<>();
        final JsonArray checks = new JsonArray();
        final Map<String, ServerPlayer> players = new HashMap<>();
        final Map<String, EmbeddedChannel> channels = new HashMap<>();
        /** Players who are away from the keyboard: their view does not move. */
        final Set<String> still = new HashSet<>();
        int failures, waited, tick;
        boolean over;
        ServerLevel hell;
        ExamSite site;
        HellLandmarkStructure.Piece store;
        CastEntity duston, chidaruma;
        GiantBatEntity bat;
        /** What one step leaves for a later one to compare with. */
        double before;
        int beforeTicks;

        Script(MinecraftServer server, String phase) {
            this.server = server;
            this.phase = phase;
        }

        // ---------------------------------------------------------------- the machine

        void run(String name, Runnable what) {
            steps.add(new Step(name, () -> {
                what.run();
                return true;
            }, 0));
        }

        void pause(int ticks) {
            steps.add(new Step("pause", new BooleanSupplier() {
                int left = ticks;

                @Override
                public boolean getAsBoolean() {
                    return left-- <= 0;
                }
            }, ticks + 5));
        }

        void until(String name, int timeout, BooleanSupplier done) {
            steps.add(new Step(name, done, timeout));
        }

        void tick() {
            if (over) return;
            tick++;
            for (var e : players.entrySet()) {
                ServerPlayer p = e.getValue();
                if (p.hasDisconnected()) continue;
                if (!still.contains(e.getKey())) p.setYRot(p.getYRot() + 1);
                // What a real client answers when it has arrived somewhere; until then the player cannot be hurt.
                if (p.isChangingDimension()) p.hasChangedDimension();
                p.doTick();
                p.connection.chunkSender.onChunkBatchReceivedByClient(64F);
            }
            for (EmbeddedChannel c : channels.values()) {
                c.outboundMessages().clear();
                c.inboundMessages().clear();
            }
            // As many steps in one tick as need no waiting.
            while (!steps.isEmpty()) {
                Step s = steps.peek();
                boolean done;
                try {
                    done = s.done.getAsBoolean();
                } catch (Exception ex) {
                    Dorohedoro.LOGGER.error("Exam QA: step {} threw", s.name, ex);
                    check(s.name, false, ex.toString());
                    done = true;
                }
                if (!done) {
                    if (++waited > s.timeout) {
                        check(s.name, false, "timed out after " + s.timeout + " ticks");
                        done = true;
                    } else return;
                }
                waited = 0;
                steps.poll();
            }
            finish();
        }

        void check(String name, boolean passed, Object detail) {
            JsonObject o = new JsonObject();
            o.addProperty("name", name);
            o.addProperty("passed", passed);
            o.addProperty("detail", String.valueOf(detail));
            checks.add(o);
            if (!passed) failures++;
            Dorohedoro.LOGGER.info("Exam QA: {} {} ({})", passed ? "PASS" : "FAIL", name, detail);
        }

        void finish() {
            over = true;
            JsonObject report = new JsonObject();
            report.addProperty("phase", phase);
            report.addProperty("checks_total", checks.size());
            report.addProperty("failures", failures);
            report.addProperty("ticks", tick);
            report.add("checks", checks);
            try {
                Path dir = Files.createDirectories(server.getServerDirectory().resolve("examqa"));
                Files.writeString(dir.resolve("report-" + phase + ".json"), new GsonBuilder().setPrettyPrinting().create().toJson(report));
            } catch (IOException e) {
                Dorohedoro.LOGGER.error("Exam QA: no report", e);
            }
            server.halt(false);
        }

        // ---------------------------------------------------------------- players and people

        ServerPlayer join(String name, ServerLevel level, Vec3 at) {
            GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(("exam-" + name).getBytes()), "qa_" + name);
            ClientInformation info = new ClientInformation("en_us", 4, ChatVisiblity.FULL, true, 127, HumanoidArm.RIGHT, false, true);
            ServerPlayer p = new ServerPlayer(server, level, profile, info);
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            channels.put(name, new EmbeddedChannel(connection));
            NetworkRegistry.configureMockConnection(connection);
            server.getPlayerList().placeNewPlayer(connection, p, new CommonListenerCookie(profile, 0, info, false, ConnectionType.NEOFORGE));
            if (at != null) p.teleportTo(level, at.x, at.y, at.z, 0, 0);
            players.put(name, p);
            return p;
        }

        void leave(String name) {
            server.getPlayerList().remove(players.remove(name));
            channels.remove(name);
        }

        ServerPlayer p(String name) {
            return players.get(name);
        }

        DevilRecord rec(String name) {
            return DevilExam.of(p(name));
        }

        void set(String name, DevilRecord r) {
            DevilExam.store(p(name), r);
        }

        void origin(ServerPlayer p, String origin, String magic) {
            p.setData(CharacterAttachments.PROFILE, new CharacterProfile(origin, magic, "", "qa", true, 1));
        }

        void smoke(ServerPlayer p, int rank, int mastery) {
            SmokeSkill skill = SmokeSkill.starter(MagicType.TIME);
            List<String> slots = new ArrayList<>(SmokeState.blankSlots());
            slots.set(0, skill.id());
            p.setData(SmokeAttachments.STATE, new SmokeState(true, 100, 100, rank, 0, 0, slots, Map.of(), Map.of(skill.id(), mastery), Map.of()));
        }

        void talk(CastEntity to, String name, boolean sneaking) {
            ServerPlayer p = p(name);
            p.setShiftKeyDown(sneaking);
            to.interact(p, InteractionHand.MAIN_HAND);
            p.setShiftKeyDown(false);
        }

        void wear(ServerPlayer p, boolean on) {
            for (var piece : DevilContent.SUIT) {
                EquipmentSlot slot = piece.get().getEquipmentSlot();
                p.setItemSlot(slot, on ? new ItemStack(piece.get()) : ItemStack.EMPTY);
            }
        }

        int count(ServerPlayer p, Item item) {
            return p.getInventory().countItem(item);
        }

        /** A click with this in hand, by the packet handler's own route. */
        void use(ServerPlayer p, ItemStack stack) {
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            p.gameMode.useItem(p, p.level(), stack, InteractionHand.MAIN_HAND);
        }

        void useOn(ServerPlayer p, BlockPos pos) {
            p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
        }

        void go(ServerPlayer p, ServerLevel level, BlockPos to) {
            p.teleportTo(level, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, p.getYRot(), 0);
        }

        CastEntity person(CastEntity.Who who, BlockPos at) {
            CastEntity e = ModEntities.CAST.get(who).get().create(hell);
            e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            e.setNoAi(true);
            e.setPersistenceRequired();
            hell.addFreshEntity(e);
            return e;
        }

        /** A natural landmark of this kind, its chunks loaded and kept. */
        @Nullable
        HellLandmarkStructure.Piece landmark(ResourceKey<Structure> kind, int size) {
            BlockPos at = ExamSite.nearest(hell, BlockPos.ZERO, kind);
            if (at == null) return null;
            Structure structure = hell.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(kind);
            ChunkPos start = new ChunkPos(at);
            var piece = (HellLandmarkStructure.Piece) hell.getChunk(start.x, start.z).getStartForStructure(structure).getPieces().getFirst();
            for (int cx = piece.x0() - 16 >> 4; cx <= piece.x0() + size + 16 >> 4; cx++)
                for (int cz = piece.z0() - 16 >> 4; cz <= piece.z0() + size + 16 >> 4; cz++) hell.setChunkForced(cx, cz, true);
            return piece;
        }

        BlockPos local(int x, int y, int z) {
            return site.origin().offset(x, y, z);
        }

        BlockPos roostFloor() {
            return local(18, 1, 36);
        }

        BlockPos terraceFloor() {
            return local(39, HellExamGrounds.TERRACE + 1, 34);
        }

        // ---------------------------------------------------------------- the whole exam

        void fresh() {
            run("codec", this::codec);
            run("setup", () -> {
                hell = server.getLevel(RealmBiomes.HELL);
                long t = System.nanoTime();
                var grounds = landmark(HellLandmarkStructure.EXAM_KEY, HellExamGrounds.SIZE);
                check("grounds_generate", grounds != null, grounds == null ? "none within reach of the origin" : grounds.x0() + " " + grounds.floorY() + " " + grounds.z0());
                store = landmark(HellLandmarkStructure.STORE_KEY, HellStore.SIZE);
                check("store_generates", store != null, store == null ? "none" : store.x0() + " " + store.floorY() + " " + store.z0());
                if (grounds == null || store == null) {
                    steps.clear();
                    steps.add(new Step("no landmarks", () -> true, 0));
                    return;
                }
                site = new ExamSite(new BlockPos(grounds.x0(), grounds.floorY(), grounds.z0()));
                common();
                Dorohedoro.LOGGER.info("Exam QA: landmarks ready in {} ms", (System.nanoTime() - t) / 1_000_000);
            });
            pause(40);
            run("grounds", this::grounds);
            doorStep();
            armorStage();
            batStage();
            meatStage();
            failing();
            tenDays();
            devil();
            losing();
            leaveTwoForTheRestart();
        }

        /** How often a place the spacing allows really gets its grounds: too rare, and Duston has nowhere to send anyone. */
        void common() {
            var structure = hell.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(HellLandmarkStructure.EXAM_KEY);
            var set = hell.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "hell_exams"));
            var placement = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement) set.placement();
            var generator = hell.getChunkSource().getGenerator();
            int sites = 0, tried = 0;
            for (int cx = -5; cx < 5; cx++) for (int cz = -5; cz < 5; cz++) {
                ChunkPos at = placement.getPotentialStructureChunk(hell.getSeed(), cx * placement.spacing(), cz * placement.spacing());
                tried++;
                if (structure.generate(hell.registryAccess(), generator, generator.getBiomeSource(), hell.getChunkSource().randomState(),
                        server.getStructureManager(), hell.getSeed(), at, 0, hell, structure.biomes()::contains).isValid()) sites++;
            }
            check("grounds_common", sites * 4 >= tried, sites + " of " + tried + " places");
        }

        void codec() {
            CompoundTag old = new CompoundTag();
            var none = DevilRecord.CODEC.parse(NbtOps.INSTANCE, old).result().orElse(null);
            check("codec_old_player", DevilRecord.NONE.equals(none), none);
            CompoundTag damaged = new CompoundTag();
            damaged.putString("stage", "no_such_stage");
            damaged.putString("rounds", "three");
            damaged.putInt("clean_ticks", 999_999_999);
            damaged.putInt("meat", 2);
            var saved = DevilRecord.CODEC.parse(NbtOps.INSTANCE, damaged).result().orElse(null);
            check("codec_damaged_fields", saved != null && saved.stage() == Stage.NONE && saved.rounds() == 0 && saved.meat() == 2
                    && saved.cleanTicks() == DevilRules.CLEAN_TICKS, saved);
            DevilRecord full = new DevilRecord(Stage.CLEAN, 5, 6, 7, 3, 1, 4, 123_456, 2, true, false, 1, List.of(42L, 42L, -7L));
            var back = DevilRecord.CODEC.encodeStart(NbtOps.INSTANCE, full).result().flatMap(t -> DevilRecord.CODEC.parse(NbtOps.INSTANCE, t).result()).orElse(null);
            check("codec_round_trip", full.equals(back), back);
        }

        /** The place itself: bats, fruit, the terrace, and a way up that a player can walk. */
        void grounds() {
            List<GiantBatEntity> bats = hell.getEntitiesOfClass(GiantBatEntity.class, site.box());
            check("roost_bats", bats.size() == DevilRules.ROOST_BATS && bats.stream().allMatch(GiantBatEntity::hanging), bats.size() + " bats");
            int fruit = 0;
            for (BlockPos f : HellExamGrounds.FRUITS) if (hell.getBlockState(site.origin().offset(f)).is(DevilContent.CHURCH_FRUIT_BLOCK.get())) fruit++;
            check("church_fruit", fruit == HellExamGrounds.FRUITS.size(), fruit + " of " + HellExamGrounds.FRUITS.size());
            check("site_zones", site.atRoost(roostFloor()) && !site.atRoost(terraceFloor()) && site.atTop(terraceFloor()) && !site.atTop(roostFloor())
                    && site.equals(ExamSite.at(hell, roostFloor())) && ExamSite.at(hell, site.origin().offset(-200, 0, 0)) == null, "roost and terrace told apart");
            check("climb_walkable", climb(roostFloor(), terraceFloor()), "roost to terrace on foot, one step at a time");
            BlockPos outside = local(HellExamGrounds.GATE, 0, -14);
            outside = hell.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, outside);
            check("gate_walkable", climb(outside, local(HellExamGrounds.GATE, 1, 2), site.box().inflate(24)), "from open ground 14 blocks out, at "
                    + (outside.getY() - site.origin().getY() - 1) + " against the yard");
            check("way_in_walkable", climb(local(27, 1, 1), roostFloor()) || climb(local(27, 1, 1), local(39, 1, 30)), "gate to church");
        }

        /** Whether a player can walk from one floor to the other: full steps up, small drops down, two blocks of headroom. */
        boolean climb(BlockPos from, BlockPos to) {
            return climb(from, to, site.box());
        }

        boolean climb(BlockPos from, BlockPos to, AABB box) {
            Deque<BlockPos> open = new ArrayDeque<>(List.of(from));
            Set<BlockPos> seen = new HashSet<>(open);
            while (!open.isEmpty()) {
                BlockPos at = open.poll();
                if (at.distManhattan(to) <= 2) return true;
                for (Direction d : Direction.Plane.HORIZONTAL) for (int dy : new int[]{0, 1, -1}) {
                    BlockPos next = at.relative(d).above(dy);
                    if (seen.contains(next) || !box.contains(Vec3.atCenterOf(next)) || !stands(next)) continue;
                    if (dy == 1 && !(hell.getBlockState(next.below()).getBlock() instanceof StairBlock) && !open(at.above(2))) continue;
                    seen.add(next);
                    open.add(next);
                }
            }
            return false;
        }

        boolean stands(BlockPos feet) {
            return open(feet) && open(feet.above()) && !hell.getBlockState(feet.below()).getCollisionShape(hell, feet.below()).isEmpty();
        }

        boolean open(BlockPos pos) {
            return hell.getBlockState(pos).getCollisionShape(hell, pos).isEmpty();
        }

        // -------------------------------- the door

        void doorStep() {
            run("people", () -> {
                BlockPos yard = local(27, 1, 12);
                duston = person(CastEntity.Who.DUSTON, yard);
                chidaruma = person(CastEntity.Who.CHIDARUMA, yard.offset(4, 0, 0));
                Vec3 beside = Vec3.atBottomCenterOf(yard.offset(0, 0, 3));
                origin(join("human", hell, beside), "human", "none");
                origin(join("novice", hell, beside), "sorcerer", MagicType.TIME.id());
                origin(join("ace", hell, beside), "sorcerer", MagicType.TIME.id());
            });
            pause(5);
            run("refusals", () -> {
                ServerPlayer human = p("human");
                smoke(human, 50, 1000);
                earn(human);
                talk(duston, "human", true);
                check("human_refused", rec("human").stage() == Stage.NONE && !DevilExam.qualified(human), rec("human").stage());

                ServerPlayer novice = p("novice");
                earn(novice);
                smoke(novice, DevilRules.ENTRY_RANK - 1, 1000);
                talk(duston, "novice", true);
                check("low_rank_refused", rec("novice").stage() == Stage.NONE && unmet(novice).equals(List.of("rank")), unmet(novice));
                smoke(novice, DevilRules.ENTRY_RANK, DevilRules.ENTRY_MASTERY - 5);
                talk(duston, "novice", true);
                check("low_mastery_refused", rec("novice").stage() == Stage.NONE && unmet(novice).equals(List.of("mastery")), unmet(novice));

                ServerPlayer ace = p("ace");
                smoke(ace, DevilRules.ENTRY_RANK, DevilRules.ENTRY_MASTERY);
                talk(duston, "ace", true);
                check("achievements_required", rec("ace").stage() == Stage.NONE && unmet(ace).equals(List.of("door", "hell", "kills")), unmet(ace));
                earn(ace);
                check("qualified", DevilExam.qualified(ace), unmet(ace));
                talk(duston, "ace", false);
                check("asking_is_not_agreeing", rec("ace").stage() == Stage.NONE, rec("ace").stage());
                talk(duston, "ace", true);
                check("exam_begins", rec("ace").stage() == Stage.ARMOR && rec("ace").attempts() == 1, rec("ace").stage());
                int pieces = 0;
                for (var piece : DevilContent.SUIT) pieces += count(ace, piece.get());
                check("suit_lent_once", pieces == 4, pieces + " pieces");
                talk(duston, "ace", false);
                pieces = 0;
                for (var piece : DevilContent.SUIT) pieces += count(ace, piece.get());
                check("suit_not_lent_twice", pieces == 4, pieces + " pieces");
            });
        }

        void earn(ServerPlayer p) {
            HoleAdvancements.award(p, HoleAdvancements.SMOKE_DOOR_OPENED);
            HoleAdvancements.award(p, HoleAdvancements.RETURNED_FROM_HELL);
            HoleAdvancements.award(p, "realms/hell_horns");
            p.getStats().setValue(p, Stats.CUSTOM.get(Stats.MOB_KILLS), DevilRules.ENTRY_KILLS);
        }

        List<String> unmet(ServerPlayer p) {
            return DevilExam.requirements(p).stream().filter(q -> !q.met()).map(DevilExam.Requirement::key).toList();
        }

        // -------------------------------- stage 1

        void armorStage() {
            run("unarmored", () -> {
                before = p("ace").getAttributeValue(Attributes.MOVEMENT_SPEED);
                beforeTicks = rec("ace").armorTicks();
            });
            pause(20);
            run("armor_needs_wearing", () -> {
                check("armor_needs_wearing", rec("ace").armorTicks() == beforeTicks && rec("ace").timer() >= 19, rec("ace"));
                wear(p("ace"), true);
            });
            pause(2);
            run("armor_on", () -> {
                double now = p("ace").getAttributeValue(Attributes.MOVEMENT_SPEED);
                check("suit_slows", now < before * 0.8 && now > before * 0.7, before + " to " + now);
                beforeTicks = rec("ace").armorTicks();
            });
            pause(40);
            run("armor_counts", () -> {
                int gained = rec("ace").armorTicks() - beforeTicks;
                check("suit_time_counts", gained >= 40 && gained <= 42, gained + " in 41 ticks");
                ServerPlayer ace = p("ace");
                ace.setOnGround(true);
                ace.getFoodData().setExhaustion(0);
                float tired = ace.getFoodData().getExhaustionLevel();
                int march = rec("ace").marchCm();
                for (int i = 0; i < 10; i++) ace.checkMovementStatistics(1, 0, 0);
                check("march_counts", rec("ace").marchCm() - march == 1000, rec("ace").marchCm() - march + " cm");
                float cost = ace.getFoodData().getExhaustionLevel() - tired, due = 10 * DevilRules.ARMOR_TIRE * 4;
                check("suit_tires", Math.abs(cost - due) < 0.01F, cost + " over 10 blocks, " + due + " due");
                // The suit off past the rest it allows: the time slips.
                wear(ace, false);
                set("ace", rec("ace").withArmor(30_000, 0).withTimer(DevilRules.ARMOR_REST));
            });
            pause(20);
            run("armor_slips", () -> {
                check("time_slips_without_suit", rec("ace").armorTicks() < 30_000 && rec("ace").armorTicks() >= 29_970, rec("ace").armorTicks());
                wear(p("ace"), true);
                set("ace", rec("ace").withArmor(DevilRules.ARMOR_TICKS - 5, 0));
            });
            pause(10);
            run("armor_needs_march", () -> {
                check("armor_needs_march", rec("ace").stage() == Stage.ARMOR, rec("ace"));
                set("ace", rec("ace").withArmor(rec("ace").armorTicks(), DevilRules.MARCH_BLOCKS * 100 - 50));
                p("ace").setOnGround(true);
                p("ace").checkMovementStatistics(1, 0, 0);
                check("armor_stage_done", rec("ace").stage() == Stage.BATS, rec("ace").stage());
            });
        }

        // -------------------------------- stage 2

        void batStage() {
            run("to_the_roost", () -> {
                go(p("ace"), hell, roostFloor());
                // The others leave: hungry bats would have them.
                leave("human");
                leave("novice");
            });
            until("hungry_bat_attacks", 200, () -> {
                bat = hell.getEntitiesOfClass(GiantBatEntity.class, site.box(), b -> b.getTarget() == p("ace")).stream().findFirst().orElse(null);
                p("ace").heal(20);
                if (bat == null) return false;
                check("hungry_bat_attacks", !bat.hanging(), "it left its beam for the player");
                return true;
            });
            run("lift", () -> {
                ServerPlayer ace = p("ace");
                click(ace, bat, ItemStack.EMPTY);
                check("hungry_bat_not_lifted", rec("ace").carry() == 0 && bat.getVehicle() == null, rec("ace").carry());
                ItemStack fruit = new ItemStack(DevilContent.CHURCH_FRUIT.get(), 3);
                click(ace, bat, fruit);
                check("fruit_calms", bat.calm() && bat.getTarget() == null && fruit.getCount() == 2, "calm, two fruit left of three");
                calmAll();
                wear(ace, false);
                click(ace, bat, ItemStack.EMPTY);
                check("no_lift_without_suit", rec("ace").carry() == 0, rec("ace").carry());
                wear(ace, true);
                go(ace, hell, roostFloor());
                click(ace, bat, ItemStack.EMPTY);
                check("lifted", rec("ace").carry() == 1 && bat.getVehicle() == ace, rec("ace").carry());
            });
            pause(25);
            run("carried", () -> {
                ServerPlayer ace = p("ace");
                var weight = ace.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "bat_weight"));
                check("bat_weighs", weight != null && weight.amount() == DevilRules.CARRY_SLOW, weight);
                check("bat_on_back", bat.getVehicle() == ace && bat.distanceTo(ace) < 1.0 && !bat.isPickable(), bat.distanceTo(ace));
                use(ace, new ItemStack(DevilContent.CHURCH_FRUIT.get()));
                check("feeding_below_is_no_climb", rec("ace").carry() == 1, rec("ace").carry());
                moveCarrier(ace, terraceFloor());
                use(ace, new ItemStack(DevilContent.CHURCH_FRUIT.get()));
                check("fed_at_top", rec("ace").carry() == 2, rec("ace").carry());
                // Out of the game with the bat, and back.
                leave("ace");
                check("bat_leaves_with_carrier", bat.isRemoved(), bat.getRemovalReason());
            });
            pause(20);
            run("back_with_bat", () -> join("ace", hell, null));
            pause(5);
            run("carry_kept", () -> {
                ServerPlayer ace = p("ace");
                bat = GiantBatEntity.carriedBy(ace);
                check("bat_returns_with_carrier", bat != null && rec("ace").carry() == 2 && site.atTop(ace.blockPosition()), rec("ace").carry());
                moveCarrier(ace, roostFloor());
            });
            pause(15);
            run("round", () -> {
                check("round_done", rec("ace").rounds() == 1 && rec("ace").carry() == 0, rec("ace"));
                check("bat_sleeps", bat != null && bat.asleep() && bat.getVehicle() == null && bat.perch() != null, "asleep on its beam");
                calmAll();
                click(p("ace"), bat, ItemStack.EMPTY);
                check("sleeping_bat_not_lifted", rec("ace").carry() == 0, rec("ace").carry());
                bat = otherBat();
                click(p("ace"), bat, ItemStack.EMPTY);
                check("lift_again", rec("ace").carry() == 1, rec("ace").carry());
                p("ace").setShiftKeyDown(true);
            });
            pause(40);
            run("let_go", () -> {
                p("ace").setShiftKeyDown(false);
                check("sneaking_lets_go", rec("ace").carry() == 0 && bat.getVehicle() == null && rec("ace").rounds() == 1, rec("ace"));
                calmAll();
                click(p("ace"), bat, ItemStack.EMPTY);
                bat.calmFor(0);
                p("ace").setHealth(20);
                p("ace").getFoodData().setFoodLevel(10);
            });
            pause(30);
            run("bites", () -> check("hungry_bat_bites_carrier", p("ace").getHealth() < 20 && rec("ace").carry() == 1, p("ace").getHealth()));
            until("bat_breaks_loose", DevilRules.BAT_BREAKS_LOOSE + 20, () -> {
                p("ace").setHealth(20);
                return rec("ace").carry() == 0;
            });
            run("last_round", () -> {
                check("bat_breaks_loose", bat.getVehicle() == null && rec("ace").rounds() == 1, rec("ace"));
                calmAll();
                set("ace", rec("ace").withRounds(DevilRules.BAT_ROUNDS - 1));
                go(p("ace"), hell, roostFloor());
                bat = otherBat();
                click(p("ace"), bat, ItemStack.EMPTY);
                moveCarrier(p("ace"), terraceFloor());
                use(p("ace"), new ItemStack(DevilContent.CHURCH_FRUIT.get()));
                moveCarrier(p("ace"), roostFloor());
            });
            pause(15);
            run("bats_done", () -> {
                check("bat_stage_done", rec("ace").stage() == Stage.MEAT && rec("ace").rounds() == DevilRules.BAT_ROUNDS, rec("ace").stage());
                // Everything taken, everything back: a roost emptied by other players fills again.
                hell.getEntitiesOfClass(GiantBatEntity.class, site.box().inflate(24)).forEach(Entity::discard);
                BlockPos stalk = site.origin().offset(HellExamGrounds.FRUITS.getFirst());
                hell.removeBlock(stalk, false);
                for (int i = 0; i < DevilRules.ROOST_BATS + 2; i++) site.upkeep(hell);
                int bats = hell.getEntitiesOfClass(GiantBatEntity.class, site.box()).size();
                check("roost_refills", bats == DevilRules.ROOST_BATS && hell.getBlockState(stalk).is(DevilContent.CHURCH_FRUIT_BLOCK.get()), bats + " bats, stalk back");
                BlockState ripe = DevilContent.CHURCH_FRUIT_BLOCK.get().defaultBlockState().setValue(ChurchFruitBlock.AGE, ChurchFruitBlock.RIPE);
                hell.setBlockAndUpdate(stalk, ripe);
                go(p("ace"), hell, stalk.offset(0, -3, 0));
                p("ace").setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                useOn(p("ace"), stalk);
                int picked = hell.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(stalk).inflate(3),
                        i -> i.getItem().is(DevilContent.CHURCH_FRUIT.get())).size();
                check("fruit_picked", picked > 0 && hell.getBlockState(stalk).getValue(ChurchFruitBlock.AGE) == 0, "stalk left to grow");
            });
        }

        void click(ServerPlayer p, GiantBatEntity on, ItemStack with) {
            p.setItemInHand(InteractionHand.MAIN_HAND, with);
            p.interactOn(on, InteractionHand.MAIN_HAND);
        }

        void calmAll() {
            for (GiantBatEntity b : hell.getEntitiesOfClass(GiantBatEntity.class, site.box().inflate(24))) {
                b.calmFor(DevilRules.BAT_CALM);
                b.setTarget(null);
            }
        }

        GiantBatEntity otherBat() {
            return hell.getEntitiesOfClass(GiantBatEntity.class, site.box().inflate(24), b -> b != bat && b.sleepLeft() == 0 && b.getVehicle() == null).getFirst();
        }

        /** A teleport sheds passengers; walking does not. This is the walk, all at once. */
        void moveCarrier(ServerPlayer p, BlockPos to) {
            p.setPos(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
            for (Entity e : p.getPassengers()) p.positionRider(e);
        }

        // -------------------------------- stage 3

        void meatStage() {
            run("to_the_store", () -> {
                BlockPos shop = new BlockPos(store.x0() + 15, store.floorY() + 3, store.z0() + 12);
                go(p("ace"), hell, shop);
            });
            pause(10);
            run("meat", () -> {
                ServerPlayer ace = p("ace");
                BlockPos slab = null;
                for (BlockPos b : BlockPos.betweenClosed(store.x0(), store.floorY(), store.z0(), store.x0() + HellStore.SIZE, store.floorY() + 10, store.z0() + HellStore.SIZE))
                    if (hell.getBlockState(b).is(Blocks.NETHER_WART_BLOCK)) slab = b.immutable();
                check("store_has_meat_out", slab != null, slab);
                if (slab == null) return;
                go(ace, hell, slab.offset(0, 0, -2));
                ace.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                for (int i = 0; i < DevilRules.CUTS_PER_STORE + 2; i++) useOn(ace, slab);
                check("cuts_limited", count(ace, DevilContent.DEVIL_MEAT.get()) == DevilRules.CUTS_PER_STORE && hell.getBlockState(slab).is(Blocks.NETHER_WART_BLOCK),
                        count(ace, DevilContent.DEVIL_MEAT.get()) + " portions, the display still up");
                var table = server.reloadableRegistries().getLootTable(HellStore.STOCK);
                int withMeat = 0;
                for (int i = 0; i < 200; i++) {
                    LootParams params = new LootParams.Builder(hell).withParameter(LootContextParams.ORIGIN, ace.position()).create(LootContextParamSets.CHEST);
                    if (table.getRandomItems(params).stream().anyMatch(s -> s.is(DevilContent.DEVIL_MEAT.get()))) withMeat++;
                }
                check("store_chests_have_meat", withMeat > 80 && withMeat < 160, withMeat + " of 200 chests");
                eat(ace);
                check("portion_counts", rec("ace").meat() == 1 && rec("ace").timer() == DevilRules.MEAT_WAIT, rec("ace").meat());
                ace.stopUsingItem();
                use(ace, new ItemStack(DevilContent.DEVIL_MEAT.get()));
                check("stomach_needs_time", !ace.isUsingItem(), "refused");
                set("ace", rec("ace").withTimer(2));
            });
            pause(5);
            run("meat_done", () -> {
                ServerPlayer ace = p("ace");
                use(ace, new ItemStack(DevilContent.DEVIL_MEAT.get()));
                check("stomach_ready_again", ace.isUsingItem(), rec("ace").timer());
                ace.stopUsingItem();
                while (rec("ace").stage() == Stage.MEAT) eat(ace);
                check("meat_stage_done", rec("ace").stage() == Stage.OATH && rec("ace").meat() == DevilRules.MEAT_PORTIONS, rec("ace"));
                ace.removeAllEffects();
            });
        }

        void eat(ServerPlayer p) {
            new ItemStack(DevilContent.DEVIL_MEAT.get()).finishUsingItem(p.level(), p);
        }

        // -------------------------------- stage 4, failed

        void failing() {
            run("oath", () -> {
                ServerPlayer ace = p("ace");
                go(ace, hell, duston.blockPosition().offset(0, 0, 3));
                SmokeEngine.cast(ace, 0, false);
                check("magic_before_the_oath_is_free", rec("ace").stage() == Stage.OATH && SmokeEngine.remaining(ace, SmokeSkill.starter(MagicType.TIME).id()) > 0, rec("ace").stage());
                talk(duston, "ace", false);
                check("oath_needs_a_yes", rec("ace").stage() == Stage.OATH, rec("ace").stage());
                talk(duston, "ace", true);
                check("ten_days_begin", rec("ace").stage() == Stage.CLEAN && rec("ace").cleanTicks() == 0, rec("ace").stage());
                set("ace", rec("ace").withClean(DevilRules.DAY * 9));
                check("horns_before_the_cast", rec("ace").growth() == 4, rec("ace").growth());
                ItemStack flask = new ItemStack(ModItems.EMPTY_SMOKE_FLASK.get());
                int smoke = SmokeEngine.state(ace).smoke();
                use(ace, flask);
                check("flask_blocked", rec("ace").stage() == Stage.CLEAN && flask.getCount() == 1 && SmokeEngine.state(ace).smoke() == smoke, "put away, not failed");
                // On cooldown nothing is cast, so nothing is lost.
                SmokeEngine.cast(ace, 0, false);
                check("no_cast_no_fail", rec("ace").stage() == Stage.CLEAN, rec("ace").stage());
                smoke(ace, DevilRules.ENTRY_RANK, DevilRules.ENTRY_MASTERY);
                SmokeEngine.cast(ace, 0, false);
                check("one_cast_fails", rec("ace").stage() == Stage.FAILED && rec("ace").growth() == 0, rec("ace"));
                check("training_kept", rec("ace").rounds() == DevilRules.BAT_ROUNDS && rec("ace").armorTicks() == DevilRules.ARMOR_TICKS, rec("ace"));
                talk(duston, "ace", true);
                check("retry_waits", rec("ace").stage() == Stage.FAILED && rec("ace").timer() == DevilRules.RETRY_WAIT, rec("ace").timer());
                set("ace", rec("ace").withTimer(3));
            });
            pause(6);
            run("retry", () -> {
                check("retry_wait_runs_out", rec("ace").timer() == 0, rec("ace").timer());
                talk(duston, "ace", true);
                check("retry_from_the_meat", rec("ace").stage() == Stage.MEAT && rec("ace").meat() == 0 && rec("ace").cleanTicks() == 0 && rec("ace").attempts() == 2
                        && rec("ace").cuts().isEmpty(), rec("ace"));
                while (rec("ace").stage() == Stage.MEAT) eat(p("ace"));
                p("ace").removeAllEffects();
                talk(duston, "ace", true);
            });
        }

        // -------------------------------- stage 4, passed

        void tenDays() {
            run("clock", () -> {
                check("second_ten_days", rec("ace").stage() == Stage.CLEAN, rec("ace").stage());
                beforeTicks = rec("ace").cleanTicks();
                for (ServerLevel l : server.getAllLevels()) l.setDayTime(l.getDayTime() + 20L * DevilRules.DAY);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time add 5000d");
            });
            pause(30);
            run("time_skip", () -> {
                int gained = rec("ace").cleanTicks() - beforeTicks;
                check("time_set_skips_nothing", gained >= 30 && gained <= 32, gained + " in 31 ticks");
                beforeTicks = rec("ace").cleanTicks();
                leave("ace");
            });
            pause(200);
            run("offline", () -> {
                join("ace", hell, null);
                int gained = rec("ace").cleanTicks() - beforeTicks;
                check("offline_time_counts_nothing_and_loses_nothing", gained == 0 && rec("ace").stage() == Stage.CLEAN, gained);
                still.add("ace");
            });
            pause(5);
            run("idle", () -> {
                DevilExam.live(p("ace")).still = DevilRules.IDLE_TICKS - 5;
                beforeTicks = rec("ace").cleanTicks();
            });
            pause(40);
            run("idle_over", () -> {
                int gained = rec("ace").cleanTicks() - beforeTicks;
                check("idling_stops_the_clock", gained >= 3 && gained <= 6, gained + " in 41 ticks");
                still.remove("ace");
                beforeTicks = rec("ace").cleanTicks();
            });
            pause(10);
            run("freeze", () -> {
                check("moving_starts_it_again", rec("ace").cleanTicks() - beforeTicks >= 9, rec("ace").cleanTicks() - beforeTicks);
                server.tickRateManager().setFrozen(true);
                beforeTicks = rec("ace").cleanTicks();
            });
            pause(10);
            run("thaw", () -> {
                check("frozen_game_counts_nothing", rec("ace").cleanTicks() == beforeTicks, rec("ace").cleanTicks() - beforeTicks);
                server.tickRateManager().setFrozen(false);
                // Dying.
                set("ace", rec("ace").withClean(DevilRules.DAY * 5));
                p("ace").kill();
            });
            pause(20);
            run("dead", () -> {
                check("dead_time_counts_nothing", !p("ace").isAlive() && rec("ace").cleanTicks() == DevilRules.DAY * 5, rec("ace").cleanTicks());
                ServerPlayer again = server.getPlayerList().respawn(p("ace"), false, Entity.RemovalReason.KILLED);
                players.put("ace", again);
                check("death_keeps_the_exam", rec("ace").stage() == Stage.CLEAN && rec("ace").cleanTicks() == DevilRules.DAY * 5 && rec("ace").growth() == 2, rec("ace"));
                beforeTicks = rec("ace").cleanTicks();
            });
            pause(10);
            run("other_world", () -> {
                check("clock_runs_in_the_hole", p("ace").level().dimension() == Level.OVERWORLD && rec("ace").cleanTicks() > beforeTicks, rec("ace").cleanTicks() - beforeTicks);
                beforeTicks = rec("ace").cleanTicks();
                go(p("ace"), hell, duston.blockPosition().offset(0, 0, 3));
                check("door_between_worlds_keeps_the_exam", rec("ace").cleanTicks() == beforeTicks && p("ace").level() == hell, rec("ace").cleanTicks());
            });
            for (int step = 1; step < DevilRules.GROWTH_STEPS; step++) {
                int s = step;
                run("before_step", () -> {
                    set("ace", rec("ace").withClean(DevilRules.CLEAN_TICKS / DevilRules.GROWTH_STEPS * s - 3));
                    check("growth_" + s + "_not_early", rec("ace").growth() == s - 1, rec("ace").growth());
                });
                pause(5);
                run("step", () -> check("growth_" + s, rec("ace").growth() == s, rec("ace").growth()));
            }
            run("last_day", () -> set("ace", rec("ace").withClean(DevilRules.CLEAN_TICKS - 5)));
            pause(10);
            run("passed", () -> {
                check("ten_days_passed", rec("ace").stage() == Stage.PASSED && rec("ace").growth() == DevilRules.GROWTH_STEPS, rec("ace"));
                smoke(p("ace"), DevilRules.ENTRY_RANK, DevilRules.ENTRY_MASTERY);
                SmokeEngine.cast(p("ace"), 0, false);
                check("magic_after_the_ten_days_is_free", rec("ace").stage() == Stage.PASSED, rec("ace").stage());
            });
        }

        // -------------------------------- the form

        void devil() {
            run("graduate", () -> {
                talk(duston, "ace", false);
                check("form_needs_a_yes", rec("ace").stage() == Stage.PASSED && count(p("ace"), DevilContent.CERTIFICATE.get()) == 0, rec("ace").stage());
                wear(p("ace"), false);
                talk(duston, "ace", true);
                check("devil", rec("ace").stage() == Stage.DEVIL && count(p("ace"), DevilContent.CERTIFICATE.get()) == 1, rec("ace").stage());
            });
            pause(25);
            run("form", () -> {
                ServerPlayer ace = p("ace");
                check("form_in_hell", ace.getMaxHealth() == 20 + DevilRules.HEALTH && ace.getAttributeValue(Attributes.ATTACK_DAMAGE) == 1 + DevilRules.ATTACK
                        && ace.getBbHeight() > 1.9F && ace.getBbHeight() < 2.0F, ace.getMaxHealth() + " health, " + ace.getBbHeight() + " tall");
                check("own_magic_kept", SmokeEngine.innate(ace) == MagicType.TIME && ace.getData(CharacterAttachments.PROFILE).origin().equals("sorcerer"), SmokeEngine.innate(ace));
                ace.removeAllEffects();
                check("form_hurt", hurt(ace, () -> ace.damageSources().generic(), 4) == 4, "a blow of 4 does 4");
                check("form_fire", hurt(ace, () -> ace.damageSources().lava(), 4) == 2, "lava at half");
                Husk husk = EntityType.HUSK.create(hell);
                husk.moveTo(ace.position());
                float plain = hurt(ace, () -> ace.damageSources().mobAttack(husk), 4);
                ItemStack sword = new ItemStack(Items.IRON_SWORD);
                sword.enchant(hell.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SMITE), 5);
                husk.setItemSlot(EquipmentSlot.MAINHAND, sword);
                float smitten = hurt(ace, () -> ace.damageSources().mobAttack(husk), 4);
                check("form_smite", smitten - plain == 5 * DevilRules.SMITE_PER_LEVEL, plain + " plain, " + smitten + " with Smite V");
                ace.setHealth(ace.getMaxHealth());
                ItemStack paper = ace.getInventory().items.stream().filter(s -> s.is(DevilContent.CERTIFICATE.get())).findFirst().orElse(ItemStack.EMPTY);
                use(ace, paper);
                check("guise_on", rec("ace").guise() && rec("ace").growth() == 0 && ace.getMaxHealth() == 20, ace.getMaxHealth());
                ace.getCooldowns().removeCooldown(DevilContent.CERTIFICATE.get());
                use(ace, paper);
                check("guise_off", !rec("ace").guise() && ace.getMaxHealth() == 30, ace.getMaxHealth());
                ace.setHealth(28);
                leave("ace");
                join("ace", hell, null);
                check("health_survives_a_login", p("ace").getHealth() == 28 && p("ace").getMaxHealth() == 30, p("ace").getHealth());
                go(p("ace"), server.overworld(), server.overworld().getSharedSpawnPos());
            });
            pause(25);
            run("form_in_the_hole", () -> {
                check("form_in_the_hole", p("ace").getMaxHealth() == 20 + DevilRules.HEALTH_IN_HOLE && p("ace").getAttributeValue(Attributes.ATTACK_DAMAGE) == 1 + DevilRules.ATTACK_IN_HOLE,
                        p("ace").getMaxHealth());
                go(p("ace"), hell, roostFloor());
                for (GiantBatEntity b : hell.getEntitiesOfClass(GiantBatEntity.class, site.box().inflate(24))) b.calmFor(0);
            });
            pause(100);
            run("bats_and_devils", () -> check("bats_leave_devils_alone", hell.getEntitiesOfClass(GiantBatEntity.class, site.box().inflate(24)).stream()
                    .noneMatch(b -> b.getTarget() == p("ace")), "hungry, and not one of them looked"));
        }

        /** What a blow of this size takes off. */
        float hurt(ServerPlayer p, java.util.function.Supplier<net.minecraft.world.damagesource.DamageSource> by, float amount) {
            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
            float full = p.getHealth();
            p.hurt(by.get(), amount);
            return full - p.getHealth();
        }

        // -------------------------------- losing it

        void losing() {
            run("struck", () -> {
                ServerPlayer ace = p("ace");
                go(ace, hell, chidaruma.blockPosition().offset(0, 0, 2));
                ace.attack(chidaruma);
                check("first_blow_warns", rec("ace").stage() == Stage.DEVIL && rec("ace").offenses() == 1, rec("ace").offenses());
                set("ace", rec("ace").withTimer(2));
            });
            pause(5);
            run("forgiven", () -> {
                ServerPlayer ace = p("ace");
                check("blow_forgotten", rec("ace").offenses() == 0, rec("ace").offenses());
                for (int i = 0; i < DevilRules.OFFENSES; i++) ace.attack(chidaruma);
                check("stripped_by_blows", rec("ace").stage() == Stage.NONE && rec("ace").timer() == DevilRules.STRIPPED_WAIT && ace.getMaxHealth() == 20
                        && rec("ace").growth() == 0, rec("ace"));
                ItemStack paper = ace.getInventory().items.stream().filter(s -> s.is(DevilContent.CERTIFICATE.get())).findFirst().orElse(ItemStack.EMPTY);
                use(ace, paper);
                check("certificate_void", rec("ace").stage() == Stage.NONE && ace.getMaxHealth() == 20, rec("ace").stage());
                talk(duston, "ace", true);
                check("stripped_waits", rec("ace").stage() == Stage.NONE, rec("ace").stage());
                set("ace", rec("ace").withTimer(2));
            });
            pause(5);
            run("again", () -> {
                talk(duston, "ace", true);
                check("stripped_starts_over", rec("ace").stage() == Stage.ARMOR && rec("ace").armorTicks() < 5 && rec("ace").rounds() == 0, rec("ace"));
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "devilexam stage qa_ace devil");
                check("command_sets_stage", rec("ace").stage() == Stage.DEVIL && p("ace").getMaxHealth() == 30, rec("ace").stage());
                talk(chidaruma, "ace", false);
                check("talking_is_safe", rec("ace").stage() == Stage.DEVIL, rec("ace").stage());
                talk(chidaruma, "ace", true);
                check("asking_warns_first", rec("ace").stage() == Stage.DEVIL, rec("ace").stage());
                talk(chidaruma, "ace", true);
                check("stripped_by_asking", rec("ace").stage() == Stage.NONE && p("ace").getMaxHealth() == 20, rec("ace"));
            });
        }

        // -------------------------------- across a restart

        void leaveTwoForTheRestart() {
            run("leave_two", () -> {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "devilexam days qa_ace 7");
                check("command_sets_days", rec("ace").stage() == Stage.CLEAN && rec("ace").cleanTicks() == 7 * DevilRules.DAY, rec("ace").cleanTicks());
                still.add("ace");
                join("novice", hell, null);
                set("novice", DevilCommand.at(rec("novice"), Stage.DEVIL));
                check("others_untouched", DevilExam.of(join("human", hell, null)).equals(DevilRecord.NONE), rec("human"));
            });
            pause(3);
            run("idle_from_here", () -> {
                DevilExam.live(p("ace")).still = DevilRules.IDLE_TICKS;
                set("ace", rec("ace").withClean(123_456));
            });
            pause(30);
            run("last", () -> p("novice").setHealth(27));
        }

        void restart() {
            hell = server.getLevel(RealmBiomes.HELL);
            run("login", () -> {
                join("ace", hell, null);
                join("novice", hell, null);
                int worn = rec("ace").cleanTicks();
                check("restart_keeps_the_ten_days", rec("ace").stage() == Stage.CLEAN && worn >= 123_456 && worn < 123_460, rec("ace"));
                check("restart_keeps_the_form", rec("novice").stage() == Stage.DEVIL && p("novice").getMaxHealth() == 30 && p("novice").getHealth() > 26.9F, p("novice").getHealth());
                beforeTicks = worn;
            });
            pause(20);
            run("runs_on", () -> check("clock_runs_on_after_restart", rec("ace").cleanTicks() - beforeTicks >= 19, rec("ace").cleanTicks() - beforeTicks));
        }
    }
}
