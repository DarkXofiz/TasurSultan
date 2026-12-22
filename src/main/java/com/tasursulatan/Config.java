package com.tasursulatan;
import com.google.gson.*;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;
public class Config {
    static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("tasursulatan.json");
    public static void save() {
        JsonObject root = new JsonObject();
        for (Module m : Modules.ALL) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.enabled);
            if (m instanceof HudModule h) { o.addProperty("x", h.x); o.addProperty("y", h.y); o.addProperty("color", h.color); o.addProperty("scale", h.scale); }
            root.add(m.name, o);
        }
        try { Files.writeString(FILE, new GsonBuilder().setPrettyPrinting().create().toJson(root)); }
        catch (Exception e) { e.printStackTrace(); }
    }
    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            for (Module m : Modules.ALL) {
                JsonObject o = root.getAsJsonObject(m.name);
                if (o == null) continue;
                m.enabled = o.get("enabled").getAsBoolean();
                if (m instanceof HudModule h) { h.x = o.get("x").getAsInt(); h.y = o.get("y").getAsInt();
                    if (o.has("color")) h.color = o.get("color").getAsInt();
                    if (o.has("scale")) h.scale = o.get("scale").getAsFloat();
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
    }
}
