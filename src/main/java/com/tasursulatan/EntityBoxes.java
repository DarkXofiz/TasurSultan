package com.tasursulatan;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.entity.*;
/** Boxes around mobs and items. Singleplayer only, hidden behind walls. */
public class EntityBoxes extends Module {
    public EntityBoxes() { super("EntityBoxes", "Render"); }
    public void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!enabled || mc.player == null || !Extras.allowed(mc) || ctx.consumers() == null) return;
        var cam = ctx.camera().getPos();
        VertexConsumer v = ctx.consumers().getBuffer(RenderLayer.getLines());
        for (Entity e : ctx.world().getEntities()) {
            if (e == mc.player || !(e instanceof LivingEntity || e instanceof ItemEntity)) continue;
            boolean item = e instanceof ItemEntity;
            WorldRenderer.drawBox(ctx.matrixStack(), v, e.getBoundingBox().offset(-cam.x, -cam.y, -cam.z),
                    item ? 1f : 0.3f, 1f, item ? 0.3f : 1f, 1f);
        }
    }
}
