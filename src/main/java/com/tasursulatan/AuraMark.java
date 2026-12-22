package com.tasursulatan;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.*;
import org.joml.Matrix4f;
/** Animated marker on the Aura target: 5 shapes x 3 motions = 15 styles. */
public class AuraMark {
    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Module aura = Extras.aura;
        var t = Extras.target;
        if (aura == null || !aura.enabled || t == null || !t.isAlive() || mc.player == null
                || !Extras.allowed(mc) || !aura.get("İşaret").on() || ctx.consumers() == null) return;
        int style = (int) aura.get("Stil").value - 1, type = style % 5, variant = style / 5;
        float time = (System.currentTimeMillis() % 1000000) / 1000f;
        Vec3d center = t.getLerpedPos(ctx.tickDelta()).add(0, t.getHeight() * 0.55, 0);
        Vec3d rel = center.subtract(ctx.camera().getPos());
        rel = rel.subtract(rel.normalize().multiply(Math.min(0.8, rel.length() * 0.5)));
        MatrixStack ms = ctx.matrixStack();
        ms.push();
        ms.translate(rel.x, rel.y, rel.z);
        ms.multiply(ctx.camera().getRotation());
        Matrix4f m = ms.peek().getPositionMatrix();
        VertexConsumer v = ctx.consumers().getBuffer(RenderLayer.getDebugQuads());
        int count = new int[]{4, 3, 6}[variant];
        float spin = new float[]{0f, 1.8f, -3.5f}[variant] * time;
        float r = aura.get("Boyut").value * (0.45f + 0.08f * MathHelper.sin(time * (4 + variant * 2)));
        int rgb = MathHelper.hsvToRgb((0.38f + style * 0.067f + (variant == 2 ? time * 0.2f : 0)) % 1f, 0.85f, 1f);
        for (int i = 0; i < count; i++) {
            float a = spin + i * MathHelper.TAU / count + MathHelper.HALF_PI;
            switch (type) {
                case 0, 1 -> { // chevrons pointing in / out
                    float tip = type == 0 ? r * 0.65f : r * 1.3f, w = 1.7f / count;
                    line(v, m, a - w, r, a, tip, rgb);
                    line(v, m, a, tip, a + w, r, rgb);
                }
                case 2 -> { // broken ring
                    float w = 2.2f / count;
                    for (int k = 0; k < 4; k++)
                        line(v, m, a - w / 2 + w * k / 4, r, a - w / 2 + w * (k + 1) / 4, r, rgb);
                }
                case 3 -> { // diamonds
                    line(v, m, a - 0.12f, r, a, r * 1.2f, rgb);
                    line(v, m, a, r * 1.2f, a + 0.12f, r, rgb);
                    line(v, m, a + 0.12f, r, a, r * 0.8f, rgb);
                    line(v, m, a, r * 0.8f, a - 0.12f, r, rgb);
                }
                default -> line(v, m, a, r * 0.6f, a + 0.35f, r * 1.15f, rgb); // blades
            }
        }
        ms.pop();
    }
    private static void line(VertexConsumer v, Matrix4f m, float a1, float r1, float a2, float r2, int rgb) {
        float x1 = MathHelper.cos(a1) * r1, y1 = MathHelper.sin(a1) * r1;
        float x2 = MathHelper.cos(a2) * r2, y2 = MathHelper.sin(a2) * r2;
        float len = Math.max(0.001f, MathHelper.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1)));
        float nx = -(y2 - y1) / len * 0.03f, ny = (x2 - x1) / len * 0.03f;
        float[][] p = {{x1 + nx, y1 + ny}, {x2 + nx, y2 + ny}, {x2 - nx, y2 - ny}, {x1 - nx, y1 - ny}};
        for (float[] q : p) v.vertex(m, q[0], q[1], 0).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255).next();
    }
}
