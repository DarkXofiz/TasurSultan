package com.tasursulatan;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.util.math.*;
import org.joml.Matrix4f;
/** Cape: a chain of segments with spring physics and wind ripple. */
public class Phycs extends Module {
    private static final int N = 12;
    private final float[] angle = new float[N], prev = new float[N], vel = new float[N];
    private float time;
    public Phycs() { super("Phycs", "Render"); }
    @Override public void tick(MinecraftClient mc) {
        var p = mc.player;
        double yaw = Math.toRadians(p.bodyYaw);
        double forward = (p.getX() - p.prevX) * -Math.sin(yaw) + (p.getZ() - p.prevZ) * Math.cos(yaw);
        double fall = Math.max(0, p.prevY - p.getY());
        float lift = (float) MathHelper.clamp(0.08 + forward * 3.5 + fall * 1.5, 0.05, 1.6);
        float wind = 0.04f + (float) Math.abs(forward) * 0.5f;
        time += 0.35f + (float) Math.abs(forward);
        for (int i = 0; i < N; i++) {
            prev[i] = angle[i];
            float target = (i == 0 ? lift * 0.8f : angle[i - 1] + (lift - angle[i - 1]) * 0.3f)
                    + MathHelper.sin(time - i * 0.6f) * wind * i / N;
            vel[i] = (vel[i] + (target - angle[i]) * 0.35f) * 0.65f;
            angle[i] = MathHelper.clamp(angle[i] + vel[i], 0f, 2.2f);
        }
    }
    public void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        var p = mc.player;
        if (!enabled || p == null || ctx.consumers() == null || mc.options.getPerspective().isFirstPerson()
                || p.isInvisible() || p.isFallFlying() || p.isSwimming() || p.isSleeping()
                || p.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA)) return;
        float td = ctx.tickDelta();
        Vec3d pos = p.getLerpedPos(td).subtract(ctx.camera().getPos());
        MatrixStack ms = ctx.matrixStack();
        ms.push();
        ms.translate(pos.x, pos.y, pos.z);
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-MathHelper.lerpAngleDegrees(td, p.prevBodyYaw, p.bodyYaw)));
        Matrix4f m = ms.peek().getPositionMatrix();
        VertexConsumer v = ctx.consumers().getBuffer(RenderLayer.getDebugQuads());
        float y = p.isSneaking() ? 1.15f : 1.42f, z = p.isSneaking() ? -0.25f : -0.17f, len = 0.08f;
        for (int i = 0; i < N; i++) {
            float a = MathHelper.lerp(td, prev[i], angle[i]);
            float y2 = y - len * MathHelper.cos(a), z2 = z - len * MathHelper.sin(a);
            int red = 90 + (int) (50 * MathHelper.cos(a * 2 + i * 0.3f));
            vert(v, m, -0.3f, y, z, red);
            vert(v, m, 0.3f, y, z, red);
            vert(v, m, 0.3f, y2, z2, red);
            vert(v, m, -0.3f, y2, z2, red);
            y = y2; z = z2;
        }
        ms.pop();
    }
    private static void vert(VertexConsumer v, Matrix4f m, float x, float y, float z, int red) {
        v.vertex(m, x, y, z).color(red, 10, 20, 255).next();
    }
}
