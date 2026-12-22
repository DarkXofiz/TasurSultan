package com.tasursulatan;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.*;
import net.minecraft.util.Hand;
public class Modules {
    public static final List<Module> ALL = new ArrayList<>();
    static {
        ALL.add(new Module("AutoSprint", "Movement") {
            @Override public void tick(MinecraftClient mc) {
                if (mc.player.forwardSpeed > 0 && !mc.player.isSneaking() && !mc.player.horizontalCollision
                        && !mc.player.isUsingItem() && mc.player.getHungerManager().getFoodLevel() > 6)
                    mc.player.setSprinting(true);
            }
        });
        ALL.add(new Module("Fullbright", "Render") {
            @Override public void tick(MinecraftClient mc) {
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
            }
            @Override public void disable(MinecraftClient mc) {
                if (mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            }
        });
        // Training aura: singleplayer only, hostile mobs only
        ALL.add(new Module("TrainingAura", "Combat") {
            @Override public void tick(MinecraftClient mc) {
                if (!mc.isInSingleplayer() || mc.currentScreen != null || mc.player.getAttackCooldownProgress(0.5f) < 1f) return;
                Entity best = null; double dist = 3.0 * 3.0;
                for (Entity e : mc.world.getEntities()) {
                    if (!(e instanceof HostileEntity h) || !h.isAlive() || !mc.player.canSee(e)) continue;
                    double d = mc.player.squaredDistanceTo(e);
                    double look = mc.player.getRotationVec(1f).dotProduct(e.getBoundingBox().getCenter().subtract(mc.player.getEyePos()).normalize());
                    if (d < dist && look > 0.5) { best = e; dist = d; }
                }
                if (best != null) { mc.interactionManager.attackEntity(mc.player, best); mc.player.swingHand(Hand.MAIN_HAND); }
            }
        });
        ALL.add(new HudModule("FPS", 4, 4, mc -> "FPS: " + mc.getCurrentFps()));
        ALL.add(new HudModule("XYZ", 4, 16, mc -> String.format("XYZ: %.1f %.1f %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ())));
        ALL.add(new HudModule("Direction", 4, 28, mc -> "Yön: " + mc.player.getHorizontalFacing().asString()));
        ALL.add(new HudModule("Speed", 4, 40, mc -> String.format("Hız: %.1f blok/sn",
                Math.hypot(mc.player.getX() - mc.player.prevX, mc.player.getZ() - mc.player.prevZ) * 20)));
        ALL.add(new HudModule("Ping", 4, 52, mc -> {
            var e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            return "Ping: " + (e == null ? "-" : e.getLatency() + " ms");
        }));
        ALL.add(new HudModule("Elytra", 4, 64, mc -> {
            ItemStack s = mc.player.getEquippedStack(EquipmentSlot.CHEST);
            if (!s.isOf(Items.ELYTRA)) return "Elytra: yok";
            return "Elytra: " + (s.getMaxDamage() - s.getDamage()) + (mc.player.isFallFlying() ? " (uçuyor)" : "");
        }));
        ALL.add(new HudModule("Totem", 4, 76, mc -> {
            int n = 0;
            for (int i = 0; i < mc.player.getInventory().size(); i++) {
                ItemStack s = mc.player.getInventory().getStack(i);
                if (s.isOf(Items.TOTEM_OF_UNDYING)) n += s.getCount();
            }
            return "Totem: " + n;
        }));
        ALL.add(new HudModule("Armor", 4, 88, mc -> {
            StringBuilder b = new StringBuilder("Zırh:");
            for (ItemStack a : mc.player.getInventory().armor)
                if (!a.isEmpty() && a.isDamageable()) b.append(' ').append(a.getMaxDamage() - a.getDamage());
            return b.toString();
        }));
        ALL.add(new HudModule("CPS", 4, 100, mc -> "CPS: " + Cps.get()));
        ALL.add(new HudModule("Keys", 4, 112, mc -> {
            var o = mc.options;
            return (o.forwardKey.isPressed() ? "[W]" : " W ") + (o.leftKey.isPressed() ? "[A]" : " A ")
                 + (o.backKey.isPressed() ? "[S]" : " S ") + (o.rightKey.isPressed() ? "[D]" : " D ")
                 + (o.jumpKey.isPressed() ? "[_]" : " _ ");
        }));
        ALL.add(new HudModule("Potions", 4, 124, mc -> {
            StringBuilder b = new StringBuilder("Efekt:");
            for (StatusEffectInstance e : mc.player.getStatusEffects())
                b.append(' ').append(net.minecraft.text.Text.translatable(e.getTranslationKey()).getString())
                 .append(' ').append(e.getDuration() / 20).append('s');
            return b.toString();
        }));
        ALL.add(new Phycs());
        ALL.add(new HudModule("TargetHUD", 4, 136, mc -> mc.targetedEntity instanceof LivingEntity t
                ? String.format("%s  Can: %.1f  %.1f m", t.getName().getString(), t.getHealth(), mc.player.distanceTo(t))
                : "Hedef: -"));
        ALL.add(new HudModule("ActiveModules", 4, 148, mc -> "Aktif: " + String.join(", ",
                ALL.stream().filter(m -> m.enabled && !(m instanceof HudModule)).map(m -> m.name).toList())));
        ALL.add(new EntityBoxes());
        ALL.add(new HudModule("World", 4, 160, mc -> {
            long t = (mc.world.getTimeOfDay() + 6000) % 24000;
            var c = mc.player.getChunkPos();
            return String.format("Saat %02d:%02d  %s  Chunk %d %d", t / 1000, t % 1000 * 60 / 1000,
                    mc.world.isThundering() ? "Fırtına" : mc.world.isRaining() ? "Yağmur" : "Açık", c.x, c.z);
        }));
        // Waypoint: the spot where the module was switched on
        ALL.add(new HudModule("Waypoint", 4, 172, null) {
            private net.minecraft.util.math.BlockPos mark;
            @Override public void draw(net.minecraft.client.gui.DrawContext c, MinecraftClient mc) {
                if (mark == null) mark = mc.player.getBlockPos();
                String s = String.format("Waypoint %d %d %d (%.0f m)", mark.getX(), mark.getY(), mark.getZ(),
                        Math.sqrt(mc.player.squaredDistanceTo(mark.toCenterPos())));
                c.drawTextWithShadow(mc.textRenderer, s, x, y, color);
            }
            @Override public void disable(MinecraftClient mc) { mark = null; }
        });
    }
}
