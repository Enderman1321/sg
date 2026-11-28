package pl.visualsy.plus.combat;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import pl.visualsy.plus.core.FloatingText;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Modules;

/** Detects our own attacks / confirmed hits / damage dealt and feeds the modules. */
public final class CombatTracker {
    private CombatTracker() {}

    public static LivingEntity target;
    public static long targetTime;
    public static int combo;
    public static long comboChanged;

    private static LivingEntity pending;
    private static long pendingTime;
    private static boolean pendingValid;

    private static LivingEntity watch;
    private static float watchHealth;
    private static long watchUntil;

    private static LivingEntity killHandled;
    private static long lastComboHit;
    private static int lastSelfHurt;

    private static float hp(LivingEntity e) { return e.getHealth() + e.getAbsorptionAmount(); }

    public static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (world.isClient && player == mc.player && entity instanceof LivingEntity le && le.isAlive()) {
                attack(le);
            }
            return ActionResult.PASS;
        });
    }

    private static void attack(LivingEntity le) {
        long now = System.currentTimeMillis();
        target = le;
        targetTime = now;
        pending = le;
        pendingTime = now;
        pendingValid = le.hurtTime <= 1; // inside the invulnerability window the hit would not land
        watch = le;
        watchHealth = hp(le);
        watchUntil = now + 1500;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) {
            target = null;
            pending = null;
            watch = null;
            combo = 0;
            FloatingText.clear();
            return;
        }
        long now = System.currentTimeMillis();

        if (target != null && target != killHandled && target.isDead() && now - targetTime < 6000) {
            killHandled = target;
            for (Module m : Modules.ALL) if (m.enabled) m.onKill(target);
        }

        if (pending != null) {
            if (pending.isRemoved() || now - pendingTime > 700) {
                pending = null;
            } else if (pendingValid && pending.hurtTime > 0 && pending.hurtTime >= pending.maxHurtTime - 1) {
                confirm(pending, now);
                pending = null;
            }
        }

        if (watch != null) {
            if (now > watchUntil || watch.isRemoved()) {
                watch = null;
            } else {
                float h = hp(watch);
                if (h < watchHealth - 0.01f) {
                    float d = watchHealth - h;
                    watchHealth = h;
                    for (Module m : Modules.ALL) if (m.enabled) m.onDamage(watch, d);
                } else if (h > watchHealth) {
                    watchHealth = h;
                }
            }
        }

        // combo breaks when we get hit or after a timeout
        int sh = mc.player.hurtTime;
        if (sh > lastSelfHurt && combo > 0) setCombo(0, now);
        lastSelfHurt = sh;
        double timeout = Modules.combo == null ? 3 : Modules.combo.timeout();
        if (combo > 0 && now - lastComboHit > timeout * 1000) setCombo(0, now);
    }

    private static void confirm(LivingEntity e, long now) {
        lastComboHit = now;
        setCombo(combo + 1, now);
        for (Module m : Modules.ALL) if (m.enabled) m.onHit(e);
    }

    private static void setCombo(int v, long now) {
        combo = v;
        comboChanged = now;
    }
}
