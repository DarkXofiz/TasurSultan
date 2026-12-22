package com.tasursulatan;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
public class ClickGui extends Screen {
    private static final String[] TABS = {"Combat", "Movement", "Render", "HUD"};
    private static final int ROW = 13, TOP = 52;
    private String search = "";
    private HudModule dragging;
    private boolean editing;
    private int scroll;
    private Module binding;
    private long boundAt;
    private static final int[] THEMES = {0xF01020, 0x2080FF, 0xA030FF, 0x20D060};
    private final long opened = System.currentTimeMillis();
    public ClickGui() { super(Text.literal("TasurSultan")); }
    private int panel() { return Math.min(112, (width - 20) / 4); }
    private int left(int i) { return (width - panel() * 4 - 12) / 2 + i * (panel() + 4); }
    private List<Module> list(String tab) {
        return Modules.ALL.stream().filter(m -> m.category.equals(tab)
                && m.name.toLowerCase().contains(search.toLowerCase())).toList();
    }
    private record Row(Module m, Setting s, boolean bind) {}
    private static final java.util.Set<Module> expanded = new java.util.HashSet<>();
    private List<Row> rows(String tab) {
        List<Row> rows = new java.util.ArrayList<>();
        for (Module m : list(tab)) {
            rows.add(new Row(m, null, false));
            if (!expanded.contains(m)) continue;
            for (Setting set : m.settings) rows.add(new Row(m, set, false));
        }
        return rows;
    }
    private int pulse(int offset) {
        float k = 0.75f + 0.25f * MathHelper.sin((System.currentTimeMillis() % 100000) / 300f + offset);
        int t = THEMES[Config.theme];
        return 0xFF000000 | (int) ((t >> 16 & 255) * k) << 16 | (int) ((t >> 8 & 255) * k) << 8 | (int) ((t & 255) * k);
    }
    @Override public void render(DrawContext c, int mx, int my, float delta) {
        c.fillGradient(0, 0, width, height, 0xC0000000, 0xD0300008);
        for (Module m : Modules.ALL)
            if (editing && m instanceof HudModule h && h.enabled && client.player != null) h.draw(c, client);
        String[] labels = {editing ? "Menüye dön" : "HUD düzenle", "Profil " + Config.profile, "Tema", "Kopyala", "Yapıştır"};
        for (int i = 0; i < labels.length; i++) button(c, i, labels[i], mx, my);
        Notify.draw(c, client);
        if (editing) {
            c.drawCenteredTextWithShadow(textRenderer, "Sürükle: taşı | Tekerlek: boyut | Sağ tık: renk", width / 2, height / 2, 0xFFFFFFFF);
            return;
        }
        var ms = c.getMatrices();
        ms.push();
        ms.translate(width / 2f, 6, 0);
        ms.scale(2f, 2f, 1f);
        c.drawCenteredTextWithShadow(textRenderer, "✦ TasurSultan ✦", 0, 0, pulse(0));
        ms.pop();
        c.drawCenteredTextWithShadow(textRenderer, search.isEmpty() ? "Aramak için yaz..." : "Ara: " + search + "_", width / 2, 27, 0xFFAAAAAA);
        float open = Math.min(1f, (System.currentTimeMillis() - opened) / 350f);
        int slide = (int) ((1 - open) * (1 - open) * height);
        for (int i = 0; i < TABS.length; i++) {
            int x = left(i), y = TOP - 16 + slide * (i + 1) / 2, w = panel();
            List<Module> mods = list(TABS[i]);
            c.fill(x - 1, y - 1, x + w + 1, y + 16, pulse(i));
            c.fillGradient(x, y, x + w, y + 15, 0xFF3A0008, 0xFF120004);
            c.drawCenteredTextWithShadow(textRenderer, TABS[i], x + w / 2, y + 4, 0xFFFFFFFF);
            y += 16;
            c.enableScissor(x, y, x + w, height - 22);
            int rowY = y - scroll;
            for (Row row : rows(TABS[i])) {
                Module m = row.m();
                boolean hover = mx >= x && mx < x + w && my >= rowY && my < rowY + ROW && my >= y;
                c.fill(x, rowY, x + w, rowY + ROW, hover ? 0xF02A2A2A : row.s() == null && !row.bind() ? 0xE0101010 : 0xE01C0A0E);
                String label;
                if (row.s() != null) label = row.s().label();
                else if (row.bind()) label = binding == m ? "Tuşa bas..." : "Tuş: " + (m.key > 0
                        ? net.minecraft.client.util.InputUtil.fromKeyCode(m.key, 0).getLocalizedText().getString() : "yok");
                else {
                    label = m.name + (expanded.contains(m) ? "  -" : "  +");
                    if (m.enabled) c.fillGradient(x, rowY, x + w, rowY + ROW, 0x90000000 | THEMES[Config.theme], 0x30000000 | THEMES[Config.theme]);
                }
                boolean child = row.s() != null || row.bind();
                if (child) c.fill(x + 2, rowY, x + 3, rowY + ROW, pulse(i));
                c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(label, w - 8), x + (child ? 7 : 4), rowY + 3, child ? 0xFFCCCCCC : 0xFFFFFFFF);
                rowY += ROW;
            }
            c.disableScissor();
        }
    }
    private int buttonWidth() { return Math.min(84, (width - 8) / 5); }
    private void button(DrawContext c, int i, String s, int mx, int my) {
        int w = buttonWidth(), x = 4 + i * w;
        boolean hover = mx >= x && mx < x + w - 2 && my >= height - 18;
        c.fill(x, height - 18, x + w - 2, height - 4, hover ? 0xFF000000 | THEMES[Config.theme] : 0xFF201014);
        c.drawCenteredTextWithShadow(textRenderer, s, x + w / 2 - 1, height - 15, 0xFFFFFFFF);
    }
    private HudModule hudAt(double mx, double my) {
        for (Module m : Modules.ALL)
            if (m instanceof HudModule h && h.enabled && mx >= h.x && mx < h.x + 90 * h.scale && my >= h.y && my < h.y + 10 * h.scale) return h;
        return null;
    }
    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (my >= height - 18) {
            int i = (int) (mx - 4) / buttonWidth();
            if (i == 0) editing = !editing;
            else if (i == 1) Config.nextProfile();
            else if (i == 2) Config.theme = (Config.theme + 1) % THEMES.length;
            else if (i == 3) { client.keyboard.setClipboard(Config.toJson()); Notify.add("Ayarlar kopyalandı"); }
            else if (i == 4) Notify.add(Config.apply(client.keyboard.getClipboard()) ? "Ayarlar yüklendi" : "Geçersiz ayar");
            return true;
        }
        if (editing) {
            HudModule hit = hudAt(mx, my);
            if (hit != null && button == 1) {
                int[] colors = {0xFFFFFFFF, 0xFFFF5555, 0xFF55FF55, 0xFF55FFFF, 0xFFFFFF55, 0xFFFF55FF};
                int next = 0;
                for (int i = 0; i < colors.length; i++) if (colors[i] == hit.color) next = (i + 1) % colors.length;
                hit.color = colors[next];
            } else dragging = hit;
            return true;
        }
        if (my < TOP || my >= height - 22) return false;
        for (int i = 0; i < TABS.length; i++) {
            if (mx < left(i) || mx >= left(i) + panel()) continue;
            List<Row> rows = rows(TABS[i]);
            int index = (int) Math.floor((my - TOP + scroll) / ROW);
            if (index >= 0 && index < rows.size()) {
                Row row = rows.get(index);
                if (row.s() != null) row.s().cycle(button == 1 ? -1 : 1);
                else if (row.bind()) binding = row.m();
                else if (button == 1) { if (!expanded.remove(row.m())) expanded.add(row.m()); }
                else row.m().toggle(client);
            }
            return true;
        }
        return false;
    }
    private void scrollBy(double amount) {
        int most = 0;
        for (String t : TABS) most = Math.max(most, rows(t).size());
        int max = Math.max(0, most * ROW - (height - TOP - 22));
        scroll = (int) Math.max(0, Math.min(max, scroll + amount));
    }
    @Override public boolean mouseScrolled(double mx, double my, double amount) {
        HudModule h = editing ? hudAt(mx, my) : null;
        if (h != null) h.scale = Math.max(0.5f, Math.min(3f, h.scale + (float) Math.signum(amount) * 0.1f));
        else if (!editing) scrollBy(-amount * ROW);
        return true;
    }
    @Override public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (dragging != null) {
            dragging.x = Math.max(0, Math.min(width - 40, (int) mx));
            dragging.y = Math.max(0, Math.min(height - 10, (int) my));
        }
        return true;
    }
    @Override public boolean mouseReleased(double mx, double my, int b) { dragging = null; return true; }
    @Override public boolean charTyped(char ch, int mods) {
        if (binding == null && System.currentTimeMillis() - boundAt > 100 && search.length() < 20) { search += ch; scroll = 0; }
        return true;
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (binding != null) {
            if (key != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE)
                binding.key = key == org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE ? -1 : key;
            binding = null;
            boundAt = System.currentTimeMillis();
            return true;
        }
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1); return true;
        }
        return super.keyPressed(key, scan, mods);
    }
    @Override public void removed() { Config.save(); }
    @Override public boolean shouldPause() { return false; }
}
