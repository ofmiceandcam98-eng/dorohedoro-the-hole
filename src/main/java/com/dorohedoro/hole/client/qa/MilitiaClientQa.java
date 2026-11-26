package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Client look-check for the Hole Militia ({@code -Pqa_mode=militia}): one member of each rank (volunteer, hunter, Old
 * Guard, reformist, captain) stands in a row on a platform above spawn, photographed from the front, the back and
 * above, then a second row with the other faces. Delete {@code runs/qaclient/saves/clientqa-<seed>} first.
 */
final class MilitiaClientQa {
    private MilitiaClientQa() {}

    private static final String[] RANKS = {"volunteer", "hunter", "old_guard", "reformist", "captain"};
    private static int bx, bz, my;

    static void script(Minecraft mc, int t) {
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doWeatherCycle false");
            command(mc, "weather clear");
            command(mc, "time set 6000");
            command(mc, "gamemode spectator @a");
            mc.options.hideGui = true;
            bx = (int) Math.floor(ClientQa.home.x);
            bz = (int) Math.floor(ClientQa.home.z);
            my = (int) Math.floor(ClientQa.home.y) + 30;
        } else if (t == 60 || t == 260) {
            int face = t == 60 ? 0 : 1;
            command(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:polished_andesite", bx - 6, my, bz - 3, bx + 6, my, bz + 3));
            command(mc, String.format(Locale.ROOT, "kill @e[type=dorohedoro:militia_member]"));
            for (int i = 0; i < RANKS.length; i++) {
                command(mc, String.format(Locale.ROOT,
                        "summon dorohedoro:militia_member %d.5 %d %d.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Rotation:[0f,0f],Rank:\"%s\",Face:%d}",
                        bx - 4 + i * 2, my + 1, bz, RANKS[i], (face + i) % 3));
            }
            command(mc, camera(0));
        } else if (t == 120 || t == 320) {
            shot(mc, "militia-" + (t == 120 ? "a" : "b") + "-front");
            command(mc, camera(1));
        } else if (t == 180 || t == 380) {
            shot(mc, "militia-" + (t == 180 ? "a" : "b") + "-back");
            command(mc, camera(2));
        } else if (t == 240 || t == 440) {
            shot(mc, "militia-" + (t == 240 ? "a" : "b") + "-above");
        } else if (t == 480) {
            ClientQa.log("militia look-check complete, quitting");
            mc.stop();
        }
    }

    private static String camera(int a) {
        double x = bx + 0.5, y = my + 1, z = bz + 0.5;
        return switch (a) {
            case 0 -> String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 8", x, y + 0.6, z + 6.5);
            case 1 -> String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 0 8", x, y + 0.6, z - 6.5);
            default -> String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 50", x, y + 5.0, z + 4.5);
        };
    }
}
