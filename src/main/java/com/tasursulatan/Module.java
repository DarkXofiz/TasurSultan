package com.tasursulatan;
import net.minecraft.client.MinecraftClient;
public class Module {
    public final String name, category;
    public boolean enabled, held;
    public int key = -1;
    public final java.util.List<Setting> settings = new java.util.ArrayList<>();
    protected void number(String n, float v, float min, float max, float step) { settings.add(new Setting(n, v, min, max, step, false)); }
    protected void option(String n, boolean v) { settings.add(new Setting(n, v ? 1 : 0, 0, 1, 1, true)); }
    public Setting get(String n) { return settings.stream().filter(s -> s.name.equals(n)).findFirst().orElseThrow(); }
    public Module(String name, String category) { this.name = name; this.category = category; }
    public void tick(MinecraftClient mc) {}
    public void disable(MinecraftClient mc) {}
    public void toggle(MinecraftClient mc) { enabled = !enabled; if (!enabled) disable(mc);
        Notify.add(name + (enabled ? " açıldı" : " kapandı"));
    }
}
