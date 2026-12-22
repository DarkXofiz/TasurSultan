package com.tasursulatan;
import net.minecraft.client.MinecraftClient;
public class Module {
    public final String name, category;
    public boolean enabled;
    public Module(String name, String category) { this.name = name; this.category = category; }
    public void tick(MinecraftClient mc) {}
    public void disable(MinecraftClient mc) {}
    public void toggle(MinecraftClient mc) { enabled = !enabled; if (!enabled) disable(mc); }
}
