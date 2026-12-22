package com.tasursulatan;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
public class Notify {
    private record Note(String text, long time) {}
    private static final List<Note> NOTES = new ArrayList<>();
    public static void add(String text) {
        NOTES.add(new Note(text, System.currentTimeMillis()));
        if (NOTES.size() > 4) NOTES.remove(0);
    }
    public static void draw(DrawContext c, MinecraftClient mc) {
        long now = System.currentTimeMillis();
        NOTES.removeIf(n -> now - n.time() > 2000);
        int y = c.getScaledWindowHeight() - 60;
        for (Note n : NOTES) {
            long age = now - n.time();
            float in = Math.min(1f, Math.min(age, 2000 - age) / 200f);
            int w = mc.textRenderer.getWidth(n.text()) + 12;
            int x = c.getScaledWindowWidth() - (int) (w * in);
            c.fill(x, y, x + w, y + 14, 0xE0100004);
            c.fill(x, y, x + 2, y + 14, 0xFFC00018);
            c.drawTextWithShadow(mc.textRenderer, n.text(), x + 6, y + 3, 0xFFFFFFFF);
            y -= 16;
        }
    }
}
