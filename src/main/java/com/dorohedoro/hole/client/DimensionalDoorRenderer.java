package com.dorohedoro.hole.client;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.door.DimensionalDoorBlockEntity;
import com.dorohedoro.hole.door.DoorGeometry;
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
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the door panel as real geometry swinging about its hinge, so the opening reveals the far side gradually and
 * the panel itself hides whatever part of the portal it still covers.
 *
 * <p>Geometry is built in door-local coordinates (f along FACING, h toward the hinge face, y up) and rotated about the
 * hinge line. At 0 the panel lies on the near face, at 90 degrees on the hinge face, exactly matching the vanilla
 * collision shapes the block uses.
 */
public final class DimensionalDoorRenderer implements BlockEntityRenderer<DimensionalDoorBlockEntity> {
    private static final double T = DoorGeometry.PANEL;
    private static final double PIVOT_F = -0.5 + T / 2;
    private static final double PIVOT_H = 0.5 - T / 2;

    public DimensionalDoorRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(DimensionalDoorBlockEntity door, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = door.getBlockState();
        if (!(state.getBlock() instanceof DoorBlock) || door.getLevel() == null) {
            return;
        }
        Direction facing = state.getValue(DoorBlock.FACING);
        Direction hinge = DoorGeometry.hingeDirection(facing, state.getValue(DoorBlock.HINGE));
        double angle = door.openness(partialTick) * Mth.HALF_PI;
        String name = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (state.hasProperty(com.dorohedoro.hole.door.SmokeDoorBlock.STYLE)) {
            name = name + "_" + state.getValue(com.dorohedoro.hole.door.SmokeDoorBlock.STYLE).getSerializedName();
        }
        TextureAtlasSprite bottom = sprite(name + "_bottom");
        TextureAtlasSprite top = sprite(name + "_top");
        int upperLight = LevelRenderer.getLightColor(door.getLevel(), door.getBlockPos().above());
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        Frame frame = new Frame(facing, hinge, angle);
        box(consumer, pose.last(), frame, 0, 1, bottom, light, overlay);
        box(consumer, pose.last(), frame, 1, 2, top, upperLight, overlay);
    }

    private static TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "block/" + name));
    }

    /** Door-local to block-relative coordinates, with the panel rotated about its hinge line. */
    private record Frame(Direction facing, Direction hinge, double angle) {
        Vec3 point(double f, double h, double y) {
            double df = f - PIVOT_F, dh = h - PIVOT_H;
            double cos = Math.cos(angle), sin = Math.sin(angle);
            double rf = PIVOT_F + df * cos - dh * sin;
            double rh = PIVOT_H + df * sin + dh * cos;
            return new Vec3(
                    0.5 + rf * facing.getStepX() + rh * hinge.getStepX(),
                    y,
                    0.5 + rf * facing.getStepZ() + rh * hinge.getStepZ());
        }
    }

    /** One storey of the panel: a box from y0 to y1 in closed position, textured with {@code sprite}. */
    private static void box(VertexConsumer out, PoseStack.Pose pose, Frame frame, double y0, double y1, TextureAtlasSprite sprite,
                            int light, int overlay) {
        double f0 = -0.5, f1 = -0.5 + T, h0 = -0.5, h1 = 0.5;
        Vec3 center = frame.point((f0 + f1) / 2, 0, (y0 + y1) / 2);
        float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();
        float strip = (float) (u0 + (u1 - u0) * (T));
        // Near face, toward the player who placed the door.
        quad(out, pose, center, frame.point(f0, h1, y1), frame.point(f0, h0, y1), frame.point(f0, h0, y0), frame.point(f0, h1, y0),
                u0, v0, u1, v1, light, overlay);
        // Far face, mirrored so the pattern reads correctly from behind.
        quad(out, pose, center, frame.point(f1, h0, y1), frame.point(f1, h1, y1), frame.point(f1, h1, y0), frame.point(f1, h0, y0),
                u0, v0, u1, v1, light, overlay);
        // Latch edge and hinge edge.
        quad(out, pose, center, frame.point(f1, h0, y1), frame.point(f0, h0, y1), frame.point(f0, h0, y0), frame.point(f1, h0, y0),
                u0, v0, strip, v1, light, overlay);
        quad(out, pose, center, frame.point(f0, h1, y1), frame.point(f1, h1, y1), frame.point(f1, h1, y0), frame.point(f0, h1, y0),
                u0, v0, strip, v1, light, overlay);
        // Top and bottom.
        quad(out, pose, center, frame.point(f0, h0, y1), frame.point(f0, h1, y1), frame.point(f1, h1, y1), frame.point(f1, h0, y1),
                u0, v0, u1, (float) (v0 + (v1 - v0) * T), light, overlay);
        quad(out, pose, center, frame.point(f0, h1, y0), frame.point(f0, h0, y0), frame.point(f1, h0, y0), frame.point(f1, h1, y0),
                u0, v0, u1, (float) (v0 + (v1 - v0) * T), light, overlay);
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, Vec3 boxCenter, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                             float u0, float v0, float u1, float v1, int light, int overlay) {
        Vec3 normal = a.add(b).add(c).add(d).scale(0.25).subtract(boxCenter).normalize();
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
    public AABB getRenderBoundingBox(DimensionalDoorBlockEntity door) {
        return new AABB(door.getBlockPos()).expandTowards(0, 1, 0).inflate(0.1);
    }
}
