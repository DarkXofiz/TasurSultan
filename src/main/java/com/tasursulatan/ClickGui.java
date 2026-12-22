package com.tasursulatan;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
public class ClickGui extends Screen {
    private static final String[] TABS = {"Combat", "Movement", "Render", "HUD"};
    private static String tab = "HUD";
    private String search = "";
    private HudModule dragging;
    public ClickGui() { super(Text.literal("TasurSulatan")); }
    private int left() { return width / 2 - 100; }
    private int top() { return Math.max(4, height / 2 - 100); }
    private List<Module> shown() {
        return Modules.ALL.stream().filter(m -> search.isEmpty() ? m.category.equals(tab)
                : m.name.toLowerCase().contains(search.toLowerCase())).toList();
    }
    @Override public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c);
        int x = left(), y = top();
        for (int i = 0; i < TABS.length; i++) {
            c.fill(x + i * 50, y, x + i * 50 + 49, y + 14, TABS[i].equals(tab) ? 0xFF444444 : 0xFF1A1A1A);
            c.drawCenteredTextWithShadow(textRenderer, TABS[i], x + i * 50 + 25, y + 3, 0xFFFFFFFF);
        }
        c.drawTextWithShadow(textRenderer, "Ara: " + search + "_", x, y + 18, 0xFFAAAAAA);
        y += 30;
        for (Module m : shown()) {
            c.fill(x, y, x + 200, y + 13, m.enabled ? 0xFF333333 : 0xFF151515);
            c.drawTextWithShadow(textRenderer, m.name, x + 4, y + 3, m.enabled ? 0xFF55FF55 : 0xFFAAAAAA);
            y += 14;
        }
        for (Module m : Modules.ALL)
            if (m instanceof HudModule h && h.enabled && client.player != null) h.draw(c, client);
    }
    @Override public boolean mouseClicked(double mx, double my, int button) {
        HudModule hit = hudAt(mx, my);
        if (button == 1 && hit != null) {
            int[] colors = {0xFFFFFFFF, 0xFFFF5555, 0xFF55FF55, 0xFF55FFFF, 0xFFFFFF55, 0xFFFF55FF};
            int next = 0;
            for (int i = 0; i < colors.length; i++) if (colors[i] == hit.color) next = (i + 1) % colors.length;
            hit.color = colors[next];
            return true;
        }
        int col = (int) Math.floor((mx - left()) / 50);
        if (col >= 0 && col < TABS.length && my >= top() && my < top() + 14) { tab = TABS[col]; search = ""; return true; }
        List<Module> list = shown();
        int row = (int) Math.floor((my - top() - 30) / 14);
        if (mx >= left() && mx < left() + 200 && row >= 0 && row < list.size()) { list.get(row).toggle(client); return true; }
        for (Module m : Modules.ALL)
            if (m instanceof HudModule h && h.enabled && mx >= h.x && mx < h.x + 90 && my >= h.y && my < h.y + 10) { dragging = h; return true; }
        return false;
    }
    private HudModule hudAt(double mx, double my) {
        for (Module m : Modules.ALL)
            if (m instanceof HudModule h && h.enabled && mx >= h.x && mx < h.x + 90 * h.scale && my >= h.y && my < h.y + 10 * h.scale) return h;
        return null;
    }
    @Override public boolean mouseScrolled(double mx, double my, double amount) {
        HudModule h = hudAt(mx, my);
        if (h == null) return false;
        h.scale = Math.max(0.5f, Math.min(3f, h.scale + (float) Math.signum(amount) * 0.1f));
        return true;
    }
    @Override public boolean charTyped(char ch, int mods) {
        if (search.length() < 20) search += ch;
        return true;
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1); return true;
        }
        return super.keyPressed(key, scan, mods);
    }
    @Override public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (dragging == null) return false;
        dragging.x = Math.max(0, Math.min(width - 90, (int) mx));
        dragging.y = Math.max(0, Math.min(height - 10, (int) my));
        return true;
    }
    @Override public boolean mouseReleased(double mx, double my, int b) { dragging = null; return true; }
    @Override public void removed() { Config.save(); }
    @Override public boolean shouldPause() { return false; }
}
