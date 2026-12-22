package com.tasursulatan;
import java.util.function.Function;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
public class HudModule extends Module {
    public int x, y, color = 0xFFFFFFFF;
    public float scale = 1f;
    private final Function<MinecraftClient, String> text;
    public HudModule(String name, int x, int y, Function<MinecraftClient, String> text) {
        super(name, "HUD"); this.x = x; this.y = y; this.text = text;
    }
    public void draw(DrawContext c, MinecraftClient mc) {
        var ms = c.getMatrices();
        ms.push();
        ms.translate(x, y, 0);
        ms.scale(scale, scale, 1f);
        c.drawTextWithShadow(mc.textRenderer, text.apply(mc), 0, 0, color);
        ms.pop();
    }
}
