package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.entity.TurkeyDollEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * Turkey's doll [CANON], drawn as its quarry, cooked: a player's own skin on the player model (wide or slim, as theirs
 * is), or the very creature it was made from, drawn by that creature's renderer; either way roast-brown, every vertex's
 * colour multiplied by {@link #COOKED}.
 */
public final class TurkeyDollRenderer extends HumanoidMobRenderer<TurkeyDollEntity, FighterPlayerModel<TurkeyDollEntity>> {
    private static final float[] COOKED = {0.86F, 0.58F, 0.36F};

    private final FighterPlayerModel<TurkeyDollEntity> wide, slim;
    private final Map<TurkeyDollEntity, Entity> likenesses = new WeakHashMap<>();
    private final EntityRendererProvider.Context context;

    public TurkeyDollRenderer(EntityRendererProvider.Context context) {
        super(context, new FighterPlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.context = context;
        wide = model;
        slim = new FighterPlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    private static PlayerSkin skin(TurkeyDollEntity doll) {
        Optional<UUID> of = doll.likenessOfPlayer();
        UUID id = of.orElse(doll.getUUID());
        var connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(id);
        return info != null ? info.getSkin() : DefaultPlayerSkin.get(id);
    }

    @Override
    public ResourceLocation getTextureLocation(TurkeyDollEntity doll) {
        return skin(doll).texture();
    }

    @Override
    public void render(TurkeyDollEntity doll, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        MultiBufferSource cooked = type -> new Cooked(buffers.getBuffer(type));
        Entity creature = creature(doll);
        if (creature != null) {
            EntityRenderer<? super Entity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(creature);
            try {
                renderer.render(creature, yaw, partialTick, pose, cooked, light);
                return;
            } catch (RuntimeException e) {
                likenesses.put(doll, null);
            }
        }
        model = skin(doll).model() == PlayerSkin.Model.SLIM ? slim : wide;
        super.render(doll, yaw, partialTick, pose, cooked, light);
    }

    /** The creature the doll is a likeness of, posed as the doll stands and walks; null for a player's likeness. */
    @Nullable
    private Entity creature(TurkeyDollEntity doll) {
        EntityType<?> type = doll.likenessOfCreature();
        if (type == null) return null;
        Entity fake = likenesses.computeIfAbsent(doll, d -> {
            try {
                return type.create(d.level());
            } catch (RuntimeException e) {
                return null;
            }
        });
        if (!(fake instanceof LivingEntity live)) return null;
        live.setPos(doll.getX(), doll.getY(), doll.getZ());
        live.xo = doll.xo;
        live.yo = doll.yo;
        live.zo = doll.zo;
        live.setYRot(doll.getYRot());
        live.yRotO = doll.yRotO;
        live.setXRot(doll.getXRot());
        live.xRotO = doll.xRotO;
        live.yBodyRot = doll.yBodyRot;
        live.yBodyRotO = doll.yBodyRotO;
        live.yHeadRot = doll.yHeadRot;
        live.yHeadRotO = doll.yHeadRotO;
        live.attackAnim = doll.attackAnim;
        live.oAttackAnim = doll.oAttackAnim;
        live.swinging = doll.swinging;
        live.hurtTime = doll.hurtTime;
        live.setOnGround(doll.onGround());
        if (live.tickCount != doll.tickCount) {
            live.walkAnimation.update(doll.walkAnimation.speed(), 1.0F);
            live.tickCount = doll.tickCount;
        }
        if (live instanceof Mob mob) mob.setAggressive(doll.isAggressive());
        return live;
    }

    /** Every vertex browned. */
    private record Cooked(VertexConsumer out) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            out.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            out.setColor((int) (r * COOKED[0]), (int) (g * COOKED[1]), (int) (b * COOKED[2]), a);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            out.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            out.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            out.setNormal(x, y, z);
            return this;
        }
    }
}
