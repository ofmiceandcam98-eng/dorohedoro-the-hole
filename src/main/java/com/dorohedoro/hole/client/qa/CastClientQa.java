package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.entity.CastEntity;
import com.dorohedoro.hole.entity.CastEntity.Who;
import com.dorohedoro.hole.worldgen.RealmBiomes;
import com.dorohedoro.hole.worldgen.hell.HellLandmarkStructure;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * The Hell tour's cast stage. En's family at home in the mansion: a census, a portrait of each, and the family and the
 * goons turning on whoever strikes one of them. The Devils' Hall in Hell: found, built, the Devils at their places,
 * shots inside and out. Devils taking no harm when struck but turning on the striker, and Chidaruma flicking the
 * striker away.
 */
final class CastClientQa {
    private CastClientQa() {}

    static final int LENGTH = 860;
    private static int mx, my, mz, hx, hy, hz;
    private static boolean hallFound;

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    /** Stands the camera at a spot and turns it to the nearest of the cast named, if one is near. */
    private static void look(MinecraftServer server, ServerLevel level, double x, double y, double z, Who who, float yaw, float pitch) {
        List<CastEntity> found = level.getEntitiesOfClass(CastEntity.class, new AABB(x - 40, y - 20, z - 40, x + 40, y + 20, z + 40), c -> c.who == who);
        if (!found.isEmpty()) {
            CastEntity c = found.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(x, y, z))).get();
            double dx = c.getX() - x, dz = c.getZ() - z, dy = c.getY() + c.getBbHeight() * 0.6 - (y + 1.62);
            yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90F;
            pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        } else log("note: no " + who.id + " near " + fmt(x) + ", " + fmt(z) + " to look at");
        player(server).teleportTo(level, x, y, z, yaw, pitch);
    }

    private static void look(MinecraftServer server, boolean hell, double x, double y, double z, Who who, float yaw, float pitch) {
        server.execute(() -> look(server, server.getLevel(hell ? RealmBiomes.HELL : RealmBiomes.SORCERERS_WORLD), x, y, z, who, yaw, pitch));
    }

    /** Counts each character named in a box; true if every one is there at least once. */
    private static boolean census(List<CastEntity> all, Who[] whos, StringBuilder sb) {
        boolean ok = true;
        for (Who w : whos) {
            long n = all.stream().filter(c -> c.who == w).count();
            ok &= n >= 1;
            sb.append(w.display).append(' ').append(n).append(", ");
        }
        return ok;
    }

    static void run(Minecraft mc, MinecraftServer server, int phase, int mansionX, int mansionY, int mansionZ) {
        mx = mansionX;
        my = mansionY;
        mz = mansionZ;
        if (phase == 0) server.execute(() -> {
            ServerPlayer pl = player(server);
            pl.setGameMode(GameType.SPECTATOR);
            pl.teleportTo(server.getLevel(RealmBiomes.SORCERERS_WORLD), mx + 56.5, my + 1, mz + 95.5, 0F, 4F);
        });
        else if (phase == 60) server.execute(() -> {
            ServerLevel sw = server.getLevel(RealmBiomes.SORCERERS_WORLD);
            List<CastEntity> all = sw.getEntitiesOfClass(CastEntity.class, new AABB(mx, my - 4, mz, mx + 112, my + 100, mz + 112));
            StringBuilder sb = new StringBuilder();
            boolean ok = census(all, new Who[]{Who.EN, Who.KIKURAGE, Who.SHIN, Who.NOI, Who.EBISU, Who.FUJITA, Who.TURKEY}, sb);
            log((ok ? "PASS" : "FAIL") + " en_family_home: " + sb.substring(0, sb.length() - 2));
            look(server, sw, mx + 56.5, my + 1, mz + 95.5, Who.EN, 0F, 4F);
        });
        else if (phase == 100) shot(mc, "cast-en-reception");
        else if (phase == 110) look(server, false, mx + 56.5, my + 55, mz + 70.5, Who.SHIN, 0F, 4F);
        else if (phase == 170) shot(mc, "cast-shin-noi-lounge");
        else if (phase == 180) look(server, false, mx + 40.5, my + 1, mz + 71.5, Who.TURKEY, 0F, 4F);
        else if (phase == 240) shot(mc, "cast-turkey-kitchen");
        else if (phase == 250) look(server, false, mx + 76.5, my + 1, mz + 77.5, Who.FUJITA, 0F, 4F);
        else if (phase == 310) shot(mc, "cast-ebisu-fujita-dining");
        else if (phase == 320) server.execute(() -> {
            ServerLevel sw = server.getLevel(RealmBiomes.SORCERERS_WORLD);
            ServerPlayer pl = player(server);
            pl.setGameMode(GameType.SURVIVAL);
            List<CastEntity> fujita = sw.getEntitiesOfClass(CastEntity.class, pl.getBoundingBox().inflate(20), c -> c.who == Who.FUJITA);
            if (fujita.isEmpty()) log("FAIL en_family_rallies: no Fujita near the dining hall");
            else {
                fujita.get(0).hurt(pl.damageSources().playerAttack(pl), 1F);
                List<Mob> mobs = sw.getEntitiesOfClass(Mob.class, pl.getBoundingBox().inflate(24), m -> m.getTarget() == pl);
                long family = mobs.stream().filter(m -> m instanceof CastEntity).count();
                log((mobs.size() >= 3 ? "PASS" : "FAIL") + " en_family_rallies: Fujita struck, " + mobs.size() + " turn on the striker (" + family
                        + " of the family, " + (mobs.size() - family) + " goons)");
                for (Mob m : mobs) m.setTarget(null);
            }
            pl.setGameMode(GameType.SPECTATOR);
        });
        else if (phase == 330) server.execute(() -> findHall(server));
        if (phase > 330 && !hallFound) return;
        if (phase == 390) server.execute(() -> {
            ServerLevel hell = server.getLevel(RealmBiomes.HELL);
            List<CastEntity> all = hell.getEntitiesOfClass(CastEntity.class, new AABB(hx - 2, hy - 4, hz - 2, hx + 50, hy + 30, hz + 50));
            StringBuilder sb = new StringBuilder();
            boolean ok = census(all, new Who[]{Who.CHIDARUMA, Who.HARU, Who.DUSTON, Who.MOROKU, Who.GURAGURA, Who.BEELZEBUB}, sb);
            List<String> lesser = all.stream().filter(c -> c.who == Who.DEVIL).map(c -> c.getCustomName() == null ? "?" : c.getCustomName().getString()).toList();
            ok &= lesser.size() >= 5;
            log((ok ? "PASS" : "FAIL") + " hell_devils_at_home: " + sb + lesser.size() + " lesser Devils (" + String.join(", ", lesser) + ")");
        });
        else if (phase == 400) shot(mc, "hell-devils-hall-front");
        else if (phase == 410) look(server, true, hx + 23.5, hy + 1, hz + 12.5, Who.HARU, 0F, 4F);
        else if (phase == 470) shot(mc, "hell-devils-hall-inside");
        else if (phase == 480) look(server, true, hx + 24.5, hy + 1, hz + 31.5, Who.HARU, 0F, -6F);
        else if (phase == 540) shot(mc, "hell-devils-hall-stage");
        else if (phase == 550) look(server, true, hx + 11.5, hy + 1, hz + 17.5, Who.BEELZEBUB, 90F, 4F);
        else if (phase == 610) shot(mc, "hell-devils-hall-beelzebub");
        else if (phase == 620) look(server, true, hx + 31.5, hy + 1, hz + 28.5, Who.MOROKU, -90F, 4F);
        else if (phase == 680) shot(mc, "hell-devils-hall-bar");
        else if (phase == 690) look(server, true, hx + 23.5, hy + 1, hz + 3.5, Who.DEVIL, 0F, 4F);
        else if (phase == 750) shot(mc, "hell-devils-hall-door");
        else if (phase == 760) look(server, true, hx + 24.5, hy + 1, hz + 23.5, Who.GURAGURA, 0F, 4F);
        else if (phase == 820) shot(mc, "hell-devils-hall-dance-floor");
        else if (phase == 830) server.execute(() -> strike(server));
        else if (phase == 850) server.execute(() -> flicked(server));
    }

    private static void findHall(MinecraftServer server) {
        ServerLevel hell = server.getLevel(RealmBiomes.HELL);
        var registry = hell.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var holder = registry.getHolderOrThrow(HellLandmarkStructure.PARTY_KEY);
        var near = hell.getChunkSource().getGenerator().findNearestMapStructure(hell, HolderSet.direct(holder), new BlockPos(0, 80, 0), 100, false);
        if (near == null) { log("FAIL hell_devils_hall_found: none within 1600 blocks"); hallFound = false; return; }
        BlockPos at = near.getFirst();
        var start = hell.structureManager().getStartForStructure(SectionPos.of(at), holder.value(), hell.getChunk(at));
        if (start == null || !start.isValid()) { log("FAIL hell_devils_hall_found: no start at " + at.toShortString()); hallFound = false; return; }
        var box = start.getBoundingBox();
        hx = box.minX() + 2;
        hz = box.minZ() + 2;
        hy = box.minY() + 22;
        for (int dx = -1; dx <= 4; dx++) for (int dz = -2; dz <= 4; dz++) hell.getChunk((hx >> 4) + dx, (hz >> 4) + dz);
        hallFound = true;
        int gold = 0, glass = 0, notes = 0, fryers = 0, cakes = 0, masks = 0, signs = 0, party = 0;
        for (BlockPos q : BlockPos.betweenClosed(hx, hy - 2, hz - 2, hx + 47, hy + 26, hz + 47)) {
            var st = hell.getBlockState(q);
            if (st.is(Blocks.GOLD_BLOCK)) gold++;
            else if (st.is(Blocks.RED_STAINED_GLASS) || st.is(Blocks.RED_STAINED_GLASS_PANE)) glass++;
            else if (st.is(Blocks.NOTE_BLOCK)) notes++;
            else if (st.is(Blocks.LAVA_CAULDRON)) fryers++;
            else if (st.is(Blocks.CAKE)) cakes++;
            else if (st.is(Blocks.SKELETON_SKULL) || st.is(Blocks.ZOMBIE_HEAD) || st.is(Blocks.PIGLIN_HEAD) || st.is(Blocks.CREEPER_HEAD) || st.is(Blocks.WITHER_SKELETON_SKULL)) masks++;
            else if (st.getBlock() instanceof WallSignBlock) signs++;
            else if ((st.is(Blocks.CHEST) || st.is(Blocks.BARREL)) && hell.getBlockEntity(q) instanceof RandomizableContainerBlockEntity c
                    && c.getLootTable() != null && c.getLootTable().location().getPath().equals("chests/hell_party")) party++;
        }
        log((gold >= 10 && glass >= 150 && notes >= 5 && fryers >= 2 && cakes >= 3 && masks >= 12 && signs >= 5 && party >= 2 ? "PASS" : "FAIL")
                + " hell_devils_hall_built: at " + hx + ", " + hy + ", " + hz + "; " + gold + " gold blocks, " + glass + " red glass, " + notes + " note blocks, "
                + fryers + " fryers, " + cakes + " cakes, " + masks + " masks, " + signs + " signs, " + party + " party containers");
        ServerPlayer pl = player(server);
        pl.setGameMode(GameType.SPECTATOR);
        pl.teleportTo(hell, hx + 23.5, hy + 9, hz - 14.5, 0F, 16F);
    }

    /** Strikes a lesser Devil (no harm, but it turns on you) and then Chidaruma (he flicks you away). */
    private static void strike(MinecraftServer server) {
        ServerLevel hell = server.getLevel(RealmBiomes.HELL);
        ServerPlayer pl = player(server);
        pl.setGameMode(GameType.SURVIVAL);
        AABB box = new AABB(hx - 2, hy - 4, hz - 2, hx + 50, hy + 30, hz + 50);
        List<CastEntity> devils = hell.getEntitiesOfClass(CastEntity.class, box, c -> c.who == Who.DEVIL);
        List<CastEntity> chid = hell.getEntitiesOfClass(CastEntity.class, box, c -> c.who == Who.CHIDARUMA);
        if (devils.isEmpty() || chid.isEmpty()) log("FAIL devils_invulnerable: no Devils to strike");
        else {
            CastEntity d = devils.get(0);
            float before = d.getHealth();
            boolean took = d.hurt(pl.damageSources().playerAttack(pl), 50F);
            log((!took && d.getHealth() == before && d.getTarget() == pl ? "PASS" : "FAIL") + " devils_invulnerable: "
                    + (d.getCustomName() == null ? "a Devil" : d.getCustomName().getString()) + " struck for 50, took it " + took + ", health " + fmt(before)
                    + " -> " + fmt(d.getHealth()) + ", turned on the striker " + (d.getTarget() == pl));
            d.setTarget(null);
            // Within his reach: he flicks with a lazy hand, which lands a few ticks after the blow (read at phase 850).
            CastEntity c = chid.get(0);
            pl.teleportTo(hell, c.getX() + 2, c.getY(), c.getZ(), 90F, 0F);
            pl.setDeltaMovement(0, 0, 0);
            struckY = pl.getY();
            tookFlickBlow = c.hurt(pl.damageSources().playerAttack(pl), 50F);
            return;
        }
        pl.removeAllEffects();
        pl.setGameMode(GameType.SPECTATOR);
    }

    private static double struckY;
    private static boolean tookFlickBlow;

    /** After the flick has landed: the striker is up in the air and floating down. */
    private static void flicked(MinecraftServer server) {
        ServerPlayer pl = player(server);
        double up = pl.getY() - struckY;
        boolean slow = pl.hasEffect(MobEffects.SLOW_FALLING);
        log((!tookFlickBlow && up > 1.5 && slow ? "PASS" : "FAIL") + " chidaruma_flicks: took it " + tookFlickBlow + ", the striker sent "
                + fmt(up) + " blocks up with slow falling " + slow);
        pl.removeAllEffects();
        pl.setGameMode(GameType.SPECTATOR);
    }

    // ---- -Pqa_mode=masks: the cast's nine masks worn on armour stands, turned front, three-quarter, side and back and
    // shot close up in threes; a zombie and En wearing theirs; then the icons in the hotbar. ----

    private static int kx, ky, kz;
    private static final List<net.minecraft.world.entity.decoration.ArmorStand> STANDS = new java.util.ArrayList<>();
    private static final float[] TURNS = {0F, -35F, -90F, 180F};
    private static final String[] TURN_NAMES = {"front", "threequarter", "side", "back"};

    static void masks(Minecraft mc, int t) {
        MinecraftServer server = mc.getSingleplayerServer();
        List<String> ids = com.dorohedoro.hole.registry.ModWearables.CAST_MASK_IDS;
        if (t == 2) {
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.dorohedoro.hole.character.CharacterNetwork.Submit("human", ""));
        } else if (t == 40) {
            ClientQa.closeScreen(mc);
            ClientQa.command(mc, "gamerule doDaylightCycle false");
            ClientQa.command(mc, "gamerule doMobSpawning false");
            ClientQa.command(mc, "weather clear");
            ClientQa.command(mc, "time set 6000");
            ClientQa.command(mc, "gamemode spectator @a");
            mc.options.hideGui = true;
            kx = (int) Math.floor(ClientQa.home.x);
            kz = (int) Math.floor(ClientQa.home.z);
            ky = (int) Math.floor(ClientQa.home.y) + 30;
            // Go there first, so the chunks are loaded before the platform is laid.
            ClientQa.command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 0", kx + 0.5, ky + 1.0, kz + 4.0));
        } else if (t == 100 && server != null) {
            ClientQa.command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:polished_andesite", kx - 10, ky, kz - 3, kx + 25, ky, kz + 3));
            server.execute(() -> {
                ServerLevel level = server.overworld();
                STANDS.clear();
                for (int i = 0; i < ids.size(); i++) {
                    var stand = new net.minecraft.world.entity.decoration.ArmorStand(level, kx - 8 + i * 2 + 0.5, ky + 1, kz + 0.5);
                    stand.setNoGravity(true);
                    stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
                            new net.minecraft.world.item.ItemStack(com.dorohedoro.hole.registry.ModWearables.CAST_MASKS.get(ids.get(i)).get()));
                    level.addFreshEntity(stand);
                    STANDS.add(stand);
                }
                // A zombie in Noi's mask, a player-shaped mob that is not a stand; En, whose own model wears the mask.
                var zombie = new net.minecraft.world.entity.monster.Zombie(level);
                zombie.moveTo(kx + 12.5, ky + 1, kz + 0.5, 0F, 0F);
                zombie.setNoAi(true);
                zombie.setPersistenceRequired();
                zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
                        new net.minecraft.world.item.ItemStack(com.dorohedoro.hole.registry.ModWearables.CAST_MASKS.get("turkey").get()));
                level.addFreshEntity(zombie);
                var en = com.dorohedoro.hole.registry.ModEntities.CAST.get(Who.EN).get().create(level);
                if (en != null) {
                    en.moveTo(kx + 14.5, ky + 1, kz + 0.5, 0F, 0F);
                    en.finalizeSpawn(level, level.getCurrentDifficultyAt(en.blockPosition()), net.minecraft.world.entity.MobSpawnType.COMMAND, null);
                    en.setNoAi(true);
                    en.setYHeadRot(0F);
                    en.setYBodyRot(0F);
                    level.addFreshEntity(en);
                    log("masks: En wears " + en.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).getItem());
                }
                // Shin in his heart, and Jonson.
                for (Object[] o : new Object[][]{{Who.SHIN, 16.5}, {Who.JONSON, 21.5}}) {
                    var c = com.dorohedoro.hole.registry.ModEntities.CAST.get((Who) o[0]).get().create(level);
                    if (c == null) continue;
                    c.moveTo(kx + (double) o[1], ky + 1, kz + 0.5, 0F, 0F);
                    c.finalizeSpawn(level, level.getCurrentDifficultyAt(c.blockPosition()), net.minecraft.world.entity.MobSpawnType.COMMAND, null);
                    c.setNoAi(true);
                    c.setYHeadRot(0F);
                    c.setYBodyRot(0F);
                    level.addFreshEntity(c);
                    log("masks: placed " + c.getName().getString());
                }
            });
        } else if (t >= 160 && t < 160 + TURNS.length * 100 && server != null) {
            int k = (t - 160) / 100, step = (t - 160) % 100;
            if (step == 0) {
                float yaw = TURNS[k];
                server.execute(() -> {
                    for (var stand : STANDS) {
                        stand.setYRot(yaw);
                        stand.setYBodyRot(yaw);
                        stand.setYHeadRot(yaw);
                    }
                });
            }
            // Three close-ups of three stands each, one every 25 ticks.
            if (step % 25 == 5 && step / 25 < 3) {
                int g = step / 25;
                double cx = kx - 8 + (3 * g + 1) * 2 + 0.5;
                ClientQa.command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 4", cx, ky + 1.05, kz + 3.0));
            }
            if (step % 25 == 24 && step / 25 < 3) shot(mc, "masks-" + TURN_NAMES[k] + "-" + (step / 25 + 1));
        } else if (t == 560) {
            ClientQa.command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 4", kx + 14.5, ky + 1.1, kz + 4.2));
        } else if (t == 590) {
            shot(mc, "masks-worn-by-mobs");
            ClientQa.command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 0 4", kx + 14.5, ky + 1.1, kz - 3.4));
        } else if (t == 620) {
            shot(mc, "masks-worn-by-mobs-back");
            mc.options.hideGui = false;
            ClientQa.command(mc, "gamemode creative @a");
            if (server != null) server.execute(() -> {
                ServerPlayer pl = player(server);
                pl.getAbilities().flying = true;
                pl.onUpdateAbilities();
                for (int i = 0; i < 9; i++) {
                    pl.getInventory().setItem(i, new net.minecraft.world.item.ItemStack(com.dorohedoro.hole.registry.ModWearables.CAST_MASKS.get(ids.get(i)).get()));
                }
            });
        } else if (t == 670) {
            shot(mc, "masks-icons");
            // Worn by the player, seen in third person from the front.
            if (server != null) server.execute(() -> {
                ServerPlayer pl = player(server);
                pl.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(com.dorohedoro.hole.registry.ModWearables.CAST_MASKS.get("fujita").get()));
            });
            ClientQa.command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 0 0", kx + 10.5, ky + 1.0, kz + 0.5));
            mc.options.hideGui = true;
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        } else if (t == 720) {
            shot(mc, "masks-on-player");
        } else if (t == 740) {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            ClientQa.command(mc, "gamemode spectator @a");
            ClientQa.command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 -6", kx + 21.5, ky + 0.6, kz + 6.0));
        } else if (t == 780) {
            shot(mc, "jonson-front");
            ClientQa.command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 90 -4", kx + 27.0, ky + 0.8, kz + 0.5));
        } else if (t == 820) {
            shot(mc, "jonson-side");
            ClientQa.command(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f -30 0", kx + 18.5, ky + 1.4, kz - 4.0));
        } else if (t == 860) {
            shot(mc, "jonson-back");
        } else if (t == 880) {
            log("masks look-check complete, quitting");
            mc.stop();
        }
    }
}
