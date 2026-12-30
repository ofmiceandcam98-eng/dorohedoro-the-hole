package com.dorohedoro.hole.client.magic;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Draws a player who has borrowed a shape (Metamorphosis [CANON: the impostors become anybody or anything]) as that
 * creature: a vanilla mob, drawn with its own vanilla model and texture, standing, turning and walking as the player
 * does. Nothing else about the player changes; their hitbox stays their own.
 */
public final class CanonShapeClient {
    private CanonShapeClient() {}

    private static final Map<Integer, String> SHAPES = new HashMap<>();
    private static final Map<Integer, Entity> BODIES = new HashMap<>();
    private static ClientLevel seen;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(CanonShapeClient::render);
        NeoForge.EVENT_BUS.addListener(CanonShapeClient::tick);
    }

    public static void receive(int entityId, String shape) {
        resetIfNewLevel();
        BODIES.remove(entityId);
        if (shape == null || shape.isEmpty()) SHAPES.remove(entityId);
        else SHAPES.put(entityId, shape);
    }

    /** The shape a player is drawn as, if any (for the client QA). */
    public static String shapeOf(int entityId) { return SHAPES.getOrDefault(entityId, ""); }

    private static void resetIfNewLevel() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != seen) { SHAPES.clear(); BODIES.clear(); seen = level; }
    }

    private static Entity body(int id, ClientLevel level) {
        return BODIES.computeIfAbsent(id, k -> EntityType.byString(SHAPES.get(k)).map(type -> type.create(level)).orElse(null));
    }

    private static void tick(ClientTickEvent.Post event) {
        if (SHAPES.isEmpty()) return;
        resetIfNewLevel();
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        for (int id : SHAPES.keySet()) {
            if (!(level.getEntity(id) instanceof Player player)) continue;
            Entity body = body(id, level);
            if (body instanceof LivingEntity living) {
                living.walkAnimation.update(player.walkAnimation.speed(), 1.0f);
                living.tickCount = player.tickCount;
            }
        }
    }

    private static void render(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (!SHAPES.containsKey(player.getId()) || !(player.level() instanceof ClientLevel level)) return;
        Entity body = body(player.getId(), level);
        if (body == null) return;
        float partial = event.getPartialTick();
        body.setPos(player.getX(), player.getY(), player.getZ());
        body.xo = player.xo; body.yo = player.yo; body.zo = player.zo;
        body.setYRot(player.getYRot()); body.yRotO = player.yRotO;
        body.setXRot(player.getXRot()); body.xRotO = player.xRotO;
        body.setOnGround(player.onGround());
        if (body instanceof LivingEntity living) {
            living.yBodyRot = player.yBodyRot; living.yBodyRotO = player.yBodyRotO;
            living.yHeadRot = player.yHeadRot; living.yHeadRotO = player.yHeadRotO;
        }
        event.setCanceled(true);
        @SuppressWarnings("unchecked")
        EntityRenderer<Entity> renderer = (EntityRenderer<Entity>) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body);
        renderer.render(body, Mth.lerp(partial, player.yRotO, player.getYRot()), partial,
                event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }
}
