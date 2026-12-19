package com.dorohedoro.hole.magic.canon;

import com.dorohedoro.hole.Dorohedoro;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Tells clients which shape a player has borrowed (Metamorphosis, a critter's prank), so everyone draws it. */
public final class CanonNetwork {
    private CanonNetwork() {}

    /** {@code shape} is an entity type id, or empty for the player's own body. */
    public record Shape(int entityId, String shape) implements CustomPacketPayload {
        public static final Type<Shape> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "canon_shape"));
        public static final StreamCodec<ByteBuf, Shape> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Shape::entityId, ByteBufCodecs.STRING_UTF8, Shape::shape, Shape::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register(IEventBus modBus) { modBus.addListener(CanonNetwork::payloads); }

    private static void payloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar reg = event.registrar("canon_magic_1");
        reg.playToClient(Shape.TYPE, Shape.CODEC, (packet, ctx) -> {
            if (FMLEnvironment.dist == Dist.CLIENT)
                ctx.enqueueWork(() -> com.dorohedoro.hole.client.magic.CanonShapeClient.receive(packet.entityId(), packet.shape()));
        });
    }

    static void shape(ServerPlayer player, String shape) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new Shape(player.getId(), shape));
    }

    static void shapeTo(ServerPlayer viewer, ServerPlayer shaped, String shape) {
        PacketDistributor.sendToPlayer(viewer, new Shape(shaped.getId(), shape));
    }
}
