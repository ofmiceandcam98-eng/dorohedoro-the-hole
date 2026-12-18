package com.dorohedoro.hole.client.qa;

import static com.dorohedoro.hole.client.qa.ClientQa.closeScreen;
import static com.dorohedoro.hole.client.qa.ClientQa.command;
import static com.dorohedoro.hole.client.qa.ClientQa.log;
import static com.dorohedoro.hole.client.qa.ClientQa.shot;

import com.dorohedoro.hole.character.CharacterNetwork;
import com.dorohedoro.hole.client.magic.SmokeLedgerScreen;
import com.dorohedoro.hole.faction.FactionStanding;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Real-client check of the menu's Factions tab ({@code -Pqa_mode=factions}): standing and the world's militia state are
 * set on the server, must arrive on the client, and the tab is photographed.
 */
final class FactionsClientQa {
    private FactionsClientQa() {}

    static void script(Minecraft mc, int t) {
        var server = mc.getSingleplayerServer();
        if (t == 2) PacketDistributor.sendToServer(new CharacterNetwork.Submit("human", ""));
        else if (t == 40) {
            closeScreen(mc);
            command(mc, "time set 6000");
            command(mc, "dorohedoro militia stage 2");
            command(mc, "dorohedoro militia support 55");
            command(mc, "dorohedoro militia strength 40");
            command(mc, "dorohedoro militia extremism 20");
        } else if (t == 60 && server != null) {
            server.execute(() -> {
                var p = server.getPlayerList().getPlayers().get(0);
                FactionStanding.changeResidents(p, 35 - FactionStanding.of(p).residents(), "test");
                FactionStanding.changeCrossEyes(p, -25 - FactionStanding.of(p).crossEyes(), "test");
                FactionStanding.changeMilitia(p, 45 - FactionStanding.of(p).militia(), "test");
            });
        } else if (t == 90) {
            boolean ok = FactionStanding.clientResidents == 35 && FactionStanding.clientCrossEyes == -25 && FactionStanding.clientMilitia == 45
                    && FactionStanding.clientMilitiaStage == 2 && FactionStanding.clientMilitiaSupport == 55
                    && FactionStanding.clientMilitiaStrength == 40 && FactionStanding.clientMilitiaExtremism == 20;
            log((ok ? "PASS" : "FAIL") + " factions_synced_to_client: residents " + FactionStanding.clientResidents + ", Cross-Eyes "
                    + FactionStanding.clientCrossEyes + ", militia " + FactionStanding.clientMilitia + ", stage " + FactionStanding.clientMilitiaStage
                    + ", support " + FactionStanding.clientMilitiaSupport + ", strength " + FactionStanding.clientMilitiaStrength
                    + ", extremism " + FactionStanding.clientMilitiaExtremism);
            mc.setScreen(SmokeLedgerScreen.onTab("FACTIONS"));
        } else if (t == 130) shot(mc, "factions-tab");
        else if (t == 150) {
            log("factions check complete, quitting");
            mc.stop();
        }
    }
}
