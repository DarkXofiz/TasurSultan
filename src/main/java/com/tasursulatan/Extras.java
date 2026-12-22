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
/** Automation modules. They only run in your own world (singleplayer / LAN host). */
public class Extras {
    static LivingEntity target;
    static boolean focus;
    /** Own world, or a server where you are OP (permission level 2+). */
    public static boolean allowed(MinecraftClient mc) { return mc.isInSingleplayer() || mc.player.hasPermissionLevel(2); }
    abstract static class Local extends Module {
        Local(String name, String category) { super(name, category); }
        @Override public void tick(MinecraftClient mc) { if (allowed(mc)) run(mc); }
        abstract void run(MinecraftClient mc);
    }
    private static boolean valid(MinecraftClient mc, LivingEntity e, double range) {
        return e != mc.player && e.isAlive() && e.getWorld() == mc.world && mc.player.distanceTo(e) <= range
                && !e.isTeammate(mc.player)
                && (e instanceof HostileEntity && aura.get("Moblar").on()
                    || e instanceof PlayerEntity p && aura.get("Oyuncular").on() && !p.isCreative() && !p.isSpectator());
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
    static Module aura;
    static class Aura extends Local {
        Aura() {
            super("Aura", "Combat");
            number("Menzil", 3f, 2f, 3f, 0.1f);
            number("Arama", 6f, 4f, 12f, 1f);
            number("Görüş açısı", 180f, 30f, 180f, 30f);
            number("Dönüş hızı", 30f, 10f, 90f, 10f);
            option("Focus", true);
            option("Kritik", true);
            option("Oyuncular", true);
            option("Moblar", true);
            option("İşaret", true);
            number("Stil", 1f, 1f, 15f, 1f);
            number("Boyut", 1f, 0.6f, 2f, 0.2f);
            aura = this;
        }
        @Override public void disable(MinecraftClient mc) { target = null; }
        @Override void run(MinecraftClient mc) {
            var p = mc.player;
            focus = get("Focus").on();
            if (mc.currentScreen != null) return;
            if (target != null && !valid(mc, target, get("Arama").value)) target = null;
            findTarget(mc, get("Arama").value);
            if (target == null) return;
            Vec3d to = target.getBoundingBox().getCenter().subtract(p.getEyePos()).normalize();
            float fov = get("Görüş açısı").value;
            if (fov < 180 && p.getRotationVec(1f).dotProduct(to) < Math.cos(Math.toRadians(fov))) return;
            face(mc, target, get("Dönüş hızı").value);
            if (p.distanceTo(target) > get("Menzil").value || !p.canSee(target)) return;
            // 1.9+ combat: wait for the full cooldown; a critical needs a falling, non-sprinting hit
            float charge = p.getAttackCooldownProgress(0.5f);
            boolean crit = get("Kritik").on() && !p.isTouchingWater() && !p.isClimbing() && !p.hasVehicle()
                    && !p.getAbilities().flying && !p.isFallFlying();
            if (crit && p.isOnGround()) {
                if (charge > 0.6f) p.jump();
                return;
            }
            if (charge < 1f || crit && p.fallDistance <= 0f) return;
            if (crit && p.isSprinting()) {
                p.setSprinting(false);
                p.networkHandler.sendPacket(new ClientCommandC2SPacket(p, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
            }
            mc.interactionManager.attackEntity(p, target);
            p.swingHand(Hand.MAIN_HAND);
        }
    }
    public static List<Module> create() {
        return List.of(
            new Aura(),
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
                private int wait;
                @Override void run(MinecraftClient mc) {
                    var p = mc.player;
                    if (wait > 0) wait--;
                    if (wait > 0 || mc.currentScreen != null || !p.isFallFlying() || p.getVelocity().length() > 0.8) return;
                    if (p.getOffHandStack().isOf(Items.FIREWORK_ROCKET)) {
                        mc.interactionManager.interactItem(p, Hand.OFF_HAND);
                        wait = 30;
                        return;
                    }
                    for (int i = 0; i < 9; i++) {
                        if (!p.getInventory().getStack(i).isOf(Items.FIREWORK_ROCKET)) continue;
                        int old = p.getInventory().selectedSlot;
                        p.getInventory().selectedSlot = i;
                        mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
                        p.getInventory().selectedSlot = old;
                        wait = 30;
                        return;
                    }
                }
            });
    }
}
