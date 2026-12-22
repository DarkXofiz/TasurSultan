package com.tasursulatan;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;
public class Client implements ClientModInitializer {
    @Override public void onInitializeClient() {
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding("TasurSulatan GUI", GLFW.GLFW_KEY_RIGHT_SHIFT, "TasurSulatan"));
        Config.load();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.wasPressed()) mc.setScreen(new ClickGui());
            if (mc.player == null || mc.world == null) return;
            for (Module m : Modules.ALL) {
                boolean down = m.key > 0 && net.minecraft.client.util.InputUtil.isKeyPressed(mc.getWindow().getHandle(), m.key);
                if (down && !m.held && mc.currentScreen == null) { m.toggle(mc); Config.save(); }
                m.held = down;
            }
            for (Module m : Modules.ALL) if (m.enabled) m.tick(mc);
        });
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
            AuraMark.render(ctx);
            for (Module m : Modules.ALL) {
                if (m instanceof Phycs cape) cape.render(ctx);
                if (m instanceof AirEffects air) air.render(ctx);
                if (m instanceof EntityBoxes boxes) boxes.render(ctx);
            }
        });
        HudRenderCallback.EVENT.register((c, delta) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            Cps.update(mc);
            if (mc.player == null || mc.options.hudHidden || mc.currentScreen instanceof ClickGui) return;
            for (Module m : Modules.ALL) if (m instanceof HudModule h && h.enabled) h.draw(c, mc);
            Notify.draw(c, mc);
        });
    }
}
