package com.dorohedoro.hole.devil;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.character.CharacterAttachments;
import com.dorohedoro.hole.devil.DevilRecord.Stage;
import com.dorohedoro.hole.entity.CastEntity;
import com.dorohedoro.hole.item.EmptySmokeFlaskItem;
import com.dorohedoro.hole.item.FilledSmokeFlaskItem;
import com.dorohedoro.hole.magic.SmokeEngine;
import com.dorohedoro.hole.magic.SmokeState;
import com.dorohedoro.hole.progress.HoleAdvancements;
import com.dorohedoro.hole.worldgen.hell.HellLandmarkStructure;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.StatAwardEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * The Devil Exam [CANON: the hard road by which a sorcerer becomes a Devil: heavy training armor worn almost constantly,
 * giant bats kept, fed and carried up and down Devil Churches, Devil meat to speed the change, and no magic at all].
 * Duston, the tutor, starts it and speaks at every stage. {@code docs/DEVIL_EXAM.md} separates canon from invention.
 *
 * <p>All of it is the server's. Every clock counts ticks of the player's own play, one at a time, in
 * {@link #tick}: not the world's time, which beds and commands move, and not the calendar, which runs on while the
 * player is away. So nothing skips it and nothing loses it.
 */
public final class DevilExam {
    private DevilExam() {}

    /** Distances covered on the player's own feet and hands. */
    private static final Set<ResourceLocation> ON_FOOT = Set.of(Stats.WALK_ONE_CM, Stats.SPRINT_ONE_CM, Stats.CROUCH_ONE_CM, Stats.CLIMB_ONE_CM);
    private static final List<ResourceLocation> REALM_MARKERS = List.of(marker(HoleAdvancements.RETURNED_FROM_HELL), marker("realms/hell_horns"));

    /** What need not be saved: whether the player is at the controls, and when they were last asked to confirm. */
    static final class Live {
        float yaw, pitch;
        long action;
        int still;
        long asked = Long.MIN_VALUE;
        long located = Long.MIN_VALUE;
    }

    private static final Map<UUID, Live> LIVE = new HashMap<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(DevilExam::tick);
        NeoForge.EVENT_BUS.addListener(DevilExam::covered);
        NeoForge.EVENT_BUS.addListener(DevilExam::login);
        NeoForge.EVENT_BUS.addListener(DevilExam::logout);
        NeoForge.EVENT_BUS.addListener(DevilExam::flask);
        NeoForge.EVENT_BUS.addListener(DevilExam::cutMeat);
    }

    public static DevilRecord of(ServerPlayer p) {
        return p.getData(DevilContent.RECORD);
    }

    /** Saves the record; the look and the form follow it at once. */
    static void store(ServerPlayer p, DevilRecord next) {
        DevilRecord before = of(p);
        p.setData(DevilContent.RECORD, next);
        if (before.look() != next.look()) {
            DevilNetwork.show(p);
            DevilForm.reconcile(p, next);
        }
    }

    static Live live(ServerPlayer p) {
        return LIVE.computeIfAbsent(p.getUUID(), id -> new Live());
    }

    // ------------------------------------------------------------ what the player hears

    /** A line about the player's own state. */
    static void note(ServerPlayer p, String key, Object... args) {
        p.sendSystemMessage(Component.translatable("exam.dorohedoro." + key, args).withStyle(ChatFormatting.GRAY));
    }

    private static void news(ServerPlayer p, String key, Object... args) {
        p.sendSystemMessage(Component.translatable("exam.dorohedoro." + key, args).withStyle(ChatFormatting.GOLD));
    }

    private static void says(ServerPlayer p, CastEntity speaker, String key, Object... args) {
        p.sendSystemMessage(Component.translatable("exam.dorohedoro.says", speaker.getDisplayName(), Component.translatable("exam.dorohedoro." + key, args)));
    }

    // ------------------------------------------------------------ entry

    /** One thing asked of a candidate, and whether this player has it. */
    public record Requirement(String key, boolean met, Object... args) {
        Component line() {
            MutableComponent mark = Component.literal(met ? "\u2714 " : "\u2718 ").withStyle(met ? ChatFormatting.GREEN : ChatFormatting.RED);
            return mark.append(Component.translatable("exam.dorohedoro.need." + key, args).withStyle(met ? ChatFormatting.GRAY : ChatFormatting.WHITE));
        }
    }

    /** Everything asked at the door. A human has no list: the exam is for sorcerers only. */
    public static List<Requirement> requirements(ServerPlayer p) {
        SmokeState smoke = SmokeEngine.state(p);
        int best = smoke.mastery().values().stream().mapToInt(Integer::intValue).max().orElse(0);
        int kills = p.getStats().getValue(Stats.CUSTOM.get(Stats.MOB_KILLS));
        List<Requirement> list = new ArrayList<>();
        list.add(new Requirement("rank", smoke.rank() >= DevilRules.ENTRY_RANK, DevilRules.ENTRY_RANK, smoke.rank()));
        list.add(new Requirement("mastery", best >= DevilRules.ENTRY_MASTERY, DevilRules.ENTRY_MASTERY, best));
        list.add(new Requirement("door", earned(p, marker(HoleAdvancements.SMOKE_DOOR_OPENED))));
        list.add(new Requirement("hell", REALM_MARKERS.stream().allMatch(m -> earned(p, m))));
        list.add(new Requirement("kills", kills >= DevilRules.ENTRY_KILLS, DevilRules.ENTRY_KILLS, kills));
        return list;
    }

    public static boolean qualified(ServerPlayer p) {
        return sorcerer(p) && requirements(p).stream().allMatch(Requirement::met);
    }

    static boolean sorcerer(ServerPlayer p) {
        return "sorcerer".equals(p.getData(CharacterAttachments.PROFILE).origin());
    }

    private static ResourceLocation marker(String path) {
        return ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, path);
    }

    private static boolean earned(ServerPlayer p, ResourceLocation id) {
        AdvancementHolder holder = p.server.getAdvancements().get(id);
        return holder != null && p.getAdvancements().getOrStartProgress(holder).isDone();
    }

    // ------------------------------------------------------------ talking to Devils

    /** Called when a player uses one of the cast. True if the exam had something to say, so the usual line is not said. */
    public static boolean talk(CastEntity devil, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer p) || hand != InteractionHand.MAIN_HAND || p.isSpectator()) return false;
        boolean handled = switch (devil.who) {
            case DUSTON -> duston(devil, p, p.isShiftKeyDown());
            case CHIDARUMA -> DevilForm.chidaruma(devil, p, p.isShiftKeyDown());
            default -> false;
        };
        if (handled) devil.getLookControl().setLookAt(p);
        return handled;
    }

    private static boolean duston(CastEntity tutor, ServerPlayer p, boolean agrees) {
        DevilRecord r = of(p);
        if (!sorcerer(p)) {
            if (agrees) says(p, tutor, "duston.human");
            return agrees;
        }
        switch (r.stage()) {
            case NONE -> {
                if (r.timer() > 0) says(p, tutor, "duston.stripped", time(r.timer()));
                else door(tutor, p, agrees);
            }
            case ARMOR -> {
                if (!r.suitLent()) lendSuit(tutor, p);
                else says(p, tutor, DevilContent.fullSuit(p) ? "duston.armor" : "duston.armor.off");
                status(p);
            }
            case BATS -> {
                says(p, tutor, "duston.bats");
                status(p);
                locate(p, HellLandmarkStructure.EXAM_KEY, "where.exam");
            }
            case MEAT -> {
                says(p, tutor, "duston.meat");
                status(p);
                locate(p, HellLandmarkStructure.STORE_KEY, "where.store");
            }
            case OATH -> {
                if (agrees) {
                    store(p, r.to(Stage.CLEAN, 0).withClean(0));
                    says(p, tutor, "duston.clean.begin");
                    news(p, "clean.begin");
                    HoleAdvancements.award(p, "devil/ten_days");
                } else {
                    says(p, tutor, "duston.oath");
                    note(p, "oath.terms");
                    note(p, "oath.agree");
                }
            }
            case CLEAN -> {
                says(p, tutor, "duston.clean", r.day());
                status(p);
            }
            case PASSED -> {
                if (agrees) graduate(tutor, p, r);
                else {
                    says(p, tutor, "duston.passed");
                    DevilForm.preview(p);
                    note(p, "passed.agree");
                }
            }
            case DEVIL -> {
                if (agrees && !hasCertificate(p)) {
                    says(p, tutor, "duston.reissue");
                    ItemHandlerHelper.giveItemToPlayer(p, DevilCertificateItem.madeOutTo(p));
                } else says(p, tutor, "duston.devil");
            }
            case FAILED -> {
                if (r.timer() > 0) says(p, tutor, "duston.failed", time(r.timer()));
                else if (agrees) {
                    store(p, r.begin(Stage.MEAT));
                    says(p, tutor, "duston.retry");
                    news(p, "meat.begin", DevilRules.MEAT_PORTIONS);
                } else {
                    says(p, tutor, "duston.failed.ready");
                    note(p, "failed.agree");
                }
            }
        }
        return true;
    }

    private static void door(CastEntity tutor, ServerPlayer p, boolean agrees) {
        List<Requirement> asked = requirements(p);
        boolean ready = asked.stream().allMatch(Requirement::met);
        if (ready && agrees) {
            store(p, of(p).begin(Stage.ARMOR));
            says(p, tutor, "duston.begin");
            news(p, "armor.begin", days(DevilRules.ARMOR_TICKS), DevilRules.MARCH_BLOCKS);
            HoleAdvancements.award(p, "devil/exam_begun");
            if (!of(p).suitLent()) lendSuit(tutor, p);
            return;
        }
        says(p, tutor, agrees ? "duston.not_ready" : ready ? "duston.offer.ready" : "duston.offer");
        for (Requirement q : asked) p.sendSystemMessage(q.line());
        if (ready) note(p, "offer.agree");
    }

    private static void lendSuit(CastEntity tutor, ServerPlayer p) {
        store(p, of(p).withSuitLent());
        for (var piece : DevilContent.SUIT) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(piece.get()));
        says(p, tutor, "duston.suit");
    }

    private static void graduate(CastEntity tutor, ServerPlayer p, DevilRecord r) {
        store(p, r.to(Stage.DEVIL, 0));
        ItemHandlerHelper.giveItemToPlayer(p, DevilCertificateItem.madeOutTo(p));
        says(p, tutor, "duston.graduate", p.getDisplayName());
        news(p, "devil.begin");
        HoleAdvancements.award(p, "devil/passed");
        ServerLevel level = p.serverLevel();
        level.playSound(null, p, SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5F, 1.4F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 60, 0.5, 0.9, 0.5, 0.02);
        p.setHealth(p.getMaxHealth());
        for (ServerPlayer other : p.server.getPlayerList().getPlayers()) if (other != p) news(other, "devil.heard", p.getDisplayName());
    }

    private static boolean hasCertificate(ServerPlayer p) {
        return p.getInventory().contains(stack -> stack.is(DevilContent.CERTIFICATE.get()));
    }

    /** Which way to go, in Hell: at most twice a minute, for a locator's work is not free. */
    private static void locate(ServerPlayer p, ResourceKey<Structure> kind, String key) {
        Live live = live(p);
        long now = p.server.getTickCount();
        if (live.located != Long.MIN_VALUE && now - live.located < 600) return;
        live.located = now;
        BlockPos at = ExamSite.nearest(p.serverLevel(), p.blockPosition(), kind);
        if (at == null) return;
        double dx = at.getX() - p.getX(), dz = at.getZ() - p.getZ();
        String[] names = {"south", "southwest", "west", "northwest", "north", "northeast", "east", "southeast"};
        int octant = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45), 8);
        note(p, key, (int) (Math.round(Math.sqrt(dx * dx + dz * dz) / 10) * 10), Component.translatable("exam.dorohedoro.way." + names[octant]), at.getX(), at.getZ());
    }

    /** Where the player stands, in a line or two. */
    static void status(ServerPlayer p) {
        DevilRecord r = of(p);
        switch (r.stage()) {
            case NONE -> note(p, r.timer() > 0 ? "status.stripped" : "status.none", time(r.timer()));
            case ARMOR -> note(p, "status.armor", time(r.armorTicks()), time(DevilRules.ARMOR_TICKS), r.marchCm() / 100, DevilRules.MARCH_BLOCKS);
            case BATS -> note(p, "status.bats", r.rounds(), DevilRules.BAT_ROUNDS);
            case MEAT -> note(p, "status.meat", r.meat(), DevilRules.MEAT_PORTIONS);
            case OATH -> note(p, "status.oath");
            case CLEAN -> note(p, "status.clean", r.day(), DevilRules.CLEAN_TICKS / DevilRules.DAY, time(DevilRules.CLEAN_TICKS - r.cleanTicks()));
            case PASSED -> note(p, "status.passed");
            case DEVIL -> note(p, r.guise() ? "status.guise" : "status.devil");
            case FAILED -> note(p, r.timer() > 0 ? "status.failed" : "status.failed.ready", time(r.timer()));
        }
    }

    /** Ticks as time at the controls: "3 h 20 min", "12 min", "under a minute". */
    static Component time(int ticks) {
        int minutes = ticks / 1200;
        if (minutes < 1) return Component.translatable("exam.dorohedoro.time.soon");
        return minutes < 60 ? Component.translatable("exam.dorohedoro.time.minutes", minutes)
                : Component.translatable("exam.dorohedoro.time.hours", minutes / 60, minutes % 60);
    }

    private static int days(int ticks) {
        return ticks / DevilRules.DAY;
    }

    // ------------------------------------------------------------ the clocks

    private static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        DevilRecord r = of(p);
        if (r.idle()) return;
        if (p.tickCount % 20 == 0) DevilForm.reconcile(p, r);
        if (p.tickCount % 10 == 0 && r.carry() > 0) checkCarry(p, r);
        if (r.stage() == Stage.BATS && p.tickCount % DevilRules.ROOST_EVERY == 0) {
            ExamSite site = ExamSite.at(p.serverLevel(), p.blockPosition());
            if (site != null) site.upkeep(p.serverLevel());
        }
        if (atTheControls(p)) count(p);
    }

    /**
     * Whether this tick is one of play: the player alive, in the world, and not gone from the keyboard. A tick sprint
     * ({@code /tick sprint}) and a frozen game count for nothing.
     */
    private static boolean atTheControls(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator()) return false;
        if (!p.server.tickRateManager().runsNormally() || p.server.tickRateManager().isSprinting()) return false;
        Live live = live(p);
        if (live.yaw != p.getYRot() || live.pitch != p.getXRot() || live.action != p.getLastActionTime()) {
            live.yaw = p.getYRot();
            live.pitch = p.getXRot();
            live.action = p.getLastActionTime();
            if (live.still >= DevilRules.IDLE_TICKS) note(p, "clock.on");
            live.still = 0;
            return true;
        }
        if (++live.still == DevilRules.IDLE_TICKS) note(p, "clock.off");
        return live.still < DevilRules.IDLE_TICKS;
    }

    /** One tick of play, for whichever clock is running. */
    private static void count(ServerPlayer p) {
        DevilRecord r = of(p);
        switch (r.stage()) {
            case NONE, FAILED, MEAT -> {
                if (r.timer() == 0) return;
                store(p, r.withTimer(r.timer() - 1));
                if (r.timer() == 1) note(p, r.stage() == Stage.MEAT ? "meat.ready" : "wait.over");
            }
            case ARMOR -> wear(p, r);
            case CLEAN -> abstain(p, r);
            case DEVIL -> {
                if (r.timer() > 0) store(p, r.timer() > 1 ? r.withTimer(r.timer() - 1)
                        : r.withOffenses(r.offenses() - 1).withTimer(r.offenses() > 1 ? DevilRules.DAY : 0));
            }
            default -> { }
        }
    }

    private static void wear(ServerPlayer p, DevilRecord r) {
        if (!DevilContent.fullSuit(p)) {
            int off = Math.min(r.timer() + 1, DevilRules.ARMOR_REST + 1);
            if (off == DevilRules.ARMOR_REST && r.armorTicks() > 0) note(p, "armor.slipping");
            store(p, r.withTimer(off).withArmor(off > DevilRules.ARMOR_REST ? r.armorTicks() - 1 : r.armorTicks(), r.marchCm()));
            return;
        }
        int worn = r.armorTicks() + 1;
        DevilRecord next = r.withTimer(0).withArmor(worn, r.marchCm());
        store(p, next);
        if (worn == DevilRules.ARMOR_TICKS / 2) note(p, "armor.half");
        armorDone(p, next);
    }

    private static void armorDone(ServerPlayer p, DevilRecord r) {
        if (r.armorTicks() < DevilRules.ARMOR_TICKS || r.marchCm() < DevilRules.MARCH_BLOCKS * 100) return;
        store(p, r.to(Stage.BATS, 0));
        news(p, "bats.begin", DevilRules.BAT_ROUNDS);
        HoleAdvancements.award(p, "devil/armor_done");
    }

    /** Every block covered on foot: it tires whoever wears the suit, and counts for a candidate in all of it. */
    private static void covered(StatAwardEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getStat().getType() != Stats.CUSTOM || !ON_FOOT.contains(e.getStat().getValue())) return;
        int pieces = DevilContent.suitPieces(p);
        if (pieces == 0) return;
        // The event comes before the statistic is written and carries its new total, not the step.
        int step = e.getValue() - p.getStats().getValue(e.getStat());
        if (step <= 0) return;
        p.causeFoodExhaustion(step * 0.01F * DevilRules.ARMOR_TIRE * pieces);
        DevilRecord r = of(p);
        if (r.stage() != Stage.ARMOR || r.marchCm() >= DevilRules.MARCH_BLOCKS * 100 || !DevilContent.fullSuit(p)) return;
        DevilRecord next = r.withArmor(r.armorTicks(), r.marchCm() + step);
        store(p, next);
        if (next.marchCm() >= DevilRules.MARCH_BLOCKS * 100) {
            note(p, "armor.marched", DevilRules.MARCH_BLOCKS);
            armorDone(p, next);
        }
    }

    private static void abstain(ServerPlayer p, DevilRecord r) {
        DevilRecord next = r.withClean(r.cleanTicks() + 1);
        if (next.cleanTicks() >= DevilRules.CLEAN_TICKS) {
            store(p, next.to(Stage.PASSED, 0));
            note(p, "growth." + DevilRules.GROWTH_STEPS);
            news(p, "passed");
            HoleAdvancements.award(p, "devil/ten_days_done");
            grow(p);
            return;
        }
        store(p, next);
        if (next.growth() > r.growth()) {
            note(p, "growth." + next.growth());
            grow(p);
        }
        if (next.cleanTicks() % DevilRules.DAY == 0) news(p, "clean.day", next.day(), DevilRules.CLEAN_TICKS / DevilRules.DAY);
    }

    private static void grow(ServerPlayer p) {
        p.serverLevel().playSound(null, p, SoundEvents.BONE_BLOCK_BREAK, SoundSource.PLAYERS, 0.8F, 0.6F);
        p.serverLevel().sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getEyeY() + 0.3, p.getZ(), 12, 0.2, 0.15, 0.2, 0.01);
    }

    // ------------------------------------------------------------ magic

    /**
     * Reported by the smoke engine for every technique that comes off, and by a Smoke Door. During the ten days it is the
     * end of the attempt [CANON: magic disqualifies; it was how Noi failed].
     */
    public static void usedMagic(ServerPlayer p) {
        DevilRecord r = of(p);
        if (r.stage() != Stage.CLEAN) return;
        int day = r.day();
        store(p, r.to(Stage.FAILED, DevilRules.RETRY_WAIT));
        p.sendSystemMessage(Component.translatable("exam.dorohedoro.failed", day).withStyle(ChatFormatting.RED));
        note(p, "failed.next", time(DevilRules.RETRY_WAIT));
        HoleAdvancements.award(p, "devil/failed");
        p.serverLevel().playSound(null, p, SoundEvents.BONE_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 0.5F);
        p.serverLevel().sendParticles(ParticleTypes.POOF, p.getX(), p.getEyeY() + 0.3, p.getZ(), 16, 0.25, 0.2, 0.25, 0.01);
    }

    /** Bottling smoke and breaking a bottle are magic too; a hand on the wrong item is no way to fail, so it is stopped. */
    private static void flask(PlayerInteractEvent.RightClickItem e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || of(p).stage() != Stage.CLEAN) return;
        if (!(e.getItemStack().getItem() instanceof FilledSmokeFlaskItem) && !(e.getItemStack().getItem() instanceof EmptySmokeFlaskItem)) return;
        note(p, "clean.flask");
        e.setCancellationResult(InteractionResult.FAIL);
        e.setCanceled(true);
        p.inventoryMenu.sendAllDataToRemote();
    }

    // ------------------------------------------------------------ the bats

    /** A player with an empty hand on a bat: up it comes, if everything is right. */
    static void lift(ServerPlayer p, GiantBatEntity bat) {
        DevilRecord r = of(p);
        if (r.stage() != Stage.BATS) note(p, "bat.not_yours");
        else if (GiantBatEntity.carriedBy(p) != null) note(p, "bat.one_at_a_time");
        else if (bat.asleep()) note(p, "bat.sleeping", time(bat.sleepLeft()));
        else if (!bat.calm()) note(p, "bat.not_fed");
        else if (!DevilContent.fullSuit(p)) note(p, "bat.no_suit");
        else {
            ExamSite site = ExamSite.at(p.serverLevel(), bat.blockPosition());
            if (site == null || !site.atRoost(p.blockPosition())) note(p, "bat.not_home");
            else if (bat.climbOn(p)) {
                store(p, r.withCarry(1));
                DevilForm.reconcile(p, of(p));
                note(p, "bat.lifted");
            }
        }
    }

    static void batFed(ServerPlayer p, GiantBatEntity bat) {
        DevilRecord r = of(p);
        if (bat.getVehicle() != p) {
            if (r.stage() == Stage.BATS) note(p, "bat.fed");
            return;
        }
        ExamSite site = ExamSite.at(p.serverLevel(), p.blockPosition());
        if (r.carry() == 1 && site != null && site.atTop(p.blockPosition())) {
            store(p, r.withCarry(2));
            note(p, "bat.fed_at_top");
        } else note(p, "bat.fed_on_back");
    }

    /** Twice a second for a carrier: the way down ends at the roost, and a bat that is gone is gone. */
    private static void checkCarry(ServerPlayer p, DevilRecord r) {
        GiantBatEntity bat = GiantBatEntity.carriedBy(p);
        if (bat == null) {
            lostBat(p, "bat.gone");
            return;
        }
        if (!DevilContent.fullSuit(p) || r.stage() != Stage.BATS) {
            bat.climbOff(null, false);
            lostBat(p, "bat.suit_off");
            return;
        }
        if (r.carry() != 2) return;
        ExamSite site = ExamSite.at(p.serverLevel(), p.blockPosition());
        if (site == null || !site.atRoost(p.blockPosition())) return;
        bat.climbOff(site, true);
        DevilRecord next = r.withCarry(0).withRounds(r.rounds() + 1);
        store(p, next);
        DevilForm.reconcile(p, next);
        if (next.rounds() < DevilRules.BAT_ROUNDS) {
            news(p, "bats.round", next.rounds(), DevilRules.BAT_ROUNDS);
            return;
        }
        store(p, next.to(Stage.MEAT, 0));
        news(p, "meat.begin", DevilRules.MEAT_PORTIONS);
        HoleAdvancements.award(p, "devil/bats_done");
    }

    /** The bat is off the player's back before its time; that climb does not count. */
    static void lostBat(ServerPlayer p, String why) {
        DevilRecord r = of(p);
        if (r.carry() == 0) return;
        store(p, r.withCarry(0));
        DevilForm.reconcile(p, of(p));
        note(p, why);
    }

    // ------------------------------------------------------------ the meat

    /** Whether a candidate can face another portion yet. Anyone else may eat as they like. */
    static boolean stomachReady(ServerPlayer p) {
        DevilRecord r = of(p);
        if (r.stage() != Stage.MEAT || r.timer() == 0) return true;
        note(p, "meat.wait", time(r.timer()));
        return false;
    }

    static void ateMeat(ServerPlayer p) {
        DevilRecord r = of(p);
        if (r.stage() == Stage.DEVIL) return; // Home cooking.
        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300));
        p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 600));
        if (r.stage() != Stage.MEAT) {
            if (r.stage() == Stage.ARMOR || r.stage() == Stage.BATS) note(p, "meat.early");
            return;
        }
        DevilRecord next = r.withMeat(r.meat() + 1).withTimer(DevilRules.MEAT_WAIT);
        if (next.meat() < DevilRules.MEAT_PORTIONS) {
            store(p, next);
            news(p, "meat.portion", next.meat(), DevilRules.MEAT_PORTIONS);
            return;
        }
        store(p, next.to(Stage.OATH, 0));
        news(p, "oath.begin");
        HoleAdvancements.award(p, "devil/meat_done");
    }

    /**
     * The Store's meat [CANON: the Store butchers Devils who fell from grace and sells the parts]. A candidate cuts
     * portions from what hangs and lies in the shop; the display stays, and each Store gives one candidate only so much.
     */
    private static void cutMeat(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getHand() != InteractionHand.MAIN_HAND) return;
        // The first portion lands in the empty hand that cut it; that hand may go on cutting.
        if (!e.getItemStack().isEmpty() && !e.getItemStack().is(DevilContent.DEVIL_MEAT.get())) return;
        if (!e.getLevel().getBlockState(e.getPos()).is(Blocks.NETHER_WART_BLOCK)) return;
        DevilRecord r = of(p);
        if (r.stage() != Stage.MEAT) return;
        HellLandmarkStructure.Piece store = ExamSite.landmark(p.serverLevel(), e.getPos(), HellLandmarkStructure.STORE_KEY);
        if (store == null) return;
        e.setCancellationResult(InteractionResult.SUCCESS);
        e.setCanceled(true);
        long id = BlockPos.asLong(store.x0(), 0, store.z0());
        if (r.cutsAt(id) >= DevilRules.CUTS_PER_STORE) {
            note(p, "meat.enough");
            return;
        }
        store(p, r.withCut(id));
        ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(DevilContent.DEVIL_MEAT.get()));
        note(p, "meat.cut");
        p.serverLevel().playSound(null, e.getPos(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.BLOCKS, 1.0F, 0.7F);
    }

    // ------------------------------------------------------------ coming and going

    private static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        DevilRecord r = of(p);
        DevilForm.reconcile(p, r);
        if (r.carry() == 0) return;
        // The bat left the game with its carrier; here it is again.
        GiantBatEntity bat = DevilContent.GIANT_BAT.get().create(p.serverLevel());
        if (bat == null) return;
        bat.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
        bat.calmFor(DevilRules.BAT_CALM_ON_RETURN);
        p.serverLevel().addFreshEntity(bat);
        bat.climbOn(p);
    }

    private static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        LIVE.remove(e.getEntity().getUUID());
        GiantBatEntity bat = GiantBatEntity.carriedBy(e.getEntity());
        if (bat != null) bat.discard();
    }

    /** True if this is the player's second yes within ten seconds; the first only asks. */
    static boolean confirmed(ServerPlayer p) {
        Live live = live(p);
        long now = p.server.getTickCount();
        boolean yes = live.asked != Long.MIN_VALUE && now - live.asked <= 200;
        live.asked = yes ? Long.MIN_VALUE : now;
        return yes;
    }
}
