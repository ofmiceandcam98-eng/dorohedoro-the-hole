package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.portal.PortalCoreBlockEntity;
import com.dorohedoro.hole.portal.PortalKind;
import com.dorohedoro.hole.portal.PortalService;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.world.BlockProtection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The client test with real FTB mods installed ({@code tools/ftb-client.sh}). Checks, in order:
 * <ol>
 *   <li>the quest book installs from the mod jar and opens in FTB's own screen;</li>
 *   <li>quests complete from ordinary play: items in the inventory and the mod's hidden progress advancements;</li>
 *   <li>FTB Ultimine mines a whole stone-and-deepslate zinc vein with the real Ultimine key (and only one block
 *       without it);</li>
 *   <li>an FTB Chunks claim owned by another team blocks the mod's own block placement and explosions, and stops a
 *       door from opening its far end inside that claim; the same door opens once the claim is gone, and the player
 *       travels through it and back;</li>
 *   <li>the book's structure and biome tasks see the player: standing inside a sorcerers' town and the Hell Store,
 *       then on the Hell Wastes. The test checks this the way FTB does (a structure piece at the player's feet, the
 *       biome at the player's feet), and the saved progress shows FTB agreed.</li>
 * </ol>
 * Every result is logged as {@code CLIENTQA PASS ...} or {@code CLIENTQA FAIL ...}. Checks that need a mod that is
 * not installed are logged as {@code SKIP}. Quest completion is read from FTB's saved team progress by
 * {@code tools/ftbquests/check-progress.mjs} after the game closes, because FTB writes it when the world is saved on exit.
 */
final class FtbClientQa {
    private FtbClientQa() {}

    private static final String PREFIX = "0D0E0B0E";
    private static final int Y = 230;
    private static final ResourceKey<Level> SORCERERS_WORLD =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("dorohedoro", "sorcerers_world"));

    private static int bx, bz, px, pz;
    private static String rivals = "qa_rivals";
    private static BlockPos farCore;
    private static int mineTicks;

    // Timeline, in ticks after joining the world.
    private static final int INSTALL = 60;
    private static final int BOOK = INSTALL + 40;
    private static final int ITEMS = BOOK + 90;
    private static final int ULTIMINE = ITEMS + 220;
    private static final int CLAIMS = ULTIMINE + 300;
    private static final int DOOR = CLAIMS + 140;
    private static final int LANDMARKS = DOOR + 520;
    private static final int PAGES = LANDMARKS + 2740;
    private static final int PROGRESS = PAGES + 560;

    static void script(Minecraft mc, int t) {
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("fate", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doWeatherCycle false");
            command(mc, "weather clear");
            command(mc, "time set 6000");
            bx = (int) Math.floor(ClientQa.home.x) + 48;
            bz = (int) Math.floor(ClientQa.home.z) + 48;
            px = bx + 160;
            pz = bz;
            for (String id : List.of("architectury", "ftblibrary", "ftbteams", "ftbquests", "ftbchunks", "ftbultimine",
                    "ftbxmodcompat", "ftbessentials", "ftbfiltersystem", "playernbtftb")) {
                log("mod " + id + " " + ModList.get().getModContainerById(id)
                        .map(c -> c.getModInfo().getVersion().toString()).orElse("not installed"));
            }
        }
        // 1. The quest book.
        else if (t == INSTALL) command(mc, "dorohedoro quests install");
        else if (t == INSTALL + 20) {
            Path book = mc.gameDirectory.toPath().resolve("config/ftbquests/quests");
            for (String file : List.of("chapter_groups.snbt", "chapters/dorohedoro_welcome.snbt", "chapters/dorohedoro_streets.snbt",
                    "chapters/dorohedoro_doors.snbt", "chapters/dorohedoro_hell.snbt", "chapters/dorohedoro_hard_living.snbt",
                    "chapters/dorohedoro_militia.snbt", "lang/en_us.snbt", "data.snbt")) {
                check("quest_file_" + file, Files.isRegularFile(book.resolve(file)), book.resolve(file).toString());
            }
        } else if (t == BOOK) command(mc, "execute as @a run ftbquests open_book");
        else if (t == BOOK + 80) {
            log("screen with the book open: " + (mc.screen == null ? "none" : mc.screen.getClass().getName()));
            check("quest_book_opens", mc.screen != null && mc.screen.getClass().getName().startsWith("dev.ftb."),
                    mc.screen == null ? "no screen" : mc.screen.getClass().getName());
            shot(mc, "ftb-01-book");
        }
        // 2. Quests from ordinary play.
        else if (t == ITEMS) {
            closeScreen(mc);
            for (String give : List.of("scrap_metal 8", "raw_sulfur 4", "rock_salt 4", "smoke_soaked_filter 1", "smoke_residue 3",
                    // Hard Living and the Old Militia; the record carries its number, as the real ones do.
                    "scrap_wood 8", "ash_snowball 4", "militia_record[minecraft:custom_data={militia_record:1}] 1",
                    // Creature Parts and Sewer Craft.
                    "rat_fur 4", "bitumen 2", "limestone 4",
                    // Glands and Claws.
                    "leech_mucus 2", "sludge_gland 2",
                    // A militia uniform, a family mask and a Pipe Wrench.
                    "militia_volunteer_mask 1", "militia_hunter_mask 1", "militia_hunter_coat 1", "fujita_mask 1", "pipe_wrench 1", "empty_smoke_flask 1")) {
                command(mc, "give @a dorohedoro:" + give);
            }
            // Hole Brews: an Awkward Potion completes its own task and no other potion's, since every potion task is
            // the same item told apart by its potion_contents component.
            command(mc, "give @a minecraft:potion[minecraft:potion_contents={potion:\"minecraft:awkward\"}] 1");
        command(mc, "give @a minecraft:potion[minecraft:potion_contents={potion:\"minecraft:long_strength\"}] 1");
        command(mc, "give @a minecraft:amethyst_shard 4");
        command(mc, "give @a minecraft:emerald 5");
        command(mc, "give @a minecraft:slime_ball 4");
        command(mc, "give @a minecraft:ender_pearl 2");
        command(mc, "give @a minecraft:potion[minecraft:potion_contents={potion:\"minecraft:weakness\"}] 1");
        } else if (t == ITEMS + 120) command(mc, "execute as @a run ftbquests open_book");
        else if (t == ITEMS + 200) shot(mc, "ftb-02-book-progress");
        // 3. Ultimine.
        else if (t >= ULTIMINE && t < CLAIMS) ultimine(mc, t - ULTIMINE);
        // 4. Claims.
        else if (t >= CLAIMS && t < DOOR) claims(mc, t - CLAIMS);
        else if (t >= DOOR && t < LANDMARKS) door(mc, t - DOOR);
        else if (t >= LANDMARKS && t < PAGES) landmarks(mc, t - LANDMARKS);
        // 5. The newer chapters, opened one by one for a look at their layout and icons.
        else if (t >= PAGES && t < PROGRESS) pages(mc, t - PAGES);
        else if (t == PROGRESS) {
            closeScreen(mc);
            server(mc, (server, player) -> log("progress world " + server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize()));
        } else if (t == PROGRESS + 10) {
            log("tour complete, quitting");
            mc.stop();
        }
    }

    private static void ultimine(Minecraft mc, int k) {
        if (!ModList.get().isLoaded("ftbultimine")) {
            if (k == 0) log("SKIP ultimine: FTB Ultimine is not installed");
            return;
        }
        KeyMapping key = null;
        for (KeyMapping mapping : mc.options.keyMappings) {
            if (mapping.getName().equals("key.ftbultimine")) key = mapping;
        }
        if (k == 0) {
            closeScreen(mc);
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", bx - 5, Y - 1, bz - 3, bx + 5, Y + 4, bz + 11));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:smooth_stone", bx - 5, Y - 1, bz - 3, bx + 5, Y - 1, bz + 11));
            for (int vein : new int[]{0, 6}) {
                command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d dorohedoro:deepslate_zinc_ore", bx, Y, bz + vein, bx + 2, Y, bz + vein + 2));
                command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d dorohedoro:zinc_ore", bx, Y + 1, bz + vein, bx + 2, Y + 1, bz + vein + 2));
            }
            // A short stone and deepslate column for the survival check, beside the platform.
            command(mc, String.format(Locale.ROOT, "setblock %d %d %d dorohedoro:deepslate_zinc_ore", bx + 4, Y, bz + 4));
            command(mc, String.format(Locale.ROOT, "setblock %d %d %d dorohedoro:zinc_ore", bx + 4, Y + 1, bz + 4));
            command(mc, String.format(Locale.ROOT, "setblock %d %d %d dorohedoro:deepslate_zinc_ore", bx + 4, Y + 2, bz + 4));
            command(mc, "clear @a");
            command(mc, "gamemode creative @a");
            command(mc, "give @a minecraft:iron_pickaxe[minecraft:enchantments={levels:{\"minecraft:efficiency\":5}}]");
            command(mc, standAndLook(0));
        } else if (k == 40) {
            mineTicks = 0;
            log("mining one block of the first vein without the Ultimine key");
            mc.gameMode.startDestroyBlock(new BlockPos(bx, Y + 1, bz + 1), Direction.WEST);
        } else if (k > 40 && k < 80) {
            mine(mc, new BlockPos(bx, Y + 1, bz + 1));
        } else if (k == 90) {
            countVein(mc, "ultimine_control_without_key", 0, 17);
            command(mc, standAndLook(6));
        } else if (k >= 110 && k < 200) {
            if (key == null) {
                if (k == 110) check("ultimine_key_found", false, "no key.ftbultimine mapping");
                return;
            }
            key.setDown(true);
            if (k == 130) shot(mc, "ftb-03-ultimine-outline");
            if (k == 140) {
                log("mining one block of the second vein with the Ultimine key held");
                mc.gameMode.startDestroyBlock(new BlockPos(bx, Y + 1, bz + 7), Direction.WEST);
            } else if (k > 140) {
                mine(mc, new BlockPos(bx, Y + 1, bz + 7));
            }
        } else if (k == 200) {
            if (key != null) key.setDown(false);
            countVein(mc, "ultimine_mines_mixed_vein", 6, 0);
            shot(mc, "ftb-04-ultimine-after");
            // Survival: Ultimine charges hunger per block, so a short column; drops must appear as normal. In survival
            // Ultimine never breaks a block harder than the one mined first, exactly as with vanilla iron ore and its
            // deepslate twin, so the player starts on the (harder) deepslate block at the bottom.
            command(mc, "gamemode survival @a");
            command(mc, String.format(Locale.ROOT, "tp @a %.1f %d %.1f 0 29", bx + 4.5, Y, bz + 2.5));
        } else if (k >= 220 && k < 280 && key != null) {
            key.setDown(true);
            if (k == 238) shot(mc, "ftb-04b-ultimine-survival-outline");
            if (k == 240) mc.gameMode.startDestroyBlock(new BlockPos(bx + 4, Y, bz + 4), Direction.NORTH);
            else if (k > 240) mine(mc, new BlockPos(bx + 4, Y, bz + 4));
        } else if (k == 285) {
            if (key != null) key.setDown(false);
            server(mc, (server, player) -> {
                ServerLevel level = server.overworld();
                int left = 0;
                for (int y = 0; y < 3; y++) {
                    var state = level.getBlockState(new BlockPos(bx + 4, Y + y, bz + 4));
                    if (state.is(ModBlocks.ZINC_ORE.get()) || state.is(ModBlocks.DEEPSLATE_ZINC_ORE.get())) left++;
                }
                int dropped = 0;
                for (var item : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                        new net.minecraft.world.phys.AABB(bx - 2, Y - 2, bz - 2, bx + 8, Y + 6, bz + 8))) {
                    if (item.getItem().is(com.dorohedoro.hole.registry.ModItems.RAW_ZINC.get())) dropped += item.getItem().getCount();
                }
                dropped += player.getInventory().countItem(com.dorohedoro.hole.registry.ModItems.RAW_ZINC.get());
                check("ultimine_survival_column", left == 0, left + " of 3 ore blocks left");
                check("ultimine_survival_drops", dropped >= 3, dropped + " raw zinc dropped or collected");
            });
            command(mc, "gamemode creative @a");
        }
    }

    private static String standAndLook(int vein) {
        // Standing west of the vein, looking east at its upper middle block.
        return String.format(Locale.ROOT, "tp @a %.1f %d %.1f -90 4", bx - 2 + 0.5, Y, bz + vein + 1 + 0.5);
    }

    private static void mine(Minecraft mc, BlockPos pos) {
        if (mc.level == null || mc.level.getBlockState(pos).isAir()) return;
        mc.gameMode.continueDestroyBlock(pos, Direction.WEST);
        if (++mineTicks % 5 == 0 && mc.player != null) mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    private static void countVein(Minecraft mc, String name, int vein, int expected) {
        server(mc, (server, player) -> {
            ServerLevel level = server.overworld();
            int left = 0;
            for (int x = 0; x < 3; x++) for (int y = 0; y < 2; y++) for (int z = 0; z < 3; z++) {
                var state = level.getBlockState(new BlockPos(bx + x, Y + y, bz + vein + z));
                if (state.is(ModBlocks.ZINC_ORE.get()) || state.is(ModBlocks.DEEPSLATE_ZINC_ORE.get())) left++;
            }
            check(name, left == expected, left + " of 18 ore blocks left, expected " + expected);
        });
    }

    private static void claims(Minecraft mc, int k) {
        if (!ModList.get().isLoaded("ftbchunks")) {
            if (k == 0) log("SKIP claims: FTB Chunks is not installed");
            return;
        }
        int cx = bx, cz = bz + 64;
        if (k == 0) {
            command(mc, "gamemode creative @a");
            command(mc, "ftbteams server create qa_rivals");
        } else if (k == 20) {
            rivals = teamId("qa_rivals");
            log("rival team id " + rivals);
            // A claim by a team the test player is not in, in the Hole and around the door's far end.
            command(mc, String.format(Locale.ROOT, "execute in minecraft:overworld positioned %d %d %d run ftbchunks admin claim_as %s 16", cx, Y, cz, rivals));
            command(mc, String.format(Locale.ROOT, "execute in dorohedoro:sorcerers_world positioned %d 100 %d run ftbchunks admin claim_as %s 48", px, pz, rivals));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:stone", cx - 1, Y, cz - 1, cx + 1, Y, cz + 1));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:stone", cx - 1, Y, cz - 81, cx + 1, Y, cz - 79));
        } else if (k == 60) {
            server(mc, (server, player) -> {
                ServerLevel level = server.overworld();
                check("claim_blocks_mod_placement", !BlockProtection.mayPlace(player, level, new BlockPos(cx, Y + 1, cz)),
                        "inside the rival claim");
                check("unclaimed_allows_mod_placement", BlockProtection.mayPlace(player, level, new BlockPos(cx, Y + 1, cz - 80)),
                        "outside any claim");
                // Destruction magic uses vanilla explosions with the caster as source; the claim must keep its blocks.
                level.explode(player, cx + 0.5, Y + 1.0, cz + 0.5, 3.0F, Level.ExplosionInteraction.BLOCK);
                level.explode(player, cx + 0.5, Y + 1.0, cz - 79.5, 3.0F, Level.ExplosionInteraction.BLOCK);
            });
        } else if (k == 70) {
            server(mc, (server, player) -> {
                ServerLevel level = server.overworld();
                int claimed = 0, open = 0;
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                    if (level.getBlockState(new BlockPos(cx + x, Y, cz + z)).is(Blocks.STONE)) claimed++;
                    if (level.getBlockState(new BlockPos(cx + x, Y, cz - 80 + z)).is(Blocks.STONE)) open++;
                }
                check("claim_blocks_explosion", claimed == 9, claimed + " of 9 claimed stone blocks survived");
                check("unclaimed_explosion_breaks", open < 9, open + " of 9 unclaimed stone blocks survived");
            });
        }
    }

    private static void door(Minecraft mc, int k) {
        if (k == 0) {
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", px - 4, Y, pz - 3, px + 5, Y + 6, pz + 3));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:smooth_stone", px - 4, Y - 1, pz - 3, px + 5, Y - 1, pz + 3));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d dorohedoro:reinforced_door_frame", px - 1, Y, pz, px + 2, Y + 4, pz));
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", px, Y + 1, pz, px + 1, Y + 3, pz));
            command(mc, String.format(Locale.ROOT, "setblock %d %d %d dorohedoro:artificial_door_core", px, Y, pz));
            command(mc, String.format(Locale.ROOT, "tp @a %.1f %d %.1f 180 10", px + 1.0, Y, pz + 2.5));
        } else if (k == 60) {
            boolean claimsLoaded = ModList.get().isLoaded("ftbchunks");
            server(mc, (server, player) -> {
                BlockPos core = new BlockPos(px, Y, pz);
                PortalService.activate(server.overworld(), core, PortalKind.ARTIFICIAL, player);
                boolean active = server.overworld().getBlockEntity(core) instanceof PortalCoreBlockEntity be && be.active();
                if (claimsLoaded) check("claim_blocks_door_far_end", !active, active ? "door opened into the claim" : "door refused");
                else log("SKIP claim_blocks_door_far_end: FTB Chunks is not installed");
            });
        } else if (k == 70) shot(mc, "ftb-05-door-refused");
        else if (k == 80 && ModList.get().isLoaded("ftbchunks")) {
            command(mc, String.format(Locale.ROOT, "execute in dorohedoro:sorcerers_world positioned %d 100 %d run ftbchunks admin unclaim_as %s 48", px, pz, rivals));
            // Now the player's own team claims the same ground: their own door must still be allowed to open there.
            String own = ownTeam(mc);
            log("own team " + own);
            command(mc, String.format(Locale.ROOT, "execute in dorohedoro:sorcerers_world positioned %d 100 %d run ftbchunks admin claim_as %s 48", px, pz, own));
        } else if (k == 120) {
            server(mc, (server, player) -> {
                BlockPos core = new BlockPos(px, Y, pz);
                if (!(server.overworld().getBlockEntity(core) instanceof PortalCoreBlockEntity be)) {
                    check("door_opens", false, "no core block entity");
                    return;
                }
                if (!be.active()) PortalService.activate(server.overworld(), core, PortalKind.ARTIFICIAL, player);
                farCore = be.active() ? be.destinationCore() : null;
                check(ModList.get().isLoaded("ftbchunks") ? "door_opens_into_own_claim" : "door_opens", be.active(),
                        be.active() ? "far end at " + be.destinationCore().toShortString() : "not active");
            });
        } else if (k == 140) shot(mc, "ftb-06-door-open");
        else if (k == 150) command(mc, String.format(Locale.ROOT, "tp @a %.1f %d %.1f 180 0", px + 1.0, Y + 1, pz + 0.5));
        else if (k > 150 && k < 300 && k % 20 == 0) {
            // Trace where the player is after crossing, to catch drift away from the far end.
            server(mc, (server, player) -> log("after crossing k=" + k + ": " + player.level().dimension().location() + " "
                    + player.blockPosition().toShortString() + " flying=" + player.getAbilities().flying + " motion=" + player.getDeltaMovement()));
        }
        else if (k == 300) {
            server(mc, (server, player) -> check("door_travel_to_sorcerers_world", player.level().dimension().equals(SORCERERS_WORLD),
                    "player is in " + player.level().dimension().location() + " at " + player.blockPosition().toShortString()));
            shot(mc, "ftb-07-sorcerers-world-far-end");
        } else if (k == 310 && farCore != null) {
            // Back through the generated return door. Its axis matches the source door (X).
            command(mc, String.format(Locale.ROOT, "execute in dorohedoro:sorcerers_world run tp @a %.1f %d %.1f 0 0",
                    farCore.getX() + 1.0, farCore.getY() + 1, farCore.getZ() + 0.5));
        } else if (k == 480) {
            server(mc, (server, player) -> check("door_travel_back_to_hole", player.level().dimension().equals(Level.OVERWORLD),
                    "player is in " + player.level().dimension().location() + " at " + player.blockPosition().toShortString()));
        } else if (k == 440) {
            // Finish the earlier door quests. The two quests already earned by opening and using the door must then
            // complete on their own: FTB kept their task progress while their prerequisites were unfinished.
            for (String give : List.of("smoke_condenser 1", "preserved_smoke_conduit 1", "artificial_door_core 1",
                    "reinforced_door_frame 13", "door_activation_tool 1")) {
                command(mc, "give @a dorohedoro:" + give);
            }
        } else if (k == 490) command(mc, "execute as @a run ftbquests open_book");
        else if (k == 515) shot(mc, "ftb-08-book-after-door");
    }

    private static final ResourceKey<Level> HELL =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("dorohedoro", "hell"));
    private static ResourceKey<net.minecraft.world.level.levelgen.structure.Structure> landmark;

    /**
     * The quest book's structure and biome tasks: a sorcerers' town, the Store, the Hell Wastes, the Hole Snowfields and the
     * Sorcerers' World Plains. Each stop waits 300 ticks: generating a town's chunks can stall the
     * server for a few seconds while this clock runs on, and FTB re-checks location tasks every few seconds after that.
     */
    private static void landmarks(Minecraft mc, int k) {
        if (k == 0) {
            closeScreen(mc);
            command(mc, "gamemode creative @a");
            server(mc, (server, player) -> standInside(server, player, SORCERERS_WORLD, "sorcerer_settlement"));
        } else if (k == 290) shot(mc, "ftb-09-sorcerers-town");
        else if (k == 300) {
            server(mc, (server, player) -> {
                insideCheck(player, "landmark_inside_sorcerers_town");
                standInside(server, player, HELL, "hell_store");
            });
        } else if (k == 590) shot(mc, "ftb-10-hell-store");
        else if (k == 600) {
            server(mc, (server, player) -> {
                insideCheck(player, "landmark_inside_hell_store");
                ServerLevel hell = server.getLevel(HELL);
                var wastes = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("dorohedoro", "hell_wastes"));
                var found = hell == null ? null : hell.findClosestBiome3d(b -> b.is(wastes), player.blockPosition(), 6400, 32, 64);
                if (found == null) {
                    check("landmark_hell_wastes_found", false, "no Hell Wastes within 6400 blocks");
                    return;
                }
                BlockPos at = found.getFirst();
                hell.getChunk(at.getX() >> 4, at.getZ() >> 4);
                int y = hell.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
                player.teleportTo(hell, at.getX() + 0.5, y, at.getZ() + 0.5, 0, 30);
                log("standing on the Hell Wastes at " + at.getX() + ", " + y + ", " + at.getZ());
            });
        } else if (k == 890) shot(mc, "ftb-11-hell-wastes");
        else if (k == 900) {
            server(mc, (server, player) -> {
                var biome = player.level().getBiome(player.blockPosition());
                check("landmark_on_hell_wastes", biome.is(ResourceLocation.fromNamespaceAndPath("dorohedoro", "hell_wastes")),
                        "biome at the player's feet: " + biome.unwrapKey().map(key -> key.location().toString()).orElse("?"));
                // The Frontier: the Hole's snow province, outside the protected city core.
                standOnBiome(server, player, Level.OVERWORLD, "dorohedoro", "hole_snowfields", BlockPos.containing(ClientQa.home));
            });
        } else if (k == 1190) shot(mc, "ftb-12-hole-snowfields");
        else if (k == 1200) {
            server(mc, (server, player) -> {
                var biome = player.level().getBiome(player.blockPosition());
                check("frontier_on_hole_snowfields", biome.is(ResourceLocation.fromNamespaceAndPath("dorohedoro", "hole_snowfields")),
                        "biome at the player's feet: " + biome.unwrapKey().map(key -> key.location().toString()).orElse("?"));
                // Across the Sorcerers' World: vanilla Plains, which only that realm has.
                standOnBiome(server, player, SORCERERS_WORLD, "minecraft", "plains", BlockPos.ZERO);
            });
        } else if (k == 1490) shot(mc, "ftb-13-sorcerers-plains");
        else if (k == 1500) {
            server(mc, (server, player) -> {
                var biome = player.level().getBiome(player.blockPosition());
                check("sorcerers_world_on_plains", player.level().dimension() == SORCERERS_WORLD && biome.is(ResourceLocation.withDefaultNamespace("plains")),
                        player.level().dimension().location() + ", biome at the player's feet: " + biome.unwrapKey().map(key -> key.location().toString()).orElse("?"));
                // Landmarks of the Hole: Hungry Bug's lot, on the plaza at the world's middle (worldgen/city/Superblock).
                standOnLot(server, player, com.dorohedoro.hole.worldgen.city.LotType.HUNGRY_BUG);
            });
        } else if (k == 1790) shot(mc, "ftb-13b-hungry-bug");
        else if (k == 1800) {
            server(mc, (server, player) -> {
                var holder = server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath("dorohedoro", "landmarks/hungry_bug"));
                check("landmark_hungry_bug_marker", holder != null && player.getAdvancements().getOrStartProgress(holder).isDone(),
                        holder == null ? "no dorohedoro:landmarks/hungry_bug advancement" : "standing at " + player.blockPosition().toShortString());
                // Old Ruins: a vanilla mineshaft under the Hole (the has_structure tags in datagen/ModDataGen).
                standInside(server, player, Level.OVERWORLD, "minecraft:mineshaft");
            });
        } else if (k == 2090) shot(mc, "ftb-13c-mineshaft");
        else if (k == 2100) {
            server(mc, (server, player) -> {
                insideCheck(player, "ruins_inside_hole_mineshaft");
                // An ancient city in the Hole's own Deep Dark (HoleBiomeSource puts vanilla cave biomes underground).
                standInside(server, player, Level.OVERWORLD, "minecraft:ancient_city");
            });
        } else if (k == 2390) shot(mc, "ftb-13d-ancient-city");
        else if (k == 2400) {
            server(mc, (server, player) -> {
                insideCheck(player, "ruins_inside_hole_ancient_city");
                // The city is wider than the Deep Dark it starts in: find the biome itself.
                standInCave(server, player, "deep_dark");
            });
        } else if (k == 2690) shot(mc, "ftb-13e-hole-deep-dark");
        else if (k == 2700) {
            server(mc, (server, player) -> {
                var biome = player.level().getBiome(player.blockPosition());
                check("deep_dark_under_the_hole", player.level().dimension() == Level.OVERWORLD && biome.is(ResourceLocation.withDefaultNamespace("deep_dark")),
                        player.blockPosition().toShortString() + ", biome: " + biome.unwrapKey().map(key -> key.location().toString()).orElse("?"));
            });
        }
    }

    /**
     * Finds the nearest place under the Hole with this vanilla cave biome and stands the player there. The search asks
     * the biome source, but the player's biome (what FTB and F3 read) goes through vanilla's biome zoom, which mixes in
     * jittered neighboring cells; at a region's edge the two differ (Run I: the source said deep_dark at the spot,
     * the player stood in hole_undercity). So this looks around the found spot, up to 32 blocks out and 16 up or down,
     * for one whose zoomed biome matches, preferring a floor (two air blocks over a solid one). Creative mode takes no
     * damage inside stone, so a spot in the rock will do.
     */
    private static void standInCave(MinecraftServer server, ServerPlayer player, String name) {
        ServerLevel level = server.getLevel(Level.OVERWORLD);
        var key = ResourceKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace(name));
        var found = level == null ? null : level.findClosestBiome3d(b -> b.is(key), player.blockPosition(), 3200, 32, 8);
        if (found == null) {
            check("biome_" + name + "_found", false, "none within 3200 blocks of " + player.blockPosition().toShortString());
            return;
        }
        BlockPos at = found.getFirst();
        BlockPos inRock = null, floor = null;
        search:
        for (int r = 0; r <= 32; r += 4) {
            for (int dx = -r; dx <= r; dx += 4) {
                for (int dz = -r; dz <= r; dz += 4) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    for (int dy = -16; dy <= 16; dy++) {
                        BlockPos feet = at.offset(dx, dy, dz);
                        if (!level.getBiome(feet).is(key)) continue;
                        if (inRock == null) inRock = feet;
                        if (level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir()
                                && level.getBlockState(feet.below()).isSolid()) {
                            floor = feet;
                            break search;
                        }
                    }
                }
            }
        }
        BlockPos stand = floor != null ? floor : inRock != null ? inRock : at;
        player.teleportTo(level, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 30);
        log("standing in " + name + " at " + stand.toShortString() + " (the source's spot: " + at.toShortString() + ")"
                + (floor != null ? " on a floor" : inRock != null ? " inside the rock" : ", no zoomed match nearby"));
    }

    /** Stands the player on the roof or ground at the middle of the nearest lot of this type to the world's middle. */
    private static void standOnLot(MinecraftServer server, ServerPlayer player, com.dorohedoro.hole.worldgen.city.LotType type) {
        ServerLevel level = server.getLevel(Level.OVERWORLD);
        if (level == null || !(level.getChunkSource().getGenerator() instanceof com.dorohedoro.hole.worldgen.HoleChunkGenerator generator)) {
            check("lot_" + type.name().toLowerCase(Locale.ROOT) + "_found", false, "the overworld is not a Hole world");
            return;
        }
        var plan = generator.plan(level);
        for (int cx = -8; cx <= 8; cx++)
            for (int cz = -8; cz <= 8; cz++)
                for (var lot : plan.lotsIn(new net.minecraft.world.level.ChunkPos(cx, cz))) {
                    if (lot.type() != type) continue;
                    int x = lot.rect().centerX(), z = lot.rect().centerZ();
                    level.getChunk(x >> 4, z >> 4);
                    int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    player.teleportTo(level, x + 0.5, y, z + 0.5, 180, 20);
                    log("standing on the " + type + " lot at " + x + ", " + y + ", " + z);
                    return;
                }
        check("lot_" + type.name().toLowerCase(Locale.ROOT) + "_found", false, "none within 8 chunks of the world's middle");
    }

    /** The chapters {@link #pages} pictures: the ones added since the first runs. */
    private static final int[] PAGE_CHAPTERS = {14, 6, 16, 17, 18, 19, 2, 1, 5};

    /** Opens the book at each of {@link #PAGE_CHAPTERS} (IDs 0D0E0B0E + chapter + 000000) and takes a picture. */
    private static void pages(Minecraft mc, int k) {
        int page = k / 60, at = k % 60;
        if (page >= PAGE_CHAPTERS.length) return;
        int n = PAGE_CHAPTERS[page];
        String chapter = String.format(Locale.ROOT, "0D0E0B0E%02X000000", n);
        if (at == 0) {
            closeScreen(mc);
            command(mc, "execute as @a run ftbquests open_book " + chapter);
        } else if (at == 50) shot(mc, "ftb-" + n + "-chapter-" + chapter);
    }

    /** Finds the column of this biome nearest {@code from} in the dimension and stands the player on its surface. */
    private static void standOnBiome(MinecraftServer server, ServerPlayer player, ResourceKey<Level> dimension, String namespace, String name, BlockPos from) {
        ServerLevel level = server.getLevel(dimension);
        var key = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(namespace, name));
        var found = level == null ? null : level.findClosestBiome3d(b -> b.is(key), from, 6400, 64, 64);
        if (found == null) {
            check("biome_" + name + "_found", false, "no " + namespace + ":" + name + " within 6400 blocks of " + from.toShortString());
            return;
        }
        BlockPos at = found.getFirst();
        level.getChunk(at.getX() >> 4, at.getZ() >> 4);
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
        player.teleportTo(level, at.getX() + 0.5, y, at.getZ() + 0.5, 0, 30);
        log("standing on " + name + " at " + at.getX() + ", " + y + ", " + at.getZ());
    }

    /**
     * Finds the nearest structure of this kind, generates its start chunk and puts the player on a free standing spot
     * inside one of its pieces: two air blocks over a solid one, within the piece's box.
     */
    private static void standInside(MinecraftServer server, ServerPlayer player, ResourceKey<Level> dimension, String id) {
        ResourceLocation key = id.contains(":") ? ResourceLocation.parse(id) : ResourceLocation.fromNamespaceAndPath("dorohedoro", id);
        String name = key.getPath();
        landmark = ResourceKey.create(Registries.STRUCTURE, key);
        ServerLevel level = server.getLevel(dimension);
        var holder = level == null ? java.util.Optional.<net.minecraft.core.Holder.Reference<net.minecraft.world.level.levelgen.structure.Structure>>empty()
                : level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(landmark);
        if (holder.isEmpty()) {
            check("landmark_" + name + "_found", false, "no level or no structure " + landmark.location());
            return;
        }
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level,
                net.minecraft.core.HolderSet.direct(holder.get()), BlockPos.ZERO, 100, false);
        if (found == null) {
            check("landmark_" + name + "_found", false, "none within 100 chunks of the origin");
            return;
        }
        BlockPos at = found.getFirst();
        var start = level.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(at), holder.get().value(),
                level.getChunk(at.getX() >> 4, at.getZ() >> 4));
        if (start == null || !start.isValid()) {
            check("landmark_" + name + "_found", false, "no valid start at " + at.toShortString());
            return;
        }
        for (var piece : start.getPieces()) {
            var box = piece.getBoundingBox();
            // Its middle, else six blocks north of it, looking at it. The middle of a town is its plaza's fire: standing on
            // that put the campfire's smoke right against the camera, a huge translucent beige panel across the shot.
            for (int north : new int[]{0, 6}) {
                int x = box.getCenter().getX(), z = box.getCenter().getZ() - north;
                if (z < box.minZ()) continue;
                level.getChunk(x >> 4, z >> 4);
                for (int y = box.maxY(); y > box.minY(); y--) {
                    BlockPos feet = new BlockPos(x, y, z);
                    net.minecraft.world.level.block.state.BlockState floor = level.getBlockState(feet.below());
                    if (!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir() || floor.isAir()) continue;
                    if (net.minecraft.world.level.block.CampfireBlock.isLitCampfire(floor)) break;
                    player.teleportTo(level, x + 0.5, y, z + 0.5, 0, 30);
                    check("landmark_" + name + "_found", true, start.getPieces().size() + " pieces; standing at "
                            + feet.toShortString() + " in " + piece.getClass().getSimpleName());
                    return;
                }
            }
        }
        check("landmark_" + name + "_found", false, "no free standing spot inside any of " + start.getPieces().size() + " pieces");
    }

    /** The same test FTB's structure task makes. */
    private static void insideCheck(ServerPlayer player, String name) {
        ServerLevel level = (ServerLevel) player.level();
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(landmark);
        boolean inside = structure != null && level.structureManager().getStructureWithPieceAt(player.blockPosition(), structure).isValid();
        check(name, inside, landmark.location() + " at " + player.blockPosition().toShortString() + " in " + player.level().dimension().location());
    }

    /** The short name of the test player's own FTB team. */
    private static String ownTeam(Minecraft mc) {
        try {
            Object api = Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI").getMethod("api").invoke(null);
            Object manager = api.getClass().getMethod("getManager").invoke(api);
            var team = (java.util.Optional<?>) manager.getClass().getMethod("getTeamForPlayerID", java.util.UUID.class)
                    .invoke(manager, mc.player.getUUID());
            if (team.isPresent()) return (String) team.get().getClass().getMethod("getShortName").invoke(team.get());
        } catch (ReflectiveOperationException e) {
            log("own team lookup failed: " + e);
        }
        return "unknown";
    }

    /** The short name FTB Teams commands accept (getTeamByName), found by display name through FTB Teams' API. */
    private static String teamId(String name) {
        try {
            Object api = Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI").getMethod("api").invoke(null);
            Object manager = api.getClass().getMethod("getManager").invoke(api);
            for (Object team : (java.util.Collection<?>) manager.getClass().getMethod("getTeams").invoke(manager)) {
                Object display = team.getClass().getMethod("getName").invoke(team);
                if (name.equals(((net.minecraft.network.chat.Component) display).getString())) {
                    return (String) team.getClass().getMethod("getShortName").invoke(team);
                }
            }
        } catch (ReflectiveOperationException e) {
            log("team lookup failed: " + e);
        }
        return name;
    }

    private static void server(Minecraft mc, java.util.function.BiConsumer<MinecraftServer, ServerPlayer> action) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) {
            log("FAIL no integrated server");
            return;
        }
        var id = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) action.accept(server, player);
        });
    }

    private static void check(String name, boolean passed, String detail) {
        log((passed ? "PASS " : "FAIL ") + name + ": " + detail);
    }
}
