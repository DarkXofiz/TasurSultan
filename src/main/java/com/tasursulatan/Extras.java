package com.tasursulatan;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
/** Automation modules. They run on every server. */
public class Extras {
    static LivingEntity target;
    static boolean focus;
    abstract static class Local extends Module {
        Local(String name, String category) { super(name, category); }
        @Override public void tick(MinecraftClient mc) { run(mc); }
        abstract void run(MinecraftClient mc);
    }
    private static boolean valid(MinecraftClient mc, LivingEntity e, double range) {
        return e != mc.player && e.isAlive() && e.getWorld() == mc.world && mc.player.distanceTo(e) <= range
                && !e.isTeammate(mc.player)
                && (e instanceof HostileEntity || e instanceof PlayerEntity p && !p.isCreative() && !p.isSpectator());
    }
    private static void findTarget(MinecraftClient mc, double range) {
        if (focus && target != null && valid(mc, target, range)) return;
        target = null;
        double best = -2;
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity l) || !valid(mc, l, range)) continue;
            double look = mc.player.getRotationVec(1f).dotProduct(l.getBoundingBox().getCenter().subtract(mc.player.getEyePos()).normalize());
            if (look > best) { best = look; target = l; }
        }
    }
    private static void face(MinecraftClient mc, LivingEntity e, float step) {
        Vec3d d = e.getBoundingBox().getCenter().subtract(mc.player.getEyePos());
        float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90f;
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        mc.player.setYaw(mc.player.getYaw() + MathHelper.clamp(MathHelper.wrapDegrees(yaw - mc.player.getYaw()), -step, step));
        mc.player.setPitch(mc.player.getPitch() + MathHelper.clamp(pitch - mc.player.getPitch(), -step, step));
    }
    public static List<Module> create() {
        return List.of(
            new Local("Aura", "Combat") {
                @Override void run(MinecraftClient mc) {
                    if (mc.currentScreen != null) return;
                    findTarget(mc, 6);
                    if (target == null) return;
                    face(mc, target, 25f);
                    if (mc.player.distanceTo(target) <= 3.2f && mc.player.canSee(target)
                            && mc.player.getAttackCooldownProgress(0.5f) >= 1f) {
                        mc.interactionManager.attackEntity(mc.player, target);
                        mc.player.swingHand(Hand.MAIN_HAND);
                    }
                }
                @Override public void disable(MinecraftClient mc) { target = null; }
            },
            new Module("Focus", "Combat") {
                @Override public void tick(MinecraftClient mc) { focus = true; }
                @Override public void disable(MinecraftClient mc) { focus = false; }
            },
            new Module("ElytraHelper", "Movement") {
                private boolean warned;
                @Override public void tick(MinecraftClient mc) {
                    var p = mc.player;
                    ItemStack chest = p.getEquippedStack(EquipmentSlot.CHEST);
                    if (!chest.isOf(Items.ELYTRA)) return;
                    if (!p.isOnGround() && !p.isFallFlying() && !p.getAbilities().flying && p.getVelocity().y < -0.6
                            && p.checkFallFlying())
                        p.networkHandler.sendPacket(new ClientCommandC2SPacket(p, ClientCommandC2SPacket.Mode.START_FALL_FLYING));
                    boolean low = chest.getMaxDamage() - chest.getDamage() < 30;
                    if (low && !warned) Notify.add("Elytra kırılmak üzere!");
                    warned = low;
                }
            },
            new Local("ElytraTarget", "Movement") {
                @Override void run(MinecraftClient mc) {
                    if (!mc.player.isFallFlying()) return;
                    findTarget(mc, 48);
                    if (target != null) face(mc, target, 8f);
                }
            },
            new Local("ElytraBoosterFix", "Movement") {
                // rocket from the offhand / main hand needs no slot change; from another hotbar slot the swap is
                // paced over several ticks (select, use 2 ticks later, select back 2 ticks later) instead of the
                // same-tick swap that servers flag
                private int wait, stage, old, rocket, timer;
                @Override void run(MinecraftClient mc) {
                    var p = mc.player;
                    if (stage != 0) { step(mc); return; }
                    if (wait > 0) wait--;
                    if (wait > 0 || mc.currentScreen != null || !p.isFallFlying() || p.getVelocity().length() > 0.8) return;
                    if (p.getOffHandStack().isOf(Items.FIREWORK_ROCKET)) {
                        mc.interactionManager.interactItem(p, Hand.OFF_HAND);
                        wait = 30;
                        return;
                    }
                    if (p.getMainHandStack().isOf(Items.FIREWORK_ROCKET)) {
                        mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
                        wait = 30;
                        return;
                    }
                    for (int i = 0; i < 9; i++) {
                        if (!p.getInventory().getStack(i).isOf(Items.FIREWORK_ROCKET)) continue;
                        old = p.getInventory().selectedSlot;
                        rocket = i;
                        p.getInventory().selectedSlot = i;
                        stage = 1;
                        timer = 0;
                        return;
                    }
                }
                private void step(MinecraftClient mc) {
                    var p = mc.player;
                    timer++;
                    if (stage == 1) {
                        if (p.getInventory().selectedSlot != rocket) { stage = 0; return; } // player changed slot
                        if (timer >= 2) {
                            mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
                            stage = 2;
                            timer = 0;
                        }
                    } else if (timer >= 2) {
                        restore(p);
                    }
                }
                private void restore(PlayerEntity p) {
                    if (p.getInventory().selectedSlot == rocket) p.getInventory().selectedSlot = old;
                    stage = 0;
                    wait = 30;
                }
                @Override public void disable(MinecraftClient mc) {
                    if (stage != 0 && mc.player != null) restore(mc.player);
                    stage = 0;
                }
            });
    }
}
