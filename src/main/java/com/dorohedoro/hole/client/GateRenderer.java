package com.dorohedoro.hole.client;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.door.DoorType;
import com.dorohedoro.hole.door.GateCoreBlockEntity;
import com.dorohedoro.hole.door.GateLayout;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a formed gate's two leaves. They hang on vertical hinges at the outer edges of the opening, lie flat on the
 * near face while shut (hiding the portal on the far face), and swing outward toward the traveller as the gate opens,
 * so they never cross the portal plane.
 *
 * <p>Gate-local coordinates: u along the frame (cells at u = k, measured from the core's centre), v along the facing
 * (the near face is v = -0.5), y up from the core's base.
 */
public final class GateRenderer implements BlockEntityRenderer<GateCoreBlockEntity> {
    private static final double T = 3.0 / 16.0;

    public GateRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(GateCoreBlockEntity gate, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!gate.formed() || gate.getLevel() == null) {
            return;
        }
        GateLayout layout = gate.layout();
        double angle = gate.openness(partialTick) * Mth.HALF_PI;
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.fromNamespaceAndPath(
                Dorohedoro.MOD_ID, gate.doorType() == DoorType.DEVIL_GATE ? "block/devil_gate_leaf" : "block/artificial_door_leaf"));
        int leafLight = LevelRenderer.getLightColor(gate.getLevel(), layout.cell(layout.minK(), 2).relative(layout.facing().getOpposite()));
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        double half = layout.width() / 2.0;
        double left = layout.minK() - 0.5, right = layout.minK() + layout.width() - 0.5;
        Leaf leftLeaf = new Leaf(layout.along(), layout.facing(), left, 1, angle);
        Leaf rightLeaf = new Leaf(layout.along(), layout.facing(), right, -1, angle);
        box(out, pose.last(), leftLeaf, half, layout.height(), sprite, false, leafLight, overlay);
        box(out, pose.last(), rightLeaf, half, layout.height(), sprite, true, leafLight, overlay);
    }

    /**
     * One leaf: {@code du} runs from the hinge (0) to the free edge ({@code width}), {@code dv} through the leaf's
     * thickness (0 on the near face, T inward). {@code side} is +1 for the left leaf (opens along +u), -1 for the right.
     */
    private record Leaf(Direction along, Direction facing, double hingeU, int side, double angle) {
        Vec3 point(double du, double dv, double y) {
            double cos = Math.cos(angle), sin = Math.sin(angle);
            double ru = side * (du * cos + dv * sin);
            double rv = -du * sin + dv * cos;
            double u = hingeU + ru;
            double v = -0.5 + rv;
            return new Vec3(0.5 + u * along.getStepX() + v * facing.getStepX(), y, 0.5 + u * along.getStepZ() + v * facing.getStepZ());
        }
    }

    private static void box(VertexConsumer out, PoseStack.Pose pose, Leaf leaf, double width, int height, TextureAtlasSprite sprite,
                            boolean mirror, int light, int overlay) {
        double y0 = 1, y1 = 1 + height;
        Vec3 centre = leaf.point(width / 2, T / 2, (y0 + y1) / 2);
        float u0 = mirror ? sprite.getU1() : sprite.getU0(), u1 = mirror ? sprite.getU0() : sprite.getU1();
        float v0 = sprite.getV0(), v1 = sprite.getV1();
        float strip = (float) (sprite.getU0() + (sprite.getU1() - sprite.getU0()) * (T / width));
        // Near face (toward the traveller) and far face.
        quad(out, pose, centre, leaf.point(0, 0, y1), leaf.point(width, 0, y1), leaf.point(width, 0, y0), leaf.point(0, 0, y0), u0, v0, u1, v1, light, overlay);
        quad(out, pose, centre, leaf.point(width, T, y1), leaf.point(0, T, y1), leaf.point(0, T, y0), leaf.point(width, T, y0), u1, v0, u0, v1, light, overlay);
        // Free edge, hinge edge, top, bottom.
        quad(out, pose, centre, leaf.point(width, 0, y1), leaf.point(width, T, y1), leaf.point(width, T, y0), leaf.point(width, 0, y0),
                sprite.getU0(), v0, strip, v1, light, overlay);
        quad(out, pose, centre, leaf.point(0, T, y1), leaf.point(0, 0, y1), leaf.point(0, 0, y0), leaf.point(0, T, y0),
                sprite.getU0(), v0, strip, v1, light, overlay);
        float vStrip = (float) (v0 + (v1 - v0) * (T / height));
        quad(out, pose, centre, leaf.point(0, 0, y1), leaf.point(0, T, y1), leaf.point(width, T, y1), leaf.point(width, 0, y1), u0, v0, u1, vStrip, light, overlay);
        quad(out, pose, centre, leaf.point(0, T, y0), leaf.point(0, 0, y0), leaf.point(width, 0, y0), leaf.point(width, T, y0), u0, v0, u1, vStrip, light, overlay);
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, Vec3 boxCentre, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                             float u0, float v0, float u1, float v1, int light, int overlay) {
        Vec3 normal = a.add(b).add(c).add(d).scale(0.25).subtract(boxCentre).normalize();
        vertex(out, pose, a, u0, v0, normal, light, overlay);
        vertex(out, pose, b, u1, v0, normal, light, overlay);
        vertex(out, pose, c, u1, v1, normal, light, overlay);
        vertex(out, pose, d, u0, v1, normal, light, overlay);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 p, float u, float v, Vec3 n, int light, int overlay) {
        out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
    }

    @Override
    public AABB getRenderBoundingBox(GateCoreBlockEntity gate) {
        GateLayout layout = gate.layout();
        Vec3 out = Vec3.atLowerCornerOf(layout.facing().getOpposite().getNormal()).scale(layout.width() / 2.0 + 0.5);
        return layout.bounds().expandTowards(out).inflate(0.2);
    }

    @Override
    public boolean shouldRenderOffScreen(GateCoreBlockEntity gate) {
        return true;
    }
}
