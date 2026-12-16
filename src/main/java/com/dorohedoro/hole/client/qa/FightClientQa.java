package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.entity.CastEntity;
import com.dorohedoro.hole.entity.CastEntity.Who;
import com.dorohedoro.hole.entity.EnGoonEntity;
import com.dorohedoro.hole.entity.TurkeyDollEntity;
import com.dorohedoro.hole.entity.fight.FightAnim;
import com.dorohedoro.hole.entity.fight.Fighter;
import com.dorohedoro.hole.entity.fight.Move;
import com.dorohedoro.hole.registry.ModEntities;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * {@code -Pqa_mode=fights}: every fighter in turn on a fenced floor, against a training husk (rooted to the spot, with a
 * thousand health). Each walks across first, then fights. Photographed ({@code qa-fight-<who>-*.png}): the walk, the
 * guard, blows on the tick they land, a cast at the end of its wind-up and as its smoke leaves. Checked: a blow or
 * spell landed on the husk, and each one's magic did what it does in the series (Duston's turned the husk into an
 * animal, GuraGura's lifted it, Turkey's cooked a doll, Kikurage raised a fallen Fujita, Noi mended a goon...).
 */
final class FightClientQa {
    private FightClientQa() {}

    private record Subject(String id, EntityType<?> type, Who who) {}

    private static final List<Subject> SUBJECTS = new ArrayList<>();

    static {
        for (Who w : new Who[]{Who.SHIN, Who.NOI, Who.EN, Who.EBISU, Who.FUJITA, Who.TURKEY, Who.HARU, Who.DUSTON, Who.MOROKU,
                Who.GURAGURA, Who.BEELZEBUB, Who.DEVIL, Who.CHIDARUMA, Who.KIKURAGE, Who.JONSON})
            SUBJECTS.add(new Subject(w.id, null, w));
    }

    private static final int START = 100, WINDOW = 260, ARMED = 60, CHECK = WINDOW - 20;
    private static int bx, by, bz;
    private static int strikes, casts;
    private static boolean guardShot, walkShot, strideShot, windShot, castShot;
    private static int lastSerial;
    private static final Set<Move> shotMoves = new HashSet<>();
    private static double huskStartY, huskTopY;
    private static int passes, fails;

    /** {@code -Pqa_mode=fights:<id>,<id>...} runs only those fighters (entity ids: shin, en_goon...), in the usual order. */
    private static final List<String> ONLY = ClientQa.MODE.startsWith("fights:") ? List.of(ClientQa.MODE.substring(7).split(",")) : List.of();

    private static Subject subject(int i) {
        if (!ONLY.isEmpty()) {
            int n = 0;
            for (int k = 0; k < SUBJECTS.size() + 3; k++) {
                Subject s = all(k);
                if (ONLY.contains(s.id) && n++ == i) return s;
            }
            return null;
        }
        return all(i);
    }

    private static Subject all(int i) {
        if (i < SUBJECTS.size()) return SUBJECTS.get(i);
        int extra = i - SUBJECTS.size();
        return switch (extra) {
            case 0 -> new Subject("en_goon", ModEntities.EN_GOON.get(), null);
            case 1 -> new Subject("cross_eyes", ModEntities.CROSS_EYES.get(), null);
            case 2 -> new Subject("militia_member", ModEntities.MILITIA.get(), null);
            default -> null;
        };
    }

    private static int count() {
        if (ONLY.isEmpty()) return SUBJECTS.size() + 3;
        int n = 0;
        for (int k = 0; k < SUBJECTS.size() + 3; k++) if (ONLY.contains(all(k).id)) n++;
        return n;
    }

    private static AABB arena() {
        return new AABB(bx - 12, by - 2, bz - 8, bx + 12, by + 8, bz + 8);
    }

    private static void result(boolean ok, String name, String detail) {
        if (ok) passes++;
        else fails++;
        log((ok ? "PASS " : "FAIL ") + name + ": " + detail);
    }

    static void script(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "gamerule mobGriefing true");
            command(mc, "weather clear");
            command(mc, "time set 6000");
            command(mc, "gamemode spectator @a");
            mc.options.hideGui = true;
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            by = (int) Math.floor(ClientQa.home.y) + 40;
        } else if (t == 60) {
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:grass_block", bx - 10, by, bz - 6, bx + 10, by, bz + 6));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", bx - 10, by + 1, bz - 6, bx + 10, by + 6, bz + 6));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:oak_fence", bx - 10, by + 1, bz - 6, bx + 10, by + 1, bz - 6));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:oak_fence", bx - 10, by + 1, bz - 6, bx - 10, by + 1, bz + 6));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:oak_fence", bx + 10, by + 1, bz - 6, bx + 10, by + 1, bz + 6));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:oak_fence", bx - 10, by + 1, bz + 6, bx + 10, by + 1, bz + 6));
            command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 14", bx + 0.5, by + 3.4, bz + 10.5));
        }
        // Another program taking the window can open the pause menu, and a paused game stalls the fights.
        if (t > 40 && mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (t < START || server == null) return;
        int i = (t - START) / WINDOW, off = (t - START) % WINDOW;
        if (i >= count()) {
            if (off == 10) {
                log("fights: " + passes + " passed, " + fails + " failed");
                log("fights check complete, quitting");
                mc.stop();
            }
            return;
        }
        Subject s = subject(i);
        if (off == 0) {
            strikes = casts = 0;
            guardShot = walkShot = strideShot = windShot = castShot = false;
            shotMoves.clear();
            lastSerial = 0;
            server.execute(() -> setUp(server, s));
        } else if (off == 8) {
            server.execute(() -> {
                Mob m = subjectMob(server, s);
                if (m != null) m.getNavigation().moveTo(bx + 6.5, by + 1, bz + 0.5, 0.9);
            });
        } else if (off == ARMED) {
            server.execute(() -> arm(server, s));
        } else if (off == CHECK) {
            server.execute(() -> check(server, s));
            result(strikes + casts > 0, s.id + "_fought", strikes + " blows and " + casts + " casts seen on the client");
        } else if (off > 8 && mc.level != null) {
            watch(mc, s, off);
        }
    }

    private static ServerLevel level(MinecraftServer server) {
        return server.overworld();
    }

    private static Mob subjectMob(MinecraftServer server, Subject s) {
        for (Entity e : level(server).getEntities((Entity) null, arena(), e -> e instanceof Mob && e instanceof Fighter && matches(e, s))) return (Mob) e;
        return null;
    }

    private static boolean matches(Entity e, Subject s) {
        return s.who != null ? e instanceof CastEntity c && c.who == s.who : e.getType() == s.type;
    }

    private static <T extends Mob> T spawn(ServerLevel level, EntityType<T> type, double x, double z, float yaw) {
        T m = type.create(level);
        if (m == null) return null;
        m.moveTo(x, by + 1, z, yaw, 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.COMMAND, null);
        m.setPersistenceRequired();
        level.addFreshEntity(m);
        return m;
    }

    private static void setUp(MinecraftServer server, Subject s) {
        ServerLevel level = level(server);
        for (Entity e : level.getEntities((Entity) null, arena(), e -> !(e instanceof Player))) e.discard();
        // Mushrooms from En's turn, cleared for the next.
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), String.format(Locale.ROOT,
                "fill %d %d %d %d %d %d minecraft:air replace minecraft:red_mushroom", bx - 9, by + 1, bz - 5, bx + 9, by + 6, bz + 5));
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), String.format(Locale.ROOT,
                "fill %d %d %d %d %d %d minecraft:air replace minecraft:brown_mushroom", bx - 9, by + 1, bz - 5, bx + 9, by + 6, bz + 5));
        @SuppressWarnings("unchecked")
        EntityType<? extends Mob> type = s.who != null ? ModEntities.CAST.get(s.who).get() : (EntityType<? extends Mob>) s.type;
        Mob m = spawn(level, type, bx - 6.5, bz + 0.5, -90F);
        if (m != null) {
            m.restrictTo(m.blockPosition(), 16);
            if (m instanceof EnGoonEntity) m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
        }
        log("fights: " + s.id + " set up");
    }

    private static void arm(MinecraftServer server, Subject s) {
        ServerLevel level = level(server);
        Mob m = subjectMob(server, s);
        if (m == null) {
            log("FAIL " + s.id + "_spawned: not found in the arena");
            fails++;
            return;
        }
        double hx = m.getX() + (m.getX() > bx ? -3.0 : 3.0);
        Husk husk = spawn(level, EntityType.HUSK, hx, m.getZ(), 90F);
        if (husk == null) return;
        // Rooted, not frozen: a mob with no AI ignores gravity and knockback, and those are what some magic does.
        husk.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, -1, 10, false, false));
        husk.setSilent(true);
        // A spawn can come out a baby, and Haru's magic turns a baby back into an adult.
        husk.setBaby(false);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        husk.setHealth(1000);
        huskStartY = husk.getY();
        huskTopY = husk.getY();
        if (s.who == Who.CHIDARUMA) {
            husk.moveTo(m.getX() + 1.6, m.getY(), m.getZ());
            m.hurt(m.damageSources().mobAttack(husk), 1F);
            return;
        }
        if (s.who == Who.KIKURAGE) {
            CastEntity fujita = spawn(level, ModEntities.CAST.get(Who.FUJITA).get(), m.getX() + 1.5, m.getZ() - 1.5, 0F);
            if (fujita != null) fujita.setHealth(fujita.getMaxHealth() * 0.5F);
            return;
        }
        if (s.who == Who.NOI) {
            EnGoonEntity goon = spawn(level, ModEntities.EN_GOON.get(), m.getX(), m.getZ() - 2.5, 0F);
            if (goon != null) goon.setHealth(goon.getMaxHealth() * 0.4F);
        }
        m.setTarget(husk);
    }

    /** Pictures on the client: the walk, the guard, each kind of blow as it lands, a cast's wind-up and release. */
    private static void watch(Minecraft mc, Subject s, int off) {
        LivingEntity e = null;
        for (Entity c : mc.level.getEntities((Entity) null, arena(), c -> c instanceof Fighter && matches(c, s))) e = (LivingEntity) c;
        if (e == null) return;
        if (off % 3 == 0) follow(mc, e);
        if (!walkShot && off >= 26 && e.walkAnimation.speed() > 0.25F) {
            shot(mc, "fight-" + s.id + "-walk");
            walkShot = true;
        }
        // Mid-stride, the legs at their widest: where legs come loose from the hips or sink into the ground.
        float stride = e instanceof CastEntity c && c.who.groups.contains("robe") ? 0.7F : 1F;
        if (!strideShot && off >= 26 && e.walkAnimation.speed() > 0.35F
                && Math.abs(Mth.cos(e.walkAnimation.position() * 0.6662F / stride)) > 0.95F) {
            shot(mc, "fight-" + s.id + "-stride");
            strideShot = true;
        }
        if (s.who == Who.KIKURAGE && off == 110 && mc.getSingleplayerServer() != null) {
            MinecraftServer server = mc.getSingleplayerServer();
            server.execute(() -> {
                Mob k = subjectMob(server, s);
                for (CastEntity f : level(server).getEntitiesOfClass(CastEntity.class, arena(), c -> c.who == Who.FUJITA)) f.kill();
                for (Husk h : level(server).getEntitiesOfClass(Husk.class, arena())) if (k != null) k.hurt(k.damageSources().mobAttack(h), 1F);
            });
        }
        for (Husk h : mc.level.getEntitiesOfClass(Husk.class, arena())) huskTopY = Math.max(huskTopY, h.getY());
        FightAnim f = ((Fighter) e).fight();
        Move m = f.move();
        if (m != Move.NONE && f.serial() != lastSerial && f.age() >= f.impactTick(m) - 1) {
            if (m.cast()) {
                if (!windShot) {
                    shot(mc, "fight-" + s.id + "-cast-windup");
                    windShot = true;
                }
            }
        }
        if (m != Move.NONE && f.serial() != lastSerial && f.age() >= f.impactTick(m)) {
            lastSerial = f.serial();
            if (m.cast()) {
                casts++;
            } else {
                strikes++;
                if (shotMoves.size() < 3 && shotMoves.add(m)) shot(mc, "fight-" + s.id + "-" + m.name().toLowerCase(Locale.ROOT));
            }
        }
        if (m.cast() && !castShot && windShot && f.age() >= f.impactTick(m) + 3) {
            shot(mc, "fight-" + s.id + "-cast");
            castShot = true;
        }
        if (!guardShot && off > ARMED + 30 && m == Move.NONE && e instanceof Mob mob && mob.isAggressive()) {
            shot(mc, "fight-" + s.id + "-guard");
            guardShot = true;
        }
    }

    /** The camera side-on to the fight, close: between the fighter and the husk, a few blocks back. */
    private static void follow(Minecraft mc, LivingEntity e) {
        double cx = e.getX(), cz = e.getZ();
        for (Husk h : mc.level.getEntitiesOfClass(Husk.class, arena())) {
            cx = (cx + h.getX()) / 2;
            cz = (cz + h.getZ()) / 2;
        }
        double back = 3.2 + e.getBbHeight() * 0.9, up = e.getBbHeight() * 0.75;
        command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 12", cx, by + 1 + up - 1.1, cz + back));
    }

    private static void check(MinecraftServer server, Subject s) {
        ServerLevel level = level(server);
        List<Husk> husks = level.getEntitiesOfClass(Husk.class, s.who == Who.CHIDARUMA ? arena().inflate(48) : arena());
        Husk husk = husks.isEmpty() ? null : husks.get(0);
        String health = husk == null ? "no husk" : String.format(Locale.ROOT, "husk at %.0f of 1000", husk.getHealth());
        if (s.who == null) {
            result(husk != null && husk.getHealth() < 1000, s.id + "_hit_the_husk", health);
            return;
        }
        switch (s.who) {
            case DUSTON -> {
                long critters = level.getEntitiesOfClass(Mob.class, arena(), e -> e.getType() == EntityType.CHICKEN || e.getType() == EntityType.RABBIT
                        || e.getType() == EntityType.PIG || e.getType() == EntityType.FROG || e.getType() == EntityType.SHEEP).size();
                result(husk == null && critters == 1, "duston_transforms", (husk == null ? "the husk is gone" : health) + ", " + critters + " animal in its place");
            }
            case CHIDARUMA -> result(husk != null && husk.hasEffect(MobEffects.SLOW_FALLING), "chidaruma_flicks",
                    husk == null ? "no husk" : "husk slow-falling " + husk.hasEffect(MobEffects.SLOW_FALLING));
            case KIKURAGE -> {
                long fujitas = level.getEntitiesOfClass(CastEntity.class, arena(), c -> c.who == Who.FUJITA && c.isAlive()).size();
                result(fujitas == 1, "kikurage_raises_the_dead", fujitas + " Fujita standing after he was killed");
            }
            case NOI -> {
                List<EnGoonEntity> goons = level.getEntitiesOfClass(EnGoonEntity.class, arena());
                boolean mended = !goons.isEmpty() && goons.get(0).getHealth() > goons.get(0).getMaxHealth() * 0.4F + 1;
                result(mended, "noi_mends", goons.isEmpty() ? "no goon" : String.format(Locale.ROOT, "goon at %.0f of %.0f, left at %.0f",
                        goons.get(0).getHealth(), goons.get(0).getMaxHealth(), goons.get(0).getMaxHealth() * 0.4F));
                result(husk != null && husk.getHealth() < 1000, "noi_hit_the_husk", health);
            }
            case TURKEY -> {
                int dolls = level.getEntitiesOfClass(TurkeyDollEntity.class, arena()).size();
                result(dolls >= 1, "turkey_cooks_a_doll", dolls + " doll(s)");
                result(husk != null && husk.getHealth() < 1000, "turkey_hit_the_husk", health);
            }
            case EN -> {
                int shrooms = 0;
                for (int x = bx - 9; x <= bx + 9; x++)
                    for (int z = bz - 5; z <= bz + 5; z++)
                        for (int y = by + 1; y <= by + 2; y++) {
                            var b = level.getBlockState(new net.minecraft.core.BlockPos(x, y, z));
                            if (b.is(Blocks.RED_MUSHROOM) || b.is(Blocks.BROWN_MUSHROOM)) shrooms++;
                        }
                result(husk != null && husk.getHealth() < 1000 && husk.getPersistentData().contains("dorohedoro:en_spores"), "en_spores", health + ", spores "
                        + (husk != null && husk.getPersistentData().contains("dorohedoro:en_spores")));
                result(shrooms > 0, "en_grows_mushrooms", shrooms + " mushrooms on the floor");
            }
            case EBISU -> result(husk != null && husk.hasEffect(MobEffects.DAMAGE_BOOST), "ebisu_turns_berserk",
                    husk == null ? "no husk" : health + ", strength " + husk.hasEffect(MobEffects.DAMAGE_BOOST));
            case GURAGURA -> {
                result(husk != null && husk.getHealth() < 1000, "guragura_hit_the_husk", health);
                result(huskTopY > huskStartY + 1.5, "guragura_lifts", String.format(Locale.ROOT, "husk rose %.1f blocks", huskTopY - huskStartY));
            }
            // A husk is a zombie: her magic makes the grown one a child again [CANON: age-reverting], no weakness needed.
            case HARU -> result(husk != null && (husk.isBaby() || husk.hasEffect(MobEffects.WEAKNESS)), "haru_ages", husk == null ? "no husk"
                    : health + ", baby " + husk.isBaby() + ", weakness " + husk.hasEffect(MobEffects.WEAKNESS));
            default -> result(husk != null && husk.getHealth() < 1000, s.id + "_hit_the_husk", health);
        }
    }
}
