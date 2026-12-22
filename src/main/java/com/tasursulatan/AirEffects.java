package com.tasursulatan;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.*;
import org.joml.Matrix4f;
/** Visual-only particles floating around the camera, 8 styles. */
public class AirEffects extends Module {
    public AirEffects() {
        super("HavaEfekti", "Render");
        number("Stil", 1f, 1f, 8f, 1f);
        number("Yoğunluk", 150f, 50f, 300f, 50f);
        number("Boyut", 1f, 0.6f, 2f, 0.2f);
    }
    private static double wrap(double v, double size) { return v - Math.floor(v / size) * size - size / 2; }
    private static double hash(int i, int salt) {
        double s = Math.sin(i * 127.1 + salt * 311.7) * 43758.5453;
        return s - Math.floor(s);
    }
    public void render(WorldRenderContext ctx) {
        if (!enabled || ctx.consumers() == null) return;
        int style = (int) get("Stil").value;
        // vertical speed and color per style
        double[] fall = {-0.7, -0.15, 0.4, -9, 0.9, 0.5, -0.5, 0};
        int[] colors = {0xFFFFFF, 0xFFE060, 0xFF3060, 0x70A0FF, 0xFF7020, 0x80F0FF, 0xFF9AD0, 0xB0FF40};
        int rgb = colors[style - 1];
        double time = (System.currentTimeMillis() % 10000000) / 1000.0;
        Vec3d cam = ctx.camera().getPos();
        MatrixStack ms = ctx.matrixStack();
        VertexConsumer v = ctx.consumers().getBuffer(RenderLayer.getDebugQuads());
        float size = get("Boyut").value * 0.09f;
        for (int i = 0; i < (int) get("Yoğunluk").value; i++) {
            double phase = hash(i, 4) * 6.28;
            double x = wrap(hash(i, 1) * 24 + Math.sin(time + phase) * 0.5 - cam.x, 24);
            double y = wrap(hash(i, 2) * 14 + fall[style - 1] * time * (0.7 + hash(i, 5) * 0.6) - cam.y, 14);
            double z = wrap(hash(i, 3) * 24 + Math.cos(time * 0.8 + phase) * 0.5 - cam.z, 24);
            if (x * x + y * y + z * z < 2) continue;
            ms.push();
            ms.translate(x, y, z);
            ms.multiply(ctx.camera().getRotation());
            if (style != 3 && style != 4)
                ms.multiply(RotationAxis.POSITIVE_Z.rotation((float) (time * (style == 7 ? 2.5 : 0.8) + phase)));
            float pulse = style == 8 || style == 2 ? 0.6f + 0.4f * (float) Math.sin(time * 4 + phase) : 1f;
            shape(v, ms.peek().getPositionMatrix(), style, size * pulse, rgb);
            ms.pop();
        }
    }
    private static void shape(VertexConsumer v, Matrix4f m, int style, float s, int rgb) {
        switch (style) {
            case 1 -> { // snowflake
                for (int k = 0; k < 3; k++) {
                    float a = k * 1.047f, x = MathHelper.cos(a) * s, y = MathHelper.sin(a) * s;
                    line(v, m, -x, -y, x, y, s * 0.12f, rgb);
                }
            }
            case 4 -> line(v, m, 0, -s * 2.5f, 0, s * 2.5f, s * 0.08f, rgb); // rain
            case 8 -> { // firefly
                line(v, m, -s * 0.35f, 0, s * 0.35f, 0, s * 0.35f, rgb);
                line(v, m, -s, 0, s, 0, s * 0.05f, rgb);
                line(v, m, 0, -s, 0, s, s * 0.05f, rgb);
            }
            default -> { // outlines: star, heart, ember, bubble, petal
                int n = style == 2 ? 8 : style == 5 || style == 7 ? 4 : 16;
                float px = 0, py = 0;
                for (int k = 0; k <= n; k++) {
                    float a = k * MathHelper.TAU / n, x, y;
                    if (style == 3) {
                        float sin = MathHelper.sin(a);
                        x = s * sin * sin * sin;
                        y = s * (13 * MathHelper.cos(a) - 5 * MathHelper.cos(2 * a) - 2 * MathHelper.cos(3 * a) - MathHelper.cos(4 * a)) / 16f;
                    } else {
                        float r = style == 2 && k % 2 == 1 ? s * 0.3f : style == 5 ? s * 0.5f : s;
                        x = MathHelper.cos(a) * r * (style == 7 ? 0.5f : 1f);
                        y = MathHelper.sin(a) * r;
                    }
                    if (k > 0) line(v, m, px, py, x, y, s * 0.12f, rgb);
                    px = x; py = y;
                }
            }
        }
    }
    private static void line(VertexConsumer v, Matrix4f m, float x1, float y1, float x2, float y2, float w, int rgb) {
        float len = Math.max(0.0001f, MathHelper.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1)));
        float nx = -(y2 - y1) / len * w, ny = (x2 - x1) / len * w;
        float[][] p = {{x1 + nx, y1 + ny}, {x2 + nx, y2 + ny}, {x2 - nx, y2 - ny}, {x1 - nx, y1 - ny}};
        for (float[] q : p) v.vertex(m, q[0], q[1], 0).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 220).next();
    }
}
