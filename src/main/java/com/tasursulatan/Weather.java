package com.tasursulatan;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.*;
/** Animated particle weather, visible only to you. */
public class Weather extends Module {
    private static final String[] NAMES = {"Kar", "Kiraz yaprağı", "Yıldız", "Köz", "Ruh alevi", "Portal", "Kül", "Kalp"};
    private static final DefaultParticleType[] TYPES = {ParticleTypes.SNOWFLAKE, ParticleTypes.CHERRY_LEAVES,
            ParticleTypes.END_ROD, ParticleTypes.SMALL_FLAME, ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.PORTAL,
            ParticleTypes.WHITE_ASH, ParticleTypes.HEART};
    // vertical speed of each model: negative falls, positive rises
    private static final double[] SPEED = {-0.08, 0, -0.02, 0.04, 0.03, -0.3, 0, 0};
    private int shown = -1, age;
    public Weather() {
        super("Hava", "Render");
        number("Model", 1f, 1f, 8f, 1f);
        number("Yoğunluk", 4f, 1f, 10f, 1f);
    }
    @Override public void disable(MinecraftClient mc) { shown = -1; }
    @Override public void tick(MinecraftClient mc) {
        if (mc.isPaused()) return;
        int i = (int) get("Model").value - 1;
        if (i != shown) { Notify.add("Hava: " + NAMES[i]); shown = i; }
        age++;
        // hearts are large, so spawn far fewer of them
        if (i == 7 && age % 4 != 0) return;
        int count = i == 7 ? 1 : (int) get("Yoğunluk").value * (i == 6 ? 4 : 1);
        var r = mc.world.random;
        double wind = Math.sin(age / 40.0) * 0.04;
        for (int n = 0; n < count; n++) {
            double x = mc.player.getX() + (r.nextDouble() - 0.5) * 20;
            double z = mc.player.getZ() + (r.nextDouble() - 0.5) * 20;
            double y = mc.player.getY() + (SPEED[i] > 0 ? r.nextDouble() * 3 : 1 + r.nextDouble() * 7);
            mc.world.addParticle(TYPES[i], x, y, z, wind, SPEED[i], wind * 0.5);
        }
    }
}
