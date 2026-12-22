package com.tasursulatan;
public class Setting {
    public final String name;
    public final float min, max, step;
    public final boolean toggle;
    public float value;
    public Setting(String name, float value, float min, float max, float step, boolean toggle) {
        this.name = name; this.value = value; this.min = min; this.max = max; this.step = step; this.toggle = toggle;
    }
    public boolean on() { return value > 0.5f; }
    public void cycle(int dir) {
        float next = value + dir * step;
        value = next > max + 0.001f ? min : next < min - 0.001f ? max : Math.round(next * 10) / 10f;
    }
    public String label() {
        if (toggle) return name + ": " + (on() ? "Açık" : "Kapalı");
        return name + ": " + (step >= 1 ? String.valueOf((int) value) : String.format("%.1f", value));
    }
}
