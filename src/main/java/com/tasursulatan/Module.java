package com.tasursulatan;
import net.minecraft.client.MinecraftClient;
public class Module {
    public final String name, category;
    public boolean enabled, held;
    public int key = -1;
    public Module(String name, String category) { this.name = name; this.category = category; }
    public void tick(MinecraftClient mc) {}
    public void disable(MinecraftClient mc) {}
    public void toggle(MinecraftClient mc) { enabled = !enabled; if (!enabled) disable(mc);
        Notify.add(name + (enabled ? " açıldı" : " kapandı"));
    }
}
