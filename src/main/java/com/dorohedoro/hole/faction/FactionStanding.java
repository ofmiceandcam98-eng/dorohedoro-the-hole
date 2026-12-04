package com.dorohedoro.hole.faction;

import com.dorohedoro.hole.Dorohedoro;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * How three groups in the Hole regard one player, from -100 to 100, saved with the player and kept through death.
 * <ul>
 *   <li><b>Hole residents</b> (villagers, and any mod's villagers that extend them): starts at 0. Trading raises it a
 *       little each day; defending a village from a raid raises it a lot; killing residents, traders, iron golems or
 *       militia lowers it. Standing moves villager prices (see {@link #priceShift}), and residents who hate a player
 *       refuse to trade at all.</li>
 *   <li><b>Cross-Eyes</b> (the sorcerer gang in the Hole's camps): starts at 0, which they treat as hostile. Paying them
 *       tribute in emeralds raises it; attacking or killing them lowers it. At {@link #CROSS_EYES_TOLERATE} they stop
 *       attacking on sight, and at {@link #CROSS_EYES_TRADE} they will trade.</li>
 *   <li><b>Hole Militia</b>: starts at 0 (neutral). Trading with militia raises it a little each day, and so does
 *       killing Cross-Eyes; attacking or killing militia lowers it. At {@link #MILITIA_HOSTILE} or below they attack on
 *       sight, and below {@link #MILITIA_TRADE} they will not trade.</li>
 * </ul>
 * The militia and the Cross-Eyes are enemies: whatever a player gains with one, they lose with the other (see
 * {@link #gainCrossEyes} and {@link #gainMilitia}). Siding with one closes the other off.
 *
 * Nothing here is permanent: every route has a way back, through trade or tribute.
 */
public record FactionStanding(int residents, int crossEyes, int militia, long day, int tradesToday, int tributesToday,
                              int militiaTradesToday) {
    public static final FactionStanding NEUTRAL = new FactionStanding(0, 0, 0, -1, 0, 0, 0);
    public static final int CROSS_EYES_TOLERATE = 20;
    public static final int CROSS_EYES_TRADE = 40;
    public static final int RESIDENTS_REFUSE = -80;
    public static final int MILITIA_TRADE = -20;
    public static final int MILITIA_HOSTILE = -40;
    /** At most this much standing a day from trading with residents, from tribute, and from trading with militia. */
    public static final int DAILY_TRADE_CAP = 5, DAILY_TRIBUTE_CAP = 4, DAILY_MILITIA_TRADE_CAP = 5;

    public static final Codec<FactionStanding> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("residents").forGetter(FactionStanding::residents),
            Codec.INT.fieldOf("cross_eyes").forGetter(FactionStanding::crossEyes),
            Codec.INT.optionalFieldOf("militia", 0).forGetter(FactionStanding::militia),
            Codec.LONG.optionalFieldOf("day", -1L).forGetter(FactionStanding::day),
            Codec.INT.optionalFieldOf("trades_today", 0).forGetter(FactionStanding::tradesToday),
            Codec.INT.optionalFieldOf("tributes_today", 0).forGetter(FactionStanding::tributesToday),
            Codec.INT.optionalFieldOf("militia_trades_today", 0).forGetter(FactionStanding::militiaTradesToday)
    ).apply(i, FactionStanding::new));

    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Dorohedoro.MOD_ID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FactionStanding>> STANDING =
            TYPES.register("faction_standing", () -> AttachmentType.builder(() -> NEUTRAL).serialize(CODEC).copyOnDeath().build());

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        modBus.addListener(FactionStanding::registerPayloads);
        FactionEvents.register();
    }

    public static FactionStanding of(ServerPlayer player) {
        FactionStanding s = player.getData(STANDING);
        long today = player.level().getDayTime() / 24000L;
        return s.day == today ? s : new FactionStanding(s.residents, s.crossEyes, s.militia, today, 0, 0, 0);
    }

    static void store(ServerPlayer player, FactionStanding standing) {
        player.setData(STANDING, standing);
        sync(player);
    }

    private FactionStanding withResidents(int v) { return new FactionStanding(v, crossEyes, militia, day, tradesToday, tributesToday, militiaTradesToday); }
    private FactionStanding withCrossEyes(int v) { return new FactionStanding(residents, v, militia, day, tradesToday, tributesToday, militiaTradesToday); }
    private FactionStanding withMilitia(int v) { return new FactionStanding(residents, crossEyes, v, day, tradesToday, tributesToday, militiaTradesToday); }

    /** Changes Hole resident standing. Returns the applied change after clamping. */
    public static int changeResidents(ServerPlayer player, int delta, String reason) {
        FactionStanding s = of(player);
        int next = clamp(s.residents + delta);
        store(player, s.withResidents(next));
        report(player, "residents", s.residents, next, reason);
        return next - s.residents;
    }

    /** Changes Cross-Eyes standing only. For gains that should cost militia standing, use {@link #gainCrossEyes}. */
    public static int changeCrossEyes(ServerPlayer player, int delta, String reason) {
        FactionStanding s = of(player);
        int next = clamp(s.crossEyes + delta);
        store(player, s.withCrossEyes(next));
        report(player, "cross_eyes", s.crossEyes, next, reason);
        return next - s.crossEyes;
    }

    /** Changes militia standing only. For gains that should cost Cross-Eyes standing, use {@link #gainMilitia}. */
    public static int changeMilitia(ServerPlayer player, int delta, String reason) {
        FactionStanding s = of(player);
        int next = clamp(s.militia + delta);
        store(player, s.withMilitia(next));
        report(player, "militia", s.militia, next, reason);
        return next - s.militia;
    }

    /** Siding with the Cross-Eyes: raises Cross-Eyes standing, and the militia hears of it and lose as much. */
    public static int gainCrossEyes(ServerPlayer player, int amount, String reason) {
        int gained = changeCrossEyes(player, amount, reason);
        if (gained > 0) changeMilitia(player, -gained, "sided_with_cross_eyes");
        return gained;
    }

    /** Siding with the militia: raises militia standing, and the Cross-Eyes lose as much. */
    public static int gainMilitia(ServerPlayer player, int amount, String reason) {
        int gained = changeMilitia(player, amount, reason);
        if (gained > 0) changeCrossEyes(player, -gained, "sided_with_militia");
        return gained;
    }

    /** One more trade today; returns false once today's trade standing is used up. */
    static boolean countTrade(ServerPlayer player) {
        FactionStanding s = of(player);
        if (s.tradesToday >= DAILY_TRADE_CAP) return false;
        store(player, new FactionStanding(s.residents, s.crossEyes, s.militia, s.day, s.tradesToday + 1, s.tributesToday, s.militiaTradesToday));
        return true;
    }

    /** One more tribute today; returns false once today's tributes are used up. */
    public static boolean countTribute(ServerPlayer player) {
        FactionStanding s = of(player);
        if (s.tributesToday >= DAILY_TRIBUTE_CAP) return false;
        store(player, new FactionStanding(s.residents, s.crossEyes, s.militia, s.day, s.tradesToday, s.tributesToday + 1, s.militiaTradesToday));
        return true;
    }

    /** One more militia trade today; returns false once today's militia trade standing is used up. */
    public static boolean countMilitiaTrade(ServerPlayer player) {
        FactionStanding s = of(player);
        if (s.militiaTradesToday >= DAILY_MILITIA_TRADE_CAP) return false;
        store(player, new FactionStanding(s.residents, s.crossEyes, s.militia, s.day, s.tradesToday, s.tributesToday, s.militiaTradesToday + 1));
        return true;
    }

    private static int clamp(int v) {
        return Math.max(-100, Math.min(100, v));
    }

    /**
     * Price change for a villager trade, as a fraction of its base cost: discounts for trusted players, markups for
     * disliked ones. Vanilla's own reputation and Hero of the Village discounts still apply on top.
     */
    public static float priceShift(int residents) {
        if (residents >= 60) return -0.20F;
        if (residents >= 30) return -0.10F;
        if (residents <= -60) return 0.40F;
        if (residents <= -30) return 0.20F;
        return 0.0F;
    }

    /** The word for a standing value, as a translation key suffix: hated, disliked, neutral, liked, trusted. */
    public static String band(int value) {
        if (value <= -60) return "hated";
        if (value <= -20) return "disliked";
        if (value < 20) return "neutral";
        if (value < 60) return "liked";
        return "trusted";
    }

    /** Tells the player when a change moves them into a new band, so standing is never a hidden number. */
    private static void report(ServerPlayer player, String faction, int before, int after, String reason) {
        if (band(before).equals(band(after))) return;
        player.displayClientMessage(Component.translatable("message.dorohedoro.standing." + faction,
                Component.translatable("standing.dorohedoro." + band(after))), true);
    }

    // ---- Client sync, for the Status tab.

    /** Standing with the three factions, and the world's militia restoration (stage and its three measures). */
    public record Sync(int residents, int crossEyes, int militia, int stage, int support, int strength, int extremism,
                       int order0, int order1, int order2, int records)
            implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "faction_standing"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = StreamCodec.of((buf, v) -> {
            for (int n : new int[]{v.residents, v.crossEyes, v.militia, v.stage, v.support, v.strength, v.extremism,
                    v.order0, v.order1, v.order2, v.records}) ByteBufCodecs.VAR_INT.encode(buf, n);
        }, buf -> {
            int[] n = new int[11];
            for (int i = 0; i < n.length; i++) n[i] = ByteBufCodecs.VAR_INT.decode(buf);
            return new Sync(n[0], n[1], n[2], n[3], n[4], n[5], n[6], n[7], n[8], n[9], n[10]);
        });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Last standing the server sent. Client side only. */
    public static int clientResidents, clientCrossEyes, clientMilitia;
    /** The world's militia restoration as last sent. Client side only. */
    public static int clientMilitiaStage, clientMilitiaSupport, clientMilitiaStrength, clientMilitiaExtremism;
    /** Progress on the current stage's restoration orders, and the records handed in, as last sent. Client side only. */
    public static int[] clientMilitiaOrders = new int[3];
    public static int clientMilitiaRecords;

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        // "faction_2": the payload gained the militia field, so old clients are refused rather than misread.
        // "faction_3": the payload gained the militia's world state.
        // "faction_4": the payload gained the restoration orders' progress and the records.
        event.registrar("faction_4").playToClient(Sync.TYPE, Sync.CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist == Dist.CLIENT) ctx.enqueueWork(() -> {
                clientResidents = payload.residents();
                clientCrossEyes = payload.crossEyes();
                clientMilitia = payload.militia();
                clientMilitiaStage = payload.stage();
                clientMilitiaSupport = payload.support();
                clientMilitiaStrength = payload.strength();
                clientMilitiaExtremism = payload.extremism();
                clientMilitiaOrders = new int[]{payload.order0(), payload.order1(), payload.order2()};
                clientMilitiaRecords = payload.records();
            });
        });
    }

    static void sync(ServerPlayer player) {
        FactionStanding s = player.getData(STANDING);
        var m = com.dorohedoro.hole.militia.MilitiaState.get(player.server);
        PacketDistributor.sendToPlayer(player, new Sync(s.residents, s.crossEyes, s.militia, m.stage(), m.support(), m.strength(), m.extremism(),
                com.dorohedoro.hole.militia.MilitiaOrders.progress(m, 0), com.dorohedoro.hole.militia.MilitiaOrders.progress(m, 1),
                com.dorohedoro.hole.militia.MilitiaOrders.progress(m, 2), m.recordCount()));
    }

    /** Sends everyone their standing again, after the world's militia state changed. */
    public static void syncAll(net.minecraft.server.MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) sync(p);
    }
}
