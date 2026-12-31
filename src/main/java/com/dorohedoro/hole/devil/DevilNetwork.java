package com.dorohedoro.hole.devil;

import com.dorohedoro.hole.Dorohedoro;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Tells clients whose horns and tail to draw. That is all they are told: the exam itself stays on the server. */
public final class DevilNetwork {
    private DevilNetwork() {}

    /** One player's look ({@link DevilRecord#look()}), by profile, so it outlives respawns and doors between worlds. */
    public record Look(UUID player, int look) implements CustomPacketPayload {
        static final Type<Look> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "devil_look"));
        static final StreamCodec<RegistryFriendlyByteBuf, Look> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Look::player, ByteBufCodecs.VAR_INT, Look::look, Look::new);

        @Override
        public Type<Look> type() {
            return TYPE;
        }
    }

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("devil_1").playToClient(Look.TYPE, Look.CODEC, (payload, context) -> {
            if (FMLEnvironment.dist == Dist.CLIENT) com.dorohedoro.hole.client.devil.DevilClient.receive(payload);
        }));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking e) -> {
            if (e.getEntity() instanceof ServerPlayer watcher && e.getTarget() instanceof ServerPlayer seen)
                PacketDistributor.sendToPlayer(watcher, look(seen));
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) PacketDistributor.sendToPlayer(p, look(p));
        });
    }

    private static Look look(ServerPlayer p) {
        return new Look(p.getUUID(), DevilExam.of(p).look());
    }

    /** To the player and everyone who can see them. */
    static void show(ServerPlayer p) {
        if (p.connection == null) return;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, look(p));
    }
}
