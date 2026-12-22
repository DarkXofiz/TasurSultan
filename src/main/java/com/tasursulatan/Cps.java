package com.tasursulatan;
import java.util.ArrayDeque;
import net.minecraft.client.MinecraftClient;
public class Cps {
    private static final ArrayDeque<Long> CLICKS = new ArrayDeque<>();
    private static boolean down;
    public static void update(MinecraftClient mc) {
        boolean now = mc.options.attackKey.isPressed();
        if (now && !down) CLICKS.add(System.currentTimeMillis());
        down = now;
    }
    public static int get() {
        long limit = System.currentTimeMillis() - 1000;
        while (!CLICKS.isEmpty() && CLICKS.peek() < limit) CLICKS.poll();
        return CLICKS.size();
    }
}
