package com.tasursulatan;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;
import org.joml.*;
/** Cloth cape: verlet chain (gravity, drag, gusts, turn sway) with rippling edges. */
public class Phycs extends Module {
    private static final Identifier TEXTURE = new Identifier("tasursulatan", "textures/cape.png");
    private static final int N = 16, COLS = 6;
    private static final float LEN = 0.0625f;
    // simulation: y/z = now, oy/oz = last tick (verlet velocity)
    private final float[] y = new float[N + 1], z = new float[N + 1], oy = new float[N + 1], oz = new float[N + 1];
    private float time, oldTime, sway, oldSway, speed, oldSpeed;
    public Phycs() { super("Phycs", "Render"); reset(); }
    private void reset() {
        for (int i = 0; i <= N; i++) { y[i] = oy[i] = -i * LEN; z[i] = oz[i] = -0.001f * i; }
    }
    @Override public void disable(MinecraftClient mc) { reset(); }
    @Override public void tick(MinecraftClient mc) {
        var p = mc.player;
        double yaw = java.lang.Math.toRadians(p.bodyYaw);
        float forward = (float) ((p.getX() - p.prevX) * -java.lang.Math.sin(yaw) + (p.getZ() - p.prevZ) * java.lang.Math.cos(yaw));
        float vertical = MathHelper.clamp((float) (p.getY() - p.prevY), -1f, 1f);
        oldTime = time; oldSway = sway; oldSpeed = speed;
        speed = MathHelper.clamp(java.lang.Math.abs(forward) * 3f, 0f, 1f);
        time += 0.45f + speed;
        sway = MathHelper.clamp(sway * 0.8f + MathHelper.wrapDegrees(p.bodyYaw - p.prevBodyYaw) * 0.004f, -0.35f, 0.35f);
        float gust = MathHelper.sin(time * 0.37f) * MathHelper.sin(time * 0.13f);
        for (int i = 1; i <= N; i++) {
            float vy = (y[i] - oy[i]) * 0.82f, vz = (z[i] - oz[i]) * 0.82f;
            oy[i] = y[i]; oz[i] = z[i];
            y[i] += vy - 0.018f - vertical * 0.03f;
            z[i] += vz - MathHelper.clamp(forward, -0.1f, 1f) * 0.085f - 0.0015f
                    + gust * 0.002f + MathHelper.sin(time - i * 0.55f) * (0.001f + speed * 0.008f);
        }
        for (int k = 0; k < 8; k++)
            for (int i = 1; i <= N; i++) {
                float dy = y[i] - y[i - 1], dz = z[i] - z[i - 1];
                float d = MathHelper.sqrt(dy * dy + dz * dz);
                if (d < 1e-5f) { dy = -LEN; dz = 0; d = LEN; }
                y[i] = y[i - 1] + dy / d * LEN;
                z[i] = java.lang.Math.min(z[i - 1] + dz / d * LEN, 0f); // never inside the body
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
        ms.translate(pos.x, pos.y + (p.isSneaking() ? 1.17 : 1.42), pos.z);
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-MathHelper.lerpAngleDegrees(td, p.prevBodyYaw, p.bodyYaw)));
        ms.translate(0, 0, p.isSneaking() ? -0.27 : -0.17);
        Matrix4f m = ms.peek().getPositionMatrix();
        Matrix3f n = ms.peek().getNormalMatrix();
        VertexConsumer v = ctx.consumers().getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
        int light = WorldRenderer.getLightmapCoordinates(ctx.world(), p.getBlockPos());
        for (int i = 0; i < N; i++)
            for (int c = 0; c < COLS; c++) {
                vert(v, m, n, i, c, td, light);
                vert(v, m, n, i, c + 1, td, light);
                vert(v, m, n, i + 1, c + 1, td, light);
                vert(v, m, n, i + 1, c, td, light);
            }
        ms.pop();
    }
    private void vert(VertexConsumer v, Matrix4f m, Matrix3f n, int i, int c, float td, int light) {
        float down = (float) i / N, u = (float) c / COLS;
        float t = MathHelper.lerp(td, oldTime, time), s = MathHelper.lerp(td, oldSpeed, speed);
        float ripple = MathHelper.sin(t - i * 0.6f + u * 4f) * (0.012f + s * 0.05f) * down;
        float px = 0.3f - 0.6f * u + MathHelper.lerp(td, oldSway, sway) * down * down;
        float py = MathHelper.lerp(td, oy[i], y[i]);
        float pz = MathHelper.lerp(td, oz[i], z[i]) - java.lang.Math.abs(ripple) - MathHelper.sin(u * 3.1416f) * 0.025f * down;
        v.vertex(m, px, py, pz).color(255, 255, 255, 255).texture(u, down).overlay(OverlayTexture.DEFAULT_UV)
         .light(light).normal(n, ripple * 6f, 0.4f, -1f).next();
    }
}
