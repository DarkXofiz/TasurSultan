package com.tasursulatan;
import com.google.gson.*;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
public class Config {
    public static int profile = 1, theme = 0;
    private static Path file(int n) {
        return FabricLoader.getInstance().getConfigDir().resolve(n == 1 ? "tasursulatan.json" : "tasursulatan-" + n + ".json");
    }
    public static String toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("_theme", theme);
        for (Module m : Modules.ALL) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.enabled);
            o.addProperty("key", m.key);
            for (Setting s : m.settings) o.addProperty("s_" + s.name, s.value);
            if (m instanceof HudModule h) {
                o.addProperty("x", h.x); o.addProperty("y", h.y);
                o.addProperty("color", h.color); o.addProperty("scale", h.scale);
            }
            root.add(m.name, o);
        }
        return new GsonBuilder().setPrettyPrinting().create().toJson(root);
    }
    public static boolean apply(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (root.has("_theme")) theme = Math.floorMod(root.get("_theme").getAsInt(), 4);
            for (Module m : Modules.ALL) {
                JsonObject o = root.getAsJsonObject(m.name);
                if (o == null) continue;
                boolean on = o.has("enabled") && o.get("enabled").getAsBoolean();
                if (m.enabled && !on) m.disable(MinecraftClient.getInstance());
                m.enabled = on;
                m.key = -1; // key binding removed from the menu
                for (Setting s : m.settings)
                    if (o.has("s_" + s.name)) s.value = Math.max(s.min, Math.min(s.max, o.get("s_" + s.name).getAsFloat()));
                if (m instanceof HudModule h) {
                    if (o.has("x")) h.x = o.get("x").getAsInt();
                    if (o.has("y")) h.y = o.get("y").getAsInt();
                    if (o.has("color")) h.color = o.get("color").getAsInt();
                    if (o.has("scale")) h.scale = o.get("scale").getAsFloat();
                }
            }
            return true;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }
    public static void save() {
        try { Files.writeString(file(profile), toJson()); } catch (Exception e) { e.printStackTrace(); }
    }
    public static void load() {
        try { if (Files.exists(file(profile))) apply(Files.readString(file(profile))); }
        catch (Exception e) { e.printStackTrace(); }
    }
    public static void nextProfile() { save(); profile = profile % 3 + 1; load(); }
}
